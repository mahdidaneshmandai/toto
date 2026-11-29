package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.model.*
import com.example.notifications.NotificationService
import com.example.notifications.ReminderBootAndTimeReceiver
import com.example.notifications.ReminderReceiver
import com.example.notifications.ScheduleStatus
import com.example.util.JalaliUtils
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReminderFeatureTest {

    private lateinit var context: Application
    private lateinit var db: ParrotDatabase
    private lateinit var repository: ParrotRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = ParrotDatabase.getInstance(context)
        repository = ParrotRepository(db.parrotDao())
        runBlocking {
            db.parrotDao().wipeCompletions()
            db.parrotDao().wipeCareLogs()
            db.parrotDao().wipeReminders()
            db.parrotDao().wipeBirds()
        }
    }

    @After
    fun tearDown() = runBlocking {
        db.parrotDao().wipeCompletions()
        db.parrotDao().wipeCareLogs()
        db.parrotDao().wipeReminders()
        db.parrotDao().wipeBirds()
    }

    private fun millisAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun computeNextTriggerHandlesNoneDailyWeeklyAndMonthlyClamping() {
        val now = millisAt(2026, 9, 22, 10, 0) // ۳۱ شهریور ۱۴۰۵ (سه‌شنبه = اندیس ۳)

        // بدون تکرار: آینده و گذشته
        val futureOnce = Reminder(
            id = "r_none_future",
            kind = ReminderKind.VET,
            title = "ویزیت",
            time = "11:30",
            startDate = "2026-09-22",
            repeat = RepeatType.NONE
        )
        assertEquals(
            millisAt(2026, 9, 22, 11, 30),
            NotificationService.computeNextTriggerMillis(futureOnce, now)
        )
        val pastOnce = futureOnce.copy(time = "08:00")
        assertNull(NotificationService.computeNextTriggerMillis(pastOnce, now))

        // روزانه: اگر ساعت گذشته باشد به فردا می‌رود
        val dailyPassed = Reminder(
            id = "r_daily",
            kind = ReminderKind.FEED,
            title = "غذا",
            time = "09:15",
            startDate = "2026-09-20",
            repeat = RepeatType.DAILY
        )
        assertEquals(
            millisAt(2026, 9, 23, 9, 15),
            NotificationService.computeNextTriggerMillis(dailyPassed, now)
        )

        // هفتگی: بر پایه شنبه=۰ (چهارشنبه = اندیس ۴ -> 2026-09-23)
        val weekly = Reminder(
            id = "r_weekly",
            kind = ReminderKind.CAGE,
            title = "نظافت قفس",
            time = "18:00",
            startDate = "2026-09-19",
            repeat = RepeatType.WEEKLY,
            weekdays = listOf(4) // چهارشنبه
        )
        assertEquals(
            millisAt(2026, 9, 23, 18, 0),
            NotificationService.computeNextTriggerMillis(weekly, now)
        )

        // ماهانه شمسی: روز ۳۱ شهریور ۱۴۰۵ در مهر (۳۰ روزه) به ۳۰ مهر ۱۴۰۵ (2026-10-22) نگاشت می‌شود
        val monthly31 = Reminder(
            id = "r_monthly",
            kind = ReminderKind.NAILS,
            title = "اصلاح ناخن",
            time = "09:00",
            startDate = "2026-09-22", // 1405-06-31
            repeat = RepeatType.MONTHLY
        )
        val expectedMehr30Iso = JalaliUtils.jalaliToISO(1405, 7, 30)
        val nextMonthlyMs = NotificationService.computeNextTriggerMillis(monthly31, now)
        assertNotNull(nextMonthlyMs)
        assertEquals(expectedMehr30Iso, NotificationService.isoDateForMillis(nextMonthlyMs!!))
    }

    @Test
    fun showNotificationAttachesDoneAndSnoozeActionsWithPositiveIds() {
        val shadowApp = Shadows.shadowOf(context)
        shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val notifId = NotificationService.notificationIdFor("rem_abc")
        assertTrue(notifId > 0)

        NotificationService.showNotification(
            context = context,
            id = notifId,
            reminderId = "rem_abc",
            occurrenceDate = "2026-09-22",
            title = "تعویض آب تازه",
            body = "یادآور آب در طوطی‌یار"
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val posted = Shadows.shadowOf(nm).allNotifications
        assertEquals(1, posted.size)
        val actions = posted.first().actions
        assertEquals(2, actions.size)
        assertEquals("انجام شد", actions[0].title.toString())
        assertEquals("۱۰ دقیقه بعد", actions[1].title.toString())
    }

    @Test
    fun receiverHandlesFireDoneAndSnoozeWithRoomPersistenceAndReschedule() = runBlocking {
        val shadowApp = Shadows.shadowOf(context)
        shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val bird = Bird(id = "bird_r1", name = "پسته", speciesId = "cockatiel")
        val reminder = Reminder(
            id = "rem_feed_1",
            birdId = "bird_r1",
            kind = ReminderKind.FEED,
            title = "تغذیه صبح",
            time = "08:30",
            startDate = "2026-01-01",
            repeat = RepeatType.DAILY,
            active = true
        )
        repository.upsertBird(bird)
        repository.upsertReminder(reminder)

        val receiver = ReminderReceiver()
        val occDate = JalaliUtils.todayISO()

        // ۱) اجرای اعلان اصلی: نوتیفیکیشن نمایش داده و نوبت بعدی در AlarmManager زمان‌بندی می‌شود
        receiver.handleIntent(
            context,
            Intent(context, ReminderReceiver::class.java).apply {
                action = NotificationService.ACTION_FIRE_REMINDER
                putExtra(NotificationService.EXTRA_REMINDER_ID, reminder.id)
                putExtra(NotificationService.EXTRA_OCCURRENCE_DATE, occDate)
                putExtra(NotificationService.EXTRA_TITLE, reminder.title)
                putExtra(NotificationService.EXTRA_BODY, "یادآور غذا")
                putExtra(NotificationService.EXTRA_NOTIF_ID, NotificationService.notificationIdFor(reminder.id))
            }
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)
        assertTrue(shadowAlarm.scheduledAlarms.isNotEmpty())

        // ۲) تعویق ۱۰ دقیقه‌ای: وضعیت SNOOZED و آلارم تعویق ثبت می‌شود
        receiver.handleIntent(
            context,
            Intent(context, ReminderReceiver::class.java).apply {
                action = NotificationService.ACTION_SNOOZE_10
                putExtra(NotificationService.EXTRA_REMINDER_ID, reminder.id)
                putExtra(NotificationService.EXTRA_OCCURRENCE_DATE, occDate)
                putExtra(NotificationService.EXTRA_TITLE, reminder.title)
                putExtra(NotificationService.EXTRA_BODY, "یادآور غذا")
                putExtra(NotificationService.EXTRA_NOTIF_ID, NotificationService.notificationIdFor(reminder.id))
            }
        )
        val snoozed = repository.getAllCompletionsOnce().single()
        assertEquals(CompletionStatus.SNOOZED, snoozed.status)
        assertNotNull(snoozed.snoozeUntil)

        // ۳) انجام شد: وضعیت DONE و لاگ خودکار مراقبت روزانه FED ثبت می‌شود
        receiver.handleIntent(
            context,
            Intent(context, ReminderReceiver::class.java).apply {
                action = NotificationService.ACTION_MARK_DONE
                putExtra(NotificationService.EXTRA_REMINDER_ID, reminder.id)
                putExtra(NotificationService.EXTRA_OCCURRENCE_DATE, occDate)
                putExtra(NotificationService.EXTRA_TITLE, reminder.title)
                putExtra(NotificationService.EXTRA_NOTIF_ID, NotificationService.notificationIdFor(reminder.id))
            }
        )
        val completed = repository.getAllCompletionsOnce().single()
        assertEquals(CompletionStatus.DONE, completed.status)
        val logs = repository.getAllCareLogsOnce()
        assertEquals(1, logs.size)
        assertEquals(CareType.FED, logs.single().type)
        assertEquals("bird_r1", logs.single().birdId)
    }

    @Test
    fun bootReceiverReschedulesOnlyActiveReminders() = runBlocking {
        val bird = Bird(id = "bird_b1", name = "آبی", speciesId = "budgie")
        repository.upsertBird(bird)
        repository.upsertReminder(
            Reminder(
                id = "rem_active",
                birdId = "bird_b1",
                kind = ReminderKind.WATER,
                title = "آب تازه",
                time = "09:00",
                startDate = "2026-01-01",
                repeat = RepeatType.DAILY,
                active = true
            )
        )
        repository.upsertReminder(
            Reminder(
                id = "rem_inactive",
                birdId = "bird_b1",
                kind = ReminderKind.CAGE,
                title = "قفس",
                time = "17:00",
                startDate = "2026-01-01",
                repeat = RepeatType.DAILY,
                active = false
            )
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)
        shadowAlarm.scheduledAlarms.clear()

        ReminderBootAndTimeReceiver().rescheduleAllFromStorage(
            appContext = context,
            nowMillis = millisAt(2026, 9, 22, 8, 0)
        )

        assertEquals(1, shadowAlarm.scheduledAlarms.size)
    }

    @Test
    fun exactAlarmDeniedFallsBackGracefullyAndSystemStatusReflectsIssues() {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = Shadows.shadowOf(alarmManager)
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val shadowPower = Shadows.shadowOf(powerManager)
        val shadowApp = Shadows.shadowOf(context)

        // ۱) رد شدن دسترسی آلارم دقیق روی اندروید ۱۲+: زمان‌بندی به حالت Doze-aware با بازگشت وضعیت مناسب انجام می‌شود
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(false)
        shadowPower.setIgnoringBatteryOptimizations(context.packageName, false)
        shadowApp.denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val statusDenied = NotificationService.inspectSystemStatus(context, notificationsEnabledInApp = true)
        assertFalse(statusDenied.exactAlarmAllowed)
        assertTrue(statusDenied.hasExactAlarmIssue)
        assertFalse(statusDenied.batteryOptimizationIgnored)
        assertTrue(statusDenied.hasDozeIssue)
        assertFalse(statusDenied.notificationsPermissionGranted)
        assertTrue(statusDenied.hasAnyIssue)

        val reminder = Reminder(
            id = "rem_inexact_fallback",
            kind = ReminderKind.MEDICATION,
            title = "داروی صبح",
            time = "08:00",
            startDate = "2026-01-01",
            repeat = RepeatType.DAILY,
            active = true
        )
        shadowAlarm.scheduledAlarms.clear()
        val scheduleStatus = NotificationService.scheduleNative(
            context = context,
            reminder = reminder,
            enabled = true,
            nowMillis = millisAt(2026, 9, 22, 7, 0)
        )
        assertEquals(ScheduleStatus.SCHEDULED_INEXACT_DOZE_AWARE, scheduleStatus)
        assertEquals(1, shadowAlarm.scheduledAlarms.size)

        // ۲) وقتی تمام دسترسی‌ها و استثنای باتری فعال است -> وضعیت دقیق و بدون هشدار
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowPower.setIgnoringBatteryOptimizations(context.packageName, true)
        shadowApp.grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        val statusGranted = NotificationService.inspectSystemStatus(context, notificationsEnabledInApp = true)
        assertTrue(statusGranted.exactAlarmAllowed)
        assertTrue(statusGranted.batteryOptimizationIgnored)
        assertTrue(statusGranted.notificationsPermissionGranted)
        assertFalse(statusGranted.hasAnyIssue)

        val exactStatus = NotificationService.scheduleNative(
            context = context,
            reminder = reminder,
            enabled = true,
            nowMillis = millisAt(2026, 9, 22, 7, 0)
        )
        assertEquals(ScheduleStatus.SCHEDULED_EXACT, exactStatus)
    }

    @Test
    fun bootReceiverAcceptsTimezoneChangedAndExactAlarmPermissionChangedActions() {
        assertTrue(Intent.ACTION_BOOT_COMPLETED in ReminderBootAndTimeReceiver.SUPPORTED_ACTIONS)
        assertTrue(Intent.ACTION_TIME_CHANGED in ReminderBootAndTimeReceiver.SUPPORTED_ACTIONS)
        assertTrue(Intent.ACTION_TIMEZONE_CHANGED in ReminderBootAndTimeReceiver.SUPPORTED_ACTIONS)
        assertTrue(Intent.ACTION_MY_PACKAGE_REPLACED in ReminderBootAndTimeReceiver.SUPPORTED_ACTIONS)
        assertTrue(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED in ReminderBootAndTimeReceiver.SUPPORTED_ACTIONS)

        val receiver = ReminderBootAndTimeReceiver()
        // نباید روی onReceive هیچ خطایی با goAsync رخ دهد
        receiver.onReceive(context, Intent(Intent.ACTION_TIMEZONE_CHANGED))
        receiver.onReceive(context, Intent(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))
    }

    @Test
    fun evaluateReminderBannersReflectsDeniedNotificationAndExactAlarmStates() {
        val allDenied = com.example.notifications.ReminderSystemStatus(
            notificationsPermissionGranted = false,
            notificationsEnabledInApp = false,
            exactAlarmAllowed = false,
            batteryOptimizationIgnored = false
        )
        val tiramisuBanners = NotificationService.evaluateReminderBanners(
            status = allDenied,
            sdkInt = android.os.Build.VERSION_CODES.TIRAMISU
        )
        assertTrue(tiramisuBanners.showNotificationPermissionBanner)
        assertFalse(tiramisuBanners.showInAppNotificationsDisabledBanner)
        assertTrue(tiramisuBanners.showExactAlarmBanner)
        assertTrue(tiramisuBanners.showBatteryOptimizationBanner)

        val apiSBanners = NotificationService.evaluateReminderBanners(
            status = allDenied.copy(notificationsPermissionGranted = true),
            sdkInt = android.os.Build.VERSION_CODES.S
        )
        assertFalse(apiSBanners.showNotificationPermissionBanner)
        assertTrue(apiSBanners.showInAppNotificationsDisabledBanner)
        assertTrue(apiSBanners.showExactAlarmBanner)

        val allHealthy = com.example.notifications.ReminderSystemStatus(
            notificationsPermissionGranted = true,
            notificationsEnabledInApp = true,
            exactAlarmAllowed = true,
            batteryOptimizationIgnored = true
        )
        val healthyBanners = NotificationService.evaluateReminderBanners(
            status = allHealthy,
            sdkInt = android.os.Build.VERSION_CODES.TIRAMISU
        )
        assertFalse(healthyBanners.showNotificationPermissionBanner)
        assertFalse(healthyBanners.showInAppNotificationsDisabledBanner)
        assertFalse(healthyBanners.showExactAlarmBanner)
        assertFalse(healthyBanners.showBatteryOptimizationBanner)
    }

    @Test
    fun settingsIntentsTargetExactAlarmAndNotificationSystemPages() {
        val exactIntent = NotificationService.createExactAlarmSettingsIntent(context)
        assertEquals(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, exactIntent.action)
        assertEquals("package:${context.packageName}", exactIntent.dataString)

        val notifIntent = NotificationService.createNotificationSettingsIntent(context)
        assertEquals(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS, notifIntent.action)
        assertEquals(context.packageName, notifIntent.getStringExtra(android.provider.Settings.EXTRA_APP_PACKAGE))
    }
}
