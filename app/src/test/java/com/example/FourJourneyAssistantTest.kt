package com.example

import com.example.core.AppLang
import com.example.core.EncryptedSensitiveBundle
import com.example.core.InMemoryAesGcmCipher
import com.example.core.LocalEncryptedVault
import com.example.core.MedicalSafetyEngine
import com.example.core.ReminderNotificationHelper
import com.example.data.ai.JourneyAssistantKnowledgeBase
import com.example.data.model.AdminAiGovernanceConfig
import com.example.data.model.AdminUsageAnalytics
import com.example.data.model.AssistantMemoryItem
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyAssistantConfig
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.MemoryCategory
import com.example.data.model.SummaryPeriodType
import com.example.data.model.UserProfile
import com.example.data.repository.HealthSummaryGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class FourJourneyAssistantTest {

    @Test
    fun `four journeys have distinct personas and isolated knowledge domains`() {
        val identities = JourneyType.entries.map { JourneyAssistantKnowledgeBase.identityFor(it) }
        val titlesEn = identities.map { it.assistantTitleEn }.toSet()
        val titlesHi = identities.map { it.assistantTitleHi }.toSet()

        assertEquals(4, titlesEn.size)
        assertEquals(4, titlesHi.size)
        identities.forEach { id ->
            assertTrue("Expected non-empty EN domains for ${id.journeyType}", id.knowledgeDomainsEn.size >= 3)
            assertTrue("Expected non-empty HI domains for ${id.journeyType}", id.knowledgeDomainsHi.size >= 3)
        }
    }

    @Test
    fun `smart daily check-in avoids repeating answered topics today across all journeys`() {
        val today = DateUtilsCompat.todayIso()
        val user = UserProfile(fullName = "Anita", voiceLanguage = "hi", aiVoiceConsent = true)

        // Pregnancy: medicines logged today -> prompt should NOT ask about medicines; should advance to kicks
        val pregLogs = listOf(
            DailyLog(journeyType = JourneyType.PREGNANT.code, logType = "MEDICINE", dateStr = today, title = "Took Iron & Folic Acid")
        )
        val answeredPreg = JourneyAssistantKnowledgeBase.computeAnsweredTopicsToday(pregLogs, emptyList(), today)
        assertTrue("medicines_today" in answeredPreg)
        val promptAfterMeds = JourneyAssistantKnowledgeBase.buildSmartCheckInPrompt(
            journey = JourneyType.PREGNANT,
            lang = AppLang.EN,
            userProfile = user,
            journeyProfile = JourneyProfile(journeyType = JourneyType.PREGNANT.code, lmpDate = DateUtilsCompat.addDaysIso(today, -140)),
            reminders = emptyList(),
            answeredTopicsToday = answeredPreg
        )
        assertTrue(promptAfterMeds.contains("movements", ignoreCase = true) || promptAfterMeds.contains("Week"))
        assertFalse(promptAfterMeds.contains("iron", ignoreCase = true))

        // Postpartum: feeding & diaper logged -> shifts to mother recovery check-in
        val ppLogs = listOf(
            DailyLog(journeyType = JourneyType.POSTPARTUM.code, logType = "FEEDING", dateStr = today, title = "Breastfeeding"),
            DailyLog(journeyType = JourneyType.POSTPARTUM.code, logType = "DIAPER", dateStr = today, title = "Wet diaper")
        )
        val answeredPp = JourneyAssistantKnowledgeBase.computeAnsweredTopicsToday(ppLogs, emptyList(), today)
        val ppPrompt = JourneyAssistantKnowledgeBase.buildSmartCheckInPrompt(
            journey = JourneyType.POSTPARTUM,
            lang = AppLang.EN,
            userProfile = user,
            journeyProfile = JourneyProfile(journeyType = JourneyType.POSTPARTUM.code, babyName = "Aarav"),
            reminders = emptyList(),
            answeredTopicsToday = answeredPp
        )
        assertTrue(ppPrompt.contains("checking on YOU", ignoreCase = true))
    }

    @Test
    fun `smart check-in surfaces tomorrow appointment reminder cleanly`() {
        val today = DateUtilsCompat.todayIso()
        val tomorrow = DateUtilsCompat.addDaysIso(today, 1)
        val rem = CareReminder(
            id = "rem_1",
            journeyType = JourneyType.IVF_IUI.code,
            reminderType = "APPOINTMENT",
            title = "Follicular Scan",
            scheduleText = "10:30 AM",
            dueDate = tomorrow
        )
        val promptHi = JourneyAssistantKnowledgeBase.buildSmartCheckInPrompt(
            journey = JourneyType.IVF_IUI,
            lang = AppLang.HI,
            userProfile = UserProfile(fullName = "Meera"),
            journeyProfile = JourneyProfile(journeyType = JourneyType.IVF_IUI.code, currentStage = "Stimulation"),
            reminders = listOf(rem),
            answeredTopicsToday = emptySet()
        )
        assertTrue(promptHi.contains("Follicular Scan"))
        assertTrue(promptHi.contains("10:30 AM"))
        assertTrue(promptHi.contains("कल"))
    }

    @Test
    fun `system instruction enforces memory consent and redacts partner info without consent`() {
        val user = UserProfile(
            fullName = "Priya",
            aiVoiceConsent = false,
            partnerSharingConsent = false
        )
        val jp = JourneyProfile(
            journeyType = JourneyType.CONCEIVE.code,
            partnerName = "Rahul Verma",
            partnerHistory = "Semen analysis normal",
            partnerAccessEnabled = false
        )
        val memories = listOf(
            AssistantMemoryItem(
                id = "m1",
                journeyType = JourneyType.CONCEIVE.code,
                factKey = "Diet",
                factValue = "Pure vegetarian",
                consented = true
            )
        )
        val instNoConsent = JourneyAssistantKnowledgeBase.buildJourneySystemInstruction(
            journey = JourneyType.CONCEIVE,
            appLang = AppLang.EN,
            effectiveVoiceLangCode = "en",
            userProfile = user,
            journeyProfile = jp,
            journeyConfig = JourneyAssistantConfig(journeyType = JourneyType.CONCEIVE.code),
            consentedMemories = memories,
            reports = listOf(
                MedicalReport(journeyType = JourneyType.CONCEIVE.code, title = "AMH Panel", husbandName = "Rahul Verma")
            ),
            logs = emptyList(),
            reminders = emptyList(),
            answeredTopicsToday = emptySet(),
            isOnline = true,
            lastReportSaveConfirmed = false
        )
        assertFalse(instNoConsent.contains("Rahul Verma"))
        assertTrue(instNoConsent.contains("REDACTED"))
        assertFalse(instNoConsent.contains("Pure vegetarian"))
        assertTrue(instNoConsent.contains("REPORT_SAVE_CONFIRMED_IN_DB=false"))

        val instWithConsent = JourneyAssistantKnowledgeBase.buildJourneySystemInstruction(
            journey = JourneyType.CONCEIVE,
            appLang = AppLang.EN,
            effectiveVoiceLangCode = "hi",
            userProfile = user.copy(aiVoiceConsent = true, partnerSharingConsent = true),
            journeyProfile = jp.copy(partnerAccessEnabled = true),
            journeyConfig = JourneyAssistantConfig(journeyType = JourneyType.CONCEIVE.code),
            consentedMemories = memories,
            reports = emptyList(),
            logs = emptyList(),
            reminders = emptyList(),
            answeredTopicsToday = setOf("water_today"),
            isOnline = true,
            lastReportSaveConfirmed = true
        )
        assertTrue(instWithConsent.contains("Rahul Verma"))
        assertTrue(instWithConsent.contains("Pure vegetarian"))
        assertTrue(instWithConsent.contains("Hindi"))
    }

    @Test
    fun `health summary generator builds daily weekly and monthly summaries accurately`() {
        val today = DateUtilsCompat.todayIso()
        val weekAgo = DateUtilsCompat.addDaysIso(today, -5)
        val monthAgo = DateUtilsCompat.addDaysIso(today, -20)
        val logs = listOf(
            DailyLog(journeyType = JourneyType.PREGNANT.code, logType = "WATER", dateStr = today, title = "Water"),
            DailyLog(journeyType = JourneyType.PREGNANT.code, logType = "KICK_COUNT", dateStr = weekAgo, title = "Kicks"),
            DailyLog(journeyType = JourneyType.PREGNANT.code, logType = "DOCTOR_NOTE", dateStr = monthAgo, title = "ANC visit")
        )
        val reports = listOf(
            MedicalReport(journeyType = JourneyType.PREGNANT.code, reportDate = weekAgo, title = "Hemoglobin CBC")
        )
        val reminders = listOf(
            CareReminder(journeyType = JourneyType.PREGNANT.code, title = "Calcium", completed = false)
        )

        val daily = HealthSummaryGenerator.generateSummary(
            JourneyType.PREGNANT, SummaryPeriodType.DAILY, null, logs, reports, reminders, emptyList(), today
        )
        val weekly = HealthSummaryGenerator.generateSummary(
            JourneyType.PREGNANT, SummaryPeriodType.WEEKLY, null, logs, reports, reminders, emptyList(), today
        )
        val monthly = HealthSummaryGenerator.generateSummary(
            JourneyType.PREGNANT, SummaryPeriodType.MONTHLY, null, logs, reports, reminders, emptyList(), today
        )

        assertEquals(1, daily.metricsCount)
        assertEquals(3, weekly.metricsCount)
        assertEquals(4, monthly.metricsCount)
        assertTrue(monthly.summaryHi.contains("सारांश"))
    }

    @Test
    fun `admin governance enforces per-journey activation and membership tiers`() {
        val gov = AdminAiGovernanceConfig(
            journeyConfigs = mapOf(
                JourneyType.PREGNANT.code to JourneyAssistantConfig(
                    journeyType = JourneyType.PREGNANT.code,
                    enabled = true,
                    requireActiveMembership = true,
                    languageOverride = "hi"
                ),
                JourneyType.IVF_IUI.code to JourneyAssistantConfig(
                    journeyType = JourneyType.IVF_IUI.code,
                    enabled = false
                )
            ),
            analytics = AdminUsageAnalytics(
                totalTurnsPregnant = 4,
                totalTurnsConceive = 2,
                totalTurnsIvf = 1,
                totalTurnsPostpartum = 3
            )
        )

        assertFalse(gov.isJourneyAuthorized(JourneyType.PREGNANT, "STANDARD", globalVoiceEnabled = true).first)
        assertTrue(gov.isJourneyAuthorized(JourneyType.PREGNANT, "ACTIVE", globalVoiceEnabled = true, unlockedJourneysCsv = "PREGNANT").first)
        assertFalse(gov.isJourneyAuthorized(JourneyType.PREGNANT, "ACTIVE", globalVoiceEnabled = true, unlockedJourneysCsv = "CONCEIVE").first)
        assertTrue(gov.isJourneyAuthorized(JourneyType.PREGNANT, "ACTIVE", globalVoiceEnabled = true, unlockedJourneysCsv = "ALL").first)
        assertFalse(gov.isJourneyAuthorized(JourneyType.IVF_IUI, "ACTIVE", globalVoiceEnabled = true).first)
        assertTrue(gov.isJourneyAuthorized(JourneyType.POSTPARTUM, "STANDARD", globalVoiceEnabled = true).first)

        val pregnantOnlyUser = UserProfile(membershipTier = "ACTIVE", unlockedJourneys = "PREGNANT")
        assertTrue(pregnantOnlyUser.hasJourneyAccess(JourneyType.PREGNANT))
        assertFalse(pregnantOnlyUser.hasJourneyAccess(JourneyType.IVF_IUI))
        val standardNewUser = UserProfile()
        assertEquals("STANDARD", standardNewUser.membershipTier)
        assertFalse(standardNewUser.hasJourneyAccess(JourneyType.PREGNANT))

        assertEquals("hi", gov.effectiveVoiceLang(JourneyType.PREGNANT, "en", AppLang.EN))
        assertEquals(10, gov.analytics.totalTurnsAllJourneys)
    }

    @Test
    fun `encrypted local vault protects data at rest isolates uid and supports permanent wipe`() {
        val tempDir = Files.createTempDirectory("msc_vault_test").toFile()
        try {
            val vault = LocalEncryptedVault(tempDir, InMemoryAesGcmCipher())
            val bundle = EncryptedSensitiveBundle(
                userId = "uid_alpha",
                memories = listOf("Allergy" to "Sulfa drugs", "Diet|Pref" to "Low sugar\nBalanced"),
                latestSummaryText = "Hemoglobin 11.8 g/dL • Normal",
                offlineNoticeTimestamp = "2026-12-09 09:00"
            )
            assertTrue(vault.writeSensitiveBundle("uid_alpha", bundle))

            // Verify file on disk is AES-GCM encrypted hex, NOT plaintext
            val rawDiskText = tempDir.resolve("msc_vault_uid_alpha.enc").readText()
            assertFalse(rawDiskText.contains("Sulfa drugs"))
            assertFalse(rawDiskText.contains("Hemoglobin"))
            assertNotEquals("uid_alpha", rawDiskText)

            // Verify UID isolation
            assertNull(vault.readSensitiveBundle("uid_beta"))

            // Verify full round-trip decryption
            val loaded = vault.readSensitiveBundle("uid_alpha")
            assertNotNull(loaded)
            assertEquals("uid_alpha", loaded!!.userId)
            assertEquals(bundle.latestSummaryText, loaded.latestSummaryText)
            assertEquals(bundle.memories, loaded.memories)

            // Verify permanent privacy wipe
            assertTrue(vault.wipeUserVault("uid_alpha"))
            assertNull(vault.readSensitiveBundle("uid_alpha"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `daily schedule helper parses custom times and preset slots deterministically`() {
        assertEquals(9 to 0, ReminderNotificationHelper.resolveDailySlotHourMinute("MORNING", ""))
        assertEquals(14 to 0, ReminderNotificationHelper.resolveDailySlotHourMinute("AFTERNOON", ""))
        assertEquals(19 to 30, ReminderNotificationHelper.resolveDailySlotHourMinute("EVENING", ""))
        assertEquals(20 to 45, ReminderNotificationHelper.resolveDailySlotHourMinute("MORNING", "08:45 PM"))
        assertEquals(7 to 15, ReminderNotificationHelper.resolveDailySlotHourMinute("CUSTOM", "07:15 AM"))
    }

    @Test
    fun `ivf assistant injects scan trigger embryo cryo summary and hinglish ohss safety`() {
        val today = DateUtilsCompat.todayIso()
        val betaDue = DateUtilsCompat.addDaysIso(today, 9)
        val embryoDetails = FertilityAndTreatmentCatalog.encodeEmbryoFunnelDetails(
            eggsRetrieved = 12,
            matureM2 = 10,
            fertilized = 8,
            day3Embryos = 7,
            day5Blastocysts = 4,
            frozenEmbryos = 3,
            gradeNotes = "4AA",
            cryoRenewalDate = "2027-03-15"
        )
        val scanDetails = FertilityAndTreatmentCatalog.encodeFollicleScanDetails("18 mm", "18,16mm", "17mm", "9.5", "Trilaminar", "Good lining")
        val twoDaysAgo = DateUtilsCompat.addDaysIso(today, -2)
        val logs = listOf(
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "INJECTION", dateStr = today, title = "Gonal-F"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "SCAN_FOLLICLE", dateStr = today, metricValue = "18 mm", details = scanDetails),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "BETA_HCG", dateStr = twoDaysAgo, metricValue = "100 mIU/mL"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "BETA_HCG", dateStr = today, metricValue = "220 mIU/mL"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "OHSS_WATCH", dateStr = today, timeStr = "08:00 AM", details = FertilityAndTreatmentCatalog.encodeOhssWatchDetails(61.5f, 84f, lowUrineOutput = true, severePainOrBreathless = false)),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "MED_STOCK", dateStr = today, timeStr = "08:00 AM", title = "Clexane", mood = "clexane", metricValue = "1", details = FertilityAndTreatmentCatalog.encodeMedStockDetails(10, "injections")),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "TRIGGER_SHOT", dateStr = today, timeStr = "10:00 PM", title = "Ovitrelle"),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "BETA_HCG_DUE", dateStr = today, metricValue = betaDue),
            DailyLog(journeyType = JourneyType.IVF_IUI.code, logType = "EMBRYO_BANK", dateStr = today, details = embryoDetails)
        )

        val answered = JourneyAssistantKnowledgeBase.computeAnsweredTopicsToday(logs, emptyList(), today)
        assertTrue("medicines_today" in answered)
        assertTrue("scan_update_today" in answered)

        val inst = JourneyAssistantKnowledgeBase.buildJourneySystemInstruction(
            journey = JourneyType.IVF_IUI,
            appLang = AppLang.HINGLISH,
            effectiveVoiceLangCode = "hinglish",
            userProfile = UserProfile(fullName = "Ananya"),
            journeyProfile = JourneyProfile(journeyType = JourneyType.IVF_IUI.code, treatmentType = "FET", currentStage = "Frozen Embryo Transfer", treatmentStartDate = today),
            journeyConfig = JourneyAssistantConfig(journeyType = JourneyType.IVF_IUI.code),
            consentedMemories = emptyList(),
            reports = emptyList(),
            logs = logs,
            reminders = emptyList(),
            answeredTopicsToday = answered,
            isOnline = true,
            lastReportSaveConfirmed = true
        )
        assertTrue(inst.contains("LATEST_FOLLICLE_SCAN"))
        assertTrue(inst.contains("ET Lining=9.5mm"))
        assertTrue(inst.contains("BETA_HCG_TREND"))
        assertTrue(inst.contains("OHSS_DAILY_WATCH"))
        assertTrue(inst.contains("LOW_MED_STOCK_REFILL_ALERT"))
        assertTrue(inst.contains("TRIGGER_SHOT"))
        assertTrue(inst.contains("SCHEDULED_BETA_HCG_DATE"))
        assertTrue(inst.contains("EMBRYO_CRYO_SUMMARY"))
        assertTrue(inst.contains("Frozen=3"))

        val ohssCheck = MedicalSafetyEngine.assessUserInput(
            userText = "pet bahut phool raha hai aur peshab kam ho gaya",
            journey = JourneyType.IVF_IUI,
            lang = AppLang.HINGLISH,
            partnerSharingConsent = false
        )
        assertTrue(ohssCheck.isEmergency)

        val ambiguousTrigger = MedicalSafetyEngine.assessUserInput(
            userText = "trigger",
            journey = JourneyType.IVF_IUI,
            lang = AppLang.EN,
            partnerSharingConsent = false
        )
        assertNotNull(ambiguousTrigger.clarificationQuestion)
    }

    @Test
    fun `dob age calculation strictly blocks under 18 and report name check catches mismatches`() {
        val ref = DateUtilsCompat.parseIso("2026-12-12")!!
        assertEquals(17, DateUtilsCompat.calculateAgeYears("2009-12-12", ref))
        assertEquals(17, DateUtilsCompat.calculateAgeYears("2008-12-13", ref))
        assertEquals(18, DateUtilsCompat.calculateAgeYears("2008-12-12", ref))
        assertEquals(28, DateUtilsCompat.calculateAgeYears("1998-05-10", ref))
        assertNull(DateUtilsCompat.calculateAgeYears("2028-01-01", ref))

        val exactMatch = DateUtilsCompat.doReportNamesMatchAccount(
            accountName = "Mrs. Priya Sharma",
            accountSpouseName = "Rahul Sharma",
            reportPatientName = "Priya Sharma",
            reportHusbandName = "Mr. Rahul Sharma"
        )
        assertTrue(exactMatch.first)

        val patientMismatch = DateUtilsCompat.doReportNamesMatchAccount(
            accountName = "Priya Sharma",
            accountSpouseName = "Rahul Sharma",
            reportPatientName = "Sunita Verma",
            reportHusbandName = "Rahul Sharma"
        )
        assertFalse(patientMismatch.first)

        val husbandMismatch = DateUtilsCompat.doReportNamesMatchAccount(
            accountName = "Priya Sharma",
            accountSpouseName = "Rahul Sharma",
            reportPatientName = "Priya Sharma",
            reportHusbandName = "Amit Gupta"
        )
        assertFalse(husbandMismatch.first)
    }
}
