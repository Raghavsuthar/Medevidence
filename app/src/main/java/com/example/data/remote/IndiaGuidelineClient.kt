package com.example.data.remote

import android.util.Log
import com.example.config.AppConfig
import com.example.domain.model.ClinicalSpecialty
import com.example.domain.model.EvidenceLevel
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceType
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

private const val TAG = "IndiaGuidelineClient"

/**
 * Retrieves authentic WHO / ICMR / MoHFW / NCDC / NMC / CDSCO / Indian specialty society
 * clinical practice guidelines via Firebase AI Logic with Google Search Grounding.
 * Only verified grounding URLs returned in groundingMetadata are converted into citations.
 */
class IndiaGuidelineClient {

    private val groundedModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AppConfig.FAST_LITE_MODEL,
            generationConfig = generationConfig {
                temperature = 0.1f
                maxOutputTokens = 450
            },
            tools = listOf(Tool.googleSearch())
        )
    }

    suspend fun searchIndianAndWhoGuidelines(
        englishQuery: String,
        specialty: ClinicalSpecialty
    ): List<RetrievedSource> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val domainsClause = AppConfig.INDIA_GUIDELINE_DOMAINS
            .take(8)
            .joinToString(" OR ") { "site:$it" }

        val prompt = """
            Find official clinical practice guidelines, standard treatment guidelines (STGs), NLEM status,
            or national programme recommendations relevant to India and WHO for the following clinical question:

            Question: $englishQuery
            Specialty focus: ${specialty.displayName} (${specialty.indianSocietyHint})

            Prioritize official sources from: $domainsClause
            Also check Indian specialty society guidelines (${specialty.indianSocietyHint}).

            Summarize ONLY concrete recommendations, dosing, NLEM/CDSCO status, or guideline publication years
            directly present in the grounded search results. Keep the summary concise (max 180 words) and strictly factual.
            If no official Indian or WHO guideline is found, state "NO_GUIDELINE_FOUND".
        """.trimIndent()

        try {
            val response = withTimeout(AppConfig.SOURCE_TIMEOUT_MS) {
                groundedModel.generateContent(prompt)
            }
            val summaryText = response.text?.trim().orEmpty()
            if (summaryText.isBlank() || summaryText.contains("NO_GUIDELINE_FOUND", ignoreCase = true)) {
                return@withContext emptyList()
            }

            val candidate = response.candidates.firstOrNull()
            val chunks = candidate?.groundingMetadata?.groundingChunks.orEmpty()
            val sources = mutableListOf<RetrievedSource>()

            chunks.forEachIndexed { idx, chunk ->
                val web = chunk.web
                val uri = web?.uri?.takeIf { it.startsWith("http") } ?: return@forEachIndexed
                val title = web.title?.takeIf { it.isNotBlank() } ?: "Indian / WHO Clinical Guideline"
                val domain = web.domain?.takeIf { it.isNotBlank() } ?: extractHost(uri)
                val year = Regex("""\b(201\d|202\d)\b""").find("$title $summaryText")?.value?.toIntOrNull()

                sources.add(
                    RetrievedSource(
                        id = "",
                        displayIndex = 0,
                        sourceType = SourceType.INDIA_GUIDELINE,
                        title = title,
                        authors = inferIssuingBody(domain, title),
                        journal = domain,
                        year = year,
                        url = uri,
                        abstractText = if (idx == 0) summaryText else "Grounded guideline reference ($domain): $title. $summaryText".take(700),
                        evidenceLevel = EvidenceLevel.GUIDELINE
                    )
                )
            }

            // Never fabricate URLs: return only sources backed by real groundingMetadata chunks
            sources.distinctBy { it.url }.take(4)
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            Log.w(TAG, "India guideline search grounding timed out after ${AppConfig.SOURCE_TIMEOUT_MS}ms")
            emptyList()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "India guideline search grounding unavailable: ${e.message}")
            emptyList()
        }
    }

    private fun extractHost(url: String): String {
        return try {
            java.net.URI(url).host?.removePrefix("www.") ?: "Official Guideline"
        } catch (_: Exception) {
            "Official Guideline"
        }
    }

    private fun inferIssuingBody(domain: String, title: String): String {
        val d = "$domain $title".lowercase()
        return when {
            "icmr" in d -> "Indian Council of Medical Research (ICMR)"
            "mohfw" in d || "nhp.gov.in" in d -> "Ministry of Health & Family Welfare (MoHFW), India"
            "ncdc" in d -> "National Centre for Disease Control (NCDC), India"
            "tbcindia" in d -> "National TB Elimination Programme (NTEP), India"
            "cdsco" in d -> "CDSCO, Government of India"
            "nmc.org.in" in d -> "National Medical Commission (NMC), India"
            "indianpsychiatry" in d -> "Indian Psychiatric Society (IPS)"
            "rssdi" in d -> "RSSDI (India)"
            "iapindia" in d -> "Indian Academy of Pediatrics (IAP)"
            "fogsi" in d -> "FOGSI (India)"
            "who.int" in d -> "World Health Organization (WHO)"
            else -> domain
        }
    }
}
