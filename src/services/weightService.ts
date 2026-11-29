import {
  WEIGHT_RANGE_META,
  WeightAlert,
  WeightAlertLevel,
  WeightEntry,
  WeightRange,
  WeightStats,
} from '../types/models';
import { JalaliUtils } from '../utils/jalali';

export const WeightService = {
  filterEntries(entries: WeightEntry[], range: WeightRange, isPremium: boolean): WeightEntry[] {
    const sorted = [...entries].sort((a, b) => a.date.localeCompare(b.date));
    const today = JalaliUtils.todayISO();
    const maxFreeDays = isPremium ? null : 90;
    const rangeDays = WEIGHT_RANGE_META[range].days;
    const candidates = [rangeDays, maxFreeDays].filter((d): d is number => d !== null);
    if (candidates.length === 0) return sorted;
    const effectiveDays = Math.min(...candidates);
    const cutoff = JalaliUtils.addDaysISO(today, -effectiveDays);
    return sorted.filter((e) => e.date >= cutoff);
  },

  computeStats(entries: WeightEntry[]): WeightStats {
    if (entries.length === 0) {
      return {
        latestGrams: null,
        minGrams: null,
        maxGrams: null,
        sevenDayChangePercent: null,
        alert: null,
      };
    }

    const sorted = [...entries].sort((a, b) => {
      const dateCmp = a.date.localeCompare(b.date);
      if (dateCmp !== 0) return dateCmp;
      return a.createdAt - b.createdAt;
    });

    const latest = sorted[sorted.length - 1];
    let minVal = sorted[0].grams;
    let maxVal = sorted[0].grams;
    for (const item of sorted) {
      if (item.grams < minVal) minVal = item.grams;
      if (item.grams > maxVal) maxVal = item.grams;
    }

    const sevenDaysBeforeLatest = JalaliUtils.addDaysISO(latest.date, -7);
    const prevSevenEntries = sorted
      .slice(0, -1)
      .filter((e) => e.date >= sevenDaysBeforeLatest && e.date <= latest.date);

    let sevenDayChangePercent: number | null = null;
    let alert: WeightAlert | null = null;

    if (prevSevenEntries.length > 0) {
      const avgPrev =
        prevSevenEntries.reduce((sum, item) => sum + item.grams, 0) / prevSevenEntries.length;
      if (avgPrev > 0) {
        const pct = ((latest.grams - avgPrev) / avgPrev) * 100;
        sevenDayChangePercent = pct;
        const dropPct = -pct;
        if (dropPct >= 10) {
          alert = {
            level: WeightAlertLevel.URGENT_RED,
            messageFa: 'کاهش وزن ناگهانی؛ هرچه زودتر به دامپزشک مراجعه کنید',
            dropPercent: dropPct,
          };
        } else if (dropPct >= 5) {
          alert = {
            level: WeightAlertLevel.WARNING_YELLOW,
            messageFa: 'کاهش وزن؛ وضعیت را زیر نظر بگیرید',
            dropPercent: dropPct,
          };
        }
      }
    }

    return {
      latestGrams: latest.grams,
      minGrams: minVal,
      maxGrams: maxVal,
      sevenDayChangePercent,
      alert,
    };
  },
};
