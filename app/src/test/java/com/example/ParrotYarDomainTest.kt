package com.example

import com.example.data.model.*
import com.example.data.staticdata.FirstAidData
import com.example.data.staticdata.FoodsData
import com.example.data.staticdata.IllnessSignsData
import com.example.data.staticdata.SpeciesData
import com.example.domain.service.OccurrenceState
import com.example.domain.service.ReminderService
import com.example.domain.service.WeightAlertLevel
import com.example.domain.service.WeightService
import com.example.util.JalaliUtils
import com.example.util.PersianDigits
import org.junit.Assert.*
import org.junit.Test

// تست‌های واحد منطق دامنه طوطی‌یار (تقویم جلالی، ارقام فارسی، هشدار وزن، یادآورها و محتوای آفلاین)
class ParrotYarDomainTest {

    @Test
    fun jalaliRoundTripAndLeapYearAreAccurate() {
        val sampleDates = listOf("2025-03-21", "2026-11-28", "2024-03-20", "2025-02-19")
        for (iso in sampleDates) {
            val j = JalaliUtils.toJalali(iso)
            val back = JalaliUtils.jalaliToISO(j.year, j.month, j.day)
            assertEquals("Round-trip mismatch for $iso", iso, back)
        }
        // ۱۴۰۳ سال کبیسه است (اسفند ۳۰ روزه)
        assertEquals(30, JalaliUtils.jalaliMonthLength(1403, 12))
        assertEquals(29, JalaliUtils.jalaliMonthLength(1404, 12))
    }

    @Test
    fun persianDigitsConversionWorksBothWays() {
        assertEquals("۱۲۳٫۵", PersianDigits.toFa(123.5, 1))
        assertEquals("98.4", PersianDigits.toEn("۹۸٫۴"))
    }

    @Test
    fun weightAlertTriggersYellowAndRedCorrectly() {
        val entriesWarning = listOf(
            WeightEntry("1", "b1", 100.0, "2026-11-20"),
            WeightEntry("2", "b1", 100.0, "2026-11-22"),
            WeightEntry("3", "b1", 94.0, "2026-11-24") // ۶٪ افت
        )
        val warnStats = WeightService.computeStats(entriesWarning)
        assertEquals(WeightAlertLevel.WARNING_YELLOW, warnStats.alert?.level)

        val entriesUrgent = listOf(
            WeightEntry("1", "b1", 100.0, "2026-11-20"),
            WeightEntry("2", "b1", 100.0, "2026-11-22"),
            WeightEntry("3", "b1", 89.0, "2026-11-24") // ۱۱٪ افت
        )
        val urgentStats = WeightService.computeStats(entriesUrgent)
        assertEquals(WeightAlertLevel.URGENT_RED, urgentStats.alert?.level)
    }

    @Test
    fun reminderOccurrencesExpandAndRespectDoneStatus() {
        val targetDate = "2026-11-28" // شنبه -> index 0
        val rDaily = Reminder("r1", "b1", ReminderKind.FEED, "تغذیه", "08:00", "2026-11-01", RepeatType.DAILY)
        val rWeeklySat = Reminder("r2", "b1", ReminderKind.CAGE, "قفس", "10:00", "2026-11-01", RepeatType.WEEKLY, weekdays = listOf(0))
        val rWeeklySun = Reminder("r3", "b1", ReminderKind.CAGE, "نباید باشد", "11:00", "2026-11-01", RepeatType.WEEKLY, weekdays = listOf(1))
        val comp = ReminderCompletion("c1", "r1", targetDate, CompletionStatus.DONE)

        val list = ReminderService.getOccurrencesForDate(
            targetISO = targetDate,
            reminders = listOf(rDaily, rWeeklySat, rWeeklySun),
            completions = listOf(comp),
            medications = emptyList(),
            nowTimeHHmm = "09:00",
            todayISO = targetDate
        )
        assertEquals(2, list.size)
        assertTrue(list.any { it.reminderId == "r2" && it.state == OccurrenceState.DUE })
        assertTrue(list.any { it.reminderId == "r1" && it.state == OccurrenceState.DONE })
    }

    @Test
    fun staticDatasetsMeetMinimumRequiredCounts() {
        assertTrue(SpeciesData.all.size >= 12)
        assertTrue(SpeciesData.all.count { it.freeTier } == 5)
        assertTrue(FoodsData.all.size >= 80)
        assertTrue(FoodsData.all.count { it.freeTier } == 30)
        assertTrue(FirstAidData.cards.size >= 7)
        assertEquals(IllnessUrgency.URGENT, IllnessSignsData.evaluateUrgency(setOf("breathing")))
    }

    @Test
    fun jalaliIsLeapYearMatchesMonthLengthAcrossCentury() {
        for (jy in 1350..1450) {
            assertEquals(
                "Leap year mismatch for Jalali year $jy",
                JalaliUtils.jalaliMonthLength(jy, 12) == 30,
                JalaliUtils.isJalaliLeapYear(jy)
            )
        }
    }

    @Test
    fun persianDigitsFormatFaNumberHandlesLongValuesWithoutOverflow() {
        assertEquals("۰", PersianDigits.formatFaNumber(0L))
        assertEquals("۳٬۰۰۰٬۰۰۰٬۰۰۰", PersianDigits.formatFaNumber(3_000_000_000L))
    }
}
