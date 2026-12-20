package com.example.data.repository

import com.example.core.AppSecurityShield
import com.example.data.model.FamilyBagItem
import com.example.data.model.FamilyCareNote
import com.example.data.model.FamilyCircleState
import com.example.data.model.FamilyFeedState
import com.example.data.model.FamilyInviteOutcome
import com.example.data.model.FamilyLinkInfo
import com.example.data.model.FamilyMemberSeat
import com.example.data.model.FamilyPermissions
import com.example.data.model.FamilyRelation
import com.example.data.model.FamilyReminderItem
import com.example.data.model.FamilySharedReport
import com.example.data.model.FamilySharedSnapshot
import com.example.data.model.FamilyUpgradeSuggestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class FamilyCircleRepository {

    private fun normalizeUrl(raw: String): String = raw.trim().trimEnd('/')

    private fun executeHttp(
        urlStr: String,
        method: String,
        bearerToken: String,
        jsonBody: String? = null
    ): Pair<Int, String> {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = 15_000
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

    private fun parsePermissions(o: JSONObject?): FamilyPermissions {
        if (o == null) return FamilyPermissions()
        return FamilyPermissions(
            reports = o.optBoolean("reports", true),
            reminders = o.optBoolean("reminders", true),
            appointments = o.optBoolean("appointments", true),
            expenses = o.optBoolean("expenses", false),
            sos = o.optBoolean("sos", true),
            cycleAndIvf = o.optBoolean("cycleAndIvf", true),
            contractionAndBag = o.optBoolean("contractionAndBag", true)
        )
    }

    private fun permissionsToJson(p: FamilyPermissions): JSONObject = JSONObject().apply {
        put("reports", p.reports)
        put("reminders", p.reminders)
        put("appointments", p.appointments)
        put("expenses", p.expenses)
        put("sos", p.sos)
        put("cycleAndIvf", p.cycleAndIvf)
        put("contractionAndBag", p.contractionAndBag)
    }

    private fun parseMember(o: JSONObject): FamilyMemberSeat = FamilyMemberSeat(
        inviteCode = o.optString("inviteCode"),
        memberId = o.optString("memberId"),
        uid = o.optString("uid"),
        name = o.optString("name"),
        relation = FamilyRelation.fromCode(o.optString("relation")),
        email = o.optString("email"),
        phone = o.optString("phone"),
        status = o.optString("status", "PENDING").uppercase(),
        permissions = parsePermissions(o.optJSONObject("permissions")),
        createdAt = o.optString("createdAt"),
        joinedAt = o.optString("joinedAt")
    )

    private fun parseCareNotes(arr: JSONArray?): List<FamilyCareNote> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    FamilyCareNote(
                        id = o.optString("id"),
                        fromUid = o.optString("fromUid"),
                        fromName = o.optString("fromName"),
                        relation = o.optString("relation", "HUSBAND"),
                        kind = o.optString("kind", "QUICK_STATUS"),
                        message = o.optString("message"),
                        createdAt = o.optString("createdAt")
                    )
                )
            }
        }
    }

    private fun parseLink(o: JSONObject?): FamilyLinkInfo? {
        if (o == null || o.optString("ownerUid").isBlank()) return null
        return FamilyLinkInfo(
            ownerUid = o.optString("ownerUid"),
            ownerAccountId = o.optString("ownerAccountId"),
            ownerName = o.optString("ownerName"),
            memberId = o.optString("memberId"),
            relation = FamilyRelation.fromCode(o.optString("relation")),
            memberName = o.optString("memberName"),
            inviteCode = o.optString("inviteCode"),
            joinedAt = o.optString("joinedAt")
        )
    }

    private fun parseUpgrade(o: JSONObject?): FamilyUpgradeSuggestion? {
        if (o == null || o.optString("planId").isBlank()) return null
        return FamilyUpgradeSuggestion(
            planId = o.optString("planId", "FAMILY_CIRCLE_PLAN"),
            title = o.optString("title", "Family Circle Plan (3 Shares)"),
            amountInr = o.optInt("amountInr", 799),
            durationDays = o.optInt("durationDays", 90),
            maxSharedMembers = o.optInt("maxSharedMembers", 3)
        )
    }

    suspend fun fetchCircle(baseUrl: String, bearerToken: String): Result<FamilyCircleState> = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        if (!clean.startsWith("https://", true) || bearerToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Cloudflare URL or auth token missing."))
        }
        try {
            val (code, body) = executeHttp("$clean/api/family/circle", "GET", bearerToken)
            val root = JSONObject(body)
            if (code !in 200..299 || !root.optBoolean("ok", false)) {
                return@withContext Result.failure(IllegalStateException(root.optString("error", "Failed to load family circle")))
            }
            val membersArr = root.optJSONArray("members")
            val members = buildList {
                if (membersArr != null) {
                    for (i in 0 until membersArr.length()) {
                        membersArr.optJSONObject(i)?.let { add(parseMember(it)) }
                    }
                }
            }
            Result.success(
                FamilyCircleState(
                    ownerUid = root.optString("ownerUid"),
                    ownerAccountId = root.optString("ownerAccountId"),
                    activePlanId = root.optString("activePlanId"),
                    activePlanTitle = root.optString("activePlanTitle"),
                    isActivePlan = root.optBoolean("isActivePlan", false),
                    partnerSharingAllowed = root.optBoolean("partnerSharingAllowed", false),
                    seatLimit = root.optInt("seatLimit", 0),
                    usedSeats = root.optInt("usedSeats", members.size),
                    availableSeats = root.optInt("availableSeats", 0),
                    canInviteMore = root.optBoolean("canInviteMore", false),
                    upgradeSuggestion = parseUpgrade(root.optJSONObject("upgradeSuggestion")),
                    members = members,
                    careNotes = parseCareNotes(root.optJSONArray("careNotes")),
                    linkedMembership = parseLink(root.optJSONObject("linkedMembership"))
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun inviteMember(
        baseUrl: String,
        bearerToken: String,
        name: String,
        relation: FamilyRelation,
        email: String,
        phone: String,
        permissions: FamilyPermissions
    ): FamilyInviteOutcome = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        if (!clean.startsWith("https://", true) || bearerToken.isBlank()) {
            return@withContext FamilyInviteOutcome(ok = false, errorCode = "NO_BACKEND", message = "Cloudflare Worker URL missing.")
        }
        try {
            val payload = JSONObject().apply {
                put("name", name.trim())
                put("relation", relation.code)
                put("email", email.trim().lowercase())
                put("phone", phone.trim())
                put("permissions", permissionsToJson(permissions))
            }.toString()
            val (code, body) = executeHttp("$clean/api/family/invite", "POST", bearerToken, payload)
            val root = JSONObject(body)
            val ok = code in 200..299 && root.optBoolean("ok", false)
            FamilyInviteOutcome(
                ok = ok,
                member = root.optJSONObject("member")?.let(::parseMember),
                errorCode = root.optString("errorCode"),
                message = root.optString("message").ifBlank { root.optString("error", "Invite failed") },
                upgradeSuggestion = parseUpgrade(root.optJSONObject("upgradeSuggestion"))
            )
        } catch (e: Exception) {
            FamilyInviteOutcome(ok = false, errorCode = "NETWORK_ERROR", message = e.localizedMessage ?: "Invite error")
        }
    }

    suspend fun memberAction(
        baseUrl: String,
        bearerToken: String,
        action: String,
        memberId: String,
        inviteCode: String = "",
        permissions: FamilyPermissions? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        try {
            val payload = JSONObject().apply {
                put("action", action.uppercase())
                put("memberId", memberId)
                put("inviteCode", inviteCode)
                if (permissions != null) put("permissions", permissionsToJson(permissions))
            }.toString()
            val (code, body) = executeHttp("$clean/api/family/member-action", "POST", bearerToken, payload)
            val root = JSONObject(body)
            if (code in 200..299 && root.optBoolean("ok", false)) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException(root.optString("error", "Action failed")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun joinWithInviteCode(
        baseUrl: String,
        bearerToken: String,
        inviteCode: String,
        memberName: String
    ): Result<FamilyLinkInfo> = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        if (!clean.startsWith("https://", true) || bearerToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Cloudflare Worker HTTPS URL is required."))
        }
        try {
            val payload = JSONObject().apply {
                put("inviteCode", inviteCode.trim().uppercase())
                put("memberName", memberName.trim())
            }.toString()
            val (code, body) = executeHttp("$clean/api/family/join", "POST", bearerToken, payload)
            val root = JSONObject(body)
            val link = parseLink(root.optJSONObject("link"))
            if (code in 200..299 && root.optBoolean("ok", false) && link != null) {
                Result.success(link)
            } else {
                Result.failure(IllegalStateException(root.optString("message").ifBlank { root.optString("error", "Invalid code") }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncSnapshot(
        baseUrl: String,
        bearerToken: String,
        snapshot: FamilySharedSnapshot
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        if (!clean.startsWith("https://", true) || bearerToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Worker URL missing"))
        }
        try {
            val payload = JSONObject().apply {
                put("activeJourney", snapshot.activeJourney)
                put("ownerName", snapshot.ownerName)
                put("stageTitle", snapshot.stageTitle)
                put("stageSubtitle", snapshot.stageSubtitle)
                put("journeyHighlights", JSONArray(snapshot.journeyHighlights))
                put("husbandTip", snapshot.husbandTip)
                put("elderHindiSummary", snapshot.elderHindiSummary)
                put("doctorName", snapshot.doctorName)
                put("hospitalName", snapshot.hospitalName)
                put("bloodGroup", snapshot.bloodGroup)
                put("allergies", snapshot.allergies)
                put("emergencyContact", snapshot.emergencyContact)
                put("reminders", JSONArray().apply {
                    snapshot.reminders.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("title", r.title)
                            put("type", r.type)
                            put("time", r.time)
                            put("completed", r.completed)
                            put("dueDate", r.dueDate)
                            put("missedEscalation", r.missedEscalation)
                        })
                    }
                })
                put("reports", JSONArray().apply {
                    snapshot.reports.forEach { rep ->
                        put(JSONObject().apply {
                            put("id", rep.id)
                            put("title", rep.title)
                            put("date", rep.date)
                            put("summary", rep.summary)
                            put("journeyType", rep.journeyType)
                        })
                    }
                })
                put("hospitalBagPackedCount", snapshot.hospitalBagPackedCount ?: 0)
                put("hospitalBagTotalCount", snapshot.hospitalBagTotalCount ?: 0)
                put("hospitalBagItems", JSONArray().apply {
                    snapshot.hospitalBagItems.forEach { item ->
                        put(JSONObject().apply {
                            put("id", item.id)
                            put("title", item.title)
                            put("packed", item.packed)
                        })
                    }
                })
                put("contractionActive", snapshot.contractionActive)
                put("contractionElapsedSec", snapshot.contractionElapsedSec)
                put("contractionAvgIntervalMin", snapshot.contractionAvgIntervalMin)
                put("contractionCount", snapshot.contractionCount)
                put("contractionAlertReady", snapshot.contractionAlertReady)
                put("ivfTriggerTime", snapshot.ivfTriggerTime)
                put("ivfStage", snapshot.ivfStage)
                put("ttcFertileWindow", snapshot.ttcFertileWindow)
                put("postpartumLastFeed", snapshot.postpartumLastFeed)
                put("postpartumLastDiaper", snapshot.postpartumLastDiaper)
                put("expensesTotalInr", snapshot.expensesTotalInr ?: 0)
                put("sosAlertActive", snapshot.sosAlertActive)
            }.toString()
            val (code, body) = executeHttp("$clean/api/family/sync-snapshot", "POST", bearerToken, payload)
            val root = JSONObject(body)
            if (code in 200..299 && root.optBoolean("ok", false)) Result.success(Unit)
            else Result.failure(IllegalStateException(root.optString("error", "Sync snapshot failed")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchFamilyFeed(baseUrl: String, bearerToken: String): Result<FamilyFeedState> = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        if (!clean.startsWith("https://", true) || bearerToken.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Cloudflare Worker HTTPS URL missing"))
        }
        try {
            val (code, body) = executeHttp("$clean/api/family/feed", "GET", bearerToken)
            val root = JSONObject(body)
            if (code !in 200..299 || !root.optBoolean("ok", false)) {
                return@withContext Result.failure(
                    IllegalStateException(root.optString("message").ifBlank { root.optString("error", "Could not load family feed") })
                )
            }
            val link = parseLink(root.optJSONObject("link")) ?: FamilyLinkInfo()
            val member = root.optJSONObject("member")?.let(::parseMember) ?: FamilyMemberSeat()
            val snapObj = root.optJSONObject("snapshot") ?: JSONObject()

            val hlArr = snapObj.optJSONArray("journeyHighlights")
            val highlights = buildList {
                if (hlArr != null) {
                    for (i in 0 until hlArr.length()) add(hlArr.optString(i))
                }
            }
            val remArr = snapObj.optJSONArray("reminders")
            val reminders = buildList {
                if (remArr != null) {
                    for (i in 0 until remArr.length()) {
                        val r = remArr.optJSONObject(i) ?: continue
                        add(
                            FamilyReminderItem(
                                id = r.optString("id"),
                                title = r.optString("title"),
                                type = r.optString("type", "MEDICINE"),
                                time = r.optString("time"),
                                completed = r.optBoolean("completed", false),
                                dueDate = r.optString("dueDate"),
                                missedEscalation = r.optBoolean("missedEscalation", false)
                            )
                        )
                    }
                }
            }
            val repArr = snapObj.optJSONArray("reports")
            val reports = buildList {
                if (repArr != null) {
                    for (i in 0 until repArr.length()) {
                        val rep = repArr.optJSONObject(i) ?: continue
                        add(
                            FamilySharedReport(
                                id = rep.optString("id"),
                                title = rep.optString("title"),
                                date = rep.optString("date"),
                                summary = rep.optString("summary"),
                                journeyType = rep.optString("journeyType", "PREGNANT")
                            )
                        )
                    }
                }
            }
            val bagArr = snapObj.optJSONArray("hospitalBagItems")
            val bagItems = buildList {
                if (bagArr != null) {
                    for (i in 0 until bagArr.length()) {
                        val b = bagArr.optJSONObject(i) ?: continue
                        add(
                            FamilyBagItem(
                                id = b.optString("id"),
                                title = b.optString("title"),
                                packed = b.optBoolean("packed", false)
                            )
                        )
                    }
                }
            }

            val snapshot = FamilySharedSnapshot(
                activeJourney = snapObj.optString("activeJourney", "PREGNANT"),
                ownerName = snapObj.optString("ownerName", link.ownerName),
                ownerAccountId = snapObj.optString("ownerAccountId", link.ownerAccountId),
                stageTitle = snapObj.optString("stageTitle"),
                stageSubtitle = snapObj.optString("stageSubtitle"),
                journeyHighlights = highlights,
                husbandTip = snapObj.optString("husbandTip"),
                elderHindiSummary = snapObj.optString("elderHindiSummary"),
                doctorName = snapObj.optString("doctorName"),
                hospitalName = snapObj.optString("hospitalName"),
                bloodGroup = snapObj.optString("bloodGroup"),
                allergies = snapObj.optString("allergies"),
                emergencyContact = snapObj.optString("emergencyContact"),
                reminders = reminders,
                reports = reports,
                hospitalBagPackedCount = if (snapObj.isNull("hospitalBagPackedCount")) null else snapObj.optInt("hospitalBagPackedCount"),
                hospitalBagTotalCount = if (snapObj.isNull("hospitalBagTotalCount")) null else snapObj.optInt("hospitalBagTotalCount"),
                hospitalBagItems = bagItems,
                contractionActive = snapObj.optBoolean("contractionActive", false),
                contractionElapsedSec = snapObj.optInt("contractionElapsedSec", 0),
                contractionAvgIntervalMin = snapObj.optInt("contractionAvgIntervalMin", 0),
                contractionCount = snapObj.optInt("contractionCount", 0),
                contractionAlertReady = snapObj.optBoolean("contractionAlertReady", false),
                ivfTriggerTime = snapObj.optString("ivfTriggerTime"),
                ivfStage = snapObj.optString("ivfStage"),
                ttcFertileWindow = snapObj.optString("ttcFertileWindow"),
                postpartumLastFeed = snapObj.optString("postpartumLastFeed"),
                postpartumLastDiaper = snapObj.optString("postpartumLastDiaper"),
                expensesTotalInr = if (snapObj.isNull("expensesTotalInr")) null else snapObj.optInt("expensesTotalInr"),
                sosAlertActive = snapObj.optBoolean("sosAlertActive", false),
                updatedAt = snapObj.optString("updatedAt")
            )

            Result.success(
                FamilyFeedState(
                    link = link,
                    member = member,
                    ownerPlanTitle = root.optString("ownerPlanTitle"),
                    snapshot = snapshot,
                    careNotes = parseCareNotes(root.optJSONArray("careNotes"))
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun postCareNote(
        baseUrl: String,
        bearerToken: String,
        kind: String,
        message: String
    ): Result<List<FamilyCareNote>> = withContext(Dispatchers.IO) {
        val clean = normalizeUrl(baseUrl)
        try {
            val payload = JSONObject().apply {
                put("kind", kind)
                put("message", message.trim())
            }.toString()
            val (code, body) = executeHttp("$clean/api/family/care-note", "POST", bearerToken, payload)
            val root = JSONObject(body)
            if (code in 200..299 && root.optBoolean("ok", false)) {
                Result.success(parseCareNotes(root.optJSONArray("careNotes")))
            } else {
                Result.failure(IllegalStateException(root.optString("message").ifBlank { root.optString("error", "Could not post care note") }))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
