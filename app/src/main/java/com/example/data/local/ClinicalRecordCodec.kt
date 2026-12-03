package com.example.data.local

import com.example.domain.model.CitedPoint
import com.example.domain.model.ClinicalAnswerRecord
import com.example.domain.model.ClinicalQuizQuestion
import com.example.domain.model.ClinicalSpecialty
import com.example.domain.model.ComparisonRow
import com.example.domain.model.ConfidenceLevel
import com.example.domain.model.EvidenceLevel
import com.example.domain.model.FeedbackVote
import com.example.domain.model.InteractionFinding
import com.example.domain.model.PicoElements
import com.example.domain.model.QueryAnalysis
import com.example.domain.model.QueryMode
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceOutcome
import com.example.domain.model.SourceStatusEntry
import com.example.domain.model.SourceType
import com.example.domain.model.StructuredDrugCard
import com.example.domain.model.SynthesizedAnswer
import com.example.domain.model.ValidationCheckItem
import com.example.domain.model.ValidationReport
import org.json.JSONArray
import org.json.JSONObject

/**
 * Deterministic JSON serializer/deserializer for storing full ClinicalAnswerRecords
 * inside the local-only Room cache/library database.
 */
object ClinicalRecordCodec {

    fun encode(record: ClinicalAnswerRecord): String {
        val root = JSONObject()
        root.put("id", record.id)
        root.put("query", record.query)
        root.put("mode", record.mode.name)
        root.put("specialty", record.specialty.name)
        root.put("searchedAtEpochMs", record.searchedAtEpochMs)
        root.put("translatedHindi", record.translatedHindi ?: JSONObject.NULL)
        root.put("translatedGujarati", record.translatedGujarati ?: JSONObject.NULL)
        root.put("isSaved", record.isSaved)
        root.put("feedback", record.feedback.name)
        root.put("modelUsed", record.modelUsed)

        // Analysis
        val a = record.analysis
        root.put("analysis", JSONObject().apply {
            put("questionType", a.questionType)
            put("englishQuery", a.englishQuery)
            put("originalLanguage", a.originalLanguage)
            put("picoP", a.pico.population)
            put("picoI", a.pico.intervention)
            put("picoC", a.pico.comparator)
            put("picoO", a.pico.outcome)
            put("searchQueries", JSONArray(a.searchQueries))
            put("needsIndiaContext", a.needsIndiaContext)
            put("drugNames", JSONArray(a.drugNames))
            put("isRedFlagEmergency", a.isRedFlagEmergency)
            put("isHarmfulRequest", a.isHarmfulRequest)
            put("redFlagReason", a.redFlagReason)
            put("refusalReason", a.refusalReason)
        })

        // Sources
        val srcArr = JSONArray()
        record.sources.forEach { s ->
            srcArr.put(JSONObject().apply {
                put("id", s.id)
                put("displayIndex", s.displayIndex)
                put("sourceType", s.sourceType.name)
                put("title", s.title)
                put("authors", s.authors)
                put("journal", s.journal)
                put("year", s.year ?: JSONObject.NULL)
                put("pmid", s.pmid ?: JSONObject.NULL)
                put("doi", s.doi ?: JSONObject.NULL)
                put("nctId", s.nctId ?: JSONObject.NULL)
                put("url", s.url)
                put("abstractText", s.abstractText)
                put("evidenceLevel", s.evidenceLevel.name)
                put("isPreprint", s.isPreprint)
                put("relevanceScore", s.relevanceScore)
                put("supportingSnippet", s.supportingSnippet)
            })
        }
        root.put("sources", srcArr)

        // Source statuses
        val statusArr = JSONArray()
        record.sourceStatuses.forEach { st ->
            statusArr.put(JSONObject().apply {
                put("sourceType", st.sourceType.name)
                when (val o = st.outcome) {
                    is SourceOutcome.Success -> {
                        put("status", "SUCCESS")
                        put("count", o.count)
                    }
                    is SourceOutcome.Failed -> {
                        put("status", "FAILED")
                        put("reason", o.reason)
                    }
                    SourceOutcome.TimedOut -> put("status", "TIMED_OUT")
                    SourceOutcome.Skipped -> put("status", "SKIPPED")
                }
            })
        }
        root.put("sourceStatuses", statusArr)

        // SynthesizedAnswer
        val ans = record.answer
        root.put("answer", JSONObject().apply {
            put("bottomLine", ans.bottomLine)
            put("bottomLineSourceIds", JSONArray(ans.bottomLineSourceIds))
            put("keyPoints", JSONArray().apply {
                ans.keyPoints.forEach { kp ->
                    put(JSONObject().apply {
                        put("text", kp.text)
                        put("sourceIds", JSONArray(kp.sourceIds))
                    })
                }
            })
            put("evidenceSummary", ans.evidenceSummary)
            put("evidenceSummarySourceIds", JSONArray(ans.evidenceSummarySourceIds))
            put("indiaContext", ans.indiaContext ?: JSONObject.NULL)
            put("indiaContextSourceIds", JSONArray(ans.indiaContextSourceIds))
            put("dosingAndSafety", ans.dosingAndSafety ?: JSONObject.NULL)
            put("dosingAndSafetySourceIds", JSONArray(ans.dosingAndSafetySourceIds))
            put("clinicalPearls", JSONArray().apply {
                ans.clinicalPearls.forEach { cp ->
                    put(JSONObject().apply {
                        put("text", cp.text)
                        put("sourceIds", JSONArray(cp.sourceIds))
                    })
                }
            })
            put("conflictsOrUncertainty", ans.conflictsOrUncertainty)
            put("conflictsSourceIds", JSONArray(ans.conflictsSourceIds))
            put("confidence", ans.confidence.name)
            put("confidenceReason", ans.confidenceReason)
            put("followUpQuestions", JSONArray(ans.followUpQuestions))
            put("insufficientEvidence", ans.insufficientEvidence)
            put("comparisonOptionAName", ans.comparisonOptionAName ?: JSONObject.NULL)
            put("comparisonOptionBName", ans.comparisonOptionBName ?: JSONObject.NULL)
            put("comparisonRows", JSONArray().apply {
                ans.comparisonRows.forEach { r ->
                    put(JSONObject().apply {
                        put("dimension", r.dimension)
                        put("optionA", r.optionA)
                        put("optionB", r.optionB)
                        put("sourceIds", JSONArray(r.sourceIds))
                    })
                }
            })
            put("interactionFindings", JSONArray().apply {
                ans.interactionFindings.forEach { f ->
                    put(JSONObject().apply {
                        put("drugPair", f.drugPair)
                        put("severity", f.severity)
                        put("summary", f.summary)
                        put("management", f.management)
                        put("sourceIds", JSONArray(f.sourceIds))
                    })
                }
            })
            ans.drugCard?.let { dc ->
                put("drugCard", JSONObject().apply {
                    put("drugName", dc.drugName)
                    put("drugClass", dc.drugClass)
                    put("mechanism", dc.mechanism)
                    put("indications", dc.indications)
                    put("adultDosing", dc.adultDosing)
                    put("paediatricDosing", dc.paediatricDosing)
                    put("renalAdjustment", dc.renalAdjustment)
                    put("hepaticAdjustment", dc.hepaticAdjustment)
                    put("contraindications", dc.contraindications)
                    put("keyInteractions", dc.keyInteractions)
                    put("pregnancyLactation", dc.pregnancyLactation)
                    put("monitoring", dc.monitoring)
                    put("boxedWarnings", dc.boxedWarnings)
                    put("indianBrandsAndNlem", dc.indianBrandsAndNlem)
                    put("sourceIds", JSONArray(dc.sourceIds))
                })
            }
            ans.quizQuestion?.let { q ->
                put("quizQuestion", JSONObject().apply {
                    put("question", q.question)
                    put("options", JSONArray(q.options))
                    put("correctOptionIndex", q.correctOptionIndex)
                    put("explanation", q.explanation)
                    put("sourceIds", JSONArray(q.sourceIds))
                })
            }
        })

        // Validation Report
        val vr = record.validationReport
        root.put("validationReport", JSONObject().apply {
            put("totalClaims", vr.totalClaims)
            put("keptClaims", vr.keptClaims)
            put("strippedClaims", vr.strippedClaims)
            put("retriedOnce", vr.retriedOnce)
            put("invalidSourceIdsFound", JSONArray(vr.invalidSourceIdsFound))
            put("citationIntegrityPercent", vr.citationIntegrityPercent)
            put("guidelineSourceCount", vr.guidelineSourceCount)
            put("metaOrRctCount", vr.metaOrRctCount)
            put("regulatoryLabelCount", vr.regulatoryLabelCount)
            put("clinicalTrialCount", vr.clinicalTrialCount)
            put("preprintCount", vr.preprintCount)
            put("checks", JSONArray().apply {
                vr.checks.forEach { c ->
                    put(JSONObject().apply {
                        put("label", c.label)
                        put("passed", c.passed)
                        put("detail", c.detail)
                    })
                }
            })
        })

        return root.toString()
    }

    fun decode(jsonStr: String, fromCache: Boolean = true): ClinicalAnswerRecord? {
        return try {
            val root = JSONObject(jsonStr)
            val aObj = root.getJSONObject("analysis")
            val analysis = QueryAnalysis(
                questionType = aObj.optString("questionType", "general"),
                englishQuery = aObj.optString("englishQuery"),
                originalLanguage = aObj.optString("originalLanguage", "English"),
                pico = PicoElements(
                    population = aObj.optString("picoP"),
                    intervention = aObj.optString("picoI"),
                    comparator = aObj.optString("picoC"),
                    outcome = aObj.optString("picoO")
                ),
                searchQueries = arrToStrings(aObj.optJSONArray("searchQueries")),
                needsIndiaContext = aObj.optBoolean("needsIndiaContext", true),
                drugNames = arrToStrings(aObj.optJSONArray("drugNames")),
                isRedFlagEmergency = aObj.optBoolean("isRedFlagEmergency", false),
                isHarmfulRequest = aObj.optBoolean("isHarmfulRequest", false),
                redFlagReason = aObj.optString("redFlagReason"),
                refusalReason = aObj.optString("refusalReason")
            )

            val sourcesArr = root.optJSONArray("sources") ?: JSONArray()
            val sources = (0 until sourcesArr.length()).mapNotNull { i ->
                val s = sourcesArr.optJSONObject(i) ?: return@mapNotNull null
                RetrievedSource(
                    id = s.optString("id"),
                    displayIndex = s.optInt("displayIndex"),
                    sourceType = enumOrDefault(s.optString("sourceType"), SourceType.PUBMED),
                    title = s.optString("title"),
                    authors = s.optString("authors"),
                    journal = s.optString("journal"),
                    year = if (s.isNull("year")) null else s.optInt("year"),
                    pmid = s.optStringOrNull("pmid"),
                    doi = s.optStringOrNull("doi"),
                    nctId = s.optStringOrNull("nctId"),
                    url = s.optString("url"),
                    abstractText = s.optString("abstractText"),
                    evidenceLevel = enumOrDefault(s.optString("evidenceLevel"), EvidenceLevel.OTHER),
                    isPreprint = s.optBoolean("isPreprint", false),
                    relevanceScore = s.optDouble("relevanceScore", 0.0),
                    supportingSnippet = s.optString("supportingSnippet")
                )
            }

            val stArr = root.optJSONArray("sourceStatuses") ?: JSONArray()
            val statuses = (0 until stArr.length()).mapNotNull { i ->
                val st = stArr.optJSONObject(i) ?: return@mapNotNull null
                val type = enumOrDefault(st.optString("sourceType"), SourceType.PUBMED)
                val outcome = when (st.optString("status")) {
                    "SUCCESS" -> SourceOutcome.Success(st.optInt("count"))
                    "FAILED" -> SourceOutcome.Failed(st.optString("reason"))
                    "TIMED_OUT" -> SourceOutcome.TimedOut
                    else -> SourceOutcome.Skipped
                }
                SourceStatusEntry(type, outcome)
            }

            val ansObj = root.getJSONObject("answer")
            val kpArr = ansObj.optJSONArray("keyPoints") ?: JSONArray()
            val keyPoints = (0 until kpArr.length()).mapNotNull { i ->
                val k = kpArr.optJSONObject(i) ?: return@mapNotNull null
                CitedPoint(k.optString("text"), arrToStrings(k.optJSONArray("sourceIds")))
            }

            val compArr = ansObj.optJSONArray("comparisonRows") ?: JSONArray()
            val compRows = (0 until compArr.length()).mapNotNull { i ->
                val c = compArr.optJSONObject(i) ?: return@mapNotNull null
                ComparisonRow(
                    dimension = c.optString("dimension"),
                    optionA = c.optString("optionA"),
                    optionB = c.optString("optionB"),
                    sourceIds = arrToStrings(c.optJSONArray("sourceIds"))
                )
            }

            val intArr = ansObj.optJSONArray("interactionFindings") ?: JSONArray()
            val interactions = (0 until intArr.length()).mapNotNull { i ->
                val item = intArr.optJSONObject(i) ?: return@mapNotNull null
                InteractionFinding(
                    drugPair = item.optString("drugPair"),
                    severity = item.optString("severity"),
                    summary = item.optString("summary"),
                    management = item.optString("management"),
                    sourceIds = arrToStrings(item.optJSONArray("sourceIds"))
                )
            }

            val dcObj = ansObj.optJSONObject("drugCard")
            val drugCard = dcObj?.let { dc ->
                StructuredDrugCard(
                    drugName = dc.optString("drugName"),
                    drugClass = dc.optString("drugClass"),
                    mechanism = dc.optString("mechanism"),
                    indications = dc.optString("indications"),
                    adultDosing = dc.optString("adultDosing"),
                    paediatricDosing = dc.optString("paediatricDosing"),
                    renalAdjustment = dc.optString("renalAdjustment"),
                    hepaticAdjustment = dc.optString("hepaticAdjustment"),
                    contraindications = dc.optString("contraindications"),
                    keyInteractions = dc.optString("keyInteractions"),
                    pregnancyLactation = dc.optString("pregnancyLactation"),
                    monitoring = dc.optString("monitoring"),
                    boxedWarnings = dc.optString("boxedWarnings"),
                    indianBrandsAndNlem = dc.optString("indianBrandsAndNlem"),
                    sourceIds = arrToStrings(dc.optJSONArray("sourceIds"))
                )
            }

            val cpArr = ansObj.optJSONArray("clinicalPearls") ?: JSONArray()
            val clinicalPearls = (0 until cpArr.length()).mapNotNull { i ->
                val c = cpArr.optJSONObject(i) ?: return@mapNotNull null
                CitedPoint(c.optString("text"), arrToStrings(c.optJSONArray("sourceIds")))
            }

            val qObj = ansObj.optJSONObject("quizQuestion")
            val quizQuestion = qObj?.let { q ->
                val opts = arrToStrings(q.optJSONArray("options"))
                val qText = q.optString("question")
                if (qText.isNotBlank() && opts.size >= 2) {
                    ClinicalQuizQuestion(
                        question = qText,
                        options = opts,
                        correctOptionIndex = q.optInt("correctOptionIndex", 0).coerceIn(0, opts.lastIndex),
                        explanation = q.optString("explanation"),
                        sourceIds = arrToStrings(q.optJSONArray("sourceIds"))
                    )
                } else null
            }

            val answer = SynthesizedAnswer(
                bottomLine = ansObj.optString("bottomLine"),
                bottomLineSourceIds = arrToStrings(ansObj.optJSONArray("bottomLineSourceIds")),
                keyPoints = keyPoints,
                evidenceSummary = ansObj.optString("evidenceSummary"),
                evidenceSummarySourceIds = arrToStrings(ansObj.optJSONArray("evidenceSummarySourceIds")),
                indiaContext = ansObj.optStringOrNull("indiaContext"),
                indiaContextSourceIds = arrToStrings(ansObj.optJSONArray("indiaContextSourceIds")),
                dosingAndSafety = ansObj.optStringOrNull("dosingAndSafety"),
                dosingAndSafetySourceIds = arrToStrings(ansObj.optJSONArray("dosingAndSafetySourceIds")),
                clinicalPearls = clinicalPearls,
                conflictsOrUncertainty = ansObj.optString("conflictsOrUncertainty"),
                conflictsSourceIds = arrToStrings(ansObj.optJSONArray("conflictsSourceIds")),
                confidence = enumOrDefault(ansObj.optString("confidence"), ConfidenceLevel.MODERATE),
                confidenceReason = ansObj.optString("confidenceReason"),
                followUpQuestions = arrToStrings(ansObj.optJSONArray("followUpQuestions")),
                insufficientEvidence = ansObj.optBoolean("insufficientEvidence", false),
                drugCard = drugCard,
                comparisonOptionAName = ansObj.optStringOrNull("comparisonOptionAName"),
                comparisonOptionBName = ansObj.optStringOrNull("comparisonOptionBName"),
                comparisonRows = compRows,
                interactionFindings = interactions,
                quizQuestion = quizQuestion
            )

            val vrObj = root.optJSONObject("validationReport")
            val validationReport = if (vrObj != null) {
                val total = vrObj.optInt("totalClaims")
                val kept = vrObj.optInt("keptClaims")
                val checksArr = vrObj.optJSONArray("checks") ?: JSONArray()
                val checks = (0 until checksArr.length()).mapNotNull { i ->
                    val ch = checksArr.optJSONObject(i) ?: return@mapNotNull null
                    val lbl = ch.optString("label")
                    if (lbl.isNotBlank()) {
                        ValidationCheckItem(
                            label = lbl,
                            passed = ch.optBoolean("passed", false),
                            detail = ch.optString("detail")
                        )
                    } else null
                }
                ValidationReport(
                    totalClaims = total,
                    keptClaims = kept,
                    strippedClaims = vrObj.optInt("strippedClaims"),
                    retriedOnce = vrObj.optBoolean("retriedOnce"),
                    invalidSourceIdsFound = arrToStrings(vrObj.optJSONArray("invalidSourceIdsFound")),
                    citationIntegrityPercent = vrObj.optInt("citationIntegrityPercent", if (total > 0) (kept * 100) / total else 100),
                    guidelineSourceCount = vrObj.optInt("guidelineSourceCount", 0),
                    metaOrRctCount = vrObj.optInt("metaOrRctCount", 0),
                    regulatoryLabelCount = vrObj.optInt("regulatoryLabelCount", 0),
                    clinicalTrialCount = vrObj.optInt("clinicalTrialCount", 0),
                    preprintCount = vrObj.optInt("preprintCount", 0),
                    checks = checks
                )
            } else {
                ValidationReport(0, 0, 0, false)
            }

            ClinicalAnswerRecord(
                id = root.getString("id"),
                query = root.getString("query"),
                mode = enumOrDefault(root.optString("mode"), QueryMode.ASK),
                specialty = enumOrDefault(root.optString("specialty"), ClinicalSpecialty.ALL),
                searchedAtEpochMs = root.optLong("searchedAtEpochMs"),
                analysis = analysis,
                sources = sources,
                sourceStatuses = statuses,
                answer = answer,
                validationReport = validationReport,
                translatedHindi = root.optStringOrNull("translatedHindi"),
                translatedGujarati = root.optStringOrNull("translatedGujarati"),
                isSaved = root.optBoolean("isSaved", false),
                feedback = enumOrDefault(root.optString("feedback"), FeedbackVote.NONE),
                fromCache = fromCache,
                modelUsed = root.optString("modelUsed")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun arrToStrings(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() && it != "null" }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T {
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
