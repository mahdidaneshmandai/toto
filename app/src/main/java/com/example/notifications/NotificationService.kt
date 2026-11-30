package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.example.MainActivity
import com.example.R
import com.example.data.model.Reminder
import com.example.data.model.RepeatType
import com.example.util.JalaliUtils
import com.example.util.PersianDigits
import java.util.Calendar
import java.util.Locale

enum class ScheduleStatus {
    SCHEDULED_EXACT,
    SCHEDULED_INEXACT_DOZE_AWARE,
    SKIPPED_DISABLED,
    SKIPPED_INVALID
}

data class ReminderSystemStatus(
    val notificationsPermissionGranted: Boolean,
    val notificationsEnabledInApp: Boolean,
    val exactAlarmAllowed: Boolean,
    val batteryOptimizationIgnored: Boolean
) {
    val hasExactAlarmIssue: Boolean get() = !exactAlarmAllowed
    val hasDozeIssue: Boolean get() = !batteryOptimizationIgnored
    val hasAnyIssue: Boolean
        get() = !notificationsPermissionGranted ||
            !notificationsEnabledInApp ||
            !exactAlarmAllowed ||
            !batteryOptimizationIgnored
}

data class ReminderBannerUiState(
    val showNotificationPermissionBanner: Boolean,
    val showInAppNotificationsDisabledBanner: Boolean,
    val showExactAlarmBanner: Boolean,
    val showBatteryOptimizationBanner: Boolean
)

// سرویس اعلان‌های محلی آفلاین با زمان‌بندی دقیق تک‌نوبته، دکمه‌های اقدام و پشتیبانی از تکرار روزانه/هفتگی/ماهانه
object NotificationService {
    private const val TAG = "NotificationService"
    const val CHANNEL_ID = "parrotyar_reminders"

    const val ACTION_FIRE_REMINDER = "com.example.action.FIRE_REMINDER"
    const val ACTION_MARK_DONE = "com.example.action.MARK_DONE"
    const val ACTION_SNOOZE_10 = "com.example.action.SNOOZE_10"

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_OCCURRENCE_DATE = "extra_occurrence_date"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIF_ID = "extra_notif_id"
    const val EXTRA_IS_SNOOZE = "extra_is_snooze"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "یادآورهای مراقبت از طوطی",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "اعلان تغذیه، آب، نظافت قفس و داروی طوطی"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else true
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun inspectSystemStatus(
        context: Context,
        notificationsEnabledInApp: Boolean
    ): ReminderSystemStatus {
        return ReminderSystemStatus(
            notificationsPermissionGranted = hasNotificationPermission(context),
            notificationsEnabledInApp = notificationsEnabledInApp,
            exactAlarmAllowed = canScheduleExactAlarms(context),
            batteryOptimizationIgnored = isIgnoringBatteryOptimizations(context)
        )
    }

    fun evaluateReminderBanners(
        status: ReminderSystemStatus,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): ReminderBannerUiState {
        val missingNotifPerm = sdkInt >= Build.VERSION_CODES.TIRAMISU && !status.notificationsPermissionGranted
        return ReminderBannerUiState(
            showNotificationPermissionBanner = missingNotifPerm,
            showInAppNotificationsDisabledBanner = !missingNotifPerm && !status.notificationsEnabledInApp,
            showExactAlarmBanner = sdkInt >= Build.VERSION_CODES.S && !status.exactAlarmAllowed,
            showBatteryOptimizationBanner = !status.batteryOptimizationIgnored
        )
    }

    fun createExactAlarmSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = "package:${context.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            createAppDetailsSettingsIntent(context)
        }
    }

    fun createNotificationSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            createAppDetailsSettingsIntent(context)
        }
    }

    fun createAppDetailsSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openSettingsSafely(context: Context, intent: Intent) {
        if (runCatching { context.startActivity(intent) }.isFailure) {
            runCatching { context.startActivity(createAppDetailsSettingsIntent(context)) }
        }
    }

    // تولید شناسه مثبت و پایدار برای اعلان و PendingIntent
    fun notificationIdFor(reminderId: String): Int {
        return (reminderId.hashCode() and 0x1FFFFFFF) + 1000
    }

    fun actionRequestCode(reminderId: String, salt: Int): Int {
        return ((reminderId.hashCode() * 31 + salt) and 0x1FFFFFFF) + 100_000
    }

    // محاسبه زمان دقیق بعدی بر اساس الگوی تکرار (بدون تکرار، روزانه، هفتگی با شنبه=۰، ماهانه شمسی)
    fun computeNextTriggerMillis(
        reminder: Reminder,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (!reminder.active) return null

        val parts = PersianDigits.toEn(reminder.time).split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
        val minute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0

        val nowIso = isoDateForMillis(nowMillis)
        val startIso = if (JalaliUtils.parseISO(reminder.startDate) != null) reminder.startDate else nowIso
        val searchStartIso = if (startIso > nowIso) startIso else nowIso

        return when (reminder.repeat) {
            RepeatType.NONE -> {
                val ms = millisForIsoAndTime(startIso, hour, minute) ?: return null
                if (ms > nowMillis) ms else null
            }

            RepeatType.DAILY -> {
                val todayCandidate = millisForIsoAndTime(searchStartIso, hour, minute) ?: return null
                if (todayCandidate > nowMillis) {
                    todayCandidate
                } else {
                    val tomorrowIso = JalaliUtils.addDaysISO(searchStartIso, 1)
                    millisForIsoAndTime(tomorrowIso, hour, minute)
                }
            }

            RepeatType.WEEKLY -> {
                val targetWeekdays = reminder.weekdays
                    .filter { it in 0..6 }
                    .toSet()
                    .ifEmpty { setOf(JalaliUtils.persianWeekdayIndex(startIso)) }

                for (offset in 0..14) {
                    val candidateIso = JalaliUtils.addDaysISO(searchStartIso, offset)
                    val weekday = JalaliUtils.persianWeekdayIndex(candidateIso)
                    if (weekday in targetWeekdays) {
                        val ms = millisForIsoAndTime(candidateIso, hour, minute)
                        if (ms != null && ms > nowMillis) return ms
                    }
                }
                null
            }

            RepeatType.MONTHLY -> {
                val startJalali = JalaliUtils.toJalali(startIso)
                val baseJalali = JalaliUtils.toJalali(searchStartIso)
                var jy = baseJalali.year
                var jm = baseJalali.month

                repeat(24) {
                    val maxDay = JalaliUtils.jalaliMonthLength(jy, jm)
                    val targetDay = startJalali.day.coerceAtMost(maxDay)
                    val candidateIso = JalaliUtils.jalaliToISO(jy, jm, targetDay)
                    if (candidateIso >= startIso) {
                        val ms = millisForIsoAndTime(candidateIso, hour, minute)
                        if (ms != null && ms > nowMillis) return ms
                    }
                    jm += 1
                    if (jm > 12) {
                        jm = 1
                        jy += 1
                    }
                }
                null
            }
        }
    }

    fun isoDateForMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun millisForIsoAndTime(iso: String, hour: Int, minute: Int): Long? {
        val (y, m, d) = JalaliUtils.parseISO(iso) ?: return null
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, m - 1)
            set(Calendar.DAY_OF_MONTH, d)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    // زمان‌بندی آلارم تک‌نوبته با انتخاب خودکار روش سازگار با سطح دسترسی سیستم
    fun scheduleNative(
        context: Context,
        reminder: Reminder,
        enabled: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): ScheduleStatus {
        cancelReminder(context, reminder.id)
        if (!enabled || !reminder.active) return ScheduleStatus.SKIPPED_DISABLED

        val triggerMillis = computeNextTriggerMillis(reminder, nowMillis) ?: return ScheduleStatus.SKIPPED_INVALID
        val occurrenceDate = isoDateForMillis(triggerMillis)
        val notifId = notificationIdFor(reminder.id)

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminder.id)
            putExtra(EXTRA_OCCURRENCE_DATE, occurrenceDate)
            putExtra(EXTRA_TITLE, reminder.title)
            putExtra(EXTRA_BODY, "یادآور ${reminder.kind.labelFa} در طوطی‌یار")
            putExtra(EXTRA_NOTIF_ID, notifId)
            putExtra(EXTRA_IS_SNOOZE, false)
        }

        val pending = PendingIntent.getBroadcast(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return ScheduleStatus.SKIPPED_DISABLED
        return scheduleAlarmCompat(alarmManager, triggerMillis, pending)
    }

    // زمان‌بندی یادآوری مجدد (تعویق ۱۰ دقیقه‌ای یا ساعتی)
    fun scheduleSnooze(
        context: Context,
        reminderId: String,
        occurrenceDate: String,
        title: String,
        body: String,
        minutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): ScheduleStatus {
        val triggerMillis = nowMillis + minutes.coerceAtLeast(1) * 60_000L
        val notifId = notificationIdFor(reminderId)
        val snoozeReqCode = actionRequestCode(reminderId, 1)

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_FIRE_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_OCCURRENCE_DATE, occurrenceDate)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIF_ID, notifId)
            putExtra(EXTRA_IS_SNOOZE, true)
        }

        val pending = PendingIntent.getBroadcast(
            context,
            snoozeReqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return ScheduleStatus.SKIPPED_DISABLED
        return scheduleAlarmCompat(alarmManager, triggerMillis, pending)
    }

    fun rescheduleAll(
        context: Context,
        reminders: List<Reminder>,
        enabled: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ScheduleStatus> {
        return reminders.map { scheduleNative(context, it, enabled, nowMillis) }
    }

    private fun scheduleAlarmCompat(
        alarmManager: AlarmManager,
        triggerMillis: Long,
        pending: PendingIntent
    ): ScheduleStatus {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
                    ScheduleStatus.SCHEDULED_EXACT
                } catch (e: SecurityException) {
                    Log.w(TAG, "Exact alarm SecurityException; falling back to Doze-aware inexact alarm", e)
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
                    ScheduleStatus.SCHEDULED_INEXACT_DOZE_AWARE
                }
            } else {
                Log.w(TAG, "Exact alarm permission denied on Android 12+; scheduling Doze-aware inexact alarm")
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
                ScheduleStatus.SCHEDULED_INEXACT_DOZE_AWARE
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
            ScheduleStatus.SCHEDULED_EXACT
        }
    }

    fun cancelReminder(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val notifId = notificationIdFor(reminderId)

        val mainIntent = Intent(context, ReminderReceiver::class.java).apply { action = ACTION_FIRE_REMINDER }
        PendingIntent.getBroadcast(
            context,
            notifId,
            mainIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let { pending ->
            alarmManager?.cancel(pending)
            pending.cancel()
        }

        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply { action = ACTION_FIRE_REMINDER }
        PendingIntent.getBroadcast(
            context,
            actionRequestCode(reminderId, 1),
            snoozeIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let { pending ->
            alarmManager?.cancel(pending)
            pending.cancel()
        }

        try {
            NotificationManagerCompat.from(context).cancel(notifId)
        } catch (e: SecurityException) {
            Log.w(TAG, "Failed to cancel notification $notifId", e)
        }
    }

    fun showNotification(
        context: Context,
        id: Int,
        reminderId: String?,
        occurrenceDate: String?,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        createChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_parrot_fg)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPending)

        if (!reminderId.isNullOrBlank()) {
            val occDate = occurrenceDate?.takeIf { it.isNotBlank() } ?: JalaliUtils.todayISO()

            val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_MARK_DONE
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_OCCURRENCE_DATE, occDate)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_NOTIF_ID, id)
            }
            val donePending = PendingIntent.getBroadcast(
                context,
                actionRequestCode(reminderId, 2),
                doneIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "انجام شد", donePending)

            val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
                action = ACTION_SNOOZE_10
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_OCCURRENCE_DATE, occDate)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_NOTIF_ID, id)
            }
            val snoozePending = PendingIntent.getBroadcast(
                context,
                actionRequestCode(reminderId, 3),
                snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "۱۰ دقیقه بعد", snoozePending)
        }

        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (e: SecurityException) {
            Log.e(TAG, "Failed to post notification $id due to missing permission", e)
        }
    }
}
