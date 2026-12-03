package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Lightbulb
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.components.BottomLineCallout
import com.example.ui.components.CitationPreviewBottomSheet
import com.example.ui.components.CitedText
import com.example.ui.components.ClinicalDisclaimerBanner
import com.example.ui.components.ClinicalTintedCallout
import com.example.ui.components.EditorialSection
import com.example.ui.components.EmergencyCrisisBanner
import com.example.ui.components.EvidenceLevelBadge
import com.example.ui.components.queryModeTileTone
import com.example.ui.theme.EditorialKickerStyle
import com.example.ui.theme.LocalClinicalTiles
import com.example.ui.theme.MonoCitationStyle
import com.example.ui.util.ClinicalExportHelper
import com.example.ui.viewmodel.AnswerLanguage
import com.example.ui.viewmodel.AnswerUiState
import com.example.ui.viewmodel.EvidenceUiState

@OptIn(ExperimentalMaterial3Api::class)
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
    onSelectQuizOption: (String, Int, Int) -> Unit,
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
            Column {
                val activeMode = successRecord?.mode ?: state.selectedMode
                val modeTone = queryModeTileTone(activeMode)
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = modeTone.bg,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, modeTone.border)
                            ) {
                                Text(
                                    text = activeMode.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = modeTone.fg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = successRecord?.specialty?.displayName ?: state.selectedSpecialty.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("answer_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to search",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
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
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "Share evidence summary",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            if (successRecord != null && !successRecord.analysis.isHarmfulRequest) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.followUpInput,
                                onValueChange = onFollowUpInputChange,
                                placeholder = {
                                    Text(
                                        "Ask a follow-up question…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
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
                                    tint = if (state.followUpInput.isNotBlank()) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    }
                                )
                            }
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
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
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
                            .widthIn(max = 520.dp)
                            .padding(28.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ErrorOutline,
                            contentDescription = "Error",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Unable to complete retrieval",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = ui.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { onRetry(ui.query) },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.testTag("retry_search_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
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
                        selectedQuizOption = state.quizSelections[record.id],
                        onSelectLanguage = onSelectLanguage,
                        onSelectQuizOption = { optIdx, correctIdx ->
                            onSelectQuizOption(record.id, optIdx, correctIdx)
                        },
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

@Composable
private fun AnswerSuccessBody(
    record: ClinicalAnswerRecord,
    threadSize: Int,
    selectedLanguage: AnswerLanguage,
    isTranslating: Boolean,
    translationError: String?,
    selectedQuizOption: Int?,
    onSelectLanguage: (AnswerLanguage) -> Unit,
    onSelectQuizOption: (Int, Int) -> Unit,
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
    val tiles = LocalClinicalTiles.current

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
    ) {
        // Emergency / Crisis Banner (India Tele-MANAS 14416)
        if (record.analysis.isRedFlagEmergency) {
            item {
                EmergencyCrisisBanner(
                    onCallTeleManas = onCallTeleManas,
                    onCallEmergency = onCallEmergency,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        }

        // Editorial Question Title + Single-Line Metadata + Utility Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = record.query,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (!record.analysis.originalLanguage.equals("English", ignoreCase = true) &&
                    record.analysis.englishQuery.isNotBlank() &&
                    !record.analysis.englishQuery.equals(record.query, ignoreCase = true)
                ) {
                    Text(
                        text = "Query (${record.analysis.originalLanguage}): ${record.analysis.englishQuery}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val metaParts = buildList {
                    add(CitationFormatter.formatDate(record.searchedAtEpochMs))
                    add("${record.sources.size} verified sources")
                    if (record.fromCache) add("7-day cache")
                    if (threadSize > 1) add("Follow-up #$threadSize")
                    if (record.validationReport.strippedClaims > 0) {
                        add("${record.validationReport.strippedClaims} uncited stripped")
                    }
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val activeStatuses = record.sourceStatuses.filter { it.outcome !is SourceOutcome.Skipped }
                if (activeStatuses.isNotEmpty()) {
                    val okSummary = activeStatuses.mapNotNull { entry ->
                        val o = entry.outcome as? SourceOutcome.Success ?: return@mapNotNull null
                        if (o.count > 0) "${entry.sourceType.displayName} (${o.count})" else null
                    }
                    val issueSummary = activeStatuses.mapNotNull { entry ->
                        when (entry.outcome) {
                            SourceOutcome.TimedOut -> "${entry.sourceType.displayName} timed out"
                            is SourceOutcome.Failed -> "${entry.sourceType.displayName} unavailable"
                            else -> null
                        }
                    }
                    if (okSummary.isNotEmpty()) {
                        Text(
                            text = "Indexed: ${okSummary.joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                        )
                    }
                    if (issueSummary.isNotEmpty()) {
                        Text(
                            text = "Partial retrieval: ${issueSummary.joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                // Single-row compact utility strip (Language + Copy + PDF + Refresh)
                if (!record.analysis.isHarmfulRequest && record.sources.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        AnswerLanguage.entries.forEach { lang ->
                            item {
                                val selected = selectedLanguage == lang
                                Surface(
                                    color = if (selected) tiles.indigo.bg else MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) tiles.indigo.border else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onSelectLanguage(lang) }
                                        .testTag("translate_${lang.name.lowercase()}_chip")
                                ) {
                                    Text(
                                        text = lang.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) tiles.indigo.fg else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (isTranslating) {
                            item {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(14.dp)
                                )
                            }
                        }

                        item {
                            MinimalActionPill(
                                label = "Copy",
                                icon = Icons.Rounded.ContentCopy,
                                onClick = onCopyVancouver,
                                tag = "copy_vancouver_button"
                            )
                        }
                        item {
                            MinimalActionPill(
                                label = "PDF",
                                icon = Icons.Rounded.PictureAsPdf,
                                onClick = onExportPdf,
                                tag = "export_pdf_button"
                            )
                        }
                        if (record.fromCache) {
                            item {
                                MinimalActionPill(
                                    label = "Refresh",
                                    icon = Icons.Rounded.Refresh,
                                    onClick = onRefreshLive,
                                    tag = "refresh_live_button"
                                )
                            }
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
            Spacer(Modifier.height(14.dp))
        }

        // Mandatory Clinical Disclaimer (restrained, crisp)
        item {
            ClinicalDisclaimerBanner()
            Spacer(Modifier.height(16.dp))
        }

        // Optional Hindi / Gujarati Translated View
        if (selectedLanguage != AnswerLanguage.ENGLISH) {
            val translatedText = when (selectedLanguage) {
                AnswerLanguage.HINDI -> record.translatedHindi
                AnswerLanguage.GUJARATI -> record.translatedGujarati
                AnswerLanguage.ENGLISH -> null
            }
            if (!translatedText.isNullOrBlank()) {
                item {
                    EditorialSection(
                        title = "${selectedLanguage.label} Translation",
                        kicker = "CITATIONS PRESERVED",
                        icon = Icons.Rounded.Translate,
                        accentTone = tiles.indigo,
                        showTopDivider = true
                    ) {
                        ClinicalTintedCallout(tone = tiles.indigo) {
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
        }

        // Empty-Result Transparency Block
        if (record.sources.isEmpty() && !record.analysis.isHarmfulRequest) {
            item {
                ClinicalTintedCallout(
                    tone = tiles.coral,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "INSUFFICIENT EVIDENCE FOUND",
                            style = EditorialKickerStyle,
                            color = tiles.coral.fg
                        )
                        Text(
                            text = record.answer.bottomLine,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (record.analysis.searchQueries.isNotEmpty()) {
                            Text(
                                text = "Executed search queries",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            record.analysis.searchQueries.forEach { q ->
                                Text(
                                    text = q,
                                    style = MonoCitationStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "Tip: Use generic INN drug names (paracetamol, salbutamol) or switch specialty to All Specialties.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 1. BOTTOM LINE EDITORIAL CALLOUT (Primary Teal Anchor)
        item {
            BottomLineCallout(
                confidence = record.answer.confidence,
                confidenceReason = record.answer.confidenceReason,
                bottomLineText = record.answer.bottomLine,
                sources = record.sources,
                onCitationClick = onOpenCitation
            )
            Spacer(Modifier.height(14.dp))
        }

        // 1b. VALIDATION & EVIDENCE AUDIT (Complete citation & database verification)
        if (!record.analysis.isHarmfulRequest && record.sources.isNotEmpty()) {
            item {
                ValidationAuditCard(
                    report = record.validationReport,
                    sourceStatuses = record.sourceStatuses,
                    modelUsed = record.modelUsed
                )
            }
        }

        // Mode-Specific Structured Sections (Drug, Compare, Interactions)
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

        // 2. KEY EVIDENCE POINTS (Cobalt accent)
        if (record.answer.keyPoints.isNotEmpty()) {
            item {
                EditorialSection(
                    title = "Key Points",
                    icon = Icons.Rounded.CheckCircle,
                    accentTone = tiles.cobalt
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        record.answer.keyPoints.forEach { pt ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 9.dp, end = 10.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(tiles.cobalt.accent)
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

        // 3. EVIDENCE SUMMARY (Teal accent)
        if (record.answer.evidenceSummary.isNotBlank()) {
            item {
                EditorialSection(
                    title = "Evidence Summary",
                    icon = Icons.Rounded.Science,
                    accentTone = tiles.teal
                ) {
                    CitedText(
                        text = record.answer.evidenceSummary,
                        sources = record.sources,
                        onCitationClick = onOpenCitation,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }

        // 4. INDIA CLINICAL CONTEXT (Emerald callout — shown only when grounded)
        if (!record.answer.indiaContext.isNullOrBlank()) {
            item {
                EditorialSection(
                    title = "India Context & Guidelines",
                    kicker = "INDIA SPECIFIC",
                    icon = Icons.Rounded.Public,
                    accentTone = tiles.emerald
                ) {
                    ClinicalTintedCallout(tone = tiles.emerald) {
                        CitedText(
                            text = record.answer.indiaContext,
                            sources = record.sources,
                            onCitationClick = onOpenCitation,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // 5. DOSING & SAFETY (Amber callout — shown only when sourced)
        if (!record.answer.dosingAndSafety.isNullOrBlank()) {
            item {
                EditorialSection(
                    title = "Dosing & Safety",
                    kicker = "CLINICAL CAUTION",
                    icon = Icons.Rounded.HealthAndSafety,
                    accentTone = tiles.amber
                ) {
                    ClinicalTintedCallout(tone = tiles.amber) {
                        CitedText(
                            text = record.answer.dosingAndSafety,
                            sources = record.sources,
                            onCitationClick = onOpenCitation,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // 5b. CLINICAL PEARLS & PITFALLS (CME / Knowledge Building)
        if (record.answer.clinicalPearls.isNotEmpty()) {
            item {
                EditorialSection(
                    title = "Clinical Pearls & Pitfalls",
                    kicker = "CLINICAL KNOWLEDGE",
                    icon = Icons.Rounded.Lightbulb,
                    accentTone = tiles.emerald
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        record.answer.clinicalPearls.forEach { pearl ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 9.dp, end = 10.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(tiles.emerald.accent)
                                )
                                CitedText(
                                    text = pearl.text,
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

        // 5c. INTERACTIVE KNOWLEDGE CHECK (CME MCQ)
        record.answer.quizQuestion?.let { quiz ->
            item {
                ClinicalKnowledgeQuizCard(
                    quiz = quiz,
                    selectedOption = selectedQuizOption,
                    sources = record.sources,
                    onSelectOption = { idx -> onSelectQuizOption(idx, quiz.correctOptionIndex) },
                    onCitationClick = onOpenCitation
                )
            }
        }

        // 6. CONFLICTS & UNCERTAINTY (Coral accent)
        if (record.answer.conflictsOrUncertainty.isNotBlank()) {
            item {
                EditorialSection(
                    title = "Conflicts & Limitations",
                    icon = Icons.Rounded.WarningAmber,
                    accentTone = tiles.coral
                ) {
                    CitedText(
                        text = record.answer.conflictsOrUncertainty,
                        sources = record.sources,
                        onCitationClick = onOpenCitation,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 7. FOLLOW-UP QUESTIONS (Indigo tinted tiles)
        if (record.answer.followUpQuestions.isNotEmpty()) {
            item {
                EditorialSection(
                    title = "Follow-up Questions",
                    icon = Icons.Rounded.Forum,
                    accentTone = tiles.indigo
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        record.answer.followUpQuestions.forEachIndexed { idx, fq ->
                            Surface(
                                color = tiles.indigo.bg.copy(alpha = 0.45f),
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, tiles.indigo.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onSubmitFollowUp(fq) }
                                    .testTag("suggested_followup_$idx")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = fq,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = tiles.indigo.fg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Ask follow-up",
                                        tint = tiles.indigo.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 8. VERIFIED REFERENCES (Cobalt bibliography with numbered index chips)
        if (record.sources.isNotEmpty()) {
            item {
                EditorialSection(
                    title = "References (${record.sources.size})",
                    kicker = "VERIFIED SOURCES",
                    icon = Icons.Rounded.LibraryBooks,
                    accentTone = tiles.cobalt
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        record.sources.forEachIndexed { idx, src ->
                            if (idx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onOpenCitation(src) }
                                    .padding(vertical = 4.dp)
                                    .testTag("reference_item_${src.displayIndex}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = tiles.cobalt.bg,
                                        shape = RoundedCornerShape(5.dp),
                                        border = BorderStroke(1.dp, tiles.cobalt.border)
                                    ) {
                                        Text(
                                            text = "${src.displayIndex}",
                                            style = MonoCitationStyle.copy(fontWeight = FontWeight.Bold),
                                            color = tiles.cobalt.fg,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    EvidenceLevelBadge(src.evidenceLevel)
                                    Spacer(Modifier.weight(1f))
                                    IconButton(
                                        onClick = { onOpenExternalUrl(src.url) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = "Open source ${src.displayIndex}",
                                            tint = tiles.cobalt.accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = src.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${src.authors} · ${src.journal}${src.year?.let { " ($it)" }.orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = src.externalIdentifierLabel,
                                    style = MonoCitationStyle,
                                    color = tiles.cobalt.accent
                                )
                            }
                        }
                    }
                }
            }
        }

        // 9. RETRIEVAL TRANSPARENCY (Collapsed by default)
        if (record.analysis.searchQueries.isNotEmpty() && record.sources.isNotEmpty()) {
            item {
                EditorialSection(
                    title = "Retrieval Transparency (PICO & Queries)",
                    icon = Icons.Rounded.MenuBook,
                    accentTone = tiles.teal,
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
                                text = "P: ${pico.population.ifBlank { "—" }} · I: ${pico.intervention.ifBlank { "—" }} · C: ${pico.comparator.ifBlank { "—" }} · O: ${pico.outcome.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        record.analysis.searchQueries.forEach { q ->
                            Text(
                                text = q,
                                style = MonoCitationStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 10. QUIET FEEDBACK & ERROR REPORT FOOTER
        if (!record.analysis.isHarmfulRequest) {
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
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
                                modifier = Modifier.size(17.dp)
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
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    TextButton(
                        onClick = onReportError,
                        modifier = Modifier.testTag("report_error_button")
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Report error", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun MinimalActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    tag: String
) {
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
