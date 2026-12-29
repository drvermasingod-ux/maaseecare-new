package com.example.data.repository

import com.example.core.AppSecurityShield
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AuthBackendLoginResult(
    val ok: Boolean = false,
    val uid: String = "",
    val accountId: String = "",
    val email: String = "",
    val fullName: String = "",
    val customToken: String = "",
    val errorCode: String = "",
    val blocked: Boolean = false,
    val failedAttempts: Int = 0,
    val maxAttempts: Int = 3,
    val remainingAttempts: Int = 3,
    val message: String = ""
)

data class AuthPrecheckResult(
    val ok: Boolean = false,
    val existing: Boolean = false,
    val emailExists: Boolean = false,
    val mobileExists: Boolean = false,
    val message: String = ""
)

data class InviteCodeLookupResult(
    val checked: Boolean = false,
    val valid: Boolean = false,
    val code: String = "",
    val ownerName: String = "",
    val ownerRole: String = "",
    val clinicName: String = "",
    val isDoctorCode: Boolean = false,
    val friendWelcomeDiscountInr: Int = 0,
    val discountPercent: Int = 0,
    val message: String = ""
)

class AuthBackendRepository {

    fun normalizeUrl(raw: String): String = raw.trim().trimEnd('/')

    suspend fun loginWithGoogleToken(
        workerBaseUrl: String,
        idToken: String
    ): AuthBackendLoginResult = withContext(Dispatchers.IO) {
        val baseUrl = normalizeUrl(workerBaseUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true) || idToken.isBlank()) {
            return@withContext AuthBackendLoginResult(
                ok = false,
                errorCode = "GOOGLE_AUTH_NOT_CONFIGURED",
                message = "Secure Google sign-in requires the Maa See Care authentication server."
            )
        }
        return@withContext try {
            val payload = buildJsonObject("idToken" to jsonStr(idToken))
            val (code, body) = executePost("$baseUrl/api/auth/google", payload)
            parseLoginResponse(code, body)
        } catch (e: Exception) {
            AuthBackendLoginResult(
                ok = false,
                errorCode = "NETWORK_ERROR",
                message = e.localizedMessage ?: "Could not contact the Google sign-in server."
            )
        }
    }

    suspend fun loginWithPassword(
        workerBaseUrl: String,
        email: String,
        password: String
    ): AuthBackendLoginResult = withContext(Dispatchers.IO) {
        val baseUrl = normalizeUrl(workerBaseUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext AuthBackendLoginResult(
                ok = false,
                errorCode = "NO_BACKEND",
                message = "Cloudflare Worker HTTPS URL is not configured yet. Tap Sign-In Help to set your server URL or use Google Sign-In."
            )
        }
        val payload = buildJsonObject(
            "email" to jsonStr(email.trim().lowercase()),
            "password" to jsonStr(password)
        )
        return@withContext try {
            val (code, body) = executePost("$baseUrl/api/auth/login", payload)
            parseLoginResponse(code, body)
        } catch (e: Exception) {
            AuthBackendLoginResult(
                ok = false,
                errorCode = "NETWORK_ERROR",
                message = e.localizedMessage ?: "Network error contacting authentication server."
            )
        }
    }

    suspend fun precheckAccount(
        workerBaseUrl: String,
        email: String = "",
        mobileNumber: String = ""
    ): AuthPrecheckResult = withContext(Dispatchers.IO) {
        val baseUrl = normalizeUrl(workerBaseUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext AuthPrecheckResult(ok = false, message = "Server offline")
        }
        val payload = buildJsonObject(
            "email" to jsonStr(email.trim().lowercase()),
            "mobileNumber" to jsonStr(mobileNumber.trim())
        )
        return@withContext try {
            val (code, body) = executePost("$baseUrl/api/auth/precheck", payload)
            AuthPrecheckResult(
                ok = code in 200..299 && extractJsonBoolean(body, "ok") == true,
                existing = extractJsonBoolean(body, "existing") == true,
                emailExists = extractJsonBoolean(body, "emailExists") == true,
                mobileExists = extractJsonBoolean(body, "mobileExists") == true,
                message = extractJsonString(body, "message").orEmpty()
            )
        } catch (e: Exception) {
            AuthPrecheckResult(ok = false, message = e.localizedMessage ?: "Could not check account.")
        }
    }

    suspend fun registerWithPassword(
        workerBaseUrl: String,
        fullName: String,
        spouseName: String = "",
        email: String,
        mobileNumber: String,
        dateOfBirth: String = "",
        password: String,
        referralCode: String = ""
    ): AuthBackendLoginResult = withContext(Dispatchers.IO) {
        val baseUrl = normalizeUrl(workerBaseUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext AuthBackendLoginResult(
                ok = false,
                errorCode = "NO_BACKEND",
                message = "Cloudflare Worker HTTPS URL is not configured yet. Please set your Worker URL or Sign Up with Google."
            )
        }
        val payload = buildJsonObject(
            "fullName" to jsonStr(fullName.trim()),
            "spouseName" to jsonStr(spouseName.trim()),
            "email" to jsonStr(email.trim().lowercase()),
            "mobileNumber" to jsonStr(mobileNumber.trim()),
            "dateOfBirth" to jsonStr(dateOfBirth.trim()),
            "password" to jsonStr(password),
            "referralCode" to jsonStr(referralCode.trim().uppercase())
        )
        return@withContext try {
            val (code, body) = executePost("$baseUrl/api/auth/register", payload)
            parseLoginResponse(code, body)
        } catch (e: Exception) {
            AuthBackendLoginResult(
                ok = false,
                errorCode = "NETWORK_ERROR",
                message = e.localizedMessage ?: "Registration network error."
            )
        }
    }

    suspend fun allocateAccountId(
        workerBaseUrl: String,
        firebaseIdToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = normalizeUrl(workerBaseUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(IllegalArgumentException("Cloudflare Worker HTTPS URL is not configured."))
        }
        return@withContext try {
            val (code, body) = executePost("$baseUrl/api/auth/allocate-account-id", "{}", firebaseIdToken)
            val ok = extractJsonBoolean(body, "ok") == true
            val accountId = extractJsonString(body, "accountId").orEmpty()
            if (code in 200..299 && ok && accountId.isNotBlank()) {
                Result.success(accountId)
            } else {
                val msg = extractJsonString(body, "error")
                    ?: extractJsonString(body, "message")
                    ?: "Could not allocate account ID (HTTP $code)"
                Result.failure(IllegalStateException(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendForgotPasswordEmail(
        workerBaseUrl: String,
        email: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = normalizeUrl(workerBaseUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(
                IllegalArgumentException("Cloudflare Worker HTTPS URL is required to send password reset emails.")
            )
        }
        val payload = buildJsonObject("email" to jsonStr(email.trim().lowercase()))
        return@withContext try {
            val (code, body) = executePost("$baseUrl/api/auth/forgot-password", payload)
            val ok = extractJsonBoolean(body, "ok") == true
            val msg = extractJsonString(body, "message")
                ?: extractJsonString(body, "error")
                ?: if (ok) "Password reset link sent to your email." else "Could not send reset link (HTTP $code)"
            if (code in 200..299 && ok) Result.success(msg) else Result.failure(IllegalStateException(msg))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseLoginResponse(httpCode: Int, body: String): AuthBackendLoginResult {
        val ok = extractJsonBoolean(body, "ok") == true && httpCode in 200..299
        return AuthBackendLoginResult(
            ok = ok,
            uid = extractJsonString(body, "uid").orEmpty(),
            accountId = extractJsonString(body, "accountId").orEmpty(),
            email = extractJsonString(body, "email").orEmpty(),
            fullName = extractJsonString(body, "fullName").orEmpty(),
            customToken = extractJsonString(body, "customToken").orEmpty(),
            errorCode = extractJsonString(body, "errorCode").orEmpty(),
            blocked = extractJsonBoolean(body, "blocked") == true || httpCode == 423,
            failedAttempts = extractJsonInt(body, "failedAttempts") ?: 0,
            maxAttempts = extractJsonInt(body, "maxAttempts") ?: 3,
            remainingAttempts = extractJsonInt(body, "remainingAttempts") ?: 3,
            message = extractJsonString(body, "message")
                ?: extractJsonString(body, "error")
                ?: if (ok) "Signed in successfully." else "Wrong username or password."
        )
    }

    suspend fun lookupInviteCode(
        workerBaseUrl: String,
        rawCode: String
    ): InviteCodeLookupResult = withContext(Dispatchers.IO) {
        val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        if (code.length < 4) {
            return@withContext InviteCodeLookupResult(checked = false, code = code)
        }
        val baseUrl = normalizeUrl(workerBaseUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext InviteCodeLookupResult(
                checked = true,
                valid = false,
                code = code,
                message = "Server offline — code will be verified on signup."
            )
        }
        return@withContext try {
            val encoded = java.net.URLEncoder.encode(code, "UTF-8")
            val (httpCode, body) = executeGet("$baseUrl/api/auth/lookup-invite-code?code=$encoded")
            if (httpCode in 200..299) {
                parseInviteCodeLookupResponse(body, code)
            } else {
                InviteCodeLookupResult(
                    checked = true,
                    valid = false,
                    code = code,
                    message = extractJsonString(body, "message") ?: "Could not verify invite code."
                )
            }
        } catch (e: Exception) {
            InviteCodeLookupResult(
                checked = true,
                valid = false,
                code = code,
                message = "Unable to check invite code right now."
            )
        }
    }

    internal fun parseInviteCodeLookupResponse(body: String, fallbackCode: String = ""): InviteCodeLookupResult {
        val valid = extractJsonBoolean(body, "valid") == true
        return InviteCodeLookupResult(
            checked = true,
            valid = valid,
            code = extractJsonString(body, "code").orEmpty().ifBlank { fallbackCode },
            ownerName = extractJsonString(body, "ownerName").orEmpty(),
            ownerRole = extractJsonString(body, "ownerRole").orEmpty(),
            clinicName = extractJsonString(body, "clinicName").orEmpty(),
            isDoctorCode = extractJsonBoolean(body, "isDoctorCode") == true,
            friendWelcomeDiscountInr = extractJsonInt(body, "friendWelcomeDiscountInr") ?: 0,
            discountPercent = extractJsonInt(body, "discountPercent") ?: 0,
            message = extractJsonString(body, "message").orEmpty()
        )
    }

    private fun executeGet(urlStr: String): Pair<Int, String> {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            AppSecurityShield.attachIntegrityHeaders(this, "GET", urlStr, "")
        }
        try {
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

    private fun executePost(urlStr: String, jsonBody: String, bearerToken: String = ""): Pair<Int, String> {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (bearerToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            AppSecurityShield.attachIntegrityHeaders(this, "POST", urlStr, jsonBody)
        }
        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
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

    private fun jsonStr(value: String): String {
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

    private fun extractJsonString(json: String, key: String): String? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        val match = pattern.find(json) ?: return null
        return match.groupValues[1]
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\/", "/")
            .replace("\\n", "\n")
    }

    private fun extractJsonBoolean(json: String, key: String): Boolean? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(true|false)")
        return pattern.find(json)?.groupValues?.get(1)?.let { it == "true" }
    }

    private fun extractJsonInt(json: String, key: String): Int? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+)")
        return pattern.find(json)?.groupValues?.get(1)?.toIntOrNull()
    }
}
