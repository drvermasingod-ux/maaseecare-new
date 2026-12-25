package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.MedStockItem
import com.example.data.model.OhssRiskStatus
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonLight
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
import java.util.Locale

@Composable
fun PreProcedurePrepChecklistCard(
    lang: AppLang,
    treatmentType: String,
    stageOrder: Int,
    ivfLogs: List<DailyLog>,
    onSavePrepProgress: (checkedIds: Set<String>, checklistTitle: String) -> Unit
) {
    val (checklistTitle, items) = remember(treatmentType, stageOrder, lang) {
        FertilityAndTreatmentCatalog.getPreProcedurePrepChecklist(treatmentType, stageOrder, lang)
    }
    val persistedIds = remember(ivfLogs, checklistTitle) {
        val latest = ivfLogs
            .filter { it.logType.equals("PREP_CHECKLIST", ignoreCase = true) && it.title == checklistTitle }
            .maxByOrNull { "${it.dateStr} ${it.timeStr}" }
        latest?.details?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }
    var checkedIds by remember(persistedIds) { mutableStateOf(persistedIds) }

    CareSectionCard(
        title = checklistTitle,
        icon = Icons.Filled.Checklist
    ) {
        Text(
            text = tr(
                lang,
                "Tick each step the night before & morning of your clinic procedure so nothing gets missed.",
                "क्लिनिक प्रक्रिया से एक रात पहले और सुबह की तैयारी के हर बिंदु पर सही का निशान लगाएं।"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MutedPlum
        )
        Spacer(Modifier.height(8.dp))
        items.forEach { item ->
            val checked = item.id in checkedIds
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (checked) WellnessSageLight.copy(alpha = 0.7f) else SoftLavenderBg,
                border = BorderStroke(1.dp, if (checked) WellnessSage.copy(alpha = 0.4f) else LavenderBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        val updated = if (checked) checkedIds - item.id else checkedIds + item.id
                        checkedIds = updated
                        onSavePrepProgress(updated, checklistTitle)
                    }
                    .testTag("ivf_prep_item_${item.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { isNowChecked ->
                            val updated = if (isNowChecked) checkedIds + item.id else checkedIds - item.id
                            checkedIds = updated
                            onSavePrepProgress(updated, checklistTitle)
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.timingBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = RoyalPurpleAccent
                        )
                        Text(
                            text = item.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepPlumInk
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = tr(
                lang,
                "Completed ${checkedIds.size} of ${items.size} preparation steps",
                "${items.size} में से ${checkedIds.size} तैयारी कदम पूरे"
            ),
            style = MaterialTheme.typography.labelSmall,
            color = WellnessSage
        )
    }
}

@Composable
fun OhssDailyWatchCard(
    lang: AppLang,
    ivfLogs: List<DailyLog>,
    onSaveOhssWatch: (weightKg: Float, waistCm: Float?, lowUrine: Boolean, severePain: Boolean) -> Unit,
    onOpenEmergencySos: () -> Unit
) {
    val entries = remember(ivfLogs) {
        FertilityAndTreatmentCatalog.extractOhssWatchHistory(ivfLogs)
    }
    val latest = entries.lastOrNull()
    var showLogDialog by remember { mutableStateOf(false) }

    CareSectionCard(
        title = tr(
            lang,
            "7-Day Daily OHSS Watch (Weight & Urine)",
            "7-दिन OHSS निगरानी (सुबह वज़न व पेशाब जांच)",
            "7-Day Daily OHSS Watch",
            "७-दिवस OHSS दैनंदिन तपासणी",
            "৭-দিন OHSS পর্যবেক্ষণ",
            "7-நாள் OHSS தினசரி கண்காணிப்பு"
        ),
        icon = Icons.Filled.MonitorWeight,
        action = {
            TextButton(
                onClick = { showLogDialog = true },
                modifier = Modifier.testTag("ivf_log_ohss_btn")
            ) {
                Text(tr(lang, "+ Log Today", "+ आज दर्ज करें"))
            }
        }
    ) {
        if (latest != null && latest.status == OhssRiskStatus.ALERT) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AlertCrimsonLight,
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("ivf_ohss_alert_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                lang,
                                "Urgent OHSS Symptom / Rapid Gain Alert",
                                "तुरंत क्लिनिक/SOS संपर्क: तेज़ वज़न या कम पेशाब संकेत"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = AlertCrimson
                        )
                        Text(
                            text = tr(
                                lang,
                                "Weight change +${String.format(Locale.US, "%.1f", latest.weightGainFromFirstKg)} kg / reduced urine / discomfort noted. Contact your IVF clinic promptly.",
                                "वज़न बढ़त +${String.format(Locale.US, "%.1f", latest.weightGainFromFirstKg)} kg या कम पेशाब/तेज तकलीफ दर्ज हुई है। तुरंत क्लिनिक को बताएं।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepPlumInk
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onOpenEmergencySos,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Emergency, contentDescription = "SOS", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SOS", color = AlertCrimson)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (entries.isEmpty()) {
            Text(
                text = tr(
                    lang,
                    "After trigger shot & egg retrieval, log morning empty-stomach weight, waist size & urine output for 7 days to detect OHSS fluid retention early.",
                    "ट्रिगर व एग रिट्रीवल के बाद 7 दिनों तक रोज़ सुबह खाली पेट वज़न, कमर माप और पेशाब की मात्रा दर्ज करें ताकि सूजन/OHSS का समय पर पता चले।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )
        } else {
            entries.reversed().take(5).forEach { entry ->
                val badgeColor = when (entry.status) {
                    OhssRiskStatus.ALERT -> AlertCrimson
                    OhssRiskStatus.WATCH -> WarmAmber
                    OhssRiskStatus.NORMAL -> WellnessSage
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                ) {
                    val waistText = entry.waistCm?.let { " • ${it}cm" } ?: ""
                    val urineText = if (entry.lowUrineOutput) tr(lang, " • Low Urine", " • कम पेशाब") else ""
                    Text(
                        text = "${DateUtilsCompat.formatDisplay(entry.dateStr)}: ${entry.weightKg} kg$waistText$urineText",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepPlumInk,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = RoundedCornerShape(50), color = badgeColor.copy(alpha = 0.14f)) {
                        Text(
                            text = entry.status.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        var weightText by remember { mutableStateOf(latest?.weightKg?.toString() ?: "") }
        var waistText by remember { mutableStateOf(latest?.waistCm?.toString() ?: "") }
        var lowUrine by remember { mutableStateOf(false) }
        var severePain by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text(tr(lang, "Morning OHSS Check", "सुबह का OHSS चेक-इन")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Morning Weight (kg)", "सुबह खाली पेट वज़न (kg)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = waistText,
                        onValueChange = { waistText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Belly / Waist Measure (cm, optional)", "पेट का घेरा (cm, वैकल्पिक)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = lowUrine, onCheckedChange = { lowUrine = it })
                        Text(
                            text = tr(lang, "Reduced / dark urine output", "कम या गाढ़ा पेशाब आ रहा है"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = severePain, onCheckedChange = { severePain = it })
                        Text(
                            text = tr(lang, "Severe pain, vomiting or breathlessness", "तेज पेट दर्द, उल्टी या सांस फूलना"),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val w = weightText.toFloatOrNull()
                        if (w != null && w in 25f..220f) {
                            onSaveOhssWatch(w, waistText.toFloatOrNull(), lowUrine, severePain)
                            if (severePain || lowUrine) onOpenEmergencySos()
                            showLogDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Text(tr(lang, "Save", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }
}

@Composable
fun MedicationStockRefillCard(
    lang: AppLang,
    ivfLogs: List<DailyLog>,
    onUpdateStock: (stockId: String, medName: String, newRemaining: Int, totalDoses: Int, unitLabel: String, logDoseTaken: Boolean) -> Unit
) {
    val stockItems = remember(ivfLogs) { FertilityAndTreatmentCatalog.extractMedStockItems(ivfLogs) }
    val lowItems = remember(stockItems) { stockItems.filter { it.isLowStock } }
    var showAddDialog by remember { mutableStateOf(false) }

    CareSectionCard(
        title = tr(
            lang,
            "Hormone Vial / Pen Stock & Refill Alerts",
            "हार्मोन इंजेक्शन स्टॉक व रीफिल अलर्ट",
            "Med Stock & Refill Alerts",
            "औषध साठा व रीफिल अलर्ट",
            "ওষুধের স্টক ও রিফিল সতর্কতা",
            "மருந்து இருப்பு & நிரப்பு எச்சரிக்கை"
        ),
        icon = Icons.Filled.Inventory2,
        action = {
            TextButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("ivf_add_med_stock_btn")
            ) {
                Text(tr(lang, "+ Add Med", "+ दवा जोड़ें"))
            }
        }
    ) {
        if (lowItems.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarmAmberLight,
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().testTag("ivf_low_stock_alert")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                    Icon(Icons.Filled.Warning, contentDescription = "Low medication stock", tint = WarmAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(
                            lang,
                            "Refill Alert: ${lowItems.joinToString { "${it.medName} (${it.remainingDoses})" }} running low — order before clinic pharmacy closes.",
                            "रीफिल अलर्ट: ${lowItems.joinToString { "${it.medName} (${it.remainingDoses} बची)" }} — समय पर नई शीशी/पेन मंगवा लें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepPlumInk
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (stockItems.isEmpty()) {
            Text(
                text = tr(
                    lang,
                    "Add your injection pens or prescribed tablets (e.g., Gonal-F Pen 7 doses, Progesterone 10 caps) to track stock & never run out mid-cycle.",
                    "साइकिल के बीच दवा खत्म न हो, इसके लिए अपने इंजेक्शन पेन या गोलियों का स्टॉक (जैसे 7 खुराक) यहाँ जोड़ें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )
        } else {
            stockItems.forEach { item: MedStockItem ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (item.isLowStock) WarmAmberLight.copy(alpha = 0.55f) else SoftLavenderBg,
                    border = BorderStroke(1.dp, if (item.isLowStock) WarmAmber else LavenderBorder),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.medName, style = MaterialTheme.typography.labelLarge, color = RoyalPurpleDeep)
                            Text(
                                text = tr(
                                    lang,
                                    "Left: ${item.remainingDoses}/${item.totalDoses} ${item.unitLabel}",
                                    "शेष: ${item.remainingDoses}/${item.totalDoses} ${item.unitLabel}"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.isLowStock) AlertCrimson else WellnessSage
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (item.remainingDoses > 0) {
                                        onUpdateStock(
                                            item.stockId,
                                            item.medName,
                                            (item.remainingDoses - 1).coerceAtLeast(0),
                                            item.totalDoses,
                                            item.unitLabel,
                                            true
                                        )
                                    }
                                },
                                enabled = item.remainingDoses > 0,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("use_dose_${item.stockId}")
                            ) {
                                Text(tr(lang, "-1 Dose", "-1 खुराक"), maxLines = 1)
                            }
                            TextButton(
                                onClick = {
                                    val bumped = item.remainingDoses + 5
                                    onUpdateStock(
                                        item.stockId,
                                        item.medName,
                                        bumped,
                                        maxOf(item.totalDoses, bumped),
                                        item.unitLabel,
                                        false
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Filled.AddCircleOutline, contentDescription = "Refill +5", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                Text("+5", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var medName by remember { mutableStateOf("") }
        var dosesStr by remember { mutableStateOf("6") }
        var unit by remember { mutableStateOf("doses") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(tr(lang, "Add Injection Pen / Medicine Stock", "दवा या इंजेक्शन स्टॉक जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = medName,
                        onValueChange = { medName = it },
                        label = { Text(tr(lang, "Medicine / Pen Name (e.g. Gonal-F / Clexane)", "दवा या पेन का नाम")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dosesStr,
                        onValueChange = { dosesStr = it.filter(Char::isDigit).take(3) },
                        label = { Text(tr(lang, "Total Doses in Pack / Pen", "कुल खुराक संख्या")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("doses", "vials", "tabs").forEach { u ->
                            FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = dosesStr.toIntOrNull() ?: 0
                        if (medName.isNotBlank() && qty > 0) {
                            val stockId = FertilityAndTreatmentCatalog.normalizeMedStockId(medName)
                            onUpdateStock(stockId, medName.trim(), qty, qty, unit, false)
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Text(tr(lang, "Save", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }
}
