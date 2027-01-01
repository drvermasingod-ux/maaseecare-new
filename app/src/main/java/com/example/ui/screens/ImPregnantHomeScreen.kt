package com.example.ui.screens

import com.example.ui.components.ProfileAvatar
import com.example.ui.components.pressAnimation
import com.example.ui.components.PressStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PregnancyCatalog
import com.example.data.model.PregnancyMultilingualData
import com.example.data.model.UserProfile
import com.example.ui.theme.PlayfairDisplayFontFamily

/**
 * I'm Pregnant Home.
 * Same design as the Postpartum Mother home: warm paper, white hairline cards,
 * indigo accent, rose only for the week figure, 4dp rhythm and 12sp minimum meta.
 */
@Composable
fun ImPregnantHomeScreen(
    lang: AppLang,
    userProfile: UserProfile,
    pregnancyProfile: JourneyProfile?,
    reports: List<MedicalReport>,
    logs: List<DailyLog>,
    reminders: List<CareReminder>,
    kickCount: Int,
    onTapKick: () -> Unit,
    onResetKick: () -> Unit,
    onSaveKickSession: () -> Unit,
    onOpenAiVoice: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenCarePlan: () -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onStatusMessage: (String) -> Unit
) {
    val lmp = pregnancyProfile?.lmpDate.orEmpty()
    val progress = remember(lmp) { PregnancyCatalog.calculateProgress(lmp) }
    var inspectedWeek by remember(progress.currentWeek) { mutableIntStateOf(progress.currentWeek) }
    val weekInfo = remember(inspectedWeek, lang) { PregnancyCatalog.getWeekInfo(inspectedWeek, lang) }
    val fruitLabel = remember(inspectedWeek, weekInfo, lang) {
        PregnancyMultilingualData.getFruitLabel(inspectedWeek, weekInfo.fruitEn, weekInfo.fruitHi, lang)
    }
    val todayIso = remember { DateUtilsCompat.todayIso() }
    val pregLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.PREGNANT.code } }
    val todayWater = remember(pregLogs, todayIso) {
        pregLogs.count { it.logType == "WATER" && it.dateStr == todayIso }
    }
    val todayLogs = remember(pregLogs, todayIso) {
        pregLogs.count { it.dateStr == todayIso && it.logType != "WATER" }
    }
    val pregReminders = remember(reminders) {
        reminders.filter { it.journeyType == JourneyType.PREGNANT.code && !it.completed }
    }
    val nextAppointment = remember(pregReminders) {
        pregReminders.filter { it.reminderType == "APPOINTMENT" || it.reminderType == "TEST" }
            .sortedBy { it.dueDate }.firstOrNull()
            ?: pregReminders.sortedBy { it.dueDate }.firstOrNull()
    }
    val verified = pregnancyProfile?.pregnancyVerifiedByReport == true || reports.any { it.journeyType == JourneyType.PREGNANT.code }
    val firstName = remember(userProfile.fullName, lang) {
        userProfile.fullName.trim().split(" ").firstOrNull().orEmpty()
            .ifBlank { tr(lang, "Maa", "माँ", "Maa") }
    }

    var showKickDialog by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }
    var showWeekDialog by remember { mutableStateOf(false) }
    var logText by remember { mutableStateOf("") }

    val dueRaw = remember(pregnancyProfile, progress) {
        when {
            progress.hasValidLmp -> progress.computedEddDate
            !pregnancyProfile?.eddDate.isNullOrBlank() -> pregnancyProfile?.eddDate.orEmpty()
            else -> ""
        }
    }
    val dueLabel = if (dueRaw.isNotBlank()) {
        tr(
            lang,
            "Due · ${DateUtilsCompat.formatDisplay(dueRaw)}",
            "ड्यू · ${DateUtilsCompat.formatDisplay(dueRaw)}",
            "Due · ${DateUtilsCompat.formatDisplay(dueRaw)}"
        )
    } else {
        tr(lang, "Add due date", "ड्यू डेट जोड़ें", "Due date add karein")
    }

    val trimester = when {
        inspectedWeek <= 12 -> 1
        inspectedWeek <= 27 -> 2
        else -> 3
    }
    val trimesterLabel = when (trimester) {
        1 -> tr(lang, "First trimester", "पहली तिमाही", "Pehli trimester")
        2 -> tr(lang, "Second trimester", "दूसरी तिमाही", "Doosri trimester")
        else -> tr(lang, "Third trimester", "तीसरी तिमाही", "Teesri trimester")
    }
    val heroSub = if (inspectedWeek == progress.currentWeek) {
        "$trimesterLabel · ${tr(lang, "Day", "दिन", "Day")} ${progress.currentDayOfWeek + 1}"
    } else {
        trimesterLabel
    }

    val weekOptions = remember(progress.currentWeek) {
        val buckets = (4..40 step 4).toList()
        val nearestIdx = buckets.indexOfLast { it <= progress.currentWeek }.coerceAtLeast(0)
        val start = (nearestIdx - 1).coerceIn(0, (buckets.size - 6).coerceAtLeast(0))
        (listOf(progress.currentWeek) + buckets.drop(start)).distinct().take(6)
    }

    val appointmentDate = nextAppointment?.dueDate?.takeIf { it.isNotBlank() }
        ?.let { DateUtilsCompat.formatDisplay(it).take(6) } ?: "--"
    val doctorLine = pregnancyProfile?.doctorName?.takeIf { it.isNotBlank() }
    val titleLine = nextAppointment?.title?.takeIf { it.isNotBlank() }
    val appointmentTitle = when {
        doctorLine != null && titleLine != null -> "$doctorLine · $titleLine"
        doctorLine != null -> doctorLine
        titleLine != null -> titleLine
        else -> tr(lang, "No check-up scheduled", "कोई जांच तय नहीं है", "Koi check-up scheduled nahi")
    }
    val appointmentSub = nextAppointment?.let { rem ->
        listOf(
            rem.scheduleText.takeIf { it.isNotBlank() },
            rem.dueDate.takeIf { it.isNotBlank() }?.let { DateUtilsCompat.formatDisplay(it) }
        ).filterNotNull().joinToString(" · ")
    }?.takeIf { it.isNotBlank() } ?: tr(lang, "Add doctor visit or test", "डॉक्टर विजिट या जांच जोड़ें", "Doctor visit ya test add karo")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PpPage)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App bar: screen name, not a greeting.
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ProfileAvatar(name = firstName, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(lang, "I'm Pregnant", "मैं गर्भवती हूँ", "I'm Pregnant"),
                    color = PpInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr(lang, "Pregnancy care, week by week", "प्रेग्नेंसी देखभाल, हर सप्ताह", "Pregnancy care, week by week"),
                    color = PpMuted,
                    fontSize = 12.sp
                )
            }
            Surface(
                onClick = onOpenCarePlan,
                shape = RoundedCornerShape(12.dp),
                color = PpCard,
                border = BorderStroke(1.dp, PpHairline),
                modifier = Modifier.size(48.dp).testTag("preg_home_bell_btn").pressAnimation(PressStyle.TILT)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = tr(lang, "Care plan and reminders", "केयर प्लान और रिमाइंडर", "Care plan aur reminders"),
                        tint = PpSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Hero: week and baby size carry the colour, the baby art sits on warm paper.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PpCard)
                .border(1.dp, PpHairline, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = dueLabel,
                        color = PpMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${tr(lang, "Week", "सप्ताह", "Week")} $inspectedWeek",
                        color = PpInk,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text(
                        text = heroSub,
                        color = PpSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${tr(lang, "Baby is the size of a ", "बेबी का आकार है ", "Baby ka size hai ")}${fruitLabel.lowercase()}",
                        color = PpRose,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PpRaised),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = babyArtForWeek(inspectedWeek)),
                        contentDescription = tr(lang, "Baby at week $inspectedWeek", "सप्ताह $inspectedWeek में बेबी", "Week $inspectedWeek me baby"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(92.dp)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(PpRaised)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((progress.currentWeek / 40f).coerceIn(0.04f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(PpAccent)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = tr(lang, "${progress.currentWeek} weeks done", "${progress.currentWeek} सप्ताह पूरे", "${progress.currentWeek} weeks done"),
                        color = PpMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = tr(lang, "${(40 - progress.currentWeek).coerceAtLeast(0)} weeks to go", "${(40 - progress.currentWeek).coerceAtLeast(0)} सप्ताह बाकी", "${(40 - progress.currentWeek).coerceAtLeast(0)} weeks to go"),
                        color = PpSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Next check-up
        PpCardBox {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Next check-up", "अगली जांच", "Next check-up"),
                    color = PpInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (verified) {
                    Text(
                        text = tr(lang, "Report verified", "रिपोर्ट सत्यापित", "Report verified"),
                        color = PpSage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PpRaised)
                    .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(PpCard)
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = appointmentDate,
                        color = PpAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appointmentTitle,
                        color = PpInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = appointmentSub,
                        color = PpMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onOpenCarePlan,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("preg_home_add_reminder_btn").pressAnimation(PressStyle.SQUEEZE)
                ) {
                    Text(
                        text = tr(lang, "Add reminder", "रिमाइंडर जोड़ें", "Add reminder"),
                        color = PpAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Today: one quiet summary card, tap any figure to log or open.
        PpCardBox(padding = 12.dp) {
            Text(
                text = tr(lang, "Today", "आज", "Aaj"),
                color = PpInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PpMetric(
                    icon = Icons.Outlined.WaterDrop,
                    value = "$todayWater/8",
                    label = tr(lang, "Water", "पानी", "Water"),
                    onClick = {
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.PREGNANT.code,
                                logType = "WATER",
                                dateStr = todayIso,
                                timeStr = DateUtilsCompat.nowTime(),
                                title = tr(lang, "Water Intake (+1 Glass)", "पानी का सेवन (+1 गिलास)", "Paani +1 glass"),
                                metricValue = "250 ml"
                            ),
                            tr(lang, "Water glass logged", "पानी का गिलास दर्ज हो गया", "Paani ka glass log ho gaya")
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("preg_home_water_tile")
                )
                PpMetric(
                    icon = Icons.Outlined.FavoriteBorder,
                    value = kickCount.toString(),
                    label = tr(lang, "Kicks", "किक्स", "Kicks"),
                    onClick = { showKickDialog = true },
                    modifier = Modifier.weight(1f).testTag("preg_home_kicks_tile")
                )
                PpMetric(
                    icon = Icons.Outlined.Notes,
                    value = todayLogs.toString(),
                    label = tr(lang, "Logs", "लॉग", "Logs"),
                    onClick = { showLogDialog = true },
                    modifier = Modifier.weight(1f).testTag("preg_home_daily_log_tile")
                )
                PpMetric(
                    icon = Icons.Outlined.DocumentScanner,
                    value = tr(lang, "Scan", "स्कैन", "Scan"),
                    label = tr(lang, "Report", "रिपोर्ट", "Report"),
                    onClick = onOpenReports,
                    modifier = Modifier.weight(1f).testTag("preg_home_scan_tile")
                )
            }
        }

        // Baby growth · week by week
        PpCardBox {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Baby growth", "बेबी ग्रोथ", "Baby growth"),
                    color = PpInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${tr(lang, "Week", "सप्ताह", "Week")} $inspectedWeek",
                    color = PpMuted,
                    fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                weekOptions.forEach { w ->
                    val selected = w == inspectedWeek
                    Surface(
                        onClick = { inspectedWeek = w },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) PpAccent else PpCard,
                        border = if (selected) null else BorderStroke(1.dp, PpHairline),
                        modifier = Modifier.height(44.dp).testTag("preg_week_chip_$w").pressAnimation(PressStyle.SCALE)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${tr(lang, "Week", "सप्ताह", "Week")} $w",
                                modifier = Modifier.padding(horizontal = 12.dp),
                                color = if (selected) Color.White else PpSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GrowthFact(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.DirectionsRun,
                    title = movementTitle(inspectedWeek, lang),
                    sub = movementSub(inspectedWeek, lang)
                )
                GrowthFact(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Psychology,
                    title = tr(lang, "Brain and senses", "दिमाग़ और इंद्रियाँ", "Dimag aur senses"),
                    sub = sensesSub(inspectedWeek, lang)
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(PpHairline))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${weekInfo.lengthCm} · ${weekInfo.weightDesc} · $fruitLabel",
                    color = PpMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = { showWeekDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp).pressAnimation(PressStyle.SQUEEZE)
                ) {
                    Text(
                        text = tr(lang, "See details", "पूरी जानकारी", "See details"),
                        color = PpAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // One quiet AI entry: solid accent, no gradient, glow or sparkle.
        Surface(
            onClick = onOpenAiVoice,
            shape = RoundedCornerShape(16.dp),
            color = PpAccent,
            modifier = Modifier.fillMaxWidth().testTag("preg_home_ai_card").pressAnimation(PressStyle.POP)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "Pregnancy AI", "प्रेग्नेंसी AI", "Pregnancy AI"),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tr(lang, "Ask about your week, tests or symptoms", "सप्ताह, जांच या लक्षण पूछें", "Week, tests ya symptoms poochho"),
                        color = Color.White.copy(alpha = 0.84f),
                        fontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    // Kick counter dialog
    if (showKickDialog) {
        AlertDialog(
            onDismissRequest = { showKickDialog = false },
            title = { Text(tr(lang, "Kick counter", "किक काउंटर", "Kick counter")) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$kickCount",
                        color = PpAccent,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tr(lang, "kicks counted today", "आज की गिनती", "aaj ke kicks"),
                        color = PpMuted,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onTapKick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PpRose),
                        modifier = Modifier.fillMaxWidth().height(48.dp).pressAnimation(PressStyle.LIFT)
                    ) {
                        Text(tr(lang, "Tap for kick", "किक के लिए टैप करें", "Tap for kick"), color = Color.White, fontSize = 14.sp)
                    }
                    TextButton(onClick = onResetKick, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(tr(lang, "Reset count", "गिनती रीसेट करें", "Reset count"), color = PpAccent, fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveKickSession()
                        showKickDialog = false
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PpAccent)
                ) {
                    Text(tr(lang, "Save session", "सेशन सेव करें", "Save session"), color = Color.White, fontSize = 14.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showKickDialog = false }) {
                    Text(tr(lang, "Close", "बंद करें", "Close"), fontSize = 13.sp)
                }
            }
        )
    }

    // Daily log dialog
    if (showLogDialog) {
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text(tr(lang, "Daily log", "डेली लॉग", "Daily log")) },
            text = {
                OutlinedTextField(
                    value = logText,
                    onValueChange = { logText = it },
                    label = {
                        Text(tr(lang, "How are you feeling? / Symptoms", "आप कैसा महसूस कर रही हैं? / लक्षण", "Kaisa mehsoos ho raha hai? / Symptoms"))
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("preg_daily_log_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val text = logText.trim()
                        if (text.isNotEmpty()) {
                            onAddLog(
                                DailyLog(
                                    journeyType = JourneyType.PREGNANT.code,
                                    logType = "NOTE",
                                    dateStr = todayIso,
                                    timeStr = DateUtilsCompat.nowTime(),
                                    title = tr(lang, "Daily Log", "डेली लॉग", "Daily Log"),
                                    details = text
                                ),
                                tr(lang, "Daily log saved", "डेली लॉग सेव हो गया", "Daily log save ho gaya")
                            )
                            logText = ""
                            showLogDialog = false
                        }
                    },
                    enabled = logText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = PpAccent)
                ) {
                    Text(tr(lang, "Save log", "लॉग सेव करें", "Save log"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogDialog = false }) {
                    Text(tr(lang, "Cancel", "रद्द करें", "Cancel"))
                }
            }
        )
    }

    // Week details dialog
    if (showWeekDialog) {
        AlertDialog(
            onDismissRequest = { showWeekDialog = false },
            title = {
                Text(
                    text = "${tr(lang, "Week", "सप्ताह", "Week")} $inspectedWeek · $fruitLabel",
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${weekInfo.lengthCm} · ${weekInfo.weightDesc}",
                        color = PpAccent,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    DetailBlock(
                        label = tr(lang, "How baby is growing", "बेबी कैसा बढ़ रहा है", "Baby kaisa badh raha hai"),
                        body = if (lang == AppLang.HI) weekInfo.organDevHi else weekInfo.organDevEn
                    )
                    DetailBlock(
                        label = tr(lang, "Movements", "हलचल", "Hulchul"),
                        body = if (lang == AppLang.HI) weekInfo.movementHi else weekInfo.movementEn
                    )
                    DetailBlock(
                        label = tr(lang, "Brain and senses", "दिमाग़ और इंद्रियाँ", "Dimag aur senses"),
                        body = if (lang == AppLang.HI) weekInfo.brainDevHi else weekInfo.brainDevEn
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showWeekDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PpAccent)
                ) {
                    Text(tr(lang, "Close", "बंद करें", "Close"), color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun GrowthFact(
    icon: ImageVector,
    title: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PpRaised)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = PpSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, color = PpInk, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, color = PpMuted, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun DetailBlock(label: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = PpRose, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(body, color = PpSecondary, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

private fun movementTitle(week: Int, lang: AppLang): String = when {
    week <= 12 -> tr(lang, "Tiny movements", "छोटी हलचल", "Chhoti hulchul")
    week <= 20 -> tr(lang, "First flutters", "पहली फड़फड़ाहट", "Pehli fal-falahat")
    week <= 28 -> tr(lang, "Kicks and rolls", "लात और करवट", "Laat aur karwat")
    else -> tr(lang, "Strong stretches", "मज़बूत हलचल", "Mazboot hulchul")
}

private fun movementSub(week: Int, lang: AppLang): String = when {
    week <= 12 -> tr(lang, "Too small to feel yet", "अभी महसूस नहीं होती", "Abhi mehsoos nahi hoti")
    week <= 20 -> tr(lang, "Arms and legs moving", "हाथ-पैर हिलने लगते हैं", "Haath-pair hilne lagte hain")
    week <= 28 -> tr(lang, "Reacts to your voice", "आवाज़ पर प्रतिक्रिया", "Awaaz pe react karta hai")
    else -> tr(lang, "Track daily kicks", "रोज़ हलचल गिनें", "Roz hulchul ginen")
}

private fun sensesSub(week: Int, lang: AppLang): String = when {
    week <= 8 -> tr(lang, "Neural tube forming", "न्यूरल ट्यूब बन रहा है", "Neural tube ban raha hai")
    week <= 16 -> tr(lang, "Face and swallow reflex", "चेहरा व निगलने की क्रिया", "Chehra aur nigalna")
    week <= 27 -> tr(lang, "Hearing and sleep mature", "सुनना व नींद पक रही है", "Sunna aur neend pak rahi hai")
    else -> tr(lang, "Brain folds deepen", "दिमाग़ की परतें गहरी", "Dimag ki parat gehri")
}
