package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.db.ParrotDatabase
import com.example.data.db.ParrotRepository
import com.example.data.db.SettingsDataStore
import com.example.data.model.CareLog
import com.example.data.model.CompletionStatus
import com.example.data.model.ReminderCompletion
import com.example.util.JalaliUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

// گیرنده برودکست برای نمایش اعلان، ثبت مستقیم «انجام شد»، تعویق ۱۰ دقیقه‌ای و زمان‌بندی نوبت بعدی
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handleIntent(appContext, intent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    internal suspend fun handleIntent(appContext: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(NotificationService.EXTRA_REMINDER_ID)
        val occurrenceDate = intent.getStringExtra(NotificationService.EXTRA_OCCURRENCE_DATE)
            ?.takeIf { it.isNotBlank() } ?: JalaliUtils.todayISO()
        val title = intent.getStringExtra(NotificationService.EXTRA_TITLE) ?: "یادآور طوطی‌یار"
        val body = intent.getStringExtra(NotificationService.EXTRA_BODY) ?: "زمان رسیدگی به طوطی شماست."
        val notifId = intent.getIntExtra(
            NotificationService.EXTRA_NOTIF_ID,
            reminderId?.let { NotificationService.notificationIdFor(it) } ?: NotificationService.notificationIdFor(title)
        )

        val repo = ParrotRepository(ParrotDatabase.getInstance(appContext).parrotDao())

        when (intent.action) {
            NotificationService.ACTION_MARK_DONE -> {
                runCatching { NotificationManagerCompat.from(appContext).cancel(notifId) }
                if (!reminderId.isNullOrBlank()) {
                    repo.upsertCompletion(
                        ReminderCompletion(
                            id = "${reminderId}_$occurrenceDate",
                            reminderId = reminderId,
                            occurrenceDate = occurrenceDate,
                            status = CompletionStatus.DONE
                        )
                    )
                    val reminder = repo.getAllRemindersOnce().firstOrNull { it.id == reminderId }
                    val linkedCare = reminder?.kind?.linkedCareType
                    if (linkedCare != null) {
                        val existingLogs = repo.getAllCareLogsOnce()
                        val targetBirdIds = if (reminder.birdId != null) {
                            listOf(reminder.birdId)
                        } else {
                            repo.getAllBirdsOnce().map { it.id }
                        }
                        targetBirdIds.forEach { bId ->
                            val already = existingLogs.any {
                                it.birdId == bId && it.date == occurrenceDate && it.type == linkedCare
                            }
                            if (!already) {
                                repo.upsertCareLog(
                                    CareLog(
                                        id = UUID.randomUUID().toString(),
                                        birdId = bId,
                                        date = occurrenceDate,
                                        type = linkedCare,
                                        note = "ثبت خودکار از اعلان یادآور: ${reminder.title}"
                                    )
                                )
                            }
                        }
                    }
                }
            }

            NotificationService.ACTION_SNOOZE_10 -> {
                runCatching { NotificationManagerCompat.from(appContext).cancel(notifId) }
                if (!reminderId.isNullOrBlank()) {
                    val until = System.currentTimeMillis() + 10 * 60_000L
                    repo.upsertCompletion(
                        ReminderCompletion(
                            id = "${reminderId}_$occurrenceDate",
                            reminderId = reminderId,
                            occurrenceDate = occurrenceDate,
                            status = CompletionStatus.SNOOZED,
                            snoozeUntil = until
                        )
                    )
                    NotificationService.scheduleSnooze(
                        context = appContext,
                        reminderId = reminderId,
                        occurrenceDate = occurrenceDate,
                        title = title,
                        body = body,
                        minutes = 10
                    )
                }
            }

            else -> {
                val isSnooze = intent.getBooleanExtra(NotificationService.EXTRA_IS_SNOOZE, false)
                val settings = runCatching {
                    SettingsDataStore(appContext).settingsFlow.first()
                }.getOrNull()
                val notificationsEnabled = settings?.notificationsEnabled ?: true

                if (notificationsEnabled) {
                    val alreadyDone = if (!isSnooze && !reminderId.isNullOrBlank()) {
                        repo.getAllCompletionsOnce().any {
                            it.reminderId == reminderId &&
                                it.occurrenceDate == occurrenceDate &&
                                it.status == CompletionStatus.DONE
                        }
                    } else false

                    if (!alreadyDone) {
                        NotificationService.showNotification(
                            context = appContext,
                            id = notifId,
                            reminderId = reminderId,
                            occurrenceDate = occurrenceDate,
                            title = title,
                            body = body
                        )
                    }
                }

                // زمان‌بندی خودکار رخداد بعدی پس از اجرا برای الگوی روزانه، هفتگی و ماهانه
                if (!isSnooze && !reminderId.isNullOrBlank()) {
                    val reminder = repo.getAllRemindersOnce().firstOrNull { it.id == reminderId }
                    if (reminder != null && reminder.active && notificationsEnabled) {
                        NotificationService.scheduleNative(
                            context = appContext,
                            reminder = reminder,
                            enabled = true,
                            nowMillis = System.currentTimeMillis() + 1_000L
                        )
                    }
                }
            }
        }
    }
}
