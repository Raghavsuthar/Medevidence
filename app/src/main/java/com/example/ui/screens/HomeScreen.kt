package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.config.AppConfig
import com.example.data.local.ClinicalRecordEntity
import com.example.data.local.UserPreferences
import com.example.domain.model.ClinicalSpecialty
import com.example.domain.model.QueryMode
import com.example.ui.components.modeLabelTileTone
import com.example.ui.components.queryModeTileTone
import com.example.ui.theme.ClinicalTileTone
import com.example.ui.theme.EditorialKickerStyle
import com.example.ui.theme.LocalClinicalTiles
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.EvidenceUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: EvidenceUiState,
    preferences: UserPreferences,
    recentHistory: List<ClinicalRecordEntity>,
    onQueryChange: (String) -> Unit,
    onCompareAChange: (String) -> Unit,
    onCompareBChange: (String) -> Unit,
    onInteractionInputChange: (String) -> Unit,
    onAddInteractionDrug: () -> Unit,
    onRemoveInteractionDrug: (String) -> Unit,
    onSelectMode: (QueryMode) -> Unit,
    onSelectSpecialty: (ClinicalSpecialty) -> Unit,
    onSubmitQuery: () -> Unit,
    onRunExample: (String, QueryMode, ClinicalSpecialty) -> Unit,
    onOpenCalculators: () -> Unit,
    onOpenHistoryItem: (String) -> Unit,
    onOpenMethodology: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleDeepMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = LocalClinicalTiles.current
    val activeModeTone = queryModeTileTone(state.selectedMode)
    val specialtyTones = listOf(
        tiles.teal,
        tiles.cobalt,
        tiles.emerald,
        tiles.coral,
        tiles.indigo,
        tiles.amber
    )

    var rotatingPlaceholderIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(4800L)
            rotatingPlaceholderIndex = (rotatingPlaceholderIndex + 1) % AppConfig.EXAMPLE_QUESTIONS.size
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // 1. Compact Top Bar with Vibrant Clinical Mark & Mode Pill
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = tiles.teal.bg,
                            shape = RoundedCornerShape(9.dp),
                            border = BorderStroke(1.dp, tiles.teal.border),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MedicalInformation,
                                    contentDescription = AppConfig.APP_NAME,
                                    tint = tiles.teal.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = AppConfig.APP_NAME,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Indigo (Deep) / Teal (Flash) toggle pill
                    val deepTone = if (preferences.deepModeEnabled) tiles.indigo else tiles.teal
                    Surface(
                        color = deepTone.bg,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, deepTone.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onToggleDeepMode)
                            .testTag("deep_mode_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = deepTone.accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (preferences.deepModeEnabled) "Deep" else "Flash",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = deepTone.fg
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (preferences.themePreference == ThemePreference.DARK) {
                                Icons.Rounded.LightMode
                            } else {
                                Icons.Rounded.DarkMode
                            },
                            contentDescription = "Toggle light or dark theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Hero Search Composer (Tinted with Active Mode Accent)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.2.dp, activeModeTone.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            // Subtle active mode badge row inside composer
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = activeModeTone.bg,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = state.selectedMode.label.uppercase(),
                                        style = EditorialKickerStyle,
                                        color = activeModeTone.fg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = state.selectedMode.shortHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            when (state.selectedMode) {
                                QueryMode.COMPARE -> {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedTextField(
                                            value = state.compareOptionA,
                                            onValueChange = onCompareAChange,
                                            label = { Text("Option A") },
                                            placeholder = { Text("e.g. Lithium") },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            colors = minimalistFieldColors(activeModeTone.accent),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("compare_option_a_input")
                                        )
                                        OutlinedTextField(
                                            value = state.compareOptionB,
                                            onValueChange = onCompareBChange,
                                            label = { Text("Option B") },
                                            placeholder = { Text("e.g. Valproate") },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            colors = minimalistFieldColors(activeModeTone.accent),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("compare_option_b_input")
                                        )
                                    }
                                    OutlinedTextField(
                                        value = state.queryInput,
                                        onValueChange = onQueryChange,
                                        label = { Text("Clinical context (optional)") },
                                        placeholder = { Text("e.g. Bipolar I maintenance in young adults") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small,
                                        colors = minimalistFieldColors(activeModeTone.accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("clinical_search_input")
                                    )
                                }

                                QueryMode.INTERACTIONS -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedTextField(
                                            value = state.interactionDrugInput,
                                            onValueChange = onInteractionInputChange,
                                            placeholder = { Text("Add generic drug (e.g. Linezolid, Sertraline)") },
                                            singleLine = true,
                                            shape = MaterialTheme.shapes.small,
                                            colors = minimalistFieldColors(activeModeTone.accent),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { onAddInteractionDrug() }),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("interaction_drug_input")
                                        )
                                        Button(
                                            onClick = onAddInteractionDrug,
                                            shape = MaterialTheme.shapes.small,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                                            modifier = Modifier.testTag("add_drug_button")
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Add drug", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (state.interactionDrugs.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            state.interactionDrugs.forEach { drug ->
                                                InputChip(
                                                    selected = true,
                                                    onClick = { onRemoveInteractionDrug(drug) },
                                                    label = { Text(drug) },
                                                    trailingIcon = {
                                                        Icon(
                                                            Icons.Rounded.Close,
                                                            contentDescription = "Remove $drug",
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    } else {
                                        Text(
                                            text = "Add 2 or more generic drugs to check openFDA labels and peer-reviewed evidence.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                else -> {
                                    OutlinedTextField(
                                        value = state.queryInput,
                                        onValueChange = onQueryChange,
                                        placeholder = {
                                            Text(
                                                text = AppConfig.EXAMPLE_QUESTIONS[rotatingPlaceholderIndex].question,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                            )
                                        },
                                        textStyle = MaterialTheme.typography.bodyLarge,
                                        minLines = 3,
                                        maxLines = 5,
                                        trailingIcon = {
                                            if (state.queryInput.isNotBlank()) {
                                                IconButton(onClick = { onQueryChange("") }) {
                                                    Icon(
                                                        Icons.Rounded.Close,
                                                        contentDescription = "Clear question",
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("clinical_search_input")
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "English · हिन्दी · ગુજરાતી",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onSubmitQuery,
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("search_evidence_button")
                                ) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Search", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    // Understated inline privacy line
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Privacy notice",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = AppConfig.PRIVACY_NOTICE,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 3. Colourful 3x2 Clinical Modes Bento Tiles
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "CLINICAL WORKSPACE",
                        style = EditorialKickerStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val modeTiles = listOf(
                        Triple(QueryMode.ASK, Icons.Rounded.Search, tiles.teal),
                        Triple(QueryMode.GUIDELINES, Icons.Rounded.Policy, tiles.emerald),
                        Triple(QueryMode.DRUG_INFO, Icons.Rounded.Medication, tiles.cobalt),
                        Triple(QueryMode.INTERACTIONS, Icons.Rounded.LocalPharmacy, tiles.amber),
                        Triple(QueryMode.COMPARE, Icons.AutoMirrored.Rounded.CompareArrows, tiles.indigo)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        modeTiles.take(3).forEach { (mode, icon, tone) ->
                            ClinicalModeTile(
                                label = mode.label,
                                icon = icon,
                                tone = tone,
                                selected = state.selectedMode == mode,
                                onClick = { onSelectMode(mode) },
                                tag = "mode_chip_${mode.name.lowercase()}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        modeTiles.drop(3).forEach { (mode, icon, tone) ->
                            ClinicalModeTile(
                                label = mode.label,
                                icon = icon,
                                tone = tone,
                                selected = state.selectedMode == mode,
                                onClick = { onSelectMode(mode) },
                                tag = "mode_chip_${mode.name.lowercase()}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ClinicalModeTile(
                            label = "Calculators",
                            icon = Icons.Rounded.Calculate,
                            tone = tiles.coral,
                            selected = false,
                            onClick = onOpenCalculators,
                            tag = "mode_chip_calculators",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 4. Specialty Focus Strip with Subtle Hue Dots
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SPECIALTY FOCUS",
                        style = EditorialKickerStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        itemsIndexed(ClinicalSpecialty.entries) { idx, spec ->
                            val selected = state.selectedSpecialty == spec
                            val dotTone = specialtyTones[idx % specialtyTones.size]
                            Surface(
                                color = if (selected) dotTone.bg else MaterialTheme.colorScheme.background,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) dotTone.accent.copy(alpha = 0.65f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectSpecialty(spec) }
                                    .testTag("specialty_chip_${spec.name.lowercase()}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(dotTone.accent)
                                    )
                                    Spacer(Modifier.width(7.dp))
                                    Text(
                                        text = spec.displayName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) dotTone.fg else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Try a Clinical Question — Crisp Mode-Accented Tiles
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "TRY A QUESTION",
                        style = EditorialKickerStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AppConfig.EXAMPLE_QUESTIONS.take(5).forEachIndexed { idx, ex ->
                        val tone = queryModeTileTone(ex.mode)
                        Surface(
                            color = tone.bg.copy(alpha = 0.36f),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, tone.border.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { onRunExample(ex.question, ex.mode, ex.specialty) }
                                .testTag("example_question_$idx")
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = ex.question,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                color = tone.bg,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = ex.mode.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = tone.fg,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = ex.specialty.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Ask example",
                                        tint = tone.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Lightweight Recent On-Device Searches with Mode Dot
            if (recentHistory.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "RECENT ON-DEVICE",
                            style = EditorialKickerStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        recentHistory.take(4).forEach { item ->
                            val tone = modeLabelTileTone(item.modeName)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenHistoryItem(item.id) }
                                    .minimumInteractiveComponentSize()
                                    .padding(vertical = 11.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(tone.accent)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.queryText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${item.modeName} · ${item.sourceCount} verified sources",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tone.fg
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Open recent search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            // 7. Quiet Clinical Footer
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp)
                ) {
                    Text(
                        text = "PubMed · Europe PMC · ClinicalTrials · openFDA · DailyMed · ICMR/WHO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenMethodology) {
                        Text("Methodology", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ClinicalModeTile(
    label: String,
    icon: ImageVector,
    tone: ClinicalTileTone,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) tone.bg else tone.bg.copy(alpha = 0.55f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (selected) 1.75.dp else 1.dp,
            color = if (selected) tone.accent else tone.border
        ),
        modifier = modifier
            .heightIn(min = 74.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tone.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(tone.accent)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = tone.fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun minimalistFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    focusedBorderColor = accent,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
)
