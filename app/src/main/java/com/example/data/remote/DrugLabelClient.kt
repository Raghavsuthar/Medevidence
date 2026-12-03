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
import org.json.JSONArray
import org.json.JSONObject

/**
 * Live openFDA Drug Label API and DailyMed REST API client.
 * Retrieves official prescribing information: indications, adult/paeds/renal/hepatic dosing,
 * contraindications, boxed warnings, drug interactions, pregnancy/lactation, and monitoring.
 */
class DrugLabelClient(private val httpClient: OkHttpClient) {

    internal fun normalizeForFda(drugName: String): List<String> {
        val clean = drugName.trim()
        if (clean.length < 3) return emptyList()
        val lower = clean.lowercase()
        val aliases = when {
            lower == "valproate" || lower == "sodium valproate" -> listOf("valproic acid", "divalproex sodium", clean)
            lower == "paracetamol" -> listOf("acetaminophen", clean)
            lower == "salbutamol" -> listOf("albuterol", clean)
            lower == "adrenaline" -> listOf("epinephrine", clean)
            lower == "noradrenaline" -> listOf("norepinephrine", clean)
            lower == "lignocaine" -> listOf("lidocaine", clean)
            lower == "frusemide" -> listOf("furosemide", clean)
            lower == "pethidine" -> listOf("meperidine", clean)
            lower == "glibenclamide" -> listOf("glyburide", clean)
            lower == "thyroxine" || lower == "l-thyroxine" -> listOf("levothyroxine", clean)
            else -> listOf(clean)
        }
        return aliases.distinct()
    }

    internal fun buildOpenFdaSearchUrl(term: String, limit: Int): okhttp3.HttpUrl {
        val safeTerm = term.replace("\"", "").replace("'", "").trim()
        val searchExpr = "openfda.generic_name:\"$safeTerm\" openfda.brand_name:\"$safeTerm\" openfda.substance_name:\"$safeTerm\""
        return "${AppConfig.OPEN_FDA_BASE_URL}label.json".toHttpUrl().newBuilder()
            .addQueryParameter("search", searchExpr)
            .addQueryParameter("limit", limit.toString())
            .build()
    }

    suspend fun searchOpenFda(drugNames: List<String>, maxPerDrug: Int = 2): List<RetrievedSource> =
        withContext(Dispatchers.IO) {
            val cleaned = drugNames.map { it.trim() }.filter { it.length >= 3 }.distinct().take(4)
            if (cleaned.isEmpty()) return@withContext emptyList()

            val results = mutableListOf<RetrievedSource>()
            for (drug in cleaned) {
                var foundForDrug = false
                for (candidateName in normalizeForFda(drug)) {
                    if (foundForDrug) break
                    val url = buildOpenFdaSearchUrl(candidateName, maxPerDrug)

                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "${AppConfig.APP_NAME}/1.0")
                        .build()

                    try {
                        httpClient.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) return@use
                            val body = response.body?.string().orEmpty()
                            if (body.isBlank()) return@use
                            val root = JSONObject(body)
                            val arr = root.optJSONArray("results") ?: return@use
                            for (i in 0 until arr.length()) {
                                val item = arr.optJSONObject(i) ?: continue
                                val openFda = item.optJSONObject("openfda")
                                val genericName = openFda?.optJSONArray("generic_name")?.optString(0)
                                    ?.ifBlank { candidateName } ?: candidateName
                                val brandName = openFda?.optJSONArray("brand_name")?.optString(0).orEmpty()
                                val pharmClass = openFda?.optJSONArray("pharm_class_epc")?.optString(0).orEmpty()
                                val manufacturer = openFda?.optJSONArray("manufacturer_name")?.optString(0)
                                    ?.ifBlank { "US FDA Drug Label" } ?: "US FDA Drug Label"
                                val setId = item.optString("set_id").ifBlank {
                                    openFda?.optJSONArray("spl_set_id")?.optString(0).orEmpty()
                                }
                                val effectiveTime = item.optString("effective_time")
                                val year = effectiveTime.take(4).toIntOrNull()

                                val sections = buildString {
                                    if (pharmClass.isNotBlank()) append("Class: $pharmClass. ")
                                    appendSection("BOXED WARNING", item.optJSONArray("boxed_warning"), 500)
                                    appendSection("INDICATIONS", item.optJSONArray("indications_and_usage"), 450)
                                    appendSection("DOSAGE & ADMINISTRATION", item.optJSONArray("dosage_and_administration"), 650)
                                    appendSection("CONTRAINDICATIONS", item.optJSONArray("contraindications"), 400)
                                    appendSection("WARNINGS", item.optJSONArray("warnings_and_cautions") ?: item.optJSONArray("warnings"), 450)
                                    appendSection("DRUG INTERACTIONS", item.optJSONArray("drug_interactions"), 550)
                                    appendSection("SPECIFIC POPULATIONS / RENAL / HEPATIC", item.optJSONArray("use_in_specific_populations") ?: item.optJSONArray("pregnancy"), 450)
                                    appendSection("ADVERSE REACTIONS", item.optJSONArray("adverse_reactions"), 350)
                                }.trim()

                                if (sections.isBlank()) continue
                                foundForDrug = true
                                val titleStr = buildString {
                                    append("FDA Prescribing Label: $genericName")
                                    if (brandName.isNotBlank() && !brandName.equals(genericName, ignoreCase = true)) {
                                        append(" ($brandName)")
                                    }
                                }
                                val urlLink = if (setId.isNotBlank()) {
                                    "https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=$setId"
                                } else {
                                    "https://open.fda.gov/apis/drug/label/"
                                }
                                results.add(
                                    RetrievedSource(
                                        id = "",
                                        displayIndex = 0,
                                        sourceType = SourceType.OPEN_FDA,
                                        title = titleStr,
                                        authors = manufacturer,
                                        journal = "openFDA / DailyMed SPL",
                                        year = year,
                                        url = urlLink,
                                        abstractText = sections,
                                        evidenceLevel = EvidenceLevel.LABEL_REGULATORY
                                    )
                                )
                            }
                        }
                    } catch (_: Exception) {
                        // Partial per-drug failure allowed
                    }
                }
            }
            results.distinctBy { it.url + "|" + it.title }
        }

    suspend fun searchDailyMed(drugNames: List<String>, maxPerDrug: Int = 2): List<RetrievedSource> =
        withContext(Dispatchers.IO) {
            val cleaned = drugNames.map { it.trim() }.filter { it.length >= 3 }.distinct().take(3)
            if (cleaned.isEmpty()) return@withContext emptyList()

            val results = mutableListOf<RetrievedSource>()
            for (drug in cleaned) {
                var found = false
                for (candidateName in normalizeForFda(drug)) {
                    if (found) break
                    val url = "${AppConfig.DAILYMED_BASE_URL}spls.json".toHttpUrl().newBuilder()
                        .addQueryParameter("drug_name", candidateName)
                        .addQueryParameter("pagesize", maxPerDrug.toString())
                        .build()

                    val request = Request.Builder()
                        .url(url)
                        .header("User-Agent", "${AppConfig.APP_NAME}/1.0")
                        .build()

                    try {
                        httpClient.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) return@use
                            val body = response.body?.string().orEmpty()
                            if (body.isBlank()) return@use
                            val root = JSONObject(body)
                            val data = root.optJSONArray("data") ?: return@use
                            for (i in 0 until data.length()) {
                                val obj = data.optJSONObject(i) ?: continue
                                val setId = obj.optString("setid").takeIf { it.isNotBlank() } ?: continue
                                val title = obj.optString("title").ifBlank { "DailyMed SPL: $candidateName" }
                                val published = obj.optString("published_date")
                                val year = Regex("""\b(19|20)\d{2}\b""").find(published)?.value?.toIntOrNull()
                                found = true
                                results.add(
                                    RetrievedSource(
                                        id = "",
                                        displayIndex = 0,
                                        sourceType = SourceType.DAILYMED,
                                        title = "DailyMed SPL: $title",
                                        authors = "NIH National Library of Medicine DailyMed",
                                        journal = "DailyMed Structured Product Labeling",
                                        year = year,
                                        url = "https://dailymed.nlm.nih.gov/dailymed/drugInfo.cfm?setid=$setId",
                                        abstractText = "Structured Product Label (SPL) entry for $candidateName. Title: $title. Published: $published. Set ID: $setId.",
                                        evidenceLevel = EvidenceLevel.LABEL_REGULATORY
                                    )
                                )
                            }
                        }
                    } catch (_: Exception) {
                        // Partial failure allowed
                    }
                }
            }
            results.distinctBy { it.url }
        }

    private fun StringBuilder.appendSection(header: String, array: JSONArray?, maxChars: Int) {
        val raw = array?.optString(0)?.trim().orEmpty()
        if (raw.isNotBlank()) {
            val compact = raw.replace(Regex("\\s+"), " ").take(maxChars)
            append("$header: $compact ")
        }
    }
}
