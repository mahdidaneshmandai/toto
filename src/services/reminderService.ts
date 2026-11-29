import {
  CompletionStatus,
  MED_TIME_SLOT_META,
  MedTimeSlot,
  Medication,
  OccurrenceState,
  REMINDER_KIND_META,
  Reminder,
  ReminderCompletion,
  ReminderKind,
  RepeatType,
  TodayOccurrence,
} from '../types/models';
import { JalaliUtils } from '../utils/jalali';

function resolveState(
  timeHHmm: string,
  targetISO: string,
  todayISO: string,
  nowTimeHHmm: string,
  nowEpochMs: number,
  comp: ReminderCompletion | undefined
): OccurrenceState {
  if (comp) {
    if (comp.status === CompletionStatus.DONE) return OccurrenceState.DONE;
    if (comp.status === CompletionStatus.SNOOZED) {
      const snoozeUntil = comp.snoozeUntil ?? 0;
      if (nowEpochMs < snoozeUntil) return OccurrenceState.SNOOZED;
    }
  }
  if (targetISO < todayISO) return OccurrenceState.OVERDUE;
  if (targetISO === todayISO && timeHHmm < nowTimeHHmm) return OccurrenceState.OVERDUE;
  return OccurrenceState.DUE;
}

export const ReminderService = {
  occursOnDate(reminder: Reminder, targetISO: string): boolean {
    if (!reminder.active) return false;
    if (targetISO < reminder.startDate) return false;

    switch (reminder.repeat) {
      case RepeatType.NONE:
        return reminder.startDate === targetISO;
      case RepeatType.DAILY:
        return true;
      case RepeatType.WEEKLY: {
        const weekday = JalaliUtils.persianWeekdayIndex(targetISO);
        if (!reminder.weekdays || reminder.weekdays.length === 0) {
          return JalaliUtils.persianWeekdayIndex(reminder.startDate) === weekday;
        }
        return reminder.weekdays.includes(weekday);
      }
      case RepeatType.MONTHLY: {
        const startJ = JalaliUtils.toJalali(reminder.startDate);
        const targetJ = JalaliUtils.toJalali(targetISO);
        const maxDayInMonth = JalaliUtils.jalaliMonthLength(targetJ.year, targetJ.month);
        const expectedDay = Math.min(startJ.day, maxDayInMonth);
        return targetJ.day === expectedDay;
      }
      default:
        return false;
    }
  },

  getOccurrencesForDate(
    targetISO: string,
    reminders: Reminder[],
    completions: ReminderCompletion[],
    medications: Medication[],
    nowTimeHHmm: string = JalaliUtils.currentTimeHHmm(),
    nowEpochMs: number = Date.now(),
    todayISO: string = JalaliUtils.todayISO()
  ): TodayOccurrence[] {
    const completionMap = new Map<string, ReminderCompletion>();
    for (const c of completions) {
      if (c.occurrenceDate === targetISO) {
        completionMap.set(c.reminderId, c);
      }
    }

    const reminderItems: TodayOccurrence[] = reminders
      .filter((r) => ReminderService.occursOnDate(r, targetISO))
      .map((r) => {
        const comp = completionMap.get(r.id);
        const state = resolveState(r.time, targetISO, todayISO, nowTimeHHmm, nowEpochMs, comp);
        return {
          id: `rem_${r.id}_${targetISO}`,
          reminderId: r.id,
          birdId: r.birdId ?? null,
          kind: r.kind,
          title: r.title,
          subtitle: REMINDER_KIND_META[r.kind].labelFa,
          time: r.time,
          occurrenceDate: targetISO,
          state,
          isMedication: false,
        };
      });

    const medItems: TodayOccurrence[] = [];
    for (const med of medications) {
      const inRange =
        targetISO >= med.startDate && (!med.endDate || !med.endDate.trim() || targetISO <= med.endDate);
      if (!inRange) continue;
      const slots = med.times.length > 0 ? med.times : [MedTimeSlot.MORNING];
      for (const slot of slots) {
        const meta = MED_TIME_SLOT_META[slot];
        const virtualReminderId = `med_${med.id}_${slot}`;
        const comp = completionMap.get(virtualReminderId);
        const state = resolveState(meta.defaultTime, targetISO, todayISO, nowTimeHHmm, nowEpochMs, comp);
        const doseText = med.dose && med.dose.trim() ? ` (${med.dose})` : '';
        medItems.push({
          id: `${virtualReminderId}_${targetISO}`,
          reminderId: virtualReminderId,
          birdId: med.birdId,
          kind: ReminderKind.MEDICATION,
          title: `دارو: ${med.name}${doseText}`,
          subtitle: `نوبت ${meta.labelFa}`,
          time: meta.defaultTime,
          occurrenceDate: targetISO,
          state,
          isMedication: true,
        });
      }
    }

    return [...reminderItems, ...medItems].sort((a, b) => {
      const aDone = a.state === OccurrenceState.DONE ? 1 : 0;
      const bDone = b.state === OccurrenceState.DONE ? 1 : 0;
      if (aDone !== bDone) return aDone - bDone;
      return a.time.localeCompare(b.time);
    });
  },
};
