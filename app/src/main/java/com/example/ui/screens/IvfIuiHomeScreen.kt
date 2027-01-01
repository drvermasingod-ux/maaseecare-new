package com.example.ui.screens

import com.example.ui.components.ProfileAvatar
import com.example.ui.components.pressAnimation
import com.example.ui.components.PressStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material.icons.outlined.WaterDrop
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
 * IUI / IVF Treatment journey Home.
 * Same design as the Postpartum Mother home: warm paper, white hairline cards,
 * indigo accent, dusty rose only for stage figures, 4dp rhythm and 12sp minimum meta.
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

    val stageShort = remember(currentStageObj.titleEn, lang) {
        when {
            currentStageObj.titleEn.contains("Stimulation", true) -> tr(lang, "Stimulation", "स्टिमुलेशन", "Stimulation")
            currentStageObj.titleEn.contains("Trigger", true) -> tr(lang, "Trigger", "ट्रिगर", "Trigger")
            currentStageObj.titleEn.contains("Retrieval", true) -> tr(lang, "Retrieval", "रिट्रीवल", "Retrieval")
            currentStageObj.titleEn.contains("Transfer", true) -> tr(lang, "Transfer", "ट्रांसफर", "Transfer")
            currentStageObj.titleEn.contains("Testing", true) -> tr(lang, "Two-week wait", "प्रतीक्षा", "Two-week wait")
            currentStageObj.titleEn.contains("Follicular", true) -> tr(lang, "Follicular scan", "फॉलिक्युलर स्कैन", "Follicular scan")
            currentStageObj.titleEn.contains("Consultation", true) -> tr(lang, "Consultation", "परामर्श", "Consultation")
            currentStageObj.titleEn.contains("Evaluation", true) -> tr(lang, "Evaluation", "जांच", "Evaluation")
            currentStageObj.titleEn.contains("Fertilization", true) ||
                currentStageObj.titleEn.contains("Embryo", true) -> tr(lang, "Embryo lab", "एम्ब्रियो लैब", "Embryo lab")
            else -> tr(lang, "Care", "देखभाल", "Care")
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
    val focusTag = if (isProcedureStage) {
        tr(lang, "Procedure day", "प्रक्रिया दिन", "Procedure day")
    } else {
        tr(lang, "Medicine day", "दवा दिन", "Medicine day")
    }
    val nextScanLabel = if (nextAppointment != null) {
        tr(lang, "Next scan · ${DateUtilsCompat.formatDisplay(nextAppointment.dueDate)}", "अगला स्कैन · ${DateUtilsCompat.formatDisplay(nextAppointment.dueDate)}", "Next scan · ${DateUtilsCompat.formatDisplay(nextAppointment.dueDate)}")
    } else {
        tr(lang, "Next scan · not scheduled", "अगला स्कैन · तय नहीं", "Next scan · not scheduled")
    }
    val appointmentValue = nextAppointment?.dueDate?.takeIf { it.isNotBlank() }
        ?.let { DateUtilsCompat.formatDisplay(it).take(6) }
        ?: tr(lang, "Add", "जोड़ें", "Add")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PpPage)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App bar: screen name, not a greeting.
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ProfileAvatar(name = firstName, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(lang, "IUI / IVF care", "IUI / IVF देखभाल", "IUI / IVF care"),
                    color = PpInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tr(lang, "Day", "दिन", "Day")} $dayNumber · ${currentStageObj.localizedTitle(lang)}",
                    color = PpMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onOpenReports,
                shape = RoundedCornerShape(12.dp),
                color = PpCard,
                border = BorderStroke(1.dp, PpHairline),
                modifier = Modifier.size(48.dp).testTag("ivf_home_notifications_btn").pressAnimation(PressStyle.TILT)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = tr(lang, "Reminders and reports", "रिमाइंडर और रिपोर्ट", "Reminders aur reports"),
                        tint = PpSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Hero: day, stage and the treatment ring.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PpCard)
                .border(1.dp, PpHairline, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = tr(lang, "$treatmentType cycle", "$treatmentType साइकिल", "$treatmentType cycle"),
                        color = PpMuted,
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                    Text(
                        text = "${tr(lang, "Day", "दिन", "Day")} $dayNumber · ${currentStageObj.localizedTitle(lang)}",
                        color = PpInk,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 26.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentStageObj.localizedInfo(lang),
                        color = PpSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = nextScanLabel,
                        color = PpRose,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(112.dp)) {
                        val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(color = PpRaised, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
                        drawArc(color = PpAccent, startAngle = -90f, sweepAngle = 360f * progress.completionFraction.coerceIn(0f, 1f), useCenter = false, style = stroke)
                        if (progress.completionFraction > 0.65f) {
                            drawArc(color = PpRose, startAngle = -90f + 360f * (progress.completionFraction * 0.65f), sweepAngle = 360f * (progress.completionFraction * 0.35f), useCenter = false, style = stroke)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${tr(lang, "Day", "दिन", "Day")} $dayNumber",
                            color = PpInk,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = stageShort,
                            color = PpMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(PpRaised)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.completionFraction.coerceIn(0.04f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(PpAccent)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = tr(lang, "Day $dayNumber of 21", "दिन $dayNumber / 21", "Day $dayNumber of 21"),
                        color = PpMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = tr(lang, "${(21 - timelineDay).coerceAtLeast(0)} days to go", "${(21 - timelineDay).coerceAtLeast(0)} दिन बाकी", "${(21 - timelineDay).coerceAtLeast(0)} days to go"),
                        color = PpSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Today's focus
        PpCardBox {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Today's focus", "आज का फोकस", "Aaj ka focus"),
                    color = PpInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = focusTag,
                    color = PpSage,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PpRaised)
                    .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PpCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (focusLogType == "INJECTION") Icons.Outlined.Vaccines else Icons.Outlined.Medication,
                        contentDescription = null,
                        tint = PpAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = focusTitle,
                        color = PpInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = focusSub,
                        color = PpMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = { logNow(focusLogType, focusTitle, focusSub, focusLogType) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ivf_home_focus_log").pressAnimation(PressStyle.SQUEEZE)
                ) {
                    Text(
                        text = tr(lang, "Log", "लॉग", "Log"),
                        color = PpAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Today: one quiet summary card, tap any figure to log or add.
        PpCardBox(padding = 12.dp) {
            Text(
                text = tr(lang, "Today", "आज", "Aaj"),
                color = PpInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PpMetric(
                    icon = Icons.Outlined.WaterDrop,
                    value = "$todayWater/8",
                    label = tr(lang, "Water", "पानी", "Water"),
                    onClick = { logNow("WATER", "Water", "1 glass", "250 ml") },
                    modifier = Modifier.weight(1f)
                )
                PpMetric(
                    icon = Icons.Outlined.Medication,
                    value = "$todayMeds/3",
                    label = tr(lang, "Medicines", "दवाएं", "Medicines"),
                    onClick = { logNow("MEDICINE", "Medicine", "", "Medicine") },
                    modifier = Modifier.weight(1f)
                )
                PpMetric(
                    icon = Icons.Outlined.Vaccines,
                    value = todayInjections.toString(),
                    label = tr(lang, "Injections", "इंजेक्शन", "Injections"),
                    onClick = { logNow("INJECTION", "Injection", "", "Injection") },
                    modifier = Modifier.weight(1f)
                )
                PpMetric(
                    icon = Icons.Outlined.CalendarMonth,
                    value = appointmentValue,
                    label = tr(lang, "Appointments", "अपॉइंटमेंट", "Appointments"),
                    onClick = { showAlarmDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Treatment timeline · 21 days
        PpCardBox {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Treatment timeline", "ट्रीटमेंट टाइमलाइन", "Treatment timeline"),
                    color = PpInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr(lang, "21 days", "21 दिन", "21 days"),
                    color = PpMuted,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..21).chunked(7).forEach { rowDays ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        rowDays.forEach { d ->
                            val bg = when {
                                d in 1..9 -> PpRoseSoft
                                d in 10..11 -> Color(0xFFFBF1DE)
                                d in 12..14 -> PpSageSoft
                                d in 15..18 -> PpAccentSoft
                                else -> PpRaised
                            }
                            val isToday = d == timelineDay
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isToday) PpInk else bg)
                                    .border(1.dp, if (isToday) PpInk else PpHairline, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$d",
                                    color = if (isToday) Color.White else PpSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    PpRoseSoft to tr(lang, "Stimulation", "स्टिमुलेशन", "Stimulation"),
                    Color(0xFFFBF1DE) to tr(lang, "Trigger", "ट्रिगर", "Trigger"),
                    PpSageSoft to tr(lang, "Retrieval", "रिट्रीवल", "Retrieval")
                ).forEach { (c, label) ->
                    LegendItem(color = c, label = label)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    PpAccentSoft to tr(lang, "Transfer", "ट्रांसफर", "Transfer"),
                    PpInk to tr(lang, "Today", "आज", "Today")
                ).forEach { (c, label) ->
                    LegendItem(color = c, label = label)
                }
            }
        }

        // One quiet AI entry: solid accent, no gradient, glow or sparkle.
        Surface(
            onClick = onOpenAiVoice,
            shape = RoundedCornerShape(16.dp),
            color = PpAccent,
            modifier = Modifier.fillMaxWidth().testTag("ivf_home_ai_card").pressAnimation(PressStyle.POP)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "IVF Care AI", "IVF Care AI", "IVF Care AI"),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tr(lang, "Ask about stages, medicines or scans", "स्टेज, दवाएं या स्कैन पूछें", "Stages, medicines ya scans poochho"),
                        color = Color.White.copy(alpha = 0.84f),
                        fontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Treatment and journey settings
        PpCardBox {
            Text(
                text = tr(lang, "Treatment and journey", "ट्रीटमेंट और यात्रा", "Treatment aur journey"),
                color = PpInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            PpRow(
                icon = Icons.Outlined.Edit,
                title = tr(lang, "Edit treatment", "ट्रीटमेंट बदलें", "Edit treatment"),
                sub = tr(lang, "Treatment type, clinic and start date", "ट्रीटमेंट प्रकार, क्लिनिक और शुरू तारीख", "Treatment type, clinic aur start date"),
                onClick = { showEditProfileDialog = true }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.SwapHoriz,
                title = tr(lang, "Update stage", "स्टेज बदलें", "Update stage"),
                sub = tr(lang, "Current: ${currentStageObj.localizedTitle(lang)}", "अभी: ${currentStageObj.localizedTitle(lang)}", "Abhi: ${currentStageObj.localizedTitle(lang)}"),
                onClick = { showStageDialog = true }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.CalendarMonth,
                title = tr(lang, "Switch journey", "यात्रा बदलें", "Switch journey"),
                sub = tr(lang, "Move to I'm Pregnant or Try to Conceive", "I'm Pregnant या Try to Conceive पर जाएं", "I'm Pregnant ya Try to Conceive par jao"),
                onClick = { showTransitionDialog = true }
            )
        }
        Spacer(Modifier.height(8.dp))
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
            title = { Text(tr(lang, "Update treatment stage", "ट्रीटमेंट स्टेज अपडेट करें", "Treatment stage update karo")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = tr(lang, "Confirm your current stage with your doctor.", "अपने डॉक्टर से मौजूदा स्टेज की पुष्टि करें।", "Apne doctor se current stage confirm karo."),
                        color = PpMuted,
                        fontSize = 13.sp
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.verticalScroll(rememberScrollState())
                    ) {
                        stages.forEach { st ->
                            val selected = pickedStage.equals(st.titleEn, ignoreCase = true)
                            Surface(
                                onClick = { pickedStage = st.titleEn },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) PpAccentSoft else PpPage,
                                border = BorderStroke(1.dp, if (selected) PpAccent else PpHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${st.order}. ${st.localizedTitle(lang)}",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    color = if (selected) PpAccent else PpInk,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = stageNotes,
                        onValueChange = { stageNotes = it },
                        label = { Text(tr(lang, "Doctor / Clinic Notes (optional)", "डॉक्टर / क्लिनिक नोट्स (वैकल्पिक)", "Doctor / Clinic notes (optional)"), fontSize = 13.sp) },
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
                    colors = ButtonDefaults.buttonColors(containerColor = PpAccent)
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
            title = { Text(tr(lang, "Confirm journey transition", "अगला चरण कन्फर्म करें", "Journey transition confirm karo")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            fontSize = 13.sp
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
                    colors = ButtonDefaults.buttonColors(containerColor = PpSage)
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
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, color = PpMuted, fontSize = 12.sp, maxLines = 1)
    }
}
