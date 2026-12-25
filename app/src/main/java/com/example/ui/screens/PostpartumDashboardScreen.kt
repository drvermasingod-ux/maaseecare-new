package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLang
import com.example.core.DoctorSummaryPdfExporter
import com.example.core.tr
import com.example.data.model.AdminFeatureControls
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PostpartumCatalog
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.example.ui.components.AlexaBabyVoiceOrb
import com.example.ui.components.BabyLullabySoundPlayerCard
import com.example.ui.components.BabyMilestonesAndPlayCard
import com.example.ui.components.CareSectionCard
import com.example.ui.components.CaregiverShiftHandoffCard
import com.example.ui.components.DeliveryRecoveryRoadmapCard
import com.example.ui.components.DoctorVisitQuestionPrepCard
import com.example.ui.components.EditPostpartumProfileDialog
import com.example.ui.components.GrowthTrendChartCard
import com.example.ui.components.HydrationGoalCard
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.JourneyAssistantStatusBanner
import com.example.ui.components.LiveBreastfeedingTimerCard
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.components.MotherDailyChecklistCard
import com.example.ui.components.NewbornSafetyWatchCard
import com.example.ui.components.PostnatalCheckupAndCycleCard
import com.example.ui.components.PostpartumCaregiverConsentCard
import com.example.ui.components.PostpartumCryLogDialog
import com.example.ui.components.PostpartumEmotionalCheckInCard
import com.example.ui.components.PostpartumExpensesCard
import com.example.ui.components.PostpartumGlanceTile
import com.example.ui.components.PostpartumHomeReportAndTtsCard
import com.example.ui.components.PostpartumJaapaDietCard
import com.example.ui.components.PostpartumQuickAlarmDialog
import com.example.ui.components.WeaningFirstFoodsCard
import com.example.ui.components.WhoGrowthPercentileCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonLight
import com.example.ui.theme.BrandRose
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import java.util.Locale

@Composable
fun PostpartumDashboardScreen(
    lang: AppLang,
    postpartumProfile: JourneyProfile?,
    hasPregnancyHistory: Boolean,
    logs: List<DailyLog>,
    reminders: List<CareReminder>,
    featureControls: AdminFeatureControls,
    cryGuideAllowed: Boolean = true,
    onOpenAiVoice: () -> Unit,
    onOpenPregnancyHistory: () -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    userProfile: UserProfile = UserProfile(),
    reports: List<MedicalReport> = emptyList(),
    onOpenReports: () -> Unit = {},
    onLaunchReportCameraFromHome: () -> Unit = onOpenReports,
    onDeleteLog: (String, String) -> Unit = { _, _ -> },
    onAddReminder: (CareReminder, String) -> Unit = { _, _ -> },
    onOpenEmergencySos: () -> Unit = {},
    onToggleGlobalPartnerConsent: (Boolean) -> Unit = {},
    onStatusMessage: (String) -> Unit = {},
    expenses: List<TreatmentExpense> = emptyList(),
    onUpsertLog: (String, DailyLog, String) -> Unit = { _, _, _ -> },
    onAddExpense: (TreatmentExpense, String) -> Unit = { _, _ -> },
    onDeleteExpense: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var activeSection by remember { mutableIntStateOf(0) } // 0 = Baby Care, 1 = Mother Care

    val todayIso = remember { DateUtilsCompat.todayIso() }
    val deliveryDate = postpartumProfile?.deliveryDate?.ifBlank { postpartumProfile.babyDob }.orEmpty()
    val deliveryType = postpartumProfile?.deliveryType?.ifBlank { "Vaginal" } ?: "Vaginal"
    val daysSinceDelivery = remember(deliveryDate) {
        (DateUtilsCompat.daysBetween(deliveryDate) ?: 0).coerceAtLeast(0)
    }
    val babyDob = postpartumProfile?.babyDob?.ifBlank { deliveryDate }.orEmpty()
    val babyDays = remember(babyDob, daysSinceDelivery) {
        if (babyDob.isNotBlank()) (DateUtilsCompat.daysBetween(babyDob) ?: daysSinceDelivery).coerceAtLeast(0)
        else daysSinceDelivery
    }
    val babyMonths = babyDays / 30
    val babyAge = remember(babyDob, lang) {
        if (babyDob.isBlank()) tr(lang, "Add Birth Date", "जन्म तिथि सेट करें", "DOB Pending", "जन्म तारीख नोंदवा", "জন্মতারিখ দিন", "பிறந்த தேதி அமை")
        else FertilityAndTreatmentCatalog.babyAgeDisplay(babyDob, lang)
    }

    val ppLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.POSTPARTUM.code } }
    val ppReports = remember(reports) { reports.filter { it.journeyType == JourneyType.POSTPARTUM.code } }
    val ppReminders = remember(reminders) { reminders.filter { it.journeyType == JourneyType.POSTPARTUM.code } }
    val vaxReminders = remember(ppReminders) {
        ppReminders.filter { it.reminderType == "VACCINATION" }.sortedBy { it.dueDate }
    }
    val nextPendingVax = remember(vaxReminders) { vaxReminders.firstOrNull { !it.completed } }

    val todayFeedsCount = remember(ppLogs, todayIso) {
        ppLogs.count { it.logType == "FEEDING" && it.dateStr == todayIso }
    }
    val todayDiapersCount = remember(ppLogs, todayIso) {
        ppLogs.count { it.logType == "DIAPER" && it.dateStr == todayIso }
    }
    val todayWaterCount = remember(ppLogs, todayIso) {
        ppLogs.count { it.logType == "WATER" && it.dateStr == todayIso }
    }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) ttsReady = true
        }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }
    val speakInLang: (String) -> Unit = { text ->
        if (ttsReady && text.isNotBlank()) {
            tts.language = Locale.forLanguageTag(lang.ttsTag)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pp_home_tts")
        }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showFeedingDialog by remember { mutableStateOf(false) }
    var showSleepDiaperDialog by remember { mutableStateOf(false) }
    var showGrowthDialog by remember { mutableStateOf(false) }
    var showCryDialog by remember { mutableStateOf(false) }
    var alarmDialogSeed by remember { mutableStateOf<Triple<String, String, String>?>(null) } // title, dateIso, type

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 1. Hero Card with Edit Button
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Image(
                    painter = painterResource(id = R.drawable.img_postpartum_care),
                    contentDescription = "Postpartum mother and baby care",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(18.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val displayBabyName = postpartumProfile?.babyName?.ifBlank {
                            userProfile.babyNickname.ifBlank { tr(lang, "Baby", "शिशु", "Baby", "बाळ", "শিশু", "குழந்தை") }
                        } ?: tr(lang, "Baby", "शिशु", "Baby", "बाळ", "শিশু", "குழந்தை")
                        Text(
                            text = "$displayBabyName • $babyAge",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        val pedLine = postpartumProfile?.pediatricianName?.takeIf { it.isNotBlank() }?.let { " • Dr. $it" }.orEmpty()
                        Text(
                            text = if (deliveryDate.isBlank()) {
                                tr(lang, "Tap edit to save delivery date & baby details", "डिलीवरी तारीख व शिशु विवरण जोड़ने के लिए एडिट दबाएं")
                            } else {
                                tr(
                                    lang,
                                    "Mother Recovery: Day $daysSinceDelivery (${postpartumProfile?.deliveryType?.ifBlank { "Delivery" } ?: "Delivery"})$pedLine",
                                    "माँ की रिकवरी: दिन $daysSinceDelivery (${postpartumProfile?.deliveryType?.ifBlank { "प्रसव" } ?: "प्रसव"})$pedLine"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.size(48.dp).testTag("pp_hero_edit_btn")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit baby and postpartum profile")
                    }
                }
            }
        }

        // Missing setup prompt when birth/delivery date is missing
        if (deliveryDate.isBlank() || postpartumProfile?.pediatricianName.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WarmAmberLight,
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("pp_missing_setup_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = "Complete postpartum profile", tint = AlertCrimson, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(
                            lang,
                            "Save delivery date, baby name & pediatrician for accurate age, vaccine dates & Doctor PDF.",
                            "सटीक उम्र, टीकाकरण तारीख और डॉक्टर PDF के लिए डिलीवरी तारीख व शिशु डॉक्टर का नाम सेट करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.testTag("pp_quick_setup_btn")
                    ) {
                        Text(tr(lang, "Setup", "सेट करें"))
                    }
                }
            }
        }

        // 2. Alexa-style Rotating Baby Voice Orb right on Home
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.dp, LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp)
            ) {
                AlexaBabyVoiceOrb(
                    lang = lang,
                    isListening = false,
                    isThinking = false,
                    isSpeaking = false,
                    babyNickname = postpartumProfile?.babyName?.ifBlank { userProfile.babyNickname }.orEmpty(),
                    onTapOrb = onOpenAiVoice
                )
            }
        }

        // 3. Quick Action Row: AI Voice, Doctor PDF, Pregnancy History
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onOpenAiVoice,
                colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("pp_ai_voice_btn")
            ) {
                Icon(Icons.Filled.Mic, contentDescription = "AI Baby Voice", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "AI Baby Voice", "AI बेबी वॉयस", "Baby Voice", "AI व्हॉइस", "AI ভয়েস", "AI குரல்"), maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    val ppExpenses = expenses.filter { it.journeyType == JourneyType.POSTPARTUM.code }
                    val res = DoctorSummaryPdfExporter.exportAndSharePdf(
                        context = context,
                        userProfile = userProfile,
                        journeyProfile = postpartumProfile,
                        reports = ppReports,
                        logs = ppLogs,
                        reminders = ppReminders,
                        expenses = ppExpenses
                    )
                    onStatusMessage(
                        res.fold(
                            onSuccess = { tr(lang, "Postpartum & Baby PDF ready!", "माँ व शिशु डॉक्टर PDF तैयार है!") },
                            onFailure = { it.localizedMessage ?: "PDF export failed" }
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(0.9f).heightIn(min = 52.dp).testTag("pp_export_pdf_btn")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export Postpartum Doctor PDF", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "Doctor PDF", "डॉक्टर PDF", "Doctor PDF", "डॉक्टर PDF", "ডাক্তার PDF", "மருத்துவர் PDF"), maxLines = 1)
            }
        }

        if (hasPregnancyHistory) {
            OutlinedButton(
                onClick = onOpenPregnancyHistory,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pp_preg_history_btn")
            ) {
                Icon(Icons.Filled.History, contentDescription = "Pregnancy History", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(lang, "View Preserved Pregnancy History", "सुरक्षित गर्भावस्था इतिहास देखें", "Pregnancy History"))
            }
        }

        // 4. Glance Bar (4 Tiles)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PostpartumGlanceTile(
                label = tr(lang, "Feeds", "फीड्स", "Feeds", "फीड", "ফিড", "உணவு"),
                value = "$todayFeedsCount",
                modifier = Modifier.weight(1f)
            )
            PostpartumGlanceTile(
                label = tr(lang, "Diapers", "डायपर", "Diapers", "डायपर", "ডায়াপার", "டயபர்"),
                value = "$todayDiapersCount",
                modifier = Modifier.weight(1f)
            )
            PostpartumGlanceTile(
                label = tr(lang, "Water", "पानी", "Water", "पाणी", "জল", "தண்ணீர்"),
                value = "$todayWaterCount/10",
                modifier = Modifier.weight(1f)
            )
            PostpartumGlanceTile(
                label = tr(lang, "Next Vax", "अगला टीका", "Next Vax", "पुढची लस", "পরের টিকা", "அடுத்த தடுப்பூசி"),
                value = nextPendingVax?.let { DateUtilsCompat.formatDisplay(it.dueDate).take(6) } ?: tr(lang, "Done", "पूर्ण"),
                modifier = Modifier.weight(1f)
            )
        }

        JourneyAssistantStatusBanner(
            journey = JourneyType.POSTPARTUM,
            lang = lang,
            subtitle = tr(
                lang,
                "Newborn feeding/sleep/vaccine tracking, mother recovery check-ins, discharge report OCR & safety alerts",
                "शिशु फीडिंग/नींद/टीका, माँ की रिकवरी चेक-इन, रिपोर्ट OCR और आपातकालीन मार्गदर्शन",
                "Baby feed/sleep/vaccine, maa ki recovery aur report OCR sahayata",
                "बाळ फीडिंग/झोप/लसीकरण, आईची काळजी व रिपोर्ट OCR",
                "শিশুর খাবার/ঘুম/টিকা, মায়ের যত্ন ও রিপোর্ট OCR",
                "குழந்தை உணவு/தூக்கம்/தடுப்பூசி, தாய் பராமரிப்பு & அறிக்கை OCR"
            ),
            onOpenAssistant = onOpenAiVoice
        )

        // Dual Section Switcher: Baby Care & Mother Care
        TabRow(selectedTabIndex = activeSection, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Tab(
                selected = activeSection == 0,
                onClick = { activeSection = 0 },
                text = { Text(tr(lang, "Baby Care", "शिशु देखभाल", "Baby Care", "बाळ काळजी", "শিশু যত্ন", "குழந்தை பராமரிப்பு")) },
                modifier = Modifier.testTag("pp_tab_baby")
            )
            Tab(
                selected = activeSection == 1,
                onClick = { activeSection = 1 },
                text = { Text(tr(lang, "Mother Care", "माँ की देखभाल", "Mother Care", "आईची काळजी", "মায়ের যত্ন", "தாய் பராமரிப்பு")) },
                modifier = Modifier.testTag("pp_tab_mother")
            )
        }

        if (activeSection == 0) {
            // BABY CARE SECTION
            LiveBreastfeedingTimerCard(
                lang = lang,
                ppLogs = ppLogs,
                todayIso = todayIso,
                onAddLog = onAddLog,
                onAddReminder = onAddReminder
            )

            CareSectionCard(
                title = tr(lang, "Feeding Tracker", "फीडिंग ट्रैकर", "Feeding Tracker", "फीडिंग नोंद", "ফিডিং ট্র্যাকার", "உணவுப் பதிவு"),
                icon = Icons.Filled.LocalDining,
                action = {
                    TextButton(onClick = { showFeedingDialog = true }, modifier = Modifier.testTag("pp_add_feed_btn")) {
                        Text(tr(lang, "+ Log Feed", "+ फीड जोड़ें"))
                    }
                }
            ) {
                val feeds = ppLogs.filter { it.logType == "FEEDING" }
                Text(
                    text = tr(
                        lang,
                        "Today: $todayFeedsCount • Total Recent: ${feeds.size} (Breastfeeding, expressed milk, bottle, or formula — every fed baby is cherished).",
                        "आज: $todayFeedsCount • कुल दर्ज: ${feeds.size} (स्तनपान, बॉटल या फॉर्मूला — हर माँ का तरीका सम्माननीय है)।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                feeds.take(5).forEach { log ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "• ${DateUtilsCompat.formatDisplay(log.dateStr)} ${log.timeStr}: ${log.title} (${log.metricValue})",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (log.id.isNotBlank()) {
                            IconButton(
                                onClick = { onDeleteLog(log.id, tr(lang, "Feed log deleted", "फीड रिकॉर्ड हटाया गया")) },
                                modifier = Modifier.size(48.dp).testTag("pp_del_feed_${log.id}")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete feed ${log.title}", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            CareSectionCard(
                title = tr(lang, "Sleep & Diaper Tracker", "नींद और डायपर ट्रैकर", "Sleep & Diaper", "झोप व डायपर", "ঘুম ও ডায়াপার", "தூக்கம் & டயபர்"),
                icon = Icons.Filled.Bedtime,
                action = {
                    TextButton(onClick = { showSleepDiaperDialog = true }, modifier = Modifier.testTag("pp_add_sleep_diaper_btn")) {
                        Text(tr(lang, "+ Log", "+ दर्ज करें"))
                    }
                }
            ) {
                val sleepDiapers = ppLogs.filter { it.logType == "SLEEP" || it.logType == "DIAPER" }
                if (sleepDiapers.isEmpty()) {
                    Text(
                        tr(lang, "Track baby's naps, wet diapers, and stool observations.", "बेबी की नींद, गीले डायपर और पॉटी का रिकॉर्ड रखें।"),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    sleepDiapers.take(5).forEach { log ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "• ${log.logType} (${DateUtilsCompat.formatDisplay(log.dateStr)} ${log.timeStr}): ${log.title} ${log.metricValue}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (log.id.isNotBlank()) {
                                IconButton(
                                    onClick = { onDeleteLog(log.id, tr(lang, "Log deleted", "प्रविष्टि हटाई गई")) },
                                    modifier = Modifier.size(48.dp).testTag("pp_del_sd_${log.id}")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete log ${log.title}", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            NewbornSafetyWatchCard(
                lang = lang,
                daysSinceDelivery = babyDays,
                ppLogs = ppLogs,
                todayIso = todayIso,
                onAddLog = onAddLog,
                onDeleteLog = onDeleteLog,
                onOpenEmergencySos = onOpenEmergencySos
            )

            val growthDelta = remember(postpartumProfile, ppLogs) {
                PostpartumCatalog.computeGrowthComparison(
                    postpartumProfile?.babyBirthWeightKg.orEmpty(),
                    postpartumProfile?.babyCurrentWeightKg.orEmpty(),
                    ppLogs
                )
            }
            CareSectionCard(
                title = tr(lang, "Baby Growth & Profile", "शिशु ग्रोथ और प्रोफाइल", "Baby Growth", "बाळाची वाढ", "শিশুর বৃদ্ধি", "குழந்தை வளர்ச்சி"),
                icon = Icons.Filled.MonitorWeight,
                action = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val speech = tr(
                                    lang,
                                    "Baby birth weight ${postpartumProfile?.babyBirthWeightKg ?: "not set"} kg, current weight ${postpartumProfile?.babyCurrentWeightKg ?: "not set"} kg, change ${growthDelta.deltaKgText}, length ${postpartumProfile?.babyCurrentLengthCm ?: "not set"} cm.",
                                    "शिशु का जन्म वजन ${postpartumProfile?.babyBirthWeightKg ?: "दर्ज नहीं"} किग्रा, वर्तमान वजन ${postpartumProfile?.babyCurrentWeightKg ?: "दर्ज नहीं"} किग्रा, लंबाई ${postpartumProfile?.babyCurrentLengthCm ?: "दर्ज नहीं"} सेमी है।"
                                )
                                speakInLang(speech)
                            },
                            modifier = Modifier.size(48.dp).testTag("pp_growth_tts_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen baby growth summary", tint = BrandRose)
                        }
                        TextButton(onClick = { showGrowthDialog = true }, modifier = Modifier.testTag("pp_add_growth_btn")) {
                            Text(tr(lang, "+ Update", "+ अपडेट"))
                        }
                    }
                }
            ) {
                val hcNote = if (growthDelta.latestHeadCircCm.isNotBlank()) " • HC: ${growthDelta.latestHeadCircCm} cm" else ""
                Text(
                    text = tr(
                        lang,
                        "Birth Wt: ${postpartumProfile?.babyBirthWeightKg?.ifBlank { "—" } ?: "—"} kg • Current Wt: ${postpartumProfile?.babyCurrentWeightKg?.ifBlank { "—" } ?: "—"} kg (${growthDelta.deltaKgText}) • Length: ${postpartumProfile?.babyCurrentLengthCm?.ifBlank { "—" } ?: "—"} cm$hcNote",
                        "जन्म वजन: ${postpartumProfile?.babyBirthWeightKg?.ifBlank { "—" } ?: "—"} किग्रा • वर्तमान: ${postpartumProfile?.babyCurrentWeightKg?.ifBlank { "—" } ?: "—"} किग्रा (${growthDelta.deltaKgText}) • लंबाई: ${postpartumProfile?.babyCurrentLengthCm?.ifBlank { "—" } ?: "—"} सेमी$hcNote"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                val growthLogs = ppLogs.filter { it.logType == "GROWTH" }
                growthLogs.take(3).forEach { log ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("• ${DateUtilsCompat.formatDisplay(log.dateStr)}: ${log.metricValue}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        if (log.id.isNotBlank()) {
                            IconButton(
                                onClick = { onDeleteLog(log.id, tr(lang, "Growth log removed", "ग्रोथ रिकॉर्ड हटाया गया")) },
                                modifier = Modifier.size(48.dp).testTag("pp_del_growth_${log.id}")
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete growth log", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr(
                        lang,
                        "Growth trends are reviewed over multiple visits with your pediatrician — never judged from a single reading.",
                        "शिशु की ग्रोथ कई विज़िट्स के रुझान से देखी जाती है, किसी एक माप से निष्कर्ष न निकालें।"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            GrowthTrendChartCard(lang = lang, logs = ppLogs)

            WhoGrowthPercentileCard(
                lang = lang,
                babyMonths = babyMonths,
                currentWeightKg = postpartumProfile?.babyCurrentWeightKg.orEmpty(),
                currentLengthCm = postpartumProfile?.babyCurrentLengthCm.orEmpty()
            )

            BabyMilestonesAndPlayCard(
                lang = lang,
                babyDays = babyDays,
                ppLogs = ppLogs,
                todayIso = todayIso,
                onUpsertLog = onUpsertLog,
                onSpeakSummary = speakInLang
            )

            WeaningFirstFoodsCard(
                lang = lang,
                babyMonths = babyMonths,
                ppLogs = ppLogs,
                todayIso = todayIso,
                onAddLog = onAddLog,
                onDeleteLog = onDeleteLog
            )

            CareSectionCard(
                title = tr(lang, "Indian Vaccination Schedule", "भारतीय टीकाकरण अनुसूची", "Vaccination Schedule", "भारतीय लसीकरण वेळापत्रक", "টিকা সময়সূচী", "தடுப்பூசி அட்டவணை"),
                icon = Icons.Filled.Vaccines,
                action = {
                    TextButton(
                        onClick = {
                            alarmDialogSeed = Triple(
                                tr(lang, "Pediatric Vaccine Checkup", "शिशु टीकाकरण विज़िट"),
                                nextPendingVax?.dueDate?.ifBlank { todayIso } ?: todayIso,
                                "VACCINATION"
                            )
                        },
                        modifier = Modifier.testTag("pp_add_vax_alarm_btn")
                    ) {
                        Icon(Icons.Filled.AlarmAdd, contentDescription = "Schedule vaccine alarm", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr(lang, "+ Alarm", "+ अलार्म"))
                    }
                }
            ) {
                if (vaxReminders.isEmpty()) {
                    Text(
                        tr(lang, "Vaccines appear here automatically once baby DOB is saved.", "बेबी की जन्म तिथि सेव होने पर टीके यहाँ दिखेंगे।"),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    vaxReminders.forEach { vax ->
                        val isOverdue = !vax.completed && vax.dueDate.isNotBlank() && vax.dueDate < todayIso
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            IconButton(
                                onClick = { onToggleReminder(vax.id, !vax.completed) },
                                modifier = Modifier.size(48.dp).testTag("pp_toggle_vax_${vax.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = vax.title,
                                    tint = if (vax.completed) WellnessSage else MaterialTheme.colorScheme.outline
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vax.title, style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "${vax.scheduleText} • Due: ${DateUtilsCompat.formatDisplay(vax.dueDate)}" +
                                        if (isOverdue) tr(lang, " (Due / Check Clinic)", " (समय आ गया)") else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isOverdue) AlertCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!vax.completed) {
                                TextButton(
                                    onClick = {
                                        alarmDialogSeed = Triple(vax.title, vax.dueDate, "VACCINATION")
                                    },
                                    modifier = Modifier.testTag("pp_vax_alarm_${vax.id}")
                                ) {
                                    Text(tr(lang, "Set Alarm", "अलार्म"), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            if (featureControls.cryObservationPreviewEnabled && cryGuideAllowed) {
                val cryLogs = ppLogs.filter { it.logType == "CRY_OBS" }
                CareSectionCard(
                    title = tr(lang, "Cry Observation Log (Non-Diagnostic)", "बेबी क्राई ऑब्जर्वेशन (सहायक लॉग)"),
                    icon = Icons.Filled.GraphicEq,
                    action = {
                        TextButton(onClick = { showCryDialog = true }, modifier = Modifier.testTag("pp_add_cry_btn")) {
                            Text(tr(lang, "+ Log Cry", "+ दर्ज करें"))
                        }
                    }
                ) {
                    Text(
                        text = tr(
                            lang,
                            "Note crying times & soothing patterns alongside feeding & diapers. Important: Neither AI nor audio can diagnose hunger, pain, or illness — call pediatrician for high fever or inconsolable crying.",
                            "रोने का समय और शांत होने का पैटर्न नोट करें। महत्वपूर्ण: कोई भी AI या ऐप भूख, दर्द या बीमारी का निदान नहीं कर सकता — बुखार या लगातार रोने पर डॉक्टर को दिखाएं।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    cryLogs.take(4).forEach { log ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "• ${DateUtilsCompat.formatDisplay(log.dateStr)} ${log.timeStr}: ${log.title} (${log.metricValue}) ${log.details}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (log.id.isNotBlank()) {
                                IconButton(
                                    onClick = { onDeleteLog(log.id, tr(lang, "Cry observation removed", "प्रविष्टि हटाई गई")) },
                                    modifier = Modifier.size(48.dp).testTag("pp_del_cry_${log.id}")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete cry log", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            PostpartumHomeReportAndTtsCard(
                lang = lang,
                ppReports = ppReports,
                onLaunchReportCameraFromHome = onLaunchReportCameraFromHome,
                onOpenReports = onOpenReports,
                onSpeakSummary = speakInLang
            )

            BabyLullabySoundPlayerCard(lang = lang)
        } else {
            // MOTHER CARE SECTION
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = AlertCrimsonLight,
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Warning, contentDescription = "Emergency signs", tint = AlertCrimson)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = tr(lang, "Urgent Postpartum Warning Signs", "आपातकालीन चेतावनी लक्षण"),
                                style = MaterialTheme.typography.titleSmall,
                                color = AlertCrimson
                            )
                            Text(
                                text = tr(
                                    lang,
                                    "Seek immediate hospital care for heavy bleeding, breathing difficulty, chest pain, seizures, severe headache, high fever, or thoughts of self-harm.",
                                    "तेज रक्तस्राव, सांस लेने में कठिनाई, सीने में दर्द, दौरे, तेज सिरदर्द, तेज बुखार या खुद को नुकसान पहुंचाने के विचारों पर तुरंत अस्पताल जाएं।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF6B0F0F)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onOpenEmergencySos,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pp_open_sos_btn")
                    ) {
                        Icon(Icons.Filled.Emergency, contentDescription = "Emergency SOS", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SOS", color = AlertCrimson, maxLines = 1)
                    }
                }
            }

            DeliveryRecoveryRoadmapCard(
                lang = lang,
                deliveryType = deliveryType,
                daysSinceDelivery = daysSinceDelivery,
                onSpeakSummary = speakInLang
            )

            MotherDailyChecklistCard(
                lang = lang,
                deliveryType = deliveryType,
                ppLogs = ppLogs,
                todayIso = todayIso,
                onUpsertLog = onUpsertLog
            )

            HydrationGoalCard(
                lang = lang,
                todayWaterCount = todayWaterCount,
                onAddWater = {
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.POSTPARTUM.code,
                            logType = "WATER",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = tr(lang, "Mother Hydration (+1 Glass)", "पानी सेवन (+1 गिलास)"),
                            metricValue = "250 ml"
                        ),
                        tr(lang, "Water glass logged!", "पानी का गिलास दर्ज किया गया!")
                    )
                }
            )

            PostpartumEmotionalCheckInCard(
                lang = lang,
                onSaveWellness = { score, summary, urgent ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.POSTPARTUM.code,
                            logType = "MENTAL_WELLNESS",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = tr(lang, "Emotional Wellness Check", "मानसिक स्वास्थ्य चेक-इन"),
                            details = summary,
                            metricValue = "Score $score/9",
                            mood = if (urgent) "Needs Support" else "Stable"
                        ),
                        tr(lang, "Wellness reflection saved", "मानसिक स्वास्थ्य चेक-इन सेव हो गया")
                    )
                    if (urgent) onOpenEmergencySos()
                }
            )

            CareSectionCard(
                title = tr(lang, "Mother Recovery & Quick Check-ins", "माँ की रिकवरी और त्वरित जाँच", "Mother Recovery", "आईची रिकव्हरी", "মায়ের সুস্থতা", "தாய் மீட்பு"),
                icon = Icons.Filled.Favorite,
                action = {
                    TextButton(onClick = { showRecoveryDialog = true }, modifier = Modifier.testTag("pp_add_recovery_btn")) {
                        Text(tr(lang, "+ Check-in", "+ चेक-इन"))
                    }
                }
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    val quickItems = listOf(
                        tr(lang, "Iron & Calcium Taken", "आयरन व कैल्शियम लिया"),
                        tr(lang, "Incision Clean & Dry", "टांके / घाव सामान्य"),
                        tr(lang, "Resting Well", "पर्याप्त आराम किया")
                    )
                    quickItems.forEach { label ->
                        OutlinedButton(
                            onClick = {
                                onAddLog(
                                    DailyLog(
                                        journeyType = JourneyType.POSTPARTUM.code,
                                        logType = "RECOVERY",
                                        dateStr = todayIso,
                                        timeStr = DateUtilsCompat.nowTime(),
                                        title = label,
                                        mood = "Stable"
                                    ),
                                    tr(lang, "Saved: $label", "दर्ज किया गया: $label")
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                val recLogs = ppLogs.filter { it.logType == "RECOVERY" || it.logType == "MENTAL_WELLNESS" }
                if (recLogs.isEmpty()) {
                    Text(
                        tr(lang, "Log pain, bleeding observations, sleep, water intake, nutrition, and mood check-ins.", "दर्द, ब्लीडिंग, नींद, पानी, पोषण और मूड की स्थिति दर्ज करें।"),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    recLogs.take(5).forEach { log ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "• ${DateUtilsCompat.formatDisplay(log.dateStr)}: ${log.title} (${log.mood}) ${log.details}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            if (log.id.isNotBlank()) {
                                IconButton(
                                    onClick = { onDeleteLog(log.id, tr(lang, "Recovery check-in removed", "चेक-इन हटाया गया")) },
                                    modifier = Modifier.size(48.dp).testTag("pp_del_rec_${log.id}")
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete recovery log", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            PostpartumJaapaDietCard(
                lang = lang,
                deliveryType = deliveryType,
                daysSinceDelivery = daysSinceDelivery,
                onSpeakSummary = speakInLang
            )

            PostnatalCheckupAndCycleCard(
                lang = lang,
                deliveryDateIso = deliveryDate,
                ppLogs = ppLogs,
                todayIso = todayIso,
                onAddLog = onAddLog,
                onAddReminder = onAddReminder
            )

            PostpartumExpensesCard(
                lang = lang,
                expenses = expenses,
                todayIso = todayIso,
                onAddExpense = onAddExpense,
                onDeleteExpense = onDeleteExpense
            )

            PostpartumCaregiverConsentCard(
                lang = lang,
                userProfile = userProfile,
                postpartumProfile = postpartumProfile,
                onSaveJourneyProfile = onSaveJourneyProfile,
                onToggleGlobalPartnerConsent = onToggleGlobalPartnerConsent,
                onLaunchReportCameraFromHome = onLaunchReportCameraFromHome
            )

            PostpartumHomeReportAndTtsCard(
                lang = lang,
                ppReports = ppReports,
                onLaunchReportCameraFromHome = onLaunchReportCameraFromHome,
                onOpenReports = onOpenReports,
                onSpeakSummary = speakInLang
            )
        }

        val resolvedBabyName = postpartumProfile?.babyName?.ifBlank {
            userProfile.babyNickname.ifBlank { tr(lang, "Baby", "शिशु", "Baby", "बाळ", "শিশু", "குழந்தை") }
        } ?: tr(lang, "Baby", "शिशु", "Baby", "बाळ", "শিশু", "குழந்தை")

        DoctorVisitQuestionPrepCard(
            lang = lang,
            babyDays = babyDays,
            postpartumProfile = postpartumProfile,
            ppLogs = ppLogs,
            ppReminders = ppReminders,
            todayIso = todayIso,
            onUpsertLog = onUpsertLog,
            onAddLog = onAddLog,
            onSpeakSummary = speakInLang
        )

        CaregiverShiftHandoffCard(
            lang = lang,
            babyName = resolvedBabyName,
            babyAgeLabel = babyAge,
            babyDays = babyDays,
            deliveryType = deliveryType,
            ppLogs = ppLogs,
            todayIso = todayIso,
            nextPendingVax = nextPendingVax,
            onSpeakSummary = speakInLang
        )

        MedicalSafetyBanner(lang = lang)
    }

    if (showEditProfileDialog) {
        EditPostpartumProfileDialog(
            lang = lang,
            profile = postpartumProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveJourneyProfile(updated)
                showEditProfileDialog = false
            }
        )
    }

    if (showFeedingDialog) {
        var method by remember { mutableStateOf("Breastfeeding") }
        var side by remember { mutableStateOf("Left") }
        var durationOrAmt by remember { mutableStateOf("15 mins") }
        var feedDate by remember { mutableStateOf(todayIso) }
        AlertDialog(
            onDismissRequest = { showFeedingDialog = false },
            title = { Text(tr(lang, "Log Baby Feeding", "फीडिंग रिकॉर्ड करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("Breastfeeding", "Expressed", "Formula", "Bottle").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.take(10)) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("Left", "Right", "Both", "Bottle/N/A").forEach { s ->
                            FilterChip(selected = side == s, onClick = { side = s }, label = { Text(s, maxLines = 1) })
                        }
                    }
                    OutlinedTextField(
                        value = durationOrAmt,
                        onValueChange = { durationOrAmt = it },
                        label = { Text(tr(lang, "Duration / Amount (e.g. 15 mins / 60 ml)", "अवधि / मात्रा")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = feedDate,
                        onValueChange = { feedDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "pp_feed_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = DateUtilsCompat.parseIso(feedDate.trim()) != null,
                    onClick = {
                        val sideLabel = if (side == "Bottle/N/A") "" else " ($side Side)"
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "FEEDING",
                                dateStr = feedDate.trim(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = "$method$sideLabel",
                                metricValue = durationOrAmt.trim().ifBlank { "Recorded" },
                                details = if (side == "Bottle/N/A") "" else "Side: $side"
                            ),
                            tr(lang, "Feeding recorded", "फीडिंग सेव हो गई")
                        )
                        showFeedingDialog = false
                    }
                ) { Text(tr(lang, "Save", "सेव")) }
            },
            dismissButton = { TextButton(onClick = { showFeedingDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }

    if (showSleepDiaperDialog) {
        var logType by remember { mutableStateOf("DIAPER") }
        var title by remember { mutableStateOf("Wet Diaper") }
        var notes by remember { mutableStateOf("") }
        var sdDate by remember { mutableStateOf(todayIso) }
        AlertDialog(
            onDismissRequest = { showSleepDiaperDialog = false },
            title = { Text(tr(lang, "Sleep & Diaper Entry", "नींद और डायपर एंट्री")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = logType == "DIAPER", onClick = { logType = "DIAPER"; title = "Wet Diaper" }, label = { Text("Diaper") })
                        FilterChip(selected = logType == "SLEEP", onClick = { logType = "SLEEP"; title = "Baby Nap" }, label = { Text("Sleep") })
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(tr(lang, "Type (Wet / Stool / Nap duration)", "प्रकार (गीला / पॉटी / नींद)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text(tr(lang, "Observations (optional)", "अवलोकन")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = sdDate,
                        onValueChange = { sdDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "pp_sd_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = DateUtilsCompat.parseIso(sdDate.trim()) != null,
                    onClick = {
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = logType,
                                dateStr = sdDate.trim(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = title.trim().ifBlank { logType },
                                details = notes.trim()
                            ),
                            tr(lang, "Entry saved", "रिकॉर्ड सेव हो गया")
                        )
                        showSleepDiaperDialog = false
                    }
                ) { Text(tr(lang, "Save", "सेव")) }
            },
            dismissButton = { TextButton(onClick = { showSleepDiaperDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }

    if (showGrowthDialog) {
        var weight by remember { mutableStateOf(postpartumProfile?.babyCurrentWeightKg.orEmpty()) }
        var length by remember { mutableStateOf(postpartumProfile?.babyCurrentLengthCm.orEmpty()) }
        var headCirc by remember { mutableStateOf("") }
        var gDate by remember { mutableStateOf(todayIso) }
        AlertDialog(
            onDismissRequest = { showGrowthDialog = false },
            title = { Text(tr(lang, "Update Baby Growth", "बेबी ग्रोथ अपडेट करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Current Weight (kg)", "वजन (किग्रा)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = length,
                        onValueChange = { length = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Current Length (cm)", "लंबाई (सेमी)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = headCirc,
                        onValueChange = { headCirc = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Head Circumference (cm, optional)", "सिर का घेरा (सेमी, वैकल्पिक)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = gDate,
                        onValueChange = { gDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "pp_growth_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = DateUtilsCompat.parseIso(gDate.trim()) != null && (weight.isNotBlank() || length.isNotBlank() || headCirc.isNotBlank()),
                    onClick = {
                        val cleanW = weight.trim()
                        val cleanL = length.trim()
                        val cleanHc = headCirc.trim()
                        val base = postpartumProfile ?: JourneyProfile(journeyType = JourneyType.POSTPARTUM.code)
                        onSaveJourneyProfile(
                            base.copy(
                                babyCurrentWeightKg = cleanW.ifBlank { base.babyCurrentWeightKg },
                                babyCurrentLengthCm = cleanL.ifBlank { base.babyCurrentLengthCm }
                            )
                        )
                        val hcPart = if (cleanHc.isNotBlank()) " • HC $cleanHc cm" else ""
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "GROWTH",
                                dateStr = gDate.trim(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = tr(lang, "Baby Growth Check", "बेबी ग्रोथ रिकॉर्ड"),
                                metricValue = "${cleanW.ifBlank { "—" }} kg • ${cleanL.ifBlank { "—" }} cm$hcPart"
                            ),
                            tr(lang, "Growth updated", "ग्रोथ अपडेट हो गई")
                        )
                        showGrowthDialog = false
                    }
                ) { Text(tr(lang, "Save", "सेव")) }
            },
            dismissButton = { TextButton(onClick = { showGrowthDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }

    if (showRecoveryDialog) {
        var painAndBleeding by remember { mutableStateOf("Mild / Normal") }
        var sleepAndWater by remember { mutableStateOf("7 hrs sleep, 8 glasses") }
        var mood by remember { mutableStateOf("Hopeful") }
        var recDate by remember { mutableStateOf(todayIso) }
        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            title = { Text(tr(lang, "Mother Recovery Check-in", "माँ की रिकवरी चेक-इन")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IsoDatePickerField(
                        value = recDate,
                        onValueChange = { recDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "pp_recovery_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = painAndBleeding, onValueChange = { painAndBleeding = it }, label = { Text(tr(lang, "Pain & Bleeding Observation", "दर्द / ब्लीडिंग अवलोकन")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sleepAndWater, onValueChange = { sleepAndWater = it }, label = { Text(tr(lang, "Sleep, Nutrition & Hydration", "नींद, पोषण और पानी")) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = mood, onValueChange = { mood = it }, label = { Text(tr(lang, "Mood / Mental Wellness", "मूड / मानसिक स्थिति")) }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = DateUtilsCompat.parseIso(recDate.trim()) != null,
                    onClick = {
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "RECOVERY",
                                dateStr = recDate.trim(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = painAndBleeding.trim(),
                                details = sleepAndWater.trim(),
                                mood = mood.trim()
                            ),
                            tr(lang, "Recovery check-in saved", "रिकवरी चेक-इन सेव")
                        )
                        showRecoveryDialog = false
                    }
                ) { Text(tr(lang, "Save", "सेव")) }
            },
            dismissButton = { TextButton(onClick = { showRecoveryDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }

    if (showCryDialog) {
        PostpartumCryLogDialog(
            lang = lang,
            onDismiss = { showCryDialog = false },
            onSave = { durationMin, intensity, note ->
                onAddLog(
                    DailyLog(
                        journeyType = JourneyType.POSTPARTUM.code,
                        logType = "CRY_OBS",
                        dateStr = todayIso,
                        timeStr = DateUtilsCompat.nowTime(),
                        title = intensity,
                        metricValue = durationMin,
                        details = note
                    ),
                    tr(lang, "Cry observation saved", "क्राई ऑब्जर्वेशन सेव हो गया")
                )
                showCryDialog = false
            }
        )
    }

    if (alarmDialogSeed != null) {
        val (seedTitle, seedDate, seedType) = alarmDialogSeed!!
        PostpartumQuickAlarmDialog(
            lang = lang,
            defaultTitle = seedTitle,
            defaultDateIso = seedDate,
            defaultReminderType = seedType,
            onDismiss = { alarmDialogSeed = null },
            onAddReminder = { rem, msg ->
                onAddReminder(rem, msg)
                alarmDialogSeed = null
            }
        )
    }
}
