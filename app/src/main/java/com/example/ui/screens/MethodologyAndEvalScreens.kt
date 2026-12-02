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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.config.AppConfig
import com.example.data.local.UserPreferences
import com.example.domain.model.ClinicalSpecialty
import com.example.domain.model.EvidenceLevel
import com.example.ui.components.ClinicalDisclaimerBanner
import com.example.ui.components.EditorialSection
import com.example.ui.components.EvidenceLevelBadge
import com.example.ui.theme.EditorialKickerStyle
import com.example.ui.theme.MonoCitationStyle
import com.example.ui.theme.ThemePreference

@Composable
fun MethodologyScreen(
    preferences: UserPreferences,
    onSetTheme: (ThemePreference) -> Unit,
    onSetDeepMode: (Boolean) -> Unit,
    onSetDefaultSpecialty: (ClinicalSpecialty) -> Unit,
    onOpenEvalSuite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "About & Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "How ${AppConfig.APP_NAME} retrieves, grades, and validates clinical evidence",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(14.dp))
                ClinicalDisclaimerBanner()
                Spacer(Modifier.height(18.dp))
            }

            // Preferences directly on canvas (clean minimalist rows)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "PREFERENCES",
                        style = EditorialKickerStyle,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Appearance", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemePreference.entries.forEach { pref ->
                                val selected = preferences.themePreference == pref
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onSetTheme(pref) }
                                        .testTag("settings_theme_${pref.name.lowercase()}")
                                ) {
                                    Text(
                                        text = pref.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Deep Reasoning Mode", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Default uses ${AppConfig.DEFAULT_FLASH_MODEL} for fast bedside lookups. Deep mode uses ${AppConfig.DEEP_REASONING_MODEL} for complex synthesis (auto-falls back to Flash if unavailable).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = preferences.deepModeEnabled,
                            onCheckedChange = onSetDeepMode,
                            modifier = Modifier.testTag("settings_deep_mode_switch")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Default Specialty Filter", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(ClinicalSpecialty.entries) { spec ->
                                val selected = preferences.defaultSpecialty == spec
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onSetDefaultSpecialty(spec) }
                                ) {
                                    Text(
                                        text = spec.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            // Editorial Methodology Sections
            item {
                EditorialSection(
                    title = "Retrieval-First Architecture (RAG)",
                    kicker = "METHODOLOGY"
                ) {
                    Text(
                        text = "1. Query Understanding: Classifies the clinical question, extracts PICO elements, translates Hindi/Gujarati queries into clinical English for indexing, and generates 2–3 MeSH-aware boolean queries.\n\n" +
                            "2. Parallel Live Retrieval (8s timeout per source): Queries PubMed (NCBI E-utilities), Europe PMC, ClinicalTrials.gov v2, openFDA Drug Labels, DailyMed SPLs, and WHO/ICMR/MoHFW/NCDC/Indian specialty guidelines via grounded web search.\n\n" +
                            "3. Deduplication & Reranking: Removes duplicate DOI/PMID/NCT records and scores candidates by PICO overlap × Evidence Hierarchy weight × Recency × India/Guideline relevance, retaining the top 8–12 sources.\n\n" +
                            "4. Grounded Synthesis (temperature ≤ 0.2): The LLM receives only retrieved text with IDs (S1..SN). Metadata is rendered directly from fetched APIs.\n\n" +
                            "5. Programmatic Citation Validator: Strips any claim with missing or invalid source IDs and retries once automatically if >35% fail validation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            item {
                EditorialSection(title = "Data Sources & Evidence Hierarchy") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Every retrieved reference is tagged with its study design badge and ranking weight:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        EvidenceLevel.entries.forEach { level ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                EvidenceLevelBadge(level)
                                Text(
                                    text = "${level.weight}×",
                                    style = MonoCitationStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Preprints indexed by Europe PMC are explicitly flagged 'Preprint (Not Peer-Reviewed)' and down-weighted during ranking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                EditorialSection(title = "Limitations & Safety Guardrails") {
                    Text(
                        text = "• Abstract & open-access scope: Paywalled full-text tables or subscription-only guidelines may not be retrievable.\n" +
                            "• India context: Indian brand examples, NLEM status, and ICMR/IPS/IAP/FOGSI guidance appear only when present in retrieved sources.\n" +
                            "• Informational only: Verify dosing, renal/hepatic function, and local antibiograms before prescribing.\n" +
                            "• Crisis support: Acute overdose or self-harm queries display India's Tele-MANAS (14416) and emergency (112) banner.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            item {
                EditorialSection(title = "Privacy & Zero-Login Architecture") {
                    Text(
                        text = "${AppConfig.APP_NAME} requires no account, login, or subscription. Query history, saved Library items, and the 7-day offline cache remain strictly in your device's local database. Never enter patient names, UHID/MRN numbers, or phone numbers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Clinical QA Eval Suite row
            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenEvalSuite)
                        .minimumInteractiveComponentSize()
                        .padding(vertical = 14.dp)
                        .testTag("open_eval_suite_button")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clinical QA Eval Suite (/eval)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "20 benchmark Indian clinical questions & citation audit checklist",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Open Eval Suite",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvalSuiteScreen(
    checkedIndices: Set<Int>,
    onToggleCheck: (Int) -> Unit,
    onRunEvalQuestion: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("Clinical QA Eval Suite", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${checkedIndices.size} / ${AppConfig.EVAL_QUESTIONS.size} citation audits verified",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("eval_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        Text(
                            text = "Audit checklist: (1) Every factual claim has inline [n] citations, (2) Tapping [n] opens a real abstract supporting that claim, (3) Zero fabricated IDs, (4) India context appears only when sourced.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                itemsIndexed(AppConfig.EVAL_QUESTIONS) { idx, question ->
                    val isChecked = idx in checkedIndices
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleCheck(idx) }
                            .minimumInteractiveComponentSize()
                            .padding(vertical = 8.dp)
                    ) {
                        Checkbox(checked = isChecked, onCheckedChange = { onToggleCheck(idx) })
                        Text(
                            text = "${idx + 1}. $question",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onRunEvalQuestion(question) },
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("run_eval_q_$idx")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Run Q${idx + 1}", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("Run", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
