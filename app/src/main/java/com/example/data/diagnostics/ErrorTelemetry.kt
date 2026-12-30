package com.example.data.diagnostics

import android.content.Context
import android.content.pm.PackageInfo
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.core.AppSecurityShield
import com.google.firebase.auth.FirebaseAuth
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Best-effort, privacy-minimized technical diagnostics.
 * Events are kept locally until a signed-in client session is available.
 * Never attach user content, medical records, identifiers, credentials or raw exception messages.
 */
object ErrorTelemetry {
    private const val TAG = "MscErrorTelemetry"
    private const val PREFS = "msc_error_telemetry"
    private const val QUEUE = "pending_events"
    private val executor = Executors.newSingleThreadExecutor()
    @Volatile private var appContext: Context? = null
    @Volatile private var previousHandler: Thread.UncaughtExceptionHandler? = null
    @Volatile private var authListener: FirebaseAuth.AuthStateListener? = null

    fun initialize(context: Context) {
        val app = context.applicationContext
        appContext = app
        if (authListener == null) {
            val listener = FirebaseAuth.AuthStateListener { auth -> if (auth.currentUser != null) flushPending() }
            authListener = listener
            FirebaseAuth.getInstance().addAuthStateListener(listener)
        }
        if (previousHandler == null) {
            val prior = Thread.getDefaultUncaughtExceptionHandler()
            previousHandler = prior
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    enqueue(app, event(
                        module = "OTHER",
                        code = throwable.javaClass.simpleName.ifBlank { "UNCAUGHT_EXCEPTION" },
                        message = "Unhandled application exception",
                        severity = "CRITICAL",
                        stack = safeStack(throwable)
                    ))
                } catch (ignored: Exception) {
                    Log.w(TAG, "Could not persist crash diagnostic")
                } finally {
                    prior?.uncaughtException(thread, throwable)
                }
            }
        }
    }

    fun recordHandled(module: String, code: String, severity: String = "MEDIUM") {
        val app = appContext ?: return
        try {
            enqueue(app, event(
                module = allowedModule(module),
                code = safeCode(code),
                message = "Handled application operation failed",
                severity = if (severity in setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")) severity else "MEDIUM",
                stack = ""
            ))
        } catch (ignored: Exception) {
            Log.w(TAG, "Could not persist handled diagnostic")
        }
    }

    /**
     * Records genuine handled failures with a sanitized exception message and real stack.
     * User validation, unsupported formats and cancelled operations are intentionally excluded.
     */
    fun recordHandled(module: String, error: Throwable, severity: String = "MEDIUM") {
        if (error is kotlinx.coroutines.CancellationException || error is IllegalArgumentException) return
        val app = appContext ?: return
        try {
            val safeMessage = sanitizeMessage(error.message ?: error.javaClass.simpleName)
            enqueue(app, event(
                module = allowedModule(module),
                code = safeCode(error.javaClass.simpleName),
                message = safeMessage.ifBlank { "Handled application operation failed" },
                severity = if (severity in setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")) severity else "MEDIUM",
                stack = safeStack(error)
            ))
        } catch (ignored: Exception) {
            Log.w(TAG, "Could not persist handled diagnostic")
        }
    }

    private fun sanitizeMessage(value: String): String =
        value
            .replace(Regex("(?i)(password|otp|token|authorization|cookie|secret)\\s*[:=]\\s*[^\\s,;]+"), "$1=[REDACTED]")
            .replace(Regex("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", RegexOption.IGNORE_CASE), "[EMAIL]")
            .replace(Regex("\\+?\\d[\\d\\s().-]{7,}\\d"), "[PHONE]")
            .replace(Regex("(?i)https?://\\S+"), "[URL]")
            .replace(Regex("\\b[0-9a-f]{8}-[0-9a-f-]{27,}\\b", RegexOption.IGNORE_CASE), "[ID]")
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .take(400)

    fun flushPending() {
        val app = appContext ?: return
        executor.execute {
            try {
                val user = FirebaseAuth.getInstance().currentUser ?: return@execute
                user.getIdToken(false).addOnSuccessListener { tokenResult ->
                    val token = tokenResult.token.orEmpty()
                    if (token.isBlank()) return@addOnSuccessListener
                    executor.execute { upload(app, token) }
                }.addOnFailureListener { /* best effort; retry next app launch */ }
            } catch (ignored: Exception) {
                Log.w(TAG, "Diagnostic upload deferred")
            }
        }
    }

    private fun upload(context: Context, token: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val pending = synchronized(this) { JSONArray(prefs.getString(QUEUE, "[]") ?: "[]") }
        if (pending.length() == 0) return
        val base = BuildConfig.CLOUDFLARE_WORKER_URL.trimEnd('/')
        if (!base.startsWith("https://")) return
        val batch = JSONArray()
        val limit = minOf(10, pending.length())
        for (i in 0 until limit) batch.put(pending.getJSONObject(i))
        try {
            // The existing endpoint accepts one event per request. Send bounded events independently.
            var sent = 0
            for (i in 0 until batch.length()) {
                val event = batch.getJSONObject(i)
                val body = event.toString()
                val url = URL("$base/api/app/diagnostics/events")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    doOutput = true
                    setRequestProperty("Authorization", "Bearer $token")
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    setRequestProperty("Accept", "application/json")
                    AppSecurityShield.attachIntegrityHeaders(this, "POST", url.toString(), body)
                }
                try {
                    conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode in 200..299) sent++ else break
                } finally { conn.disconnect() }
            }
            if (sent > 0) {
                val remaining = JSONArray()
                for (i in sent until pending.length()) remaining.put(pending.getJSONObject(i))
                prefs.edit().putString(QUEUE, remaining.toString()).apply()
            }
        } catch (ignored: Exception) {
            Log.w(TAG, "Diagnostic upload failed; events retained for retry")
        }
    }

    private fun enqueue(context: Context, item: JSONObject) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        synchronized(this) {
            val current = JSONArray(prefs.getString(QUEUE, "[]") ?: "[]")
            current.put(item)
            val bounded = JSONArray()
            val start = maxOf(0, current.length() - 30)
            for (i in start until current.length()) bounded.put(current.getJSONObject(i))
            prefs.edit().putString(QUEUE, bounded.toString()).apply()
        }
        flushPending()
    }

    private fun event(module: String, code: String, message: String, severity: String, stack: String) =
        JSONObject()
            .put("module", module)
            .put("errorCode", code)
            .put("message", message)
            .put("severity", severity)
            .put("appVersion", BuildConfig.VERSION_NAME)
            .put("buildNumber", BuildConfig.VERSION_CODE.toString())
            .put("stack", stack)

    private fun allowedModule(value: String): String =
        value.uppercase().takeIf { it in setOf("LOGIN", "SIGNUP", "PAYMENT", "REPORT_UPLOAD", "IMAGE_UPLOAD", "AI_CHAT", "BABY_VOICE", "OTHER") } ?: "OTHER"

    private fun safeCode(value: String): String =
        value.filter { it.isLetterOrDigit() || it == '_' }.take(80).ifBlank { "HANDLED_ERROR" }

    private fun safeStack(error: Throwable): String =
        error.stackTrace.take(12).joinToString("\n") { frame ->
            "at ${frame.className.take(100)}(${frame.methodName.take(80)}:${frame.lineNumber})"
        }.take(1600)
}
