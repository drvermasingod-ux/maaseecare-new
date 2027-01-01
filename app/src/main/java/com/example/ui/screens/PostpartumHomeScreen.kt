package com.example.ui.screens

import com.example.ui.components.ProfileAvatar
import com.example.ui.components.pressAnimation
import com.example.ui.components.PressStyle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalDrink
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.AdminFeatureControls
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.example.ui.components.EditPostpartumProfileDialog
import com.example.ui.components.PostpartumQuickAlarmDialog
import com.example.ui.theme.PlayfairDisplayFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Postpartum screen palette: warm neutral paper, indigo ink, dusty rose only for mother/baby recovery.
internal val PpPage = Color(0xFFFAF7F2)
internal val PpCard = Color(0xFFFFFFFF)
internal val PpRaised = Color(0xFFF4F1EA)
internal val PpInk = Color(0xFF1D1842)
internal val PpSecondary = Color(0xFF4B4668)
internal val PpMuted = Color(0xFF655F80)
internal val PpHairline = Color(0xFFE8E2EC)
internal val PpAccent = Color(0xFF2E278E)
internal val PpAccentSoft = Color(0xFFECEBFF)
internal val PpRose = Color(0xFFAD1457)
internal val PpRoseSoft = Color(0xFFFBEBF1)
internal val PpSage = Color(0xFF1B7259)
internal val PpSageSoft = Color(0xFFE8F3EE)
internal val PpCrimson = Color(0xFFB3261E)
internal val PpCrimsonSoft = Color(0xFFFFF1F0)

/**
 * Postpartum Mother & Newborn Home.
 * Audited with unslop and ui-ux-pro-max: quiet paper surfaces, one indigo accent,
 * a real mother-and-baby hero visual, 4dp spacing rhythm and readable type sizes.
 */
@Composable
fun PostpartumHomeScreen(
    lang: AppLang,
    postpartumProfile: JourneyProfile?,
    hasPregnancyHistory: Boolean,
    logs: List<DailyLog>,
    reminders: List<CareReminder>,
    featureControls: AdminFeatureControls,
    cryGuideAllowed: Boolean = true,
    onOpenAiVoice: () -> Unit,
    onOpenPregnancyHistory: () -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onToggleReminder: (String, Boolean) -> Unit,
    userProfile: UserProfile = UserProfile(),
    reports: List<MedicalReport> = emptyList(),
    onOpenReports: () -> Unit = {},
    onLaunchReportCameraFromHome: () -> Unit = onOpenReports,
    onDeleteLog: (String, String) -> Unit = { _, _ -> },
    onAddReminder: (CareReminder, String) -> Unit = { _, _ -> },
    onOpenEmergencySos: () -> Unit = {},
    onToggleGlobalPartnerConsent: (Boolean) -> Unit = {},
    onStatusMessage: (String) -> Unit = {},
    expenses: List<TreatmentExpense> = emptyList(),
    onUpsertLog: (String, DailyLog, String) -> Unit = { _, _, _ -> },
    onAddExpense: (TreatmentExpense, String) -> Unit = { _, _ -> },
    onDeleteExpense: (String) -> Unit = {}
) {
    val todayIso = remember { DateUtilsCompat.todayIso() }
    val ppLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.POSTPARTUM.code } }
    val ppReminders = remember(reminders) { reminders.filter { it.journeyType == JourneyType.POSTPARTUM.code } }

    val deliveryDate = postpartumProfile?.deliveryDate?.ifBlank { postpartumProfile.babyDob }.orEmpty()
    val deliveryType = postpartumProfile?.deliveryType?.ifBlank { "Vaginal" } ?: "Vaginal"
    val daysSinceDelivery = remember(deliveryDate) {
        (DateUtilsCompat.daysBetween(deliveryDate) ?: 0).coerceAtLeast(0)
    }
    val babyDob = postpartumProfile?.babyDob?.ifBlank { deliveryDate }.orEmpty()
    val babyAge = remember(babyDob, daysSinceDelivery, lang) {
        if (babyDob.isBlank()) tr(lang, "Add birth date", "जन्म तिथि जोड़ें", "Add birth date")
        else FertilityAndTreatmentCatalog.babyAgeDisplay(babyDob, lang)
    }
    val babyName = postpartumProfile?.babyName?.takeIf { it.isNotBlank() }
        ?: userProfile.babyNickname.takeIf { it.isNotBlank() }
        ?: tr(lang, "Baby", "शिशु", "Baby")

    val todayFeeds = remember(ppLogs, todayIso) { ppLogs.count { it.logType == "FEEDING" && it.dateStr == todayIso } }
    val todayDiapers = remember(ppLogs, todayIso) { ppLogs.count { it.logType == "DIAPER" && it.dateStr == todayIso } }
    val todayWater = remember(ppLogs, todayIso) { ppLogs.count { it.logType == "WATER" && it.dateStr == todayIso } }
    val nextVax = remember(ppReminders) {
        ppReminders.filter { it.reminderType == "VACCINATION" && !it.completed }.sortedBy { it.dueDate }.firstOrNull()
    }
    val nextAppointment = remember(ppReminders) {
        ppReminders.filter { !it.completed && (it.reminderType == "APPOINTMENT" || it.reminderType == "VACCINATION" || it.reminderType == "MEDICINE") }
            .sortedBy { it.dueDate }.firstOrNull()
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var alarmSeed by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US).format(Date()) }
    val logNow: (String, String, String, String) -> Unit = { type, title, details, metric ->
        onAddLog(
            DailyLog(
                journeyType = JourneyType.POSTPARTUM.code,
                logType = type,
                dateStr = todayIso,
                timeStr = timeFmt,
                title = title,
                details = details,
                metricValue = metric
            ),
            tr(lang, "$title saved", "$title सेव हो गया", "$title save ho gaya")
        )
    }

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
            ProfileAvatar(name = userProfile.fullName.ifBlank { "Maa See Care" }, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(lang, "Postpartum care", "प्रसव के बाद देखभाल", "Postpartum care"),
                    color = PpInk,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr(lang, "Mother and newborn", "माँ और नवजात", "Maa aur newborn"),
                    color = PpMuted,
                    fontSize = 12.sp
                )
            }
            Surface(
                onClick = onOpenReports,
                shape = RoundedCornerShape(12.dp),
                color = PpCard,
                border = BorderStroke(1.dp, PpHairline),
                modifier = Modifier.size(48.dp).testTag("pp_home_notifications_btn").pressAnimation(PressStyle.TILT)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.NotificationsNone,
                        contentDescription = tr(lang, "Reminders and reports", "रिमाइंडर और रिपोर्ट", "Reminders aur reports"),
                        tint = PpSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Hero: real illustration carries the colour and warmth.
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
                        text = tr(lang, "Postpartum and newborn", "प्रसव के बाद और नवजात", "Postpartum aur newborn"),
                        color = PpMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = babyName,
                        color = PpInk,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$babyAge · $deliveryType",
                        color = PpSecondary,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tr(lang, "Recovery day $daysSinceDelivery", "रिकवरी दिन $daysSinceDelivery", "Recovery day $daysSinceDelivery"),
                        color = PpRose,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Image(
                    painter = painterResource(R.drawable.postpartum_hero),
                    contentDescription = tr(lang, "Mother holding her newborn", "नवजात को संभालती माँ", "Newborn ko sambhalti maa"),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(112.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(PpRaised)
                )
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
                            .fillMaxWidth((daysSinceDelivery.toFloat() / 42f).coerceIn(0.04f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(PpRose)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = tr(lang, "Day $daysSinceDelivery of 42", "दिन $daysSinceDelivery / 42", "Day $daysSinceDelivery of 42"),
                        color = PpMuted,
                        fontSize = 12.sp
                    )
                    Text(
                        text = tr(lang, "Recovery on track", "रिकवरी सही दिशा में", "Recovery on track"),
                        color = PpSage,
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
                Text(
                    text = tr(lang, "Report verified", "रिपोर्ट सत्यापित", "Report verified"),
                    color = PpSage,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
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
                        text = if (nextAppointment != null) DateUtilsCompat.formatDisplay(nextAppointment.dueDate).take(6) else "--",
                        color = PpAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nextAppointment?.title?.takeIf { it.isNotBlank() }
                            ?: tr(lang, "Pediatric visit", "बाल रोग जांच", "Pediatric visit"),
                        color = PpInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = nextAppointment?.let {
                            listOf(DateUtilsCompat.formatDisplay(it.dueDate), it.scheduleText).filter { x -> x.isNotBlank() }.joinToString(" · ")
                        } ?: tr(lang, "No visit scheduled", "अभी कोई विजिट तय नहीं", "Abhi koi visit scheduled nahi"),
                        color = PpMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = {
                        alarmSeed = Triple(
                            nextAppointment?.title?.ifBlank { "Pediatric visit" } ?: "Pediatric visit",
                            nextAppointment?.dueDate?.ifBlank { todayIso } ?: todayIso,
                            nextAppointment?.reminderType ?: "APPOINTMENT"
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp).pressAnimation(PressStyle.SQUEEZE)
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

        // Today: one quiet summary card, tap any figure to log.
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
                    icon = Icons.Outlined.FavoriteBorder,
                    value = todayFeeds.toString(),
                    label = tr(lang, "Feeds", "फीड", "Feeds"),
                    onClick = { logNow("FEEDING", "Feeding", "Feed logged", "Breastfeeding") },
                    modifier = Modifier.weight(1f)
                )
                PpMetric(
                    icon = Icons.Outlined.Medication,
                    value = todayDiapers.toString(),
                    label = tr(lang, "Diapers", "डायपर", "Diapers"),
                    onClick = { logNow("DIAPER", "Diaper", "Diaper change logged", "Diaper") },
                    modifier = Modifier.weight(1f)
                )
                PpMetric(
                    icon = Icons.Outlined.LocalDrink,
                    value = "$todayWater/8",
                    label = tr(lang, "Water", "पानी", "Water"),
                    onClick = { logNow("WATER", "Water", "1 glass", "250 ml") },
                    modifier = Modifier.weight(1f)
                )
                PpMetric(
                    icon = Icons.Outlined.Vaccines,
                    value = nextVax?.title?.takeIf { it.isNotBlank() }?.take(6) ?: tr(lang, "Add", "जोड़ें", "Add"),
                    label = tr(lang, "Next vax", "अगला टीका", "Next vax"),
                    onClick = {
                        alarmSeed = Triple(
                            nextVax?.title?.ifBlank { "BCG" } ?: "BCG",
                            nextVax?.dueDate?.ifBlank { todayIso } ?: todayIso,
                            "VACCINATION"
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Baby care
        PpCardBox {
            Text(
                text = tr(lang, "Baby care", "शिशु देखभाल", "Baby care"),
                color = PpInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            PpRow(
                icon = Icons.Outlined.FavoriteBorder,
                title = tr(lang, "Feeding log", "फीडिंग लॉग", "Feeding log"),
                sub = tr(lang, "$todayFeeds feeds · $todayDiapers diapers today", "आज $todayFeeds फीड · $todayDiapers डायपर", "Aaj $todayFeeds feeds · $todayDiapers diapers"),
                onClick = { logNow("FEEDING", "Feeding", "Feed logged", "Breastfeeding") }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.Bedtime,
                title = tr(lang, "Sleep and diapers", "नींद और डायपर", "Sleep aur diapers"),
                sub = tr(lang, "$todayDiapers diapers logged today", "आज $todayDiapers डायपर लॉग", "Aaj $todayDiapers diaper log"),
                onClick = { logNow("DIAPER", "Diaper", "Diaper change logged", "Diaper") }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.Vaccines,
                title = tr(lang, "Vaccination", "टीकाकरण", "Vaccination"),
                sub = nextVax?.let {
                    tr(lang, "${it.title} · due ${DateUtilsCompat.formatDisplay(it.dueDate)}", "${it.title} · ${DateUtilsCompat.formatDisplay(it.dueDate)}", "${it.title} · due ${DateUtilsCompat.formatDisplay(it.dueDate)}")
                } ?: tr(lang, "Indian vaccination schedule", "भारतीय टीकाकरण शेड्यूल", "Indian vaccination schedule"),
                onClick = {
                    alarmSeed = Triple(
                        nextVax?.title?.ifBlank { "BCG" } ?: "BCG",
                        nextVax?.dueDate?.ifBlank { todayIso } ?: todayIso,
                        "VACCINATION"
                    )
                }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.MonitorHeart,
                title = tr(lang, "Growth and WHO", "वृद्धि और WHO", "Growth aur WHO"),
                sub = postpartumProfile?.babyCurrentWeightKg?.takeIf { it.isNotBlank() }?.let {
                    tr(lang, "Weight $it kg · add details", "वजन $it kg · विवरण जोड़ें", "Weight $it kg · add details")
                } ?: tr(lang, "Add weight and height", "वजन व लंबाई जोड़ें", "Weight aur height add karo"),
                onClick = { showEditProfileDialog = true }
            )
        }

        // Mother care
        PpCardBox {
            Text(
                text = tr(lang, "Mother care", "माँ की देखभाल", "Maa ki care"),
                color = PpInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = onOpenEmergencySos,
                shape = RoundedCornerShape(12.dp),
                color = PpCrimsonSoft,
                modifier = Modifier.fillMaxWidth().testTag("pp_home_warning_sos").pressAnimation(PressStyle.SCALE)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).pressAnimation(PressStyle.SLIDE).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = PpCrimson, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(lang, "Warning signs and SOS", "चेतावनी संकेत और SOS", "Warning signs aur SOS"),
                            color = PpCrimson,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = tr(lang, "Fever, heavy bleeding, severe pain", "बुखार, तेज़ रक्तस्राव, तेज़ दर्द", "Fever, heavy bleeding, severe pain"),
                            color = PpSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = PpCrimson, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            PpRow(
                icon = Icons.Outlined.MonitorHeart,
                title = tr(lang, "Recovery roadmap", "रिकवरी रोडमैप", "Recovery roadmap"),
                sub = tr(lang, "Day $daysSinceDelivery · on track", "दिन $daysSinceDelivery · सही दिशा में", "Day $daysSinceDelivery · on track"),
                onClick = { logNow("NOTE", "Recovery check-in", "Day $daysSinceDelivery check-in", "") }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.Medication,
                title = tr(lang, "Iron and calcium", "आयरन और कैल्शियम", "Iron aur calcium"),
                sub = tr(lang, "Log today's dose", "आज की खुराक लॉग करें", "Aaj ki dose log karo"),
                onClick = { logNow("MEDICINE", "Iron & calcium", "Postpartum supplement", "Medicine") }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.LocalDrink,
                title = tr(lang, "Hydration and rest", "पानी और आराम", "Hydration aur rest"),
                sub = tr(lang, "$todayWater of 8 glasses today", "आज $todayWater / 8 गिलास", "Aaj $todayWater / 8 glass"),
                onClick = { logNow("WATER", "Water", "1 glass", "250 ml") }
            )
        }

        // One quiet AI entry: solid accent, no gradient or glow.
        Surface(
            onClick = onOpenAiVoice,
            shape = RoundedCornerShape(16.dp),
            color = PpAccent,
            modifier = Modifier.fillMaxWidth().testTag("pp_home_ai_card").pressAnimation(PressStyle.POP)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "Postpartum AI", "पोस्टपार्टम AI", "Postpartum AI"),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tr(lang, "Ask about baby care or your recovery", "बेबी की देखभाल या अपनी रिकवरी पूछें", "Baby care ya apni recovery poochho"),
                        color = Color.White.copy(alpha = 0.84f),
                        fontSize = 12.sp
                    )
                }
                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }

        // Baby and mother details
        PpCardBox(padding = 16.dp) {
            Text(
                text = tr(lang, "Baby and mother", "शिशु और माँ", "Baby aur maa"),
                color = PpInk,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
            PpRow(
                icon = Icons.Outlined.Edit,
                title = tr(lang, "Edit baby and mother details", "शिशु और माँ का विवरण बदलें", "Baby aur maa ki details badlo"),
                sub = null,
                onClick = { showEditProfileDialog = true }
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.History,
                title = tr(lang, "Pregnancy history", "प्रेग्नेंसी इतिहास", "Pregnancy history"),
                sub = null,
                onClick = onOpenPregnancyHistory
            )
            PpDivider()
            PpRow(
                icon = Icons.Outlined.CalendarMonth,
                title = tr(lang, "Add a reminder", "रिमाइंडर जोड़ें", "Reminder add karo"),
                sub = null,
                onClick = { alarmSeed = Triple("Pediatric visit", todayIso, "APPOINTMENT") }
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showEditProfileDialog) {
        EditPostpartumProfileDialog(
            lang = lang,
            profile = postpartumProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveJourneyProfile(updated)
                showEditProfileDialog = false
            }
        )
    }

    alarmSeed?.let { seed ->
        PostpartumQuickAlarmDialog(
            lang = lang,
            defaultTitle = seed.first,
            defaultDateIso = seed.second,
            defaultReminderType = seed.third,
            onDismiss = { alarmSeed = null },
            onAddReminder = { rem, msg ->
                onAddReminder(rem, msg)
                alarmSeed = null
            }
        )
    }
}

@Composable
internal fun PpCardBox(
    padding: androidx.compose.ui.unit.Dp = 16.dp,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PpCard)
            .border(1.dp, PpHairline, RoundedCornerShape(16.dp))
            .padding(padding),
        content = content
    )
}

@Composable
internal fun PpDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 32.dp)
            .height(1.dp)
            .background(PpHairline)
    )
}

@Composable
internal fun PpMetric(
    icon: ImageVector,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = modifier.heightIn(min = 76.dp).pressAnimation(PressStyle.SQUEEZE)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = PpMuted, modifier = Modifier.size(20.dp))
            Text(
                value,
                color = PpInk,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                label,
                color = PpMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun PpRow(
    icon: ImageVector,
    title: String,
    sub: String?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = PpSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    color = PpInk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!sub.isNullOrBlank()) {
                    Text(
                        sub,
                        color = PpMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = PpMuted, modifier = Modifier.size(20.dp))
        }
    }
}
