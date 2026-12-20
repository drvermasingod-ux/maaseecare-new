package com.example

import com.example.core.AppLang
import com.example.core.ComplianceAndDpdpCatalog
import com.example.core.PolicyDocumentTab
import com.example.data.model.AccessLog
import com.example.data.model.AssistantMemoryItem
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.HealthSummaryRecord
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.SummaryPeriodType
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ComplianceAndDpdpTest {

    @Test
    fun `all policy tabs provide complete bilingual privacy dpdp and medical safety sections`() {
        PolicyDocumentTab.entries.forEach { tab ->
            assertTrue("Tab label EN blank for $tab", tab.label(AppLang.EN).isNotBlank())
            assertTrue("Tab label HI blank for $tab", tab.label(AppLang.HI).isNotBlank())
            val sections = ComplianceAndDpdpCatalog.sectionsFor(tab)
            assertTrue("Sections empty for $tab", sections.isNotEmpty())
            sections.forEach { section ->
                assertTrue(section.title(AppLang.EN).isNotBlank())
                assertTrue(section.title(AppLang.HI).isNotBlank())
                assertTrue(section.bullets(AppLang.EN).isNotEmpty())
                assertTrue(section.bullets(AppLang.HI).isNotEmpty())
            }
        }

        val dpdpTextEn = ComplianceAndDpdpCatalog.sectionsFor(PolicyDocumentTab.DPDP_ACT)
            .joinToString("\n") { it.titleEn + "\n" + it.bulletsEn.joinToString("\n") }
        assertTrue(dpdpTextEn.contains("May 13, 2027"))
        assertTrue(dpdpTextEn.contains("Rule 3"))
        assertTrue(dpdpTextEn.contains("Rule 6"))
        assertTrue(dpdpTextEn.contains("72 hours"))
        assertTrue(dpdpTextEn.contains("Rule 10"))
        assertTrue(dpdpTextEn.contains("90 days"))
        assertTrue(dpdpTextEn.contains("Consent Manager"))
        assertTrue(dpdpTextEn.contains("Data Protection Board of India"))

        val safetyTextEn = ComplianceAndDpdpCatalog.sectionsFor(PolicyDocumentTab.TERMS_AND_SAFETY)
            .joinToString("\n") { it.titleEn + "\n" + it.bulletsEn.joinToString("\n") }
        assertTrue(safetyTextEn.contains("PCPNDT Act"))
        assertTrue(safetyTextEn.contains("108 / 112"))
    }

    @Test
    fun `portable dpdp section 11 json export includes all 4 journeys and safely escapes special characters`() {
        val json = ComplianceAndDpdpCatalog.buildPortableHealthDataJson(
            uid = "uid_mother_001",
            userProfile = UserProfile(
                userId = "uid_mother_001",
                fullName = "Asha \"Care\" Sharma",
                email = "asha@example.com",
                activeJourney = JourneyType.IVF_IUI.code,
                consentAccepted = true,
                aiVoiceConsent = true,
                partnerSharingConsent = false
            ),
            journeyProfiles = listOf(
                JourneyProfile(id = "pregnant_active", journeyType = JourneyType.PREGNANT.code, lmpDate = "2026-01-10"),
                JourneyProfile(id = "conceive_active", journeyType = JourneyType.CONCEIVE.code, cycleLengthDays = 29L),
                JourneyProfile(id = "ivf_iui_active", journeyType = JourneyType.IVF_IUI.code, treatmentType = "IVF"),
                JourneyProfile(id = "postpartum_active", journeyType = JourneyType.POSTPARTUM.code, babyName = "Aarav")
            ),
            reports = listOf(
                MedicalReport(
                    id = "rep_1",
                    journeyType = JourneyType.PREGNANT.code,
                    title = "CBC \\ Hemoglobin",
                    summaryEnglish = "Line1\nLine2 \"verified\""
                )
            ),
            logs = listOf(
                DailyLog(id = "log_1", journeyType = JourneyType.CONCEIVE.code, title = "Cycle Log", details = "Normal")
            ),
            reminders = listOf(
                CareReminder(id = "rem_1", journeyType = JourneyType.POSTPARTUM.code, title = "BCG Vaccine", completed = false)
            ),
            expenses = listOf(
                TreatmentExpense(id = "exp_1", journeyType = JourneyType.IVF_IUI.code, title = "Follicle Scan", amountInr = 1500.0)
            ),
            memories = listOf(
                AssistantMemoryItem(id = "mem_1", journeyType = JourneyType.PREGNANT.code, factKey = "Allergy", factValue = "None", consented = true)
            ),
            healthSummaries = listOf(
                HealthSummaryRecord(id = "sum_1", journeyType = JourneyType.PREGNANT.code, periodType = SummaryPeriodType.WEEKLY.code, summaryEn = "All good")
            ),
            accessLogs = listOf(
                AccessLog(id = "acc_1", actorRole = "PATIENT", action = "Exported JSON", scope = "IVF_IUI")
            ),
            exportedAtIso = "2026-12-11 09:00"
        )

        assertTrue(json.contains("\"dpdpActExportSchema\": \"MaaSeeCare-DPDP-2023-Section11-v1\""))
        assertTrue(json.contains("\"accountUid\": \"uid_mother_001\""))
        assertTrue(json.contains("\"Asha \\\"Care\\\" Sharma\""))
        assertTrue(json.contains("\"CBC \\\\ Hemoglobin\""))
        assertTrue(json.contains("\"Line1\\nLine2 \\\"verified\\\"\""))
        assertTrue(json.contains("\"PREGNANT\""))
        assertTrue(json.contains("\"CONCEIVE\""))
        assertTrue(json.contains("\"IVF_IUI\""))
        assertTrue(json.contains("\"POSTPARTUM\""))
        assertTrue(json.contains("\"amountInr\": 1500.00"))
    }

    @Test
    fun `manifest permissions strings and backup rules satisfy Google Play compliance`() {
        val baseDir = listOf(File("app/src/main"), File("src/main")).firstOrNull { it.exists() }
            ?: return

        val manifest = File(baseDir, "AndroidManifest.xml").readText()
        assertFalse("Prohibited storage permission found", manifest.contains("READ_EXTERNAL_STORAGE"))
        assertFalse("Prohibited storage permission found", manifest.contains("WRITE_EXTERNAL_STORAGE"))
        assertFalse("Prohibited media permission found", manifest.contains("READ_MEDIA_IMAGES"))
        assertFalse("Prohibited media permission found", manifest.contains("READ_MEDIA_VIDEO"))
        assertFalse("Prohibited install packages permission found", manifest.contains("REQUEST_INSTALL_PACKAGES"))

        val strings = File(baseDir, "res/values/strings.xml").readText()
        val match = Regex("<string name=\"app_name\">([^<]+)</string>").find(strings)
        val appName = match?.groupValues?.get(1)?.trim().orEmpty()
        assertTrue("App name must be non-empty", appName.isNotEmpty())
        assertTrue("App name exceeds Play 30-char limit: $appName", appName.length <= 30)

        val backupRules = File(baseDir, "res/xml/backup_rules.xml").readText()
        val extractionRules = File(baseDir, "res/xml/data_extraction_rules.xml").readText()
        assertFalse("backup_rules.xml still contains TODO", backupRules.contains("TODO"))
        assertFalse("data_extraction_rules.xml still contains TODO", extractionRules.contains("TODO"))
        assertTrue("backup_rules.xml must exclude file domain", backupRules.contains("<exclude domain=\"file\""))
        assertTrue("data_extraction_rules.xml must exclude file domain", extractionRules.contains("<exclude domain=\"file\""))
    }
}
