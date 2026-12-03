package com.example.data.remote

import com.example.config.AppConfig
import com.example.domain.engine.SourceReranker
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Live Europe PMC REST API client.
 * Retrieves peer-reviewed abstracts, open-access articles, and preprints
 * (clearly flagged as "Preprint — not peer-reviewed").
 */
class EuropePmcClient(private val httpClient: OkHttpClient) {

    suspend fun search(
        query: String,
        maxResults: Int = AppConfig.MAX_CANDIDATES_PER_SOURCE
    ): List<RetrievedSource> = search(listOf(query), maxResults)

    suspend fun search(
        queries: List<String>,
        maxResults: Int = AppConfig.MAX_CANDIDATES_PER_SOURCE
    ): List<RetrievedSource> = withContext(Dispatchers.IO) {
        val cleanQueries = queries.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanQueries.isEmpty()) return@withContext emptyList()

        val collected = mutableListOf<RetrievedSource>()
        for (q in cleanQueries) {
            val hits = runSingleSearch(q, maxResults)
            collected.addAll(hits)
            if (collected.size >= 4) break
        }
        collected.distinctBy { it.pmid ?: it.doi ?: it.url }.take(maxResults)
    }

    private fun runSingleSearch(query: String, maxResults: Int): List<RetrievedSource> {
        val url = "${AppConfig.EUROPE_PMC_BASE_URL}search".toHttpUrl().newBuilder()
            .addQueryParameter("query", "$query AND HAS_ABSTRACT:Y")
            .addQueryParameter("resultType", "core")
            .addQueryParameter("format", "json")
            .addQueryParameter("pageSize", maxResults.toString())
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "${AppConfig.APP_NAME}/1.0")
            .build()

        return httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return@use emptyList()

            val root = JSONObject(body)
            val items = root.optJSONObject("resultList")?.optJSONArray("result")
                ?: return@use emptyList()

            val list = mutableListOf<RetrievedSource>()
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val title = stripHtml(obj.optString("title"))
                if (title.isBlank()) continue

                val abstractText = stripHtml(obj.optString("abstractText"))
                val pmid = obj.optString("pmid").takeIf { it.isNotBlank() }
                val doi = obj.optString("doi").takeIf { it.isNotBlank() }
                val pmcid = obj.optString("pmcid").takeIf { it.isNotBlank() }
                val src = obj.optString("source")
                val id = obj.optString("id")
                val isPreprint = src.equals("PPR", ignoreCase = true)

                val pubTypeArray = obj.optJSONObject("pubTypeList")?.optJSONArray("pubType")
                val pubTypes = mutableListOf<String>()
                if (pubTypeArray != null) {
                    for (j in 0 until pubTypeArray.length()) {
                        pubTypes.add(pubTypeArray.optString(j))
                    }
                }

                val journal = obj.optJSONObject("journalInfo")
                    ?.optJSONObject("journal")
                    ?.optString("title")
                    ?.takeIf { it.isNotBlank() }
                    ?: obj.optString("bookOrReportDetails").takeIf { it.isNotBlank() }
                    ?: if (isPreprint) "Preprint Server (Europe PMC)" else "Europe PMC"

                val year = obj.optString("pubYear").toIntOrNull()
                val authors = obj.optString("authorString").ifBlank { "Europe PMC Authors" }

                val urlLink = when {
                    !pmid.isNullOrBlank() -> "https://pubmed.ncbi.nlm.nih.gov/$pmid/"
                    !pmcid.isNullOrBlank() -> "https://europepmc.org/article/PMC/$pmcid"
                    !doi.isNullOrBlank() -> "https://doi.org/$doi"
                    id.isNotBlank() -> "https://europepmc.org/article/$src/$id"
                    else -> "https://europepmc.org/"
                }

                val evidenceLevel = SourceReranker.inferEvidenceLevel(
                    publicationTypes = pubTypes,
                    title = title,
                    sourceType = SourceType.EUROPE_PMC,
                    isPreprintFlag = isPreprint
                )

                list.add(
                    RetrievedSource(
                        id = "",
                        displayIndex = 0,
                        sourceType = SourceType.EUROPE_PMC,
                        title = title,
                        authors = authors,
                        journal = journal,
                        year = year,
                        pmid = pmid,
                        doi = doi,
                        url = urlLink,
                        abstractText = abstractText.ifBlank { title },
                        evidenceLevel = evidenceLevel,
                        isPreprint = isPreprint
                    )
                )
            }
            list
        }
    }

    private fun stripHtml(input: String): String {
        return input
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
