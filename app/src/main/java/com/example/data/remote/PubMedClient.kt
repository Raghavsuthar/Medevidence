package com.example.data.remote

import android.util.Xml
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
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader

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
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var inArticle = false
        var currentPmid = ""
        var title = StringBuilder()
        var journal = ""
        var year: Int? = null
        var doi: String? = null
        val abstractParts = mutableListOf<String>()
        val authors = mutableListOf<String>()
        val pubTypes = mutableListOf<String>()

        var inAuthor = false
        var lastName = ""
        var initials = ""
        var inPubDate = false
        var inMedlineCitation = false
        var currentTag = ""
        var currentAbstractLabel: String? = null
        var currentArticleIdType: String? = null

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    when (currentTag) {
                        "PubmedArticle" -> {
                            inArticle = true
                            currentPmid = ""
                            title = StringBuilder()
                            journal = ""
                            year = null
                            doi = null
                            abstractParts.clear()
                            authors.clear()
                            pubTypes.clear()
                        }
                        "MedlineCitation" -> inMedlineCitation = true
                        "PubDate" -> inPubDate = true
                        "Author" -> {
                            inAuthor = true
                            lastName = ""
                            initials = ""
                        }
                        "AbstractText" -> {
                            currentAbstractLabel = parser.getAttributeValue(null, "Label")
                        }
                        "ArticleId" -> {
                            currentArticleIdType = parser.getAttributeValue(null, "IdType")
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (inArticle && text.isNotEmpty()) {
                        when (currentTag) {
                            "PMID" -> if (inMedlineCitation && currentPmid.isEmpty()) currentPmid = text
                            "ArticleTitle" -> title.append(text).append(" ")
                            "Title", "ISOAbbreviation" -> if (journal.isEmpty()) journal = text
                            "Year" -> if (inPubDate && year == null) year = text.toIntOrNull()
                            "MedlineDate" -> if (inPubDate && year == null) {
                                year = Regex("""\b(19|20)\d{2}\b""").find(text)?.value?.toIntOrNull()
                            }
                            "AbstractText" -> {
                                val prefix = currentAbstractLabel?.takeIf { it.isNotBlank() }?.let { "$it: " }.orEmpty()
                                abstractParts.add("$prefix$text")
                            }
                            "LastName" -> if (inAuthor) lastName = text
                            "Initials" -> if (inAuthor) initials = text
                            "PublicationType" -> pubTypes.add(text)
                            "ArticleId" -> if (currentArticleIdType == "doi" && doi == null) doi = text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "MedlineCitation" -> inMedlineCitation = false
                        "PubDate" -> inPubDate = false
                        "Author" -> {
                            if (inAuthor && lastName.isNotBlank()) {
                                val formatted = if (initials.isNotBlank()) "$lastName $initials" else lastName
                                if (authors.size < 4) authors.add(formatted)
                            }
                            inAuthor = false
                        }
                        "AbstractText" -> currentAbstractLabel = null
                        "ArticleId" -> currentArticleIdType = null
                        "PubmedArticle" -> {
                            val cleanTitle = title.toString().trim()
                            val cleanAbstract = abstractParts.joinToString(" ").trim()
                            if (cleanTitle.isNotBlank() && currentPmid.isNotBlank()) {
                                val authorStr = when {
                                    authors.isEmpty() -> "PubMed Authors"
                                    authors.size >= 4 -> authors.take(3).joinToString(", ") + ", et al."
                                    else -> authors.joinToString(", ")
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
                                        journal = journal.ifBlank { "PubMed Indexed Journal" },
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
                            inArticle = false
                        }
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return results
    }
}
