package com.example.domain.usecase

import android.content.Context
import com.example.data.db.DatabaseSnapshot
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import com.example.data.model.*
import com.example.domain.service.BackupService
import com.example.domain.service.ReportService
import com.example.notifications.NotificationService

// عملیات تنظیمات، پشتیبان‌گیری اتمی و گزارش PDF
class SettingsPremiumUseCase(
    private val appContext: Context,
    private val repository: ParrotRepository,
    private val settingsStore: SettingsDataStore,
    private val scheduleAlarmFn: (Context, Reminder, Boolean) -> Unit = { ctx, rem, en ->
        NotificationService.scheduleNative(ctx, rem, en)
    }
) {
    suspend fun setDarkMode(mode: DarkModePref) {
        settingsStore.setDarkMode(mode)
    }

    suspend fun acceptMedicalDisclaimer() {
        settingsStore.setMedicalDisclaimerAccepted(true)
    }

    suspend fun completeOnboarding() {
        settingsStore.setMedicalDisclaimerAccepted(true)
        settingsStore.setOnboardingDone(true)
    }

    suspend fun setNotificationsEnabled(enabled: Boolean, reminders: List<Reminder>) {
        settingsStore.setNotificationsEnabled(enabled)
        reminders.forEach { scheduleAlarmFn(appContext, it, enabled) }
    }

    suspend fun exportJson(): String = BackupService.exportJson(repository)

    suspend fun exportZipBytes(): ByteArray = BackupService.exportZipBytes(repository)

    suspend fun restoreBackupBytes(
        bytes: ByteArray,
        notificationsEnabled: Boolean
    ): DatabaseSnapshot {
        val snapshot = BackupService.restoreBackupBytes(repository, bytes).getOrThrow()
        val firstBirdId = snapshot.birds.firstOrNull()?.id
        settingsStore.setSelectedBirdId(firstBirdId)
        snapshot.reminders.forEach { scheduleAlarmFn(appContext, it, notificationsEnabled) }
        return snapshot
    }

    fun printBirdReport(
        uiContext: Context,
        bird: Bird,
        weights: List<WeightEntry>,
        careLogs: List<CareLog>,
        medications: List<Medication>,
        vetVisits: List<VetVisit>,
        vetOrders: List<VetOrder>
    ): Boolean {
        val html = ReportService.buildReportHtml(
            bird = bird,
            weights = weights.filter { it.birdId == bird.id },
            careLogs = careLogs.filter { it.birdId == bird.id },
            medications = medications.filter { it.birdId == bird.id },
            vetVisits = vetVisits.filter { it.birdId == bird.id },
            vetOrders = vetOrders.filter { it.birdId == bird.id }
        )
        return ReportService.printReportHtml(uiContext, bird.name, html)
    }
}
