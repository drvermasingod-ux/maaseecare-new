package com.example

import com.example.core.AppLang
import com.example.data.model.CycleDayKind
import com.example.data.model.CyclePhase
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyType
import com.example.data.model.PregnancyCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FertilityAndCycleTest {

    @Test
    fun `adaptive cycle calculation averages distinct periods separated by 14+ days`() {
        val today = DateUtilsCompat.todayIso()
        // Logged 3 cycles: 30 days ago, 60 days ago, plus a day-2 bleeding entry 59 days ago (same period)
        val logs = listOf(
            DailyLog(journeyType = JourneyType.CONCEIVE.code, logType = "PERIOD", dateStr = DateUtilsCompat.addDaysIso(today, -62)),
            DailyLog(journeyType = JourneyType.CONCEIVE.code, logType = "PERIOD", dateStr = DateUtilsCompat.addDaysIso(today, -61)), // same period, should NOT double count
            DailyLog(journeyType = JourneyType.CONCEIVE.code, logType = "PERIOD", dateStr = DateUtilsCompat.addDaysIso(today, -32)), // 30-day cycle
            DailyLog(journeyType = JourneyType.CONCEIVE.code, logType = "PERIOD", dateStr = DateUtilsCompat.addDaysIso(today, -3))   // 29-day cycle
        )
        val analysis = FertilityAndTreatmentCatalog.computeAdaptiveCycleAnalysis(
            lmpDateStr = DateUtilsCompat.addDaysIso(today, -3),
            defaultCycleDays = 28,
            periodDurationDays = 5,
            ttcLogs = logs
        )

        assertTrue(analysis.isAdaptiveAverage)
        assertEquals(2, analysis.cyclesObserved)
        assertEquals(29, analysis.effectiveCycleLengthDays) // avg(30, 29) = 29
        assertEquals(CyclePhase.MENSTRUAL, analysis.currentPhase) // Day 4 of 5-day period
        assertTrue(analysis.hasValidLmp)
    }

    @Test
    fun `cycle phases map accurately across menstrual follicular ovulation and luteal`() {
        val today = DateUtilsCompat.todayIso()

        val follicular = FertilityAndTreatmentCatalog.computeAdaptiveCycleAnalysis(
            lmpDateStr = DateUtilsCompat.addDaysIso(today, -7), // Day 8 of 28-day cycle
            defaultCycleDays = 28,
            periodDurationDays = 5,
            ttcLogs = emptyList()
        )
        assertEquals(CyclePhase.FOLLICULAR, follicular.currentPhase)

        val ovulation = FertilityAndTreatmentCatalog.computeAdaptiveCycleAnalysis(
            lmpDateStr = DateUtilsCompat.addDaysIso(today, -13), // Day 14 of 28-day cycle
            defaultCycleDays = 28,
            periodDurationDays = 5,
            ttcLogs = emptyList()
        )
        assertEquals(CyclePhase.OVULATION, ovulation.currentPhase)

        val luteal = FertilityAndTreatmentCatalog.computeAdaptiveCycleAnalysis(
            lmpDateStr = DateUtilsCompat.addDaysIso(today, -20), // Day 21 of 28-day cycle
            defaultCycleDays = 28,
            periodDurationDays = 5,
            ttcLogs = emptyList()
        )
        assertEquals(CyclePhase.LUTEAL, luteal.currentPhase)
        assertNotNull(luteal.dpoCount)
        assertTrue((luteal.dpoCount ?: 0) >= 5)
    }

    @Test
    fun `monthly cycle calendar marks period fertile ovulation and user logs cleanly`() {
        val lmp = "2026-04-01"
        val opkDate = "2026-04-14"
        val bbtDate = "2026-04-16"
        val logs = listOf(
            DailyLog(journeyType = JourneyType.CONCEIVE.code, logType = "OPK", dateStr = opkDate, metricValue = "OPK Peak Surge"),
            DailyLog(journeyType = JourneyType.CONCEIVE.code, logType = "BBT", dateStr = bbtDate, metricValue = "98.3°F")
        )

        val cells = FertilityAndTreatmentCatalog.buildCycleCalendarCells(
            year = 2026,
            monthZeroBased = Calendar.APRIL,
            lmpDateStr = lmp,
            effectiveCycleLengthDays = 28,
            periodDurationDays = 5,
            ttcLogs = logs
        )

        assertEquals(30, cells.size)
        // Apr 1..5 -> PERIOD
        assertEquals(CycleDayKind.PERIOD, cells[0].kind)
        assertEquals(CycleDayKind.PERIOD, cells[4].kind)
        // Apr 15 (offset 14) -> OVULATION
        assertEquals(CycleDayKind.OVULATION, cells[14].kind)
        // Apr 12 -> FERTILE
        assertEquals(CycleDayKind.FERTILE, cells[11].kind)
        // Apr 14 has OPK log
        assertTrue(cells[13].hasLoggedOpk)
        assertFalse(cells[13].hasLoggedBbt)
        // Apr 16 has BBT log
        assertTrue(cells[15].hasLoggedBbt)
    }

    @Test
    fun `bbt extraction handles both Fahrenheit and Celsius inputs`() {
        val logs = listOf(
            DailyLog(journeyType = JourneyType.CONCEIVE.code, logType = "BBT", dateStr = "2026-04-10", metricValue = "97.4°F"),
            DailyLog(journeyType = JourneyType.CONCEIVE.code, logType = "BBT", dateStr = "2026-04-11", metricValue = "36.8°C"), // ~98.24F
            DailyLog(journeyType = JourneyType.CONCEIVE.code, logType = "SYMPTOM", dateStr = "2026-04-12", details = "Mild cramps")
        )

        val points = FertilityAndCycleTestHelper.extract(logs)
        assertEquals(2, points.size)
        assertEquals(97.4f, points[0].tempFahrenheit, 0.05f)
        assertEquals(98.24f, points[1].tempFahrenheit, 0.1f)
    }

    @Test
    fun `all 6 languages render distinct non-blank cycle phases and diet plans`() {
        AppLang.entries.forEach { lang ->
            CyclePhase.entries.forEach { phase ->
                assertTrue(phase.label(lang).isNotBlank())
                assertTrue(phase.bodyExplanation(lang).isNotBlank())
                val vegPlan = FertilityAndTreatmentCatalog.getFertilityDietPlan(phase, isVeg = true, lang = lang)
                val nonVegPlan = FertilityAndTreatmentCatalog.getFertilityDietPlan(phase, isVeg = false, lang = lang)
                assertTrue(vegPlan.seedCyclingNote.isNotBlank())
                assertTrue(nonVegPlan.lunch.isNotBlank())
            }
        }
    }

    @Test
    fun `daily fertility question skips already answered topics and returns null when done`() {
        val q1 = FertilityAndTreatmentCatalog.getDailyFertilityQuestion(CyclePhase.OVULATION, emptySet(), AppLang.EN)
        assertNotNull(q1)
        assertEquals("folic_today", q1?.topicKey)

        val q2 = FertilityAndTreatmentCatalog.getDailyFertilityQuestion(CyclePhase.OVULATION, setOf("folic_today"), AppLang.EN)
        assertNotNull(q2)
        assertEquals("opk_today", q2?.topicKey)

        val q3 = FertilityAndTreatmentCatalog.getDailyFertilityQuestion(CyclePhase.OVULATION, setOf("folic_today", "opk_today", "bbt_today"), AppLang.EN)
        assertNull(q3)
    }

    @Test
    fun `pregnancy progress calculation remains completely unaffected`() {
        val lmp = DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -140)
        val preg = PregnancyCatalog.calculateProgress(lmp)
        assertTrue(preg.hasValidLmp)
        assertEquals(20, preg.currentWeek)
        assertEquals(2, preg.trimester)
    }

    @Test
    fun `strict ISO date parsing rejects invalid formats and impossible calendar dates`() {
        assertNull(DateUtilsCompat.parseIso(""))
        assertNull(DateUtilsCompat.parseIso("2026-4-1"))
        assertNull(DateUtilsCompat.parseIso("01-04-2026"))
        assertNull(DateUtilsCompat.parseIso("2026-02-30"))
        assertNull(DateUtilsCompat.parseIso("2026-13-01"))
        assertNotNull(DateUtilsCompat.parseIso("2026-04-01"))
    }

    @Test
    fun `period LMP guard prevents backdated or future dates from overwriting newer LMP`() {
        val today = "2026-05-15"
        val currentLmp = "2026-05-01"

        // Backdated period from March must NOT overwrite May LMP
        assertFalse(
            FertilityAndTreatmentCatalog.shouldUpdateLmpFromPeriodLog(
                existingLmpIso = currentLmp,
                loggedDateIso = "2026-03-04",
                todayIso = today
            )
        )
        // Future date must NOT overwrite LMP
        assertFalse(
            FertilityAndTreatmentCatalog.shouldUpdateLmpFromPeriodLog(
                existingLmpIso = currentLmp,
                loggedDateIso = "2026-05-25",
                todayIso = today
            )
        )
        // Newer period date up to today MUST overwrite LMP
        assertTrue(
            FertilityAndTreatmentCatalog.shouldUpdateLmpFromPeriodLog(
                existingLmpIso = currentLmp,
                loggedDateIso = "2026-05-14",
                todayIso = today
            )
        )
        // Blank existing LMP allows valid <= today date
        assertTrue(
            FertilityAndTreatmentCatalog.shouldUpdateLmpFromPeriodLog(
                existingLmpIso = "",
                loggedDateIso = "2026-05-10",
                todayIso = today
            )
        )
    }

    private object FertilityAndCycleTestHelper {
        fun extract(logs: List<DailyLog>) = FertilityAndTreatmentCatalog.extractBbtDataPoints(logs)
    }
}
