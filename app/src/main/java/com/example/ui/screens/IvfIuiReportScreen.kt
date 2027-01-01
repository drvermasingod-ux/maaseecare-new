package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PressStyle
import com.example.ui.components.SkeletonLine
import com.example.ui.components.pressAnimation
import androidx.core.content.FileProvider
import com.example.core.AppLang
import com.example.core.DoctorSummaryPdfExporter
import com.example.core.tr
import com.example.data.model.AccessLog
import com.example.data.model.AdminFeatureControls
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PlanAccessSpec
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.viewmodel.OcrUiState
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private data class IvfReportValue(
    val label: String,
    val value: String,
    val status: String,
    val check: Boolean
)

@Composable
fun IvfIuiReportScreen(
    lang: AppLang,
    userProfile: UserProfile,
    currentJourneyProfile: JourneyProfile?,
    reports: List<MedicalReport>,
    logs: List<DailyLog>,
    reminders: List<CareReminder>,
    expenses: List<TreatmentExpense>,
    accessLogs: List<AccessLog>,
    ocrUiState: OcrUiState,
    featureControls: AdminFeatureControls,
    planAccess: PlanAccessSpec,
    journeyOcrEnabled: Boolean,
    onOpenMembershipPayment: () -> Unit,
    autoLaunchCameraToken: Int = 0,
    onAnalyzeReport: (bitmaps: List<Bitmap>, rawText: String, sourceLabel: String, silentSave: Boolean) -> Unit,
    onAskAiAboutReport: (MedicalReport) -> Unit,
    onAddExpense: (TreatmentExpense, String) -> Unit,
    onDeleteReport: (String, String) -> Unit,
    onDeleteLog: (String, String) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onResetOcr: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val ivfReports = remember(reports) {
        reports.filter { it.journeyType == JourneyType.IVF_IUI.code }
            .sortedByDescending { it.reportDate.ifBlank { it.createdAt?.seconds?.toString().orEmpty() } }
    }
    val ivfLogs = remember(logs) {
        logs.filter { it.journeyType == JourneyType.IVF_IUI.code }
            .sortedByDescending { (it.dateStr + it.timeStr) }
    }
    val ivfReminders = remember(reminders) { reminders.filter { it.journeyType == JourneyType.IVF_IUI.code } }
    val ivfExpenses = remember(expenses) {
        expenses.filter { it.journeyType == JourneyType.IVF_IUI.code }
            .sortedByDescending { it.expenseDate }
    }
    val todayIso = remember { DateUtilsCompat.todayIso() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 Reports, 1 Logs, 2 Expenses, 3 History
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var expandedReportId by remember { mutableStateOf<String?>(null) }
    var speakingReportId by remember { mutableStateOf<String?>(null) }
    var reportToDelete by remember { mutableStateOf<MedicalReport?>(null) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var expenseTitle by remember { mutableStateOf("") }
    var expenseAmount by remember { mutableStateOf("") }
    var localLoadError by remember { mutableStateOf<String?>(null) }
    var silentSaveMode by remember { mutableStateOf(false) }
    var pendingCaptureUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var lastHandledCameraToken by remember { mutableIntStateOf(0) }

    var ttsReady by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val tts = remember(context) {
        TextToSpeech(context) { status -> if (status == TextToSpeech.SUCCESS) ttsReady = true }
    }
    DisposableEffect(tts) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                mainHandler.post { speakingReportId = null }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post { speakingReportId = null }
            }
        })
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    fun reportSummaryText(report: MedicalReport): String {
        val summary = if (lang == AppLang.HI) {
            report.summaryHindi.ifBlank { report.summaryEnglish }
        } else {
            report.summaryEnglish.ifBlank { report.summaryHindi }
        }
        return summary.ifBlank { report.extractedText.take(500) }
    }

    fun toggleSpeakReport(report: MedicalReport) {
        if (!ttsReady) {
            onStatusMessage(tr(lang, "Voice is not ready on this device yet.", "इस डिवाइस पर आवाज़ अभी तैयार नहीं है।", "Voice abhi ready nahi hai."))
            return
        }
        if (speakingReportId == report.id) {
            tts.stop()
            speakingReportId = null
            return
        }
        val text = reportSummaryText(report)
        if (text.isBlank()) return
        val speakLang = if (lang == AppLang.HI) AppLang.HI else AppLang.fromCode(userProfile.voiceLanguage.ifBlank { lang.code })
        tts.language = Locale.forLanguageTag(speakLang.ttsTag)
        tts.setSpeechRate(userProfile.voiceSpeed.toFloat().coerceIn(0.6f, 1.6f))
        speakingReportId = report.id
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "preg_design_report_$report.id")
    }

    val canRunOcr = featureControls.ocrReportsEnabled && journeyOcrEnabled && planAccess.ocrReports
    val lockedMessage = tr(
        lang,
        "Report scanning is not included in your current plan. Upgrade to scan reports.",
        "आपके वर्तमान प्लान में रिपोर्ट स्कैन शामिल नहीं है। रिपोर्ट स्कैन करने के लिए प्लान अपग्रेड करें।",
        "Report scan aapke plan me nahi hai. Upgrade karke scan karo."
    )
    val openUpgradeIfLocked: () -> Boolean = {
        if (!canRunOcr) {
            onStatusMessage(lockedMessage)
            onOpenMembershipPayment()
            true
        } else {
            false
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUriStr?.let { Uri.parse(it) }
        if (success && uri != null) {
            localLoadError = null
            scope.launch {
                val bitmap = loadScaledBitmapFromUri(context, uri)
                if (bitmap != null) {
                    val label = "Camera Report ($todayIso)"
                    onAnalyzeReport(listOf(bitmap), "", label, silentSaveMode || autoLaunchCameraToken > 0)
                } else {
                    localLoadError = tr(lang, "Unable to read captured photo.", "खींची गई फोटो पढ़ी नहीं जा सकी।", "Photo padhi nahi ja saki.")
                }
            }
        }
    }

    val launchCameraCapture: () -> Unit = {
        try {
            val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
            val photoFile = File(capturesDir, "report_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            pendingCaptureUriStr = uri.toString()
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            localLoadError = tr(lang, "Camera unavailable on this device.", "इस डिवाइस पर कैमरा उपलब्ध नहीं है।", "Camera available nahi hai.")
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            localLoadError = null
            scope.launch {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val bitmaps = if (mime.contains("pdf", ignoreCase = true)) {
                    renderPdfPages(context, uri, maxPages = 4)
                } else {
                    listOfNotNull(loadScaledBitmapFromUri(context, uri))
                }
                if (bitmaps.isNotEmpty()) {
                    val label = if (mime.contains("pdf")) {
                        "PDF Report (${bitmaps.size} page(s), $todayIso)"
                    } else {
                        "Document ($todayIso)"
                    }
                    onAnalyzeReport(bitmaps, "", label, silentSaveMode)
                } else {
                    localLoadError = tr(
                        lang,
                        "Could not read the selected file. Try PDF or image.",
                        "चयनित फ़ाइल पढ़ी नहीं जा सकी। PDF या फोटो चुनें।",
                        "File padhi nahi ja saki. PDF ya photo chuno."
                    )
                }
            }
        }
    }

    LaunchedEffect(autoLaunchCameraToken, canRunOcr) {
        if (autoLaunchCameraToken > lastHandledCameraToken && canRunOcr) {
            lastHandledCameraToken = autoLaunchCameraToken
            selectedTab = 0
            silentSaveMode = true
            launchCameraCapture()
        }
    }

    val shownReports = remember(ivfReports, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) ivfReports
        else ivfReports.filter { r ->
            listOf(r.title, r.category, r.patientName, r.summaryEnglish, r.summaryHindi, r.extractedText)
                .any { it.lowercase().contains(q) }
        }
    }
    val latestValues = remember(ivfReports, lang) { extractLatestValues(ivfReports, lang) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(lang, "Reports", "रिपोर्ट्स", "Reports"),
                    color = DsInk,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tr(lang, "All your tests in one place", "आपकी सारी जांच एक जगह", "Tumhari saari janch, ek jagah"),
                    color = DsMuted,
                    fontSize = 11.sp
                )
            }
            Surface(
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) query = ""
                },
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, DsBorder),
                modifier = Modifier.size(38.dp).testTag("preg_report_search_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search reports", tint = DsIndigo, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (searchOpen) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(tr(lang, "Search report by name or value", "रिपोर्ट का नाम या वैल्यू खोजें", "Report ka naam ya value dhundo"), fontSize = 11.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                modifier = Modifier.fillMaxWidth().testTag("preg_report_search_input")
            )
        }

        // Scan / Upload card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(DsIndigo)
                .padding(14.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.DocumentScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(lang, "Scan or upload report", "रिपोर्ट स्कैन या अपलोड करें", "Scan or upload report"),
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(
                                lang,
                                "Take a photo or choose PDF. AI will read and explain it.",
                                "फोटो लें या PDF चुनें। AI पढ़कर आसान भाषा में समझाएगी।",
                                "Photo lo ya PDF chuno. AI padhkar aasan bhasha me samjhayegi."
                            ),
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            lineHeight = 13.sp
                        )
                    }
                }
                Spacer(Modifier.height(11.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (!openUpgradeIfLocked()) launchCameraCapture()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = DsIndigo),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(40.dp).pressAnimation(PressStyle.SINK).testTag("preg_report_camera_btn")
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            tr(lang, "Scan with camera", "कैमरा से स्कैन", "Scan with camera"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (!openUpgradeIfLocked()) {
                                documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(40.dp).pressAnimation(PressStyle.SINK).testTag("preg_report_pdf_btn")
                    ) {
                        Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            tr(lang, "Upload PDF", "PDF अपलोड करें", "Upload PDF"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (!localLoadError.isNullOrBlank()) {
            Text(localLoadError!!, color = DsCrimson, fontSize = 11.sp)
        }

        // OCR progress / result
        when (ocrUiState) {
            OcrUiState.Idle -> Unit
            OcrUiState.Analyzing -> DsCard(padding = 11.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr(lang, "Reading your report carefully...", "रिपोर्ट ध्यान से पढ़ी जा रही है...", "Report dhyaan se padhi ja rahi hai..."),
                        color = DsInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    SkeletonLine(Modifier.fillMaxWidth(), heightDp = 11)
                    SkeletonLine(Modifier.fillMaxWidth(0.8f), heightDp = 11)
                    SkeletonLine(Modifier.fillMaxWidth(0.55f), heightDp = 11)
                }
            }

            is OcrUiState.Error -> DsCard(padding = 11.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(ocrUiState.message, color = DsCrimson, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onResetOcr) { Text(tr(lang, "Dismiss", "हटाएं", "Dismiss"), fontSize = 11.sp) }
                }
            }

            is OcrUiState.Success -> {
                val a = ocrUiState.analysis
                DsCard(padding = 11.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${a.category}: ${a.title}",
                            color = DsIndigo,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onResetOcr) { Text(tr(lang, "Clear", "साफ़ करें", "Clear"), fontSize = 11.sp) }
                    }
                    if (ocrUiState.silentSave) {
                        Text(
                            text = tr(
                                lang,
                                "Saved in your records. Ask IVF Care AI whenever you want it explained.",
                                "रिपोर्ट सेव हो गई है। जब चाहें IVF Care AI से समझें।",
                                "Report save ho gayi. Jab chaaho IVF Care AI se samjho."
                            ),
                            color = DsMuted,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    } else {
                        val summary = if (lang == AppLang.HI) a.summaryHindi.ifBlank { a.summaryEnglish } else a.summaryEnglish.ifBlank { a.summaryHindi }
                        if (summary.isNotBlank()) {
                            Text(summary, color = DsMuted, fontSize = 11.sp, lineHeight = 14.sp)
                        }
                        if (a.flaggedFindings.isNotBlank()) {
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = tr(lang, "Please check: ${a.flaggedFindings}", "ध्यान दें: ${a.flaggedFindings}", "Dhyan dein: ${a.flaggedFindings}"),
                                color = DsAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Doctor PDF summary
        DsCard(padding = 11.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(DsIndigoLight),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = DsIndigo, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "Doctor PDF summary", "डॉक्टर PDF सारांश", "Doctor PDF summary"),
                        color = DsInk,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(lang, "One PDF of all reports for your doctor", "सारी रिपोर्ट का एक PDF — डॉक्टर के लिए", "Saari reports ka ek PDF — doctor ke liye"),
                        color = DsMuted,
                        fontSize = 11.sp,
                        lineHeight = 12.sp
                    )
                }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(
                    onClick = {
                        if (!planAccess.doctorPdfExport) {
                            onStatusMessage(
                                tr(
                                    lang,
                                    "Doctor PDF export needs a plan with Doctor PDF access. Upgrade to unlock.",
                                    "डॉक्टर PDF एक्सपोर्ट के लिए प्लान अपग्रेड करें।",
                                    "Doctor PDF export ke liye plan upgrade karo."
                                )
                            )
                            onOpenMembershipPayment()
                        } else {
                            val res = DoctorSummaryPdfExporter.exportAndSharePdf(
                                context = context,
                                userProfile = userProfile,
                                journeyProfile = currentJourneyProfile,
                                reports = ivfReports,
                                logs = ivfLogs,
                                reminders = ivfReminders,
                                expenses = ivfExpenses
                            )
                            if (res.isFailure) {
                                onStatusMessage(tr(lang, "Could not create PDF summary", "PDF सारांश नहीं बन सका", "PDF summary ban nahi saka"))
                            }
                        }
                    },
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, DsIndigo.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DsIndigo),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp).pressAnimation(PressStyle.SINK).testTag("preg_report_export_pdf_btn")
                ) {
                    Text(tr(lang, "Export", "एक्सपोर्ट", "Export"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Tabs
        val tabTitles = listOf(
            tr(lang, "Reports", "रिपोर्ट्स", "Reports"),
            tr(lang, "Scans", "स्कैन", "Scans"),
            tr(lang, "Logs", "लॉग्स", "Logs"),
            tr(lang, "Expenses", "खर्च", "Expenses")
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            tabTitles.forEachIndexed { idx, title ->
                val selected = selectedTab == idx
                Surface(
                    onClick = { selectedTab = idx },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) DsIndigo else DsChipBg,
                    border = if (selected) null else BorderStroke(1.dp, DsBorder),
                    modifier = Modifier.weight(1f).testTag("preg_report_tab_$idx")
                ) {
                    Text(
                        text = title,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        color = if (selected) Color.White else DsMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (shownReports.isEmpty()) {
                    DsCard(padding = 13.dp) {
                        Text(
                            text = if (query.isNotBlank()) {
                                tr(lang, "No report matches your search.", "खोज से मेल खाती कोई रिपोर्ट नहीं मिली।", "Search se koi report match nahi hui.")
                            } else {
                                tr(
                                    lang,
                                    "No reports saved yet. Scan or upload your first report above.",
                                    "अभी कोई रिपोर्ट सेव नहीं है। ऊपर से पहली रिपोर्ट स्कैन या अपलोड करें।",
                                    "Abhi koi report save nahi hai. Upar se pehli report scan ya upload karo."
                                )
                            },
                            color = DsMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                } else {
                    shownReports.forEach { report ->
                        val hasFlag = report.flaggedFindings.isNotBlank()
                        val expanded = expandedReportId == report.id
                        DsCard(padding = 11.dp, modifier = Modifier.testTag("preg_report_card_${report.id}")) {
                            Row(verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(DsIndigoLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Description, contentDescription = null, tint = DsIndigo, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(9.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = report.title.ifBlank { report.category },
                                            color = DsInk,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        DsPill(
                                            text = if (hasFlag) tr(lang, "Check", "जांचें", "Check") else tr(lang, "Normal", "सामान्य", "Normal"),
                                            bg = if (hasFlag) DsAmberBg else DsSageBg,
                                            fg = if (hasFlag) DsAmber else DsSage,
                                            fontSize = 11.sp
                                        )
                                    }
                                    val meta = listOfNotNull(
                                        report.category.takeIf { it.isNotBlank() },
                                        report.reportDate.takeIf { it.isNotBlank() }?.let { DateUtilsCompat.formatDisplay(it) },
                                        report.patientName.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            color = DsMuted,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            onClick = { expandedReportId = if (expanded) null else report.id },
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, DsBorder),
                                            modifier = Modifier.testTag("preg_report_read_${report.id}")
                                        ) {
                                            Text(
                                                text = tr(lang, "Read", "पढ़ें", "Read"),
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                color = DsIndigo,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        val speaking = speakingReportId == report.id
                                        Surface(
                                            onClick = { toggleSpeakReport(report) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, DsBorder),
                                            modifier = Modifier.testTag("preg_report_listen_${report.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (speaking) Icons.Outlined.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                                    contentDescription = null,
                                                    tint = DsIndigo,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = if (speaking) tr(lang, "Stop", "रोकें", "Stop") else tr(lang, "Listen", "सुनें", "Listen"),
                                                    color = DsIndigo,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    if (expanded) {
                                        val summary = reportSummaryText(report)
                                        Spacer(Modifier.height(7.dp))
                                        Text(
                                            text = summary.ifBlank { tr(lang, "No summary text saved for this report.", "इस रिपोर्ट का सारांश सेव नहीं है।", "Is report ka summary save nahi hai.") },
                                            color = DsMuted,
                                            fontSize = 11.sp,
                                            lineHeight = 14.5.sp
                                        )
                                        if (hasFlag) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = tr(lang, "Please check: ${report.flaggedFindings}", "ध्यान दें: ${report.flaggedFindings}", "Dhyan dein: ${report.flaggedFindings}"),
                                                color = DsAmber,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = tr(lang, "Ask AI about this report", "AI से पूछें", "AI se poochho"),
                                                color = DsIndigo,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.pressAnimation(PressStyle.SCALE).clickable { onAskAiAboutReport(report) }
                                            )
                                            Spacer(Modifier.width(14.dp))
                                            Text(
                                                text = tr(lang, "Delete", "डिलीट करें", "Delete"),
                                                color = DsCrimson,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.pressAnimation(PressStyle.SCALE).clickable { reportToDelete = report }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // Latest values at a glance
                    DsCard(padding = 12.dp) {
                        Text(
                            text = tr(lang, "Latest values at a glance", "नवीनतम वैल्यू एक नज़र में", "Latest values ek nazar me"),
                            color = DsInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(7.dp))
                        if (latestValues.isEmpty()) {
                            Text(
                                text = tr(
                                    lang,
                                    "Scan a report to see BP, hemoglobin and weight here.",
                                    "रिपोर्ट स्कैन करें — BP, हीमोग्लोबिन और वजन यहां दिखेंगे।",
                                    "Report scan karo — BP, hemoglobin aur weight yahan dikhenge."
                                ),
                                color = DsMuted,
                                fontSize = 11.sp,
                                lineHeight = 13.sp
                            )
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                latestValues.forEach { v ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = DsIvory,
                                        border = BorderStroke(1.dp, DsBorder),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(v.value, color = DsInk, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                            Text(v.label, color = DsMuted, fontSize = 11.sp, maxLines = 1)
                                            Text(
                                                text = v.status,
                                                color = if (v.check) DsAmber else DsSage,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                IvfScansTab(lang = lang, ivfLogs = ivfLogs)
            }

            2 -> {
                if (ivfLogs.isEmpty()) {
                    DsCard(padding = 13.dp) {
                        Text(
                            text = tr(lang, "No logs yet. Add water, kicks or a daily note from Home.", "अभी कोई लॉग नहीं। होम से पानी, किक्स या डेली नोट जोड़ें।", "Abhi koi log nahi. Home se paani, kicks ya daily note add karo."),
                            color = DsMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                } else {
                    ivfLogs.take(30).forEach { log ->
                        DsCard(padding = 11.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(DsBlush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Notes, contentDescription = null, tint = DsRose, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.title.ifBlank { log.logType },
                                        color = DsInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${DateUtilsCompat.formatDisplay(log.dateStr)} · ${log.timeStr}",
                                        color = DsMuted,
                                        fontSize = 11.sp
                                    )
                                    val extra = listOf(log.details, log.metricValue, log.mood).filter { it.isNotBlank() }.joinToString(" · ")
                                    if (extra.isNotBlank()) {
                                        Text(extra, color = DsMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (log.id.isNotBlank()) {
                                    IconButton(
                                        onClick = {
                                            onDeleteLog(log.id, tr(lang, "Log deleted", "लॉग डिलीट हो गया", "Log delete ho gaya"))
                                        },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete log", tint = DsCrimson, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                OutlinedButton(
                    onClick = { showExpenseDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DsIndigo.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DsIndigo),
                    modifier = Modifier.fillMaxWidth().height(40.dp).pressAnimation(PressStyle.SINK).testTag("preg_report_add_expense_btn")
                ) {
                    Text(tr(lang, "+ Add expense", "+ खर्च जोड़ें", "+ Add expense"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (ivfExpenses.isEmpty()) {
                    DsCard(padding = 13.dp) {
                        Text(
                            text = tr(lang, "No expenses added yet.", "अभी कोई खर्चा नहीं जोड़ा गया।", "Abhi koi kharcha add nahi kiya."),
                            color = DsMuted,
                            fontSize = 11.sp
                        )
                    }
                } else {
                    ivfExpenses.forEach { exp ->
                        DsCard(padding = 11.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.title.ifBlank { exp.category }, color = DsInk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${exp.category} · ${DateUtilsCompat.formatDisplay(exp.expenseDate)}",
                                        color = DsMuted,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = "₹${exp.amountInr.toInt()}",
                                    color = DsIndigo,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (exp.id.isNotBlank()) {
                                    IconButton(onClick = { onDeleteExpense(exp.id) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete expense", tint = DsCrimson, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (accessLogs.isEmpty()) {
                    DsCard(padding = 13.dp) {
                        Text(
                            text = tr(lang, "No history yet. Your privacy and record activity will show here.", "अभी कोई इतिहास नहीं। आपकी प्राइवेसी और रिकॉर्ड गतिविधि यहां दिखेगी।", "Abhi koi history nahi. Privacy aur record activity yahan dikhegi."),
                            color = DsMuted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                } else {
                    accessLogs.take(25).forEach { item ->
                        DsCard(padding = 11.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(DsIndigoLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = DsIndigo, modifier = Modifier.size(15.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.action.ifBlank { item.scope },
                                        color = DsInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOf(item.scope, item.timestampStr).filter { it.isNotBlank() }.joinToString(" · "),
                                        color = DsMuted,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }

    // Delete report confirmation
    val toDelete = reportToDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { reportToDelete = null },
            title = { Text(tr(lang, "Delete this report?", "यह रिपोर्ट डिलीट करें?", "Report delete karein?")) },
            text = {
                Text(
                    "“${toDelete.title.ifBlank { toDelete.category }}” " +
                        tr(lang, "will be removed from your records.", "आपके रिकॉर्ड से हटा दी जाएगी।", "aapke records se hata di jayegi.")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteReport(toDelete.id, tr(lang, "Report deleted", "रिपोर्ट डिलीट हो गई", "Report delete ho gayi"))
                        reportToDelete = null
                    }
                ) {
                    Text(tr(lang, "Delete", "डिलीट करें", "Delete"), color = DsCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { reportToDelete = null }) {
                    Text(tr(lang, "Cancel", "रद्द करें", "Cancel"))
                }
            }
        )
    }

    // Add expense dialog
    if (showExpenseDialog) {
        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text(tr(lang, "Add expense", "खर्च जोड़ें", "Add expense")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = expenseTitle,
                        onValueChange = { expenseTitle = it },
                        label = { Text(tr(lang, "Title (e.g. Blood test)", "नाम (जैसे ब्लड टेस्ट)", "Naam (jaise Blood test)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = expenseAmount,
                        onValueChange = { value ->
                            expenseAmount = value.filter { it.isDigit() || it == '.' }.take(8)
                        },
                        label = { Text(tr(lang, "Amount (₹)", "राशि (₹)", "Amount (₹)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = expenseAmount.toDoubleOrNull() ?: 0.0
                        if (expenseTitle.isNotBlank() && amount > 0.0) {
                            onAddExpense(
                                TreatmentExpense(
                                    journeyType = JourneyType.IVF_IUI.code,
                                    category = "CONSULTATION",
                                    title = expenseTitle.trim(),
                                    amountInr = amount,
                                    expenseDate = todayIso
                                ),
                                tr(lang, "Expense added", "खर्च जोड़ा गया", "Expense add ho gaya")
                            )
                            expenseTitle = ""
                            expenseAmount = ""
                            showExpenseDialog = false
                        }
                    },
                    enabled = expenseTitle.isNotBlank() && (expenseAmount.toDoubleOrNull() ?: 0.0) > 0.0,
                    colors = ButtonDefaults.buttonColors(containerColor = DsIndigo)
                ) {
                    Text(tr(lang, "Save", "सेव करें", "Save"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExpenseDialog = false }) {
                    Text(tr(lang, "Cancel", "रद्द करें", "Cancel"))
                }
            }
        )
    }
}

/** Reads simple BP / Hemoglobin / Weight values from the latest saved reports. */
private fun extractLatestValues(reports: List<MedicalReport>, lang: AppLang): List<IvfReportValue> {
    val text = reports.take(3).joinToString("\n") { r ->
        listOf(r.extractedText, r.summaryEnglish, r.summaryHindi).joinToString("\n")
    }
    if (text.isBlank()) return emptyList()
    val values = mutableListOf<IvfReportValue>()

    val bpRegex = Regex("""(?<![\d/])(\d{2,3})\s*/\s*(\d{2,3})(?![\d/])""")
    bpRegex.findAll(text).forEach { m ->
        if (values.none { it.label.startsWith("BP") }) {
            val sys = m.groupValues[1].toIntOrNull() ?: 0
            val dia = m.groupValues[2].toIntOrNull() ?: 0
            if (sys in 80..200 && dia in 50..140) {
                val check = sys >= 140 || dia >= 90
                values.add(
                    IvfReportValue(
                        label = tr(lang, "BP (mm Hg)", "बीपी (mm Hg)", "BP (mm Hg)"),
                        value = "$sys/$dia",
                        status = if (check) tr(lang, "Check", "जांचें", "Check") else tr(lang, "Normal", "सामान्य", "Normal"),
                        check = check
                    )
                )
            }
        }
    }

    val hbRegex = Regex("""(?i)(?:hemoglobin|haemoglobin|hb)\s*[:\-]?\s*(\d{1,2}(?:\.\d+)?)""")
    hbRegex.find(text)?.let { m ->
        val hb = m.groupValues[1].toDoubleOrNull()
        if (hb != null && hb in 3.0..20.0) {
            val check = hb < 11.0 || hb > 16.0
            values.add(
                IvfReportValue(
                    label = tr(lang, "Hemoglobin", "हीमोग्लोबिन", "Hemoglobin"),
                    value = m.groupValues[1],
                    status = when {
                        hb < 11.0 -> tr(lang, "Low", "कम", "Kam")
                        check -> tr(lang, "Check", "जांचें", "Check")
                        else -> tr(lang, "Normal", "सामान्य", "Normal")
                    },
                    check = check
                )
            )
        }
    }

    val weightRegex = Regex("""(?i)(?:weight|wt)\b[^\d]{0,20}(\d{2,3}(?:\.\d+)?)\s*kg""")
    weightRegex.find(text)?.let { m ->
        values.add(
            IvfReportValue(
                label = tr(lang, "Weight", "वजन", "Weight"),
                value = "${m.groupValues[1]} kg",
                status = tr(lang, "On track", "ठीक है", "On track"),
                check = false
            )
        )
    }

    return values.take(3)
}

@Composable
private fun IvfScansTab(lang: AppLang, ivfLogs: List<DailyLog>) {
    val scans = remember(ivfLogs) {
        ivfLogs.filter {
            it.logType.equals("SCAN_FOLLICLE", ignoreCase = true) ||
                it.logType.equals("HORMONE", ignoreCase = true) ||
                it.logType.equals("BETA_HCG", ignoreCase = true) ||
                it.logType.equals("SCAN", ignoreCase = true)
        }.sortedByDescending { it.dateStr + it.timeStr }
    }
    if (scans.isEmpty()) {
        DsCard(padding = 13.dp) {
            Text(
                text = tr(
                    lang,
                    "No scan or hormone entries yet. Add follicle scan, AMH or Beta-hCG values from Home.",
                    "अभी कोई स्कैन या हार्मोन एंट्री नहीं। होम से फॉलिकल स्कैन, AMH या बीटा-hCG दर्ज करें।",
                    "Abhi koi scan ya hormone entry nahi. Home se follicle scan, AMH ya Beta-hCG add karo."
                ),
                color = DsMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    } else {
        scans.take(20).forEach { log ->
            DsCard(padding = 11.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(DsIndigoLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = null, tint = DsIndigo, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = log.title.ifBlank { log.logType },
                            color = DsInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${DateUtilsCompat.formatDisplay(log.dateStr)} · ${log.timeStr}",
                            color = DsMuted,
                            fontSize = 11.sp
                        )
                        val extra = listOf(log.metricValue, log.details).filter { it.isNotBlank() }.joinToString(" · ")
                        if (extra.isNotBlank()) {
                            Text(extra, color = DsMuted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
