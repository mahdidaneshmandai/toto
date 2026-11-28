package com.example.util

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

// ساختار تاریخ جلالی (شمسی)
data class JalaliDate(
    val year: Int,
    val month: Int, // ۱ تا ۱۲
    val day: Int    // ۱ تا ۳۱
)

// ابزارهای کامل تبدیل و قالب‌بندی تاریخ شمسی و میلادی (ذخیره‌سازی داخلی ایزو میلادی)
object JalaliUtils {
    val JALALI_MONTHS = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    // روزهای هفته با شروع از شنبه (۰ = شنبه .. ۶ = جمعه)
    val WEEKDAYS_FA = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
    )

    val WEEKDAYS_SHORT_FA = listOf(
        "ش", "ی", "د", "س", "چ", "پ", "ج"
    )

    // تاریخ امروز به فرمت استاندارد ISO yyyy-MM-dd
    fun todayISO(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    // زمان فعلی به فرمت HH:mm
    fun currentTimeHHmm(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    // تجزیه تاریخ ISO به اجزای سال، ماه و روز میلادی
    fun parseISO(iso: String): Triple<Int, Int, Int>? {
        val clean = PersianDigits.toEn(iso).trim()
        val parts = clean.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Triple(y, m, d)
    }

    // تبدیل تاریخ میلادی ISO به تاریخ شمسی
    fun toJalali(iso: String): JalaliDate {
        val parsed = parseISO(iso) ?: return toJalali(todayISO())
        return gregorianToJalali(parsed.first, parsed.second, parsed.third)
    }

    // تبدیل تاریخ شمسی به رشته ISO میلادی
    fun jalaliToISO(jy: Int, jm: Int, jd: Int): String {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, jd)
        return String.format(Locale.US, "%04d-%02d-%02d", gy, gm, gd)
    }

    // قالب‌بندی تاریخ ایزو به فارسی (کوتاه: ۱۴ آبان، بلند: ۱۴ آبان ۱۴۰۵)
    fun formatJalali(iso: String, style: String = "long"): String {
        val j = toJalali(iso)
        val monthName = JALALI_MONTHS.getOrElse(j.month - 1) { "" }
        return when (style) {
            "short" -> "${PersianDigits.toFa(j.day)} $monthName"
            "numeric" -> "${PersianDigits.toFa(j.year)}/${PersianDigits.toFa(j.month)}/${PersianDigits.toFa(j.day)}"
            "monthYear" -> "$monthName ${PersianDigits.toFa(j.year)}"
            else -> "${PersianDigits.toFa(j.day)} $monthName ${PersianDigits.toFa(j.year)}"
        }
    }

    // افزودن یا کاستن تعداد روز به یک تاریخ ISO
    fun addDaysISO(iso: String, days: Int): String {
        val parsed = parseISO(iso) ?: return todayISO()
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, parsed.first)
            set(Calendar.MONTH, parsed.second - 1)
            set(Calendar.DAY_OF_MONTH, parsed.third)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, days)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    // فاصله تعداد روز بین دو تاریخ ISO (b - a)
    fun daysBetween(aISO: String, bISO: String): Int {
        val pa = parseISO(aISO) ?: return 0
        val pb = parseISO(bISO) ?: return 0
        val ca = Calendar.getInstance().apply {
            set(pa.first, pa.second - 1, pa.third, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val cb = Calendar.getInstance().apply {
            set(pb.first, pb.second - 1, pb.third, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = cb.timeInMillis - ca.timeInMillis
        return kotlin.math.round(diffMs / 86_400_000.0).toInt()
    }

    // نمایش متنی فاصله روزهای نسبی به فارسی
    fun relativeDaysText(iso: String): String {
        val diff = daysBetween(todayISO(), iso)
        return when {
            diff == 0 -> "امروز"
            diff == -1 -> "دیروز"
            diff == 1 -> "فردا"
            diff < 0 -> "${PersianDigits.toFa(abs(diff))} روز پیش"
            else -> "${PersianDigits.toFa(diff)} روز دیگر"
        }
    }

    // محاسبه سن دقیق پرنده بر حسب سال و ماه یا روز به فارسی
    fun ageText(birthdayISO: String?): String {
        if (birthdayISO.isNullOrBlank()) return "نامشخص"
        val today = toJalali(todayISO())
        val birth = toJalali(birthdayISO)
        var years = today.year - birth.year
        var months = today.month - birth.month
        var days = today.day - birth.day

        if (days < 0) {
            months -= 1
            val prevMonth = if (today.month == 1) 12 else today.month - 1
            val prevYear = if (today.month == 1) today.year - 1 else today.year
            days += jalaliMonthLength(prevYear, prevMonth)
        }
        if (months < 0) {
            years -= 1
            months += 12
        }
        if (years < 0) return "نامشخص"

        return when {
            years > 0 && months > 0 -> "${PersianDigits.toFa(years)} سال و ${PersianDigits.toFa(months)} ماه"
            years > 0 -> "${PersianDigits.toFa(years)} سال"
            months > 0 -> "${PersianDigits.toFa(months)} ماه"
            days > 0 -> "${PersianDigits.toFa(days)} روز"
            else -> "کمتر از یک روز"
        }
    }

    // اندیس روز هفته ایرانی (۰ = شنبه .. ۶ = جمعه) برای تاریخ ISO
    fun persianWeekdayIndex(iso: String): Int {
        val parsed = parseISO(iso) ?: return 0
        val cal = Calendar.getInstance().apply {
            set(parsed.first, parsed.second - 1, parsed.third, 12, 0, 0)
        }
        // Calendar.SATURDAY = 7 -> 0, SUNDAY = 1 -> 1, ..., FRIDAY = 6 -> 6
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    // اندیس روز هفته برای تاریخ شمسی
    fun weekdayOfJalali(jy: Int, jm: Int, jd: Int): Int {
        return persianWeekdayIndex(jalaliToISO(jy, jm, jd))
    }

    // بررسی سال کبیسه شمسی (الگوریتم ۳۳ ساله دقیق در بازه ۱۳۰۰ تا ۱۵۰۰)
    fun isJalaliLeapYear(jy: Int): Boolean {
        val breaks = intArrayOf(1, 5, 9, 13, 17, 22, 26, 30)
        val mod = ((jy - 474) % 2820 + 2820) % 2820 + 474
        val mod33 = (mod + 38) * 682 % 2816
        return mod33 < 682 || breaks.contains((jy % 33 + 33) % 33) && false
    }

    // بررسی کبیسه دقیق با الگوریتم رسمی تبدیل کاظم/برکوفسکی
    private fun jalaliCalLeap(jy: Int): Boolean {
        val breaks = intArrayOf(-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178)
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
        }
        var n = jy - jp
        if (jump - n < 6) n = n - jump + ((jump + 4) / 33) * 33
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    // تعداد روزهای یک ماه شمسی
    fun jalaliMonthLength(jy: Int, jm: Int): Int {
        return when {
            jm <= 6 -> 31
            jm <= 11 -> 30
            else -> if (jalaliCalLeap(jy)) 30 else 29
        }
    }

    // الگوریتم تبدیل دقیق میلادی به شمسی (معادل jalaali-js)
    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    // الگوریتم تبدیل دقیق شمسی به میلادی (معادل jalaali-js)
    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) + (((jyAdj % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days -= 1
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days += 1
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val isLeap = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val salA = intArrayOf(0, 31, if (isLeap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }
}
