package com.example.data.repository

import com.example.core.AppSecurityShield
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ReferEarnConfig(
    val enabled: Boolean = false,
    val rewardMode: String = "PER_REFERRAL", // PER_REFERRAL | MILESTONE_DISCOUNT | MILESTONE_FREE_PLAN
    val rewardPerReferralInr: Int = 50,
    val milestoneCount: Int = 5,
    val milestoneBonusInr: Int = 200,
    val milestoneFreePlanId: String = "PREGNANT_CARE",
    val minPlanAmountToEarnInr: Int = 299,
    val minPlanAmountToRedeemInr: Int = 199,
    val maxWalletUsePerOrderInr: Int = 500,
    val friendWelcomeDiscountInr: Int = 50,
    val streakTargetCount: Int = 3,
    val streakBonusInr: Int = 75,
    val eligibleRoles: List<String> = listOf("MOTHER", "HUSBAND", "FAMILY_MEMBER"),
    val requirePaidActivation: Boolean = true,
    val termsTextEn: String = "",
    val termsTextHi: String = ""
) {
    fun rewardSummary(isHindi: Boolean): String = when (rewardMode.uppercase()) {
        "MILESTONE_FREE_PLAN" -> if (isHindi) {
            "$milestoneCount सक्रिय रेफरल पूरे होने पर 1 प्लान बिल्कुल FREE ($milestoneFreePlanId)"
        } else {
            "Complete $milestoneCount active referrals to earn 1 FREE plan ($milestoneFreePlanId)"
        }
        "MILESTONE_DISCOUNT" -> if (isHindi) {
            "$milestoneCount सक्रिय रेफरल पूरे होने पर वॉलेट में ₹$milestoneBonusInr बोनस"
        } else {
            "Complete $milestoneCount active referrals to unlock ₹$milestoneBonusInr wallet bonus"
        }
        else -> if (isHindi) {
            "हर सफल रेफरल पर आपके वॉलेट में ₹$rewardPerReferralInr जुड़ेंगे"
        } else {
            "Earn ₹$rewardPerReferralInr wallet credit for every active paid referral"
        }
    }
}

data class ReferEarnTransaction(
    val id: String = "",
    val type: String = "",
    val amountInr: Int = 0,
    val note: String = "",
    val createdAtIso: String = ""
)

data class ReferEarnBadge(
    val id: String = "WARM_CONNECTOR",
    val titleEn: String = "Warm Connector",
    val titleHi: String = "शुरुआती साथी",
    val nextTarget: Int = 1
) {
    fun label(isHindi: Boolean): String = if (isHindi) titleHi.ifBlank { titleEn } else titleEn.ifBlank { titleHi }
}

data class ReferEarnWallet(
    val code: String = "",
    val balanceInr: Int = 0,
    val totalEarnedInr: Int = 0,
    val totalUsedInr: Int = 0,
    val qualifiedReferrals: Int = 0,
    val freePlanCredits: Int = 0,
    val streakBonusCount: Int = 0,
    val freePlanId: String = "PREGNANT_CARE",
    val transactions: List<ReferEarnTransaction> = emptyList()
)

data class ReferEarnStatus(
    val config: ReferEarnConfig = ReferEarnConfig(),
    val userRole: String = "MOTHER",
    val roleEligible: Boolean = true,
    val shareLink: String = "",
    val badge: ReferEarnBadge = ReferEarnBadge(),
    val wallet: ReferEarnWallet = ReferEarnWallet()
) {
    fun usableWalletForPlan(planAmountInr: Int): Int {
        if (!config.enabled || planAmountInr < config.minPlanAmountToRedeemInr) return 0
        if (wallet.balanceInr <= 0) return 0
        val cap = if (config.maxWalletUsePerOrderInr > 0) config.maxWalletUsePerOrderInr else planAmountInr
        return minOf(wallet.balanceInr, cap, planAmountInr).coerceAtLeast(0)
    }

    fun canRedeemFreePlan(planId: String): Boolean {
        if (!config.enabled || wallet.freePlanCredits <= 0) return false
        val target = wallet.freePlanId.ifBlank { config.milestoneFreePlanId }
        return target.equals("ALL", ignoreCase = true) || target.equals(planId, ignoreCase = true)
    }
}

class ReferEarnRepository {

    suspend fun fetchStatus(baseUrl: String, firebaseIdToken: String): Result<ReferEarnStatus> =
        withContext(Dispatchers.IO) {
            val cleanUrl = baseUrl.trim().trimEnd('/')
            if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
                return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL required."))
            }
            if (firebaseIdToken.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Sign in required for Refer & Earn."))
            }
            return@withContext try {
                val (code, body) = executeHttp("$cleanUrl/api/app/refer-earn/status", "GET", firebaseIdToken, null)
                if (code !in 200..299) {
                    val err = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
                    Result.failure(IllegalStateException(err.ifBlank { "Refer & Earn status error (HTTP $code)" }))
                } else {
                    Result.success(parseStatus(body))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun validateCode(baseUrl: String, firebaseIdToken: String, rawCode: String): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanUrl = baseUrl.trim().trimEnd('/')
            val cleanCode = rawCode.trim().uppercase()
            if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
                return@withContext Result.failure(IllegalArgumentException("Worker HTTPS URL required."))
            }
            val payload = JSONObject().put("code", cleanCode).toString()
            return@withContext try {
                val (code, body) = executeHttp("$cleanUrl/api/app/refer-earn/validate-code", "POST", firebaseIdToken, payload)
                val obj = runCatching { JSONObject(body) }.getOrNull() ?: JSONObject()
                if (code in 200..299 && obj.optBoolean("valid", false)) {
                    Result.success(obj.optString("message", "Referral code verified!"))
                } else {
                    Result.failure(IllegalStateException(obj.optString("message", obj.optString("error", "Invalid referral code."))))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    internal fun parseStatus(json: String): ReferEarnStatus {
        val root = JSONObject(json)
        val cfgObj = root.optJSONObject("config") ?: JSONObject()
        val rolesArr = cfgObj.optJSONArray("eligibleRoles") ?: JSONArray()
        val roles = buildList {
            for (i in 0 until rolesArr.length()) {
                val r = rolesArr.optString(i).trim().uppercase()
                if (r.isNotEmpty()) add(r)
            }
        }.ifEmpty { listOf("MOTHER", "HUSBAND", "FAMILY_MEMBER") }

        val config = ReferEarnConfig(
            enabled = cfgObj.optBoolean("enabled", false),
            rewardMode = cfgObj.optString("rewardMode", "PER_REFERRAL"),
            rewardPerReferralInr = cfgObj.optInt("rewardPerReferralInr", 50),
            milestoneCount = cfgObj.optInt("requiredReferralsForMilestone", cfgObj.optInt("milestoneCount", 5)).coerceAtLeast(1),
            milestoneBonusInr = cfgObj.optInt("milestoneDiscountInr", cfgObj.optInt("milestoneBonusInr", 200)),
            milestoneFreePlanId = cfgObj.optString("freePlanId", cfgObj.optString("milestoneFreePlanId", "PREGNANT_CARE")),
            minPlanAmountToEarnInr = cfgObj.optInt("minPlanAmountToEarnInr", 299),
            minPlanAmountToRedeemInr = cfgObj.optInt("minPlanAmountToRedeemInr", 199),
            maxWalletUsePerOrderInr = cfgObj.optInt("maxWalletUsePerOrderInr", 500),
            friendWelcomeDiscountInr = cfgObj.optInt("friendWelcomeDiscountInr", 0).coerceAtLeast(0),
            streakTargetCount = cfgObj.optInt("streakTargetCount", 0).coerceAtLeast(0),
            streakBonusInr = cfgObj.optInt("streakBonusInr", 0).coerceAtLeast(0),
            eligibleRoles = roles,
            requirePaidActivation = cfgObj.optBoolean("requirePaidActivation", true),
            termsTextEn = cfgObj.optString("termsTextEn", ""),
            termsTextHi = cfgObj.optString("termsTextHi", "")
        )

        val walletObj = root.optJSONObject("wallet") ?: JSONObject()
        val txArr = walletObj.optJSONArray("transactions") ?: JSONArray()
        val txs = buildList {
            for (i in 0 until txArr.length()) {
                val t = txArr.optJSONObject(i) ?: continue
                add(
                    ReferEarnTransaction(
                        id = t.optString("id"),
                        type = t.optString("type"),
                        amountInr = t.optInt("amountInr", 0),
                        note = t.optString("note"),
                        createdAtIso = t.optString("timestamp", t.optString("createdAtIso"))
                    )
                )
            }
        }
        val wallet = ReferEarnWallet(
            code = walletObj.optString("code"),
            balanceInr = walletObj.optInt("walletBalanceInr", walletObj.optInt("balanceInr", 0)).coerceAtLeast(0),
            totalEarnedInr = walletObj.optInt("totalEarnedInr", 0).coerceAtLeast(0),
            totalUsedInr = walletObj.optInt("totalRedeemedInr", walletObj.optInt("totalUsedInr", 0)).coerceAtLeast(0),
            qualifiedReferrals = walletObj.optInt("qualifiedReferrals", 0).coerceAtLeast(0),
            freePlanCredits = walletObj.optInt("freePlanCredits", 0).coerceAtLeast(0),
            streakBonusCount = walletObj.optInt("streakBonusCount", 0).coerceAtLeast(0),
            freePlanId = walletObj.optString("freePlanId", config.milestoneFreePlanId),
            transactions = txs
        )
        val badgeObj = root.optJSONObject("badge")
        val badge = if (badgeObj != null) {
            ReferEarnBadge(
                id = badgeObj.optString("id", "WARM_CONNECTOR"),
                titleEn = badgeObj.optString("titleEn", "Warm Connector"),
                titleHi = badgeObj.optString("titleHi", "शुरुआती साथी"),
                nextTarget = badgeObj.optInt("nextTarget", 1)
            )
        } else {
            ReferEarnBadge()
        }
        return ReferEarnStatus(
            config = config,
            userRole = root.optString("role", root.optString("userRole", "MOTHER")),
            roleEligible = root.optBoolean("eligible", root.optBoolean("roleEligible", true)),
            shareLink = root.optString("shareUrl", root.optString("shareLink")),
            badge = badge,
            wallet = wallet
        )
    }

    private fun executeHttp(
        urlStr: String,
        method: String,
        bearerToken: String,
        jsonBody: String?
    ): Pair<Int, String> {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Authorization", "Bearer $bearerToken")
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            AppSecurityShield.attachIntegrityHeaders(this, method, urlStr, jsonBody)
        }
        try {
            if (jsonBody != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val body = stream?.use { BufferedReader(InputStreamReader(it, Charsets.UTF_8)).readText() }.orEmpty()
            return code to body
        } finally {
            conn.disconnect()
        }
    }
}
