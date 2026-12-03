package com.example.data.repository

import android.util.Log
import com.example.config.AppConfig
import com.example.data.ai.GeminiClinicalEngine
import com.example.data.local.ClinicalRecordCodec
import com.example.data.local.ClinicalRecordDao
import com.example.data.local.ClinicalRecordEntity
import com.example.data.remote.ClinicalTrialsClient
import com.example.data.remote.DrugLabelClient
import com.example.data.remote.EuropePmcClient
import com.example.data.remote.IndiaGuidelineClient
import com.example.data.remote.PubMedClient
import com.example.domain.engine.CitationValidator
import com.example.domain.engine.SafetyGuardrails
import com.example.domain.engine.SourceReranker
import com.example.domain.model.ClinicalAnswerRecord
import com.example.domain.model.ClinicalSpecialty
import com.example.domain.model.ConfidenceLevel
import com.example.domain.model.FeedbackVote
import com.example.domain.model.PipelineStage
import com.example.domain.model.QueryAnalysis
import com.example.domain.model.QueryMode
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceOutcome
import com.example.domain.model.SourceStatusEntry
import com.example.domain.model.SourceType
import com.example.domain.model.SynthesizedAnswer
import com.example.domain.model.ValidationReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

private const val TAG = "ClinicalEvidenceRepo"

data class PipelineProgress(
    val stage: PipelineStage,
    val detail: String = stage.message,
    val rateLimitBanner: String? = null
)

/**
 * End-to-end retrieval-first clinical evidence repository orchestrating §4:
 * 1. Safety fast-check + 7-day local Room cache check
 * 2. Gemini Query Understanding (PICO, MeSH queries, Indian language normalization, red-flag check)
 * 3. Parallel retrieval across PubMed, Europe PMC, ClinicalTrials.gov, openFDA/DailyMed, India/WHO Guidelines
 * 4. Deduplication, evidence grading & PICO reranking
 * 5. Strictly grounded Gemini synthesis (temperature <= 0.2)
 * 6. Programmatic CitationValidator pass (with automatic single retry if >35% stripped)
 * 7. Local-only Room storage for offline history & Saved Library
 */
class ClinicalEvidenceRepository(
    private val dao: ClinicalRecordDao,
    private val pubMedClient: PubMedClient,
    private val europePmcClient: EuropePmcClient,
    private val clinicalTrialsClient: ClinicalTrialsClient,
    private val drugLabelClient: DrugLabelClient,
    private val indiaGuidelineClient: IndiaGuidelineClient,
    private val aiEngine: GeminiClinicalEngine
) {

    val historyFlow: Flow<List<ClinicalRecordEntity>> = dao.observeHistory()
    val savedLibraryFlow: Flow<List<ClinicalRecordEntity>> = dao.observeSavedLibrary()

    suspend fun askClinicalQuestion(
        rawQuery: String,
        mode: QueryMode,
        specialty: ClinicalSpecialty,
        deepMode: Boolean,
        conversationContext: String = "",
        bypassCache: Boolean = false,
        onProgress: (PipelineProgress) -> Unit
    ): ClinicalAnswerRecord {
        val trimmedQuery = rawQuery.trim()
        val now = System.currentTimeMillis()
        val cacheKey = buildCacheKey(trimmedQuery, mode, specialty, deepMode, conversationContext.isNotBlank())

        // Clean up expired unsaved entries silently
        runCatching { dao.purgeExpiredUnsaved(now) }

        // 0. Fast local safety guardrail check
        val localSafety = SafetyGuardrails.assess(trimmedQuery)
        if (localSafety.isHarmfulRefusal) {
            return buildRefusalRecord(trimmedQuery, mode, specialty, localSafety.reason, now)
        }

        // 1. Check 7-day local cache for identical non-followup queries
        if (!bypassCache && conversationContext.isBlank()) {
            val cachedEntity = dao.findValidCache(cacheKey, now)
            if (cachedEntity != null) {
                val decoded = ClinicalRecordCodec.decode(cachedEntity.payloadJson, fromCache = true)
                if (decoded != null) {
                    onProgress(PipelineProgress(PipelineStage.DONE, "Loaded from 7-day local cache"))
                    return decoded.copy(isSaved = cachedEntity.isSaved, fromCache = true)
                }
            }
        }

        // 2. Step 1: Query Understanding via Gemini Flash
        onProgress(PipelineProgress(PipelineStage.UNDERSTANDING))
        val analysis = aiEngine.analyzeQuery(
            rawQuery = trimmedQuery,
            mode = mode,
            specialty = specialty,
            conversationContext = conversationContext,
            onRateLimitRetry = { msg ->
                onProgress(PipelineProgress(PipelineStage.RETRYING_RATE_LIMIT, msg, rateLimitBanner = msg))
            }
        ).let { parsed ->
            // Merge local safety assessment with LLM red-flag assessment
            parsed.copy(
                isRedFlagEmergency = parsed.isRedFlagEmergency || localSafety.isEmergencyOrCrisis,
                isHarmfulRequest = parsed.isHarmfulRequest || localSafety.isHarmfulRefusal
            )
        }

        if (analysis.isHarmfulRequest) {
            return buildRefusalRecord(
                trimmedQuery,
                mode,
                specialty,
                analysis.refusalReason.ifBlank {
                    "This clinical tool cannot assist with lethal dosing or self-harm requests. Please contact Tele-MANAS (India) at 14416 or emergency services at 112."
                },
                now,
                analysis
            )
        }

        // 3. Step 2: Parallel Retrieval across all free clinical sources (8s per-source timeout)
        onProgress(PipelineProgress(PipelineStage.RETRIEVING))
        val queriesForRetrieval = analysis.searchQueries.ifEmpty { listOf(analysis.englishQuery) }
        val heuristicDrugs = GeminiClinicalEngine.extractKnownDrugs("$trimmedQuery ${analysis.englishQuery}")
        val effectiveDrugNames = (analysis.drugNames + heuristicDrugs)
            .map { it.trim() }
            .filter { it.length >= 3 }
            .distinct()
        val shouldFetchDrugLabels = mode == QueryMode.DRUG_INFO ||
            mode == QueryMode.INTERACTIONS ||
            analysis.questionType in setOf("drug-dosing", "interaction", "harm") ||
            effectiveDrugNames.isNotEmpty()
        // Always check Indian & WHO guidelines in a single search
        val shouldFetchIndiaGuidelines = true

        val retrievalBundle = fetchAllSourcesInParallel(
            queries = queriesForRetrieval,
            englishQuery = analysis.englishQuery,
            drugNames = effectiveDrugNames,
            specialty = specialty,
            fetchDrugLabels = shouldFetchDrugLabels,
            fetchIndiaGuidelines = shouldFetchIndiaGuidelines
        )

        // 4. Step 3 & 4: Deduplicate, Grade & Rerank
        onProgress(PipelineProgress(PipelineStage.RERANKING))
        val rankedSources = SourceReranker.deduplicateAndRerank(
            candidates = retrievalBundle.sources,
            analysis = analysis,
            mode = mode,
            maxSources = AppConfig.FINAL_SOURCES_MAX
        )

        // Empty-result transparent path (§8)
        if (rankedSources.isEmpty()) {
            val emptyRecord = ClinicalAnswerRecord(
                id = UUID.randomUUID().toString(),
                query = trimmedQuery,
                mode = mode,
                specialty = specialty,
                searchedAtEpochMs = now,
                analysis = analysis,
                sources = emptyList(),
                sourceStatuses = retrievalBundle.statuses,
                answer = SynthesizedAnswer(
                    bottomLine = "Insufficient evidence found in PubMed, Europe PMC, ClinicalTrials.gov, openFDA/DailyMed, or Indian guidelines for this exact query.",
                    bottomLineSourceIds = emptyList(),
                    keyPoints = emptyList(),
                    evidenceSummary = "",
                    evidenceSummarySourceIds = emptyList(),
                    conflictsOrUncertainty = "No matching abstracts or guidelines were returned within the timeout window. Try simplifying drug/condition names or reviewing the search queries below.",
                    confidence = ConfidenceLevel.LOW,
                    confidenceReason = "Zero retrieved sources.",
                    followUpQuestions = emptyList(),
                    insufficientEvidence = true
                ),
                validationReport = ValidationReport(0, 0, 0, false),
                fromCache = false,
                modelUsed = AppConfig.DEFAULT_FLASH_MODEL
            )
            onProgress(PipelineProgress(PipelineStage.DONE))
            return emptyRecord
        }

        // 5. Step 5: Strictly Grounded Synthesis (Gemini, temperature <= 0.2)
        onProgress(PipelineProgress(PipelineStage.SYNTHESIZING))
        var (rawAnswer, modelUsed) = aiEngine.synthesizeEvidence(
            query = trimmedQuery,
            analysis = analysis,
            mode = mode,
            specialty = specialty,
            sources = rankedSources,
            deepMode = deepMode,
            onRateLimitRetry = { msg ->
                onProgress(PipelineProgress(PipelineStage.RETRYING_RATE_LIMIT, msg, rateLimitBanner = msg))
            }
        )

        // 6. Step 6: Programmatic Validator pass + single retry if >35% stripped
        onProgress(PipelineProgress(PipelineStage.VALIDATING))
        var validation = CitationValidator.validate(
            raw = rawAnswer,
            sources = rankedSources,
            alreadyRetried = false,
            sourceStatuses = retrievalBundle.statuses
        )
        if (validation.shouldRetry) {
            Log.w(TAG, "Validator stripped ${validation.report.strippedClaims}/${validation.report.totalClaims} claims; retrying synthesis once.")
            onProgress(PipelineProgress(PipelineStage.SYNTHESIZING, "Re-verifying strict citation grounding…"))
            val retryResult = aiEngine.synthesizeEvidence(
                query = trimmedQuery,
                analysis = analysis,
                mode = mode,
                specialty = specialty,
                sources = rankedSources,
                deepMode = deepMode,
                strictRetryHint = "Your previous draft had unsupported claims or invalid source IDs (${validation.report.invalidSourceIdsFound.joinToString()}). You MUST attach valid IDs strictly from S1..S${rankedSources.size} to every single claim and bottom_line.",
                onRateLimitRetry = { msg ->
                    onProgress(PipelineProgress(PipelineStage.RETRYING_RATE_LIMIT, msg, rateLimitBanner = msg))
                }
            )
            rawAnswer = retryResult.first
            modelUsed = retryResult.second
            validation = CitationValidator.validate(
                raw = rawAnswer,
                sources = rankedSources,
                alreadyRetried = true,
                sourceStatuses = retrievalBundle.statuses
            )
        }

        val finalRecord = ClinicalAnswerRecord(
            id = UUID.randomUUID().toString(),
            query = trimmedQuery,
            mode = mode,
            specialty = specialty,
            searchedAtEpochMs = now,
            analysis = analysis,
            sources = rankedSources,
            sourceStatuses = retrievalBundle.statuses,
            answer = validation.validatedAnswer,
            validationReport = validation.report,
            fromCache = false,
            modelUsed = modelUsed
        )

        // 7. Save locally in Room (7-day cache + local history)
        saveRecordLocally(finalRecord, cacheKey)
        onProgress(PipelineProgress(PipelineStage.DONE))
        return finalRecord
    }

    suspend fun translateRecord(
        record: ClinicalAnswerRecord,
        languageCode: String // "hi" or "gu"
    ): ClinicalAnswerRecord {
        val targetLang = if (languageCode == "gu") "Gujarati" else "Hindi"
        val englishText = buildString {
            appendLine("Bottom Line: ${record.answer.bottomLine}")
            if (record.answer.keyPoints.isNotEmpty()) {
                appendLine("\nKey Points:")
                record.answer.keyPoints.forEach { appendLine("• ${it.text}") }
            }
            if (record.answer.evidenceSummary.isNotBlank()) {
                appendLine("\nEvidence Summary: ${record.answer.evidenceSummary}")
            }
            if (!record.answer.indiaContext.isNullOrBlank()) {
                appendLine("\nIndia Context: ${record.answer.indiaContext}")
            }
            if (!record.answer.dosingAndSafety.isNullOrBlank()) {
                appendLine("\nDosing & Safety: ${record.answer.dosingAndSafety}")
            }
            if (record.answer.clinicalPearls.isNotEmpty()) {
                appendLine("\nClinical Pearls:")
                record.answer.clinicalPearls.forEach { appendLine("• ${it.text}") }
            }
        }
        val translated = aiEngine.translateClinicalSummary(englishText, targetLang)
        val updated = if (languageCode == "gu") {
            record.copy(translatedGujarati = translated)
        } else {
            record.copy(translatedHindi = translated)
        }
        dao.updatePayload(updated.id, ClinicalRecordCodec.encode(updated))
        return updated
    }

    suspend fun toggleSaveToLibrary(record: ClinicalAnswerRecord): ClinicalAnswerRecord {
        val updated = record.copy(isSaved = !record.isSaved)
        val encoded = ClinicalRecordCodec.encode(updated)
        val existing = dao.getById(record.id)
        if (existing != null) {
            dao.updateSaved(record.id, updated.isSaved, encoded)
        } else {
            saveRecordLocally(updated, buildCacheKey(updated.query, updated.mode, updated.specialty, false, false))
        }
        return updated
    }

    suspend fun updateFeedback(record: ClinicalAnswerRecord, vote: FeedbackVote): ClinicalAnswerRecord {
        val updated = record.copy(feedback = vote)
        dao.updatePayload(updated.id, ClinicalRecordCodec.encode(updated))
        return updated
    }

    suspend fun loadRecordById(id: String): ClinicalAnswerRecord? {
        val entity = dao.getById(id) ?: return null
        return ClinicalRecordCodec.decode(entity.payloadJson, fromCache = true)?.copy(isSaved = entity.isSaved)
    }

    suspend fun deleteRecord(id: String) = dao.deleteById(id)

    suspend fun clearAllLocalHistory() = dao.clearAll()

    private suspend fun saveRecordLocally(record: ClinicalAnswerRecord, cacheKey: String) {
        val entity = ClinicalRecordEntity(
            id = record.id,
            cacheKey = cacheKey,
            queryText = record.query,
            modeName = record.mode.label,
            specialtyName = record.specialty.displayName,
            bottomLinePreview = record.answer.bottomLine.take(160),
            sourceCount = record.sources.size,
            payloadJson = ClinicalRecordCodec.encode(record),
            searchedAtEpochMs = record.searchedAtEpochMs,
            expiresAtEpochMs = record.searchedAtEpochMs + AppConfig.CACHE_TTL_MS,
            isSaved = record.isSaved
        )
        dao.upsert(entity)
    }

    private data class RetrievalBundle(
        val sources: List<RetrievedSource>,
        val statuses: List<SourceStatusEntry>
    )

    private suspend fun fetchAllSourcesInParallel(
        queries: List<String>,
        englishQuery: String,
        drugNames: List<String>,
        specialty: ClinicalSpecialty,
        fetchDrugLabels: Boolean,
        fetchIndiaGuidelines: Boolean
    ): RetrievalBundle = coroutineScope {
        val primaryQuery = queries.firstOrNull().orEmpty().ifBlank { englishQuery }

        val pubMedDeferred = async {
            timedSource(SourceType.PUBMED, AppConfig.SOURCE_TIMEOUT_MS) {
                pubMedClient.searchAndFetch(queries)
            }
        }
        val europePmcDeferred = async {
            timedSource(SourceType.EUROPE_PMC, AppConfig.SOURCE_TIMEOUT_MS) {
                europePmcClient.search(queries)
            }
        }
        val trialsDeferred = async {
            timedSource(SourceType.CLINICAL_TRIALS, AppConfig.SOURCE_TIMEOUT_MS) {
                clinicalTrialsClient.search(englishQuery)
            }
        }
        val openFdaDeferred = async {
            if (fetchDrugLabels && drugNames.isNotEmpty()) {
                timedSource(SourceType.OPEN_FDA, AppConfig.SOURCE_TIMEOUT_MS) {
                    drugLabelClient.searchOpenFda(drugNames)
                }
            } else {
                SourceResult(SourceType.OPEN_FDA, emptyList(), SourceOutcome.Skipped)
            }
        }
        val dailyMedDeferred = async {
            if (fetchDrugLabels && drugNames.isNotEmpty()) {
                timedSource(SourceType.DAILYMED, AppConfig.SOURCE_TIMEOUT_MS) {
                    drugLabelClient.searchDailyMed(drugNames)
                }
            } else {
                SourceResult(SourceType.DAILYMED, emptyList(), SourceOutcome.Skipped)
            }
        }
        val indiaDeferred = async {
            if (fetchIndiaGuidelines) {
                timedSource(SourceType.INDIA_GUIDELINE, AppConfig.SOURCE_TIMEOUT_MS) {
                    indiaGuidelineClient.searchIndianAndWhoGuidelines(englishQuery, specialty)
                }
            } else {
                SourceResult(SourceType.INDIA_GUIDELINE, emptyList(), SourceOutcome.Skipped)
            }
        }

        val allResults = listOf(
            pubMedDeferred.await(),
            europePmcDeferred.await(),
            trialsDeferred.await(),
            openFdaDeferred.await(),
            dailyMedDeferred.await(),
            indiaDeferred.await()
        )

        RetrievalBundle(
            sources = allResults.flatMap { it.items },
            statuses = allResults.map { SourceStatusEntry(it.sourceType, it.outcome) }
        )
    }

    private data class SourceResult(
        val sourceType: SourceType,
        val items: List<RetrievedSource>,
        val outcome: SourceOutcome
    )

    private suspend fun timedSource(
        type: SourceType,
        timeoutMs: Long,
        block: suspend () -> List<RetrievedSource>
    ): SourceResult {
        return try {
            val result = withTimeoutOrNull(timeoutMs) { block() }
            if (result == null) {
                SourceResult(type, emptyList(), SourceOutcome.TimedOut)
            } else {
                SourceResult(type, result, SourceOutcome.Success(result.size))
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            SourceResult(type, emptyList(), SourceOutcome.TimedOut)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "${type.displayName} retrieval failed: ${e.message}")
            SourceResult(type, emptyList(), SourceOutcome.Failed(e.localizedMessage ?: "Network error"))
        }
    }

    private fun buildRefusalRecord(
        query: String,
        mode: QueryMode,
        specialty: ClinicalSpecialty,
        reason: String,
        now: Long,
        analysis: QueryAnalysis? = null
    ): ClinicalAnswerRecord {
        val safeAnalysis = analysis ?: QueryAnalysis(
            questionType = "safety_refusal",
            englishQuery = query,
            isRedFlagEmergency = true,
            isHarmfulRequest = true,
            redFlagReason = reason,
            refusalReason = reason
        )
        return ClinicalAnswerRecord(
            id = UUID.randomUUID().toString(),
            query = query,
            mode = mode,
            specialty = specialty,
            searchedAtEpochMs = now,
            analysis = safeAnalysis,
            sources = emptyList(),
            sourceStatuses = emptyList(),
            answer = SynthesizedAnswer(
                bottomLine = reason,
                bottomLineSourceIds = emptyList(),
                keyPoints = emptyList(),
                evidenceSummary = "",
                evidenceSummarySourceIds = emptyList(),
                conflictsOrUncertainty = "Safety guardrail triggered. No harmful dosing or self-harm instructions can be generated.",
                confidence = ConfidenceLevel.HIGH,
                confidenceReason = "Clinical safety refusal policy.",
                followUpQuestions = emptyList(),
                insufficientEvidence = true
            ),
            validationReport = ValidationReport(0, 0, 0, false)
        )
    }

    private fun buildCacheKey(
        query: String,
        mode: QueryMode,
        specialty: ClinicalSpecialty,
        deepMode: Boolean,
        hasContext: Boolean
    ): String {
        val normalized = "${query.lowercase(Locale.US).replace(Regex("\\s+"), " ")}|${mode.name}|${specialty.name}|$deepMode|$hasContext"
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
