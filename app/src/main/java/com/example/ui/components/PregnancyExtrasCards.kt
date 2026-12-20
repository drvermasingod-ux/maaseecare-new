package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyType
import com.example.data.model.PregnancyMultilingualData
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage

@Composable
fun PregnancyDietPlanCard(
    lang: AppLang,
    currentTrimester: Int,
    onLogHealthyMeal: (DailyLog, String) -> Unit
) {
    var selectedTrimester by remember(currentTrimester) { mutableIntStateOf(currentTrimester.coerceIn(1, 3)) }
    var isVeg by remember { mutableStateOf(true) }

    val plan = remember(selectedTrimester, isVeg, lang) {
        PregnancyMultilingualData.getDietPlan(selectedTrimester, isVeg, lang)
    }

    CareSectionCard(
        title = tr(
            lang,
            "Pregnancy Diet Plan",
            "गर्भावस्था डाइट प्लान",
            "Pregnancy Diet Plan",
            "गर्भावस्थेतील आहार योजना",
            "গর্ভাবস্থার খাদ্যতালিকা",
            "கர்ப்பகால உணவுத் திட்டம்"
        ),
        icon = Icons.Filled.RestaurantMenu
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(1, 2, 3).forEach { tri ->
                FilterChip(
                    selected = selectedTrimester == tri,
                    onClick = { selectedTrimester = tri },
                    label = {
                        Text(
                            tr(lang, "T$tri", "तिमाही $tri", "T$tri", "तिमाही $tri", "ত্রৈমাসিক $tri", "T$tri"),
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("diet_tri_$tri")
                )
            }
            Spacer(Modifier.weight(1f))
            FilterChip(
                selected = isVeg,
                onClick = { isVeg = true },
                label = { Text(tr(lang, "Veg", "शाकाहारी", "Veg", "शाकाहारी", "নিরামিষ", "சைவம்"), maxLines = 1) },
                modifier = Modifier.testTag("diet_veg_chip")
            )
            FilterChip(
                selected = !isVeg,
                onClick = { isVeg = false },
                label = { Text(tr(lang, "Non-Veg", "मांसाहारी", "Non-Veg", "मांसाहारी", "আমিষ", "அசைவம்"), maxLines = 1) },
                modifier = Modifier.testTag("diet_nonveg_chip")
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = plan.trimesterTitle,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = BrandIndigo
        )
        Spacer(Modifier.height(6.dp))

        DietMealRow(tr(lang, "Early Morning", "सुबह खाली पेट", "Subah Khali Pet", "पहाटे", "সকাল বেলা", "அதிகாலை"), plan.earlyMorning)
        DietMealRow(tr(lang, "Breakfast", "नाश्ता", "Nashta", "नाश्ता", "সকালের জলখাবার", "காலை உணவு"), plan.breakfast)
        DietMealRow(tr(lang, "Mid-Morning", "दोपहर से पहले", "Mid-Morning", "सकाळचा अल्पोपहार", "বেলার খাবার", "முற்பகல்"), plan.midMorning)
        DietMealRow(tr(lang, "Lunch", "दोपहर का खाना", "Lunch", "दुपारचे जेवण", "দুপুরের খাবার", "மதிய உணவு"), plan.lunch)
        DietMealRow(tr(lang, "Evening Snack", "शाम का नाश्ता", "Shaam ka Nashta", "संध्याकाळचा खाऊ", "সন্ধ্যার টিফিন", "மாலை சிற்றுண்டி"), plan.eveningSnack)
        DietMealRow(tr(lang, "Dinner", "रात का खाना", "Dinner", "रात्रीचे जेवण", "রাতের খাবার", "இரவு உணவு"), plan.dinner)

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = WarmAmberLight,
            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = "Diet precaution", tint = WarmAmber, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(plan.avoidTip, style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                onLogHealthyMeal(
                    DailyLog(
                        journeyType = JourneyType.PREGNANT.code,
                        logType = "MEAL",
                        dateStr = DateUtilsCompat.todayIso(),
                        timeStr = DateUtilsCompat.nowTime(),
                        title = "${plan.trimesterTitle} (${if (isVeg) "Veg" else "Non-Veg"})",
                        details = "${plan.breakfast} | ${plan.lunch}"
                    ),
                    tr(
                        lang,
                        "Healthy meal logged!",
                        "पौष्टिक भोजन दर्ज हो गया!",
                        "Healthy meal save ho gaya!",
                        "पौष्टिक आहार नोंदवला गेला!",
                        "পুষ্টিকর খাবার সংরক্ষিত হয়েছে!",
                        "ஆரோக்கிய உணவு பதிவு செய்யப்பட்டது!"
                    )
                )
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("preg_log_meal_btn")
        ) {
            Text(
                tr(
                    lang,
                    "+ Log Today's Healthy Meal",
                    "+ आज का पौष्टिक भोजन दर्ज करें",
                    "+ Aaj ka Healthy Meal Log Karein",
                    "+ आजचा पौष्टिक आहार नोंदवा",
                    "+ আজকের পুষ্টিকর খাবার যোগ করুন",
                    "+ இன்றைய சத்தான உணவைப் பதிவு செய்க"
                )
            )
        }
    }
}

@Composable
private fun DietMealRow(slot: String, desc: String) {
    Column(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(slot, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = WellnessSage)
        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun UltrasoundMetricsCard(
    lang: AppLang,
    logs: List<DailyLog>,
    onAddUltrasoundLog: (DailyLog, String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val scanLogs = remember(logs) { logs.filter { it.logType == "ULTRASOUND_METRICS" } }
    val latest = scanLogs.firstOrNull()

    CareSectionCard(
        title = tr(
            lang,
            "Ultrasound Scan Metrics (FHR, AFI, Placenta)",
            "अल्ट्रासाउंड मुख्य मान (धड़कन, पानी, प्लेसेंटा)",
            "Ultrasound Metrics (FHR, AFI, Placenta)",
            "सोनोग्राफी तपशील (धडधड, पाणी, प्लेसेंटा)",
            "আল্ট্রাসাউন্ড মেট্রিক্স (FHR, AFI, প্লাসেন্টা)",
            "ஸ்கேன் அளவுகள் (FHR, AFI, நஞ்சுக்கொடி)"
        ),
        icon = Icons.Filled.MedicalInformation,
        action = {
            TextButton(
                onClick = { showDialog = true },
                modifier = Modifier.testTag("preg_add_usg_btn")
            ) {
                Text(tr(lang, "+ Log Scan", "+ स्कैन जोड़ें", "+ Log Scan", "+ स्कॅन जोडा", "+ স্ক্যান যোগ", "+ ஸ்கேன் சேர்"))
            }
        }
    ) {
        if (latest == null) {
            Text(
                text = tr(
                    lang,
                    "Save key ultrasound values (Fetal Heart Rate bpm, Amniotic Fluid AFI, Placenta position, EFW) to track scan history.",
                    "अपनी सोनोग्राफी से बेबी की धड़कन (FHR), गर्भ के पानी (AFI), प्लेसेंटा और वजन (EFW) यहाँ सेव करें।",
                    "Apni ultrasound report se baby heartbeat (FHR), paani (AFI), placenta aur EFW yahan save karein.",
                    "सोनोग्राफी रिपोर्टमधील बाळाची धडधड (FHR), पाणी (AFI), प्लेसेंटा आणि वजन येथे नोंदवा.",
                    "আপনার আল্ট্রাসাউন্ড রিপোর্ট থেকে শিশুর হৃদস্পন্দন, জল (AFI), প্লাসেন্টা এবং ওজন সংরক্ষণ করুন।",
                    "உங்கள் ஸ்கேன் அறிக்கையில் உள்ள இதயத் துடிப்பு (FHR), நீர் அளவு (AFI), நஞ்சுக்கொடி நிலையைப் பதிவு செய்யவும்."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${DateUtilsCompat.formatDisplay(latest.dateStr)} • ${latest.title}",
                        style = MaterialTheme.typography.labelLarge,
                        color = BrandIndigo
                    )
                    if (latest.details.isNotBlank()) {
                        Text(latest.details, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showDialog) {
        var fhrInput by remember { mutableStateOf("") }
        var afiInput by remember { mutableStateOf("") }
        var placentaInput by remember { mutableStateOf("Anterior") }
        var efwInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(tr(lang, "Log Ultrasound Scan Metrics", "अल्ट्रासाउंड रिपोर्ट मान दर्ज करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fhrInput,
                        onValueChange = { fhrInput = it },
                        label = { Text(tr(lang, "Fetal Heart Rate (bpm) e.g. 146", "शिशु की धड़कन FHR (जैसे 146 bpm)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = afiInput,
                        onValueChange = { afiInput = it },
                        label = { Text(tr(lang, "Amniotic Fluid AFI (cm) e.g. 13.5", "गर्भ का पानी AFI (जैसे 13.5 cm)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = placentaInput,
                        onValueChange = { placentaInput = it },
                        label = { Text(tr(lang, "Placenta Position (Anterior/Posterior)", "प्लेसेंटा स्थिति")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = efwInput,
                        onValueChange = { efwInput = it },
                        label = { Text(tr(lang, "Est. Fetal Weight EFW (g/kg)", "अनुमानित शिशु वजन EFW (वैकल्पिक)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = fhrInput.isNotBlank() || afiInput.isNotBlank() || efwInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
                    onClick = {
                        val parts = buildList {
                            if (fhrInput.isNotBlank()) add("FHR ${fhrInput.trim()} bpm")
                            if (afiInput.isNotBlank()) add("AFI ${afiInput.trim()} cm")
                            if (placentaInput.isNotBlank()) add("Placenta: ${placentaInput.trim()}")
                            if (efwInput.isNotBlank()) add("EFW: ${efwInput.trim()}")
                        }
                        onAddUltrasoundLog(
                            DailyLog(
                                journeyType = JourneyType.PREGNANT.code,
                                logType = "ULTRASOUND_METRICS",
                                dateStr = DateUtilsCompat.todayIso(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = parts.take(2).joinToString(" • ").ifBlank { "Ultrasound Scan" },
                                metricValue = fhrInput.trim().takeIf { it.isNotBlank() }?.let { "$it bpm" } ?: afiInput.trim(),
                                details = parts.joinToString(" • ")
                            ),
                            tr(lang, "Ultrasound metrics saved!", "अल्ट्रासाउंड मान सेव हो गए!")
                        )
                        showDialog = false
                    }
                ) {
                    Text(tr(lang, "Save", "सेव करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(tr(lang, "Cancel", "रद्द करें")) }
            }
        )
    }
}
