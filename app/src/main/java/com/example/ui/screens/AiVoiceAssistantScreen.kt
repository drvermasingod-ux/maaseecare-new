package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.AppLang
import com.example.core.RemoteFreeTrialConfig
import com.example.core.TrialCountdownState
import com.example.core.TrialVoiceAssistantHelper
import com.example.core.tr
import com.example.data.ai.JourneyAssistantKnowledgeBase
import com.example.data.model.AdminAiGovernanceConfig
import com.example.data.model.AdminFeatureControls
import com.example.data.model.AssistantMemoryItem
import com.example.data.model.DateUtilsCompat
import com.example.data.model.HealthSummaryRecord
import com.example.data.model.InputSafetyAssessment
import com.example.data.model.JourneyType
import com.example.data.model.PendingRecordAction
import com.example.data.model.PersistedChatTurn
import com.example.data.model.PlanAccessSpec
import com.example.data.model.SummaryPeriodType
import com.example.data.model.UserProfile
import com.example.ui.components.AlexaBabyVoiceOrb
import com.example.ui.components.AssistantMemoryAndSummaryPanel
import com.example.ui.components.BrandGradientHeader
import com.example.ui.components.EmergencyEscalationAlertCard
import com.example.ui.components.JourneyAssistantIdentityCard
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.components.PendingRecordConfirmationCard
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WellnessSage
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.ChatMessage
import java.util.Calendar
import java.util.Locale

@Composable
fun AiVoiceAssistantScreen(
    lang: AppLang,
    userProfile: UserProfile,
    activeJourney: JourneyType,
    chatMessagesByJourney: Map<String, List<ChatMessage>>,
    aiUiState: AiUiState,
    featureControls: AdminFeatureControls,
    governanceConfig: AdminAiGovernanceConfig,
    memories: List<AssistantMemoryItem>,
    healthSummaries: List<HealthSummaryRecord>,
    persistedConversations: List<PersistedChatTurn>,
    emergencyAlert: InputSafetyAssessment?,
    pendingRecordActions: List<PendingRecordAction>,
    isOffline: Boolean,
    generatingSummary: Boolean,
    onStartDailyCheckIn: (JourneyType, speakCallback: (String) -> Unit) -> Unit,
    onSendMessage: (JourneyType, String, onReplyReady: (String) -> Unit, onBabyPitchReply: (String) -> Unit) -> Unit,
    onOpenReportCamera: () -> Unit,
    onSaveConversationToRecord: (JourneyType) -> Unit,
    onDismissEmergencyAlert: () -> Unit,
    onOpenEmergencySos: () -> Unit,
    onConfirmPendingAction: (PendingRecordAction) -> Unit,
    onDiscardPendingAction: (String) -> Unit,
    onGenerateSummary: (JourneyType, SummaryPeriodType) -> Unit,
    onSaveManualMemory: (JourneyType, String, String, String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onToggleMemoryConsent: (Boolean) -> Unit,
    onDeleteAllPrivacyData: () -> Unit,
    onOpenMembershipPayment: () -> Unit = {},
    planAccess: PlanAccessSpec = PlanAccessSpec(),
    remainingDailyTurns: Int? = null,
    isMembershipExpired: Boolean = false,
    freeTrialConfig: RemoteFreeTrialConfig = RemoteFreeTrialConfig(),
    trialCountdownState: TrialCountdownState = TrialCountdownState(),
    lastTrialVoiceMarker: Pair<String, Int> = "" to -1,
    onTrialReminderSpoken: (Int) -> Unit = {},
    onAppendTrialReminder: (JourneyType, String) -> Unit = { _, _ -> },
    onAskPapaOnWhatsApp: () -> Unit = {},
    onSaveVoicePreferences: (Map<String, Any>, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var selectedJourney by remember(activeJourney) { mutableStateOf(activeJourney) }
    var topModeTab by remember { mutableIntStateOf(0) } // 0 = Voice & Chat, 1 = Summaries & Memory
    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var voiceStatusNotice by remember { mutableStateOf<String?>(null) }

    val selectedMessages = chatMessagesByJourney[selectedJourney.code].orEmpty()
    val journeyCfg = governanceConfig.configFor(selectedJourney)
    val effectiveVoiceLangCode = governanceConfig.effectiveVoiceLang(selectedJourney, userProfile.voiceLanguage, lang)
    val effectiveVoiceLang = remember(effectiveVoiceLangCode) {
        AppLang.fromCode(effectiveVoiceLangCode.ifBlank { lang.code })
    }
    val voiceTag = effectiveVoiceLang.ttsTag
    val voiceLocale = remember(voiceTag) { Locale.forLanguageTag(voiceTag) }
    val voiceLabel = effectiveVoiceLang.nativeName

    val (isJourneyAuthorized, authBlockReason) = remember(
        governanceConfig,
        selectedJourney,
        userProfile.membershipTier,
        userProfile.unlockedJourneys,
        featureControls.aiVoiceEnabled,
        isMembershipExpired,
        planAccess.aiVoice
    ) {
        governanceConfig.isJourneyAuthorized(
            journey = selectedJourney,
            membershipTier = userProfile.membershipTier,
            globalVoiceEnabled = featureControls.aiVoiceEnabled,
            unlockedJourneysCsv = userProfile.unlockedJourneys,
            isMembershipExpired = isMembershipExpired,
            planAiVoiceAllowed = planAccess.aiVoice
        )
    }

    var ttsReady by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
    }
    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post { isSpeaking = true }
            }
            override fun onDone(utteranceId: String?) {
                mainHandler.post { isSpeaking = false }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post { isSpeaking = false }
            }
        })
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val speakWithPitch: (String, Float) -> Unit = remember(ttsReady, voiceLocale, userProfile.voiceSpeed, userProfile.voiceAssistantEnabled, journeyCfg.voiceEnabled) {
        { textToSpeak, pitch ->
            if (ttsReady && userProfile.voiceAssistantEnabled && journeyCfg.voiceEnabled) {
                tts.language = voiceLocale
                tts.setPitch(pitch.coerceIn(0.8f, 1.5f))
                tts.setSpeechRate(userProfile.voiceSpeed.toFloat().coerceIn(0.6f, 1.6f))
                tts.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "msc_tts_${System.currentTimeMillis()}")
            }
        }
    }
    val speakText: (String) -> Unit = remember(speakWithPitch) { { txt -> speakWithPitch(txt, 1.0f) } }
    val speakBabyText: (String) -> Unit = remember(speakWithPitch, freeTrialConfig.voicePitchBaby) {
        { txt -> speakWithPitch(txt, freeTrialConfig.voicePitchBaby) }
    }

    // Automatically speak baby voice countdown ONCE per day when 3/2/1 days remain or trial expired
    val todayIsoForTrial = remember { DateUtilsCompat.todayIso() }
    LaunchedEffect(
        ttsReady,
        trialCountdownState.shouldSpeakReminder,
        trialCountdownState.isTrialExpired,
        trialCountdownState.daysRemaining,
        lastTrialVoiceMarker,
        selectedJourney
    ) {
        val shouldAnnounce = !trialCountdownState.isPaidMember &&
            trialCountdownState.isTrialEnabled &&
            (trialCountdownState.shouldSpeakReminder || trialCountdownState.isTrialExpired)
        val (lastDate, lastStage) = lastTrialVoiceMarker
        val alreadySpokenToday = lastDate == todayIsoForTrial && lastStage == trialCountdownState.daysRemaining
        val insideQuietHours = TrialVoiceAssistantHelper.isInsideQuietHours(
            hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            config = freeTrialConfig
        )
        if (shouldAnnounce && !alreadySpokenToday && !insideQuietHours && ttsReady && userProfile.voiceAssistantEnabled && journeyCfg.voiceEnabled) {
            val reminderText = TrialVoiceAssistantHelper.buildTrialBabyReminderText(
                daysRemaining = trialCountdownState.daysRemaining,
                lang = effectiveVoiceLang,
                config = freeTrialConfig,
                babyNickname = userProfile.babyNickname
            )
            onAppendTrialReminder(selectedJourney, reminderText)
            speakBabyText(reminderText)
            onTrialReminderSpoken(trialCountdownState.daysRemaining)
        }
    }

    val currentLang by rememberUpdatedState(lang)
    val currentJourney by rememberUpdatedState(selectedJourney)
    val currentSpeakText by rememberUpdatedState(speakText)
    val currentSpeakBabyText by rememberUpdatedState(speakBabyText)
    val currentOnSendMessage by rememberUpdatedState(onSendMessage)

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }
    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                voiceStatusNotice = tr(
                    currentLang,
                    "Voice capture unavailable right now — you can type your message below.",
                    "वॉयस रिकॉर्डिंग अभी उपलब्ध नहीं है — कृपया नीचे टाइप करें।"
                )
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    inputText = spoken
                    currentOnSendMessage(currentJourney, spoken, currentSpeakText, currentSpeakBabyText)
                    inputText = ""
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    val launchVoiceRecognizer = {
        if (speechRecognizer == null) {
            voiceStatusNotice = tr(
                lang,
                "Speech recognition service is not available on this device; please use text input below.",
                "इस डिवाइस पर स्पीच सेवा उपलब्ध नहीं है; कृपया नीचे टाइप करें।"
            )
        } else {
            voiceStatusNotice = null
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceTag)
            }
            try {
                speechRecognizer.startListening(intent)
            } catch (_: Exception) {
                isListening = false
                voiceStatusNotice = tr(
                    lang,
                    "Speech recognition service could not start; please type your message below.",
                    "स्पीच सेवा शुरू नहीं हो सकी; कृपया नीचे टाइप करें।"
                )
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchVoiceRecognizer()
        } else {
            voiceStatusNotice = tr(
                lang,
                "Microphone permission declined. You can continue chatting safely by typing.",
                "माइक्रोफ़ोन अनुमति नहीं मिली। आप टाइप करके सुरक्षित बातचीत जारी रख सकती हैं।"
            )
        }
    }

    val quickPrompts = remember(selectedJourney, effectiveVoiceLang) {
        when (selectedJourney) {
            JourneyType.PREGNANT -> when (effectiveVoiceLang) {
                AppLang.HI -> listOf(
                    "मेरी पिछली रिपोर्ट में क्या लिखा है?",
                    "हाँ, कैमरा खोल दो (रिपोर्ट फोटो खींचनी है)",
                    "आज मैंने खाना और पानी अच्छे से लिया",
                    "मेरी गर्भावस्था सप्ताह के लिए पोषण टिप्स दें"
                )
                AppLang.HINGLISH -> listOf(
                    "Meri pichhli report mein kya likha hai?",
                    "Haan, camera khol do (report photo leni hai)",
                    "Aaj maine khana aur paani acche se liya",
                    "Mere pregnancy week ke liye diet tips do"
                )
                else -> listOf(
                    "What did my latest saved report show?",
                    "Yes, open camera for report capture",
                    "I ate well and drank 8 glasses of water today",
                    "Share nutrition & hydration tips for this week"
                )
            }
            JourneyType.CONCEIVE -> listOf(
                tr(effectiveVoiceLang, "What did my hormone / scan report show?", "मेरी हार्मोन / स्कैन रिपोर्ट में क्या लिखा है?", "Meri report mein kya hai?"),
                tr(effectiveVoiceLang, "Yes, open camera for report capture", "हाँ, कैमरा खोल दो", "Haan, camera khol do"),
                tr(effectiveVoiceLang, "Log today's cycle & ovulation note", "आज की साइकिल और ओव्यूलेशन स्थिति बताएं", "Aaj ka cycle & symptoms note karo")
            )
            JourneyType.IVF_IUI -> listOf(
                tr(effectiveVoiceLang, "Explain my latest IVF/IUI clinic report", "मेरी IVF/IUI रिपोर्ट सरल भाषा में समझाएं", "Meri IVF/IUI report samjhao"),
                tr(effectiveVoiceLang, "Yes, open camera for prescription/scan", "हाँ, कैमरा खोल दो", "Haan, camera khol do"),
                tr(effectiveVoiceLang, "Took my doctor-prescribed clinic medicine today", "मैंने डॉक्टर की बताई दवा समय पर ले ली", "Aaj prescribed injection/medicine le li")
            )
            JourneyType.POSTPARTUM -> listOf(
                tr(effectiveVoiceLang, "Explain my delivery or baby discharge summary", "मेरी डिस्चार्ज / बेबी रिपोर्ट समझाएं", "Meri discharge report samjhao"),
                tr(effectiveVoiceLang, "Baby fed well and had normal wet diapers today", "आज शिशु ने अच्छे से दूध पिया और डायपर सामान्य रहे", "Aaj baby ne feed aur sleep acche se kiya"),
                tr(effectiveVoiceLang, "Share mother postpartum hydration & rest care tips", "प्रसव के बाद माँ की रिकवरी और पानी के सुझाव", "Postpartum mother rest aur paani tips do")
            )
        }
    }
    val effectiveQuickPrompts = remember(quickPrompts, trialCountdownState.showBanner, effectiveVoiceLang) {
        if (trialCountdownState.showBanner) {
            listOf(
                tr(effectiveVoiceLang, "Which plan is best?", "कौन सा प्लान बेस्ट है?", "Konsa plan best hai?"),
                tr(effectiveVoiceLang, "Process recharge", "रिचार्ज प्रोसेस करो", "Theek hai process karo")
            ) + quickPrompts
        } else quickPrompts
    }

    val journeyPendingActions = remember(pendingRecordActions, selectedJourney) {
        pendingRecordActions.filter { it.journeyType == selectedJourney }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        BrandGradientHeader(
            title = JourneyAssistantKnowledgeBase.personaTitle(selectedJourney, lang),
            subtitle = tr(
                lang,
                "${selectedJourney.label(lang)} • Voice: $voiceLabel (${userProfile.voiceSpeed}x)",
                "${selectedJourney.label(lang)} • आवाज़: $voiceLabel (${userProfile.voiceSpeed}x)"
            ),
            badgeText = if (userProfile.babyNickname.isNotBlank()) userProfile.babyNickname else tr(lang, "4-Journey Care AI", "4-यात्रा Care AI")
        )

        Spacer(Modifier.height(8.dp))

        // 4 Independent Journey Assistant Switcher
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            JourneyType.entries.forEach { j ->
                val isCurrentActive = j == activeJourney
                val labelText = when (j) {
                    JourneyType.PREGNANT -> tr(lang, "Pregnancy AI", "गर्भावस्था AI")
                    JourneyType.CONCEIVE -> tr(lang, "Conceive AI", "गर्भधारण AI")
                    JourneyType.IVF_IUI -> tr(lang, "IVF / IUI AI", "IVF / IUI AI")
                    JourneyType.POSTPARTUM -> tr(lang, "Postpartum AI", "माँ-शिशु AI")
                }
                FilterChip(
                    selected = selectedJourney == j,
                    onClick = { selectedJourney = j },
                    label = {
                        Text(if (isCurrentActive) "$labelText ★" else labelText)
                    },
                    modifier = Modifier.testTag("select_assistant_${j.code.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        TabRow(selectedTabIndex = topModeTab, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Tab(
                selected = topModeTab == 0,
                onClick = { topModeTab = 0 },
                text = { Text(tr(lang, "Voice & Chat (${selectedMessages.size})", "वॉयस व चैट (${selectedMessages.size})"), maxLines = 1) },
                modifier = Modifier.testTag("ai_tab_voice_chat")
            )
            Tab(
                selected = topModeTab == 1,
                onClick = { topModeTab = 1 },
                text = { Text(tr(lang, "Summaries & Memory", "सारांश व मेमोरी"), maxLines = 1) },
                modifier = Modifier.testTag("ai_tab_summaries_memory")
            )
        }

        Spacer(Modifier.height(8.dp))

        if (emergencyAlert != null) {
            EmergencyEscalationAlertCard(
                lang = lang,
                assessment = emergencyAlert,
                onOpenEmergencySos = onOpenEmergencySos,
                onDismiss = onDismissEmergencyAlert
            )
            Spacer(Modifier.height(8.dp))
        }

        if (journeyPendingActions.isNotEmpty()) {
            PendingRecordConfirmationCard(
                lang = lang,
                actions = journeyPendingActions,
                onConfirm = onConfirmPendingAction,
                onDiscard = onDiscardPendingAction
            )
            Spacer(Modifier.height(8.dp))
        }

        if (topModeTab == 1) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                VoicePreferencesCard(
                    lang = lang,
                    userProfile = userProfile,
                    onSave = onSaveVoicePreferences
                )
                Spacer(Modifier.height(12.dp))
                AssistantMemoryAndSummaryPanel(
                    journey = selectedJourney,
                    lang = lang,
                    memoryConsentGranted = userProfile.aiVoiceConsent,
                    generatingSummary = generatingSummary,
                    memories = memories,
                    summaries = healthSummaries,
                    conversations = persistedConversations,
                    onToggleMemoryConsent = onToggleMemoryConsent,
                    onGenerateSummary = { period -> onGenerateSummary(selectedJourney, period) },
                    onSpeakText = speakText,
                    onSaveManualMemory = { k, v, tag -> onSaveManualMemory(selectedJourney, k, v, tag) },
                    onDeleteMemory = onDeleteMemory,
                    onDeleteAllPrivacyData = onDeleteAllPrivacyData
                )
            }
            return@Column
        }

        JourneyAssistantIdentityCard(
            journey = selectedJourney,
            lang = lang,
            isOffline = isOffline,
            memoryConsent = userProfile.aiVoiceConsent,
            scheduleSlot = userProfile.voiceScheduleSlot,
            modelId = governanceConfig.primaryModelId,
            isAuthorized = isJourneyAuthorized,
            authError = authBlockReason
        )

        if (!isJourneyAuthorized) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = authBlockReason ?: tr(lang, "This assistant is locked in Admin AI Governance.", "एडमिन कंट्रोल में यह असिस्टेंट अभी बंद है।"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    val showUpgrade = !planAccess.aiVoice ||
                        isMembershipExpired ||
                        (!userProfile.hasJourneyAccess(selectedJourney) && journeyCfg.requireActiveMembership)
                    if (showUpgrade) {
                        Button(
                            onClick = onOpenMembershipPayment,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_locked_upgrade_btn")
                        ) {
                            Text(
                                tr(
                                    lang,
                                    "Unlock ${selectedJourney.titleEn} Plan (Pay Now)",
                                    "${selectedJourney.titleHi} प्लान चालू करें (Pay Now)"
                                )
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            return@Column
        }

        if (trialCountdownState.showBanner) {
            Spacer(Modifier.height(8.dp))
            val isUrgentTrial = trialCountdownState.isTrialExpired || trialCountdownState.daysRemaining <= 3
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isUrgentTrial) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(1.dp, if (isUrgentTrial) BrandRose else BrandIndigo.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().testTag("free_trial_countdown_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    val headline = if (trialCountdownState.isTrialExpired) {
                        tr(lang, "Free Trial Ended — Ask Papa to Recharge", "फ्री ट्रायल समाप्त — पापा को रिचार्ज के लिए बोलें")
                    } else {
                        tr(
                            lang,
                            "Free Trial: ${trialCountdownState.daysRemaining} / ${trialCountdownState.totalDays} days left",
                            "फ्री ट्रायल: ${trialCountdownState.daysRemaining} / ${trialCountdownState.totalDays} दिन बाकी"
                        )
                    }
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isUrgentTrial) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = TrialVoiceAssistantHelper.buildTrialBabyReminderText(
                            daysRemaining = trialCountdownState.daysRemaining,
                            lang = effectiveVoiceLang,
                            config = freeTrialConfig,
                            babyNickname = userProfile.babyNickname
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isUrgentTrial) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    if (trialCountdownState.reusedFromPriorTrial) {
                        Text(
                            text = tr(
                                lang,
                                "Note: Free trial is linked to this device/phone number.",
                                "नोट: फ्री ट्रायल इस डिवाइस/फोन नंबर से जुड़ा हुआ है।"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                val ask = tr(effectiveVoiceLang, "Which plan is best?", "कौन सा प्लान बेस्ट है?", "Konsa plan best hai?")
                                onSendMessage(selectedJourney, ask, speakText, speakBabyText)
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("trial_best_plan_btn")
                        ) {
                            Text(tr(lang, "Best Plan?", "बेस्ट प्लान?"), maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val msg = tr(effectiveVoiceLang, "Process recharge", "रिचार्ज प्रोसेस करो", "Theek hai process karo")
                                onSendMessage(selectedJourney, msg, speakText, speakBabyText)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("trial_recharge_btn")
                        ) {
                            Text(tr(lang, "Recharge", "रिचार्ज करें"), maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = onAskPapaOnWhatsApp,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("trial_ask_papa_whatsapp_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share recharge link with Papa on WhatsApp",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            tr(lang, "Ask Papa on WhatsApp", "पापा को WhatsApp लिंक भेजें"),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (remainingDailyTurns != null && !trialCountdownState.isTrialActive) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth().testTag("ai_daily_quota_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tr(
                            lang,
                            "Daily AI quota: $remainingDailyTurns / 5 turns left today",
                            "दैनिक AI सीमा: आज $remainingDailyTurns / 5 सवाल शेष"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onOpenMembershipPayment,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(tr(lang, "Unlimited", "अनलिमिटेड"), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (journeyCfg.voiceEnabled) {
            AlexaBabyVoiceOrb(
                lang = effectiveVoiceLang,
                isListening = isListening,
                isThinking = aiUiState is AiUiState.Loading || aiUiState is AiUiState.Streaming,
                isSpeaking = isSpeaking,
                babyNickname = userProfile.babyNickname,
                onTapOrb = {
                    if (isSpeaking) {
                        tts.stop()
                        isSpeaking = false
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) launchVoiceRecognizer()
                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            )
            Spacer(Modifier.height(8.dp))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { onStartDailyCheckIn(selectedJourney, speakText) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("ai_start_checkin_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Start Daily Check-In", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "Daily Check-In", "दैनिक चेक-इन"), maxLines = 1)
            }
            OutlinedButton(
                onClick = { onSaveConversationToRecord(selectedJourney) },
                enabled = selectedMessages.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("ai_save_record_button")
            ) {
                Icon(Icons.Filled.BookmarkAdd, contentDescription = "Save to Record", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "Save Record", "रिकॉर्ड सेव"), maxLines = 1)
            }
            if (journeyCfg.ocrEnabled && featureControls.ocrReportsEnabled) {
                IconButton(
                    onClick = onOpenReportCamera,
                    modifier = Modifier.size(48.dp).testTag("ai_open_camera_button")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Capture Report Photo", tint = BrandIndigo)
                }
            }
            IconButton(
                onClick = {
                    tts.stop()
                    isSpeaking = false
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Filled.Stop, contentDescription = "Stop Voice")
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            effectiveQuickPrompts.forEach { prompt ->
                AssistChip(
                    onClick = { onSendMessage(selectedJourney, prompt, speakText, speakBabyText) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (selectedMessages.isEmpty()) {
                item {
                    MedicalSafetyBanner(lang = lang)
                }
            }
            items(selectedMessages, key = { it.id }) { msg ->
                Row(
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (msg.fromUser) BrandIndigo else MaterialTheme.colorScheme.surface,
                        border = if (msg.fromUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (msg.fromUser) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = msg.timestamp,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.fromUser) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!msg.fromUser) {
                                    IconButton(
                                        onClick = {
                                            if (msg.id.startsWith("trial_baby_") || msg.id.startsWith("plan_")) {
                                                speakBabyText(msg.text)
                                            } else {
                                                speakText(msg.text)
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Speak reply",
                                            tint = BrandRose,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when (aiUiState) {
                AiUiState.Idle -> Unit
                AiUiState.Loading -> item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(tr(lang, "Thinking kindly...", "जवाब तैयार हो रहा है..."), style = MaterialTheme.typography.labelMedium)
                    }
                }
                is AiUiState.Streaming -> item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Text(
                            text = aiUiState.partialText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                is AiUiState.Error -> item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = aiUiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        if (!voiceStatusNotice.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = voiceStatusNotice!!,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (journeyCfg.voiceEnabled) {
                IconButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) launchVoiceRecognizer()
                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_voice_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Filled.GraphicEq else Icons.Filled.Mic,
                        contentDescription = "Voice input",
                        tint = if (isListening) WellnessSage else BrandRose
                    )
                }
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        tr(lang, "Ask in $voiceLabel / English / Hindi...", "$voiceLabel / हिंदी या अंग्रेज़ी में पूछें...")
                    )
                },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input")
            )

            IconButton(
                onClick = {
                    val text = inputText.trim()
                    if (text.isNotBlank()) {
                        inputText = ""
                        onSendMessage(selectedJourney, text, speakText, speakBabyText)
                    }
                },
                enabled = inputText.isNotBlank() && aiUiState !is AiUiState.Loading,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("ai_chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = BrandIndigo
                )
            }
        }
    }
}

/**
 * Single canonical voice & alarm preferences editor — lives only in AI Care.
 * Removed from Settings to eliminate the duplicate voice-language form.
 */
@Composable
private fun VoicePreferencesCard(
    lang: AppLang,
    userProfile: UserProfile,
    onSave: (Map<String, Any>, String) -> Unit
) {
    var enabled by remember(userProfile.voiceAssistantEnabled) { mutableStateOf(userProfile.voiceAssistantEnabled) }
    var voiceLang by remember(userProfile.voiceLanguage) { mutableStateOf(userProfile.voiceLanguage) }
    var speed by remember(userProfile.voiceSpeed) { mutableFloatStateOf(userProfile.voiceSpeed.toFloat()) }
    var slot by remember(userProfile.voiceScheduleSlot) { mutableStateOf(userProfile.voiceScheduleSlot) }
    var customTime by remember(userProfile.voiceReminderTime) { mutableStateOf(userProfile.voiceReminderTime) }
    var nickname by remember(userProfile.babyNickname) { mutableStateOf(userProfile.babyNickname) }
    val langOptions = remember { AppLang.entries.map { it.code to it.nativeName } }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, SoftBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = tr(lang, "Voice and alarm preferences", "वॉयस और अलार्म सेटिंग्स"),
                color = DeepPlumInk,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr(lang, "Enable AI Voice and daily alarm", "AI वॉयस और दैनिक अलार्म"), color = DeepPlumInk)
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
            Spacer(Modifier.height(8.dp))
            Text(tr(lang, "Voice language", "वॉयस भाषा"), color = MutedPlum, style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                langOptions.forEach { (code, label) ->
                    FilterChip(
                        selected = voiceLang.equals(code, ignoreCase = true),
                        onClick = { voiceLang = code },
                        label = { Text(label) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr(lang, "Speaking speed: ${String.format(Locale.US, "%.1f", speed)}x", "बोलने की गति: ${String.format(Locale.US, "%.1f", speed)}x"),
                color = MutedPlum,
                style = MaterialTheme.typography.labelLarge
            )
            Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.7f..1.5f)
            Text(tr(lang, "Daily check-in slot", "दैनिक चेक-इन समय"), color = MutedPlum, style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("MORNING", "AFTERNOON", "EVENING").forEach { s ->
                    FilterChip(selected = slot == s, onClick = { slot = s }, label = { Text(s) })
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = customTime,
                onValueChange = { customTime = it },
                label = { Text(tr(lang, "Custom check-in time (optional)", "कस्टम चेक-इन समय (वैकल्पिक)")) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text(tr(lang, "Baby nickname (optional)", "बेबी का नाम (वैकल्पिक)")) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    onSave(
                        mapOf(
                            "voiceAssistantEnabled" to enabled,
                            "voiceLanguage" to voiceLang,
                            "voiceSpeed" to speed.toDouble(),
                            "voiceScheduleSlot" to slot,
                            "voiceReminderTime" to customTime.trim().take(30),
                            "babyNickname" to nickname.trim().take(60)
                        ),
                        tr(lang, "Voice and alarm preferences saved", "वॉयस व अलार्म सेटिंग्स सेव हो गईं")
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ai_save_voice_prefs_btn")
            ) {
                Text(tr(lang, "Save voice preferences", "वॉयस सेटिंग्स सेव करें"))
            }
        }
    }
}
