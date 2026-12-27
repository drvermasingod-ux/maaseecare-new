package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BabyChangingStation
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLang
import com.example.core.DoctorSummaryPdfExporter
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PregnancyCatalog
import com.example.data.model.PregnancyMultilingualData
import com.example.data.model.UserProfile
import com.example.ui.components.AlexaBabyVoiceOrb
import com.example.ui.components.AncMilestonesChecklistCard
import com.example.ui.components.CareSectionCard
import com.example.ui.components.ContractionTimerCard
import com.example.ui.components.EditPregnancyDetailsDialog
import com.example.ui.components.FetalKickCounterCard
import com.example.ui.components.HospitalBagChecklistCard
import com.example.ui.components.HydrationGoalCard
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.JourneyAssistantStatusBanner
import com.example.ui.components.MaternalVitalsCard
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.components.PregnancyDietPlanCard
import com.example.ui.components.TodaysMedicinesCard
import com.example.ui.components.UltrasoundMetricsCard
import com.example.ui.components.UrgentWarningSignsCard
import com.example.ui.components.WeeklyBabyLetterCard
import com.example.ui.components.WombVisualizerCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.SoftBlushSurface
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import com.example.ui.theme.WellnessSageLight
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class PregHomeSection {
    ALL, BABY, DIET_CARE, MEDICAL_BAG
}

@Composable
fun PregnancyDashboardScreen(
    lang: AppLang,
    userProfile: UserProfile,
    pregnancyProfile: JourneyProfile?,
    reports: List<MedicalReport>,
    logs: List<DailyLog>,
    reminders: List<CareReminder>,
    kickCount: Int,
    kickElapsedSec: Int,
    onTapKick: () -> Unit,
    onResetKick: () -> Unit,
    onSaveKickSession: () -> Unit,
    isTimingContraction: Boolean,
    contractionElapsedSec: Int,
    contractionDurations: List<Int>,
    contractionIntervals: List<Int>,
    onToggleContraction: () -> Unit,
    onOpenAiVoice: () -> Unit,
    onOpenReports: () -> Unit,
    onLaunchReportCameraFromHome: () -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onDeleteLog: (String, String) -> Unit,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onAddReminder: (CareReminder, String) -> Unit,
    onOpenEmergencySos: () -> Unit,
    onConfirmDeliveryTransition: (JourneyProfile) -> Unit,
    onStatusMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lmp = pregnancyProfile?.lmpDate.orEmpty()
    val progress = remember(lmp) { PregnancyCatalog.calculateProgress(lmp) }
    var inspectedWeek by remember(progress.currentWeek) { mutableIntStateOf(progress.currentWeek) }
    val weekInfo = remember(inspectedWeek, lang) { PregnancyCatalog.getWeekInfo(inspectedWeek, lang) }
    val fruitLabel = remember(inspectedWeek, weekInfo, lang) {
        PregnancyMultilingualData.getFruitLabel(inspectedWeek, weekInfo.fruitEn, weekInfo.fruitHi, lang)
    }

    var activeSection by remember { mutableStateOf(PregHomeSection.ALL) }
    var showSymptomDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showDeliveryDialog by remember { mutableStateOf(false) }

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

    val pregLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.PREGNANT.code } }
    val todayIso = remember { DateUtilsCompat.todayIso() }
    val todayWaterCount = remember(pregLogs, todayIso) {
        pregLogs.count { it.logType == "WATER" && it.dateStr == todayIso }
    }
    val todayKickSessions = remember(pregLogs, todayIso) {
        pregLogs.filter { it.logType == "KICK_COUNT" && it.dateStr == todayIso }
    }
    val pregReports = remember(reports) { reports.filter { it.journeyType == JourneyType.PREGNANT.code } }
    val pregReminders = remember(reminders) { reminders.filter { it.journeyType == JourneyType.PREGNANT.code && !it.completed } }
    val tomorrowIso = remember(todayIso) { DateUtilsCompat.addDaysIso(todayIso, 1) }
    val nextAppointment = remember(pregReminders) {
        pregReminders.filter {
            it.reminderType == "APPOINTMENT" || it.reminderType == "TEST"
        }.sortedBy { it.dueDate }.firstOrNull()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Section A: Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.img_maa_see_care_logo),
                    contentDescription = "Maa See Care logo",
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = tr(lang, "Welcome back", "स्वागत है"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedPlum
                    )
                    Text(
                        text = userProfile.fullName ?: tr(lang, "Mother", "माँ"),
                        style = MaterialTheme.typography.titleMedium,
                        color = DeepPlumInk
                    )
                }
            }
            IconButton(
                onClick = {},
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Filled.NotificationsActive,
                    contentDescription = "Notifications",
                    tint = BrandIndigo,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Section B: Pregnancy Calendar
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = DateUtilsCompat.formatDisplay(todayIso),
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepPlumInk
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT").forEach { day ->
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedPlum,
                            modifier = Modifier.width(24.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val cal = Calendar.getInstance()
                    val d = DateUtilsCompat.parseIso(todayIso) ?: Date()
                    cal.time = d
                    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    val firstDayOfMonth = cal.get(Calendar.DAY_OF_WEEK) // 1=SUN, 2=MON, etc.
                    val startOffset = firstDayOfMonth - 1
                    val totalCells = startOffset + daysInMonth
                    val rows = (totalCells + 6) / 7
                    var day = 1
                    repeat(rows) { rowIndex ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(7) { colIndex ->
                                val cellIndex = rowIndex * 7 + colIndex
                                if (cellIndex < startOffset || cellIndex >= startOffset + daysInMonth) {
                                    Spacer(Modifier.size(32.dp))
                                } else {
                                    val dayNum = day
                                    day++
                                    val isSelected = dayNum == todayIso.substring(8).toInt()
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) BrandIndigo.copy(alpha = 0.2f) else Color.Transparent
                                            )
                                            .border(
                                                if (isSelected) BorderStroke(1.5.dp, BrandIndigo) else BorderStroke(0.dp, Color.Transparent)
                                            )
                                    ) {
                                        Text(
                                            text = dayNum.toString(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isSelected) BrandIndigo else DeepPlumInk
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Design A hero — real mother photograph, quiet week card, 4px progress
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(BrandIndigo)
            )
            Text(
                text = tr(
                    lang,
                    "Pregnancy · Week ${progress.currentWeek}",
                    "गर्भावस्था · सप्ताह ${progress.currentWeek}"
                ),
                style = MaterialTheme.typography.labelMedium,
                color = BrandIndigo
            )
        }
        Text(
            text = tr(
                lang,
                "Week ${progress.currentWeek} of 40",
                "सप्ताह ${progress.currentWeek} / 40"
            ),
            style = MaterialTheme.typography.headlineMedium,
            color = DeepPlumInk
        )
        Text(
            text = tr(
                lang,
                "Your baby, appointments and daily care in one place",
                "आपका बच्चा, अपॉइंटमेंट और दैनिक देखभाल एक ही जगह"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MutedPlum
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(232.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, SoftBorder, RoundedCornerShape(16.dp))
        ) {
            Box(modifier = Modifier.fillMaxSize().background(SoftBlushSurface))
            Image(
                painter = painterResource(id = babyWeekDrawable(progress.currentWeek)),
                contentDescription = tr(
                    lang,
                    "Baby development illustration for week ${progress.currentWeek}",
                    "सप्ताह ${progress.currentWeek} का शिशु विकास चित्र"
                ),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(bottom = 8.dp)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, SoftBorder),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .widthIn(min = 190.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = tr(
                                lang,
                                "Week ${progress.currentWeek} · Day ${progress.currentDayOfWeek}",
                                "सप्ताह ${progress.currentWeek} · दिन ${progress.currentDayOfWeek}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandIndigo
                        )
                        Text(
                            text = tr(
                                lang,
                                when {
                                    progress.currentWeek < 14 -> "First trimester"
                                    progress.currentWeek < 28 -> "Halfway there"
                                    else -> "Final stretch"
                                },
                                when {
                                    progress.currentWeek < 14 -> "पहली तिमाही"
                                    progress.currentWeek < 28 -> "आधा रास्ता"
                                    else -> "अंतिम चरण"
                                }
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepPlumInk
                        )
                        Text(
                            text = tr(
                                lang,
                                "Estimated due date ${DateUtilsCompat.formatDisplay(progress.computedEddDate)}",
                                "संभावित डिलीवरी ${DateUtilsCompat.formatDisplay(progress.computedEddDate)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedPlum
                        )
                    }
                    IconButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.size(40.dp).testTag("preg_hero_edit_lmp_btn")
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit LMP or Ultrasound EDD",
                            tint = BrandIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        val isReportVerified = pregnancyProfile?.pregnancyVerifiedByReport == true
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isReportVerified) WellnessSageLight else WarmAmberLight,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier.fillMaxWidth().testTag("preg_verification_badge")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (isReportVerified) Icons.Filled.Verified else Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = if (isReportVerified) WellnessSage else WarmAmber,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isReportVerified) {
                        tr(lang, "Doctor report verified", "डॉक्टर रिपोर्ट से प्रमाणित")
                    } else {
                        tr(lang, "Self-entered date · Report pending", "स्वयं भरी तारीख · रिपोर्ट प्रतीक्षित")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (isReportVerified) WellnessSage else MutedPlum
                )
            }
        }

        Column {
            LinearProgressIndicator(
                progress = { (progress.currentWeek / 40f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = BrandIndigo,
                trackColor = SoftBorder
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            ) {
                Text(
                    text = tr(lang, "${progress.currentWeek} weeks completed", "${progress.currentWeek} सप्ताह पूर्ण"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedPlum
                )
                Text(
                    text = tr(lang, "${40 - progress.currentWeek} to go", "${40 - progress.currentWeek} शेष"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedPlum
                )
            }
        }

        // Next appointment — Design A quiet card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = tr(lang, "Next appointment", "अगली अपॉइंटमेंट"),
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepPlumInk
                )
                Text(
                    text = nextAppointment?.let {
                        "${it.title} · ${DateUtilsCompat.formatDisplay(it.dueDate)}"
                    } ?: tr(
                        lang,
                        "No visit scheduled yet. Add one in Care Plan.",
                        "अभी कोई विज़िट नहीं है। केयर प्लान में जोड़ें।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // Alert Banner when LMP Date is missing or invalid
        if (!progress.hasValidLmp) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WarmAmberLight,
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("preg_missing_lmp_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = "Set pregnancy date", tint = AlertCrimson, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(
                            lang,
                            "Set your LMP or Ultrasound EDD date so your Pregnancy Week & Days update automatically every day!",
                            "अपनी LMP या अल्ट्रासाउंड डिलीवरी तारीख (EDD) चुनें ताकि आपका सप्ताह और दिन रोज़ ऑटोमैटिक अपडेट हों!",
                            "Apni LMP ya Ultrasound EDD date set karein taaki Week & Days roz automatic update ho!",
                            "तुमची LMP किंवा सोनोग्राफी EDD तारीख सेट करा जेणेकरून आठवडा आणि दिवस आपोआप बदलतील!",
                            "আপনার LMP বা আল্ট্রাসাউন্ড EDD তারিখ সেট করুন যাতে সপ্তাহ ও দিন স্বয়ংক্রিয়ভাবে আপডেট হয়!",
                            "உங்கள் வாரம் மற்றும் நாட்கள் தானாக மாற LMP அல்லது ஸ்கேன் EDD தேதியை அமைக்கவும்!"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.testTag("preg_set_lmp_quick_btn")
                    ) {
                        Text(tr(lang, "Set Date", "तारीख चुनें", "Set Date"))
                    }
                }
            }
        }

        // Alexa-style Rotating Voice Orb right on Home
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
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
                    babyNickname = userProfile.babyNickname.ifBlank { tr(lang, "Baby AI", "बेबी AI", "Baby AI") },
                    onTapOrb = onOpenAiVoice
                )
            }
        }

        // Design A 4-tile quick actions — same handlers, quiet surfaces, line icons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PregnancyQuickTile(
                icon = Icons.Filled.LocalDrink,
                label = tr(lang, "Water", "पानी", "Paani", "पाणी", "জল", "தண்ணீர்"),
                sub = tr(lang, "$todayWaterCount of 8", "$todayWaterCount / 8"),
                tag = "preg_water_log_btn",
                staggerIndex = 2,
                onClick = {
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.PREGNANT.code,
                            logType = "WATER",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = tr(lang, "Water Intake (+1 Glass)", "पानी का सेवन (+1 गिलास)"),
                            metricValue = "250 ml"
                        ),
                        tr(lang, "Water glass logged!", "पानी का गिलास दर्ज किया गया!", "Paani glass log ho gaya!")
                    )
                },
                modifier = Modifier.weight(1f)
            )
            PregnancyQuickTile(
                icon = Icons.Filled.Edit,
                label = tr(lang, "Daily log", "दैनिक लॉग"),
                sub = tr(lang, "Symptoms", "लक्षण"),
                tag = "preg_daily_log_tile",
                staggerIndex = 3,
                onClick = {
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.PREGNANT.code,
                            logType = "DAILY_NOTE",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = tr(lang, "Daily check-in", "दैनिक चेक-इन"),
                            metricValue = ""
                        ),
                        tr(lang, "Daily log saved", "दैनिक लॉग सहेजा गया")
                    )
                },
                modifier = Modifier.weight(1f)
            )
            PregnancyQuickTile(
                icon = Icons.Filled.Mic,
                label = tr(lang, "AI voice", "AI वॉयस", "Baby AI", "बेबी AI", "বেবি AI", "குழந்தை AI"),
                sub = tr(lang, "Week note", "सप्ताह नोट"),
                tag = "preg_ai_voice_btn",
                staggerIndex = 4,
                onClick = onOpenAiVoice,
                modifier = Modifier.weight(1f)
            )
            PregnancyQuickTile(
                icon = Icons.Filled.CameraAlt,
                label = tr(lang, "Scan report", "रिपोर्ट स्कैन"),
                sub = tr(lang, "OCR", "OCR"),
                tag = "preg_scan_report_tile",
                staggerIndex = 5,
                onClick = onLaunchReportCameraFromHome,
                modifier = Modifier.weight(1f)
            )
        }
        // Design A — This week's guidance card (real week-matched content + section filters)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = tr(
                        lang,
                        "This week's guidance · Baby is the size of $fruitLabel",
                        "इस सप्ताह की मार्गदर्शिका · बच्चा $fruitLabel के आकार का"
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = DeepPlumInk
                )
                Text(
                    text = if (lang == AppLang.HI) weekInfo.brainDevHi else weekInfo.brainDevEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).horizontalScroll(rememberScrollState())
                ) {
                    val filters = listOf(
                        PregHomeSection.ALL to tr(lang, "All sections", "सभी भाग", "All Sections", "सर्व भाग", "সব বিভাগ", "அனைத்தும்"),
                        PregHomeSection.BABY to tr(lang, "Baby growth", "शिशु विकास", "Baby Growth", "बाळ विकास", "শিশুর বৃদ্ধি", "குழந்தை வளர்ச்சி"),
                        PregHomeSection.DIET_CARE to tr(lang, "Diet and daily", "डाइट व दिनचर्या", "Diet & Care", "आहार व काळजी", "খাদ্য ও যত্ন", "உணவு & பராமரிப்பு"),
                        PregHomeSection.MEDICAL_BAG to tr(lang, "Medical and bag", "जाँच व बैग", "Medical & Bag", "तपासणी व बॅग", "মেডিকেল ও ব্যাগ", "மருத்துவம் & பை")
                    )
                    filters.forEach { (sec, label) ->
                        FilterChip(
                            selected = activeSection == sec,
                            onClick = { activeSection = sec },
                            label = { Text(label, maxLines = 2) },
                            modifier = Modifier.testTag("preg_filter_${sec.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Home Page "Check Report / रिपोर्ट जाँचें" Quick Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth().testTag("preg_home_check_report_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                lang,
                                "Check & Read Medical Report",
                                "मेडिकल रिपोर्ट जाँचें व सुनें",
                                "Report Check & Read Karein",
                                "रिपोर्ट तपासा आणि ऐका",
                                "রিপোর্ট দেখুন ও শুনুন",
                                "மருத்துவ அறிக்கையைச் சரிபார்"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = BrandIndigo
                        )
                        Text(
                            text = tr(
                                lang,
                                "Snap or open saved reports (${pregReports.size}) to read or listen in any of 6 languages.",
                                "नई रिपोर्ट फोटो खींचें या पुरानी (${pregReports.size}) रिपोर्ट किसी भी भाषा में पढ़ें/सुनें।",
                                "Nayi report camera se scan karein ya purani (${pregReports.size}) reports 6 languages mein padhein/sunein.",
                                "नवीन रिपोर्ट स्कॅन करा किंवा जतन केलेले (${pregReports.size}) रिपोर्ट ६ भाषांमध्ये वाचा/ऐका.",
                                "নতুন রিপোর্টের ছবি তুলুন বা সংরক্ষিত (${pregReports.size}) রিপোর্ট যেকোনো ভাষায় পড়ুন/শুনুন।",
                                "புதிய அறிக்கையை ஸ்கேன் செய்யவும் அல்லது சேமித்த (${pregReports.size}) அறிக்கைகளை 6 மொழிகளில் கேட்கவும்."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onLaunchReportCameraFromHome,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("preg_home_camera_report_btn")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Check report via camera", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "Check Report", "रिपोर्ट जाँचें", "Report Jachein", "रिपोर्ट तपासा", "রিপোর্ট দেখুন", "அறிக்கை பார்"), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenReports,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("preg_home_all_reports_btn")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = "Open all reports", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "All (${pregReports.size})", "सभी (${pregReports.size})", "All (${pregReports.size})"), maxLines = 1)
                    }
                }
            }
        }

        // Today-at-a-Glance 4-Tile Status Row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            QuickGlanceChip(
                label = tr(lang, "Water", "पानी", "Paani", "पाणी", "জল", "தண்ணீர்"),
                value = "$todayWaterCount / 8",
                modifier = Modifier.weight(1f)
            )
            QuickGlanceChip(
                label = tr(lang, "Kicks", "हलचल", "Kicks", "किक्स", "কিক", "அசைவு"),
                value = if (todayKickSessions.isNotEmpty()) tr(lang, "Logged", "दर्ज", "Logged", "नोंद", "সংরক্ষিত", "பதிவு")
                else tr(lang, "Pending", "बाकी", "Pending", "बाकी", "বাকি", "நிலுவை"),
                modifier = Modifier.weight(1f)
            )
            QuickGlanceChip(
                label = tr(lang, "Reports", "रिपोर्ट", "Reports", "रिपोर्ट", "রিপোর্ট", "அறிக்கை"),
                value = "${pregReports.size}",
                modifier = Modifier.weight(1f)
            )
            QuickGlanceChip(
                label = tr(lang, "Next Visit", "अगली जाँच", "Next Visit", "पुढील भेट", "পরবর্তী ভিজিট", "அடுத்த சந்திப்பு"),
                value = when {
                    nextAppointment == null -> tr(lang, "None", "नहीं", "None")
                    nextAppointment.dueDate == todayIso -> tr(lang, "Today", "आज", "Aaj", "आज", "আজ", "இன்று")
                    nextAppointment.dueDate == tomorrowIso -> tr(lang, "Tomorrow", "कल", "Kal", "उद्या", "আগামীকাল", "நாளை")
                    else -> DateUtilsCompat.formatDisplay(nextAppointment.dueDate).take(6)
                },
                modifier = Modifier.weight(1f)
            )
        }

        JourneyAssistantStatusBanner(
            journey = JourneyType.PREGNANT,
            lang = lang,
            subtitle = tr(
                lang,
                "Week ${progress.currentWeek} guide, report OCR, kick tracker & daily voice care • ${pregReports.size} report(s)",
                "सप्ताह ${progress.currentWeek} गाइड, रिपोर्ट OCR, किक ट्रैकर व दैनिक वॉयस सहायता • ${pregReports.size} रिपोर्ट"
            ),
            onOpenAssistant = onOpenAiVoice
        )

        if (nextAppointment != null && (nextAppointment.dueDate == tomorrowIso || nextAppointment.dueDate <= todayIso)) {
            val isTomorrow = nextAppointment.dueDate == tomorrowIso
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTomorrow) {
                                tr(lang, "Tomorrow: ${nextAppointment.title}", "कल आपकी अपॉइंटमेंट है: ${nextAppointment.title}", "Kal appointment hai: ${nextAppointment.title}")
                            } else {
                                tr(lang, "Follow-up after ${nextAppointment.title}", "अपॉइंटमेंट के बाद: डॉक्टर ने क्या बोला व कौन सी जाँच हुई?", "Appointment follow-up: Doctor ne kya bola?")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${DateUtilsCompat.formatDisplay(nextAppointment.dueDate)} • ${nextAppointment.scheduleText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    TextButton(onClick = onOpenAiVoice) {
                        Text(tr(lang, "Tell Baby AI", "AI से बात", "Baby AI"))
                    }
                }
            }
        }

        if (activeSection == PregHomeSection.ALL || activeSection == PregHomeSection.DIET_CARE) {
            PregnancyDietPlanCard(
                lang = lang,
                currentTrimester = progress.trimester,
                onLogHealthyMeal = onAddLog
            )

            TodaysMedicinesCard(
                lang = lang,
                reminders = reminders,
                logs = pregLogs,
                onAddDoseLog = onAddLog,
                onDeleteLog = onDeleteLog,
                onAddMedicineReminder = onAddReminder
            )
        }

        if (activeSection == PregHomeSection.ALL || activeSection == PregHomeSection.BABY) {
            // Week-by-Week Baby Development Explorer (Weeks 1..42)
            CareSectionCard(
                title = tr(
                    lang,
                    "Week-by-Week Baby Growth",
                    "सप्ताह-दर-सप्ताह शिशु विकास",
                    "Week-by-Week Baby Growth",
                    "आठवडा-निहाय बाळाचा विकास",
                    "সপ্তাহ অনুযায়ী শিশুর বৃদ্ধি",
                    "வாரந்தோறும் குழந்தை வளர்ச்சி"
                ),
                icon = Icons.Filled.ChildCare,
                action = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (inspectedWeek > 1) inspectedWeek-- },
                            modifier = Modifier.testTag("week_prev_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous week")
                        }
                        Text(
                            text = if (inspectedWeek == progress.currentWeek) "W$inspectedWeek•D${progress.currentDayOfWeek}" else "W$inspectedWeek",
                            style = MaterialTheme.typography.titleSmall,
                            color = BrandIndigo
                        )
                        IconButton(
                            onClick = { if (inspectedWeek < 42) inspectedWeek++ },
                            modifier = Modifier.testTag("week_next_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next week")
                        }
                    }
                }
            ) {
                // Trimester Quick-Jump Chips & 42-Week Slider
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = inspectedWeek <= 12,
                        onClick = { inspectedWeek = 8 },
                        label = { Text("T1 (W1-12)") }
                    )
                    FilterChip(
                        selected = inspectedWeek in 13..27,
                        onClick = { inspectedWeek = 20 },
                        label = { Text("T2 (W13-27)") }
                    )
                    FilterChip(
                        selected = inspectedWeek >= 28,
                        onClick = { inspectedWeek = 32 },
                        label = { Text("T3 (W28-42)") }
                    )
                }
                Slider(
                    value = inspectedWeek.toFloat(),
                    onValueChange = { inspectedWeek = it.roundToInt().coerceIn(1, 42) },
                    valueRange = 1f..42f,
                    modifier = Modifier.fillMaxWidth().testTag("week_explorer_slider")
                )

                WombVisualizerCard(
                    lang = lang,
                    week = inspectedWeek,
                    weekInfo = weekInfo,
                    babyNickname = userProfile.babyNickname
                )

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = tr(
                                lang,
                                "How Baby Is Doing Right Now (Week $inspectedWeek)",
                                "बेबी अभी कैसा है (सप्ताह $inspectedWeek स्थिति)",
                                "Baby Abhi Kaisa Hai (Week $inspectedWeek Status)"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = BrandIndigo
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr(
                                lang,
                                "Size Comparison: $fruitLabel • Length: ${weekInfo.lengthCm} • Est. Weight: ${weekInfo.weightDesc}",
                                "आकार तुलना: $fruitLabel • लंबाई: ${weekInfo.lengthCm} • अनुमानित वजन: ${weekInfo.weightDesc}",
                                "Size Comparison: $fruitLabel • Length: ${weekInfo.lengthCm} • Weight: ${weekInfo.weightDesc}",
                                "आकार तुलना: $fruitLabel • लांबी: ${weekInfo.lengthCm} • अंदाजे वजन: ${weekInfo.weightDesc}",
                                "আকারের তুলনা: $fruitLabel • দৈর্ঘ্য: ${weekInfo.lengthCm} • আনুমানিক ওজন: ${weekInfo.weightDesc}",
                                "அளவு ஒப்பீடு: $fruitLabel • நீளம்: ${weekInfo.lengthCm} • எடை: ${weekInfo.weightDesc}"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = PregnancyCatalog.getWeeklySummaryLabel(weekInfo, lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                DetailBullet(tr(lang, "Brain Development", "मस्तिष्क विकास", "Dimag Vikas", "मेंदूचा विकास", "মস্তিষ্কের বিকাশ", "மூளை வளர்ச்சி"), tr(lang, weekInfo.brainDevEn, weekInfo.brainDevHi))
                DetailBullet(tr(lang, "Organ Development", "अंगों का विकास", "Organ Development", "अवयव विकास", "অঙ্গের গঠন", "உறுப்பு வளர்ச்சி"), tr(lang, weekInfo.organDevEn, weekInfo.organDevHi))
                DetailBullet(tr(lang, "Baby Movement", "शिशु की हलचल", "Baby Movement", "बाळाची हालचाल", "শিশুর নড়াচড়া", "குழந்தை அசைவு"), tr(lang, weekInfo.movementEn, weekInfo.movementHi))
                DetailBullet(tr(lang, "Mother's Body", "माँ के शरीर में बदलाव", "Maa ke Shareer mein Badlav", "आईच्या शरीरातील बदल", "মায়ের শরীরের পরিবর্তন", "தாயின் உடல் மாற்றம்"), tr(lang, weekInfo.motherChangesEn, weekInfo.motherChangesHi))
                DetailBullet(tr(lang, "Nutrition Guidance", "पोषण सलाह", "Poshan Salah", "पोषण मार्गदर्शन", "পুষ্টি পরামর্শ", "ஊட்டச்சத்து அறிவுரை"), tr(lang, weekInfo.nutritionEn, weekInfo.nutritionHi))
                DetailBullet(tr(lang, "Precautions", "सावधानियाँ", "Savdhaniyan", "काळजी", "সতর্কতা", "முன்னெச்சரிக்கை"), tr(lang, weekInfo.precautionsEn, weekInfo.precautionsHi))
                DetailBullet(tr(lang, "Ask Your Doctor", "डॉक्टर से पूछें", "Doctor se Puchein", "डॉक्टरांना विचारा", "ডাক্তারকে জিজ্ঞাসা করুন", "மருத்துவரிடம் கேளுங்கள்"), tr(lang, weekInfo.doctorTopicsEn, weekInfo.doctorTopicsHi))

                if (inspectedWeek != progress.currentWeek) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { inspectedWeek = progress.currentWeek }) {
                        Text(tr(lang, "Jump back to current Week ${progress.currentWeek}", "वर्तमान सप्ताह ${progress.currentWeek} पर लौटें", "Current Week ${progress.currentWeek} par wapas jayein"))
                    }
                }
            }

            WeeklyBabyLetterCard(
                lang = lang,
                week = inspectedWeek,
                babyNickname = userProfile.babyNickname,
                voiceLangCode = userProfile.voiceLanguage,
                onSpeakLetter = { letterText ->
                    if (ttsReady) {
                        val voiceLang = AppLang.fromCode(userProfile.voiceLanguage.ifBlank { lang.code })
                        tts.language = Locale.forLanguageTag(voiceLang.ttsTag)
                        tts.setSpeechRate(userProfile.voiceSpeed.toFloat().coerceIn(0.6f, 1.6f))
                        tts.speak(letterText, TextToSpeech.QUEUE_FLUSH, null, "baby_letter_${inspectedWeek}")
                    }
                },
                onOpenAiVoice = onOpenAiVoice
            )

            FetalKickCounterCard(
                lang = lang,
                kickCount = kickCount,
                elapsedSec = kickElapsedSec,
                todaySavedSessions = todayKickSessions,
                onTapKick = onTapKick,
                onReset = onResetKick,
                onSaveSession = onSaveKickSession
            )
        }

        if (activeSection == PregHomeSection.ALL || activeSection == PregHomeSection.DIET_CARE) {
            HydrationGoalCard(
                lang = lang,
                todayWaterCount = todayWaterCount,
                onAddWater = {
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.PREGNANT.code,
                            logType = "WATER",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = tr(lang, "Water Intake (+1 Glass)", "पानी का सेवन (+1 गिलास)"),
                            metricValue = "250 ml"
                        ),
                        tr(lang, "Water glass logged!", "पानी का गिलास दर्ज किया गया!")
                    )
                }
            )
        }

        if (activeSection == PregHomeSection.ALL || activeSection == PregHomeSection.MEDICAL_BAG) {
            if (progress.currentWeek >= 28 || inspectedWeek >= 28) {
                ContractionTimerCard(
                    lang = lang,
                    isTiming = isTimingContraction,
                    elapsedSec = contractionElapsedSec,
                    recordedDurations = contractionDurations,
                    recordedIntervals = contractionIntervals,
                    onToggleContraction = onToggleContraction
                )
            }

            MaternalVitalsCard(
                lang = lang,
                logs = pregLogs,
                onAddVitalsLog = onAddLog
            )

            UltrasoundMetricsCard(
                lang = lang,
                logs = pregLogs,
                onAddUltrasoundLog = onAddLog
            )

            AncMilestonesChecklistCard(
                lang = lang,
                currentTrimester = progress.trimester,
                lmpDate = lmp,
                logs = pregLogs,
                onToggleMilestoneDone = onAddLog,
                onDeleteLog = onDeleteLog,
                onScheduleMilestoneReminder = onAddReminder
            )

            if (progress.currentWeek >= 28 || inspectedWeek >= 28) {
                HospitalBagChecklistCard(
                    lang = lang,
                    logs = pregLogs,
                    onMarkBagItemPacked = onAddLog,
                    onDeleteLog = onDeleteLog
                )
            }

            CareSectionCard(
                title = tr(lang, "Today's Activity & Care", "आज की देखभाल और गतिविधि", "Aaj ki Care & Doctor Info"),
                icon = Icons.Filled.Spa,
                action = {
                    TextButton(
                        onClick = { showSymptomDialog = true },
                        modifier = Modifier.testTag("preg_add_symptom_btn")
                    ) {
                        Text(tr(lang, "+ Log Note", "+ नोट जोड़ें"))
                    }
                }
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            lang,
                            "Doctor: ${pregnancyProfile?.doctorName?.ifBlank { "Not set" } ?: "Not set"} • Hospital: ${pregnancyProfile?.hospitalName?.ifBlank { "Not set" } ?: "Not set"}",
                            "डॉक्टर: ${pregnancyProfile?.doctorName?.ifBlank { "सेट नहीं" } ?: "सेट नहीं"} • अस्पताल: ${pregnancyProfile?.hospitalName?.ifBlank { "सेट नहीं" } ?: "सेट नहीं"}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.size(48.dp).testTag("preg_edit_details_btn")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Doctor, Hospital & LMP", tint = BrandIndigo, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        lang,
                        "Active Reminders: ${pregReminders.size} • Saved Logs: ${pregLogs.size} • Reports: ${pregReports.size}",
                        "सक्रिय रिमाइंडर: ${pregReminders.size} • सेव लॉग्स: ${pregLogs.size} • रिपोर्ट्स: ${pregReports.size}"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandIndigo
                )
            }

            UrgentWarningSignsCard(
                lang = lang,
                onOpenEmergencySos = onOpenEmergencySos
            )

            CareSectionCard(
                title = tr(lang, "Delivery & Postpartum Transition", "डिलीवरी और पोस्टपार्टम परिवर्तन"),
                icon = Icons.Filled.BabyChangingStation
            ) {
                Text(
                    text = tr(
                        lang,
                        "Membership: ${userProfile.membershipTier}. Transition only after delivery is confirmed — all your pregnancy reports, weekly notes, and AI chats stay permanently preserved in Pregnancy History.",
                        "सदस्यता: ${userProfile.membershipTier}। केवल डिलीवरी कन्फर्म होने के बाद ही स्विच करें — आपकी सभी प्रेग्नेंसी रिपोर्ट्स, साप्ताहिक इतिहास और AI बातचीत हमेशा सुरक्षित रहेंगी।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { showDeliveryDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("confirm_delivery_transition_btn")
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = "Confirm Delivery", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(lang, "Confirm Delivery & Switch to Postpartum", "डिलीवरी कन्फर्म करें (पोस्टपार्टम शुरू करें)"))
                }
            }
        }

        MedicalSafetyBanner(lang = lang)
    }

    if (showSymptomDialog) {
        var noteTitle by remember { mutableStateOf("") }
        var noteDetails by remember { mutableStateOf("") }
        var mood by remember { mutableStateOf("Calm") }
        AlertDialog(
            onDismissRequest = { showSymptomDialog = false },
            title = { Text(tr(lang, "Log Pregnancy Observation", "दैनिक लक्षण / गतिविधि दर्ज करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text(tr(lang, "Symptom or Activity", "लक्षण या गतिविधि")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteDetails,
                        onValueChange = { noteDetails = it },
                        label = { Text(tr(lang, "Details (kicks, sleep, meal)", "विवरण (हलचल, नींद, भोजन)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = mood,
                        onValueChange = { mood = it },
                        label = { Text(tr(lang, "Mood (optional)", "मूड (वैकल्पिक)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (noteTitle.isNotBlank()) {
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.PREGNANT.code,
                                logType = "SYMPTOM",
                                dateStr = DateUtilsCompat.todayIso(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = noteTitle,
                                details = noteDetails,
                                mood = mood
                            ),
                            tr(lang, "Saved to pregnancy log", "प्रेग्नेंसी रिकॉर्ड में सुरक्षित")
                        )
                        showSymptomDialog = false
                    }
                }) {
                    Text(tr(lang, "Save", "सेव करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSymptomDialog = false }) {
                    Text(tr(lang, "Cancel", "रद्द करें"))
                }
            }
        )
    }

    if (showDeliveryDialog) {
        var delDate by remember { mutableStateOf(DateUtilsCompat.todayIso()) }
        var delType by remember { mutableStateOf("Vaginal") }
        var hospital by remember { mutableStateOf(pregnancyProfile?.hospitalName.orEmpty()) }
        var babyWeight by remember { mutableStateOf("") }
        var babyName by remember { mutableStateOf(userProfile.babyNickname) }
        var confirmed by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showDeliveryDialog = false },
            title = { Text(tr(lang, "Confirm Delivery Details", "डिलीवरी विवरण कन्फर्म करें")) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = tr(
                            lang,
                            "Your complete Pregnancy History will remain safely archived in your account.",
                            "आपका पूरा प्रेग्नेंसी इतिहास आपके अकाउंट में हमेशा सुरक्षित रहेगा।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = WellnessSage
                    )
                    IsoDatePickerField(
                        value = delDate,
                        onValueChange = { delDate = it },
                        label = tr(lang, "Delivery Date (YYYY-MM-DD)", "प्रसव की तारीख"),
                        lang = lang,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "preg_delivery_date_input"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Vaginal", "C-section", "Other").forEach { opt ->
                            FilterChip(
                                selected = delType == opt,
                                onClick = { delType = opt },
                                label = { Text(opt) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = hospital,
                        onValueChange = { hospital = it },
                        label = { Text(tr(lang, "Hospital Name", "अस्पताल का नाम")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = babyName,
                        onValueChange = { babyName = it },
                        label = { Text(tr(lang, "Baby Name (optional)", "बेबी का नाम (वैकल्पिक)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = babyWeight,
                        onValueChange = { babyWeight = it },
                        label = { Text(tr(lang, "Birth Weight kg (optional)", "जन्म वजन किग्रा (वैकल्पिक)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                        Text(
                            tr(lang, "I confirm delivery has occurred & consent to create Postpartum + Baby profile.", "मैं प्रसव की पुष्टि करती हूँ और पोस्टपार्टम प्रोफाइल बनाने की सहमति देती हूँ।"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmed && DateUtilsCompat.parseIso(delDate.trim()) != null,
                    onClick = {
                        val cleanDate = delDate.trim()
                        onConfirmDeliveryTransition(
                            JourneyProfile(
                                journeyType = JourneyType.POSTPARTUM.code,
                                status = "ACTIVE",
                                doctorName = pregnancyProfile?.doctorName.orEmpty(),
                                hospitalName = hospital,
                                bloodGroup = pregnancyProfile?.bloodGroup.orEmpty(),
                                allergies = pregnancyProfile?.allergies.orEmpty(),
                                deliveryDate = cleanDate,
                                deliveryType = delType,
                                babyDob = cleanDate,
                                babyBirthWeightKg = babyWeight,
                                babyCurrentWeightKg = babyWeight,
                                babyName = babyName,
                                feedingMethod = "Breastfeeding"
                            )
                        )
                        showDeliveryDialog = false
                    }
                ) {
                    Text(tr(lang, "Switch to Postpartum", "पोस्टपार्टम शुरू करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeliveryDialog = false }) {
                    Text(tr(lang, "Cancel", "रद्द करें"))
                }
            }
        )
    }

    if (showEditProfileDialog) {
        EditPregnancyDetailsDialog(
            lang = lang,
            currentProfile = pregnancyProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = onSaveJourneyProfile
        )
    }
}

/** Week-matched baby growth illustration (nearest available week asset). */
private fun babyWeekDrawable(week: Int): Int = when {
    week <= 3 -> R.drawable.baby_w02
    week <= 6 -> R.drawable.baby_w04
    week <= 10 -> R.drawable.baby_w08
    week <= 14 -> R.drawable.baby_w12
    week <= 18 -> R.drawable.baby_w16
    week <= 22 -> R.drawable.baby_w20
    week <= 26 -> R.drawable.baby_w24
    week <= 30 -> R.drawable.baby_w28
    week <= 34 -> R.drawable.baby_w32
    week <= 38 -> R.drawable.baby_w36
    else -> R.drawable.baby_w40
}

@Composable
private fun PregnancyQuickTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    sub: String,
    tag: String,
    onClick: () -> Unit,
    staggerIndex: Int = 0,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, SoftBorder),
        modifier = modifier.testTag(tag)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BrandIndigo,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = DeepPlumInk,
                textAlign = TextAlign.Center,
                softWrap = true
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MutedPlum,
                textAlign = TextAlign.Center,
                softWrap = true
            )
        }
    }
}

@Composable
fun DetailBullet(label: String, body: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun QuickGlanceChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = BrandIndigo,
                maxLines = 1
            )
        }
    }
}
