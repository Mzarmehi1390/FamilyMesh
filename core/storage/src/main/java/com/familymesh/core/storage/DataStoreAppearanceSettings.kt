package com.familymesh.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.familymesh.core.common.domain.AppearanceSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/**
 * The language, theme, and welcome flags in the small settings store. A read
 * that fails falls back to the defaults rather than blocking the UI, the way
 * the app reads the rest of its preferences.
 */
class DataStoreAppearanceSettings(
    private val dataStore: DataStore<Preferences>,
) : AppearanceSettings {
    override fun observeLanguage(): Flow<String> =
        dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[languageKey] ?: AppearanceSettings.LANGUAGE_FA }

    override suspend fun setLanguage(code: String) {
        dataStore.edit { preferences -> preferences[languageKey] = code }
    }

    override fun observeThemeMode(): Flow<String> =
        dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[themeModeKey] ?: AppearanceSettings.THEME_SYSTEM }

    override suspend fun setThemeMode(mode: String) {
        dataStore.edit { preferences -> preferences[themeModeKey] = mode }
    }

    override fun observeWelcomeDone(): Flow<Boolean> =
        dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[welcomeDoneKey] == true }

    override suspend fun setWelcomeDone() {
        dataStore.edit { preferences -> preferences[welcomeDoneKey] = true }
    }

    override fun observeOnboardingDone(): Flow<Boolean> =
        dataStore.data
            .catch { emit(emptyPreferences()) }
            .map { it[onboardingDoneKey] == true }

    override suspend fun setOnboardingDone() {
        dataStore.edit { preferences -> preferences[onboardingDoneKey] = true }
    }

    private companion object {
        val languageKey = stringPreferencesKey("appearance_language")
        val themeModeKey = stringPreferencesKey("appearance_theme")
        val welcomeDoneKey = booleanPreferencesKey("appearance_welcome_done")
        val onboardingDoneKey = booleanPreferencesKey("appearance_onboarding_done")
    }
}
