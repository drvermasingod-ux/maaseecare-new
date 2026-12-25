package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.IvfCalendarDayKind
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun TriggerAndBetaHcgCountdownCard(
    lang: AppLang,
    treatmentType: String,
    ivfLogs: List<DailyLog>,
    ivfReminders: List<CareReminder>,
    onSaveTriggerAndBeta: (
        triggerName: String,
        triggerDateIso: String,
        triggerTimeStr: String,
        targetProc: String,
        betaDueIso: String
    ) -> Unit
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val summary = remember(treatmentType, ivfLogs, ivfReminders, nowMillis) {
        FertilityAndTreatmentCatalog.computeTriggerCountdown(
            treatmentType = treatmentType,
            ivfLogs = ivfLogs,
            reminders = ivfReminders,
            nowMillis = nowMillis
        )
    }

    LaunchedEffect(summary.hasTrigger) {
        if (summary.hasTrigger) {
            while (true) {
                delay(60_000L)
                nowMillis = System.currentTimeMillis()
            }
        }
    }

    var showDialog by remember { mutableStateOf(false) }

    CareSectionCard(
        title = tr(
            lang,
            "Trigger Shot & Beta-hCG Countdown",
            "ट्रिगर शॉट और बीटा-hCG काउंटडाउन",
            "Trigger Shot & Beta-hCG Countdown",
            "ट्रिगर शॉट व बीटा-hCG काउंटडाउन",
            "ট্রিগার শট ও বিটা-hCG কাউন্টডাউন",
            "டிரிகர் ஊசி & பீட்டா-hCG கவுண்ட்டவுன்"
        ),
        icon = Icons.Filled.Alarm,
        action = {
            TextButton(
                onClick = { showDialog = true },
                modifier = Modifier.testTag("ivf_set_trigger_btn")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Set trigger or Beta date", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "Set", "सेट करें", "Set", "सेट", "সেট", "அமை"))
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (summary.hasTrigger) SoftLavenderBg else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (summary.hasTrigger) LavenderBorder else Color.Transparent),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = summary.targetProcedureLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedPlum
                    )
                    if (summary.hasTrigger) {
                        val h = summary.hoursRemainingTo36hWindow ?: 0
                        val m = summary.minutesRemainingPart
                        Text(
                            text = if (summary.windowElapsed) {
                                tr(lang, "36h Window Reached", "36 घंटे पूरे हुए", "36h Window Ready", "३६ तास पूर्ण", "৩৬ ঘণ্টা পূর্ণ", "36 மணி முடிந்தது")
                            } else {
                                "${h}h ${m}m"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.windowElapsed) WellnessSage else RoyalPurpleDeep
                        )
                        Text(
                            text = "${summary.triggerName} • ${summary.triggerTimeStr}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalPurpleAccent,
                            maxLines = 1
                        )
                    } else {
                        Text(
                            text = tr(lang, "Not Logged", "दर्ज नहीं", "Not Set", "नोंद नाही", "সেট হয়নি", "பதிவு இல்லை"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DeepPlumInk
                        )
                        Text(
                            text = tr(lang, "Tap Set when clinic orders", "क्लिनिक टाइम मिलने पर सेट करें", "Clinic order pe set karein", "क्लिनिक वेळेवर सेट करा", "ক্লিনিক বললে সেট করুন", "மருத்துவர் சொன்னதும் அமைக்கவும்"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedPlum
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (summary.betaHcgDueIso.isNotBlank()) WellnessSageLight else SoftLavenderBg,
                border = BorderStroke(1.dp, if (summary.betaHcgDueIso.isNotBlank()) WellnessSage.copy(alpha = 0.35f) else LavenderBorder),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = tr(lang, "Beta-hCG Test Day", "बीटा-hCG टेस्ट दिन", "Beta-hCG Date", "बीटा-hCG दिवस", "বিটা-hCG দিন", "பீட்டா-hCG நாள்"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedPlum
                    )
                    if (summary.betaHcgDueIso.isNotBlank()) {
                        val daysLeft = summary.daysUntilBetaHcg ?: 0
                        Text(
                            text = when {
                                daysLeft > 0 -> tr(lang, "In $daysLeft days", "$daysLeft दिन बाद", "$daysLeft din baad", "$daysLeft दिवसांत", "$daysLeft দিন বাকি", "$daysLeft நாட்களில்")
                                daysLeft == 0 -> tr(lang, "Today!", "आज टेस्ट दिन!", "Aaj Hai!", "आज!", "আজ!", "இன்று!")
                                else -> tr(lang, "Due (${-daysLeft}d ago)", "तारीख बीती", "Date Passed", "तारीख झाली", "তারিখ পেরিয়েছে", "தேதி முடிந்தது")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = WellnessSage
                        )
                        Text(
                            text = DateUtilsCompat.formatDisplay(summary.betaHcgDueIso),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeepPlumInk
                        )
                    } else {
                        Text(
                            text = "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RoyalPurpleDeep
                        )
                        Text(
                            text = tr(lang, "Add clinic date calmly", "क्लिनिक तारीख लिखें", "Clinic date add karein", "तारीख नोंदवा", "ক্লিনিক তারিখ যোগ করুন", "மருத்துவமனை தேதி சேர்"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedPlum
                        )
                    }
                }
            }
        }
    }

    if (showDialog) {
        EditTriggerAndBetaDialog(
            lang = lang,
            treatmentType = treatmentType,
            current = summary,
            onDismiss = { showDialog = false },
            onSave = { name, trigDate, trigTime, proc, betaDate ->
                onSaveTriggerAndBeta(name, trigDate, trigTime, proc, betaDate)
                showDialog = false
            }
        )
    }
}

@Composable
private fun EditTriggerAndBetaDialog(
    lang: AppLang,
    treatmentType: String,
    current: com.example.data.model.TriggerCountdownSummary,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var trigName by remember { mutableStateOf(current.triggerName.ifBlank { "Ovitrelle / HCG Trigger" }) }
    var trigDate by remember { mutableStateOf(current.triggerDateIso.ifBlank { DateUtilsCompat.todayIso() }) }
    var trigTime by remember { mutableStateOf(current.triggerTimeStr.ifBlank { "10:00 PM" }) }
    var targetProc by remember {
        mutableStateOf(
            current.targetProcedureLabel.ifBlank {
                if (treatmentType == "IUI") "IUI Procedure (~36h)" else "Egg Retrieval (~36h)"
            }
        )
    }
    var betaDate by remember { mutableStateOf(current.betaHcgDueIso) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Trigger & Beta-hCG Schedule", "ट्रिगर व बीटा-hCG तारीख", "Trigger & Beta-hCG Setup", "ट्रिगर व बीटा-hCG वेळापत्रक", "ট্রিগার ও বিটা-hCG সময়", "டிரிகர் & பீட்டா-hCG நேரம்")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = trigName,
                    onValueChange = { trigName = it },
                    label = { Text(tr(lang, "Clinic Trigger Shot Name", "ट्रिगर इंजेक्शन नाम")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IsoDatePickerField(
                        value = trigDate,
                        onValueChange = { trigDate = it },
                        label = tr(lang, "Trigger Date", "तारीख (YYYY-MM-DD)"),
                        lang = lang,
                        testTag = "ivf_trigger_date_input",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = trigTime,
                        onValueChange = { trigTime = it },
                        label = { Text(tr(lang, "Exact Time (10:00 PM)", "सटीक समय")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = targetProc,
                    onValueChange = { targetProc = it },
                    label = { Text(tr(lang, "36h Target Procedure", "36 घंटे बाद प्रक्रिया")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                IsoDatePickerField(
                    value = betaDate,
                    onValueChange = { betaDate = it },
                    label = tr(lang, "Clinic Beta-hCG Date (YYYY-MM-DD)", "बीटा-hCG टेस्ट तारीख"),
                    lang = lang,
                    allowBlank = true,
                    testTag = "ivf_beta_date_input",
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = tr(
                        lang,
                        "Safety: Trigger timing is strictly clinic-prescribed; always double-check clinic slip.",
                        "सुरक्षा: ट्रिगर का समय केवल डॉक्टर की पर्ची के अनुसार ही लें।"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmAmber
                )
            }
        },
        confirmButton = {
            val isValidDates = DateUtilsCompat.parseIso(trigDate.trim()) != null &&
                (betaDate.isBlank() || DateUtilsCompat.parseIso(betaDate.trim()) != null)
            Button(
                enabled = isValidDates,
                onClick = { onSave(trigName.trim(), trigDate.trim(), trigTime.trim(), targetProc.trim(), betaDate.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
            ) {
                Text(tr(lang, "Save", "सेव करें", "Save", "जतन करा", "সংরক্ষণ", "சேமி"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Cancel", "रद्द")) }
        }
    )
}

@Composable
fun InteractiveTreatmentCalendarCard(
    lang: AppLang,
    treatmentStartDateStr: String,
    ivfLogs: List<DailyLog>,
    ivfReminders: List<CareReminder>,
    onOpenLogDialogForDate: (String) -> Unit,
    treatmentType: String = "IVF",
    onDeleteLog: (String, String) -> Unit = { _, _ -> }
) {
    val todayCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayMonthZero by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedIso by remember { mutableStateOf(DateUtilsCompat.todayIso()) }

    val triggerSummary = remember(treatmentType, ivfLogs, ivfReminders) {
        FertilityAndTreatmentCatalog.computeTriggerCountdown(treatmentType, ivfLogs, ivfReminders)
    }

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
        treatmentStartDateStr,
        ivfLogs,
        ivfReminders,
        triggerSummary.triggerDateIso,
        triggerSummary.betaHcgDueIso
    ) {
        FertilityAndTreatmentCatalog.buildTreatmentCalendarCells(
            year = displayYear,
            monthZeroBased = displayMonthZero,
            treatmentStartDateStr = treatmentStartDateStr,
            ivfLogs = ivfLogs,
            ivfReminders = ivfReminders,
            triggerDateIso = triggerSummary.triggerDateIso,
            betaHcgDueIso = triggerSummary.betaHcgDueIso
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

    val selectedLogs = remember(selectedIso, ivfLogs) {
        ivfLogs.filter { it.dateStr.trim() == selectedIso }
    }
    val selectedAppts = remember(selectedIso, ivfReminders) {
        ivfReminders.filter { !it.completed && it.dueDate.trim() == selectedIso }
    }

    CareSectionCard(
        title = tr(
            lang,
            "Stimulation & Clinic Calendar",
            "स्टिमुलेशन व क्लिनिक कैलेंडर",
            "Stimulation & Clinic Calendar",
            "स्टिमुलेशन व क्लिनिक कॅलेंडर",
            "স্টিমুলেশন ও ক্লিনিক ক্যালেন্ডার",
            "சிகிச்சை & மருத்துவமனை நாட்காட்டி"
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
                    modifier = Modifier.size(48.dp).testTag("ivf_cal_prev_month")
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
                    modifier = Modifier.size(48.dp).testTag("ivf_cal_next_month")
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

        val weekdays = if (lang == AppLang.HI) listOf("र", "सो", "मं", "बु", "गु", "शु", "श") else listOf("S", "M", "T", "W", "T", "F", "S")
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { wd ->
                Text(wd, style = MaterialTheme.typography.labelSmall, color = MutedPlum, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(4.dp))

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
                            IvfCalendarDayKind.BETA_HCG_DAY -> WellnessSageLight
                            IvfCalendarDayKind.PROCEDURE_DAY -> BrandRoseLight
                            IvfCalendarDayKind.TRIGGER_DAY -> WarmAmberLight
                            IvfCalendarDayKind.STIM_DAY -> SoftLavenderBg
                            IvfCalendarDayKind.NORMAL -> Color.Transparent
                        }
                        val borderColor = when {
                            isSelected -> RoyalPurpleDeep
                            cell.kind == IvfCalendarDayKind.TRIGGER_DAY -> WarmAmber
                            cell.isToday -> BrandIndigo
                            else -> Color.Transparent
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgColor)
                                .then(
                                    if (borderColor != Color.Transparent) {
                                        Modifier.border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
                                    } else Modifier
                                )
                                .clickable { selectedIso = cell.isoDate }
                                .testTag("ivf_cal_day_${cell.dayOfMonth}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${cell.dayOfMonth}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (cell.isToday || cell.kind != IvfCalendarDayKind.NORMAL) FontWeight.Bold else FontWeight.Medium,
                                    color = DeepPlumInk
                                )
                                if (cell.stimDayNumber != null) {
                                    Text(
                                        text = "S${cell.stimDayNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalPurpleAccent
                                    )
                                } else if (cell.hasInjectionLog || cell.hasScanOrLabLog || cell.hasAppointment) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    cell.hasScanOrLabLog -> BrandRose
                                                    cell.hasAppointment -> BrandIndigo
                                                    else -> RoyalPurpleAccent
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).height(46.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            IvfLegendChip(SoftLavenderBg, RoyalPurpleAccent, tr(lang, "Stim Days", "स्टिमुलेशन", "Stim"))
            IvfLegendChip(WarmAmberLight, WarmAmber, tr(lang, "Trigger", "ट्रिगर", "Trigger"))
            IvfLegendChip(BrandRoseLight, BrandRose, tr(lang, "Procedure", "प्रक्रिया", "Procedure"))
            IvfLegendChip(WellnessSageLight, WellnessSage, tr(lang, "Beta-hCG", "बीटा-hCG", "Beta-hCG"))
        }

        Spacer(Modifier.height(10.dp))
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
                    Text(
                        text = DateUtilsCompat.formatDisplay(selectedIso),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = DeepPlumInk
                    )
                    Button(
                        onClick = { onOpenLogDialogForDate(selectedIso) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("ivf_cal_log_day_btn")
                    ) {
                        Text(tr(lang, "+ Log Day", "+ दर्ज करें", "+ Log Day", "+ नोंदवा", "+ লিখুন", "+ சேர்க்க"), color = Color.White, maxLines = 1)
                    }
                }
                selectedAppts.forEach { appt ->
                    Text("• 📅 ${appt.title} (${appt.scheduleText})", style = MaterialTheme.typography.bodySmall, color = BrandIndigo)
                }
                if (selectedLogs.isEmpty() && selectedAppts.isEmpty()) {
                    Text(
                        text = tr(
                            lang,
                            "No treatment entries on this date yet. Tap '+ Log Day' to add injections or scan results.",
                            "इस तारीख पर अभी कोई रिकॉर्ड नहीं है। दवा या स्कैन जोड़ने के लिए '+ दर्ज करें' दबाएं।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                } else {
                    selectedLogs.forEach { log ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "• ${log.title} ${log.metricValue}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepPlumInk,
                                modifier = Modifier.weight(1f)
                            )
                            if (log.id.isNotBlank()) {
                                IconButton(
                                    onClick = { onDeleteLog(log.id, tr(lang, "Entry deleted", "प्रविष्टि हटाई गई")) },
                                    modifier = Modifier.size(48.dp).testTag("ivf_cal_del_log_${log.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete log ${log.title}",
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
private fun IvfLegendChip(fill: Color, stroke: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier.size(12.dp).clip(CircleShape).background(fill).border(1.dp, stroke, CircleShape)
        )
        Text(text, style = MaterialTheme.typography.labelSmall, color = DeepPlumInk)
    }
}

@Composable
fun EggToEmbryoFunnelCryoCard(
    lang: AppLang,
    ivfLogs: List<DailyLog>,
    onSaveEmbryoBank: (
        eggs: Int,
        matureM2: Int,
        fertilized: Int,
        day3: Int,
        day5: Int,
        frozen: Int,
        gradeNotes: String,
        cryoRenewal: String
    ) -> Unit
) {
    val summary = remember(ivfLogs) {
        FertilityAndTreatmentCatalog.extractEmbryoFunnelSummary(ivfLogs)
    }
    var showEditDialog by remember { mutableStateOf(false) }

    CareSectionCard(
        title = tr(
            lang,
            "Egg-to-Embryo Funnel & Cryo-Bank",
            "एग से एम्ब्रियो फ़नल व फ्रोजन बैंक",
            "Egg-to-Embryo Funnel & Cryo-Bank",
            "अंडी ते भ्रूण प्रगती व क्रायो-बँक",
            "ডিম্বাণু থেকে ভ্রূণ ও ক্রায়ো-ব্যাংক",
            "கருமுட்டை & உறைநிலை கரு வங்கி"
        ),
        icon = Icons.Filled.AcUnit,
        action = {
            TextButton(
                onClick = { showEditDialog = true },
                modifier = Modifier.testTag("ivf_edit_embryo_bank_btn")
            ) {
                Text(tr(lang, "Update Lab", "लैब अपडेट", "Update", "अपडेट", "আপডেট", "புதுப்பி"))
            }
        }
    ) {
        if (!summary.hasAnyData) {
            Text(
                text = tr(
                    lang,
                    "Track clinic-shared counts across Eggs Retrieved -> Mature M2 -> Fertilized -> Day 3 -> Day 5 Blastocysts -> Frozen Cryo-Bank & renewal date.",
                    "लैब से मिली संख्याएँ (अंडे निकले -> परिपक्व M2 -> फर्टिलाइज़ -> डे 3 -> डे 5 -> फ्रोजन) और रिन्यूअल तारीख यहाँ सुरक्षित रखें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showEditDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(tr(lang, "Add Clinic Embryo Report", "क्लिनिक एम्ब्रियो विवरण जोड़ें"))
            }
        } else {
            val baseMax = listOf(summary.eggsRetrieved, summary.matureM2, summary.fertilized, 1).max().toFloat()
            EmbryoFunnelBarRow(tr(lang, "Eggs Retrieved", "निकले अंडे"), summary.eggsRetrieved, baseMax, RoyalPurpleAccent)
            EmbryoFunnelBarRow(tr(lang, "Mature (M2)", "परिपक्व (M2)"), summary.matureM2, baseMax, BrandIndigo)
            EmbryoFunnelBarRow(tr(lang, "Fertilized", "फर्टिलाइज़ हुए"), summary.fertilized, baseMax, BrandRose)
            EmbryoFunnelBarRow(tr(lang, "Day 3 Embryos", "डे-3 एम्ब्रियो"), summary.day3Embryos, baseMax, WarmAmber)
            EmbryoFunnelBarRow(tr(lang, "Day 5 Blastocysts", "डे-5 ब्लास्टोसिस्ट"), summary.day5Blastocysts, baseMax, WellnessSage)
            EmbryoFunnelBarRow(tr(lang, "Frozen Cryo-Bank", "फ्रोजन क्रायो-बैंक"), summary.frozenEmbryos, baseMax, RoyalPurpleDeep)

            if (summary.gradeNotes.isNotBlank() || summary.cryoRenewalDate.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(shape = RoundedCornerShape(12.dp), color = SoftLavenderBg, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (summary.gradeNotes.isNotBlank()) {
                            Text(
                                text = tr(lang, "Grades: ${summary.gradeNotes}", "ग्रेड व विवरण: ${summary.gradeNotes}"),
                                style = MaterialTheme.typography.bodySmall,
                                color = DeepPlumInk
                            )
                        }
                        if (summary.cryoRenewalDate.isNotBlank()) {
                            Text(
                                text = tr(lang, "Cryo Renewal Date: ${summary.cryoRenewalDate}", "क्रायो रिन्यूअल तारीख: ${summary.cryoRenewalDate}"),
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalPurpleDeep
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var eggs by remember { mutableStateOf(summary.eggsRetrieved.toString()) }
        var mature by remember { mutableStateOf(summary.matureM2.toString()) }
        var fert by remember { mutableStateOf(summary.fertilized.toString()) }
        var day3 by remember { mutableStateOf(summary.day3Embryos.toString()) }
        var day5 by remember { mutableStateOf(summary.day5Blastocysts.toString()) }
        var frozen by remember { mutableStateOf(summary.frozenEmbryos.toString()) }
        var grades by remember { mutableStateOf(summary.gradeNotes) }
        var renewal by remember { mutableStateOf(summary.cryoRenewalDate) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(tr(lang, "Update Embryo Funnel & Cryo-Bank", "एम्ब्रियो लैब व फ्रोजन बैंक अपडेट")) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField(tr(lang, "Eggs", "अंडे"), eggs, { eggs = it }, Modifier.weight(1f))
                        NumberField(tr(lang, "Mature M2", "परिपक्व M2"), mature, { mature = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField(tr(lang, "Fertilized", "फर्टिलाइज़"), fert, { fert = it }, Modifier.weight(1f))
                        NumberField(tr(lang, "Day 3", "डे 3"), day3, { day3 = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumberField(tr(lang, "Day 5 Blasts", "डे 5"), day5, { day5 = it }, Modifier.weight(1f))
                        NumberField(tr(lang, "Frozen", "फ्रोजन"), frozen, { frozen = it }, Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = grades,
                        onValueChange = { grades = it },
                        label = { Text(tr(lang, "Clinic Grades (e.g., 4AA, 4AB)", "एम्ब्रियो ग्रेड (जैसे 4AA, 4AB)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = renewal,
                        onValueChange = { renewal = it },
                        label = tr(lang, "Cryo Storage Renewal (YYYY-MM-DD)", "क्रायो रिन्यूअल तारीख"),
                        lang = lang,
                        allowBlank = true,
                        testTag = "ivf_cryo_renewal_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val validRenewal = renewal.isBlank() || DateUtilsCompat.parseIso(renewal.trim()) != null
                Button(
                    enabled = validRenewal,
                    onClick = {
                        onSaveEmbryoBank(
                            eggs.toIntOrNull() ?: 0,
                            mature.toIntOrNull() ?: 0,
                            fert.toIntOrNull() ?: 0,
                            day3.toIntOrNull() ?: 0,
                            day5.toIntOrNull() ?: 0,
                            frozen.toIntOrNull() ?: 0,
                            grades.trim(),
                            renewal.trim()
                        )
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Text(tr(lang, "Save", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }
}

@Composable
private fun EmbryoFunnelBarRow(label: String, count: Int, maxCount: Float, color: Color) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = DeepPlumInk)
            Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
        }
        Spacer(Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { (count.toFloat() / maxCount).coerceIn(0f, 1f) },
            color = color,
            trackColor = SoftLavenderBg,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp))
        )
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(3)) },
        label = { Text(label, maxLines = 1) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}
