package com.example.data.remote

import com.example.config.AppConfig
import com.example.domain.model.EvidenceLevel
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Live ClinicalTrials.gov API v2 client.
 * Retrieves registered trial status, phase, enrollment, interventions, and results flag.
 */
class ClinicalTrialsClient(private val httpClient: OkHttpClient) {

    suspend fun search(
        query: String,
        maxResults: Int = 5
    ): List<RetrievedSource> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()

        val url = "${AppConfig.CLINICAL_TRIALS_BASE_URL}studies".toHttpUrl().newBuilder()
            .addQueryParameter("query.term", query)
            .addQueryParameter("pageSize", maxResults.toString())
            .addQueryParameter("format", "json")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "${AppConfig.APP_NAME}/1.0")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return@withContext emptyList()

            val root = JSONObject(body)
            val studies = root.optJSONArray("studies") ?: return@withContext emptyList()

            val results = mutableListOf<RetrievedSource>()
            for (i in 0 until studies.length()) {
                val study = studies.optJSONObject(i) ?: continue
                val protocol = study.optJSONObject("protocolSection") ?: continue
                val idMod = protocol.optJSONObject("identificationModule") ?: continue
                val statusMod = protocol.optJSONObject("statusModule")
                val descMod = protocol.optJSONObject("descriptionModule")
                val designMod = protocol.optJSONObject("designModule")
                val sponsorMod = protocol.optJSONObject("sponsorCollaboratorsModule")

                val nctId = idMod.optString("nctId").takeIf { it.isNotBlank() } ?: continue
                val title = idMod.optString("officialTitle").ifBlank { idMod.optString("briefTitle") }
                if (title.isBlank()) continue

                val status = statusMod?.optString("overallStatus").orEmpty()
                val startDate = statusMod?.optJSONObject("startDateStruct")?.optString("date").orEmpty()
                val year = Regex("""\b(19|20)\d{2}\b""").find(startDate)?.value?.toIntOrNull()
                val enrollment = designMod?.optJSONObject("enrollmentInfo")?.optInt("count", 0) ?: 0
                val phasesArray = designMod?.optJSONArray("phases")
                val phases = buildList {
                    if (phasesArray != null) {
                        for (p in 0 until phasesArray.length()) add(phasesArray.optString(p))
                    }
                }.joinToString(", ")
                val sponsor = sponsorMod?.optJSONObject("leadSponsor")?.optString("name")
                    ?.ifBlank { "ClinicalTrials.gov Sponsor" } ?: "ClinicalTrials.gov Sponsor"
                val hasResults = study.optBoolean("hasResults", false)
                val briefSummary = descMod?.optString("briefSummary").orEmpty()

                val summaryText = buildString {
                    append("Status: ${status.ifBlank { "Unknown" }}. ")
                    if (phases.isNotBlank()) append("Phase: $phases. ")
                    if (enrollment > 0) append("Enrollment: $enrollment participants. ")
                    if (hasResults) append("Results posted on ClinicalTrials.gov. ")
                    if (briefSummary.isNotBlank()) append(briefSummary)
                }.trim()

                results.add(
                    RetrievedSource(
                        id = "",
                        displayIndex = 0,
                        sourceType = SourceType.CLINICAL_TRIALS,
                        title = title,
                        authors = sponsor,
                        journal = "ClinicalTrials.gov ($nctId)",
                        year = year,
                        nctId = nctId,
                        url = "https://clinicaltrials.gov/study/$nctId",
                        abstractText = summaryText,
                        evidenceLevel = if (hasResults) EvidenceLevel.RCT else EvidenceLevel.CLINICAL_TRIAL
                    )
                )
            }
            results
        }
    }
}
