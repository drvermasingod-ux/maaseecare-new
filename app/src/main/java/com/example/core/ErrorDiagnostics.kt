package com.example.core

import android.content.Context
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Consent-gated crash diagnostics. Only technical exception metadata is queued;
 * no report, profile, payment, password, OTP, or chat content is collected.
 */
object ErrorDiagnostics {
    private const val QUEUE_FILE = "msc_error_diagnostics_queue.jsonl"
    private val installed = AtomicBoolean(false)

    fun install(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val consented = runBlocking(Dispatchers.IO) {
                    FeaturePreferencesStore(appContext).diagnosticsConsentFlow.first()
                }
                if (consented) enqueue(appContext, throwable)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun clearPending(context: Context) {
        File(context.applicationContext.cacheDir, QUEUE_FILE).delete()
    }

    fun syncConsent(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val user = FirebaseAuth.getInstance().currentUser ?: return@launch
            val token = getIdToken(user) ?: return@launch
            runCatching { postConsent(BuildConfig.CLOUDFLARE_WORKER_URL, token, enabled) }
        }
    }

    fun flushPending(context: Context, auth: FirebaseAuth) {
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val store = FeaturePreferencesStore(appContext)
            if (!runCatching { store.diagnosticsConsentFlow.first() }.getOrDefault(false)) {
                val revokedUser = auth.currentUser
                val revokedToken = revokedUser?.let { getIdToken(it) }
                if (revokedToken != null) runCatching { postConsent(BuildConfig.CLOUDFLARE_WORKER_URL, revokedToken, false) }
                File(appContext.cacheDir, QUEUE_FILE).delete()
                return@launch
            }
            val user = auth.currentUser ?: return@launch
            val token = getIdToken(user) ?: return@launch
            if (!runCatching { postConsent(BuildConfig.CLOUDFLARE_WORKER_URL, token, true) }.getOrDefault(false)) return@launch
            val file = File(appContext.cacheDir, QUEUE_FILE)
            if (!file.exists()) return@launch
            val pending = runCatching { file.readLines().takeLast(10) }.getOrDefault(emptyList())
            val remaining = mutableListOf<String>()
            for (line in pending) {
                val eventUid = runCatching { JSONObject(line).optString("clientUid") }.getOrDefault("")
                if (eventUid != user.uid) continue
                val sent = runCatching { postEvent(BuildConfig.CLOUDFLARE_WORKER_URL, token, line) }.getOrDefault(false)
                if (!sent) remaining += line
            }
            if (remaining.isEmpty()) file.delete() else file.writeText(remaining.joinToString("\n", postfix = "\n"))
        }
    }

    fun recordNonFatal(context: Context, module: String, throwable: Throwable, severity: String = "MEDIUM") {
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val consented = runCatching {
                FeaturePreferencesStore(appContext).diagnosticsConsentFlow.first()
            }.getOrDefault(false)
            if (!consented) return@launch
            enqueue(appContext, throwable, module, severity)
        }
    }

    private fun enqueue(context: Context, throwable: Throwable, module: String = "OTHER", severity: String = "CRITICAL") {
        val clientUid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
        if (clientUid.isBlank()) return
        val safeMessage = sanitize(throwable.message ?: throwable.javaClass.simpleName).take(400)
        val detectedModule = if (module != "OTHER") module else inferModule(throwable)
        val stack = throwable.stackTraceToString()
            .lineSequence()
            .filter { it.trim().startsWith("at ") }
            .take(20)
            .joinToString("\n")
            .take(2_000)
        val event = JSONObject()
            .put("clientUid", clientUid)
            .put("diagnosticsConsent", true)
            .put("module", detectedModule.uppercase().take(30))
            .put("errorCode", throwable.javaClass.simpleName.take(80))
            .put("message", safeMessage)
            .put("severity", severity.uppercase().take(20))
            .put("stack", stack)
            .put("appVersion", BuildConfig.VERSION_NAME)
            .put("buildNumber", BuildConfig.VERSION_CODE.toString())
            .toString()
        val file = File(context.cacheDir, QUEUE_FILE)
        val old = if (file.exists()) runCatching { file.readLines().takeLast(9) }.getOrDefault(emptyList()) else emptyList()
        file.writeText((old + event).joinToString("\n", postfix = "\n"))
    }

    private fun inferModule(throwable: Throwable): String {
        val trace = throwable.stackTrace.joinToString(" ") { it.className + "." + it.methodName }.lowercase()
        return when {
            "payment" in trace || "checkout" in trace || "razorpay" in trace -> "PAYMENT"
            "report" in trace || "ocr" in trace || "upload" in trace -> "REPORT_UPLOAD"
            "voice" in trace || "baby" in trace || "speech" in trace -> "BABY_VOICE"
            "ai" in trace || "chat" in trace || "gemini" in trace -> "AI_CHAT"
            "auth" in trace || "login" in trace || "signup" in trace -> "LOGIN"
            else -> "OTHER"
        }
    }

    private fun sanitize(value: String): String = value
        .replace(Regex("(?i)(password|otp|token|authorization|cookie|secret)\\s*[:=]\\s*[^\\s,;]+"), "$1=[REDACTED]")
        .replace(Regex("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE), "[EMAIL]")
        .replace(Regex("\\+?\\d[\\d\\s().-]{7,}\\d"), "[PHONE]")
        .replace(Regex("[\\r\\n\\t]+"), " ")

    private suspend fun getIdToken(user: FirebaseUser): String? =
        suspendCancellableCoroutine { continuation ->
            user.getIdToken(false)
                .addOnSuccessListener { result ->
                    if (continuation.isActive) continuation.resume(result.token)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
        }

    private fun postConsent(workerUrl: String, token: String, enabled: Boolean): Boolean {
        val endpoint = workerUrl.trimEnd('/') + "/api/app/diagnostics/consent"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5_000
            readTimeout = 5_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        return try {
            val body = JSONObject().put("enabled", enabled).toString()
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            connection.responseCode in 200..299
        } finally {
            connection.disconnect()
        }
    }

    private fun postEvent(workerUrl: String, token: String, eventJson: String): Boolean {
        val endpoint = workerUrl.trimEnd('/') + "/api/app/diagnostics/events"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5_000
            readTimeout = 5_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $token")
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        return try {
            connection.outputStream.use { it.write(eventJson.toByteArray(Charsets.UTF_8)) }
            connection.responseCode in 200..299
        } finally {
            connection.disconnect()
        }
    }
}
