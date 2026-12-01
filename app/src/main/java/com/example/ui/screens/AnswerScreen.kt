package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AppConfig
import com.example.domain.engine.CitationFormatter
import com.example.domain.model.ClinicalAnswerRecord
import com.example.domain.model.FeedbackVote
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceOutcome
import com.example.ui.components.CitationPreviewBottomSheet
import com.example.ui.components.CitedText
import com.example.ui.components.ClinicalDisclaimerBanner
import com.example.ui.components.CollapsibleClinicalCard
import com.example.ui.components.ConfidenceBadge
import com.example.ui.components.EmergencyCrisisBanner
import com.example.ui.components.EvidenceLevelBadge
import com.example.ui.theme.MonoCitationStyle
import com.example.ui.util.ClinicalExportHelper
import com.example.ui.viewmodel.AnswerLanguage
import com.example.ui.viewmodel.AnswerUiState
import com.example.ui.viewmodel.EvidenceUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnswerScreen(
    state: EvidenceUiState,
    onBack: () -> Unit,
    onRetry: (String) -> Unit,
    onFollowUpInputChange: (String) -> Unit,
    onSubmitFollowUp: (String?) -> Unit,
    onToggleSave: () -> Unit,
    onVoteFeedback: (FeedbackVote) -> Unit,
    onSelectLanguage: (AnswerLanguage) -> Unit,
    onOpenCitation: (RetrievedSource) -> Unit,
    onCloseCitation: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val successRecord = (state.answerState as? AnswerUiState.Success)?.record

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = successRecord?.mode?.label ?: state.selectedMode.label,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = successRecord?.specialty?.displayName ?: state.selectedSpecialty.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("answer_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to search")
                    }
                },
                actions = {
                    if (successRecord != null) {
                        IconButton(
                            onClick = onToggleSave,
                            modifier = Modifier.testTag("save_to_library_button")
                        ) {
                            Icon(
                                imageVector = if (successRecord.isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (successRecord.isSaved) "Remove from Library" else "Save to Library",
                                tint = if (successRecord.isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { ClinicalExportHelper.sharePlainText(context, successRecord) },
                            modifier = Modifier.testTag("share_answer_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share evidence summary")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (successRecord != null && !successRecord.analysis.isHarmfulRequest) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.followUpInput,
                            onValueChange = onFollowUpInputChange,
                            placeholder = { Text("Ask a follow-up (keeps context)…", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { onSubmitFollowUp(null) }),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("followup_input")
                        )
                        IconButton(
                            onClick = { onSubmitFollowUp(null) },
                            enabled = state.followUpInput.isNotBlank(),
                            modifier = Modifier.testTag("followup_send_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send follow-up",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val ui = state.answerState) {
                AnswerUiState.Idle -> Unit

                is AnswerUiState.Loading -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        item { PipelineLoadingView(progress = ui.progress) }
                    }
                }

                is AnswerUiState.Error -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .padding(24.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = "Error",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Unable to complete evidence retrieval",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = ui.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { onRetry(ui.query) },
                            modifier = Modifier.testTag("retry_search_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry Search")
                        }
                    }
                }

                is AnswerUiState.Success -> {
                    val record = ui.record
                    AnswerSuccessBody(
                        record = record,
                        threadSize = state.threadHistory.size,
                        selectedLanguage = state.answerLanguage,
                        isTranslating = state.isTranslating,
                        translationError = state.translationError,
                        onSelectLanguage = onSelectLanguage,
                        onOpenCitation = onOpenCitation,
                        onCopyVancouver = {
                            val txt = CitationFormatter.formatPlainTextReport(record)
                            clipboard.setText(AnnotatedString(txt))
                            onShowMessage("Copied clinical answer with Vancouver references")
                        },
                        onExportPdf = {
                            ClinicalExportHelper.exportToPdf(context, record)
                        },
                        onReportError = {
                            ClinicalExportHelper.reportErrorViaEmail(context, record)
                        },
                        onVoteFeedback = onVoteFeedback,
                        onSubmitFollowUp = { q -> onSubmitFollowUp(q) },
                        onRefreshLive = { onRetry(record.query) },
                        onOpenExternalUrl = { url -> ClinicalExportHelper.openExternalUrl(context, url) },
                        onCallTeleManas = { ClinicalExportHelper.dialHelpline(context, AppConfig.INDIA_HELPLINE_TELE_MANAS) },
                        onCallEmergency = { ClinicalExportHelper.dialHelpline(context, AppConfig.INDIA_HELPLINE_EMERGENCY) }
                    )
                }
            }
        }
    }

    // Citation Preview Modal Bottom Sheet
    val previewSource = state.previewSource
    if (previewSource != null && successRecord != null) {
        val highlightTerms = buildList {
            addAll(successRecord.analysis.drugNames)
            addAll(successRecord.analysis.pico.intervention.split(" "))
            addAll(successRecord.analysis.pico.outcome.split(" "))
            addAll(successRecord.analysis.englishQuery.split(" "))
        }.filter { it.length >= 4 }.distinct()

        CitationPreviewBottomSheet(
            source = previewSource,
            queryHighlightTerms = highlightTerms,
            onDismiss = onCloseCitation,
            onOpenUrl = { url -> ClinicalExportHelper.openExternalUrl(context, url) }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnswerSuccessBody(
    record: ClinicalAnswerRecord,
    threadSize: Int,
    selectedLanguage: AnswerLanguage,
    isTranslating: Boolean,
    translationError: String?,
    onSelectLanguage: (AnswerLanguage) -> Unit,
    onOpenCitation: (RetrievedSource) -> Unit,
    onCopyVancouver: () -> Unit,
    onExportPdf: () -> Unit,
    onReportError: () -> Unit,
    onVoteFeedback: (FeedbackVote) -> Unit,
    onSubmitFollowUp: (String) -> Unit,
    onRefreshLive: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onCallTeleManas: () -> Unit,
    onCallEmergency: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
    ) {
        // Emergency / Crisis Banner (India Tele-MANAS 14416)
        if (record.analysis.isRedFlagEmergency) {
            item {
                EmergencyCrisisBanner(
                    onCallTeleManas = onCallTeleManas,
                    onCallEmergency = onCallEmergency
                )
            }
        }

        // Clinical Query Header & Metadata
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = record.query,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!record.analysis.originalLanguage.equals("English", ignoreCase = true) &&
                    record.analysis.englishQuery.isNotBlank() &&
                    !record.analysis.englishQuery.equals(record.query, ignoreCase = true)
                ) {
                    Text(
                        text = "Translated from ${record.analysis.originalLanguage}: ${record.analysis.englishQuery}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetaPill("Searched on ${CitationFormatter.formatDate(record.searchedAtEpochMs)}")
                    MetaPill("${record.sources.size} verified sources")
                    if (record.fromCache) MetaPill("7-day local cache")
                    if (threadSize > 1) MetaPill("Thread turn #$threadSize")
                    if (record.validationReport.strippedClaims > 0) {
                        MetaPill("Validator stripped ${record.validationReport.strippedClaims} uncited claim(s)")
                    }
                }
            }
        }

        // Mandatory Clinical Disclaimer on EVERY answer
        item { ClinicalDisclaimerBanner() }

        // Source Status Bar (Transparent partial failures / timeouts)
        if (record.sourceStatuses.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(record.sourceStatuses.filter { it.outcome !is SourceOutcome.Skipped }) { entry ->
                        val (label, isIssue) = when (val o = entry.outcome) {
                            is SourceOutcome.Success -> "${entry.sourceType.displayName}: ${o.count}" to false
                            SourceOutcome.TimedOut -> "${entry.sourceType.displayName}: timed out" to true
                            is SourceOutcome.Failed -> "${entry.sourceType.displayName}: unavailable" to true
                            SourceOutcome.Skipped -> "" to false
                        }
                        Surface(
                            color = if (isIssue) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                            },
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isIssue) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Bar (Copy Vancouver, PDF, Translate, Refresh Live)
        if (!record.analysis.isHarmfulRequest && record.sources.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        AssistChip(
                            onClick = onCopyVancouver,
                            label = { Text("Copy Vancouver") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("copy_vancouver_button")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onExportPdf,
                            label = { Text("Export PDF") },
                            leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("export_pdf_button")
                        )
                    }
                    if (record.fromCache) {
                        item {
                            AssistChip(
                                onClick = onRefreshLive,
                                label = { Text("Refresh Live") },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }

            // Translation Bar (English / Hindi / Gujarati)
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.Rounded.Translate,
                        contentDescription = "Translate answer",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    AnswerLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("translate_${lang.name.lowercase()}_chip")
                        )
                    }
                    if (isTranslating) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    }
                }
                if (!translationError.isNullOrBlank()) {
                    Text(
                        text = translationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Translated view card if Hindi or Gujarati selected
        if (selectedLanguage != AnswerLanguage.ENGLISH) {
            val translatedText = when (selectedLanguage) {
                AnswerLanguage.HINDI -> record.translatedHindi
                AnswerLanguage.GUJARATI -> record.translatedGujarati
                AnswerLanguage.ENGLISH -> null
            }
            if (!translatedText.isNullOrBlank()) {
                item {
                    CollapsibleClinicalCard(
                        title = "${selectedLanguage.label} Translation (Citations Preserved)",
                        icon = Icons.Rounded.Translate,
                        accentContainer = true
                    ) {
                        CitedText(
                            text = translatedText,
                            sources = record.sources,
                            onCitationClick = onOpenCitation,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }

        // Empty-Result Transparency Panel (§8)
        if (record.sources.isEmpty() && !record.analysis.isHarmfulRequest) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "Insufficient Evidence Found",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = record.answer.bottomLine,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (record.analysis.searchQueries.isNotEmpty()) {
                            Text(
                                text = "Generated PubMed / Europe PMC Queries (Transparency):",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            record.analysis.searchQueries.forEach { q ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = q,
                                        style = MonoCitationStyle,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Tips: Use generic INN drug names (e.g., paracetamol, salbutamol), simplify abbreviations, or broaden the specialty filter to All Specialties.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 1. BOTTOM LINE CARD (§4.5)
        item {
            CollapsibleClinicalCard(
                title = "Bottom Line",
                icon = Icons.Rounded.FactCheck,
                accentContainer = true,
                trailingBadge = { ConfidenceBadge(record.answer.confidence) }
            ) {
                CitedText(
                    text = record.answer.bottomLine,
                    sources = record.sources,
                    onCitationClick = onOpenCitation,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium)
                )
                if (record.answer.confidenceReason.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Confidence basis: ${record.answer.confidenceReason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Mode-Specific Structured Cards (Drug Info, Compare, Interactions)
        record.answer.drugCard?.let { card ->
            item {
                StructuredDrugCardView(
                    drugCard = card,
                    sources = record.sources,
                    onCitationClick = onOpenCitation
                )
            }
        }
        if (record.answer.comparisonRows.isNotEmpty()) {
            item {
                ComparisonTableView(
                    optionAName = record.answer.comparisonOptionAName ?: "Option A",
                    optionBName = record.answer.comparisonOptionBName ?: "Option B",
                    rows = record.answer.comparisonRows,
                    sources = record.sources,
                    onCitationClick = onOpenCitation
                )
            }
        }
        if (record.answer.interactionFindings.isNotEmpty()) {
            item {
                InteractionFindingsView(
                    findings = record.answer.interactionFindings,
                    sources = record.sources,
                    onCitationClick = onOpenCitation
                )
            }
        }

        // 2. KEY EVIDENCE POINTS (§4.5)
        if (record.answer.keyPoints.isNotEmpty()) {
            item {
                CollapsibleClinicalCard(
                    title = "Key Evidence Points",
                    icon = Icons.Rounded.CheckCircle
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        record.answer.keyPoints.forEach { pt ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                CitedText(
                                    text = pt.text,
                                    sources = record.sources,
                                    onCitationClick = onOpenCitation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. EVIDENCE SUMMARY (§4.5)
        if (record.answer.evidenceSummary.isNotBlank()) {
            item {
                CollapsibleClinicalCard(
                    title = "Evidence Summary",
                    icon = Icons.Rounded.Science
                ) {
                    CitedText(
                        text = record.answer.evidenceSummary,
                        sources = record.sources,
                        onCitationClick = onOpenCitation,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // 4. INDIA CONTEXT (§4.5 — shown ONLY if retrieved & grounded)
        if (!record.answer.indiaContext.isNullOrBlank()) {
            item {
                CollapsibleClinicalCard(
                    title = "India Clinical Context & Guidelines",
                    icon = Icons.Rounded.Public
                ) {
                    CitedText(
                        text = record.answer.indiaContext,
                        sources = record.sources,
                        onCitationClick = onOpenCitation,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // 5. DOSING & SAFETY (§4.5 — shown ONLY if from label/guideline sources)
        if (!record.answer.dosingAndSafety.isNullOrBlank()) {
            item {
                CollapsibleClinicalCard(
                    title = "Dosing & Safety",
                    icon = Icons.Rounded.HealthAndSafety
                ) {
                    CitedText(
                        text = record.answer.dosingAndSafety,
                        sources = record.sources,
                        onCitationClick = onOpenCitation,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // 6. CONFLICTS & UNCERTAINTY (§4.5)
        if (record.answer.conflictsOrUncertainty.isNotBlank()) {
            item {
                CollapsibleClinicalCard(
                    title = "Conflicts, Uncertainty & Limitations",
                    icon = Icons.Rounded.WarningAmber
                ) {
                    CitedText(
                        text = record.answer.conflictsOrUncertainty,
                        sources = record.sources,
                        onCitationClick = onOpenCitation,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // 7. FOLLOW-UP QUESTIONS
        if (record.answer.followUpQuestions.isNotEmpty()) {
            item {
                CollapsibleClinicalCard(
                    title = "Suggested Follow-up Questions",
                    icon = Icons.Rounded.Forum
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        record.answer.followUpQuestions.forEachIndexed { idx, fq ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSubmitFollowUp(fq) }
                                    .testTag("suggested_followup_$idx")
                            ) {
                                Text(
                                    text = fq,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. VERIFIED REFERENCES (Built strictly from fetched metadata!)
        if (record.sources.isNotEmpty()) {
            item {
                CollapsibleClinicalCard(
                    title = "Verified References (${record.sources.size})",
                    icon = Icons.Rounded.LibraryBooks
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        record.sources.forEachIndexed { idx, src ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Column(
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenCitation(src) }
                                    .padding(vertical = 4.dp)
                                    .testTag("reference_item_${src.displayIndex}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "[${src.displayIndex}]",
                                        style = MonoCitationStyle.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    EvidenceLevelBadge(src.evidenceLevel)
                                    Spacer(Modifier.weight(1f))
                                    IconButton(
                                        onClick = { onOpenExternalUrl(src.url) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Open source ${src.displayIndex}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = src.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${src.authors} · ${src.journal}${src.year?.let { " ($it)" }.orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${src.externalIdentifierLabel} · Tap to preview abstract",
                                    style = MonoCitationStyle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Feedback & Error Reporting Row (No server storage)
        if (!record.analysis.isHarmfulRequest) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Helpful?",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(
                                onClick = { onVoteFeedback(FeedbackVote.UP) },
                                modifier = Modifier.testTag("feedback_thumbs_up")
                            ) {
                                Icon(
                                    Icons.Rounded.ThumbUp,
                                    contentDescription = "Helpful",
                                    tint = if (record.feedback == FeedbackVote.UP) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onVoteFeedback(FeedbackVote.DOWN) },
                                modifier = Modifier.testTag("feedback_thumbs_down")
                            ) {
                                Icon(
                                    Icons.Rounded.ThumbDown,
                                    contentDescription = "Not helpful",
                                    tint = if (record.feedback == FeedbackVote.DOWN) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onReportError,
                            modifier = Modifier.testTag("report_error_button")
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Report Error", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Transparent search queries footer for clinical auditability
        if (record.analysis.searchQueries.isNotEmpty() && record.sources.isNotEmpty()) {
            item {
                CollapsibleClinicalCard(
                    title = "Retrieval Transparency (Search Queries & PICO)",
                    icon = Icons.Rounded.MenuBook,
                    initiallyExpanded = false
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Question type: ${record.analysis.questionType} · Model: ${record.modelUsed.ifBlank { AppConfig.DEFAULT_FLASH_MODEL }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val pico = record.analysis.pico
                        if (pico.population.isNotBlank() || pico.intervention.isNotBlank()) {
                            Text(
                                text = "PICO — P: ${pico.population.ifBlank { "—" }} | I: ${pico.intervention.ifBlank { "—" }} | C: ${pico.comparator.ifBlank { "—" }} | O: ${pico.outcome.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        record.analysis.searchQueries.forEach { q ->
                            Text(text = "• $q", style = MonoCitationStyle)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetaPill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
