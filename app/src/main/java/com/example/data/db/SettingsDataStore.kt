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
import com.example.domain.service.PremiumService
import com.example.security.SecureVault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "parrotyar_prefs")

// ذخیره تنظیمات برنامه و وضعیت اشتراک ویژه با DataStore و راستی‌آزمایی SecureVault
class SettingsDataStore(
    private val context: Context,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {

    internal object Keys {
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val MEDICAL_DISCLAIMER_ACCEPTED = booleanPreferencesKey("medical_disclaimer_accepted")
        val SELECTED_BIRD_ID = stringPreferencesKey("selected_bird_id")
        val DEMO_DATA_LOADED = booleanPreferencesKey("demo_data_loaded")
        val IS_PREMIUM = booleanPreferencesKey("is_premium")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val darkMode = runCatching {
            DarkModePref.valueOf(prefs[Keys.DARK_MODE] ?: DarkModePref.SYSTEM.name)
        }.getOrDefault(DarkModePref.SYSTEM)

        val rawPremium = prefs[Keys.IS_PREMIUM] ?: false
        val verifiedPremium = if (!rawPremium) {
            false
        } else {
            SecureVault.verifyPremiumEntitlement(
                context = context,
                nowMs = nowMs(),
                maxOfflineGraceMs = PremiumService.OFFLINE_GRACE_MS
            )
        }

        AppSettings(
            darkMode = darkMode,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            medicalDisclaimerAccepted = prefs[Keys.MEDICAL_DISCLAIMER_ACCEPTED] ?: false,
            selectedBirdId = prefs[Keys.SELECTED_BIRD_ID],
            demoDataLoaded = prefs[Keys.DEMO_DATA_LOADED] ?: false,
            isPremium = verifiedPremium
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

    suspend fun setPremium(
        premium: Boolean,
        storeId: String = "verified",
        purchaseToken: String = "",
        verifiedAtMs: Long = nowMs()
    ) {
        SecureVault.sealPremiumEntitlement(
            context = context,
            isPremium = premium,
            storeId = storeId,
            purchaseToken = purchaseToken,
            verifiedAtMs = verifiedAtMs
        )
        context.dataStore.edit { it[Keys.IS_PREMIUM] = premium }
    }

    // متد کمکی فقط برای تست دستکاری DataStore بدون تغییر SecureVault
    internal suspend fun writeRawPremiumFlagForTest(rawValue: Boolean) {
        context.dataStore.edit { it[Keys.IS_PREMIUM] = rawValue }
    }
}
