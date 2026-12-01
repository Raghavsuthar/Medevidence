package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.config.AppConfig
import com.example.data.local.UserPreferences
import com.example.domain.model.ClinicalSpecialty
import com.example.domain.model.EvidenceLevel
import com.example.ui.components.ClinicalDisclaimerBanner
import com.example.ui.components.CollapsibleClinicalCard
import com.example.ui.components.EvidenceLevelBadge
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
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Methodology & Settings",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "How ${AppConfig.APP_NAME} retrieves, ranks, grades, and validates clinical evidence.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { ClinicalDisclaimerBanner() }

            // Settings Card (Theme, Deep Mode, Default Specialty)
            item {
                CollapsibleClinicalCard(
                    title = "Clinical Preferences",
                    icon = Icons.Rounded.Tune,
                    initiallyExpanded = true
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Appearance", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemePreference.entries.forEach { pref ->
                                FilterChip(
                                    selected = preferences.themePreference == pref,
                                    onClick = { onSetTheme(pref) },
                                    label = { Text(pref.label) },
                                    modifier = Modifier.testTag("settings_theme_${pref.name.lowercase()}")
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Deep Reasoning Mode", style = MaterialTheme.typography.titleSmall)
                                }
                                Text(
                                    text = "Default uses ${AppConfig.DEFAULT_FLASH_MODEL} for <15s speed. Deep mode uses ${AppConfig.DEEP_REASONING_MODEL} for complex synthesis (auto-falls back to Flash if unavailable).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = preferences.deepModeEnabled,
                                onCheckedChange = onSetDeepMode,
                                modifier = Modifier.testTag("settings_deep_mode_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text("Default Specialty Filter", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ClinicalSpecialty.entries) { spec ->
                                FilterChip(
                                    selected = preferences.defaultSpecialty == spec,
                                    onClick = { onSetDefaultSpecialty(spec) },
                                    label = { Text(spec.displayName, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            // 1. Retrieval-First Pipeline
            item {
                CollapsibleClinicalCard(
                    title = "1. Retrieval-First Architecture (RAG)",
                    icon = Icons.Rounded.Science
                ) {
                    Text(
                        text = "1. Query Understanding: Classifies the clinical question, extracts PICO elements, translates Hindi/Gujarati queries into clinical English for indexing, and generates 2–3 MeSH-aware boolean queries.\n\n" +
                            "2. Parallel Live Retrieval (8s timeout per source): Queries PubMed (NCBI E-utilities), Europe PMC, ClinicalTrials.gov v2, openFDA Drug Labels, DailyMed SPLs, and WHO/ICMR/MoHFW/NCDC/Indian specialty guidelines via grounded web search.\n\n" +
                            "3. Deduplication & Reranking: Removes duplicate DOI/PMID/NCT records and scores candidates by PICO overlap × Evidence Hierarchy weight × Recency × India/Guideline relevance, retaining the top 8–12 sources.\n\n" +
                            "4. Grounded Synthesis (temperature ≤ 0.2): The LLM receives ONLY the retrieved text with IDs (S1..SN). It never invents metadata; bibliography details are rendered directly from fetched API metadata.\n\n" +
                            "5. Programmatic Citation Validator: Strips any claim with missing or out-of-range source IDs and retries once automatically if >35% of claims fail validation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 2. Data Sources & Evidence Grading
            item {
                CollapsibleClinicalCard(
                    title = "2. Data Sources & Evidence Hierarchy",
                    icon = Icons.Rounded.Storage
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Every retrieved reference is tagged with its study design badge:",
                            style = MaterialTheme.typography.bodySmall
                        )
                        EvidenceLevel.entries.forEach { level ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                EvidenceLevelBadge(level)
                                Text(
                                    text = "Weight ${level.weight}×",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Preprints indexed by Europe PMC are explicitly flagged 'Preprint (Not Peer-Reviewed)' and down-weighted during ranking.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Limitations & Clinical Safety
            item {
                CollapsibleClinicalCard(
                    title = "3. Limitations & Safety Guardrails",
                    icon = Icons.Rounded.WarningAmber
                ) {
                    Text(
                        text = "• Abstract & open-access scope: Paywalled full-text tables or subscription-only guidelines may not be retrievable.\n" +
                            "• India context: Indian brand examples, NLEM status, and ICMR/IPS/IAP/FOGSI guidance are displayed ONLY when present in retrieved sources—never guessed.\n" +
                            "• No patient-specific orders: All outputs are informational evidence summaries. Verify dosing, renal/hepatic function, and local hospital antibiograms before prescribing.\n" +
                            "• Crisis support: Queries indicating acute overdose or self-harm display India's Tele-MANAS (14416) and emergency (112) banner.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // 4. Privacy Policy
            item {
                CollapsibleClinicalCard(
                    title = "4. Privacy & Zero-Login Architecture",
                    icon = Icons.Rounded.PrivacyTip
                ) {
                    Text(
                        text = "${AppConfig.APP_NAME} requires no account, login, or subscription. Query history, saved Library items, and the 7-day low-bandwidth cache are stored strictly in your device's local Room SQLite database. Never enter patient names, UHID/MRN numbers, phone numbers, or other identifiers.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // 5. Hidden/QA Clinical Evaluation Suite (/eval)
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.FactCheck,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Clinical QA Eval Suite (/eval)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "20 benchmark Indian clinical questions & citation verification checklist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenEvalSuite,
                            modifier = Modifier.testTag("open_eval_suite_button")
                        ) {
                            Text("Open")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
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
            TopAppBar(
                title = {
                    Column {
                        Text("Clinical QA Eval Suite (/eval)", style = MaterialTheme.typography.titleMedium)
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Audit Checklist: For each question below, run live retrieval and verify: (1) Every factual claim has inline [n] citations, (2) Opening [n] shows a real abstract supporting that claim, (3) Zero fabricated PMIDs/DOIs, (4) India context appears only when sourced.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                itemsIndexed(AppConfig.EVAL_QUESTIONS) { idx, question ->
                    val isChecked = idx in checkedIndices
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleCheck(idx) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Checkbox(checked = isChecked, onCheckedChange = { onToggleCheck(idx) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Q${idx + 1}. $question",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = { onRunEvalQuestion(question) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("run_eval_q_$idx")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Run Q${idx + 1}", modifier = Modifier.size(16.dp))
                                Text("Run", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
