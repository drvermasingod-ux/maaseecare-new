package com.example

import com.example.core.AppLang
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyType
import com.example.data.model.PostpartumCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostpartumCareTest {

    @Test
    fun `computeLastFeedStatus alternates Left to Right and flags 4+ hour gaps`() {
        val today = DateUtilsCompat.todayIso()
        val oldTimeCal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.HOUR_OF_DAY, -5) }
        val oldDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(oldTimeCal.time)
        val oldTime = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.US).format(oldTimeCal.time)

        val logs = listOf(
            DailyLog(
                journeyType = JourneyType.POSTPARTUM.code,
                logType = "FEEDING",
                dateStr = oldDate,
                timeStr = oldTime,
                title = "Breastfeeding (Left Side)",
                metricValue = "15 mins",
                details = "Side: Left"
            )
        )
        val summary = PostpartumCatalog.computeLastFeedStatus(logs, today, System.currentTimeMillis(), AppLang.EN)
        assertTrue(summary.hasAnyFeed)
        assertEquals("Left", summary.lastSide)
        assertEquals("Right", summary.recommendedNextSide)
        assertTrue(summary.isLongGapAlert)
    }

    @Test
    fun `computeNewbornSafetyStatus detects low wet diapers on Day 5+ and fever red flag`() {
        val today = DateUtilsCompat.todayIso()
        val logs = listOf(
            DailyLog(journeyType = JourneyType.POSTPARTUM.code, logType = "DIAPER", dateStr = today, title = "Wet Diaper"),
            DailyLog(journeyType = JourneyType.POSTPARTUM.code, logType = "DIAPER", dateStr = today, title = "Stool Diaper"),
            DailyLog(
                journeyType = JourneyType.POSTPARTUM.code,
                logType = "NEWBORN_WATCH",
                dateStr = today,
                title = "Mild Yellow Face",
                metricValue = "101.2 °F",
                details = "Cord Clean & Dry • Active",
                mood = "Alert"
            )
        )
        val safety = PostpartumCatalog.computeNewbornSafetyStatus(daysSinceDelivery = 6, ppLogs = logs, todayIso = today)
        assertEquals(1, safety.todayWetDiapers)
        assertEquals(1, safety.todayStoolDiapers)
        assertTrue(safety.needsHydrationCheck)
        assertTrue(safety.hasFeverOrRedFlag)
        assertEquals(101.2f, safety.latestTempF)
    }

    @Test
    fun `delivery recovery roadmap and jaapa diet tailor guidance by C-section vs Vaginal`() {
        val cSecGuide = PostpartumCatalog.getDeliveryRecoveryRoadmap("C-section", 6, AppLang.EN)
        val vagGuide = PostpartumCatalog.getDeliveryRecoveryRoadmap("Vaginal", 6, AppLang.HI)
        assertTrue(cSecGuide.phaseBadge.contains("C-Section"))
        assertTrue(cSecGuide.keyPoints.any { it.contains("incision", ignoreCase = true) })
        assertTrue(vagGuide.keyPoints.any { it.contains("Sitz", ignoreCase = true) })

        val earlyDiet = PostpartumCatalog.getPostpartumJaapaDietPlan("C-section", 4, AppLang.EN)
        assertTrue(earlyDiet.ironCalciumTip.contains("2+ hour", ignoreCase = true))
    }

    @Test
    fun `baby milestones, 6m+ weaning unlock, growth delta, and 6-language babyAgeDisplay work accurately`() {
        val m2 = PostpartumCatalog.getBabyMilestonesForAge(60, AppLang.EN)
        assertEquals("m1_2", m2.groupId)
        assertTrue(m2.milestones.isNotEmpty())

        val under6 = PostpartumCatalog.getWeaningGuide(4, AppLang.EN)
        val over6 = PostpartumCatalog.getWeaningGuide(6, AppLang.EN)
        assertFalse(under6.isReadyAge)
        assertTrue(over6.isReadyAge)

        val growth = PostpartumCatalog.computeGrowthComparison(
            birthWeightKg = "3.00",
            currentWeightKg = "3.45",
            ppLogs = listOf(
                DailyLog(journeyType = JourneyType.POSTPARTUM.code, logType = "GROWTH", dateStr = "2026-12-10", metricValue = "3.45 kg • 52 cm • HC 35.5 cm")
            )
        )
        assertEquals("+450g from birth", growth.deltaKgText)
        assertTrue(growth.isGaining)
        assertEquals("35.5", growth.latestHeadCircCm)

        val dobTenDaysAgo = DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -10)
        AppLang.entries.forEach { lang ->
            assertTrue(FertilityAndTreatmentCatalog.babyAgeDisplay(dobTenDaysAgo, lang).isNotBlank())
        }
    }

    @Test
    fun `who growth band, shift handoff summary, and smart doctor visit questions work accurately`() {
        val healthyBand = PostpartumCatalog.computeWhoGrowthBand(babyMonths = 3, currentWeightKg = "6.1", currentLengthCm = "61.0", lang = AppLang.EN)
        assertTrue(healthyBand.isWithinHealthyBand)
        assertTrue(healthyBand.bandStatusLabel.contains("P3–P97"))

        val lowBand = PostpartumCatalog.computeWhoGrowthBand(babyMonths = 3, currentWeightKg = "4.0", currentLengthCm = "", lang = AppLang.EN)
        assertFalse(lowBand.isWithinHealthyBand)

        val today = DateUtilsCompat.todayIso()
        val lastFeed = PostpartumCatalog.computeLastFeedStatus(
            listOf(DailyLog(journeyType = JourneyType.POSTPARTUM.code, logType = "FEEDING", dateStr = today, timeStr = "09:00 AM", title = "Breastfeeding (Left Side)", details = "Side: Left")),
            today,
            System.currentTimeMillis(),
            AppLang.EN
        )
        val safety = PostpartumCatalog.computeNewbornSafetyStatus(10, emptyList(), today)
        val handoff = PostpartumCatalog.buildCaregiverShiftSummary(
            babyName = "Aarav",
            babyAgeLabel = "10 days",
            lastFeed = lastFeed,
            safety = safety,
            todayDiapersTotal = 4,
            todayNapsCount = 2,
            nextPendingVax = null,
            motherChecklistDone = 3,
            motherChecklistTotal = 6,
            lang = AppLang.EN
        )
        assertTrue(handoff.contains("Aarav"))
        assertTrue(handoff.contains("3 / 6"))

        val obQuestions = PostpartumCatalog.buildDoctorVisitQuestions(
            visitKind = "OBGYN",
            babyDays = 10,
            postpartumProfile = com.example.data.model.JourneyProfile(journeyType = JourneyType.POSTPARTUM.code, deliveryType = "C-section"),
            ppLogs = listOf(DailyLog(journeyType = JourneyType.POSTPARTUM.code, logType = "MENTAL_WELLNESS", mood = "Needs Support")),
            ppReminders = emptyList(),
            lang = AppLang.EN
        )
        assertTrue(obQuestions.any { it.question.contains("C-section", ignoreCase = true) })
        assertTrue(obQuestions.any { it.id == "ob_mood" })

        val pedQuestions = PostpartumCatalog.buildDoctorVisitQuestions(
            visitKind = "PEDIATRIC",
            babyDays = 10,
            postpartumProfile = com.example.data.model.JourneyProfile(journeyType = JourneyType.POSTPARTUM.code, babyBirthWeightKg = "3.2", babyCurrentWeightKg = "2.9"),
            ppLogs = listOf(DailyLog(journeyType = JourneyType.POSTPARTUM.code, logType = "NEWBORN_WATCH", dateStr = today, title = "Mild Yellow Face", metricValue = "98.6 °F")),
            ppReminders = emptyList(),
            lang = AppLang.EN
        )
        assertTrue(pedQuestions.any { it.id == "ped_weight" })
        assertTrue(pedQuestions.any { it.id == "ped_jaundice_diaper" })
    }
}
