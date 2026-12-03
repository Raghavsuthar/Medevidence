package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.config.AppConfig
import com.example.data.ai.GeminiClinicalEngine
import com.example.data.local.ClinicalRecordEntity
import com.example.data.local.EvidenceDatabase
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.ClinicalTrialsClient
import com.example.data.remote.DrugLabelClient
import com.example.data.remote.EuropePmcClient
import com.example.data.remote.HttpClientFactory
import com.example.data.remote.IndiaGuidelineClient
import com.example.data.remote.PubMedClient
import com.example.data.repository.ClinicalEvidenceRepository
import com.example.data.repository.PipelineProgress
import com.example.domain.calculators.CalculatorId
import com.example.domain.model.ClinicalAnswerRecord
import com.example.domain.model.ClinicalSpecialty
import com.example.domain.model.FeedbackVote
import com.example.domain.model.PipelineStage
import com.example.domain.model.QueryMode
import com.example.domain.model.RetrievedSource
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

private const val TAG = "EvidenceViewModel"

enum class AppTab(val label: String) {
    ASK("Ask"),
    CALCULATORS("Calculators"),
    LIBRARY("Library"),
    ABOUT("Methodology")
}

enum class AnswerLanguage(val label: String) {
    ENGLISH("English"),
    HINDI("हिन्दी"),
    GUJARATI("ગુજરાતી")
}

sealed interface AnswerUiState {
    data object Idle : AnswerUiState
    data class Loading(val progress: PipelineProgress) : AnswerUiState
    data class Success(val record: ClinicalAnswerRecord) : AnswerUiState
    data class Error(val message: String, val query: String) : AnswerUiState
}

data class EvidenceUiState(
    val activeTab: AppTab = AppTab.ASK,
    val showingAnswerScreen: Boolean = false,
    val showingEvalScreen: Boolean = false,
    val activeCalculator: CalculatorId? = null,
    val queryInput: String = "",
    val compareOptionA: String = "",
    val compareOptionB: String = "",
    val interactionDrugInput: String = "",
    val interactionDrugs: List<String> = emptyList(),
    val selectedMode: QueryMode = QueryMode.ASK,
    val selectedSpecialty: ClinicalSpecialty = ClinicalSpecialty.ALL,
    val answerState: AnswerUiState = AnswerUiState.Idle,
    val threadHistory: List<ClinicalAnswerRecord> = emptyList(),
    val followUpInput: String = "",
    val answerLanguage: AnswerLanguage = AnswerLanguage.ENGLISH,
    val isTranslating: Boolean = false,
    val translationError: String? = null,
    val previewSource: RetrievedSource? = null,
    val evalCheckedItems: Set<Int> = emptySet(),
    val quizSelections: Map<String, Int> = emptyMap(),
    val snackbarMessage: String? = null
)

class EvidenceViewModel(application: Application) : AndroidViewModel(application) {

    private val httpClient: OkHttpClient get() = HttpClientFactory.sharedClient

    private val database by lazy { EvidenceDatabase.getInstance(application) }
    private val prefsRepo by lazy { UserPreferencesRepository(application) }
    private val repository by lazy {
        ClinicalEvidenceRepository(
            dao = database.clinicalRecordDao(),
            pubMedClient = PubMedClient(httpClient),
            europePmcClient = EuropePmcClient(httpClient),
            clinicalTrialsClient = ClinicalTrialsClient(httpClient),
            drugLabelClient = DrugLabelClient(httpClient),
            indiaGuidelineClient = IndiaGuidelineClient(),
            aiEngine = GeminiClinicalEngine()
        )
    }

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences()
    )

    val historyItems: StateFlow<List<ClinicalRecordEntity>> = repository.historyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val savedLibraryItems: StateFlow<List<ClinicalRecordEntity>> = repository.savedLibraryFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _uiState = MutableStateFlow(EvidenceUiState())
    val uiState: StateFlow<EvidenceUiState> = _uiState.asStateFlow()

    private var activeQueryJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { pref ->
                _uiState.update { current ->
                    if (current.selectedSpecialty == ClinicalSpecialty.ALL && pref.defaultSpecialty != ClinicalSpecialty.ALL) {
                        current.copy(selectedSpecialty = pref.defaultSpecialty)
                    } else current
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                showingAnswerScreen = false,
                showingEvalScreen = false,
                activeCalculator = null
            )
        }
    }

    fun openCalculator(calculatorId: CalculatorId) {
        _uiState.update {
            it.copy(
                activeTab = AppTab.CALCULATORS,
                activeCalculator = calculatorId,
                showingAnswerScreen = false,
                showingEvalScreen = false
            )
        }
    }

    fun closeCalculator() {
        _uiState.update { it.copy(activeCalculator = null) }
    }

    fun openEvalScreen() {
        _uiState.update { it.copy(showingEvalScreen = true, showingAnswerScreen = false) }
    }

    fun closeEvalScreen() {
        _uiState.update { it.copy(showingEvalScreen = false) }
    }

    fun toggleEvalItem(index: Int) {
        _uiState.update { state ->
            val updated = if (index in state.evalCheckedItems) {
                state.evalCheckedItems - index
            } else {
                state.evalCheckedItems + index
            }
            state.copy(evalCheckedItems = updated)
        }
    }

    fun closeAnswerScreen() {
        activeQueryJob?.cancel()
        _uiState.update {
            it.copy(
                showingAnswerScreen = false,
                previewSource = null,
                answerLanguage = AnswerLanguage.ENGLISH,
                translationError = null
            )
        }
    }

    fun updateQueryInput(text: String) {
        _uiState.update { it.copy(queryInput = text) }
    }

    fun updateCompareOptionA(text: String) {
        _uiState.update { it.copy(compareOptionA = text) }
    }

    fun updateCompareOptionB(text: String) {
        _uiState.update { it.copy(compareOptionB = text) }
    }

    fun updateInteractionDrugInput(text: String) {
        _uiState.update { it.copy(interactionDrugInput = text) }
    }

    fun addInteractionDrug(rawDrug: String? = null) {
        val candidate = (rawDrug ?: _uiState.value.interactionDrugInput).trim()
        if (candidate.length < 2) return
        _uiState.update { state ->
            if (state.interactionDrugs.any { it.equals(candidate, ignoreCase = true) }) {
                state.copy(interactionDrugInput = "")
            } else {
                state.copy(
                    interactionDrugs = (state.interactionDrugs + candidate).take(6),
                    interactionDrugInput = ""
                )
            }
        }
    }

    fun removeInteractionDrug(drug: String) {
        _uiState.update { it.copy(interactionDrugs = it.interactionDrugs - drug) }
    }

    fun selectMode(mode: QueryMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun selectSpecialty(specialty: ClinicalSpecialty) {
        _uiState.update { it.copy(selectedSpecialty = specialty) }
    }

    fun updateFollowUpInput(text: String) {
        _uiState.update { it.copy(followUpInput = text) }
    }

    fun openCitationPreview(source: RetrievedSource) {
        _uiState.update { it.copy(previewSource = source) }
    }

    fun closeCitationPreview() {
        _uiState.update { it.copy(previewSource = null) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showSnackbar(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { prefsRepo.setThemePreference(theme) }
    }

    fun setDeepMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDeepMode(enabled) }
    }

    fun setDefaultSpecialty(specialty: ClinicalSpecialty) {
        viewModelScope.launch {
            prefsRepo.setDefaultSpecialty(specialty)
            _uiState.update { it.copy(selectedSpecialty = specialty) }
        }
    }

    fun selectQuizOption(recordId: String, optionIndex: Int, correctIndex: Int) {
        val alreadyAnswered = _uiState.value.quizSelections.containsKey(recordId)
        _uiState.update { state ->
            state.copy(quizSelections = state.quizSelections + (recordId to optionIndex))
        }
        if (!alreadyAnswered) {
            viewModelScope.launch {
                prefsRepo.recordQuizAttempt(optionIndex == correctIndex)
            }
        }
    }

    fun submitPrimaryQuery(
        overrideQuery: String? = null,
        overrideMode: QueryMode? = null,
        overrideSpecialty: ClinicalSpecialty? = null,
        bypassCache: Boolean = false
    ) {
        val state = _uiState.value
        val mode = overrideMode ?: state.selectedMode
        val specialty = overrideSpecialty ?: state.selectedSpecialty

        val builtQuery = overrideQuery?.trim()?.takeIf { it.isNotBlank() } ?: when (mode) {
            QueryMode.COMPARE -> {
                val a = state.compareOptionA.trim()
                val b = state.compareOptionB.trim()
                val extra = state.queryInput.trim()
                when {
                    a.isNotBlank() && b.isNotBlank() && extra.isNotBlank() ->
                        "Compare $a vs $b for $extra"
                    a.isNotBlank() && b.isNotBlank() ->
                        "Compare efficacy, safety, guidelines, and India availability of $a vs $b"
                    else -> extra
                }
            }
            QueryMode.INTERACTIONS -> {
                val pending = state.interactionDrugInput.trim()
                val allDrugs = if (pending.length >= 2) {
                    (state.interactionDrugs + pending).distinct()
                } else state.interactionDrugs
                when {
                    allDrugs.size >= 2 ->
                        "Clinical drug-drug interactions, severity, mechanism, and management between: ${allDrugs.joinToString(", ")}"
                    state.queryInput.isNotBlank() -> state.queryInput.trim()
                    allDrugs.size == 1 -> "Major drug interactions for ${allDrugs.first()}"
                    else -> ""
                }
            }
            else -> state.queryInput.trim()
        }

        if (builtQuery.isBlank()) {
            showSnackbar("Please enter a clinical question or drug names.")
            return
        }

        runClinicalSearch(
            query = builtQuery,
            mode = mode,
            specialty = specialty,
            isFollowUp = false,
            bypassCache = bypassCache
        )
    }

    fun submitFollowUp(customFollowUp: String? = null) {
        val text = (customFollowUp ?: _uiState.value.followUpInput).trim()
        if (text.isBlank()) return
        val state = _uiState.value
        _uiState.update { it.copy(followUpInput = "") }
        runClinicalSearch(
            query = text,
            mode = QueryMode.ASK,
            specialty = state.selectedSpecialty,
            isFollowUp = true,
            bypassCache = true
        )
    }

    private fun runClinicalSearch(
        query: String,
        mode: QueryMode,
        specialty: ClinicalSpecialty,
        isFollowUp: Boolean,
        bypassCache: Boolean
    ) {
        activeQueryJob?.cancel()
        val deepMode = preferences.value.deepModeEnabled

        val contextSummary = if (isFollowUp) {
            _uiState.value.threadHistory.takeLast(2).joinToString("\n") { prev ->
                "Previous Q: ${prev.query}\nPrevious Bottom Line: ${prev.answer.bottomLine}"
            }
        } else ""

        _uiState.update {
            it.copy(
                selectedMode = mode,
                selectedSpecialty = specialty,
                showingAnswerScreen = true,
                showingEvalScreen = false,
                answerLanguage = AnswerLanguage.ENGLISH,
                translationError = null,
                previewSource = null,
                threadHistory = if (isFollowUp) it.threadHistory else emptyList(),
                answerState = AnswerUiState.Loading(
                    PipelineProgress(PipelineStage.UNDERSTANDING)
                )
            )
        }

        activeQueryJob = viewModelScope.launch {
            try {
                val record = repository.askClinicalQuestion(
                    rawQuery = query,
                    mode = mode,
                    specialty = specialty,
                    deepMode = deepMode,
                    conversationContext = contextSummary,
                    bypassCache = bypassCache,
                    onProgress = { progress ->
                        _uiState.update { s ->
                            if (s.answerState is AnswerUiState.Loading) {
                                s.copy(answerState = AnswerUiState.Loading(progress))
                            } else s
                        }
                    }
                )
                _uiState.update { state ->
                    state.copy(
                        answerState = AnswerUiState.Success(record),
                        threadHistory = state.threadHistory + record
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Clinical search timed out", e)
                _uiState.update {
                    it.copy(
                        answerState = AnswerUiState.Error(
                            message = "The clinical evidence search timed out. Please retry — network or model latency may be temporarily high.",
                            query = query
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Clinical evidence search failed", e)
                _uiState.update {
                    it.copy(
                        answerState = AnswerUiState.Error(
                            message = e.localizedMessage ?: "Unable to complete clinical evidence retrieval. Check internet connectivity and retry.",
                            query = query
                        )
                    )
                }
            }
        }
    }

    fun openHistoryRecord(id: String) {
        viewModelScope.launch {
            val record = repository.loadRecordById(id)
            if (record != null) {
                _uiState.update {
                    it.copy(
                        showingAnswerScreen = true,
                        showingEvalScreen = false,
                        selectedMode = record.mode,
                        selectedSpecialty = record.specialty,
                        answerLanguage = AnswerLanguage.ENGLISH,
                        translationError = null,
                        threadHistory = listOf(record),
                        answerState = AnswerUiState.Success(record)
                    )
                }
            } else {
                showSnackbar("Could not open saved record.")
            }
        }
    }

    fun toggleBookmarkCurrent() {
        val current = (_uiState.value.answerState as? AnswerUiState.Success)?.record ?: return
        viewModelScope.launch {
            val updated = repository.toggleSaveToLibrary(current)
            _uiState.update { state ->
                state.copy(
                    answerState = AnswerUiState.Success(updated),
                    snackbarMessage = if (updated.isSaved) "Saved to local Library" else "Removed from Library"
                )
            }
        }
    }

    fun voteFeedback(vote: FeedbackVote) {
        val current = (_uiState.value.answerState as? AnswerUiState.Success)?.record ?: return
        val newVote = if (current.feedback == vote) FeedbackVote.NONE else vote
        viewModelScope.launch {
            val updated = repository.updateFeedback(current, newVote)
            _uiState.update { state ->
                state.copy(
                    answerState = AnswerUiState.Success(updated),
                    snackbarMessage = when (newVote) {
                        FeedbackVote.UP -> "Marked helpful (stored locally only)"
                        FeedbackVote.DOWN -> "Marked for review — tap Report to share citation feedback"
                        FeedbackVote.NONE -> null
                    }
                )
            }
        }
    }

    fun selectAnswerLanguage(lang: AnswerLanguage) {
        val current = (_uiState.value.answerState as? AnswerUiState.Success)?.record ?: return
        if (lang == AnswerLanguage.ENGLISH) {
            _uiState.update { it.copy(answerLanguage = AnswerLanguage.ENGLISH, translationError = null) }
            return
        }
        val existingTranslation = when (lang) {
            AnswerLanguage.HINDI -> current.translatedHindi
            AnswerLanguage.GUJARATI -> current.translatedGujarati
            AnswerLanguage.ENGLISH -> null
        }
        if (!existingTranslation.isNullOrBlank()) {
            _uiState.update { it.copy(answerLanguage = lang, translationError = null) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isTranslating = true, translationError = null) }
            try {
                val code = if (lang == AnswerLanguage.GUJARATI) "gu" else "hi"
                val updated = repository.translateRecord(current, code)
                _uiState.update {
                    it.copy(
                        answerState = AnswerUiState.Success(updated),
                        answerLanguage = lang,
                        isTranslating = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                _uiState.update {
                    it.copy(
                        isTranslating = false,
                        translationError = e.localizedMessage ?: "Translation failed."
                    )
                }
            }
        }
    }

    fun deleteHistoryItem(id: String) {
        viewModelScope.launch {
            repository.deleteRecord(id)
            showSnackbar("Deleted from device history")
        }
    }

    fun clearAllLocalHistory() {
        viewModelScope.launch {
            repository.clearAllLocalHistory()
            showSnackbar("All local history and cache cleared")
        }
    }
}
