package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

/**
 * Postpartum Mother & Newborn journey Home screen.
 * Matches the approved design board: baby + mother hero, next check-up, quick tiles,
 * Baby care top 4, Mother care top 4 (with SOS) and a single Postpartum AI entry.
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
    val babyDays = remember(babyDob, daysSinceDelivery) {
        if (babyDob.isNotBlank()) (DateUtilsCompat.daysBetween(babyDob) ?: daysSinceDelivery).coerceAtLeast(0)
        else daysSinceDelivery
    }
    val babyAge = remember(babyDob, lang) {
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
    val firstName = remember(userProfile.fullName) {
        userProfile.fullName.trim().split(" ").firstOrNull().orEmpty().ifBlank { "Maa" }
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
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // App bar
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(DsRoseLight),
                contentAlignment = Alignment.Center
            ) {
                Text("M", color = DsRoseDark, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr(lang, "Namaste, $firstName", "नमस्ते, $firstName", "Namaste, $firstName"),
                    color = DsMuted,
                    fontSize = 9.5.sp
                )
                Text(
                    text = tr(lang, "How are you today?", "आज तुम कैसी हो?", "Aaj tum kaise ho?"),
                    color = DsInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                onClick = onOpenReports,
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, DsBorder),
                modifier = Modifier.size(34.dp).testTag("pp_home_notifications_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = "Reminders", tint = DsIndigo, modifier = Modifier.size(17.dp))
                }
            }
        }

        // Hero: baby + mother recovery
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFFFF0F6), Color(0xFFEDE9FF))))
                .border(1.dp, DsBorder, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.8f))
                        .border(1.dp, DsBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("👶", fontSize = 34.sp)
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DsPill(
                        text = tr(lang, "POSTPARTUM & NEWBORN", "प्रसव के बाद और नवजात", "POSTPARTUM & NEWBORN"),
                        bg = DsRoseLight,
                        fg = DsRoseDark,
                        fontSize = 7.5.sp
                    )
                    Text(
                        text = babyName,
                        color = DsInk,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$babyAge · $deliveryType",
                        color = DsMuted,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr(lang, "Maa recovery · Day $daysSinceDelivery", "माँ की रिकवरी · दिन $daysSinceDelivery", "Maa recovery · Day $daysSinceDelivery"),
                        color = DsIndigo,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, DsBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Vaccines, contentDescription = null, tint = DsIndigo, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (nextVax != null) {
                                    tr(lang, "Next vax · ${nextVax.title} · ${DateUtilsCompat.formatDisplay(nextVax.dueDate)}", "अगला टीका · ${nextVax.title} · ${DateUtilsCompat.formatDisplay(nextVax.dueDate)}", "Next vax · ${nextVax.title} · ${DateUtilsCompat.formatDisplay(nextVax.dueDate)}")
                                } else {
                                    tr(lang, "Next vax · BCG due", "अगला टीका · BCG बाकी", "Next vax · BCG due")
                                },
                                color = DsInk,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Recovery progress
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color(0xFFEFEAF8))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((daysSinceDelivery.toFloat() / 42f).coerceIn(0.05f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(DsRose)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = tr(lang, "$daysSinceDelivery days done", "$daysSinceDelivery दिन पूरे", "$daysSinceDelivery days done"),
                    color = DsMuted,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr(lang, "Recovery on track", "रिकवरी सही दिशा में", "Recovery on track"),
                    color = DsMuted,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Next check-up
        DsCard(padding = 12.dp) {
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
                DsPill(text = tr(lang, "Report verified", "रिपोर्ट सत्यापित", "Report verified"), bg = DsSageBg, fg = DsSage)
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DsIvory,
                border = BorderStroke(1.dp, DsBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(DsIndigoLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (nextAppointment != null) DateUtilsCompat.formatDisplay(nextAppointment.dueDate).take(6) else "--",
                            color = DsIndigo,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = nextAppointment?.title?.takeIf { it.isNotBlank() }
                                ?: tr(lang, "Pediatric visit", "बाल रोग जांच", "Pediatric visit"),
                            color = DsInk,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = nextAppointment?.let {
                                listOf(DateUtilsCompat.formatDisplay(it.dueDate), it.scheduleText).filter { x -> x.isNotBlank() }.joinToString(" · ")
                            } ?: tr(lang, "No visit scheduled yet", "अभी कोई विजिट तय नहीं", "Abhi koi visit scheduled nahi"),
                            color = DsMuted,
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = {
                            alarmSeed = Triple(
                                nextAppointment?.title?.ifBlank { "Pediatric visit" } ?: "Pediatric visit",
                                nextAppointment?.dueDate?.ifBlank { todayIso } ?: todayIso,
                                nextAppointment?.reminderType ?: "APPOINTMENT"
                            )
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = DsIndigoLight
                    ) {
                        Text(
                            text = tr(lang, "Add reminder", "रिमाइंडर जोड़ें", "Add reminder"),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            color = DsIndigo,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Quick tiles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PpQuickTile(
                icon = Icons.Filled.Favorite,
                tint = DsRose,
                bg = DsRoseLight,
                title = tr(lang, "Feeds", "फीड", "Feeds"),
                sub = tr(lang, "$todayFeeds today", "$todayFeeds आज", "$todayFeeds today"),
                onClick = { logNow("FEEDING", "Feeding", "Feed logged", "Breastfeeding") },
                modifier = Modifier.weight(1f)
            )
            PpQuickTile(
                icon = Icons.Filled.Medication,
                tint = DsAmber,
                bg = DsAmberBg,
                title = tr(lang, "Diapers", "डायपर", "Diapers"),
                sub = tr(lang, "$todayDiapers today", "$todayDiapers आज", "$todayDiapers today"),
                onClick = { logNow("DIAPER", "Diaper", "Diaper change logged", "Diaper") },
                modifier = Modifier.weight(1f)
            )
            PpQuickTile(
                icon = Icons.Filled.LocalDrink,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Water", "पानी", "Water"),
                sub = tr(lang, "$todayWater / 8 glass", "$todayWater / 8 गिलास", "$todayWater / 8 glass"),
                onClick = { logNow("WATER", "Water", "1 glass", "250 ml") },
                modifier = Modifier.weight(1f)
            )
            PpQuickTile(
                icon = Icons.Filled.Vaccines,
                tint = DsSage,
                bg = DsSageBg,
                title = tr(lang, "Next Vax", "अगला टीका", "Next Vax"),
                sub = nextVax?.title?.takeIf { it.isNotBlank() } ?: tr(lang, "Add", "जोड़ें", "Add"),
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

        // Baby care top 4
        DsCard(padding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Baby care · today", "शिशु देखभाल · आज", "Baby care · today"),
                    color = DsInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                DsPill(text = tr(lang, "Top 4", "टॉप 4", "Top 4"), bg = DsRoseLight, fg = DsRoseDark)
            }
            Spacer(Modifier.height(6.dp))
            PpCareRow(
                icon = Icons.Filled.Favorite,
                tint = DsRose,
                bg = DsRoseLight,
                title = tr(lang, "Feeding", "फीडिंग", "Feeding"),
                sub = tr(lang, "$todayFeeds feeds today · $todayDiapers diapers", "आज $todayFeeds फीड · $todayDiapers डायपर", "Aaj $todayFeeds feeds · $todayDiapers diapers"),
                onClick = { logNow("FEEDING", "Feeding", "Feed logged", "Breastfeeding") }
            )
            PpCareRow(
                icon = Icons.Filled.Medication,
                tint = DsAmber,
                bg = DsAmberBg,
                title = tr(lang, "Sleep & diaper tracker", "नींद और डायपर ट्रैकर", "Sleep & diaper tracker"),
                sub = tr(lang, "$todayDiapers diapers logged today", "आज $todayDiapers डायपर लॉग", "Aaj $todayDiapers diaper log"),
                onClick = { logNow("DIAPER", "Diaper", "Diaper change logged", "Diaper") }
            )
            PpCareRow(
                icon = Icons.Filled.Vaccines,
                tint = DsSage,
                bg = DsSageBg,
                title = tr(lang, "Vaccination", "टीकाकरण", "Vaccination"),
                sub = nextVax?.let { tr(lang, "${it.title} · due ${DateUtilsCompat.formatDisplay(it.dueDate)}", "${it.title} · ${DateUtilsCompat.formatDisplay(it.dueDate)}", "${it.title} · due ${DateUtilsCompat.formatDisplay(it.dueDate)}") }
                    ?: tr(lang, "Indian vaccination schedule", "भारतीय टीकाकरण शेड्यूल", "Indian vaccination schedule"),
                onClick = {
                    alarmSeed = Triple(
                        nextVax?.title?.ifBlank { "BCG" } ?: "BCG",
                        nextVax?.dueDate?.ifBlank { todayIso } ?: todayIso,
                        "VACCINATION"
                    )
                }
            )
            PpCareRow(
                icon = Icons.Filled.MonitorHeart,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Growth & WHO", "वृद्धि और WHO", "Growth & WHO"),
                sub = postpartumProfile?.babyCurrentWeightKg?.takeIf { it.isNotBlank() }?.let {
                    tr(lang, "Weight $it kg · add details", "वजन $it kg · विवरण जोड़ें", "Weight $it kg · add details")
                } ?: tr(lang, "Tap to add weight & height", "वजन व लंबाई जोड़ें", "Weight aur height add karo"),
                onClick = { showEditProfileDialog = true }
            )
        }

        // Mother care top 4 + warning SOS
        DsCard(padding = 12.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr(lang, "Mother care · today", "माँ की देखभाल · आज", "Mother care · today"),
                    color = DsInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                DsPill(text = tr(lang, "Top 4", "टॉप 4", "Top 4"), bg = DsRoseLight, fg = DsRoseDark)
            }
            Spacer(Modifier.height(6.dp))
            Surface(
                onClick = onOpenEmergencySos,
                shape = RoundedCornerShape(12.dp),
                color = DsCrimsonBg,
                border = BorderStroke(1.dp, Color(0xFFF6C9D2)),
                modifier = Modifier.fillMaxWidth().testTag("pp_home_warning_sos")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = DsCrimson, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(lang, "Warning signs + SOS", "चेतावनी संकेत + SOS", "Warning signs + SOS"),
                            color = DsCrimson,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(lang, "Fever, heavy bleeding, severe pain", "बुखार, तेज़ रक्तस्राव, तेज़ दर्द", "Fever, heavy bleeding, severe pain"),
                            color = Color(0xFF8E2A2A),
                            fontSize = 8.5.sp
                        )
                    }
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = DsCrimson, modifier = Modifier.size(16.dp))
                }
            }
            PpCareRow(
                icon = Icons.Filled.MonitorHeart,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Recovery roadmap", "रिकवरी रोडमैप", "Recovery roadmap"),
                sub = tr(lang, "Day $daysSinceDelivery · on track", "दिन $daysSinceDelivery · सही दिशा में", "Day $daysSinceDelivery · on track"),
                onClick = { logNow("NOTE", "Recovery check-in", "Day $daysSinceDelivery check-in", "") }
            )
            PpCareRow(
                icon = Icons.Filled.Medication,
                tint = DsRose,
                bg = DsRoseLight,
                title = tr(lang, "Iron & calcium", "आयरन और कैल्शियम", "Iron & calcium"),
                sub = tr(lang, "Tap to log today's dose", "आज की खुराक लॉग करें", "Aaj ki dose log karo"),
                onClick = { logNow("MEDICINE", "Iron & calcium", "Postpartum supplement", "Medicine") }
            )
            PpCareRow(
                icon = Icons.Filled.LocalDrink,
                tint = DsSage,
                bg = DsSageBg,
                title = tr(lang, "Hydration & rest", "पानी और आराम", "Hydration & rest"),
                sub = tr(lang, "$todayWater / 8 glass today", "$todayWater / 8 गिलास आज", "$todayWater / 8 glass today"),
                onClick = { logNow("WATER", "Water", "1 glass", "250 ml") }
            )
        }

        // Single AI entry
        Surface(
            onClick = onOpenAiVoice,
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth().testTag("pp_home_ai_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF3B2DA8), Color(0xFF7A3FD0))))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "Ask Postpartum AI", "Postpartum AI से पूछें", "Ask Postpartum AI"),
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(lang, "Voice or chat · in your language", "वॉइस या चैट · आपकी भाषा में", "Voice ya chat · apni bhasha me"),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 9.sp
                    )
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }

        // Baby & mother settings
        DsCard(padding = 12.dp) {
            Text(
                text = tr(lang, "Baby & mother settings", "शिशु और माँ सेटिंग्स", "Baby & mother settings"),
                color = DsInk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PpSmallAction(
                    icon = Icons.Filled.Edit,
                    label = tr(lang, "Edit details", "विवरण बदलें", "Edit details"),
                    onClick = { showEditProfileDialog = true },
                    modifier = Modifier.weight(1f)
                )
                PpSmallAction(
                    icon = Icons.Filled.History,
                    label = tr(lang, "Pregnancy history", "प्रेग्नेंसी इतिहास", "Pregnancy history"),
                    onClick = onOpenPregnancyHistory,
                    modifier = Modifier.weight(1f)
                )
                PpSmallAction(
                    icon = Icons.Filled.CalendarMonth,
                    label = tr(lang, "Add reminder", "रिमाइंडर जोड़ें", "Add reminder"),
                    onClick = { alarmSeed = Triple("Pediatric visit", todayIso, "APPOINTMENT") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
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
private fun PpQuickTile(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    sub: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(13.dp),
        color = Color.White,
        border = BorderStroke(1.dp, DsBorder),
        modifier = modifier.height(82.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            }
            Text(title, color = DsInk, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(sub, color = DsMuted, fontSize = 7.5.sp, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PpCareRow(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    sub: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = DsIvory,
        border = BorderStroke(1.dp, DsBorder),
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = DsInk, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, color = DsMuted, fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = DsMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun PpSmallAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = DsIvory,
        border = BorderStroke(1.dp, DsBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = DsIndigo, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = DsIndigo, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
