import React, { useMemo, useState } from 'react';
import { Bell, BellOff, Crown, Plus, Trash2 } from 'lucide-react';
import {
  ConfirmActionDialog,
  EmptyStateCard,
  SectionHeader,
  TodayOccurrenceRow,
} from '../components/CommonComponents';
import { ReminderKindIcon } from '../components/Icons';
import { JalaliDateField } from '../components/JalaliDateField';
import { useParrot } from '../context/ParrotContext';
import {
  REMINDER_KIND_META,
  REPEAT_TYPE_LABELS,
  Reminder,
  ReminderKind,
  RepeatType,
} from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

export const RemindersScreen: React.FC<{
  onAddReminder: () => void;
  onOpenPremium: () => void;
}> = ({ onAddReminder, onOpenPremium }) => {
  const {
    db,
    limits,
    todayOccurrences,
    markOccurrenceDone,
    snoozeOccurrence,
    toggleReminderActive,
    deleteReminder,
    showToast,
  } = useParrot();

  const [deleteTarget, setDeleteTarget] = useState<Reminder | null>(null);
  const activeCount = useMemo(
    () => db.reminders.filter((r) => r.active).length,
    [db.reminders]
  );
  const canAddMore = activeCount < limits.maxActiveReminders;

  return (
    <div className="space-y-5">
      <div className="flex items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-[var(--text-primary)]">یادآورها و برنامه امروز</h2>
          <p className="text-xs text-[var(--text-secondary)]">
            {PersianDigits.toFaInt(activeCount)} یادآور فعال
          </p>
        </div>
        <button
          type="button"
          onClick={() => (canAddMore ? onAddReminder() : onOpenPremium())}
          className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-2xl bg-[var(--primary)] text-white text-xs font-bold hover:opacity-90 cursor-pointer"
        >
          {canAddMore ? <Plus className="w-4 h-4" /> : <Crown className="w-4 h-4" />}
          <span>{canAddMore ? 'یادآور جدید' : 'نامحدود در ویژه'}</span>
        </button>
      </div>

      {/* Today's Occurrences */}
      <div>
        <SectionHeader title="برنامه امروز" />
        {todayOccurrences.length === 0 ? (
          <EmptyStateCard
            icon={<Bell className="w-6 h-6" />}
            title="موردی برای امروز نیست"
            subtitle="می‌توانید یادآور تغذیه، تعویض آب، نظافت قفس یا نوبت دارو بسازید."
            buttonText="افزودن یادآور"
            onAction={() => (canAddMore ? onAddReminder() : onOpenPremium())}
          />
        ) : (
          <div className="space-y-2.5">
            {todayOccurrences.map((occ) => {
              const bName = occ.birdId
                ? db.birds.find((b) => b.id === occ.birdId)?.name ?? null
                : null;
              return (
                <TodayOccurrenceRow
                  key={occ.id}
                  occurrence={occ}
                  birdName={bName}
                  onToggleDone={() => markOccurrenceDone(occ)}
                  onSnooze={(mins) => snoozeOccurrence(occ, mins)}
                />
              );
            })}
          </div>
        )}
      </div>

      {/* All Reminders */}
      <div>
        <SectionHeader title="همه یادآورهای ثبت‌شده" />
        {db.reminders.length === 0 ? (
          <div className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-4 text-center text-xs text-[var(--text-secondary)]">
            یادآوری وجود ندارد.
          </div>
        ) : (
          <div className="space-y-2.5">
            {db.reminders.map((rem) => {
              const bird = rem.birdId ? db.birds.find((b) => b.id === rem.birdId) : null;
              return (
                <div
                  key={rem.id}
                  className={`rounded-2xl border p-3.5 flex items-center justify-between gap-3 ${
                    rem.active
                      ? 'bg-[var(--surface)] border-[var(--outline)]'
                      : 'bg-[var(--surface-variant)]/40 border-[var(--outline)]/50 opacity-70'
                  }`}
                >
                  <div className="flex items-center gap-3 min-w-0 flex-1">
                    <div className="w-10 h-10 rounded-xl bg-[var(--primary-container)] text-[var(--on-primary-container)] flex items-center justify-center shrink-0">
                      <ReminderKindIcon kind={rem.kind} className="w-5 h-5" />
                    </div>
                    <div className="min-w-0">
                      <div className="text-sm font-bold text-[var(--text-primary)] truncate">
                        {rem.title}
                      </div>
                      <div className="text-xs text-[var(--text-secondary)] mt-0.5">
                        ساعت {PersianDigits.toFa(rem.time)} · {REPEAT_TYPE_LABELS[rem.repeat]}
                        {bird ? ` · ${bird.name}` : ' · همه پرنده‌ها'}
                      </div>
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5 shrink-0">
                    <button
                      type="button"
                      onClick={() => {
                        toggleReminderActive(rem);
                        showToast(rem.active ? 'یادآور غیرفعال شد.' : 'یادآور فعال شد.');
                      }}
                      aria-label={rem.active ? 'غیرفعال کردن' : 'فعال کردن'}
                      className={`p-2 rounded-xl transition cursor-pointer ${
                        rem.active
                          ? 'bg-[var(--primary-container)] text-[var(--on-primary-container)]'
                          : 'bg-[var(--surface-variant)] text-[var(--text-secondary)]'
                      }`}
                    >
                      {rem.active ? (
                        <Bell className="w-4 h-4" />
                      ) : (
                        <BellOff className="w-4 h-4" />
                      )}
                    </button>
                    <button
                      type="button"
                      onClick={() => setDeleteTarget(rem)}
                      aria-label="حذف یادآور"
                      className="p-2 rounded-xl text-[var(--text-secondary)] hover:text-[var(--error)] cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>

      <ConfirmActionDialog
        open={Boolean(deleteTarget)}
        title="حذف یادآور"
        message={`آیا از حذف یادآور «${deleteTarget?.title ?? ''}» مطمئن هستید؟`}
        confirmLabel="حذف"
        destructive
        onConfirm={() => {
          if (deleteTarget) {
            deleteReminder(deleteTarget.id);
            showToast('یادآور حذف شد.');
          }
          setDeleteTarget(null);
        }}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
};

export const AddReminderScreen: React.FC<{
  onSaved: () => void;
  onCancel: () => void;
}> = ({ onSaved, onCancel }) => {
  const { db, selectedBird, saveReminder, showToast } = useParrot();

  const [kind, setKind] = useState<ReminderKind>(ReminderKind.FEED);
  const [title, setTitle] = useState(REMINDER_KIND_META[ReminderKind.FEED].defaultTitle);
  const [birdId, setBirdId] = useState<string>(selectedBird?.id ?? '');
  const [time, setTime] = useState('09:00');
  const [startDate, setStartDate] = useState(JalaliUtils.todayISO());
  const [repeat, setRepeat] = useState<RepeatType>(RepeatType.DAILY);
  const [weekdays, setWeekdays] = useState<number[]>([0]);

  const handleKindChange = (newKind: ReminderKind) => {
    const oldDefault = REMINDER_KIND_META[kind].defaultTitle;
    setKind(newKind);
    if (!title.trim() || title === oldDefault) {
      setTitle(REMINDER_KIND_META[newKind].defaultTitle);
    }
  };

  const toggleWeekday = (idx: number) => {
    setWeekdays((prev) =>
      prev.includes(idx) ? prev.filter((d) => d !== idx) : [...prev, idx].sort()
    );
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanTitle = title.trim() || REMINDER_KIND_META[kind].defaultTitle;
    saveReminder({
      birdId: birdId || null,
      kind,
      title: cleanTitle,
      time,
      startDate,
      repeat,
      weekdays: repeat === RepeatType.WEEKLY ? weekdays : [],
      active: true,
    });
    showToast('یادآور جدید ذخیره شد.');
    onSaved();
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4 space-y-4">
        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-2">
            نوع یادآور
          </label>
          <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
            {Object.values(ReminderKind).map((k) => {
              const selected = kind === k;
              return (
                <button
                  key={k}
                  type="button"
                  onClick={() => handleKindChange(k)}
                  className={`py-2.5 px-3 rounded-2xl border text-xs font-bold flex items-center gap-2 transition cursor-pointer ${
                    selected
                      ? 'bg-[var(--primary-container)] border-[var(--primary)] text-[var(--on-primary-container)]'
                      : 'bg-[var(--bg)] border-[var(--outline)] text-[var(--text-primary)]'
                  }`}
                >
                  <ReminderKindIcon kind={k} className="w-4 h-4 shrink-0" />
                  <span className="truncate">{REMINDER_KIND_META[k].labelFa}</span>
                </button>
              );
            })}
          </div>
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            عنوان یادآور
          </label>
          <input
            type="text"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)]"
          />
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
            مربوط به کدام پرنده؟
          </label>
          <select
            value={birdId}
            onChange={(e) => setBirdId(e.target.value)}
            className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)]"
          >
            <option value="">همه پرنده‌ها</option>
            {db.birds.map((b) => (
              <option key={b.id} value={b.id}>
                {b.name}
              </option>
            ))}
          </select>
        </div>

        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
              ساعت
            </label>
            <input
              type="time"
              value={time}
              onChange={(e) => setTime(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-2xl bg-[var(--bg)] border border-[var(--outline)] text-sm text-[var(--text-primary)]"
            />
          </div>
          <div>
            <JalaliDateField
              label="تاریخ شروع"
              valueISO={startDate}
              onChangeISO={setStartDate}
            />
          </div>
        </div>

        <div>
          <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-2">
            تکرار
          </label>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
            {Object.values(RepeatType).map((r) => (
              <button
                key={r}
                type="button"
                onClick={() => setRepeat(r)}
                className={`py-2 rounded-xl border text-xs font-bold transition cursor-pointer ${
                  repeat === r
                    ? 'bg-[var(--primary-container)] border-[var(--primary)] text-[var(--on-primary-container)]'
                    : 'bg-[var(--bg)] border-[var(--outline)] text-[var(--text-secondary)]'
                }`}
              >
                {REPEAT_TYPE_LABELS[r]}
              </button>
            ))}
          </div>
        </div>

        {repeat === RepeatType.WEEKLY && (
          <div>
            <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-2">
              روزهای هفته
            </label>
            <div className="grid grid-cols-7 gap-1.5">
              {JalaliUtils.WEEKDAYS_SHORT_FA.map((wd, idx) => {
                const selected = weekdays.includes(idx);
                return (
                  <button
                    key={wd}
                    type="button"
                    onClick={() => toggleWeekday(idx)}
                    className={`py-2 rounded-xl border text-xs font-bold cursor-pointer ${
                      selected
                        ? 'bg-[var(--primary)] text-white border-[var(--primary)]'
                        : 'bg-[var(--bg)] border-[var(--outline)] text-[var(--text-secondary)]'
                    }`}
                  >
                    {wd}
                  </button>
                );
              })}
            </div>
          </div>
        )}
      </div>

      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={onCancel}
          className="px-5 py-3 rounded-2xl bg-[var(--surface-variant)] text-sm font-semibold cursor-pointer"
        >
          انصراف
        </button>
        <button
          type="submit"
          className="flex-1 py-3 rounded-2xl bg-[var(--primary)] text-white text-sm font-bold cursor-pointer"
        >
          ذخیره یادآور
        </button>
      </div>
    </form>
  );
};
