package com.example.domain.usecase

import android.content.Context
import com.example.data.db.ParrotRepository
import com.example.data.model.*
import com.example.domain.service.OccurrenceState
import com.example.domain.service.TodayOccurrence
import com.example.notifications.NotificationService
import com.example.notifications.ReminderSystemStatus
import java.util.UUID

// عملیات زمان‌بندی، انجام، تعویق و وضعیت سیستمی یادآورها
class RemindersUseCase(
    private val appContext: Context,
    private val repository: ParrotRepository,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val scheduleAlarmFn: (Context, Reminder, Boolean) -> Unit = { ctx, rem, en ->
        NotificationService.scheduleNative(ctx, rem, en)
    },
    private val cancelAlarmFn: (Context, String) -> Unit = { ctx, id ->
        NotificationService.cancelReminder(ctx, id)
    },
    private val scheduleSnoozeFn: (Context, String, String, String, String, Int) -> Unit = { ctx, id, date, t, b, m ->
        NotificationService.scheduleSnooze(ctx, id, date, t, b, m)
    }
) {
    suspend fun saveReminder(reminder: Reminder, notificationsEnabled: Boolean): Reminder {
        val finalReminder = if (reminder.id.isBlank()) {
            reminder.copy(id = UUID.randomUUID().toString())
        } else {
            reminder
        }
        repository.upsertReminder(finalReminder)
        scheduleAlarmFn(appContext, finalReminder, notificationsEnabled)
        return finalReminder
    }

    suspend fun toggleReminderActive(reminder: Reminder, notificationsEnabled: Boolean): Reminder {
        val updated = reminder.copy(active = !reminder.active)
        repository.upsertReminder(updated)
        scheduleAlarmFn(appContext, updated, notificationsEnabled)
        return updated
    }

    suspend fun deleteReminder(id: String) {
        cancelAlarmFn(appContext, id)
        repository.deleteReminder(id)
    }

    suspend fun markOccurrenceDone(occ: TodayOccurrence, birds: List<Bird>): Boolean {
        if (occ.state == OccurrenceState.DONE) {
            repository.deleteCompletionForOccurrence(occ.reminderId, occ.occurrenceDate)
            return false
        }
        val completion = ReminderCompletion(
            id = "${occ.reminderId}_${occ.occurrenceDate}",
            reminderId = occ.reminderId,
            occurrenceDate = occ.occurrenceDate,
            status = CompletionStatus.DONE
        )
        val linkedCare = occ.kind.linkedCareType
        val careLogs = if (linkedCare != null) {
            val targetBirdIds = if (occ.birdId != null) {
                listOf(occ.birdId)
            } else {
                birds.map { it.id }
            }
            targetBirdIds.mapNotNull { bId ->
                val alreadyLogged = repository.findCareLog(bId, occ.occurrenceDate, linkedCare) != null
                if (alreadyLogged) null
                else CareLog(
                    id = UUID.randomUUID().toString(),
                    birdId = bId,
                    date = occ.occurrenceDate,
                    type = linkedCare,
                    note = "ثبت خودکار از یادآور: ${occ.title}"
                )
            }
        } else {
            emptyList()
        }
        repository.markOccurrenceDoneWithCareLogs(completion, careLogs)
        return true
    }

    suspend fun snoozeOccurrence(
        occ: TodayOccurrence,
        minutes: Int,
        notificationsEnabled: Boolean
    ) {
        val until = nowMs() + minutes * 60_000L
        repository.upsertCompletion(
            ReminderCompletion(
                id = "${occ.reminderId}_${occ.occurrenceDate}",
                reminderId = occ.reminderId,
                occurrenceDate = occ.occurrenceDate,
                status = CompletionStatus.SNOOZED,
                snoozeUntil = until
            )
        )
        if (notificationsEnabled) {
            scheduleSnoozeFn(
                appContext,
                occ.reminderId,
                occ.occurrenceDate,
                occ.title,
                "یادآور ${occ.kind.labelFa} در طوطی‌یار",
                minutes
            )
        }
    }

    fun inspectSystemStatus(notificationsEnabled: Boolean): ReminderSystemStatus {
        return NotificationService.inspectSystemStatus(appContext, notificationsEnabled)
    }
}
