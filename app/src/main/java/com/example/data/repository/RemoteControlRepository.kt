package com.example.data.repository

import android.os.Build
import com.example.core.AppSecurityShield
import com.example.core.RemoteFreeTrialConfig
import com.example.core.RemoteTrialStatus
import com.example.data.model.AdminAiGovernanceConfig
import com.example.data.model.AdminFeatureControls
import com.example.data.model.AiModelOption
import com.example.data.model.JourneyAssistantConfig
import com.example.data.model.JourneyType
import com.example.data.model.PaymentGateway
import com.example.data.model.PaymentGatewayConfig
import com.example.data.model.PlanAccessSpec
import com.example.data.model.PlanCatalogItem
import com.example.data.model.SafetyStrictness
import com.example.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class RemoteApkStatus(
    val accessMode: String = "OPEN", // OPEN | MAINTENANCE_LOCK | FORCE_UPDATE
    val maintenanceTitle: String = "",
    val maintenanceMessage: String = "",
    val apkDownloadUrl: String = "",
    val apkDownloadEnabled: Boolean = true,
    val comingSoonMessage: String = "",
    val latestVersionName: String = "1.0.0",
    val latestVersionCode: Int = 1,
    val minSupportedVersionCode: Int = 1,
    val bannerEnabled: Boolean = false,
    val bannerTitle: String = "",
    val bannerSubtitle: String = "",
    val bannerBadge: String = "",
    val bannerAccentHex: String = "#5B46C6"
)

data class ClientMembershipSync(
    val authoritative: Boolean = false,
    val membershipSource: String = "CLIENT",
    val membershipUpdatedAt: String = "",
    val membershipTier: String = "STANDARD",
    val activePlanId: String = "",
    val unlockedJourneys: String = "",
    val planActivatedAt: String = "",
    val expiresAt: String = "",
    val daysRemaining: Int? = null,
    val isExpired: Boolean = false,
    val trialStatus: RemoteTrialStatus? = null
)

data class HeartbeatResult(
    val matchedCampaigns: List<RemoteCampaign> = emptyList(),
    val clientMembership: ClientMembershipSync? = null,
    val trialStatus: RemoteTrialStatus? = null
)

data class AdminStaffSession(
    val token: String = "",
    val email: String = "",
    val fullName: String = "",
    val role: String = "",
    val permissions: Set<String> = emptySet()
)

data class RemoteCampaign(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val ctaLabel: String = "Open Maa See Care",
    val deepLinkTab: String = "HOME",
    val segment: String = "ALL",
    val priority: String = "NORMAL",
    val createdAt: String = ""
)

data class RemoteSecurityStatus(
    val wafMode: String = "BLOCK",
    val enforceApkIntegrity: Boolean = false,
    val turnstileEnabled: Boolean = false,
    val cspStrict: Boolean = true,
    val lastSyncedAtMs: Long = 0L
)

data class RemoteSyncBundle(
    val apkStatus: RemoteApkStatus,
    val featureControls: AdminFeatureControls,
    val aiGovernance: AdminAiGovernanceConfig,
    val paymentGateways: Set<PaymentGateway>,
    val primaryGateway: PaymentGateway,
    val merchantDisplayName: String,
    val fallbackUpiVpa: String,
    val activeCampaigns: List<RemoteCampaign> = emptyList(),
    val securityStatus: RemoteSecurityStatus = RemoteSecurityStatus(),
    val plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog(),
    val freeTrialConfig: RemoteFreeTrialConfig = RemoteFreeTrialConfig()
)

class RemoteControlRepository {

    private fun parseCampaigns(arr: JSONArray?): List<RemoteCampaign> {
        if (arr == null) return emptyList()
        val list = mutableListOf<RemoteCampaign>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").trim()
            val title = o.optString("title").trim()
            val body = o.optString("body").trim()
            if (id.isNotEmpty() && title.isNotEmpty() && body.isNotEmpty()) {
                list.add(
                    RemoteCampaign(
                        id = id,
                        title = title,
                        body = body,
                        ctaLabel = o.optString("ctaLabel", "Open Maa See Care").ifBlank { "Open Maa See Care" },
                        deepLinkTab = o.optString("deepLinkTab", "HOME").uppercase(),
                        segment = o.optString("segment", "ALL").uppercase(),
                        priority = o.optString("priority", "NORMAL").uppercase(),
                        createdAt = o.optString("createdAt", "")
                    )
                )
            }
        }
        return list
    }

    private fun parsePlanCatalog(arr: JSONArray?): List<PlanCatalogItem> {
        if (arr == null || arr.length() == 0) return PlanCatalogItem.defaultCatalog()
        val parsed = mutableListOf<PlanCatalogItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").trim().uppercase()
            val titleEn = o.optString("title").trim()
            if (id.isEmpty() || titleEn.isEmpty()) continue
            val active = o.optBoolean("active", true)
            if (!active) continue
            val accObj = o.optJSONObject("access") ?: JSONObject()
            val hlArr = o.optJSONArray("highlights")
            val highlights = buildList {
                if (hlArr != null) {
                    for (j in 0 until hlArr.length()) {
                        val s = hlArr.optString(j).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }
            val scope = o.optString("journeyScope", "PREGNANT").trim().uppercase()
            val dur = o.optInt("durationDays", 90).coerceAtLeast(1)
            val partnerFlag = accObj.optBoolean("partnerSharing", false)
            val maxShares = o.optInt("maxSharedMembers", if (partnerFlag) 1 else 0).coerceIn(0, 10)
            parsed.add(
                PlanCatalogItem(
                    id = id,
                    titleEn = titleEn,
                    titleHi = o.optString("titleHi", titleEn).ifBlank { titleEn },
                    badgeEn = o.optString("badgeEn", "$scope • $dur Days").ifBlank { "$scope • $dur Days" },
                    amountInr = o.optInt("amountInr", 399).coerceAtLeast(1),
                    durationDays = dur,
                    journeyScope = scope,
                    maxSharedMembers = maxShares,
                    active = true,
                    highlights = highlights,
                    access = PlanAccessSpec(
                        aiVoice = accObj.optBoolean("aiVoice", true),
                        ocrReports = accObj.optBoolean("ocrReports", true),
                        reminders = accObj.optBoolean("reminders", true),
                        partnerSharing = partnerFlag || maxShares > 0,
                        cryGuide = accObj.optBoolean("cryGuide", scope == "POSTPARTUM" || scope == "ALL"),
                        doctorPdfExport = accObj.optBoolean("doctorPdfExport", true),
                        unlimitedAiChat = accObj.optBoolean("unlimitedAiChat", true)
                    )
                )
            )
        }
        return parsed.ifEmpty { PlanCatalogItem.defaultCatalog() }
    }

    suspend fun fetchRemoteConfig(
        baseUrl: String,
        currentGovernance: AdminAiGovernanceConfig,
        currentPaymentConfig: PaymentGatewayConfig
    ): Result<RemoteSyncBundle> = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL is required."))
        }
        var conn: HttpURLConnection? = null
        try {
            val targetUrl = "$cleanUrl/api/app/remote-config"
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                AppSecurityShield.attachIntegrityHeaders(this, "GET", targetUrl, null)
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.let { BufferedReader(InputStreamReader(it)).use { br -> br.readText() } }.orEmpty()
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Remote config failed ($code)"))
            }

            val root = JSONObject(raw)
            val apkJson = root.optJSONObject("apkAccess") ?: JSONObject()
            val bannerJson = root.optJSONObject("uiBanner") ?: JSONObject()
            val featJson = root.optJSONObject("featureControls") ?: JSONObject()
            val govJson = root.optJSONObject("aiGovernance") ?: JSONObject()
            val payJson = root.optJSONObject("paymentConfig") ?: JSONObject()
            val secJson = root.optJSONObject("securityConfig") ?: JSONObject()

            val apkStatus = RemoteApkStatus(
                accessMode = apkJson.optString("accessMode", "OPEN").uppercase(),
                maintenanceTitle = apkJson.optString("maintenanceTitle", "Scheduled Maintenance"),
                maintenanceMessage = apkJson.optString("maintenanceMessage", ""),
                apkDownloadUrl = apkJson.optString("apkDownloadUrl", ""),
                apkDownloadEnabled = apkJson.optBoolean("apkDownloadEnabled", true),
                comingSoonMessage = apkJson.optString("comingSoonMessage", ""),
                latestVersionName = apkJson.optString("latestVersionName", "1.0.0"),
                latestVersionCode = apkJson.optInt("latestVersionCode", 1).coerceAtLeast(1),
                minSupportedVersionCode = apkJson.optInt("minSupportedVersionCode", 1).coerceAtLeast(1),
                bannerEnabled = bannerJson.optBoolean("enabled", false),
                bannerTitle = bannerJson.optString("title", ""),
                bannerSubtitle = bannerJson.optString("subtitle", ""),
                bannerBadge = bannerJson.optString("badge", ""),
                bannerAccentHex = bannerJson.optString("accentHex", "#5B46C6").ifBlank { "#5B46C6" }
            )

            val featureControls = AdminFeatureControls(
                aiVoiceEnabled = featJson.optBoolean("aiVoiceEnabled", true),
                ocrReportsEnabled = featJson.optBoolean("ocrReportsEnabled", true),
                remindersEnabled = featJson.optBoolean("remindersEnabled", true),
                partnerSharingEnabled = featJson.optBoolean("partnerSharingEnabled", true),
                cryObservationPreviewEnabled = featJson.optBoolean("cryObservationPreviewEnabled", true)
            )

            val jConfigsJson = govJson.optJSONObject("journeyConfigs")
            val parsedJourneys = currentGovernance.journeyConfigs.toMutableMap()
            if (jConfigsJson != null) {
                JourneyType.entries.forEach { jt ->
                    val jo = jConfigsJson.optJSONObject(jt.code)
                    if (jo != null) {
                        parsedJourneys[jt.code] = JourneyAssistantConfig(
                            journeyType = jt.code,
                            enabled = jo.optBoolean("enabled", true),
                            voiceEnabled = jo.optBoolean("voiceEnabled", true),
                            ocrEnabled = jo.optBoolean("ocrEnabled", true),
                            remindersEnabled = jo.optBoolean("remindersEnabled", true),
                            languageOverride = jo.optString("languageOverride", "USER_CHOICE"),
                            personaStyle = jo.optString("personaStyle", "WARM_NURTURING"),
                            safetyStrictness = jo.optString("safetyStrictness", SafetyStrictness.STRICT_CLINICAL_GUARD.code),
                            requireActiveMembership = jo.optBoolean("requireActiveMembership", false)
                        )
                    }
                }
            }

            val aiGov = currentGovernance.copy(
                primaryModelId = AiModelOption.fromId(govJson.optString("primaryModelId", currentGovernance.primaryModelId)).modelId,
                fallbackModelId = AiModelOption.fromId(govJson.optString("fallbackModelId", currentGovernance.fallbackModelId)).modelId,
                maxMemoryItemsInPrompt = govJson.optInt("maxMemoryItemsInPrompt", currentGovernance.maxMemoryItemsInPrompt).coerceIn(0, 30),
                offlineFallbackEnabled = govJson.optBoolean("offlineFallbackEnabled", currentGovernance.offlineFallbackEnabled),
                enforceEncryptedLocalCache = govJson.optBoolean("enforceEncryptedLocalCache", currentGovernance.enforceEncryptedLocalCache),
                enforcePartnerConsentGate = govJson.optBoolean("enforcePartnerConsentGate", currentGovernance.enforcePartnerConsentGate),
                journeyConfigs = parsedJourneys
            )

            val gwArr = payJson.optJSONArray("enabledGateways")
            val enabledGws = mutableSetOf<PaymentGateway>()
            if (gwArr != null) {
                for (i in 0 until gwArr.length()) {
                    val codeStr = gwArr.optString(i)
                    PaymentGateway.entries.firstOrNull { it.code.equals(codeStr, true) }?.let { enabledGws.add(it) }
                }
            }
            val finalGws = enabledGws.ifEmpty { currentPaymentConfig.enabledGateways }
            val primaryGw = PaymentGateway.fromCode(payJson.optString("primaryGateway", currentPaymentConfig.primaryGateway.code))
                .let { if (it in finalGws) it else finalGws.first() }

            val activeCampaigns = parseCampaigns(root.optJSONArray("activeCampaigns"))
            val syncedPlans = parsePlanCatalog(root.optJSONArray("plans"))
            val ftJson = root.optJSONObject("freeTrialConfig")
            val freeTrialConfig = if (ftJson != null) {
                val remArr = ftJson.optJSONArray("reminderDaysLeft")
                val remDays = buildList {
                    if (remArr != null) {
                        for (i in 0 until remArr.length()) {
                            val d = remArr.optInt(i, -1)
                            if (d >= 1) add(d)
                        }
                    }
                }.distinct().sortedDescending().ifEmpty { listOf(3, 2, 1) }
                RemoteFreeTrialConfig(
                    enabled = ftJson.optBoolean("enabled", true),
                    durationDays = ftJson.optInt("durationDays", 7).coerceIn(1, 60),
                    reminderDaysLeft = remDays,
                    voicePitchBaby = ftJson.optDouble("voicePitchBaby", 1.25).toFloat().coerceIn(1.0f, 1.5f),
                    allowAutoTrialOnSignup = ftJson.optBoolean("allowAutoTrialOnSignup", true),
                    quietHoursEnabled = ftJson.optBoolean("quietHoursEnabled", true),
                    quietHoursStartHour = ftJson.optInt("quietHoursStartHour", 21).coerceIn(0, 23),
                    quietHoursEndHour = ftJson.optInt("quietHoursEndHour", 8).coerceIn(0, 23),
                    babyReminderTemplateHi = ftJson.optString("babyReminderTemplateHi", RemoteFreeTrialConfig().babyReminderTemplateHi)
                        .ifBlank { RemoteFreeTrialConfig().babyReminderTemplateHi },
                    babyReminderTemplateEn = ftJson.optString("babyReminderTemplateEn", RemoteFreeTrialConfig().babyReminderTemplateEn)
                        .ifBlank { RemoteFreeTrialConfig().babyReminderTemplateEn }
                )
            } else {
                RemoteFreeTrialConfig()
            }
            val securityStatus = RemoteSecurityStatus(
                wafMode = secJson.optString("wafMode", "BLOCK").uppercase(),
                enforceApkIntegrity = secJson.optBoolean("enforceApkIntegrity", false),
                turnstileEnabled = secJson.optBoolean("turnstileEnabled", false),
                cspStrict = secJson.optBoolean("cspStrict", true),
                lastSyncedAtMs = System.currentTimeMillis()
            )

            Result.success(
                RemoteSyncBundle(
                    apkStatus = apkStatus,
                    featureControls = featureControls,
                    aiGovernance = aiGov,
                    paymentGateways = finalGws,
                    primaryGateway = primaryGw,
                    merchantDisplayName = payJson.optString("merchantDisplayName", currentPaymentConfig.merchantDisplayName)
                        .ifBlank { currentPaymentConfig.merchantDisplayName },
                    fallbackUpiVpa = payJson.optString("fallbackUpiVpa", currentPaymentConfig.fallbackUpiVpa),
                    activeCampaigns = activeCampaigns,
                    securityStatus = securityStatus,
                    plans = syncedPlans,
                    freeTrialConfig = freeTrialConfig
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun sendHeartbeat(
        baseUrl: String,
        firebaseIdToken: String?,
        installId: String,
        profile: UserProfile?,
        appVersion: String = "1.0.0",
        referralCode: String = "",
        deviceFingerprintHash: String = ""
    ): Result<HeartbeatResult> = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker URL missing"))
        }
        var conn: HttpURLConnection? = null
        try {
            val body = JSONObject().apply {
                put("installId", installId)
                put("appVersion", appVersion)
                put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
                if (deviceFingerprintHash.isNotBlank()) put("deviceFingerprintHash", deviceFingerprintHash)
                val cleanRef = referralCode.ifBlank { profile?.referralCode.orEmpty() }.trim().uppercase()
                if (cleanRef.isNotEmpty()) put("referralCode", cleanRef)
                if (profile != null) {
                    put("uid", profile.userId)
                    put("accountId", profile.accountId)
                    put("email", profile.email)
                    put("fullName", profile.fullName)
                    put("spouseName", profile.spouseName)
                    put("mobileNumber", profile.mobileNumber)
                    put("activeJourney", profile.activeJourney)
                    put("membershipTier", profile.membershipTier)
                    put("unlockedJourneys", profile.unlockedJourneys)
                    put("activePlanId", profile.activePlanId)
                    put("planActivatedAt", profile.planActivatedAt)
                }
            }.toString()

            val targetUrl = "$cleanUrl/api/app/heartbeat"
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 7000
                readTimeout = 7000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (!firebaseIdToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $firebaseIdToken")
                }
                AppSecurityShield.attachIntegrityHeaders(this, "POST", targetUrl, body)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.let { BufferedReader(InputStreamReader(it)).use { br -> br.readText() } }.orEmpty()
            if (code in 200..299) {
                val root = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                val matched = parseCampaigns(root.optJSONArray("matchedCampaigns"))
                val cmObj = root.optJSONObject("clientMembership")
                val topTrialObj = root.optJSONObject("trialStatus") ?: cmObj?.optJSONObject("trialStatus")
                val parsedTrialStatus = topTrialObj?.let { ts ->
                    RemoteTrialStatus(
                        enabled = ts.optBoolean("enabled", true),
                        active = ts.optBoolean("active", false),
                        isExpired = ts.optBoolean("isExpired", false),
                        totalDays = ts.optInt("totalDays", 7).coerceAtLeast(1),
                        daysRemaining = ts.optInt("daysRemaining", 0).coerceAtLeast(0),
                        trialStartedAt = ts.optString("trialStartedAt", ""),
                        expiresAt = ts.optString("expiresAt", ""),
                        shouldSpeakReminder = ts.optBoolean("shouldSpeakReminder", false),
                        reusedFromPriorTrial = ts.optBoolean("reusedFromPriorTrial", false),
                        abuseGuardReason = ts.optString("abuseGuardReason", "")
                    )
                }
                val clientMembership = cmObj?.let { cm ->
                    ClientMembershipSync(
                        authoritative = cm.optBoolean("authoritative", false),
                        membershipSource = cm.optString("membershipSource", "CLIENT"),
                        membershipUpdatedAt = cm.optString("membershipUpdatedAt", ""),
                        membershipTier = cm.optString("membershipTier", "STANDARD").uppercase(),
                        activePlanId = cm.optString("activePlanId", ""),
                        unlockedJourneys = cm.optString("unlockedJourneys", ""),
                        planActivatedAt = cm.optString("planActivatedAt", ""),
                        expiresAt = cm.optString("expiresAt", ""),
                        daysRemaining = if (cm.isNull("daysRemaining")) null else cm.optInt("daysRemaining"),
                        isExpired = cm.optBoolean("isExpired", false),
                        trialStatus = parsedTrialStatus
                    )
                }
                Result.success(
                    HeartbeatResult(
                        matchedCampaigns = matched,
                        clientMembership = clientMembership,
                        trialStatus = parsedTrialStatus
                    )
                )
            } else {
                Result.failure(IllegalStateException("Heartbeat HTTP $code"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun authenticateAdminStaff(
        baseUrl: String,
        email: String,
        password: String
    ): Result<AdminStaffSession> = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL is not configured."))
        }
        var conn: HttpURLConnection? = null
        try {
            val payload = JSONObject().apply {
                put("email", email.trim().lowercase())
                put("password", password)
            }.toString()
            val targetUrl = "$cleanUrl/api/admin/auth/login"
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                AppSecurityShield.attachIntegrityHeaders(this, "POST", targetUrl, payload)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.let { BufferedReader(InputStreamReader(it)).use { br -> br.readText() } }.orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            if (code !in 200..299 || !json.optBoolean("ok", false)) {
                return@withContext Result.failure(
                    IllegalStateException(json.optString("error", "Admin/Staff login failed ($code)"))
                )
            }
            val token = json.optString("token", "")
            val staffObj = json.optJSONObject("staff") ?: JSONObject()
            val permsArr = staffObj.optJSONArray("permissions")
            val perms = buildSet {
                if (permsArr != null) {
                    for (i in 0 until permsArr.length()) {
                        val p = permsArr.optString(i).trim()
                        if (p.isNotEmpty()) add(p)
                    }
                }
            }
            Result.success(
                AdminStaffSession(
                    token = token,
                    email = staffObj.optString("email", email.trim().lowercase()),
                    fullName = staffObj.optString("fullName", "Clinic Staff"),
                    role = staffObj.optString("role", "SUPPORT_STAFF"),
                    permissions = perms
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun pushApkConfigToAdminPortal(
        baseUrl: String,
        adminToken: String,
        featureControls: AdminFeatureControls,
        aiGovernance: AdminAiGovernanceConfig
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (!cleanUrl.startsWith("https://", ignoreCase = true) || adminToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Authenticated admin session required."))
        }
        var conn: HttpURLConnection? = null
        try {
            val jConfigs = JSONObject().apply {
                JourneyType.entries.forEach { jt ->
                    val cfg = aiGovernance.configFor(jt)
                    put(jt.code, JSONObject().apply {
                        put("enabled", cfg.enabled)
                        put("voiceEnabled", cfg.voiceEnabled)
                        put("ocrEnabled", cfg.ocrEnabled)
                        put("remindersEnabled", cfg.remindersEnabled)
                        put("languageOverride", cfg.languageOverride)
                        put("personaStyle", cfg.personaStyle)
                        put("safetyStrictness", cfg.safetyStrictness)
                        put("requireActiveMembership", cfg.requireActiveMembership)
                    })
                }
            }
            val payload = JSONObject().apply {
                put("featureControls", JSONObject().apply {
                    put("aiVoiceEnabled", featureControls.aiVoiceEnabled)
                    put("ocrReportsEnabled", featureControls.ocrReportsEnabled)
                    put("remindersEnabled", featureControls.remindersEnabled)
                    put("partnerSharingEnabled", featureControls.partnerSharingEnabled)
                    put("cryObservationPreviewEnabled", featureControls.cryObservationPreviewEnabled)
                })
                put("aiGovernance", JSONObject().apply {
                    put("primaryModelId", aiGovernance.primaryModelId)
                    put("fallbackModelId", aiGovernance.fallbackModelId)
                    put("maxMemoryItemsInPrompt", aiGovernance.maxMemoryItemsInPrompt)
                    put("offlineFallbackEnabled", aiGovernance.offlineFallbackEnabled)
                    put("enforceEncryptedLocalCache", aiGovernance.enforceEncryptedLocalCache)
                    put("enforcePartnerConsentGate", aiGovernance.enforcePartnerConsentGate)
                    put("journeyConfigs", jConfigs)
                })
            }.toString()
            val targetUrl = "$cleanUrl/api/admin/apk-config"
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                connectTimeout = 8000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $adminToken")
                AppSecurityShield.attachIntegrityHeaders(this, "PUT", targetUrl, payload)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            val code = conn.responseCode
            if (code in 200..299) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException("Admin sync failed ($code)"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun reportTrialEvent(
        baseUrl: String,
        firebaseIdToken: String?,
        event: String,
        daysLeft: Int? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker URL missing"))
        }
        var conn: HttpURLConnection? = null
        try {
            val payload = JSONObject().apply {
                put("event", event.trim().uppercase())
                if (daysLeft != null) put("daysLeft", daysLeft)
            }.toString()
            val targetUrl = "$cleanUrl/api/app/trial-event"
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = 6000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (!firebaseIdToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $firebaseIdToken")
                }
                AppSecurityShield.attachIntegrityHeaders(this, "POST", targetUrl, payload)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            if (conn.responseCode in 200..299) Result.success(Unit)
            else Result.failure(IllegalStateException("Trial event HTTP ${conn.responseCode}"))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun createPapaPaymentLink(
        baseUrl: String,
        firebaseIdToken: String?,
        planId: String,
        couponCode: String,
        mamaName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker URL missing"))
        }
        var conn: HttpURLConnection? = null
        try {
            val payload = JSONObject().apply {
                put("planId", planId.trim().uppercase())
                if (couponCode.isNotBlank()) put("couponCode", couponCode.trim().uppercase())
                if (mamaName.isNotBlank()) put("mamaName", mamaName.trim().take(50))
            }.toString()
            val targetUrl = "$cleanUrl/api/app/papa-payment-link"
            conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 7000
                readTimeout = 7000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (!firebaseIdToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $firebaseIdToken")
                }
                AppSecurityShield.attachIntegrityHeaders(this, "POST", targetUrl, payload)
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.let { BufferedReader(InputStreamReader(it)).use { br -> br.readText() } }.orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
            val shareUrl = json.optString("shareUrl", "")
            if (code in 200..299 && shareUrl.startsWith("https://", ignoreCase = true)) {
                Result.success(shareUrl)
            } else {
                Result.failure(IllegalStateException(json.optString("error", "Could not create Papa share link ($code)")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}

