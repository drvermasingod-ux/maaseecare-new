package com.example.data.model

import androidx.compose.runtime.Immutable
import com.example.core.AppLang
import com.example.core.tr

enum class FamilyRelation(val code: String, val labelEn: String, val labelHi: String) {
    HUSBAND("HUSBAND", "Husband / Partner", "पति / पार्टनर"),
    MOTHER("MOTHER", "Mother / Mother-in-Law", "माँ / सासू माँ"),
    CAREGIVER("CAREGIVER", "Sister / Family Caregiver", "बहन / परिवार सदस्य");

    fun label(lang: AppLang): String = tr(lang, labelEn, labelHi)

    companion object {
        fun fromCode(code: String?): FamilyRelation =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: CAREGIVER
    }
}

@Immutable
data class FamilyPermissions(
    val reports: Boolean = true,
    val reminders: Boolean = true,
    val appointments: Boolean = true,
    val expenses: Boolean = false,
    val sos: Boolean = true,
    val cycleAndIvf: Boolean = true,
    val contractionAndBag: Boolean = true
)

@Immutable
data class FamilyMemberSeat(
    val inviteCode: String = "",
    val memberId: String = "",
    val uid: String = "",
    val name: String = "",
    val relation: FamilyRelation = FamilyRelation.HUSBAND,
    val email: String = "",
    val phone: String = "",
    val status: String = "PENDING", // PENDING | ACTIVE | PAUSED
    val permissions: FamilyPermissions = FamilyPermissions(),
    val createdAt: String = "",
    val joinedAt: String = ""
)

@Immutable
data class FamilyCareNote(
    val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val relation: String = "HUSBAND",
    val kind: String = "QUICK_STATUS",
    val message: String = "",
    val createdAt: String = ""
)

@Immutable
data class FamilyReminderItem(
    val id: String = "",
    val title: String = "",
    val type: String = "MEDICINE",
    val time: String = "",
    val completed: Boolean = false,
    val dueDate: String = "",
    val missedEscalation: Boolean = false
)

@Immutable
data class FamilySharedReport(
    val id: String = "",
    val title: String = "",
    val date: String = "",
    val summary: String = "",
    val journeyType: String = "PREGNANT"
)

@Immutable
data class FamilyBagItem(
    val id: String = "",
    val title: String = "",
    val packed: Boolean = false
)

@Immutable
data class FamilySharedSnapshot(
    val activeJourney: String = "PREGNANT",
    val ownerName: String = "",
    val ownerAccountId: String = "",
    val stageTitle: String = "",
    val stageSubtitle: String = "",
    val journeyHighlights: List<String> = emptyList(),
    val husbandTip: String = "",
    val elderHindiSummary: String = "",
    val doctorName: String = "",
    val hospitalName: String = "",
    val bloodGroup: String = "",
    val allergies: String = "",
    val emergencyContact: String = "",
    val reminders: List<FamilyReminderItem> = emptyList(),
    val reports: List<FamilySharedReport> = emptyList(),
    val hospitalBagPackedCount: Int? = null,
    val hospitalBagTotalCount: Int? = null,
    val hospitalBagItems: List<FamilyBagItem> = emptyList(),
    val contractionActive: Boolean = false,
    val contractionElapsedSec: Int = 0,
    val contractionAvgIntervalMin: Int = 0,
    val contractionCount: Int = 0,
    val contractionAlertReady: Boolean = false,
    val ivfTriggerTime: String = "",
    val ivfStage: String = "",
    val ttcFertileWindow: String = "",
    val postpartumLastFeed: String = "",
    val postpartumLastDiaper: String = "",
    val expensesTotalInr: Int? = null,
    val sosAlertActive: Boolean = false,
    val updatedAt: String = ""
)

@Immutable
data class FamilyLinkInfo(
    val ownerUid: String = "",
    val ownerAccountId: String = "",
    val ownerName: String = "",
    val memberId: String = "",
    val relation: FamilyRelation = FamilyRelation.HUSBAND,
    val memberName: String = "",
    val inviteCode: String = "",
    val joinedAt: String = ""
)

@Immutable
data class FamilyUpgradeSuggestion(
    val planId: String = "FAMILY_CIRCLE_PLAN",
    val title: String = "Family Circle Plan (3 Shares)",
    val amountInr: Int = 799,
    val durationDays: Int = 90,
    val maxSharedMembers: Int = 3
)

@Immutable
data class FamilyCircleState(
    val ownerUid: String = "",
    val ownerAccountId: String = "",
    val activePlanId: String = "",
    val activePlanTitle: String = "",
    val isActivePlan: Boolean = false,
    val partnerSharingAllowed: Boolean = false,
    val seatLimit: Int = 0,
    val usedSeats: Int = 0,
    val availableSeats: Int = 0,
    val canInviteMore: Boolean = false,
    val upgradeSuggestion: FamilyUpgradeSuggestion? = null,
    val members: List<FamilyMemberSeat> = emptyList(),
    val careNotes: List<FamilyCareNote> = emptyList(),
    val linkedMembership: FamilyLinkInfo? = null
)

@Immutable
data class FamilyFeedState(
    val link: FamilyLinkInfo = FamilyLinkInfo(),
    val member: FamilyMemberSeat = FamilyMemberSeat(),
    val ownerPlanTitle: String = "",
    val snapshot: FamilySharedSnapshot = FamilySharedSnapshot(),
    val careNotes: List<FamilyCareNote> = emptyList()
)

@Immutable
data class FamilyInviteOutcome(
    val ok: Boolean = false,
    val member: FamilyMemberSeat? = null,
    val errorCode: String = "",
    val message: String = "",
    val upgradeSuggestion: FamilyUpgradeSuggestion? = null
)
