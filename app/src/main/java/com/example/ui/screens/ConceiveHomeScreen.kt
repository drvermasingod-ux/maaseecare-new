package com.example.ui.screens

import com.example.ui.components.ProfileAvatar
import com.example.ui.components.pressAnimation
import com.example.ui.components.PressStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.model.CycleDayKind
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PregnancyCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.EditFertilityProfileDialog
import com.example.ui.components.IvfBridgeDialog
import com.example.ui.components.IsoDatePickerField
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.util.Locale

/**
 * Try to Conceive (CONCEIVE journey) Home screen.
 * Matches the approved design board: cycle hero ring, today's focus, quick tiles,
 * cycle calendar and a single Conceive AI entry.
 */
@Composable
fun ConceiveHomeScreen(
    lang: AppLang,
    fertilityProfile: JourneyProfile?,
    reports: List<MedicalReport>,
    logs: List<DailyLog>,
    onOpenAiVoice: () -> Unit,
    onOpenReports: () -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onConfirmPregnancyTransition: (JourneyProfile) -> Unit,
    userProfile: UserProfile = UserProfile(),
    reminders: List<CareReminder> = emptyList(),
    onLaunchReportCameraFromHome: () -> Unit = onOpenReports,
    onStatusMessage: (String) -> Unit = {},
    onDeleteLog: (String, String) -> Unit = { _, _ -> },
    onToggleGlobalPartnerConsent: (Boolean) -> Unit = {},
    onTransitionToIvf: (JourneyProfile) -> Unit = {}
) {
    val ttcLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.CONCEIVE.code } }
    val ttcReminders = remember(reminders) { reminders.filter { it.journeyType == JourneyType.CONCEIVE.code && !it.completed } }

    val lmp = fertilityProfile?.lmpDate.orEmpty()
    val cycleLen = (fertilityProfile?.cycleLengthDays ?: 28L).toInt()
    val periodDur = (fertilityProfile?.periodDurationDays ?: 5L).toInt()

    val analysis = remember(lmp, cycleLen, periodDur, ttcLogs) {
        FertilityAndTreatmentCatalog.computeAdaptiveCycleAnalysis(
            lmpDateStr = lmp,
            defaultCycleDays = cycleLen,
            periodDurationDays = periodDur,
            ttcLogs = ttcLogs
        )
    }
    val estimate = analysis.estimate
    val len = analysis.effectiveCycleLengthDays
    val pDur = analysis.periodDurationDays
    val ovDay = (len - 14).coerceIn(8, len - 5) + 1
    val fertileStart = (ovDay - 5).coerceAtLeast(pDur + 1)
    val fertileEnd = (ovDay + 1).coerceAtMost(len - 1)

    val todayIso = remember { DateUtilsCompat.todayIso() }
    val todayLogs = remember(ttcLogs, todayIso) { ttcLogs.filter { it.dateStr == todayIso } }
    val todayWater = remember(todayLogs) { todayLogs.count { it.logType.equals("WATER", ignoreCase = true) } }
    val folicDone = remember(todayLogs) { todayLogs.any { it.logType.equals("MEDICINE", ignoreCase = true) } }
    val latestBbt = remember(ttcLogs) {
        ttcLogs.filter { it.logType.equals("BBT", ignoreCase = true) && it.metricValue.isNotBlank() }
            .sortedByDescending { it.dateStr + it.timeStr }
            .firstOrNull()?.metricValue.orEmpty()
    }
    val opkLoggedToday = remember(todayLogs) { todayLogs.any { it.logType.equals("OPK", ignoreCase = true) || it.logType.equals("OVULATION", ignoreCase = true) } }

    val firstName = remember(userProfile.fullName) {
        userProfile.fullName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Maa" }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPartnerDialog by remember { mutableStateOf(false) }
    var showPregTransitionDialog by remember { mutableStateOf(false) }
    var showIvfBridgeDialog by remember { mutableStateOf(false) }

    val timeFmt = remember { java.text.SimpleDateFormat("HH:mm", Locale.US).format(java.util.Date()) }

    val logNow: (String, String, String, String) -> Unit = { type, title, details, metric ->
        onAddLog(
            DailyLog(
                journeyType = JourneyType.CONCEIVE.code,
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

    // Today's focus text and action
    val nextReminder = remember(ttcReminders) {
        ttcReminders.sortedBy { it.dueDate }.firstOrNull()
    }
    val isFertile = analysis.currentPhase == com.example.data.model.CyclePhase.OVULATION
    val focusTitle: String
    val focusSub: String
    val focusTag: String
    val focusLogType: String
    val focusMetric: String
    when {
        isFertile -> {
            focusTitle = tr(lang, "Take LH test (OPK)", "LH टेस्ट (OPK) करें", "LH test (OPK) karo")
            focusSub = tr(lang, "Evening 8 PM · drink less water for 2 hours", "शाम 8 बजे · 2 घंटे पानी कम", "Shaam 8 baje · 2 ghante paani kam")
            focusTag = tr(lang, "Peak day", "सर्वोत्तम दिन", "Peak day")
            focusLogType = "OPK"
            focusMetric = "OPK"
        }
        analysis.currentPhase == com.example.data.model.CyclePhase.MENSTRUAL -> {
            focusTitle = tr(lang, "Rest well and take iron-rich food", "आराम करें और आयरन युक्त भोजन लें", "Aaram karo aur iron-rich khana lo")
            focusSub = tr(lang, "New cycle has started. Keep warm and hydrated.", "नया साइकिल शुरू हुआ है। गर्म रहें और पानी पिएं।", "Naya cycle shuru hua hai. Garam raho aur paani piyo.")
            focusTag = tr(lang, "Period", "पीरियड", "Period")
            focusLogType = "NOTE"
            focusMetric = ""
        }
        analysis.currentPhase == com.example.data.model.CyclePhase.FOLLICULAR -> {
            focusTitle = tr(lang, "Take folic acid and prep OPK kits", "फोलिक एसिड लें और OPK किट तैयार रखें", "Folic acid lo aur OPK kit ready rakho")
            focusSub = tr(lang, "Egg is growing. Balanced diet and sleep help.", "अंडा विकसित हो रहा है। संतुलित आहार और नींद सहायक है।", "Egg badh raha hai. Balanced diet aur neend madad karti hai.")
            focusTag = tr(lang, "Build phase", "फॉलिक्युलर", "Build phase")
            focusLogType = "MEDICINE"
            focusMetric = "Folic acid"
        }
        else -> {
            focusTitle = tr(lang, "Note BBT in the morning", "सुबह BBT नोट करें", "Subah BBT note karo")
            focusSub = tr(lang, "Two-week wait. Stay calm, test after missed period.", "प्रतीक्षा का समय। शांत रहें, पीरियड मिस होने पर टेस्ट करें।", "Intezaar ka samay. Shant raho, period miss hone par test karo.")
            focusTag = tr(lang, "Two-week wait", "प्रतीक्षा", "Two-week wait")
            focusLogType = "BBT"
            focusMetric = "36.5 °C"
        }
    }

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
                    text = tr(lang, "Try to Conceive", "गर्भधारण की कोशिश", "Try to Conceive"),
                    color = DsInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tr(lang, "Track cycle, fertile days and tests", "साइकिल, फर्टाइल दिन और टेस्ट ट्रैक करें", "Cycle, fertile days aur tests track karo"),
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
                modifier = Modifier.size(48.dp).testTag("ttc_home_notifications_btn").pressAnimation(PressStyle.TILT)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = "Reminders", tint = DsIndigo, modifier = Modifier.size(17.dp))
                }
            }
        }

        // Hero: cycle ring + day details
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
                        text = tr(lang, "TRYING TO CONCEIVE", "गर्भधारण की कोशिश", "TRYING TO CONCEIVE"),
                        bg = DsRoseLight,
                        fg = DsRoseDark,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "${tr(lang, "Cycle Day", "साइकिल दिन", "Cycle Day")} ${estimate.cycleDay}",
                        color = DsInk,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 27.sp
                    )
                    Text(
                        text = when (analysis.currentPhase) {
                            com.example.data.model.CyclePhase.OVULATION -> tr(lang, "Fertile window — ovulation in ${analysis.daysToOvulation.coerceAtLeast(0)} day(s)", "फर्टाइल विंडो — ओव्यूलेशन ${analysis.daysToOvulation.coerceAtLeast(0)} दिन में", "Fertile window — ovulation ${analysis.daysToOvulation.coerceAtLeast(0)} din me")
                            com.example.data.model.CyclePhase.MENSTRUAL -> tr(lang, "Period days — rest and recover", "पीरियड के दिन — आराम करें", "Period days — aaram karo")
                            com.example.data.model.CyclePhase.FOLLICULAR -> tr(lang, "Egg is growing — fertile window soon", "अंडा विकसित हो रहा है — फर्टाइल विंडो जल्द", "Egg badh raha hai — fertile window jaldi")
                            com.example.data.model.CyclePhase.LUTEAL -> tr(lang, "Two-week wait — stay calm", "दो सप्ताह की प्रतीक्षा — शांत रहें", "Two-week wait — shant raho")
                        },
                        color = DsMuted,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        maxLines = 2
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
                                text = tr(lang, "Next period · ${DateUtilsCompat.formatDisplay(estimate.estimatedNextPeriod)}", "अगला पीरियड · ${DateUtilsCompat.formatDisplay(estimate.estimatedNextPeriod)}", "Next period · ${DateUtilsCompat.formatDisplay(estimate.estimatedNextPeriod)}"),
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
                            sweepAngle = 360f * pDur / len,
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            color = DsSage,
                            startAngle = -90f + 360f * (fertileStart - 1) / len,
                            sweepAngle = 360f * (fertileEnd - fertileStart + 1) / len,
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            color = Color(0xFF673DE6),
                            startAngle = -90f + 360f * (ovDay - 1) / len,
                            sweepAngle = 360f / len,
                            useCenter = false,
                            style = stroke
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "CD ${estimate.cycleDay}",
                            color = DsInk,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (analysis.currentPhase) {
                                com.example.data.model.CyclePhase.OVULATION -> tr(lang, "FERTILE", "फर्टाइल", "FERTILE")
                                com.example.data.model.CyclePhase.MENSTRUAL -> tr(lang, "PERIOD", "पीरियड", "PERIOD")
                                com.example.data.model.CyclePhase.FOLLICULAR -> tr(lang, "BUILD", "बिल्ड", "BUILD")
                                com.example.data.model.CyclePhase.LUTEAL -> tr(lang, "WAIT", "वेट", "WAIT")
                            },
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
                        .fillMaxWidth((estimate.cycleDay.toFloat() / len.toFloat()).coerceIn(0.05f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(DsIndigo)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = tr(lang, "Day ${estimate.cycleDay} of $len", "दिन ${estimate.cycleDay} / $len", "Day ${estimate.cycleDay} of $len"),
                    color = DsMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr(lang, "${(len - estimate.cycleDay).coerceAtLeast(0)} days to go", "${(len - estimate.cycleDay).coerceAtLeast(0)} दिन बाकी", "${(len - estimate.cycleDay).coerceAtLeast(0)} days to go"),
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
                DsPill(text = focusTag, bg = DsSageBg, fg = DsSage)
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
                            text = nextReminder?.title?.takeIf { it.isNotBlank() } ?: focusTitle,
                            color = DsInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = nextReminder?.scheduleText?.takeIf { it.isNotBlank() } ?: focusSub,
                            color = DsMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = { logNow(focusLogType, focusTitle, focusSub, focusMetric) },
                        shape = RoundedCornerShape(9.dp),
                        color = DsIndigoLight,
                        modifier = Modifier.testTag("ttc_home_focus_log").pressAnimation(PressStyle.SQUEEZE)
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
            ConceiveQuickTile(
                icon = Icons.Filled.WaterDrop,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Water", "पानी", "Water"),
                sub = tr(lang, "$todayWater / 8 glass", "$todayWater / 8 गिलास", "$todayWater / 8 glass"),
                onClick = { logNow("WATER", "Water", "1 glass", "1") },
                pressStyle = PressStyle.LIFT,
                modifier = Modifier.weight(1f)
            )
            ConceiveQuickTile(
                icon = Icons.Filled.Thermostat,
                tint = DsRose,
                bg = DsRoseLight,
                title = tr(lang, "BBT", "BBT", "BBT"),
                sub = latestBbt.ifBlank { tr(lang, "Log BBT", "BBT लॉग करें", "Log BBT") },
                onClick = { logNow("BBT", "BBT", "", if (latestBbt.isBlank()) "36.5 °C" else latestBbt) },
                pressStyle = PressStyle.TILT,
                modifier = Modifier.weight(1f)
            )
            ConceiveQuickTile(
                icon = Icons.Filled.Biotech,
                tint = DsAmber,
                bg = DsAmberBg,
                title = tr(lang, "LH kit", "LH किट", "LH kit"),
                sub = if (opkLoggedToday) tr(lang, "Logged", "लॉग हो गया", "Logged") else tr(lang, "Log OPK", "OPK लॉग करें", "Log OPK"),
                onClick = { logNow("OPK", "LH test (OPK)", "", "OPK") },
                pressStyle = PressStyle.BOUNCE,
                modifier = Modifier.weight(1f)
            )
            ConceiveQuickTile(
                icon = Icons.Filled.Medication,
                tint = if (folicDone) DsSage else DsRoseDark,
                bg = if (folicDone) DsSageBg else DsRoseLight,
                title = tr(lang, "Folic acid", "फोलिक एसिड", "Folic acid"),
                sub = if (folicDone) tr(lang, "Taken", "ले लिया", "Taken") else tr(lang, "Pending", "बाकी", "Pending"),
                onClick = { logNow("MEDICINE", "Folic acid", "", "Folic acid") },
                pressStyle = PressStyle.SQUEEZE,
                modifier = Modifier.weight(1f)
            )
        }

        // Cycle calendar
        DsCard(padding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Cycle calendar · this cycle", "साइकिल कैलेंडर · यह साइकिल", "Cycle calendar · is cycle"),
                    color = DsInk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                DsPill(text = tr(lang, "$len days", "$len दिन", "$len days"), bg = DsIndigoLight, fg = DsIndigo)
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..len).chunked(7).forEach { rowDays ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        rowDays.forEach { d ->
                            val kind = when {
                                d <= pDur -> CycleDayKind.PERIOD
                                d == ovDay -> CycleDayKind.OVULATION
                                d in fertileStart..fertileEnd -> CycleDayKind.FERTILE
                                d > ovDay -> CycleDayKind.LUTEAL_TWW
                                else -> CycleDayKind.NORMAL
                            }
                            val bg = when (kind) {
                                CycleDayKind.PERIOD -> DsRoseLight
                                CycleDayKind.FERTILE -> DsSageBg
                                CycleDayKind.OVULATION -> Color(0xFF673DE6)
                                CycleDayKind.LUTEAL_TWW -> Color(0xFFEDE9FF)
                                else -> DsIvory
                            }
                            val isToday = d == estimate.cycleDay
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
                                    color = if (isToday || kind == CycleDayKind.OVULATION) Color.White else DsInk,
                                    fontSize = 11.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                        repeat(7 - rowDays.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                listOf(
                    DsRoseLight to tr(lang, "Period", "पीरियड", "Period"),
                    DsSageBg to tr(lang, "Fertile", "फर्टाइल", "Fertile"),
                    Color(0xFF673DE6) to tr(lang, "Ovulation", "ओव्यूलेशन", "Ovulation"),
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
            modifier = Modifier.fillMaxWidth().testTag("ttc_home_ai_card").pressAnimation(PressStyle.POP)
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
                        text = tr(lang, "Ask Conceive AI", "Conceive AI से पूछें", "Ask Conceive AI"),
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

        // Cycle & journey settings (keeps profile edits and journey switches available)
        DsCard(padding = 12.dp) {
            Text(
                text = tr(lang, "Cycle & journey settings", "साइकिल और यात्रा सेटिंग्स", "Cycle & journey settings"),
                color = DsInk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ConceiveSmallAction(
                    icon = Icons.Filled.Edit,
                    label = tr(lang, "Edit cycle", "साइकिल बदलें", "Edit cycle"),
                    onClick = { showEditProfileDialog = true },
                    modifier = Modifier.weight(1f)
                )
                ConceiveSmallAction(
                    icon = Icons.Filled.People,
                    label = tr(lang, "Partner", "पार्टनर", "Partner"),
                    onClick = { showPartnerDialog = true },
                    modifier = Modifier.weight(1f)
                )
                ConceiveSmallAction(
                    icon = Icons.Filled.CalendarMonth,
                    label = tr(lang, "Switch journey", "यात्रा बदलें", "Switch journey"),
                    onClick = { showPregTransitionDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }

    if (showEditProfileDialog) {
        EditFertilityProfileDialog(
            lang = lang,
            profile = fertilityProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveJourneyProfile(updated)
                showEditProfileDialog = false
            }
        )
    }

    if (showPartnerDialog) {
        var pName by remember { mutableStateOf(fertilityProfile?.partnerName.orEmpty()) }
        var pDob by remember { mutableStateOf(fertilityProfile?.partnerDob.orEmpty()) }
        var pHist by remember { mutableStateOf(fertilityProfile?.partnerHistory.orEmpty()) }
        var pConsent by remember {
            mutableStateOf(userProfile.partnerSharingConsent && (fertilityProfile?.partnerAccessEnabled == true))
        }
        AlertDialog(
            onDismissRequest = { showPartnerDialog = false },
            title = { Text(tr(lang, "Partner Profile & Permissions", "पार्टनर प्रोफ़ाइल और अनुमति", "Partner Profile & Permissions")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pName,
                        onValueChange = { pName = it },
                        label = { Text(tr(lang, "Partner Name", "पार्टनर का नाम", "Partner Name")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = pDob,
                        onValueChange = { pDob = it },
                        label = tr(lang, "Partner DOB (optional)", "जन्म तिथि (वैकल्पिक)", "Partner DOB (optional)"),
                        lang = lang,
                        allowBlank = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ttc_partner_dob_input"
                    )
                    OutlinedTextField(
                        value = pHist,
                        onValueChange = { pHist = it },
                        label = { Text(tr(lang, "Medical / Semen Analysis Notes", "मेडिकल / सीमन रिपोर्ट नोट्स", "Medical / Semen Analysis Notes")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = pConsent, onCheckedChange = { pConsent = it })
                        Spacer(Modifier.width(8.dp))
                        Text(
                            tr(lang, "Allow consented partner access", "पार्टनर एक्सेस अनुमति दें", "Partner access allow karo"),
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = pDob.isBlank() || DateUtilsCompat.parseIso(pDob.trim()) != null,
                    onClick = {
                        val base = fertilityProfile ?: JourneyProfile(journeyType = JourneyType.CONCEIVE.code)
                        onToggleGlobalPartnerConsent(pConsent)
                        onSaveJourneyProfile(
                            base.copy(
                                partnerName = pName.trim(),
                                partnerDob = pDob.trim(),
                                partnerHistory = pHist.trim(),
                                partnerAccessEnabled = pConsent
                            )
                        )
                        showPartnerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DsIndigo)
                ) {
                    Text(tr(lang, "Save", "सेव करें", "Save"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPartnerDialog = false }) { Text(tr(lang, "Cancel", "रद्द", "Cancel")) }
            }
        )
    }

    if (showPregTransitionDialog) {
        var newLmp by remember { mutableStateOf(fertilityProfile?.lmpDate?.ifBlank { todayIso } ?: todayIso) }
        var confirmed by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPregTransitionDialog = false },
            title = { Text(tr(lang, "Switch Journey", "यात्रा बदलें", "Switch Journey")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr(lang, "Choose what fits you now. All your records stay saved.", "अब जो सही हो वह चुनें। आपका सारा रिकॉर्ड सुरक्षित रहेगा।", "Ab jo sahi ho wo chuno. Aapka saara record saved rahega."),
                        color = DsMuted,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    OutlinedButton(
                        onClick = {
                            showPregTransitionDialog = false
                            showIvfBridgeDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(tr(lang, "Switch to IUI / IVF Care", "IUI / IVF केयर पर जाएं", "Switch to IUI / IVF Care"), fontSize = 11.sp)
                    }
                    Text(
                        text = tr(lang, "Confirm pregnancy (test / doctor confirmed)", "गर्भावस्था कन्फर्म करें (टेस्ट/डॉक्टर से पुष्टि)", "Pregnancy confirm karo (test/doctor se)"),
                        color = DsInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IsoDatePickerField(
                        value = newLmp,
                        onValueChange = { newLmp = it },
                        label = tr(lang, "LMP Date (YYYY-MM-DD)", "आखिरी पीरियड की तारीख", "LMP Date (YYYY-MM-DD)"),
                        lang = lang,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ttc_transition_lmp_input"
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                        Text(
                            tr(lang, "Pregnancy confirmed by test/doctor", "टेस्ट/डॉक्टर द्वारा पुष्टि हो चुकी है", "Test/doctor se confirm hai"),
                            fontSize = 11.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmed && DateUtilsCompat.parseIso(newLmp.trim()) != null,
                    onClick = {
                        val cleanLmp = newLmp.trim()
                        val edd = PregnancyCatalog.calculateProgress(cleanLmp).computedEddDate
                        onConfirmPregnancyTransition(
                            JourneyProfile(
                                journeyType = JourneyType.PREGNANT.code,
                                status = "ACTIVE",
                                doctorName = fertilityProfile?.doctorName.orEmpty(),
                                hospitalName = fertilityProfile?.hospitalName.orEmpty(),
                                lmpDate = cleanLmp,
                                eddDate = edd,
                                pregnancyType = "Single"
                            )
                        )
                        showPregTransitionDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DsSage)
                ) {
                    Text(tr(lang, "Start Pregnancy Care", "प्रेग्नेंसी केयर शुरू करें", "Start Pregnancy Care"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPregTransitionDialog = false }) { Text(tr(lang, "Cancel", "रद्द", "Cancel")) }
            }
        )
    }

    if (showIvfBridgeDialog) {
        IvfBridgeDialog(
            lang = lang,
            currentProfile = fertilityProfile,
            onDismiss = { showIvfBridgeDialog = false },
            onConfirmSwitch = { ivfProfile ->
                onTransitionToIvf(ivfProfile)
                showIvfBridgeDialog = false
            }
        )
    }
}

@Composable
private fun ConceiveQuickTile(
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
private fun ConceiveSmallAction(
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
