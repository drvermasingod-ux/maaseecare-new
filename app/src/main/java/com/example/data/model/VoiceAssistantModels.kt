package com.example.data.model

import androidx.annotation.Keep
import com.example.core.AppLang
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class SafetyViolationType(val labelEn: String, val labelHi: String) {
    EMERGENCY_SYMPTOM("Emergency Symptom Escalation", "आपातकालीन लक्षण चेतावनी"),
    FETAL_SEX_DETERMINATION("PCPNDT Fetal Sex Guard", "गर्भस्थ शिशु लिंग निषेध"),
    DIAGNOSIS_ATTEMPT("Automated Diagnosis Blocked", "रोग निदान रोक"),
    PRESCRIPTION_CHANGE("Medicine Prescription/Dose Guard", "दवा या खुराक बदलाव रोक"),
    TREATMENT_PLAN_CHANGE("Treatment Plan Alteration Guard", "उपचार योजना बदलाव रोक"),
    SUCCESS_GUARANTEE("False Outcome Guarantee Guard", "सफलता गारंटी रोक"),
    PARTNER_PRIVACY_BREACH("Partner Consent Privacy Guard", "पार्टनर गोपनीयता सुरक्षा"),
    UNVERIFIED_SAVE_CLAIM("Unverified Save Claim Guard", "बिना पुष्टि सेव दावा रोक")
}

data class InputSafetyAssessment(
    val isEmergency: Boolean = false,
    val matchedEmergencySignals: List<String> = emptyList(),
    val blockedViolations: List<SafetyViolationType> = emptyList(),
    val emergencyGuidanceEn: String = "",
    val emergencyGuidanceHi: String = "",
    val refusalResponseEn: String = "",
    val refusalResponseHi: String = "",
    val clarificationQuestion: String? = null
) {
    val requiresImmediateBlockOrEscalation: Boolean
        get() = isEmergency || blockedViolations.isNotEmpty()
}

data class OutputSafetyResult(
    val sanitizedText: String,
    val violationsBlocked: List<SafetyViolationType> = emptyList(),
    val safetyNoteAppended: Boolean = false
)

enum class MemoryCategory(val code: String) {
    HEALTH_FACT("HEALTH_FACT"),
    PREFERENCE("PREFERENCE"),
    APPOINTMENT_FOLLOWUP("APPOINTMENT_FOLLOWUP"),
    SYMPTOM_HISTORY("SYMPTOM_HISTORY"),
    MEDICINE_NOTE("MEDICINE_NOTE")
}

@Keep
@IgnoreExtraProperties
data class AssistantMemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyType: String = JourneyType.PREGNANT.code,
    val category: String = MemoryCategory.HEALTH_FACT.code,
    val factKey: String = "",
    val factValue: String = "",
    val topicTag: String = "",
    val consented: Boolean = true,
    val source: String = "USER_VOICE_OR_CHAT",
    val createdAtStr: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "journeyType" to JourneyType.fromCode(journeyType).code,
        "category" to category.trim().ifBlank { MemoryCategory.HEALTH_FACT.code }.take(40),
        "factKey" to factKey.trim().ifBlank { "care_note" }.take(100),
        "factValue" to factValue.trim().take(600),
        "topicTag" to topicTag.trim().take(60),
        "consented" to consented,
        "source" to source.trim().ifBlank { "USER_CHAT" }.take(60),
        "createdAtStr" to createdAtStr.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

enum class SummaryPeriodType(val code: String) {
    DAILY("DAILY"),
    WEEKLY("WEEKLY"),
    MONTHLY("MONTHLY")
}

@Keep
@IgnoreExtraProperties
data class HealthSummaryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyType: String = JourneyType.PREGNANT.code,
    val periodType: String = SummaryPeriodType.DAILY.code,
    val periodLabel: String = "",
    val summaryEn: String = "",
    val summaryHi: String = "",
    val highlights: String = "",
    val metricsCount: Int = 0,
    val generatedAtStr: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "journeyType" to JourneyType.fromCode(journeyType).code,
        "periodType" to (if (periodType in listOf("DAILY", "WEEKLY", "MONTHLY")) periodType else "DAILY"),
        "periodLabel" to periodLabel.trim().ifBlank { DateUtilsCompat.todayIso() }.take(80),
        "summaryEn" to summaryEn.trim().take(3000),
        "summaryHi" to summaryHi.trim().take(3000),
        "highlights" to highlights.trim().take(1500),
        "metricsCount" to metricsCount.coerceIn(0, 10000),
        "generatedAtStr" to generatedAtStr.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class PersistedChatTurn(
    @DocumentId val id: String = "",
    val userId: String = "",
    val journeyType: String = JourneyType.PREGNANT.code,
    val role: String = "ASSISTANT",
    val text: String = "",
    val languageCode: String = "en",
    val isScheduledCheckIn: Boolean = false,
    val occurredAtStr: String = "",
    val safetyFlagged: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = linkedMapOf<String, Any?>(
        "userId" to uid,
        "journeyType" to JourneyType.fromCode(journeyType).code,
        "role" to (if (role in listOf("USER", "ASSISTANT", "SYSTEM_ESCALATION")) role else "ASSISTANT"),
        "text" to text.trim().take(4000),
        "languageCode" to languageCode.trim().take(20),
        "isScheduledCheckIn" to isScheduledCheckIn,
        "occurredAtStr" to occurredAtStr.trim().take(40),
        "safetyFlagged" to safetyFlagged,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

enum class RecordActionType(val code: String) {
    MEDICINE_REMINDER("MEDICINE_REMINDER"),
    APPOINTMENT_REMINDER("APPOINTMENT_REMINDER"),
    DAILY_LOG("DAILY_LOG"),
    MEMORY_FACT("MEMORY_FACT"),
    PROFILE_NOTE("PROFILE_NOTE")
}

data class PendingRecordAction(
    val id: String,
    val journeyType: JourneyType,
    val actionType: RecordActionType,
    val title: String,
    val detail: String,
    val scheduleText: String = "",
    val dueDate: String = DateUtilsCompat.todayIso(),
    val topicTag: String = "",
    val proposedByAi: Boolean = true
)

enum class AiModelOption(val modelId: String, val label: String, val supportsLowThinking: Boolean) {
    GEMINI_4_HYDROGEN("gemini-4-hydrogen", "Gemini 4 Hydrogen (Clinical Reasoning)", true),
    GEMINI_3_8_FLASH("gemini-3.8-flash", "Gemini 3.8 Flash (Balanced Multimodal)", true),
    GEMINI_3_5_FLASH_LITE("gemini-3.5-flash-lite", "Gemini 3.5 Flash Lite (Fast & Low Latency)", false);

    companion object {
        fun fromId(id: String?): AiModelOption =
            entries.firstOrNull { it.modelId == id } ?: GEMINI_4_HYDROGEN
    }
}

enum class SafetyStrictness(val code: String, val labelEn: String, val labelHi: String) {
    STRICT_CLINICAL_GUARD("STRICT_CLINICAL_GUARD", "Strict Clinical Guard (Recommended)", "कठोर मेडिकल सुरक्षा (अनुशंसित)"),
    BALANCED_CARE("BALANCED_CARE", "Balanced Guidance + Strict Rules", "संतुलित मार्गदर्शन + सख्त नियम")
}

data class JourneyAssistantConfig(
    val journeyType: String = JourneyType.PREGNANT.code,
    val enabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val ocrEnabled: Boolean = true,
    val remindersEnabled: Boolean = true,
    val languageOverride: String = "USER_CHOICE", // "USER_CHOICE" or AppLang.code
    val personaStyle: String = "WARM_NURTURING",
    val safetyStrictness: String = SafetyStrictness.STRICT_CLINICAL_GUARD.code,
    val requireActiveMembership: Boolean = false
)

data class AdminUsageAnalytics(
    val totalTurnsPregnant: Int = 0,
    val totalTurnsConceive: Int = 0,
    val totalTurnsIvf: Int = 0,
    val totalTurnsPostpartum: Int = 0,
    val ocrReportsAnalyzed: Int = 0,
    val emergencyEscalations: Int = 0,
    val safetyInterceptions: Int = 0,
    val confirmedRecordUpdates: Int = 0,
    val discardedRecordUpdates: Int = 0,
    val memoriesStored: Int = 0,
    val scheduledCheckInsOccurred: Int = 0
) {
    fun turnsFor(journey: JourneyType): Int = when (journey) {
        JourneyType.PREGNANT -> totalTurnsPregnant
        JourneyType.CONCEIVE -> totalTurnsConceive
        JourneyType.IVF_IUI -> totalTurnsIvf
        JourneyType.POSTPARTUM -> totalTurnsPostpartum
    }

    val totalTurnsAllJourneys: Int
        get() = totalTurnsPregnant + totalTurnsConceive + totalTurnsIvf + totalTurnsPostpartum
}

data class AdminAiGovernanceConfig(
    val aiProvider: String = "Firebase AI Logic (Gemini)",
    val primaryModelId: String = AiModelOption.GEMINI_4_HYDROGEN.modelId,
    val fallbackModelId: String = AiModelOption.GEMINI_3_5_FLASH_LITE.modelId,
    val maxMemoryItemsInPrompt: Int = 12,
    val offlineFallbackEnabled: Boolean = true,
    val enforceEncryptedLocalCache: Boolean = true,
    val enforcePartnerConsentGate: Boolean = true,
    val journeyConfigs: Map<String, JourneyAssistantConfig> = JourneyType.entries.associate { jt ->
        jt.code to JourneyAssistantConfig(journeyType = jt.code)
    },
    val analytics: AdminUsageAnalytics = AdminUsageAnalytics()
) {
    fun configFor(journey: JourneyType): JourneyAssistantConfig =
        journeyConfigs[journey.code] ?: JourneyAssistantConfig(journeyType = journey.code)

    fun effectiveVoiceLang(journey: JourneyType, userVoiceLangCode: String, appLang: AppLang): String {
        val override = configFor(journey).languageOverride
        return if (override.isBlank() || override == "USER_CHOICE") {
            userVoiceLangCode.ifBlank { appLang.code }
        } else {
            override
        }
    }

    fun isJourneyAuthorized(
        journey: JourneyType,
        membershipTier: String,
        globalVoiceEnabled: Boolean,
        unlockedJourneysCsv: String = "",
        isMembershipExpired: Boolean = false,
        planAiVoiceAllowed: Boolean = true
    ): Pair<Boolean, String?> {
        if (!globalVoiceEnabled) {
            return false to "AI Voice Assistant is disabled in Admin Feature Controls."
        }
        val jCfg = configFor(journey)
        if (!jCfg.enabled) {
            return false to "${journey.titleEn} AI Assistant is disabled by Admin."
        }
        if (jCfg.requireActiveMembership) {
            if (membershipTier.uppercase() != "ACTIVE" || isMembershipExpired) {
                return false to if (isMembershipExpired) {
                    "Your ${journey.titleEn} plan has expired. Please renew to continue."
                } else {
                    "${journey.titleEn} AI Assistant requires an active ${journey.titleEn} plan."
                }
            }
            val tokens = unlockedJourneysCsv.split(",")
                .map { it.trim().uppercase() }
                .filter { it.isNotEmpty() }
            if (tokens.isNotEmpty() && "ALL" !in tokens && journey.code.uppercase() !in tokens) {
                return false to "${journey.titleEn} is locked. Unlock the ${journey.titleEn} plan or All-4-Journeys Pass."
            }
        }
        if (membershipTier.uppercase() == "ACTIVE" && !isMembershipExpired && !planAiVoiceAllowed) {
            return false to "Your active plan does not include AI Voice Assistant. Upgrade to a plan with AI Voice."
        }
        return true to null
    }
}
