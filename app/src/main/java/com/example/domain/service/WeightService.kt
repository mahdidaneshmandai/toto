package com.example.domain.service

import com.example.data.model.WeightEntry
import com.example.util.JalaliUtils

// بازه‌های زمانی نمودار وزن
enum class WeightRange(val labelFa: String, val days: Int?) {
    DAYS_30("۳۰ روز", 30),
    DAYS_90("۹۰ روز", 90),
    YEAR_1("۱ سال", 365),
    ALL("همه", null)
}

// سطح هشدار افت وزن
enum class WeightAlertLevel { NONE, WARNING_YELLOW, URGENT_RED }

data class WeightAlert(
    val level: WeightAlertLevel,
    val messageFa: String,
    val dropPercent: Double
)

// آمار خلاصه وزن پرنده
data class WeightStats(
    val latestGrams: Double?,
    val minGrams: Double?,
    val maxGrams: Double?,
    val sevenDayChangePercent: Double?,
    val alert: WeightAlert?
)

// سرویس منطق تجاری پایش وزن و تشخیص کاهش وزن ناگهانی
object WeightService {

    // فیلتر کردن داده‌های وزن بر اساس بازه انتخابی و اشتراک رایگان (۹۰ روز در نسخه رایگان)
    fun filterEntries(
        entries: List<WeightEntry>,
        range: WeightRange,
        isPremium: Boolean
    ): List<WeightEntry> {
        val sorted = entries.sortedBy { it.date }
        val today = JalaliUtils.todayISO()
        val maxFreeDays = if (isPremium) null else 90
        val effectiveDays = listOfNotNull(range.days, maxFreeDays).minOrNull()
        if (effectiveDays == null) return sorted
        val cutoff = JalaliUtils.addDaysISO(today, -effectiveDays)
        return sorted.filter { it.date >= cutoff }
    }

    // محاسبه آمار و ارزیابی قانون هشدار ۵٪ و ۱۰٪ نسبت به میانگین ۷ روز گذشته
    fun computeStats(entries: List<WeightEntry>): WeightStats {
        if (entries.isEmpty()) {
            return WeightStats(null, null, null, null, null)
        }
        val sorted = entries.sortedWith(compareBy<WeightEntry> { it.date }.thenBy { it.createdAt })
        val latest = sorted.last()
        val minVal = sorted.minOf { it.grams }
        val maxVal = sorted.maxOf { it.grams }

        // ورودی‌های ۷ روز قبل از آخرین وزن ثبت‌شده (به‌جز خود آخرین رکورد)
        val sevenDaysBeforeLatest = JalaliUtils.addDaysISO(latest.date, -7)
        val prevSevenEntries = sorted.dropLast(1).filter {
            it.date >= sevenDaysBeforeLatest && it.date <= latest.date
        }

        val changePercent: Double?
        val alert: WeightAlert?

        if (prevSevenEntries.isNotEmpty()) {
            val avgPrev = prevSevenEntries.map { it.grams }.average()
            if (avgPrev > 0.0) {
                val pct = ((latest.grams - avgPrev) / avgPrev) * 100.0
                changePercent = pct
                val dropPct = -pct
                alert = when {
                    dropPct >= 10.0 -> WeightAlert(
                        level = WeightAlertLevel.URGENT_RED,
                        messageFa = "کاهش وزن ناگهانی؛ هرچه زودتر به دامپزشک مراجعه کنید",
                        dropPercent = dropPct
                    )
                    dropPct >= 5.0 -> WeightAlert(
                        level = WeightAlertLevel.WARNING_YELLOW,
                        messageFa = "کاهش وزن؛ وضعیت را زیر نظر بگیرید",
                        dropPercent = dropPct
                    )
                    else -> null
                }
            } else {
                changePercent = null
                alert = null
            }
        } else {
            changePercent = null
            alert = null
        }

        return WeightStats(
            latestGrams = latest.grams,
            minGrams = minVal,
            maxGrams = maxVal,
            sevenDayChangePercent = changePercent,
            alert = alert
        )
    }
}
