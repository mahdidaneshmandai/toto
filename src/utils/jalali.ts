import { PersianDigits } from './persianDigits';

export interface JalaliDate {
  year: number;
  month: number; // 1..12
  day: number; // 1..31
}

function div(a: number, b: number): number {
  return Math.trunc(a / b);
}

function pad2(n: number): string {
  return String(n).padStart(2, '0');
}

function pad4(n: number): string {
  return String(n).padStart(4, '0');
}

export const JalaliUtils = {
  JALALI_MONTHS: [
    'فروردین',
    'اردیبهشت',
    'خرداد',
    'تیر',
    'مرداد',
    'شهریور',
    'مهر',
    'آبان',
    'آذر',
    'دی',
    'بهمن',
    'اسفند',
  ],

  WEEKDAYS_FA: [
    'شنبه',
    'یکشنبه',
    'دوشنبه',
    'سه‌شنبه',
    'چهارشنبه',
    'پنج‌شنبه',
    'جمعه',
  ],

  WEEKDAYS_SHORT_FA: ['ش', 'ی', 'د', 'س', 'چ', 'پ', 'ج'],

  todayISO(): string {
    const now = new Date();
    return `${pad4(now.getFullYear())}-${pad2(now.getMonth() + 1)}-${pad2(now.getDate())}`;
  },

  currentTimeHHmm(): string {
    const now = new Date();
    return `${pad2(now.getHours())}:${pad2(now.getMinutes())}`;
  },

  parseISO(iso: string): [number, number, number] | null {
    const clean = PersianDigits.toEn(iso).trim();
    const parts = clean.split('-');
    if (parts.length !== 3) return null;
    const y = Number.parseInt(parts[0], 10);
    const m = Number.parseInt(parts[1], 10);
    const d = Number.parseInt(parts[2], 10);
    if (!Number.isInteger(y) || !Number.isInteger(m) || !Number.isInteger(d)) return null;
    if (m < 1 || m > 12 || d < 1 || d > 31) return null;
    return [y, m, d];
  },

  gregorianToJalali(gy: number, gm: number, gd: number): JalaliDate {
    const gdm = [0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334];
    const gy2 = gm > 2 ? gy + 1 : gy;
    let days =
      355666 +
      365 * gy +
      div(gy2 + 3, 4) -
      div(gy2 + 99, 100) +
      div(gy2 + 399, 400) +
      gd +
      gdm[gm - 1];
    let jy = -1595 + 33 * div(days, 12053);
    days %= 12053;
    jy += 4 * div(days, 1461);
    days %= 1461;
    if (days > 365) {
      jy += div(days - 1, 365);
      days = (days - 1) % 365;
    }
    let jm: number;
    let jd: number;
    if (days < 186) {
      jm = 1 + div(days, 31);
      jd = 1 + (days % 31);
    } else {
      jm = 7 + div(days - 186, 30);
      jd = 1 + ((days - 186) % 30);
    }
    return { year: jy, month: jm, day: jd };
  },

  jalaliToGregorian(jy: number, jm: number, jd: number): [number, number, number] {
    const jyAdj = jy + 1595;
    let days =
      -355668 +
      365 * jyAdj +
      div(jyAdj, 33) * 8 +
      div((jyAdj % 33) + 3, 4) +
      jd +
      (jm < 7 ? (jm - 1) * 31 : (jm - 7) * 30 + 186);
    let gy = 400 * div(days, 146097);
    days %= 146097;
    if (days > 36524) {
      days -= 1;
      gy += 100 * div(days, 36524);
      days %= 36524;
      if (days >= 365) days += 1;
    }
    gy += 4 * div(days, 1461);
    days %= 1461;
    if (days > 365) {
      gy += div(days - 1, 365);
      days = (days - 1) % 365;
    }
    let gd = days + 1;
    const isLeap = (gy % 4 === 0 && gy % 100 !== 0) || gy % 400 === 0;
    const salA = [0, 31, isLeap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
    let gm = 0;
    while (gm < 13 && gd > salA[gm]) {
      gd -= salA[gm];
      gm++;
    }
    return [gy, gm, gd];
  },

  toJalali(iso: string): JalaliDate {
    const parsed = JalaliUtils.parseISO(iso);
    if (!parsed) {
      const today = JalaliUtils.parseISO(JalaliUtils.todayISO())!;
      return JalaliUtils.gregorianToJalali(today[0], today[1], today[2]);
    }
    return JalaliUtils.gregorianToJalali(parsed[0], parsed[1], parsed[2]);
  },

  jalaliToISO(jy: number, jm: number, jd: number): string {
    const [gy, gm, gd] = JalaliUtils.jalaliToGregorian(jy, jm, jd);
    return `${pad4(gy)}-${pad2(gm)}-${pad2(gd)}`;
  },

  formatJalali(iso: string, style: 'short' | 'numeric' | 'monthYear' | 'long' = 'long'): string {
    const j = JalaliUtils.toJalali(iso);
    const monthName = JalaliUtils.JALALI_MONTHS[j.month - 1] ?? '';
    switch (style) {
      case 'short':
        return `${PersianDigits.toFaInt(j.day)} ${monthName}`;
      case 'numeric':
        return `${PersianDigits.toFaInt(j.year)}/${PersianDigits.toFaInt(j.month)}/${PersianDigits.toFaInt(j.day)}`;
      case 'monthYear':
        return `${monthName} ${PersianDigits.toFaInt(j.year)}`;
      case 'long':
      default:
        return `${PersianDigits.toFaInt(j.day)} ${monthName} ${PersianDigits.toFaInt(j.year)}`;
    }
  },

  addDaysISO(iso: string, days: number): string {
    const parsed = JalaliUtils.parseISO(iso);
    if (!parsed) return JalaliUtils.todayISO();
    const dt = new Date(parsed[0], parsed[1] - 1, parsed[2], 12, 0, 0, 0);
    dt.setDate(dt.getDate() + days);
    return `${pad4(dt.getFullYear())}-${pad2(dt.getMonth() + 1)}-${pad2(dt.getDate())}`;
  },

  daysBetween(aISO: string, bISO: string): number {
    const pa = JalaliUtils.parseISO(aISO);
    const pb = JalaliUtils.parseISO(bISO);
    if (!pa || !pb) return 0;
    const da = new Date(pa[0], pa[1] - 1, pa[2], 12, 0, 0, 0).getTime();
    const db = new Date(pb[0], pb[1] - 1, pb[2], 12, 0, 0, 0).getTime();
    return Math.round((db - da) / 86_400_000);
  },

  relativeDaysText(iso: string): string {
    const diff = JalaliUtils.daysBetween(JalaliUtils.todayISO(), iso);
    if (diff === 0) return 'امروز';
    if (diff === -1) return 'دیروز';
    if (diff === 1) return 'فردا';
    if (diff < 0) return `${PersianDigits.toFaInt(Math.abs(diff))} روز پیش`;
    return `${PersianDigits.toFaInt(diff)} روز دیگر`;
  },

  isJalaliLeapYear(jy: number): boolean {
    const breaks = [-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178];
    let jp = breaks[0];
    let jump = 0;
    for (let i = 1; i < breaks.length; i++) {
      const jm = breaks[i];
      jump = jm - jp;
      if (jy < jm) break;
      jp = jm;
    }
    let n = jy - jp;
    if (jump - n < 6) {
      n = n - jump + div(jump + 4, 33) * 33;
    }
    let leap = (((n + 1) % 33) - 1) % 4;
    if (leap === -1) leap = 4;
    return leap === 0;
  },

  jalaliMonthLength(jy: number, jm: number): number {
    if (jm <= 6) return 31;
    if (jm <= 11) return 30;
    return JalaliUtils.isJalaliLeapYear(jy) ? 30 : 29;
  },

  ageText(birthdayISO: string | null | undefined): string {
    if (!birthdayISO || !birthdayISO.trim()) return 'نامشخص';
    const today = JalaliUtils.toJalali(JalaliUtils.todayISO());
    const birth = JalaliUtils.toJalali(birthdayISO);
    let years = today.year - birth.year;
    let months = today.month - birth.month;
    let days = today.day - birth.day;

    if (days < 0) {
      months -= 1;
      const prevMonth = today.month === 1 ? 12 : today.month - 1;
      const prevYear = today.month === 1 ? today.year - 1 : today.year;
      days += JalaliUtils.jalaliMonthLength(prevYear, prevMonth);
    }
    if (months < 0) {
      years -= 1;
      months += 12;
    }
    if (years < 0) return 'نامشخص';

    if (years > 0 && months > 0) {
      return `${PersianDigits.toFaInt(years)} سال و ${PersianDigits.toFaInt(months)} ماه`;
    }
    if (years > 0) return `${PersianDigits.toFaInt(years)} سال`;
    if (months > 0) return `${PersianDigits.toFaInt(months)} ماه`;
    if (days > 0) return `${PersianDigits.toFaInt(days)} روز`;
    return 'کمتر از یک روز';
  },

  // 0 = Saturday .. 6 = Friday
  persianWeekdayIndex(iso: string): number {
    const parsed = JalaliUtils.parseISO(iso);
    if (!parsed) return 0;
    const d = new Date(parsed[0], parsed[1] - 1, parsed[2], 12, 0, 0, 0);
    // JS getDay(): 0 = Sunday .. 6 = Saturday
    const jsDay = d.getDay();
    return jsDay === 6 ? 0 : jsDay + 1;
  },

  weekdayOfJalali(jy: number, jm: number, jd: number): number {
    return JalaliUtils.persianWeekdayIndex(JalaliUtils.jalaliToISO(jy, jm, jd));
  },
};
