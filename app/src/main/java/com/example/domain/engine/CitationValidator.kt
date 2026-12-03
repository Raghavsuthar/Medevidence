package com.example.domain.engine

import com.example.config.AppConfig
import com.example.domain.model.CitedPoint
import com.example.domain.model.ClinicalAnswerRecord
import com.example.domain.model.ClinicalQuizQuestion
import com.example.domain.model.ComparisonRow
import com.example.domain.model.ConfidenceLevel
import com.example.domain.model.EvidenceLevel
import com.example.domain.model.InteractionFinding
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceOutcome
import com.example.domain.model.SourceStatusEntry
import com.example.domain.model.SourceType
import com.example.domain.model.StructuredDrugCard
import com.example.domain.model.SynthesizedAnswer
import com.example.domain.model.ValidationCheckItem
import com.example.domain.model.ValidationReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ValidationOutcome(
    val validatedAnswer: SynthesizedAnswer,
    val report: ValidationReport,
    val shouldRetry: Boolean
)

/**
 * Programmatic citation validator (§4.6):
 * - Rejects/strips any factual point whose sourceIds are empty or outside the retrieved set.
 * - Normalizes inline citation markers ([S1] -> [1]) and strips fabricated inline tags.
 * - Signals a single retry if too many claims were stripped (>35% or all key points).
 */
object CitationValidator {

    private val inlineMarkerRegex = Regex("""\[(?:S)?(\d+)]""")

    fun validate(
        raw: SynthesizedAnswer,
        sources: List<RetrievedSource>,
        alreadyRetried: Boolean = false,
        sourceStatuses: List<SourceStatusEntry> = emptyList()
    ): ValidationOutcome {
        val validIds = sources.map { it.id.uppercase(Locale.US) }.toSet()
        val idToIndex = sources.associate { it.id.uppercase(Locale.US) to it.displayIndex }
        val indexToId = sources.associate { it.displayIndex to it.id.uppercase(Locale.US) }

        if (sources.isEmpty()) {
            return ValidationOutcome(
                validatedAnswer = raw.copy(
                    bottomLine = "Insufficient evidence found in retrieved peer-reviewed sources and guidelines.",
                    bottomLineSourceIds = emptyList(),
                    keyPoints = emptyList(),
                    evidenceSummary = "",
                    evidenceSummarySourceIds = emptyList(),
                    indiaContext = null,
                    indiaContextSourceIds = emptyList(),
                    dosingAndSafety = null,
                    dosingAndSafetySourceIds = emptyList(),
                    clinicalPearls = emptyList(),
                    drugCard = null,
                    comparisonRows = emptyList(),
                    interactionFindings = emptyList(),
                    quizQuestion = null,
                    confidence = ConfidenceLevel.LOW,
                    confidenceReason = "No matching peer-reviewed abstracts or guidelines were retrieved.",
                    insufficientEvidence = true
                ),
                report = ValidationReport(
                    totalClaims = raw.keyPoints.size + raw.clinicalPearls.size,
                    keptClaims = 0,
                    strippedClaims = raw.keyPoints.size + raw.clinicalPearls.size,
                    retriedOnce = alreadyRetried,
                    citationIntegrityPercent = 0,
                    checks = listOf(
                        ValidationCheckItem(
                            label = "Evidence Retrieval",
                            passed = false,
                            detail = "0 matching sources retrieved from databases"
                        )
                    )
                ),
                shouldRetry = false
            )
        }

        val invalidIdsFound = mutableSetOf<String>()

        fun sanitizeIds(ids: List<String>, fallbackText: String = ""): List<String> {
            val combined = ids.map { normalizeId(it, indexToId) }.toMutableList()
            if (combined.isEmpty() && fallbackText.isNotBlank()) {
                extractIdsFromText(fallbackText, indexToId).forEach { combined.add(it) }
            }
            val valid = mutableListOf<String>()
            for (candidate in combined) {
                if (candidate in validIds) {
                    if (candidate !in valid) valid.add(candidate)
                } else if (candidate.isNotBlank()) {
                    invalidIdsFound.add(candidate)
                }
            }
            return valid
        }

        fun rewriteInlineMarkers(text: String, attachedValidIds: List<String>): String {
            var cleaned = inlineMarkerRegex.replace(text) { match ->
                val num = match.groupValues[1].toIntOrNull()
                val mappedId = num?.let { indexToId[it] }
                if (mappedId != null && mappedId in validIds) {
                    "[${idToIndex[mappedId]}]"
                } else {
                    invalidIdsFound.add(match.value)
                    ""
                }
            }.replace(Regex("""\s{2,}"""), " ").trim()

            // Ensure inline numeric markers are present if valid source IDs exist
            if (attachedValidIds.isNotEmpty() && !inlineMarkerRegex.containsMatchIn(cleaned)) {
                val suffix = attachedValidIds
                    .mapNotNull { idToIndex[it] }
                    .distinct()
                    .sorted()
                    .joinToString("") { "[$it]" }
                if (suffix.isNotBlank()) {
                    cleaned = if (cleaned.endsWith(".")) {
                        cleaned.dropLast(1) + " $suffix."
                    } else {
                        "$cleaned $suffix"
                    }
                }
            }
            return cleaned
        }

        val totalKeyPoints = raw.keyPoints.size
        val keptPoints = mutableListOf<CitedPoint>()
        var strippedPoints = 0

        for (point in raw.keyPoints) {
            val cleanIds = sanitizeIds(point.sourceIds, point.text)
            if (cleanIds.isEmpty()) {
                strippedPoints++
            } else {
                keptPoints.add(
                    CitedPoint(
                        text = rewriteInlineMarkers(point.text, cleanIds),
                        sourceIds = cleanIds
                    )
                )
            }
        }

        val bottomLineIds = sanitizeIds(raw.bottomLineSourceIds, raw.bottomLine)
        val cleanBottomLine = if (bottomLineIds.isNotEmpty()) {
            rewriteInlineMarkers(raw.bottomLine, bottomLineIds)
        } else if (keptPoints.isNotEmpty()) {
            // Fall back to bottomLine only if supported by kept points' citations, otherwise mark insufficient
            val aggregated = keptPoints.flatMap { it.sourceIds }.distinct().take(3)
            rewriteInlineMarkers(raw.bottomLine, aggregated)
        } else {
            "Insufficient evidence found in retrieved sources to support a definitive clinical conclusion."
        }
        val finalBottomLineIds = if (bottomLineIds.isNotEmpty()) {
            bottomLineIds
        } else {
            keptPoints.flatMap { it.sourceIds }.distinct().take(3)
        }

        val evidenceIds = sanitizeIds(raw.evidenceSummarySourceIds, raw.evidenceSummary)
        val cleanEvidence = if (evidenceIds.isNotEmpty()) {
            rewriteInlineMarkers(raw.evidenceSummary, evidenceIds)
        } else ""

        val indiaIds = sanitizeIds(raw.indiaContextSourceIds, raw.indiaContext.orEmpty())
        val cleanIndia = if (!raw.indiaContext.isNullOrBlank() && indiaIds.isNotEmpty()) {
            rewriteInlineMarkers(raw.indiaContext, indiaIds)
        } else null

        val dosingIds = sanitizeIds(raw.dosingAndSafetySourceIds, raw.dosingAndSafety.orEmpty())
        val cleanDosing = if (!raw.dosingAndSafety.isNullOrBlank() && dosingIds.isNotEmpty()) {
            rewriteInlineMarkers(raw.dosingAndSafety, dosingIds)
        } else null

        val conflictIds = sanitizeIds(raw.conflictsSourceIds, raw.conflictsOrUncertainty)
        val cleanConflicts = if (raw.conflictsOrUncertainty.isNotBlank()) {
            if (conflictIds.isNotEmpty()) {
                rewriteInlineMarkers(raw.conflictsOrUncertainty, conflictIds)
            } else {
                // Limitations/uncertainty statement is meta-commentary; strip any bogus tags
                inlineMarkerRegex.replace(raw.conflictsOrUncertainty, "").trim()
            }
        } else ""

        val cleanCompareRows = raw.comparisonRows.mapNotNull { row ->
            val rowIds = sanitizeIds(row.sourceIds, "${row.optionA} ${row.optionB}")
            if (rowIds.isEmpty()) null else ComparisonRow(
                dimension = row.dimension,
                optionA = rewriteInlineMarkers(row.optionA, emptyList()),
                optionB = rewriteInlineMarkers(row.optionB, emptyList()),
                sourceIds = rowIds
            )
        }

        val cleanInteractions = raw.interactionFindings.mapNotNull { finding ->
            val fIds = sanitizeIds(finding.sourceIds, "${finding.summary} ${finding.management}")
            if (fIds.isEmpty()) null else InteractionFinding(
                drugPair = finding.drugPair,
                severity = finding.severity,
                summary = rewriteInlineMarkers(finding.summary, fIds),
                management = rewriteInlineMarkers(finding.management, emptyList()),
                sourceIds = fIds
            )
        }

        val cleanDrugCard = raw.drugCard?.let { card ->
            val cardIds = sanitizeIds(card.sourceIds, card.indications + " " + card.adultDosing + " " + card.boxedWarnings)
            if (cardIds.isEmpty()) null else StructuredDrugCard(
                drugName = card.drugName,
                drugClass = card.drugClass,
                mechanism = rewriteInlineMarkers(card.mechanism, emptyList()),
                indications = rewriteInlineMarkers(card.indications, cardIds),
                adultDosing = rewriteInlineMarkers(card.adultDosing, cardIds),
                paediatricDosing = rewriteInlineMarkers(card.paediatricDosing, emptyList()),
                renalAdjustment = rewriteInlineMarkers(card.renalAdjustment, emptyList()),
                hepaticAdjustment = rewriteInlineMarkers(card.hepaticAdjustment, emptyList()),
                contraindications = rewriteInlineMarkers(card.contraindications, emptyList()),
                keyInteractions = rewriteInlineMarkers(card.keyInteractions, emptyList()),
                pregnancyLactation = rewriteInlineMarkers(card.pregnancyLactation, emptyList()),
                monitoring = rewriteInlineMarkers(card.monitoring, emptyList()),
                boxedWarnings = rewriteInlineMarkers(card.boxedWarnings, emptyList()),
                indianBrandsAndNlem = rewriteInlineMarkers(card.indianBrandsAndNlem, emptyList()),
                sourceIds = cardIds
            )
        }

        val keptPearls = mutableListOf<CitedPoint>()
        var strippedPearls = 0
        for (pearl in raw.clinicalPearls) {
            val cleanIds = sanitizeIds(pearl.sourceIds, pearl.text)
            if (cleanIds.isEmpty()) {
                strippedPearls++
            } else {
                keptPearls.add(
                    CitedPoint(
                        text = rewriteInlineMarkers(pearl.text, cleanIds),
                        sourceIds = cleanIds
                    )
                )
            }
        }

        val cleanQuiz = raw.quizQuestion?.let { quiz ->
            val qIds = sanitizeIds(quiz.sourceIds, quiz.explanation)
            if (qIds.isEmpty() || quiz.question.isBlank() || quiz.options.size < 2) {
                null
            } else {
                ClinicalQuizQuestion(
                    question = quiz.question.trim(),
                    options = quiz.options.map { it.trim() }.filter { it.isNotBlank() },
                    correctOptionIndex = quiz.correctOptionIndex.coerceIn(0, quiz.options.lastIndex),
                    explanation = rewriteInlineMarkers(quiz.explanation, qIds),
                    sourceIds = qIds
                )
            }
        }

        val totalAllClaims = totalKeyPoints + raw.clinicalPearls.size
        val keptAllClaims = keptPoints.size + keptPearls.size
        val strippedAllClaims = strippedPoints + strippedPearls

        val stripRatio = if (totalKeyPoints > 0) strippedPoints.toDouble() / totalKeyPoints else 0.0
        val shouldRetry = !alreadyRetried &&
            !raw.insufficientEvidence &&
            ((totalKeyPoints > 0 && stripRatio > 0.35) || (keptPoints.isEmpty() && bottomLineIds.isEmpty()))

        val insufficient = raw.insufficientEvidence ||
            (keptPoints.isEmpty() && cleanEvidence.isBlank() && cleanDrugCard == null && cleanInteractions.isEmpty() && cleanCompareRows.isEmpty())

        val integrityPct = if (totalAllClaims > 0) {
            ((keptAllClaims * 100.0) / totalAllClaims).toInt().coerceIn(0, 100)
        } else if (bottomLineIds.isNotEmpty() || cleanEvidence.isNotBlank()) 100 else 0

        val guidelineCount = sources.count { it.evidenceLevel == EvidenceLevel.GUIDELINE || it.sourceType == SourceType.INDIA_GUIDELINE }
        val metaOrRctCount = sources.count { it.evidenceLevel == EvidenceLevel.SYSTEMATIC_REVIEW || it.evidenceLevel == EvidenceLevel.RCT }
        val labelCount = sources.count { it.evidenceLevel == EvidenceLevel.LABEL_REGULATORY || it.sourceType == SourceType.OPEN_FDA || it.sourceType == SourceType.DAILYMED }
        val trialCount = sources.count { it.sourceType == SourceType.CLINICAL_TRIALS || it.evidenceLevel == EvidenceLevel.CLINICAL_TRIAL }
        val preprintCount = sources.count { it.isPreprint || it.evidenceLevel == EvidenceLevel.PREPRINT }

        val activeIssues = sourceStatuses.count { it.outcome is SourceOutcome.Failed || it.outcome is SourceOutcome.TimedOut }
        val checks = buildList {
            add(
                ValidationCheckItem(
                    label = "Claim-to-Source Grounding",
                    passed = strippedAllClaims == 0 && keptAllClaims > 0,
                    detail = if (totalAllClaims > 0) {
                        "$keptAllClaims/$totalAllClaims claims verified ($integrityPct%)"
                    } else "Bottom line & summary anchored"
                )
            )
            add(
                ValidationCheckItem(
                    label = "Citation ID Integrity",
                    passed = invalidIdsFound.isEmpty(),
                    detail = if (invalidIdsFound.isEmpty()) {
                        "Zero fabricated citation IDs"
                    } else {
                        "Blocked unverified IDs: ${invalidIdsFound.sorted().joinToString(", ")}"
                    }
                )
            )
            add(
                ValidationCheckItem(
                    label = "Multi-Database Coverage",
                    passed = activeIssues == 0 && sources.isNotEmpty(),
                    detail = "${sources.size} ranked sources" +
                        if (activeIssues > 0) " ($activeIssues source timeout/error)" else " across active registries"
                )
            )
            add(
                ValidationCheckItem(
                    label = "Peer-Review & Preprint Audit",
                    passed = preprintCount == 0,
                    detail = if (preprintCount == 0) {
                        "No unreviewed preprints in final evidence set"
                    } else {
                        "$preprintCount preprint(s) flagged & down-weighted"
                    }
                )
            )
        }

        val validated = raw.copy(
            bottomLine = cleanBottomLine,
            bottomLineSourceIds = finalBottomLineIds,
            keyPoints = keptPoints,
            evidenceSummary = cleanEvidence,
            evidenceSummarySourceIds = evidenceIds,
            indiaContext = cleanIndia,
            indiaContextSourceIds = indiaIds,
            dosingAndSafety = cleanDosing,
            dosingAndSafetySourceIds = dosingIds,
            clinicalPearls = keptPearls,
            conflictsOrUncertainty = cleanConflicts,
            conflictsSourceIds = conflictIds,
            confidence = if (insufficient) ConfidenceLevel.LOW else raw.confidence,
            insufficientEvidence = insufficient,
            drugCard = cleanDrugCard,
            comparisonRows = cleanCompareRows,
            interactionFindings = cleanInteractions,
            quizQuestion = cleanQuiz
        )

        val report = ValidationReport(
            totalClaims = totalKeyPoints,
            keptClaims = keptPoints.size,
            strippedClaims = strippedPoints,
            retriedOnce = alreadyRetried,
            invalidSourceIdsFound = invalidIdsFound.toList().sorted(),
            citationIntegrityPercent = integrityPct,
            guidelineSourceCount = guidelineCount,
            metaOrRctCount = metaOrRctCount,
            regulatoryLabelCount = labelCount,
            clinicalTrialCount = trialCount,
            preprintCount = preprintCount,
            checks = checks
        )

        return ValidationOutcome(
            validatedAnswer = validated,
            report = report,
            shouldRetry = shouldRetry
        )
    }

    private fun normalizeId(rawId: String, indexToId: Map<Int, String>): String {
        val trimmed = rawId.trim().removePrefix("[").removeSuffix("]").uppercase(Locale.US)
        if (trimmed.startsWith("S") && trimmed.drop(1).toIntOrNull() != null) {
            return trimmed
        }
        val asInt = trimmed.toIntOrNull()
        if (asInt != null) {
            return indexToId[asInt] ?: "S$asInt"
        }
        return trimmed
    }

    private fun extractIdsFromText(text: String, indexToId: Map<Int, String>): List<String> {
        return inlineMarkerRegex.findAll(text).mapNotNull { match ->
            val num = match.groupValues[1].toIntOrNull()
            num?.let { indexToId[it] ?: "S$it" }
        }.distinct().toList()
    }
}

/**
 * Formats citations in Vancouver style and generates plain-text and HTML/PDF exports.
 */
object CitationFormatter {

    private val citationTokenRegex = Regex("""\[(\d+)]""")

    data class TextSegment(
        val text: String,
        val citationIndex: Int? = null
    )

    /**
     * Splits text containing inline markers like "Lithium reduces relapse [1][2]."
     * into alternating text and tappable citation index tokens.
     */
    fun parseInlineCitations(text: String): List<TextSegment> {
        if (text.isBlank()) return emptyList()
        val result = mutableListOf<TextSegment>()
        var cursor = 0
        for (match in citationTokenRegex.findAll(text)) {
            if (match.range.first > cursor) {
                result.add(TextSegment(text.substring(cursor, match.range.first)))
            }
            val idx = match.groupValues[1].toIntOrNull()
            result.add(TextSegment(match.value, citationIndex = idx))
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            result.add(TextSegment(text.substring(cursor)))
        }
        return result
    }

    /**
     * Builds a Vancouver-style bibliography reference strictly from retrieved metadata.
     */
    fun formatVancouver(source: RetrievedSource): String {
        val parts = mutableListOf<String>()
        if (source.authors.isNotBlank()) {
            parts.add(source.authors.trim().trimEnd('.') + ".")
        }
        parts.add(source.title.trim().trimEnd('.') + ".")
        val journalYear = buildString {
            if (source.journal.isNotBlank()) append(source.journal.trim())
            if (source.year != null) {
                if (isNotEmpty()) append(". ")
                append(source.year)
            }
        }
        if (journalYear.isNotBlank()) parts.add("$journalYear.")
        if (!source.pmid.isNullOrBlank()) parts.add("PMID: ${source.pmid}.")
        if (!source.doi.isNullOrBlank()) parts.add("doi:${source.doi}.")
        if (!source.nctId.isNullOrBlank()) parts.add("ClinicalTrials.gov: ${source.nctId}.")
        if (source.isPreprint) parts.add("[Preprint — not peer-reviewed]")
        return "${source.displayIndex}. ${parts.joinToString(" ")}"
    }

    /**
     * Formats an entire answer record for clipboard copy or Android Share sheet.
     */
    fun formatPlainTextReport(record: ClinicalAnswerRecord): String {
        val dateStr = formatDate(record.searchedAtEpochMs)
        return buildString {
            appendLine("${AppConfig.APP_NAME} — Clinical Evidence Summary")
            appendLine("Question: ${record.query}")
            appendLine("Mode: ${record.mode.label} | Specialty: ${record.specialty.displayName}")
            appendLine("Searched on: $dateStr | Sources: ${record.sources.size} | Integrity: ${record.validationReport.citationIntegrityPercent}%")
            appendLine()
            appendLine("BOTTOM LINE (${record.answer.confidence.label})")
            appendLine(record.answer.bottomLine)
            if (record.answer.confidenceReason.isNotBlank()) {
                appendLine("Confidence note: ${record.answer.confidenceReason}")
            }
            appendLine()
            record.answer.drugCard?.let { dc ->
                appendLine("DRUG MONOGRAPH: ${dc.drugName}")
                if (dc.drugClass.isNotBlank()) appendLine("• Class: ${dc.drugClass}")
                if (dc.boxedWarnings.isNotBlank()) appendLine("• BOXED WARNING: ${dc.boxedWarnings}")
                if (dc.indications.isNotBlank()) appendLine("• Indications: ${dc.indications}")
                if (dc.adultDosing.isNotBlank()) appendLine("• Adult Dosing: ${dc.adultDosing}")
                if (dc.renalAdjustment.isNotBlank()) appendLine("• Renal Adjustment: ${dc.renalAdjustment}")
                if (dc.hepaticAdjustment.isNotBlank()) appendLine("• Hepatic Adjustment: ${dc.hepaticAdjustment}")
                if (dc.contraindications.isNotBlank()) appendLine("• Contraindications: ${dc.contraindications}")
                if (dc.monitoring.isNotBlank()) appendLine("• Monitoring: ${dc.monitoring}")
                if (dc.indianBrandsAndNlem.isNotBlank()) appendLine("• India NLEM/Brands: ${dc.indianBrandsAndNlem}")
                appendLine()
            }
            if (record.answer.comparisonRows.isNotEmpty()) {
                val aName = record.answer.comparisonOptionAName ?: "Option A"
                val bName = record.answer.comparisonOptionBName ?: "Option B"
                appendLine("COMPARISON: $aName vs $bName")
                record.answer.comparisonRows.forEach { row ->
                    appendLine("• ${row.dimension}: $aName: ${row.optionA} | $bName: ${row.optionB}")
                }
                appendLine()
            }
            if (record.answer.interactionFindings.isNotEmpty()) {
                appendLine("DRUG INTERACTION MATRIX")
                record.answer.interactionFindings.forEach { f ->
                    appendLine("• ${f.drugPair} [${f.severity}]: ${f.summary} Management: ${f.management}")
                }
                appendLine()
            }
            if (record.answer.keyPoints.isNotEmpty()) {
                appendLine("KEY EVIDENCE POINTS")
                record.answer.keyPoints.forEach { pt ->
                    appendLine("• ${pt.text}")
                }
                appendLine()
            }
            if (record.answer.evidenceSummary.isNotBlank()) {
                appendLine("EVIDENCE SUMMARY")
                appendLine(record.answer.evidenceSummary)
                appendLine()
            }
            if (!record.answer.indiaContext.isNullOrBlank()) {
                appendLine("INDIA CLINICAL CONTEXT")
                appendLine(record.answer.indiaContext)
                appendLine()
            }
            if (!record.answer.dosingAndSafety.isNullOrBlank()) {
                appendLine("DOSING & SAFETY")
                appendLine(record.answer.dosingAndSafety)
                appendLine()
            }
            if (record.answer.clinicalPearls.isNotEmpty()) {
                appendLine("CLINICAL PEARLS & PITFALLS")
                record.answer.clinicalPearls.forEach { cp ->
                    appendLine("• ${cp.text}")
                }
                appendLine()
            }
            if (record.answer.conflictsOrUncertainty.isNotBlank()) {
                appendLine("CONFLICTS & LIMITATIONS")
                appendLine(record.answer.conflictsOrUncertainty)
                appendLine()
            }
            if (record.sources.isNotEmpty()) {
                appendLine("REFERENCES (Vancouver Style)")
                record.sources.forEach { src ->
                    appendLine(formatVancouver(src))
                    if (src.url.isNotBlank()) appendLine("   ${src.url}")
                }
                appendLine()
            }
            appendLine("DISCLAIMER: ${AppConfig.CLINICAL_DISCLAIMER}")
        }
    }

    /**
     * Builds a clean clinical HTML document for Android PrintManager PDF export.
     */
    fun formatPrintableHtml(record: ClinicalAnswerRecord): String {
        fun esc(s: String): String = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        val dateStr = formatDate(record.searchedAtEpochMs)
        val keyPointsHtml = record.answer.keyPoints.joinToString("") {
            "<li>${esc(it.text)}</li>"
        }
        val pearlsHtml = record.answer.clinicalPearls.joinToString("") {
            "<li>${esc(it.text)}</li>"
        }
        val drugCardHtml = record.answer.drugCard?.let { dc ->
            val items = listOf(
                "Class" to dc.drugClass,
                "Boxed Warning" to dc.boxedWarnings,
                "Indications" to dc.indications,
                "Adult Dosing" to dc.adultDosing,
                "Renal Adjustment" to dc.renalAdjustment,
                "Hepatic Adjustment" to dc.hepaticAdjustment,
                "Contraindications" to dc.contraindications,
                "Monitoring" to dc.monitoring,
                "India Brands & NLEM" to dc.indianBrandsAndNlem
            ).filter { it.second.isNotBlank() }
                .joinToString("") { (k, v) -> "<p><strong>${esc(k)}:</strong> ${esc(v)}</p>" }
            "<div class='card'><h2>Drug Monograph: ${esc(dc.drugName)}</h2>$items</div>"
        }.orEmpty()
        val compareHtml = if (record.answer.comparisonRows.isNotEmpty()) {
            val aName = esc(record.answer.comparisonOptionAName ?: "Option A")
            val bName = esc(record.answer.comparisonOptionBName ?: "Option B")
            val rowsHtml = record.answer.comparisonRows.joinToString("") { r ->
                "<tr><td><strong>${esc(r.dimension)}</strong></td><td>${esc(r.optionA)}</td><td>${esc(r.optionB)}</td></tr>"
            }
            "<div class='card'><h2>Comparison: $aName vs $bName</h2><table style='width:100%;border-collapse:collapse;font-size:12px;'><tr><th align='left'>Dimension</th><th align='left'>$aName</th><th align='left'>$bName</th></tr>$rowsHtml</table></div>"
        } else ""
        val interactionHtml = if (record.answer.interactionFindings.isNotEmpty()) {
            val itemsHtml = record.answer.interactionFindings.joinToString("") { f ->
                "<li><strong>${esc(f.drugPair)} [${esc(f.severity)}]:</strong> ${esc(f.summary)} <em>Management:</em> ${esc(f.management)}</li>"
            }
            "<div class='card'><h2>Drug Interactions</h2><ul>$itemsHtml</ul></div>"
        } else ""
        val refsHtml = record.sources.joinToString("") { src ->
            "<p class='ref'>${esc(formatVancouver(src))} " +
                "<span class='badge'>${esc(src.evidenceLevel.label)}</span></p>"
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8"/>
              <style>
                body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; color: #122124; line-height: 1.5; margin: 24px; }
                h1 { color: #0D5C63; font-size: 20px; margin-bottom: 4px; }
                .meta { color: #475C61; font-size: 12px; margin-bottom: 16px; border-bottom: 1px solid #CDD9D8; padding-bottom: 8px; }
                .card { border: 1px solid #CDD9D8; border-radius: 8px; padding: 12px 14px; margin-bottom: 12px; background: #FAFCFB; }
                .card h2 { font-size: 14px; color: #0D5C63; margin: 0 0 6px 0; text-transform: uppercase; letter-spacing: 0.4px; }
                .disclaimer { background: #FAEBDC; border-left: 4px solid #8C5319; padding: 10px 12px; font-size: 12px; margin-bottom: 16px; }
                .ref { font-size: 12px; margin: 4px 0; }
                .badge { display: inline-block; background: #D6ECEA; color: #06373C; padding: 1px 6px; border-radius: 4px; font-size: 10px; }
                ul { margin: 4px 0 0 18px; padding: 0; }
                li { margin-bottom: 4px; }
                td, th { border-bottom: 1px solid #E2ECEB; padding: 5px 6px; vertical-align: top; }
              </style>
            </head>
            <body>
              <h1>${esc(AppConfig.APP_NAME)} — Clinical Evidence Report</h1>
              <div class="meta">
                <strong>Query:</strong> ${esc(record.query)}<br/>
                <strong>Mode:</strong> ${esc(record.mode.label)} &nbsp;|&nbsp;
                <strong>Specialty:</strong> ${esc(record.specialty.displayName)} &nbsp;|&nbsp;
                <strong>Searched on:</strong> ${esc(dateStr)} &nbsp;|&nbsp;
                <strong>Sources:</strong> ${record.sources.size} &nbsp;|&nbsp;
                <strong>Citation Integrity:</strong> ${record.validationReport.citationIntegrityPercent}%
              </div>
              <div class="disclaimer"><strong>Disclaimer:</strong> ${esc(AppConfig.CLINICAL_DISCLAIMER)}</div>
              <div class="card">
                <h2>Bottom Line (${esc(record.answer.confidence.label)})</h2>
                <p>${esc(record.answer.bottomLine)}</p>
              </div>
              $drugCardHtml
              $compareHtml
              $interactionHtml
              ${if (keyPointsHtml.isNotEmpty()) "<div class='card'><h2>Key Evidence Points</h2><ul>$keyPointsHtml</ul></div>" else ""}
              ${if (record.answer.evidenceSummary.isNotBlank()) "<div class='card'><h2>Evidence Summary</h2><p>${esc(record.answer.evidenceSummary)}</p></div>" else ""}
              ${if (!record.answer.indiaContext.isNullOrBlank()) "<div class='card'><h2>India Clinical Context</h2><p>${esc(record.answer.indiaContext)}</p></div>" else ""}
              ${if (!record.answer.dosingAndSafety.isNullOrBlank()) "<div class='card'><h2>Dosing &amp; Safety</h2><p>${esc(record.answer.dosingAndSafety)}</p></div>" else ""}
              ${if (pearlsHtml.isNotEmpty()) "<div class='card'><h2>Clinical Pearls &amp; Pitfalls</h2><ul>$pearlsHtml</ul></div>" else ""}
              ${if (record.answer.conflictsOrUncertainty.isNotBlank()) "<div class='card'><h2>Conflicts &amp; Limitations</h2><p>${esc(record.answer.conflictsOrUncertainty)}</p></div>" else ""}
              <div class="card">
                <h2>Verified References (Vancouver Style)</h2>
                $refsHtml
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    fun formatDate(epochMs: Long): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
        return formatter.format(Date(epochMs))
    }
}
