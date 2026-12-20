package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AddAlert
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.PregnancyCatalog
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonLight
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun MaternalVitalsCard(
    lang: AppLang,
    logs: List<DailyLog>,
    onAddVitalsLog: (DailyLog, String) -> Unit
) {
    var showVitalsDialog by remember { mutableStateOf(false) }

    val vitalsLogs = remember(logs) {
        logs.filter { it.logType == "VITALS" }
    }
    val latestVitals = vitalsLogs.firstOrNull()
    val weightPoints = remember(vitalsLogs) {
        vitalsLogs.take(8).reversed().mapNotNull { log ->
            val w = Regex("([0-9]+\\.?[0-9]*)\\s*kg", RegexOption.IGNORE_CASE)
                .find(log.metricValue)?.groupValues?.getOrNull(1)?.toFloatOrNull()
            if (w != null) log.dateStr to w else null
        }
    }
    val latestHighBp = remember(latestVitals) {
        val text = "${latestVitals?.title.orEmpty()} ${latestVitals?.details.orEmpty()}"
        val bpMatch = Regex("(\\d{2,3})\\s*/\\s*(\\d{2,3})").find(text)
        val sys = bpMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val dia = bpMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
        sys >= 140 || dia >= 90
    }

    CareSectionCard(
        title = tr(lang, "Mother Vitals (Weight, BP & Sugar)", "माँ के स्वास्थ्य मान (वज़न, BP व शुगर)"),
        icon = Icons.Filled.MonitorWeight,
        action = {
            TextButton(
                onClick = { showVitalsDialog = true },
                modifier = Modifier.testTag("preg_add_vitals_btn")
            ) {
                Text(tr(lang, "+ Log Vitals", "+ दर्ज करें"))
            }
        }
    ) {
        if (latestVitals == null) {
            Text(
                text = tr(
                    lang,
                    "Track maternal weight (kg), blood pressure, hemoglobin & sugar before every checkup.",
                    "हर डॉक्टर जाँच से पहले माँ का वज़न (kg), BP, हीमोग्लोबिन और शुगर यहाँ दर्ज करें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${DateUtilsCompat.formatDisplay(latestVitals.dateStr)} • ${latestVitals.title}",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandIndigo
                    )
                    if (latestVitals.details.isNotBlank()) {
                        Text(latestVitals.details, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (latestHighBp) {
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(12.dp), color = AlertCrimsonLight, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = "High BP warning", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(
                            lang,
                            "Elevated blood pressure recorded (≥ 140/90). Please contact your obstetrician promptly.",
                            "BP बढ़ा हुआ दर्ज हुआ है (≥ 140/90)। कृपया तुरंत अपने डॉक्टर से परामर्श लें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = AlertCrimson
                    )
                }
            }
        }

        if (weightPoints.size >= 2) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr(lang, "Maternal Weight Trend (kg)", "माँ के वज़न का ग्राफ (kg)"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val lineColor = BrandIndigo
            val dotColor = BrandRose
            Canvas(modifier = Modifier.fillMaxWidth().height(90.dp).padding(vertical = 8.dp)) {
                val minW = (weightPoints.minOf { it.second } - 1f).coerceAtLeast(25f)
                val maxW = (weightPoints.maxOf { it.second } + 1f).coerceAtLeast(minW + 2f)
                val stepX = size.width / (weightPoints.size - 1).coerceAtLeast(1)
                val path = Path()
                weightPoints.forEachIndexed { idx, (_, w) ->
                    val x = idx * stepX
                    val y = size.height - ((w - minW) / (maxW - minW)) * size.height
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color = lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
                weightPoints.forEachIndexed { idx, (_, w) ->
                    val x = idx * stepX
                    val y = size.height - ((w - minW) / (maxW - minW)) * size.height
                    drawCircle(color = dotColor, radius = 8f, center = Offset(x, y))
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("${weightPoints.first().first}: ${weightPoints.first().second} kg", style = MaterialTheme.typography.labelSmall)
                Text("${weightPoints.last().first}: ${weightPoints.last().second} kg", style = MaterialTheme.typography.labelSmall, color = WellnessSage)
            }
        }
    }

    if (showVitalsDialog) {
        var weightInput by remember { mutableStateOf("") }
        var bpInput by remember { mutableStateOf("") }
        var sugarInput by remember { mutableStateOf("") }
        var hbInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showVitalsDialog = false },
            title = { Text(tr(lang, "Log Mother's Vitals", "माँ का वज़न, BP व शुगर दर्ज करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightInput,
                        onValueChange = { weightInput = it },
                        label = { Text(tr(lang, "Weight (kg) e.g. 62.5", "वज़न (किग्रा) जैसे 62.5")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bpInput,
                        onValueChange = { bpInput = it },
                        label = { Text(tr(lang, "Blood Pressure e.g. 120/80", "ब्लड प्रेशर (BP) जैसे 120/80")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sugarInput,
                        onValueChange = { sugarInput = it },
                        label = { Text(tr(lang, "Blood Sugar mg/dL (optional)", "ब्लड शुगर (वैकल्पिक)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = hbInput,
                        onValueChange = { hbInput = it },
                        label = { Text(tr(lang, "Hemoglobin g/dL (optional)", "हीमोग्लोबिन Hb (वैकल्पिक)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = weightInput.isNotBlank() || bpInput.isNotBlank() || sugarInput.isNotBlank(),
                    onClick = {
                        val wClean = weightInput.trim()
                        val bpClean = bpInput.trim()
                        val titleParts = buildList {
                            if (wClean.isNotBlank()) add("${wClean} kg")
                            if (bpClean.isNotBlank()) add("BP $bpClean")
                        }
                        val detailsParts = buildList {
                            if (bpClean.isNotBlank()) add("BP: $bpClean")
                            if (sugarInput.isNotBlank()) add("Sugar: ${sugarInput.trim()} mg/dL")
                            if (hbInput.isNotBlank()) add("Hb: ${hbInput.trim()} g/dL")
                        }
                        onAddVitalsLog(
                            DailyLog(
                                journeyType = JourneyType.PREGNANT.code,
                                logType = "VITALS",
                                dateStr = DateUtilsCompat.todayIso(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = titleParts.joinToString(" • ").ifBlank { "Vitals Check" },
                                metricValue = if (wClean.isNotBlank()) "$wClean kg" else bpClean,
                                details = detailsParts.joinToString(" • ")
                            ),
                            tr(lang, "Mother vitals saved securely", "स्वास्थ्य मान सुरक्षित सेव हो गए")
                        )
                        showVitalsDialog = false
                    }
                ) {
                    Text(tr(lang, "Save", "सेव करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showVitalsDialog = false }) { Text(tr(lang, "Cancel", "रद्द करें")) }
            }
        )
    }
}

@Composable
fun TodaysMedicinesCard(
    lang: AppLang,
    reminders: List<CareReminder>,
    logs: List<DailyLog>,
    onAddDoseLog: (DailyLog, String) -> Unit,
    onDeleteLog: (String, String) -> Unit,
    onAddMedicineReminder: (CareReminder, String) -> Unit
) {
    var showAddMedDialog by remember { mutableStateOf(false) }
    val todayIso = remember { DateUtilsCompat.todayIso() }
    val medReminders = remember(reminders) {
        reminders.filter {
            it.journeyType == JourneyType.PREGNANT.code && it.reminderType.equals("MEDICINE", ignoreCase = true)
        }
    }
    val todayDoseLogs = remember(logs, todayIso) {
        logs.filter { it.logType == "MEDICINE_DOSE" && it.dateStr == todayIso }
    }

    CareSectionCard(
        title = tr(
            lang,
            "Today's Doctor-Prescribed Medicines",
            "आज की डॉक्टर-बताई दवाइयाँ",
            "Aaj ki Doctor-Prescribed Medicines",
            "आजची डॉक्टरांची औषधे",
            "আজকের ডাক্তারের ওষুধ",
            "இன்றைய மருத்துவர் பரிந்துரைத்த மருந்துகள்"
        ),
        icon = Icons.Filled.Medication,
        action = {
            TextButton(
                onClick = { showAddMedDialog = true },
                modifier = Modifier.testTag("preg_add_med_btn")
            ) {
                Text(tr(lang, "+ Add", "+ जोड़ें", "+ Add", "+ जोडा", "+ যোগ", "+ சேர்"))
            }
        }
    ) {
        if (medReminders.isEmpty()) {
            Text(
                text = tr(
                    lang,
                    "Add your doctor-prescribed supplements (e.g. Folic Acid, Iron, Calcium) to mark today's dose with 1 tap.",
                    "अपनी डॉक्टर की बताई दवा (जैसे फोलिक एसिड, आयरन, कैल्शियम) यहाँ जोड़ें और रोज़ 1 टैप में 'ले ली' मार्क करें।",
                    "Apni doctor ki batai dawa (Folic Acid, Iron, Calcium) yahan add karein aur roz 1 tap mein mark karein.",
                    "तुमची डॉक्टरांची औषधे येथे जोडा आणि दररोज १ टॅपमध्ये घेतल्याची नोंद करा.",
                    "ডাক্তারের দেওয়া ওষুধ (ফলিক অ্যাসিড, আয়রন, ক্যালসিয়াম) এখানে যোগ করে প্রতিদিন ১ ট্যাপে চিহ্নিত করুন।",
                    "மருத்துவர் பரிந்துரைத்த மருந்துகளைச் சேர்த்து தினமும் 1 தட்டலில் குறிக்கவும்."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            medReminders.take(6).forEach { med ->
                val doseLog = todayDoseLogs.firstOrNull {
                    it.title == med.id || it.details.equals(med.title, ignoreCase = true)
                }
                val takenToday = doseLog != null
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                ) {
                    Checkbox(
                        checked = takenToday,
                        onCheckedChange = { nowChecked ->
                            if (nowChecked && !takenToday) {
                                onAddDoseLog(
                                    DailyLog(
                                        journeyType = JourneyType.PREGNANT.code,
                                        logType = "MEDICINE_DOSE",
                                        dateStr = todayIso,
                                        timeStr = DateUtilsCompat.nowTime(),
                                        title = med.id.ifBlank { med.title },
                                        metricValue = "TAKEN",
                                        details = med.title
                                    ),
                                    tr(
                                        lang,
                                        "Today's dose marked taken!",
                                        "आज की दवा 'ले ली' दर्ज हुई!",
                                        "Aaj ki dose mark ho gayi!",
                                        "आजचा डोस नोंदवला!",
                                        "আজকের ডোজ সংরক্ষিত হয়েছে!",
                                        "இன்றைய மருந்து பதிவு செய்யப்பட்டது!"
                                    )
                                )
                            } else if (!nowChecked && doseLog != null) {
                                onDeleteLog(
                                    doseLog.id,
                                    tr(lang, "Today's dose unchecked", "आज की दवा टिक हटाई गई", "Dose uncheck kiya gaya")
                                )
                            }
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(med.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = listOfNotNull(
                                med.scheduleText.takeIf { it.isNotBlank() },
                                if (med.doctorConfirmed) tr(lang, "Doctor confirmed", "डॉक्टर सत्यापित") else null,
                                if (takenToday) tr(lang, "Taken today", "आज ली गई") else null
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (takenToday) WellnessSage else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showAddMedDialog) {
        var medTitle by remember { mutableStateOf("") }
        var medTime by remember { mutableStateOf("09:00 AM") }
        AlertDialog(
            onDismissRequest = { showAddMedDialog = false },
            title = { Text(tr(lang, "Add Prescribed Medicine", "डॉक्टर-बताई दवा जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = medTitle,
                        onValueChange = { medTitle = it },
                        label = { Text(tr(lang, "Medicine Name (from prescription)", "दवा का नाम (पर्चे अनुसार)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = medTime,
                        onValueChange = { medTime = it },
                        label = { Text(tr(lang, "Schedule Time (e.g. 09:00 AM)", "समय (जैसे 09:00 AM)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = medTitle.isNotBlank(),
                    onClick = {
                        onAddMedicineReminder(
                            CareReminder(
                                journeyType = JourneyType.PREGNANT.code,
                                reminderType = "MEDICINE",
                                title = medTitle.trim(),
                                scheduleText = medTime.trim(),
                                dueDate = DateUtilsCompat.todayIso(),
                                doctorConfirmed = true
                            ),
                            tr(lang, "Medicine added with alarm", "दवा रिमाइंडर अलार्म के साथ जुड़ गई")
                        )
                        showAddMedDialog = false
                    }
                ) {
                    Text(tr(lang, "Save", "सेव करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddMedDialog = false }) { Text(tr(lang, "Cancel", "रद्द करें")) }
            }
        )
    }
}

@Composable
fun AncMilestonesChecklistCard(
    lang: AppLang,
    currentTrimester: Int,
    lmpDate: String,
    logs: List<DailyLog>,
    onToggleMilestoneDone: (DailyLog, String) -> Unit,
    onDeleteLog: (String, String) -> Unit,
    onScheduleMilestoneReminder: (CareReminder, String) -> Unit
) {
    val ancLogs = remember(logs) { logs.filter { it.logType == "ANC_CHECK" } }
    val completedCodes = remember(ancLogs) { ancLogs.map { it.title }.toSet() }
    val items = PregnancyCatalog.ancMilestones
    val doneCount = items.count { it.code in completedCodes }
    val todayIso = remember { DateUtilsCompat.todayIso() }

    fun computeTargetDueDate(code: String): String {
        val targetWeek = when (code) {
            "ANC_VIABILITY" -> 7
            "ANC_NT_SCAN" -> 12
            "ANC_TT_1" -> 16
            "ANC_ANOMALY" -> 19
            "ANC_OGTT" -> 26
            else -> 34
        }
        return if (DateUtilsCompat.parseIso(lmpDate) != null) {
            val computed = DateUtilsCompat.addDaysIso(lmpDate, targetWeek * 7)
            if (computed < todayIso) DateUtilsCompat.addDaysIso(todayIso, 1) else computed
        } else {
            DateUtilsCompat.addDaysIso(todayIso, 1)
        }
    }

    CareSectionCard(
        title = tr(
            lang,
            "ANC Scans & Vaccine Checklist ($doneCount/${items.size})",
            "गर्भावस्था स्कैन व टीकाकरण चेकलिस्ट ($doneCount/${items.size})",
            "ANC Scans & Vaccine Checklist ($doneCount/${items.size})",
            "ANC स्कॅन आणि लसीकरण यादी ($doneCount/${items.size})",
            "ANC স্ক্যান ও টিকাকরণ তালিকা ($doneCount/${items.size})",
            "ANC ஸ்கேன் & தடுப்பூசி பட்டியல் ($doneCount/${items.size})"
        ),
        icon = Icons.Filled.AssignmentTurnedIn
    ) {
        LinearProgressIndicator(
            progress = { (doneCount.toFloat() / items.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = WellnessSage,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
        )
        Spacer(Modifier.height(8.dp))
        items.forEach { item ->
            val existingLog = ancLogs.firstOrNull { it.title == item.code }
            val checked = existingLog != null
            val isCurrentTri = item.trimester == currentTrimester
            val dueIso = computeTargetDueDate(item.code)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isCurrentTri) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { nowChecked ->
                            if (nowChecked && !checked) {
                                onToggleMilestoneDone(
                                    DailyLog(
                                        journeyType = JourneyType.PREGNANT.code,
                                        logType = "ANC_CHECK",
                                        dateStr = todayIso,
                                        timeStr = DateUtilsCompat.nowTime(),
                                        title = item.code,
                                        metricValue = "DONE",
                                        details = tr(lang, item.titleEn, item.titleHi)
                                    ),
                                    tr(lang, "${item.titleEn} marked done!", "${item.titleHi} पूरा दर्ज हुआ!")
                                )
                            } else if (!nowChecked && existingLog != null) {
                                onDeleteLog(
                                    existingLog.id,
                                    tr(lang, "Milestone unchecked", "चेकलिस्ट टिक हटाया गया")
                                )
                            }
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.weekWindow} • ${tr(lang, item.titleEn, item.titleHi)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isCurrentTri) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                    IconButton(
                        onClick = {
                            onScheduleMilestoneReminder(
                                CareReminder(
                                    journeyType = JourneyType.PREGNANT.code,
                                    reminderType = item.reminderType,
                                    title = tr(lang, item.titleEn, item.titleHi),
                                    scheduleText = "09:30 AM",
                                    dueDate = dueIso,
                                    notes = "${item.weekWindow} ANC milestone"
                                ),
                                tr(
                                    lang,
                                    "Scheduled in Calendar for ${DateUtilsCompat.formatDisplay(dueIso)}!",
                                    "${DateUtilsCompat.formatDisplay(dueIso)} के लिए कैलेंडर में सेट हो गया!"
                                )
                            )
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddAlert,
                            contentDescription = "Add scan or vaccine reminder",
                            tint = BrandIndigo,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HospitalBagChecklistCard(
    lang: AppLang,
    logs: List<DailyLog>,
    onMarkBagItemPacked: (DailyLog, String) -> Unit,
    onDeleteLog: (String, String) -> Unit
) {
    val bagLogs = remember(logs) { logs.filter { it.logType == "HOSPITAL_BAG" } }
    val packedCodes = remember(bagLogs) { bagLogs.map { it.title }.toSet() }
    val items = PregnancyCatalog.hospitalBagItems
    val packedCount = items.count { it.code in packedCodes }

    CareSectionCard(
        title = tr(
            lang,
            "Hospital Delivery Bag ($packedCount/${items.size})",
            "अस्पताल डिलीवरी बैग तैयारी ($packedCount/${items.size})",
            "Hospital Delivery Bag ($packedCount/${items.size})",
            "हॉस्पिटल डिलिव्हरी बॅग ($packedCount/${items.size})",
            "হাসপাতালের ব্যাগ প্রস্তুতি ($packedCount/${items.size})",
            "மருத்துவமனை பை ($packedCount/${items.size})"
        ),
        icon = Icons.Filled.Luggage
    ) {
        LinearProgressIndicator(
            progress = { (packedCount.toFloat() / items.size.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = BrandRose,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
        )
        Spacer(Modifier.height(6.dp))
        items.forEach { item ->
            val existingLog = bagLogs.firstOrNull { it.title == item.code }
            val packed = existingLog != null
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = packed,
                    onCheckedChange = { nowChecked ->
                        if (nowChecked && !packed) {
                            onMarkBagItemPacked(
                                DailyLog(
                                    journeyType = JourneyType.PREGNANT.code,
                                    logType = "HOSPITAL_BAG",
                                    dateStr = DateUtilsCompat.todayIso(),
                                    timeStr = DateUtilsCompat.nowTime(),
                                    title = item.code,
                                    metricValue = "PACKED",
                                    details = tr(lang, item.titleEn, item.titleHi)
                                ),
                                tr(lang, "Packed item saved!", "सामान पैक लिस्ट में सेव हो गया!")
                            )
                        } else if (!nowChecked && existingLog != null) {
                            onDeleteLog(
                                existingLog.id,
                                tr(lang, "Removed from packed list", "पैक लिस्ट से हटाया गया")
                            )
                        }
                    }
                )
                Text(
                    text = tr(lang, item.titleEn, item.titleHi),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun UrgentWarningSignsCard(
    lang: AppLang,
    onOpenEmergencySos: () -> Unit
) {
    val warnings = remember(lang) {
        listOf(
            tr(
                lang,
                "Sudden swelling of face, hands, or feet",
                "अचानक चेहरे, हाथ या पैरों में तेज सूजन",
                "Chehre, haath ya pairon mein achanak sujan",
                "चेहरा, हात किंवा पायांवर अचानक सूज",
                "মুখ, হাত বা পায়ে হঠাৎ তীব্র ফোলা",
                "முகம், கை அல்லது கால்களில் திடீர் வீக்கம்"
            ),
            tr(
                lang,
                "Severe headache or blurred / double vision",
                "तेज सिरदर्द या आंखों के सामने धुंधलापन",
                "Tez sir dard ya aankhon ke aage dhundhlapan",
                "तीव्र डोकेदुखी किंवा अंधुक दिसणे",
                "তীব্র মাথাব্যথা বা চোখে ঝাপসা দেখা",
                "கடுமையான தலைவலி அல்லது மங்கலான பார்வை"
            ),
            tr(
                lang,
                "Vaginal bleeding or sudden fluid leakage",
                "योनि से ब्लीडिंग या पानी की थैली से रिसाव",
                "Bleeding ya achanak paani (fluid) behna",
                "रक्तस्त्राव किंवा पाणी गळती होणे",
                "রক্তপাত বা হঠাৎ জল ভাঙা",
                "ரத்தப்போக்கு அல்லது திடீர் நீர் கசிவு"
            ),
            tr(
                lang,
                "Noticeably reduced baby kicks (< 10 in 2 hours)",
                "शिशु की हलचल कम होना (2 घंटे में 10 से कम किक)",
                "Baby kicks kam hona (2 ghante mein 10 se kam)",
                "बाळाची हालचाल कमी होणे (२ तासात १० पेक्षा कमी)",
                "শিশুর নড়াচড়া কমে যাওয়া (২ ঘণ্টায় ১০ বারের কম)",
                "குழந்தையின் அசைவு குறைதல் (2 மணி நேரத்தில் < 10)"
            ),
            tr(
                lang,
                "High fever, severe abdominal pain, or breathing trouble",
                "तेज बुखार, तेज पेट दर्द या सांस लेने में तकलीफ",
                "Tez bukhar, tez pet dard ya saans lene mein takleef",
                "तीव्र ताप, पोटदुखी किंवा श्वास घेण्यास त्रास",
                "উচ্চ জ্বর, তীব্র পেটব্যথা বা শ্বাসকষ্ট",
                "அதிக காய்ச்சல், கடும் வயிற்று வலி அல்லது மூச்சுத் திணறல்"
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = WarmAmberLight,
        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("preg_warning_signs_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = "Urgent warning signs", tint = AlertCrimson, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr(
                        lang,
                        "When to Go to Hospital Immediately",
                        "कब तुरंत अस्पताल / डॉक्टर के पास जाएं",
                        "Kab Turant Hospital Jayein",
                        "तातडीने रुग्णालयात केव्हा जावे",
                        "কখন অবিলম্বে হাসপাতালে যাবেন",
                        "எப்போது உடனடியாக மருத்துவமனைக்குச் செல்ல வேண்டும்"
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = AlertCrimson
                )
            }
            warnings.forEach { sign ->
                Text("• $sign", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            OutlinedButton(
                onClick = onOpenEmergencySos,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertCrimson),
                border = BorderStroke(1.dp, AlertCrimson),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("preg_open_sos_btn")
            ) {
                Icon(Icons.Filled.Emergency, contentDescription = "Open Emergency SOS", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(lang, "Open Emergency SOS / Call 108", "आपातकालीन SOS / 108 खोलें", "Emergency SOS / 108 Call Karein"))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPregnancyDetailsDialog(
    lang: AppLang,
    currentProfile: JourneyProfile?,
    onDismiss: () -> Unit,
    onSave: (JourneyProfile) -> Unit
) {
    val base = currentProfile ?: JourneyProfile(journeyType = JourneyType.PREGNANT.code)
    var useEddMode by remember { mutableStateOf(false) }
    var doctor by remember { mutableStateOf(base.doctorName) }
    var hospital by remember { mutableStateOf(base.hospitalName) }
    var lmpDate by remember { mutableStateOf(base.lmpDate) }
    var eddInput by remember { mutableStateOf(base.eddDate) }
    var bloodGroup by remember { mutableStateOf(base.bloodGroup) }
    var medicines by remember { mutableStateOf(base.currentMedicines) }
    var allergies by remember { mutableStateOf(base.allergies) }
    var showDatePicker by remember { mutableStateOf(false) }

    val isDateValid = if (useEddMode) {
        eddInput.isBlank() || PregnancyCatalog.calculateLmpFromEdd(eddInput.trim()) != null
    } else {
        lmpDate.isBlank() || DateUtilsCompat.parseIso(lmpDate.trim()) != null
    }
    val effectiveLmp = if (useEddMode) {
        if (eddInput.isBlank()) lmpDate else PregnancyCatalog.calculateLmpFromEdd(eddInput.trim()).orEmpty()
    } else {
        lmpDate
    }
    val previewProgress = remember(effectiveLmp, isDateValid) {
        if (isDateValid && DateUtilsCompat.parseIso(effectiveLmp) != null) PregnancyCatalog.calculateProgress(effectiveLmp) else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Edit Pregnancy Care Details", "डॉक्टर, अस्पताल व तारीख अपडेट करें", "Pregnancy Details Update Karein")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = !useEddMode,
                        onClick = { useEddMode = false },
                        label = { Text(tr(lang, "By LMP Date", "LMP तारीख से", "LMP Date Se")) }
                    )
                    FilterChip(
                        selected = useEddMode,
                        onClick = { useEddMode = true },
                        label = { Text(tr(lang, "By Ultrasound EDD", "अल्ट्रासाउंड EDD से", "Ultrasound EDD Se")) }
                    )
                }

                OutlinedTextField(
                    value = if (useEddMode) eddInput else lmpDate,
                    onValueChange = {
                        if (useEddMode) {
                            eddInput = it
                            PregnancyCatalog.calculateLmpFromEdd(it)?.let { calc -> lmpDate = calc }
                        } else {
                            lmpDate = it
                        }
                    },
                    label = {
                        Text(
                            if (useEddMode) tr(lang, "Expected Delivery EDD (YYYY-MM-DD)", "अल्ट्रासाउंड डिलीवरी तारीख EDD (YYYY-MM-DD)")
                            else tr(lang, "Last Period LMP Date (YYYY-MM-DD)", "आखिरी पीरियड तारीख LMP (YYYY-MM-DD)")
                        )
                    },
                    isError = !isDateValid,
                    supportingText = if (!isDateValid) {
                        { Text(tr(lang, "Use valid YYYY-MM-DD date", "सही तारीख YYYY-MM-DD फ़ॉर्मेट में लिखें")) }
                    } else null,
                    trailingIcon = {
                        IconButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.testTag("preg_open_datepicker_btn")
                        ) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = "Pick date from calendar", tint = BrandIndigo)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("preg_edit_lmp_input")
                )

                if (previewProgress != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                lang,
                                "Auto-calculated: Week ${previewProgress.currentWeek} Day ${previewProgress.currentDayOfWeek} • EDD: ${DateUtilsCompat.formatDisplay(previewProgress.computedEddDate)}",
                                "स्वतः गणना: सप्ताह ${previewProgress.currentWeek}, दिन ${previewProgress.currentDayOfWeek} • EDD: ${DateUtilsCompat.formatDisplay(previewProgress.computedEddDate)}",
                                "Auto-calculated: Week ${previewProgress.currentWeek} Day ${previewProgress.currentDayOfWeek} • EDD: ${DateUtilsCompat.formatDisplay(previewProgress.computedEddDate)}"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandIndigo,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = doctor,
                    onValueChange = { doctor = it },
                    label = { Text(tr(lang, "Obstetrician / Doctor Name", "डॉक्टर का नाम")) },
                    modifier = Modifier.fillMaxWidth().testTag("preg_edit_doctor_input")
                )
                OutlinedTextField(
                    value = hospital,
                    onValueChange = { hospital = it },
                    label = { Text(tr(lang, "Hospital / Clinic Name", "अस्पताल / क्लिनिक का नाम")) },
                    modifier = Modifier.fillMaxWidth().testTag("preg_edit_hospital_input")
                )
                OutlinedTextField(
                    value = bloodGroup,
                    onValueChange = { bloodGroup = it },
                    label = { Text(tr(lang, "Blood Group (e.g. O+)", "ब्लड ग्रुप (जैसे O+)")) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = medicines,
                    onValueChange = { medicines = it },
                    label = { Text(tr(lang, "Doctor-Prescribed Medicines", "डॉक्टर-बताई दवाइयाँ")) },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text(tr(lang, "Allergies (if any)", "एलर्जी (यदि कोई हो)")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = isDateValid,
                onClick = {
                    val finalLmp = effectiveLmp.trim()
                    val calcEdd = if (finalLmp.isNotBlank()) {
                        PregnancyCatalog.calculateProgress(finalLmp).computedEddDate
                    } else {
                        base.eddDate
                    }
                    onSave(
                        base.copy(
                            journeyType = JourneyType.PREGNANT.code,
                            status = "ACTIVE",
                            lmpDate = finalLmp,
                            eddDate = calcEdd,
                            doctorName = doctor.trim(),
                            hospitalName = hospital.trim(),
                            bloodGroup = bloodGroup.trim(),
                            currentMedicines = medicines.trim(),
                            allergies = allergies.trim()
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("preg_edit_save_btn")
            ) {
                Text(tr(lang, "Save", "सेव करें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr(lang, "Cancel", "रद्द करें"))
            }
        }
    )

    if (showDatePicker) {
        val currentTargetIso = if (useEddMode) eddInput else lmpDate
        val initialMillis = remember(currentTargetIso) {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            try {
                if (currentTargetIso.isNotBlank()) sdf.parse(currentTargetIso.trim())?.time else null
            } catch (_: Exception) {
                null
            } ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ms = datePickerState.selectedDateMillis
                        if (ms != null) {
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
                            val pickedIso = sdf.format(Date(ms))
                            if (useEddMode) {
                                eddInput = pickedIso
                                PregnancyCatalog.calculateLmpFromEdd(pickedIso)?.let { lmpDate = it }
                            } else {
                                lmpDate = pickedIso
                            }
                        }
                        showDatePicker = false
                    }
                ) { Text(tr(lang, "OK", "चुनें")) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
