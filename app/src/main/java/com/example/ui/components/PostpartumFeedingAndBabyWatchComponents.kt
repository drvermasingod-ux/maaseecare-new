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
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonLight
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.BrandRoseLight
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
fun LiveBreastfeedingTimerCard(
    lang: AppLang,
    ppLogs: List<DailyLog>,
    todayIso: String,
    onAddLog: (DailyLog, String) -> Unit,
    onAddReminder: (CareReminder, String) -> Unit
) {
    val lastFeed = remember(ppLogs, todayIso, lang) {
        PostpartumCatalog.computeLastFeedStatus(ppLogs, todayIso, System.currentTimeMillis(), lang)
    }

    var isRunning by rememberSaveable { mutableStateOf(false) }
    var elapsedSec by rememberSaveable { mutableIntStateOf(0) }
    var activeSide by rememberSaveable(lastFeed.recommendedNextSide) {
        mutableStateOf(
            when {
                lastFeed.recommendedNextSide.startsWith("Right") -> "Right"
                else -> "Left"
            }
        )
    }
    var feedMethod by rememberSaveable { mutableStateOf("Breastfeeding") }

    LaunchedEffect(isRunning) {
        while (isRunning) {
            delay(1000L)
            elapsedSec += 1
        }
    }

    val mm = elapsedSec / 60
    val ss = elapsedSec % 60
    val clockText = String.format(java.util.Locale.US, "%02d:%02d", mm, ss)

    CareSectionCard(
        title = tr(
            lang,
            "Live Feed Timer & Night Helper",
            "लाइव फीड टाइमर व रात्रि सहायता",
            "Live Feed Timer",
            "लाइव्ह फीड टायमर",
            "লাইভ ফিড টাইমার",
            "நேரடி உணவு டைமர்"
        ),
        icon = Icons.Filled.Timer
    ) {
        // Last Feed + Suggested Side Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (lastFeed.isLongGapAlert) WarmAmberLight else SoftLavenderBg,
            border = BorderStroke(1.dp, if (lastFeed.isLongGapAlert) WarmAmber.copy(alpha = 0.45f) else LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (lastFeed.hasAnyFeed) {
                        tr(
                            lang,
                            "Last Feed: ${lastFeed.timeAgoLabel}${if (lastFeed.lastSide.isNotBlank()) " (${lastFeed.lastSide} Side)" else ""} • Next Suggested: ${lastFeed.recommendedNextSide}",
                            "पिछली फीड: ${lastFeed.timeAgoLabel}${if (lastFeed.lastSide.isNotBlank()) " (${lastFeed.lastSide} साइड)" else ""} • अगली सलाह: ${lastFeed.recommendedNextSide}",
                            "Pichla Feed: ${lastFeed.timeAgoLabel} • Next: ${lastFeed.recommendedNextSide}",
                            "मागील फीड: ${lastFeed.timeAgoLabel} • पुढील बाजू: ${lastFeed.recommendedNextSide}",
                            "শেষ ফিড: ${lastFeed.timeAgoLabel} • পরবর্তী: ${lastFeed.recommendedNextSide}",
                            "கடைசி உணவு: ${lastFeed.timeAgoLabel} • அடுத்து: ${lastFeed.recommendedNextSide}"
                        )
                    } else {
                        lastFeed.timeAgoLabel
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = DeepPlumInk
                )
                if (lastFeed.isLongGapAlert) {
                    Text(
                        text = tr(
                            lang,
                            "4+ hours since last logged feed — check if baby needs a feed or log if already fed.",
                            "4+ घंटे हो गए हैं — देखें कि बेबी को दूध की जरूरत है या फीड दर्ज करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmAmber
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Side & Method Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            listOf("Left", "Right", "Both").forEach { side ->
                FilterChip(
                    selected = activeSide == side,
                    onClick = { activeSide = side },
                    label = { Text("$side Side", maxLines = 1) },
                    modifier = Modifier.testTag("pp_feed_side_${side.lowercase()}")
                )
            }
            listOf("Breastfeeding", "Expressed", "Formula").forEach { m ->
                FilterChip(
                    selected = feedMethod == m,
                    onClick = { feedMethod = m },
                    label = { Text(m.take(10), maxLines = 1) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Timer Display + Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = clockText,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = RoyalPurpleDeep
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { isRunning = !isRunning },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) WarmAmber else BrandRose),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("pp_feed_timer_toggle")
                ) {
                    Icon(if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isRunning) tr(lang, "Pause", "रोकें") else tr(lang, "Start", "शुरू"), color = Color.White)
                }
                OutlinedButton(
                    enabled = elapsedSec > 0,
                    onClick = {
                        isRunning = false
                        val mins = (elapsedSec / 60).coerceAtLeast(1)
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "FEEDING",
                                dateStr = todayIso,
                                timeStr = DateUtilsCompat.nowTime(),
                                title = "$feedMethod ($activeSide Side)",
                                metricValue = "$mins mins",
                                details = "Side: $activeSide"
                            ),
                            tr(lang, "Feed saved: $activeSide ($mins mins)", "फीड सेव हुई: $activeSide ($mins मिनट)")
                        )
                        elapsedSec = 0
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("pp_feed_timer_save")
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = "Save feed timer", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr(lang, "Save", "सेव"))
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 1-Tap Night-Friendly Quick Diaper/Nap & Next Feed Reminder Row
        Text(
            text = tr(lang, "1-Tap Night & Quick Logs", "1-टैप त्वरित डायपर और नींद लॉग"),
            style = MaterialTheme.typography.labelMedium,
            color = MutedPlum
        )
        Spacer(Modifier.height(4.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            listOf(
                Triple("DIAPER", "Wet Diaper", tr(lang, "+ Wet Diaper", "+ गीला डायपर")),
                Triple("DIAPER", "Stool Diaper", tr(lang, "+ Stool", "+ पॉटी")),
                Triple("DIAPER", "Both Wet+Stool", tr(lang, "+ Both", "+ दोनों")),
                Triple("SLEEP", "Baby Nap (45m)", tr(lang, "+ Nap", "+ नींद"))
            ).forEachIndexed { idx, (type, titleVal, label) ->
                OutlinedButton(
                    onClick = {
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = type,
                                dateStr = todayIso,
                                timeStr = DateUtilsCompat.nowTime(),
                                title = titleVal
                            ),
                            tr(lang, "Logged: $titleVal", "दर्ज किया: $titleVal")
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("pp_quick_night_$idx")
                ) {
                    Text(label, maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = {
                    val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.MINUTE, 150) }
                    val timeStr = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.US).format(cal.time)
                    val dateIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
                    onAddReminder(
                        CareReminder(
                            journeyType = JourneyType.POSTPARTUM.code,
                            reminderType = "FEEDING",
                            title = tr(lang, "Next Baby Feed Check ($activeSide)", "अगली बेबी फीड जाँच"),
                            scheduleText = timeStr,
                            dueDate = dateIso,
                            doctorConfirmed = false
                        ),
                        tr(lang, "Next feed reminder set for $timeStr", "अगली फीड का अलार्म $timeStr पर सेट")
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("pp_next_feed_alarm_btn")
            ) {
                Icon(Icons.Filled.AlarmAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "+2.5h Feed Alarm", "+2.5h अलार्म"), maxLines = 1)
            }
        }
    }
}

@Composable
fun NewbornSafetyWatchCard(
    lang: AppLang,
    daysSinceDelivery: Int,
    ppLogs: List<DailyLog>,
    todayIso: String,
    onAddLog: (DailyLog, String) -> Unit,
    onDeleteLog: (String, String) -> Unit,
    onOpenEmergencySos: () -> Unit
) {
    val safety = remember(daysSinceDelivery, ppLogs, todayIso) {
        PostpartumCatalog.computeNewbornSafetyStatus(daysSinceDelivery, ppLogs, todayIso)
    }
    var showWatchDialog by remember { mutableStateOf(false) }
    val watchLogs = remember(ppLogs) { ppLogs.filter { it.logType == "NEWBORN_WATCH" } }

    CareSectionCard(
        title = tr(
            lang,
            "Newborn Jaundice, Cord & Temp Watch",
            "पीलिया, नाभि व बुखार सुरक्षा जाँच",
            "Jaundice, Cord & Fever Watch",
            "कावीळ, नाळ व ताप तपासणी",
            "জন্ডিস, নাভি ও জ্বর পর্যবেক্ষণ",
            "மஞ்சள் காமாலை & காய்ச்சல் கவனிப்பு"
        ),
        icon = Icons.Filled.HealthAndSafety,
        action = {
            TextButton(onClick = { showWatchDialog = true }, modifier = Modifier.testTag("pp_add_watch_btn")) {
                Text(tr(lang, "+ Log Check", "+ जाँच जोड़ें"))
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PostpartumGlanceTile(
                label = tr(lang, "Wet Diapers", "गीले डायपर"),
                value = "${safety.todayWetDiapers}${if (daysSinceDelivery >= 5) "/6+" else ""}",
                modifier = Modifier.weight(1f)
            )
            PostpartumGlanceTile(
                label = tr(lang, "Stool Today", "आज पॉटी"),
                value = "${safety.todayStoolDiapers}",
                modifier = Modifier.weight(1f)
            )
            PostpartumGlanceTile(
                label = tr(lang, "Temp (°F)", "तापमान (°F)"),
                value = safety.latestTempF?.let { "${it}°F" } ?: "—",
                modifier = Modifier.weight(1f)
            )
        }

        if (safety.hasFeverOrRedFlag || safety.needsHydrationCheck) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AlertCrimsonLight,
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(10.dp)
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = AlertCrimson, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (safety.hasFeverOrRedFlag) {
                                tr(
                                    lang,
                                    "Red flag noted (fever >=100.4°F, lethargy, or cord redness). Contact your pediatrician immediately.",
                                    "चेतावनी संकेत (तेज बुखार, सुस्ती या नाभि में लालिमा) — तुरंत शिशु डॉक्टर से संपर्क करें।"
                                )
                            } else {
                                tr(
                                    lang,
                                    "Under 6 wet diapers logged today (Day 5+). Watch baby hydration & consult pediatrician if diapers stay low.",
                                    "आज 6 से कम गीले डायपर दर्ज हैं — शिशु के हाइड्रेशन और फीडिंग पर ध्यान दें।"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson
                        )
                    }
                    TextButton(onClick = onOpenEmergencySos) {
                        Text("SOS", color = AlertCrimson)
                    }
                }
            }
        } else {
            Spacer(Modifier.height(6.dp))
            Text(
                text = tr(
                    lang,
                    "Non-diagnostic checklist: check skin/eye yellowness in daylight, keep umbilical cord clean & dry, and call pediatrician for fever >=100.4°F.",
                    "गैर-नैदानिक जाँच: दिन की रोशनी में आँख/त्वचा का पीलापन देखें, नाभि को सूखा रखें और 100.4°F+ बुखार पर तुरंत डॉक्टर को दिखाएं।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )
        }

        watchLogs.take(3).forEach { log ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "• ${DateUtilsCompat.formatDisplay(log.dateStr)}: ${log.title} (${log.metricValue}) • ${log.details}".trim(),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                if (log.id.isNotBlank()) {
                    IconButton(
                        onClick = { onDeleteLog(log.id, tr(lang, "Safety observation deleted", "प्रविष्टि हटाई गई")) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete watch log", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showWatchDialog) {
        var tempText by remember { mutableStateOf("98.4") }
        var jaundiceState by remember { mutableStateOf("Normal Skin & Eyes") }
        var cordState by remember { mutableStateOf("Cord Clean & Dry") }
        var activityState by remember { mutableStateOf("Active & Feeding Well") }
        var watchDate by remember { mutableStateOf(todayIso) }

        AlertDialog(
            onDismissRequest = { showWatchDialog = false },
            title = { Text(tr(lang, "Newborn Safety Observation", "शिशु सुरक्षा अवलोकन")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    IsoDatePickerField(
                        value = watchDate,
                        onValueChange = { watchDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "pp_watch_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tempText,
                        onValueChange = { tempText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Temperature (°F, e.g., 98.4)", "तापमान (°F)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(tr(lang, "Jaundice / Skin Look", "पीलिया / त्वचा जाँच"), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("Normal Skin & Eyes", "Mild Yellow Face", "Yellow Palms/Soles (Dr!)").forEach { opt ->
                            FilterChip(selected = jaundiceState == opt, onClick = { jaundiceState = opt }, label = { Text(opt, maxLines = 1) })
                        }
                    }
                    Text(tr(lang, "Umbilical Cord", "नाभि स्थिति"), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("Cord Clean & Dry", "Healed / Fallen Off", "Redness / Discharge (Dr!)").forEach { opt ->
                            FilterChip(selected = cordState == opt, onClick = { cordState = opt }, label = { Text(opt, maxLines = 1) })
                        }
                    }
                    Text(tr(lang, "Alertness", "सक्रियता"), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("Active & Feeding Well", "Sleepy / Poor Sucking", "Lethargic / Alert").forEach { opt ->
                            FilterChip(selected = activityState == opt, onClick = { activityState = opt }, label = { Text(opt, maxLines = 1) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = DateUtilsCompat.parseIso(watchDate.trim()) != null,
                    onClick = {
                        val tVal = tempText.toFloatOrNull()
                        val isAlert = (tVal != null && (tVal >= 100.4f || tVal < 96.8f)) ||
                            jaundiceState.contains("Dr") || cordState.contains("Dr") || activityState.contains("Lethargic")
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "NEWBORN_WATCH",
                                dateStr = watchDate.trim(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = jaundiceState,
                                metricValue = "${tempText.ifBlank { "98.4" }} °F",
                                details = "$cordState • $activityState",
                                mood = if (isAlert) "Alert" else "Normal"
                            ),
                            tr(lang, "Newborn observation saved", "शिशु सुरक्षा जाँच सेव हो गई")
                        )
                        showWatchDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose)
                ) {
                    Text(tr(lang, "Save", "सेव"), color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showWatchDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}

@Composable
fun BabyMilestonesAndPlayCard(
    lang: AppLang,
    babyDays: Int,
    ppLogs: List<DailyLog>,
    todayIso: String,
    onUpsertLog: (String, DailyLog, String) -> Unit,
    onSpeakSummary: (String) -> Unit
) {
    val group = remember(babyDays, lang) { PostpartumCatalog.getBabyMilestonesForAge(babyDays, lang) }
    val docId = "pp_milestones_${group.groupId}"
    val savedSet = remember(ppLogs, docId) {
        ppLogs.firstOrNull { it.logType == "BABY_MILESTONE" && it.title == docId }
            ?.details?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    CareSectionCard(
        title = group.ageTitle,
        icon = Icons.Filled.ChildCare,
        action = {
            IconButton(
                onClick = {
                    val ttsText = "${group.ageTitle}. ${group.tummyTimeTip}. " +
                        group.milestones.joinToString(". ") { it.second }
                    onSpeakSummary(ttsText)
                },
                modifier = Modifier.size(48.dp).testTag("pp_milestone_tts_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen milestones", tint = BrandIndigo)
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = WellnessSageLight,
            border = BorderStroke(1.dp, WellnessSage.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Tummy Time & Play: ${group.tummyTimeTip}",
                style = MaterialTheme.typography.bodySmall,
                color = DeepPlumInk,
                modifier = Modifier.padding(10.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        group.milestones.forEach { (key, label) ->
            val checked = key in savedSet
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { nowChecked ->
                        val next = if (nowChecked) savedSet + key else savedSet - key
                        onUpsertLog(
                            docId,
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "BABY_MILESTONE",
                                dateStr = todayIso,
                                timeStr = DateUtilsCompat.nowTime(),
                                title = docId,
                                metricValue = "${next.size}/${group.milestones.size}",
                                details = next.joinToString(",")
                            ),
                            tr(lang, "Milestone updated", "माइलस्टोन अपडेट हो गया")
                        )
                    },
                    modifier = Modifier.testTag("pp_milestone_$key")
                )
                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
        Text(
            text = tr(lang, "Babies develop at their own pace — discuss milestones at each vaccine visit.", "हर शिशु की गति अलग होती है — हर टीका विज़िट पर डॉक्टर से चर्चा करें।"),
            style = MaterialTheme.typography.labelSmall,
            color = MutedPlum
        )
    }
}

@Composable
fun WeaningFirstFoodsCard(
    lang: AppLang,
    babyMonths: Int,
    ppLogs: List<DailyLog>,
    todayIso: String,
    onAddLog: (DailyLog, String) -> Unit,
    onDeleteLog: (String, String) -> Unit
) {
    val guide = remember(babyMonths, lang) { PostpartumCatalog.getWeaningGuide(babyMonths, lang) }
    var expandedPreview by remember(guide.isReadyAge) { mutableStateOf(guide.isReadyAge) }
    var showAddFoodDialog by remember { mutableStateOf(false) }
    val foodLogs = remember(ppLogs) { ppLogs.filter { it.logType == "WEANING_FOOD" } }

    CareSectionCard(
        title = guide.title,
        icon = Icons.Filled.Restaurant,
        action = {
            TextButton(onClick = { showAddFoodDialog = true }, modifier = Modifier.testTag("pp_add_weaning_btn")) {
                Text(tr(lang, "+ Food", "+ आहार"))
            }
        }
    ) {
        if (!guide.isReadyAge) {
            TextButton(onClick = { expandedPreview = !expandedPreview }) {
                Text(
                    if (expandedPreview) tr(lang, "Hide 6m+ Preview", "छुपाएं")
                    else tr(lang, "Preview 6m+ First Foods Guide", "6 माह+ आहार गाइड देखें")
                )
            }
        }

        if (expandedPreview || foodLogs.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WarmAmberLight,
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = guide.safetyRules,
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepPlumInk,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            guide.firstFoods.forEach { line ->
                Text("• $line", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
            }
        }

        if (foodLogs.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(tr(lang, "3-Day New Food Allergy Watch Log", "नये आहार की 3-दिवसीय एलर्जी जाँच"), style = MaterialTheme.typography.labelLarge)
            foodLogs.take(4).forEach { log ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "• ${DateUtilsCompat.formatDisplay(log.dateStr)}: ${log.title} — ${log.metricValue} (${log.mood})",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    if (log.id.isNotBlank()) {
                        IconButton(
                            onClick = { onDeleteLog(log.id, tr(lang, "Food log deleted", "आहार रिकॉर्ड हटाया गया")) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete weaning log", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddFoodDialog) {
        var foodName by remember { mutableStateOf("Moong Dal Water") }
        var dayNo by remember { mutableStateOf("Day 1/3") }
        var reaction by remember { mutableStateOf("Accepted Well") }
        var fDate by remember { mutableStateOf(todayIso) }

        AlertDialog(
            onDismissRequest = { showAddFoodDialog = false },
            title = { Text(tr(lang, "Log First Food & Reaction", "पहला ठोस आहार दर्ज करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = foodName,
                        onValueChange = { foodName = it },
                        label = { Text(tr(lang, "Food Item (e.g. Ragi / Banana / Khichdi)", "आहार का नाम")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Day 1/3", "Day 2/3", "Day 3/3").forEach { d ->
                            FilterChip(selected = dayNo == d, onClick = { dayNo = d }, label = { Text(d) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("Accepted Well", "Mild Gas", "Skin Rash / Vomiting").forEach { r ->
                            FilterChip(selected = reaction == r, onClick = { reaction = r }, label = { Text(r, maxLines = 1) })
                        }
                    }
                    IsoDatePickerField(
                        value = fDate,
                        onValueChange = { fDate = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "pp_weaning_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = foodName.isNotBlank() && DateUtilsCompat.parseIso(fDate.trim()) != null,
                    onClick = {
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.POSTPARTUM.code,
                                logType = "WEANING_FOOD",
                                dateStr = fDate.trim(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = foodName.trim(),
                                metricValue = dayNo,
                                mood = reaction
                            ),
                            tr(lang, "First food log saved", "आहार लॉग सेव हो गया")
                        )
                        showAddFoodDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose)
                ) {
                    Text(tr(lang, "Save", "सेव"), color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showAddFoodDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}
