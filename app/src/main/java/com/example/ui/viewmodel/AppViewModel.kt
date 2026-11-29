package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.activity.result.ActivityResultRegistry
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ParrotYarApp
import com.example.ai.MagazineUiState
import com.example.ai.ParrotMagazineService
import com.example.billing.BillingGateway
import com.example.billing.BillingPurchaseResult
import com.example.billing.BillingQueryResult
import com.example.billing.BillingUiState
import com.example.billing.PoolakeyBillingGateway
import com.example.data.model.*
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.*
import com.example.notifications.NotificationService
import com.example.security.InputSanitizer
import com.example.security.IntegrityReport
import com.example.security.LicenseVerificationResult
import com.example.security.SecurityIntegrityManager
import com.example.util.JalaliUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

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

// ویومدل مرکزی با مدیریت کامل خطاها، امنیت اجرا و عملیات دیتابیس در پس‌زمینه
class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ParrotYarApp
    private val repository = app.repository
    private val settingsStore = app.settingsStore
    private val magazineService by lazy { ParrotMagazineService(repository) }
    private var billingGateway: BillingGateway = PoolakeyBillingGateway(app)
    private var rsaKeyForBilling: String = BuildConfig.STORE_RSA_PUBLIC_KEY

    private val _billingState = MutableStateFlow(billingGateway.billingState.value)
    val billingState: StateFlow<BillingUiState> = _billingState.asStateFlow()

    private val _integrityReport = MutableStateFlow(SecurityIntegrityManager.verifyEnvironment(app))
    val integrityReport: StateFlow<IntegrityReport> = _integrityReport.asStateFlow()

    fun recheckIntegrity() {
        _integrityReport.value = SecurityIntegrityManager.verifyEnvironment(app)
    }

    private val _magazineState = MutableStateFlow<MagazineUiState>(MagazineUiState.Idle)
    val magazineState: StateFlow<MagazineUiState> = _magazineState.asStateFlow()

    init {
        viewModelScope.launch {
            billingGateway.billingState.collect { st ->
                _billingState.value = st
            }
        }
        viewModelScope.launch {
            val cached = magazineService.getCachedEdition()
            if (cached != null && _magazineState.value is MagazineUiState.Idle) {
                val (cachedDate, articles) = cached
                val today = JalaliUtils.todayISO()
                _magazineState.value = MagazineUiState.Success(
                    articles = articles,
                    dateISO = cachedDate,
                    fromCache = true,
                    isStale = cachedDate != today
                )
            }
        }
        restorePurchases(isUserTriggered = false)
    }

    internal fun setBillingGatewayForTest(gateway: BillingGateway, rsaPublicKey: String) {
        billingGateway.disconnect()
        billingGateway = gateway
        rsaKeyForBilling = rsaPublicKey
        viewModelScope.launch {
            gateway.billingState.collect { st ->
                _billingState.value = st
            }
        }
    }

    override fun onCleared() {
        billingGateway.disconnect()
        super.onCleared()
    }

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    fun loadDailyMagazine(topicHintFa: String? = null, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _magazineState.value = MagazineUiState.Loading
            val speciesName = uiState.value.selectedBird?.let { b ->
                SpeciesData.findById(b.speciesId)?.nameFa
            }
            _magazineState.value = magazineService.fetchDailyMagazine(
                speciesFocusFa = speciesName,
                topicHintFa = topicHintFa,
                forceRefresh = forceRefresh
            )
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

    fun showToast(message: String) {
        _toastMessages.tryEmit(message)
    }

    private fun launchSafe(successMsg: String? = null, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (successMsg != null) showToast(successMsg)
            } catch (e: Exception) {
                showToast(e.message?.takeIf { it.isNotBlank() } ?: "خطایی در ذخیره‌سازی رخ داد.")
            }
        }
    }

    // انتخاب پرنده فعال در TopBar
    fun selectBird(birdId: String) {
        launchSafe { settingsStore.setSelectedBirdId(birdId) }
    }

    // تکمیل آنبوردینگ
    fun completeOnboarding() {
        launchSafe { settingsStore.setOnboardingDone(true) }
    }

    // بارگذاری داده‌های نمونه
    fun loadDemoData(finishOnboarding: Boolean = false) {
        launchSafe("داده‌های نمونه با موفقیت بارگذاری شد.") {
            val firstBirdId = SeedService.loadDemoData(repository)
            settingsStore.setDemoDataLoaded(true)
            settingsStore.setSelectedBirdId(firstBirdId)
            if (finishOnboarding) settingsStore.setOnboardingDone(true)
            val reminders = repository.getAllSnapshot().reminders
            val notifEnabled = uiState.value.settings.notificationsEnabled
            reminders.forEach { NotificationService.scheduleNative(app, it, notifEnabled) }
        }
    }

    // حذف داده‌های نمونه
    fun clearDemoData() {
        launchSafe("داده‌های نمونه حذف شدند.") {
            repository.clearDemoData()
            settingsStore.setDemoDataLoaded(false)
        }
    }

    // افزودن یا ویرایش پروفایل پرنده
    fun saveBird(bird: Bird, isNew: Boolean, onSaved: (String) -> Unit = {}) {
        launchSafe(if (isNew) "پرنده جدید اضافه شد." else "اطلاعات پرنده به‌روزرسانی شد.") {
            val finalBird = if (bird.id.isBlank()) bird.copy(id = UUID.randomUUID().toString()) else bird
            repository.upsertBird(finalBird)
            settingsStore.setSelectedBirdId(finalBird.id)
            settingsStore.setOnboardingDone(true)
            onSaved(finalBird.id)
        }
    }

    // حذف آبشاری پرنده و تمام سوابق مرتبط
    fun deleteBird(birdId: String) {
        launchSafe("پروفایل پرنده و تمام سوابق آن حذف شد.") {
            val birdReminders = uiState.value.reminders.filter { it.birdId == birdId }
            birdReminders.forEach { NotificationService.cancelReminder(app, it.id) }
            repository.deleteBirdCascade(birdId)
            val remaining = uiState.value.birds.firstOrNull { it.id != birdId }
            settingsStore.setSelectedBirdId(remaining?.id)
        }
    }

    // ثبت یا ویرایش وزن
    fun saveWeight(entry: WeightEntry, replaceExistingSameDayId: String? = null) {
        launchSafe("وزن پرنده ثبت شد.") {
            val id = replaceExistingSameDayId ?: entry.id.ifBlank { UUID.randomUUID().toString() }
            repository.upsertWeight(entry.copy(id = id))
        }
    }

    fun deleteWeight(id: String) {
        launchSafe("رکورد وزن حذف شد.") { repository.deleteWeight(id) }
    }

    // تغییر وضعیت دکمه‌های مراقبت روزانه (یک ضربه برای ثبت یا حذف در تاریخ انتخابی)
    fun toggleCareLog(birdId: String, dateISO: String, type: CareType) {
        launchSafe {
            val existing = uiState.value.careLogs.firstOrNull {
                it.birdId == birdId && it.date == dateISO && it.type == type
            }
            if (existing != null) {
                repository.deleteCareLogById(existing.id)
                showToast("مورد «${type.labelFa}» حذف شد.")
            } else {
                repository.upsertCareLog(
                    CareLog(
                        id = UUID.randomUUID().toString(),
                        birdId = birdId,
                        date = dateISO,
                        type = type
                    )
                )
                if (type.isWarning) {
                    showToast("علامت هشدار «${type.labelFa}» ثبت شد؛ لطفاً وضعیت پرنده را با دامپزشک بررسی کنید.")
                } else {
                    showToast("«${type.labelFa}» ثبت شد.")
                }
            }
        }
    }

    // ثبت مراقبت روزانه با یادداشت یا عکس (فشار طولانی)
    fun saveCareLogWithDetails(
        birdId: String,
        dateISO: String,
        type: CareType,
        note: String?,
        photo: String?
    ) {
        launchSafe("جزئیات مراقبت ذخیره شد.") {
            val existing = uiState.value.careLogs.firstOrNull {
                it.birdId == birdId && it.date == dateISO && it.type == type
            }
            val item = CareLog(
                id = existing?.id ?: UUID.randomUUID().toString(),
                birdId = birdId,
                date = dateISO,
                type = type,
                note = note?.trim()?.ifBlank { null },
                photo = photo,
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
            repository.upsertCareLog(item)
        }
    }

    fun deleteCareLog(id: String) {
        launchSafe("مورد مراقبت حذف شد.") { repository.deleteCareLogById(id) }
    }

    // محاسبه زنجیره روزهای پیاپی تغذیه/آب برای پرنده
    fun computeCareStreak(birdId: String): Int {
        val loggedDates = uiState.value.careLogs
            .filter { it.birdId == birdId && (it.type == CareType.FED || it.type == CareType.WATER) }
            .map { it.date }
            .toSet()
        if (loggedDates.isEmpty()) return 0
        var streak = 0
        var checkDate = JalaliUtils.todayISO()
        if (checkDate !in loggedDates) {
            val yesterday = JalaliUtils.addDaysISO(checkDate, -1)
            if (yesterday in loggedDates) checkDate = yesterday else return 0
        }
        while (checkDate in loggedDates) {
            streak++
            checkDate = JalaliUtils.addDaysISO(checkDate, -1)
        }
        return streak
    }

    // ذخیره و زمان‌بندی یادآور
    fun saveReminder(reminder: Reminder, onSaved: () -> Unit = {}) {
        launchSafe("یادآور ذخیره شد.") {
            val finalReminder = if (reminder.id.isBlank()) {
                reminder.copy(id = UUID.randomUUID().toString())
            } else reminder
            repository.upsertReminder(finalReminder)
            NotificationService.scheduleNative(app, finalReminder, uiState.value.settings.notificationsEnabled)
            onSaved()
        }
    }

    fun toggleReminderActive(reminder: Reminder) {
        launchSafe {
            val updated = reminder.copy(active = !reminder.active)
            repository.upsertReminder(updated)
            NotificationService.scheduleNative(app, updated, uiState.value.settings.notificationsEnabled)
        }
    }

    fun deleteReminder(id: String) {
        launchSafe("یادآور حذف شد.") {
            NotificationService.cancelReminder(app, id)
            repository.deleteReminder(id)
        }
    }

    // انجام شدن یادآور امروز + ایجاد خودکار لاگ مراقبت متناظر
    fun markOccurrenceDone(occ: TodayOccurrence) {
        launchSafe("انجام شد و در مراقبت روزانه ثبت گردید.") {
            if (occ.state == OccurrenceState.DONE) {
                repository.deleteCompletionForOccurrence(occ.reminderId, occ.occurrenceDate)
                return@launchSafe
            }
            repository.upsertCompletion(
                ReminderCompletion(
                    id = "${occ.reminderId}_${occ.occurrenceDate}",
                    reminderId = occ.reminderId,
                    occurrenceDate = occ.occurrenceDate,
                    status = CompletionStatus.DONE
                )
            )
            val linkedCare = occ.kind.linkedCareType
            if (linkedCare != null) {
                val targetBirdIds = if (occ.birdId != null) {
                    listOf(occ.birdId)
                } else {
                    uiState.value.birds.map { it.id }
                }
                targetBirdIds.forEach { bId ->
                    val alreadyLogged = uiState.value.careLogs.any {
                        it.birdId == bId && it.date == occ.occurrenceDate && it.type == linkedCare
                    }
                    if (!alreadyLogged) {
                        repository.upsertCareLog(
                            CareLog(
                                id = UUID.randomUUID().toString(),
                                birdId = bId,
                                date = occ.occurrenceDate,
                                type = linkedCare,
                                note = "ثبت خودکار از یادآور: ${occ.title}"
                            )
                        )
                    }
                }
            }
        }
    }

    // تعویق یادآور به ۱۰ دقیقه یا ۱ ساعت بعد
    fun snoozeOccurrence(occ: TodayOccurrence, minutes: Int) {
        launchSafe("یادآور به ${com.example.util.PersianDigits.toFa(minutes)} دقیقه بعد موکول شد.") {
            val until = System.currentTimeMillis() + minutes * 60_000L
            repository.upsertCompletion(
                ReminderCompletion(
                    id = "${occ.reminderId}_${occ.occurrenceDate}",
                    reminderId = occ.reminderId,
                    occurrenceDate = occ.occurrenceDate,
                    status = CompletionStatus.SNOOZED,
                    snoozeUntil = until
                )
            )
            if (uiState.value.settings.notificationsEnabled) {
                NotificationService.scheduleSnooze(
                    context = app,
                    reminderId = occ.reminderId,
                    occurrenceDate = occ.occurrenceDate,
                    title = occ.title,
                    body = "یادآور ${occ.kind.labelFa} در طوطی‌یار",
                    minutes = minutes
                )
            }
        }
    }

    // ویزیت دامپزشک + ساخت خودکار یادآور پیگیری و تبدیل توصیه‌ها به چک‌لیست دستورات
    fun saveVetVisit(
        visit: VetVisit,
        autoCreateFollowUpReminder: Boolean = true,
        createOrderLinesFromVetOrders: Boolean = true
    ) {
        launchSafe("سابقه ویزیت و توصیه‌های دامپزشکی ذخیره شد.") {
            val finalVisit = if (visit.id.isBlank()) visit.copy(id = UUID.randomUUID().toString()) else visit
            repository.upsertVetVisit(finalVisit)

            // اگر برای تاریخ ویزیت وزنی در مطب ثبت شده باشد، در تاریخچه وزن هم قابل ثبت است؟
            // برای جلوگیری از تداخل با توزین صبحگاهی، وزن مطب را جداگانه در پرونده ویزیت نگه می‌داریم.
            val nextDate = finalVisit.nextVisitDate
            if (autoCreateFollowUpReminder && !nextDate.isNullOrBlank() && InputSanitizer.isValidIsoDate(nextDate)) {
                val followUp = Reminder(
                    id = "vet_followup_${finalVisit.id}",
                    birdId = finalVisit.birdId,
                    kind = ReminderKind.VET,
                    title = "مراجعه بعدی دامپزشک (${finalVisit.clinic ?: finalVisit.reason})",
                    time = "10:00",
                    startDate = nextDate,
                    repeat = RepeatType.NONE,
                    active = true
                )
                repository.upsertReminder(followUp)
                NotificationService.scheduleNative(app, followUp, uiState.value.settings.notificationsEnabled)
            }

            if (createOrderLinesFromVetOrders && !finalVisit.vetOrders.isNullOrBlank()) {
                val lines = finalVisit.vetOrders
                    .split('\n', '؛')
                    .map { it.trim().trimStart('-', '•', '*') .trim() }
                    .filter { it.length >= 3 }
                val existingOrdersForVisit = uiState.value.vetOrders
                    .filter { it.visitId == finalVisit.id }
                    .map { it.instruction }
                    .toSet()
                lines.forEach { line ->
                    if (line !in existingOrdersForVisit) {
                        repository.upsertVetOrder(
                            VetOrder(
                                id = UUID.randomUUID().toString(),
                                birdId = finalVisit.birdId,
                                visitId = finalVisit.id,
                                instruction = line,
                                category = VetOrderCategory.GENERAL,
                                dueDate = finalVisit.nextVisitDate,
                                completed = false
                            )
                        )
                    }
                }
            }
        }
    }

    fun deleteVetVisit(id: String) {
        launchSafe("ویزیت حذف شد.") { repository.deleteVetVisit(id) }
    }

    // دستورات و توصیه‌های دامپزشک
    fun saveVetOrder(order: VetOrder) {
        launchSafe("توصیه دامپزشک ذخیره شد.") {
            repository.upsertVetOrder(
                if (order.id.isBlank()) order.copy(id = UUID.randomUUID().toString()) else order
            )
        }
    }

    fun toggleVetOrderCompleted(order: VetOrder) {
        launchSafe {
            val updated = order.copy(completed = !order.completed)
            repository.upsertVetOrder(updated)
            showToast(if (updated.completed) "توصیه دامپزشک انجام شد." else "توصیه به فهرست پیگیری بازگشت.")
        }
    }

    fun deleteVetOrder(id: String) {
        launchSafe("دستور دامپزشک حذف شد.") { repository.deleteVetOrder(id) }
    }

    // داروها
    fun saveMedication(med: Medication) {
        launchSafe("برنامه دارویی ذخیره شد.") {
            repository.upsertMedication(
                if (med.id.isBlank()) med.copy(id = UUID.randomUUID().toString()) else med
            )
        }
    }

    fun deleteMedication(id: String) {
        launchSafe("دارو حذف شد.") { repository.deleteMedication(id) }
    }

    // آموزش و دایره لغات
    fun saveTrainingSession(session: TrainingSession) {
        launchSafe("جلسه آموزش ثبت شد.") {
            repository.upsertTrainingSession(
                if (session.id.isBlank()) session.copy(id = UUID.randomUUID().toString()) else session
            )
        }
    }

    fun deleteTrainingSession(id: String) {
        launchSafe("جلسه آموزش حذف شد.") { repository.deleteTrainingSession(id) }
    }

    fun saveVocabulary(item: VocabularyItem) {
        launchSafe("کلمه جدید به دایره لغات اضافه شد.") {
            repository.upsertVocabulary(
                if (item.id.isBlank()) item.copy(id = UUID.randomUUID().toString()) else item
            )
        }
    }

    fun deleteVocabulary(id: String) {
        launchSafe("کلمه حذف شد.") { repository.deleteVocabulary(id) }
    }

    // تولیدمثل
    fun saveBreedingEvent(event: BreedingEvent) {
        launchSafe("رویداد تولیدمثل ثبت شد.") {
            repository.upsertBreedingEvent(
                if (event.id.isBlank()) event.copy(id = UUID.randomUUID().toString()) else event
            )
        }
    }

    fun deleteBreedingEvent(id: String) {
        launchSafe("رویداد حذف شد.") { repository.deleteBreedingEvent(id) }
    }

    // تنظیمات و نسخه ویژه
    fun setDarkMode(mode: DarkModePref) {
        launchSafe { settingsStore.setDarkMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        launchSafe {
            settingsStore.setNotificationsEnabled(enabled)
            uiState.value.reminders.forEach { NotificationService.scheduleNative(app, it, enabled) }
        }
    }

    // فعال‌سازی آزمایشی نسخه ویژه فقط در بیلد Debug مجاز است و در نسخه انتشار قفل است
    fun toggleDevPremium() {
        if (!BuildConfig.DEBUG) return
        launchSafe {
            val next = !uiState.value.settings.isPremium
            settingsStore.setPremium(next, storeId = "debug_dev", purchaseToken = "debug_only")
            showToast(if (next) "حالت ویژه آزمایشی فعال شد!" else "حالت رایگان فعال شد.")
        }
    }

    fun refreshPremiumCatalog() {
        viewModelScope.launch {
            billingGateway.fetchProductDetails(PremiumService.PREMIUM_SKU)
        }
    }

    fun restorePurchases(isUserTriggered: Boolean = true) {
        viewModelScope.launch {
            when (val res = billingGateway.queryOwnedPurchases()) {
                is BillingQueryResult.Success -> {
                    val matched = res.purchases.firstOrNull { it.productId == PremiumService.PREMIUM_SKU && it.isPurchased }
                    if (matched != null) {
                        when (val verified = PremiumService.verifyStorePurchaseRecord(
                            record = matched,
                            expectedPayload = null,
                            rsaPublicKey = rsaKeyForBilling
                        )) {
                            is LicenseVerificationResult.Verified -> {
                                settingsStore.setPremium(
                                    premium = true,
                                    storeId = verified.storeName,
                                    purchaseToken = verified.purchaseToken
                                )
                                if (isUserTriggered) {
                                    showToast("نسخه ویژه شما با موفقیت بازیابی و فعال شد.")
                                }
                            }
                            is LicenseVerificationResult.Failed -> {
                                if (isUserTriggered) showToast(verified.reasonFa)
                            }
                        }
                    } else if (isUserTriggered) {
                        showToast("خرید فعالی برای این حساب در کافه‌بازار یافت نشد.")
                    }
                }
                is BillingQueryResult.Error -> {
                    if (isUserTriggered) showToast(res.messageFa)
                }
            }
        }
    }

    fun purchasePremium(registry: ActivityResultRegistry?) {
        if (registry == null) {
            showToast("امکان باز کردن صفحه پرداخت در این وضعیت وجود ندارد.")
            return
        }
        viewModelScope.launch {
            val nonce = UUID.randomUUID().toString()
            when (val result = billingGateway.purchaseProduct(registry, PremiumService.PREMIUM_SKU, nonce)) {
                is BillingPurchaseResult.Success -> {
                    when (val verified = PremiumService.verifyStorePurchaseRecord(
                        record = result.record,
                        expectedPayload = nonce,
                        rsaPublicKey = rsaKeyForBilling
                    )) {
                        is LicenseVerificationResult.Verified -> {
                            settingsStore.setPremium(
                                premium = true,
                                storeId = verified.storeName,
                                purchaseToken = verified.purchaseToken
                            )
                            showToast("خرید نسخه ویژه با موفقیت تایید و فعال شد.")
                        }
                        is LicenseVerificationResult.Failed -> {
                            showToast(verified.reasonFa)
                        }
                    }
                }
                BillingPurchaseResult.Cancelled -> {
                    showToast("پرداخت توسط شما لغو شد.")
                }
                is BillingPurchaseResult.Error -> {
                    showToast(result.messageFa)
                    if (result.messageFa.contains("بازیابی")) {
                        restorePurchases(isUserTriggered = true)
                    }
                }
            }
        }
    }

    // پشتیبان‌گیری ZIP (شامل manifest، data.json، عکس‌های جداگانه و بررسی SHA-256) و پشتیبانی از JSON قدیمی
    suspend fun buildBackupJson(): String = BackupService.exportJson(repository)

    suspend fun buildBackupZipBytes(): ByteArray = BackupService.exportZipBytes(repository)

    fun restoreFromBackupBytes(bytes: ByteArray, onSuccess: () -> Unit = {}) {
        launchSafe("تمام اطلاعات با موفقیت بازیابی شد.") {
            val snapshot = BackupService.parseBackupBytes(bytes).getOrThrow()
            repository.restoreSnapshot(snapshot)
            val firstBirdId = snapshot.birds.firstOrNull()?.id
            settingsStore.setSelectedBirdId(firstBirdId)
            val notifEnabled = uiState.value.settings.notificationsEnabled
            snapshot.reminders.forEach { NotificationService.scheduleNative(app, it, notifEnabled) }
            onSuccess()
        }
    }

    fun restoreFromJson(jsonText: String, onSuccess: () -> Unit = {}) {
        restoreFromBackupBytes(jsonText.toByteArray(Charsets.UTF_8), onSuccess)
    }

    // چاپ گزارش A4 پرنده
    fun printBirdReport(context: Context, bird: Bird) {
        val state = uiState.value
        val html = ReportService.buildReportHtml(
            bird = bird,
            weights = state.weights.filter { it.birdId == bird.id },
            careLogs = state.careLogs.filter { it.birdId == bird.id },
            medications = state.medications.filter { it.birdId == bird.id },
            vetVisits = state.vetVisits.filter { it.birdId == bird.id },
            vetOrders = state.vetOrders.filter { it.birdId == bird.id }
        )
        ReportService.printReportHtml(context, bird.name, html)
    }
}

private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
