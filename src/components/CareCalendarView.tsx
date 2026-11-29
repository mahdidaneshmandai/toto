import React, { useMemo, useState } from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { CARE_TYPE_META, CareLog } from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

interface CareCalendarViewProps {
  careLogs: CareLog[];
  selectedDateISO: string;
  onSelectDate: (iso: string) => void;
}

export const CareCalendarView: React.FC<CareCalendarViewProps> = ({
  careLogs,
  selectedDateISO,
  onSelectDate,
}) => {
  const initial = JalaliUtils.toJalali(selectedDateISO);
  const [viewYear, setViewYear] = useState(initial.year);
  const [viewMonth, setViewMonth] = useState(initial.month);

  const logsByDate = useMemo(() => {
    const map = new Map<string, CareLog[]>();
    for (const log of careLogs) {
      const list = map.get(log.date);
      if (list) list.push(log);
      else map.set(log.date, [log]);
    }
    return map;
  }, [careLogs]);

  const monthLen = JalaliUtils.jalaliMonthLength(viewYear, viewMonth);
  const firstWeekday = JalaliUtils.weekdayOfJalali(viewYear, viewMonth, 1);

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

  const cells: (number | null)[] = [];
  for (let i = 0; i < firstWeekday; i++) cells.push(null);
  for (let d = 1; d <= monthLen; d++) cells.push(d);

  return (
    <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4">
      <div className="flex items-center justify-between mb-3">
        <button
          type="button"
          onClick={prevMonth}
          aria-label="ماه قبل"
          className="p-2 rounded-xl bg-[var(--surface-variant)] text-[var(--text-primary)] cursor-pointer"
        >
          <ChevronRight className="w-4 h-4" />
        </button>
        <div className="text-sm font-bold text-[var(--text-primary)]">
          تقویم مراقبت: {JalaliUtils.JALALI_MONTHS[viewMonth - 1]} {PersianDigits.toFaInt(viewYear)}
        </div>
        <button
          type="button"
          onClick={nextMonth}
          aria-label="ماه بعد"
          className="p-2 rounded-xl bg-[var(--surface-variant)] text-[var(--text-primary)] cursor-pointer"
        >
          <ChevronLeft className="w-4 h-4" />
        </button>
      </div>

      <div className="grid grid-cols-7 gap-1 text-center text-[11px] font-bold text-[var(--text-secondary)] mb-1.5">
        {JalaliUtils.WEEKDAYS_SHORT_FA.map((wd) => (
          <div key={wd} className="py-1">
            {wd}
          </div>
        ))}
      </div>

      <div className="grid grid-cols-7 gap-1.5">
        {cells.map((day, idx) => {
          if (day === null) return <div key={`e-${idx}`} className="h-10" />;
          const iso = JalaliUtils.jalaliToISO(viewYear, viewMonth, day);
          const dayLogs = logsByDate.get(iso) ?? [];
          const hasWarning = dayLogs.some((l) => CARE_TYPE_META[l.type].isWarning);
          const isSelected = iso === selectedDateISO;

          let bgClass = 'bg-[var(--surface-variant)]/40 text-[var(--text-primary)]';
          if (hasWarning) {
            bgClass = 'bg-[var(--error-container)] text-[var(--on-error-container)]';
          } else if (dayLogs.length >= 3) {
            bgClass = 'bg-[var(--tertiary)] text-white';
          } else if (dayLogs.length > 0) {
            bgClass = 'bg-[var(--tertiary-container)] text-[var(--on-tertiary-container)]';
          }

          return (
            <button
              key={day}
              type="button"
              onClick={() => onSelectDate(iso)}
              className={`h-10 rounded-xl text-xs font-bold flex flex-col items-center justify-center transition cursor-pointer ${bgClass} ${
                isSelected ? 'ring-2 ring-[var(--primary)] ring-offset-1 ring-offset-[var(--surface)]' : ''
              }`}
            >
              <span>{PersianDigits.toFaInt(day)}</span>
              {dayLogs.length > 0 && (
                <span className="text-[9px] leading-none opacity-85">
                  {PersianDigits.toFaInt(dayLogs.length)}
                </span>
              )}
            </button>
          );
        })}
      </div>
    </div>
  );
};
