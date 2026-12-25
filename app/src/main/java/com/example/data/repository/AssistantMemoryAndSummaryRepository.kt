package com.example.data.repository

import com.example.core.EncryptedSensitiveBundle
import com.example.core.LocalEncryptedVault
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AssistantMemoryItem
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.HealthSummaryRecord
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.MemoryCategory
import com.example.data.model.PersistedChatTurn
import com.example.data.model.PregnancyCatalog
import com.example.data.model.SummaryPeriodType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

/**
 * Generates real Daily, Weekly, and Monthly health summaries across verified logs, reports,
 * reminders, and consented memories without fabricating clinical numbers.
 */
object HealthSummaryGenerator {

    fun generateSummary(
        journey: JourneyType,
        periodType: SummaryPeriodType,
        journeyProfile: JourneyProfile?,
        logs: List<DailyLog>,
        reports: List<MedicalReport>,
        reminders: List<CareReminder>,
        consentedMemories: List<AssistantMemoryItem>,
        todayIso: String = DateUtilsCompat.todayIso()
    ): HealthSummaryRecord {
        val windowDays = when (periodType) {
            SummaryPeriodType.DAILY -> 0
            SummaryPeriodType.WEEKLY -> 6
            SummaryPeriodType.MONTHLY -> 29
        }
        val startIso = DateUtilsCompat.addDaysIso(todayIso, -windowDays)

        val scopedLogs = logs.filter {
            it.journeyType == journey.code &&
                (it.dateStr.isBlank() || (it.dateStr >= startIso && it.dateStr <= todayIso))
        }
        val scopedReports = reports.filter {
            it.journeyType == journey.code &&
                (it.reportDate.isBlank() || (it.reportDate >= startIso && it.reportDate <= todayIso))
        }
        val pendingReminders = reminders.filter { it.journeyType == journey.code && !it.completed }
        val completedReminders = reminders.filter { it.journeyType == journey.code && it.completed }

        val periodLabel = when (periodType) {
            SummaryPeriodType.DAILY -> "Daily • ${DateUtilsCompat.formatDisplay(todayIso)}"
            SummaryPeriodType.WEEKLY -> "Weekly (${DateUtilsCompat.formatDisplay(startIso)} – ${DateUtilsCompat.formatDisplay(todayIso)})"
            SummaryPeriodType.MONTHLY -> "Monthly (${DateUtilsCompat.formatDisplay(startIso)} – ${DateUtilsCompat.formatDisplay(todayIso)})"
        }

        val waterCount = scopedLogs.count { it.logType == "WATER" }
        val kickSessions = scopedLogs.count { it.logType == "KICK_COUNT" }
        val doctorNotes = scopedLogs.count { it.logType == "DOCTOR_NOTE" }
        val feedings = scopedLogs.count { it.logType == "FEEDING" }
        val cycleEntries = scopedLogs.count { it.logType in listOf("PERIOD", "OVULATION", "SYMPTOM") }

        val stageTextEn = when (journey) {
            JourneyType.PREGNANT -> journeyProfile?.lmpDate?.takeIf { it.isNotBlank() }?.let {
                val p = PregnancyCatalog.calculateProgress(it)
                "Week ${p.currentWeek} Day ${p.currentDayOfWeek} (Trimester ${p.trimester})"
            } ?: "Pregnancy Care"
            JourneyType.CONCEIVE -> "Trying to Conceive"
            JourneyType.IVF_IUI -> "${journeyProfile?.treatmentType ?: "IVF"} (${journeyProfile?.currentStage ?: "Active Stage"})"
            JourneyType.POSTPARTUM -> "Postpartum & Newborn Care"
        }

        val journeySpecificEn = when (journey) {
            JourneyType.PREGNANT -> "Hydration logs: $waterCount, Kick sessions: $kickSessions, Doctor check-in notes: $doctorNotes."
            JourneyType.CONCEIVE -> "Cycle/OPK entries: $cycleEntries, Doctor/clinic notes: $doctorNotes."
            JourneyType.IVF_IUI -> "Stage & symptom updates: ${scopedLogs.size}, Clinic notes: $doctorNotes."
            JourneyType.POSTPARTUM -> "Baby feedings: $feedings, Hydration logs: $waterCount, Growth/wellness logs: ${scopedLogs.size}."
        }
        val journeySpecificHi = when (journey) {
            JourneyType.PREGNANT -> "पानी लॉग: $waterCount, शिशु हलचल सत्र: $kickSessions, डॉक्टर नोट्स: $doctorNotes।"
            JourneyType.CONCEIVE -> "साइकिल/OPK प्रविष्टियाँ: $cycleEntries, क्लिनिक नोट्स: $doctorNotes।"
            JourneyType.IVF_IUI -> "उपचार अपडेट: ${scopedLogs.size}, क्लिनिक नोट्स: $doctorNotes।"
            JourneyType.POSTPARTUM -> "शिशु फीडिंग: $feedings, पानी लॉग: $waterCount, कुल स्वास्थ्य लॉग: ${scopedLogs.size}।"
        }

        val memNote = if (consentedMemories.isNotEmpty()) {
            "Consented memory facts active: ${consentedMemories.size}."
        } else {
            "No consented long-term memory stored."
        }

        val summaryEn = buildString {
            appendLine("$stageTextEn — $periodLabel")
            appendLine("Recorded check-ins & logs: ${scopedLogs.size} • Medical reports saved: ${scopedReports.size}")
            appendLine(journeySpecificEn)
            appendLine("Reminders: ${completedReminders.size} completed, ${pendingReminders.size} upcoming. $memNote")
            append("Reminder: Summary reflects your logged entries only; share with your doctor for medical decisions.")
        }

        val summaryHi = buildString {
            appendLine("${journey.titleHi} — $periodLabel")
            appendLine("कुल लॉग व चेक-इन: ${scopedLogs.size} • सेव मेडिकल रिपोर्ट्स: ${scopedReports.size}")
            appendLine(journeySpecificHi)
            appendLine("रिमाइंडर: ${completedReminders.size} पूर्ण, ${pendingReminders.size} आगामी।")
            append("सूचना: यह सारांश केवल आपके दर्ज रिकॉर्ड पर आधारित है; चिकित्सीय निर्णय डॉक्टर से पूछकर ही लें।")
        }

        val highlights = buildList {
            if (scopedReports.isNotEmpty()) add("${scopedReports.size} Report(s)")
            if (scopedLogs.isNotEmpty()) add("${scopedLogs.size} Log(s)")
            if (pendingReminders.isNotEmpty()) add("${pendingReminders.size} Upcoming Reminder(s)")
            if (consentedMemories.isNotEmpty()) add("${consentedMemories.size} Consented Memories")
        }.joinToString(" • ").ifBlank { "No entries logged in this window yet" }

        val idSlug = "${journey.code.lowercase(Locale.US)}_${periodType.code.lowercase(Locale.US)}_${todayIso.replace("-", "")}"
        return HealthSummaryRecord(
            id = idSlug,
            journeyType = journey.code,
            periodType = periodType.code,
            periodLabel = periodLabel,
            summaryEn = summaryEn,
            summaryHi = summaryHi,
            highlights = highlights,
            metricsCount = scopedLogs.size + scopedReports.size,
            generatedAtStr = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}"
        )
    }
}

/**
 * Per-user repository for Consented Long-Term Memories, Daily/Weekly/Monthly Health Summaries,
 * Persisted AI Voice Conversations, Encrypted Vault backup, and Full Privacy Deletion.
 */
class AssistantMemoryAndSummaryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val encryptedVault: LocalEncryptedVault? = null
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In required before accessing user health records.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeMemories(userId: String): Flow<List<AssistantMemoryItem>> =
        observeSubcollection(userId, "assistant_memories", AssistantMemoryItem::class.java)

    fun observeHealthSummaries(userId: String): Flow<List<HealthSummaryRecord>> =
        observeSubcollection(userId, "health_summaries", HealthSummaryRecord::class.java)

    fun observeConversations(userId: String): Flow<List<PersistedChatTurn>> =
        observeSubcollection(userId, "assistant_conversations", PersistedChatTurn::class.java)

    private fun <T : Any> observeSubcollection(
        userId: String,
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/$subcollection"
        emitAll(
            userDoc(userId).collection(subcollection)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId && (fsErr ?: error as? Exception) != null) {
                        handleFirestoreError((fsErr ?: error as Exception), OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveConsentedMemory(item: AssistantMemoryItem): Result<Unit> {
        var path = "users/unauthenticated/assistant_memories"
        return try {
            val uid = requireUserId()
            require(item.consented) { "Memory consent is required before persisting long-term memory." }
            val ref = if (item.id.isNotBlank()) {
                userDoc(uid).collection("assistant_memories").document(item.id)
            } else {
                userDoc(uid).collection("assistant_memories").document()
            }
            path = ref.path
            ref.set(item.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/unauthenticated/assistant_memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank()) { "Memory ID must not be blank" }
            val ref = userDoc(uid).collection("assistant_memories").document(memoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHealthSummary(summary: HealthSummaryRecord): Result<Unit> {
        var path = "users/unauthenticated/health_summaries"
        return try {
            val uid = requireUserId()
            val docId = summary.id.ifBlank {
                "${summary.journeyType.lowercase(Locale.US)}_${summary.periodType.lowercase(Locale.US)}_${DateUtilsCompat.todayIso().replace("-", "")}"
            }
            val ref = userDoc(uid).collection("health_summaries").document(docId)
            path = ref.path
            ref.set(summary.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun appendConversationTurn(turn: PersistedChatTurn): Result<Unit> {
        var path = "users/unauthenticated/assistant_conversations"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("assistant_conversations").document()
            path = ref.path
            ref.set(turn.toCreateMap(uid)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun syncEncryptedLocalVault(
        uid: String,
        memories: List<AssistantMemoryItem>,
        summaries: List<HealthSummaryRecord>
    ) {
        if (uid.isBlank() || encryptedVault == null) return
        val consentedPairs = memories.filter { it.consented }.map { it.factKey to it.factValue }
        val latestSummary = summaries.firstOrNull()?.summaryEn.orEmpty()
        encryptedVault.writeSensitiveBundle(
            uid = uid,
            bundle = EncryptedSensitiveBundle(
                userId = uid,
                memories = consentedPairs,
                latestSummaryText = latestSummary,
                offlineNoticeTimestamp = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}"
            )
        )
    }

    /**
     * User-controlled privacy & data deletion: permanently deletes persisted AI memories,
     * conversation history, health summaries, and local encrypted vault for the authenticated UID.
     */
    suspend fun deleteAllAssistantHistoryAndMemory(uid: String): Result<Int> {
        var path = "users/$uid"
        return try {
            val authedUid = requireUserId()
            require(authedUid == uid) { "Cannot delete another user's records" }
            var deletedCount = 0
            val collections = listOf("assistant_memories", "assistant_conversations", "health_summaries")
            for (sub in collections) {
                path = "users/$authedUid/$sub"
                val docs = userDoc(authedUid).collection(sub).get().await()
                docs.documents.forEach { d ->
                    d.reference.delete().await()
                    deletedCount++
                }
            }
            encryptedVault?.wipeUserVault(authedUid)
            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
