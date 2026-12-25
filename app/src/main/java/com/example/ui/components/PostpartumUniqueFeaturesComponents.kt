package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.SoothingLullabyAudioEngine
import com.example.core.SoothingTrack
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.PostpartumCatalog
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SoftLavenderBg
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import com.example.ui.theme.WellnessSageLight
import kotlinx.coroutines.delay

@Composable
fun BabyLullabySoundPlayerCard(
    lang: AppLang
) {
    val scope = rememberCoroutineScope()
    val audioEngine = remember { SoothingLullabyAudioEngine() }
    var selectedTrack by rememberSaveable { mutableStateOf(SoothingTrack.SOFT_RAIN) }
    var timerMinutes by rememberSaveable { mutableIntStateOf(15) }
    var isPlaying by remember { mutableStateOf(false) }
    var remainingSec by remember { mutableIntStateOf(15 * 60) }

    DisposableEffect(Unit) {
        onDispose {
            audioEngine.stop()
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying && remainingSec > 0) {
                delay(1000L)
                remainingSec -= 1
            }
            if (remainingSec <= 0) {
                isPlaying = false
                audioEngine.stop()
            }
        }
    }

    val mm = remainingSec / 60
    val ss = remainingSec % 60
    val timerText = String.format(java.util.Locale.US, "%02d:%02d", mm, ss)

    CareSectionCard(
        title = tr(
            lang,
            "Baby Lullaby & White Noise Soother",
            "बेबी लोरी और व्हाइट नॉइज़ प्लेयर",
            "Baby Lullaby & Soothing Sound",
            "बाळ अंगाई व शांत आवाज",
            "শিশুর ঘুমপাড়ানি গান ও শব্দ",
            "குழந்தை தாலாட்டு & அமைதி ஒலி"
        ),
        icon = Icons.Filled.MusicNote
    ) {
        Text(
            text = tr(
                lang,
                "Calm fussy evenings with gentle low-volume sound. Keep phone 1–2m away from baby's crib.",
                "शाम की बेचैनी कम करने के लिए धीमी आवाज़ में चलाएं। फ़ोन को बेबी से कम से कम 1–2 मीटर दूर रखें।",
                "Baby ko shant karne ke liye dheemi aawaz mein chalayein (phone 1-2m door rakhein)."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MutedPlum
        )
        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            listOf(
                SoothingTrack.SOFT_RAIN to tr(lang, "Soft Rain", "धीमी बारिश", "Soft Rain", "पाऊस आवाज", "বৃষ্টি শব্দ", "மழை ஒலி"),
                SoothingTrack.WOMB_HEARTBEAT to tr(lang, "Womb Heartbeat", "हार्टबीट साउंड", "Heartbeat", "हृदयाचा ठोका", "হৃদস্পন্দন", "இதயத் துடிப்பு"),
                SoothingTrack.GENTLE_LORI to tr(lang, "Gentle Lori", "प्यारी लोरी", "Gentle Lori", "मंजुळ अंगाई", "ঘুমপাড়ানি সুর", "மென்மையான தாலாட்டு")
            ).forEach { (track, label) ->
                FilterChip(
                    selected = selectedTrack == track,
                    onClick = {
                        selectedTrack = track
                        if (isPlaying) {
                            audioEngine.start(track, scope)
                        }
                    },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("pp_sound_track_${track.code.lowercase()}")
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(10, 15, 30).forEach { mins ->
                    FilterChip(
                        selected = timerMinutes == mins,
                        onClick = {
                            timerMinutes = mins
                            remainingSec = mins * 60
                        },
                        label = { Text("${mins}m", maxLines = 1) }
                    )
                }
            }
            Text(
                text = if (isPlaying) timerText else "${timerMinutes}:00",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = RoyalPurpleDeep
            )
            Button(
                onClick = {
                    if (isPlaying) {
                        isPlaying = false
                        audioEngine.stop()
                    } else {
                        remainingSec = timerMinutes * 60
                        isPlaying = true
                        audioEngine.start(selectedTrack, scope)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPlaying) BrandIndigo else BrandRose
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("pp_sound_play_toggle")
            ) {
                Icon(
                    if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Stop soothing sound" else "Play soothing sound",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    if (isPlaying) tr(lang, "Stop", "बंद") else tr(lang, "Play", "चलाएं"),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun WhoGrowthPercentileCard(
    lang: AppLang,
    babyMonths: Int,
    currentWeightKg: String,
    currentLengthCm: String
) {
    val summary = remember(babyMonths, currentWeightKg, currentLengthCm, lang) {
        PostpartumCatalog.computeWhoGrowthBand(babyMonths, currentWeightKg, currentLengthCm, lang)
    }

    CareSectionCard(
        title = tr(
            lang,
            "WHO Growth Reference Band (~${summary.ageMonths}m)",
            "WHO विकास तुलना बैंड (~${summary.ageMonths} माह)",
            "WHO Growth Band (~${summary.ageMonths}m)",
            "WHO वाढ संदर्भ श्रेणी (~${summary.ageMonths} म)",
            "WHO বৃদ্ধি রেফারেন্স (~${summary.ageMonths} মাস)",
            "WHO வளர்ச்சி வரம்பு (~${summary.ageMonths} மா)"
        ),
        icon = Icons.Filled.ShowChart
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (summary.isWithinHealthyBand) WellnessSageLight else WarmAmberLight,
            border = BorderStroke(
                1.dp,
                (if (summary.isWithinHealthyBand) WellnessSage else WarmAmber).copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = summary.bandStatusLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = DeepPlumInk
                )
                Text(
                    text = tr(
                        lang,
                        "Reference Weight (P3–P97): ${summary.weightP3Kg}–${summary.weightP97Kg} kg (Median ${summary.weightMedianKg} kg) • Length: ${summary.lengthP3Cm}–${summary.lengthP97Cm} cm",
                        "सामान्य वजन सीमा (P3–P97): ${summary.weightP3Kg}–${summary.weightP97Kg} किग्रा (मध्य ${summary.weightMedianKg} किग्रा) • लंबाई: ${summary.lengthP3Cm}–${summary.lengthP97Cm} सेमी"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedPlum
                )
            }
        }

        if (summary.currentWeightKg != null) {
            Spacer(Modifier.height(8.dp))
            val trackBg = LavenderBorder
            val barColor = if (summary.isWithinHealthyBand) WellnessSage else WarmAmber
            val dotColor = BrandRose
            Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                val barY = size.height / 2f - 4.dp.toPx()
                val barH = 8.dp.toPx()
                drawRoundRect(
                    color = trackBg,
                    topLeft = Offset(0f, barY),
                    size = Size(size.width, barH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = barColor.copy(alpha = 0.55f),
                    topLeft = Offset(size.width * 0.1f, barY),
                    size = Size(size.width * 0.8f, barH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                val markerX = (size.width * summary.weightFractionInBand).coerceIn(10f, size.width - 10f)
                drawCircle(
                    color = dotColor,
                    radius = 7.dp.toPx(),
                    center = Offset(markerX, size.height / 2f)
                )
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("P3 (${summary.weightP3Kg}kg)", style = MaterialTheme.typography.labelSmall, color = MutedPlum)
                Text("Now: ${summary.currentWeightKg}kg", style = MaterialTheme.typography.labelSmall, color = BrandRose, fontWeight = FontWeight.Bold)
                Text("P97 (${summary.weightP97Kg}kg)", style = MaterialTheme.typography.labelSmall, color = MutedPlum)
            }
        }
    }
}

@Composable
fun CaregiverShiftHandoffCard(
    lang: AppLang,
    babyName: String,
    babyAgeLabel: String,
    babyDays: Int,
    deliveryType: String,
    ppLogs: List<DailyLog>,
    todayIso: String,
    nextPendingVax: CareReminder?,
    onSpeakSummary: (String) -> Unit
) {
    val context = LocalContext.current
    val lastFeed = remember(ppLogs, todayIso, lang) {
        PostpartumCatalog.computeLastFeedStatus(ppLogs, todayIso, System.currentTimeMillis(), lang)
    }
    val safety = remember(babyDays, ppLogs, todayIso) {
        PostpartumCatalog.computeNewbornSafetyStatus(babyDays, ppLogs, todayIso)
    }
    val todayDiapersTotal = remember(ppLogs, todayIso) {
        ppLogs.count { it.logType == "DIAPER" && it.dateStr == todayIso }
    }
    val todayNapsCount = remember(ppLogs, todayIso) {
        ppLogs.count { it.logType == "SLEEP" && it.dateStr == todayIso }
    }
    val motherChecklistTotal = remember(deliveryType, lang) {
        PostpartumCatalog.getPostpartumMotherChecklistItems(deliveryType, lang).size
    }
    val motherChecklistDone = remember(ppLogs, todayIso) {
        val docId = "pp_mother_check_$todayIso"
        ppLogs.firstOrNull { it.logType == "MOTHER_DAILY" && it.title == docId }
            ?.details?.split(",")?.count { it.isNotBlank() } ?: 0
    }

    val shiftText = remember(babyName, babyAgeLabel, lastFeed, safety, todayDiapersTotal, todayNapsCount, nextPendingVax, motherChecklistDone, motherChecklistTotal, lang) {
        PostpartumCatalog.buildCaregiverShiftSummary(
            babyName = babyName,
            babyAgeLabel = babyAgeLabel,
            lastFeed = lastFeed,
            safety = safety,
            todayDiapersTotal = todayDiapersTotal,
            todayNapsCount = todayNapsCount,
            nextPendingVax = nextPendingVax,
            motherChecklistDone = motherChecklistDone,
            motherChecklistTotal = motherChecklistTotal,
            lang = lang
        )
    }

    CareSectionCard(
        title = tr(
            lang,
            "1-Tap Family Shift Handoff",
            "परिवार केयर शिफ्ट सारांश साझा करें",
            "1-Tap Shift Handoff",
            "कुटुंब शिफ्ट सारांश शेअर",
            "পরিবারের জন্য শিফট সারাংশ",
            "குடும்ப பராமரிப்பு சுருக்கம்"
        ),
        icon = Icons.Filled.Share,
        action = {
            IconButton(
                onClick = { onSpeakSummary(shiftText) },
                modifier = Modifier.size(48.dp).testTag("pp_shift_tts_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen shift summary", tint = BrandIndigo)
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SoftLavenderBg,
            border = BorderStroke(1.dp, LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = shiftText,
                style = MaterialTheme.typography.bodySmall,
                color = DeepPlumInk,
                modifier = Modifier.padding(10.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shiftText)
                }
                try {
                    context.startActivity(
                        Intent.createChooser(
                            shareIntent,
                            tr(lang, "Share Care Shift Summary", "शिफ्ट सारांश साझा करें")
                        )
                    )
                } catch (_: Exception) {
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("pp_share_shift_btn")
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                tr(lang, "Share with Partner / Family (WhatsApp / SMS)", "पार्टनर / परिवार के साथ साझा करें"),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun DoctorVisitQuestionPrepCard(
    lang: AppLang,
    babyDays: Int,
    postpartumProfile: JourneyProfile?,
    ppLogs: List<DailyLog>,
    ppReminders: List<CareReminder>,
    todayIso: String,
    onUpsertLog: (String, DailyLog, String) -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onSpeakSummary: (String) -> Unit
) {
    var visitKind by rememberSaveable { mutableStateOf("PEDIATRIC") } // "PEDIATRIC" or "OBGYN"
    val questions = remember(visitKind, babyDays, postpartumProfile, ppLogs, ppReminders, lang) {
        PostpartumCatalog.buildDoctorVisitQuestions(
            visitKind = visitKind,
            babyDays = babyDays,
            postpartumProfile = postpartumProfile,
            ppLogs = ppLogs,
            ppReminders = ppReminders,
            lang = lang
        )
    }

    val docId = "pp_visit_prep_${visitKind.lowercase()}"
    val askedSet = remember(ppLogs, docId) {
        ppLogs.firstOrNull { it.logType == "VISIT_PREP" && it.title == docId }
            ?.details?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }
    var customQuestion by remember { mutableStateOf("") }
    val customList = remember(ppLogs, visitKind) {
        ppLogs.filter { it.logType == "VISIT_QUESTION" && it.mood == visitKind }
    }

    CareSectionCard(
        title = tr(
            lang,
            "Smart Doctor Visit Question Prep",
            "डॉक्टर विज़िट के लिए स्मार्ट सवाल तैयारी",
            "Doctor Visit Questions Prep",
            "डॉक्टर भेटीसाठी प्रश्न यादी",
            "ডাক্তার দেখানোর প্রশ্ন তালিকা",
            "மருத்துவர் சந்திப்பு கேள்விகள்"
        ),
        icon = Icons.Filled.Assignment,
        action = {
            IconButton(
                onClick = {
                    val allTxt = questions.joinToString(". ") { it.question }
                    onSpeakSummary(allTxt)
                },
                modifier = Modifier.size(48.dp).testTag("pp_visit_prep_tts_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen visit questions", tint = BrandIndigo)
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = visitKind == "PEDIATRIC",
                onClick = { visitKind = "PEDIATRIC" },
                label = { Text(tr(lang, "Pediatrician (Baby)", "शिशु डॉक्टर"), maxLines = 1) },
                modifier = Modifier.testTag("pp_visit_tab_ped")
            )
            FilterChip(
                selected = visitKind == "OBGYN",
                onClick = { visitKind = "OBGYN" },
                label = { Text(tr(lang, "OB/GYN (Mother)", "माँ के डॉक्टर"), maxLines = 1) },
                modifier = Modifier.testTag("pp_visit_tab_ob")
            )
        }

        Spacer(Modifier.height(6.dp))
        questions.forEach { q ->
            val checked = q.id in askedSet
            Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { nowChecked ->
                        val next = if (nowChecked) askedSet + q.id else askedSet - q.id
                        onUpsertLog(
                            docId,
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "VISIT_PREP",
                                dateStr = todayIso,
                                timeStr = DateUtilsCompat.nowTime(),
                                title = docId,
                                metricValue = "${next.size}/${questions.size}",
                                details = next.joinToString(",")
                            ),
                            tr(lang, "Visit question updated", "सवाल सूची अपडेट")
                        )
                    },
                    modifier = Modifier.testTag("pp_visit_q_${q.id}")
                )
                Column(modifier = Modifier.weight(1f).padding(vertical = 6.dp)) {
                    Text(q.reasonTag, style = MaterialTheme.typography.labelSmall, color = BrandRose, fontWeight = FontWeight.SemiBold)
                    Text(q.question, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        customList.take(3).forEach { log ->
            Text("• ${log.title}", style = MaterialTheme.typography.bodySmall, color = BrandIndigo, modifier = Modifier.padding(vertical = 2.dp))
        }

        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = customQuestion,
                onValueChange = { customQuestion = it },
                label = { Text(tr(lang, "Add your own doctor question", "अपना कोई सवाल जोड़ें")) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                enabled = customQuestion.isNotBlank(),
                onClick = {
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.POSTPARTUM.code,
                            logType = "VISIT_QUESTION",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = customQuestion.trim(),
                            mood = visitKind
                        ),
                        tr(lang, "Question added to visit list", "सवाल सूची में जोड़ा गया")
                    )
                    customQuestion = ""
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("pp_add_custom_question_btn")
            ) {
                Text(tr(lang, "Add", "जोड़ें"))
            }
        }
    }
}
