package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.calculators.CalculatorCategory
import com.example.domain.calculators.CalculatorId
import com.example.domain.calculators.CalculatorResult
import com.example.domain.calculators.SeverityTone
import com.example.ui.theme.ClinicalTileTone
import com.example.ui.theme.EditorialKickerStyle
import com.example.ui.theme.LocalClinicalTiles
import com.example.ui.theme.LocalEvidenceBadges
import com.example.ui.theme.MonoCitationStyle
import com.example.ui.theme.MonoValueStyle

@Composable
private fun calculatorCategoryVisual(category: CalculatorCategory): Pair<ClinicalTileTone, ImageVector> {
    val tiles = LocalClinicalTiles.current
    return when (category) {
        CalculatorCategory.ALL -> tiles.teal to Icons.Rounded.Calculate
        CalculatorCategory.RENAL -> tiles.emerald to Icons.Rounded.WaterDrop
        CalculatorCategory.CARDIO -> tiles.coral to Icons.Rounded.Favorite
        CalculatorCategory.PULM_ICU -> tiles.amber to Icons.Rounded.MonitorHeart
        CalculatorCategory.LIVER_GI -> tiles.indigo to Icons.Rounded.Science
        CalculatorCategory.PAEDS_OB -> tiles.cobalt to Icons.Rounded.ChildCare
        CalculatorCategory.ELECTROLYTES -> tiles.teal to Icons.Rounded.Calculate
        CalculatorCategory.PSYCHIATRY -> tiles.indigo to Icons.Rounded.Psychology
    }
}

@Composable
fun CalculatorsHubScreen(
    activeCalculator: CalculatorId?,
    onSelectCalculator: (CalculatorId) -> Unit,
    onCloseCalculator: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeCalculator != null) {
        CalculatorDetailScreen(
            calculatorId = activeCalculator,
            onBack = onCloseCalculator
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(CalculatorCategory.ALL) }

    val filtered = remember(searchQuery, selectedCategory) {
        CalculatorId.entries.filter { calc ->
            val catOk = selectedCategory == CalculatorCategory.ALL || calc.category == selectedCategory
            val qOk = searchQuery.isBlank() ||
                calc.title.contains(searchQuery, ignoreCase = true) ||
                calc.shortDescription.contains(searchQuery, ignoreCase = true) ||
                calc.category.label.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }
    val rows = remember(filtered) { filtered.chunked(2) }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Calculators",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${CalculatorId.entries.size} offline deterministic clinical formulas with primary references",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search eGFR, MELD, QTc, CURB-65, NEWS2, PHQ-9…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calculator_search_input")
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(CalculatorCategory.entries) { category ->
                        val selected = selectedCategory == category
                        val (tone, _) = calculatorCategoryVisual(category)
                        Surface(
                            color = if (selected) tone.bg else MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) tone.accent.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { selectedCategory = category }
                                .testTag("calc_category_${category.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(tone.accent)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (selected) tone.fg else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Colourful 2-column Bento Tile Grid
            items(rows) { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    pair.forEach { calc ->
                        val (tone, icon) = calculatorCategoryVisual(calc.category)
                        CalculatorBentoTile(
                            calc = calc,
                            tone = tone,
                            icon = icon,
                            onClick = { onSelectCalculator(calc) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun CalculatorBentoTile(
    calc: CalculatorId,
    tone: ClinicalTileTone,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = tone.bg.copy(alpha = 0.62f),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, tone.border),
        modifier = modifier
            .heightIn(min = 128.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag("calculator_card_${calc.name.lowercase()}")
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tone.accent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Text(
                    text = calc.category.label.uppercase(),
                    style = EditorialKickerStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = tone.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = calc.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = tone.fg,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = calc.shortDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorDetailScreen(
    calculatorId: CalculatorId,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var result by remember(calculatorId) { mutableStateOf<CalculatorResult?>(null) }
    val (catTone, _) = calculatorCategoryVisual(calculatorId.category)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                calculatorId.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = catTone.bg,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "${calculatorId.category.label} · Offline Formula",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = catTone.fg,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("calculator_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to calculators")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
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
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                result?.let { res ->
                    item { CalculatorResultCallout(result = res) }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "CLINICAL INPUTS",
                            style = EditorialKickerStyle,
                            color = catTone.accent
                        )
                        CalculatorFormHost(
                            calculatorId = calculatorId,
                            onResultComputed = { result = it }
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "FORMULA",
                            style = EditorialKickerStyle,
                            color = catTone.accent
                        )
                        Text(
                            text = calculatorId.formula,
                            style = MonoCitationStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "PRIMARY REFERENCE",
                            style = EditorialKickerStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = calculatorId.reference,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun CalculatorResultCallout(result: CalculatorResult) {
    val badges = LocalEvidenceBadges.current
    val (bg, fg) = when (result.tone) {
        SeverityTone.NORMAL -> badges.guidelineBg to badges.guidelineFg
        SeverityTone.CAUTION -> badges.obsBg to badges.obsFg
        SeverityTone.HIGH_RISK -> badges.preprintBg to badges.preprintFg
    }
    Surface(
        color = bg.copy(alpha = 0.72f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calculator_result_card")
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
                    .background(fg)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "CALCULATED RESULT",
                    style = EditorialKickerStyle,
                    color = fg
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = result.primaryValue,
                        style = MonoValueStyle,
                        color = fg,
                        modifier = Modifier.testTag("calculator_primary_value")
                    )
                    if (result.unit.isNotBlank()) {
                        Text(
                            text = result.unit,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }
                Text(
                    text = result.interpretation,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = fg
                )
                if (result.secondaryDetails.isNotEmpty()) {
                    HorizontalDivider(color = fg.copy(alpha = 0.18f))
                    result.secondaryDetails.forEach { (k, v) ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(k, style = MaterialTheme.typography.labelMedium, color = fg.copy(alpha = 0.85f))
                            Text(v, style = MonoCitationStyle.copy(fontWeight = FontWeight.SemiBold), color = fg)
                        }
                    }
                }
                if (!result.safetyAlert.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.error,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = "Safety warning",
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = result.safetyAlert,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onError
                            )
                        }
                    }
                }
            }
        }
    }
}
