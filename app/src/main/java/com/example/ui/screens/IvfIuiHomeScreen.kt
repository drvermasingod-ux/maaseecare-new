package com.example.ui.screens

import com.example.ui.components.ProfileAvatar
import com.example.ui.components.pressAnimation
import com.example.ui.components.PressStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PregnancyCatalog
import com.example.data.model.TreatmentExpense
import com.example.ui.components.EditIvfProfileDialog
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.IvfQuickAlarmDialog
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.util.Locale

/**
 * IUI / IVF Treatment journey Home screen.
 * Matches the approved design board: treatment ring, today's focus, quick tiles,
 * 21-day treatment timeline and a single IVF Care AI entry.
 */
@Composable
fun IvfIuiHomeScreen(
    lang: AppLang,
    ivfProfile: JourneyProfile?,
    expenses: List<TreatmentExpense>,
    onOpenAiVoice: () -> Unit,
    onOpenReports: () -> Unit,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onAddExpense: (TreatmentExpense, String) -> Unit,
    onTransitionJourney: (JourneyType, JourneyProfile) -> Unit,
    userProfile: com.example.data.model.UserProfile = com.example.data.model.UserProfile(),
    reports: List<MedicalReport> = emptyList(),
    logs: List<DailyLog> = emptyList(),
    reminders: List<CareReminder> = emptyList(),
    onLaunchReportCameraFromHome: () -> Unit = onOpenReports,
    onAddReminder: (CareReminder, String) -> Unit = { _, _ -> },
    onUpsertLog: (String, DailyLog, String) -> Unit = { _, log, msg -> onAddLog(log, msg) },
    onDeleteLog: (String, String) -> Unit = { _, _ -> },
    onDeleteExpense: (String) -> Unit = {},
    onToggleGlobalPartnerConsent: (Boolean) -> Unit = {},
    onOpenEmergencySos: () -> Unit = {},
    onStatusMessage: (String) -> Unit = {}
) {
    val ivfLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.IVF_IUI.code } }
    val ivfReminders = remember(reminders) { reminders.filter { it.journeyType == JourneyType.IVF_IUI.code && !it.completed } }

    val treatmentType = ivfProfile?.treatmentType?.ifBlank { "IVF" } ?: "IVF"
    val stages = remember(treatmentType) { FertilityAndTreatmentCatalog.stagesFor(treatmentType) }
    val currentStageTitle = ivfProfile?.currentStage?.ifBlank { stages.first().titleEn } ?: stages.first().titleEn
    val progress = remember(treatmentType, currentStageTitle, ivfProfile?.treatmentStartDate, ivfLogs) {
        FertilityAndTreatmentCatalog.computeTreatmentProgress(
            treatmentType = treatmentType,
            currentStage = currentStageTitle,
            treatmentStartDateStr = ivfProfile?.treatmentStartDate.orEmpty(),
            ivfLogs = ivfLogs
        )
    }
    val currentStageObj = stages[progress.stageIndex]
    val dayNumber = progress.cycleDayCount ?: (progress.stageIndex + 1)
    val timelineDay = dayNumber.coerceIn(1, 21)

    val todayIso = remember { DateUtilsCompat.todayIso() }
    val todayLogs = remember(ivfLogs, todayIso) { ivfLogs.filter { it.dateStr == todayIso } }
    val todayWater = remember(todayLogs) { todayLogs.count { it.logType.equals("WATER", ignoreCase = true) } }
    val todayMeds = remember(todayLogs) { todayLogs.count { it.logType.equals("MEDICINE", ignoreCase = true) } }
    val todayInjections = remember(todayLogs) { todayLogs.count { it.logType.equals("INJECTION", ignoreCase = true) } }
    val nextAppointment = remember(ivfReminders) {
        ivfReminders.filter { it.reminderType == "APPOINTMENT" || it.reminderType == "TEST" }
            .sortedBy { it.dueDate }.firstOrNull()
    }
    val nextMedicine = remember(ivfReminders) {
        ivfReminders.filter { it.reminderType == "MEDICINE" || it.reminderType == "PROCEDURE" }
            .sortedBy { it.dueDate }.firstOrNull()
    }
    val firstName = remember(userProfile.fullName) {
        userProfile.fullName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Maa" }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showStageDialog by remember { mutableStateOf(false) }
    var showTransitionDialog by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }

    val timeFmt = remember { java.text.SimpleDateFormat("HH:mm", Locale.US).format(java.util.Date()) }
    val logNow: (String, String, String, String) -> Unit = { type, title, details, metric ->
        onAddLog(
            DailyLog(
                journeyType = JourneyType.IVF_IUI.code,
                logType = type,
                dateStr = todayIso,
                timeStr = timeFmt,
                title = title,
                details = details,
                metricValue = metric
            ),
            tr(lang, "$title saved", "$title सेव हो गया", "$title save ho gaya")
        )
    }

    val stageShort = remember(currentStageObj.titleEn) {
        when {
            currentStageObj.titleEn.contains("Stimulation", true) -> "Stim"
            currentStageObj.titleEn.contains("Trigger", true) -> "Trigger"
            currentStageObj.titleEn.contains("Retrieval", true) -> "ER"
            currentStageObj.titleEn.contains("Transfer", true) -> "ET"
            currentStageObj.titleEn.contains("Testing", true) -> "TWW"
            currentStageObj.titleEn.contains("Follicular", true) -> "Scan"
            currentStageObj.titleEn.contains("Consultation", true) -> "Start"
            currentStageObj.titleEn.contains("Evaluation", true) -> "Eval"
            currentStageObj.titleEn.contains("Fertilization", true) ||
                currentStageObj.titleEn.contains("Embryo", true) -> "Lab"
            else -> "Care"
        }
    }

    val isProcedureStage = remember(currentStageObj.titleEn) {
        val t = currentStageObj.titleEn
        t.contains("Stimulation", true) || t.contains("Trigger", true) ||
            t.contains("Retrieval", true) || t.contains("Transfer", true) ||
            t.contains("Evaluation", true) || t.contains("Fertilization", true)
    }
    val focusTitle = nextMedicine?.title?.takeIf { it.isNotBlank() } ?: when {
        currentStageObj.titleEn.contains("Trigger", true) -> tr(lang, "Trigger injection at clinic time", "क्लिनिक के समय ट्रिगर इंजेक्शन", "Clinic time par trigger injection")
        currentStageObj.titleEn.contains("Retrieval", true) -> tr(lang, "Egg retrieval day — follow clinic instructions", "एग रिट्रीवल दिन — क्लिनिक निर्देश पालन करें", "Egg retrieval day — clinic instructions follow karo")
        currentStageObj.titleEn.contains("Transfer", true) -> tr(lang, "Embryo transfer — rest and follow medicines", "एम्ब्रियो ट्रांसफर — आराम और दवा लें", "Embryo transfer — aaram aur dawa lo")
        currentStageObj.titleEn.contains("Testing", true) || currentStageObj.titleEn.contains("Post-transfer", true) -> tr(lang, "Take prescribed support medicines on time", "समय पर सहायक दवाएं लें", "Time par support medicines lo")
        else -> tr(lang, "Injection at evening 8 PM", "शाम 8 बजे इंजेक्शन", "Shaam 8 baje injection")
    }
    val focusSub = nextMedicine?.scheduleText?.takeIf { it.isNotBlank() } ?: tr(lang, "Follow your doctor's prescribed schedule", "डॉक्टर के बताए शेड्यूल का पालन करें", "Doctor ke schedule ka palan karo")
    val focusLogType = if (isProcedureStage) "INJECTION" else "MEDICINE"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // App bar
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ProfileAvatar(name = firstName, size = 40.dp)
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(lang, "IUI / IVF care", "IUI / IVF देखभाल", "IUI / IVF care"),
                    color = DsInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tr(lang, "Day", "दिन", "Day")} $dayNumber · ${currentStageObj.localizedTitle(lang)}",
                    color = DsMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onOpenReports,
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, DsBorder),
                modifier = Modifier.size(48.dp).testTag("ivf_home_notifications_btn").pressAnimation(PressStyle.TILT)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = "Reminders", tint = DsIndigo, modifier = Modifier.size(17.dp))
                }
            }
        }

        // Hero: treatment ring + stage details
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(DsBlush)
                .border(1.dp, DsBorder, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    DsPill(
                        text = "$treatmentType / $treatmentType",
                        bg = DsIndigoLight,
                        fg = DsIndigo,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${tr(lang, "Day", "दिन", "Day")} $dayNumber · ${currentStageObj.localizedTitle(lang)}",
                        color = DsInk,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 24.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentStageObj.localizedInfo(lang),
                        color = DsMuted,
                        fontSize = 11.sp,
                        lineHeight = 12.5.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, DsBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = DsIndigo, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (nextAppointment != null) {
                                    tr(lang, "Next scan · ${DateUtilsCompat.formatDisplay(nextAppointment.dueDate)}", "अगला स्कैन · ${DateUtilsCompat.formatDisplay(nextAppointment.dueDate)}", "Next scan · ${DateUtilsCompat.formatDisplay(nextAppointment.dueDate)}")
                                } else {
                                    tr(lang, "Next scan · not scheduled", "अगला स्कैन · तय नहीं", "Next scan · not scheduled")
                                },
                                color = DsInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.size(124.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(124.dp)) {
                        val stroke = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(
                            color = Color(0xFFE3D8FF),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            color = DsRose,
                            startAngle = -90f,
                            sweepAngle = 360f * progress.completionFraction,
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            color = DsSage,
                            startAngle = -90f + 360f * (progress.completionFraction * 0.65f),
                            sweepAngle = 360f * (progress.completionFraction * 0.35f),
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            color = Color(0xFF673DE6),
                            startAngle = -90f + 360f * (progress.completionFraction * 0.85f),
                            sweepAngle = 360f * (progress.completionFraction * 0.15f),
                            useCenter = false,
                            style = stroke
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Day $dayNumber",
                            color = DsInk,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stageShort.uppercase(),
                            color = DsRoseDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }

        // Progress bar
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFFEFEAF8))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.completionFraction.coerceIn(0.05f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(DsIndigo)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = tr(lang, "Day $dayNumber of 21", "दिन $dayNumber / 21", "Day $dayNumber of 21"),
                    color = DsMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr(lang, "${(21 - timelineDay).coerceAtLeast(0)} days to go", "${(21 - timelineDay).coerceAtLeast(0)} दिन बाकी", "${(21 - timelineDay).coerceAtLeast(0)} days to go"),
                    color = DsMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Today's focus
        DsCard(padding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Today's focus", "आज का फोकस", "Aaj ka focus"),
                    color = DsInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                DsPill(
                    text = tr(lang, "Injection day", "इंजेक्शन दिन", "Injection day"),
                    bg = DsSageBg,
                    fg = DsSage
                )
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DsIvory,
                border = BorderStroke(1.dp, DsBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(DsIndigoLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("8", color = DsIndigo, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = focusTitle,
                            color = DsInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = focusSub,
                            color = DsMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = { logNow(focusLogType, focusTitle, focusSub, focusLogType) },
                        shape = RoundedCornerShape(9.dp),
                        color = DsIndigoLight,
                        modifier = Modifier.testTag("ivf_home_focus_log").pressAnimation(PressStyle.SQUEEZE)
                    ) {
                        Text(
                            text = tr(lang, "Log", "लॉग", "Log"),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = DsIndigo,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Quick tiles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IvfQuickTile(
                icon = Icons.Filled.WaterDrop,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Water", "पानी", "Water"),
                sub = tr(lang, "$todayWater / 8 glass", "$todayWater / 8 गिलास", "$todayWater / 8 glass"),
                onClick = { logNow("WATER", "Water", "1 glass", "250 ml") },
                pressStyle = PressStyle.LIFT,
                modifier = Modifier.weight(1f)
            )
            IvfQuickTile(
                icon = Icons.Filled.Medication,
                tint = DsRose,
                bg = DsRoseLight,
                title = tr(lang, "Medicines", "दवाएं", "Medicines"),
                sub = tr(lang, "$todayMeds / 3 today", "$todayMeds / 3 आज", "$todayMeds / 3 today"),
                onClick = { logNow("MEDICINE", "Medicine", "", "Medicine") },
                pressStyle = PressStyle.SCALE,
                modifier = Modifier.weight(1f)
            )
            IvfQuickTile(
                icon = Icons.Filled.Vaccines,
                tint = DsAmber,
                bg = DsAmberBg,
                title = tr(lang, "Injections", "इंजेक्शन", "Injections"),
                sub = if (todayInjections > 0) tr(lang, "$todayInjections logged", "$todayInjections लॉग", "$todayInjections logged") else tr(lang, "Log now", "लॉग करें", "Log now"),
                onClick = { logNow("INJECTION", "Injection", "", "Injection") },
                pressStyle = PressStyle.BOUNCE,
                modifier = Modifier.weight(1f)
            )
            IvfQuickTile(
                icon = Icons.Filled.Alarm,
                tint = DsSage,
                bg = DsSageBg,
                title = tr(lang, "Appointments", "अपॉइंटमेंट", "Appointments"),
                sub = if (nextAppointment != null) DateUtilsCompat.formatDisplay(nextAppointment.dueDate) else tr(lang, "Add", "जोड़ें", "Add"),
                onClick = { showAlarmDialog = true },
                pressStyle = PressStyle.TILT,
                modifier = Modifier.weight(1f)
            )
        }

        // Treatment timeline 1-21 days
        DsCard(padding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Treatment timeline · this cycle", "ट्रीटमेंट टाइमलाइन · यह साइकिल", "Treatment timeline · is cycle"),
                    color = DsInk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                DsPill(text = "21 ${tr(lang, "days", "दिन", "days")}", bg = DsIndigoLight, fg = DsIndigo)
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..21).chunked(7).forEach { rowDays ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        rowDays.forEach { d ->
                            val bg = when {
                                d in 1..9 -> DsRoseLight
                                d in 10..11 -> DsAmberBg
                                d in 12..14 -> DsSageBg
                                d in 15..18 -> Color(0xFFEDE9FF)
                                else -> Color(0xFFF4F1FB)
                            }
                            val isToday = d == timelineDay
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(25.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isToday) DsIndigo else bg)
                                    .border(1.dp, DsBorder, RoundedCornerShape(7.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$d",
                                    color = if (isToday) Color.White else DsInk,
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    DsRoseLight to tr(lang, "Stimulation", "स्टिमुलेशन", "Stimulation"),
                    DsAmberBg to tr(lang, "Trigger", "ट्रिगर", "Trigger"),
                    DsSageBg to tr(lang, "Retrieval", "रिट्रीवल", "Retrieval"),
                    Color(0xFFEDE9FF) to tr(lang, "Transfer", "ट्रांसफर", "Transfer"),
                    DsIndigo to tr(lang, "Today", "आज", "Aaj")
                ).forEach { (c, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(c))
                        Spacer(Modifier.width(3.dp))
                        Text(label, color = DsMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Single AI entry
        Surface(
            onClick = onOpenAiVoice,
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth().testTag("ivf_home_ai_card").pressAnimation(PressStyle.POP)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DsIndigo)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "Ask IVF Care AI", "IVF Care AI से पूछें", "Ask IVF Care AI"),
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(lang, "Voice or chat · in your language", "वॉइस या चैट · आपकी भाषा में", "Voice ya chat · apni bhasha me"),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        // Treatment & journey settings
        DsCard(padding = 12.dp) {
            Text(
                text = tr(lang, "Treatment & journey settings", "ट्रीटमेंट और यात्रा सेटिंग्स", "Treatment & journey settings"),
                color = DsInk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IvfSmallAction(
                    icon = Icons.Filled.Edit,
                    label = tr(lang, "Edit treatment", "ट्रीटमेंट बदलें", "Edit treatment"),
                    onClick = { showEditProfileDialog = true },
                    modifier = Modifier.weight(1f)
                )
                IvfSmallAction(
                    icon = Icons.Filled.SwapHoriz,
                    label = tr(lang, "Update stage", "स्टेज बदलें", "Update stage"),
                    onClick = { showStageDialog = true },
                    modifier = Modifier.weight(1f)
                )
                IvfSmallAction(
                    icon = Icons.Filled.CalendarMonth,
                    label = tr(lang, "Switch journey", "यात्रा बदलें", "Switch journey"),
                    onClick = { showTransitionDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }

    if (showEditProfileDialog) {
        EditIvfProfileDialog(
            lang = lang,
            profile = ivfProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveJourneyProfile(updated)
                showEditProfileDialog = false
            }
        )
    }

    if (showAlarmDialog) {
        IvfQuickAlarmDialog(
            lang = lang,
            treatmentType = treatmentType,
            onDismiss = { showAlarmDialog = false },
            onAddReminder = { rem, msg ->
                onAddReminder(rem, msg)
                showAlarmDialog = false
            }
        )
    }

    if (showStageDialog) {
        var pickedStage by remember(currentStageObj.titleEn) { mutableStateOf(currentStageObj.titleEn) }
        var stageNotes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStageDialog = false },
            title = { Text(tr(lang, "Update Treatment Stage", "ट्रीटमेंट स्टेज अपडेट करें", "Treatment stage update karo")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr(lang, "Confirm your current stage with your doctor.", "अपने डॉक्टर से मौजूदा स्टेज की पुष्टि करें।", "Apne doctor se current stage confirm karo."),
                        color = DsMuted,
                        fontSize = 11.sp
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        stages.forEach { st ->
                            val selected = pickedStage.equals(st.titleEn, ignoreCase = true)
                            Surface(
                                onClick = { pickedStage = st.titleEn },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) DsIndigoLight else DsIvory,
                                border = BorderStroke(1.dp, if (selected) DsIndigo else DsBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${st.order}. ${st.localizedTitle(lang)}",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                    color = if (selected) DsIndigo else DsInk,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = stageNotes,
                        onValueChange = { stageNotes = it },
                        label = { Text(tr(lang, "Doctor / Clinic Notes (optional)", "डॉक्टर / क्लिनिक नोट्स (वैकल्पिक)", "Doctor / Clinic notes (optional)"), fontSize = 11.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val base = ivfProfile ?: JourneyProfile(journeyType = JourneyType.IVF_IUI.code, treatmentType = treatmentType)
                        onSaveJourneyProfile(base.copy(currentStage = pickedStage))
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.IVF_IUI.code,
                                logType = "STAGE_UPDATE",
                                dateStr = DateUtilsCompat.todayIso(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = "$treatmentType Stage: $pickedStage",
                                details = stageNotes
                            ),
                            tr(lang, "Stage updated to $pickedStage", "स्टेज अपडेट हो गया", "Stage update ho gaya")
                        )
                        showStageDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DsIndigo)
                ) {
                    Text(tr(lang, "Confirm Stage", "स्टेज कन्फर्म करें", "Confirm stage"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStageDialog = false }) { Text(tr(lang, "Cancel", "रद्द", "Cancel")) }
            }
        )
    }

    if (showTransitionDialog) {
        var target by remember { mutableStateOf(JourneyType.PREGNANT) }
        var lmpDate by remember { mutableStateOf(todayIso) }
        var confirmed by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showTransitionDialog = false },
            title = { Text(tr(lang, "Confirm Journey Transition", "अगला चरण कन्फर्म करें", "Journey transition confirm karo")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = target == JourneyType.PREGNANT,
                            onClick = { target = JourneyType.PREGNANT },
                            label = { Text(tr(lang, "I'm Pregnant", "गर्भवती हूँ", "I'm Pregnant")) }
                        )
                        FilterChip(
                            selected = target == JourneyType.CONCEIVE,
                            onClick = { target = JourneyType.CONCEIVE },
                            label = { Text(tr(lang, "Trying to Conceive", "प्रयास जारी", "Trying to Conceive")) }
                        )
                    }
                    if (target == JourneyType.PREGNANT) {
                        IsoDatePickerField(
                            value = lmpDate,
                            onValueChange = { lmpDate = it },
                            label = tr(lang, "Reference LMP / Transfer Date", "LMP / संदर्भ तारीख", "Reference LMP / Transfer date"),
                            lang = lang,
                            testTag = "ivf_transition_lmp_input",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                        Text(
                            tr(lang, "Confirm transition (all $treatmentType history stays saved)", "कन्फर्म करें (सारा पिछला डेटा सुरक्षित रहेगा)", "Confirm karo (saara $treatmentType history saved rahega)"),
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {
                val isValidTarget = target != JourneyType.PREGNANT || DateUtilsCompat.parseIso(lmpDate.trim()) != null
                Button(
                    enabled = confirmed && isValidTarget,
                    onClick = {
                        val nextProfile = if (target == JourneyType.PREGNANT) {
                            JourneyProfile(
                                journeyType = JourneyType.PREGNANT.code,
                                status = "ACTIVE",
                                doctorName = ivfProfile?.doctorName.orEmpty(),
                                hospitalName = ivfProfile?.hospitalName.orEmpty(),
                                lmpDate = lmpDate,
                                eddDate = PregnancyCatalog.calculateProgress(lmpDate).computedEddDate
                            )
                        } else {
                            JourneyProfile(
                                journeyType = JourneyType.CONCEIVE.code,
                                status = "ACTIVE",
                                doctorName = ivfProfile?.doctorName.orEmpty(),
                                hospitalName = ivfProfile?.hospitalName.orEmpty(),
                                lmpDate = DateUtilsCompat.todayIso()
                            )
                        }
                        onTransitionJourney(target, nextProfile)
                        showTransitionDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DsSage)
                ) {
                    Text(tr(lang, "Confirm", "कन्फर्म करें", "Confirm"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTransitionDialog = false }) { Text(tr(lang, "Cancel", "रद्द", "Cancel")) }
            }
        )
    }
}

@Composable
private fun IvfQuickTile(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    sub: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pressStyle: PressStyle = PressStyle.SINK
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = Color.White,
        border = BorderStroke(1.dp, DsBorder),
        modifier = modifier.height(82.dp).pressAnimation(pressStyle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            }
            Text(title, color = DsInk, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(sub, color = DsMuted, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun IvfSmallAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = DsIvory,
        border = BorderStroke(1.dp, DsBorder),
        modifier = modifier.pressAnimation(PressStyle.SLIDE)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = DsIndigo, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = DsIndigo, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
