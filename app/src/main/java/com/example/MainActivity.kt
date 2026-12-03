package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.QueryMode
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AnswerScreen
import com.example.ui.screens.CalculatorsHubScreen
import com.example.ui.screens.EvalSuiteScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MethodologyScreen
import com.example.ui.theme.EvidenceIndiaTheme
import com.example.ui.theme.ThemePreference
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.EvidenceViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or AI calls
        configureAppCheck(this, intent)

        // STEP 2: Enable Edge-to-Edge layout defaulting to light system bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        setContent {
            EvidenceIndiaRoot()
        }
    }
}

@Composable
fun EvidenceIndiaRoot(
    viewModel: EvidenceViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
    val savedItems by viewModel.savedLibraryItems.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    EvidenceIndiaTheme(themePreference = preferences.themePreference) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            when {
                uiState.showingAnswerScreen -> {
                    AnswerScreen(
                        state = uiState,
                        onBack = viewModel::closeAnswerScreen,
                        onRetry = { q -> viewModel.submitPrimaryQuery(overrideQuery = q, bypassCache = true) },
                        onFollowUpInputChange = viewModel::updateFollowUpInput,
                        onSubmitFollowUp = viewModel::submitFollowUp,
                        onToggleSave = viewModel::toggleBookmarkCurrent,
                        onVoteFeedback = viewModel::voteFeedback,
                        onSelectLanguage = viewModel::selectAnswerLanguage,
                        onSelectQuizOption = viewModel::selectQuizOption,
                        onOpenCitation = viewModel::openCitationPreview,
                        onCloseCitation = viewModel::closeCitationPreview,
                        onShowMessage = viewModel::showSnackbar
                    )
                }

                uiState.showingEvalScreen -> {
                    EvalSuiteScreen(
                        checkedIndices = uiState.evalCheckedItems,
                        onToggleCheck = viewModel::toggleEvalItem,
                        onRunEvalQuestion = { q ->
                            viewModel.submitPrimaryQuery(
                                overrideQuery = q,
                                overrideMode = QueryMode.ASK,
                                bypassCache = true
                            )
                        },
                        onBack = viewModel::closeEvalScreen
                    )
                }

                else -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp

                        val navItems = listOf(
                            Triple(AppTab.ASK, Icons.Rounded.Search, Icons.Outlined.Search),
                            Triple(AppTab.CALCULATORS, Icons.Rounded.Calculate, Icons.Outlined.Calculate),
                            Triple(AppTab.LIBRARY, Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks),
                            Triple(AppTab.ABOUT, Icons.Rounded.Info, Icons.Outlined.Info)
                        )

                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (!useRail && uiState.activeCalculator == null) {
                                    Column {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        NavigationBar(
                                            containerColor = MaterialTheme.colorScheme.background,
                                            tonalElevation = 0.dp,
                                            windowInsets = WindowInsets.navigationBars
                                        ) {
                                            navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                                                val selected = uiState.activeTab == tab
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { viewModel.selectTab(tab) },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (selected) filledIcon else outlinedIcon,
                                                            contentDescription = tab.label
                                                        )
                                                    },
                                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    ),
                                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRail && uiState.activeCalculator == null) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        navItems.forEach { (tab, filledIcon, outlinedIcon) ->
                                            val selected = uiState.activeTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) filledIcon else outlinedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                ),
                                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }

                                when (uiState.activeTab) {
                                    AppTab.ASK -> HomeScreen(
                                        state = uiState,
                                        preferences = preferences,
                                        recentHistory = historyItems,
                                        onQueryChange = viewModel::updateQueryInput,
                                        onCompareAChange = viewModel::updateCompareOptionA,
                                        onCompareBChange = viewModel::updateCompareOptionB,
                                        onInteractionInputChange = viewModel::updateInteractionDrugInput,
                                        onAddInteractionDrug = { viewModel.addInteractionDrug() },
                                        onRemoveInteractionDrug = viewModel::removeInteractionDrug,
                                        onSelectMode = viewModel::selectMode,
                                        onSelectSpecialty = viewModel::selectSpecialty,
                                        onSubmitQuery = { viewModel.submitPrimaryQuery() },
                                        onRunExample = { q, mode, spec ->
                                            viewModel.updateQueryInput(q)
                                            viewModel.submitPrimaryQuery(
                                                overrideQuery = q,
                                                overrideMode = mode,
                                                overrideSpecialty = spec
                                            )
                                        },
                                        onOpenCalculators = { viewModel.selectTab(AppTab.CALCULATORS) },
                                        onOpenHistoryItem = viewModel::openHistoryRecord,
                                        onOpenMethodology = { viewModel.selectTab(AppTab.ABOUT) },
                                        onToggleTheme = {
                                            val next = if (preferences.themePreference == ThemePreference.DARK) {
                                                ThemePreference.LIGHT
                                            } else ThemePreference.DARK
                                            viewModel.setThemePreference(next)
                                        },
                                        onToggleDeepMode = {
                                            viewModel.setDeepMode(!preferences.deepModeEnabled)
                                            viewModel.showSnackbar(
                                                if (!preferences.deepModeEnabled) {
                                                    "Deep Reasoning mode enabled"
                                                } else "Switched to fast Flash mode"
                                            )
                                        }
                                    )

                                    AppTab.CALCULATORS -> CalculatorsHubScreen(
                                        activeCalculator = uiState.activeCalculator,
                                        onSelectCalculator = viewModel::openCalculator,
                                        onCloseCalculator = viewModel::closeCalculator
                                    )

                                    AppTab.LIBRARY -> LibraryScreen(
                                        savedItems = savedItems,
                                        historyItems = historyItems,
                                        preferences = preferences,
                                        onOpenRecord = viewModel::openHistoryRecord,
                                        onDeleteRecord = viewModel::deleteHistoryItem,
                                        onClearAll = viewModel::clearAllLocalHistory
                                    )

                                    AppTab.ABOUT -> MethodologyScreen(
                                        preferences = preferences,
                                        onSetTheme = viewModel::setThemePreference,
                                        onSetDeepMode = viewModel::setDeepMode,
                                        onSetDefaultSpecialty = viewModel::setDefaultSpecialty,
                                        onOpenEvalSuite = viewModel::openEvalScreen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
