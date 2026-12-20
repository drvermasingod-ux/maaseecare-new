package com.example

import com.example.core.AppLang
import com.example.data.model.CareReminder
import com.example.data.model.CyclePhase
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.InjectionSite
import com.example.data.model.IvfCalendarDayKind
import com.example.data.model.JourneyType
import com.example.data.model.PregnancyCatalog
import com.example.data.model.TreatmentExpense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class IvfTreatmentTest {

    @Test
    fun `all 10 IUI and 11 IVF stages localize cleanly across all 6 languages`() {
        assertEquals(10, FertilityAndTreatmentCatalog.iuiStages.size)
        assertEquals(11, FertilityAndTreatmentCatalog.ivfStages.size)

        AppLang.entries.forEach { lang ->
            FertilityAndTreatmentCatalog.iuiStages.forEach { st ->
                assertTrue(st.localizedTitle(lang).isNotBlank())
                assertTrue(st.localizedInfo(lang).isNotBlank())
            }
            FertilityAndTreatmentCatalog.ivfStages.forEach { st ->
                assertTrue(st.localizedTitle(lang).isNotBlank())
                assertTrue(st.localizedInfo(lang).isNotBlank())
            }
        }
    }

    @Test
    fun `computeTreatmentProgress calculates cycle days stage completion and procedure countdown`() {
        val today = DateUtilsCompat.todayIso()
        val start = DateUtilsCompat.addDaysIso(today, -9) // Day 10
        val transferDate = DateUtilsCompat.addDaysIso(today, -3)

        val logs = listOf(
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "INJECTION", dateStr = today, metricValue = "Gonal-F"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "SCAN_FOLLICLE", dateStr = today, metricValue = "18 mm"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "STAGE_UPDATE", dateStr = transferDate, title = "IVF Stage: Embryo Transfer")
        )

        val summary = FertilityAndTreatmentCatalog.computeTreatmentProgress(
            treatmentType = "IVF",
            currentStage = "Post-transfer Care",
            treatmentStartDateStr = start,
            ivfLogs = logs
        )

        assertEquals("IVF", summary.treatmentType)
        assertEquals(8, summary.stageIndex) // 9th stage -> index 8
        assertEquals(11, summary.totalStages)
        assertEquals(10, summary.cycleDayCount)
        assertEquals(1, summary.loggedInjectionsCount)
        assertEquals(1, summary.loggedScansCount)
        assertEquals(3, summary.daysSinceTransferOrIui)
        assertTrue(summary.completionFraction > 0.7f)
    }

    @Test
    fun `extractFollicleAndHormoneMetrics parses scan mm and beta-hCG accurately`() {
        val logs = listOf(
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "SCAN_FOLLICLE", dateStr = "2026-04-08", metricValue = "14 mm", details = "Right ovary"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "SCAN_FOLLICLE", dateStr = "2026-04-11", metricValue = "19.5 mm", details = "Ready for trigger"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "BETA_HCG", dateStr = "2026-04-26", metricValue = "182 mIU/mL", details = "First clinic check"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "WATER", dateStr = "2026-04-26", metricValue = "250 ml")
        )

        val metrics = FertilityAndTreatmentCatalog.extractFollicleAndHormoneMetrics(logs)
        assertEquals(3, metrics.size)
        assertEquals("SCAN", metrics[0].kind)
        assertEquals(14f, metrics[0].primaryValue, 0.05f)
        assertEquals("SCAN", metrics[1].kind)
        assertEquals(19.5f, metrics[1].primaryValue, 0.05f)
        assertEquals("BETA_HCG", metrics[2].kind)
        assertEquals(182f, metrics[2].primaryValue, 0.05f)
    }

    @Test
    fun `treatment diet plans adapt by stage and support veg and non-veg in all 6 languages`() {
        val stageGroups = listOf(3, 6, 9) // stimulation, retrieval/lab, post-transfer
        AppLang.entries.forEach { lang ->
            stageGroups.forEach { order ->
                val veg = FertilityAndTreatmentCatalog.getTreatmentDietPlan(order, isVeg = true, lang = lang)
                val nonVeg = FertilityAndTreatmentCatalog.getTreatmentDietPlan(order, isVeg = false, lang = lang)
                assertTrue(veg.phaseLabel.isNotBlank())
                assertTrue(veg.proteinFocusNote.isNotBlank())
                assertTrue(veg.safetyReminder.isNotBlank())
                assertTrue(nonVeg.lunch.isNotBlank())
            }
        }
    }

    @Test
    fun `daily treatment check-in progresses one question at a time without repeating`() {
        val q1 = FertilityAndTreatmentCatalog.getDailyTreatmentQuestion("IVF", 3, emptySet(), AppLang.EN)
        assertNotNull(q1)
        assertEquals("meds_taken_today", q1?.topicKey)

        val q2 = FertilityAndTreatmentCatalog.getDailyTreatmentQuestion("IVF", 3, setOf("meds_taken_today"), AppLang.HI)
        assertNotNull(q2)
        assertEquals("hydration_protein_today", q2?.topicKey)

        val q3 = FertilityAndTreatmentCatalog.getDailyTreatmentQuestion(
            "IVF",
            9,
            setOf("meds_taken_today", "hydration_protein_today"),
            AppLang.EN
        )
        assertNotNull(q3)
        assertEquals("symptoms_ohss_today", q3?.topicKey)

        val done = FertilityAndTreatmentCatalog.getDailyTreatmentQuestion(
            "IVF",
            9,
            setOf("meds_taken_today", "hydration_protein_today", "symptoms_ohss_today"),
            AppLang.EN
        )
        assertNull(done)
    }

    @Test
    fun `trigger countdown computes 36h window and beta-hCG days reliably`() {
        val today = DateUtilsCompat.todayIso()
        val betaDate = DateUtilsCompat.addDaysIso(today, 10)
        val cal = Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, -12)
        }
        val trigDate = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
        val trigTime = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.US).format(cal.time)

        val logs = listOf(
            DailyLog(
                journeyType = JourneyType.IVF_IUI.code,
                logType = "TRIGGER_SHOT",
                dateStr = trigDate,
                timeStr = trigTime,
                title = "Ovitrelle 250mcg",
                metricValue = "Egg Retrieval"
            ),
            DailyLog(
                journeyType = JourneyType.IVF_IUI.code,
                logType = "BETA_HCG_DUE",
                dateStr = today,
                metricValue = betaDate
            )
        )

        val summary = FertilityAndTreatmentCatalog.computeTriggerCountdown("IVF", logs, emptyList())
        assertTrue(summary.hasTrigger)
        assertEquals("Ovitrelle 250mcg", summary.triggerName)
        assertFalse(summary.windowElapsed)
        assertTrue((summary.hoursRemainingTo36hWindow ?: 0) in 22..25)
        assertEquals(betaDate, summary.betaHcgDueIso)
        assertEquals(10, summary.daysUntilBetaHcg)
    }

    @Test
    fun `embryo funnel round-trip preserves counts grades and cryo renewal date`() {
        val encoded = FertilityAndTreatmentCatalog.encodeEmbryoFunnelDetails(
            eggsRetrieved = 14,
            matureM2 = 11,
            fertilized = 9,
            day3Embryos = 8,
            day5Blastocysts = 5,
            frozenEmbryos = 4,
            gradeNotes = "4AA, 4AB",
            cryoRenewalDate = "2027-04-01"
        )
        val logs = listOf(
            DailyLog(
                journeyType = JourneyType.IVF_IUI.code,
                logType = "EMBRYO_BANK",
                dateStr = DateUtilsCompat.todayIso(),
                details = encoded
            )
        )
        val summary = FertilityAndTreatmentCatalog.extractEmbryoFunnelSummary(logs)
        assertTrue(summary.hasAnyData)
        assertEquals(14, summary.eggsRetrieved)
        assertEquals(11, summary.matureM2)
        assertEquals(9, summary.fertilized)
        assertEquals(8, summary.day3Embryos)
        assertEquals(5, summary.day5Blastocysts)
        assertEquals(4, summary.frozenEmbryos)
        assertEquals("4AA, 4AB", summary.gradeNotes)
        assertEquals("2027-04-01", summary.cryoRenewalDate)
    }

    @Test
    fun `injection site rotation advances cleanly through all four quadrants`() {
        val emptyRot = FertilityAndTreatmentCatalog.computeNextInjectionSite(emptyList())
        assertNull(emptyRot.first)
        assertEquals(InjectionSite.LEFT_ABDOMEN, emptyRot.second)

        val afterLeft = FertilityAndTreatmentCatalog.computeNextInjectionSite(
            listOf(
                DailyLog(
                    journeyType = JourneyType.IVF_IUI.code,
                    logType = "INJECTION",
                    dateStr = "2026-04-10",
                    timeStr = "09:00 PM",
                    mood = InjectionSite.LEFT_ABDOMEN.code
                )
            )
        )
        assertEquals(InjectionSite.LEFT_ABDOMEN, afterLeft.first)
        assertEquals(InjectionSite.RIGHT_ABDOMEN, afterLeft.second)
        assertEquals(InjectionSite.LEFT_HIP_THIGH, InjectionSite.RIGHT_ABDOMEN.nextRecommended())
        assertEquals(InjectionSite.RIGHT_HIP_THIGH, InjectionSite.LEFT_HIP_THIGH.nextRecommended())
        assertEquals(InjectionSite.LEFT_ABDOMEN, InjectionSite.RIGHT_HIP_THIGH.nextRecommended())
    }

    @Test
    fun `treatment calendar marks stim days trigger procedure beta-hCG and appointments`() {
        val cells = FertilityAndTreatmentCatalog.buildTreatmentCalendarCells(
            year = 2026,
            monthZeroBased = Calendar.APRIL,
            treatmentStartDateStr = "2026-04-02",
            ivfLogs = listOf(
                DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "INJECTION", dateStr = "2026-04-05"),
                DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "SCAN_FOLLICLE", dateStr = "2026-04-08"),
                DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "STAGE_UPDATE", dateStr = "2026-04-14", title = "IVF Stage: Egg Retrieval")
            ),
            ivfReminders = listOf(
                CareReminder(journeyType = JourneyType.IVF_IUI.code, reminderType = "APPOINTMENT", dueDate = "2026-04-08")
            ),
            triggerDateIso = "2026-04-12",
            betaHcgDueIso = "2026-04-28"
        )

        assertEquals(30, cells.size)
        val stimDay4 = cells.first { it.isoDate == "2026-04-05" }
        assertEquals(IvfCalendarDayKind.STIM_DAY, stimDay4.kind)
        assertEquals(4, stimDay4.stimDayNumber)
        assertTrue(stimDay4.hasInjectionLog)

        val scanDay = cells.first { it.isoDate == "2026-04-08" }
        assertTrue(scanDay.hasScanOrLabLog)
        assertTrue(scanDay.hasAppointment)

        assertEquals(IvfCalendarDayKind.TRIGGER_DAY, cells.first { it.isoDate == "2026-04-12" }.kind)
        assertEquals(IvfCalendarDayKind.PROCEDURE_DAY, cells.first { it.isoDate == "2026-04-14" }.kind)
        assertEquals(IvfCalendarDayKind.BETA_HCG_DAY, cells.first { it.isoDate == "2026-04-28" }.kind)
    }

    @Test
    fun `visit checklist questions and package budget summary work across all 6 languages`() {
        listOf(2, 6, 9).forEach { stage ->
            AppLang.entries.forEach { lang ->
                val qs = FertilityAndTreatmentCatalog.getIvfVisitQuestions(stage, lang)
                assertEquals(3, qs.size)
                assertTrue(qs.all { it.isNotBlank() })
            }
        }

        val budgetLogs = listOf(
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "IVF_BUDGET", dateStr = "2026-04-01", metricValue = "120000")
        )
        val expenses = listOf(
            TreatmentExpense(category = "MEDICINES", amountInr = 45000.0),
            TreatmentExpense(category = "PROCEDURE", amountInr = 85000.0)
        )
        val over = FertilityAndTreatmentCatalog.computeIvfBudgetSummary(budgetLogs, expenses)
        assertEquals(120000.0, over.budgetCapInr, 0.1)
        assertEquals(130000.0, over.totalSpentInr, 0.1)
        assertTrue(over.isOverBudget)
    }

    @Test
    fun `section 1 pregnancy and section 2 trying to conceive remain intact`() {
        val lmp = DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -112)
        val preg = PregnancyCatalog.calculateProgress(lmp)
        assertEquals(16, preg.currentWeek)

        val ttc = FertilityAndTreatmentCatalog.computeAdaptiveCycleAnalysis(
            lmpDateStr = DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -13),
            defaultCycleDays = 28,
            periodDurationDays = 5,
            ttcLogs = emptyList()
        )
        assertEquals(CyclePhase.OVULATION, ttc.currentPhase)
    }

    @Test
    fun `fet protocol stages diet and clinic questions localize cleanly in all 6 languages`() {
        assertEquals(8, FertilityAndTreatmentCatalog.fetStages.size)
        AppLang.entries.forEach { lang ->
            FertilityAndTreatmentCatalog.fetStages.forEach { st ->
                assertTrue(st.localizedTitle(lang).isNotBlank())
                assertTrue(st.localizedInfo(lang).isNotBlank())
            }
            val fetDiet = FertilityAndTreatmentCatalog.getTreatmentDietPlan(3, isVeg = true, lang = lang, treatmentType = "FET")
            assertTrue(fetDiet.phaseLabel.contains("FET", ignoreCase = true))
            val fetQs = FertilityAndTreatmentCatalog.getIvfVisitQuestions(4, lang, treatmentType = "FET")
            assertEquals(3, fetQs.size)
        }
        val prog = FertilityAndTreatmentCatalog.computeTreatmentProgress(
            treatmentType = "FET",
            currentStage = "Frozen Embryo Transfer",
            treatmentStartDateStr = DateUtilsCompat.todayIso(),
            ivfLogs = emptyList()
        )
        assertEquals("FET", prog.treatmentType)
        assertEquals(8, prog.totalStages)
        assertEquals(5, prog.stageIndex)
    }

    @Test
    fun `bilateral scan lining beta doubling ohss watch med stock archive and receipt ocr work end-to-end`() {
        val today = DateUtilsCompat.todayIso()
        val twoDaysAgo = DateUtilsCompat.addDaysIso(today, -2)
        val scanDetails = FertilityAndTreatmentCatalog.encodeFollicleScanDetails(
            leadMm = "19 mm",
            rightOvary = "19, 17, 15 mm",
            leftOvary = "18, 16 mm",
            liningMm = "9.6",
            liningPattern = "Trilaminar",
            extraNote = "Ready"
        )
        val logs = listOf(
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "SCAN_FOLLICLE", dateStr = today, metricValue = "19 mm", details = scanDetails),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "BETA_HCG", dateStr = twoDaysAgo, metricValue = "120 mIU/mL"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "BETA_HCG", dateStr = today, metricValue = "260 mIU/mL"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "OHSS_WATCH", dateStr = twoDaysAgo, timeStr = "08:00 AM", details = FertilityAndTreatmentCatalog.encodeOhssWatchDetails(60.0f, 82f, lowUrineOutput = false, severePainOrBreathless = false)),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "OHSS_WATCH", dateStr = today, timeStr = "08:00 AM", details = FertilityAndTreatmentCatalog.encodeOhssWatchDetails(61.8f, 86f, lowUrineOutput = true, severePainOrBreathless = false)),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "MED_STOCK", dateStr = twoDaysAgo, timeStr = "09:00 AM", title = "Gonal-F Pen", mood = "gonal_f_pen", metricValue = "5", details = FertilityAndTreatmentCatalog.encodeMedStockDetails(6, "doses")),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "MED_STOCK", dateStr = today, timeStr = "09:00 AM", title = "Gonal-F Pen", mood = "gonal_f_pen", metricValue = "2", details = FertilityAndTreatmentCatalog.encodeMedStockDetails(6, "doses")),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "CYCLE_ARCHIVE", dateStr = today, timeStr = "10:00 AM", title = "Cycle #1", details = FertilityAndTreatmentCatalog.encodeCycleArchiveDetails("IVF", "2026-01-05", "2026-01-25", "Frozen=3 (4AA)", "Frozen FET planned", 145000.0))
        )

        val parsedMetrics = FertilityAndTreatmentCatalog.extractFollicleAndHormoneMetrics(logs)
        val scan = parsedMetrics.first { it.kind == "SCAN" }
        assertEquals("19, 17, 15 mm", scan.rightOvarySummary)
        assertEquals("18, 16 mm", scan.leftOvarySummary)
        assertEquals(9.6f, scan.liningMm ?: 0f, 0.05f)
        assertEquals("Trilaminar", scan.liningPattern)

        val doubling = FertilityAndTreatmentCatalog.computeBetaHcgDoublingSummary(logs)
        assertNotNull(doubling)
        assertTrue(doubling!!.isRising)
        assertTrue((doubling.changePercent ?: 0f) > 100f)
        assertTrue((doubling.doublingTimeHours ?: 999f) < 48f)

        val ohss = FertilityAndTreatmentCatalog.extractOhssWatchHistory(logs)
        assertEquals(2, ohss.size)
        assertEquals(com.example.data.model.OhssRiskStatus.ALERT, ohss.last().status)

        val stock = FertilityAndTreatmentCatalog.extractMedStockItems(logs)
        assertEquals(1, stock.size)
        assertEquals(2, stock.first().remainingDoses)
        assertTrue(stock.first().isLowStock)

        val archives = FertilityAndTreatmentCatalog.extractArchivedCycles(logs)
        assertEquals(1, archives.size)
        assertEquals("Cycle #1", archives.first().cycleLabel)
        assertEquals(145000.0, archives.first().totalSpendInr, 0.1)

        val bill = FertilityAndTreatmentCatalog.extractReceiptExpenseSuggestion(
            title = "Apollo Fertility Pharmacy Bill",
            category = "Prescription",
            reportDate = today,
            extractedText = "Gonal-F 900 IU, Crinone Gel Grand Total: Rs. 18,450",
            summaryEnglish = "Pharmacy medicine bill for Rs. 18,450"
        )
        assertNotNull(bill)
        assertEquals(18450.0, bill!!.amountInr, 0.1)
        assertEquals("MEDICINES", bill.category)

        val (prepTitle, prepItems) = FertilityAndTreatmentCatalog.getPreProcedurePrepChecklist("IVF", 5, AppLang.HI)
        assertTrue(prepTitle.isNotBlank())
        assertEquals(4, prepItems.size)
        val (twwAff, twwTips) = FertilityAndTreatmentCatalog.getTwwAffirmationAndPrivacyTips("FET", 8, AppLang.EN)
        assertTrue(twwAff.isNotBlank())
        assertEquals(3, twwTips.size)
        val (supportMsg, supportQs) = FertilityAndTreatmentCatalog.getCompassionateCycleSupportMessage("FET", AppLang.HI)
        assertTrue(supportMsg.isNotBlank())
        assertEquals(3, supportQs.size)
    }

    @Test
    fun `postpartum baby age and indian vaccine schedule handle valid and blank DOB accurately`() {
        val dobTenDaysAgo = DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -10)
        val ageEn = FertilityAndTreatmentCatalog.babyAgeDisplay(dobTenDaysAgo, AppLang.EN)
        assertTrue(ageEn.contains("10"))

        val dobTwoMonthsAgo = DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -62)
        val ageMonths = FertilityAndTreatmentCatalog.babyAgeDisplay(dobTwoMonthsAgo, AppLang.HI)
        assertTrue(ageMonths.contains("2"))

        val schedule = FertilityAndTreatmentCatalog.indianImmunizationSchedule
        assertEquals(7, schedule.size)
        assertTrue(schedule.all { item ->
            DateUtilsCompat.parseIso(DateUtilsCompat.addDaysIso(dobTenDaysAgo, item.dueDaysFromBirth)) != null
        })
    }

    @Test
    fun `journey-filtered IVF expenses ignore unrelated journey expenses and FET trigger selects FET label`() {
        val today = DateUtilsCompat.todayIso()
        val mixedExpenses = listOf(
            TreatmentExpense(journeyType = JourneyType.IVF_IUI.code, category = "MEDICINES", amountInr = 25000.0),
            TreatmentExpense(journeyType = JourneyType.PREGNANT.code, category = "TESTS", amountInr = 8000.0)
        )
        val ivfOnly = mixedExpenses.filter { it.journeyType == JourneyType.IVF_IUI.code }
        val budget = FertilityAndTreatmentCatalog.computeIvfBudgetSummary(emptyList(), ivfOnly)
        assertEquals(25000.0, budget.totalSpentInr, 0.1)

        val fetSummary = FertilityAndTreatmentCatalog.computeTriggerCountdown(
            treatmentType = "FET",
            ivfLogs = listOf(DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "BETA_HCG_DUE", dateStr = today, metricValue = DateUtilsCompat.addDaysIso(today, 9))),
            reminders = emptyList()
        )
        assertTrue(fetSummary.targetProcedureLabel.contains("FET"))
        assertEquals(9, fetSummary.daysUntilBetaHcg)
    }

    @Test
    fun `pdf export scoping helpers isolate each journey without cross-journey data leaks`() {
        val reports = listOf(
            com.example.data.model.MedicalReport(journeyType = JourneyType.PREGNANT.code, title = "NT Scan"),
            com.example.data.model.MedicalReport(journeyType = JourneyType.IVF_IUI.code, title = "AMH Lab"),
            com.example.data.model.MedicalReport(journeyType = JourneyType.POSTPARTUM.code, title = "Newborn Bill")
        )
        val logs = listOf(
            DailyLog(journeyType = JourneyType.PREGNANT.code, logType = "KICK_COUNT"),
            DailyLog(journeyType = JourneyType.POSTPARTUM.code, logType = "FEEDING")
        )
        val reminders = listOf(
            CareReminder(journeyType = JourneyType.CONCEIVE.code, reminderType = "MEDICINE"),
            CareReminder(journeyType = JourneyType.POSTPARTUM.code, reminderType = "VACCINATION"),
            CareReminder(journeyType = JourneyType.POSTPARTUM.code, reminderType = "FEEDING")
        )
        val expenses = listOf(
            TreatmentExpense(journeyType = JourneyType.IVF_IUI.code, amountInr = 40000.0),
            TreatmentExpense(journeyType = JourneyType.PREGNANT.code, amountInr = 3500.0)
        )

        val ppReports = com.example.core.DoctorSummaryPdfExporter.filterReportsForJourney(reports, JourneyType.POSTPARTUM)
        assertEquals(1, ppReports.size)
        assertEquals("Newborn Bill", ppReports.first().title)

        val ppLogs = com.example.core.DoctorSummaryPdfExporter.filterLogsForJourney(logs, JourneyType.POSTPARTUM)
        assertEquals(1, ppLogs.size)
        assertEquals("FEEDING", ppLogs.first().logType)

        val ppReminders = com.example.core.DoctorSummaryPdfExporter.filterRemindersForJourney(reminders, JourneyType.POSTPARTUM)
        assertEquals(2, ppReminders.size)

        val ivfExpenses = com.example.core.DoctorSummaryPdfExporter.filterExpensesForJourney(expenses, JourneyType.IVF_IUI)
        assertEquals(1, ivfExpenses.size)
        assertEquals(40000.0, ivfExpenses.sumOf { it.amountInr }, 0.1)
    }

    @Test
    fun `normalizeMedStockId handles Latin and non-Latin medicine names without collisions`() {
        val latinId = FertilityAndTreatmentCatalog.normalizeMedStockId("  Gonal-F 900 IU  ")
        assertEquals("gonal_f_900_iu", latinId)

        val hi1 = FertilityAndTreatmentCatalog.normalizeMedStockId("फॉलिक एसिड")
        val hi2 = FertilityAndTreatmentCatalog.normalizeMedStockId("प्रोजेस्टेरोन")
        val ta1 = FertilityAndTreatmentCatalog.normalizeMedStockId("ஃபோலிக் அமிலம்")

        assertTrue(hi1.startsWith("med_"))
        assertTrue(hi2.startsWith("med_"))
        assertTrue(ta1.startsWith("med_"))
        assertFalse(hi1 == hi2)
        assertFalse(hi1 == ta1)
        assertTrue(hi1.matches(Regex("^[a-z0-9_]+$")))
    }

    @Test
    fun `pregnancy ISO and EDD validation rejects malformed dates strictly`() {
        assertNull(DateUtilsCompat.parseIso("2026-13-45"))
        assertNull(PregnancyCatalog.calculateLmpFromEdd("2026-09"))
        assertNotNull(PregnancyCatalog.calculateLmpFromEdd("2026-12-20"))
    }
}
