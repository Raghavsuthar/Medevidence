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
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Real NCBI E-utilities client (esearch + efetch) querying PubMed abstracts
 * with high-evidence publication type filtering (Guidelines, Meta-Analyses, Systematic Reviews, RCTs)
 * and automatic broad fallback if strict filtering yields fewer than 3 hits.
 */
class PubMedClient(private val httpClient: OkHttpClient) {

    suspend fun searchAndFetch(
        queries: List<String>,
        maxResults: Int = AppConfig.MAX_CANDIDATES_PER_SOURCE
    ): List<RetrievedSource> = withContext(Dispatchers.IO) {
        val primaryQuery = queries.firstOrNull()?.takeIf { it.isNotBlank() } ?: return@withContext emptyList()

        // 1. Prefer high-level evidence publication types first
        val ptFilter = "(Meta-Analysis[pt] OR Systematic Review[pt] OR Randomized Controlled Trial[pt] OR Practice Guideline[pt] OR Guideline[pt])"
        var pmids = runESearch("($primaryQuery) AND $ptFilter", maxResults)

        // 2. Fallback to unfiltered primary query + secondary query if too few high-tier results
        if (pmids.size < 3) {
            val broad = runESearch(primaryQuery, maxResults)
            pmids = (pmids + broad).distinct().take(maxResults)
        }
        if (pmids.size < 3 && queries.size > 1) {
            val secondary = runESearch(queries[1], maxResults)
            pmids = (pmids + secondary).distinct().take(maxResults)
        }

        if (pmids.isEmpty()) return@withContext emptyList()
        fetchAbstracts(pmids)
    }

    private fun runESearch(term: String, retMax: Int): List<String> {
        val urlBuilder = "${AppConfig.PUBMED_BASE_URL}esearch.fcgi".toHttpUrl().newBuilder()
            .addQueryParameter("db", "pubmed")
            .addQueryParameter("term", term)
            .addQueryParameter("retmax", retMax.toString())
            .addQueryParameter("retmode", "json")
            .addQueryParameter("sort", "relevance")
        if (AppConfig.NCBI_API_KEY.isNotBlank()) {
            urlBuilder.addQueryParameter("api_key", AppConfig.NCBI_API_KEY)
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", "${AppConfig.APP_NAME}/1.0 (Clinical Evidence Android)")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val root = JSONObject(body)
            val idList = root.optJSONObject("esearchresult")?.optJSONArray("idlist") ?: return emptyList()
            return (0 until idList.length()).mapNotNull { i ->
                idList.optString(i).takeIf { it.isNotBlank() }
            }
        }
    }

    private fun fetchAbstracts(pmids: List<String>): List<RetrievedSource> {
        val urlBuilder = "${AppConfig.PUBMED_BASE_URL}efetch.fcgi".toHttpUrl().newBuilder()
            .addQueryParameter("db", "pubmed")
            .addQueryParameter("id", pmids.joinToString(","))
            .addQueryParameter("retmode", "xml")
        if (AppConfig.NCBI_API_KEY.isNotBlank()) {
            urlBuilder.addQueryParameter("api_key", AppConfig.NCBI_API_KEY)
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", "${AppConfig.APP_NAME}/1.0 (Clinical Evidence Android)")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val xml = response.body?.string().orEmpty()
            if (xml.isBlank()) return emptyList()
            return parsePubMedXml(xml)
        }
    }

    internal fun parsePubMedXml(xml: String): List<RetrievedSource> {
        val results = mutableListOf<RetrievedSource>()
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = false
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
            runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
            runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
        }
        val doc = factory.newDocumentBuilder().parse(InputSource(StringReader(xml)))
        val articles = doc.getElementsByTagName("PubmedArticle")

        for (i in 0 until articles.length) {
            val article = articles.item(i) as? Element ?: continue
            val medline = article.getElementsByTagName("MedlineCitation").item(0) as? Element ?: article
            val currentPmid = medline.firstDirectOrNestedText("PMID").trim()
            val articleEl = medline.getElementsByTagName("Article").item(0) as? Element ?: article

            val cleanTitle = articleEl.firstDirectOrNestedText("ArticleTitle")
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (cleanTitle.isBlank() || currentPmid.isBlank()) continue

            val journalEl = articleEl.getElementsByTagName("Journal").item(0) as? Element
            val cleanJournal = journalEl?.let {
                it.firstDirectOrNestedText("ISOAbbreviation")
                    .ifBlank { it.firstDirectOrNestedText("Title") }
            }.orEmpty().replace(Regex("""\s+"""), " ").trim()

            val pubDateEl = journalEl?.getElementsByTagName("PubDate")?.item(0) as? Element
            val year = pubDateEl?.let {
                it.firstDirectOrNestedText("Year").trim().toIntOrNull()
                    ?: Regex("""\b(19|20)\d{2}\b""").find(it.firstDirectOrNestedText("MedlineDate"))?.value?.toIntOrNull()
            }

            val abstractNodes = articleEl.getElementsByTagName("AbstractText")
            val abstractParts = mutableListOf<String>()
            for (j in 0 until abstractNodes.length) {
                val ab = abstractNodes.item(j) as? Element ?: continue
                val body = ab.textContent.orEmpty().replace(Regex("""\s+"""), " ").trim()
                if (body.isNotBlank()) {
                    val label = ab.getAttribute("Label").trim()
                    abstractParts.add(if (label.isNotBlank()) "$label: $body" else body)
                }
            }
            val cleanAbstract = abstractParts.joinToString(" ").trim()

            val authorNodes = articleEl.getElementsByTagName("Author")
            val authors = mutableListOf<String>()
            for (j in 0 until authorNodes.length) {
                if (authors.size >= 4) break
                val au = authorNodes.item(j) as? Element ?: continue
                val ln = au.firstDirectOrNestedText("LastName").trim()
                val ini = au.firstDirectOrNestedText("Initials").trim()
                if (ln.isNotBlank()) {
                    authors.add(if (ini.isNotBlank()) "$ln $ini" else ln)
                }
            }
            val authorStr = when {
                authors.isEmpty() -> "PubMed Authors"
                authors.size >= 4 -> authors.take(3).joinToString(", ") + ", et al."
                else -> authors.joinToString(", ")
            }

            val pubTypeNodes = articleEl.getElementsByTagName("PublicationType")
            val pubTypes = (0 until pubTypeNodes.length).mapNotNull { j ->
                pubTypeNodes.item(j)?.textContent?.trim()?.takeIf { it.isNotBlank() }
            }

            var doi: String? = null
            val articleIds = article.getElementsByTagName("ArticleId")
            for (j in 0 until articleIds.length) {
                val idEl = articleIds.item(j) as? Element ?: continue
                if (idEl.getAttribute("IdType") == "doi") {
                    doi = idEl.textContent?.trim()?.takeIf { it.isNotBlank() }
                    if (doi != null) break
                }
            }

            val level = SourceReranker.inferEvidenceLevel(
                publicationTypes = pubTypes,
                title = cleanTitle,
                sourceType = SourceType.PUBMED
            )
            results.add(
                RetrievedSource(
                    id = "",
                    displayIndex = 0,
                    sourceType = SourceType.PUBMED,
                    title = cleanTitle,
                    authors = authorStr,
                    journal = cleanJournal.ifBlank { "PubMed Indexed Journal" },
                    year = year,
                    pmid = currentPmid,
                    doi = doi,
                    url = "https://pubmed.ncbi.nlm.nih.gov/$currentPmid/",
                    abstractText = cleanAbstract.ifBlank { cleanTitle },
                    evidenceLevel = level,
                    isPreprint = level.name == "PREPRINT"
                )
            )
        }
        return results
    }

    private fun Element.firstDirectOrNestedText(tagName: String): String {
        val list = getElementsByTagName(tagName)
        return if (list.length > 0) list.item(0)?.textContent.orEmpty() else ""
    }
}
