import React, { useMemo, useState } from 'react';
import { WeightEntry } from '../types/models';
import { JalaliUtils } from '../utils/jalali';
import { PersianDigits } from '../utils/persianDigits';

interface WeightChartProps {
  entries: WeightEntry[];
  healthyRange?: [number, number] | null;
}

export const WeightChart: React.FC<WeightChartProps> = ({ entries, healthyRange }) => {
  const sorted = useMemo(
    () =>
      [...entries].sort((a, b) => {
        const cmp = a.date.localeCompare(b.date);
        return cmp !== 0 ? cmp : a.createdAt - b.createdAt;
      }),
    [entries]
  );

  const [selectedIndex, setSelectedIndex] = useState<number | null>(null);

  if (sorted.length < 2) {
    return (
      <div className="rounded-2xl bg-[var(--surface-variant)]/50 border border-[var(--outline)]/60 p-5 text-center text-xs text-[var(--text-secondary)]">
        برای رسم نمودار روند وزن حداقل ۲ رکورد در بازه انتخابی لازم است.
      </div>
    );
  }

  const width = 560;
  const height = 210;
  const padL = 44;
  const padR = 16;
  const padT = 18;
  const padB = 30;
  const plotW = width - padL - padR;
  const plotH = height - padT - padB;

  const vals = sorted.map((e) => e.grams);
  const minCandidates = [...vals];
  const maxCandidates = [...vals];
  if (healthyRange) {
    minCandidates.push(healthyRange[0]);
    maxCandidates.push(healthyRange[1]);
  }
  const minVal = Math.min(...minCandidates);
  const maxVal = Math.max(...maxCandidates);
  const yMin = Math.max(0, minVal - 4);
  const yMax = Math.max(yMin + 8, maxVal + 4);

  const yFor = (v: number) => {
    const ratio = (v - yMin) / (yMax - yMin);
    return padT + plotH - ratio * plotH;
  };

  // RTL chart: oldest on the right, newest on the left
  const points = sorted.map((e, idx) => {
    const x = padL + plotW - (idx / (sorted.length - 1)) * plotW;
    const y = yFor(e.grams);
    return { x, y, entry: e, idx };
  });

  const polylinePoints = points.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(' ');
  const activePoint =
    selectedIndex !== null && points[selectedIndex]
      ? points[selectedIndex]
      : points[points.length - 1];

  const bandTop = healthyRange ? yFor(healthyRange[1]) : null;
  const bandBot = healthyRange ? yFor(healthyRange[0]) : null;

  return (
    <div className="space-y-2">
      <div className="rounded-2xl bg-[var(--primary-container)]/50 border border-[var(--primary)]/25 px-3.5 py-2 flex items-center justify-between text-xs">
        <span className="font-bold text-[var(--on-primary-container)]">
          {JalaliUtils.formatJalali(activePoint.entry.date, 'long')}
        </span>
        <span className="font-bold text-[var(--primary-dark)]">
          {PersianDigits.toFa(activePoint.entry.grams, 1)} گرم
          {activePoint.entry.note ? ` · ${activePoint.entry.note}` : ''}
        </span>
      </div>

      <div className="rounded-2xl bg-[var(--surface)] border border-[var(--outline)] p-2">
        <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-auto select-none">
          {bandTop !== null && bandBot !== null && (
            <rect
              x={padL}
              y={bandTop}
              width={plotW}
              height={Math.max(4, bandBot - bandTop)}
              fill="var(--tertiary)"
              fillOpacity={0.14}
              rx={4}
            />
          )}

          {[0, 0.5, 1].map((step) => {
            const yVal = yMin + (yMax - yMin) * step;
            const yPos = yFor(yVal);
            return (
              <g key={step}>
                <line
                  x1={padL}
                  y1={yPos}
                  x2={padL + plotW}
                  y2={yPos}
                  stroke="var(--outline)"
                  strokeDasharray="3 3"
                />
                <text
                  x={padL - 6}
                  y={yPos + 4}
                  textAnchor="end"
                  fontSize="10"
                  fill="var(--text-secondary)"
                >
                  {PersianDigits.toFaInt(Math.round(yVal))}
                </text>
              </g>
            );
          })}

          <polyline
            fill="none"
            stroke="var(--primary)"
            strokeWidth={3}
            strokeLinejoin="round"
            strokeLinecap="round"
            points={polylinePoints}
          />

          {points.map((p) => {
            const isActive = p.idx === activePoint.idx;
            return (
              <g
                key={p.entry.id}
                onClick={() => setSelectedIndex(p.idx)}
                className="cursor-pointer"
              >
                <circle cx={p.x} cy={p.y} r={12} fill="transparent" />
                <circle
                  cx={p.x}
                  cy={p.y}
                  r={isActive ? 6 : 4}
                  fill={isActive ? 'var(--secondary)' : 'var(--primary)'}
                  stroke="var(--surface)"
                  strokeWidth={2}
                />
              </g>
            );
          })}

          <text
            x={padL + plotW}
            y={height - 8}
            textAnchor="end"
            fontSize="10"
            fill="var(--text-secondary)"
          >
            {JalaliUtils.formatJalali(sorted[0].date, 'short')}
          </text>
          <text
            x={padL}
            y={height - 8}
            textAnchor="start"
            fontSize="10"
            fill="var(--text-secondary)"
          >
            {JalaliUtils.formatJalali(sorted[sorted.length - 1].date, 'short')}
          </text>
        </svg>

        {healthyRange && (
          <div className="flex items-center justify-center gap-4 text-[11px] text-[var(--text-secondary)] pt-1 pb-1">
            <span className="inline-flex items-center gap-1.5">
              <span className="w-3 h-2.5 rounded-sm bg-[var(--tertiary)]/30 border border-[var(--tertiary)]/50 inline-block" />
              بازه سالم گونه ({PersianDigits.toFaInt(healthyRange[0])} تا{' '}
              {PersianDigits.toFaInt(healthyRange[1])} گرم)
            </span>
          </div>
        )}
      </div>
    </div>
  );
};
