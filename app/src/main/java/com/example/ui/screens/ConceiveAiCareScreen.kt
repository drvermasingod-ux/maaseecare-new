package com.example.ui.screens

import com.example.ui.components.SkeletonLine
import com.example.ui.components.pressAnimation
import com.example.ui.components.PressStyle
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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.AdminAiGovernanceConfig
import com.example.data.model.AdminFeatureControls
import com.example.data.model.HealthSummaryRecord
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.PlanAccessSpec
import com.example.data.model.PregnancyCatalog
import com.example.data.model.DailyLog
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.SummaryPeriodType
import com.example.data.model.UserProfile
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.viewmodel.AiUiState
import com.example.ui.viewmodel.ChatMessage
import java.util.Locale

@Composable
fun ConceiveAiCareScreen(
    lang: AppLang,
    userProfile: UserProfile,
    activeJourney: JourneyType,
    pregnancyProfile: JourneyProfile?,
    chatMessagesByJourney: Map<String, List<ChatMessage>>,
    aiUiState: AiUiState,
    featureControls: AdminFeatureControls,
    governanceConfig: AdminAiGovernanceConfig,
    healthSummaries: List<HealthSummaryRecord>,
    generatingSummary: Boolean,
    remainingDailyTurns: Int?,
    isMembershipExpired: Boolean,
    planAccess: PlanAccessSpec,
    onSendMessage: (JourneyType, String, onReplyReady: (String) -> Unit, onBabyPitchReply: (String) -> Unit) -> Unit,
    onGenerateSummary: (JourneyType, SummaryPeriodType) -> Unit,
    onOpenMembershipPayment: () -> Unit,
    logs: List<DailyLog> = emptyList()
) {
    val context = LocalContext.current
    val ttcLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.CONCEIVE.code } }
    val analysis = remember(pregnancyProfile?.lmpDate, pregnancyProfile?.cycleLengthDays, pregnancyProfile?.periodDurationDays, ttcLogs) {
        FertilityAndTreatmentCatalog.computeAdaptiveCycleAnalysis(
            lmpDateStr = pregnancyProfile?.lmpDate.orEmpty(),
            defaultCycleDays = (pregnancyProfile?.cycleLengthDays ?: 28L).toInt(),
            periodDurationDays = (pregnancyProfile?.periodDurationDays ?: 5L).toInt(),
            ttcLogs = ttcLogs
        )
    }
    val cycleDay = analysis.estimate.cycleDay
    val phaseLabel = analysis.currentPhase.label(lang)
    val messages = chatMessagesByJourney[activeJourney.code].orEmpty()
    val firstName = remember(userProfile.fullName, lang) {
        userProfile.fullName.trim().split(" ").firstOrNull().orEmpty()
            .ifBlank { tr(lang, "Maa", "माँ", "Maa") }
    }

    val (aiAllowed, authReason) = remember(
        governanceConfig,
        activeJourney,
        userProfile.membershipTier,
        userProfile.unlockedJourneys,
        featureControls.aiVoiceEnabled,
        isMembershipExpired,
        planAccess.aiVoice
    ) {
        governanceConfig.isJourneyAuthorized(
            journey = activeJourney,
            membershipTier = userProfile.membershipTier,
            globalVoiceEnabled = featureControls.aiVoiceEnabled,
            unlockedJourneysCsv = userProfile.unlockedJourneys,
            isMembershipExpired = isMembershipExpired,
            planAiVoiceAllowed = planAccess.aiVoice
        )
    }

    var mode by remember { mutableIntStateOf(0) } // 0 Voice, 1 Chat, 2 Summaries
    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var showSafetyDialog by remember { mutableStateOf(false) }

    val isUnlimited = planAccess.unlimitedAiChat
    val freeLimit = 5 // matches FREE_DAILY_AI_LIMIT
    val quotaLabel = when {
        isUnlimited -> tr(lang, "Unlimited AI", "अनलिमिटेड AI", "Unlimited AI")
        remainingDailyTurns != null -> "$remainingDailyTurns / $freeLimit ${tr(lang, "left today", "आज बाकी", "baaki")}"
        else -> "$freeLimit / $freeLimit ${tr(lang, "left today", "आज बाकी", "baaki")}"
    }
    val quotaExhausted = !isUnlimited && remainingDailyTurns != null && remainingDailyTurns <= 0

    val voiceLang = remember(userProfile.voiceLanguage, lang) {
        AppLang.fromCode(userProfile.voiceLanguage.ifBlank { lang.code })
    }
    val voiceTag = voiceLang.ttsTag
    val voiceLocale = remember(voiceTag) { Locale.forLanguageTag(voiceTag) }

    var ttsReady by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val tts = remember(context) {
        TextToSpeech(context) { status -> if (status == TextToSpeech.SUCCESS) ttsReady = true }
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
    val speakWithPitch: (String, Float) -> Unit = remember(ttsReady, voiceLocale, userProfile.voiceSpeed, userProfile.voiceAssistantEnabled) {
        { textToSpeak, pitch ->
            if (ttsReady && userProfile.voiceAssistantEnabled && textToSpeak.isNotBlank()) {
                tts.language = voiceLocale
                tts.setPitch(pitch.coerceIn(0.8f, 1.5f))
                tts.setSpeechRate(userProfile.voiceSpeed.toFloat().coerceIn(0.6f, 1.6f))
                tts.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, null, "msc_preg_ai_${System.currentTimeMillis()}")
            }
        }
    }
    val speakText: (String) -> Unit = remember(speakWithPitch) { { txt -> speakWithPitch(txt, 1.0f) } }
    val speakBabyText: (String) -> Unit = remember(speakWithPitch) { { txt -> speakWithPitch(txt, 1.15f) } }

    val curJourney by rememberUpdatedState(activeJourney)
    val curOnSendMessage by rememberUpdatedState(onSendMessage)
    val curSpeakText by rememberUpdatedState(speakText)
    val curSpeakBabyText by rememberUpdatedState(speakBabyText)

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }
    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }

            override fun onError(error: Int) {
                isListening = false
                notice = tr(
                    lang,
                    "Voice capture is not available right now. Please type your message in Chat.",
                    "वॉइस रिकॉर्डिंग अभी उपलब्ध नहीं है। कृपया Chat में टाइप करें।",
                    "Voice capture abhi available nahi hai. Chat me type karo."
                )
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) {
                    notice = null
                    curOnSendMessage(curJourney, spoken, curSpeakText, curSpeakBabyText)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            speechRecognizer?.destroy()
        }
    }

    val launchVoiceRecognizer: () -> Unit = {
        if (speechRecognizer == null) {
            notice = tr(
                lang,
                "Speech service is not available on this device. Please use Chat.",
                "इस डिवाइस पर स्पीच सेवा उपलब्ध नहीं है। कृपया Chat उपयोग करें।",
                "Speech service available nahi hai. Chat use karo."
            )
        } else {
            notice = null
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, voiceTag)
            }
            try {
                speechRecognizer.startListening(intent)
            } catch (_: Exception) {
                isListening = false
                notice = tr(
                    lang,
                    "Voice could not start. Please type in Chat.",
                    "वॉइस शुरू नहीं हो सकी। कृपया Chat में टाइप करें।",
                    "Voice start nahi hui. Chat me type karo."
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
            notice = tr(
                lang,
                "Microphone permission was declined. You can continue by typing in Chat.",
                "माइक्रोफ़ोन अनुमति नहीं मिली। आप Chat में टाइप करके बात कर सकती हैं।",
                "Mic permission nahi mili. Chat me type karke baat karo."
            )
        }
    }

    val limitMessage = tr(
        lang,
        "Today's $freeLimit free AI messages are complete. Upgrade to Unlimited AI to continue.",
        "आज के $freeLimit फ्री AI संदेश पूरे हो गए हैं। जारी रखने के लिए Unlimited AI लें।",
        "Aaj ke $freeLimit free AI messages poore ho gaye. Continue karne ke liye Unlimited AI lo."
    )

    val sendMessage: (String) -> Unit = { raw ->
        val text = raw.trim()
        when {
            text.isEmpty() -> Unit
            !aiAllowed -> {
                notice = tr(lang, "AI Care is locked on your current plan.", "आपके प्लान में AI Care लॉक है।", "AI Care aapke plan me locked hai.")
                onOpenMembershipPayment()
            }
            quotaExhausted -> notice = limitMessage
            else -> {
                notice = null
                inputText = ""
                curOnSendMessage(curJourney, text, curSpeakText, curSpeakBabyText)
            }
        }
    }

    val onMicClick: () -> Unit = {
        if (isSpeaking) {
            tts.stop()
            isSpeaking = false
        } else if (!aiAllowed) {
            notice = tr(lang, "AI Care is locked on your current plan.", "आपके प्लान में AI Care लॉक है।", "AI Care aapke plan me locked hai.")
        } else if (quotaExhausted) {
            notice = limitMessage
        } else {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                launchVoiceRecognizer()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val thinking = aiUiState is AiUiState.Loading || aiUiState is AiUiState.Streaming
    val suggestionChips = remember(lang) {
        listOf(
            tr(lang, "Am I fertile today?", "क्या आज मैं फर्टाइल हूँ?", "Aaj fertile hoon?"),
            tr(lang, "When to take LH test?", "LH किट कब करूँ?", "LH kit kab karun?"),
            tr(lang, "How to read BBT?", "BBT कैसे समझूँ?", "BBT kaise samjhoon?"),
            tr(lang, "What should I eat?", "क्या खाऊँ?", "Kya khaun?")
        )
    }
    val defaultGreeting = if (analysis.currentPhase == com.example.data.model.CyclePhase.OVULATION) {
        tr(
            lang,
            "Namaste $firstName! Today is a fertile day. What would you like to know?",
            "नमस्ते $firstName! आज फर्टाइल दिन है। क्या जानना चाहती हो?",
            "Namaste $firstName! Aaj fertile day hai. Kya jaanna chahti ho?"
        )
    } else {
        tr(
            lang,
            "Namaste $firstName! Today is cycle day $cycleDay. What would you like to know?",
            "नमस्ते $firstName! आज साइकिल दिन $cycleDay है। क्या जानना चाहती हो?",
            "Namaste $firstName! Aaj cycle day $cycleDay hai. Kya jaanna chahti ho?"
        )
    }
    val quoteText = if (mode == 0 && messages.isNotEmpty()) messages.last().text else defaultGreeting

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(DsIndigo),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(lang, "Conceive AI", "कंसीव AI", "Conceive AI"),
                    color = DsInk,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(DsSage))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = tr(lang, "Online · your care companion", "ऑनलाइन · आपकी केयर साथी", "Online · tumhari care saathi"),
                        color = DsSage,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Surface(
                onClick = { showSafetyDialog = true },
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, DsBorder),
                modifier = Modifier.size(36.dp).testTag("preg_ai_info_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Info, contentDescription = "About Conceive AI", tint = DsIndigo, modifier = Modifier.size(17.dp))
                }
            }
        }

        // Context chip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, DsBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(DsIndigo))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${tr(lang, "Trying to Conceive", "गर्भधारण की कोशिश", "Trying to Conceive")} · ${tr(lang, "Cycle Day", "साइकिल दिन", "Cycle Day")} $cycleDay · $phaseLabel",
                        color = DsInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (!aiAllowed) {
            DsCard(padding = 16.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = DsIndigo, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = tr(lang, "AI Care is locked on your plan", "आपके प्लान में AI Care लॉक है", "AI Care aapke plan me locked hai"),
                        color = DsInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = authReason?.takeIf { it.isNotBlank() } ?: tr(
                            lang,
                            "Upgrade your plan to talk to Conceive AI by voice or chat.",
                            "Conceive AI से वॉइस या चैट में बात करने के लिए प्लान अपग्रेड करें।",
                            "Conceive AI se voice ya chat me baat karne ke liye plan upgrade karo."
                        ),
                        color = DsMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 15.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onOpenMembershipPayment,
                        colors = ButtonDefaults.buttonColors(containerColor = DsIndigo),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("preg_ai_upgrade_btn")
                    ) {
                        Text(
                            text = tr(lang, "Upgrade plan", "प्लान अपग्रेड करें", "Upgrade plan"),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else {
            // Orb
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ImPregnantOrb(
                    isListening = isListening,
                    isThinking = thinking,
                    isSpeaking = isSpeaking,
                    onClick = onMicClick
                )
            }

            // Greeting / last baby reply
            Text(
                text = "\u201C$quoteText\u201D",
                color = DsInk,
                fontFamily = PlayfairDisplayFontFamily,
                fontStyle = FontStyle.Italic,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
            )
            Text(
                text = if (thinking) {
                    tr(lang, "Conceive AI is thinking...", "Conceive AI सोच रही है...", "Conceive AI soch rahi hai...")
                } else if (isListening) {
                    tr(lang, "Listening... speak now", "सुन रही हूँ... बोलिए", "Sun rahi hoon... boliye")
                } else {
                    tr(lang, "Tap the mic and ask — I will explain simply.", "माइक दबाकर पूछें — आसान भाषा में समझाऊँगी।", "Mic dabao aur poochho — aasan bhasha me samjhaungi.")
                },
                color = DsMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // Suggestion chips (2 x 2)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                suggestionChips.chunked(2).forEach { rowChips ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        rowChips.forEach { chip ->
                            Surface(
                                onClick = {
                                    mode = 1
                                    sendMessage(chip)
                                },
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                border = BorderStroke(1.dp, DsBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = chip,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                    color = DsInk,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Mode toggle: Voice | Chat | Summaries
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .border(1.dp, DsBorder, RoundedCornerShape(50))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val modes = listOf(
                    Triple(tr(lang, "Voice", "वॉइस", "Voice"), Icons.Outlined.Mic, 0),
                    Triple(tr(lang, "Chat", "चैट", "Chat"), Icons.Outlined.Chat, 1),
                    Triple(tr(lang, "Summaries", "सारांश", "Summaries"), Icons.Outlined.Notes, 2)
                )
                modes.forEach { (label, icon, idx) ->
                    val selected = mode == idx
                    Surface(
                        onClick = { mode = idx },
                        shape = RoundedCornerShape(50),
                        color = if (selected) DsIndigo else Color.Transparent,
                        modifier = Modifier.weight(1f).testTag("preg_ai_mode_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 7.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else DsMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = label,
                                color = if (selected) Color.White else DsMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            when (mode) {
                0 -> {
                    // Voice mode: big mic button
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(DsIndigo)
                                .pressAnimation(PressStyle.SQUEEZE)
                                .clickable { onMicClick() }
                                .testTag("preg_ai_mic_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Talk to Conceive AI",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = if (isListening) {
                                tr(lang, "Listening... tap to stop", "सुन रही हूँ... रोकने के लिए टैप करें", "Sun rahi hoon... stop ke liye tap karo")
                            } else {
                                tr(lang, "Tap to speak · or switch to Chat", "बोलने के लिए टैप करें · या Chat चुनें", "Bolne ke liye tap karo · ya Chat chuno")
                            },
                            color = DsMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                1 -> {
                    // Chat mode: messages + input
                    if (messages.isEmpty()) {
                        Text(
                            text = tr(lang, "Ask anything about your cycle, fertility, reports or treatment.", "साइकिल, फर्टिलिटी, रिपोर्ट या ट्रीटमेंट के बारे में कुछ भी पूछें।", "Cycle, fertility, report ya treatment ke baare me kuch bhi poochho."),
                            color = DsMuted,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            messages.forEach { msg ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (msg.fromUser) DsIndigo else Color.White,
                                        border = if (msg.fromUser) null else BorderStroke(1.dp, DsBorder)
                                    ) {
                                        Text(
                                            text = msg.text,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp).widthIn(max = 270.dp),
                                            color = if (msg.fromUser) Color.White else DsInk,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (thinking) {
                        val partial = (aiUiState as? AiUiState.Streaming)?.partialText.orEmpty()
                        if (partial.isBlank()) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SkeletonLine(Modifier.fillMaxWidth(0.9f))
                                SkeletonLine(Modifier.fillMaxWidth(0.6f))
                            }
                        } else {
                            Text(
                                text = partial,
                                color = DsMuted,
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic
                            )
                        }
                    }
                    (aiUiState as? AiUiState.Error)?.let { err ->
                        Text(err.message, color = DsCrimson, fontSize = 11.sp)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    tr(lang, "Type your question...", "अपना सवाल लिखें...", "Apna sawaal likho..."),
                                    fontSize = 11.sp
                                )
                            },
                            shape = RoundedCornerShape(22.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp),
                            maxLines = 3,
                            modifier = Modifier.weight(1f).testTag("preg_ai_chat_input")
                        )
                        Surface(
                            onClick = { sendMessage(inputText) },
                            shape = CircleShape,
                            color = if (inputText.isBlank()) DsMuted else DsIndigo,
                            modifier = Modifier.size(44.dp).testTag("preg_ai_send_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Send, contentDescription = "Send message", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                else -> {
                    // Summaries mode
                    Button(
                        onClick = { onGenerateSummary(activeJourney, SummaryPeriodType.WEEKLY) },
                        enabled = !generatingSummary,
                        colors = ButtonDefaults.buttonColors(containerColor = DsIndigo),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("preg_ai_summary_btn")
                    ) {
                        if (generatingSummary) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                        } else {
                            Icon(Icons.Outlined.Description, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (generatingSummary) {
                                tr(lang, "Creating summary...", "सारांश बन रहा है...", "Summary ban rahi hai...")
                            } else {
                                tr(lang, "Create weekly summary", "साप्ताहिक सारांश बनाएं", "Weekly summary banao")
                            },
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    val mySummaries = healthSummaries.filter { it.journeyType == activeJourney.code }
                    if (mySummaries.isEmpty()) {
                        Text(
                            text = tr(
                                lang,
                                "No summaries yet. Create a weekly summary to see logs, reports and reminders in one place.",
                                "अभी कोई सारांश नहीं। लॉग, रिपोर्ट और रिमाइंडर एक जगह देखने के लिए साप्ताहिक सारांश बनाएं।",
                                "Abhi koi summary nahi. Logs, reports aur reminders ek jagah dekhne ke liye weekly summary banao."
                            ),
                            color = DsMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
                        )
                    } else {
                        mySummaries.take(5).forEach { summary ->
                            DsCard(padding = 11.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = summary.periodLabel.ifBlank { summary.periodType },
                                        color = DsSage,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tr(lang, "${summary.metricsCount} entries", "${summary.metricsCount} एंट्री", "${summary.metricsCount} entries"),
                                        color = DsMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                val text = if (lang == AppLang.HI) summary.summaryHi.ifBlank { summary.summaryEn } else summary.summaryEn.ifBlank { summary.summaryHi }
                                Text(text, color = DsMuted, fontSize = 11.sp, lineHeight = 14.5.sp)
                            }
                        }
                    }
                }
            }

            notice?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DsAmberBg,
                    border = BorderStroke(1.dp, Color(0xFFF3D28A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        modifier = Modifier.padding(10.dp),
                        color = Color(0xFF7A4A00),
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            // Quota pill
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.dp, DsBorder)
                ) {
                    Text(
                        text = tr(lang, "AI messages", "AI संदेश", "AI messages") + " · $quotaLabel",
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        color = DsIndigo,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (quotaExhausted) {
                OutlinedButton(
                    onClick = onOpenMembershipPayment,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DsIndigo.copy(alpha = 0.4f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DsIndigo),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                ) {
                    Text(
                        text = tr(lang, "Upgrade for Unlimited AI", "Unlimited AI के लिए अपग्रेड करें", "Unlimited AI ke liye upgrade karo"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Safety note
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(DsSageBg)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.HealthAndSafety,
                contentDescription = null,
                tint = DsSage,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = tr(
                    lang,
                    "Conceive AI gives general guidance only. Always follow your doctor's advice.",
                    "कंसीव AI केवल सामान्य जानकारी देती है। डॉक्टर की सलाह ही सबसे ज़रूरी है।",
                    "Conceive AI sirf general guidance deti hai. Doctor ki salah hi sabse zaroori hai."
                ),
                color = DsSage,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(2.dp))
    }

    if (showSafetyDialog) {
        AlertDialog(
            onDismissRequest = { showSafetyDialog = false },
            title = { Text(tr(lang, "About Conceive AI", "Conceive AI के बारे में", "Conceive AI ke baare me")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr(
                            lang,
                            "Conceive AI explains cycles, fertility, reports and treatment in simple words. It is not a replacement for your doctor.\n\nFor urgent problems, call your doctor right away.\nYour chats stay private in your own account.",
                            "कंसीव AI साइकिल, फर्टिलिटी, रिपोर्ट और ट्रीटमेंट को आसान भाषा में समझाती है। यह डॉक्टर की जगह नहीं है।\n\nआपात स्थिति में तुरंत अपने डॉक्टर को कॉल करें।\nआपकी चैट आपके खाते में निजी रहती है।",
                            "Conceive AI cycle, fertility, reports aur treatment ko aasan bhasha me samjhati hai. Ye doctor ki jagah nahi hai.\n\nUrgent problem me turant doctor ko call karein.\nAapki chat aapke account me private rehti hai."
                        ),
                        color = DsMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSafetyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DsIndigo)
                ) {
                    Text(tr(lang, "Close", "बंद करें", "Close"), color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun ImPregnantOrb(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    onClick: () -> Unit
) {
    val active = isListening || isThinking || isSpeaking
    val transition = rememberInfiniteTransition(label = "preg_ai_orb")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 550 else 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(136.dp)) {
        Box(
            modifier = Modifier
                .size(122.dp)
                .graphicsLayer {
                    scaleX = 1f
                    scaleY = 1f
                    alpha = if (active) 0.35f else 0.18f
                }
                .clip(CircleShape)
                .background(DsIndigo.copy(alpha = 0.12f))
        )
        Box(
            modifier = Modifier
                .size(108.dp)
                .clip(CircleShape)
                .background(DsIndigo)
                .pressAnimation(PressStyle.POP).clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            if (isThinking) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(34.dp))
            } else {
                Icon(
                    imageVector = if (isListening) Icons.Outlined.Mic else Icons.Outlined.AutoAwesome,
                    contentDescription = "Conceive AI",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
        }
    }
}
