package com.example.domain.service

import com.example.data.model.*
import com.example.util.JalaliUtils

// وضعیت یک رخداد یادآور در لیست «امروز»
enum class OccurrenceState(val labelFa: String) {
    DUE("در انتظار"),
    OVERDUE("گذشته از زمان"),
    SNOOZED("به تعویق افتاده"),
    DONE("انجام شده")
}

// مدل نمایشی هر رخداد یادآور یا دارو در تاریخ مشخص
data class TodayOccurrence(
    val id: String,               // کلید یکتای نمایش
    val reminderId: String,
    val birdId: String?,
    val kind: ReminderKind,
    val title: String,
    val subtitle: String?,
    val time: String,             // HH:mm
    val occurrenceDate: String,   // ISO
    val state: OccurrenceState,
    val isMedication: Boolean = false
)

// سرویس موتور زمان‌بندی یادآورها و ادغام نوبت‌های دارویی در لیست امروز
object ReminderService {

    // بررسی اینکه آیا یک یادآور در تاریخ targetISO رخ می‌دهد یا خیر
    fun occursOnDate(reminder: Reminder, targetISO: String): Boolean {
        if (!reminder.active) return false
        if (targetISO < reminder.startDate) return false
        return when (reminder.repeat) {
            RepeatType.NONE -> reminder.startDate == targetISO
            RepeatType.DAILY -> true
            RepeatType.WEEKLY -> {
                val weekday = JalaliUtils.persianWeekdayIndex(targetISO)
                if (reminder.weekdays.isEmpty()) {
                    JalaliUtils.persianWeekdayIndex(reminder.startDate) == weekday
                } else {
                    weekday in reminder.weekdays
                }
            }
            RepeatType.MONTHLY -> {
                val startJ = JalaliUtils.toJalali(reminder.startDate)
                val targetJ = JalaliUtils.toJalali(targetISO)
                val maxDayInMonth = JalaliUtils.jalaliMonthLength(targetJ.year, targetJ.month)
                val expectedDay = startJ.day.coerceAtMost(maxDayInMonth)
                targetJ.day == expectedDay
            }
        }
    }

    // استخراج تمام رخدادهای یادآورها و داروهای فعال برای یک تاریخ مشخص، مرتب‌شده بر اساس ساعت
    fun getOccurrencesForDate(
        targetISO: String,
        reminders: List<Reminder>,
        completions: List<ReminderCompletion>,
        medications: List<Medication>,
        nowTimeHHmm: String = JalaliUtils.currentTimeHHmm(),
        nowEpochMs: Long = System.currentTimeMillis(),
        todayISO: String = JalaliUtils.todayISO()
    ): List<TodayOccurrence> {
        val completionMap = completions
            .filter { it.occurrenceDate == targetISO }
            .associateBy { it.reminderId }

        val reminderItems = reminders
            .filter { occursOnDate(it, targetISO) }
            .map { r ->
                val comp = completionMap[r.id]
                val state = resolveState(r.time, targetISO, todayISO, nowTimeHHmm, nowEpochMs, comp)
                TodayOccurrence(
                    id = "rem_${r.id}_$targetISO",
                    reminderId = r.id,
                    birdId = r.birdId,
                    kind = r.kind,
                    title = r.title,
                    subtitle = r.kind.labelFa,
                    time = r.time,
                    occurrenceDate = targetISO,
                    state = state,
                    isMedication = false
                )
            }

        // ادغام داروهای فعال پرنده‌ها در لیست امروز
        val medItems = medications
            .filter { med ->
                targetISO >= med.startDate && (med.endDate.isNullOrBlank() || targetISO <= med.endDate)
            }
            .flatMap { med ->
                val slots = if (med.times.isEmpty()) listOf(MedTimeSlot.MORNING) else med.times
                slots.map { slot ->
                    val virtualReminderId = "med_${med.id}_${slot.name}"
                    val comp = completionMap[virtualReminderId]
                    val state = resolveState(slot.defaultTime, targetISO, todayISO, nowTimeHHmm, nowEpochMs, comp)
                    val doseText = if (!med.dose.isNullOrBlank()) " (${med.dose})" else ""
                    TodayOccurrence(
                        id = "${virtualReminderId}_$targetISO",
                        reminderId = virtualReminderId,
                        birdId = med.birdId,
                        kind = ReminderKind.MEDICATION,
                        title = "دارو: ${med.name}$doseText",
                        subtitle = "نوبت ${slot.labelFa}",
                        time = slot.defaultTime,
                        occurrenceDate = targetISO,
                        state = state,
                        isMedication = true
                    )
                }
            }

        return (reminderItems + medItems).sortedWith(
            compareBy<TodayOccurrence> { it.state == OccurrenceState.DONE }
                .thenBy { it.time }
        )
    }

    private fun resolveState(
        timeHHmm: String,
        targetISO: String,
        todayISO: String,
        nowTimeHHmm: String,
        nowEpochMs: Long,
        comp: ReminderCompletion?
    ): OccurrenceState {
        if (comp != null) {
            if (comp.status == CompletionStatus.DONE) return OccurrenceState.DONE
            if (comp.status == CompletionStatus.SNOOZED) {
                val snoozeUntil = comp.snoozeUntil ?: 0L
                if (nowEpochMs < snoozeUntil) return OccurrenceState.SNOOZED
            }
        }
        return when {
            targetISO < todayISO -> OccurrenceState.OVERDUE
            targetISO == todayISO && timeHHmm < nowTimeHHmm -> OccurrenceState.OVERDUE
            else -> OccurrenceState.DUE
        }
    }
}
