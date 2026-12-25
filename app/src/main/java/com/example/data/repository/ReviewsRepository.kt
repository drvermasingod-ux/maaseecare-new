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

    /**
     * Compresses a gallery image on-device before any network request.
     * Aim for <=250 KiB; hard-stop at 500 KiB. Resolution is preserved as far
     * as possible so faces remain recognizable rather than being reduced to a
     * tiny 480px thumbnail.
     */
    suspend fun compressPhotoToBase64(context: Context, uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            while (bounds.outWidth / sample > 2400 || bounds.outHeight / sample > 2400) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: return@withContext null

            var working = bitmap
            var best: ByteArray? = null
            try {
                repeat(7) { pass ->
                    for (quality in listOf(92, 88, 84, 80, 76, 72, 68, 64)) {
                        val output = ByteArrayOutputStream()
                        working.compress(Bitmap.CompressFormat.JPEG, quality, output)
                        val bytes = output.toByteArray()
                        if (bytes.size <= 250 * 1024) {
                            best = bytes
                            return@repeat
                        }
                        if (bytes.size <= 500 * 1024 && (best == null || bytes.size < best!!.size)) best = bytes
                    }
                    if (best != null && best!!.size <= 250 * 1024) return@repeat
                    if (working.width <= 640 || working.height <= 640) return@repeat
                    val next = Bitmap.createScaledBitmap(working, (working.width * 0.88f).toInt().coerceAtLeast(1), (working.height * 0.88f).toInt().coerceAtLeast(1), true)
                    if (working !== bitmap) working.recycle()
                    working = next
                }
                val finalBytes = best?.takeIf { it.size <= 500 * 1024 } ?: return@withContext null
                Base64.encodeToString(finalBytes, Base64.NO_WRAP) to "image/jpeg"
            } finally {
                if (working !== bitmap) working.recycle()
                bitmap.recycle()
            }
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
