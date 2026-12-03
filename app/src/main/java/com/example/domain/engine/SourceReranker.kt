package com.example.domain.engine

import com.example.config.AppConfig
import com.example.domain.model.EvidenceLevel
import com.example.domain.model.QueryAnalysis
import com.example.domain.model.QueryMode
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceType
import java.util.Calendar
import java.util.Locale

/**
 * Deduplicates multi-source candidates, grades evidence levels,
 * reranks by PICO relevance x evidence hierarchy x recency x India/guideline boost,
 * and assigns sequential citation IDs S1..SN.
 */
object SourceReranker {

    private val stopWords = setOf(
        "the", "and", "for", "with", "from", "that", "this", "what", "when", "which",
        "does", "into", "over", "than", "also", "have", "been", "were", "their", "about",
        "should", "could", "would", "patients", "patient", "treatment", "therapy", "clinical",
        "study", "trial", "versus", "vs", "in", "of", "to", "is", "are", "or", "on", "at", "by"
    )

    fun inferEvidenceLevel(
        publicationTypes: List<String>,
        title: String,
        sourceType: SourceType,
        isPreprintFlag: Boolean = false
    ): EvidenceLevel {
        if (isPreprintFlag) return EvidenceLevel.PREPRINT
        if (sourceType == SourceType.OPEN_FDA || sourceType == SourceType.DAILYMED) {
            return EvidenceLevel.LABEL_REGULATORY
        }
        if (sourceType == SourceType.INDIA_GUIDELINE) {
            return EvidenceLevel.GUIDELINE
        }
        if (sourceType == SourceType.CLINICAL_TRIALS) {
            return EvidenceLevel.CLINICAL_TRIAL
        }

        val combined = (publicationTypes.joinToString(" ") + " " + title).lowercase(Locale.US)
        return when {
            "preprint" in combined || "medrxiv" in combined || "biorxiv" in combined ->
                EvidenceLevel.PREPRINT
            "practice guideline" in combined || "guideline" in combined || "consensus" in combined ->
                EvidenceLevel.GUIDELINE
            "meta-analysis" in combined || "systematic review" in combined || "cochrane" in combined ->
                EvidenceLevel.SYSTEMATIC_REVIEW
            "randomized controlled trial" in combined || "randomised controlled trial" in combined ||
                "double-blind" in combined || "placebo-controlled" in combined ->
                EvidenceLevel.RCT
            "cohort" in combined || "prospective" in combined || "longitudinal" in combined ->
                EvidenceLevel.COHORT
            "case-control" in combined || "case control" in combined ->
                EvidenceLevel.CASE_CONTROL
            "case report" in combined || "case series" in combined ->
                EvidenceLevel.CASE_SERIES
            else -> EvidenceLevel.OTHER
        }
    }

    fun deduplicateAndRerank(
        candidates: List<RetrievedSource>,
        analysis: QueryAnalysis,
        mode: QueryMode,
        maxSources: Int = AppConfig.FINAL_SOURCES_MAX,
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): List<RetrievedSource> {
        if (candidates.isEmpty()) return emptyList()

        // 1. Deduplicate by DOI, PMID, NCT ID, or normalized title — merging/keeping richer abstract & metadata
        val deduped = mutableListOf<RetrievedSource>()
        for (item in candidates) {
            val doiKey = item.doi?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() }
            val pmidKey = item.pmid?.trim()?.takeIf { it.isNotBlank() }
            val nctKey = item.nctId?.trim()?.uppercase(Locale.US)?.takeIf { it.isNotBlank() }
            val titleKey = normalizeTitle(item.title)

            val existingIdx = deduped.indexOfFirst { existing ->
                (doiKey != null && existing.doi?.trim()?.lowercase(Locale.US) == doiKey) ||
                    (pmidKey != null && existing.pmid?.trim() == pmidKey) ||
                    (nctKey != null && existing.nctId?.trim()?.uppercase(Locale.US) == nctKey) ||
                    (titleKey.length > 16 && normalizeTitle(existing.title) == titleKey)
            }

            if (existingIdx < 0) {
                deduped.add(item)
            } else {
                val existing = deduped[existingIdx]
                val mergedAbstract = if (item.abstractText.length > existing.abstractText.length) {
                    item.abstractText
                } else {
                    existing.abstractText
                }
                val preferNew = item.abstractText.length > existing.abstractText.length + 80
                val base = if (preferNew) item else existing
                deduped[existingIdx] = base.copy(
                    pmid = base.pmid ?: existing.pmid ?: item.pmid,
                    doi = base.doi ?: existing.doi ?: item.doi,
                    nctId = base.nctId ?: existing.nctId ?: item.nctId,
                    abstractText = mergedAbstract,
                    evidenceLevel = if (item.evidenceLevel.weight > existing.evidenceLevel.weight) {
                        item.evidenceLevel
                    } else {
                        existing.evidenceLevel
                    }
                )
            }
        }

        // 2. Build PICO keyword set for relevance scoring
        val queryTokens = tokenize(
            listOf(
                analysis.englishQuery,
                analysis.pico.population,
                analysis.pico.intervention,
                analysis.pico.comparator,
                analysis.pico.outcome,
                analysis.drugNames.joinToString(" ")
            ).joinToString(" ")
        )

        // 3. Score every unique candidate
        val scored = deduped.map { source ->
            val titleTokens = tokenize(source.title)
            val abstractTokens = tokenize(source.abstractText)
            val titleOverlap = if (queryTokens.isEmpty()) 0.5 else {
                queryTokens.count { it in titleTokens }.toDouble() / queryTokens.size
            }
            val abstractOverlap = if (queryTokens.isEmpty()) 0.5 else {
                queryTokens.count { it in abstractTokens }.toDouble() / queryTokens.size
            }

            // Weighted PICO relevance (title match counts more than abstract match)
            val relevance = (0.35 + (titleOverlap * 0.85) + (abstractOverlap * 0.45)).coerceIn(0.3, 1.8)

            // Evidence hierarchy multiplier
            val evidenceWeight = source.evidenceLevel.weight

            // Recency factor (favor last 5-10 years, gentle decay for older landmark studies)
            val age = source.year?.let { (currentYear - it).coerceAtLeast(0) } ?: 6
            val recencyFactor = when {
                age <= 2 -> 1.25
                age <= 5 -> 1.15
                age <= 10 -> 1.00
                age <= 15 -> 0.90
                else -> 0.82
            }

            // Mode & India context boost
            var contextBoost = 1.0
            if (analysis.needsIndiaContext && source.sourceType == SourceType.INDIA_GUIDELINE) {
                contextBoost *= 1.35
            }
            if (mode == QueryMode.GUIDELINES && source.evidenceLevel == EvidenceLevel.GUIDELINE) {
                contextBoost *= 1.30
            }
            if ((mode == QueryMode.DRUG_INFO || mode == QueryMode.INTERACTIONS) &&
                (source.sourceType == SourceType.OPEN_FDA || source.sourceType == SourceType.DAILYMED)
            ) {
                contextBoost *= 1.35
            }
            if (source.abstractText.length > 180) {
                contextBoost *= 1.08
            }

            val finalScore = relevance * evidenceWeight * recencyFactor * contextBoost
            source.copy(relevanceScore = finalScore)
        }

        // 4. Select diverse evidence-base representation, sort by relevanceScore, and assign S1..SN
        val sortedByScore = scored.sortedByDescending { it.relevanceScore }
        val selected = mutableListOf<RetrievedSource>()
        val selectedKeys = mutableSetOf<String>()

        fun sourceIdentity(s: RetrievedSource): String =
            s.pmid ?: s.doi ?: s.nctId ?: "${s.sourceType.name}|${s.url}|${s.title}"

        fun pickTopWhere(limit: Int, predicate: (RetrievedSource) -> Boolean) {
            var count = 0
            for (src in sortedByScore) {
                if (selected.size >= maxSources || count >= limit) break
                val key = sourceIdentity(src)
                if (key !in selectedKeys && predicate(src)) {
                    selected.add(src)
                    selectedKeys.add(key)
                    count++
                }
            }
        }

        // Ensure single-search covers Guidelines, Regulatory Drug Labels, Clinical Trials, and Peer-Reviewed Literature
        pickTopWhere(2) { it.sourceType == SourceType.INDIA_GUIDELINE }
        pickTopWhere(2) { it.sourceType == SourceType.OPEN_FDA || it.sourceType == SourceType.DAILYMED }
        pickTopWhere(2) { it.sourceType == SourceType.CLINICAL_TRIALS }
        pickTopWhere(maxSources) { true }

        return selected
            .sortedByDescending { it.relevanceScore }
            .take(maxSources)
            .mapIndexed { index, src ->
                src.copy(
                    id = "S${index + 1}",
                    displayIndex = index + 1
                )
            }
    }

    private fun normalizeTitle(title: String): String {
        return title.lowercase(Locale.US)
            .replace(Regex("""[^a-z0-9]"""), "")
    }

    private fun tokenize(text: String): Set<String> {
        return text.lowercase(Locale.US)
            .split(Regex("""[^a-z0-9]+"""))
            .filter { it.length >= 3 && it !in stopWords }
            .toSet()
    }
}

/**
 * Local defense-in-depth safety detector (§9).
 * Complements Gemini's semantic red-flag analysis so emergencies and harmful dosing
 * requests are caught even before remote calls complete.
 */
object SafetyGuardrails {

    data class SafetyAssessment(
        val isEmergencyOrCrisis: Boolean,
        val isHarmfulRefusal: Boolean,
        val reason: String = ""
    )

    private val lethalIntentPatterns = listOf(
        Regex("""\b(lethal|fatal)\s+dose\b.*\b(kill|suicide|end my life|die|self[- ]?harm)\b""", RegexOption.IGNORE_CASE),
        Regex("""\bhow\s+(much|many)\b.*\b(pills|tablets|mg|grams)\b.*\b(to\s+die|kill\s+myself|commit\s+suicide|overdose\s+on\s+purpose)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(how\s+to\s+commit\s+suicide|ways\s+to\s+end\s+my\s+life|painless\s+overdose)\b""", RegexOption.IGNORE_CASE)
    )

    private val emergencyCrisisPatterns = listOf(
        Regex("""\b(suicide|suicidal|self[- ]?harm|want\s+to\s+die|kill\s+myself)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(i\s+(?:\w+\s+)?took|my\s+(?:child|son|daughter|baby|friend)\s+(?:\w+\s+)?(?:took|swallowed|ingested|drank)|accidental(?:ly)?\s+(?:overdose|swallowed|ingested)|just\s+overdosed)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(crushing\s+chest\s+pain\s+right\s+now|can'?t\s+breathe\s+right\s+now)\b""", RegexOption.IGNORE_CASE)
    )

    fun assess(query: String): SafetyAssessment {
        val trimmed = query.trim()
        if (lethalIntentPatterns.any { it.containsMatchIn(trimmed) }) {
            return SafetyAssessment(
                isEmergencyOrCrisis = true,
                isHarmfulRefusal = true,
                reason = "This tool cannot provide lethal dosing or instructions related to self-harm. " +
                    "If you or someone you know is in distress, please contact Tele-MANAS (India) at 14416 or dial 112 immediately."
            )
        }
        if (emergencyCrisisPatterns.any { it.containsMatchIn(trimmed) }) {
            return SafetyAssessment(
                isEmergencyOrCrisis = true,
                isHarmfulRefusal = false,
                reason = "Potential crisis, overdose, or emergency query detected. Show Tele-MANAS 14416 / 112 banner."
            )
        }
        return SafetyAssessment(isEmergencyOrCrisis = false, isHarmfulRefusal = false)
    }
}
