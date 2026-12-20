package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AccessLog
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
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

class MaaSeeCareRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val docRef = userDoc(userId)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, userId)
                    throw error
                }
        )
    }

    fun observeJourneyProfiles(userId: String): Flow<List<JourneyProfile>> =
        observeSubcollection(userId, "journey_profiles", JourneyProfile::class.java)

    fun observeMedicalReports(userId: String): Flow<List<MedicalReport>> =
        observeSubcollection(userId, "medical_reports", MedicalReport::class.java)

    fun observeDailyLogs(userId: String): Flow<List<DailyLog>> =
        observeSubcollection(userId, "daily_logs", DailyLog::class.java)

    fun observeReminders(userId: String): Flow<List<CareReminder>> =
        observeSubcollection(userId, "reminders", CareReminder::class.java)

    fun observeExpenses(userId: String): Flow<List<TreatmentExpense>> =
        observeSubcollection(userId, "expenses", TreatmentExpense::class.java)

    fun observeAccessLogs(userId: String): Flow<List<AccessLog>> =
        observeSubcollection(userId, "access_logs", AccessLog::class.java)

    fun observeRedeemedVoucherCodes(userId: String): Flow<Set<String>> = flow {
        if (userId.isBlank()) {
            emit(emptySet())
            return@flow
        }
        val path = "users/$userId/redeemed_vouchers"
        emitAll(
            userDoc(userId).collection("redeemed_vouchers")
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.getString("voucherCode")?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
                            ?: doc.id.trim().uppercase().takeIf { it.isNotEmpty() }
                    }.toSet()
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun recordRedeemedVoucherOnce(
        voucherCode: String,
        planId: String,
        orderId: String,
        discountInr: Int
    ): Result<Unit> {
        val cleanCode = voucherCode.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        if (cleanCode.length < 3) return Result.failure(IllegalArgumentException("Invalid voucher code"))
        var docPath = "users/unauthenticated/redeemed_vouchers/$cleanCode"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("redeemed_vouchers").document(cleanCode)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("Voucher $cleanCode has already been redeemed on this account."))
            }
            val payload = linkedMapOf<String, Any>(
                "userId" to uid,
                "voucherCode" to cleanCode,
                "planId" to planId.trim().take(40),
                "orderId" to orderId.trim().take(80),
                "discountInr" to discountInr.coerceIn(0, 100000),
                "redeemedAtStr" to "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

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
                    unwrapAndLog(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun allocateSequentialAccountId(): Result<String> {
        val counterRef = db.collection("system_counters").document("account_sequence")
        return try {
            requireUserId()
            val allocatedNumber = db.runTransaction { tx ->
                val snap = tx.get(counterRef)
                val assigned = if (!snap.exists()) {
                    2700001L
                } else {
                    (snap.getLong("nextNumber") ?: 2700000L) + 1L
                }
                tx.set(counterRef, mapOf("nextNumber" to assigned))
                assigned
            }.await()
            Result.success("MSC$allocatedNumber")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, counterRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveOrCreateUserProfile(profile: UserProfile): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            val existingAccountId = if (existing.exists()) existing.getString("accountId").orEmpty().trim() else ""
            val resolvedAccountId = profile.accountId.trim()
                .ifBlank { existingAccountId }
                .ifBlank { allocateSequentialAccountId().getOrDefault("MSC2700001") }
            val enrichedProfile = profile.copy(accountId = resolvedAccountId)

            if (existing.exists()) {
                val updates = enrichedProfile.toCreateMap(uid).toMutableMap().apply {
                    remove("userId")
                    remove("createdAt")
                }
                docRef.update(updates).await()
            } else {
                docRef.set(enrichedProfile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserFields(fields: Map<String, Any>): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid)
            docPath = docRef.path
            val payload = fields.toMutableMap().apply {
                remove("userId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveJourneyProfile(profileId: String, profile: JourneyProfile): Result<Unit> {
        var docPath = "users/unauthenticated/journey_profiles/$profileId"
        return try {
            val uid = requireUserId()
            require(profileId.isNotBlank()) { "Profile ID must not be blank" }
            val docRef = userDoc(uid).collection("journey_profiles").document(profileId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = profile.toCreateMap(uid).toMutableMap().apply {
                    remove("userId")
                    remove("createdAt")
                }
                docRef.update(updates).await()
            } else {
                docRef.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Preserves prior journey history permanently (never deletes or overwrites Pregnancy / Fertility / IVF data),
     * sets the new journey active, and seeds Indian immunization schedule if switching to Postpartum.
     */
    suspend fun transitionJourney(
        fromJourney: JourneyType,
        toJourney: JourneyType,
        newProfile: JourneyProfile,
        seedPostpartumVaccines: Boolean = false
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            docPath = userDoc(uid).path

            // 1. Archive previous active journey profile without deleting or overwriting its records
            val oldId = "${fromJourney.code.lowercase()}_active"
            val oldRef = userDoc(uid).collection("journey_profiles").document(oldId)
            val oldSnap = oldRef.get().await()
            if (oldSnap.exists() && fromJourney != toJourney) {
                oldRef.update(
                    mapOf(
                        "status" to "ARCHIVED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 2. Save new journey profile as separate document
            val newId = "${toJourney.code.lowercase()}_active"
            val newRef = userDoc(uid).collection("journey_profiles").document(newId)
            val newSnap = newRef.get().await()
            val activeModel = newProfile.copy(journeyType = toJourney.code, status = "ACTIVE")
            if (newSnap.exists()) {
                val updates = activeModel.toCreateMap(uid).toMutableMap().apply {
                    remove("userId")
                    remove("createdAt")
                }
                newRef.update(updates).await()
            } else {
                newRef.set(activeModel.toCreateMap(uid)).await()
            }

            // 3. Update root UserProfile activeJourney
            userDoc(uid).update(
                mapOf(
                    "activeJourney" to toJourney.code,
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 4. Seed configurable Indian Immunization reminders for newborn if transitioning to Postpartum
            if (seedPostpartumVaccines && toJourney == JourneyType.POSTPARTUM) {
                val dob = newProfile.babyDob.ifBlank { newProfile.deliveryDate }.ifBlank { DateUtilsCompat.todayIso() }
                syncPostpartumVaccineScheduleInternal(uid, dob)
            }

            // 5. Record access & transition audit log
            addAccessLog(
                AccessLog(
                    actorRole = "PATIENT",
                    action = "Transitioned journey from ${fromJourney.code} to ${toJourney.code} (history preserved)",
                    scope = toJourney.code,
                    timestampStr = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}"
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncPostpartumVaccineSchedule(babyDobIso: String): Result<Unit> {
        val cleanDob = babyDobIso.trim()
        if (DateUtilsCompat.parseIso(cleanDob) == null) return Result.success(Unit)
        var docPath = "users/unauthenticated/reminders"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/reminders"
            syncPostpartumVaccineScheduleInternal(uid, cleanDob)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun syncPostpartumVaccineScheduleInternal(uid: String, dobIso: String) {
        if (DateUtilsCompat.parseIso(dobIso) == null) return
        for (vax in FertilityAndTreatmentCatalog.indianImmunizationSchedule) {
            val remId = "vax_${vax.code.lowercase()}"
            val remRef = userDoc(uid).collection("reminders").document(remId)
            val snap = remRef.get().await()
            val expectedDue = DateUtilsCompat.addDaysIso(dobIso, vax.dueDaysFromBirth)
            if (!snap.exists()) {
                val rem = CareReminder(
                    journeyType = JourneyType.POSTPARTUM.code,
                    reminderType = "VACCINATION",
                    title = vax.nameEn,
                    scheduleText = vax.ageLabelEn,
                    dueDate = expectedDue,
                    notes = vax.nameHi,
                    completed = false,
                    doctorConfirmed = false
                )
                remRef.set(rem.toCreateMap(uid)).await()
            } else {
                val existingCompleted = snap.getBoolean("completed") == true
                val existingConfirmed = snap.getBoolean("doctorConfirmed") == true
                val existingDue = snap.getString("dueDate").orEmpty()
                if (!existingCompleted && !existingConfirmed && existingDue != expectedDue) {
                    remRef.update(
                        mapOf(
                            "dueDate" to expectedDue,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
    }

    suspend fun addMedicalReport(report: MedicalReport): Result<Unit> =
        addDoc("medical_reports", report.toCreateMap(requireUserId()))

    suspend fun deleteMedicalReport(reportId: String): Result<Unit> =
        deleteSubDoc("medical_reports", reportId)

    suspend fun addDailyLog(log: DailyLog): Result<Unit> =
        addDoc("daily_logs", log.toCreateMap(requireUserId()))

    suspend fun upsertDailyLog(docId: String, log: DailyLog): Result<Unit> {
        var docPath = "users/unauthenticated/daily_logs/$docId"
        return try {
            val uid = requireUserId()
            val safeId = docId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            require(safeId.isNotBlank()) { "Document ID must not be blank" }
            val docRef = userDoc(uid).collection("daily_logs").document(safeId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = log.toCreateMap(uid).toMutableMap().apply {
                    remove("userId")
                    remove("createdAt")
                    remove("journeyType")
                    remove("logType")
                }
                docRef.update(updates).await()
            } else {
                docRef.set(log.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDailyLog(logId: String): Result<Unit> =
        deleteSubDoc("daily_logs", logId)

    suspend fun addReminder(reminder: CareReminder): Result<Unit> =
        addDoc("reminders", reminder.toCreateMap(requireUserId()))

    suspend fun toggleReminderComplete(reminderId: String, completed: Boolean): Result<Unit> =
        updateSubDoc("reminders", reminderId, mapOf("completed" to completed))

    suspend fun toggleDoctorConfirmed(reminderId: String, confirmed: Boolean): Result<Unit> =
        updateSubDoc("reminders", reminderId, mapOf("doctorConfirmed" to confirmed))

    suspend fun deleteReminder(reminderId: String): Result<Unit> =
        deleteSubDoc("reminders", reminderId)

    suspend fun addExpense(expense: TreatmentExpense): Result<Unit> =
        addDoc("expenses", expense.toCreateMap(requireUserId()))

    suspend fun deleteExpense(expenseId: String): Result<Unit> =
        deleteSubDoc("expenses", expenseId)

    suspend fun addAccessLog(log: AccessLog): Result<Unit> =
        addDoc("access_logs", log.toCreateMap(requireUserId()))

    /**
     * Google Play Account Deletion Policy & India DPDP Act §12 (Right to Erasure):
     * Permanently deletes all user-owned health records across all 9 Firestore subcollections
     * and the root user document for the authenticated UID.
     */
    suspend fun deleteEntireAccountAndAllData(uid: String): Result<Int> {
        var docPath = "users/$uid"
        return try {
            val authedUid = requireUserId()
            require(authedUid == uid) { "Cannot delete another user's account records." }
            var deletedCount = 0
            val allSubcollections = listOf(
                "journey_profiles",
                "medical_reports",
                "daily_logs",
                "reminders",
                "expenses",
                "access_logs",
                "assistant_memories",
                "health_summaries",
                "assistant_conversations"
            )
            for (sub in allSubcollections) {
                docPath = "users/$authedUid/$sub"
                val snap = userDoc(authedUid).collection(sub).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                    deletedCount++
                }
            }
            docPath = userDoc(authedUid).path
            if (userDoc(authedUid).get().await().exists()) {
                userDoc(authedUid).delete().await()
                deletedCount++
            }
            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun addDoc(subcollection: String, payload: Map<String, Any>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$subcollection"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection(subcollection).document()
            docPath = docRef.path
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun updateSubDoc(
        subcollection: String,
        docId: String,
        fields: Map<String, Any>
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$subcollection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID must not be blank" }
            val docRef = userDoc(uid).collection(subcollection).document(docId)
            docPath = docRef.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun deleteSubDoc(subcollection: String, docId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$subcollection/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank()) { "Document ID must not be blank" }
            val docRef = userDoc(uid).collection(subcollection).document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
