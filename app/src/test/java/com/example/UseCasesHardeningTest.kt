package com.example

import android.app.Application
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.MagazineHttpResponse
import com.example.ai.MagazineUiState
import com.example.ai.ParrotMagazineService
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import com.example.data.model.*
import com.example.domain.service.OccurrenceState
import com.example.domain.service.TodayOccurrence
import com.example.domain.usecase.*
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.UiError
import com.example.util.JalaliUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import java.util.zip.ZipException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UseCasesHardeningTest {

    private lateinit var app: Application
    private lateinit var db: ParrotDatabase
    private lateinit var repository: ParrotRepository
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
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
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

    @Test
    fun allFocusedUseCasesWorkIndependently() = runTest {
        val store = SettingsDataStore(app)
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
