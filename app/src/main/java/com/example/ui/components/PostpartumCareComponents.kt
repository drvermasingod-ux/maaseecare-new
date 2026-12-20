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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.People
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.UserProfile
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

@Composable
fun PostpartumGlanceTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SoftLavenderBg,
        border = BorderStroke(1.dp, LavenderBorder),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = RoyalPurpleDeep,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedPlum,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PostpartumHomeReportAndTtsCard(
    lang: AppLang,
    ppReports: List<MedicalReport>,
    onLaunchReportCameraFromHome: () -> Unit,
    onOpenReports: () -> Unit,
    onSpeakSummary: (String) -> Unit
) {
    val latest = ppReports.firstOrNull()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = BrandRoseLight,
        border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth().testTag("pp_home_check_report_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr(
                    lang,
                    "Discharge Summary & Pediatric Reports",
                    "अस्पताल डिस्चार्ज व शिशु रिपोर्ट जांचें",
                    "Discharge Summary & Baby Reports",
                    "डिस्चार्ज व बाळाचे रिपोर्ट तपासा",
                    "ডিসচার্জ ও শিশুর রিপোর্ট দেখুন",
                    "மருத்துவமனை & குழந்தை அறிக்கைகள்"
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DeepPlumInk
            )
            Text(
                text = tr(
                    lang,
                    "Scan discharge slips, newborn screening, jaundice bilirubin tests, or prescriptions (${ppReports.size} saved) & listen in your language.",
                    "डिस्चार्ज पर्चा, पीलिया जांच या शिशु की दवा का पर्चा (${ppReports.size} सेव) फोटो खींचकर जांचें या बोलकर सुनें।",
                    "Discharge summary ya baby ki report scan karein (${ppReports.size} saved).",
                    "डिस्चार्ज व बाळाचे रिपोर्ट स्कॅन करा (${ppReports.size} जतन).",
                    "ডিসচার্জ সামারি ও শিশুর রিপোর্ট স্ক্যান করুন (${ppReports.size}).",
                    "மருத்துவமனை & குழந்தை அறிக்கைகளை ஸ்கேன் செய்க (${ppReports.size})."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )

            if (latest != null) {
                val summary = if (lang == AppLang.HI || lang == AppLang.MR) {
                    latest.summaryHindi.ifBlank { latest.summaryEnglish }
                } else {
                    latest.summaryEnglish.ifBlank { latest.summaryHindi }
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
                                text = "${latest.title} (${DateUtilsCompat.formatDisplay(latest.reportDate)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepPlumInk,
                                modifier = Modifier.weight(1f)
                            )
                            if (summary.isNotBlank()) {
                                IconButton(
                                    onClick = { onSpeakSummary(summary) },
                                    modifier = Modifier.size(48.dp).testTag("pp_home_read_report_tts")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Listen to latest postpartum report",
                                        tint = BrandRose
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
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pp_home_camera_report_btn")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Scan postpartum report", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        tr(lang, "Check Report", "रिपोर्ट जाँचें", "Report Jachein", "रिपोर्ट तपासा", "রিপোর্ট দেখুন", "அறிக்கை பார்"),
                        color = Color.White,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onOpenReports,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pp_reports_btn")
                ) {
                    Icon(Icons.Filled.Description, contentDescription = "All postpartum reports", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        tr(lang, "All (${ppReports.size})", "सभी (${ppReports.size})", "Sabhi (${ppReports.size})", "सर्व (${ppReports.size})", "সব (${ppReports.size})", "அனைத்தும் (${ppReports.size})"),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun PostpartumCaregiverConsentCard(
    lang: AppLang,
    userProfile: UserProfile,
    postpartumProfile: JourneyProfile?,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onToggleGlobalPartnerConsent: (Boolean) -> Unit,
    onLaunchReportCameraFromHome: () -> Unit
) {
    val sharingAllowed = userProfile.partnerSharingConsent && (postpartumProfile?.caregiverSharingEnabled == true)
    var showCaregiverDialog by remember { mutableStateOf(false) }

    CareSectionCard(
        title = tr(
            lang,
            "Consented Family / Caregiver Support",
            "परिवार / देखभाल सहयोग (सहमति आधारित)",
            "Caregiver & Family Support",
            "कुटुंब / काळजीवाहू सहकार्य",
            "পরিবার ও কেয়ারগিভার সহায়তা",
            "குடும்ப & பராமரிப்பாளர் ஆதரவு"
        ),
        icon = Icons.Filled.People
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (sharingAllowed) WellnessSageLight else SoftLavenderBg,
            border = BorderStroke(1.dp, if (sharingAllowed) WellnessSage.copy(alpha = 0.35f) else LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (sharingAllowed) {
                        val cName = postpartumProfile?.partnerName?.ifBlank { userProfile.spouseName.ifBlank { tr(lang, "Caregiver", "परिवार साथी") } }
                            ?: tr(lang, "Caregiver", "परिवार साथी")
                        tr(lang, "Caregiver ($cName) — Consent Active ✓", "परिवार साथी ($cName) — सहमति सक्रिय ✓")
                    } else {
                        tr(lang, "Recovery & Baby Notes Private (Consent Off)", "रिकवरी व शिशु विवरण निजी है (सहमति बंद)")
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = DeepPlumInk
                )
                Text(
                    text = tr(
                        lang,
                        "Allow a trusted family member or partner to view newborn feeds, vaccine schedule, or doctor visit PDF when consented.",
                        "सहमति देने पर ही परिवार के विश्वसनीय सदस्य शिशु फीड, टीकाकरण व डॉक्टर सारांश देख सकेंगे।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { showCaregiverDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pp_caregiver_edit_btn")
            ) {
                Text(tr(lang, "Caregiver Settings", "सहयोगी सेटिंग"), maxLines = 1)
            }
            OutlinedButton(
                onClick = onLaunchReportCameraFromHome,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pp_caregiver_scan_btn")
            ) {
                Text(tr(lang, "Scan Slip", "पर्चा स्कैन"), maxLines = 1)
            }
        }
    }

    if (showCaregiverDialog) {
        var cName by remember { mutableStateOf(postpartumProfile?.partnerName?.ifBlank { userProfile.spouseName }.orEmpty()) }
        var cNotes by remember { mutableStateOf(postpartumProfile?.partnerHistory.orEmpty()) }
        var cConsent by remember {
            mutableStateOf(userProfile.partnerSharingConsent && (postpartumProfile?.caregiverSharingEnabled == true))
        }

        AlertDialog(
            onDismissRequest = { showCaregiverDialog = false },
            title = { Text(tr(lang, "Caregiver & Privacy Consent", "देखभाल सहयोगी व सहमति")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = cConsent, onCheckedChange = { cConsent = it })
                        Spacer(Modifier.width(8.dp))
                        Text(tr(lang, "Allow Caregiver Sharing Consent", "सहयोगी साझाकरण की अनुमति दें"), style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = cName,
                        onValueChange = { cName = it },
                        label = { Text(tr(lang, "Partner / Family Caregiver Name", "सहयोगी का नाम")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = cNotes,
                        onValueChange = { cNotes = it },
                        label = { Text(tr(lang, "Emergency Support Notes (optional)", "सहायता नोट्स (वैकल्पिक)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val base = postpartumProfile ?: JourneyProfile(journeyType = JourneyType.POSTPARTUM.code)
                        onToggleGlobalPartnerConsent(cConsent)
                        onSaveJourneyProfile(
                            base.copy(
                                partnerName = cName.trim(),
                                partnerHistory = cNotes.trim(),
                                caregiverSharingEnabled = cConsent,
                                partnerAccessEnabled = cConsent
                            )
                        )
                        showCaregiverDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose)
                ) {
                    Text(tr(lang, "Save", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCaregiverDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }
}

@Composable
fun EditPostpartumProfileDialog(
    lang: AppLang,
    profile: JourneyProfile?,
    onDismiss: () -> Unit,
    onSave: (JourneyProfile) -> Unit
) {
    var babyName by remember { mutableStateOf(profile?.babyName.orEmpty()) }
    var deliveryDate by remember {
        mutableStateOf(profile?.deliveryDate?.ifBlank { profile.babyDob }?.ifBlank { DateUtilsCompat.todayIso() } ?: DateUtilsCompat.todayIso())
    }
    var deliveryType by remember { mutableStateOf(profile?.deliveryType?.ifBlank { "Vaginal" } ?: "Vaginal") }
    var birthWeight by remember { mutableStateOf(profile?.babyBirthWeightKg.orEmpty()) }
    var currentWeight by remember { mutableStateOf(profile?.babyCurrentWeightKg.orEmpty()) }
    var currentLength by remember { mutableStateOf(profile?.babyCurrentLengthCm.orEmpty()) }
    var feedingMethod by remember { mutableStateOf(profile?.feedingMethod?.ifBlank { "Breastfeeding" } ?: "Breastfeeding") }
    var doctorName by remember { mutableStateOf(profile?.doctorName.orEmpty()) }
    var pediatricianName by remember { mutableStateOf(profile?.pediatricianName.orEmpty()) }
    var hospitalName by remember { mutableStateOf(profile?.hospitalName.orEmpty()) }
    var recoveryNotes by remember { mutableStateOf(profile?.recoveryNotes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                tr(
                    lang,
                    "Edit Baby & Postpartum Profile",
                    "माँ व शिशु प्रोफाइल अपडेट करें",
                    "Baby & Postpartum Details",
                    "आई व बाळ माहिती अद्यतनित करा",
                    "মা ও শিশুর তথ্য আপডেট করুন",
                    "தாய் & குழந்தை விவரம் திருத்து"
                )
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = babyName,
                    onValueChange = { babyName = it },
                    label = { Text(tr(lang, "Baby Name / Nickname", "बेबी का नाम / निकनेम")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_pp_baby_name")
                )
                IsoDatePickerField(
                    value = deliveryDate,
                    onValueChange = { deliveryDate = it },
                    label = tr(lang, "Delivery / Baby DOB (YYYY-MM-DD)", "प्रसव / जन्म तिथि (YYYY-MM-DD)"),
                    lang = lang,
                    testTag = "edit_pp_delivery_date",
                    modifier = Modifier.fillMaxWidth()
                )
                Text(tr(lang, "Delivery Type", "प्रसव का प्रकार"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Vaginal", "C-section", "Assisted").forEach { option ->
                        FilterChip(
                            selected = deliveryType == option,
                            onClick = { deliveryType = option },
                            label = { Text(option) }
                        )
                    }
                }
                Text(tr(lang, "Feeding Method", "फीडिंग का तरीका"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Breastfeeding", "Bottle / Formula", "Mixed").forEach { option ->
                        FilterChip(
                            selected = feedingMethod == option,
                            onClick = { feedingMethod = option },
                            label = { Text(option) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = birthWeight,
                        onValueChange = { birthWeight = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Birth Wt (kg)", "जन्म वजन")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currentWeight,
                        onValueChange = { currentWeight = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Current Wt", "वर्तमान वजन")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = currentLength,
                    onValueChange = { currentLength = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(tr(lang, "Length (cm)", "लंबाई (सेमी)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text(tr(lang, "OB/GYN Doctor Name", "महिला रोग विशेषज्ञ")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pediatricianName,
                    onValueChange = { pediatricianName = it },
                    label = { Text(tr(lang, "Pediatrician Name", "शिशु रोग विशेषज्ञ")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hospitalName,
                    onValueChange = { hospitalName = it },
                    label = { Text(tr(lang, "Hospital / Clinic", "अस्पताल / क्लिनिक")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = recoveryNotes,
                    onValueChange = { recoveryNotes = it },
                    label = { Text(tr(lang, "Mother Recovery Notes", "माँ की रिकवरी नोट्स")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = DateUtilsCompat.parseIso(deliveryDate.trim()) != null,
                onClick = {
                    val base = profile ?: JourneyProfile(journeyType = JourneyType.POSTPARTUM.code)
                    val cleanDate = deliveryDate.trim()
                    onSave(
                        base.copy(
                            babyName = babyName.trim(),
                            deliveryDate = cleanDate,
                            babyDob = cleanDate,
                            deliveryType = deliveryType,
                            babyBirthWeightKg = birthWeight.trim(),
                            babyCurrentWeightKg = currentWeight.trim().ifBlank { birthWeight.trim() },
                            babyCurrentLengthCm = currentLength.trim(),
                            feedingMethod = feedingMethod,
                            doctorName = doctorName.trim(),
                            pediatricianName = pediatricianName.trim(),
                            hospitalName = hospitalName.trim(),
                            recoveryNotes = recoveryNotes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                modifier = Modifier.testTag("edit_pp_save_btn")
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
fun PostpartumQuickAlarmDialog(
    lang: AppLang,
    defaultTitle: String,
    defaultDateIso: String,
    defaultReminderType: String = "VACCINATION",
    onDismiss: () -> Unit,
    onAddReminder: (CareReminder, String) -> Unit
) {
    var reminderType by remember(defaultReminderType) { mutableStateOf(defaultReminderType) }
    var title by remember(defaultTitle) { mutableStateOf(defaultTitle) }
    var dueDate by remember(defaultDateIso) { mutableStateOf(defaultDateIso.ifBlank { DateUtilsCompat.todayIso() }) }
    var timeText by remember { mutableStateOf("10:00 AM") }
    var doctorConfirmed by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Set Pediatric / Mother Alarm", "टीका या डॉक्टर अलार्म लगाएं")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("VACCINATION", "APPOINTMENT", "MEDICINE").forEach { kind ->
                        FilterChip(
                            selected = reminderType == kind,
                            onClick = { reminderType = kind },
                            label = { Text(kind, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(tr(lang, "Reminder Title", "रिमाइंडर नाम")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IsoDatePickerField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "pp_alarm_date_input",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text(tr(lang, "Time (10:00 AM)", "समय")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = WarmAmberLight, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(6.dp)) {
                        Checkbox(checked = doctorConfirmed, onCheckedChange = { doctorConfirmed = it })
                        Text(
                            text = tr(lang, "Confirmed with Pediatrician / Clinic Card", "शिशु डॉक्टर / टीका कार्ड से कन्फर्म किया"),
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmAmber
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = doctorConfirmed && title.isNotBlank() && DateUtilsCompat.parseIso(dueDate.trim()) != null,
                onClick = {
                    val cleanTitle = title.trim()
                    onAddReminder(
                        CareReminder(
                            journeyType = JourneyType.POSTPARTUM.code,
                            reminderType = reminderType,
                            title = cleanTitle,
                            scheduleText = timeText.trim().ifBlank { "10:00 AM" },
                            dueDate = dueDate.trim(),
                            doctorConfirmed = true
                        ),
                        tr(lang, "Alarm set: $cleanTitle", "अलार्म सेट हो गया: $cleanTitle")
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandRose)
            ) {
                Icon(Icons.Filled.AlarmAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "Set Alarm", "अलार्म लगाएं"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Cancel", "रद्द")) }
        }
    )
}

@Composable
fun PostpartumCryLogDialog(
    lang: AppLang,
    onDismiss: () -> Unit,
    onSave: (durationMin: String, intensity: String, contextNote: String) -> Unit
) {
    var durationMin by remember { mutableStateOf("10 mins") }
    var intensity by remember { mutableStateOf("Mild / Fussy") }
    var contextNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Log Cry Observation", "शिशु क्राई ऑब्जर्वेशन दर्ज करें")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr(lang, "Intensity / Pattern", "तीव्रता / पैटर्न"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Mild / Fussy", "After Feed", "Sleepy / Colicky", "High-Pitched").forEach { item ->
                        FilterChip(
                            selected = intensity == item,
                            onClick = { intensity = item },
                            label = { Text(item, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = durationMin,
                    onValueChange = { durationMin = it },
                    label = { Text(tr(lang, "Duration (e.g., 10 mins)", "अवधि (जैसे 10 मिनट)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contextNote,
                    onValueChange = { contextNote = it },
                    label = { Text(tr(lang, "What helped calm baby? (Swaddle / Burp / Hold)", "शिशु कैसे शांत हुआ? (गोद / डकार / फीड)")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(durationMin.trim().ifBlank { "10 mins" }, intensity, contextNote.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo)
            ) {
                Text(tr(lang, "Save", "सेव करें"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Cancel", "रद्द")) }
        }
    )
}
