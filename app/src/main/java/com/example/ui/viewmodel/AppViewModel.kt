package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.activity.result.ActivityResultRegistry
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ParrotYarApp
import com.example.ai.MagazineUiState
import com.example.ai.ParrotMagazineService
import com.example.billing.BillingGateway
import com.example.billing.BillingUiState
import com.example.billing.PoolakeyBillingGateway
import com.example.data.model.*
import com.example.domain.service.PremiumLimits
import com.example.domain.service.PremiumService
import com.example.domain.service.TodayOccurrence
import com.example.domain.usecase.*
import com.example.security.IntegrityReport
import com.example.security.SecurityIntegrityManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// وضعیت جامع و واکنش‌گرای برنامه طوطی‌یار
data class ParrotUiState(
    val isLoading: Boolean = true,
    val settings: AppSettings = AppSettings(),
    val birds: List<Bird> = emptyList(),
    val selectedBird: Bird? = null,
    val weights: List<WeightEntry> = emptyList(),
    val careLogs: List<CareLog> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val completions: List<ReminderCompletion> = emptyList(),
    val vetVisits: List<VetVisit> = emptyList(),
    val vetOrders: List<VetOrder> = emptyList(),
    val medications: List<Medication> = emptyList(),
    val trainingSessions: List<TrainingSession> = emptyList(),
    val vocabulary: List<VocabularyItem> = emptyList(),
    val breedingEvents: List<BreedingEvent> = emptyList()
) {
    val limits: PremiumLimits get() = PremiumService.limitsFor(settings.isPremium)
}

// ویومدل مرکزی جهت هماهنگی UseCaseها، وضعیت UI و مدیریت ایمن خطاها
class AppViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "AppViewModel"
    }

    private val app = application as ParrotYarApp
    private val repository = app.repository
    private val settingsStore = app.settingsStore

    val birdsUseCase = BirdsUseCase(app, repository, settingsStore)
    val healthUseCase = HealthUseCase(app, repository)
    val remindersUseCase = RemindersUseCase(app, repository)
    val weightUseCase = WeightUseCase(repository)
    val settingsPremiumUseCase = SettingsPremiumUseCase(app, repository, settingsStore)
    val magazineUseCase = MagazineUseCase(ParrotMagazineService(repository))

    private var billingGateway: BillingGateway = PoolakeyBillingGateway(app)
    private var rsaKeyForBilling: String = BuildConfig.STORE_RSA_PUBLIC_KEY
    private var billingCollectorJob: Job? = null

    private val _billingState = MutableStateFlow(billingGateway.billingState.value)
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    private val _integrityReport = MutableStateFlow(SecurityIntegrityManager.verifyEnvironment(app))
    val integrityReport: StateFlow<IntegrityReport> = _integrityReport.asStateFlow()

    private val _magazineState = MutableStateFlow<MagazineUiState>(MagazineUiState.Idle)
    val magazineState: StateFlow<MagazineUiState> = _magazineState.asStateFlow()

    private val _uiError = MutableStateFlow<UiError?>(null)
    val uiError: StateFlow<UiError?> = _uiError.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    init {
        observeBillingGateway(billingGateway)
        launchSafe {
            val cachedState = magazineUseCase.loadInitialCachedState()
            if (cachedState != null && _magazineState.value is MagazineUiState.Idle) {
                _magazineState.value = cachedState
            }
        }
        launchSafe {
            settingsPremiumUseCase.verifyStartupEntitlement(billingGateway, rsaKeyForBilling)
        }
    }

    private fun observeBillingGateway(gateway: BillingGateway) {
        billingCollectorJob?.cancel()
        billingCollectorJob = viewModelScope.launch {
            gateway.billingState.collect { st ->
                _billingState.value = st
            }
        }
    }

    internal fun setBillingGatewayForTest(gateway: BillingGateway, rsaPublicKey: String) {
        billingGateway.disconnect()
        billingGateway = gateway
        rsaKeyForBilling = rsaPublicKey
        observeBillingGateway(gateway)
    }

    override fun onCleared() {
        billingCollectorJob?.cancel()
        billingGateway.disconnect()
        super.onCleared()
    }

    fun recheckIntegrity() {
        _integrityReport.value = SecurityIntegrityManager.verifyEnvironment(app)
    }

    fun clearUiError() {
        _uiError.value = null
    }

    fun showToast(message: String) {
        _toastMessages.tryEmit(message)
    }

    internal fun launchSafe(successMsg: String? = null, block: suspend () -> Unit): Job {
        return viewModelScope.launch {
            try {
                block()
                _uiError.value = null
                if (successMsg != null) showToast(successMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unhandled operation error", e)
                val mapped = UiError.fromThrowable(e)
                _uiError.value = mapped
                showToast(mapped.userMessageFa)
            }
        }
    }

    private val dataFlowA = combine(
        settingsStore.settingsFlow,
        repository.birdsFlow,
        repository.weightsFlow,
        repository.careLogsFlow,
        repository.remindersFlow
    ) { settings, birds, weights, careLogs, reminders ->
        Tuple5(settings, birds, weights, careLogs, reminders)
    }

    private val dataFlowB = combine(
        repository.completionsFlow,
        repository.vetVisitsFlow,
        repository.medicationsFlow,
        repository.trainingSessionsFlow,
        repository.vocabularyFlow
    ) { completions, vetVisits, medications, training, vocab ->
        Tuple5(completions, vetVisits, medications, training, vocab)
    }

    private val dataFlowC = combine(
        repository.breedingEventsFlow,
        repository.vetOrdersFlow
    ) { breeding, vetOrders ->
        breeding to vetOrders
    }

    val uiState: StateFlow<ParrotUiState> = combine(
        dataFlowA,
        dataFlowB,
        dataFlowC
    ) { a, b, c ->
        val selected = a.second.firstOrNull { it.id == a.first.selectedBirdId } ?: a.second.firstOrNull()
        ParrotUiState(
            isLoading = false,
            settings = a.first,
            birds = a.second,
            selectedBird = selected,
            weights = a.third,
            careLogs = a.fourth,
            reminders = a.fifth,
            completions = b.first,
            vetVisits = b.second,
            vetOrders = c.second,
            medications = b.third,
            trainingSessions = b.fourth,
            vocabulary = b.fifth,
            breedingEvents = c.first
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ParrotUiState()
    )

    // مجله علمی
    fun loadDailyMagazine(forceRefresh: Boolean = false) {
        launchSafe {
            _magazineState.value = MagazineUiState.Loading
            _magazineState.value = magazineUseCase.refreshDailyMagazine(forceRefresh)
        }
    }

    // پرنده‌ها و داده‌های نمونه
    fun selectBird(birdId: String) {
        launchSafe { birdsUseCase.selectBird(birdId) }
    }

    fun completeOnboarding() {
        launchSafe { settingsPremiumUseCase.completeOnboarding() }
    }

    fun loadDemoData(finishOnboarding: Boolean = false) {
        launchSafe("داده‌های نمونه با موفقیت بارگذاری شد.") {
            birdsUseCase.loadDemoData(finishOnboarding, uiState.value.settings.notificationsEnabled)
        }
    }

    fun clearDemoData() {
        launchSafe("داده‌های نمونه حذف شدند.") { birdsUseCase.clearDemoData() }
    }

    fun saveBird(bird: Bird, isNew: Boolean, onSaved: (String) -> Unit = {}) {
        launchSafe(if (isNew) "پرنده جدید اضافه شد." else "اطلاعات پرنده به‌روزرسانی شد.") {
            val savedId = birdsUseCase.saveBird(bird, isNew)
            onSaved(savedId)
        }
    }

    fun deleteBird(birdId: String) {
        launchSafe("پروفایل پرنده و تمام سوابق آن حذف شد.") {
            birdsUseCase.deleteBird(birdId, uiState.value.birds, uiState.value.reminders)
        }
    }

    // وزن‌ها
    fun saveWeight(entry: WeightEntry, replaceExistingSameDayId: String? = null) {
        launchSafe("وزن پرنده ثبت شد.") { weightUseCase.saveWeight(entry, replaceExistingSameDayId) }
    }

    fun deleteWeight(id: String) {
        launchSafe("رکورد وزن حذف شد.") { weightUseCase.deleteWeight(id) }
    }

    // مراقبت روزانه
    fun toggleCareLog(birdId: String, dateISO: String, type: CareType) {
        launchSafe {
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

    fun deleteCareLog(id: String) {
        launchSafe("مورد مراقبت حذف شد.") { healthUseCase.deleteCareLog(id) }
    }

    fun computeCareStreak(birdId: String): Int =
        healthUseCase.computeCareStreak(birdId, uiState.value.careLogs)

    // یادآورها
    fun saveReminder(reminder: Reminder, onSaved: () -> Unit = {}) {
        launchSafe("یادآور ذخیره شد.") {
            remindersUseCase.saveReminder(reminder, uiState.value.settings.notificationsEnabled)
            onSaved()
        }
    }

    fun toggleReminderActive(reminder: Reminder) {
        launchSafe {
            remindersUseCase.toggleReminderActive(reminder, uiState.value.settings.notificationsEnabled)
        }
    }

    fun deleteReminder(id: String) {
        launchSafe("یادآور حذف شد.") { remindersUseCase.deleteReminder(id) }
    }

    fun markOccurrenceDone(occ: TodayOccurrence) {
        launchSafe {
            val markedDone = remindersUseCase.markOccurrenceDone(occ, uiState.value.birds)
            if (markedDone) showToast("انجام شد و در مراقبت روزانه ثبت گردید.")
        }
    }

    fun snoozeOccurrence(occ: TodayOccurrence, minutes: Int) {
        launchSafe("یادآور به ${com.example.util.PersianDigits.toFa(minutes)} دقیقه بعد موکول شد.") {
            remindersUseCase.snoozeOccurrence(occ, minutes, uiState.value.settings.notificationsEnabled)
        }
    }

    // سلامت، ویزیت، دستورات دامپزشک، دارو، آموزش، تولیدمثل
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
                notificationsEnabled = uiState.value.settings.notificationsEnabled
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
        launchSafe {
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

    // تنظیمات، نسخه ویژه و پشتیبان
    fun setDarkMode(mode: DarkModePref) {
        launchSafe { settingsPremiumUseCase.setDarkMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        launchSafe {
            settingsPremiumUseCase.setNotificationsEnabled(enabled, uiState.value.reminders)
        }
    }

    fun toggleDevPremium() {
        launchSafe {
            val next = settingsPremiumUseCase.toggleDevPremium(uiState.value.settings.isPremium)
            if (next != null) {
                showToast(if (next) "حالت ویژه آزمایشی فعال شد!" else "حالت رایگان فعال شد.")
            }
        }
    }

    fun refreshPremiumCatalog() {
        launchSafe { billingGateway.fetchProductDetails(PremiumService.PREMIUM_SKU) }
    }

    fun restorePurchases(isUserTriggered: Boolean = true) {
        launchSafe {
            val outcome = settingsPremiumUseCase.restorePurchases(
                billingGateway = billingGateway,
                rsaPublicKey = rsaKeyForBilling,
                isUserTriggered = isUserTriggered
            )
            if (isUserTriggered && outcome.messageFa != null) {
                showToast(outcome.messageFa)
            }
        }
    }

    fun purchasePremium(registry: ActivityResultRegistry?) {
        if (registry == null) {
            showToast("امکان باز کردن صفحه پرداخت در این وضعیت وجود ندارد.")
            return
        }
        launchSafe {
            val outcome = settingsPremiumUseCase.purchasePremium(
                billingGateway = billingGateway,
                registry = registry,
                rsaPublicKey = rsaKeyForBilling
            )
            if (outcome.messageFa != null) showToast(outcome.messageFa)
            if (outcome.shouldTriggerRestore) restorePurchases(isUserTriggered = true)
        }
    }

    suspend fun buildBackupJson(): String = settingsPremiumUseCase.exportJson()

    suspend fun buildBackupZipBytes(): ByteArray = settingsPremiumUseCase.exportZipBytes()

    fun restoreFromBackupBytes(bytes: ByteArray, onSuccess: () -> Unit = {}) {
        launchSafe("تمام اطلاعات با موفقیت بازیابی شد.") {
            settingsPremiumUseCase.restoreBackupBytes(bytes, uiState.value.settings.notificationsEnabled)
            onSuccess()
        }
    }

    fun restoreFromJson(jsonText: String, onSuccess: () -> Unit = {}) {
        restoreFromBackupBytes(jsonText.toByteArray(Charsets.UTF_8), onSuccess)
    }

    fun printBirdReport(context: Context, bird: Bird) {
        val state = uiState.value
        settingsPremiumUseCase.printBirdReport(
            uiContext = context,
            bird = bird,
            weights = state.weights,
            careLogs = state.careLogs,
            medications = state.medications,
            vetVisits = state.vetVisits,
            vetOrders = state.vetOrders
        )
    }
}

private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
