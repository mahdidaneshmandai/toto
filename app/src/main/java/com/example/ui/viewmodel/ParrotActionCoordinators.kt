package com.example.ui.viewmodel

import android.content.Context
import com.example.data.model.*
import com.example.domain.service.TodayOccurrence
import com.example.domain.usecase.*
import com.example.util.PersianDigits
import kotlinx.coroutines.Job

class BirdActions(
    private val birdsUseCase: BirdsUseCase,
    private val stateProvider: () -> ParrotUiState,
    private val launchSafe: (String?, suspend () -> Unit) -> Job
) {
    fun selectBird(birdId: String) {
        launchSafe(null) { birdsUseCase.selectBird(birdId) }
    }

    fun loadDemoData(finishOnboarding: Boolean = false) {
        launchSafe("داده‌های نمونه با موفقیت بارگذاری شد.") {
            birdsUseCase.loadDemoData(finishOnboarding, stateProvider().settings.notificationsEnabled)
        }
    }

    fun clearDemoData() {
        launchSafe("داده‌های نمونه حذف شدند.") { birdsUseCase.clearDemoData() }
    }

    fun saveBird(
        bird: Bird,
        isNew: Boolean,
        onComplete: () -> Unit = {},
        onSaved: (String) -> Unit = {}
    ) {
        launchSafe(if (isNew) "پرنده جدید اضافه شد." else "اطلاعات پرنده به‌روزرسانی شد.") {
            try {
                val savedId = birdsUseCase.saveBird(bird, isNew)
                onSaved(savedId)
            } finally {
                onComplete()
            }
        }
    }

    fun deleteBird(birdId: String) {
        launchSafe("پروفایل پرنده و تمام سوابق آن حذف شد.") {
            val state = stateProvider()
            birdsUseCase.deleteBird(birdId, state.birds, state.reminders)
        }
    }
}

class CareHealthActions(
    private val healthUseCase: HealthUseCase,
    private val weightUseCase: WeightUseCase,
    private val stateProvider: () -> ParrotUiState,
    private val launchSafe: (String?, suspend () -> Unit) -> Job,
    private val showToast: (String) -> Unit
) {
    fun saveWeight(entry: WeightEntry, replaceExistingSameDayId: String? = null) {
        launchSafe("وزن پرنده ثبت شد.") { weightUseCase.saveWeight(entry, replaceExistingSameDayId) }
    }

    fun deleteWeight(id: String) {
        launchSafe("رکورد وزن حذف شد.") { weightUseCase.deleteWeight(id) }
    }

    fun toggleCareLog(birdId: String, dateISO: String, type: CareType) {
        launchSafe(null) {
            val msg = healthUseCase.toggleCareLog(birdId, dateISO, type)
            showToast(msg)
        }
    }

    fun saveCareLogWithDetails(
        birdId: String,
        dateISO: String,
        type: CareType,
        note: String?,
        photo: String?
    ) {
        launchSafe("جزئیات مراقبت ذخیره شد.") {
            healthUseCase.saveCareLogWithDetails(birdId, dateISO, type, note, photo)
        }
    }

    fun computeCareStreak(birdId: String): Int =
        healthUseCase.computeCareStreak(birdId, stateProvider().careLogs)

    fun saveVetVisit(
        visit: VetVisit,
        autoCreateFollowUpReminder: Boolean = true,
        createOrderLinesFromVetOrders: Boolean = true
    ) {
        launchSafe("سابقه ویزیت و توصیه‌های دامپزشکی ذخیره شد.") {
            healthUseCase.saveVetVisit(
                visit = visit,
                autoCreateFollowUpReminder = autoCreateFollowUpReminder,
                createOrderLinesFromVetOrders = createOrderLinesFromVetOrders,
                notificationsEnabled = stateProvider().settings.notificationsEnabled
            )
        }
    }

    fun deleteVetVisit(id: String) {
        launchSafe("ویزیت حذف شد.") { healthUseCase.deleteVetVisit(id) }
    }

    fun saveVetOrder(order: VetOrder) {
        launchSafe("توصیه دامپزشک ذخیره شد.") { healthUseCase.saveVetOrder(order) }
    }

    fun toggleVetOrderCompleted(order: VetOrder) {
        launchSafe(null) {
            val updated = healthUseCase.toggleVetOrderCompleted(order)
            showToast(if (updated.completed) "توصیه دامپزشک انجام شد." else "توصیه به فهرست پیگیری بازگشت.")
        }
    }

    fun deleteVetOrder(id: String) {
        launchSafe("دستور دامپزشک حذف شد.") { healthUseCase.deleteVetOrder(id) }
    }

    fun saveMedication(med: Medication) {
        launchSafe("برنامه دارویی ذخیره شد.") { healthUseCase.saveMedication(med) }
    }

    fun deleteMedication(id: String) {
        launchSafe("دارو حذف شد.") { healthUseCase.deleteMedication(id) }
    }

    fun saveTrainingSession(session: TrainingSession) {
        launchSafe("جلسه آموزش ثبت شد.") { healthUseCase.saveTrainingSession(session) }
    }

    fun deleteTrainingSession(id: String) {
        launchSafe("جلسه آموزش حذف شد.") { healthUseCase.deleteTrainingSession(id) }
    }

    fun saveVocabulary(item: VocabularyItem) {
        launchSafe("کلمه جدید به دایره لغات اضافه شد.") { healthUseCase.saveVocabulary(item) }
    }

    fun deleteVocabulary(id: String) {
        launchSafe("کلمه حذف شد.") { healthUseCase.deleteVocabulary(id) }
    }

    fun saveBreedingEvent(event: BreedingEvent) {
        launchSafe("رویداد تولیدمثل ثبت شد.") { healthUseCase.saveBreedingEvent(event) }
    }

    fun deleteBreedingEvent(id: String) {
        launchSafe("رویداد حذف شد.") { healthUseCase.deleteBreedingEvent(id) }
    }
}

class ReminderActions(
    private val remindersUseCase: RemindersUseCase,
    private val stateProvider: () -> ParrotUiState,
    private val launchSafe: (String?, suspend () -> Unit) -> Job,
    private val showToast: (String) -> Unit
) {
    fun saveReminder(
        reminder: Reminder,
        onComplete: () -> Unit = {},
        onSaved: () -> Unit = {}
    ) {
        launchSafe("یادآور ذخیره شد.") {
            try {
                remindersUseCase.saveReminder(reminder, stateProvider().settings.notificationsEnabled)
                onSaved()
            } finally {
                onComplete()
            }
        }
    }

    fun toggleReminderActive(reminder: Reminder) {
        launchSafe(null) {
            remindersUseCase.toggleReminderActive(reminder, stateProvider().settings.notificationsEnabled)
        }
    }

    fun deleteReminder(id: String) {
        launchSafe("یادآور حذف شد.") { remindersUseCase.deleteReminder(id) }
    }

    fun markOccurrenceDone(occ: TodayOccurrence) {
        launchSafe(null) {
            val markedDone = remindersUseCase.markOccurrenceDone(occ, stateProvider().birds)
            if (markedDone) showToast("انجام شد و در مراقبت روزانه ثبت گردید.")
        }
    }

    fun snoozeOccurrence(occ: TodayOccurrence, minutes: Int) {
        launchSafe("یادآور به ${PersianDigits.toFa(minutes)} دقیقه بعد موکول شد.") {
            remindersUseCase.snoozeOccurrence(occ, minutes, stateProvider().settings.notificationsEnabled)
        }
    }
}

class SettingsActions(
    private val settingsPremiumUseCase: SettingsPremiumUseCase,
    private val stateProvider: () -> ParrotUiState,
    private val launchSafe: (String?, suspend () -> Unit) -> Job,
    private val showToast: (String) -> Unit
) {
    fun acceptMedicalDisclaimer() {
        launchSafe(null) { settingsPremiumUseCase.acceptMedicalDisclaimer() }
    }

    fun completeOnboarding() {
        launchSafe(null) { settingsPremiumUseCase.completeOnboarding() }
    }

    fun setDarkMode(mode: DarkModePref) {
        launchSafe(null) { settingsPremiumUseCase.setDarkMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        launchSafe(null) {
            settingsPremiumUseCase.setNotificationsEnabled(enabled, stateProvider().reminders)
        }
    }

    fun toggleDevPremium() {
        launchSafe(null) {
            val next = settingsPremiumUseCase.toggleDevPremium(stateProvider().settings.isPremium)
            if (next != null) {
                showToast(if (next) "حالت ویژه آزمایشی فعال شد!" else "حالت رایگان فعال شد.")
            }
        }
    }

    suspend fun buildBackupZipBytes(): ByteArray = settingsPremiumUseCase.exportZipBytes()

    fun restoreFromBackupBytes(bytes: ByteArray, onSuccess: () -> Unit = {}) {
        launchSafe("تمام اطلاعات با موفقیت بازیابی شد.") {
            settingsPremiumUseCase.restoreBackupBytes(bytes, stateProvider().settings.notificationsEnabled)
            onSuccess()
        }
    }

    fun printBirdReport(context: Context, bird: Bird) {
        val state = stateProvider()
        val started = settingsPremiumUseCase.printBirdReport(
            uiContext = context,
            bird = bird,
            weights = state.weights,
            careLogs = state.careLogs,
            medications = state.medications,
            vetVisits = state.vetVisits,
            vetOrders = state.vetOrders
        )
        if (!started) {
            showToast("امکان باز کردن صفحه چاپ روی این دستگاه وجود ندارد.")
        }
    }
}
