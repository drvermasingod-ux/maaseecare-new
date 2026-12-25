package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.SelfImprovement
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.InjectionSite
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.UserProfile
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

@Composable
fun InjectionSiteRotationCard(
    lang: AppLang,
    ivfLogs: List<DailyLog>,
    onLogInjectionAtSite: (InjectionSite, String) -> Unit
) {
    val (lastUsed, recommendedNext) = remember(ivfLogs) {
        FertilityAndTreatmentCatalog.computeNextInjectionSite(ivfLogs)
    }
    var selectedSite by remember(recommendedNext) { mutableStateOf(recommendedNext) }
    var injectionName by remember { mutableStateOf("") }

    CareSectionCard(
        title = tr(
            lang,
            "Injection Site Rotation Tracker",
            "इंजेक्शन स्थान रोटेशन ट्रैकर",
            "Injection Site Rotation Tracker",
            "इंजेक्शन जागा रोटेशन ट्रॅकर",
            "ইনজেকশনের স্থান রোটেশন ট্র্যাকার",
            "ஊசி இட சுழற்சி கண்காணிப்பு"
        ),
        icon = Icons.Filled.Healing
    ) {
        Text(
            text = buildString {
                if (lastUsed != null) {
                    append(tr(lang, "Last used: ${lastUsed.label(lang)} • ", "पिछली जगह: ${lastUsed.label(lang)} • "))
                }
                append(tr(lang, "Next suggested: ${recommendedNext.label(lang)}", "अगली सलाह: ${recommendedNext.label(lang)}"))
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = RoyalPurpleDeep
        )

        Spacer(Modifier.height(10.dp))

        val rows = listOf(
            InjectionSite.LEFT_ABDOMEN to InjectionSite.RIGHT_ABDOMEN,
            InjectionSite.LEFT_HIP_THIGH to InjectionSite.RIGHT_HIP_THIGH
        )
        rows.forEach { (left, right) ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                listOf(left, right).forEach { site ->
                    val isSelected = selectedSite == site
                    val isRecommended = recommendedNext == site
                    val isLast = lastUsed == site
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isSelected -> RoyalPurpleAccent.copy(alpha = 0.16f)
                            isRecommended -> WellnessSageLight
                            else -> SoftLavenderBg
                        },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = when {
                                isSelected -> RoyalPurpleAccent
                                isRecommended -> WellnessSage
                                else -> LavenderBorder
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedSite = site }
                            .testTag("ivf_inj_site_${site.code.lowercase()}")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text(
                                text = site.label(lang),
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepPlumInk
                            )
                            Text(
                                text = when {
                                    isRecommended -> tr(lang, "Suggested Next ✓", "अगला स्थान ✓")
                                    isLast -> tr(lang, "Last Used", "पिछली बार")
                                    else -> tr(lang, "Tap to select", "चुनें")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isRecommended) WellnessSage else MutedPlum
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = injectionName,
            onValueChange = { injectionName = it },
            label = { Text(tr(lang, "Prescribed Injection Name (optional)", "इंजेक्शन नाम (वैकल्पिक)")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                onLogInjectionAtSite(selectedSite, injectionName.trim())
                injectionName = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ivf_log_site_btn")
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = "Log injection at site", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr(lang, "Log Injection at ${selectedSite.label(lang)}", "${selectedSite.label(lang)} पर इंजेक्शन दर्ज"), color = Color.White, maxLines = 1)
        }
    }
}

@Composable
fun DoctorVisitChecklistAndCalmBreathingCard(
    lang: AppLang,
    stageOrder: Int,
    onSaveVisitNotes: (String) -> Unit,
    treatmentType: String = "IVF"
) {
    val questions = remember(stageOrder, lang, treatmentType) {
        FertilityAndTreatmentCatalog.getIvfVisitQuestions(stageOrder, lang, treatmentType)
    }
    val checkedMap = remember(stageOrder) { mutableStateMapOf<Int, Boolean>() }
    var doctorNoteInput by remember { mutableStateOf("") }

    var breathingActive by remember { mutableStateOf(false) }
    var breathPhaseIdx by remember { mutableIntStateOf(0) } // 0=Inhale(4), 1=Hold(7), 2=Exhale(8)
    var breathSecLeft by remember { mutableIntStateOf(4) }

    LaunchedEffect(breathingActive) {
        if (!breathingActive) {
            breathPhaseIdx = 0
            breathSecLeft = 4
            return@LaunchedEffect
        }
        val durations = listOf(4, 7, 8)
        while (breathingActive) {
            val dur = durations[breathPhaseIdx]
            for (s in dur downTo 1) {
                breathSecLeft = s
                delay(1000L)
                if (!breathingActive) break
            }
            breathPhaseIdx = (breathPhaseIdx + 1) % 3
        }
    }

    val circleFraction by animateFloatAsState(
        targetValue = when {
            !breathingActive -> 0.52f
            breathPhaseIdx == 0 -> 1.0f
            breathPhaseIdx == 1 -> 1.0f
            else -> 0.45f
        },
        animationSpec = tween(durationMillis = 900),
        label = "ivf_breath_scale"
    )

    CareSectionCard(
        title = tr(
            lang,
            "Doctor Visit Checklist & 4-7-8 Calm",
            "डॉक्टर विज़िट सवाल व 4-7-8 शांति अभ्यास",
            "Clinic Checklist & 4-7-8 Calm",
            "डॉक्टर तपासणी यादी व 4-7-8 श्वसन",
            "ডাক্তার ভিজিট ও ৪-৭-৮ শ্বাসপ্রশ্বাস",
            "மருத்துவர் கேள்வி பட்டியல் & 4-7-8 மூச்சுப்பயிற்சி"
        ),
        icon = Icons.Filled.Checklist
    ) {
        questions.forEachIndexed { idx, q ->
            val checked = checkedMap[idx] == true
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { checkedMap[idx] = !checked }
                    .padding(vertical = 4.dp)
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { checkedMap[idx] = it }
                )
                Text(q, style = MaterialTheme.typography.bodySmall, color = DeepPlumInk, modifier = Modifier.weight(1f))
            }
        }

        OutlinedTextField(
            value = doctorNoteInput,
            onValueChange = { doctorNoteInput = it },
            label = { Text(tr(lang, "Write Doctor's Reply / Notes", "डॉक्टर का जवाब / नोट्स लिखें")) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = {
                val selectedQs = questions.filterIndexed { idx, _ -> checkedMap[idx] == true }
                val noteBody = listOfNotNull(
                    selectedQs.takeIf { it.isNotEmpty() }?.joinToString("; "),
                    doctorNoteInput.trim().takeIf { it.isNotBlank() }
                ).joinToString(" | ").ifBlank { "Clinic visit questions reviewed" }
                onSaveVisitNotes(noteBody)
                doctorNoteInput = ""
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ivf_save_visit_notes_btn")
        ) {
            Text(tr(lang, "Save Clinic Visit Notes", "विज़िट नोट्स सेव करें"))
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SoftLavenderBg,
            border = BorderStroke(1.dp, LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size((66f * circleFraction).dp)
                            .clip(CircleShape)
                            .background(RoyalPurpleAccent.copy(alpha = 0.25f))
                            .border(2.dp, RoyalPurpleAccent, CircleShape)
                    )
                    Text(
                        text = if (breathingActive) "${breathSecLeft}s" else "4-7-8",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = RoyalPurpleDeep
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SelfImprovement, contentDescription = null, tint = RoyalPurpleAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (!breathingActive) {
                                tr(lang, "4-7-8 Two-Week-Wait Calm", "4-7-8 मन शांत करने का अभ्यास")
                            } else {
                                when (breathPhaseIdx) {
                                    0 -> tr(lang, "Inhale slowly (4s)…", "धीरे सांस अंदर लें (4s)…")
                                    1 -> tr(lang, "Hold gently (7s)…", "हल्के रोकें (7s)…")
                                    else -> tr(lang, "Exhale slowly (8s)…", "धीरे बाहर छोड़ें (8s)…")
                                }
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = RoyalPurpleDeep
                        )
                    }
                    Text(
                        text = tr(lang, "Gentle calming breath for injection prep or waiting days.", "इंजेक्शन या टेस्ट इंतज़ार में तनाव कम करने के लिए उपयोगी।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                    Button(
                        onClick = { breathingActive = !breathingActive },
                        colors = ButtonDefaults.buttonColors(containerColor = if (breathingActive) WellnessSage else RoyalPurpleAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("ivf_calm_breathing_btn")
                    ) {
                        Text(
                            text = if (breathingActive) tr(lang, "Stop Breathing", "रोकें") else tr(lang, "Start 4-7-8 Breathing", "शुरू करें"),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IvfPartnerAndQuickAlarmCard(
    lang: AppLang,
    treatmentType: String,
    userProfile: UserProfile,
    ivfProfile: JourneyProfile?,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onLaunchReportCameraFromHome: () -> Unit,
    onAddReminder: (CareReminder, String) -> Unit,
    onToggleGlobalPartnerConsent: (Boolean) -> Unit = {}
) {
    val partnerSharingAllowed = userProfile.partnerSharingConsent && (ivfProfile?.partnerAccessEnabled == true)
    var showPartnerEditDialog by remember { mutableStateOf(false) }
    var showQuickAlarmDialog by remember { mutableStateOf(false) }

    CareSectionCard(
        title = tr(
            lang,
            "Consented Partner Support & Quick Alarms",
            "पार्टनर सहयोग व त्वरित अलार्म",
            "Partner Support & Quick Alarms",
            "जोडीदार सहकार्य व त्वरित अलार्म",
            "পার্টনার সহায়তা ও কুইক অ্যালার্ম",
            "துணை ஆதரவு & விரைவு அலாரம்"
        ),
        icon = Icons.Filled.People
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (partnerSharingAllowed) WellnessSageLight else SoftLavenderBg,
            border = BorderStroke(1.dp, if (partnerSharingAllowed) WellnessSage.copy(alpha = 0.35f) else LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (partnerSharingAllowed) {
                        val pName = ivfProfile?.partnerName?.ifBlank { tr(lang, "Partner", "पार्टनर") } ?: tr(lang, "Partner", "पार्टनर")
                        tr(lang, "Partner ($pName) — Consent Active ✓", "पार्टनर ($pName) — सहमति सक्रिय ✓")
                    } else {
                        tr(lang, "Partner Details Private (Consent Off)", "पार्टनर विवरण निजी है (सहमति बंद)")
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = DeepPlumInk
                )
                if (partnerSharingAllowed && !ivfProfile?.partnerHistory.isNullOrBlank()) {
                    Text(
                        text = ivfProfile?.partnerHistory.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                } else {
                    Text(
                        text = tr(
                            lang,
                            "Enable consent to include partner semen/history context safely or store consented partner tests.",
                            "सहमति चालू करने पर ही पार्टनर जांच या सीमन हिस्ट्री AI व कार्ड में शामिल की जाएगी।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { showPartnerEditDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ivf_partner_edit_btn")
            ) {
                Text(tr(lang, "Partner Info", "पार्टनर सेटिंग"), maxLines = 1)
            }
            OutlinedButton(
                onClick = onLaunchReportCameraFromHome,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ivf_partner_scan_btn")
            ) {
                Text(tr(lang, "Scan Partner Lab", "सीमन रिपोर्ट"), maxLines = 1)
            }
        }

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { showQuickAlarmDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ivf_quick_alarm_btn")
        ) {
            Icon(Icons.Filled.AlarmAdd, contentDescription = "Set hormone or trigger alarm", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                tr(lang, "Set Doctor-Confirmed $treatmentType Alarm", "$treatmentType दवा / ट्रिगर अलार्म लगाएं"),
                color = Color.White,
                maxLines = 1
            )
        }
    }

    if (showPartnerEditDialog) {
        var pName by remember { mutableStateOf(ivfProfile?.partnerName.orEmpty()) }
        var pNotes by remember { mutableStateOf(ivfProfile?.partnerHistory.orEmpty()) }
        var pConsent by remember {
            mutableStateOf(userProfile.partnerSharingConsent && (ivfProfile?.partnerAccessEnabled == true))
        }

        AlertDialog(
            onDismissRequest = { showPartnerEditDialog = false },
            title = { Text(tr(lang, "Partner Info & Privacy Consent", "पार्टनर विवरण व गोपनीयता सहमति")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = pConsent, onCheckedChange = { pConsent = it })
                        Spacer(Modifier.width(8.dp))
                        Text(tr(lang, "Allow Partner Context Sharing", "पार्टनर विवरण साझा करने की अनुमति"), style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = pName,
                        onValueChange = { pName = it },
                        label = { Text(tr(lang, "Partner Name", "पार्टनर का नाम")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pNotes,
                        onValueChange = { pNotes = it },
                        label = { Text(tr(lang, "Clinic Semen / Medical Notes", "सीमन जांच / मेडिकल नोट्स")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val base = ivfProfile ?: JourneyProfile(journeyType = JourneyType.IVF_IUI.code, treatmentType = treatmentType)
                        onToggleGlobalPartnerConsent(pConsent)
                        onSaveJourneyProfile(
                            base.copy(
                                partnerName = pName.trim(),
                                partnerHistory = pNotes.trim(),
                                partnerAccessEnabled = pConsent
                            )
                        )
                        showPartnerEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Text(tr(lang, "Save", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPartnerEditDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }

    if (showQuickAlarmDialog) {
        IvfQuickAlarmDialog(
            lang = lang,
            treatmentType = treatmentType,
            onDismiss = { showQuickAlarmDialog = false },
            onAddReminder = { rem, msg ->
                onAddReminder(rem, msg)
                showQuickAlarmDialog = false
            }
        )
    }
}

@Composable
fun IvfQuickAlarmDialog(
    lang: AppLang,
    treatmentType: String,
    onDismiss: () -> Unit,
    onAddReminder: (CareReminder, String) -> Unit
) {
    var alarmType by remember { mutableStateOf("MEDICINE") }
    var title by remember { mutableStateOf("") }
    var timeText by remember { mutableStateOf("09:00 PM") }
    var dueDate by remember { mutableStateOf(DateUtilsCompat.todayIso()) }
    var doctorConfirmed by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Set Exact $treatmentType Alarm", "$treatmentType अलार्म सेट करें")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("MEDICINE", "APPOINTMENT", "TEST", "PROCEDURE").forEach { kind ->
                        FilterChip(
                            selected = alarmType == kind,
                            onClick = { alarmType = kind },
                            label = { Text(kind, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(tr(lang, "Alarm Title (e.g., Gonal-F / Trigger / Scan)", "अलार्म नाम (जैसे इंजेक्शन / स्कैन)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IsoDatePickerField(
                        value = dueDate,
                        onValueChange = { dueDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "ivf_alarm_due_date_input",
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text(tr(lang, "Time (09:00 PM)", "समय")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = WarmAmberLight, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(6.dp)) {
                        Checkbox(checked = doctorConfirmed, onCheckedChange = { doctorConfirmed = it })
                        Text(
                            text = tr(lang, "Confirmed against clinic prescription slip", "क्लिनिक की पर्ची के अनुसार कन्फर्म किया"),
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmAmber
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = doctorConfirmed && DateUtilsCompat.parseIso(dueDate.trim()) != null,
                onClick = {
                    val finalTitle = title.trim().ifBlank { "$treatmentType Hormone Dose" }
                    onAddReminder(
                        CareReminder(
                            journeyType = JourneyType.IVF_IUI.code,
                            reminderType = alarmType,
                            title = finalTitle,
                            scheduleText = timeText.trim().ifBlank { "09:00 PM" },
                            dueDate = dueDate.trim().ifBlank { DateUtilsCompat.todayIso() },
                            doctorConfirmed = true
                        ),
                        tr(lang, "Alarm scheduled: $finalTitle", "अलार्म सेट हो गया: $finalTitle")
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
            ) {
                Text(tr(lang, "Schedule Alarm", "अलार्म लगाएं"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Cancel", "रद्द")) }
        }
    )
}
