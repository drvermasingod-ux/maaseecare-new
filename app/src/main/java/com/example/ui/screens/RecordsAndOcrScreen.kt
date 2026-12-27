package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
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
import java.io.File
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.DoctorSummaryPdfExporter
import com.example.core.tr
import com.example.data.model.AccessLog
import com.example.data.model.AdminFeatureControls
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PlanAccessSpec
import com.example.data.model.ReceiptExpenseSuggestion
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.example.ui.components.BrandGradientHeader
import com.example.ui.components.CareSectionCard
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import com.example.ui.viewmodel.OcrUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RecordsAndOcrScreen(
    lang: AppLang,
    userProfile: UserProfile,
    activeJourney: JourneyType,
    currentJourneyProfile: JourneyProfile?,
    journeyProfiles: List<JourneyProfile>,
    reports: List<MedicalReport>,
    logs: List<DailyLog>,
    reminders: List<CareReminder>,
    expenses: List<TreatmentExpense>,
    accessLogs: List<AccessLog>,
    ocrUiState: OcrUiState,
    featureControls: AdminFeatureControls,
    planAccess: PlanAccessSpec = PlanAccessSpec(),
    journeyOcrEnabled: Boolean = true,
    onOpenMembershipPayment: () -> Unit = {},
    autoLaunchCameraToken: Int = 0,
    reportTranslations: Map<String, String> = emptyMap(),
    translatingReportKey: String? = null,
    onTranslateReport: (MedicalReport, AppLang) -> Unit = { _, _ -> },
    onAnalyzeReport: (bitmaps: List<Bitmap>, rawText: String, sourceLabel: String, silentSave: Boolean) -> Unit,
    onAskAiAboutReport: (MedicalReport) -> Unit = {},
    onAddExpense: (TreatmentExpense, String) -> Unit = { _, _ -> },
    onDeleteReport: (String, String) -> Unit = { _, _ -> },
    onDeleteLog: (String, String) -> Unit = { _, _ -> },
    onDeleteExpense: (String) -> Unit = {},
    onResetOcr: () -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Reports & OCR, 1 = Daily & Weekly Logs, 2 = Expenses, 3 = History & Audit
    var pastedReportText by remember { mutableStateOf("") }
    var selectedSourceName by remember { mutableStateOf("") }
    var localLoadError by remember { mutableStateOf<String?>(null) }
    var journeyFilter by remember { mutableStateOf("ALL") }
    var silentSaveMode by remember { mutableStateOf(false) }
    var pendingCaptureUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var lastHandledCameraToken by remember { mutableIntStateOf(0) }
    var reportReadLang by remember(lang, userProfile.voiceLanguage) {
        mutableStateOf(AppLang.fromCode(userProfile.voiceLanguage.ifBlank { lang.code }))
    }
    var speakingReportId by remember { mutableStateOf<String?>(null) }
    var pendingBillExpense by remember { mutableStateOf<ReceiptExpenseSuggestion?>(null) }
    var reportToDelete by remember { mutableStateOf<MedicalReport?>(null) }

    var ttsReady by remember { mutableStateOf(false) }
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

    fun speakReportContent(reportId: String, text: String, speakLang: AppLang) {
        if (!ttsReady || text.isBlank()) return
        if (speakingReportId == reportId) {
            tts.stop()
            speakingReportId = null
            return
        }
        tts.language = Locale.forLanguageTag(speakLang.ttsTag)
        tts.setSpeechRate(userProfile.voiceSpeed.toFloat().coerceIn(0.6f, 1.6f))
        speakingReportId = reportId
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "report_tts_$reportId")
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
                    val label = "Camera Report (${DateUtilsCompat.todayIso()})"
                    selectedSourceName = label
                    onAnalyzeReport(listOf(bitmap), pastedReportText, label, silentSaveMode || autoLaunchCameraToken > 0)
                } else {
                    localLoadError = tr(lang, "Unable to read captured photo.", "खींची गई फोटो पढ़ी नहीं जा सकी।")
                }
            }
        }
    }

    val launchCameraCapture = {
        try {
            val capturesDir = File(context.cacheDir, "captures").apply { mkdirs() }
            val photoFile = File(capturesDir, "report_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            pendingCaptureUriStr = uri.toString()
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            localLoadError = tr(lang, "Camera unavailable on this device.", "इस डिवाइस पर कैमरा उपलब्ध नहीं है।")
        }
    }

    val canRunOcr = featureControls.ocrReportsEnabled && journeyOcrEnabled && planAccess.ocrReports
    LaunchedEffect(autoLaunchCameraToken, canRunOcr) {
        if (autoLaunchCameraToken > lastHandledCameraToken && canRunOcr) {
            lastHandledCameraToken = autoLaunchCameraToken
            selectedTab = 0
            silentSaveMode = true
            launchCameraCapture()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            localLoadError = null
            scope.launch {
                val bitmap = loadScaledBitmapFromUri(context, uri)
                if (bitmap != null) {
                    val label = "Photo Report (${DateUtilsCompat.todayIso()})"
                    selectedSourceName = label
                    onAnalyzeReport(listOf(bitmap), pastedReportText, label, silentSaveMode)
                } else {
                    localLoadError = tr(lang, "Unable to decode selected image.", "चयनित तस्वीर लोड नहीं हो सकी।")
                }
            }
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
                        "PDF Report (${bitmaps.size} page(s), ${DateUtilsCompat.todayIso()})"
                    } else {
                        "Document (${DateUtilsCompat.todayIso()})"
                    }
                    selectedSourceName = label
                    onAnalyzeReport(bitmaps, pastedReportText, label, silentSaveMode)
                } else {
                    localLoadError = tr(
                        lang,
                        "Could not read selected file. Try choosing an image or pasting text.",
                        "चयनित फ़ाइल पढ़ी नहीं जा सकी। कृपया तस्वीर चुनें या टेक्स्ट पेस्ट करें।"
                    )
                }
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        BrandGradientHeader(
            title = tr(lang, "My Health Records & Report OCR", "मेरे स्वास्थ्य रिकॉर्ड और रिपोर्ट OCR"),
            subtitle = tr(
                lang,
                "Multi-page PDF & photo OCR, plus one-tap printable Doctor Visit Summary PDF.",
                "मल्टी-पेज PDF और फोटो OCR, साथ ही डॉक्टर को दिखाने के लिए Printable PDF रिपोर्ट।"
            ),
            badgeText = activeJourney.label(lang)
        )

        // One-tap Doctor Visit Summary PDF Export
        Button(
            onClick = {
                if (!planAccess.doctorPdfExport) {
                    onStatusMessage(
                        tr(
                            lang,
                            "Doctor Visit PDF export requires a plan with Doctor PDF access. Upgrade to unlock.",
                            "डॉक्टर विज़िट PDF एक्सपोर्ट आपके वर्तमान प्लान में शामिल नहीं है। कृपया प्लान अपग्रेड करें।"
                        )
                    )
                    onOpenMembershipPayment()
                } else {
                    val res = DoctorSummaryPdfExporter.exportAndSharePdf(
                        context = context,
                        userProfile = userProfile,
                        journeyProfile = currentJourneyProfile,
                        reports = reports,
                        logs = logs,
                        reminders = reminders,
                        expenses = expenses
                    )
                    if (res.isFailure) {
                        onStatusMessage(tr(lang, "Could not create PDF summary", "PDF सारांश बन नहीं सका"))
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (planAccess.doctorPdfExport) WellnessSage else BrandRose
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("export_doctor_pdf_btn")
        ) {
            Icon(Icons.Filled.Share, contentDescription = "Export Doctor PDF", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (planAccess.doctorPdfExport) {
                    tr(lang, "Export Doctor Visit Summary PDF", "डॉक्टर विज़िट सारांश PDF निर्यात करें")
                } else {
                    tr(lang, "Doctor Visit PDF Locked (Upgrade Plan)", "डॉक्टर PDF लॉक है (प्लान अपग्रेड करें)")
                }
            )
        }

        TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(tr(lang, "Reports", "रिपोर्ट्स")) },
                modifier = Modifier.testTag("records_tab_reports")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(tr(lang, "Logs", "लॉग्स")) },
                modifier = Modifier.testTag("records_tab_logs")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(tr(lang, "Expenses", "खर्च")) },
                modifier = Modifier.testTag("records_tab_expenses")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text(tr(lang, "History", "इतिहास")) },
                modifier = Modifier.testTag("records_tab_history")
            )
        }

        when (selectedTab) {
            0 -> {
                if (!featureControls.ocrReportsEnabled || !journeyOcrEnabled) {
                    MedicalSafetyBanner(
                        lang = lang,
                        customText = tr(
                            lang,
                            "Report OCR is currently paused by Admin Controls.",
                            "एडमिन कंट्रोल द्वारा रिपोर्ट OCR अभी रोका गया है।"
                        )
                    )
                } else if (!planAccess.ocrReports) {
                    CareSectionCard(
                        title = tr(lang, "OCR Locked on Current Plan", "वर्तमान प्लान में OCR लॉक है"),
                        icon = Icons.Filled.DocumentScanner
                    ) {
                        Text(
                            text = tr(
                                lang,
                                "Your active membership plan does not include Report OCR. Upgrade to an OCR-enabled plan to scan lab & ultrasound reports.",
                                "आपके वर्तमान प्लान में रिपोर्ट OCR शामिल नहीं है। लैब व अल्ट्रासाउंड रिपोर्ट स्कैन करने के लिए प्लान अपग्रेड करें।"
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onOpenMembershipPayment,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Text(tr(lang, "Upgrade Plan for OCR", "OCR के लिए प्लान अपग्रेड करें"))
                        }
                    }
                } else {
                    CareSectionCard(
                        title = tr(lang, "Upload & Analyze Medical Report", "मेडिकल रिपोर्ट अपलोड और विश्लेषण"),
                        icon = Icons.Filled.DocumentScanner
                    ) {
                        Text(
                            text = tr(
                                lang,
                                "Select a photo or multi-page PDF (up to 4 pages read automatically), or paste report text below.",
                                "रिपोर्ट की फोटो या मल्टी-पेज PDF (4 पेज तक) चुनें, या नीचे टेक्स्ट पेस्ट करें।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        FilterChip(
                            selected = silentSaveMode,
                            onClick = { silentSaveMode = !silentSaveMode },
                            label = {
                                Text(
                                    tr(
                                        lang,
                                        if (silentSaveMode) "Silent Save: ON (Ask AI later)" else "Silent Save: OFF (Show summary now)",
                                        if (silentSaveMode) "साइलेंट सेव: चालू (पूछने पर AI बताएगा)" else "साइलेंट सेव: बंद (अभी सारांश दिखाएं)"
                                    )
                                )
                            }
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { launchCameraCapture() },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("ocr_camera_capture_button")
                            ) {
                                Icon(Icons.Filled.CameraAlt, contentDescription = "Capture report with camera", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "Camera", "कैमरा"), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("ocr_pick_image_button")
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = "Pick report image", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "Photo", "फोटो"), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    documentPickerLauncher.launch(arrayOf("application/pdf", "image/*"))
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("ocr_pick_pdf_button")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = "Pick PDF report", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "PDF", "PDF"), maxLines = 1)
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = pastedReportText,
                            onValueChange = { pastedReportText = it },
                            label = { Text(tr(lang, "Or paste/type lab values or report notes", "या रिपोर्ट टेक्स्ट यहाँ लिखें / पेस्ट करें")) },
                            minLines = 2,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ocr_manual_text_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onAnalyzeReport(emptyList(), pastedReportText, "Manual Entry (${DateUtilsCompat.todayIso()})", silentSaveMode)
                            },
                            enabled = pastedReportText.isNotBlank() && ocrUiState !is OcrUiState.Analyzing,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ocr_analyze_text_button")
                        ) {
                            Text(tr(lang, "Extract & Save Report Text", "रिपोर्ट टेक्स्ट समझें और सेव करें"))
                        }

                        if (!localLoadError.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = localLoadError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        when (ocrUiState) {
                            OcrUiState.Idle -> Unit
                            OcrUiState.Analyzing -> {
                                Spacer(Modifier.height(12.dp))
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = tr(lang, "Reading report carefully ($selectedSourceName)...", "रिपोर्ट ध्यान से पढ़ी जा रही है..."),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            is OcrUiState.Error -> {
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(12.dp)
                                    ) {
                                        Text(
                                            text = ocrUiState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = onResetOcr) { Text(tr(lang, "Dismiss", "हटाएं")) }
                                    }
                                }
                            }
                            is OcrUiState.Success -> {
                                val a = ocrUiState.analysis
                                Spacer(Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "${a.category}: ${a.title}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            TextButton(onClick = onResetOcr) { Text(tr(lang, "Clear", "साफ़ करें")) }
                                        }
                                        val metaLine = listOfNotNull(
                                            a.patientName.takeIf { it.isNotBlank() }?.let { tr(lang, "Name: $it", "नाम: $it") },
                                            a.husbandName.takeIf { it.isNotBlank() }?.let { tr(lang, "Husband: $it", "पति: $it") },
                                            a.reportDate.takeIf { it.isNotBlank() }?.let { tr(lang, "Date: $it", "दिनांक: $it") }
                                        ).joinToString(" • ")
                                        if (metaLine.isNotBlank()) {
                                            Text(text = metaLine, style = MaterialTheme.typography.labelSmall)
                                        }
                                        if (ocrUiState.silentSave) {
                                            Text(
                                                text = tr(
                                                    lang,
                                                    "Saved quietly in Hindi & English. Ask AI Baby Voice whenever you want me to explain this report!",
                                                    "यह रिपोर्ट हिंदी व अंग्रेज़ी में सुरक्षित सेव हो गई है। जब आप पूछेंगी, तब AI बेबी वॉयस इसे विस्तार से समझाएगा!"
                                                ),
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        } else {
                                            Text(
                                                text = if (lang == AppLang.HI) a.summaryHindi else a.summaryEnglish,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            if (a.flaggedFindings.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = WarmAmberLight,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.Top) {
                                                        Icon(Icons.Filled.Warning, contentDescription = "Flagged findings", tint = WarmAmber, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = tr(lang, "Flagged values: ${a.flaggedFindings}", "ध्यान देने योग्य मान: ${a.flaggedFindings}"),
                                                            style = MaterialTheme.typography.bodySmall
                                                        )
                                                    }
                                                }
                                            }
                                            if (a.uncertainFields.isNotBlank()) {
                                                Text(
                                                    text = tr(lang, "Uncertain / verify with original: ${a.uncertainFields}", "अस्पष्ट / मूल रिपोर्ट से मिलाएं: ${a.uncertainFields}"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        val liveBillSuggestion = remember(a) {
                                            FertilityAndTreatmentCatalog.extractReceiptExpenseSuggestion(
                                                title = a.title,
                                                category = a.category,
                                                reportDate = a.reportDate,
                                                extractedText = a.extractedText,
                                                summaryEnglish = a.summaryEnglish
                                            )
                                        }
                                        if (liveBillSuggestion != null) {
                                            OutlinedButton(
                                                onClick = { pendingBillExpense = liveBillSuggestion },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ocr_add_bill_expense_btn")
                                            ) {
                                                Text(
                                                    tr(
                                                        lang,
                                                        "Add Scanned Bill to Expenses (₹${liveBillSuggestion.amountInr.toInt()})",
                                                        "स्कैन बिल खर्च में जोड़ें (₹${liveBillSuggestion.amountInr.toInt()})"
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Language selector right inside Reports section so client reads or listens in their own language
                CareSectionCard(
                    title = tr(
                        lang,
                        "Read or Listen in Your Language",
                        "रिपोर्ट अपनी भाषा में पढ़ें या बेबी से सुनें",
                        "Report apni bhasha mein padhein ya sunein",
                        "रिपोर्ट तुमच्या भाषेत वाचा किंवा ऐका",
                        "রিপোর্ট আপনার ভাষায় পড়ুন বা শুনুন",
                        "உங்கள் மொழியில் அறிக்கையைப் படிக்கவும் / கேட்கவும்"
                    ),
                    icon = Icons.Filled.Translate
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        AppLang.entries.forEach { option ->
                            FilterChip(
                                selected = reportReadLang == option,
                                onClick = { reportReadLang = option },
                                label = { Text(option.nativeName) },
                                modifier = Modifier.testTag("report_lang_${option.code}")
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    // Filter Chips for Saved Reports
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = journeyFilter == "ALL",
                            onClick = { journeyFilter = "ALL" },
                            label = { Text(tr(lang, "All Reports (${reports.size})", "सभी रिपोर्ट्स (${reports.size})", "All (${reports.size})")) }
                        )
                        FilterChip(
                            selected = journeyFilter == activeJourney.code,
                            onClick = { journeyFilter = activeJourney.code },
                            label = { Text(activeJourney.label(lang)) }
                        )
                    }
                }

                val shownReports = remember(reports, journeyFilter) {
                    if (journeyFilter == "ALL") reports
                    else reports.filter { it.journeyType == journeyFilter }
                }

                if (shownReports.isEmpty()) {
                    CareSectionCard(title = tr(lang, "Saved Medical Reports", "सेव की गई मेडिकल रिपोर्ट्स")) {
                        Text(
                            text = tr(
                                lang,
                                "No medical reports saved yet. Upload a lab report or ultrasound scan above to build your permanent timeline.",
                                "अभी कोई मेडिकल रिपोर्ट सेव नहीं है। अपनी स्थायी टाइमलाइन बनाने के लिए ऊपर रिपोर्ट अपलोड करें।",
                                "Abhi koi medical report save nahi hai. Upar se upload ya camera capture karein."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    shownReports.forEach { report ->
                        var showFullExtracted by remember(report.id) { mutableStateOf(false) }
                        val transKey = "${report.id}_${reportReadLang.code}"
                        val isTranslating = translatingReportKey == transKey
                        val cachedTranslation = reportTranslations[transKey]
                        val displaySummary = when {
                            !cachedTranslation.isNullOrBlank() -> cachedTranslation
                            reportReadLang == AppLang.HI -> report.summaryHindi.ifBlank { report.summaryEnglish }
                            reportReadLang == AppLang.EN -> report.summaryEnglish.ifBlank { report.summaryHindi }
                            else -> ""
                        }
                        val isSpeakingThis = speakingReportId == report.id

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(report.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = report.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (report.id.isNotBlank()) {
                                        IconButton(
                                            onClick = { reportToDelete = report },
                                            modifier = Modifier.size(48.dp).testTag("delete_report_${report.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete report ${report.title}",
                                                tint = AlertCrimson,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${JourneyType.fromCode(report.journeyType).label(lang)} • ${DateUtilsCompat.formatDisplay(report.reportDate)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (report.patientName.isNotBlank() || report.husbandName.isNotBlank()) {
                                    Text(
                                        text = listOfNotNull(
                                            report.patientName.takeIf { it.isNotBlank() }?.let { tr(lang, "Patient: $it", "नाम: $it") },
                                            report.husbandName.takeIf { it.isNotBlank() }?.let { tr(lang, "Husband: $it", "पति: $it") }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrandIndigo
                                    )
                                }

                                // Summary in user's chosen language (direct readout inside Reports section)
                                if (displaySummary.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = displaySummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onTranslateReport(report, reportReadLang) },
                                        enabled = !isTranslating,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("explain_report_lang_${report.id}")
                                    ) {
                                        if (isTranslating) {
                                            Text(tr(lang, "Preparing explanation in ${reportReadLang.nativeName}...", "${reportReadLang.nativeName} में तैयार हो रहा है..."))
                                        } else {
                                            Icon(Icons.Filled.Translate, contentDescription = "Explain in ${reportReadLang.nativeName}", modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                tr(
                                                    lang,
                                                    "Explain Report in ${reportReadLang.nativeName}",
                                                    "${reportReadLang.nativeName} में रिपोर्ट समझाएं",
                                                    "${reportReadLang.nativeName} mein report samjhein"
                                                )
                                            )
                                        }
                                    }
                                }

                                if (report.flaggedFindings.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = WarmAmberLight, modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = tr(lang, "Highlighted: ${report.flaggedFindings}", "मुख्य बिंदु: ${report.flaggedFindings}"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = WarmAmber,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }

                                if (report.extractedText.isNotBlank()) {
                                    TextButton(
                                        onClick = { showFullExtracted = !showFullExtracted },
                                        modifier = Modifier.align(Alignment.Start)
                                    ) {
                                        Text(
                                            if (showFullExtracted) tr(lang, "Hide Exact Printed Report Text", "रिपोर्ट का मूल टेक्स्ट छिपाएं")
                                            else tr(lang, "Read What Is Written Inside Report", "रिपोर्ट में क्या-क्या लिखा है (पूरा पढ़ें)")
                                        )
                                    }
                                    if (showFullExtracted) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = report.extractedText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }

                                // 1-Tap Listen right here with Baby TTS OR Ask AI Q&A
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            if (displaySummary.isBlank()) {
                                                onTranslateReport(report, reportReadLang)
                                            }
                                            val chosen = when {
                                                displaySummary.isNotBlank() -> displaySummary
                                                reportReadLang == AppLang.HI && report.summaryHindi.isNotBlank() -> report.summaryHindi
                                                else -> report.summaryEnglish
                                            }
                                            val effectiveSpeakLang = when {
                                                displaySummary.isNotBlank() -> reportReadLang
                                                reportReadLang == AppLang.HI && report.summaryHindi.isNotBlank() -> AppLang.HI
                                                else -> AppLang.EN
                                            }
                                            val bodyToSpeak = buildString {
                                                append("${report.title}. ")
                                                if (report.patientName.isNotBlank()) append("Patient ${report.patientName}. ")
                                                if (report.husbandName.isNotBlank()) append("Husband ${report.husbandName}. ")
                                                if (report.reportDate.isNotBlank()) append("Date ${report.reportDate}. ")
                                                if (chosen.isNotBlank()) append(chosen)
                                                else append(report.extractedText.take(400))
                                            }
                                            speakReportContent(report.id, bodyToSpeak, effectiveSpeakLang)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = if (isSpeakingThis) BrandIndigo else BrandRose),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("listen_report_btn_${report.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeakingThis) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Baby Read Report Aloud",
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (isSpeakingThis) {
                                                tr(lang, "Stop Reading", "पढ़ना रोकें", "Rokein", "थांबवा", "থামান", "நிறுத்து")
                                            } else {
                                                tr(lang, "Baby Read Aloud", "बेबी पढ़कर सुनाए", "Baby sunaye", "बाळ वाचून दाखवेल", "বেবি পড়ে শোনাক", "குழந்தை படித்துக் காட்ட")
                                            }
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onAskAiAboutReport(report) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = "Ask AI about this report", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr(lang, "Ask AI", "AI से पूछें", "AI se poochhein", "AI ला विचारा", "AI-কে জিজ্ঞাসা", "AI-யிடம் கேள்"))
                                    }
                                }
                                val savedBillSuggestion = remember(report) {
                                    FertilityAndTreatmentCatalog.extractReceiptExpenseSuggestion(
                                        title = report.title,
                                        category = report.category,
                                        reportDate = report.reportDate,
                                        extractedText = report.extractedText,
                                        summaryEnglish = report.summaryEnglish
                                    )
                                }
                                if (savedBillSuggestion != null) {
                                    OutlinedButton(
                                        onClick = { pendingBillExpense = savedBillSuggestion },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("report_add_expense_${report.id}")
                                    ) {
                                        Text(
                                            tr(
                                                lang,
                                                "Add Scanned Bill to Expenses (₹${savedBillSuggestion.amountInr.toInt()})",
                                                "बिल खर्च में जोड़ें (₹${savedBillSuggestion.amountInr.toInt()})"
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val shownLogs = remember(logs, journeyFilter) {
                    if (journeyFilter == "ALL") logs else logs.filter { it.journeyType == journeyFilter }
                }
                CareSectionCard(
                    title = tr(lang, "Daily & Weekly Health Summary", "दैनिक व साप्ताहिक स्वास्थ्य सारांश"),
                    icon = Icons.Filled.Assessment
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = journeyFilter == "ALL",
                            onClick = { journeyFilter = "ALL" },
                            label = { Text(tr(lang, "All (${logs.size})", "सभी (${logs.size})")) }
                        )
                        FilterChip(
                            selected = journeyFilter == activeJourney.code,
                            onClick = { journeyFilter = activeJourney.code },
                            label = { Text(activeJourney.label(lang), maxLines = 1) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    val byType = remember(shownLogs) { shownLogs.groupBy { it.logType } }
                    Text(
                        text = tr(
                            lang,
                            "Showing ${shownLogs.size} entries across ${byType.size} categories.",
                            "दर्ज रिकॉर्ड: ${shownLogs.size} (${byType.size} श्रेणियाँ)।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                    if (shownLogs.isEmpty()) {
                        Text(
                            tr(lang, "No daily logs recorded yet.", "अभी कोई दैनिक लॉग दर्ज नहीं है।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        shownLogs.take(30).forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${item.logType} • ${item.title}", style = MaterialTheme.typography.labelLarge)
                                        Text("${DateUtilsCompat.formatDisplay(item.dateStr)} ${item.timeStr}", style = MaterialTheme.typography.labelSmall)
                                        if (item.metricValue.isNotBlank()) {
                                            Text(item.metricValue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (item.details.isNotBlank()) {
                                            Text(item.details, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (item.id.isNotBlank()) {
                                        IconButton(
                                            onClick = { onDeleteLog(item.id, tr(lang, "Log entry deleted", "लॉग हटाया गया")) },
                                            modifier = Modifier.size(48.dp).testTag("records_del_log_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete log ${item.title}",
                                                tint = AlertCrimson,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val shownExpenses = remember(expenses, journeyFilter) {
                    if (journeyFilter == "ALL") expenses else expenses.filter { it.journeyType == journeyFilter }
                }
                val totalInr = remember(shownExpenses) { shownExpenses.sumOf { it.amountInr } }
                CareSectionCard(
                    title = tr(lang, "Treatment & Medical Expenses", "उपचार और मेडिकल खर्च"),
                    icon = Icons.Filled.Assessment
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(
                            selected = journeyFilter == "ALL",
                            onClick = { journeyFilter = "ALL" },
                            label = { Text(tr(lang, "All (${expenses.size})", "सभी (${expenses.size})")) }
                        )
                        FilterChip(
                            selected = journeyFilter == activeJourney.code,
                            onClick = { journeyFilter = activeJourney.code },
                            label = { Text(activeJourney.label(lang), maxLines = 1) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr(lang, "Total Recorded: ₹${totalInr.toInt()}", "कुल दर्ज खर्च: ₹${totalInr.toInt()}"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = WellnessSage
                    )
                    Spacer(Modifier.height(8.dp))
                    if (shownExpenses.isEmpty()) {
                        Text(
                            tr(lang, "No expenses added yet. Log clinic, medicine, or lab costs from your care dashboard or scanned bills.", "अभी कोई खर्च दर्ज नहीं है।"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        shownExpenses.forEach { exp ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.title, style = MaterialTheme.typography.labelLarge)
                                    Text("${exp.category} • ${DateUtilsCompat.formatDisplay(exp.expenseDate)}", style = MaterialTheme.typography.labelSmall)
                                }
                                Text("₹${exp.amountInr.toInt()}", style = MaterialTheme.typography.titleSmall)
                                if (exp.id.isNotBlank()) {
                                    IconButton(
                                        onClick = { onDeleteExpense(exp.id) },
                                        modifier = Modifier.size(48.dp).testTag("records_del_exp_${exp.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete expense ${exp.title}",
                                            tint = AlertCrimson,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                CareSectionCard(
                    title = tr(lang, "Preserved Journey History", "सुरक्षित पुरानी यात्रा इतिहास"),
                    icon = Icons.Filled.History
                ) {
                    if (journeyProfiles.isEmpty()) {
                        Text(
                            tr(lang, "Journey profiles appear here as you progress.", "आपकी यात्रा के चरण यहाँ सुरक्षित रहेंगे।"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        journeyProfiles.forEach { jp ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(JourneyType.fromCode(jp.journeyType).label(lang), style = MaterialTheme.typography.titleSmall)
                                        Text(jp.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (jp.lmpDate.isNotBlank()) {
                                        Text("LMP: ${DateUtilsCompat.formatDisplay(jp.lmpDate)} • EDD: ${DateUtilsCompat.formatDisplay(jp.eddDate)}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (jp.deliveryDate.isNotBlank()) {
                                        Text("Delivery: ${DateUtilsCompat.formatDisplay(jp.deliveryDate)} (${jp.deliveryType})", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (jp.doctorName.isNotBlank() || jp.hospitalName.isNotBlank()) {
                                        Text("${jp.doctorName} ${jp.hospitalName}".trim(), style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                CareSectionCard(
                    title = tr(lang, "Privacy & Access Audit Log", "गोपनीयता और एक्सेस ऑडिट लॉग"),
                    icon = Icons.Filled.Security
                ) {
                    if (accessLogs.isEmpty()) {
                        Text(
                            tr(lang, "Consent updates and transition events are logged here.", "सहमति और यात्रा बदलाव यहाँ दर्ज होंगे।"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        accessLogs.take(15).forEach { log ->
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                Text("• ${log.action}", style = MaterialTheme.typography.bodySmall)
                                Text("${log.actorRole} • ${log.timestampStr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        MedicalSafetyBanner(lang = lang)
    }

    if (pendingBillExpense != null) {
        val suggestion = pendingBillExpense!!
        var titleInput by remember(suggestion) { mutableStateOf(suggestion.suggestedTitle) }
        var categoryInput by remember(suggestion) { mutableStateOf(suggestion.category) }
        var amountInput by remember(suggestion) { mutableStateOf(suggestion.amountInr.toInt().toString()) }
        var dateInput by remember(suggestion) { mutableStateOf(suggestion.dateIso) }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingBillExpense = null },
            title = { Text(tr(lang, "Confirm Scanned Bill Expense", "स्कैन किए बिल का खर्च सेव करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("MEDICINES", "TESTS", "PROCEDURE", "CONSULTATION").forEach { cat ->
                            FilterChip(
                                selected = categoryInput == cat,
                                onClick = { categoryInput = cat },
                                label = { Text(cat.take(6)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(tr(lang, "Bill Description", "बिल विवरण")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Amount (₹ INR)", "राशि (₹)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "दिनांक"),
                        lang = lang,
                        testTag = "ocr_bill_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val amt = amountInput.toDoubleOrNull() ?: 0.0
                val validBill = titleInput.isNotBlank() && amt > 0.0 && DateUtilsCompat.parseIso(dateInput.trim()) != null
                Button(
                    enabled = validBill,
                    onClick = {
                        onAddExpense(
                            TreatmentExpense(
                                journeyType = activeJourney.code,
                                category = categoryInput,
                                title = titleInput.trim(),
                                amountInr = amt,
                                expenseDate = dateInput.trim()
                            ),
                            tr(lang, "Scanned bill added to expenses (₹${amt.toInt()})", "बिल खर्च में जुड़ गया (₹${amt.toInt()})")
                        )
                        pendingBillExpense = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage)
                ) {
                    Text(tr(lang, "Save Expense", "खर्च सेव करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBillExpense = null }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }

    if (reportToDelete != null) {
        val target = reportToDelete!!
        AlertDialog(
            onDismissRequest = { reportToDelete = null },
            title = { Text(tr(lang, "Delete Saved Report?", "रिपोर्ट हटाएं?")) },
            text = {
                Text(
                    tr(
                        lang,
                        "Remove '${target.title}' permanently from your health records?",
                        "क्या आप '${target.title}' को रिकॉर्ड से स्थायी रूप से हटाना चाहती हैं?"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteReport(target.id, tr(lang, "Report deleted", "रिपोर्ट हटाई गई"))
                        reportToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson)
                ) {
                    Text(tr(lang, "Delete", "हटाएं"), color = androidx.compose.ui.graphics.Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { reportToDelete = null }) {
                    Text(tr(lang, "Cancel", "रद्द"))
                }
            }
        )
    }
}

internal suspend fun loadScaledBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (maxDim / sampleSize > 1600) sampleSize *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (_: Exception) {
        null
    }
}

internal suspend fun renderPdfPages(context: Context, uri: Uri, maxPages: Int = 4): List<Bitmap> = withContext(Dispatchers.IO) {
    val result = mutableListOf<Bitmap>()
    try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val count = renderer.pageCount.coerceAtMost(maxPages)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val targetWidth = 1200
                        val ratio = targetWidth.toFloat() / page.width.coerceAtLeast(1)
                        val targetHeight = (page.height * ratio).toInt().coerceAtLeast(100)
                        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(bitmap)
                    }
                }
            }
        }
    } catch (_: Exception) {
        // Return whatever pages succeeded
    }
    result
}
