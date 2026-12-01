package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.config.AppConfig
import com.example.domain.engine.CitationFormatter
import com.example.domain.model.ClinicalAnswerRecord

/**
 * Exports a ClinicalAnswerRecord to PDF via Android's native PrintManager,
 * opens external citation URLs safely, and triggers clinical error report mailto intents.
 */
object ClinicalExportHelper {

    fun exportToPdf(context: Context, record: ClinicalAnswerRecord) {
        val html = CitationFormatter.formatPrintableHtml(record)
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false
            override fun onPageFinished(view: WebView, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val safeTitle = record.query.take(36).replace(Regex("[^A-Za-z0-9 ]"), "").ifBlank { "Summary" }
                val jobName = "${AppConfig.APP_NAME}_$safeTitle"
                val adapter = view.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    fun sharePlainText(context: Context, record: ClinicalAnswerRecord) {
        val text = CitationFormatter.formatPlainTextReport(record)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${AppConfig.APP_NAME}: ${record.query.take(80)}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share clinical evidence summary"))
    }

    fun openExternalUrl(context: Context, url: String) {
        if (url.isBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    fun dialHelpline(context: Context, number: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
            context.startActivity(intent)
        }
    }

    fun reportErrorViaEmail(context: Context, record: ClinicalAnswerRecord) {
        val body = buildString {
            appendLine("Please describe the citation or clinical discrepancy (do NOT include any patient identifiers):")
            appendLine()
            appendLine("---")
            appendLine("Query: ${record.query}")
            appendLine("Mode: ${record.mode.label} | Specialty: ${record.specialty.displayName}")
            appendLine("Sources retrieved: ${record.sources.size}")
            appendLine("Searched on: ${CitationFormatter.formatDate(record.searchedAtEpochMs)}")
        }
        val uri = Uri.parse(
            "mailto:${AppConfig.REPORT_EMAIL}" +
                "?subject=${Uri.encode("[${AppConfig.APP_NAME} Error Report] ${record.query.take(60)}")}" +
                "&body=${Uri.encode(body)}"
        )
        runCatching {
            context.startActivity(Intent(Intent.ACTION_SENDTO, uri))
        }
    }
}
