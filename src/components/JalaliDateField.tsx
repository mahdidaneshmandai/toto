import React, { useState } from 'react';
import { Calendar, ChevronLeft, ChevronRight, X } from 'lucide-react';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

interface JalaliDateFieldProps {
  label: string;
  valueISO: string | null | undefined;
  onChangeISO: (iso: string) => void;
  onClear?: () => void;
  placeholder?: string;
}

export const JalaliDateField: React.FC<JalaliDateFieldProps> = ({
  label,
  valueISO,
  onChangeISO,
  onClear,
  placeholder = 'انتخاب تاریخ',
}) => {
  const [open, setOpen] = useState(false);

  const initialJalali = JalaliUtils.toJalali(
    valueISO && valueISO.trim() ? valueISO : JalaliUtils.todayISO()
  );
  const [viewYear, setViewYear] = useState(initialJalali.year);
  const [viewMonth, setViewMonth] = useState(initialJalali.month);

  const openPicker = () => {
    const j = JalaliUtils.toJalali(
      valueISO && valueISO.trim() ? valueISO : JalaliUtils.todayISO()
    );
    setViewYear(j.year);
    setViewMonth(j.month);
    setOpen(true);
  };

  const prevMonth = () => {
    if (viewMonth === 1) {
      setViewYear((y) => y - 1);
      setViewMonth(12);
    } else {
      setViewMonth((m) => m - 1);
    }
  };

  const nextMonth = () => {
    if (viewMonth === 12) {
      setViewYear((y) => y + 1);
      setViewMonth(1);
    } else {
      setViewMonth((m) => m + 1);
    }
  };

  const monthLen = JalaliUtils.jalaliMonthLength(viewYear, viewMonth);
  const firstWeekday = JalaliUtils.weekdayOfJalali(viewYear, viewMonth, 1);
  const todayJalali = JalaliUtils.toJalali(JalaliUtils.todayISO());
  const selectedJalali = valueISO && valueISO.trim() ? JalaliUtils.toJalali(valueISO) : null;

  const cells: (number | null)[] = [];
  for (let i = 0; i < firstWeekday; i++) cells.push(null);
  for (let d = 1; d <= monthLen; d++) cells.push(d);

  return (
    <div>
      <label className="block text-xs font-semibold text-[var(--text-secondary)] mb-1">
        {label}
      </label>
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={openPicker}
          className="flex-1 flex items-center justify-between gap-2 px-3.5 py-2.5 rounded-2xl bg-[var(--surface)] border border-[var(--outline)] text-sm text-right hover:border-[var(--primary)] transition cursor-pointer"
        >
          <span
            className={
              valueISO && valueISO.trim()
                ? 'text-[var(--text-primary)] font-medium'
                : 'text-[var(--text-secondary)]'
            }
          >
            {valueISO && valueISO.trim() ? JalaliUtils.formatJalali(valueISO, 'long') : placeholder}
          </span>
          <Calendar className="w-4 h-4 text-[var(--primary)] shrink-0" />
        </button>
        {onClear && valueISO && valueISO.trim() && (
          <button
            type="button"
            onClick={onClear}
            aria-label="پاک کردن تاریخ"
            className="p-2.5 rounded-2xl bg-[var(--surface-variant)] text-[var(--text-secondary)] hover:text-[var(--error)] cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        )}
      </div>

      {open && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="w-full max-w-sm rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-5 shadow-xl">
            <div className="flex items-center justify-between mb-3">
              <button
                type="button"
                onClick={prevMonth}
                aria-label="ماه قبل"
                className="p-2 rounded-xl bg-[var(--surface-variant)] text-[var(--text-primary)] hover:opacity-80 cursor-pointer"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
              <div className="text-sm font-bold text-[var(--text-primary)]">
                {JalaliUtils.JALALI_MONTHS[viewMonth - 1]} {PersianDigits.toFaInt(viewYear)}
              </div>
              <button
                type="button"
                onClick={nextMonth}
                aria-label="ماه بعد"
                className="p-2 rounded-xl bg-[var(--surface-variant)] text-[var(--text-primary)] hover:opacity-80 cursor-pointer"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
            </div>

            <div className="grid grid-cols-7 gap-1 text-center text-xs font-bold text-[var(--text-secondary)] mb-2">
              {JalaliUtils.WEEKDAYS_SHORT_FA.map((wd) => (
                <div key={wd} className="py-1">
                  {wd}
                </div>
              ))}
            </div>

            <div className="grid grid-cols-7 gap-1 text-center">
              {cells.map((day, idx) => {
                if (day === null) {
                  return <div key={`empty-${idx}`} className="h-9" />;
                }
                const isSelected =
                  selectedJalali &&
                  selectedJalali.year === viewYear &&
                  selectedJalali.month === viewMonth &&
                  selectedJalali.day === day;
                const isToday =
                  todayJalali.year === viewYear &&
                  todayJalali.month === viewMonth &&
                  todayJalali.day === day;

                return (
                  <button
                    key={day}
                    type="button"
                    onClick={() => {
                      onChangeISO(JalaliUtils.jalaliToISO(viewYear, viewMonth, day));
                      setOpen(false);
                    }}
                    className={`h-9 rounded-xl text-xs font-semibold transition cursor-pointer ${
                      isSelected
                        ? 'bg-[var(--primary)] text-white font-bold'
                        : isToday
                          ? 'border border-[var(--primary)] text-[var(--primary)] font-bold'
                          : 'text-[var(--text-primary)] hover:bg-[var(--surface-variant)]'
                    }`}
                  >
                    {PersianDigits.toFaInt(day)}
                  </button>
                );
              })}
            </div>

            <div className="flex items-center justify-between gap-2 mt-4 pt-3 border-t border-[var(--outline)]/60">
              <button
                type="button"
                onClick={() => {
                  onChangeISO(JalaliUtils.todayISO());
                  setOpen(false);
                }}
                className="text-xs font-bold text-[var(--primary)] hover:underline cursor-pointer"
              >
                انتخاب امروز
              </button>
              <button
                type="button"
                onClick={() => setOpen(false)}
                className="px-4 py-1.5 rounded-xl bg-[var(--surface-variant)] text-xs font-semibold text-[var(--text-primary)] cursor-pointer"
              >
                بستن
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
