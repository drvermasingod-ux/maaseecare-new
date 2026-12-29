package com.example.ui.screens

import com.example.ui.components.pressAnimation
import com.example.ui.components.PressStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import java.text.SimpleDateFormat
import java.util.Locale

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
    val artSize = (66f + (inspectedWeek - 8) * 1.8f).coerceIn(66f, 126f).dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // Header: greeting + notification bell (opens Care plan & reminders)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(lang, "I'm Pregnant", "मैं गर्भवती हूँ", "I'm Pregnant"),
                    color = DsInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr(lang, "Pregnancy care, week by week", "प्रेग्नेंसी देखभाल, हर सप्ताह", "Pregnancy care, week by week"),
                    color = DsMuted,
                    fontSize = 12.sp
                )
            }
            Surface(
                onClick = onOpenCarePlan,
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.dp, DsBorder),
                modifier = Modifier.size(48.dp).testTag("preg_home_bell_btn").pressAnimation(PressStyle.TILT)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = "Notifications",
                        tint = DsIndigo,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // HERO: baby illustration (grows with week) replaces the mother photo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(216.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(DsBlush)
                .border(1.dp, DsBorder, RoundedCornerShape(20.dp))
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(6.dp).clip(CircleShape).background(DsRose)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tr(lang, "I'M PREGNANT", "मैं गर्भवती हूँ", "I'M PREGNANT"),
                                color = DsRose,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            )
                        }
                        Text(
                            text = "${tr(lang, "Week", "सप्ताह", "Week")} $inspectedWeek",
                            color = DsInk,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = heroSub, color = DsMuted, fontSize = 11.sp)
                        Text(
                            text = buildAnnotatedString {
                                append(tr(lang, "Baby is the size of a ", "बेबी का आकार है ", "Baby ka size hai "))
                                withStyle(SpanStyle(color = DsRoseDark, fontWeight = FontWeight.Bold)) {
                                    append(fruitLabel)
                                }
                            },
                            color = DsIndigo,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 14.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, DsBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = DsIndigo,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(dueLabel, color = DsInk, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .clip(CircleShape)
                        .background(DsBlush)
                        .border(1.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = babyArtForWeek(inspectedWeek)),
                        contentDescription = "Baby at week $inspectedWeek",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(artSize)
                    )
                }
            }
        }

        // Pregnancy progress
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFFEAE5F5))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((progress.currentWeek / 40f).coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(99.dp))
                        .background(DsIndigo)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${progress.currentWeek} ${tr(lang, "weeks done", "सप्ताह पूरे", "weeks done")}",
                    color = DsMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${(40 - progress.currentWeek).coerceAtLeast(0)} ${tr(lang, "weeks to go", "सप्ताह बाकी", "weeks to go")}",
                    color = DsMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Next check-up card
        DsCard(onClick = onOpenCarePlan) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Next check-up", "अगली जांच", "Next check-up"),
                    color = DsInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (verified) {
                    DsPill(
                        text = tr(lang, "Report verified", "रिपोर्ट वेरिफाइड", "Report verified"),
                        bg = DsSageBg,
                        fg = DsSage
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val (dayPart, monthPart) = remember(nextAppointment?.dueDate) {
                    val date = nextAppointment?.dueDate?.let { DateUtilsCompat.parseIso(it) }
                    if (date != null) {
                        SimpleDateFormat("d", Locale.US).format(date) to SimpleDateFormat("MMM", Locale.US).format(date)
                    } else {
                        "" to ""
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DsIndigoLight,
                    modifier = Modifier.width(42.dp).height(44.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (dayPart.isNotBlank()) {
                            Text(dayPart, color = DsIndigo, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                monthPart.uppercase(Locale.US),
                                color = DsIndigo,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = DsIndigo,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(9.dp))
                val doctorLine = pregnancyProfile?.doctorName?.takeIf { it.isNotBlank() }
                val titleLine = nextAppointment?.title?.takeIf { it.isNotBlank() }
                val primaryLine = when {
                    doctorLine != null && titleLine != null -> "$doctorLine · $titleLine"
                    doctorLine != null -> doctorLine
                    titleLine != null -> titleLine
                    else -> tr(lang, "No check-up scheduled", "कोई जांच तय नहीं है", "Koi check-up scheduled nahi")
                }
                val detailLine = nextAppointment?.let { rem ->
                    listOf(
                        rem.scheduleText.takeIf { it.isNotBlank() },
                        rem.dueDate.takeIf { it.isNotBlank() }?.let { DateUtilsCompat.formatDisplay(it) }
                    ).filterNotNull().joinToString(" · ")
                }.orEmpty()
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = primaryLine,
                        color = DsInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (nextAppointment != null) {
                            tr(lang, "Upcoming appointment", "आने वाली जांच", "Aane wali check-up")
                        } else {
                            tr(lang, "Add doctor visit or test", "डॉक्टर विजिट या जांच जोड़ें", "Doctor visit ya test add karo")
                        },
                        color = DsMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (detailLine.isNotBlank()) {
                        Text(
                            text = detailLine,
                            color = DsIndigo,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                OutlinedButton(
                    onClick = onOpenCarePlan,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(1.dp, DsIndigo.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DsIndigo),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                    modifier = Modifier.height(48.dp).testTag("preg_home_add_reminder_btn").pressAnimation(PressStyle.SQUEEZE)
                ) {
                    Text(
                        text = tr(lang, "Add reminder", "रिमाइंडर जोड़ें", "Add reminder"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Quick tiles: Water, Kicks, Daily log, Scan report
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            DsTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.WaterDrop,
                tint = DsIndigo,
                bg = DsIndigoLight,
                label = tr(lang, "Water", "पानी", "Paani"),
                sub = "$todayWater / 8",
                tag = "preg_home_water_tile",
                pressStyle = PressStyle.TILT,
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
                        tr(lang, "Water glass logged!", "पानी का गिलास दर्ज हो गया!", "Paani ka glass log ho gaya!")
                    )
                }
            )
            DsTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Favorite,
                tint = DsRose,
                bg = DsRoseLight,
                label = tr(lang, "Kicks", "किक्स", "Kicks"),
                sub = "$kickCount ${tr(lang, "today", "आज", "aaj")}",
                tag = "preg_home_kicks_tile",
                pressStyle = PressStyle.BOUNCE,
                onClick = { showKickDialog = true }
            )
            DsTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.Notes,
                tint = DsIndigo,
                bg = DsIndigoLight,
                label = tr(lang, "Daily log", "डेली लॉग", "Daily log"),
                sub = tr(lang, "Symptoms", "लक्षण", "Symptoms"),
                tag = "preg_home_daily_log_tile",
                pressStyle = PressStyle.SLIDE,
                onClick = { showLogDialog = true }
            )
            DsTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Filled.DocumentScanner,
                tint = DsRose,
                bg = DsRoseLight,
                label = tr(lang, "Scan report", "स्कैन रिपोर्ट", "Scan report"),
                sub = tr(lang, "Report", "रिपोर्ट", "Report"),
                tag = "preg_home_scan_tile",
                pressStyle = PressStyle.ROTATE,
                onClick = onOpenReports
            )
        }

        // Baby growth · week by week
        DsCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Baby growth · week by week", "बेबी ग्रोथ · हर सप्ताह", "Baby growth · week by week"),
                    color = DsInk,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                DsPill(
                    text = "${tr(lang, "Week", "सप्ताह", "Week")} $inspectedWeek",
                    bg = DsIndigoLight,
                    fg = DsIndigo
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                weekOptions.forEach { w ->
                    val selected = w == inspectedWeek
                    Surface(
                        onClick = { inspectedWeek = w },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) DsIndigo else DsChipBg,
                        border = if (selected) null else BorderStroke(1.dp, DsBorder),
                        modifier = Modifier.testTag("preg_week_chip_$w").pressAnimation(PressStyle.SCALE)
                    ) {
                        Text(
                            text = "W$w",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            color = if (selected) Color.White else DsMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DsFact(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.DirectionsRun,
                    title = movementTitle(inspectedWeek, lang),
                    sub = movementSub(inspectedWeek, lang)
                )
                DsFact(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Psychology,
                    title = tr(lang, "Brain & senses", "दिमाग़ और इंद्रियाँ", "Dimag aur senses"),
                    sub = sensesSub(inspectedWeek, lang)
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DsBorder))
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${weekInfo.lengthCm} · ${weekInfo.weightDesc} · $fruitLabel",
                    color = DsMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr(lang, "See details →", "पूरी जानकारी →", "See details →"),
                    color = DsRoseDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.pressAnimation(PressStyle.ROTATE).clickable { showWeekDialog = true }
                )
            }
        }

        // Ask Baby AI card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(DsIndigo)
                .pressAnimation(PressStyle.POP)
                .clickable { onOpenAiVoice() }
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("preg_home_ai_card")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(tr(lang, "Pregnancy AI", "प्रेग्नेंसी AI", "Pregnancy AI"), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = tr(lang, "Ask by voice or chat", "वॉइस या चैट से पूछें", "Voice ya chat me poochho"),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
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
                        color = DsIndigo,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(lang, "kicks counted today", "आज की गिनती", "aaj ke kicks"),
                        color = DsMuted,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onTapKick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DsRose),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(tr(lang, "Tap for kick", "किक के लिए टैप करें", "Tap for kick"), color = Color.White)
                    }
                    TextButton(onClick = onResetKick) {
                        Text(tr(lang, "Reset count", "गिनती रीसेट करें", "Reset count"))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveKickSession()
                        showKickDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DsIndigo)
                ) {
                    Text(tr(lang, "Save session", "सेशन सेव करें", "Save session"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showKickDialog = false }) {
                    Text(tr(lang, "Close", "बंद करें", "Close"))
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
                    colors = ButtonDefaults.buttonColors(containerColor = DsIndigo)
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
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${weekInfo.lengthCm} · ${weekInfo.weightDesc}",
                        color = DsIndigo,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    DsDetailBlock(
                        label = tr(lang, "How baby is growing", "बेबी कैसा बढ़ रहा है", "Baby kaisa badh raha hai"),
                        body = if (lang == AppLang.HI) weekInfo.organDevHi else weekInfo.organDevEn
                    )
                    DsDetailBlock(
                        label = tr(lang, "Movements", "हलचल", "Hulchul"),
                        body = if (lang == AppLang.HI) weekInfo.movementHi else weekInfo.movementEn
                    )
                    DsDetailBlock(
                        label = tr(lang, "Brain & senses", "दिमाग़ और इंद्रियाँ", "Dimag aur senses"),
                        body = if (lang == AppLang.HI) weekInfo.brainDevHi else weekInfo.brainDevEn
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showWeekDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DsIndigo)
                ) {
                    Text(tr(lang, "Close", "बंद करें", "Close"), color = Color.White)
                }
            }
        )
    }
}

@Composable
private fun DsTile(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    label: String,
    sub: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pressStyle: PressStyle = PressStyle.SINK
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = Color.White,
        border = BorderStroke(1.dp, DsBorder),
        modifier = modifier.height(74.dp).testTag(tag).pressAnimation(pressStyle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.height(4.dp))
            Text(label, color = DsInk, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(sub, color = DsMuted, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun DsFact(
    icon: ImageVector,
    title: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(DsBlush)
            .border(1.dp, Color(0xFFF6D9E5), RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = DsRoseDark, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Column {
            Text(title, color = DsInk, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(sub, color = DsMuted, fontSize = 11.sp, lineHeight = 14.sp)
        }
    }
}

@Composable
private fun DsDetailBlock(label: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = DsRoseDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(body, color = DsMuted, fontSize = 11.sp, lineHeight = 14.sp)
    }
}

private fun movementTitle(week: Int, lang: AppLang): String = when {
    week <= 12 -> tr(lang, "Tiny movements", "छोटी हलचल", "Chhoti hulchul")
    week <= 20 -> tr(lang, "First flutters", "पहली फड़फड़ाहट", "Pehli fal-falahat")
    week <= 28 -> tr(lang, "Kicks & rolls", "लात और करवट", "Laat aur karwat")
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
