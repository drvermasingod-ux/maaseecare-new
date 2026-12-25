package com.example.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyType
import com.example.data.model.PostpartumCatalog
import com.example.data.model.TreatmentExpense
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.SoftLavenderBg
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import com.example.ui.theme.WellnessSageLight

@Composable
fun DeliveryRecoveryRoadmapCard(
    lang: AppLang,
    deliveryType: String,
    daysSinceDelivery: Int,
    onSpeakSummary: (String) -> Unit
) {
    val guide = remember(deliveryType, daysSinceDelivery, lang) {
        PostpartumCatalog.getDeliveryRecoveryRoadmap(deliveryType, daysSinceDelivery, lang)
    }

    CareSectionCard(
        title = tr(
            lang,
            "Recovery Roadmap ($deliveryType)",
            "प्रसव प्रकार अनुसार रिकवरी प्लान",
            "Recovery Plan ($deliveryType)",
            "प्रसूतीनंतरचा रिकव्हरी आराखडा",
            "প্রসব পরবর্তী সুস্থতা গাইড",
            "பிரசவத்திற்குப் பிந்தைய மீட்பு திட்டம்"
        ),
        icon = Icons.Filled.Healing,
        action = {
            IconButton(
                onClick = {
                    val text = "${guide.phaseBadge}. ${guide.headline}. " +
                        guide.keyPoints.joinToString(". ") + ". ${guide.warningReminder}"
                    onSpeakSummary(text)
                },
                modifier = Modifier.size(48.dp).testTag("pp_recovery_tts_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen recovery roadmap", tint = BrandIndigo)
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SoftLavenderBg,
            border = BorderStroke(1.dp, LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Text(guide.phaseBadge, style = MaterialTheme.typography.labelLarge, color = BrandIndigo)
                Text(guide.headline, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = DeepPlumInk)
            }
        }
        Spacer(Modifier.height(6.dp))
        guide.keyPoints.forEach { point ->
            Text("• $point", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
        }
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = WarmAmberLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = guide.warningReminder,
                style = MaterialTheme.typography.bodySmall,
                color = WarmAmber,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Composable
fun MotherDailyChecklistCard(
    lang: AppLang,
    deliveryType: String,
    ppLogs: List<DailyLog>,
    todayIso: String,
    onUpsertLog: (String, DailyLog, String) -> Unit
) {
    val items = remember(deliveryType, lang) {
        PostpartumCatalog.getPostpartumMotherChecklistItems(deliveryType, lang)
    }
    val docId = "pp_mother_check_$todayIso"
    val completedSet = remember(ppLogs, docId) {
        ppLogs.firstOrNull { it.logType == "MOTHER_DAILY" && it.title == docId }
            ?.details?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    CareSectionCard(
        title = tr(
            lang,
            "Today's Mother Care Checklist (${completedSet.size}/${items.size})",
            "आज की माँ की देखभाल सूची (${completedSet.size}/${items.size})",
            "Today's Mother Care (${completedSet.size}/${items.size})",
            "आजची आईची काळजी यादी",
            "আজকের মায়ের যত্ন তালিকা",
            "இன்றைய தாய் பராமரிப்பு பட்டியல்"
        ),
        icon = Icons.Filled.CheckCircle
    ) {
        items.forEach { (key, label) ->
            val isChecked = key in completedSet
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Checkbox(
                    checked = isChecked,
                    onCheckedChange = { checked ->
                        val next = if (checked) completedSet + key else completedSet - key
                        onUpsertLog(
                            docId,
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "MOTHER_DAILY",
                                dateStr = todayIso,
                                timeStr = DateUtilsCompat.nowTime(),
                                title = docId,
                                metricValue = "${next.size}/${items.size}",
                                details = next.joinToString(",")
                            ),
                            tr(lang, "Mother checklist saved", "आज की देखभाल सूची अपडेट")
                        )
                    },
                    modifier = Modifier.testTag("pp_mother_chk_$key")
                )
                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun PostpartumJaapaDietCard(
    lang: AppLang,
    deliveryType: String,
    daysSinceDelivery: Int,
    onSpeakSummary: (String) -> Unit
) {
    val diet = remember(deliveryType, daysSinceDelivery, lang) {
        PostpartumCatalog.getPostpartumJaapaDietPlan(deliveryType, daysSinceDelivery, lang)
    }

    CareSectionCard(
        title = tr(
            lang,
            "Indian Postpartum Diet & Lactation (Jaapa)",
            "भारतीय जापा आहार व दूध बढ़ाने का पोषण",
            "Jaapa Diet & Lactation Plan",
            "प्रसूतीनंतरचा आहार व दूध वाढवणे",
            "প্রসব পরবর্তী পুষ্টি ও জাফা খাদ্যতালিকা",
            "பிரசவத்திற்குப் பிந்தைய உணவு & தாய்ப்பால்"
        ),
        icon = Icons.Filled.RestaurantMenu,
        action = {
            IconButton(
                onClick = {
                    val tts = "${diet.phaseTitle}. Morning: ${diet.morning}. Breakfast: ${diet.breakfast}. Lunch: ${diet.lunch}. Snack: ${diet.lactationSnack}. Dinner: ${diet.dinner}. ${diet.ironCalciumTip}"
                    onSpeakSummary(tts)
                },
                modifier = Modifier.size(48.dp).testTag("pp_diet_tts_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen postpartum diet", tint = BrandRose)
            }
        }
    ) {
        Text(diet.phaseTitle, style = MaterialTheme.typography.labelLarge, color = BrandRose)
        Spacer(Modifier.height(4.dp))
        Text("• ${tr(lang, "Morning", "सुबह")}: ${diet.morning}", style = MaterialTheme.typography.bodySmall)
        Text("• ${tr(lang, "Breakfast", "नाश्ता")}: ${diet.breakfast}", style = MaterialTheme.typography.bodySmall)
        Text("• ${tr(lang, "Lunch", "दोपहर")}: ${diet.lunch}", style = MaterialTheme.typography.bodySmall)
        Text("• ${tr(lang, "Lactation Snack", "स्नैक")}: ${diet.lactationSnack}", style = MaterialTheme.typography.bodySmall)
        Text("• ${tr(lang, "Dinner", "रात")}: ${diet.dinner}", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = WellnessSageLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = diet.ironCalciumTip,
                style = MaterialTheme.typography.bodySmall,
                color = DeepPlumInk,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Composable
fun PostnatalCheckupAndCycleCard(
    lang: AppLang,
    deliveryDateIso: String,
    ppLogs: List<DailyLog>,
    todayIso: String,
    onAddLog: (DailyLog, String) -> Unit,
    onAddReminder: (CareReminder, String) -> Unit
) {
    val sixWeekIso = remember(deliveryDateIso, todayIso) {
        if (DateUtilsCompat.parseIso(deliveryDateIso) != null) {
            DateUtilsCompat.addDaysIso(deliveryDateIso, 42)
        } else {
            DateUtilsCompat.addDaysIso(todayIso, 42)
        }
    }
    var showPeriodReturnDialog by remember { mutableStateOf(false) }
    val periodReturnLogs = remember(ppLogs) { ppLogs.filter { it.logType == "PERIOD_RETURN" } }

    CareSectionCard(
        title = tr(
            lang,
            "6-Week Postnatal Review & Cycle Return",
            "6-सप्ताह डॉक्टर जाँच और पीरियड वापसी",
            "6-Week Review & Period Return",
            "६-आठवडे तपासणी व मासिक पाळी",
            "৬-সপ্তাহের চেকআপ ও পিরিয়ড",
            "6-வார மருத்துவ பரிசோதனை"
        ),
        icon = Icons.Filled.CalendarToday
    ) {
        Text(
            text = tr(
                lang,
                "6-Week OB/GYN Checkup Target: ${DateUtilsCompat.formatDisplay(sixWeekIso)} — ask doctor about stitches/uterus healing, Hemoglobin, Thyroid/Sugar re-check, and birth spacing.",
                "6-सप्ताह डॉक्टर जाँच तारीख: ${DateUtilsCompat.formatDisplay(sixWeekIso)} — टांकों की जाँच, हीमोग्लोबिन, थायरॉइड/शुगर और परिवार नियोजन पर सलाह लें।"
            ),
            style = MaterialTheme.typography.bodySmall
        )
        if (periodReturnLogs.isNotEmpty()) {
            val latest = periodReturnLogs.first()
            Spacer(Modifier.height(4.dp))
            Text(
                text = tr(
                    lang,
                    "Postpartum Cycle Note (${DateUtilsCompat.formatDisplay(latest.dateStr)}): ${latest.title} ${latest.details}".trim(),
                    "पीरियड वापसी नोट (${DateUtilsCompat.formatDisplay(latest.dateStr)}): ${latest.title} ${latest.details}".trim()
                ),
                style = MaterialTheme.typography.bodySmall,
                color = WellnessSage
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    onAddReminder(
                        CareReminder(
                            journeyType = JourneyType.POSTPARTUM.code,
                            reminderType = "APPOINTMENT",
                            title = tr(lang, "6-Week Postnatal OB/GYN & Hb/Thyroid Check", "6-सप्ताह पोस्टनेटल डॉक्टर जाँच"),
                            scheduleText = "10:30 AM",
                            dueDate = sixWeekIso,
                            doctorConfirmed = false
                        ),
                        tr(lang, "6-week postnatal reminder set!", "6-सप्ताह डॉक्टर रिमाइंडर सेट हो गया!")
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pp_6wk_alarm_btn")
            ) {
                Icon(Icons.Filled.AlarmAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(tr(lang, "6-Wk Alarm", "6-सप्ताह अलार्म"), maxLines = 1)
            }
            OutlinedButton(
                onClick = { showPeriodReturnDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pp_period_return_btn")
            ) {
                Text(tr(lang, "Log Cycle Return", "पीरियड दर्ज"), maxLines = 1)
            }
        }
    }

    if (showPeriodReturnDialog) {
        var pDate by remember { mutableStateOf(todayIso) }
        var note by remember { mutableStateOf("First postpartum period / flow") }
        AlertDialog(
            onDismissRequest = { showPeriodReturnDialog = false },
            title = { Text(tr(lang, "Log Postpartum Period Return", "प्रसव के बाद पहला पीरियड दर्ज करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IsoDatePickerField(
                        value = pDate,
                        onValueChange = { pDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "pp_period_return_date",
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(tr(lang, "Flow / Notes (Ovulation can resume even while breastfeeding)", "फ्लो / नोट्स")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = DateUtilsCompat.parseIso(pDate.trim()) != null,
                    onClick = {
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "PERIOD_RETURN",
                                dateStr = pDate.trim(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = tr(lang, "Postpartum Period Returned", "पीरियड वापसी"),
                                details = note.trim()
                            ),
                            tr(lang, "Postpartum cycle note saved", "पीरियड नोट सेव हो गया")
                        )
                        showPeriodReturnDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose)
                ) {
                    Text(tr(lang, "Save", "सेव"), color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showPeriodReturnDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}

@Composable
fun PostpartumExpensesCard(
    lang: AppLang,
    expenses: List<TreatmentExpense>,
    todayIso: String,
    onAddExpense: (TreatmentExpense, String) -> Unit,
    onDeleteExpense: (String) -> Unit
) {
    val ppExpenses = remember(expenses) {
        expenses.filter { it.journeyType == JourneyType.POSTPARTUM.code }
    }
    val totalInr = remember(ppExpenses) { ppExpenses.sumOf { it.amountInr } }
    var showAddDialog by remember { mutableStateOf(false) }

    CareSectionCard(
        title = tr(
            lang,
            "Pediatric, Vaccine & Mother Care Spend (₹${totalInr.toInt()})",
            "शिशु व टीकाकरण खर्च (₹${totalInr.toInt()})",
            "Baby & Vaccine Spend (₹${totalInr.toInt()})",
            "बाळ व लसीकरण खर्च (₹${totalInr.toInt()})",
            "শিশু ও টিকা খরচ (₹${totalInr.toInt()})",
            "குழந்தை & தடுப்பூசி செலவு (₹${totalInr.toInt()})"
        ),
        icon = Icons.Filled.AccountBalanceWallet,
        action = {
            TextButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("pp_add_expense_btn")) {
                Text(tr(lang, "+ Add", "+ जोड़ें"))
            }
        }
    ) {
        if (ppExpenses.isEmpty()) {
            Text(
                tr(lang, "Track vaccine fees, pediatrician visits, diapers, and maternal supplements.", "टीकाकरण, शिशु डॉक्टर फीस और माँ की दवाओं का खर्च रखें।"),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )
        } else {
            ppExpenses.take(5).forEach { exp ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "• ${DateUtilsCompat.formatDisplay(exp.expenseDate)} [${exp.category}] ${exp.title}: ₹${exp.amountInr.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    if (exp.id.isNotBlank()) {
                        IconButton(
                            onClick = { onDeleteExpense(exp.id) },
                            modifier = Modifier.size(48.dp).testTag("pp_del_exp_${exp.id}")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete expense", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            ExpenseBreakdownChartCard(lang = lang, expenses = ppExpenses)
        }
    }

    if (showAddDialog) {
        var cat by remember { mutableStateOf("VACCINES") }
        var title by remember { mutableStateOf("") }
        var amtText by remember { mutableStateOf("") }
        var expDate by remember { mutableStateOf(todayIso) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(tr(lang, "Add Baby / Postpartum Expense", "शिशु / प्रसवोत्तर खर्च जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("VACCINES", "PEDIATRICIAN", "MEDICINES", "ESSENTIALS").forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c, maxLines = 1) })
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(tr(lang, "Title (e.g., 6-Week Painless Vaccine)", "खर्च का नाम")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amtText,
                        onValueChange = { amtText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Amount (INR ₹)", "राशि (₹)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = expDate,
                        onValueChange = { expDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "pp_expense_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val parsedAmt = amtText.toDoubleOrNull()
                Button(
                    enabled = title.isNotBlank() && parsedAmt != null && parsedAmt > 0.0 && DateUtilsCompat.parseIso(expDate.trim()) != null,
                    onClick = {
                        onAddExpense(
                            TreatmentExpense(
                                journeyType = JourneyType.POSTPARTUM.code,
                                category = cat,
                                title = title.trim(),
                                amountInr = parsedAmt ?: 0.0,
                                expenseDate = expDate.trim()
                            ),
                            tr(lang, "Expense saved", "खर्च सेव हो गया")
                        )
                        showAddDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose)
                ) {
                    Text(tr(lang, "Save", "सेव"), color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}
