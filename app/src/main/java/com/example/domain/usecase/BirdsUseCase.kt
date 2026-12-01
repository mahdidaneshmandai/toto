package com.example.domain.usecase

import android.content.Context
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import com.example.data.model.Bird
import com.example.data.model.Reminder
import com.example.domain.service.SeedService
import com.example.notifications.NotificationService
import java.util.UUID

// عملیات مدیریت پروفایل پرنده‌ها و داده‌های نمونه
class BirdsUseCase(
    private val appContext: Context,
    private val repository: ParrotRepository,
    private val settingsStore: SettingsDataStore,
    private val scheduleAlarmFn: (Context, Reminder, Boolean) -> Unit = { ctx, rem, en ->
        NotificationService.scheduleNative(ctx, rem, en)
    },
    private val cancelAlarmFn: (Context, String) -> Unit = { ctx, id ->
        NotificationService.cancelReminder(ctx, id)
    }
) {
    suspend fun selectBird(birdId: String) {
        settingsStore.setSelectedBirdId(birdId)
    }

    suspend fun saveBird(bird: Bird, isNew: Boolean): String {
        val finalBird = if (bird.id.isBlank()) bird.copy(id = UUID.randomUUID().toString()) else bird
        repository.upsertBird(finalBird)
        settingsStore.setSelectedBirdId(finalBird.id)
        settingsStore.setOnboardingDone(true)
        return finalBird.id
    }

    suspend fun deleteBird(
        birdId: String,
        currentBirds: List<Bird>,
        currentReminders: List<Reminder>
    ) {
        currentReminders
            .filter { it.birdId == birdId }
            .forEach { cancelAlarmFn(appContext, it.id) }
        repository.deleteBirdCascade(birdId)
        val remaining = currentBirds.firstOrNull { it.id != birdId }
        settingsStore.setSelectedBirdId(remaining?.id)
    }

    suspend fun loadDemoData(
        finishOnboarding: Boolean,
        notificationsEnabled: Boolean
    ): String {
        val firstBirdId = SeedService.loadDemoData(repository)
        settingsStore.setDemoDataLoaded(true)
        settingsStore.setSelectedBirdId(firstBirdId)
        if (finishOnboarding) {
            settingsStore.setMedicalDisclaimerAccepted(true)
            settingsStore.setOnboardingDone(true)
        }
        val reminders = repository.getAllRemindersOnce()
        reminders.forEach { scheduleAlarmFn(appContext, it, notificationsEnabled) }
        return firstBirdId
    }

    suspend fun clearDemoData() {
        repository.clearDemoData()
        settingsStore.setDemoDataLoaded(false)
    }
}
