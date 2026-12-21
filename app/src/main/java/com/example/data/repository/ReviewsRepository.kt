package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class ClientReviewPayload(
    val rating: Int,
    val displayName: String,
    val district: String,
    val state: String,
    val journey: String,
    val problemFaced: String = "",
    val expectedWhat: String = "",
    val whatToFixNext: String = "",
    val whatWorkedWell: String = "",
    val whatToImprove: String = "",
    val howItHelped: String = "",
    val message: String = "",
    val consentPublic: Boolean = true,
    val photoBase64: String = "",
    val photoMimeType: String = "image/jpeg"
)

data class ClientReviewSubmitResult(
    val ok: Boolean,
    val publishedOnWebsite: Boolean = false,
    val message: String = ""
)

class ReviewsRepository {

    suspend fun compressPhotoToBase64(context: Context, uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            val maxDim = 480f
            val scale = minOf(maxDim / decoded.width.coerceAtLeast(1), maxDim / decoded.height.coerceAtLeast(1), 1f)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else decoded
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            encoded to "image/jpeg"
        } catch (_: Exception) {
            null
        }
    }

    suspend fun submitReview(
        workerBaseUrl: String,
        bearerToken: String,
        payload: ClientReviewPayload
    ): Result<ClientReviewSubmitResult> = withContext(Dispatchers.IO) {
        val baseUrl = workerBaseUrl.trim().trimEnd('/')
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            return@withContext Result.failure(
                IllegalStateException("Cloudflare server URL is not configured yet. Please configure Worker HTTPS URL in Admin/Settings.")
            )
        }
        if (bearerToken.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("Please sign in first to submit your verified review.")
            )
        }
        val bodyJson = JSONObject().apply {
            put("rating", payload.rating)
            put("displayName", payload.displayName.trim())
            put("district", payload.district.trim())
            put("state", payload.state.trim())
            put("journey", payload.journey.trim().uppercase())
            put("problemFaced", payload.problemFaced.trim())
            put("expectedWhat", payload.expectedWhat.trim())
            put("whatToFixNext", payload.whatToFixNext.trim())
            put("whatWorkedWell", payload.whatWorkedWell.trim())
            put("whatToImprove", payload.whatToImprove.trim())
            put("howItHelped", payload.howItHelped.trim())
            put("message", payload.message.trim())
            put("consentPublic", payload.consentPublic)
            if (payload.photoBase64.isNotBlank()) {
                put("photoBase64", payload.photoBase64)
                put("photoMimeType", payload.photoMimeType)
            }
        }

        return@withContext try {
            val conn = (URL("$baseUrl/api/reviews/submit").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(bodyJson.toString()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.let { s -> BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() } }.orEmpty()
            conn.disconnect()
            val respJson = if (raw.isNotBlank()) JSONObject(raw) else JSONObject()
            if (code in 200..299 && respJson.optBoolean("ok", false)) {
                Result.success(
                    ClientReviewSubmitResult(
                        ok = true,
                        publishedOnWebsite = respJson.optBoolean("publishedOnWebsite", false),
                        message = respJson.optString("message", "Thank you for your feedback!")
                    )
                )
            } else {
                Result.failure(
                    IllegalStateException(respJson.optString("error", "Could not save feedback (HTTP $code)."))
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
