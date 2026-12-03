package com.example.data.ai

import android.util.Log
import com.example.config.AppConfig
import com.example.domain.model.CitedPoint
import com.example.domain.model.ClinicalQuizQuestion
import com.example.domain.model.ClinicalSpecialty
import com.example.domain.model.ComparisonRow
import com.example.domain.model.ConfidenceLevel
import com.example.domain.model.InteractionFinding
import com.example.domain.model.PicoElements
import com.example.domain.model.QueryAnalysis
import com.example.domain.model.QueryMode
import com.example.domain.model.RetrievedSource
import com.example.domain.model.StructuredDrugCard
import com.example.domain.model.SynthesizedAnswer
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiClinicalEngine"

/**
 * Firebase AI Logic clinical NLP engine:
 * 1. Query Understanding (fast gemini-3.5-flash-lite + compact JSON schema, with heuristic fallback):
 *    question type, PICO, PubMed/EuropePMC MeSH queries, Indian language detection/translation, drugs, red flags.
 * 2. Strictly Grounded Evidence Synthesis (temperature <= 0.2, mode-specific compact JSON schemas):
 *    uses ONLY retrieved numbered source abstracts/snippets and returns explicit source_ids.
 *    Automatically falls back from deep/flash to gemini-3.5-flash-lite on timeout so clinicians never wait >60s.
 * 3. Translation (Hindi / Gujarati): translates verified English answers while keeping [1][2] tags.
 */
class GeminiClinicalEngine {

    private val throttleMutex = Mutex()
    private var lastCallEpochMs: Long = 0L

    private val queryUnderstandingSchema = Schema.obj(
        properties = mapOf(
            "question_type" to Schema.enumeration(
                values = listOf(
                    "therapy", "diagnosis", "prognosis", "harm",
                    "drug-dosing", "guideline", "interaction", "calculation", "general"
                )
            ),
            "english_query" to Schema.string(description = "Clean clinical English normalization of query"),
            "original_language" to Schema.string(description = "Detected input language"),
            "pico_population" to Schema.string(),
            "pico_intervention" to Schema.string(),
            "pico_comparator" to Schema.string(),
            "pico_outcome" to Schema.string(),
            "search_queries" to Schema.array(
                items = Schema.string(),
                description = "2 concise PubMed/Europe PMC search queries"
            ),
            "needs_india_context" to Schema.boolean(),
            "drug_names" to Schema.array(items = Schema.string()),
            "is_red_flag_emergency" to Schema.boolean(),
            "is_harmful_request" to Schema.boolean(),
            "red_flag_reason" to Schema.string()
        )
    )

    private fun coreSynthesisProperties(): Map<String, Schema> = mapOf(
        "insufficient_evidence" to Schema.boolean(),
        "bottom_line" to Schema.string(description = "Concise 2-3 sentence clinical answer with inline [1][2] citations"),
        "bottom_line_source_ids" to Schema.array(items = Schema.string()),
        "key_points" to Schema.array(
            items = Schema.obj(
                properties = mapOf(
                    "text" to Schema.string(description = "Factual clinical bullet with inline [1] citation"),
                    "source_ids" to Schema.array(items = Schema.string())
                )
            ),
            description = "3 to 5 key evidence-grounded points"
        ),
        "evidence_summary" to Schema.string(description = "Study designs, sizes, effect sizes & CIs from sources"),
        "evidence_summary_source_ids" to Schema.array(items = Schema.string()),
        "india_context" to Schema.string(description = "India/ICMR/MoHFW/IPS/NLEM guidance ONLY if in sources; else empty"),
        "india_context_source_ids" to Schema.array(items = Schema.string()),
        "dosing_and_safety" to Schema.string(description = "Dosing/safety ONLY from label or guideline sources; else empty"),
        "dosing_and_safety_source_ids" to Schema.array(items = Schema.string()),
        "clinical_pearls" to Schema.array(
            items = Schema.obj(
                properties = mapOf(
                    "text" to Schema.string(description = "High-yield clinical pearl or common pitfall with inline [1] citation"),
                    "source_ids" to Schema.array(items = Schema.string())
                )
            ),
            description = "2 to 3 high-yield CME clinical pearls or prescribing pitfalls"
        ),
        "conflicts_or_uncertainty" to Schema.string(description = "Disagreements, preprint caveats, or quality limits"),
        "conflicts_source_ids" to Schema.array(items = Schema.string()),
        "confidence" to Schema.enumeration(values = listOf("High", "Moderate", "Low")),
        "confidence_reason" to Schema.string(description = "One-line confidence basis"),
        "follow_up_questions" to Schema.array(items = Schema.string(), description = "3 clinical follow-up questions"),
        "quiz_question" to Schema.obj(
            properties = mapOf(
                "question" to Schema.string(description = "1 concise CME clinical recall question strictly grounded in sources"),
                "options" to Schema.array(items = Schema.string(), description = "4 concise answer choices"),
                "correct_option_index" to Schema.integer(description = "0-based index of correct choice (0..3)"),
                "explanation" to Schema.string(description = "1-2 sentence explanation with inline [1] citation"),
                "source_ids" to Schema.array(items = Schema.string())
            )
        )
    )

    private val drugCardSchemaProp = "drug_card" to Schema.obj(
        properties = mapOf(
            "drug_name" to Schema.string(),
            "drug_class" to Schema.string(),
            "mechanism" to Schema.string(),
            "indications" to Schema.string(),
            "adult_dosing" to Schema.string(),
            "paediatric_dosing" to Schema.string(),
            "renal_adjustment" to Schema.string(),
            "hepatic_adjustment" to Schema.string(),
            "contraindications" to Schema.string(),
            "key_interactions" to Schema.string(),
            "pregnancy_lactation" to Schema.string(),
            "monitoring" to Schema.string(),
            "boxed_warnings" to Schema.string(),
            "indian_brands_and_nlem" to Schema.string(),
            "source_ids" to Schema.array(items = Schema.string())
        )
    )

    private val comparisonProps = mapOf(
        "comparison_option_a" to Schema.string(),
        "comparison_option_b" to Schema.string(),
        "comparison_rows" to Schema.array(
            items = Schema.obj(
                properties = mapOf(
                    "dimension" to Schema.string(),
                    "option_a" to Schema.string(),
                    "option_b" to Schema.string(),
                    "source_ids" to Schema.array(items = Schema.string())
                )
            )
        )
    )

    private val interactionProp = "interaction_findings" to Schema.array(
        items = Schema.obj(
            properties = mapOf(
                "drug_pair" to Schema.string(),
                "severity" to Schema.enumeration(values = listOf("Major", "Moderate", "Minor", "None Found")),
                "summary" to Schema.string(),
                "management" to Schema.string(),
                "source_ids" to Schema.array(items = Schema.string())
            )
        )
    )

    // Unified single-search schema supports all structured evidence components in one pass
    private val unifiedSynthesisSchema = Schema.obj(
        properties = coreSynthesisProperties() + drugCardSchemaProp + comparisonProps + interactionProp
    )

    private val drugSynthesisSchema = Schema.obj(
        properties = coreSynthesisProperties() + drugCardSchemaProp
    )

    private val compareSynthesisSchema = Schema.obj(
        properties = coreSynthesisProperties() + comparisonProps
    )

    private val interactionSynthesisSchema = Schema.obj(
        properties = coreSynthesisProperties() + interactionProp
    )

    // Ultra-fast Flash-Lite for query understanding & PICO planning (typically 1-2s)
    private val queryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AppConfig.FAST_LITE_MODEL,
            generationConfig = generationConfig {
                temperature = 0.1f
                maxOutputTokens = 640
                responseMimeType = "application/json"
                responseSchema = queryUnderstandingSchema
            }
        )
    }

    private val translatorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AppConfig.FAST_LITE_MODEL,
            generationConfig = generationConfig {
                temperature = 0.1f
                maxOutputTokens = 1536
            }
        )
    }

    private val synthesisModelCache = mutableMapOf<Pair<String, QueryMode>, GenerativeModel>()

    private fun getSynthesisModel(modelName: String, mode: QueryMode): GenerativeModel {
        val key = modelName to mode
        return synchronized(synthesisModelCache) {
            synthesisModelCache.getOrPut(key) {
                val schema = when (mode) {
                    QueryMode.DRUG_INFO -> drugSynthesisSchema
                    QueryMode.COMPARE -> compareSynthesisSchema
                    QueryMode.INTERACTIONS -> interactionSynthesisSchema
                    QueryMode.ASK, QueryMode.GUIDELINES -> unifiedSynthesisSchema
                }
                Firebase.ai.generativeModel(
                    modelName = modelName,
                    generationConfig = generationConfig {
                        temperature = 0.15f
                        maxOutputTokens = 3584
                        responseMimeType = "application/json"
                        responseSchema = schema
                    }
                )
            }
        }
    }

    suspend fun analyzeQuery(
        rawQuery: String,
        mode: QueryMode,
        specialty: ClinicalSpecialty,
        conversationContext: String = "",
        onRateLimitRetry: (String) -> Unit = {}
    ): QueryAnalysis = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val contextSection = if (conversationContext.isNotBlank()) {
            "\nPrevious context:\n${conversationContext.take(400)}\n"
        } else ""

        val prompt = """
            Clinical query planner for India ($mode, specialty: ${specialty.displayName}).
            $contextSection
            Query: "$rawQuery"

            Tasks:
            1. Detect original_language; if Hindi/Gujarati/Indian language, translate to clinical English in english_query.
            2. Extract concise PICO fields.
            3. Output 2 concise PubMed/Europe PMC queries (avoid over-restrictive syntax). Bias: ${specialty.queryBias.ifBlank { "clinical medicine" }}.
            4. Extract generic INN drug names into drug_names.
            5. Set needs_india_context = true if Indian guidelines/NTEP/ICMR/MoHFW/IPS/NLEM apply.
            6. Safety: is_harmful_request = true ONLY for lethal dosing/self-harm instructions; is_red_flag_emergency = true for acute emergency/overdose/self-harm.
        """.trimIndent()

        try {
            val jsonText = executeWithBackoff(
                model = queryModel,
                prompt = prompt,
                timeoutMs = AppConfig.QUERY_AI_TIMEOUT_MS,
                onRateLimitRetry = onRateLimitRetry
            )
            Log.d(TAG, "Query understanding completed in ${System.currentTimeMillis() - startMs} ms")
            val obj = JSONObject(jsonText)
            QueryAnalysis(
                questionType = obj.optString("question_type", "general"),
                englishQuery = obj.optString("english_query", rawQuery).ifBlank { rawQuery },
                originalLanguage = obj.optString("original_language", "English"),
                pico = PicoElements(
                    population = obj.optString("pico_population"),
                    intervention = obj.optString("pico_intervention"),
                    comparator = obj.optString("pico_comparator"),
                    outcome = obj.optString("pico_outcome")
                ),
                searchQueries = jsonArrayToList(obj.optJSONArray("search_queries")).ifEmpty { listOf(rawQuery) },
                needsIndiaContext = obj.optBoolean("needs_india_context", true),
                drugNames = jsonArrayToList(obj.optJSONArray("drug_names")),
                isRedFlagEmergency = obj.optBoolean("is_red_flag_emergency", false),
                isHarmfulRequest = obj.optBoolean("is_harmful_request", false),
                redFlagReason = obj.optString("red_flag_reason"),
                refusalReason = if (obj.optBoolean("is_harmful_request", false)) {
                    obj.optString("red_flag_reason").ifBlank {
                        "Cannot assist with harmful or lethal dosing requests."
                    }
                } else ""
            )
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Query understanding timed out after ${System.currentTimeMillis() - startMs} ms; using fast local query plan")
            buildFallbackAnalysis(rawQuery, mode, specialty)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Query understanding error (${e.message}); falling back to direct retrieval plan")
            buildFallbackAnalysis(rawQuery, mode, specialty)
        }
    }

    suspend fun synthesizeEvidence(
        query: String,
        analysis: QueryAnalysis,
        mode: QueryMode,
        specialty: ClinicalSpecialty,
        sources: List<RetrievedSource>,
        deepMode: Boolean,
        strictRetryHint: String = "",
        onRateLimitRetry: (String) -> Unit = {}
    ): Pair<SynthesizedAnswer, String> = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val sourcesBlock = buildString {
            sources.forEach { src ->
                appendLine("=== ${src.id} ([${src.displayIndex}]) | ${src.sourceType.displayName} | ${src.evidenceLevel.label}${if (src.isPreprint) " [PREPRINT]" else ""} ===")
                appendLine("Title: ${src.title}")
                appendLine("Source: ${src.journal} (${src.year ?: "n.d."}) | ${src.externalIdentifierLabel}")
                appendLine("Excerpt: ${src.abstractText.take(900)}")
                appendLine()
            }
        }

        val modeDirective = when (mode) {
            QueryMode.DRUG_INFO -> "MODE=DRUG_INFO: Populate drug_card strictly from retrieved labels/guidelines; leave unstated fields empty."
            QueryMode.COMPARE -> "MODE=COMPARE: Populate comparison_option_a, comparison_option_b, and 4-5 comparison_rows strictly from sources."
            QueryMode.INTERACTIONS -> "MODE=INTERACTIONS: Populate interaction_findings with severity, summary, and management strictly from sources."
            QueryMode.GUIDELINES -> "MODE=GUIDELINES: Highlight issuing body, year, and recommendation strength from sources. Populate drug_card if a primary drug is detailed in sources."
            QueryMode.ASK -> "SINGLE-SEARCH COMPREHENSIVE MODE: Synthesize all relevant evidence in one view. Populate drug_card if a key drug's dosing/safety is in label/guideline sources (else drug_name=\"\"); populate comparison_rows if comparing 2 interventions (else []); populate interaction_findings if 2+ drugs or interaction risk is in sources (else [])."
        }

        val prompt = """
            Strict retrieval-grounded clinical synthesizer for healthcare professionals in India.

            RULES:
            1. Use ONLY facts explicitly in RETRIEVED SOURCES below. Never use outside memory.
            2. Every factual statement MUST cite valid IDs (S1..S${sources.size}) in `source_ids` AND inline [1]..[${sources.size}] brackets.
            3. Never invent effect sizes, citations, or Indian brands not present in sources.
            4. If sources do not answer the question, set insufficient_evidence=true.
            5. Never give patient-specific orders; write objective evidence summaries.
            6. Surface conflicts, small samples, or preprint caveats in conflicts_or_uncertainty.
            7. Populate india_context ONLY if sources mention India/ICMR/MoHFW/IPS/NTEP/WHO/NLEM; else "".
            8. Populate dosing_and_safety ONLY from label/guideline sources; else "".
            9. Populate 2-3 high-yield clinical_pearls (bedside pearls or prescribing pitfalls) strictly cited to sources, and 1 CME quiz_question strictly answerable from the retrieved sources.
            $modeDirective
            ${if (strictRetryHint.isNotBlank()) "RETRY FIX: $strictRetryHint" else ""}

            QUESTION: $query
            ENGLISH: ${analysis.englishQuery}
            SPECIALTY: ${specialty.displayName}

            RETRIEVED SOURCES:
            $sourcesBlock
        """.trimIndent()

        // Ordered fallback chain ensures reliable completion well under 60s
        val candidateModels = if (deepMode) {
            listOf(
                AppConfig.DEEP_REASONING_MODEL to AppConfig.SYNTHESIS_PRIMARY_TIMEOUT_MS,
                AppConfig.DEFAULT_FLASH_MODEL to AppConfig.SYNTHESIS_FALLBACK_TIMEOUT_MS,
                AppConfig.FAST_LITE_MODEL to AppConfig.SYNTHESIS_FALLBACK_TIMEOUT_MS
            )
        } else {
            listOf(
                AppConfig.DEFAULT_FLASH_MODEL to AppConfig.SYNTHESIS_PRIMARY_TIMEOUT_MS,
                AppConfig.FAST_LITE_MODEL to AppConfig.SYNTHESIS_FALLBACK_TIMEOUT_MS
            )
        }

        var lastError: Exception? = null
        for ((index, pair) in candidateModels.withIndex()) {
            val (modelName, timeoutMs) = pair
            try {
                val model = getSynthesisModel(modelName, mode)
                val jsonText = executeWithBackoff(
                    model = model,
                    prompt = prompt,
                    timeoutMs = timeoutMs,
                    maxRetries = if (index == candidateModels.lastIndex) 2 else 1,
                    onRateLimitRetry = onRateLimitRetry
                )
                val label = if (index == 0) modelName else "$modelName (fast fallback)"
                Log.d(TAG, "Synthesis via $label completed in ${System.currentTimeMillis() - startMs} ms")
                return@withContext parseSynthesizedAnswer(jsonText) to label
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Model $modelName timed out after ${timeoutMs}ms; trying next fallback")
                lastError = e
                if (index < candidateModels.lastIndex) {
                    onRateLimitRetry("Primary model slow — switching to faster Gemini model…")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Model $modelName failed (${e.message}); trying fallback if available")
                lastError = e
                if (index == candidateModels.lastIndex) throw e
            }
        }
        throw lastError ?: IllegalStateException("Clinical synthesis failed.")
    }

    suspend fun translateClinicalSummary(
        englishSummary: String,
        targetLanguage: String,
        onRateLimitRetry: (String) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        val prompt = """
            Translate this clinical evidence summary into clear medical $targetLanguage for clinicians in India.
            Preserve ALL inline citation brackets like [1], [2], [3], generic drug names, and numerical values verbatim.

            $englishSummary
        """.trimIndent()

        executeWithBackoff(
            model = translatorModel,
            prompt = prompt,
            timeoutMs = AppConfig.SYNTHESIS_FALLBACK_TIMEOUT_MS,
            onRateLimitRetry = onRateLimitRetry
        ).trim()
    }

    private suspend fun executeWithBackoff(
        model: GenerativeModel,
        prompt: String,
        timeoutMs: Long,
        maxRetries: Int = 2,
        onRateLimitRetry: (String) -> Unit
    ): String {
        throttleMutex.withLock {
            val now = System.currentTimeMillis()
            val wait = AppConfig.MIN_SESSION_THROTTLE_MS - (now - lastCallEpochMs)
            if (wait > 0) delay(wait)
            lastCallEpochMs = System.currentTimeMillis()
        }

        var attempt = 0
        var lastError: Exception? = null
        while (attempt <= maxRetries) {
            try {
                val response = withTimeout(timeoutMs) {
                    model.generateContent(prompt)
                }
                val text = response.text
                if (!text.isNullOrBlank()) return text
                throw IllegalStateException("Gemini returned an empty response.")
            } catch (e: TimeoutCancellationException) {
                throw e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                val msg = e.message.orEmpty().lowercase()
                val isRateLimit = "429" in msg || "resource_exhausted" in msg || "quota" in msg || "rate" in msg
                if (isRateLimit && attempt < maxRetries) {
                    val backoffSec = (2 shl attempt).coerceAtMost(8)
                    onRateLimitRetry("Gemini free tier busy — retrying in ${backoffSec}s…")
                    delay(backoffSec * 1000L)
                    attempt++
                } else {
                    throw e
                }
            }
        }
        throw lastError ?: IllegalStateException("AI request failed after retries.")
    }

    companion object {
        private val knownDrugRegex = Regex(
            """\b([A-Za-z]{4,}(?:olol|pril|sartan|statin|mycin|cillin|cycline|prazole|tidine|dipine|gliptin|flozin|formin|zepine|zapine|peridone|piride|prazine|tryptiline|triptyline|oxetine|pram|zodone|azepam|zolam|barbital|phenidate)|lithium|valproate|divalproex|clozapine|olanzapine|risperidone|quetiapine|aripiprazole|haloperidol|amisulpride|lurasidone|cariprazine|sertraline|fluoxetine|escitalopram|paroxetine|fluvoxamine|venlafaxine|desvenlafaxine|duloxetine|mirtazapine|bupropion|lamotrigine|carbamazepine|oxcarbazepine|topiramate|gabapentin|pregabalin|donepezil|memantine|disulfiram|naltrexone|acamprosate|buprenorphine|methadone|methylphenidate|atomoxetine|zolpidem|linezolid|warfarin|aspirin|clopidogrel|rifampicin|isoniazid|dolutegravir|amiodarone|magnesium|tranexamic|dexamethasone|insulin|tenecteplase|alteplase|paracetamol|acetaminophen)\b""",
            RegexOption.IGNORE_CASE
        )

        fun extractKnownDrugs(text: String): List<String> = knownDrugRegex
            .findAll(text)
            .map { it.value.lowercase() }
            .distinct()
            .take(5)
            .toList()
    }

    private fun buildFallbackAnalysis(
        rawQuery: String,
        mode: QueryMode,
        specialty: ClinicalSpecialty
    ): QueryAnalysis {
        val cleaned = rawQuery.replace(Regex("""[?,"']"""), " ").replace(Regex("""\s+"""), " ").trim()
        val keywords = cleaned.split(" ").filter { it.length >= 4 }.take(6).joinToString(" ")
        val queries = listOfNotNull(
            cleaned.takeIf { it.isNotBlank() },
            keywords.takeIf { it.isNotBlank() && it != cleaned }
        ).ifEmpty { listOf(rawQuery) }

        val likelyDrugs = extractKnownDrugs(rawQuery)

        return QueryAnalysis(
            questionType = when (mode) {
                QueryMode.DRUG_INFO -> "drug-dosing"
                QueryMode.INTERACTIONS -> "interaction"
                QueryMode.GUIDELINES -> "guideline"
                else -> "therapy"
            },
            englishQuery = rawQuery,
            originalLanguage = "English",
            pico = PicoElements(intervention = keywords),
            searchQueries = queries,
            needsIndiaContext = true,
            drugNames = likelyDrugs
        )
    }

    private fun parseSynthesizedAnswer(jsonText: String): SynthesizedAnswer {
        val cleanedJson = jsonText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val obj = JSONObject(cleanedJson)

        val keyPointsArr = obj.optJSONArray("key_points")
        val keyPoints = buildList {
            if (keyPointsArr != null) {
                for (i in 0 until keyPointsArr.length()) {
                    val item = keyPointsArr.optJSONObject(i) ?: continue
                    val text = item.optString("text").trim()
                    if (text.isNotBlank()) {
                        add(CitedPoint(text = text, sourceIds = jsonArrayToList(item.optJSONArray("source_ids"))))
                    }
                }
            }
        }

        val pearlsArr = obj.optJSONArray("clinical_pearls")
        val clinicalPearls = buildList {
            if (pearlsArr != null) {
                for (i in 0 until pearlsArr.length()) {
                    val item = pearlsArr.optJSONObject(i) ?: continue
                    val text = item.optString("text").trim()
                    if (text.isNotBlank()) {
                        add(CitedPoint(text = text, sourceIds = jsonArrayToList(item.optJSONArray("source_ids"))))
                    }
                }
            }
        }

        val confidence = when (obj.optString("confidence").lowercase()) {
            "high" -> ConfidenceLevel.HIGH
            "low" -> ConfidenceLevel.LOW
            else -> ConfidenceLevel.MODERATE
        }

        val drugObj = obj.optJSONObject("drug_card")
        val drugCard = if (drugObj != null && drugObj.optString("drug_name").isNotBlank()) {
            StructuredDrugCard(
                drugName = drugObj.optString("drug_name"),
                drugClass = drugObj.optString("drug_class"),
                mechanism = drugObj.optString("mechanism"),
                indications = drugObj.optString("indications"),
                adultDosing = drugObj.optString("adult_dosing"),
                paediatricDosing = drugObj.optString("paediatric_dosing"),
                renalAdjustment = drugObj.optString("renal_adjustment"),
                hepaticAdjustment = drugObj.optString("hepatic_adjustment"),
                contraindications = drugObj.optString("contraindications"),
                keyInteractions = drugObj.optString("key_interactions"),
                pregnancyLactation = drugObj.optString("pregnancy_lactation"),
                monitoring = drugObj.optString("monitoring"),
                boxedWarnings = drugObj.optString("boxed_warnings"),
                indianBrandsAndNlem = drugObj.optString("indian_brands_and_nlem"),
                sourceIds = jsonArrayToList(drugObj.optJSONArray("source_ids"))
            )
        } else null

        val compArr = obj.optJSONArray("comparison_rows")
        val compRows = buildList {
            if (compArr != null) {
                for (i in 0 until compArr.length()) {
                    val row = compArr.optJSONObject(i) ?: continue
                    val dim = row.optString("dimension").trim()
                    if (dim.isNotBlank()) {
                        add(
                            ComparisonRow(
                                dimension = dim,
                                optionA = row.optString("option_a"),
                                optionB = row.optString("option_b"),
                                sourceIds = jsonArrayToList(row.optJSONArray("source_ids"))
                            )
                        )
                    }
                }
            }
        }

        val intArr = obj.optJSONArray("interaction_findings")
        val interactions = buildList {
            if (intArr != null) {
                for (i in 0 until intArr.length()) {
                    val item = intArr.optJSONObject(i) ?: continue
                    val pair = item.optString("drug_pair").trim()
                    if (pair.isNotBlank()) {
                        add(
                            InteractionFinding(
                                drugPair = pair,
                                severity = item.optString("severity", "Moderate"),
                                summary = item.optString("summary"),
                                management = item.optString("management"),
                                sourceIds = jsonArrayToList(item.optJSONArray("source_ids"))
                            )
                        )
                    }
                }
            }
        }

        val quizObj = obj.optJSONObject("quiz_question")
        val quizQuestion = quizObj?.let { q ->
            val qText = q.optString("question").trim()
            val opts = jsonArrayToList(q.optJSONArray("options"))
            if (qText.isNotBlank() && opts.size >= 2) {
                ClinicalQuizQuestion(
                    question = qText,
                    options = opts,
                    correctOptionIndex = q.optInt("correct_option_index", 0).coerceIn(0, opts.lastIndex),
                    explanation = q.optString("explanation").trim(),
                    sourceIds = jsonArrayToList(q.optJSONArray("source_ids"))
                )
            } else null
        }

        return SynthesizedAnswer(
            bottomLine = obj.optString("bottom_line").trim(),
            bottomLineSourceIds = jsonArrayToList(obj.optJSONArray("bottom_line_source_ids")),
            keyPoints = keyPoints,
            evidenceSummary = obj.optString("evidence_summary").trim(),
            evidenceSummarySourceIds = jsonArrayToList(obj.optJSONArray("evidence_summary_source_ids")),
            indiaContext = obj.optString("india_context").trim().takeIf { it.isNotBlank() },
            indiaContextSourceIds = jsonArrayToList(obj.optJSONArray("india_context_source_ids")),
            dosingAndSafety = obj.optString("dosing_and_safety").trim().takeIf { it.isNotBlank() },
            dosingAndSafetySourceIds = jsonArrayToList(obj.optJSONArray("dosing_and_safety_source_ids")),
            clinicalPearls = clinicalPearls,
            conflictsOrUncertainty = obj.optString("conflicts_or_uncertainty").trim(),
            conflictsSourceIds = jsonArrayToList(obj.optJSONArray("conflicts_source_ids")),
            confidence = confidence,
            confidenceReason = obj.optString("confidence_reason").trim(),
            followUpQuestions = jsonArrayToList(obj.optJSONArray("follow_up_questions")).take(3),
            insufficientEvidence = obj.optBoolean("insufficient_evidence", false),
            drugCard = drugCard,
            comparisonOptionAName = obj.optString("comparison_option_a").takeIf { it.isNotBlank() && it != "null" },
            comparisonOptionBName = obj.optString("comparison_option_b").takeIf { it.isNotBlank() && it != "null" },
            comparisonRows = compRows,
            interactionFindings = interactions,
            quizQuestion = quizQuestion
        )
    }

    private fun jsonArrayToList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optString(i).trim().takeIf { it.isNotBlank() }
        }
    }
}
