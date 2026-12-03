package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.config.AppConfig
import com.example.domain.engine.CitationFormatter
import com.example.domain.model.ConfidenceLevel
import com.example.domain.model.EvidenceLevel
import com.example.domain.model.QueryMode
import com.example.domain.model.RetrievedSource
import com.example.domain.model.SourceType
import com.example.ui.theme.ClinicalTileTone
import com.example.ui.theme.EditorialKickerStyle
import com.example.ui.theme.LocalClinicalTiles
import com.example.ui.theme.LocalEvidenceBadges
import com.example.ui.theme.MonoCitationStyle

@Composable
fun queryModeTileTone(mode: QueryMode): ClinicalTileTone {
    val tiles = LocalClinicalTiles.current
    return when (mode) {
        QueryMode.ASK -> tiles.teal
        QueryMode.GUIDELINES -> tiles.emerald
        QueryMode.DRUG_INFO -> tiles.cobalt
        QueryMode.INTERACTIONS -> tiles.amber
        QueryMode.COMPARE -> tiles.indigo
    }
}

@Composable
fun modeLabelTileTone(modeLabel: String): ClinicalTileTone {
    val tiles = LocalClinicalTiles.current
    return when {
        modeLabel.contains("Guide", ignoreCase = true) -> tiles.emerald
        modeLabel.contains("Drug", ignoreCase = true) -> tiles.cobalt
        modeLabel.contains("Interact", ignoreCase = true) -> tiles.amber
        modeLabel.contains("Compare", ignoreCase = true) -> tiles.indigo
        else -> tiles.teal
    }
}

@Composable
fun EvidenceLevelBadge(
    level: EvidenceLevel,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvidenceBadges.current
    val (bg, fg) = when (level) {
        EvidenceLevel.GUIDELINE -> palette.guidelineBg to palette.guidelineFg
        EvidenceLevel.SYSTEMATIC_REVIEW -> palette.metaBg to palette.metaFg
        EvidenceLevel.RCT, EvidenceLevel.CLINICAL_TRIAL -> palette.rctBg to palette.rctFg
        EvidenceLevel.COHORT, EvidenceLevel.CASE_CONTROL, EvidenceLevel.CASE_SERIES, EvidenceLevel.OTHER ->
            palette.obsBg to palette.obsFg
        EvidenceLevel.PREPRINT -> palette.preprintBg to palette.preprintFg
        EvidenceLevel.LABEL_REGULATORY -> palette.labelBg to palette.labelFg
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
    ) {
        Text(
            text = level.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp
            ),
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun ConfidenceBadge(
    level: ConfidenceLevel,
    modifier: Modifier = Modifier
) {
    val palette = LocalEvidenceBadges.current
    val (bg, fg) = when (level) {
        ConfidenceLevel.HIGH -> palette.guidelineBg to palette.guidelineFg
        ConfidenceLevel.MODERATE -> palette.obsBg to palette.obsFg
        ConfidenceLevel.LOW -> palette.preprintBg to palette.preprintFg
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = level.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

/**
 * Renders clinical prose with tappable inline numeric citation pills [1][2].
 * Tapping any pill opens the exact retrieved source abstract in a bottom sheet.
 */
@Composable
fun CitedText(
    text: String,
    sources: List<RetrievedSource>,
    onCitationClick: (RetrievedSource) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    val sourceByIndex = remember(sources) { sources.associateBy { it.displayIndex } }
    val segments = remember(text) { CitationFormatter.parseInlineCitations(text) }

    val inlineContentMap = remember(segments, sourceByIndex) {
        val map = mutableMapOf<String, InlineTextContent>()
        segments.forEach { seg ->
            val idx = seg.citationIndex ?: return@forEach
            val key = "cite_$idx"
            if (key !in map) {
                val src = sourceByIndex[idx]
                map[key] = InlineTextContent(
                    placeholder = Placeholder(
                        width = if (idx >= 10) 26.sp else 21.sp,
                        height = 17.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                    )
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(horizontal = 1.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable(enabled = src != null) {
                                if (src != null) onCitationClick(src)
                            }
                            .testTag("inline_citation_$idx")
                    ) {
                        Text(
                            text = "$idx",
                            style = MonoCitationStyle.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
        map
    }

    val annotated = remember(segments) {
        buildAnnotatedString {
            segments.forEach { seg ->
                val idx = seg.citationIndex
                if (idx != null) {
                    appendInlineContent("cite_$idx", seg.text)
                } else {
                    append(seg.text)
                }
            }
        }
    }

    Text(
        text = annotated,
        inlineContent = inlineContentMap,
        style = style,
        color = color,
        modifier = modifier
    )
}

/**
 * Editorial callout for the clinical Bottom Line: crisp left teal accent bar
 * over a luminous mint-teal wash with confidence indicator.
 */
@Composable
fun BottomLineCallout(
    confidence: ConfidenceLevel,
    confidenceReason: String,
    bottomLineText: String,
    sources: List<RetrievedSource>,
    onCitationClick: (RetrievedSource) -> Unit,
    modifier: Modifier = Modifier
) {
    val teal = LocalClinicalTiles.current.teal
    Surface(
        color = teal.bg.copy(alpha = 0.72f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, teal.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(teal.accent)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "BOTTOM LINE",
                        style = EditorialKickerStyle,
                        color = teal.fg
                    )
                    ConfidenceBadge(confidence)
                }
                CitedText(
                    text = bottomLineText,
                    sources = sources,
                    onCitationClick = onCitationClick,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (confidenceReason.isNotBlank()) {
                    Text(
                        text = confidenceReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = teal.fg.copy(alpha = 0.82f)
                    )
                }
            }
        }
    }
}

/**
 * Softly tinted editorial callout block for high-signal clinical sections
 * (e.g., India Clinical Context in emerald, Dosing & Safety in amber).
 */
@Composable
fun ClinicalTintedCallout(
    tone: ClinicalTileTone,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        color = tone.bg.copy(alpha = 0.58f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, tone.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .fillMaxHeight()
                    .background(tone.accent)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                content()
            }
        }
    }
}

/**
 * Minimalist Swiss medical journal section separated by a crisp hairline divider.
 * Supports optional semantic colored icon badge and tap-to-collapse behavior.
 */
@Composable
fun EditorialSection(
    title: String,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    icon: ImageVector? = null,
    accentTone: ClinicalTileTone? = null,
    initiallyExpanded: Boolean = true,
    showTopDivider: Boolean = true,
    trailingBadge: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showTopDivider) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .minimumInteractiveComponentSize()
                .padding(vertical = 12.dp)
        ) {
            if (icon != null && accentTone != null) {
                Surface(
                    color = accentTone.bg,
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentTone.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                if (!kicker.isNullOrBlank()) {
                    Text(
                        text = kicker.uppercase(),
                        style = EditorialKickerStyle,
                        color = accentTone?.accent ?: MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            if (trailingBadge != null) {
                Spacer(Modifier.width(8.dp))
                trailingBadge()
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
                shrinkVertically(spring(stiffness = Spring.StiffnessMedium))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
            ) {
                content()
            }
        }
    }
}

/**
 * Retained API wrapper delegating cleanly to the minimalist [EditorialSection].
 */
@Composable
fun CollapsibleClinicalCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = true,
    accentContainer: Boolean = false,
    trailingBadge: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (accentContainer) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = modifier.fillMaxWidth()
        ) {
            EditorialSection(
                title = title,
                initiallyExpanded = initiallyExpanded,
                showTopDivider = false,
                trailingBadge = trailingBadge,
                modifier = Modifier.padding(horizontal = 16.dp),
                content = content
            )
        }
    } else {
        EditorialSection(
            title = title,
            modifier = modifier,
            initiallyExpanded = initiallyExpanded,
            showTopDivider = true,
            trailingBadge = trailingBadge,
            content = content
        )
    }
}

@Composable
fun ClinicalDisclaimerBanner(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Clinical disclaimer",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(14.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = AppConfig.CLINICAL_DISCLAIMER,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EmergencyCrisisBanner(
    onCallTeleManas: () -> Unit,
    onCallEmergency: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("emergency_crisis_banner")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = "Emergency alert",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Urgent Safety & Crisis Support (India)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "If this involves an acute medical emergency, overdose, or self-harm risk, seek immediate hospital care (dial 112) or contact Tele-MANAS (India) at 14416 (24x7, free, confidential).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCallTeleManas,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("call_telemanas_button")
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tele-MANAS 14416")
                }
                OutlinedButton(
                    onClick = onCallEmergency,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier.testTag("call_emergency_112_button")
                ) {
                    Text("Dial 112", color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CitationPreviewBottomSheet(
    source: RetrievedSource,
    queryHighlightTerms: List<String>,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val highlightColor = MaterialTheme.colorScheme.primaryContainer
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "[${source.displayIndex}]",
                    style = MonoCitationStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.primary
                )
                EvidenceLevelBadge(source.evidenceLevel)
                Text(
                    text = source.sourceType.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (source.isPreprint) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Preprint — Not peer-reviewed. Interpret with caution and verify against published guidelines.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = source.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = source.authors,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${source.journal}${source.year?.let { " · $it" }.orEmpty()}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = source.externalIdentifierLabel,
                    style = MonoCitationStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )

            Text(
                text = "RETRIEVED EXCERPT",
                style = EditorialKickerStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            val highlightedAbstract = remember(source.abstractText, queryHighlightTerms, highlightColor) {
                highlightBestSentence(
                    abstractText = source.abstractText,
                    terms = queryHighlightTerms,
                    highlightBg = highlightColor
                )
            }
            Text(
                text = highlightedAbstract,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(20.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { onOpenUrl(source.url) },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_source_url_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Original Source")
                }
                if (source.sourceType == SourceType.CLINICAL_TRIALS) {
                    OutlinedButton(
                        onClick = { onOpenUrl(AppConfig.CTRI_SEARCH_URL) },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.testTag("open_ctri_india_button")
                    ) {
                        Text("CTRI India")
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun highlightBestSentence(
    abstractText: String,
    terms: List<String>,
    highlightBg: Color
) = buildAnnotatedString {
    val sentences = abstractText.split(Regex("""(?<=[.!?])\s+"""))
    if (sentences.size <= 1 || terms.isEmpty()) {
        append(abstractText)
        return@buildAnnotatedString
    }
    val lowerTerms = terms.map { it.lowercase() }.filter { it.length >= 3 }
    val bestIdx = sentences.indices.maxByOrNull { i ->
        val s = sentences[i].lowercase()
        lowerTerms.count { it in s }
    } ?: -1

    sentences.forEachIndexed { i, sentence ->
        if (i > 0) append(" ")
        if (i == bestIdx && lowerTerms.any { it in sentence.lowercase() }) {
            withStyle(SpanStyle(background = highlightBg, fontWeight = FontWeight.Medium)) {
                append(sentence)
            }
        } else {
            append(sentence)
        }
    }
}
