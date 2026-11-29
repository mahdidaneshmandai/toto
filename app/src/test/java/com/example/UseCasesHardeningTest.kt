package com.example

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import android.util.Base64
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.MagazineHttpResponse
import com.example.ai.MagazineUiState
import com.example.ai.ParrotMagazineService
import com.example.billing.*
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import com.example.data.model.*
import com.example.domain.service.OccurrenceState
import com.example.domain.service.PremiumService
import com.example.domain.service.TodayOccurrence
import com.example.domain.usecase.*
import com.example.security.SecureVault
import com.example.security.StoreLicenseVerifier
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.UiError
import com.example.util.JalaliUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.zip.ZipException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UseCasesHardeningTest {

    private lateinit var app: Application
    private lateinit var db: ParrotDatabase
    private lateinit var repository: ParrotRepository
    private lateinit var keyPair: KeyPair
    private lateinit var pubKeyBase64: String
    private var fakeClockMs: Long = 1_700_000_000_000L
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        app = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(app, ParrotDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ParrotRepository(db.parrotDao())
        fakeClockMs = 1_700_000_000_000L
        val kpg = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }
        keyPair = kpg.generateKeyPair()
        pubKeyBase64 = Base64.encodeToString(keyPair.public.encoded, Base64.NO_WRAP)
    }

    @After
    fun tearDown() {
        SecureVault.sealPremiumEntitlement(app, isPremium = false)
        db.close()
        Dispatchers.resetMain()
    }

    private fun signJson(json: String): String {
        val signer = Signature.getInstance("SHA1withRSA").apply {
            initSign(keyPair.private)
            update(json.toByteArray(Charsets.UTF_8))
        }
        return Base64.encodeToString(signer.sign(), Base64.NO_WRAP)
    }

    private fun signedPurchaseRecord(token: String = "tok-valid"): StorePurchaseRecord {
        val json = """{"orderId":"ord-1","productId":"premium_full","purchaseToken":"$token","purchaseState":0}"""
        return StorePurchaseRecord(
            storeId = StoreLicenseVerifier.BAZAAR_PACKAGE,
            productId = PremiumService.PREMIUM_SKU,
            orderId = "ord-1",
            purchaseToken = token,
            signedDataJson = json,
            dataSignature = signJson(json),
            isPurchased = true
        )
    }

    private fun createGateway(queryResult: () -> BillingQueryResult): BillingGateway {
        return object : BillingGateway {
            override val billingState: StateFlow<BillingUiState> = MutableStateFlow(BillingUiState())
            override suspend fun ensureConnected(): Boolean = true
            override suspend fun fetchProductDetails(sku: String): BillingSkuInfo? = null
            override suspend fun queryOwnedPurchases(): BillingQueryResult = queryResult()
            override suspend fun purchaseProduct(
                registry: ActivityResultRegistry,
                sku: String,
                payload: String
            ): BillingPurchaseResult = BillingPurchaseResult.Cancelled
            override fun disconnect() = Unit
        }
    }

    @Test
    fun launchSafeRethrowsCancellationAndMapsExceptionsWithoutLeakingRawMessage() = kotlinx.coroutines.runBlocking {
        assertEquals(UiError.DiskFull, UiError.fromThrowable(SQLiteFullException("SQLITE_FULL: secret path /data/user/0")))
        assertEquals(UiError.DatabaseError, UiError.fromThrowable(SQLiteException("no such column x")))
        assertEquals(UiError.InvalidBackup, UiError.fromThrowable(ZipException("zip bad header")))
        assertEquals(UiError.Unknown, UiError.fromThrowable(IllegalStateException("internal_secret_token_999")))

        val vm = AppViewModel(app)
        val receivedToasts = mutableListOf<String>()
        val collectJob = launch(UnconfinedTestDispatcher()) {
            vm.toastMessages.collect { receivedToasts.add(it) }
        }

        // خطای ناشناخته نباید پیام خام Exception را به کاربر نشان دهد
        val errJob = vm.launchSafe {
            throw IllegalStateException("SENSITIVE_DB_PATH_LEAK")
        }
        errJob.join()
        assertEquals(UiError.Unknown, vm.uiError.value)
        assertTrue(receivedToasts.isNotEmpty())
        assertFalse(receivedToasts.last().contains("SENSITIVE_DB_PATH_LEAK"))
        assertEquals(UiError.Unknown.userMessageFa, receivedToasts.last())

        // خطای پر شدن دیسک باید به پیام فارسی DiskFull نگاشت شود
        val fullJob = vm.launchSafe {
            throw SQLiteFullException("database or disk is full")
        }
        fullJob.join()
        assertEquals(UiError.DiskFull, vm.uiError.value)
        assertEquals(UiError.DiskFull.userMessageFa, receivedToasts.last())

        // CancellationException باید دوباره پرتاب شود و به عنوان خطای UI ثبت نشود
        vm.clearUiError()
        val toastCountBeforeCancel = receivedToasts.size
        val cancelledJob = vm.launchSafe {
            throw CancellationException("coroutine cancelled intentionally")
        }
        cancelledJob.join()
        assertTrue(cancelledJob.isCancelled)
        assertNull(vm.uiError.value)
        assertEquals(toastCountBeforeCancel, receivedToasts.size)

        collectJob.cancel()
    }

    private fun newPremiumUseCase(store: SettingsDataStore): SettingsPremiumUseCase {
        return SettingsPremiumUseCase(
            appContext = app,
            repository = repository,
            settingsStore = store,
            nowMs = { fakeClockMs },
            isDebugBuild = false
        )
    }

    @Test
    fun startupVerificationUnlocksWhenPurchaseIsValid() = runTest {
        val store = SettingsDataStore(app, nowMs = { fakeClockMs })
        val useCase = newPremiumUseCase(store)
        val validGateway = createGateway { BillingQueryResult.Success(listOf(signedPurchaseRecord())) }

        val outcome = useCase.verifyStartupEntitlement(validGateway, pubKeyBase64)
        assertEquals(StartupVerificationOutcome.VERIFIED_ONLINE, outcome)
        assertTrue(store.settingsFlow.first().isPremium)
        assertEquals(fakeClockMs, SecureVault.getPremiumVerifiedAtMs(app))
    }

    @Test
    fun startupVerificationClearsPremiumWhenPurchaseIsRevoked() = runTest {
        val store = SettingsDataStore(app, nowMs = { fakeClockMs })
        val useCase = newPremiumUseCase(store)
        useCase.verifyStartupEntitlement(
            createGateway { BillingQueryResult.Success(listOf(signedPurchaseRecord())) },
            pubKeyBase64
        )
        assertTrue(store.settingsFlow.first().isPremium)

        val revokedGateway = createGateway { BillingQueryResult.Success(emptyList()) }
        val revokedOutcome = useCase.verifyStartupEntitlement(revokedGateway, pubKeyBase64)
        assertEquals(StartupVerificationOutcome.CLEARED_REVOKED, revokedOutcome)
        assertFalse(store.settingsFlow.first().isPremium)
    }

    @Test
    fun startupVerificationKeepsPremiumOfflineWithinGracePeriod() = runTest {
        val store = SettingsDataStore(app, nowMs = { fakeClockMs })
        val useCase = newPremiumUseCase(store)
        useCase.verifyStartupEntitlement(
            createGateway { BillingQueryResult.Success(listOf(signedPurchaseRecord())) },
            pubKeyBase64
        )

        fakeClockMs += 6L * 24 * 60 * 60 * 1000L
        val offlineGateway = createGateway { BillingQueryResult.Error("آفلاین") }
        val withinGraceOutcome = useCase.verifyStartupEntitlement(offlineGateway, pubKeyBase64)
        assertEquals(StartupVerificationOutcome.OFFLINE_WITHIN_GRACE, withinGraceOutcome)
        assertTrue(store.settingsFlow.first().isPremium)
    }

    @Test
    fun startupVerificationClearsPremiumOfflinePastGracePeriod() = runTest {
        val store = SettingsDataStore(app, nowMs = { fakeClockMs })
        val useCase = newPremiumUseCase(store)
        useCase.verifyStartupEntitlement(
            createGateway { BillingQueryResult.Success(listOf(signedPurchaseRecord())) },
            pubKeyBase64
        )

        fakeClockMs += (7L * 24 * 60 * 60 * 1000L) + 60_000L
        val offlineGateway = createGateway { BillingQueryResult.Error("آفلاین") }
        val expiredOutcome = useCase.verifyStartupEntitlement(offlineGateway, pubKeyBase64)
        assertEquals(StartupVerificationOutcome.CLEARED_GRACE_EXPIRED, expiredOutcome)
        assertFalse(store.settingsFlow.first().isPremium)
    }

    @Test
    fun startupVerificationRejectsTamperedDataStoreWithoutVaultSeal() = runTest {
        val store = SettingsDataStore(app, nowMs = { fakeClockMs })
        val useCase = newPremiumUseCase(store)

        store.writeRawPremiumFlagForTest(true)
        assertFalse(store.settingsFlow.first().isPremium)

        val offlineGateway = createGateway { BillingQueryResult.Error("آفلاین") }
        val tamperOutcome = useCase.verifyStartupEntitlement(offlineGateway, pubKeyBase64)
        assertEquals(StartupVerificationOutcome.CLEARED_INVALID_OR_TAMPERED, tamperOutcome)
        assertFalse(store.settingsFlow.first().isPremium)
    }

    @Test
    fun allFocusedUseCasesWorkIndependently() = runTest {
        val store = SettingsDataStore(app, nowMs = { fakeClockMs })
        val scheduled = mutableListOf<String>()
        val cancelled = mutableListOf<String>()

        val birdsUseCase = BirdsUseCase(
            appContext = app,
            repository = repository,
            settingsStore = store,
            scheduleAlarmFn = { _, r, _ -> scheduled.add(r.id) },
            cancelAlarmFn = { _, id -> cancelled.add(id) }
        )
        val weightUseCase = WeightUseCase(repository)
        val healthUseCase = HealthUseCase(app, repository) { _, r, _ -> scheduled.add(r.id) }
        val remindersUseCase = RemindersUseCase(
            appContext = app,
            repository = repository,
            nowMs = { fakeClockMs },
            scheduleAlarmFn = { _, r, _ -> scheduled.add(r.id) },
            cancelAlarmFn = { _, id -> cancelled.add(id) },
            scheduleSnoozeFn = { _, id, _, _, _, _ -> scheduled.add("snooze_$id") }
        )
        val magazineService = ParrotMagazineService(
            repository = repository,
            transport = { _, _ ->
                MagazineHttpResponse(
                    200,
                    """{"ok":true,"dateISO":"2026-11-29","articles":[{"id":"a1","titleFa":"مراقبت علمی","categoryFa":"تغذیه علمی","sourceName":"Lafeber","sourceDomain":"lafeber.com","readMinutes":4,"summaryFa":"خلاصه","bodyParagraphs":["بند اول"],"keyTakeawayFa":"نکته"}]}"""
                )
            },
            todayIsoProvider = { "2026-11-29" }
        )
        val magazineUseCase = MagazineUseCase(magazineService, todayIsoProvider = { "2026-11-29" })

        // BirdsUseCase
        val birdId = birdsUseCase.saveBird(Bird("", "کیوی", "cockatiel", Gender.MALE), isNew = true)
        assertEquals(birdId, store.settingsFlow.first().selectedBirdId)

        // WeightUseCase
        val wId = weightUseCase.saveWeight(WeightEntry("", birdId, 95.0, JalaliUtils.todayISO()))
        assertEquals(95.0, weightUseCase.computeStats(repository.getAllSnapshot().weights).latestGrams ?: 0.0, 0.01)
        weightUseCase.deleteWeight(wId)
        assertTrue(repository.getAllSnapshot().weights.isEmpty())

        // HealthUseCase
        val msg = healthUseCase.toggleCareLog(birdId, JalaliUtils.todayISO(), CareType.FED)
        assertTrue(msg.contains("ثبت شد"))
        assertEquals(1, healthUseCase.computeCareStreak(birdId, repository.getAllCareLogsOnce()))

        // RemindersUseCase
        val rem = remindersUseCase.saveReminder(
            Reminder("", birdId, ReminderKind.WATER, "تعویض آب", "09:00", JalaliUtils.todayISO()),
            notificationsEnabled = true
        )
        assertTrue(rem.id in scheduled)
        val occ = TodayOccurrence(
            id = "occ_u",
            reminderId = rem.id,
            birdId = birdId,
            kind = ReminderKind.WATER,
            title = rem.title,
            subtitle = null,
            time = rem.time,
            occurrenceDate = JalaliUtils.todayISO(),
            state = OccurrenceState.DUE
        )
        remindersUseCase.snoozeOccurrence(occ, 10, notificationsEnabled = true)
        assertTrue("snooze_${rem.id}" in scheduled)
        remindersUseCase.deleteReminder(rem.id)
        assertTrue(rem.id in cancelled)

        // MagazineUseCase
        assertNull(magazineUseCase.loadInitialCachedState())
        val magState = magazineUseCase.refreshDailyMagazine(forceRefresh = true)
        assertTrue(magState is MagazineUiState.Success)
        assertTrue(magazineUseCase.loadInitialCachedState() is MagazineUiState.Success)

        // Delete bird cascade
        birdsUseCase.deleteBird(birdId, repository.getAllBirdsOnce(), emptyList())
        assertTrue(repository.getAllBirdsOnce().isEmpty())
    }
}
