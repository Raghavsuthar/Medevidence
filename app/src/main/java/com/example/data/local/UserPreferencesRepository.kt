package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ClinicalSpecialty
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "evidence_india_prefs")

data class UserPreferences(
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val deepModeEnabled: Boolean = false,
    val defaultSpecialty: ClinicalSpecialty = ClinicalSpecialty.ALL,
    val quizzesAttempted: Int = 0,
    val quizzesCorrect: Int = 0
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val DEEP_MODE = booleanPreferencesKey("deep_mode_enabled")
        val DEFAULT_SPECIALTY = stringPreferencesKey("default_specialty")
        val QUIZZES_ATTEMPTED = intPreferencesKey("quizzes_attempted")
        val QUIZZES_CORRECT = intPreferencesKey("quizzes_correct")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME] ?: ThemePreference.LIGHT.name
        val theme = ThemePreference.entries.firstOrNull { it.name == themeName } ?: ThemePreference.LIGHT
        val deepMode = prefs[Keys.DEEP_MODE] ?: false
        val specName = prefs[Keys.DEFAULT_SPECIALTY] ?: ClinicalSpecialty.ALL.name
        val spec = ClinicalSpecialty.entries.firstOrNull { it.name == specName } ?: ClinicalSpecialty.ALL
        UserPreferences(
            themePreference = theme,
            deepModeEnabled = deepMode,
            defaultSpecialty = spec,
            quizzesAttempted = prefs[Keys.QUIZZES_ATTEMPTED] ?: 0,
            quizzesCorrect = prefs[Keys.QUIZZES_CORRECT] ?: 0
        )
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setDeepMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEEP_MODE] = enabled }
    }

    suspend fun setDefaultSpecialty(specialty: ClinicalSpecialty) {
        context.dataStore.edit { it[Keys.DEFAULT_SPECIALTY] = specialty.name }
    }

    suspend fun recordQuizAttempt(isCorrect: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.QUIZZES_ATTEMPTED] = (prefs[Keys.QUIZZES_ATTEMPTED] ?: 0) + 1
            if (isCorrect) {
                prefs[Keys.QUIZZES_CORRECT] = (prefs[Keys.QUIZZES_CORRECT] ?: 0) + 1
            }
        }
    }
}
