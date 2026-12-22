package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.Settings
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLang
import com.example.core.AppSecurityShield
import com.example.core.CelebrationMemory
import com.example.core.ComplianceAndDpdpCatalog
import com.example.core.FeaturePreferencesStore
import com.example.core.LocalEncryptedVault
import com.example.core.MilestoneCelebrationEvent
import com.example.core.MilestoneCelebrationHelper
import com.example.core.PlanVoiceIntent
import com.example.core.ReminderNotificationHelper
import com.example.core.RemoteFreeTrialConfig
import com.example.core.RemoteTrialStatus
import com.example.core.TrialCountdownState
import com.example.core.TrialVoiceAssistantHelper
import com.example.core.tr
import com.example.data.firebase.signOut
import com.example.data.model.AccessLog
import com.example.data.model.AdminFeatureControls
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.MembershipPlan
import com.example.data.model.PaymentBackendHealth
import com.example.data.model.PaymentGateway
import com.example.data.model.PaymentGatewayConfig
import com.example.data.model.PaymentOrderSession
import com.example.data.model.PaymentUiState
import com.example.data.model.PlanAccessSpec
import com.example.data.model.PlanCatalogItem
import com.example.data.model.PregnancyCatalog
import com.example.data.model.ReferralValidationResult
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.example.data.model.FamilyBagItem
import com.example.data.model.FamilyCircleState
import com.example.data.model.FamilyFeedState
import com.example.data.model.FamilyInviteOutcome
import com.example.data.model.FamilyPermissions
import com.example.data.model.FamilyRelation
import com.example.data.model.FamilyReminderItem
import com.example.data.model.FamilySharedReport
import com.example.data.model.FamilySharedSnapshot
import com.example.data.repository.AdminStaffSession
import com.example.data.repository.AiCareRepository
import com.example.data.repository.AssistantMemoryAndSummaryRepository
import com.example.data.repository.FamilyCircleRepository
import com.example.data.repository.JourneyAutoDetectResult
import com.example.data.repository.JourneyAutoDetectorHelper
import com.example.data.repository.JourneyCorrectionSuggestion
import com.example.data.repository.MaaSeeCareRepository
import com.example.data.repository.OcrReportAnalysis
import com.example.data.repository.PaymentGatewayRepository
import com.example.data.repository.ReferEarnRepository
import com.example.data.repository.ReferEarnStatus
import com.example.data.repository.RemoteApkStatus
import com.example.data.repository.RemoteCampaign
import com.example.data.repository.RemoteControlRepository
import com.example.data.repository.RemoteSecurityStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val timestamp: String = DateUtilsCompat.nowTime()
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val partialText: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

sealed interface OcrUiState {
    data object Idle : OcrUiState
    data object Analyzing : OcrUiState
    data class Success(val analysis: OcrReportAnalysis, val silentSave: Boolean = false) : OcrUiState
    data class Error(val message: String) : OcrUiState
}

enum class AiNavAction {
    OPEN_CAMERA_FOR_REPORT,
    OPEN_REPORTS,
    OPEN_PAYMENT_CHECKOUT
}

class MainViewModel(
    private val appContext: Context,
    private val prefsStore: FeaturePreferencesStore,
    private val repository: MaaSeeCareRepository,
    private val memoryRepository: AssistantMemoryAndSummaryRepository,
    private val aiRepository: AiCareRepository,
    val currentUserId: String,
    private val paymentRepository: PaymentGatewayRepository = PaymentGatewayRepository(),
    private val remoteControlRepository: RemoteControlRepository = RemoteControlRepository(),
    private val familyRepository: FamilyCircleRepository = FamilyCircleRepository(),
    private val referEarnRepository: ReferEarnRepository = ReferEarnRepository()
) : ViewModel() {

    private companion object {
        const val TAG = "MaaSeeCareVM"
        const val STOP_TIMEOUT_MS = 5000L
        const val FREE_DAILY_AI_LIMIT = 5
    }

    private fun <T> Flow<T>.toUiStateFlow(): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream observation error", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load records"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .onEach { prof ->
                if (prof != null) {
                    withContext(Dispatchers.Default) {
                        val activeJ = JourneyType.fromCode(prof.activeJourney)
                        ReminderNotificationHelper.scheduleDailyVoiceCheckInAlarm(
                            context = appContext,
                            enabled = prof.voiceAssistantEnabled,
                            slot = prof.voiceScheduleSlot,
                            babyNickname = prof.babyNickname,
                            lang = AppLang.fromCode(prof.language),
                            customTimeText = prof.voiceReminderTime,
                            journeyLabel = activeJ.titleEn
                        )
                    }
                    sendLiveHeartbeat(prof)
                }
            }
            .toUiStateFlow()

    val journeyProfilesState: StateFlow<UiState<List<JourneyProfile>>> =
        repository.observeJourneyProfiles(currentUserId).toUiStateFlow()

    val reportsState: StateFlow<UiState<List<MedicalReport>>> =
        repository.observeMedicalReports(currentUserId).toUiStateFlow()

    val dailyLogsState: StateFlow<UiState<List<DailyLog>>> =
        repository.observeDailyLogs(currentUserId).toUiStateFlow()

    val remindersState: StateFlow<UiState<List<CareReminder>>> =
        repository.observeReminders(currentUserId)
            .onEach { list ->
                withContext(Dispatchers.Default) {
                    list.forEach { rem ->
                        ReminderNotificationHelper.scheduleReminderAlarm(appContext, rem)
                    }
                }
            }
            .toUiStateFlow()

    val expensesState: StateFlow<UiState<List<TreatmentExpense>>> =
        repository.observeExpenses(currentUserId).toUiStateFlow()

    val accessLogsState: StateFlow<UiState<List<AccessLog>>> =
        repository.observeAccessLogs(currentUserId).toUiStateFlow()

    val redeemedVoucherCodesState: StateFlow<Set<String>> =
        repository.observeRedeemedVoucherCodes(currentUserId)
            .catch { emit(emptySet()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptySet()
            )

    val featureControls: StateFlow<AdminFeatureControls> =
        prefsStore.featureControlsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AdminFeatureControls()
        )

    private val _chatMessagesByJourney = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    val chatMessagesByJourney: StateFlow<Map<String, List<ChatMessage>>> = _chatMessagesByJourney.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    private val _ocrUiState = MutableStateFlow<OcrUiState>(OcrUiState.Idle)
    val ocrUiState: StateFlow<OcrUiState> = _ocrUiState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingNavAction = MutableStateFlow<AiNavAction?>(null)
    val pendingNavAction: StateFlow<AiNavAction?> = _pendingNavAction.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    val paymentConfig: StateFlow<PaymentGatewayConfig> =
        prefsStore.paymentConfigFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = PaymentGatewayConfig()
        )

    private val _paymentUiState = MutableStateFlow<PaymentUiState>(PaymentUiState.Idle)
    val paymentUiState: StateFlow<PaymentUiState> = _paymentUiState.asStateFlow()

    private val _backendHealth = MutableStateFlow<PaymentBackendHealth?>(null)
    val backendHealth: StateFlow<PaymentBackendHealth?> = _backendHealth.asStateFlow()

    private val _checkingBackendHealth = MutableStateFlow(false)
    val checkingBackendHealth: StateFlow<Boolean> = _checkingBackendHealth.asStateFlow()

    private val _voucherValidation = MutableStateFlow<com.example.data.model.VoucherValidationResult?>(null)
    val voucherValidation: StateFlow<com.example.data.model.VoucherValidationResult?> = _voucherValidation.asStateFlow()

    private val _validatingVoucher = MutableStateFlow(false)
    val validatingVoucher: StateFlow<Boolean> = _validatingVoucher.asStateFlow()

    private val _referralValidation = MutableStateFlow<ReferralValidationResult?>(null)
    val referralValidation: StateFlow<ReferralValidationResult?> = _referralValidation.asStateFlow()

    private val _validatingReferral = MutableStateFlow(false)
    val validatingReferral: StateFlow<Boolean> = _validatingReferral.asStateFlow()

    private val _remoteApkStatus = MutableStateFlow<RemoteApkStatus?>(null)
    val remoteApkStatus: StateFlow<RemoteApkStatus?> = _remoteApkStatus.asStateFlow()

    private val _clockTickMs = MutableStateFlow(System.currentTimeMillis())
    val clockTickMs: StateFlow<Long> = _clockTickMs.asStateFlow()

    private val _remoteCampaigns = MutableStateFlow<List<RemoteCampaign>>(emptyList())
    val remoteCampaigns: StateFlow<List<RemoteCampaign>> = _remoteCampaigns.asStateFlow()

    private val _dismissedCampaignIds = MutableStateFlow<Set<String>>(emptySet())
    val dismissedCampaignIds: StateFlow<Set<String>> = _dismissedCampaignIds.asStateFlow()

    private val _remoteSecurityStatus = MutableStateFlow(RemoteSecurityStatus())
    val remoteSecurityStatus: StateFlow<RemoteSecurityStatus> = _remoteSecurityStatus.asStateFlow()

    private val _remotePlans = MutableStateFlow(PlanCatalogItem.defaultCatalog())
    val remotePlans: StateFlow<List<PlanCatalogItem>> = _remotePlans.asStateFlow()

    private val _remoteFreeTrialConfig = MutableStateFlow(RemoteFreeTrialConfig())
    val remoteFreeTrialConfig: StateFlow<RemoteFreeTrialConfig> = _remoteFreeTrialConfig.asStateFlow()

    private val _remoteTrialStatus = MutableStateFlow<RemoteTrialStatus?>(null)
    val remoteTrialStatus: StateFlow<RemoteTrialStatus?> = _remoteTrialStatus.asStateFlow()

    val lastTrialVoiceMarkerState: StateFlow<Pair<String, Int>> =
        prefsStore.lastTrialVoiceMarkerFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = "" to -1
        )

    private val _familyCircleState = MutableStateFlow<FamilyCircleState?>(null)
    val familyCircleState: StateFlow<FamilyCircleState?> = _familyCircleState.asStateFlow()

    private val _familyFeedState = MutableStateFlow<FamilyFeedState?>(null)
    val familyFeedState: StateFlow<FamilyFeedState?> = _familyFeedState.asStateFlow()

    private val _familyBusy = MutableStateFlow(false)
    val familyBusy: StateFlow<Boolean> = _familyBusy.asStateFlow()

    private val _familyInviteOutcome = MutableStateFlow<FamilyInviteOutcome?>(null)
    val familyInviteOutcome: StateFlow<FamilyInviteOutcome?> = _familyInviteOutcome.asStateFlow()

    private val _familyError = MutableStateFlow<String?>(null)
    val familyError: StateFlow<String?> = _familyError.asStateFlow()

    private val _referEarnState = MutableStateFlow<ReferEarnStatus?>(null)
    val referEarnState: StateFlow<ReferEarnStatus?> = _referEarnState.asStateFlow()

    private val _referEarnBusy = MutableStateFlow(false)
    val referEarnBusy: StateFlow<Boolean> = _referEarnBusy.asStateFlow()

    private val _pendingCelebration = MutableStateFlow<MilestoneCelebrationEvent?>(null)
    val pendingCelebration: StateFlow<MilestoneCelebrationEvent?> = _pendingCelebration.asStateFlow()

    val celebrationMemoriesState: StateFlow<List<CelebrationMemory>> =
        prefsStore.celebrationMemoriesFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val _companionModeActive = MutableStateFlow(false)
    val companionModeActive: StateFlow<Boolean> = _companionModeActive.asStateFlow()

    private val _preselectedPaymentPlanId = MutableStateFlow<String?>(null)
    val preselectedPaymentPlanId: StateFlow<String?> = _preselectedPaymentPlanId.asStateFlow()

    private val _preselectedVoucherCode = MutableStateFlow<String?>(null)
    val preselectedVoucherCode: StateFlow<String?> = _preselectedVoucherCode.asStateFlow()

    private val _pendingJourneyCorrection = MutableStateFlow<JourneyCorrectionSuggestion?>(null)
    val pendingJourneyCorrection: StateFlow<JourneyCorrectionSuggestion?> = _pendingJourneyCorrection.asStateFlow()

    private val _adminStaffSession = MutableStateFlow<AdminStaffSession?>(null)
    val adminStaffSession: StateFlow<AdminStaffSession?> = _adminStaffSession.asStateFlow()

    private val _adminLoginBusy = MutableStateFlow(false)
    val adminLoginBusy: StateFlow<Boolean> = _adminLoginBusy.asStateFlow()

    private val _adminLoginError = MutableStateFlow<String?>(null)
    val adminLoginError: StateFlow<String?> = _adminLoginError.asStateFlow()

    val dailyAiQuotaState: StateFlow<Pair<String, Int>> =
        prefsStore.dailyAiQuotaFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = "" to 0
        )

    private var snapshotSyncJob: Job? = null
    private var lastHeartbeatAtMs: Long = 0L
    private var lastHeartbeatSignature: String = ""

    init {
        viewModelScope.launch {
            runCatching { prefsStore.getOrCreateInstallId() }
            syncFromWebAdmin(notifyUser = false)
            val (pendingCode, pendingName) = runCatching {
                prefsStore.pendingFamilyInviteFlow.first()
            }.getOrDefault("" to "")
            if (pendingCode.isNotBlank()) {
                val prof = (userProfileState.value as? UiState.Success)?.data
                val resolvedName = pendingName.ifBlank { prof?.fullName.orEmpty() }
                joinFamilyCircle(
                    inviteCode = pendingCode,
                    memberName = resolvedName,
                    lang = AppLang.EN,
                    fromPendingPref = true
                )
            } else {
                refreshFamilyCircle()
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(45_000L)
                if (_companionModeActive.value || _familyCircleState.value?.linkedMembership != null) {
                    refreshFamilyFeedInternal(silent = true)
                }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(20_000L)
                _clockTickMs.value = System.currentTimeMillis()
                syncFromWebAdmin(notifyUser = false)
                val profNow = (userProfileState.value as? UiState.Success)?.data
                if (profNow != null) {
                    sendLiveHeartbeat(profNow)
                }
            }
        }
    }

    fun triggerLiveResumeSync() {
        _clockTickMs.value = System.currentTimeMillis()
        syncFromWebAdmin(notifyUser = false)
        val profNow = (userProfileState.value as? UiState.Success)?.data
        if (profNow != null) {
            sendLiveHeartbeat(profNow)
        }
        refreshReferEarnStatus()
    }

    fun dismissCelebration() {
        _pendingCelebration.value = null
    }

    fun replayCelebration(event: MilestoneCelebrationEvent) {
        _pendingCelebration.value = event
    }

    fun refreshReferEarnStatus() {
        val workerUrl = paymentConfig.value.cloudflareWorkerUrl.trim()
        if (!workerUrl.startsWith("https://", ignoreCase = true)) return
        if (_referEarnBusy.value) return
        viewModelScope.launch {
            _referEarnBusy.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                if (idToken.isBlank()) return@launch
                referEarnRepository.fetchStatus(workerUrl, idToken)
                    .onSuccess { status -> _referEarnState.value = status }
                    .onFailure { err -> Log.d(TAG, "Refer & Earn status skipped: ${err.localizedMessage}") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.d(TAG, "Refer & Earn refresh error: ${e.localizedMessage}")
            } finally {
                _referEarnBusy.value = false
            }
        }
    }

    val assistantCoordinator: AssistantCoordinator = AssistantCoordinator(
        appContext = appContext,
        scope = viewModelScope,
        currentUserId = currentUserId,
        prefsStore = prefsStore,
        repository = repository,
        memoryRepository = memoryRepository,
        aiRepository = aiRepository,
        onBanner = { msg -> _statusBanner.value = msg },
        onNavAction = { nav -> _pendingNavAction.value = nav },
        onOpenPaymentPlan = { planId ->
            _preselectedPaymentPlanId.value = planId.trim().uppercase()
            _preselectedVoucherCode.value = null
            _pendingNavAction.value = AiNavAction.OPEN_PAYMENT_CHECKOUT
        },
        onOpenPaymentPlanWithCoupon = { planId, couponCode ->
            val cleanPlanId = planId.trim().uppercase()
            val cleanCoupon = couponCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
            _preselectedPaymentPlanId.value = cleanPlanId
            _preselectedVoucherCode.value = cleanCoupon
            _pendingNavAction.value = AiNavAction.OPEN_PAYMENT_CHECKOUT
            if (cleanCoupon != null) {
                val targetPlan = _remotePlans.value.firstOrNull { it.id.equals(cleanPlanId, ignoreCase = true) }
                    ?: PlanCatalogItem.defaultCatalog().firstOrNull { it.id.equals(cleanPlanId, ignoreCase = true) }
                if (targetPlan != null) {
                    applyVoucherCode(targetPlan, cleanCoupon, AppLang.EN)
                }
            }
        },
        onTrialEvent = { eventName, daysLeft ->
            reportTrialEventAsync(eventName, daysLeft)
        }
    )

    private fun appendJourneyChatMessage(journey: JourneyType, msg: ChatMessage) {
        val currentMap = _chatMessagesByJourney.value.toMutableMap()
        val list = (currentMap[journey.code] ?: emptyList()) + msg
        currentMap[journey.code] = list
        _chatMessagesByJourney.value = currentMap
        _chatMessages.value = list
    }

    fun clearAllJourneyChats() {
        _chatMessagesByJourney.value = emptyMap()
        _chatMessages.value = emptyList()
    }

    // Persistent Kick Counter & Contraction Timer state (survives tab switching)
    private val _kickCount = MutableStateFlow(0)
    val kickCount: StateFlow<Int> = _kickCount.asStateFlow()

    private val _kickRunning = MutableStateFlow(false)
    val kickRunning: StateFlow<Boolean> = _kickRunning.asStateFlow()

    private val _kickElapsedSec = MutableStateFlow(0)
    val kickElapsedSec: StateFlow<Int> = _kickElapsedSec.asStateFlow()

    private var kickTimerJob: Job? = null

    private val _contractionActiveStartMs = MutableStateFlow(0L)
    val contractionActiveStartMs: StateFlow<Long> = _contractionActiveStartMs.asStateFlow()

    private val _contractionElapsedSec = MutableStateFlow(0)
    val contractionElapsedSec: StateFlow<Int> = _contractionElapsedSec.asStateFlow()

    private val _contractionDurations = MutableStateFlow<List<Int>>(emptyList())
    val contractionDurations: StateFlow<List<Int>> = _contractionDurations.asStateFlow()

    private val _contractionIntervals = MutableStateFlow<List<Int>>(emptyList())
    val contractionIntervals: StateFlow<List<Int>> = _contractionIntervals.asStateFlow()

    private var contractionLastStartMs = 0L
    private var contractionTimerJob: Job? = null

    // Per-report multilingual translations cache ("${reportId}_${langCode}" -> summary)
    private val _reportTranslations = MutableStateFlow<Map<String, String>>(emptyMap())
    val reportTranslations: StateFlow<Map<String, String>> = _reportTranslations.asStateFlow()

    private val _translatingReportKey = MutableStateFlow<String?>(null)
    val translatingReportKey: StateFlow<String?> = _translatingReportKey.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun triggerNavAction(action: AiNavAction) {
        _pendingNavAction.value = action
    }

    fun consumeNavAction() {
        _pendingNavAction.value = null
    }

    fun updateFeatureControls(updated: AdminFeatureControls) {
        viewModelScope.launch {
            prefsStore.saveFeatureControls(updated)
        }
    }

    fun savePaymentConfig(config: PaymentGatewayConfig, lang: AppLang) {
        val sanitized = config.copy(
            cloudflareWorkerUrl = paymentRepository.normalizeWorkerBaseUrl(config.cloudflareWorkerUrl),
            enabledGateways = config.enabledGateways.ifEmpty { setOf(PaymentGateway.UPI) },
            merchantDisplayName = config.merchantDisplayName.trim().ifBlank { "Maa See Care" },
            fallbackUpiVpa = config.fallbackUpiVpa.trim()
        )
        viewModelScope.launch {
            prefsStore.savePaymentConfig(sanitized)
            _statusBanner.value = tr(
                lang,
                "Payment gateway configuration saved.",
                "पेमेंट गेटवे सेटिंग्स सेव हो गई हैं।"
            )
            if (sanitized.hasCloudflareBackend) {
                refreshCloudflarePaymentHealth(sanitized.cloudflareWorkerUrl)
            } else {
                _backendHealth.value = null
            }
        }
    }

    fun refreshCloudflarePaymentHealth(workerUrlOverride: String? = null) {
        val targetUrl = paymentRepository.normalizeWorkerBaseUrl(
            workerUrlOverride ?: paymentConfig.value.cloudflareWorkerUrl
        )
        if (!targetUrl.startsWith("https://", ignoreCase = true)) {
            _backendHealth.value = PaymentBackendHealth(
                ok = false,
                errorMessage = "Enter your Cloudflare Worker HTTPS URL first (e.g. https://maaseecare-pay.<subdomain>.workers.dev)."
            )
            return
        }
        viewModelScope.launch {
            _checkingBackendHealth.value = true
            try {
                _backendHealth.value = paymentRepository.fetchBackendCapabilities(targetUrl)
            } finally {
                _checkingBackendHealth.value = false
            }
        }
    }

    fun syncFromWebAdmin(notifyUser: Boolean = true, workerUrlOverride: String? = null) {
        viewModelScope.launch {
            runCatching { prefsStore.getOrCreateInstallId() }
            val currentPay = prefsStore.paymentConfigFlow.first()
            val targetUrl = paymentRepository.normalizeWorkerBaseUrl(
                workerUrlOverride ?: currentPay.cloudflareWorkerUrl
            )
            if (!targetUrl.startsWith("https://", ignoreCase = true)) {
                if (notifyUser) {
                    _statusBanner.value = "Set Cloudflare Worker HTTPS URL first to sync from Web Admin."
                }
                return@launch
            }
            val currentGov = prefsStore.aiGovernanceConfigFlow.first()
            val res = remoteControlRepository.fetchRemoteConfig(
                baseUrl = targetUrl,
                currentGovernance = currentGov,
                currentPaymentConfig = currentPay
            )
            res.onSuccess { bundle ->
                _remoteApkStatus.value = bundle.apkStatus
                _remoteSecurityStatus.value = bundle.securityStatus
                _remoteCampaigns.value = bundle.activeCampaigns
                _remotePlans.value = bundle.plans.ifEmpty { PlanCatalogItem.defaultCatalog() }
                _remoteFreeTrialConfig.value = bundle.freeTrialConfig
                val profForTrial = (userProfileState.value as? UiState.Success)?.data
                if (profForTrial != null) {
                    syncTrialCountdownNotifications(profForTrial)
                }
                dispatchUnseenCampaignNotifications(bundle.activeCampaigns)
                prefsStore.saveFeatureControls(bundle.featureControls)
                prefsStore.saveAiGovernanceConfig(bundle.aiGovernance)
                prefsStore.savePaymentConfig(
                    currentPay.copy(
                        cloudflareWorkerUrl = targetUrl,
                        enabledGateways = bundle.paymentGateways,
                        primaryGateway = bundle.primaryGateway,
                        merchantDisplayName = bundle.merchantDisplayName,
                        fallbackUpiVpa = bundle.fallbackUpiVpa
                    )
                )
                if (notifyUser) {
                    _statusBanner.value = "Synced APK controls, campaigns & security from Admin Web Portal."
                }
            }.onFailure { err ->
                if (notifyUser) {
                    _statusBanner.value = err.localizedMessage ?: "Could not sync from Web Admin."
                }
            }
        }
    }

    private suspend fun dispatchUnseenCampaignNotifications(campaigns: List<RemoteCampaign>) {
        if (campaigns.isEmpty()) return
        val seenIds = runCatching { prefsStore.seenCampaignIdsFlow.first() }.getOrDefault(emptySet())
        campaigns.forEach { campaign ->
            if (campaign.id.isNotBlank() && campaign.id !in seenIds) {
                runCatching {
                    ReminderNotificationHelper.showReminderNotification(
                        context = appContext,
                        title = campaign.title,
                        body = campaign.body,
                        notificationId = campaign.id.hashCode()
                    )
                }
                runCatching { prefsStore.markCampaignSeen(campaign.id) }
            }
        }
    }

    fun dismissCampaign(campaignId: String) {
        val clean = campaignId.trim()
        if (clean.isNotEmpty()) {
            _dismissedCampaignIds.value = _dismissedCampaignIds.value + clean
        }
    }

    private fun sendLiveHeartbeat(profile: UserProfile?) {
        val sig = "${profile?.userId}|${profile?.activeJourney}|${profile?.membershipTier}|${profile?.activePlanId}|${profile?.unlockedJourneys}|${profile?.planActivatedAt}"
        val nowMs = System.currentTimeMillis()
        if (sig == lastHeartbeatSignature && (nowMs - lastHeartbeatAtMs) < 15_000L) {
            return
        }
        lastHeartbeatSignature = sig
        lastHeartbeatAtMs = nowMs

        viewModelScope.launch {
            val currentPay = prefsStore.paymentConfigFlow.first()
            val targetUrl = paymentRepository.normalizeWorkerBaseUrl(currentPay.cloudflareWorkerUrl)
            if (!targetUrl.startsWith("https://", ignoreCase = true)) return@launch
            val installId = prefsStore.getOrCreateInstallId()
            val pendingRef = runCatching { prefsStore.pendingReferralCodeFlow.first() }.getOrDefault("")
            val resolvedRef = profile?.referralCode.orEmpty().ifBlank { pendingRef }
            val idToken = try {
                Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
            } catch (_: Exception) {
                null
            }
            val rawAndroidId = runCatching {
                Settings.Secure.getString(appContext.contentResolver, Settings.Secure.ANDROID_ID).orEmpty()
            }.getOrDefault("")
            val deviceFpHash = if (rawAndroidId.isNotBlank()) {
                TrialVoiceAssistantHelper.sha256Hex("android_id:$rawAndroidId")
            } else ""
            val hbRes = remoteControlRepository.sendHeartbeat(
                baseUrl = targetUrl,
                firebaseIdToken = idToken,
                installId = installId,
                profile = profile,
                referralCode = resolvedRef,
                deviceFingerprintHash = deviceFpHash
            )
            hbRes.onSuccess { hb ->
                if (hb.matchedCampaigns.isNotEmpty()) {
                    val merged = (hb.matchedCampaigns + _remoteCampaigns.value).distinctBy { it.id }
                    _remoteCampaigns.value = merged
                    dispatchUnseenCampaignNotifications(hb.matchedCampaigns)
                }
                val cm = hb.clientMembership
                if (cm != null && profile != null && (cm.authoritative || cm.isExpired)) {
                    val needsTierSync = !profile.membershipTier.equals(cm.membershipTier, ignoreCase = true)
                    val needsPlanSync = profile.activePlanId.trim() != cm.activePlanId.trim()
                    val needsJourneysSync = profile.unlockedJourneys.trim() != cm.unlockedJourneys.trim()
                    val needsActivatedSync = profile.planActivatedAt.trim() != cm.planActivatedAt.trim()
                    if (needsTierSync || needsPlanSync || needsJourneysSync || needsActivatedSync) {
                        val syncedSig = "${profile.userId}|${profile.activeJourney}|${cm.membershipTier}|${cm.activePlanId}|${cm.unlockedJourneys}|${cm.planActivatedAt}"
                        lastHeartbeatSignature = syncedSig
                        lastHeartbeatAtMs = System.currentTimeMillis()
                        repository.updateUserFields(
                            mapOf(
                                "membershipTier" to cm.membershipTier,
                                "activePlanId" to cm.activePlanId,
                                "unlockedJourneys" to cm.unlockedJourneys,
                                "planActivatedAt" to cm.planActivatedAt
                            )
                        )
                        refreshFamilyCircle()
                    }
                }
                val ts = hb.trialStatus ?: cm?.trialStatus
                if (ts != null) {
                    _remoteTrialStatus.value = ts
                    if (profile != null) {
                        syncTrialCountdownNotifications(profile)
                    }
                }
            }
        }
    }

    fun computeTrialState(
        profile: UserProfile?,
        nowMs: Long = System.currentTimeMillis()
    ): TrialCountdownState {
        val plans = _remotePlans.value
        val isPaid = profile != null &&
            profile.membershipTier.equals("ACTIVE", ignoreCase = true) &&
            !profile.isMembershipExpired(plans, nowMs)
        return TrialVoiceAssistantHelper.computeTrialCountdownState(
            isPaidMember = isPaid,
            config = _remoteFreeTrialConfig.value,
            serverStatus = _remoteTrialStatus.value,
            profileCreatedAtMs = profile?.createdAt?.toDate()?.time,
            nowMs = nowMs
        )
    }

    private fun syncTrialCountdownNotifications(profile: UserProfile) {
        val trialState = computeTrialState(profile)
        val lang = AppLang.fromCode(profile.language)
        runCatching {
            ReminderNotificationHelper.scheduleTrialCountdownNotifications(
                context = appContext,
                trialState = trialState,
                config = _remoteFreeTrialConfig.value,
                babyNickname = profile.babyNickname,
                lang = lang
            )
        }
    }

    fun markTrialReminderSpoken(daysRemaining: Int) {
        viewModelScope.launch {
            runCatching { prefsStore.markTrialVoiceSpoken(DateUtilsCompat.todayIso(), daysRemaining) }
        }
        reportTrialEventAsync("REMINDER_SPOKEN", daysRemaining)
    }

    fun reportTrialEventAsync(event: String, daysLeft: Int? = null) {
        viewModelScope.launch {
            val currentPay = prefsStore.paymentConfigFlow.first()
            val targetUrl = paymentRepository.normalizeWorkerBaseUrl(currentPay.cloudflareWorkerUrl)
            if (!targetUrl.startsWith("https://", ignoreCase = true)) return@launch
            val idToken = runCatching {
                Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
            }.getOrNull()
            remoteControlRepository.reportTrialEvent(
                baseUrl = targetUrl,
                firebaseIdToken = idToken,
                event = event,
                daysLeft = daysLeft
            )
        }
    }

    fun sharePaymentRequestToPapaOnWhatsApp(
        context: Context,
        plan: PlanCatalogItem,
        couponCode: String,
        lang: AppLang
    ) {
        val prof = (userProfileState.value as? UiState.Success)?.data
        val mamaName = prof?.fullName.orEmpty().ifBlank { "Mama" }
        val cleanCoupon = couponCode.trim().uppercase()
        viewModelScope.launch {
            val currentPay = prefsStore.paymentConfigFlow.first()
            val targetUrl = paymentRepository.normalizeWorkerBaseUrl(currentPay.cloudflareWorkerUrl)
            var shareUrl: String? = null
            if (targetUrl.startsWith("https://", ignoreCase = true)) {
                val idToken = runCatching {
                    Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
                }.getOrNull()
                val res = remoteControlRepository.createPapaPaymentLink(
                    baseUrl = targetUrl,
                    firebaseIdToken = idToken,
                    planId = plan.id,
                    couponCode = cleanCoupon,
                    mamaName = mamaName
                )
                shareUrl = res.getOrNull()
                if (shareUrl == null) {
                    reportTrialEventAsync("PAPA_WHATSAPP_SHARED", computeTrialState(prof).daysRemaining)
                }
            }
            val message = TrialVoiceAssistantHelper.buildPapaWhatsAppMessage(
                plan = plan,
                mamaName = mamaName,
                shareUrl = shareUrl,
                couponCode = cleanCoupon.takeIf { it.isNotEmpty() },
                lang = lang
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                setPackage("com.whatsapp")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launched = runCatching { context.startActivity(sendIntent) }.isSuccess
            if (!launched) {
                val fallbackIntent = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, message)
                    },
                    tr(lang, "Ask Papa to Recharge", "पापा को रिचार्ज लिंक भेजें")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                runCatching { context.startActivity(fallbackIntent) }
            }
            _statusBanner.value = if (!shareUrl.isNullOrBlank()) {
                tr(lang, "Secure payment link ready for Papa on WhatsApp!", "पापा के लिए सुरक्षित पेमेंट लिंक तैयार है!")
            } else {
                tr(lang, "WhatsApp recharge message ready for Papa!", "पापा के लिए WhatsApp मैसेज तैयार है!")
            }
        }
    }

    fun appendBabyTrialReminderMessage(journey: JourneyType, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val existing = _chatMessagesByJourney.value[journey.code].orEmpty()
        if (existing.any { it.text == clean }) return
        appendJourneyChatMessage(
            journey,
            ChatMessage(
                id = "trial_baby_${System.currentTimeMillis()}",
                fromUser = false,
                text = clean
            )
        )
    }

    fun effectivePlanAccess(
        profile: UserProfile?,
        journey: JourneyType,
        nowMs: Long = System.currentTimeMillis()
    ): PlanAccessSpec {
        val govCfg = assistantCoordinator.governanceConfig.value.configFor(journey)
        return profile?.activePlanAccess(
            plans = _remotePlans.value,
            requireActiveForFree = govCfg.requireActiveMembership,
            nowMs = nowMs
        ) ?: PlanAccessSpec()
    }

    fun remainingDailyAiTurns(profile: UserProfile?, journey: JourneyType): Int? {
        val access = effectivePlanAccess(profile, journey)
        if (access.unlimitedAiChat) return null
        val today = DateUtilsCompat.todayIso()
        val (savedDate, savedCount) = dailyAiQuotaState.value
        val usedToday = if (savedDate == today) savedCount else 0
        return (FREE_DAILY_AI_LIMIT - usedToday).coerceAtLeast(0)
    }

    fun clearAdminLoginError() {
        _adminLoginError.value = null
    }

    fun clearAdminStaffSession() {
        _adminStaffSession.value = null
        _adminLoginError.value = null
    }

    fun authenticateAdminStaff(
        email: String,
        password: String,
        lang: AppLang,
        onSuccess: () -> Unit
    ) {
        val targetUrl = paymentRepository.normalizeWorkerBaseUrl(paymentConfig.value.cloudflareWorkerUrl)
        if (!targetUrl.startsWith("https://", ignoreCase = true)) {
            _adminLoginError.value = tr(
                lang,
                "Cloudflare Worker HTTPS URL is not configured for this build.",
                "इस बिल्ड में Cloudflare Worker HTTPS URL सेट नहीं है।"
            )
            return
        }
        viewModelScope.launch {
            _adminLoginBusy.value = true
            _adminLoginError.value = null
            try {
                val res = remoteControlRepository.authenticateAdminStaff(targetUrl, email, password)
                res.onSuccess { session ->
                    _adminStaffSession.value = session
                    _adminLoginError.value = null
                    onSuccess()
                }.onFailure { err ->
                    _adminLoginError.value = err.localizedMessage
                        ?: tr(lang, "Invalid Staff/Admin credentials.", "गलत एडमिन/स्टाफ ईमेल या पासवर्ड।")
                }
            } finally {
                _adminLoginBusy.value = false
            }
        }
    }

    fun pushAdminControlsToServer(lang: AppLang) {
        val session = _adminStaffSession.value
        val targetUrl = paymentRepository.normalizeWorkerBaseUrl(paymentConfig.value.cloudflareWorkerUrl)
        if (session == null || session.token.isBlank()) {
            _statusBanner.value = tr(lang, "Sign in as Admin/Staff first.", "पहले एडमिन/स्टाफ के रूप में लॉग इन करें।")
            return
        }
        if (!targetUrl.startsWith("https://", ignoreCase = true)) {
            _statusBanner.value = tr(lang, "Set Cloudflare Worker HTTPS URL first.", "पहले Cloudflare Worker URL सेट करें।")
            return
        }
        viewModelScope.launch {
            val res = remoteControlRepository.pushApkConfigToAdminPortal(
                baseUrl = targetUrl,
                adminToken = session.token,
                featureControls = featureControls.value,
                aiGovernance = assistantCoordinator.governanceConfig.value
            )
            _statusBanner.value = if (res.isSuccess) {
                tr(lang, "Pushed AI & Feature controls to Web Admin Portal!", "AI और फ़ीचर कंट्रोल वेब एडमिन पोर्टल पर अपडेट हो गए!")
            } else {
                res.exceptionOrNull()?.localizedMessage
                    ?: tr(lang, "Failed to push config (check staff permissions).", "वेब एडमिन सिंक विफल रहा।")
            }
        }
    }

    fun resetPaymentUiState(clearVoucher: Boolean = true) {
        _paymentUiState.value = PaymentUiState.Idle
        if (clearVoucher) {
            _voucherValidation.value = null
        }
        _referralValidation.value = null
    }

    fun clearAppliedVoucher() {
        _voucherValidation.value = null
    }

    fun clearAppliedReferral() {
        _referralValidation.value = null
    }

    fun applyReferralCode(
        plan: MembershipPlan,
        referralCode: String,
        lang: AppLang
    ) = applyReferralCode(PlanCatalogItem.fromPreset(plan), referralCode, lang)

    fun applyReferralCode(
        plan: PlanCatalogItem,
        referralCode: String,
        lang: AppLang
    ) {
        val cleanCode = referralCode.trim().uppercase()
        if (cleanCode.length < 3) {
            _referralValidation.value = ReferralValidationResult(
                valid = false,
                code = cleanCode,
                finalAmountInr = plan.amountInr,
                message = tr(lang, "Enter a valid Doctor / Clinic referral code.", "कृपया सही डॉक्टर / क्लिनिक रेफरल कोड दर्ज करें।")
            )
            return
        }
        val cfg = paymentConfig.value
        if (!cfg.hasCloudflareBackend) {
            _referralValidation.value = ReferralValidationResult(
                valid = false,
                code = cleanCode,
                finalAmountInr = plan.amountInr,
                message = tr(
                    lang,
                    "Connect your Cloudflare Worker URL in Admin Dashboard to validate doctor referral codes.",
                    "रेफरल कोड सत्यापित करने के लिए Admin Dashboard में Cloudflare Worker URL सेट करें।"
                )
            )
            return
        }
        viewModelScope.launch {
            _validatingReferral.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                if (idToken.isBlank()) {
                    _referralValidation.value = ReferralValidationResult(
                        valid = false,
                        code = cleanCode,
                        finalAmountInr = plan.amountInr,
                        message = tr(lang, "Please sign in again before applying a referral code.", "कृपया पुनः लॉग इन करें।")
                    )
                    return@launch
                }
                val res = paymentRepository.validateReferral(cfg.cloudflareWorkerUrl, idToken, plan, cleanCode)
                if (res.isSuccess) {
                    val validated = res.getOrThrow()
                    _referralValidation.value = validated
                    if (validated.valid) {
                        prefsStore.savePendingReferralCode(cleanCode)
                    }
                } else {
                    val msg = res.exceptionOrNull()?.localizedMessage ?: "Invalid referral code"
                    _referralValidation.value = ReferralValidationResult(
                        valid = false,
                        code = cleanCode,
                        finalAmountInr = plan.amountInr,
                        message = msg
                    )
                }
            } finally {
                _validatingReferral.value = false
            }
        }
    }

    fun applyVoucherCode(
        plan: MembershipPlan,
        voucherCode: String,
        lang: AppLang
    ) = applyVoucherCode(PlanCatalogItem.fromPreset(plan), voucherCode, lang)

    fun applyVoucherCode(
        plan: PlanCatalogItem,
        voucherCode: String,
        lang: AppLang
    ) {
        val cleanCode = voucherCode.trim().uppercase()
        if (cleanCode.length < 3) {
            _voucherValidation.value = com.example.data.model.VoucherValidationResult(
                valid = false,
                code = cleanCode,
                planId = plan.id,
                baseAmountInr = plan.amountInr,
                finalAmountInr = plan.amountInr,
                message = tr(lang, "Enter a valid voucher code.", "कृपया सही वाउचर कोड दर्ज करें।")
            )
            return
        }
        if (cleanCode in redeemedVoucherCodesState.value) {
            _voucherValidation.value = com.example.data.model.VoucherValidationResult(
                valid = false,
                code = cleanCode,
                planId = plan.id,
                baseAmountInr = plan.amountInr,
                finalAmountInr = plan.amountInr,
                alreadyRedeemed = true,
                message = tr(
                    lang,
                    "Voucher '$cleanCode' can only be used once per account and is already redeemed.",
                    "वाउचर '$cleanCode' एक खाते पर केवल 1 बार उपयोग किया जा सकता है (पहले ही उपयोग हो चुका है)।"
                )
            )
            return
        }
        val cfg = paymentConfig.value
        if (!cfg.hasCloudflareBackend) {
            _voucherValidation.value = com.example.data.model.VoucherValidationResult(
                valid = false,
                code = cleanCode,
                planId = plan.id,
                baseAmountInr = plan.amountInr,
                finalAmountInr = plan.amountInr,
                message = tr(
                    lang,
                    "Connect your Cloudflare Worker URL in Admin Dashboard to validate vouchers securely.",
                    "वाउचर सत्यापित करने के लिए Admin Dashboard में Cloudflare Worker URL सेट करें।"
                )
            )
            return
        }
        viewModelScope.launch {
            _validatingVoucher.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                if (idToken.isBlank()) {
                    _voucherValidation.value = com.example.data.model.VoucherValidationResult(
                        valid = false,
                        code = cleanCode,
                        planId = plan.id,
                        baseAmountInr = plan.amountInr,
                        finalAmountInr = plan.amountInr,
                        message = tr(lang, "Please sign in again before applying a voucher.", "कृपया पुनः लॉग इन करें।")
                    )
                    return@launch
                }
                val res = paymentRepository.validateVoucher(cfg.cloudflareWorkerUrl, idToken, plan, cleanCode)
                if (res.isSuccess) {
                    _voucherValidation.value = res.getOrThrow()
                } else {
                    val msg = res.exceptionOrNull()?.localizedMessage ?: "Invalid voucher"
                    _voucherValidation.value = com.example.data.model.VoucherValidationResult(
                        valid = false,
                        code = cleanCode,
                        planId = plan.id,
                        baseAmountInr = plan.amountInr,
                        finalAmountInr = plan.amountInr,
                        alreadyRedeemed = msg.contains("already", ignoreCase = true),
                        message = msg
                    )
                }
            } finally {
                _validatingVoucher.value = false
            }
        }
    }

    fun reopenPaymentSession(context: Context, session: PaymentOrderSession, lang: AppLang) {
        val target = when {
            session.gateway == PaymentGateway.UPI && session.upiIntentUri.isNotBlank() -> session.upiIntentUri
            session.checkoutUrl.isNotBlank() -> session.checkoutUrl
            else -> session.upiIntentUri
        }
        if (target.isBlank()) {
            _paymentUiState.value = PaymentUiState.Error(
                tr(lang, "Payment checkout link is unavailable.", "पेमेंट लिंक उपलब्ध नहीं है।"),
                recoverableSession = session
            )
            return
        }
        val launchRes = paymentRepository.launchPaymentUrl(context, target)
        if (launchRes.isFailure) {
            _paymentUiState.value = PaymentUiState.Error(
                launchRes.exceptionOrNull()?.localizedMessage
                    ?: tr(lang, "No UPI or browser app found to open checkout.", "पेमेंट खोलने के लिए UPI या ब्राउज़र ऐप नहीं मिला।"),
                recoverableSession = session
            )
        }
    }

    private fun mergeUnlockedJourneys(existingCsv: String, newScope: String): String {
        val existingTokens = existingCsv.split(",")
            .map { it.trim().uppercase() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        val cleanNew = newScope.trim().uppercase()
        if (cleanNew == "ALL" || "ALL" in existingTokens) return "ALL"
        if (cleanNew.isNotEmpty()) existingTokens.add(cleanNew)
        return existingTokens.sorted().joinToString(",")
    }

    private suspend fun activateVerifiedPlanAndBurnVoucher(
        session: PaymentOrderSession,
        lang: AppLang
    ): Result<String> {
        val currentProfile = (userProfileState.value as? UiState.Success)?.data
        val mergedJourneys = mergeUnlockedJourneys(
            existingCsv = currentProfile?.unlockedJourneys.orEmpty(),
            newScope = session.effectiveJourneyScope
        )
        val updateFields = mutableMapOf<String, Any>(
            "membershipTier" to "ACTIVE",
            "unlockedJourneys" to mergedJourneys,
            "activePlanId" to session.effectivePlanId,
            "planActivatedAt" to DateUtilsCompat.todayIso()
        )
        if (session.referralCode.isNotBlank() && currentProfile?.referralCode.isNullOrBlank()) {
            updateFields["referralCode"] = session.referralCode.trim().uppercase()
        }
        val tierRes = repository.updateUserFields(updateFields)
        if (tierRes.isFailure) {
            return Result.failure(
                tierRes.exceptionOrNull() ?: IllegalStateException("Profile plan activation update failed.")
            )
        }
        if (session.voucherCode.isNotBlank()) {
            repository.recordRedeemedVoucherOnce(
                voucherCode = session.voucherCode,
                planId = session.effectivePlanId,
                orderId = session.orderId,
                discountInr = session.discountInr
            )
        }
        if (session.referralCode.isNotBlank()) {
            runCatching { prefsStore.savePendingReferralCode("") }
        }
        logAccess(
            actorRole = "PATIENT",
            action = "Activated ${session.effectivePlanId} (${session.effectiveJourneyScope}) via ${session.gateway.code} • ₹${session.finalAmountInr} (${session.orderId})",
            scope = session.effectiveJourneyScope
        )
        refreshFamilyCircle()
        refreshReferEarnStatus()
        val walletNote = when {
            session.freePlanRedeemed -> tr(lang, " (Free Plan Milestone Reward)", " (फ्री प्लान रेफरल रिवॉर्ड)")
            session.walletUsedInr > 0 -> tr(lang, " (Wallet ₹${session.walletUsedInr} used + Paid ₹${session.finalAmountInr})", " (वॉलेट ₹${session.walletUsedInr} + भुगतान ₹${session.finalAmountInr})")
            else -> ""
        }
        return Result.success(
            tr(
                lang,
                "Payment confirmed! ${session.effectivePlanTitleEn} (${session.effectiveJourneyScope}) is now ACTIVE$walletNote.",
                "भुगतान सफल! ${session.effectivePlanTitleHi} (${session.effectiveJourneyScope}) ऑटोमैटिक चालू हो गया है$walletNote।"
            )
        )
    }

    fun initiateMembershipPayment(
        context: Context,
        gateway: PaymentGateway,
        plan: MembershipPlan,
        userProfile: UserProfile,
        lang: AppLang,
        voucherCode: String = "",
        referralCode: String = ""
    ) = initiateMembershipPayment(
        context = context,
        gateway = gateway,
        plan = PlanCatalogItem.fromPreset(plan),
        userProfile = userProfile,
        lang = lang,
        voucherCode = voucherCode,
        referralCode = referralCode
    )

    fun initiateMembershipPayment(
        context: Context,
        gateway: PaymentGateway,
        plan: PlanCatalogItem,
        userProfile: UserProfile,
        lang: AppLang,
        voucherCode: String = "",
        referralCode: String = "",
        useWallet: Boolean = false,
        useFreePlanCredit: Boolean = false
    ) {
        val cleanVoucher = voucherCode.trim().uppercase()
        val explicitReferral = referralCode.trim().uppercase().ifBlank { userProfile.referralCode.trim().uppercase() }
        if (cleanVoucher.isNotBlank() && cleanVoucher in redeemedVoucherCodesState.value) {
            _paymentUiState.value = PaymentUiState.Error(
                tr(
                    lang,
                    "Voucher '$cleanVoucher' has already been redeemed once on this account.",
                    "वाउचर '$cleanVoucher' इस खाते पर पहले ही 1 बार उपयोग हो चुका है।"
                )
            )
            return
        }

        val cfg = paymentConfig.value
        val activeVoucher = _voucherValidation.value?.takeIf {
            it.valid && it.code == cleanVoucher && it.planId == plan.id
        }
        val activeReferral = _referralValidation.value?.takeIf {
            it.valid && it.code == explicitReferral
        }
        val voucherDisc = activeVoucher?.discountInr ?: 0
        val referralDisc = activeReferral?.discountInr ?: 0
        val preWalletPayable = when {
            activeVoucher != null && voucherDisc >= referralDisc -> activeVoucher.finalAmountInr
            activeReferral != null -> activeReferral.finalAmountInr
            else -> plan.amountInr
        }
        val usableWallet = if (useWallet) {
            _referEarnState.value?.usableWalletForPlan(preWalletPayable) ?: 0
        } else 0
        val coversFullByWallet = useWallet && usableWallet > 0 && preWalletPayable - usableWallet <= 0

        // Free Plan milestone credit OR 100% wallet-covered checkout
        if (useFreePlanCredit || coversFullByWallet) {
            if (!cfg.hasCloudflareBackend) {
                _paymentUiState.value = PaymentUiState.Error(
                    tr(lang, "Cloudflare Worker URL required to redeem wallet rewards.", "वॉलेट रिवॉर्ड रिडीम करने के लिए Cloudflare Worker URL आवश्यक है।")
                )
                return
            }
            _paymentUiState.value = PaymentUiState.Verifying
            viewModelScope.launch {
                try {
                    val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                    val redeemRes = paymentRepository.redeemWallet(
                        baseUrl = cfg.cloudflareWorkerUrl,
                        firebaseIdToken = idToken,
                        plan = plan,
                        voucherCode = cleanVoucher,
                        useFreePlanCredit = useFreePlanCredit
                    )
                    if (redeemRes.isFailure) {
                        _paymentUiState.value = PaymentUiState.Error(
                            redeemRes.exceptionOrNull()?.localizedMessage ?: "Wallet redemption failed."
                        )
                        return@launch
                    }
                    val session = redeemRes.getOrThrow()
                    val activateRes = activateVerifiedPlanAndBurnVoucher(session, lang)
                    if (activateRes.isFailure) {
                        _paymentUiState.value = PaymentUiState.Error(
                            activateRes.exceptionOrNull()?.localizedMessage ?: "Activation failed.",
                            recoverableSession = session
                        )
                        return@launch
                    }
                    val msg = activateRes.getOrThrow()
                    _voucherValidation.value = null
                    _paymentUiState.value = PaymentUiState.VerifiedSuccess(session, msg)
                    _statusBanner.value = msg
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _paymentUiState.value = PaymentUiState.Error(e.localizedMessage ?: "Wallet error.")
                }
            }
            return
        }

        // If a verified 100%-discount single-use voucher reduces payable price to ₹0, redeem directly via Worker
        if (activeVoucher != null && activeVoucher.finalAmountInr == 0) {
            if (!cfg.hasCloudflareBackend) {
                _paymentUiState.value = PaymentUiState.Error(
                    tr(lang, "Cloudflare Worker URL required to redeem vouchers.", "वाउचर रिडीम करने के लिए Cloudflare Worker URL आवश्यक है।")
                )
                return
            }
            _paymentUiState.value = PaymentUiState.Verifying
            viewModelScope.launch {
                try {
                    val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                    val redeemRes = paymentRepository.redeemFreeVoucher(cfg.cloudflareWorkerUrl, idToken, plan, cleanVoucher)
                    if (redeemRes.isFailure) {
                        _paymentUiState.value = PaymentUiState.Error(
                            redeemRes.exceptionOrNull()?.localizedMessage ?: "Voucher activation failed."
                        )
                        return@launch
                    }
                    val session = redeemRes.getOrThrow()
                    val activateRes = activateVerifiedPlanAndBurnVoucher(session, lang)
                    if (activateRes.isFailure) {
                        _paymentUiState.value = PaymentUiState.Error(
                            activateRes.exceptionOrNull()?.localizedMessage ?: "Activation failed.",
                            recoverableSession = session
                        )
                        return@launch
                    }
                    val msg = activateRes.getOrThrow()
                    _voucherValidation.value = null
                    _paymentUiState.value = PaymentUiState.VerifiedSuccess(session, msg)
                    _statusBanner.value = msg
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _paymentUiState.value = PaymentUiState.Error(e.localizedMessage ?: "Voucher error.")
                }
            }
            return
        }

        if (!cfg.enabledGateways.contains(gateway)) {
            _paymentUiState.value = PaymentUiState.Error(
                tr(
                    lang,
                    "${gateway.titleEn} is disabled in Admin Payment Controls.",
                    "${gateway.titleHi} अभी एडमिन पेमेंट सेटिंग्स में बंद है।"
                )
            )
            return
        }

        if (!cfg.hasCloudflareBackend) {
            _paymentUiState.value = PaymentUiState.Error(
                tr(
                    lang,
                    "Secure Cloudflare Worker HTTPS URL is required to prevent tampered amounts and activate ${plan.titleEn}. Configure it in Settings -> Admin Dashboard -> Payment Gateways.",
                    "सही पेमेंट राशि सुरक्षा (₹${plan.amountInr}) और प्लान ऑटो-एक्टिवेशन के लिए Settings -> Admin Dashboard में Cloudflare Worker HTTPS URL सेट करें।"
                )
            )
            return
        }

        _paymentUiState.value = PaymentUiState.CreatingOrder
        viewModelScope.launch {
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                if (idToken.isBlank()) {
                    _paymentUiState.value = PaymentUiState.Error(
                        tr(lang, "Please sign in again before making a payment.", "भुगतान से पहले कृपया पुनः लॉग इन करें।")
                    )
                    return@launch
                }
                val cleanReferral = explicitReferral.ifBlank {
                    runCatching { prefsStore.pendingReferralCodeFlow.first().trim().uppercase() }.getOrDefault("")
                }
                val orderRes = paymentRepository.createOrder(
                    baseUrl = cfg.cloudflareWorkerUrl,
                    firebaseIdToken = idToken,
                    gateway = gateway,
                    plan = plan,
                    customerName = userProfile.fullName,
                    customerEmail = userProfile.email,
                    customerPhone = userProfile.mobileNumber,
                    voucherCode = cleanVoucher,
                    referralCode = cleanReferral,
                    useWallet = useWallet
                )
                if (orderRes.isFailure) {
                    _paymentUiState.value = PaymentUiState.Error(
                        orderRes.exceptionOrNull()?.localizedMessage
                            ?: tr(lang, "Could not create payment order.", "पेमेंट ऑर्डर बन नहीं सका।")
                    )
                    return@launch
                }
                val session = orderRes.getOrThrow()
                if (session.finalAmountInr == 0) {
                    _paymentUiState.value = PaymentUiState.AwaitingCompletion(
                        session = session,
                        infoMessage = tr(
                            lang,
                            "100% Voucher applied! Tap Verify & Activate to unlock ${plan.titleEn}.",
                            "100% वाउचर लागू! ${plan.titleHi} चालू करने के लिए Verify & Activate दबाएं।"
                        )
                    )
                    return@launch
                }

                val targetUrl = when {
                    gateway == PaymentGateway.UPI && session.upiIntentUri.isNotBlank() -> session.upiIntentUri
                    session.checkoutUrl.isNotBlank() -> session.checkoutUrl
                    else -> session.upiIntentUri
                }
                val launchRes = paymentRepository.launchPaymentUrl(context, targetUrl)
                if (launchRes.isFailure) {
                    _paymentUiState.value = PaymentUiState.Error(
                        launchRes.exceptionOrNull()?.localizedMessage
                            ?: tr(lang, "Could not open payment app/browser.", "पेमेंट ऐप या ब्राउज़र खुल नहीं सका।"),
                        recoverableSession = session
                    )
                    return@launch
                }
                _paymentUiState.value = PaymentUiState.AwaitingCompletion(
                    session = session,
                    infoMessage = when (gateway) {
                        PaymentGateway.UPI -> tr(
                            lang,
                            "Direct UPI opened for ₹${session.finalAmountInr}. After paying, enter your 12-digit UTR (requires bank webhook verification).",
                            "₹${session.finalAmountInr} के लिए Direct UPI खुल गया है। भुगतान के बाद 12-अंकों का UTR दर्ज करें।"
                        )
                        PaymentGateway.YOUPI -> tr(
                            lang,
                            "Youpi PG checkout opened for ₹${session.finalAmountInr}. Complete payment, then tap Verify & Activate.",
                            "Youpi PG पेमेंट पेज (₹${session.finalAmountInr}) खुल गया है। भुगतान पूरा करके 'Verify & Activate' दबाएं।"
                        )
                        else -> tr(
                            lang,
                            "${gateway.titleEn} checkout opened for ₹${session.finalAmountInr}. Complete payment, return to Maa See Care, and tap Verify & Activate.",
                            "${gateway.titleHi} पेमेंट पेज (₹${session.finalAmountInr}) खुल गया है। भुगतान के बाद 'Verify & Activate' दबाएं।"
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Payment initiation failed", e)
                _paymentUiState.value = PaymentUiState.Error(
                    e.localizedMessage ?: tr(lang, "Payment initialization failed.", "पेमेंट शुरू नहीं हो सका।")
                )
            }
        }
    }

    fun verifyMembershipPayment(utrNumber: String, lang: AppLang) {
        val current = _paymentUiState.value
        val session = when (current) {
            is PaymentUiState.AwaitingCompletion -> current.session
            is PaymentUiState.Error -> current.recoverableSession
            else -> null
        } ?: run {
            _paymentUiState.value = PaymentUiState.Error(
                tr(lang, "No active payment session found. Please start checkout again.", "कोई सक्रिय पेमेंट ऑर्डर नहीं मिला।")
            )
            return
        }

        val cfg = paymentConfig.value
        if (!cfg.hasCloudflareBackend) {
            _paymentUiState.value = PaymentUiState.Error(
                tr(lang, "Cloudflare Worker URL required for tamper-proof payment verification.", "सत्यापन के लिए Cloudflare Worker URL आवश्यक है।"),
                recoverableSession = session
            )
            return
        }

        _paymentUiState.value = PaymentUiState.Verifying
        viewModelScope.launch {
            try {
                val cleanUtr = utrNumber.trim()
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                if (idToken.isBlank()) {
                    _paymentUiState.value = PaymentUiState.Error(
                        tr(lang, "Firebase session expired. Please sign in again.", "कृपया पुनः साइन इन करें।"),
                        recoverableSession = session
                    )
                    return@launch
                }
                val res = paymentRepository.verifyOrder(
                    baseUrl = cfg.cloudflareWorkerUrl,
                    firebaseIdToken = idToken,
                    session = session,
                    utrNumber = cleanUtr
                )
                if (res.isFailure) {
                    _paymentUiState.value = PaymentUiState.Error(
                        res.exceptionOrNull()?.localizedMessage
                            ?: tr(lang, "Could not verify payment status.", "पेमेंट स्थिति सत्यापित नहीं हो सकी।"),
                        recoverableSession = session
                    )
                    return@launch
                }
                val verifiedPair = res.getOrThrow()
                if (verifiedPair.first) {
                    val activateRes = activateVerifiedPlanAndBurnVoucher(session, lang)
                    if (activateRes.isFailure) {
                        _paymentUiState.value = PaymentUiState.Error(
                            activateRes.exceptionOrNull()?.localizedMessage
                                ?: tr(lang, "Payment verified, but profile tier update failed. Please tap Retry Verify.", "पेमेंट सफल रहा, पर प्रोफाइल अपडेट नहीं हो सका।"),
                            recoverableSession = session
                        )
                        return@launch
                    }
                    val successMsg = activateRes.getOrThrow()
                    _voucherValidation.value = null
                    _paymentUiState.value = PaymentUiState.VerifiedSuccess(session, successMsg)
                    _statusBanner.value = successMsg
                } else {
                    _paymentUiState.value = PaymentUiState.Error(
                        verifiedPair.second,
                        recoverableSession = session
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Payment verification error", e)
                _paymentUiState.value = PaymentUiState.Error(
                    e.localizedMessage ?: tr(lang, "Payment verification failed.", "पेमेंट सत्यापन विफल रहा।"),
                    recoverableSession = session
                )
            }
        }
    }

    fun saveRegistrationAndJourney(
        profile: UserProfile,
        journeyProfile: JourneyProfile,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            // Do not mark onboarding complete until every required write for the selected
            // journey has succeeded. This shared path covers all four journeys.
            val resUser = repository.saveOrCreateUserProfile(profile.copy(onboardingCompleted = false))
            if (resUser.isFailure) {
                _statusBanner.value = resUser.exceptionOrNull()?.localizedMessage ?: "Failed to save profile"
                return@launch
            }
            val journey = JourneyType.fromCode(profile.activeJourney)
            val journeyId = "${journey.code.lowercase()}_active"
            val activeJourneyProfile = journeyProfile.copy(journeyType = journey.code, status = "ACTIVE")
            val resJourney = if (journey == JourneyType.POSTPARTUM) {
                repository.transitionJourney(
                    fromJourney = JourneyType.POSTPARTUM,
                    toJourney = JourneyType.POSTPARTUM,
                    newProfile = activeJourneyProfile,
                    seedPostpartumVaccines = true
                )
            } else {
                repository.saveJourneyProfile(journeyId, activeJourneyProfile)
            }
            if (resJourney.isFailure) {
                _statusBanner.value = resJourney.exceptionOrNull()?.localizedMessage ?: "Failed to save journey details"
                return@launch
            }
            val completeResult = if (journey == JourneyType.POSTPARTUM) {
                // transitionJourney marks the profile complete only after the journey is stored.
                Result.success(Unit)
            } else {
                repository.updateUserFields(
                    mapOf("activeJourney" to journey.code, "onboardingCompleted" to true)
                )
            }
            if (completeResult.isFailure) {
                _statusBanner.value = completeResult.exceptionOrNull()?.localizedMessage ?: "Could not finish account setup"
                return@launch
            }
            repository.addAccessLog(
                AccessLog(
                    actorRole = "PATIENT",
                    action = "Completed ${journey.code} registration & consent",
                    scope = journey.code,
                    timestampStr = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}"
                )
            )
            _statusBanner.value = null
            onComplete()
        }
    }

    fun setLanguage(lang: AppLang) {
        viewModelScope.launch {
            prefsStore.savePreferredLanguage(lang)
            val result = repository.updateUserFields(
                mapOf(
                    "language" to lang.code,
                    "voiceLanguage" to lang.code
                )
            )
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun updateUserSettings(fields: Map<String, Any>, successMsg: String? = null) {
        viewModelScope.launch {
            val result = repository.updateUserFields(fields)
            if (result.isSuccess) {
                if (successMsg != null) _statusBanner.value = successMsg
            } else {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Update failed"
            }
        }
    }

    fun saveJourneyDetails(journeyType: JourneyType, profile: JourneyProfile, msg: String? = null) {
        viewModelScope.launch {
            val id = "${journeyType.code.lowercase()}_active"
            val res = repository.saveJourneyProfile(id, profile.copy(journeyType = journeyType.code))
            if (res.isSuccess) {
                if (journeyType == JourneyType.POSTPARTUM) {
                    val dob = profile.babyDob.ifBlank { profile.deliveryDate }
                    if (dob.isNotBlank()) {
                        repository.syncPostpartumVaccineSchedule(dob)
                    }
                }
                if (msg != null) _statusBanner.value = msg
                scheduleFamilySnapshotSync()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update journey"
            }
        }
    }

    fun transitionJourney(
        from: JourneyType,
        to: JourneyType,
        newProfile: JourneyProfile,
        msg: String,
        doctorVerified: Boolean = false,
        verifiedReportTitle: String = ""
    ) {
        viewModelScope.launch {
            val userProf = (userProfileState.value as? UiState.Success)?.data
            val lang = AppLang.fromCode(userProf?.language ?: "en")
            val celebratedSet = newProfile.celebratedMilestonesCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            val celebration = if (from != to) {
                MilestoneCelebrationHelper.buildTransitionCelebration(
                    from = from,
                    to = to,
                    mamaName = userProf?.fullName.orEmpty(),
                    babyNickname = userProf?.babyNickname.orEmpty(),
                    lang = lang,
                    doctorVerified = doctorVerified,
                    celebratedKeys = celebratedSet
                )
            } else null
            if (celebration != null) {
                celebratedSet.add(celebration.key)
            }
            val finalProfile = newProfile.copy(
                pregnancyVerifiedByReport = if (to == JourneyType.PREGNANT && doctorVerified) true else newProfile.pregnancyVerifiedByReport,
                verifiedReportTitle = if (verifiedReportTitle.isNotBlank()) verifiedReportTitle else newProfile.verifiedReportTitle,
                celebratedMilestonesCsv = celebratedSet.joinToString(",")
            )
            val res = repository.transitionJourney(
                fromJourney = from,
                toJourney = to,
                newProfile = finalProfile,
                seedPostpartumVaccines = (to == JourneyType.POSTPARTUM)
            )
            if (res.isSuccess) {
                _statusBanner.value = msg
                if (celebration != null) {
                    runCatching { prefsStore.saveCelebrationMemory(celebration, DateUtilsCompat.todayIso()) }
                    _pendingCelebration.value = celebration
                }
                scheduleFamilySnapshotSync()
            } else {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Transition failed"
            }
        }
    }

    suspend fun detectJourneyFromReport(
        bitmaps: List<Bitmap>,
        rawText: String
    ): Result<JourneyAutoDetectResult> {
        val gov = assistantCoordinator.governanceConfig.value
        return try {
            val res = aiRepository.detectJourneyFromReport(
                bitmaps = bitmaps,
                rawText = rawText,
                primaryModelId = gov.primaryModelId,
                fallbackModelId = gov.fallbackModelId
            )
            Result.success(res)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Onboarding report journey detection failed", e)
            Result.failure(e)
        }
    }

    fun dismissJourneyCorrection() {
        _pendingJourneyCorrection.value = null
    }

    fun acceptJourneyCorrection(suggestion: JourneyCorrectionSuggestion, lang: AppLang) {
        val jProfiles = (journeyProfilesState.value as? UiState.Success)?.data.orEmpty()
        val existingTarget = jProfiles.firstOrNull { it.journeyType == suggestion.suggestedJourney.code }
        val existingActive = jProfiles.firstOrNull { it.journeyType == suggestion.currentJourney.code && it.status == "ACTIVE" }
            ?: jProfiles.firstOrNull { it.journeyType == suggestion.currentJourney.code }
        val base = existingTarget ?: JourneyProfile(
            userId = currentUserId,
            journeyType = suggestion.suggestedJourney.code,
            status = "ACTIVE",
            doctorName = suggestion.detectedDoctorName.ifBlank { existingActive?.doctorName.orEmpty() },
            hospitalName = suggestion.detectedHospitalName.ifBlank { existingActive?.hospitalName.orEmpty() },
            bloodGroup = existingActive?.bloodGroup.orEmpty(),
            medicalConditions = existingActive?.medicalConditions.orEmpty(),
            allergies = existingActive?.allergies.orEmpty(),
            lmpDate = if (suggestion.suggestedJourney == JourneyType.PREGNANT && suggestion.gestationalWeeks > 0) {
                DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -(suggestion.gestationalWeeks * 7))
            } else existingActive?.lmpDate.orEmpty(),
            treatmentType = suggestion.detectedTreatmentType.ifBlank { existingActive?.treatmentType ?: "IVF" },
            currentStage = suggestion.detectedStage.ifBlank { existingActive?.currentStage ?: "Initial Consultation" },
            treatmentStartDate = existingActive?.treatmentStartDate.orEmpty().ifBlank { DateUtilsCompat.todayIso() },
            deliveryDate = existingActive?.deliveryDate.orEmpty().ifBlank { DateUtilsCompat.todayIso() }
        )
        val mergedProfile = base.copy(
            status = "ACTIVE",
            doctorName = suggestion.detectedDoctorName.ifBlank { base.doctorName },
            hospitalName = suggestion.detectedHospitalName.ifBlank { base.hospitalName },
            treatmentType = suggestion.detectedTreatmentType.ifBlank { base.treatmentType },
            currentStage = suggestion.detectedStage.ifBlank { base.currentStage },
            lmpDate = if (suggestion.suggestedJourney == JourneyType.PREGNANT && base.lmpDate.isBlank() && suggestion.gestationalWeeks > 0) {
                DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -(suggestion.gestationalWeeks * 7))
            } else base.lmpDate
        )
        _pendingJourneyCorrection.value = null
        transitionJourney(
            from = suggestion.currentJourney,
            to = suggestion.suggestedJourney,
            newProfile = mergedProfile,
            msg = tr(
                lang,
                "Updated care plan to ${suggestion.suggestedJourney.titleEn} (all prior records kept safe).",
                "आपका केयर प्लान '${suggestion.suggestedJourney.titleHi}' पर सेट हो गया (सभी पुराने रिकॉर्ड सुरक्षित हैं)।"
            ),
            doctorVerified = true,
            verifiedReportTitle = suggestion.reasonEn
        )
    }

    fun addLog(log: DailyLog, msg: String? = null) {
        viewModelScope.launch {
            val res = repository.addDailyLog(log)
            if (res.isSuccess) {
                if (msg != null) _statusBanner.value = msg
                scheduleFamilySnapshotSync()
            } else if (res.isFailure) _statusBanner.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun upsertDailyLog(docId: String, log: DailyLog, msg: String? = null) {
        viewModelScope.launch {
            val res = repository.upsertDailyLog(docId, log)
            if (res.isSuccess) {
                if (msg != null) _statusBanner.value = msg
                scheduleFamilySnapshotSync()
            } else if (res.isFailure) _statusBanner.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteLog(logId: String, msg: String? = null) {
        if (logId.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteDailyLog(logId)
            if (res.isSuccess) {
                if (msg != null) _statusBanner.value = msg
                scheduleFamilySnapshotSync()
            } else if (res.isFailure) _statusBanner.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteReport(reportId: String, msg: String? = null) {
        if (reportId.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteMedicalReport(reportId)
            if (res.isSuccess && msg != null) _statusBanner.value = msg
            else if (res.isFailure) _statusBanner.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun tapKick() {
        if (!_kickRunning.value) {
            _kickRunning.value = true
            kickTimerJob?.cancel()
            kickTimerJob = viewModelScope.launch {
                while (_kickRunning.value) {
                    delay(1000L)
                    _kickElapsedSec.value += 1
                }
            }
        }
        _kickCount.value += 1
    }

    fun resetKickCounter() {
        _kickRunning.value = false
        kickTimerJob?.cancel()
        _kickCount.value = 0
        _kickElapsedSec.value = 0
    }

    fun saveKickSession(lang: AppLang) {
        val count = _kickCount.value
        if (count <= 0) return
        val durationMins = (_kickElapsedSec.value / 60).coerceAtLeast(1)
        addLog(
            DailyLog(
                journeyType = JourneyType.PREGNANT.code,
                logType = "KICK_COUNT",
                dateStr = DateUtilsCompat.todayIso(),
                timeStr = DateUtilsCompat.nowTime(),
                title = tr(lang, "Fetal Kick Session", "शिशु हलचल सत्र", "Baby Kick Session", "बाळाच्या हालचालीची नोंद", "শিশুর কিক সেশন", "குழந்தை அசைவு பதிவு"),
                metricValue = "$count kicks in $durationMins min"
            ),
            tr(lang, "Kick count session saved", "किक काउंट सेव हो गया", "Kick count save ho gaya", "किक नोंद जतन झाली", "কিক সেশন সংরক্ষিত", "அசைவுப் பதிவு சேமிக்கப்பட்டது")
        )
        resetKickCounter()
    }

    fun toggleContraction(lang: AppLang) {
        val now = System.currentTimeMillis()
        if (_contractionActiveStartMs.value == 0L) {
            if (contractionLastStartMs > 0L) {
                val intervalMin = ((now - contractionLastStartMs) / 60_000L).toInt().coerceAtLeast(1)
                _contractionIntervals.value = listOf(intervalMin) + _contractionIntervals.value
            }
            contractionLastStartMs = now
            _contractionActiveStartMs.value = now
            _contractionElapsedSec.value = 0
            contractionTimerJob?.cancel()
            contractionTimerJob = viewModelScope.launch {
                while (_contractionActiveStartMs.value > 0L) {
                    _contractionElapsedSec.value =
                        ((System.currentTimeMillis() - _contractionActiveStartMs.value) / 1000L).toInt().coerceAtLeast(0)
                    delay(500L)
                }
            }
        } else {
            val dur = ((now - _contractionActiveStartMs.value) / 1000L).toInt().coerceAtLeast(1)
            _contractionActiveStartMs.value = 0L
            contractionTimerJob?.cancel()
            val updated = listOf(dur) + _contractionDurations.value
            _contractionDurations.value = updated
            addLog(
                DailyLog(
                    journeyType = JourneyType.PREGNANT.code,
                    logType = "CONTRACTION",
                    dateStr = DateUtilsCompat.todayIso(),
                    timeStr = DateUtilsCompat.nowTime(),
                    title = tr(lang, "Contraction #${updated.size}", "संकुचन #${updated.size}"),
                    metricValue = "${dur}s"
                ),
                tr(lang, "Contraction logged", "कॉन्ट्रैक्शन दर्ज हुआ", "Contraction save ho gaya", "संकुचन नोंद झाले", "সংকোচন সংরক্ষিত", "சுருக்கம் பதிவு செய்யப்பட்டது")
            )
        }
        scheduleFamilySnapshotSync(lang)
    }

    fun explainReportInLanguage(report: MedicalReport, targetLang: AppLang) {
        if (report.id.isBlank()) return
        val cacheKey = "${report.id}_${targetLang.code}"
        if (_reportTranslations.value.containsKey(cacheKey)) return
        if (targetLang == AppLang.EN && report.summaryEnglish.isNotBlank()) {
            _reportTranslations.value = _reportTranslations.value + (cacheKey to report.summaryEnglish)
            return
        }
        if (targetLang == AppLang.HI && report.summaryHindi.isNotBlank()) {
            _reportTranslations.value = _reportTranslations.value + (cacheKey to report.summaryHindi)
            return
        }
        val gov = assistantCoordinator.governanceConfig.value
        viewModelScope.launch {
            _translatingReportKey.value = cacheKey
            try {
                val translated = aiRepository.translateReportSummary(
                    report = report,
                    targetLang = targetLang,
                    primaryModelId = gov.primaryModelId,
                    fallbackModelId = gov.fallbackModelId
                )
                if (translated.isNotBlank()) {
                    _reportTranslations.value = _reportTranslations.value + (cacheKey to translated)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Report translation failed", e)
                _statusBanner.value = e.localizedMessage ?: "Could not translate report"
            } finally {
                if (_translatingReportKey.value == cacheKey) {
                    _translatingReportKey.value = null
                }
            }
        }
    }

    fun addReminder(reminder: CareReminder, msg: String? = null) {
        viewModelScope.launch {
            val res = repository.addReminder(reminder)
            if (res.isSuccess) {
                if (msg != null) _statusBanner.value = msg
                scheduleFamilySnapshotSync()
            } else if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun toggleReminder(reminderId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleReminderComplete(reminderId, completed)
            if (completed) {
                ReminderNotificationHelper.cancelReminderAlarm(appContext, reminderId)
            }
            scheduleFamilySnapshotSync()
        }
    }

    fun toggleDoctorConfirmed(reminderId: String, confirmed: Boolean) {
        viewModelScope.launch {
            repository.toggleDoctorConfirmed(reminderId, confirmed)
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            ReminderNotificationHelper.cancelReminderAlarm(appContext, reminderId)
            repository.deleteReminder(reminderId)
            scheduleFamilySnapshotSync()
        }
    }

    fun addExpense(expense: TreatmentExpense, msg: String? = null) {
        viewModelScope.launch {
            val res = repository.addExpense(expense)
            if (res.isSuccess) {
                if (msg != null) _statusBanner.value = msg
                scheduleFamilySnapshotSync()
            } else if (res.isFailure) _statusBanner.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteExpense(expenseId: String) {
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
            scheduleFamilySnapshotSync()
        }
    }

    fun logAccess(actorRole: String, action: String, scope: String) {
        viewModelScope.launch {
            repository.addAccessLog(
                AccessLog(
                    actorRole = actorRole,
                    action = action,
                    scope = scope,
                    timestampStr = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}"
                )
            )
        }
    }

    private fun autoLogCheckInAnswerIfMeaningful(journey: JourneyType, cleanText: String, lang: AppLang) {
        val lower = cleanText.lowercase()
        val isPureCameraNav = lower in listOf("ok", "haan", "yes", "open camera", "camera open", "camera khol do", "haan camera khol do")
        if (cleanText.length < 4 || isPureCameraNav) return

        val mentionsDoctorOrTest = listOf("doctor", "dr", "test", "jach", "जांच", "रिपोर्ट", "report", "scan", "ultrasound", "bola", "कहा", "बोला")
            .any { it in lower }
        val logType = if (mentionsDoctorOrTest) "DOCTOR_NOTE" else "AI_CHECKIN"
        val title = if (mentionsDoctorOrTest) {
            tr(lang, "Doctor Visit & Test Answer", "डॉक्टर विज़िट व जाँच जवाब")
        } else {
            tr(lang, "Daily Check-In Answer", "दैनिक चेक-इन जवाब")
        }

        viewModelScope.launch {
            repository.addDailyLog(
                DailyLog(
                    journeyType = journey.code,
                    logType = logType,
                    dateStr = DateUtilsCompat.todayIso(),
                    timeStr = DateUtilsCompat.nowTime(),
                    title = title,
                    details = cleanText.take(1800)
                )
            )
        }
    }

    fun sendAiMessage(
        journey: JourneyType,
        lang: AppLang,
        voiceLangCode: String,
        userText: String,
        onReplyReady: (String) -> Unit = {},
        onBabyPitchReply: ((String) -> Unit)? = null
    ) {
        val prof = (userProfileState.value as? UiState.Success)?.data
        val plansNow = _remotePlans.value
        val detectedPlanIntent = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = userText,
            plans = plansNow,
            awaitingPlanSelection = assistantCoordinator.awaitingPlanSelection.value,
            awaitingCouponAnswer = assistantCoordinator.awaitingCouponAnswer.value
        )
        val isPlanConversation = detectedPlanIntent != PlanVoiceIntent.None

        val trialState = computeTrialState(prof)
        val planAccess = effectivePlanAccess(prof, journey)
        if (!isPlanConversation && !planAccess.aiVoice && !trialState.isTrialActive) {
            _statusBanner.value = tr(
                lang,
                "Your active plan does not include AI Voice Chat. Upgrade to continue.",
                "आपके वर्तमान प्लान में AI वॉइस चैट शामिल नहीं है। कृपया प्लान अपग्रेड करें।"
            )
            return
        }
        val remainingTurns = remainingDailyAiTurns(prof, journey)
        if (!isPlanConversation && remainingTurns != null && remainingTurns <= 0 && !trialState.isTrialActive) {
            appendJourneyChatMessage(
                journey,
                ChatMessage(
                    id = "quota_limit_${System.currentTimeMillis()}",
                    fromUser = false,
                    text = tr(
                        lang,
                        "Today's $FREE_DAILY_AI_LIMIT-message AI allowance is complete. Upgrade to an Unlimited AI plan in Settings to continue chatting anytime.",
                        "आज के $FREE_DAILY_AI_LIMIT AI संदेश पूरे हो गए हैं। अनलिमिटेड AI चैट के लिए सेटिंग्स से प्लान अपग्रेड करें।"
                    )
                )
            )
            return
        }
        if (!isPlanConversation && !planAccess.unlimitedAiChat) {
            viewModelScope.launch {
                runCatching { prefsStore.incrementDailyAiTurn(DateUtilsCompat.todayIso()) }
            }
        }

        val jProfiles = (journeyProfilesState.value as? UiState.Success)?.data.orEmpty()
        val jp = jProfiles.firstOrNull { it.journeyType == journey.code && it.status == "ACTIVE" }
            ?: jProfiles.firstOrNull { it.journeyType == journey.code }
        val reports = (reportsState.value as? UiState.Success)?.data.orEmpty()
        val logs = (dailyLogsState.value as? UiState.Success)?.data.orEmpty()
        val reminders = (remindersState.value as? UiState.Success)?.data.orEmpty()

        if (!isPlanConversation) {
            autoLogCheckInAnswerIfMeaningful(journey, userText.trim(), lang)
        }

        val currentMessages = _chatMessagesByJourney.value[journey.code].orEmpty()
        assistantCoordinator.sendMessageWithSafetyAndMemory(
            journey = journey,
            lang = lang,
            userProfile = prof,
            journeyProfile = jp,
            reports = reports,
            logs = logs,
            reminders = reminders,
            globalVoiceEnabled = featureControls.value.aiVoiceEnabled,
            currentMessages = currentMessages,
            onAppendMessage = { msg -> appendJourneyChatMessage(journey, msg) },
            onAiState = { state -> _aiUiState.value = state },
            userText = userText,
            plans = plansNow,
            trialDaysLeft = if (trialState.isTrialActive || trialState.isTrialExpired) trialState.daysRemaining else null,
            onReplyReady = onReplyReady,
            onBabyPitchReply = onBabyPitchReply
        )
    }

    fun startDailyVoiceCheckIn(
        journey: JourneyType,
        lang: AppLang,
        voiceLangCode: String,
        babyNickname: String,
        isScheduledTrigger: Boolean = false,
        onSpeak: (String) -> Unit
    ) {
        val prof = (userProfileState.value as? UiState.Success)?.data
        val jProfiles = (journeyProfilesState.value as? UiState.Success)?.data.orEmpty()
        val jp = jProfiles.firstOrNull { it.journeyType == journey.code && it.status == "ACTIVE" }
            ?: jProfiles.firstOrNull { it.journeyType == journey.code }
        val reminders = (remindersState.value as? UiState.Success)?.data.orEmpty()
        val logs = (dailyLogsState.value as? UiState.Success)?.data.orEmpty()

        assistantCoordinator.startJourneyAwareDailyCheckIn(
            journey = journey,
            lang = lang,
            userProfile = prof?.copy(
                voiceLanguage = voiceLangCode.ifBlank { prof.voiceLanguage },
                babyNickname = babyNickname.ifBlank { prof.babyNickname }
            ),
            journeyProfile = jp,
            reminders = reminders,
            logs = logs,
            globalVoiceEnabled = featureControls.value.aiVoiceEnabled,
            isScheduledTrigger = isScheduledTrigger,
            onAppendMessage = { msg -> appendJourneyChatMessage(journey, msg) },
            onSpeak = onSpeak
        )
    }

    fun askAboutReport(
        report: MedicalReport,
        journey: JourneyType,
        lang: AppLang,
        voiceLangCode: String,
        onReplyReady: (String) -> Unit = {}
    ) {
        val prompt = tr(
            lang,
            "Please explain my saved report '${report.title}' dated ${report.reportDate} (Patient: ${report.patientName}) in simple points.",
            "कृपया मेरी ${report.reportDate} तारीख की रिपोर्ट '${report.title}' (नाम: ${report.patientName}) को सरल भाषा में समझाएं।"
        )
        sendAiMessage(
            journey = journey,
            lang = lang,
            voiceLangCode = voiceLangCode,
            userText = prompt,
            onReplyReady = onReplyReady
        )
    }

    fun saveConversationToRecord(journey: JourneyType, lang: AppLang) {
        val recent = (_chatMessagesByJourney.value[journey.code] ?: _chatMessages.value).takeLast(6)
        if (recent.isEmpty()) return
        val summary = recent.joinToString("\n") { msg ->
            (if (msg.fromUser) "Mother: " else "Maa See Care AI: ") + msg.text
        }
        addLog(
            DailyLog(
                journeyType = journey.code,
                logType = "AI_CHECKIN",
                dateStr = DateUtilsCompat.todayIso(),
                timeStr = DateUtilsCompat.nowTime(),
                title = tr(lang, "AI Daily Check-In (${journey.titleEn})", "AI दैनिक चेक-इन (${journey.titleHi})"),
                details = summary.take(1950),
                metricValue = "${recent.size} msgs"
            ),
            msg = tr(lang, "Check-in saved to your private records", "चेक-इन आपके निजी रिकॉर्ड में सुरक्षित हो गया")
        )
    }

    fun analyzeAndSaveReport(
        journey: JourneyType,
        bitmaps: List<Bitmap>,
        rawText: String,
        sourceLabel: String,
        lang: AppLang,
        silentSave: Boolean = false
    ) {
        val gov = assistantCoordinator.governanceConfig.value
        val journeyCfg = gov.configFor(journey)
        val profNow = (userProfileState.value as? UiState.Success)?.data
        val planAccess = effectivePlanAccess(profNow, journey)
        if (!featureControls.value.ocrReportsEnabled || !journeyCfg.ocrEnabled || !planAccess.ocrReports) {
            _ocrUiState.value = OcrUiState.Error(
                if (!planAccess.ocrReports) {
                    tr(lang, "Report OCR is not included in your current plan. Upgrade to unlock OCR.", "आपके वर्तमान प्लान में रिपोर्ट OCR शामिल नहीं है। कृपया प्लान अपग्रेड करें।")
                } else {
                    tr(lang, "OCR Report Analysis is disabled in Admin Controls.", "एडमिन कंट्रोल में रिपोर्ट OCR बंद है।")
                }
            )
            return
        }
        if (bitmaps.isEmpty() && rawText.isBlank()) {
            _ocrUiState.value = OcrUiState.Error(
                tr(lang, "Please choose a report image/PDF or paste report text.", "कृपया रिपोर्ट की तस्वीर/PDF चुनें या टेक्स्ट लिखें।")
            )
            return
        }
        _ocrUiState.value = OcrUiState.Analyzing
        viewModelScope.launch {
            try {
                val prof = (userProfileState.value as? UiState.Success)?.data
                val analysis = aiRepository.analyzeMedicalReport(
                    journey = journey,
                    bitmaps = bitmaps,
                    rawReportText = rawText,
                    primaryModelId = gov.primaryModelId,
                    fallbackModelId = gov.fallbackModelId
                )
                if (prof != null) {
                    val (namesMatch, _) = DateUtilsCompat.doReportNamesMatchAccount(
                        accountName = prof.fullName,
                        accountSpouseName = prof.spouseName,
                        reportPatientName = analysis.patientName,
                        reportHusbandName = analysis.husbandName
                    )
                    if (!namesMatch) {
                        assistantCoordinator.recordOcrCompleted(success = false)
                        val registeredPair = listOf(prof.fullName, prof.spouseName)
                            .filter { it.isNotBlank() }
                            .joinToString(" / ")
                        val reportPair = listOf(analysis.patientName, analysis.husbandName)
                            .filter { it.isNotBlank() }
                            .joinToString(" / ")
                        _ocrUiState.value = OcrUiState.Error(
                            tr(
                                lang,
                                "Name mismatch: Your report ($reportPair) does not match your registered profile ($registeredPair). Report response cannot be provided unless patient and husband names match across all your reports.",
                                "नाम मेल नहीं खाया: आपकी रिपोर्ट का नाम ($reportPair) आपके खाते ($registeredPair) से मेल नहीं खा रहा है। जब तक रिपोर्ट में आपका व पति का नाम एक जैसा नहीं होगा, रिपोर्ट का जवाब नहीं दिया जाएगा।"
                            )
                        )
                        return@launch
                    }
                }
                val resolvedPatient = analysis.patientName.ifBlank { prof?.fullName.orEmpty() }
                val resolvedHusband = if (prof?.partnerSharingConsent == true) {
                    analysis.husbandName.ifBlank { prof.spouseName }
                } else {
                    analysis.husbandName
                }
                val resolvedDate = analysis.reportDate.ifBlank { DateUtilsCompat.todayIso() }

                val report = MedicalReport(
                    journeyType = journey.code,
                    category = analysis.category,
                    title = analysis.title,
                    patientName = resolvedPatient,
                    husbandName = resolvedHusband,
                    reportDate = resolvedDate,
                    extractedText = analysis.extractedText,
                    summaryHindi = analysis.summaryHindi,
                    summaryEnglish = analysis.summaryEnglish,
                    flaggedFindings = analysis.flaggedFindings,
                    uncertainFields = analysis.uncertainFields,
                    sourceLabel = sourceLabel
                )
                val saveRes = repository.addMedicalReport(report)
                if (saveRes.isSuccess) {
                    assistantCoordinator.recordOcrCompleted(success = true)
                    val enriched = analysis.copy(
                        patientName = resolvedPatient,
                        husbandName = resolvedHusband,
                        reportDate = resolvedDate
                    )
                    _ocrUiState.value = OcrUiState.Success(enriched, silentSave = silentSave)
                    val mismatchSuggestion = JourneyAutoDetectorHelper.evaluateJourneyMismatch(
                        activeJourney = journey,
                        analysis = enriched
                    )
                    if (mismatchSuggestion != null) {
                        _pendingJourneyCorrection.value = mismatchSuggestion
                    } else {
                        val jProfiles = (journeyProfilesState.value as? UiState.Success)?.data.orEmpty()
                        val activeProf = jProfiles.firstOrNull { it.journeyType == journey.code && it.status == "ACTIVE" }
                            ?: jProfiles.firstOrNull { it.journeyType == journey.code }
                            ?: JourneyProfile(userId = currentUserId, journeyType = journey.code, status = "ACTIVE")
                        val celebratedSet = activeProf.celebratedMilestonesCsv
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .toMutableSet()
                        val detectedJ = runCatching { JourneyType.fromCode(enriched.detectedJourneyType) }.getOrNull()
                        val celebration = MilestoneCelebrationHelper.evaluateReportCelebration(
                            activeJourney = journey,
                            detectedJourney = detectedJ,
                            reportTitle = enriched.title,
                            extractedText = enriched.extractedText,
                            flaggedFindings = enriched.flaggedFindings,
                            mamaName = prof?.fullName.orEmpty(),
                            lang = lang,
                            alreadyVerifiedPregnancy = activeProf.pregnancyVerifiedByReport,
                            celebratedKeys = celebratedSet
                        )
                        if (celebration != null) {
                            celebratedSet.add(celebration.key)
                            val updatedProf = activeProf.copy(
                                pregnancyVerifiedByReport = if (journey == JourneyType.PREGNANT) true else activeProf.pregnancyVerifiedByReport,
                                verifiedReportTitle = enriched.title,
                                celebratedMilestonesCsv = celebratedSet.joinToString(",")
                            )
                            val targetDocId = activeProf.id.ifBlank { journey.code }
                            repository.saveJourneyProfile(targetDocId, updatedProf)
                            runCatching { prefsStore.saveCelebrationMemory(celebration, DateUtilsCompat.todayIso()) }
                            _pendingCelebration.value = celebration
                        }
                    }
                    _statusBanner.value = if (silentSave) {
                        tr(
                            lang,
                            "Report saved quietly ($resolvedDate). Ask Baby AI anytime to hear details!",
                            "रिपोर्ट सुरक्षित सेव हो गई ($resolvedDate)। विवरण सुनने के लिए कभी भी AI से पूछें!"
                        )
                    } else {
                        tr(lang, "Report extracted & saved securely", "रिपोर्ट निकालकर सुरक्षित सेव कर दी गई")
                    }
                    appendJourneyChatMessage(
                        journey,
                        ChatMessage(
                            id = "ocr_saved_${System.currentTimeMillis()}",
                            fromUser = false,
                            text = tr(
                                lang,
                                "Database confirmed: your report '${analysis.title}' ($resolvedDate, Patient: $resolvedPatient) is saved safely in both Hindi & English. Ask me anytime if you want me to explain what's inside!",
                                "डेटाबेस पुष्टि: आपकी रिपोर्ट '${analysis.title}' (दिनांक: $resolvedDate, नाम: $resolvedPatient) हिंदी और अंग्रेज़ी में सुरक्षित सेव हो गई है। जब आप पूछेंगी कि रिपोर्ट में क्या है, तब मैं विस्तार से समझा दूँगी!"
                            )
                        )
                    )
                } else {
                    assistantCoordinator.recordOcrCompleted(success = false)
                    _ocrUiState.value = OcrUiState.Error(
                        saveRes.exceptionOrNull()?.localizedMessage ?: "Failed to save report to database"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "OCR timed out", e)
                assistantCoordinator.recordOcrCompleted(success = false)
                _ocrUiState.value = OcrUiState.Error(
                    tr(lang, "Report analysis timed out. Please retry.", "रिपोर्ट विश्लेषण का समय समाप्त हो गया।")
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "OCR failed", e)
                assistantCoordinator.recordOcrCompleted(success = false)
                _ocrUiState.value = OcrUiState.Error(e.localizedMessage ?: "OCR failed")
            }
        }
    }

    fun resetOcrState() {
        _ocrUiState.value = OcrUiState.Idle
    }

    fun exportPortableDpdpJson(context: Context, lang: AppLang) {
        val prof = (userProfileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
        val jProfiles = (journeyProfilesState.value as? UiState.Success)?.data.orEmpty()
        val reports = (reportsState.value as? UiState.Success)?.data.orEmpty()
        val logs = (dailyLogsState.value as? UiState.Success)?.data.orEmpty()
        val reminders = (remindersState.value as? UiState.Success)?.data.orEmpty()
        val expenses = (expensesState.value as? UiState.Success)?.data.orEmpty()
        val memories = (assistantCoordinator.memoriesState.value as? UiState.Success)?.data.orEmpty()
        val summaries = (assistantCoordinator.healthSummariesState.value as? UiState.Success)?.data.orEmpty()
        val accessLogs = (accessLogsState.value as? UiState.Success)?.data.orEmpty()

        val result = ComplianceAndDpdpCatalog.exportPortableJsonAndShare(
            context = context,
            uid = currentUserId,
            userProfile = prof,
            journeyProfiles = jProfiles,
            reports = reports,
            logs = logs,
            reminders = reminders,
            expenses = expenses,
            memories = memories,
            healthSummaries = summaries,
            accessLogs = accessLogs
        )
        if (result.isSuccess) {
            logAccess(
                actorRole = "PATIENT",
                action = "Exported portable DPDP §11 JSON health archive",
                scope = prof.activeJourney
            )
            _statusBanner.value = tr(
                lang,
                "DPDP JSON data archive prepared for sharing.",
                "DPDP JSON डेटा फाइल शेयर करने के लिए तैयार है।"
            )
        } else {
            _statusBanner.value = tr(
                lang,
                "Could not export JSON data archive.",
                "JSON डेटा फाइल तैयार नहीं हो सकी।"
            )
        }
    }

    fun deleteAccountAndAllData(
        credentialManager: CredentialManager,
        lang: AppLang
    ) {
        if (_isDeletingAccount.value) return
        _isDeletingAccount.value = true
        viewModelScope.launch {
            try {
                // 1. Cancel scheduled alarms and clear cached export/capture files
                withContext(Dispatchers.Default) {
                    val reminders = (remindersState.value as? UiState.Success)?.data.orEmpty()
                    reminders.forEach { rem ->
                        ReminderNotificationHelper.cancelReminderAlarm(appContext, rem.id)
                    }
                    ReminderNotificationHelper.scheduleDailyVoiceCheckInAlarm(
                        context = appContext,
                        enabled = false,
                        slot = "MORNING",
                        babyNickname = "",
                        lang = lang
                    )
                    ReminderNotificationHelper.cancelTrialCountdownNotifications(appContext)
                    File(appContext.cacheDir, "exports").deleteRecursively()
                    File(appContext.cacheDir, "captures").deleteRecursively()
                }

                // 2. Permanently delete all 9 Firestore subcollections + root user profile
                val deleteRes = repository.deleteEntireAccountAndAllData(currentUserId)
                if (deleteRes.isFailure) {
                    _isDeletingAccount.value = false
                    _statusBanner.value = deleteRes.exceptionOrNull()?.localizedMessage
                        ?: tr(lang, "Account data deletion failed. Please try again.", "खाता डेटा डिलीट नहीं हो सका। कृपया पुनः प्रयास करें।")
                    return@launch
                }

                // 3. Wipe on-device encrypted vault, DataStore prefs, and in-memory state
                withContext(Dispatchers.IO) {
                    LocalEncryptedVault(appContext).wipeUserVault(currentUserId)
                }
                prefsStore.clearAllPreferences()
                clearAllJourneyChats()
                _reportTranslations.value = emptyMap()
                resetKickCounter()

                // 4. Delete Firebase Auth record when recent-login permits, then sign out cleanly
                try {
                    Firebase.auth.currentUser?.delete()?.await()
                } catch (authEx: Exception) {
                    Log.w(TAG, "Auth user deletion deferred (cloud health data already erased): ${authEx.message}")
                }
                _isDeletingAccount.value = false
                signOut(credentialManager, viewModelScope)
            } catch (e: CancellationException) {
                _isDeletingAccount.value = false
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Full account deletion error", e)
                _isDeletingAccount.value = false
                _statusBanner.value = e.localizedMessage
                    ?: tr(lang, "Failed to delete account data.", "खाता डेटा हटाने में समस्या आई।")
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────
    // Multi-Member Family Care Circle & Husband/Elder Companion Actions
    // ─────────────────────────────────────────────────────────────────────

    fun setCompanionMode(active: Boolean) {
        _companionModeActive.value = active
        if (active) {
            refreshFamilyFeed()
        }
    }

    fun clearFamilyInviteOutcome() {
        _familyInviteOutcome.value = null
    }

    fun clearFamilyError() {
        _familyError.value = null
    }

    fun setPreselectedPaymentPlanId(planId: String?) {
        _preselectedPaymentPlanId.value = planId?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    }

    fun setPreselectedVoucherCode(code: String?) {
        _preselectedVoucherCode.value = code?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    }

    fun refreshFamilyCircle() {
        val baseUrl = paymentRepository.normalizeWorkerBaseUrl(paymentConfig.value.cloudflareWorkerUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) return
        viewModelScope.launch {
            _familyBusy.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                if (idToken.isBlank()) return@launch
                val res = familyRepository.fetchCircle(baseUrl, idToken)
                res.onSuccess { state ->
                    _familyCircleState.value = state
                    _familyError.value = null
                    if (state.linkedMembership != null) {
                        val feedRes = familyRepository.fetchFamilyFeed(baseUrl, idToken)
                        feedRes.onSuccess { feed ->
                            _familyFeedState.value = feed
                        }
                    } else if (state.usedSeats > 0) {
                        scheduleFamilySnapshotSync()
                    }
                }.onFailure { err ->
                    _familyError.value = err.localizedMessage
                }
            } finally {
                _familyBusy.value = false
            }
        }
    }

    fun refreshFamilyFeed() {
        refreshFamilyFeedInternal(silent = false)
    }

    private fun refreshFamilyFeedInternal(silent: Boolean) {
        val baseUrl = paymentRepository.normalizeWorkerBaseUrl(paymentConfig.value.cloudflareWorkerUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) return
        viewModelScope.launch {
            if (!silent) _familyBusy.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                if (idToken.isBlank()) return@launch
                val res = familyRepository.fetchFamilyFeed(baseUrl, idToken)
                res.onSuccess { feed ->
                    _familyFeedState.value = feed
                    _familyError.value = null
                    dispatchCompanionUrgentNotifications(feed)
                }.onFailure { err ->
                    if (!silent) _familyError.value = err.localizedMessage
                }
            } finally {
                if (!silent) _familyBusy.value = false
            }
        }
    }

    private suspend fun dispatchCompanionUrgentNotifications(feed: FamilyFeedState) {
        val snap = feed.snapshot
        val candidates = mutableListOf<Triple<String, String, String>>()
        if (snap.sosAlertActive) {
            candidates.add(
                Triple(
                    "sos_${snap.updatedAt.ifBlank { DateUtilsCompat.todayIso() }}",
                    "URGENT SOS ALERT — ${snap.ownerName}",
                    "${snap.ownerName} requested urgent help. Check Maa See Care immediately!"
                )
            )
        }
        if (snap.contractionAlertReady) {
            candidates.add(
                Triple(
                    "contraction_${snap.contractionCount}_${snap.contractionAvgIntervalMin}",
                    "Hospital Ready Alert — ${snap.ownerName}",
                    "Contractions ~${snap.contractionAvgIntervalMin} min apart (${snap.contractionCount} logged). Prepare hospital bag & call ${snap.doctorName.ifBlank { "doctor" }}!"
                )
            )
        }
        if (snap.ivfTriggerTime.isNotBlank()) {
            candidates.add(
                Triple(
                    "trigger_${snap.ivfTriggerTime}",
                    "IVF Trigger Injection Alert",
                    "Verify exact trigger shot timing: ${snap.ivfTriggerTime}"
                )
            )
        }
        val overdueRem = snap.reminders.firstOrNull { !it.completed && it.missedEscalation }
        if (overdueRem != null) {
            candidates.add(
                Triple(
                    "rem_${overdueRem.id}_${overdueRem.dueDate}",
                    "Overdue Reminder — ${snap.ownerName}",
                    "${overdueRem.title} (${overdueRem.time}) needs attention"
                )
            )
        }
        val latestNote = feed.careNotes.firstOrNull { it.fromUid != currentUserId }
        if (latestNote != null) {
            candidates.add(
                Triple(
                    "note_${latestNote.id}",
                    "Family Care Note from ${latestNote.fromName}",
                    latestNote.message
                )
            )
        }
        if (candidates.isEmpty()) return
        val seenKeys = runCatching { prefsStore.seenCompanionAlertsFlow.first() }.getOrDefault(emptySet())
        val fresh = candidates.filter { it.first !in seenKeys }
        if (fresh.isEmpty()) return
        withContext(Dispatchers.Default) {
            fresh.forEach { (key, title, body) ->
                runCatching {
                    ReminderNotificationHelper.showReminderNotification(
                        context = appContext,
                        title = title,
                        body = body,
                        notificationId = key.hashCode()
                    )
                }
            }
        }
        runCatching { prefsStore.markCompanionAlertsSeen(fresh.map { it.first }) }
    }

    fun inviteFamilyMember(
        name: String,
        relation: FamilyRelation,
        email: String,
        phone: String,
        permissions: FamilyPermissions,
        lang: AppLang
    ) {
        val baseUrl = paymentRepository.normalizeWorkerBaseUrl(paymentConfig.value.cloudflareWorkerUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            _familyInviteOutcome.value = FamilyInviteOutcome(
                ok = false,
                errorCode = "NO_BACKEND",
                message = tr(lang, "Connect Cloudflare Worker URL first.", "पहले Cloudflare Worker URL जोड़ें।")
            )
            return
        }
        viewModelScope.launch {
            _familyBusy.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                val outcome = familyRepository.inviteMember(
                    baseUrl = baseUrl,
                    bearerToken = idToken,
                    name = name,
                    relation = relation,
                    email = email,
                    phone = phone,
                    permissions = permissions
                )
                _familyInviteOutcome.value = outcome
                if (outcome.ok) {
                    _statusBanner.value = tr(
                        lang,
                        "Invite code ${outcome.member?.inviteCode.orEmpty()} ready for ${name.trim()}!",
                        "${name.trim()} के लिए इनवाइट कोड ${outcome.member?.inviteCode.orEmpty()} बन गया है!"
                    )
                    logAccess("PATIENT", "Invited ${relation.code}: ${name.trim()} (${outcome.member?.memberId})", "FAMILY_CIRCLE")
                    refreshFamilyCircle()
                    syncFamilySnapshotNow(lang)
                }
            } finally {
                _familyBusy.value = false
            }
        }
    }

    fun performFamilyMemberAction(
        action: String,
        memberId: String,
        inviteCode: String = "",
        permissions: FamilyPermissions? = null,
        lang: AppLang = AppLang.EN
    ) {
        val baseUrl = paymentRepository.normalizeWorkerBaseUrl(paymentConfig.value.cloudflareWorkerUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) return
        viewModelScope.launch {
            _familyBusy.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                val res = familyRepository.memberAction(
                    baseUrl = baseUrl,
                    bearerToken = idToken,
                    action = action,
                    memberId = memberId,
                    inviteCode = inviteCode,
                    permissions = permissions
                )
                res.onSuccess {
                    logAccess("PATIENT", "Family member action $action on $memberId", "FAMILY_CIRCLE")
                    _statusBanner.value = when (action.uppercase()) {
                        "PAUSE" -> tr(lang, "Member access paused immediately.", "सदस्य का एक्सेस तुरंत रोका गया।")
                        "RESUME" -> tr(lang, "Member access resumed.", "सदस्य का एक्सेस फिर से चालू किया गया।")
                        "REMOVE" -> tr(lang, "Member removed and seat freed.", "सदस्य हटाया गया और सीट खाली हुई।")
                        else -> tr(lang, "Permissions updated.", "अनुमतियां अपडेट हो गईं।")
                    }
                    refreshFamilyCircle()
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Action failed"
                }
            } finally {
                _familyBusy.value = false
            }
        }
    }

    fun joinFamilyCircle(
        inviteCode: String,
        memberName: String,
        lang: AppLang,
        fromPendingPref: Boolean = false
    ) {
        val baseUrl = paymentRepository.normalizeWorkerBaseUrl(paymentConfig.value.cloudflareWorkerUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) {
            if (!fromPendingPref) {
                _familyError.value = tr(lang, "Cloudflare Worker URL missing.", "Cloudflare Worker URL सेट नहीं है।")
            }
            return
        }
        val cleanCode = inviteCode.trim().uppercase().let { raw ->
            if (raw.matches(Regex("^\\d{6}$"))) "MSC-FAM-$raw" else raw
        }
        viewModelScope.launch {
            _familyBusy.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                if (idToken.isBlank()) return@launch
                val res = familyRepository.joinWithInviteCode(
                    baseUrl = baseUrl,
                    bearerToken = idToken,
                    inviteCode = cleanCode,
                    memberName = memberName
                )
                res.onSuccess { link ->
                    if (fromPendingPref) {
                        runCatching { prefsStore.clearPendingFamilyInvite() }
                    }
                    _familyError.value = null
                    _companionModeActive.value = true
                    _statusBanner.value = tr(
                        lang,
                        "Linked to ${link.ownerName}'s care circle as ${link.relation.label(lang)}!",
                        "${link.ownerName} के परिवार केयर सर्कल से जुड़ गए!"
                    )
                    refreshFamilyCircle()
                }.onFailure { err ->
                    if (fromPendingPref) {
                        runCatching { prefsStore.clearPendingFamilyInvite() }
                    }
                    _familyError.value = err.localizedMessage
                    _statusBanner.value = err.localizedMessage
                        ?: tr(lang, "Could not join family circle.", "कोड मान्य नहीं है या एक्सपायर हो गया।")
                }
            } finally {
                _familyBusy.value = false
            }
        }
    }

    fun sendFamilyCareNote(
        kind: String,
        message: String,
        lang: AppLang
    ) {
        val cleanMsg = message.trim()
        if (cleanMsg.isEmpty()) return
        val baseUrl = paymentRepository.normalizeWorkerBaseUrl(paymentConfig.value.cloudflareWorkerUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) return
        viewModelScope.launch {
            _familyBusy.value = true
            try {
                val idToken = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                val res = familyRepository.postCareNote(baseUrl, idToken, kind, cleanMsg)
                res.onSuccess { updatedNotes ->
                    _familyCircleState.value = _familyCircleState.value?.copy(careNotes = updatedNotes)
                    _familyFeedState.value = _familyFeedState.value?.copy(careNotes = updatedNotes)
                    _statusBanner.value = tr(
                        lang,
                        "Care update sent to family circle!",
                        "परिवार केयर अपडेट भेज दिया गया!"
                    )
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not send care note"
                }
            } finally {
                _familyBusy.value = false
            }
        }
    }

    fun scheduleFamilySnapshotSync(lang: AppLang = AppLang.EN) {
        val circle = _familyCircleState.value ?: return
        if (circle.usedSeats <= 0 && !circle.isActivePlan) return
        snapshotSyncJob?.cancel()
        snapshotSyncJob = viewModelScope.launch {
            delay(850L)
            syncFamilySnapshotNow(lang)
        }
    }

    fun syncFamilySnapshotNow(lang: AppLang = AppLang.EN) {
        val baseUrl = paymentRepository.normalizeWorkerBaseUrl(paymentConfig.value.cloudflareWorkerUrl)
        if (!baseUrl.startsWith("https://", ignoreCase = true)) return
        val prof = (userProfileState.value as? UiState.Success)?.data ?: return
        val circle = _familyCircleState.value
        if (circle != null && circle.usedSeats <= 0 && circle.members.isEmpty()) return

        viewModelScope.launch {
            val idToken = runCatching {
                Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
            }.getOrNull().orEmpty()
            if (idToken.isBlank()) return@launch
            val snapshot = buildFamilySharedSnapshot(prof, lang)
            familyRepository.syncSnapshot(baseUrl, idToken, snapshot)
        }
    }

    private fun buildFamilySharedSnapshot(prof: UserProfile, lang: AppLang): FamilySharedSnapshot {
        val activeJourney = JourneyType.fromCode(prof.activeJourney)
        val jProfiles = (journeyProfilesState.value as? UiState.Success)?.data.orEmpty()
        val jp = jProfiles.firstOrNull { it.journeyType == activeJourney.code && it.status == "ACTIVE" }
            ?: jProfiles.firstOrNull { it.journeyType == activeJourney.code }
        val reminders = (remindersState.value as? UiState.Success)?.data.orEmpty()
        val reports = (reportsState.value as? UiState.Success)?.data.orEmpty()
        val logs = (dailyLogsState.value as? UiState.Success)?.data.orEmpty()
        val expenses = (expensesState.value as? UiState.Success)?.data.orEmpty()

        val todayIso = DateUtilsCompat.todayIso()
        val pendingReminders = reminders.filter {
            it.journeyType.equals(activeJourney.code, true) || it.journeyType.isBlank()
        }.take(10).map { r ->
            val overdue = !r.completed && r.dueDate.isNotBlank() && r.dueDate <= todayIso
            FamilyReminderItem(
                id = r.id,
                title = r.title,
                type = r.reminderType,
                time = r.scheduleText,
                completed = r.completed,
                dueDate = r.dueDate,
                missedEscalation = overdue
            )
        }

        val sharedReports = reports.take(6).map { rep ->
            FamilySharedReport(
                id = rep.id,
                title = rep.title,
                date = rep.reportDate,
                summary = rep.summaryHindi.ifBlank { rep.summaryEnglish }.take(240),
                journeyType = rep.journeyType
            )
        }

        val packedCodes = logs.filter { it.logType == "HOSPITAL_BAG" }.map { it.title }.toSet()
        val bagItems = PregnancyCatalog.hospitalBagItems.map { item ->
            FamilyBagItem(
                id = item.code,
                title = tr(lang, item.titleEn, item.titleHi),
                packed = item.code in packedCodes
            )
        }
        val bagPackedCount = bagItems.count { it.packed }

        val intervals = _contractionIntervals.value
        val avgInterval = if (intervals.isNotEmpty()) intervals.take(4).average().toInt() else 0
        val durations = _contractionDurations.value
        val contractionAlertReady = avgInterval in 1..6 && durations.size >= 3

        val triggerRem = reminders.firstOrNull {
            it.title.contains("trigger", true) || it.title.contains("hcg", true) || it.title.contains("injection", true)
        }
        val ivfTriggerTime = triggerRem?.let { "${it.dueDate} ${it.scheduleText}".trim() }.orEmpty()
        val ivfStage = jp?.currentStage.orEmpty().ifBlank { "Consultation / Monitoring" }

        val fertileWindowText = if (activeJourney == JourneyType.CONCEIVE && jp != null) {
            val cycleLen = jp.cycleLengthDays.coerceIn(20L, 45L).toInt()
            val ovDay = (cycleLen - 14).coerceIn(8, 28)
            val lmp = jp.lmpDate
            if (lmp.isNotBlank()) {
                val startFertile = DateUtilsCompat.addDaysIso(lmp, (ovDay - 3).coerceAtLeast(5))
                val endFertile = DateUtilsCompat.addDaysIso(lmp, ovDay + 1)
                "Cycle ${cycleLen}d • Fertile Window: ${DateUtilsCompat.formatDisplay(startFertile)} – ${DateUtilsCompat.formatDisplay(endFertile)}"
            } else {
                "Cycle ${cycleLen}d • Period ${jp.periodDurationDays}d • Ovulation est. Day $ovDay"
            }
        } else ""

        val lastFeedLog = logs.firstOrNull { it.logType.contains("FEED", true) }
        val lastDiaperLog = logs.firstOrNull { it.logType.contains("DIAPER", true) }
        val totalExpenseInr = expenses.sumOf { it.amountInr }.toInt()

        var stageTitle = activeJourney.titleEn
        var stageSubtitle = prof.fullName.ifBlank { "Maa See Care Member" }
        var highlights = emptyList<String>()
        var husbandTip = ""
        var elderHindiSummary = ""

        when (activeJourney) {
            JourneyType.PREGNANT -> {
                val lmp = jp?.lmpDate.orEmpty()
                val progress = if (lmp.isNotBlank()) PregnancyCatalog.calculateProgress(lmp) else null
                stageTitle = if (progress != null) "Week ${progress.currentWeek} (${progress.currentWeek * 100 / 40}%)" else "Pregnancy Care"
                stageSubtitle = if (progress != null) "EDD: ${DateUtilsCompat.formatDisplay(progress.computedEddDate)} • Trimester ${progress.trimester}" else "Weekly Maternal Monitoring"
                highlights = listOfNotNull(
                    "Hospital Bag: $bagPackedCount / ${bagItems.size} packed",
                    if (contractionAlertReady) "ALERT: Regular contractions (~$avgInterval min apart) — call hospital!" else "Contractions logged today: ${durations.size}",
                    jp?.doctorName?.takeIf { it.isNotBlank() }?.let { "Doctor: $it" }
                )
                husbandTip = if (contractionAlertReady) {
                    "Hospital jaane ka samay ho sakta hai! Hospital bag & reports file check karein aur doctor ko call karein."
                } else {
                    "Aaj ${prof.fullName.ifBlank { "Maa" }} ko iron/calcium medicine time par yaad dilayein aur 15 min walk par saath jayein."
                }
                elderHindiSummary = "${prof.fullName.ifBlank { "बहू" }} का गर्भावस्था का ${progress?.currentWeek ?: ""}वां सप्ताह चल रहा है। आज ${pendingReminders.count { !it.completed }} दवाइयां या जांच बाकी हैं और अस्पताल का बैग ${bagPackedCount} में से ${bagItems.size} सामान तैयार है। कृपया समय पर दवाई और आराम का ध्यान रखें।"
            }
            JourneyType.CONCEIVE -> {
                stageTitle = "Trying to Conceive"
                stageSubtitle = fertileWindowText.ifBlank { "Natural Cycle & Partner Fertility Wellness" }
                highlights = listOfNotNull(
                    "Cycle Length: ${jp?.cycleLengthDays ?: 28} days",
                    "Pending Supplements / Appointments: ${pendingReminders.count { !it.completed }}",
                    "Reports synced: ${sharedReports.size}"
                )
                husbandTip = "Emotional pressure na banayein — saath me healthy dinner lein, apni Zinc/Folic Acid ya lifestyle routine follow karein, aur clinic scan ke din saath jayein."
                elderHindiSummary = "गर्भधारण की कोशिश का स्वास्थ्य प्लान सक्रिय है। डॉक्टर की सलाह के अनुसार समय पर फोलिक एसिड और पौष्टिक आहार दें। बिना किसी तनाव के शांत और सकारात्मक माहौल बनाए रखें।"
            }
            JourneyType.IVF_IUI -> {
                stageTitle = "${jp?.treatmentType?.ifBlank { "IVF" }} • $ivfStage"
                stageSubtitle = if (ivfTriggerTime.isNotBlank()) "CRITICAL Trigger Shot: $ivfTriggerTime" else "Precision Follicle & Injection Schedule"
                highlights = listOfNotNull(
                    if (ivfTriggerTime.isNotBlank()) "Trigger Injection Alarm: $ivfTriggerTime" else null,
                    "Clinic: ${jp?.hospitalName?.ifBlank { "Fertility Center" }}",
                    "Treatment Total Logged: ₹$totalExpenseInr"
                )
                husbandTip = if (ivfTriggerTime.isNotBlank()) {
                    "SABSE ZAROORI: Trigger injection ka exact time ($ivfTriggerTime) 15 min pehle verify karein — yeh 1 minute bhi miss nahi hona chahiye!"
                } else {
                    "IVF/IUI ke injections aur clinic scans ke dauran emotional support aur travel help sabse bada sahara hota hai."
                }
                elderHindiSummary = "${jp?.treatmentType ?: "IVF"} उपचार अभी '$ivfStage' चरण में है। ${if (ivfTriggerTime.isNotBlank()) "ट्रिगर इंजेक्शन का समय $ivfTriggerTime बेहद जरूरी है।" else ""} कृपया किसी भी तरह का भारी काम या मानसिक तनाव न होने दें और समय पर दवाई दिलाएं।"
            }
            JourneyType.POSTPARTUM -> {
                val babyTitle = jp?.babyName?.ifBlank { prof.babyNickname.ifBlank { "Newborn Baby" } }.orEmpty()
                stageTitle = "Mother & $babyTitle Care"
                stageSubtitle = "Recovery + Newborn Feed, Diaper & Vaccination Sync"
                highlights = listOfNotNull(
                    lastFeedLog?.let { "Last Feed: ${it.timeStr} (${it.metricValue})" },
                    lastDiaperLog?.let { "Last Diaper: ${it.timeStr}" },
                    "Vaccines / Reminders left: ${pendingReminders.count { !it.completed }}"
                )
                husbandTip = "Raat ki ek feed ya diaper duty aap lein taaki ${prof.fullName.ifBlank { "Maa" }} ko 3-4 ghante ki lagatar neend mil sake — recovery ke liye neend sabse zaroori hai."
                elderHindiSummary = "प्रसव के बाद माँ और शिशु की देखभाल चल रही है। माँ को गर्म व पौष्टिक भोजन और पूरी नींद की जरूरत है। आज शिशु के ${pendingReminders.count { !it.completed }} टीके या दवाई की याद दिलाना बाकी है।"
            }
        }

        return FamilySharedSnapshot(
            activeJourney = activeJourney.code,
            ownerName = prof.fullName.ifBlank { "Maa See Care" },
            ownerAccountId = prof.accountId,
            stageTitle = stageTitle,
            stageSubtitle = stageSubtitle,
            journeyHighlights = highlights,
            husbandTip = husbandTip,
            elderHindiSummary = elderHindiSummary,
            doctorName = jp?.doctorName.orEmpty(),
            hospitalName = jp?.hospitalName.orEmpty(),
            bloodGroup = jp?.bloodGroup.orEmpty(),
            allergies = jp?.allergies.orEmpty(),
            emergencyContact = prof.emergencyContact,
            reminders = pendingReminders,
            reports = sharedReports,
            hospitalBagPackedCount = bagPackedCount,
            hospitalBagTotalCount = bagItems.size,
            hospitalBagItems = bagItems,
            contractionActive = _contractionActiveStartMs.value > 0L,
            contractionElapsedSec = _contractionElapsedSec.value,
            contractionAvgIntervalMin = avgInterval,
            contractionCount = durations.size,
            contractionAlertReady = contractionAlertReady,
            ivfTriggerTime = ivfTriggerTime,
            ivfStage = ivfStage,
            ttcFertileWindow = fertileWindowText,
            postpartumLastFeed = lastFeedLog?.let { "${it.timeStr} ${it.metricValue}" }.orEmpty(),
            postpartumLastDiaper = lastDiaperLog?.let { "${it.timeStr} ${it.metricValue}" }.orEmpty(),
            expensesTotalInr = totalExpenseInr,
            sosAlertActive = contractionAlertReady
        )
    }
}
