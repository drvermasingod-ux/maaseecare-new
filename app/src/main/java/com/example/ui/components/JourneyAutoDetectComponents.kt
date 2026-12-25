package com.example.ui.components

import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.core.AppLang
import com.example.core.loadScaledBitmapFromUri
import com.example.core.renderPdfPages
import com.example.core.tr
import com.example.data.model.JourneyType
import com.example.data.repository.JourneyAutoDetectResult
import com.example.data.repository.JourneyAutoDetectorHelper
import com.example.data.repository.JourneyCorrectionSuggestion
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.RoyalPurpleAccent
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun JourneyAutoDetectDialog(
    lang: AppLang,
    onAnalyzeReport: suspend (List<Bitmap>, String) -> Result<JourneyAutoDetectResult>,
    onConfirmDetected: (JourneyAutoDetectResult) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var modeTab by remember { mutableIntStateOf(0) } // 0 = Upload Report, 1 = 2 Simple Questions
    var voiceMode by remember { mutableStateOf(if (lang == AppLang.EN) AppLang.EN else AppLang.HI) }
    var selectedBitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var sourceLabel by remember { mutableStateOf("") }
    var pastedNotes by remember { mutableStateOf("") }
    var pendingCaptureUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var analyzing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var detectResult by remember { mutableStateOf<JourneyAutoDetectResult?>(null) }

    // 2-Question Fallback states
    var q1Selection by remember { mutableStateOf<String?>(null) } // "PREGNANT", "DELIVERED", "NO"
    var q2IvfOrIui by remember { mutableStateOf<Boolean?>(null) }

    // Bilingual TextToSpeech voice assistant
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) ttsReady = true
        }
    }
    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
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

    fun speakText(textHi: String, textEn: String, forceLang: AppLang = voiceMode) {
        if (!ttsReady) return
        val script = if (forceLang == AppLang.EN) textEn else textHi
        if (script.isBlank()) return
        tts.language = Locale.forLanguageTag(forceLang.ttsTag)
        tts.setSpeechRate(0.95f)
        isSpeaking = true
        tts.speak(script, TextToSpeech.QUEUE_FLUSH, null, "auto_detect_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        tts.stop()
        isSpeaking = false
    }

    // Welcome voice prompt when sheet opens
    LaunchedEffect(ttsReady) {
        if (ttsReady && detectResult == null) {
            speakText(
                textHi = "चिंता न करें। अगर आपको नहीं पता कि कौन सा विकल्प चुनना है, तो अपनी डॉक्टर की पर्ची, अल्ट्रासाउंड या ब्लड रिपोर्ट यहाँ अपलोड करें, या सिर्फ 2 आसान सवालों के जवाब दें। मैं खुद आपके लिए सही केयर प्लान चुन दूँगी।",
                textEn = "Don't worry. If you're unsure which stage to pick, upload any prescription, ultrasound, or blood report here, or answer two simple questions. I will automatically choose the right care plan for you."
            )
        }
    }

    // Auto-speak detected journey confirmation in Hindi or English
    LaunchedEffect(detectResult, voiceMode) {
        val res = detectResult ?: return@LaunchedEffect
        val hiText = buildString {
            append("आपकी रिपोर्ट के अनुसार आपके लिए '${res.detectedJourney.titleHi}' प्लान सबसे सही है। ")
            if (res.reasonHi.isNotBlank()) append(res.reasonHi).append(" ")
            if (res.planGuideHi.isNotBlank()) append(res.planGuideHi).append(" ")
            append("अगर यह सही है तो 'हाँ, यही शुरू करें' बटन दबाएं।")
        }
        val enText = buildString {
            append("Based on your information, the '${res.detectedJourney.titleEn}' plan fits you best. ")
            if (res.reasonEn.isNotBlank()) append(res.reasonEn).append(" ")
            if (res.planGuideEn.isNotBlank()) append(res.planGuideEn).append(" ")
            append("Tap Confirm and Start This Plan to continue.")
        }
        if (ttsReady) {
            speakText(hiText, enText)
        }
    }

    fun runAiDetection(bitmapsToUse: List<Bitmap>, textToUse: String) {
        if (bitmapsToUse.isEmpty() && textToUse.isBlank()) {
            errorMessage = tr(
                lang,
                "Please select a report photo/PDF or type short details from your doctor prescription.",
                "कृपया रिपोर्ट की फोटो/PDF चुनें या पर्चे की मुख्य बात लिखें।"
            )
            return
        }
        errorMessage = null
        analyzing = true
        scope.launch {
            val res = onAnalyzeReport(bitmapsToUse, textToUse)
            analyzing = false
            res.onSuccess { detected ->
                detectResult = detected
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: tr(
                    lang,
                    "Could not analyze report right now. Try the 2-question helper below.",
                    "अभी रिपोर्ट पढ़ी नहीं जा सकी। आप नीचे दिए 2 आसान सवालों से भी सही प्लान चुन सकती हैं।"
                )
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUriStr?.let { Uri.parse(it) }
        if (success && uri != null) {
            errorMessage = null
            scope.launch {
                val bmp = loadScaledBitmapFromUri(context, uri)
                if (bmp != null) {
                    selectedBitmaps = listOf(bmp)
                    sourceLabel = tr(lang, "Captured Report Photo", "कैमरे से ली गई रिपोर्ट")
                    runAiDetection(selectedBitmaps, pastedNotes)
                } else {
                    errorMessage = tr(lang, "Could not read camera photo.", "कैमरा फोटो पढ़ी नहीं जा सकी।")
                }
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            errorMessage = null
            scope.launch {
                val bmp = loadScaledBitmapFromUri(context, uri)
                if (bmp != null) {
                    selectedBitmaps = listOf(bmp)
                    sourceLabel = tr(lang, "Selected Report Photo", "गैलरी से चुनी गई रिपोर्ट")
                    runAiDetection(selectedBitmaps, pastedNotes)
                } else {
                    errorMessage = tr(lang, "Could not open image.", "चयनित तस्वीर खुल नहीं सकी।")
                }
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            errorMessage = null
            scope.launch {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val bmps = if (mime.contains("pdf", ignoreCase = true)) {
                    renderPdfPages(context, uri, maxPages = 4)
                } else {
                    listOfNotNull(loadScaledBitmapFromUri(context, uri))
                }
                if (bmps.isNotEmpty()) {
                    selectedBitmaps = bmps
                    sourceLabel = tr(lang, "Report File (${bmps.size} page)", "रिपोर्ट फ़ाइल (${bmps.size} पेज)")
                    runAiDetection(selectedBitmaps, pastedNotes)
                } else {
                    errorMessage = tr(lang, "Could not open selected PDF or file.", "PDF या फ़ाइल पढ़ी नहीं जा सकी।")
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            stopSpeaking()
            onDismiss()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = RoyalPurpleAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(lang, "Smart Journey Detector", "रिपोर्ट देखकर सही प्लान पहचानें"),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                IconButton(
                    onClick = {
                        stopSpeaking()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("auto_detect_close_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Bilingual Voice Guide Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BrandIndigo.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr(lang, "Voice Helper (Hindi / English)", "वॉयस गाइड (सुनकर समझें)"),
                                style = MaterialTheme.typography.labelLarge,
                                color = BrandIndigo
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(
                                    selected = voiceMode == AppLang.HI,
                                    onClick = { voiceMode = AppLang.HI },
                                    label = { Text("हिंदी") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = voiceMode == AppLang.EN,
                                    onClick = { voiceMode = AppLang.EN },
                                    label = { Text("EN") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (isSpeaking) {
                                        stopSpeaking()
                                    } else {
                                        val res = detectResult
                                        if (res != null) {
                                            speakText(
                                                "${res.detectedJourney.titleHi}. ${res.reasonHi} ${res.planGuideHi}",
                                                "${res.detectedJourney.titleEn}. ${res.reasonEn} ${res.planGuideEn}"
                                            )
                                        } else {
                                            speakText(
                                                "अपनी कोई भी डॉक्टर की पर्ची, अल्ट्रासाउंड या ब्लड रिपोर्ट अपलोड करें, या नीचे 2 आसान सवालों के जवाब दें। मैं सही केयर प्लान चुन दूँगी।",
                                                "Upload any prescription, ultrasound, or lab report, or answer 2 quick questions below so we can select your exact plan."
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("auto_detect_voice_toggle_btn")
                            ) {
                                Icon(
                                    if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isSpeaking) "Stop Voice" else "Play Voice",
                                    tint = if (isSpeaking) BrandRose else BrandIndigo
                                )
                            }
                            Text(
                                text = tr(
                                    lang,
                                    if (isSpeaking) "Speaking guide... tap speaker to pause." else "Tap speaker to hear guidance in Hindi or English.",
                                    if (isSpeaking) "आवाज़ में समझाया जा रहा है... रोकने के लिए दबाएं।" else "हिंदी या अंग्रेज़ी में सुनने के लिए स्पीकर दबाएं।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (detectResult == null) {
                    TabRow(selectedTabIndex = modeTab) {
                        Tab(
                            selected = modeTab == 0,
                            onClick = { modeTab = 0 },
                            text = { Text(tr(lang, "Upload Report", "रिपोर्ट अपलोड करें")) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("auto_detect_tab_report")
                        )
                        Tab(
                            selected = modeTab == 1,
                            onClick = { modeTab = 1 },
                            text = { Text(tr(lang, "No Report? 2 Qs", "2 आसान सवाल")) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("auto_detect_tab_questions")
                        )
                    }

                    if (modeTab == 0) {
                        Text(
                            text = tr(
                                lang,
                                "Upload your latest prescription, ultrasound, blood test, or discharge card. AI will read it and pick your exact stage automatically.",
                                "अपनी ताज़ा डॉक्टर पर्ची, सोनोग्राफी (USG), ब्लड/हार्मोन रिपोर्ट या डिलीवरी डिस्चार्ज कार्ड अपलोड करें — ऐप खुद सही प्लान चुन लेगा।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
                                        val photoFile = File(capturesDir, "onboard_${System.currentTimeMillis()}.jpg")
                                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
                                        pendingCaptureUriStr = uri.toString()
                                        cameraLauncher.launch(uri)
                                    } catch (_: Exception) {
                                        errorMessage = tr(lang, "Camera unavailable. Please pick Photo or PDF.", "कैमरा उपलब्ध नहीं है, कृपया फोटो या PDF चुनें।")
                                    }
                                },
                                enabled = !analyzing,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auto_detect_camera_btn")
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = "Camera", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "Camera", "कैमरा"), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                enabled = !analyzing,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auto_detect_photo_btn")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = "Photo", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "Photo", "फोटो"), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    pdfLauncher.launch(arrayOf("application/pdf", "image/*"))
                                },
                                enabled = !analyzing,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("auto_detect_pdf_btn")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = "PDF", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF", maxLines = 1)
                            }
                        }

                        if (sourceLabel.isNotBlank()) {
                            Text(
                                text = tr(lang, "Loaded: $sourceLabel", "लोड किया गया: $sourceLabel"),
                                style = MaterialTheme.typography.labelMedium,
                                color = VerifiedGreen
                            )
                        }

                        OutlinedTextField(
                            value = pastedNotes,
                            onValueChange = { pastedNotes = it },
                            label = {
                                Text(
                                    tr(
                                        lang,
                                        "Or type/paste doctor note or report lines (optional)",
                                        "या पर्ची / रिपोर्ट की मुख्य लाइन लिखें (वैकल्पिक)"
                                    )
                                )
                            },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("auto_detect_text_input")
                        )

                        if (analyzing) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = tr(
                                    lang,
                                    "Reading report carefully & identifying your stage...",
                                    "रिपोर्ट ध्यान से पढ़ी जा रही है और आपका सही प्लान पहचाना जा रहा है..."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandIndigo
                            )
                        } else {
                            Button(
                                onClick = { runAiDetection(selectedBitmaps, pastedNotes) },
                                enabled = selectedBitmaps.isNotEmpty() || pastedNotes.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auto_detect_analyze_btn")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(tr(lang, "Detect My Plan from Report", "रिपोर्ट से सही प्लान पता करें"))
                            }
                        }
                    } else {
                        // 2-Question Guided Helper when report is not handy
                        Text(
                            text = tr(
                                lang,
                                "1. Has a doctor or test confirmed pregnancy, or has your baby already been born?",
                                "1. क्या डॉक्टर या जांच में प्रेगनेंसी कन्फर्म हुई है, या बच्चे का जन्म हो चुका है?"
                            ),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = q1Selection == "PREGNANT",
                                onClick = { q1Selection = "PREGNANT"; q2IvfOrIui = null },
                                label = { Text(tr(lang, "Yes, I am currently pregnant", "हाँ, मैं अभी गर्भवती हूँ")) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("q1_pregnant")
                            )
                            FilterChip(
                                selected = q1Selection == "DELIVERED",
                                onClick = { q1Selection = "DELIVERED"; q2IvfOrIui = null },
                                label = { Text(tr(lang, "Yes, baby is already delivered", "हाँ, डिलीवरी हो चुकी है")) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("q1_delivered")
                            )
                            FilterChip(
                                selected = q1Selection == "NO",
                                onClick = { q1Selection = "NO" },
                                label = { Text(tr(lang, "No / Trying to conceive", "नहीं / गर्भधारण का प्रयास जारी है")) },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("q1_no")
                            )
                        }

                        if (q1Selection == "NO") {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = tr(
                                    lang,
                                    "2. Are you receiving IUI, IVF, embryo transfer, fertility injections, or follicle monitoring scans at a clinic?",
                                    "2. क्या अस्पताल में आपका IUI, IVF, एग/एम्ब्रियो ट्रांसफर, हार्मोन इंजेक्शन या फॉलिकल स्कैन चल रहा है?"
                                ),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilterChip(
                                    selected = q2IvfOrIui == true,
                                    onClick = { q2IvfOrIui = true },
                                    label = { Text(tr(lang, "Yes (IUI / IVF)", "हाँ (IUI / IVF)")) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("q2_ivf_yes")
                                )
                                FilterChip(
                                    selected = q2IvfOrIui == false,
                                    onClick = { q2IvfOrIui = false },
                                    label = { Text(tr(lang, "No (Natural)", "नहीं (सामान्य)")) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("q2_ivf_no")
                                )
                            }
                        }

                        val readyQuestions = q1Selection == "PREGNANT" || q1Selection == "DELIVERED" ||
                            (q1Selection == "NO" && q2IvfOrIui != null)
                        Button(
                            onClick = {
                                val res = JourneyAutoDetectorHelper.recommendFromTwoQuestions(
                                    confirmedPregnancyOrDelivered = q1Selection == "PREGNANT" || q1Selection == "DELIVERED",
                                    babyAlreadyDelivered = q1Selection == "DELIVERED",
                                    takingIuiOrIvfTreatment = q2IvfOrIui == true
                                )
                                detectResult = res
                            },
                            enabled = readyQuestions,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auto_detect_q_submit_btn")
                        ) {
                            Text(tr(lang, "Show Recommended Plan", "मेरे लिए सही प्लान दिखाएं"))
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WarmAmberLight,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmAmber,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                } else {
                    // Detection Confirmation View
                    val result = detectResult!!
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = WellnessSage.copy(alpha = 0.12f)),
                        border = BorderStroke(1.5.dp, WellnessSage),
                        modifier = Modifier.fillMaxWidth().testTag("auto_detect_result_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = WellnessSage)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = tr(lang, "Recommended Plan Found", "सही प्लान पहचान लिया गया है"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = WellnessSage
                                    )
                                    Text(
                                        text = "${result.detectedJourney.titleHi} • ${result.detectedJourney.titleEn}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            val detectedDetails = buildList {
                                if (result.treatmentType.isNotBlank()) add("Protocol: ${result.treatmentType}")
                                if (result.currentStage.isNotBlank()) add("Stage: ${result.currentStage}")
                                if (result.gestationalWeeks > 0) add("Week ${result.gestationalWeeks}")
                                if (result.doctorName.isNotBlank()) add("Dr. ${result.doctorName}")
                                if (result.hospitalName.isNotBlank()) add(result.hospitalName)
                            }
                            if (detectedDetails.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = detectedDetails.joinToString(" • "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrandIndigo,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }

                            Text(
                                text = tr(
                                    lang,
                                    result.reasonEn.ifBlank { result.reasonHi },
                                    result.reasonHi.ifBlank { result.reasonEn }
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                            val secondaryReason = tr(lang, result.reasonHi, result.reasonEn)
                            if (secondaryReason.isNotBlank()) {
                                Text(
                                    text = secondaryReason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val guide = tr(
                                lang,
                                result.planGuideEn.ifBlank { result.planGuideHi },
                                result.planGuideHi.ifBlank { result.planGuideEn }
                            )
                            if (guide.isNotBlank()) {
                                Text(
                                    text = "✓ $guide",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            stopSpeaking()
                            onConfirmDetected(result)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("auto_detect_confirm_button")
                    ) {
                        Text(
                            text = tr(
                                lang,
                                "Confirm & Start ${result.detectedJourney.titleEn}",
                                "हाँ, यही शुरू करें (${result.detectedJourney.titleHi})"
                            ),
                            color = Color.White
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            stopSpeaking()
                            detectResult = null
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(tr(lang, "Try Another Report or Question", "दूसरी रिपोर्ट या सवाल आज़माएं"))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = {
                    stopSpeaking()
                    onDismiss()
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(tr(lang, "Choose Manually", "खुद चुनें"))
            }
        }
    )
}

@Composable
fun JourneyCorrectionDialog(
    lang: AppLang,
    suggestion: JourneyCorrectionSuggestion,
    onAcceptSwitch: (JourneyCorrectionSuggestion) -> Unit,
    onKeepCurrent: () -> Unit
) {
    val context = LocalContext.current
    var ttsReady by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) ttsReady = true
        }
    }
    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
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

    fun speakCorrection() {
        if (!ttsReady) return
        val script = if (lang == AppLang.EN) {
            "Important care update: your report ${suggestion.reportTitle} matches ${suggestion.suggestedJourney.titleEn} instead of ${suggestion.currentJourney.titleEn}. ${suggestion.reasonEn} You can switch safely right now and all your existing reports and logs will remain saved."
        } else {
            "ज़रूरी जानकारी: आपकी रिपोर्ट '${suggestion.reportTitle}' के अनुसार आपका सही प्लान '${suggestion.suggestedJourney.titleHi}' होना चाहिए, जबकि अभी '${suggestion.currentJourney.titleHi}' चुना हुआ है। ${suggestion.reasonHi} आप अभी सुरक्षित रूप से बदल सकती हैं — आपका कोई भी पुराना रिकॉर्ड नहीं मिटेगा।"
        }
        tts.language = Locale.forLanguageTag(lang.ttsTag)
        tts.setSpeechRate(0.95f)
        isSpeaking = true
        tts.speak(script, TextToSpeech.QUEUE_FLUSH, null, "journey_fix_${System.currentTimeMillis()}")
    }

    LaunchedEffect(ttsReady, suggestion.reportTitle, suggestion.suggestedJourney) {
        if (ttsReady) speakCorrection()
    }

    AlertDialog(
        onDismissRequest = {
            tts.stop()
            onKeepCurrent()
        },
        icon = {
            Icon(
                Icons.Filled.SwapHoriz,
                contentDescription = "Switch Journey Suggestion",
                tint = BrandRose,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = tr(
                    lang,
                    "Switch to the Right Care Plan?",
                    "क्या आपका केयर प्लान सही करें?"
                ),
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WarmAmberLight,
                    border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tr(
                                lang,
                                "Current: ${suggestion.currentJourney.titleEn}  →  Report matches: ${suggestion.suggestedJourney.titleEn}",
                                "अभी चुना है: ${suggestion.currentJourney.titleHi}  →  रिपोर्ट के अनुसार: ${suggestion.suggestedJourney.titleHi}"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = WarmAmber
                        )
                        if (suggestion.detectedTreatmentType.isNotBlank() || suggestion.gestationalWeeks > 0) {
                            val tags = buildList {
                                if (suggestion.detectedTreatmentType.isNotBlank()) add("Protocol: ${suggestion.detectedTreatmentType}")
                                if (suggestion.detectedStage.isNotBlank()) add(suggestion.detectedStage)
                                if (suggestion.gestationalWeeks > 0) add("Week ${suggestion.gestationalWeeks}")
                                if (suggestion.detectedDoctorName.isNotBlank()) add("Dr. ${suggestion.detectedDoctorName}")
                            }
                            Text(
                                text = tags.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Text(
                    text = tr(lang, suggestion.reasonEn, suggestion.reasonHi),
                    style = MaterialTheme.typography.bodySmall
                )
                val otherReason = tr(lang, suggestion.reasonHi, suggestion.reasonEn)
                if (otherReason.isNotBlank()) {
                    Text(
                        text = otherReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(BrandIndigo.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (isSpeaking) {
                                tts.stop()
                                isSpeaking = false
                            } else {
                                speakCorrection()
                            }
                        }
                    ) {
                        Icon(
                            if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isSpeaking) "Stop Voice" else "Replay Explanation",
                            tint = BrandIndigo
                        )
                    }
                    Text(
                        text = tr(
                            lang,
                            "All existing reports, logs, reminders & expenses stay 100% safe.",
                            "आपके सभी पुराने रिकॉर्ड, रिपोर्ट्स, रिमाइंडर और खर्च 100% सुरक्षित रहेंगे।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = VerifiedGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    tts.stop()
                    onAcceptSwitch(suggestion)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_journey_correction_btn")
            ) {
                Text(
                    text = tr(
                        lang,
                        "Switch to ${suggestion.suggestedJourney.titleEn}",
                        "${suggestion.suggestedJourney.titleHi} पर बदलें"
                    ),
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    tts.stop()
                    onKeepCurrent()
                },
                modifier = Modifier.heightIn(min = 48.dp).testTag("dismiss_journey_correction_btn")
            ) {
                Text(tr(lang, "Keep Current", "यही रहने दें"))
            }
        }
    )
}
