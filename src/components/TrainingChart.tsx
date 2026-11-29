import React, { useMemo } from 'react';
import { TrainingSession } from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

export const TrainingChart: React.FC<{ sessions: TrainingSession[] }> = ({ sessions }) => {
  const days = useMemo(() => {
    const today = JalaliUtils.todayISO();
    const list: { iso: string; label: string; minutes: number }[] = [];
    for (let i = 6; i >= 0; i--) {
      const iso = JalaliUtils.addDaysISO(today, -i);
      const mins = sessions
        .filter((s) => s.date === iso)
        .reduce((sum, s) => sum + s.minutes, 0);
      const wdIdx = JalaliUtils.persianWeekdayIndex(iso);
      list.push({
        iso,
        label: JalaliUtils.WEEKDAYS_SHORT_FA[wdIdx] ?? '',
        minutes: mins,
      });
    }
    return list;
  }, [sessions]);

  const maxMins = Math.max(15, ...days.map((d) => d.minutes));
  const width = 420;
  const height = 140;
  const plotH = 88;
  const topPad = 20;

  return (
    <div className="rounded-3xl bg-[var(--surface)] border border-[var(--outline)] p-4">
      <div className="text-xs font-bold text-[var(--text-secondary)] mb-2">
        دقایق تمرین ۷ روز گذشته
      </div>
      <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-auto">
        {days.map((d, idx) => {
          const slotW = width / days.length;
          const barW = 28;
          const x = idx * slotW + (slotW - barW) / 2;
          const barH = d.minutes > 0 ? Math.max(6, (d.minutes / maxMins) * plotH) : 3;
          const y = topPad + plotH - barH;
          return (
            <g key={d.iso}>
              <rect
                x={x}
                y={y}
                width={barW}
                height={barH}
                rx={6}
                fill={d.minutes > 0 ? 'var(--primary)' : 'var(--outline)'}
                fillOpacity={d.minutes > 0 ? 1 : 0.4}
              />
              {d.minutes > 0 && (
                <text
                  x={x + barW / 2}
                  y={y - 5}
                  textAnchor="middle"
                  fontSize="10"
                  fontWeight="bold"
                  fill="var(--text-primary)"
                >
                  {PersianDigits.toFaInt(d.minutes)}
                </text>
              )}
              <text
                x={x + barW / 2}
                y={height - 8}
                textAnchor="middle"
                fontSize="11"
                fill="var(--text-secondary)"
              >
                {d.label}
              </text>
            </g>
          );
        })}
      </svg>
    </div>
  );
};
