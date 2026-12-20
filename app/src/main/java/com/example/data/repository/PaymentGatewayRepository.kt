package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.core.AppSecurityShield
import com.example.data.model.MembershipPlan
import com.example.data.model.PaymentBackendHealth
import com.example.data.model.PaymentGateway
import com.example.data.model.PaymentOrderSession
import com.example.data.model.PlanCatalogItem
import com.example.data.model.ReferralValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

class PaymentGatewayRepository {

    fun normalizeWorkerBaseUrl(rawUrl: String): String {
        return rawUrl.trim().trimEnd('/')
    }

    fun buildDirectUpiIntentUri(
        vpa: String,
        merchantName: String,
        orderId: String,
        amountInr: Int,
        note: String
    ): String {
        val cleanVpa = vpa.trim()
        require(cleanVpa.contains("@") && cleanVpa.length >= 5) {
            "Valid Merchant UPI ID (e.g. name@bank) is required for Direct UPI."
        }
        fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
        val amt = String.format(Locale.US, "%.2f", amountInr.toDouble())
        return "upi://pay?pa=${enc(cleanVpa)}&pn=${enc(merchantName.ifBlank { "Maa See Care" })}" +
            "&tr=${enc(orderId)}&tn=${enc(note)}&am=$amt&cu=INR"
    }

    fun launchPaymentUrl(context: Context, targetUrl: String): Result<Unit> {
        return try {
            val uri = Uri.parse(targetUrl.trim())
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = if (targetUrl.startsWith("upi://", ignoreCase = true)) {
                Intent.createChooser(intent, "Pay with UPI App").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                intent
            }
            context.startActivity(chooser)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchBackendCapabilities(baseUrl: String): PaymentBackendHealth = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeWorkerBaseUrl(baseUrl)
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext PaymentBackendHealth(
                ok = false,
                errorMessage = "Cloudflare Worker URL must start with https://"
            )
        }
        try {
            val (code, body) = executeHttp(
                urlStr = "$cleanUrl/health",
                method = "GET",
                bearerToken = null,
                jsonBody = null
            )
            if (code !in 200..299) {
                return@withContext PaymentBackendHealth(
                    ok = false,
                    errorMessage = extractJsonString(body, "error") ?: "Worker returned HTTP $code"
                )
            }
            parseHealthResponse(body)
        } catch (e: Exception) {
            PaymentBackendHealth(ok = false, errorMessage = e.localizedMessage ?: "Network error connecting to Cloudflare Worker")
        }
    }

    suspend fun validateVoucher(
        baseUrl: String,
        firebaseIdToken: String,
        plan: PlanCatalogItem,
        voucherCode: String
    ): Result<com.example.data.model.VoucherValidationResult> = validateVoucherBySpec(
        baseUrl = baseUrl,
        firebaseIdToken = firebaseIdToken,
        planId = plan.id,
        baseAmountInr = plan.amountInr,
        voucherCode = voucherCode
    )

    suspend fun validateVoucher(
        baseUrl: String,
        firebaseIdToken: String,
        plan: MembershipPlan,
        voucherCode: String
    ): Result<com.example.data.model.VoucherValidationResult> = validateVoucherBySpec(
        baseUrl = baseUrl,
        firebaseIdToken = firebaseIdToken,
        planId = plan.id,
        baseAmountInr = plan.amountInr,
        voucherCode = voucherCode
    )

    private suspend fun validateVoucherBySpec(
        baseUrl: String,
        firebaseIdToken: String,
        planId: String,
        baseAmountInr: Int,
        voucherCode: String
    ): Result<com.example.data.model.VoucherValidationResult> = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeWorkerBaseUrl(baseUrl)
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL is required to validate vouchers."))
        }
        val cleanCode = voucherCode.trim().uppercase()
        if (cleanCode.length < 3) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid voucher code."))
        }
        val payload = buildJsonObject(
            "planId" to jsonStr(planId),
            "voucherCode" to jsonStr(cleanCode)
        )
        return@withContext try {
            val (code, body) = executeHttp(
                urlStr = "$cleanUrl/api/payments/validate-voucher",
                method = "POST",
                bearerToken = firebaseIdToken,
                jsonBody = payload
            )
            val valid = extractJsonBoolean(body, "valid") == true
            val alreadyRedeemed = extractJsonBoolean(body, "alreadyRedeemed") == true
            val discountInr = extractJsonInt(body, "discountInr") ?: 0
            val finalAmountInr = extractJsonInt(body, "finalAmountInr") ?: baseAmountInr
            val discountLabel = extractJsonString(body, "discountLabel").orEmpty()
            val message = extractJsonString(body, "message")
                ?: extractJsonString(body, "error")
                ?: if (valid) "Voucher applied." else "Invalid voucher (HTTP $code)"
            val res = com.example.data.model.VoucherValidationResult(
                valid = valid,
                code = cleanCode,
                planId = planId,
                baseAmountInr = extractJsonInt(body, "baseAmountInr") ?: baseAmountInr,
                discountInr = discountInr,
                finalAmountInr = finalAmountInr,
                discountLabel = discountLabel,
                message = message,
                alreadyRedeemed = alreadyRedeemed
            )
            if (code in 200..299 && valid) Result.success(res) else Result.failure(IllegalStateException(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun validateReferral(
        baseUrl: String,
        firebaseIdToken: String,
        plan: PlanCatalogItem,
        referralCode: String
    ): Result<ReferralValidationResult> = validateReferralBySpec(
        baseUrl = baseUrl,
        firebaseIdToken = firebaseIdToken,
        planId = plan.id,
        baseAmountInr = plan.amountInr,
        referralCode = referralCode
    )

    suspend fun validateReferral(
        baseUrl: String,
        firebaseIdToken: String,
        plan: MembershipPlan,
        referralCode: String
    ): Result<ReferralValidationResult> = validateReferralBySpec(
        baseUrl = baseUrl,
        firebaseIdToken = firebaseIdToken,
        planId = plan.id,
        baseAmountInr = plan.amountInr,
        referralCode = referralCode
    )

    private suspend fun validateReferralBySpec(
        baseUrl: String,
        firebaseIdToken: String,
        planId: String,
        baseAmountInr: Int,
        referralCode: String
    ): Result<ReferralValidationResult> = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeWorkerBaseUrl(baseUrl)
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL is required to validate referral codes."))
        }
        val cleanCode = referralCode.trim().uppercase()
        if (cleanCode.length < 3) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid Doctor/Clinic referral code."))
        }
        val payload = buildJsonObject(
            "planId" to jsonStr(planId),
            "referralCode" to jsonStr(cleanCode)
        )
        return@withContext try {
            val (code, body) = executeHttp(
                urlStr = "$cleanUrl/api/payments/validate-referral",
                method = "POST",
                bearerToken = firebaseIdToken,
                jsonBody = payload
            )
            val valid = extractJsonBoolean(body, "valid") == true
            val discountPct = extractJsonInt(body, "discountPercent") ?: 0
            val discountInr = extractJsonInt(body, "discountInr") ?: 0
            val finalAmountInr = extractJsonInt(body, "finalAmountInr") ?: baseAmountInr
            val message = extractJsonString(body, "message")
                ?: extractJsonString(body, "error")
                ?: if (valid) "Referral code applied." else "Invalid referral code (HTTP $code)"
            val res = ReferralValidationResult(
                valid = valid,
                code = cleanCode,
                doctorName = extractJsonString(body, "doctorName").orEmpty(),
                clinicName = extractJsonString(body, "clinicName").orEmpty(),
                discountPercent = discountPct,
                discountInr = discountInr,
                finalAmountInr = finalAmountInr,
                message = message
            )
            if (code in 200..299 && valid) Result.success(res) else Result.failure(IllegalStateException(message))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun redeemFreeVoucher(
        baseUrl: String,
        firebaseIdToken: String,
        plan: PlanCatalogItem,
        voucherCode: String
    ): Result<PaymentOrderSession> = redeemFreeVoucherBySpec(
        baseUrl = baseUrl,
        firebaseIdToken = firebaseIdToken,
        planId = plan.id,
        planTitleEn = plan.titleEn,
        planTitleHi = plan.titleHi,
        journeyScope = plan.journeyScope,
        baseAmountInr = plan.amountInr,
        legacyPlan = plan.toLegacyPlan(),
        voucherCode = voucherCode
    )

    suspend fun redeemFreeVoucher(
        baseUrl: String,
        firebaseIdToken: String,
        plan: MembershipPlan,
        voucherCode: String
    ): Result<PaymentOrderSession> = redeemFreeVoucherBySpec(
        baseUrl = baseUrl,
        firebaseIdToken = firebaseIdToken,
        planId = plan.id,
        planTitleEn = plan.titleEn,
        planTitleHi = plan.titleHi,
        journeyScope = plan.journeyScope,
        baseAmountInr = plan.amountInr,
        legacyPlan = plan,
        voucherCode = voucherCode
    )

    private suspend fun redeemFreeVoucherBySpec(
        baseUrl: String,
        firebaseIdToken: String,
        planId: String,
        planTitleEn: String,
        planTitleHi: String,
        journeyScope: String,
        baseAmountInr: Int,
        legacyPlan: MembershipPlan,
        voucherCode: String
    ): Result<PaymentOrderSession> = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeWorkerBaseUrl(baseUrl)
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL is required."))
        }
        val cleanCode = voucherCode.trim().uppercase()
        val payload = buildJsonObject(
            "planId" to jsonStr(planId),
            "voucherCode" to jsonStr(cleanCode)
        )
        return@withContext try {
            val (code, body) = executeHttp(
                urlStr = "$cleanUrl/api/payments/redeem-voucher",
                method = "POST",
                bearerToken = firebaseIdToken,
                jsonBody = payload
            )
            val paid = extractJsonBoolean(body, "paid") == true
            if (code in 200..299 && paid) {
                Result.success(
                    PaymentOrderSession(
                        gateway = PaymentGateway.YOUPI,
                        plan = legacyPlan,
                        orderId = extractJsonString(body, "orderId").orEmpty(),
                        gatewayOrderId = extractJsonString(body, "orderId").orEmpty(),
                        checkoutUrl = "",
                        upiIntentUri = "",
                        status = extractJsonString(body, "status").orEmpty().ifBlank { "PAID_VOUCHER_100" },
                        baseAmountInr = baseAmountInr,
                        discountInr = extractJsonInt(body, "discountInr") ?: baseAmountInr,
                        finalAmountInr = 0,
                        voucherCode = cleanCode,
                        orderToken = "",
                        customPlanId = extractJsonString(body, "planId").orEmpty().ifBlank { planId },
                        customPlanTitle = planTitleEn,
                        customPlanTitleHi = planTitleHi,
                        customJourneyScope = extractJsonString(body, "unlockedScope").orEmpty().ifBlank { journeyScope }
                    )
                )
            } else {
                val err = extractJsonString(body, "message")
                    ?: extractJsonString(body, "error")
                    ?: "Voucher redemption failed (HTTP $code)"
                Result.failure(IllegalStateException(err))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun redeemWallet(
        baseUrl: String,
        firebaseIdToken: String,
        plan: PlanCatalogItem,
        voucherCode: String = "",
        useFreePlanCredit: Boolean = false
    ): Result<PaymentOrderSession> = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeWorkerBaseUrl(baseUrl)
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL is required."))
        }
        val payload = buildJsonObject(
            "planId" to jsonStr(plan.id),
            "voucherCode" to jsonStr(voucherCode.trim().uppercase()),
            "useFreePlanCredit" to if (useFreePlanCredit) "true" else "false"
        )
        return@withContext try {
            val (code, body) = executeHttp(
                urlStr = "$cleanUrl/api/payments/redeem-wallet",
                method = "POST",
                bearerToken = firebaseIdToken,
                jsonBody = payload
            )
            val paid = extractJsonBoolean(body, "paid") == true
            if (code in 200..299 && paid) {
                Result.success(
                    PaymentOrderSession(
                        gateway = PaymentGateway.YOUPI,
                        plan = plan.toLegacyPlan(),
                        orderId = extractJsonString(body, "orderId").orEmpty(),
                        gatewayOrderId = extractJsonString(body, "orderId").orEmpty(),
                        checkoutUrl = "",
                        upiIntentUri = "",
                        status = extractJsonString(body, "status").orEmpty().ifBlank { "PAID_WALLET" },
                        baseAmountInr = plan.amountInr,
                        discountInr = extractJsonInt(body, "discountInr") ?: 0,
                        finalAmountInr = 0,
                        voucherCode = voucherCode.trim().uppercase(),
                        orderToken = "",
                        customPlanId = extractJsonString(body, "planId").orEmpty().ifBlank { plan.id },
                        customPlanTitle = plan.titleEn,
                        customPlanTitleHi = plan.titleHi,
                        customJourneyScope = extractJsonString(body, "unlockedScope").orEmpty().ifBlank { plan.journeyScope },
                        walletUsedInr = extractJsonInt(body, "walletUsedInr") ?: 0,
                        freePlanRedeemed = useFreePlanCredit
                    )
                )
            } else {
                val err = extractJsonString(body, "message")
                    ?: extractJsonString(body, "error")
                    ?: "Wallet redemption failed (HTTP $code)"
                Result.failure(IllegalStateException(err))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createOrder(
        baseUrl: String,
        firebaseIdToken: String,
        gateway: PaymentGateway,
        plan: PlanCatalogItem,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        voucherCode: String = "",
        referralCode: String = "",
        useWallet: Boolean = false
    ): Result<PaymentOrderSession> = createOrderBySpec(
        baseUrl = baseUrl,
        firebaseIdToken = firebaseIdToken,
        gateway = gateway,
        planId = plan.id,
        planTitleEn = plan.titleEn,
        planTitleHi = plan.titleHi,
        journeyScope = plan.journeyScope,
        baseAmountInr = plan.amountInr,
        legacyPlan = plan.toLegacyPlan(),
        customerName = customerName,
        customerEmail = customerEmail,
        customerPhone = customerPhone,
        voucherCode = voucherCode,
        referralCode = referralCode,
        useWallet = useWallet
    )

    suspend fun createOrder(
        baseUrl: String,
        firebaseIdToken: String,
        gateway: PaymentGateway,
        plan: MembershipPlan,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        voucherCode: String = "",
        referralCode: String = "",
        useWallet: Boolean = false
    ): Result<PaymentOrderSession> = createOrderBySpec(
        baseUrl = baseUrl,
        firebaseIdToken = firebaseIdToken,
        gateway = gateway,
        planId = plan.id,
        planTitleEn = plan.titleEn,
        planTitleHi = plan.titleHi,
        journeyScope = plan.journeyScope,
        baseAmountInr = plan.amountInr,
        legacyPlan = plan,
        customerName = customerName,
        customerEmail = customerEmail,
        customerPhone = customerPhone,
        voucherCode = voucherCode,
        referralCode = referralCode,
        useWallet = useWallet
    )

    private suspend fun createOrderBySpec(
        baseUrl: String,
        firebaseIdToken: String,
        gateway: PaymentGateway,
        planId: String,
        planTitleEn: String,
        planTitleHi: String,
        journeyScope: String,
        baseAmountInr: Int,
        legacyPlan: MembershipPlan,
        customerName: String,
        customerEmail: String,
        customerPhone: String,
        voucherCode: String = "",
        referralCode: String = "",
        useWallet: Boolean = false
    ): Result<PaymentOrderSession> = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeWorkerBaseUrl(baseUrl)
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL is not configured."))
        }
        val payload = buildJsonObject(
            "gateway" to jsonStr(gateway.code),
            "planId" to jsonStr(planId),
            "customerName" to jsonStr(customerName),
            "customerEmail" to jsonStr(customerEmail),
            "customerPhone" to jsonStr(customerPhone),
            "voucherCode" to jsonStr(voucherCode.trim().uppercase()),
            "referralCode" to jsonStr(referralCode.trim().uppercase()),
            "useWallet" to if (useWallet) "true" else "false"
        )
        return@withContext try {
            val (code, body) = executeHttp(
                urlStr = "$cleanUrl/api/payments/create-order",
                method = "POST",
                bearerToken = firebaseIdToken,
                jsonBody = payload
            )
            if (code !in 200..299) {
                val err = extractJsonString(body, "error") ?: "Order creation failed (HTTP $code)"
                Result.failure(IllegalStateException(err))
            } else {
                Result.success(
                    parseOrderResponse(body, gateway, legacyPlan).copy(
                        customPlanId = extractJsonString(body, "planId").orEmpty().ifBlank { planId },
                        customPlanTitle = planTitleEn,
                        customPlanTitleHi = planTitleHi,
                        customJourneyScope = extractJsonString(body, "journeyScope").orEmpty().ifBlank { journeyScope },
                        baseAmountInr = extractJsonInt(body, "baseAmountInr") ?: baseAmountInr,
                        finalAmountInr = extractJsonInt(body, "finalAmountInr") ?: baseAmountInr,
                        walletUsedInr = extractJsonInt(body, "walletUsedInr") ?: 0
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyOrder(
        baseUrl: String,
        firebaseIdToken: String,
        session: PaymentOrderSession,
        utrNumber: String = ""
    ): Result<Pair<Boolean, String>> = withContext(Dispatchers.IO) {
        val cleanUrl = normalizeWorkerBaseUrl(baseUrl)
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL is not configured."))
        }
        val payload = buildJsonObject(
            "gateway" to jsonStr(session.gateway.code),
            "orderId" to jsonStr(session.orderId),
            "gatewayOrderId" to jsonStr(session.gatewayOrderId),
            "utrNumber" to jsonStr(utrNumber.trim()),
            "orderToken" to jsonStr(session.orderToken)
        )
        return@withContext try {
            val (code, body) = executeHttp(
                urlStr = "$cleanUrl/api/payments/verify-order",
                method = "POST",
                bearerToken = firebaseIdToken,
                jsonBody = payload
            )
            if (code !in 200..299) {
                val err = extractJsonString(body, "error")
                    ?: extractJsonString(body, "message")
                    ?: "Payment verification failed (HTTP $code)"
                Result.failure(IllegalStateException(err))
            } else {
                val paid = extractJsonBoolean(body, "paid") == true
                val message = extractJsonString(body, "message")
                    ?: if (paid) "Payment verified." else "Payment still pending."
                Result.success(paid to message)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseHealthResponse(body: String): PaymentBackendHealth {
        val ok = extractJsonBoolean(body, "ok") == true
        val service = extractJsonString(body, "service").orEmpty()
        val enabledRaw = extractJsonArrayStrings(body, "enabledGateways")
        val enabled = enabledRaw.map { PaymentGateway.fromCode(it) }.distinct()
        val configuredSection = extractJsonObjectBlock(body, "configured").orEmpty()
        val configMap = PaymentGateway.entries.associateWith { gw ->
            extractJsonBoolean(configuredSection, gw.code) == true
        }
        return PaymentBackendHealth(
            ok = ok,
            service = service,
            enabledGatewaysOnServer = enabled,
            secretConfiguredMap = configMap
        )
    }

    internal fun parseOrderResponse(
        body: String,
        gateway: PaymentGateway,
        plan: MembershipPlan
    ): PaymentOrderSession {
        return PaymentOrderSession(
            gateway = gateway,
            plan = plan,
            orderId = extractJsonString(body, "orderId").orEmpty(),
            gatewayOrderId = extractJsonString(body, "gatewayOrderId").orEmpty(),
            checkoutUrl = extractJsonString(body, "checkoutUrl").orEmpty(),
            upiIntentUri = extractJsonString(body, "upiIntentUri").orEmpty(),
            status = extractJsonString(body, "status").orEmpty().ifBlank { "CREATED" },
            baseAmountInr = extractJsonInt(body, "baseAmountInr") ?: plan.amountInr,
            discountInr = extractJsonInt(body, "discountInr") ?: 0,
            finalAmountInr = extractJsonInt(body, "finalAmountInr") ?: plan.amountInr,
            voucherCode = extractJsonString(body, "voucherCode").orEmpty(),
            referralCode = extractJsonString(body, "referralCode").orEmpty(),
            orderToken = extractJsonString(body, "orderToken").orEmpty(),
            walletUsedInr = extractJsonInt(body, "walletUsedInr") ?: 0
        )
    }

    internal fun extractJsonInt(json: String, key: String): Int? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+)")
        return pattern.find(json)?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun executeHttp(
        urlStr: String,
        method: String,
        bearerToken: String?,
        jsonBody: String?
    ): Pair<Int, String> {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            if (jsonBody != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            AppSecurityShield.attachIntegrityHeaders(this, method, urlStr, jsonBody)
        }
        try {
            if (jsonBody != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val body = stream?.use { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).readText()
            }.orEmpty()
            return code to body
        } finally {
            conn.disconnect()
        }
    }

    internal fun jsonStr(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> sb.append(ch)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun buildJsonObject(vararg fields: Pair<String, String>): String =
        fields.joinToString(prefix = "{", postfix = "}") { (k, v) -> "${jsonStr(k)}:$v" }

    internal fun extractJsonString(json: String, key: String): String? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        val match = pattern.find(json) ?: return null
        return match.groupValues[1]
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\/", "/")
            .replace("\\n", "\n")
            .replace("\\u0026", "&")
    }

    internal fun extractJsonBoolean(json: String, key: String): Boolean? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(true|false)")
        val match = pattern.find(json) ?: return null
        return match.groupValues[1] == "true"
    }

    internal fun extractJsonObjectBlock(json: String, key: String): String? {
        val keyIdx = json.indexOf("\"$key\"")
        if (keyIdx < 0) return null
        val braceStart = json.indexOf('{', keyIdx)
        if (braceStart < 0) return null
        var depth = 0
        for (i in braceStart until json.length) {
            when (json[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return json.substring(braceStart, i + 1)
                }
            }
        }
        return null
    }

    internal fun extractJsonArrayStrings(json: String, key: String): List<String> {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\\[(.*?)\\]", RegexOption.DOT_MATCHES_ALL)
        val inner = pattern.find(json)?.groupValues?.get(1) ?: return emptyList()
        return Regex("\"([^\"]+)\"").findAll(inner).map { it.groupValues[1] }.toList()
    }
}
