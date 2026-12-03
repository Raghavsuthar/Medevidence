package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.PipelineProgress
import com.example.domain.model.ComparisonRow
import com.example.domain.model.InteractionFinding
import com.example.domain.model.PipelineStage
import com.example.domain.model.RetrievedSource
import com.example.domain.model.StructuredDrugCard
import com.example.ui.components.CitedText
import com.example.ui.components.ClinicalTintedCallout
import com.example.ui.components.EditorialSection
import com.example.ui.theme.EditorialKickerStyle
import com.example.ui.theme.LocalClinicalTiles

@Composable
fun PipelineLoadingView(
    progress: PipelineProgress,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        PipelineStage.UNDERSTANDING to "Analyzing question & PICO structure",
        PipelineStage.RETRIEVING to "Querying PubMed, Europe PMC, Trials, openFDA & Indian guidelines",
        PipelineStage.RERANKING to "Deduplicating & grading evidence hierarchy",
        PipelineStage.SYNTHESIZING to "Synthesizing strictly grounded clinical summary",
        PipelineStage.VALIDATING to "Verifying inline citations against retrieved metadata"
    )
    val activeIdx = when (progress.stage) {
        PipelineStage.UNDERSTANDING -> 0
        PipelineStage.RETRIEVING -> 1
        PipelineStage.RERANKING -> 2
        PipelineStage.SYNTHESIZING, PipelineStage.RETRYING_RATE_LIMIT -> 3
        PipelineStage.VALIDATING -> 4
        else -> 0
    }

    val infiniteTransition = rememberInfiniteTransition(label = "skeleton_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (!progress.rateLimitBanner.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = progress.rateLimitBanner,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "RETRIEVAL PIPELINE",
                style = EditorialKickerStyle,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = progress.detail.ifBlank { "Retrieving live clinical literature…" },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(2.dp))
            steps.forEachIndexed { idx, (_, label) ->
                val completed = idx < activeIdx
                val current = idx == activeIdx
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(18.dp)
                    ) {
                        when {
                            completed -> Icon(
                                Icons.Rounded.Check,
                                contentDescription = "Completed",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            current -> CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                            else -> Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outline)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = when {
                            current -> MaterialTheme.colorScheme.onBackground
                            completed -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        }
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Subtle journal skeleton lines (zero card borders)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(pulseAlpha)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.64f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
    }
}

@Composable
fun StructuredDrugCardView(
    drugCard: StructuredDrugCard,
    sources: List<RetrievedSource>,
    onCitationClick: (RetrievedSource) -> Unit
) {
    val cobalt = LocalClinicalTiles.current.cobalt
    EditorialSection(
        title = drugCard.drugName,
        kicker = "DRUG MONOGRAPH",
        icon = Icons.Rounded.Medication,
        accentTone = cobalt,
        initiallyExpanded = true
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (drugCard.boxedWarnings.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = "Boxed warning",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "BOXED WARNING",
                                style = EditorialKickerStyle,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        CitedText(
                            text = drugCard.boxedWarnings,
                            sources = sources,
                            onCitationClick = onCitationClick,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            val rows = listOf(
                "Drug Class" to drugCard.drugClass,
                "Mechanism" to drugCard.mechanism,
                "Indications" to drugCard.indications,
                "Adult Dosing" to drugCard.adultDosing,
                "Paediatric Dosing" to drugCard.paediatricDosing,
                "Renal Adjustment" to drugCard.renalAdjustment,
                "Hepatic Adjustment" to drugCard.hepaticAdjustment,
                "Contraindications" to drugCard.contraindications,
                "Key Interactions" to drugCard.keyInteractions,
                "Pregnancy & Lactation" to drugCard.pregnancyLactation,
                "Monitoring" to drugCard.monitoring,
                "Indian Brands & NLEM Status" to drugCard.indianBrandsAndNlem
            ).filter { it.second.isNotBlank() }

            rows.forEachIndexed { idx, (label, value) ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cobalt.accent
                    )
                    CitedText(
                        text = value,
                        sources = sources,
                        onCitationClick = onCitationClick,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
fun ComparisonTableView(
    optionAName: String,
    optionBName: String,
    rows: List<ComparisonRow>,
    sources: List<RetrievedSource>,
    onCitationClick: (RetrievedSource) -> Unit
) {
    val indigo = LocalClinicalTiles.current.indigo
    EditorialSection(
        title = "$optionAName vs $optionBName",
        kicker = "SIDE-BY-SIDE COMPARISON",
        icon = Icons.AutoMirrored.Rounded.CompareArrows,
        accentTone = indigo,
        initiallyExpanded = true
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(indigo.bg)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = optionAName,
                    style = MaterialTheme.typography.labelLarge,
                    color = indigo.fg,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = optionBName,
                    style = MaterialTheme.typography.labelLarge,
                    color = indigo.fg,
                    modifier = Modifier.weight(1f)
                )
            }

            rows.forEachIndexed { idx, row ->
                if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = row.dimension.uppercase(),
                        style = EditorialKickerStyle,
                        color = indigo.accent
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        CitedText(
                            text = row.optionA,
                            sources = sources,
                            onCitationClick = onCitationClick,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        CitedText(
                            text = row.optionB,
                            sources = sources,
                            onCitationClick = onCitationClick,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InteractionFindingsView(
    findings: List<InteractionFinding>,
    sources: List<RetrievedSource>,
    onCitationClick: (RetrievedSource) -> Unit
) {
    val tiles = LocalClinicalTiles.current
    EditorialSection(
        title = "Interaction Matrix",
        kicker = "DRUG-DRUG INTERACTIONS",
        icon = Icons.Rounded.LocalPharmacy,
        accentTone = tiles.amber,
        initiallyExpanded = true
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            findings.forEach { finding ->
                val tone = when (finding.severity.lowercase()) {
                    "major" -> tiles.coral
                    "moderate" -> tiles.amber
                    "minor" -> tiles.cobalt
                    else -> tiles.emerald
                }
                ClinicalTintedCallout(tone = tone) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = finding.drugPair,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(color = tone.bg, shape = RoundedCornerShape(4.dp)) {
                                Text(
                                    text = finding.severity.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = tone.fg,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        CitedText(
                            text = finding.summary,
                            sources = sources,
                            onCitationClick = onCitationClick,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (finding.management.isNotBlank()) {
                            Text(
                                text = "Management: ${finding.management}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = tone.fg
                            )
                        }
                    }
                }
            }
        }
    }
}
