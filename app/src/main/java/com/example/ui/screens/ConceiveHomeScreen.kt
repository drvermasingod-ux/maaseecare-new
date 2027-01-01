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
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WaterDrop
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
import com.example.data.model.CycleDayKind
import com.example.data.model.CyclePhase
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
 * Try to Conceive (CONCEIVE journey) Home.
 * Same design as the Postpartum Mother home: warm paper, white hairline cards,
 * indigo accent, dusty rose only for period figures, 4dp rhythm and 12sp minimum meta.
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
    val isFertile = analysis.currentPhase == CyclePhase.OVULATION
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
        analysis.currentPhase == CyclePhase.MENSTRUAL -> {
            focusTitle = tr(lang, "Rest well and take iron-rich food", "आराम करें और आयरन युक्त भोजन लें", "Aaram karo aur iron-rich khana lo")
            focusSub = tr(lang, "New cycle has started. Keep warm and hydrated.", "नया साइकिल शुरू हुआ है। गर्म रहें और पानी पिएं।", "Naya cycle shuru hua hai. Garam raho aur paani piyo.")
            focusTag = tr(lang, "Period", "पीरियड", "Period")
            focusLogType = "NOTE"
            focusMetric = ""
        }
        analysis.currentPhase == CyclePhase.FOLLICULAR -> {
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

    val phaseLine = when (analysis.currentPhase) {
        CyclePhase.OVULATION -> tr(lang, "Fertile window — ovulation in ${analysis.daysToOvulation.coerceAtLeast(0)} day(s)", "फर्टाइल विंडो — ओव्यूलेशन ${analysis.daysToOvulation.coerceAtLeast(0)} दिन में", "Fertile window — ovulation ${analysis.daysToOvulation.coerceAtLeast(0)} din me")
        CyclePhase.MENSTRUAL -> tr(lang, "Period days — rest and recover", "पीरियड के दिन — आराम करें", "Period days — aaram karo")
        CyclePhase.FOLLICULAR -> tr(lang, "Egg is growing — fertile window soon", "अंडा विकसित हो रहा है — फर्टाइल विंडो जल्द", "Egg badh raha hai — fertile window jaldi")
        CyclePhase.LUTEAL -> tr(lang, "Two-week wait — stay calm", "दो सप्ताह की प्रतीक्षा — शांत रहें", "Two-week wait — shant raho")
    }
    val phaseShort = when (analysis.currentPhase) {
        CyclePhase.OVULATION -> tr(lang, "Fertile", "फर्टाइल", "Fertile")
        CyclePhase.MENSTRUAL -> tr(lang, "Period", "पीरियड", "Period")
        CyclePhase.FOLLICULAR -> tr(lang, "Build phase", "बिल्ड", "Build")
        CyclePhase.LUTEAL -> tr(lang, "Wait", "वेट", "Wait")
    }
    val bbtValue = latestBbt.trim().substringBefore(" ").ifBlank { "—" }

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
                    text = tr(lang, "Try to Conceive", "गर्भधारण की कोशिश", "Try to Conceive"),
                    color = PpInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tr(lang, "Cycle, fertile days and tests", "साइकिल, फर्टाइल दिन और टेस्ट", "Cycle, fertile days aur tests"),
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
                modifier = Modifier.size(48.dp).testTag("ttc_home_notifications_btn").pressAnimation(PressStyle.TILT)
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

        // Hero: cycle day, phase and the cycle ring.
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
                        text = tr(lang, "Cycle day ${estimate.cycleDay}", "साइकिल दिन ${estimate.cycleDay}", "Cycle day ${estimate.cycleDay}"),
                        color = PpInk,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = phaseLine,
                        color = PpSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr(lang, "Next period · ${DateUtilsCompat.formatDisplay(estimate.estimatedNextPeriod)}", "अगला पीरियड · ${DateUtilsCompat.formatDisplay(estimate.estimatedNextPeriod)}", "Next period · ${DateUtilsCompat.formatDisplay(estimate.estimatedNextPeriod)}"),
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
                        drawArc(color = PpRose, startAngle = -90f, sweepAngle = 360f * pDur / len, useCenter = false, style = stroke)
                        drawArc(color = PpSage, startAngle = -90f + 360f * (fertileStart - 1) / len, sweepAngle = 360f * (fertileEnd - fertileStart + 1) / len, useCenter = false, style = stroke)
                        drawArc(color = PpAccent, startAngle = -90f + 360f * (ovDay - 1) / len, sweepAngle = 360f / len, useCenter = false, style = stroke)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "CD ${estimate.cycleDay}",
                            color = PpInk,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = phaseShort,
                            color = PpMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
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
                            .fillMaxWidth((estimate.cycleDay.toFloat() / len.toFloat()).coerceIn(0.04f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(PpAccent)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = tr(lang, "Day ${estimate.cycleDay} of $len", "दिन ${estimate.cycleDay} / $len", "Day ${estimate.cycleDay} of $len"),
                        color = PpMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = tr(lang, "${(len - estimate.cycleDay).coerceAtLeast(0)} days to go", "${(len - estimate.cycleDay).coerceAtLeast(0)} दिन बाकी", "${(len - estimate.cycleDay).coerceAtLeast(0)} days to go"),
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
                        imageVector = if (focusLogType == "BBT") Icons.Outlined.Thermostat else if (focusLogType == "OPK") Icons.Outlined.Science else Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = PpAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nextReminder?.title?.takeIf { it.isNotBlank() } ?: focusTitle,
                        color = PpInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = nextReminder?.scheduleText?.takeIf { it.isNotBlank() } ?: focusSub,
                        color = PpMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = { logNow(focusLogType, focusTitle, focusSub, focusMetric) },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ttc_home_focus_log").pressAnimation(PressStyle.SQUEEZE)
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

        // Today: one quiet summary card, tap any figure to log.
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
                    onClick = { logNow("WATER", "Water", "1 glass", "1") },
                    modifier = Modifier.weight(1f)
                )
                PpMetric(
                    icon = Icons.Outlined.Thermostat,
                    value = bbtValue,
                    label = tr(lang, "BBT", "BBT", "BBT"),
                    onClick = { logNow("BBT", "BBT", "", if (latestBbt.isBlank()) "36.5 °C" else latestBbt) },
                    modifier = Modifier.weight(1f)
                )
                PpMetric(
                    icon = Icons.Outlined.Science,
                    value = if (opkLoggedToday) tr(lang, "Done", "हो गया", "Done") else tr(lang, "Log", "लॉग", "Log"),
                    label = tr(lang, "LH kit", "LH किट", "LH kit"),
                    onClick = { logNow("OPK", "LH test (OPK)", "", "OPK") },
                    modifier = Modifier.weight(1f)
                )
                PpMetric(
                    icon = Icons.Outlined.CalendarMonth,
                    value = if (folicDone) tr(lang, "Done", "हो गया", "Done") else tr(lang, "Log", "लॉग", "Log"),
                    label = tr(lang, "Folic acid", "फोलिक एसिड", "Folic acid"),
                    onClick = { logNow("MEDICINE", "Folic acid", "", "Folic acid") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Cycle calendar
        PpCardBox {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Cycle calendar", "साइकिल कैलेंडर", "Cycle calendar"),
                    color = PpInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr(lang, "$len days", "$len दिन", "$len days"),
                    color = PpMuted,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(12.dp))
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
                                CycleDayKind.PERIOD -> PpRoseSoft
                                CycleDayKind.FERTILE -> PpSageSoft
                                CycleDayKind.OVULATION -> PpAccent
                                CycleDayKind.LUTEAL_TWW -> PpAccentSoft
                                else -> PpRaised
                            }
                            val isToday = d == estimate.cycleDay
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
                                    color = if (isToday || kind == CycleDayKind.OVULATION) Color.White else PpSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Medium
                                )
                            }
                        }
                        repeat(7 - rowDays.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    PpRoseSoft to tr(lang, "Period", "पीरियड", "Period"),
                    PpSageSoft to tr(lang, "Fertile", "फर्टाइल", "Fertile"),
                    PpAccent to tr(lang, "Ovulation", "ओव्यूलेशन", "Ovulation"),
                    PpInk to tr(lang, "Today", "आज", "Today")
                ).forEach { (c, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(c))
                        Spacer(Modifier.width(4.dp))
                        Text(label, color = PpMuted, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }

        // One quiet AI entry: solid accent, no gradient, glow or sparkle.
        Surface(
            onClick = onOpenAiVoice,
            shape = RoundedCornerShape(16.dp),
            color = PpAccent,
            modifier = Modifier.fillMaxWidth().testTag("ttc_home_ai_card").pressAnimation(PressStyle.POP)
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
                        text = tr(lang, "Conceive AI", "Conceive AI", "Conceive AI"),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tr(lang, "Ask about cycle, fertile days or tests", "साइकिल, फर्टाइल दिन या टेस्ट पूछें", "Cycle, fertile days ya tests poochho"),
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

        // Cycle and journey settings
        PpCardBox {
            Text(
                text = tr(lang, "Cycle and journey", "साइकिल और यात्रा", "Cycle aur journey"),
                color = PpInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            PpRow(
                icon = Icons.Outlined.Edit,
                title = tr(lang, "Edit cycle", "साइकिल बदलें", "Edit cycle"),
                sub = tr(lang, "Cycle length, period days and LMP", "साइकिल लंबाई, पीरियड दिन और LMP", "Cycle length, period days aur LMP"),
                onClick = { showEditProfileDialog = true }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.People,
                title = tr(lang, "Partner", "पार्टनर", "Partner"),
                sub = tr(lang, "Partner profile and sharing consent", "पार्टनर प्रोफ़ाइल और शेयरिंग सहमति", "Partner profile aur sharing consent"),
                onClick = { showPartnerDialog = true }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.CalendarMonth,
                title = tr(lang, "Switch journey", "यात्रा बदलें", "Switch journey"),
                sub = tr(lang, "Move to I'm Pregnant or IUI / IVF care", "I'm Pregnant या IUI / IVF पर जाएं", "I'm Pregnant ya IUI / IVF par jao"),
                onClick = { showPregTransitionDialog = true }
            )
        }
        Spacer(Modifier.height(8.dp))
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
            title = { Text(tr(lang, "Partner profile and permissions", "पार्टनर प्रोफ़ाइल और अनुमति", "Partner profile aur permissions")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = pName,
                        onValueChange = { pName = it },
                        label = { Text(tr(lang, "Partner name", "पार्टनर का नाम", "Partner name")) },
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
                            fontSize = 13.sp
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
                    colors = ButtonDefaults.buttonColors(containerColor = PpAccent)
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
            title = { Text(tr(lang, "Switch journey", "यात्रा बदलें", "Switch journey")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = tr(lang, "Choose what fits you now. All your records stay saved.", "अब जो सही हो वह चुनें। आपका सारा रिकॉर्ड सुरक्षित रहेगा।", "Ab jo sahi ho wo chuno. Aapka saara record saved rahega."),
                        color = PpMuted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    OutlinedButton(
                        onClick = {
                            showPregTransitionDialog = false
                            showIvfBridgeDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(tr(lang, "Switch to IUI / IVF Care", "IUI / IVF केयर पर जाएं", "Switch to IUI / IVF Care"), fontSize = 13.sp)
                    }
                    Text(
                        text = tr(lang, "Confirm pregnancy (test / doctor confirmed)", "गर्भावस्था कन्फर्म करें (टेस्ट/डॉक्टर से पुष्टि)", "Pregnancy confirm karo (test/doctor se)"),
                        color = PpInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    IsoDatePickerField(
                        value = newLmp,
                        onValueChange = { newLmp = it },
                        label = tr(lang, "LMP date (YYYY-MM-DD)", "आखिरी पीरियड की तारीख", "LMP date (YYYY-MM-DD)"),
                        lang = lang,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ttc_transition_lmp_input"
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                        Text(
                            tr(lang, "Pregnancy confirmed by test/doctor", "टेस्ट/डॉक्टर द्वारा पुष्टि हो चुकी है", "Test/doctor se confirm hai"),
                            fontSize = 13.sp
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
                    colors = ButtonDefaults.buttonColors(containerColor = PpSage)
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
