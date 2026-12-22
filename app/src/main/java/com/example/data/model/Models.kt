package com.example.data.model

import androidx.annotation.Keep
import com.example.core.AppLang
import com.example.core.tr
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class JourneyType(
    val code: String,
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String,
    val subtitleHi: String
) {
    PREGNANT(
        code = "PREGNANT",
        titleEn = "I'm Pregnant",
        titleHi = "मैं गर्भवती हूँ",
        subtitleEn = "Week-by-week baby growth, OCR reports, reminders & AI Baby Voice",
        subtitleHi = "सप्ताह-दर-सप्ताह शिशु विकास, रिपोर्ट OCR, रिमाइंडर और AI बेबी वॉयस"
    ),
    CONCEIVE(
        code = "CONCEIVE",
        titleEn = "Trying to Conceive",
        titleHi = "गर्भधारण की कोशिश",
        subtitleEn = "Cycle tracking, estimated fertile window, partner records & reports",
        subtitleHi = "पीरियड ट्रैकर, अनुमानित फर्टाइल विंडो, पार्टनर रिकॉर्ड और रिपोर्ट्स"
    ),
    IVF_IUI(
        code = "IVF_IUI",
        titleEn = "IUI / IVF Treatment",
        titleHi = "IUI / IVF उपचार",
        subtitleEn = "Treatment stages, follicle scans, medicines, appointments & expenses",
        subtitleHi = "ट्रीटमेंट स्टेज, स्कैन रिपोर्ट, दवाइयां, अपॉइंटमेंट और खर्च रिकॉर्ड"
    ),
    POSTPARTUM(
        code = "POSTPARTUM",
        titleEn = "Postpartum Mother",
        titleHi = "प्रसव के बाद (माँ और शिशु)",
        subtitleEn = "Mother recovery, newborn feeding, sleep, growth & vaccination",
        subtitleHi = "माँ की रिकवरी, शिशु की फीडिंग, नींद, ग्रोथ और टीकाकरण"
    );

    fun label(lang: AppLang): String = when (this) {
        PREGNANT -> tr(lang, titleEn, titleHi, "Main Pregnant Hoon", "मी गर्भवती आहे", "আমি গর্ভবতী", "நான் கர்ப்பமாக இருக்கிறேன்")
        CONCEIVE -> tr(lang, titleEn, titleHi, "Conceive Ki Koshish", "गर्भधारणेचा प्रयत्न", "গর্ভধারণের চেষ্টা", "கருத்தரிக்க முயற்சி")
        IVF_IUI -> tr(lang, titleEn, titleHi, "IUI / IVF Treatment", "IUI / IVF उपचार", "IUI / IVF চিকিৎসা", "IUI / IVF சிகிச்சை")
        POSTPARTUM -> tr(lang, titleEn, titleHi, "Delivery Ke Baad (Maa & Baby)", "प्रसूतीनंतर (आई आणि बाळ)", "প্রসবের পর (মা ও শিশু)", "பிரசவத்திற்கு பின் (தாய் & குழந்தை)")
    }

    fun subtitle(lang: AppLang): String = if (lang == AppLang.HI) subtitleHi else subtitleEn

    companion object {
        fun fromCode(code: String?): JourneyType =
            entries.firstOrNull { it.code == code } ?: PREGNANT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val fullName: String = "",
    val spouseName: String = "",
    val mobileNumber: String = "",
    val email: String = "",
    val dateOfBirth: String = "",
    val referralCode: String = "",
    val activeJourney: String = JourneyType.PREGNANT.code,
    val language: String = "en",
    val membershipTier: String = "STANDARD",
    val unlockedJourneys: String = "",
    val activePlanId: String = "",
    val planActivatedAt: String = "",
    val consentAccepted: Boolean = false,
    val aiVoiceConsent: Boolean = false,
    val partnerSharingConsent: Boolean = false,
    val voiceLanguage: String = "hi",
    val voiceStyle: String = "WARM_NURTURING",
    val voicePersona: String = "MIRA_CARE",
    val voiceSpeed: Double = 1.0,
    val voiceScheduleSlot: String = "MORNING",
    val voiceReminderTime: String = "09:00 AM",
    val voiceAssistantEnabled: Boolean = true,
    val babyNickname: String = "",
    val emergencyContact: String = "",
    val onboardingCompleted: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun resolvedMembershipPlan(
        plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog()
    ): PlanCatalogItem? {
        val activeCatalog = plans.ifEmpty { PlanCatalogItem.defaultCatalog() }
        if (activePlanId.isNotBlank()) {
            activeCatalog.firstOrNull { it.id.equals(activePlanId.trim(), ignoreCase = true) }?.let { return it }
            MembershipPlan.fromId(activePlanId.trim())?.let { return PlanCatalogItem.fromPreset(it) }
        }
        val tokens = unlockedJourneys.split(",").map { it.trim().uppercase() }.filter { it.isNotEmpty() }
        if ("ALL" in tokens) {
            return activeCatalog.firstOrNull { it.journeyScope.equals("ALL", ignoreCase = true) }
        }
        val firstToken = tokens.firstOrNull()
        if (!firstToken.isNullOrBlank()) {
            return activeCatalog.firstOrNull { it.journeyScope.equals(firstToken, ignoreCase = true) }
        }
        return null
    }

    fun expiresAtEpochMs(
        plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog()
    ): Long? {
        if (!membershipTier.equals("ACTIVE", ignoreCase = true)) return null
        val activatedMs = parseActivatedEpochMs(planActivatedAt) ?: return null
        val durationDays = (resolvedMembershipPlan(plans)?.durationDays ?: 90).coerceAtLeast(1)
        return activatedMs + durationDays.toLong() * 86_400_000L
    }

    fun isMembershipExpired(
        plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog(),
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val expiresAtMs = expiresAtEpochMs(plans) ?: return false
        return nowMs > expiresAtMs
    }

    fun remainingPlanDays(
        plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog(),
        nowMs: Long = System.currentTimeMillis()
    ): Int? {
        val expiresAtMs = expiresAtEpochMs(plans) ?: return null
        val diffMs = expiresAtMs - nowMs
        return kotlin.math.ceil(diffMs.toDouble() / 86_400_000.0).toInt()
    }

    fun formattedExpiryDateTime(
        plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog(),
        locale: Locale = Locale.getDefault()
    ): String {
        val expiresAtMs = expiresAtEpochMs(plans) ?: return ""
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", locale).apply {
            timeZone = TimeZone.getDefault()
        }
        return fmt.format(java.util.Date(expiresAtMs))
    }

    fun activePlanAccess(
        plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog(),
        requireActiveForFree: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): PlanAccessSpec {
        val isActiveAndValid = membershipTier.equals("ACTIVE", ignoreCase = true) && !isMembershipExpired(plans, nowMs)
        if (isActiveAndValid) {
            return resolvedMembershipPlan(plans)?.access ?: PlanAccessSpec()
        }
        if (requireActiveForFree) {
            return PlanAccessSpec(
                aiVoice = false,
                ocrReports = false,
                reminders = false,
                partnerSharing = false,
                cryGuide = false,
                doctorPdfExport = false,
                unlimitedAiChat = false
            )
        }
        return PlanAccessSpec(
            aiVoice = true,
            ocrReports = true,
            reminders = true,
            partnerSharing = false,
            cryGuide = true,
            doctorPdfExport = true,
            unlimitedAiChat = false
        )
    }

    fun hasJourneyAccess(journey: JourneyType): Boolean =
        hasJourneyAccess(journey, PlanCatalogItem.defaultCatalog(), System.currentTimeMillis())

    fun hasJourneyAccess(
        journey: JourneyType,
        plans: List<PlanCatalogItem>,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!membershipTier.equals("ACTIVE", ignoreCase = true)) return false
        if (isMembershipExpired(plans, nowMs)) return false
        val tokens = unlockedJourneys.split(",")
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        return "ALL" in tokens || journey.code.uppercase() in tokens
    }

    private fun parseActivatedEpochMs(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val normalized = clean.replace(Regex("\\.\\d{1,6}Z$"), "Z")
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (p in patterns) {
            runCatching {
                val fmt = SimpleDateFormat(p, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                    isLenient = false
                }
                fmt.parse(normalized)?.time?.let { return it }
            }
        }
        return null
    }

    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "accountId" to accountId.trim().take(24),
        "fullName" to fullName.trim().ifBlank { "Maa See Care User" }.take(100),
        "spouseName" to spouseName.trim().take(100),
        "mobileNumber" to mobileNumber.trim().take(20),
        "email" to email.trim().take(120),
        "dateOfBirth" to dateOfBirth.trim().take(30),
        "activeJourney" to JourneyType.fromCode(activeJourney).code,
        "language" to AppLang.fromCode(language).code,
        "membershipTier" to if (membershipTier == "ACTIVE") "ACTIVE" else "STANDARD",
        "unlockedJourneys" to unlockedJourneys.trim().take(120),
        "activePlanId" to activePlanId.trim().take(60),
        "planActivatedAt" to planActivatedAt.trim().take(40),
        "consentAccepted" to consentAccepted,
        "aiVoiceConsent" to aiVoiceConsent,
        "partnerSharingConsent" to partnerSharingConsent,
        "voiceLanguage" to voiceLanguage.trim().lowercase().let {
            if (it in listOf("en", "hi", "hinglish", "mr", "bn", "ta")) it else AppLang.fromCode(voiceLanguage).code
        },
        "voiceStyle" to voiceStyle.take(60),
        "voicePersona" to voicePersona.take(60),
        "voiceSpeed" to voiceSpeed.coerceIn(0.5, 2.0),
        "voiceScheduleSlot" to voiceScheduleSlot.take(30),
        "voiceReminderTime" to voiceReminderTime.take(30),
        "voiceAssistantEnabled" to voiceAssistantEnabled,
        "babyNickname" to babyNickname.trim().take(60),
        "emergencyContact" to emergencyContact.trim().take(100),
        "onboardingCompleted" to onboardingCompleted,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class JourneyProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyType: String = JourneyType.PREGNANT.code,
    val status: String = "ACTIVE",
    val doctorName: String = "",
    val hospitalName: String = "",
    val bloodGroup: String = "",
    val medicalConditions: String = "",
    val currentMedicines: String = "",
    val allergies: String = "",
    val notes: String = "",
    // Pregnancy specific
    val lmpDate: String = "",
    val eddDate: String = "",
    val pregnancyType: String = "Single",
    val firstPregnancy: Boolean = true,
    val previousDeliveryInfo: String = "",
    val heightCm: String = "",
    // Trying to Conceive specific
    val cycleLengthDays: Long = 28L,
    val periodDurationDays: Long = 5L,
    val cycleRegular: Boolean = true,
    val tryingDuration: String = "",
    val previousEvaluation: String = "",
    val previousTreatment: String = "",
    val previousSurgeries: String = "",
    val partnerName: String = "",
    val partnerDob: String = "",
    val partnerHistory: String = "",
    val partnerAccessEnabled: Boolean = false,
    // IUI / IVF specific
    val treatmentType: String = "IVF",
    val firstTreatment: Boolean = true,
    val currentStage: String = "Initial Consultation",
    val treatmentStartDate: String = "",
    val previousTreatmentHistory: String = "",
    // Postpartum & Baby specific
    val deliveryDate: String = "",
    val deliveryType: String = "Vaginal",
    val babyDob: String = "",
    val babyBirthWeightKg: String = "",
    val babyCurrentWeightKg: String = "",
    val babyCurrentLengthCm: String = "",
    val babyName: String = "",
    val feedingMethod: String = "Breastfeeding",
    val recoveryNotes: String = "",
    val pediatricianName: String = "",
    val caregiverSharingEnabled: Boolean = false,
    val pregnancyVerifiedByReport: Boolean = false,
    val verifiedReportTitle: String = "",
    val celebratedMilestonesCsv: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "journeyType" to JourneyType.fromCode(journeyType).code,
        "status" to (if (status in listOf("ACTIVE", "ARCHIVED", "COMPLETED")) status else "ACTIVE"),
        "doctorName" to doctorName.trim().take(100).takeIf { it.isNotBlank() },
        "hospitalName" to hospitalName.trim().take(120).takeIf { it.isNotBlank() },
        "bloodGroup" to bloodGroup.trim().take(20).takeIf { it.isNotBlank() },
        "medicalConditions" to medicalConditions.trim().take(500).takeIf { it.isNotBlank() },
        "currentMedicines" to currentMedicines.trim().take(500).takeIf { it.isNotBlank() },
        "allergies" to allergies.trim().take(500).takeIf { it.isNotBlank() },
        "notes" to notes.trim().take(1000).takeIf { it.isNotBlank() },
        "lmpDate" to lmpDate.trim().take(30),
        "eddDate" to eddDate.trim().take(30),
        "pregnancyType" to pregnancyType.trim().take(40),
        "firstPregnancy" to firstPregnancy,
        "previousDeliveryInfo" to previousDeliveryInfo.trim().take(300).takeIf { it.isNotBlank() },
        "heightCm" to heightCm.trim().take(20).takeIf { it.isNotBlank() },
        "cycleLengthDays" to cycleLengthDays.coerceIn(15L, 90L),
        "periodDurationDays" to periodDurationDays.coerceIn(1L, 20L),
        "cycleRegular" to cycleRegular,
        "tryingDuration" to tryingDuration.trim().take(60).takeIf { it.isNotBlank() },
        "previousEvaluation" to previousEvaluation.trim().take(300).takeIf { it.isNotBlank() },
        "previousTreatment" to previousTreatment.trim().take(300).takeIf { it.isNotBlank() },
        "previousSurgeries" to previousSurgeries.trim().take(300).takeIf { it.isNotBlank() },
        "partnerName" to partnerName.trim().take(100).takeIf { it.isNotBlank() },
        "partnerDob" to partnerDob.trim().take(30).takeIf { it.isNotBlank() },
        "partnerHistory" to partnerHistory.trim().take(500).takeIf { it.isNotBlank() },
        "partnerAccessEnabled" to partnerAccessEnabled,
        "treatmentType" to treatmentType.trim().take(30),
        "firstTreatment" to firstTreatment,
        "currentStage" to currentStage.trim().take(80),
        "treatmentStartDate" to treatmentStartDate.trim().take(30).takeIf { it.isNotBlank() },
        "previousTreatmentHistory" to previousTreatmentHistory.trim().take(500).takeIf { it.isNotBlank() },
        "deliveryDate" to deliveryDate.trim().take(30).takeIf { it.isNotBlank() },
        "deliveryType" to deliveryType.trim().take(40),
        "babyDob" to babyDob.trim().take(30).takeIf { it.isNotBlank() },
        "babyBirthWeightKg" to babyBirthWeightKg.trim().take(20).takeIf { it.isNotBlank() },
        "babyCurrentWeightKg" to babyCurrentWeightKg.trim().take(20).takeIf { it.isNotBlank() },
        "babyCurrentLengthCm" to babyCurrentLengthCm.trim().take(20).takeIf { it.isNotBlank() },
        "babyName" to babyName.trim().take(80).takeIf { it.isNotBlank() },
        "feedingMethod" to feedingMethod.trim().take(60),
        "recoveryNotes" to recoveryNotes.trim().take(500).takeIf { it.isNotBlank() },
        "pediatricianName" to pediatricianName.trim().take(100).takeIf { it.isNotBlank() },
        "caregiverSharingEnabled" to caregiverSharingEnabled,
        "pregnancyVerifiedByReport" to pregnancyVerifiedByReport,
        "verifiedReportTitle" to verifiedReportTitle.trim().take(120).takeIf { it.isNotBlank() },
        "celebratedMilestonesCsv" to celebratedMilestonesCsv.trim().take(500).takeIf { it.isNotBlank() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class MedicalReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyType: String = JourneyType.PREGNANT.code,
    val category: String = "Blood Test",
    val title: String = "",
    val patientName: String = "",
    val husbandName: String = "",
    val reportDate: String = "",
    val extractedText: String = "",
    val summaryHindi: String = "",
    val summaryEnglish: String = "",
    val flaggedFindings: String = "",
    val uncertainFields: String = "",
    val sourceLabel: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "journeyType" to JourneyType.fromCode(journeyType).code,
        "category" to category.trim().ifBlank { "Report" }.take(60),
        "title" to title.trim().ifBlank { "Medical Report" }.take(150),
        "patientName" to patientName.trim().take(100),
        "husbandName" to husbandName.trim().take(100),
        "reportDate" to reportDate.trim().take(30),
        "extractedText" to extractedText.trim().take(5000),
        "summaryHindi" to summaryHindi.trim().take(3000),
        "summaryEnglish" to summaryEnglish.trim().take(3000),
        "flaggedFindings" to flaggedFindings.trim().take(1500),
        "uncertainFields" to uncertainFields.trim().take(1000),
        "sourceLabel" to sourceLabel.trim().take(120),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyType: String = JourneyType.PREGNANT.code,
    val logType: String = "AI_CHECKIN",
    val dateStr: String = "",
    val timeStr: String = "",
    val title: String = "",
    val details: String = "",
    val metricValue: String = "",
    val mood: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "journeyType" to JourneyType.fromCode(journeyType).code,
        "logType" to logType.trim().ifBlank { "NOTE" }.take(40),
        "dateStr" to dateStr.trim().take(30),
        "timeStr" to timeStr.trim().take(30),
        "title" to title.trim().ifBlank { "Daily Check-in" }.take(150),
        "details" to details.trim().take(2000),
        "metricValue" to metricValue.trim().take(100),
        "mood" to mood.trim().take(60),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class CareReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyType: String = JourneyType.PREGNANT.code,
    val reminderType: String = "MEDICINE",
    val title: String = "",
    val scheduleText: String = "",
    val dueDate: String = "",
    val notes: String = "",
    val completed: Boolean = false,
    val doctorConfirmed: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "journeyType" to JourneyType.fromCode(journeyType).code,
        "reminderType" to reminderType.trim().ifBlank { "MEDICINE" }.take(40),
        "title" to title.trim().ifBlank { "Reminder" }.take(150),
        "scheduleText" to scheduleText.trim().take(100),
        "dueDate" to dueDate.trim().take(40),
        "notes" to notes.trim().take(500),
        "completed" to completed,
        "doctorConfirmed" to doctorConfirmed,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class TreatmentExpense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyType: String = JourneyType.IVF_IUI.code,
    val category: String = "CONSULTATION",
    val title: String = "",
    val amountInr: Double = 0.0,
    val expenseDate: String = "",
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "journeyType" to JourneyType.fromCode(journeyType).code,
        "category" to category.trim().ifBlank { "OTHER" }.take(40),
        "title" to title.trim().ifBlank { "Expense" }.take(150),
        "amountInr" to amountInr.coerceIn(0.0, 10000000.0),
        "expenseDate" to expenseDate.trim().take(30),
        "notes" to notes.trim().take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class AccessLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorRole: String = "PATIENT",
    val action: String = "",
    val scope: String = "",
    val timestampStr: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "actorRole" to actorRole.trim().ifBlank { "PATIENT" }.take(40),
        "action" to action.trim().ifBlank { "Updated permissions" }.take(150),
        "scope" to scope.trim().take(150),
        "timestampStr" to timestampStr.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

/**
 * Admin-controllable feature toggles so future Admin Dashboard integrations can switch
 * capabilities cleanly without modifying user data.
 */
data class AdminFeatureControls(
    val aiVoiceEnabled: Boolean = true,
    val ocrReportsEnabled: Boolean = true,
    val remindersEnabled: Boolean = true,
    val partnerSharingEnabled: Boolean = true,
    val cryObservationPreviewEnabled: Boolean = true
)
