package com.example.data.repository

import com.example.core.AppSecurityShield
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Client profile + journey storage backed by the authenticated Cloudflare Worker and D1.
 * Firebase Auth is used only to obtain the signed-in user's ID token; no Firestore calls occur here.
 */
class CloudflareClientProfileApi(
    private val auth: FirebaseAuth,
    private val workerBaseUrlProvider: suspend () -> String
) {
    suspend fun saveOnboarding(profile: UserProfile, journey: JourneyProfile): Result<UserProfile> = asResult {
        val uid = requireUid()
        val profileJson = JSONObject(profile.toCreateMap(uid).withoutServerTimestamps())
        val journeyJson = JSONObject(journey.toCreateMap(uid).withoutServerTimestamps())
        val response = request(
            method = "POST",
            path = "/api/client/onboarding",
            body = JSONObject().put("profile", profileJson).put("journeyProfile", journeyJson)
        )
        if (!response.optBoolean("ok") || !response.optBoolean("onboardingCompleted")) {
            throw IllegalStateException(response.optString("message").ifBlank { "The server did not confirm onboarding completion." })
        }
        val saved = response.optJSONObject("profile")
            ?: throw IllegalStateException("The server saved onboarding but did not return the profile.")
        saved.toUserProfile().also {
            if (!it.onboardingCompleted) throw IllegalStateException("Your setup is not marked complete yet. Please retry.")
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        while (currentCoroutineContext().isActive) {
            emit(fetchUserProfile())
            delay(PROFILE_REFRESH_INTERVAL_MS)
        }
    }

    fun observeJourneyProfiles(userId: String): Flow<List<JourneyProfile>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        while (currentCoroutineContext().isActive) {
            val response = request("GET", "/api/client/journeys")
            if (!response.optBoolean("ok")) {
                throw IllegalStateException(response.optString("message").ifBlank { "Could not load your care journey details." })
            }
            val array = response.optJSONArray("journeys") ?: JSONArray()
            emit((0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.toJourneyProfile()
            })
            delay(PROFILE_REFRESH_INTERVAL_MS)
        }
    }

    suspend fun saveOrCreateUserProfile(profile: UserProfile): Result<Unit> = runCatching {
        val uid = requireUid()
        val body = JSONObject().put("profile", JSONObject(profile.toCreateMap(uid).withoutServerTimestamps()))
        val response = request("PUT", "/api/client/profile", body)
        requireOk(response, "Could not save your profile.")
    }

    suspend fun updateUserFields(fields: Map<String, Any>): Result<Unit> = runCatching {
        val safeFields = fields.filterKeys { it !in setOf("userId", "createdAt", "onboardingCompleted") }
        val response = request("PATCH", "/api/client/profile", JSONObject().put("fields", JSONObject(safeFields)))
        requireOk(response, "Could not update your profile.")
    }

    suspend fun saveJourneyProfile(profileId: String, profile: JourneyProfile): Result<Unit> = runCatching {
        val uid = requireUid()
        val code = JourneyType.fromCode(profile.journeyType).code
        val body = JSONObject().put("journeyProfile", JSONObject(profile.toCreateMap(uid).withoutServerTimestamps()))
        val response = request("PUT", "/api/client/journeys/$code", body)
        requireOk(response, "Could not save your care journey details.")
    }

    suspend fun transitionJourney(
        fromJourney: JourneyType,
        toJourney: JourneyType,
        profile: JourneyProfile
    ): Result<Unit> = runCatching {
        val uid = requireUid()
        val body = JSONObject()
            .put("fromJourney", fromJourney.code)
            .put("toJourney", toJourney.code)
            .put("journeyProfile", JSONObject(profile.copy(journeyType = toJourney.code).toCreateMap(uid).withoutServerTimestamps()))
        val response = request("POST", "/api/client/journeys/transition", body)
        requireOk(response, "Could not update your active care journey.")
    }

    private suspend fun fetchUserProfile(): UserProfile? {
        val response = request("GET", "/api/client/profile")
        if (!response.optBoolean("ok")) {
            throw IllegalStateException(response.optString("message").ifBlank { "Could not load your profile." })
        }
        return response.optJSONObject("profile")?.toUserProfile()
    }

    private fun requireOk(response: JSONObject, fallback: String) {
        if (!response.optBoolean("ok")) {
            throw IllegalStateException(response.optString("message").ifBlank { fallback })
        }
    }

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Your sign-in session has expired. Please sign in again.")

    private suspend fun <T> asResult(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }

    private suspend fun request(method: String, path: String, body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val baseUrl = workerBaseUrlProvider().trim().trimEnd('/')
            if (!baseUrl.startsWith("https://", ignoreCase = true)) {
                throw IllegalStateException("Cloudflare Worker URL is not configured. Open Sign-In Help and save the Worker URL.")
            }
            val token = auth.currentUser?.getIdToken(false)?.await()?.token
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Could not verify your sign-in session. Please sign in again.")
            val urlString = "$baseUrl$path"
            val payload = body?.toString().orEmpty()
            val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer $token")
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
                AppSecurityShield.attachIntegrityHeaders(this, method, urlString, payload)
            }
            try {
                if (body != null) {
                    OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { it.write(payload) }
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val responseText = stream?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                }.orEmpty()
                val response = runCatching { JSONObject(responseText) }.getOrElse {
                    throw IllegalStateException("The care server returned an unreadable response (HTTP $status).")
                }
                if (status !in 200..299) {
                    val message = response.optString("message")
                        .ifBlank { response.optString("error") }
                        .ifBlank { "Care server request failed (HTTP $status)." }
                    throw IllegalStateException(message)
                }
                response
            } finally {
                connection.disconnect()
            }
        }

    private fun Map<String, Any>.withoutServerTimestamps(): Map<String, Any> =
        filterKeys { it != "createdAt" && it != "updatedAt" }

    private fun JSONObject.toUserProfile() = UserProfile(
        userId = string("userId"),
        accountId = string("accountId"),
        fullName = string("fullName"),
        spouseName = string("spouseName"),
        mobileNumber = string("mobileNumber"),
        email = string("email"),
        dateOfBirth = string("dateOfBirth"),
        referralCode = string("referralCode"),
        activeJourney = string("activeJourney", JourneyType.PREGNANT.code),
        language = string("language", "en"),
        membershipTier = string("membershipTier", "STANDARD"),
        unlockedJourneys = string("unlockedJourneys"),
        activePlanId = string("activePlanId"),
        planActivatedAt = string("planActivatedAt"),
        consentAccepted = boolean("consentAccepted"),
        aiVoiceConsent = boolean("aiVoiceConsent"),
        partnerSharingConsent = boolean("partnerSharingConsent"),
        voiceLanguage = string("voiceLanguage", "hi"),
        voiceStyle = string("voiceStyle", "WARM_NURTURING"),
        voicePersona = string("voicePersona", "MIRA_CARE"),
        voiceSpeed = optDouble("voiceSpeed", 1.0),
        voiceScheduleSlot = string("voiceScheduleSlot", "MORNING"),
        voiceReminderTime = string("voiceReminderTime", "09:00 AM"),
        voiceAssistantEnabled = boolean("voiceAssistantEnabled", true),
        babyNickname = string("babyNickname"),
        emergencyContact = string("emergencyContact"),
        onboardingCompleted = boolean("onboardingCompleted")
    )

    private fun JSONObject.toJourneyProfile() = JourneyProfile(
        userId = string("userId"),
        journeyType = string("journeyType", JourneyType.PREGNANT.code),
        status = string("status", "ACTIVE"),
        doctorName = string("doctorName"),
        hospitalName = string("hospitalName"),
        bloodGroup = string("bloodGroup"),
        medicalConditions = string("medicalConditions"),
        currentMedicines = string("currentMedicines"),
        allergies = string("allergies"),
        notes = string("notes"),
        lmpDate = string("lmpDate"),
        eddDate = string("eddDate"),
        pregnancyType = string("pregnancyType", "Single"),
        firstPregnancy = boolean("firstPregnancy", true),
        previousDeliveryInfo = string("previousDeliveryInfo"),
        heightCm = string("heightCm"),
        cycleLengthDays = optLong("cycleLengthDays", 28L),
        periodDurationDays = optLong("periodDurationDays", 5L),
        cycleRegular = boolean("cycleRegular", true),
        tryingDuration = string("tryingDuration"),
        previousEvaluation = string("previousEvaluation"),
        previousTreatment = string("previousTreatment"),
        previousSurgeries = string("previousSurgeries"),
        partnerName = string("partnerName"),
        partnerDob = string("partnerDob"),
        partnerHistory = string("partnerHistory"),
        partnerAccessEnabled = boolean("partnerAccessEnabled"),
        treatmentType = string("treatmentType", "IVF"),
        firstTreatment = boolean("firstTreatment", true),
        currentStage = string("currentStage", "Initial Consultation"),
        treatmentStartDate = string("treatmentStartDate"),
        previousTreatmentHistory = string("previousTreatmentHistory"),
        deliveryDate = string("deliveryDate"),
        deliveryType = string("deliveryType", "Vaginal"),
        babyDob = string("babyDob"),
        babyBirthWeightKg = string("babyBirthWeightKg"),
        babyCurrentWeightKg = string("babyCurrentWeightKg"),
        babyCurrentLengthCm = string("babyCurrentLengthCm"),
        babyName = string("babyName"),
        feedingMethod = string("feedingMethod", "Breastfeeding"),
        recoveryNotes = string("recoveryNotes"),
        pediatricianName = string("pediatricianName"),
        caregiverSharingEnabled = boolean("caregiverSharingEnabled"),
        pregnancyVerifiedByReport = boolean("pregnancyVerifiedByReport"),
        verifiedReportTitle = string("verifiedReportTitle"),
        celebratedMilestonesCsv = string("celebratedMilestonesCsv")
    )

    private fun JSONObject.string(key: String, default: String = ""): String {
        val value = optString(key, default)
        return if (value == "null") default else value
    }

    private fun JSONObject.boolean(key: String, default: Boolean = false): Boolean =
        if (has(key) && !isNull(key)) optBoolean(key, default) else default

    private companion object {
        const val PROFILE_REFRESH_INTERVAL_MS = 3_000L
    }
}
