package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClinicalRecordEntity
import com.example.data.local.UserPreferences
import com.example.domain.engine.CitationFormatter
import com.example.ui.components.modeLabelTileTone
import com.example.ui.theme.EditorialKickerStyle
import com.example.ui.theme.LocalClinicalTiles

@Composable
fun LibraryScreen(
    savedItems: List<ClinicalRecordEntity>,
    historyItems: List<ClinicalRecordEntity>,
    preferences: UserPreferences = UserPreferences(),
    onOpenRecord: (String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = LocalClinicalTiles.current
    var showSavedOnly by remember { mutableStateOf(false) }
    var confirmClearDialog by remember { mutableStateOf(false) }
    val activeList = if (showSavedOnly) savedItems else historyItems

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Library",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Stored only on your device · 7-day offline cache",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (historyItems.isNotEmpty()) {
                        TextButton(
                            onClick = { confirmClearDialog = true },
                            modifier = Modifier.testTag("clear_all_history_button")
                        ) {
                            Text("Clear all", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // On-device Clinical Knowledge & CME Progress Strip
            item {
                val accuracy = if (preferences.quizzesAttempted > 0) {
                    "${(preferences.quizzesCorrect * 100) / preferences.quizzesAttempted}%"
                } else "—"
                Surface(
                    color = tiles.teal.bg.copy(alpha = 0.5f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, tiles.teal.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CLINICAL KNOWLEDGE PROGRESS",
                                style = EditorialKickerStyle,
                                color = tiles.teal.fg
                            )
                            Text(
                                text = "${historyItems.size} searches · ${savedItems.size} saved · ${preferences.quizzesAttempted} CME checks ($accuracy accurate)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Crisp coloured segmented pills for History & Saved
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        MinimalUnderlineTab(
                            label = "History (${historyItems.size})",
                            selected = !showSavedOnly,
                            accent = tiles.teal.accent,
                            onClick = { showSavedOnly = false },
                            tag = "library_tab_history"
                        )
                        MinimalUnderlineTab(
                            label = "Saved (${savedItems.size})",
                            selected = showSavedOnly,
                            accent = tiles.indigo.accent,
                            onClick = { showSavedOnly = true },
                            tag = "library_tab_saved"
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            if (activeList.isEmpty()) {
                item {
                    val emptyTone = if (showSavedOnly) tiles.indigo else tiles.teal
                    Surface(
                        color = emptyTone.bg.copy(alpha = 0.42f),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, emptyTone.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 36.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (showSavedOnly) Icons.Outlined.BookmarkBorder else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = emptyTone.accent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (showSavedOnly) "No saved answers yet" else "No local search history yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = emptyTone.fg
                            )
                            Text(
                                text = if (showSavedOnly) {
                                    "Tap the bookmark icon on any clinical answer to save it permanently on this device."
                                } else {
                                    "Searches are cached locally for 7 days for instant offline recall. Nothing is logged on any server."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(activeList, key = { it.id }) { item ->
                    val tone = modeLabelTileTone(item.modeName)
                    Surface(
                        color = tone.bg.copy(alpha = 0.36f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, tone.border.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onOpenRecord(item.id) }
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
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = item.queryText,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.bottomLinePreview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = tone.bg,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = item.modeName,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = tone.fg,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = "${item.sourceCount} sources · ${CitationFormatter.formatDate(item.searchedAtEpochMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteRecord(item.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete item",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClearDialog) {
        AlertDialog(
            onDismissRequest = { confirmClearDialog = false },
            title = { Text("Clear all local history?") },
            text = { Text("This permanently deletes all cached searches and saved Library bookmarks from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearDialog = false
                        onClearAll()
                    }
                ) {
                    Text("Clear all", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MinimalUnderlineTab(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(top = 6.dp)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 36.dp else 0.dp)
                .height(2.dp)
                .background(if (selected) accent else Color.Transparent)
        )
    }
}
