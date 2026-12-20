package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.AdaptiveCycleAnalysis
import com.example.data.model.BbtDataPoint
import com.example.data.model.CalendarDayCell
import com.example.data.model.CycleDayKind
import com.example.data.model.CyclePhase
import com.example.data.model.DailyFertilityQuestion
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.BrandRoseLight
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.RoyalPurpleAccent
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SoftLavenderBg
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import com.example.ui.theme.WellnessSageLight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun FertilityPhaseVisualizerCard(
    lang: AppLang,
    analysis: AdaptiveCycleAnalysis
) {
    val phase = analysis.currentPhase
    val transition = rememberInfiniteTransition(label = "fertility_phase_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "follicle_pulse"
    )

    val phaseColor = when (phase) {
        CyclePhase.MENSTRUAL -> BrandRose
        CyclePhase.FOLLICULAR -> BrandIndigo
        CyclePhase.OVULATION -> WellnessSage
        CyclePhase.LUTEAL -> RoyalPurpleAccent
    }

    CareSectionCard(
        title = tr(
            lang,
            "Today's Cycle Phase & Body Guide",
            "आज का साइकिल चरण और शरीर मार्गदर्शन",
            "Aaj ka Cycle Phase & Body Guide",
            "आजचा सायकल टप्पा व शरीर माहिती",
            "আজকের সাইকেল পর্যায় ও শরীর নির্দেশিকা",
            "இன்றைய சுழற்சி நிலை & உடல் வழிகாட்டி"
        ),
        icon = Icons.Filled.Favorite
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(94.dp)
                    .testTag("ttc_phase_visualizer_orb")
            ) {
                Canvas(modifier = Modifier.size(94.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = size.minDimension / 2f
                    // Ambient outer ring
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(phaseColor.copy(alpha = 0.25f), Color.Transparent),
                            radius = maxR
                        ),
                        radius = maxR,
                        center = center
                    )
                    // Cycle progress arc
                    val frac = (analysis.estimate.cycleDay.toFloat() / analysis.effectiveCycleLengthDays.toFloat())
                        .coerceIn(0.05f, 1f)
                    drawCircle(
                        color = LavenderBorder,
                        radius = maxR - 7.dp.toPx(),
                        style = Stroke(width = 6.dp.toPx())
                    )
                    drawArc(
                        color = phaseColor,
                        startAngle = -90f,
                        sweepAngle = 360f * frac,
                        useCenter = false,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Animated inner ovarian follicle / egg sphere
                    val innerR = when (phase) {
                        CyclePhase.MENSTRUAL -> maxR * 0.26f * pulse
                        CyclePhase.FOLLICULAR -> maxR * 0.34f * pulse
                        CyclePhase.OVULATION -> maxR * 0.44f * pulse
                        CyclePhase.LUTEAL -> maxR * 0.32f * pulse
                    }
                    drawCircle(
                        color = phaseColor.copy(alpha = 0.85f),
                        radius = innerR,
                        center = center
                    )
                    if (phase == CyclePhase.OVULATION) {
                        drawCircle(
                            color = Color.White,
                            radius = innerR * 0.38f,
                            center = center
                        )
                    }
                }
                if (phase != CyclePhase.OVULATION) {
                    Text(
                        text = "D${analysis.estimate.cycleDay}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = phaseColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = phase.probabilityBadge(lang),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = phaseColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = phase.label(lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DeepPlumInk
                )
                Text(
                    text = phase.bodyExplanation(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )
            }
        }

        if (analysis.isAdaptiveAverage) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftLavenderBg,
                border = BorderStroke(1.dp, LavenderBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr(
                        lang,
                        "Smart Adaptive Prediction: ${analysis.effectiveCycleLengthDays}-day avg computed from ${analysis.cyclesObserved + 1} recorded periods.",
                        "स्मार्ट औसत अनुमान: आपके ${analysis.cyclesObserved + 1} पीरियड रिकॉर्ड से ${analysis.effectiveCycleLengthDays}-दिन की औसत साइकिल निकाली गई है।",
                        "Smart Avg: ${analysis.cyclesObserved + 1} periods ke hisaab se ${analysis.effectiveCycleLengthDays}-day cycle set hai."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalPurpleDeep,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun InteractiveCycleCalendarCard(
    lang: AppLang,
    effectiveLmp: String,
    analysis: AdaptiveCycleAnalysis,
    ttcLogs: List<DailyLog>,
    onOpenLogDialogForDate: (String) -> Unit,
    onDeleteLog: (String, String) -> Unit = { _, _ -> }
) {
    val todayCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayMonthZero by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedIso by remember { mutableStateOf(DateUtilsCompat.todayIso()) }

    val monthTitle = remember(displayYear, displayMonthZero, lang) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonthZero)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val locale = if (lang == AppLang.HI) Locale("hi", "IN") else Locale.ENGLISH
        SimpleDateFormat("MMMM yyyy", locale).format(c.time)
    }

    val cells = remember(
        displayYear,
        displayMonthZero,
        effectiveLmp,
        analysis.effectiveCycleLengthDays,
        analysis.periodDurationDays,
        ttcLogs
    ) {
        FertilityAndTreatmentCatalog.buildCycleCalendarCells(
            year = displayYear,
            monthZeroBased = displayMonthZero,
            lmpDateStr = effectiveLmp,
            effectiveCycleLengthDays = analysis.effectiveCycleLengthDays,
            periodDurationDays = analysis.periodDurationDays,
            ttcLogs = ttcLogs
        )
    }

    val leadingBlanks = remember(displayYear, displayMonthZero) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonthZero)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        (c.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    }

    val selectedDayLogs = remember(selectedIso, ttcLogs) {
        ttcLogs.filter { it.dateStr.trim() == selectedIso }
    }
    val selectedCell = remember(selectedIso, cells) {
        cells.firstOrNull { it.isoDate == selectedIso }
    }

    CareSectionCard(
        title = tr(
            lang,
            "Cycle & Ovulation Calendar",
            "साइकिल और ओव्यूलेशन कैलेंडर",
            "Cycle & Ovulation Calendar",
            "पाळी व ओव्हुलेशन कॅलेंडर",
            "সাইকেল ও ওভুলেশন ক্যালেন্ডার",
            "சுழற்சி & கருமுட்டை நாட்காட்டி"
        ),
        icon = Icons.Filled.CalendarMonth,
        action = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (displayMonthZero == 0) {
                            displayMonthZero = 11
                            displayYear -= 1
                        } else {
                            displayMonthZero -= 1
                        }
                    },
                    modifier = Modifier.size(48.dp).testTag("ttc_cal_prev_month")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                IconButton(
                    onClick = {
                        if (displayMonthZero == 11) {
                            displayMonthZero = 0
                            displayYear += 1
                        } else {
                            displayMonthZero += 1
                        }
                    },
                    modifier = Modifier.size(48.dp).testTag("ttc_cal_next_month")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                }
            }
        }
    ) {
        Text(
            text = monthTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = RoyalPurpleDeep
        )

        Spacer(Modifier.height(6.dp))

        // Day-of-week header
        val weekdays = if (lang == AppLang.HI) {
            listOf("र", "सो", "मं", "बु", "गु", "शु", "श")
        } else {
            listOf("S", "M", "T", "W", "T", "F", "S")
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { wd ->
                Text(
                    text = wd,
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedPlum,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Calendar grid rows
        val totalSlots = leadingBlanks + cells.size
        val rowCount = (totalSlots + 6) / 7
        for (r in 0 until rowCount) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
            ) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c - leadingBlanks
                    if (idx in cells.indices) {
                        val cell = cells[idx]
                        val isSelected = cell.isoDate == selectedIso
                        val bgColor = when (cell.kind) {
                            CycleDayKind.PERIOD -> BrandRoseLight
                            CycleDayKind.OVULATION -> RoyalPurpleAccent.copy(alpha = 0.22f)
                            CycleDayKind.FERTILE -> WellnessSageLight
                            CycleDayKind.LUTEAL_TWW -> SoftLavenderBg
                            CycleDayKind.NORMAL -> Color.Transparent
                        }
                        val borderColor = when {
                            isSelected -> RoyalPurpleDeep
                            cell.kind == CycleDayKind.OVULATION -> RoyalPurpleAccent
                            cell.isToday -> BrandIndigo
                            else -> Color.Transparent
                        }
                        val hasAnyLog = cell.hasLoggedPeriod || cell.hasLoggedOpk ||
                            cell.hasLoggedBbt || cell.hasLoggedSymptomOrIntimacy

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgColor)
                                .then(
                                    if (borderColor != Color.Transparent) {
                                        Modifier.border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedIso = cell.isoDate }
                                .testTag("ttc_cal_day_${cell.dayOfMonth}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${cell.dayOfMonth}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (cell.isToday || cell.kind == CycleDayKind.OVULATION) FontWeight.Bold else FontWeight.Medium,
                                    color = when (cell.kind) {
                                        CycleDayKind.PERIOD -> BrandRose
                                        CycleDayKind.OVULATION -> RoyalPurpleDeep
                                        else -> DeepPlumInk
                                    }
                                )
                                if (hasAnyLog) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    cell.hasLoggedOpk -> RoyalPurpleAccent
                                                    cell.hasLoggedPeriod -> BrandRose
                                                    else -> WellnessSage
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).height(42.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Color Legend
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            CalendarLegendItem(BrandRoseLight, BrandRose, tr(lang, "Period", "पीरियड", "Period"))
            CalendarLegendItem(WellnessSageLight, WellnessSage, tr(lang, "Fertile", "फर्टाइल", "Fertile"))
            CalendarLegendItem(RoyalPurpleAccent.copy(alpha = 0.25f), RoyalPurpleDeep, tr(lang, "Ovulation", "ओव्यूलेशन", "Ovulation"))
            CalendarLegendItem(SoftLavenderBg, MutedPlum, tr(lang, "2-Wk Wait", "ल्यूटियल", "2-Wk Wait"))
        }

        Spacer(Modifier.height(10.dp))

        // Selected Day Details & Action
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SoftLavenderBg,
            border = BorderStroke(1.dp, LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateUtilsCompat.formatDisplay(selectedIso),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepPlumInk
                        )
                        val dayStatus = when (selectedCell?.kind) {
                            CycleDayKind.PERIOD -> tr(lang, "Period window", "पीरियड दिन")
                            CycleDayKind.OVULATION -> tr(lang, "Estimated Peak Ovulation Day", "अनुमानित पीक ओव्यूलेशन दिन")
                            CycleDayKind.FERTILE -> tr(lang, "Estimated Fertile Window", "अनुमानित फर्टाइल विंडो")
                            CycleDayKind.LUTEAL_TWW -> tr(lang, "Luteal / Two-Week Wait", "ल्यूटियल / प्रतीक्षा समय")
                            else -> tr(lang, "Standard Cycle Day", "सामान्य साइकिल दिन")
                        }
                        Text(text = dayStatus, style = MaterialTheme.typography.labelSmall, color = RoyalPurpleDeep)
                    }
                    Button(
                        onClick = { onOpenLogDialogForDate(selectedIso) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("ttc_cal_log_selected_date_btn")
                    ) {
                        Text(tr(lang, "+ Log Day", "+ दर्ज करें", "+ Log Day"), color = Color.White, maxLines = 1)
                    }
                }

                if (selectedDayLogs.isEmpty()) {
                    Text(
                        text = tr(
                            lang,
                            "No logs recorded on this date yet. Tap '+ Log Day' to add OPK, BBT, flow, or symptoms.",
                            "इस तारीख पर अभी कोई रिकॉर्ड नहीं है। OPK, BBT या लक्षण जोड़ने के लिए '+ दर्ज करें' दबाएं।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                } else {
                    selectedDayLogs.forEach { log ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "• ${log.title} ${log.metricValue} ${log.details}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepPlumInk,
                                modifier = Modifier.weight(1f)
                            )
                            if (log.id.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        onDeleteLog(
                                            log.id,
                                            tr(lang, "Cycle log deleted", "साइकिल रिकॉर्ड हटाया गया")
                                        )
                                    },
                                    modifier = Modifier.size(48.dp).testTag("ttc_delete_log_${log.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete log",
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
}

@Composable
private fun CalendarLegendItem(fillColor: Color, dotColor: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(fillColor)
                .border(1.dp, dotColor, CircleShape)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = DeepPlumInk)
    }
}

@Composable
fun BbtAndOpkChartCard(
    lang: AppLang,
    ttcLogs: List<DailyLog>,
    onOpenBbtLog: () -> Unit
) {
    val points: List<BbtDataPoint> = remember(ttcLogs) {
        FertilityAndTreatmentCatalog.extractBbtDataPoints(ttcLogs)
    }
    val opkPeakCount = remember(ttcLogs) {
        ttcLogs.count {
            (it.logType.equals("OPK", ignoreCase = true) || it.logType.equals("OVULATION", ignoreCase = true)) &&
                (it.metricValue.contains("Peak", ignoreCase = true) || it.metricValue.contains("Positive", ignoreCase = true))
        }
    }

    CareSectionCard(
        title = tr(
            lang,
            "BBT Temperature & OPK Chart",
            "BBT तापमान ग्राफ़ और OPK स्थिति",
            "BBT Graph & OPK Tracker",
            "BBT तापमान आलेख व OPK",
            "BBT তাপমাত্রা গ্রাফ ও OPK",
            "BBT வெப்பநிலை & OPK வரைபடம்"
        ),
        icon = Icons.Filled.Thermostat,
        action = {
            TextButton(onClick = onOpenBbtLog, modifier = Modifier.testTag("ttc_add_bbt_btn")) {
                Text(tr(lang, "+ Log BBT", "+ BBT लिखें"))
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(shape = RoundedCornerShape(12.dp), color = SoftLavenderBg, modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(tr(lang, "BBT Readings", "BBT रीडिंग"), style = MaterialTheme.typography.labelSmall, color = MutedPlum)
                    Text("${points.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RoyalPurpleDeep)
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = WellnessSageLight, modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(tr(lang, "OPK Surges", "OPK पीक"), style = MaterialTheme.typography.labelSmall, color = MutedPlum)
                    Text("$opkPeakCount", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = WellnessSage)
                }
            }
            val latestTemp = points.lastOrNull()?.tempFahrenheit
            Surface(shape = RoundedCornerShape(12.dp), color = BrandRoseLight, modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(tr(lang, "Latest BBT", "ताज़ा BBT"), style = MaterialTheme.typography.labelSmall, color = MutedPlum)
                    Text(
                        text = if (latestTemp != null) String.format(Locale.US, "%.1f°F", latestTemp) else "—",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandRose
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (points.size < 2) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr(
                        lang,
                        "Log at least 2 morning BBT readings (e.g., 97.4°F before getting out of bed) to visualize your biphasic ovulation curve.",
                        "अपना BBT ओव्यूलेशन ग्राफ़ देखने के लिए कम से कम 2 सुबह के तापमान (जैसे 97.4°F) दर्ज करें।",
                        "BBT curve dekhne ke liye kam se kam 2 morning temperature (jaise 97.4°F) log karein."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            val minT = (points.minOf { it.tempFahrenheit } - 0.4f).coerceAtMost(96.8f)
            val maxT = (points.maxOf { it.tempFahrenheit } + 0.4f).coerceAtLeast(99.2f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SoftLavenderBg)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                val w = size.width
                val h = size.height
                val range = (maxT - minT).coerceAtLeast(1f)

                // Reference 98.0F coverline
                val coverY = h - ((98.0f - minT) / range) * h
                if (coverY in 0f..h) {
                    drawLine(
                        color = BrandRose.copy(alpha = 0.45f),
                        start = Offset(0f, coverY),
                        end = Offset(w, coverY),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    )
                }

                val path = Path()
                val offsets = points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) w / 2f else (idx.toFloat() / (points.size - 1)) * w
                    val y = h - ((pt.tempFahrenheit - minT) / range) * h
                    Offset(x, y.coerceIn(4f, h - 4f))
                }
                offsets.forEachIndexed { idx, off ->
                    if (idx == 0) path.moveTo(off.x, off.y) else path.lineTo(off.x, off.y)
                }
                drawPath(
                    path = path,
                    color = RoyalPurpleAccent,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                offsets.forEach { off ->
                    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = off)
                    drawCircle(color = RoyalPurpleDeep, radius = 4.dp.toPx(), center = off)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = tr(
                    lang,
                    "Dashed rose line: 98.0°F reference • Sustained rise often indicates post-ovulation progesterone shift.",
                    "गुलाबी डैश लाइन: 98.0°F स्तर • लगातार बढ़त ओव्यूलेशन के बाद का संकेत हो सकती है।"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MutedPlum
            )
        }
    }
}

@Composable
fun FertilityDietAndSupplementCard(
    lang: AppLang,
    currentPhase: CyclePhase,
    todayWaterCount: Int,
    folicTakenToday: Boolean,
    onAddLog: (DailyLog, String) -> Unit
) {
    var selectedPhase by remember(currentPhase) { mutableStateOf(currentPhase) }
    var isVeg by remember { mutableStateOf(true) }
    val plan = remember(selectedPhase, isVeg, lang) {
        FertilityAndTreatmentCatalog.getFertilityDietPlan(selectedPhase, isVeg, lang)
    }
    val todayIso = remember { DateUtilsCompat.todayIso() }

    CareSectionCard(
        title = tr(
            lang,
            "Fertility Diet, Seed Cycling & Supplements",
            "फर्टिलिटी डाइट, सीड साइकलिंग व सप्लीमेंट्स",
            "Fertility Diet, Seeds & Supplements",
            "फर्टिलिटी आहार व सप्लिमेंट्स",
            "ফার্টিলিটি ডায়েট ও সাপ্লিমেন্ট",
            "கருவுறுதல் உணவு & சப்ளிமெண்ட்"
        ),
        icon = Icons.Filled.RestaurantMenu
    ) {
        // Daily Folic Acid & Water Quick Row
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SoftLavenderBg,
            border = BorderStroke(1.dp, LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Medication, contentDescription = "Folic Acid", tint = RoyalPurpleAccent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = tr(lang, "Folic Acid & Supplements", "फॉलिक एसिड व दवाइयाँ"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (folicTakenToday) tr(lang, "Logged today ✓", "आज दर्ज हो गई ✓")
                                else tr(lang, "Pending today", "आज बाकी है"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (folicTakenToday) WellnessSage else BrandRose
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onAddLog(
                                DailyLog(
                                    journeyType = JourneyType.CONCEIVE.code,
                                    logType = "MEDICINE",
                                    dateStr = todayIso,
                                    timeStr = DateUtilsCompat.nowTime(),
                                    title = tr(lang, "Folic Acid / Fertility Supplement Taken", "फॉलिक एसिड / सप्लीमेंट ली"),
                                    metricValue = "Taken"
                                ),
                                tr(lang, "Supplement logged for today!", "आज की दवा दर्ज हो गई!")
                            )
                        },
                        enabled = !folicTakenToday,
                        colors = ButtonDefaults.buttonColors(containerColor = if (folicTakenToday) WellnessSage else RoyalPurpleAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("ttc_log_folic_btn")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Take Folic Acid", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (folicTakenToday) tr(lang, "Done", "पूर्ण") else tr(lang, "Mark Taken", "ली गई"), maxLines = 1)
                    }
                }

                // Water progress bar
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.LocalDrink, contentDescription = "Water", tint = BrandIndigo, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(lang, "Hydration: $todayWaterCount / 8 glasses", "पानी: $todayWaterCount / 8 गिलास"),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (todayWaterCount / 8f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                                color = BrandIndigo
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    OutlinedButton(
                        onClick = {
                            onAddLog(
                                DailyLog(
                                    journeyType = JourneyType.CONCEIVE.code,
                                    logType = "WATER",
                                    dateStr = todayIso,
                                    timeStr = DateUtilsCompat.nowTime(),
                                    title = tr(lang, "Water Intake (+1 Glass)", "पानी का सेवन (+1 गिलास)"),
                                    metricValue = "250 ml"
                                ),
                                tr(lang, "Water glass logged!", "पानी दर्ज किया गया!")
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("ttc_water_card_btn")
                    ) {
                        Text("+1", maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Phase & Veg/Non-Veg toggles
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            CyclePhase.entries.forEach { p ->
                FilterChip(
                    selected = selectedPhase == p,
                    onClick = { selectedPhase = p },
                    label = {
                        Text(
                            when (p) {
                                CyclePhase.MENSTRUAL -> tr(lang, "Period", "पीरियड")
                                CyclePhase.FOLLICULAR -> tr(lang, "Follicular", "फॉलिक्युलर")
                                CyclePhase.OVULATION -> tr(lang, "Ovulation", "ओव्यूलेशन")
                                CyclePhase.LUTEAL -> tr(lang, "Luteal", "ल्यूटियल")
                            },
                            maxLines = 1
                        )
                    }
                )
            }
            FilterChip(
                selected = isVeg,
                onClick = { isVeg = true },
                label = { Text(tr(lang, "Veg", "शाकाहारी"), maxLines = 1) }
            )
            FilterChip(
                selected = !isVeg,
                onClick = { isVeg = false },
                label = { Text(tr(lang, "Non-Veg", "मांसाहारी"), maxLines = 1) }
            )
        }

        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = WellnessSageLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = plan.seedCyclingNote,
                style = MaterialTheme.typography.labelMedium,
                color = DeepPlumInk,
                modifier = Modifier.padding(10.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        FertilityMealLine(tr(lang, "Morning", "सुबह"), plan.morning)
        FertilityMealLine(tr(lang, "Breakfast", "नाश्ता"), plan.breakfast)
        FertilityMealLine(tr(lang, "Lunch", "दोपहर"), plan.lunch)
        FertilityMealLine(tr(lang, "Evening", "शाम"), plan.eveningSnack)
        FertilityMealLine(tr(lang, "Dinner", "रात"), plan.dinner)

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                onAddLog(
                    DailyLog(
                        journeyType = JourneyType.CONCEIVE.code,
                        logType = "MEAL",
                        dateStr = todayIso,
                        timeStr = DateUtilsCompat.nowTime(),
                        title = "${plan.phaseTitle} Fertility Meal",
                        metricValue = if (isVeg) "Veg Plan" else "Non-Veg Plan"
                    ),
                    tr(lang, "Fertility meal logged!", "फर्टिलिटी डाइट दर्ज हो गई!")
                )
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ttc_log_meal_btn")
        ) {
            Text(tr(lang, "Log Healthy Fertility Meal Today", "आज की हेल्दी डाइट दर्ज करें"))
        }
    }
}

@Composable
private fun FertilityMealLine(label: String, text: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = RoyalPurpleDeep
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = DeepPlumInk
        )
    }
}

@Composable
fun FertilityDailyCheckInCard(
    lang: AppLang,
    phase: CyclePhase,
    todayLogs: List<DailyLog>,
    onAnswerQuestion: (DailyFertilityQuestion, String) -> Unit,
    onOpenAiVoice: () -> Unit
) {
    val answeredTopics = remember(todayLogs) {
        buildSet {
            if (todayLogs.any { it.logType.equals("MEDICINE", ignoreCase = true) }) add("folic_today")
            if (todayLogs.any { it.logType.equals("OPK", ignoreCase = true) || it.logType.equals("OVULATION", ignoreCase = true) }) add("opk_today")
            if (todayLogs.any { it.logType.equals("SYMPTOM", ignoreCase = true) }) add("bbt_today")
        }
    }
    val nextQuestion = remember(phase, answeredTopics, lang) {
        FertilityAndTreatmentCatalog.getDailyFertilityQuestion(phase, answeredTopics, lang)
    }

    CareSectionCard(
        title = tr(lang, "Daily Fertility Check-In", "आज का दैनिक चेक-इन सवाल"),
        icon = Icons.Filled.Quiz
    ) {
        if (nextQuestion == null) {
            Text(
                text = tr(
                    lang,
                    "All daily check-ins for today are saved! Talk to Fertility AI anytime for personalized guidance.",
                    "आज के सभी दैनिक चेक-इन सेव हो चुके हैं! किसी भी सवाल के लिए फर्टिलिटी AI से बात करें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = WellnessSage
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenAiVoice,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(tr(lang, "Chat with Fertility AI", "फर्टिलिटी AI से बात करें"))
            }
        } else {
            Text(
                text = nextQuestion.question,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = DeepPlumInk
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                nextQuestion.quickOptions.forEach { option ->
                    Button(
                        onClick = { onAnswerQuestion(nextQuestion, option) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(option, color = Color.White, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun TwoWeekWaitGuideCard(
    lang: AppLang,
    dpoCount: Int?,
    estimatedNextPeriod: String
) {
    CareSectionCard(
        title = tr(
            lang,
            "Two-Week Wait (TWW) & Calm Care",
            "2-सप्ताह प्रतीक्षा (TWW) व शांत देखभाल"
        ),
        icon = Icons.Filled.SelfImprovement
    ) {
        if (dpoCount != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftLavenderBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr(
                        lang,
                        "Estimated ~$dpoCount Days Past Ovulation (DPO) • Expected Next Period / Test Window: ${DateUtilsCompat.formatDisplay(estimatedNextPeriod)}",
                        "ओव्यूलेशन के लगभग $dpoCount दिन बाद • संभावित टेस्ट / अगले पीरियड की तारीख: ${DateUtilsCompat.formatDisplay(estimatedNextPeriod)}"
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = RoyalPurpleDeep,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = tr(
                lang,
                "• Testing too early (before 12–14 DPO) often gives unclear false-negative results.\n• Mild cramping or light spotting can happen in both luteal phase and early implantation — never assume outcomes.\n• Focus on gentle walks, 7–8h sleep, hydration, and daily Folic Acid.",
                "• समय से पहले (12–14 DPO से पहले) टेस्ट करने पर गलत निगेटिव आ सकता है — पीरियड डेट के बाद टेस्ट करना बेहतर है।\n• हल्की ऐंठन या स्पॉटिंग सामान्य ल्यूटियल या इम्प्लांटेशन लक्षण हो सकते हैं, घबराएं नहीं।\n• हल्की वॉक, 7–8 घंटे नींद, पानी और फॉलिक एसिड जारी रखें।"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = DeepPlumInk
        )
    }
}

@Composable
fun FertilityHomeReportAndTtsCard(
    lang: AppLang,
    ttcReports: List<MedicalReport>,
    onLaunchReportCameraFromHome: () -> Unit,
    onOpenReports: () -> Unit,
    onSpeakSummary: (String) -> Unit
) {
    val latestReport = ttcReports.firstOrNull()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SoftLavenderBg,
        border = BorderStroke(1.dp, LavenderBorder),
        modifier = Modifier.fillMaxWidth().testTag("ttc_home_check_report_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr(
                    lang,
                    "Check Fertility, Hormone & Semen Reports",
                    "हार्मोन, AMH, स्कैन व सीमन रिपोर्ट जाँचें",
                    "Hormone, AMH, Scan & Semen Reports Check Karein",
                    "हार्मोन, AMH, स्कॅन व सीमन रिपोर्ट तपासा",
                    "হরমোন, AMH, স্ক্যান ও সিমেন রিপোর্ট দেখুন",
                    "ஹார்மோன், AMH, ஸ்கேன் அறிக்கைகளைச் சரிபார்"
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = RoyalPurpleDeep
            )
            Text(
                text = tr(
                    lang,
                    "Snap or open saved AMH, TSH, Prolactin, Follicular Scan, or partner Semen Analysis reports (${ttcReports.size}) to read or listen aloud.",
                    "AMH, TSH, प्रोलैक्टिन, फॉलिक्युलर स्कैन या पार्टनर सीमन रिपोर्ट (${ttcReports.size}) फोटो खींचकर जांचें या बोलकर सुनें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )

            if (latestReport != null) {
                val summary = if (lang == AppLang.HI || lang == AppLang.MR) {
                    latestReport.summaryHindi.ifBlank { latestReport.summaryEnglish }
                } else {
                    latestReport.summaryEnglish.ifBlank { latestReport.summaryHindi }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LavenderBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${latestReport.title} (${DateUtilsCompat.formatDisplay(latestReport.reportDate)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepPlumInk,
                                modifier = Modifier.weight(1f)
                            )
                            if (summary.isNotBlank()) {
                                IconButton(
                                    onClick = { onSpeakSummary(summary) },
                                    modifier = Modifier.size(48.dp).testTag("ttc_home_read_report_tts")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Listen to latest report",
                                        tint = RoyalPurpleAccent
                                    )
                                }
                            }
                        }
                        if (summary.isNotBlank()) {
                            Text(
                                text = summary.take(180) + if (summary.length > 180) "…" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onLaunchReportCameraFromHome,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ttc_home_camera_report_btn")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Camera report check", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "Check Report", "रिपोर्ट जाँचें", "Report Jachein"), color = Color.White, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenReports,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ttc_home_all_reports_btn")
                ) {
                    Icon(Icons.Filled.Description, contentDescription = "All fertility reports", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "All (${ttcReports.size})", "सभी (${ttcReports.size})"), maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun DetailedCycleLogDialog(
    lang: AppLang,
    initialDateIso: String,
    onDismiss: () -> Unit,
    onSave: (entryType: String, dateStr: String, metricValue: String, details: String, mood: String) -> Unit
) {
    var entryType by remember { mutableStateOf("OPK") }
    var dateStr by remember(initialDateIso) { mutableStateOf(initialDateIso) }
    var flowChip by remember { mutableStateOf("Medium") }
    var opkChip by remember { mutableStateOf("High") }
    var mucusChip by remember { mutableStateOf("Egg-White") }
    var bbtInput by remember { mutableStateOf("97.6") }
    var painAndMood by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Log Cycle / OPK / BBT", "साइकिल / OPK / BBT दर्ज करें")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    listOf("PERIOD", "OPK", "BBT", "SYMPTOM", "INTIMACY").forEach { t ->
                        FilterChip(
                            selected = entryType == t,
                            onClick = { entryType = t },
                            label = { Text(t, maxLines = 1) }
                        )
                    }
                }
                IsoDatePickerField(
                    value = dateStr,
                    onValueChange = { dateStr = it },
                    label = tr(lang, "Date (YYYY-MM-DD)", "तारीख (YYYY-MM-DD)"),
                    lang = lang,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ttc_log_date_input"
                )

                when (entryType) {
                    "PERIOD" -> {
                        Text(tr(lang, "Flow Level", "फ्लो स्तर"), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            listOf("Light", "Medium", "Heavy", "Spotting").forEach { f ->
                                FilterChip(selected = flowChip == f, onClick = { flowChip = f }, label = { Text(f) })
                            }
                        }
                    }
                    "OPK" -> {
                        Text(tr(lang, "Ovulation Kit Result", "OPK स्ट्रिप परिणाम"), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            listOf("Negative", "Low", "High", "Peak Surge").forEach { o ->
                                FilterChip(selected = opkChip == o, onClick = { opkChip = o }, label = { Text(o) })
                            }
                        }
                    }
                    "BBT" -> {
                        OutlinedTextField(
                            value = bbtInput,
                            onValueChange = { bbtInput = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                            label = { Text(tr(lang, "Morning BBT (°F, e.g. 97.8)", "सुबह का तापमान (°F, जैसे 97.8)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Text(tr(lang, "Cervical Mucus (optional)", "सर्वाइकल म्यूकस"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Dry", "Sticky", "Creamy", "Egg-White").forEach { m ->
                        FilterChip(selected = mucusChip == m, onClick = { mucusChip = m }, label = { Text(m) })
                    }
                }

                OutlinedTextField(
                    value = painAndMood,
                    onValueChange = { painAndMood = it },
                    label = { Text(tr(lang, "Cramps / Mood / Notes", "दर्द / मूड / नोट्स")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = DateUtilsCompat.parseIso(dateStr.trim()) != null,
                onClick = {
                    val metric = when (entryType) {
                        "PERIOD" -> flowChip
                        "OPK" -> "OPK $opkChip"
                        "BBT" -> "${bbtInput.ifBlank { "97.6" }}°F"
                        "INTIMACY" -> tr(lang, "Fertile Window Logged", "दर्ज किया गया")
                        else -> painAndMood.ifBlank { "Checked" }
                    }
                    val details = listOf(
                        "Mucus: $mucusChip",
                        painAndMood.takeIf { it.isNotBlank() }
                    ).filterNotNull().joinToString(" • ")
                    onSave(entryType, dateStr.trim(), metric, details, painAndMood)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
            ) {
                Text(tr(lang, "Save", "सेव करें"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Cancel", "रद्द")) }
        }
    )
}

@Composable
fun EditFertilityProfileDialog(
    lang: AppLang,
    profile: JourneyProfile?,
    onDismiss: () -> Unit,
    onSave: (JourneyProfile) -> Unit
) {
    var lmp by remember { mutableStateOf(profile?.lmpDate?.ifBlank { DateUtilsCompat.todayIso() } ?: DateUtilsCompat.todayIso()) }
    var cycleLen by remember { mutableStateOf((profile?.cycleLengthDays ?: 28L).toString()) }
    var periodDur by remember { mutableStateOf((profile?.periodDurationDays ?: 5L).toString()) }
    var regular by remember { mutableStateOf(profile?.cycleRegular != false) }
    var tryingDuration by remember { mutableStateOf(profile?.tryingDuration.orEmpty()) }
    var doctorName by remember { mutableStateOf(profile?.doctorName.orEmpty()) }
    var hospitalName by remember { mutableStateOf(profile?.hospitalName.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Edit Cycle & Fertility Profile", "साइकिल व फर्टिलिटी प्रोफ़ाइल बदलें")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                IsoDatePickerField(
                    value = lmp,
                    onValueChange = { lmp = it },
                    label = tr(lang, "Last Period Start Date (YYYY-MM-DD)", "आखिरी पीरियड की तारीख (LMP)"),
                    lang = lang,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "edit_ttc_lmp_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cycleLen,
                        onValueChange = { cycleLen = it.filter(Char::isDigit).take(2) },
                        label = { Text(tr(lang, "Cycle (days)", "साइकिल (दिन)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = periodDur,
                        onValueChange = { periodDur = it.filter(Char::isDigit).take(2) },
                        label = { Text(tr(lang, "Period Days", "पीरियड दिन")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = regular, onCheckedChange = { regular = it })
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (regular) tr(lang, "Regular Cycle", "नियमित साइकिल")
                        else tr(lang, "Irregular / PCOS Flexible Mode", "अनियमित / PCOS साइकिल"),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedTextField(
                    value = tryingDuration,
                    onValueChange = { tryingDuration = it },
                    label = { Text(tr(lang, "Trying Duration (e.g., 6 months)", "प्रयास अवधि (जैसे 6 माह)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text(tr(lang, "Doctor / Gynecologist (optional)", "डॉक्टर का नाम (वैकल्पिक)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hospitalName,
                    onValueChange = { hospitalName = it },
                    label = { Text(tr(lang, "Clinic / Hospital (optional)", "क्लिनिक / अस्पताल")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = DateUtilsCompat.parseIso(lmp.trim()) != null,
                onClick = {
                    val base = profile ?: JourneyProfile(journeyType = JourneyType.CONCEIVE.code)
                    onSave(
                        base.copy(
                            lmpDate = lmp.trim(),
                            cycleLengthDays = (cycleLen.toLongOrNull() ?: 28L).coerceIn(18L, 60L),
                            periodDurationDays = (periodDur.toLongOrNull() ?: 5L).coerceIn(2L, 12L),
                            cycleRegular = regular,
                            tryingDuration = tryingDuration.trim(),
                            doctorName = doctorName.trim(),
                            hospitalName = hospitalName.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
            ) {
                Text(tr(lang, "Save Changes", "बदलाव सेव करें"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Cancel", "रद्द")) }
        }
    )
}

@Composable
fun IvfBridgeDialog(
    lang: AppLang,
    currentProfile: JourneyProfile?,
    onDismiss: () -> Unit,
    onConfirmSwitch: (JourneyProfile) -> Unit
) {
    var treatmentType by remember { mutableStateOf("IUI") }
    var confirmed by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MedicalServices, contentDescription = null, tint = RoyalPurpleAccent)
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "Switch to IUI / IVF Support", "IUI / IVF देखभाल में बदलें"))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr(
                        lang,
                        "All your Trying to Conceive cycle logs, partner notes, and hormone reports remain safely archived.",
                        "आपके सभी साइकिल लॉग, पार्टनर नोट्स और हार्मोन रिपोर्ट सुरक्षित रहेंगे।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("IUI", "IVF", "FET").forEach { option ->
                        FilterChip(
                            selected = treatmentType == option,
                            onClick = { treatmentType = option },
                            label = { Text(option) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                    Text(
                        text = tr(lang, "Doctor recommended $treatmentType / fertility treatment", "डॉक्टर ने $treatmentType उपचार की सलाह दी है"),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = confirmed,
                onClick = {
                    val firstStage = FertilityAndTreatmentCatalog.stagesFor(treatmentType).first().titleEn
                    onConfirmSwitch(
                        JourneyProfile(
                            journeyType = JourneyType.IVF_IUI.code,
                            status = "ACTIVE",
                            treatmentType = treatmentType,
                            currentStage = firstStage,
                            treatmentStartDate = DateUtilsCompat.todayIso(),
                            doctorName = currentProfile?.doctorName.orEmpty(),
                            hospitalName = currentProfile?.hospitalName.orEmpty(),
                            partnerName = currentProfile?.partnerName.orEmpty(),
                            partnerAccessEnabled = currentProfile?.partnerAccessEnabled == true
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
            ) {
                Text(tr(lang, "Open $treatmentType Care", "$treatmentType शुरू करें"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Cancel", "रद्द")) }
        }
    )
}
