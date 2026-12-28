package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AdminAiGovernanceConfig
import com.example.data.model.AdminFeatureControls
import com.example.data.model.AdminUsageAnalytics
import com.example.data.model.AiModelOption
import com.example.data.model.JourneyAssistantConfig
import com.example.data.model.JourneyType
import com.example.data.model.PaymentGateway
import com.example.data.model.PaymentGatewayConfig
import com.example.data.model.SafetyStrictness
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.maaSeeCarePrefs by preferencesDataStore(name = "maa_see_care_prefs")

class FeaturePreferencesStore(private val context: Context) {

    private object Keys {
        val AI_VOICE = booleanPreferencesKey("admin_ai_voice_enabled")
        val OCR_REPORTS = booleanPreferencesKey("admin_ocr_reports_enabled")
        val REMINDERS = booleanPreferencesKey("admin_reminders_enabled")
        val PARTNER_SHARING = booleanPreferencesKey("admin_partner_sharing_enabled")
        val CRY_PREVIEW = booleanPreferencesKey("admin_cry_preview_enabled")
        val PREFERRED_LANG = stringPreferencesKey("preferred_lang")
        val DIAGNOSTICS_CONSENT = booleanPreferencesKey("error_diagnostics_background_enabled")

        // Advanced AI Governance & Per-Journey Config
        val AI_PROVIDER = stringPreferencesKey("admin_ai_provider")
        val PRIMARY_MODEL = stringPreferencesKey("admin_primary_model_id")
        val FALLBACK_MODEL = stringPreferencesKey("admin_fallback_model_id")
        val MAX_MEMORY_ITEMS = intPreferencesKey("admin_max_memory_items")
        val OFFLINE_FALLBACK = booleanPreferencesKey("admin_offline_fallback")
        val ENCRYPTED_CACHE = booleanPreferencesKey("admin_encrypted_cache")
        val PARTNER_CONSENT_GATE = booleanPreferencesKey("admin_partner_consent_gate")
        val JOURNEY_CONFIGS_JSON = stringPreferencesKey("admin_journey_configs_json")

        // Real Usage & Safety Analytics
        val TURNS_PREGNANT = intPreferencesKey("stat_turns_pregnant")
        val TURNS_CONCEIVE = intPreferencesKey("stat_turns_conceive")
        val TURNS_IVF = intPreferencesKey("stat_turns_ivf")
        val TURNS_POSTPARTUM = intPreferencesKey("stat_turns_postpartum")
        val OCR_COUNT = intPreferencesKey("stat_ocr_count")
        val EMERGENCY_COUNT = intPreferencesKey("stat_emergency_count")
        val SAFETY_INTERCEPT_COUNT = intPreferencesKey("stat_safety_intercepts")
        val CONFIRMED_UPDATES = intPreferencesKey("stat_confirmed_updates")
        val DISCARDED_UPDATES = intPreferencesKey("stat_discarded_updates")
        val MEMORIES_STORED = intPreferencesKey("stat_memories_stored")
        val SCHEDULED_CHECKINS = intPreferencesKey("stat_scheduled_checkins")

        // Multi-Gateway Payment Config (public non-secret config; gateway secrets live in Cloudflare)
        val PAYMENT_WORKER_URL = stringPreferencesKey("pay_cloudflare_worker_url")
        val PAYMENT_ENABLED_GATEWAYS = stringPreferencesKey("pay_enabled_gateways_csv")
        val PAYMENT_PRIMARY_GATEWAY = stringPreferencesKey("pay_primary_gateway")
        val PAYMENT_MERCHANT_NAME = stringPreferencesKey("pay_merchant_display_name")
        val PAYMENT_FALLBACK_UPI_VPA = stringPreferencesKey("pay_fallback_upi_vpa")
        val APP_INSTALL_ID = stringPreferencesKey("app_install_uuid")
        val SEEN_CAMPAIGN_IDS = stringPreferencesKey("seen_campaign_ids_csv")
        val PENDING_REFERRAL_CODE = stringPreferencesKey("pending_referral_code")
        val PENDING_FAMILY_INVITE_CODE = stringPreferencesKey("pending_family_invite_code")
        val PENDING_FAMILY_MEMBER_NAME = stringPreferencesKey("pending_family_member_name")
        val DAILY_AI_DATE = stringPreferencesKey("daily_ai_quota_date")
        val DAILY_AI_COUNT = intPreferencesKey("daily_ai_quota_count")
        val SEEN_COMPANION_ALERTS = stringPreferencesKey("seen_companion_alert_keys")
        val LAST_TRIAL_VOICE_DATE = stringPreferencesKey("last_trial_voice_date")
        val LAST_TRIAL_VOICE_STAGE = intPreferencesKey("last_trial_voice_stage")
        val CELEBRATION_MEMORIES_JSON = stringPreferencesKey("celebration_memories_json")
    }

    val featureControlsFlow: Flow<AdminFeatureControls> = context.maaSeeCarePrefs.data.map { prefs ->
        AdminFeatureControls(
            aiVoiceEnabled = prefs[Keys.AI_VOICE] ?: true,
            ocrReportsEnabled = prefs[Keys.OCR_REPORTS] ?: true,
            remindersEnabled = prefs[Keys.REMINDERS] ?: true,
            partnerSharingEnabled = prefs[Keys.PARTNER_SHARING] ?: true,
            cryObservationPreviewEnabled = prefs[Keys.CRY_PREVIEW] ?: true
        )
    }

    val diagnosticsConsentFlow: Flow<Boolean> = context.maaSeeCarePrefs.data.map { prefs ->
        prefs[Keys.DIAGNOSTICS_CONSENT] ?: true
    }

    suspend fun saveDiagnosticsConsent(allowed: Boolean) {
        context.maaSeeCarePrefs.edit { prefs -> prefs[Keys.DIAGNOSTICS_CONSENT] = allowed }
    }

    val preferredLanguageFlow: Flow<AppLang> = context.maaSeeCarePrefs.data.map { prefs ->
        AppLang.fromCode(prefs[Keys.PREFERRED_LANG])
    }

    val aiGovernanceConfigFlow: Flow<AdminAiGovernanceConfig> = context.maaSeeCarePrefs.data.map { prefs ->
        val journeyMap = parseJourneyConfigs(prefs[Keys.JOURNEY_CONFIGS_JSON])
        val analytics = AdminUsageAnalytics(
            totalTurnsPregnant = prefs[Keys.TURNS_PREGNANT] ?: 0,
            totalTurnsConceive = prefs[Keys.TURNS_CONCEIVE] ?: 0,
            totalTurnsIvf = prefs[Keys.TURNS_IVF] ?: 0,
            totalTurnsPostpartum = prefs[Keys.TURNS_POSTPARTUM] ?: 0,
            ocrReportsAnalyzed = prefs[Keys.OCR_COUNT] ?: 0,
            emergencyEscalations = prefs[Keys.EMERGENCY_COUNT] ?: 0,
            safetyInterceptions = prefs[Keys.SAFETY_INTERCEPT_COUNT] ?: 0,
            confirmedRecordUpdates = prefs[Keys.CONFIRMED_UPDATES] ?: 0,
            discardedRecordUpdates = prefs[Keys.DISCARDED_UPDATES] ?: 0,
            memoriesStored = prefs[Keys.MEMORIES_STORED] ?: 0,
            scheduledCheckInsOccurred = prefs[Keys.SCHEDULED_CHECKINS] ?: 0
        )
        AdminAiGovernanceConfig(
            aiProvider = prefs[Keys.AI_PROVIDER] ?: "Firebase AI Logic (Gemini)",
            primaryModelId = AiModelOption.fromId(prefs[Keys.PRIMARY_MODEL]).modelId,
            fallbackModelId = AiModelOption.fromId(prefs[Keys.FALLBACK_MODEL] ?: AiModelOption.GEMINI_3_5_FLASH_LITE.modelId).modelId,
            maxMemoryItemsInPrompt = (prefs[Keys.MAX_MEMORY_ITEMS] ?: 12).coerceIn(0, 30),
            offlineFallbackEnabled = prefs[Keys.OFFLINE_FALLBACK] ?: true,
            enforceEncryptedLocalCache = prefs[Keys.ENCRYPTED_CACHE] ?: true,
            enforcePartnerConsentGate = prefs[Keys.PARTNER_CONSENT_GATE] ?: true,
            journeyConfigs = journeyMap,
            analytics = analytics
        )
    }

    suspend fun saveFeatureControls(controls: AdminFeatureControls) {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.AI_VOICE] = controls.aiVoiceEnabled
            prefs[Keys.OCR_REPORTS] = controls.ocrReportsEnabled
            prefs[Keys.REMINDERS] = controls.remindersEnabled
            prefs[Keys.PARTNER_SHARING] = controls.partnerSharingEnabled
            prefs[Keys.CRY_PREVIEW] = controls.cryObservationPreviewEnabled
        }
    }

    suspend fun savePreferredLanguage(lang: AppLang) {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.PREFERRED_LANG] = lang.code
        }
    }

    val paymentConfigFlow: Flow<PaymentGatewayConfig> = context.maaSeeCarePrefs.data.map { prefs ->
        val rawCsv = prefs[Keys.PAYMENT_ENABLED_GATEWAYS]
            ?: PaymentGateway.entries.joinToString(",") { it.code }
        val enabled = rawCsv.split(",")
            .mapNotNull { code -> PaymentGateway.entries.firstOrNull { it.code.equals(code.trim(), true) } }
            .toSet()
            .ifEmpty { setOf(PaymentGateway.UPI) }
        val configuredWorker = prefs[Keys.PAYMENT_WORKER_URL].orEmpty().ifBlank {
            com.example.BuildConfig.CLOUDFLARE_WORKER_URL
        }
        PaymentGatewayConfig(
            cloudflareWorkerUrl = configuredWorker,
            enabledGateways = enabled,
            primaryGateway = PaymentGateway.fromCode(prefs[Keys.PAYMENT_PRIMARY_GATEWAY]),
            merchantDisplayName = prefs[Keys.PAYMENT_MERCHANT_NAME].orEmpty().ifBlank { "Maa See Care" },
            fallbackUpiVpa = prefs[Keys.PAYMENT_FALLBACK_UPI_VPA].orEmpty()
        )
    }

    suspend fun savePaymentConfig(config: PaymentGatewayConfig) {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.PAYMENT_WORKER_URL] = config.cloudflareWorkerUrl.trim()
            prefs[Keys.PAYMENT_ENABLED_GATEWAYS] = config.enabledGateways
                .ifEmpty { setOf(PaymentGateway.UPI) }
                .joinToString(",") { it.code }
            prefs[Keys.PAYMENT_PRIMARY_GATEWAY] = config.primaryGateway.code
            prefs[Keys.PAYMENT_MERCHANT_NAME] = config.merchantDisplayName.trim().ifBlank { "Maa See Care" }
            prefs[Keys.PAYMENT_FALLBACK_UPI_VPA] = config.fallbackUpiVpa.trim()
        }
    }

    suspend fun saveAiGovernanceConfig(config: AdminAiGovernanceConfig) {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.AI_PROVIDER] = config.aiProvider
            prefs[Keys.PRIMARY_MODEL] = AiModelOption.fromId(config.primaryModelId).modelId
            prefs[Keys.FALLBACK_MODEL] = AiModelOption.fromId(config.fallbackModelId).modelId
            prefs[Keys.MAX_MEMORY_ITEMS] = config.maxMemoryItemsInPrompt.coerceIn(0, 30)
            prefs[Keys.OFFLINE_FALLBACK] = config.offlineFallbackEnabled
            prefs[Keys.ENCRYPTED_CACHE] = config.enforceEncryptedLocalCache
            prefs[Keys.PARTNER_CONSENT_GATE] = config.enforcePartnerConsentGate
            prefs[Keys.JOURNEY_CONFIGS_JSON] = serializeJourneyConfigs(config.journeyConfigs)
        }
    }

    suspend fun incrementTurn(journey: JourneyType, isScheduledCheckIn: Boolean = false) {
        context.maaSeeCarePrefs.edit { prefs ->
            val key = when (journey) {
                JourneyType.PREGNANT -> Keys.TURNS_PREGNANT
                JourneyType.CONCEIVE -> Keys.TURNS_CONCEIVE
                JourneyType.IVF_IUI -> Keys.TURNS_IVF
                JourneyType.POSTPARTUM -> Keys.TURNS_POSTPARTUM
            }
            prefs[key] = (prefs[key] ?: 0) + 1
            if (isScheduledCheckIn) {
                prefs[Keys.SCHEDULED_CHECKINS] = (prefs[Keys.SCHEDULED_CHECKINS] ?: 0) + 1
            }
        }
    }

    suspend fun incrementOcrAnalyzed() {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.OCR_COUNT] = (prefs[Keys.OCR_COUNT] ?: 0) + 1
        }
    }

    suspend fun incrementSafetyEvent(isEmergency: Boolean, count: Int = 1) {
        context.maaSeeCarePrefs.edit { prefs ->
            if (isEmergency) {
                prefs[Keys.EMERGENCY_COUNT] = (prefs[Keys.EMERGENCY_COUNT] ?: 0) + 1
            }
            prefs[Keys.SAFETY_INTERCEPT_COUNT] = (prefs[Keys.SAFETY_INTERCEPT_COUNT] ?: 0) + count.coerceAtLeast(1)
        }
    }

    suspend fun recordConfirmationOutcome(confirmed: Boolean) {
        context.maaSeeCarePrefs.edit { prefs ->
            if (confirmed) {
                prefs[Keys.CONFIRMED_UPDATES] = (prefs[Keys.CONFIRMED_UPDATES] ?: 0) + 1
            } else {
                prefs[Keys.DISCARDED_UPDATES] = (prefs[Keys.DISCARDED_UPDATES] ?: 0) + 1
            }
        }
    }

    suspend fun incrementMemoryStored() {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.MEMORIES_STORED] = (prefs[Keys.MEMORIES_STORED] ?: 0) + 1
        }
    }

    suspend fun resetAnalytics() {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.TURNS_PREGNANT] = 0
            prefs[Keys.TURNS_CONCEIVE] = 0
            prefs[Keys.TURNS_IVF] = 0
            prefs[Keys.TURNS_POSTPARTUM] = 0
            prefs[Keys.OCR_COUNT] = 0
            prefs[Keys.EMERGENCY_COUNT] = 0
            prefs[Keys.SAFETY_INTERCEPT_COUNT] = 0
            prefs[Keys.CONFIRMED_UPDATES] = 0
            prefs[Keys.DISCARDED_UPDATES] = 0
            prefs[Keys.MEMORIES_STORED] = 0
            prefs[Keys.SCHEDULED_CHECKINS] = 0
        }
    }

    suspend fun getOrCreateInstallId(): String {
        var resolved = ""
        context.maaSeeCarePrefs.edit { prefs ->
            val existing = prefs[Keys.APP_INSTALL_ID]
            if (!existing.isNullOrBlank()) {
                resolved = existing
            } else {
                val created = "apk_${java.util.UUID.randomUUID().toString().replace("-", "").take(16)}"
                prefs[Keys.APP_INSTALL_ID] = created
                resolved = created
            }
        }
        AppSecurityShield.setInstallId(resolved)
        return resolved
    }

    val seenCampaignIdsFlow: Flow<Set<String>> = context.maaSeeCarePrefs.data.map { prefs ->
        prefs[Keys.SEEN_CAMPAIGN_IDS]
            .orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    val pendingReferralCodeFlow: Flow<String> = context.maaSeeCarePrefs.data.map { prefs ->
        prefs[Keys.PENDING_REFERRAL_CODE].orEmpty()
    }

    suspend fun markCampaignSeen(campaignId: String) {
        val clean = campaignId.trim()
        if (clean.isEmpty()) return
        context.maaSeeCarePrefs.edit { prefs ->
            val current = prefs[Keys.SEEN_CAMPAIGN_IDS].orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            current.add(clean)
            prefs[Keys.SEEN_CAMPAIGN_IDS] = current.take(80).joinToString(",")
        }
    }

    suspend fun savePendingReferralCode(code: String) {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.PENDING_REFERRAL_CODE] = code.trim().uppercase()
        }
    }

    val pendingFamilyInviteFlow: Flow<Pair<String, String>> = context.maaSeeCarePrefs.data.map { prefs ->
        prefs[Keys.PENDING_FAMILY_INVITE_CODE].orEmpty() to prefs[Keys.PENDING_FAMILY_MEMBER_NAME].orEmpty()
    }

    suspend fun savePendingFamilyInvite(code: String, memberName: String) {
        val raw = code.trim().uppercase()
        val normalized = if (raw.matches(Regex("^\\d{6}$"))) "MSC-FAM-$raw" else raw
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.PENDING_FAMILY_INVITE_CODE] = normalized
            prefs[Keys.PENDING_FAMILY_MEMBER_NAME] = memberName.trim().take(80)
        }
    }

    suspend fun clearPendingFamilyInvite() {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs.remove(Keys.PENDING_FAMILY_INVITE_CODE)
            prefs.remove(Keys.PENDING_FAMILY_MEMBER_NAME)
        }
    }

    val dailyAiQuotaFlow: Flow<Pair<String, Int>> = context.maaSeeCarePrefs.data.map { prefs ->
        prefs[Keys.DAILY_AI_DATE].orEmpty() to (prefs[Keys.DAILY_AI_COUNT] ?: 0)
    }

    suspend fun incrementDailyAiTurn(todayIso: String): Int {
        var nextCount = 1
        context.maaSeeCarePrefs.edit { prefs ->
            val prevDate = prefs[Keys.DAILY_AI_DATE].orEmpty()
            val prevCount = if (prevDate == todayIso) (prefs[Keys.DAILY_AI_COUNT] ?: 0) else 0
            nextCount = prevCount + 1
            prefs[Keys.DAILY_AI_DATE] = todayIso
            prefs[Keys.DAILY_AI_COUNT] = nextCount
        }
        return nextCount
    }

    val seenCompanionAlertsFlow: Flow<Set<String>> = context.maaSeeCarePrefs.data.map { prefs ->
        prefs[Keys.SEEN_COMPANION_ALERTS]
            .orEmpty()
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    suspend fun markCompanionAlertsSeen(keys: Collection<String>) {
        if (keys.isEmpty()) return
        context.maaSeeCarePrefs.edit { prefs ->
            val existing = prefs[Keys.SEEN_COMPANION_ALERTS]
                .orEmpty()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableList()
            keys.forEach { k ->
                val clean = k.trim()
                if (clean.isNotEmpty() && clean !in existing) {
                    existing.add(0, clean)
                }
            }
            prefs[Keys.SEEN_COMPANION_ALERTS] = existing.take(60).joinToString("|")
        }
    }

    val lastTrialVoiceMarkerFlow: Flow<Pair<String, Int>> = context.maaSeeCarePrefs.data.map { prefs ->
        prefs[Keys.LAST_TRIAL_VOICE_DATE].orEmpty() to (prefs[Keys.LAST_TRIAL_VOICE_STAGE] ?: -1)
    }

    suspend fun markTrialVoiceSpoken(todayIso: String, daysRemaining: Int) {
        context.maaSeeCarePrefs.edit { prefs ->
            prefs[Keys.LAST_TRIAL_VOICE_DATE] = todayIso
            prefs[Keys.LAST_TRIAL_VOICE_STAGE] = daysRemaining
        }
    }

    val celebrationMemoriesFlow: Flow<List<CelebrationMemory>> = context.maaSeeCarePrefs.data.map { prefs ->
        CelebrationScrapbookStore.parseMemories(prefs[Keys.CELEBRATION_MEMORIES_JSON])
    }

    suspend fun saveCelebrationMemory(event: MilestoneCelebrationEvent, dateIso: String) {
        context.maaSeeCarePrefs.edit { prefs ->
            val current = CelebrationScrapbookStore.parseMemories(prefs[Keys.CELEBRATION_MEMORIES_JSON])
            val updated = CelebrationScrapbookStore.upsertMemory(current, event, dateIso)
            prefs[Keys.CELEBRATION_MEMORIES_JSON] = CelebrationScrapbookStore.serializeMemories(updated)
        }
    }

    suspend fun clearAllPreferences() {
        context.maaSeeCarePrefs.edit { it.clear() }
    }

    private fun serializeJourneyConfigs(map: Map<String, JourneyAssistantConfig>): String {
        val root = JSONObject()
        JourneyType.entries.forEach { jt ->
            val c = map[jt.code] ?: JourneyAssistantConfig(journeyType = jt.code)
            root.put(jt.code, JSONObject().apply {
                put("enabled", c.enabled)
                put("voiceEnabled", c.voiceEnabled)
                put("ocrEnabled", c.ocrEnabled)
                put("remindersEnabled", c.remindersEnabled)
                put("languageOverride", c.languageOverride)
                put("personaStyle", c.personaStyle)
                put("safetyStrictness", c.safetyStrictness)
                put("requireActiveMembership", c.requireActiveMembership)
            })
        }
        return root.toString()
    }

    private fun parseJourneyConfigs(rawJson: String?): Map<String, JourneyAssistantConfig> {
        val defaults = JourneyType.entries.associate { jt ->
            jt.code to JourneyAssistantConfig(journeyType = jt.code)
        }.toMutableMap()
        if (rawJson.isNullOrBlank()) return defaults
        return try {
            val root = JSONObject(rawJson)
            JourneyType.entries.forEach { jt ->
                val obj = root.optJSONObject(jt.code)
                if (obj != null) {
                    defaults[jt.code] = JourneyAssistantConfig(
                        journeyType = jt.code,
                        enabled = obj.optBoolean("enabled", true),
                        voiceEnabled = obj.optBoolean("voiceEnabled", true),
                        ocrEnabled = obj.optBoolean("ocrEnabled", true),
                        remindersEnabled = obj.optBoolean("remindersEnabled", true),
                        languageOverride = obj.optString("languageOverride", "USER_CHOICE"),
                        personaStyle = obj.optString("personaStyle", "WARM_NURTURING"),
                        safetyStrictness = obj.optString("safetyStrictness", SafetyStrictness.STRICT_CLINICAL_GUARD.code),
                        requireActiveMembership = obj.optBoolean("requireActiveMembership", false)
                    )
                }
            }
            defaults
        } catch (_: Exception) {
            defaults
        }
    }
}
