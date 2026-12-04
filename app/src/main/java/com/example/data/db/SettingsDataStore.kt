package com.example.data.db

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.DarkModePref
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "parrotyar_prefs")

// ذخیره تنظیمات برنامه با DataStore
class SettingsDataStore(
    private val context: Context
) {

    internal object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val MEDICAL_DISCLAIMER_ACCEPTED = booleanPreferencesKey("medical_disclaimer_accepted")
        val SELECTED_BIRD_ID = stringPreferencesKey("selected_bird_id")
        val DEMO_DATA_LOADED = booleanPreferencesKey("demo_data_loaded")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val darkMode = runCatching {
            DarkModePref.valueOf(prefs[Keys.DARK_MODE] ?: DarkModePref.SYSTEM.name)
        }.getOrDefault(DarkModePref.SYSTEM)

        AppSettings(
            darkMode = darkMode,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            medicalDisclaimerAccepted = prefs[Keys.MEDICAL_DISCLAIMER_ACCEPTED] ?: false,
            selectedBirdId = prefs[Keys.SELECTED_BIRD_ID],
            demoDataLoaded = prefs[Keys.DEMO_DATA_LOADED] ?: false
        )
    }

    suspend fun setDarkMode(mode: DarkModePref) {
        context.dataStore.edit { it[Keys.DARK_MODE] = mode.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setMedicalDisclaimerAccepted(accepted: Boolean) {
        context.dataStore.edit { it[Keys.MEDICAL_DISCLAIMER_ACCEPTED] = accepted }
    }

    suspend fun setSelectedBirdId(birdId: String?) {
        context.dataStore.edit { prefs ->
            if (birdId.isNullOrBlank()) prefs.remove(Keys.SELECTED_BIRD_ID)
            else prefs[Keys.SELECTED_BIRD_ID] = birdId
        }
    }

    suspend fun setDemoDataLoaded(loaded: Boolean) {
        context.dataStore.edit { it[Keys.DEMO_DATA_LOADED] = loaded }
    }
}
