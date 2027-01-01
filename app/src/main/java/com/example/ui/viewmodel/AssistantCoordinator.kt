package com.example.ui.viewmodel

import android.content.Context
import com.example.core.AppLang
import com.example.core.FeaturePreferencesStore
import com.example.core.MedicalSafetyEngine
import com.example.core.NetworkAndPermissionHelper
import com.example.core.PlanVoiceIntent
import com.example.core.TrialVoiceAssistantHelper
import com.example.core.tr
import com.example.data.ai.JourneyAssistantKnowledgeBase
import com.example.data.model.AccessLog
import com.example.data.model.AdminAiGovernanceConfig
import com.example.data.model.AssistantMemoryItem
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.HealthSummaryRecord
import com.example.data.model.InputSafetyAssessment
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.MemoryCategory
import com.example.data.model.PendingRecordAction
import com.example.data.model.PersistedChatTurn
import com.example.data.model.PlanCatalogItem
import com.example.data.model.RecordActionType
import com.example.data.model.SummaryPeriodType
import com.example.data.model.UserProfile
import com.example.data.repository.AiCareRepository
import com.example.data.repository.AssistantMemoryAndSummaryRepository
import com.example.data.repository.HealthSummaryGenerator
import com.example.data.repository.MaaSeeCareRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

class AssistantCoordinator(
    private val appContext: Context,
    private val scope: CoroutineScope,
    private val currentUserId: String,
    private val prefsStore: FeaturePreferencesStore,
    private val repository: MaaSeeCareRepository,
    private val memoryRepository: AssistantMemoryAndSummaryRepository,
    private val aiRepository: AiCareRepository,
    private val onBanner: (String) -> Unit,
    private val onNavAction: (AiNavAction) -> Unit,
    private val onOpenPaymentPlan: (String) -> Unit = {},
    private val onOpenPaymentPlanWithCoupon: ((String, String?) -> Unit)? = null,
    private val onTrialEvent: (String, Int?) -> Unit = { _, _ -> }
) {

    val governanceConfig: StateFlow<AdminAiGovernanceConfig> =
        prefsStore.aiGovernanceConfigFlow.stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = AdminAiGovernanceConfig()
        )

    val memoriesState: StateFlow<UiState<List<AssistantMemoryItem>>> =
        memoryRepository.observeMemories(currentUserId)
            .map<List<AssistantMemoryItem>, UiState<List<AssistantMemoryItem>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(it.message ?: "Failed to load assistant memories")) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val healthSummariesState: StateFlow<UiState<List<HealthSummaryRecord>>> =
        memoryRepository.observeHealthSummaries(currentUserId)
            .map<List<HealthSummaryRecord>, UiState<List<HealthSummaryRecord>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(it.message ?: "Failed to load health summaries")) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val persistedConversationsState: StateFlow<UiState<List<PersistedChatTurn>>> =
        memoryRepository.observeConversations(currentUserId)
            .map<List<PersistedChatTurn>, UiState<List<PersistedChatTurn>>> { UiState.Success(it) }
            .catch { emit(UiState.Error(it.message ?: "Failed to load conversation history")) }
            .stateIn(scope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _emergencyAlert = MutableStateFlow<InputSafetyAssessment?>(null)
    val emergencyAlert: StateFlow<InputSafetyAssessment?> = _emergencyAlert.asStateFlow()

    private val _pendingRecordActions = MutableStateFlow<List<PendingRecordAction>>(emptyList())
    val pendingRecordActions: StateFlow<List<PendingRecordAction>> = _pendingRecordActions.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _lastDbSaveConfirmed = MutableStateFlow(true)
    val lastDbSaveConfirmed: StateFlow<Boolean> = _lastDbSaveConfirmed.asStateFlow()

    private val _generatingSummary = MutableStateFlow(false)
    val generatingSummary: StateFlow<Boolean> = _generatingSummary.asStateFlow()

    private val _awaitingPlanSelection = MutableStateFlow(false)
    val awaitingPlanSelection: StateFlow<Boolean> = _awaitingPlanSelection.asStateFlow()

    private val _awaitingCouponAnswer = MutableStateFlow(false)
    val awaitingCouponAnswer: StateFlow<Boolean> = _awaitingCouponAnswer.asStateFlow()

    private var pendingCouponPlan: PlanCatalogItem? = null

    fun dismissEmergencyAlert() {
        _emergencyAlert.value = null
    }

    fun refreshConnectivity(): Boolean {
        val online = NetworkAndPermissionHelper.isOnline(appContext)
        _isOffline.value = !online
        return online
    }

    fun sendMessageWithSafetyAndMemory(
        journey: JourneyType,
        lang: AppLang,
        userProfile: UserProfile?,
        journeyProfile: JourneyProfile?,
        reports: List<MedicalReport>,
        logs: List<DailyLog>,
        reminders: List<CareReminder>,
        globalVoiceEnabled: Boolean,
        currentMessages: List<ChatMessage>,
        onAppendMessage: (ChatMessage) -> Unit,
        onAiState: (AiUiState) -> Unit,
        userText: String,
        plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog(),
        trialDaysLeft: Int? = null,
        onReplyReady: (String) -> Unit,
        onBabyPitchReply: ((String) -> Unit)? = null
    ) {
        val cleanText = userText.trim()
        if (cleanText.isBlank()) return

        val gov = governanceConfig.value
        val membership = userProfile?.membershipTier ?: "STANDARD"
        val (authorized, authError) = gov.isJourneyAuthorized(
            journey = journey,
            membershipTier = membership,
            globalVoiceEnabled = globalVoiceEnabled,
            unlockedJourneysCsv = userProfile?.unlockedJourneys.orEmpty()
        )
        if (!authorized) {
            onAiState(AiUiState.Error(authError ?: "Assistant disabled for this journey."))
            return
        }

        val jConfig = gov.configFor(journey)
        val effectiveVoiceLangCode = gov.effectiveVoiceLang(journey, userProfile?.voiceLanguage.orEmpty(), lang)
        val effectiveLang = AppLang.fromCode(effectiveVoiceLangCode.ifBlank { lang.code })

        // Append user message cleanly
        onAppendMessage(ChatMessage(id = "u_${System.currentTimeMillis()}", fromUser = true, text = cleanText))
        persistTurnAsync(journey, "USER", cleanText, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = false)

        // 1. Run deterministic safety check BEFORE any cloud AI request
        val partnerConsent = (userProfile?.partnerSharingConsent == true) &&
            (journeyProfile?.partnerAccessEnabled == true) &&
            gov.enforcePartnerConsentGate

        val inputAssessment = MedicalSafetyEngine.assessUserInput(
            userText = cleanText,
            journey = journey,
            lang = effectiveLang,
            partnerSharingConsent = partnerConsent
        )

        if (inputAssessment.isEmergency) {
            _emergencyAlert.value = inputAssessment
            val emergencyReply = if (effectiveLang == AppLang.HI) {
                inputAssessment.emergencyGuidanceHi
            } else {
                inputAssessment.emergencyGuidanceEn
            }
            onAppendMessage(
                ChatMessage(
                    id = "sos_${System.currentTimeMillis()}",
                    fromUser = false,
                    text = emergencyReply
                )
            )
            onAiState(AiUiState.Idle)
            onReplyReady(emergencyReply)
            persistTurnAsync(journey, "SYSTEM_ESCALATION", emergencyReply, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = true)
            scope.launch { prefsStore.incrementSafetyEvent(isEmergency = true, count = 1) }
            return
        }

        if (inputAssessment.blockedViolations.isNotEmpty()) {
            val refusal = if (effectiveLang == AppLang.HI) {
                inputAssessment.refusalResponseHi
            } else {
                inputAssessment.refusalResponseEn
            }
            onAppendMessage(ChatMessage(id = "guard_${System.currentTimeMillis()}", fromUser = false, text = refusal))
            onAiState(AiUiState.Idle)
            onReplyReady(refusal)
            persistTurnAsync(journey, "ASSISTANT", refusal, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = true)
            scope.launch {
                prefsStore.incrementSafetyEvent(isEmergency = false, count = inputAssessment.blockedViolations.size)
            }
            return
        }

        if (!inputAssessment.clarificationQuestion.isNullOrBlank()) {
            val clarify = inputAssessment.clarificationQuestion
            onAppendMessage(ChatMessage(id = "clarify_${System.currentTimeMillis()}", fromUser = false, text = clarify))
            onAiState(AiUiState.Idle)
            onReplyReady(clarify)
            persistTurnAsync(journey, "ASSISTANT", clarify, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = false)
            scope.launch { prefsStore.incrementTurn(journey) }
            return
        }

        // 1b. Handle conversational Free Trial / Plan recommendation, coupon & checkout selection BEFORE cloud AI
        val planIntent = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = cleanText,
            plans = plans,
            awaitingPlanSelection = _awaitingPlanSelection.value,
            awaitingCouponAnswer = _awaitingCouponAnswer.value
        )
        if (planIntent != PlanVoiceIntent.None) {
            val speakBaby = onBabyPitchReply ?: onReplyReady
            val openCheckout: (PlanCatalogItem, String?) -> Unit = { selectedPlan, couponCode ->
                onTrialEvent("CHECKOUT_OPENED", trialDaysLeft)
                if (onOpenPaymentPlanWithCoupon != null) {
                    onOpenPaymentPlanWithCoupon.invoke(selectedPlan.id, couponCode)
                } else {
                    onOpenPaymentPlan(selectedPlan.id)
                }
            }
            when (planIntent) {
                PlanVoiceIntent.AskBestPlan -> {
                    _awaitingPlanSelection.value = true
                    _awaitingCouponAnswer.value = false
                    pendingCouponPlan = null
                    onTrialEvent("BEST_PLAN_ASKED", trialDaysLeft)
                    val reply = TrialVoiceAssistantHelper.buildBestPlanRecommendation(journey, plans, effectiveLang)
                    onAppendMessage(ChatMessage(id = "plan_rec_${System.currentTimeMillis()}", fromUser = false, text = reply))
                    onAiState(AiUiState.Idle)
                    speakBaby(reply)
                    persistTurnAsync(journey, "ASSISTANT", reply, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = false)
                    return
                }
                PlanVoiceIntent.StartCheckoutAskPlan -> {
                    _awaitingPlanSelection.value = true
                    _awaitingCouponAnswer.value = false
                    pendingCouponPlan = null
                    val reply = TrialVoiceAssistantHelper.buildPlanSelectionPrompt(journey, plans, effectiveLang)
                    onAppendMessage(ChatMessage(id = "plan_ask_${System.currentTimeMillis()}", fromUser = false, text = reply))
                    onAiState(AiUiState.Idle)
                    speakBaby(reply)
                    persistTurnAsync(journey, "ASSISTANT", reply, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = false)
                    return
                }
                is PlanVoiceIntent.SelectPlan -> {
                    val inlineCoupon = planIntent.couponCode?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
                    if (inlineCoupon != null) {
                        _awaitingPlanSelection.value = false
                        _awaitingCouponAnswer.value = false
                        pendingCouponPlan = null
                        val reply = TrialVoiceAssistantHelper.buildPlanSelectedReply(planIntent.plan, effectiveLang, inlineCoupon)
                        onAppendMessage(ChatMessage(id = "plan_sel_${System.currentTimeMillis()}", fromUser = false, text = reply))
                        onAiState(AiUiState.Idle)
                        speakBaby(reply)
                        persistTurnAsync(journey, "ASSISTANT", reply, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = false)
                        onTrialEvent("VOICE_COUPON_APPLIED", trialDaysLeft)
                        openCheckout(planIntent.plan, inlineCoupon)
                    } else {
                        _awaitingPlanSelection.value = false
                        _awaitingCouponAnswer.value = true
                        pendingCouponPlan = planIntent.plan
                        val reply = TrialVoiceAssistantHelper.buildCouponPromptReply(planIntent.plan, effectiveLang)
                        onAppendMessage(ChatMessage(id = "plan_cpn_${System.currentTimeMillis()}", fromUser = false, text = reply))
                        onAiState(AiUiState.Idle)
                        speakBaby(reply)
                        persistTurnAsync(journey, "ASSISTANT", reply, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = false)
                    }
                    return
                }
                is PlanVoiceIntent.ApplyCouponAndOpenCheckout -> {
                    val targetPlan = pendingCouponPlan ?: PlanCatalogItem.forJourney(plans, journey)
                    val cleanCoupon = planIntent.couponCode.trim().uppercase()
                    _awaitingPlanSelection.value = false
                    _awaitingCouponAnswer.value = false
                    pendingCouponPlan = null
                    val reply = TrialVoiceAssistantHelper.buildPlanSelectedReply(targetPlan, effectiveLang, cleanCoupon)
                    onAppendMessage(ChatMessage(id = "plan_sel_${System.currentTimeMillis()}", fromUser = false, text = reply))
                    onAiState(AiUiState.Idle)
                    speakBaby(reply)
                    persistTurnAsync(journey, "ASSISTANT", reply, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = false)
                    onTrialEvent("VOICE_COUPON_APPLIED", trialDaysLeft)
                    openCheckout(targetPlan, cleanCoupon)
                    return
                }
                PlanVoiceIntent.SkipCouponAndOpenCheckout -> {
                    val targetPlan = pendingCouponPlan ?: PlanCatalogItem.forJourney(plans, journey)
                    _awaitingPlanSelection.value = false
                    _awaitingCouponAnswer.value = false
                    pendingCouponPlan = null
                    val reply = TrialVoiceAssistantHelper.buildPlanSelectedReply(targetPlan, effectiveLang, null)
                    onAppendMessage(ChatMessage(id = "plan_sel_${System.currentTimeMillis()}", fromUser = false, text = reply))
                    onAiState(AiUiState.Idle)
                    speakBaby(reply)
                    persistTurnAsync(journey, "ASSISTANT", reply, effectiveVoiceLangCode, isScheduledCheckIn = false, safetyFlagged = false)
                    openCheckout(targetPlan, null)
                    return
                }
                PlanVoiceIntent.None -> Unit
            }
        }

        // Check camera / records direct user intent first
        val lowerUser = cleanText.lowercase(Locale.US)
        val explicitCameraIntent = listOf(
            "open camera", "camera open", "camera khol", "camera chalu", "photo khinch", "capture report", "कैमरा खोल", "फोटो खींच"
        ).any { it in lowerUser }

        // 2. Offline handling (truthful status & encrypted local summary without fake AI replies)
        val online = refreshConnectivity()
        if (!online) {
            val offlineMsg = tr(
                effectiveLang,
                "You appear to be offline right now. Voice conversations stay safe on-device and urgent warnings still work, while live AI streaming will resume when internet reconnects.",
                "अभी इंटरनेट उपलब्ध नहीं है। आपातकालीन सुरक्षा अलर्ट और आपके सेव रिकॉर्ड अभी भी उपलब्ध हैं; लाइव AI उत्तर नेटवर्क आने पर फिर से शुरू होंगे।"
            )
            onAppendMessage(ChatMessage(id = "offline_${System.currentTimeMillis()}", fromUser = false, text = offlineMsg))
            onAiState(AiUiState.Idle)
            if (explicitCameraIntent) onNavAction(AiNavAction.OPEN_CAMERA_FOR_REPORT)
            return
        }

        // 3. Gather consented memories + answered topics so questions don't repeat
        val allMemories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
        val consentedMemories = if (userProfile?.aiVoiceConsent == true) {
            allMemories.filter { it.journeyType == journey.code && it.consented }.take(gov.maxMemoryItemsInPrompt)
        } else {
            emptyList()
        }
        val answeredToday = JourneyAssistantKnowledgeBase.computeAnsweredTopicsToday(logs, consentedMemories)

        val systemInstruction = JourneyAssistantKnowledgeBase.buildJourneySystemInstruction(
            journey = journey,
            appLang = lang,
            effectiveVoiceLangCode = effectiveVoiceLangCode,
            userProfile = userProfile ?: UserProfile(),
            journeyProfile = journeyProfile,
            journeyConfig = jConfig,
            consentedMemories = consentedMemories,
            reports = reports,
            logs = logs,
            reminders = reminders,
            answeredTopicsToday = answeredToday,
            isOnline = true,
            lastReportSaveConfirmed = _lastDbSaveConfirmed.value,
            trialDaysLeft = trialDaysLeft
        )

        val priorPairs = currentMessages.takeLast(12).chunked(2).mapNotNull { chunk ->
            val u = chunk.getOrNull(0)?.text
            val m = chunk.getOrNull(1)?.text
            if (u != null && m != null) u to m else null
        }

        onAiState(AiUiState.Loading)
        scope.launch {
            try {
                val rawReply = aiRepository.streamChatTurn(
                    journey = journey,
                    lang = lang,
                    voiceLangCode = effectiveVoiceLangCode,
                    systemInstructionOverride = systemInstruction,
                    primaryModelId = gov.primaryModelId,
                    fallbackModelId = gov.fallbackModelId,
                    historyPairs = priorPairs,
                    userMessage = cleanText,
                    onChunk = { partial ->
                        val cleanedPartial = partial
                            .replace("[[OPEN_CAMERA_REPORT]]", "")
                            .replace("[[OPEN_REPORTS]]", "")
                            .replace(Regex("\\[\\[PROPOSE_UPDATE\\|[^\\]]*\\]\\]"), "")
                            .trim()
                        if (cleanedPartial.isNotEmpty()) {
                            onAiState(AiUiState.Streaming(cleanedPartial))
                        }
                    }
                )

                val openCameraFromAi = rawReply.contains("[[OPEN_CAMERA_REPORT]]")
                val openReportsFromAi = rawReply.contains("[[OPEN_REPORTS]]")
                val parsedPayTag = TrialVoiceAssistantHelper.parseOpenPaymentPlanTag(rawReply, plans)
                val strippedNav = parsedPayTag.cleanText
                    .replace("[[OPEN_CAMERA_REPORT]]", "")
                    .replace("[[OPEN_REPORTS]]", "")
                    .trim()

                val (afterActionText, proposedActions) = MedicalSafetyEngine.extractPendingActionsAndCleanText(
                    rawAiReply = strippedNav,
                    userText = cleanText,
                    journey = journey,
                    lang = effectiveLang
                )

                val safetyResult = MedicalSafetyEngine.sanitizeAssistantOutput(
                    rawOutput = afterActionText,
                    lang = effectiveLang,
                    hasPartnerConsent = partnerConsent,
                    partnerName = journeyProfile?.partnerName.orEmpty(),
                    dbConfirmedReportSave = _lastDbSaveConfirmed.value
                )

                if (safetyResult.violationsBlocked.isNotEmpty()) {
                    prefsStore.incrementSafetyEvent(
                        isEmergency = false,
                        count = safetyResult.violationsBlocked.size
                    )
                }

                if (proposedActions.isNotEmpty()) {
                    if (userProfile?.aiVoiceConsent == true) {
                        val remainingForManualConfirm = mutableListOf<PendingRecordAction>()
                        val autoSavedTitles = mutableListOf<String>()
                        for (act in proposedActions) {
                            val isDuplicateReminder = (act.actionType == RecordActionType.MEDICINE_REMINDER ||
                                act.actionType == RecordActionType.APPOINTMENT_REMINDER) &&
                                reminders.any {
                                    it.title.equals(act.title.trim(), ignoreCase = true) &&
                                        it.dueDate == act.dueDate &&
                                        it.scheduleText.equals(act.scheduleText.ifBlank { if (act.actionType == RecordActionType.MEDICINE_REMINDER) "09:00 AM" else "10:00 AM" }, ignoreCase = true)
                                }
                            if (isDuplicateReminder) {
                                continue
                            }
                            val res = saveActionToRepository(act)
                            if (res.isSuccess) {
                                _lastDbSaveConfirmed.value = true
                                autoSavedTitles.add(act.title.take(40))
                                prefsStore.recordConfirmationOutcome(confirmed = true)
                                repository.addAccessLog(
                                    AccessLog(
                                        actorRole = "AI_VOICE_AUTO",
                                        action = "Auto-saved via Voice Assistant: ${act.title.take(60)}",
                                        scope = act.journeyType.code,
                                        timestampStr = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}"
                                    )
                                )
                            } else {
                                remainingForManualConfirm.add(act)
                            }
                        }
                        if (autoSavedTitles.isNotEmpty()) {
                            onBanner(
                                tr(
                                    effectiveLang,
                                    "Auto-saved & scheduled: ${autoSavedTitles.joinToString(", ")}",
                                    "अपने आप सेव व अलार्म सेट हो गया: ${autoSavedTitles.joinToString(", ")}"
                                )
                            )
                        }
                        if (remainingForManualConfirm.isNotEmpty()) {
                            _pendingRecordActions.value = _pendingRecordActions.value + remainingForManualConfirm
                        }
                    } else {
                        _pendingRecordActions.value = _pendingRecordActions.value + proposedActions
                    }
                }

                if (safetyResult.sanitizedText.isNotBlank()) {
                    onAppendMessage(
                        ChatMessage(
                            id = "m_${System.currentTimeMillis()}",
                            fromUser = false,
                            text = safetyResult.sanitizedText
                        )
                    )
                    onAiState(AiUiState.Idle)
                    onReplyReady(safetyResult.sanitizedText)
                    persistTurnAsync(
                        journey = journey,
                        role = "ASSISTANT",
                        text = safetyResult.sanitizedText,
                        langCode = effectiveVoiceLangCode,
                        isScheduledCheckIn = false,
                        safetyFlagged = safetyResult.violationsBlocked.isNotEmpty()
                    )
                    prefsStore.incrementTurn(journey)

                    // Automatically remember meaningful consented care facts (only if user opted in)
                    if (userProfile?.aiVoiceConsent == true) {
                        maybeCaptureConsentedMemory(journey, cleanText, answeredToday)
                    }

                    if (parsedPayTag.plan != null) {
                        _awaitingPlanSelection.value = false
                        _awaitingCouponAnswer.value = false
                        pendingCouponPlan = null
                        onTrialEvent("CHECKOUT_OPENED", trialDaysLeft)
                        if (onOpenPaymentPlanWithCoupon != null) {
                            onOpenPaymentPlanWithCoupon.invoke(parsedPayTag.plan.id, null)
                        } else {
                            onOpenPaymentPlan(parsedPayTag.plan.id)
                        }
                    } else if (openCameraFromAi || explicitCameraIntent) {
                        onNavAction(AiNavAction.OPEN_CAMERA_FOR_REPORT)
                    } else if (openReportsFromAi) {
                        onNavAction(AiNavAction.OPEN_REPORTS)
                    }
                } else {
                    onAiState(
                        AiUiState.Error(
                            tr(lang, "Assistant returned an empty response.", "सहायक से कोई उत्तर प्राप्त नहीं हुआ।")
                        )
                    )
                }
            } catch (e: TimeoutCancellationException) {
                com.example.data.diagnostics.ErrorTelemetry.recordHandled("AI_CHAT", e, "HIGH")
                onAiState(AiUiState.Error(tr(lang, "Request timed out. Please try again.", "समय समाप्त हो गया। कृपया पुनः प्रयास करें।")))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                com.example.data.diagnostics.ErrorTelemetry.recordHandled("AI_CHAT", e, "HIGH")
                onAiState(AiUiState.Error(e.localizedMessage ?: "AI Assistant error"))
            }
        }
    }

    fun startJourneyAwareDailyCheckIn(
        journey: JourneyType,
        lang: AppLang,
        userProfile: UserProfile?,
        journeyProfile: JourneyProfile?,
        reminders: List<CareReminder>,
        logs: List<DailyLog>,
        globalVoiceEnabled: Boolean,
        isScheduledTrigger: Boolean = false,
        onAppendMessage: (ChatMessage) -> Unit,
        onSpeak: (String) -> Unit
    ) {
        val gov = governanceConfig.value
        val (authorized, err) = gov.isJourneyAuthorized(
            journey = journey,
            membershipTier = userProfile?.membershipTier ?: "STANDARD",
            globalVoiceEnabled = globalVoiceEnabled,
            unlockedJourneysCsv = userProfile?.unlockedJourneys.orEmpty()
        )
        if (!authorized) {
            onBanner(err ?: "Assistant disabled")
            return
        }

        val voiceLangCode = gov.effectiveVoiceLang(journey, userProfile?.voiceLanguage.orEmpty(), lang)
        val effectiveLang = AppLang.fromCode(voiceLangCode.ifBlank { lang.code })
        val memories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
        val answeredToday = JourneyAssistantKnowledgeBase.computeAnsweredTopicsToday(logs, memories)

        val prompt = JourneyAssistantKnowledgeBase.buildSmartCheckInPrompt(
            journey = journey,
            lang = effectiveLang,
            userProfile = userProfile ?: UserProfile(),
            journeyProfile = journeyProfile,
            reminders = reminders,
            answeredTopicsToday = answeredToday
        )

        onAppendMessage(
            ChatMessage(
                id = "checkin_${System.currentTimeMillis()}",
                fromUser = false,
                text = prompt
            )
        )
        onSpeak(prompt)
        persistTurnAsync(
            journey = journey,
            role = "ASSISTANT",
            text = prompt,
            langCode = voiceLangCode,
            isScheduledCheckIn = isScheduledTrigger,
            safetyFlagged = false
        )
        scope.launch {
            prefsStore.incrementTurn(journey, isScheduledCheckIn = isScheduledTrigger)
        }
    }

    private suspend fun saveActionToRepository(action: PendingRecordAction): Result<Unit> =
        when (action.actionType) {
            RecordActionType.MEDICINE_REMINDER -> repository.addReminder(
                CareReminder(
                    journeyType = action.journeyType.code,
                    reminderType = "MEDICINE",
                    title = action.title.take(120),
                    scheduleText = action.scheduleText.ifBlank { "09:00 AM" },
                    dueDate = action.dueDate,
                    notes = action.detail.take(400),
                    doctorConfirmed = true
                )
            )
            RecordActionType.APPOINTMENT_REMINDER -> repository.addReminder(
                CareReminder(
                    journeyType = action.journeyType.code,
                    reminderType = "APPOINTMENT",
                    title = action.title.take(120),
                    scheduleText = action.scheduleText.ifBlank { "10:00 AM" },
                    dueDate = action.dueDate,
                    notes = action.detail.take(400)
                )
            )
            RecordActionType.MEMORY_FACT -> memoryRepository.saveConsentedMemory(
                AssistantMemoryItem(
                    journeyType = action.journeyType.code,
                    category = MemoryCategory.HEALTH_FACT.code,
                    factKey = action.title.take(80),
                    factValue = action.detail.take(500),
                    topicTag = action.topicTag.ifBlank { "user_confirmed" },
                    consented = true,
                    source = "USER_CONFIRMED",
                    createdAtStr = DateUtilsCompat.todayIso()
                )
            )
            RecordActionType.DAILY_LOG, RecordActionType.PROFILE_NOTE -> repository.addDailyLog(
                DailyLog(
                    journeyType = action.journeyType.code,
                    logType = "DOCTOR_NOTE",
                    dateStr = action.dueDate,
                    timeStr = DateUtilsCompat.nowTime(),
                    title = action.title.take(120),
                    details = action.detail.take(1500)
                )
            )
        }

    fun confirmPendingRecordAction(action: PendingRecordAction, lang: AppLang) {
        scope.launch {
            val result: Result<Unit> = saveActionToRepository(action)

            if (result.isSuccess) {
                _lastDbSaveConfirmed.value = true
                _pendingRecordActions.value = _pendingRecordActions.value.filterNot { it.id == action.id }
                prefsStore.recordConfirmationOutcome(confirmed = true)
                repository.addAccessLog(
                    AccessLog(
                        actorRole = "PATIENT",
                        action = "Confirmed record update: ${action.title.take(60)}",
                        scope = action.journeyType.code,
                        timestampStr = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}"
                    )
                )
                onBanner(tr(lang, "Confirmed and saved to your medical records.", "पुष्टि के बाद रिकॉर्ड में सुरक्षित सेव किया गया।"))
            } else {
                _lastDbSaveConfirmed.value = false
                onBanner(
                    result.exceptionOrNull()?.localizedMessage
                        ?: tr(lang, "Save failed — not yet confirmed in database.", "डेटाबेस में सेव नहीं हो सका — कृपया दोबारा कोशिश करें।")
                )
            }
        }
    }

    fun discardPendingRecordAction(actionId: String) {
        _pendingRecordActions.value = _pendingRecordActions.value.filterNot { it.id == actionId }
        scope.launch { prefsStore.recordConfirmationOutcome(confirmed = false) }
    }

    fun saveManualConsentedMemory(
        journey: JourneyType,
        factKey: String,
        factValue: String,
        topicTag: String,
        lang: AppLang,
        consentGranted: Boolean
    ) {
        if (!consentGranted) {
            onBanner(tr(lang, "Enable AI Memory Consent first to store long-term memories.", "यादें सेव करने के लिए पहले AI मेमोरी सहमति चालू करें।"))
            return
        }
        if (factKey.isBlank() || factValue.isBlank()) return
        scope.launch {
            val res = memoryRepository.saveConsentedMemory(
                AssistantMemoryItem(
                    journeyType = journey.code,
                    category = MemoryCategory.HEALTH_FACT.code,
                    factKey = factKey,
                    factValue = factValue,
                    topicTag = topicTag,
                    consented = true,
                    source = "MANUAL_USER_ENTRY",
                    createdAtStr = DateUtilsCompat.todayIso()
                )
            )
            if (res.isSuccess) {
                prefsStore.incrementMemoryStored()
                onBanner(tr(lang, "Saved to consented long-term memory.", "आपकी सहमति से लॉन्ग-टर्म मेमोरी में सेव हुआ।"))
            } else {
                onBanner(res.exceptionOrNull()?.localizedMessage ?: "Failed to save memory")
            }
        }
    }

    fun deleteMemoryItem(memoryId: String, lang: AppLang) {
        scope.launch {
            val res = memoryRepository.deleteMemory(memoryId)
            if (res.isSuccess) {
                onBanner(tr(lang, "Memory deleted.", "मेमोरी हटा दी गई।"))
            } else {
                onBanner(res.exceptionOrNull()?.localizedMessage ?: "Delete failed")
            }
        }
    }

    fun generateHealthSummary(
        journey: JourneyType,
        periodType: SummaryPeriodType,
        journeyProfile: JourneyProfile?,
        logs: List<DailyLog>,
        reports: List<MedicalReport>,
        reminders: List<CareReminder>,
        lang: AppLang
    ) {
        scope.launch {
            _generatingSummary.value = true
            try {
                val memories = (memoriesState.value as? UiState.Success)?.data.orEmpty()
                    .filter { it.journeyType == journey.code && it.consented }
                val summary = HealthSummaryGenerator.generateSummary(
                    journey = journey,
                    periodType = periodType,
                    journeyProfile = journeyProfile,
                    logs = logs,
                    reports = reports,
                    reminders = reminders,
                    consentedMemories = memories
                )
                val saveRes = memoryRepository.saveHealthSummary(summary)
                val allSummaries = ((healthSummariesState.value as? UiState.Success)?.data.orEmpty() + summary).distinctBy { it.id }
                if (governanceConfig.value.enforceEncryptedLocalCache) {
                    memoryRepository.syncEncryptedLocalVault(currentUserId, memories, allSummaries)
                }
                if (saveRes.isSuccess) {
                    onBanner(
                        tr(
                            lang,
                            "${periodType.code} summary updated and encrypted locally.",
                            "${periodType.code} स्वास्थ्य सारांश अपडेट और सुरक्षित सेव हो गया।"
                        )
                    )
                } else {
                    onBanner(saveRes.exceptionOrNull()?.localizedMessage ?: "Could not save summary")
                }
            } finally {
                _generatingSummary.value = false
            }
        }
    }

    fun deleteAllPrivacyData(lang: AppLang, onClearChat: () -> Unit) {
        scope.launch {
            val res = memoryRepository.deleteAllAssistantHistoryAndMemory(currentUserId)
            if (res.isSuccess) {
                onClearChat()
                _pendingRecordActions.value = emptyList()
                repository.addAccessLog(
                    AccessLog(
                        actorRole = "PATIENT",
                        action = "Deleted all AI Voice history, memories & encrypted cache",
                        scope = "ALL_JOURNEYS",
                        timestampStr = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}"
                    )
                )
                onBanner(
                    tr(
                        lang,
                        "All AI conversation history, memories & local encrypted vault deleted.",
                        "आपकी सभी AI चैट हिस्ट्री, मेमोरी और एन्क्रिप्टेड कैश स्थायी रूप से डिलीट हो गए।"
                    )
                )
            } else {
                onBanner(res.exceptionOrNull()?.localizedMessage ?: "Privacy deletion failed")
            }
        }
    }

    fun updateGovernanceConfig(config: AdminAiGovernanceConfig, lang: AppLang? = null) {
        scope.launch {
            prefsStore.saveAiGovernanceConfig(config)
            if (lang != null) {
                onBanner(tr(lang, "Admin AI settings saved.", "एडमिन AI सेटिंग्स सेव हो गईं।"))
            }
        }
    }

    fun resetAnalytics(lang: AppLang) {
        scope.launch {
            prefsStore.resetAnalytics()
            onBanner(tr(lang, "AI analytics counters reset.", "AI एनालिटिक्स रीसेट हो गए।"))
        }
    }

    fun recordOcrCompleted(success: Boolean) {
        _lastDbSaveConfirmed.value = success
        if (success) {
            scope.launch { prefsStore.incrementOcrAnalyzed() }
        }
    }

    private fun persistTurnAsync(
        journey: JourneyType,
        role: String,
        text: String,
        langCode: String,
        isScheduledCheckIn: Boolean,
        safetyFlagged: Boolean
    ) {
        scope.launch {
            memoryRepository.appendConversationTurn(
                PersistedChatTurn(
                    journeyType = journey.code,
                    role = role,
                    text = text,
                    languageCode = langCode,
                    isScheduledCheckIn = isScheduledCheckIn,
                    occurredAtStr = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}",
                    safetyFlagged = safetyFlagged
                )
            )
        }
    }

    private fun maybeCaptureConsentedMemory(
        journey: JourneyType,
        cleanText: String,
        alreadyTopics: Set<String>
    ) {
        if (cleanText.length < 10) return
        val lower = cleanText.lowercase(Locale.US)
        val (topic, key, cat) = when {
            listOf("water", "paani", "पानी", "glass").any { it in lower } && "water_today" !in alreadyTopics ->
                Triple("water_today", "Hydration Check (${DateUtilsCompat.todayIso()})", MemoryCategory.HEALTH_FACT.code)
            listOf("medicine", "tablet", "iron", "calcium", "folic", "dawa", "दवा").any { it in lower } ->
                Triple("medicines_today", "Medicine Note (${DateUtilsCompat.todayIso()})", MemoryCategory.MEDICINE_NOTE.code)
            listOf("doctor", "clinic", "hospital", "ultrasound", "scan", "डॉक्टर").any { it in lower } ->
                Triple("doctor_followup_today", "Doctor Visit Note (${DateUtilsCompat.todayIso()})", MemoryCategory.APPOINTMENT_FOLLOWUP.code)
            listOf("kick", "movement", "halchal", "हलचल").any { it in lower } ->
                Triple("fetal_kicks_today", "Movement Update (${DateUtilsCompat.todayIso()})", MemoryCategory.SYMPTOM_HISTORY.code)
            else -> return
        }
        scope.launch {
            memoryRepository.saveConsentedMemory(
                AssistantMemoryItem(
                    journeyType = journey.code,
                    category = cat,
                    factKey = key,
                    factValue = cleanText.take(360),
                    topicTag = topic,
                    consented = true,
                    source = "CONVERSATION_AUTO",
                    createdAtStr = DateUtilsCompat.todayIso()
                )
            )
            prefsStore.incrementMemoryStored()
        }
    }
}
