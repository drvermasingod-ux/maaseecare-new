package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddAlert
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SupervisorAccount
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.core.AppLang
import com.example.core.AppSecurityShield
import com.example.core.DoctorSummaryPdfExporter
import com.example.core.PolicyDocumentTab
import com.example.core.ReminderNotificationHelper
import com.example.core.tr
import com.example.data.firebase.signOut
import com.example.data.model.AccessLog
import com.example.ui.components.DpdpAccessAuditLogDialog
import com.example.ui.components.DpdpGrievanceDialog
import com.example.ui.components.PermanentAccountDeleteDialog
import com.example.ui.components.PrivacyPolicyAndDpdpDialog
import com.example.data.model.AdminFeatureControls
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PaymentGatewayConfig
import com.example.data.model.PlanAccessSpec
import com.example.data.model.PlanCatalogItem
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.example.data.repository.RemoteSecurityStatus
import com.example.ui.components.BrandGradientHeader
import com.example.ui.components.CareSectionCard
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.PressStyle
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.pressAnimation
import com.example.ui.components.rememberProfilePhotoPath
import com.example.ui.components.saveProfilePhoto
import com.example.core.FeaturePreferencesStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WellnessSage
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun RemindersScreen(
    lang: AppLang,
    activeJourney: JourneyType,
    reminders: List<CareReminder>,
    featureControls: AdminFeatureControls,
    remindersAllowedByPlan: Boolean = true,
    onAddReminder: (CareReminder, String) -> Unit,
    onToggleComplete: (String, Boolean) -> Unit,
    onToggleDoctorConfirmed: (String, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit
) {
    val context = LocalContext.current
    var viewTab by remember { mutableIntStateOf(0) } // 0 = Interactive Calendar, 1 = All Reminders List
    var selectedFilter by remember { mutableStateOf("ALL") }
    var showAddDialog by remember { mutableStateOf(false) }
    var addDialogDefaultDate by remember { mutableStateOf(DateUtilsCompat.todayIso()) }
    var notifMessage by remember { mutableStateOf<String?>(null) }

    // Calendar month & selected date state
    val todayCal = remember { Calendar.getInstance() }
    var calYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var calMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) } // 0..11
    var selectedDateIso by remember { mutableStateOf(DateUtilsCompat.todayIso()) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderNotificationHelper.showReminderNotification(
                context,
                tr(lang, "Maa See Care Reminder", "Maa See Care रिमाइंडर"),
                tr(lang, "Daily wellness, hydration & doctor-confirmed medicine reminder active.", "दैनिक स्वास्थ्य, पानी और दवा रिमाइंडर सक्रिय है।")
            )
            notifMessage = tr(lang, "Sample care notification sent!", "रिमाइंडर नोटिफिकेशन भेज दिया गया!")
        } else {
            notifMessage = tr(lang, "Notification permission declined; reminders stay visible in-app.", "नोटिफिकेशन अनुमति नहीं मिली; रिमाइंडर ऐप में दिखते रहेंगे।")
        }
    }

    val filterTypes = listOf("ALL", "MEDICINE", "WATER", "APPOINTMENT", "TEST", "VACCINATION", "FEEDING", "PROCEDURE")
    val filteredByType = remember(reminders, selectedFilter) {
        if (selectedFilter == "ALL") reminders
        else reminders.filter { it.reminderType.equals(selectedFilter, ignoreCase = true) }
    }
    val shownList = remember(filteredByType, viewTab, selectedDateIso) {
        if (viewTab == 0) filteredByType.filter { it.dueDate == selectedDateIso }
        else filteredByType
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        BrandGradientHeader(
            title = tr(lang, "Care Calendar & Smart Alarms", "केयर कैलेंडर और स्मार्ट अलार्म"),
            subtitle = tr(
                lang,
                "Visual monthly care calendar with scheduled device notifications for medicines, scans & vaccines.",
                "दवाइयों, स्कैन और टीकाकरण के लिए शेड्यूल्ड अलार्म के साथ मासिक केयर कैलेंडर।"
            ),
            badgeText = "${reminders.count { !it.completed }} ${tr(lang, "Scheduled", "सक्रिय")}"
        )

        if (!featureControls.remindersEnabled || !remindersAllowedByPlan) {
            MedicalSafetyBanner(
                lang = lang,
                customText = if (!remindersAllowedByPlan) {
                    tr(lang, "Care Plan reminders are not included in your current plan. Upgrade to unlock alarms.", "आपके वर्तमान प्लान में रिमाइंडर शामिल नहीं हैं। अलार्म के लिए प्लान अपग्रेड करें।")
                } else {
                    tr(lang, "Reminders are disabled in Admin Feature Controls.", "एडमिन कंट्रोल में रिमाइंडर बंद हैं।")
                }
            )
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        addDialogDefaultDate = if (viewTab == 0) selectedDateIso else DateUtilsCompat.todayIso()
                        showAddDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).pressAnimation(PressStyle.SINK).testTag("add_reminder_button")
                ) {
                    Icon(Icons.Outlined.AddAlert, contentDescription = "Add Reminder", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "+ Add Reminder", "+ रिमाइंडर जोड़ें"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ReminderNotificationHelper.showReminderNotification(
                                context,
                                tr(lang, "Maa See Care Reminder", "Maa See Care रिमाइंडर"),
                                tr(lang, "Real background alarms are active for your upcoming reminders.", "आपके आने वाले रिमाइंडर्स के लिए बैकग्राउंड अलार्म सक्रिय हैं।")
                            )
                            notifMessage = tr(lang, "Test alarm notification displayed!", "टेस्ट अलार्म नोटिफिकेशन दिखाया गया!")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).pressAnimation(PressStyle.SINK).testTag("test_notification_button")
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = "Test Notification", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "Test Alarm", "अलार्म टेस्ट"), maxLines = 1)
                }
            }

            if (!notifMessage.isNullOrBlank()) {
                Text(notifMessage!!, style = MaterialTheme.typography.labelMedium, color = WellnessSage)
            }

            TabRow(selectedTabIndex = viewTab, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Tab(
                    selected = viewTab == 0,
                    onClick = { viewTab = 0 },
                    text = { Text(tr(lang, "Calendar View", "कैलेंडर व्यू")) },
                    modifier = Modifier.testTag("reminders_tab_calendar")
                )
                Tab(
                    selected = viewTab == 1,
                    onClick = { viewTab = 1 },
                    text = { Text(tr(lang, "All Reminders (${reminders.size})", "सभी रिमाइंडर")) },
                    modifier = Modifier.testTag("reminders_tab_list")
                )
            }

            if (viewTab == 0) {
                CareCalendarCard(
                    lang = lang,
                    year = calYear,
                    month = calMonth,
                    selectedDateIso = selectedDateIso,
                    reminders = filteredByType,
                    onPrevMonth = {
                        if (calMonth == 0) {
                            calMonth = 11
                            calYear -= 1
                        } else {
                            calMonth -= 1
                        }
                    },
                    onNextMonth = {
                        if (calMonth == 11) {
                            calMonth = 0
                            calYear += 1
                        } else {
                            calMonth += 1
                        }
                    },
                    onSelectDate = { selectedDateIso = it }
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                filterTypes.forEach { t ->
                    FilterChip(
                        selected = selectedFilter == t,
                        onClick = { selectedFilter = t },
                        label = { Text(t) }
                    )
                }
            }

            if (shownList.isEmpty()) {
                CareSectionCard(
                    title = if (viewTab == 0) {
                        tr(lang, "Schedule for ${DateUtilsCompat.formatDisplay(selectedDateIso)}", "${DateUtilsCompat.formatDisplay(selectedDateIso)} का शेड्यूल")
                    } else {
                        tr(lang, "Upcoming Schedule", "आगामी अनुसूची")
                    },
                    action = if (viewTab == 0) {
                        {
                            TextButton(onClick = {
                                addDialogDefaultDate = selectedDateIso
                                showAddDialog = true
                            }) {
                                Text(tr(lang, "+ Add for Date", "+ इस दिन जोड़ें"))
                            }
                        }
                    } else null
                ) {
                    Text(
                        tr(lang, "No reminders scheduled for this selection.", "इस चयन के लिए कोई रिमाइंडर नहीं है।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                shownList.forEach { rem ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Checkbox(
                                    checked = rem.completed,
                                    onCheckedChange = { onToggleComplete(rem.id, it) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rem.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${rem.reminderType} • ${rem.scheduleText} • ${DateUtilsCompat.formatDisplay(rem.dueDate)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!rem.completed) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.AlarmOn, contentDescription = "Alarm active", tint = WellnessSage, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                tr(lang, "Alarm scheduled", "अलार्म सेट है"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WellnessSage
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete reminder", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                            if (rem.reminderType == "MEDICINE") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp)
                                ) {
                                    Text(
                                        text = tr(lang, "Doctor-confirmed schedule", "डॉक्टर द्वारा सत्यापित दवा"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (rem.doctorConfirmed) WellnessSage else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Switch(
                                        checked = rem.doctorConfirmed,
                                        onCheckedChange = { onToggleDoctorConfirmed(rem.id, it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        MedicalSafetyBanner(lang = lang)
    }

    if (showAddDialog) {
        var rType by remember { mutableStateOf("MEDICINE") }
        var rTitle by remember { mutableStateOf("") }
        var rTime by remember { mutableStateOf("09:00 AM") }
        var rDate by remember(addDialogDefaultDate) { mutableStateOf(addDialogDefaultDate) }
        var rNotes by remember { mutableStateOf("") }
        var doctorConfirmed by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(tr(lang, "Add Care Reminder & Alarm", "नया रिमाइंडर और अलार्म")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf("MEDICINE", "WATER", "APPOINTMENT", "TEST", "VACCINATION", "FEEDING", "PROCEDURE").forEach { t ->
                            FilterChip(selected = rType == t, onClick = { rType = t }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(
                        value = rTitle,
                        onValueChange = { rTitle = it },
                        label = { Text(tr(lang, "Reminder Title", "रिमाइंडर का नाम")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rTime,
                        onValueChange = { rTime = it },
                        label = { Text(tr(lang, "Alarm Time (e.g. 09:00 AM / 08:30 PM)", "अलार्म समय (जैसे 09:00 AM)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = rDate,
                        onValueChange = { rDate = it },
                        label = tr(lang, "Due Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "reminder_due_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (rType == "MEDICINE") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = doctorConfirmed, onCheckedChange = { doctorConfirmed = it })
                            Text(
                                tr(lang, "Confirmed from my doctor's prescription", "डॉक्टर के पर्चे द्वारा सत्यापित"),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    OutlinedTextField(
                        value = rNotes,
                        onValueChange = { rNotes = it },
                        label = { Text(tr(lang, "Notes (optional)", "नोट्स")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = rTitle.isNotBlank() && DateUtilsCompat.parseIso(rDate.trim()) != null,
                    modifier = Modifier.pressAnimation(PressStyle.SINK),
                    onClick = {
                        onAddReminder(
                            CareReminder(
                                journeyType = activeJourney.code,
                                reminderType = rType,
                                title = rTitle.trim(),
                                scheduleText = rTime.trim(),
                                dueDate = rDate.trim(),
                                notes = rNotes.trim(),
                                doctorConfirmed = doctorConfirmed
                            ),
                            tr(lang, "Reminder & alarm scheduled", "रिमाइंडर और अलार्म सेट हो गया")
                        )
                        showAddDialog = false
                    }
                ) { Text(tr(lang, "Save", "सेव")) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }
}

@Composable
private fun CareCalendarCard(
    lang: AppLang,
    year: Int,
    month: Int,
    selectedDateIso: String,
    reminders: List<CareReminder>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val monthCal = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val monthLabel = remember(year, month) {
        SimpleDateFormat("MMMM yyyy", Locale.US).format(monthCal.time)
    }
    val firstDayOffset = (monthCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val remindersByDate = remember(reminders) { reminders.groupBy { it.dueDate } }

    CareSectionCard(
        title = monthLabel,
        icon = Icons.Outlined.CalendarMonth,
        action = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.testTag("calendar_prev_month")) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                }
                IconButton(onClick = onNextMonth, modifier = Modifier.testTag("calendar_next_month")) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                }
            }
        }
    ) {
        val dayHeaders = when (lang) {
            AppLang.HI -> listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि")
            AppLang.MR -> listOf("रवि", "सोम", "मंगळ", "बुध", "गुरू", "शुक्र", "शनि")
            AppLang.BN -> listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি")
            AppLang.TA -> listOf("ஞாயி", "திங்", "செவ்", "புத", "வியா", "வெள்", "சனி")
            else -> listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { h ->
                Text(
                    text = h,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        val totalCells = firstDayOffset + daysInMonth
        val weeks = (totalCells + 6) / 7
        for (week in 0 until weeks) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                for (dow in 0..6) {
                    val cellIdx = week * 7 + dow
                    val dayNum = cellIdx - firstDayOffset + 1
                    if (dayNum < 1 || dayNum > daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).height(42.dp))
                    } else {
                        val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                        val dayReminders = remindersByDate[iso].orEmpty()
                        val hasPending = dayReminders.any { !it.completed }
                        val hasAny = dayReminders.isNotEmpty()
                        val isSelected = iso == selectedDateIso

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isSelected -> BrandIndigo
                                        hasPending -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onSelectDate(iso) }
                                .testTag("calendar_day_$iso")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                if (hasAny) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else if (hasPending) BrandRose else WellnessSage)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    lang: AppLang,
    userProfile: UserProfile,
    activeJourney: JourneyType,
    currentJourneyProfile: JourneyProfile?,
    reports: List<MedicalReport>,
    logs: List<DailyLog>,
    reminders: List<CareReminder>,
    expenses: List<TreatmentExpense>,
    accessLogs: List<AccessLog> = emptyList(),
    featureControls: AdminFeatureControls,
    paymentConfig: PaymentGatewayConfig = PaymentGatewayConfig(),
    remoteSecurityStatus: RemoteSecurityStatus = RemoteSecurityStatus(),
    onLangChange: (AppLang) -> Unit,
    onUpdateUserFields: (Map<String, Any>, String) -> Unit,
    onUpdateJourneyProfile: (JourneyType, JourneyProfile, String) -> Unit,
    onSwitchJourney: (JourneyType) -> Unit,
    onUpdateFeatureControls: (AdminFeatureControls) -> Unit,
    onLogAccess: (String, String, String) -> Unit,
    onOpenAdminAiDashboard: () -> Unit = {},
    onOpenMembershipPayment: () -> Unit = {},
    familyCircleSummary: String = "",
    onOpenFamilyCircle: () -> Unit = {},
    onJoinFamilyWithCode: (String, String) -> Unit = { _, _ -> },
    onDeleteAllPrivacyData: () -> Unit = {},
    onExportPortableJson: () -> Unit = {},
    isDeletingAccount: Boolean = false,
    onDeleteEntireAccount: (CredentialManager) -> Unit = {},
    planAccess: PlanAccessSpec = PlanAccessSpec(),
    plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog(),
    nowMs: Long = System.currentTimeMillis(),
    adminStaffSignedIn: Boolean = false,
    adminStaffRoleLabel: String = "",
    onSignOutAdminStaff: () -> Unit = {},
    referEarnStatus: com.example.data.repository.ReferEarnStatus? = null,
    referEarnBusy: Boolean = false,
    onRefreshReferEarn: () -> Unit = {},
    celebrationMemories: List<com.example.core.CelebrationMemory> = emptyList(),
    onReplayCelebration: (com.example.core.MilestoneCelebrationEvent) -> Unit = {},
    onStatusMessage: (String) -> Unit,
    focusSection: String = "",
    section: String = "SETTINGS",
    remoteApkStatus: com.example.data.repository.RemoteApkStatus? = null
) {
    val context = LocalContext.current
    val settingsScrollState = rememberScrollState()
    val sectionOffsets = remember { mutableStateMapOf<String, Int>() }
    var settingsRootY by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(focusSection) {
        if (focusSection.isNotBlank()) {
            kotlinx.coroutines.delay(150)
            settingsScrollState.animateScrollTo(sectionOffsets[focusSection] ?: 0)
        }
    }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val profilePhotoPath = rememberProfilePhotoPath()
    val profileStore = remember(context) { FeaturePreferencesStore(context) }
    val profilePhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = saveProfilePhoto(context, uri)
                if (saved != null) {
                    profileStore.saveProfilePhoto(saved)
                    onStatusMessage(tr(lang, "Profile photo updated", "प्रोफाइल फोटो अपडेट हो गई", "Profile photo update ho gayi"))
                } else {
                    onStatusMessage(tr(lang, "Could not save photo", "फोटो सेव नहीं हो सकी", "Photo save nahi ho saki"))
                }
            }
        }
    }

    var showJourneySwitchDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showDataDeleteDialog by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var policyDialogInitialTab by remember { mutableStateOf(PolicyDocumentTab.PRIVACY_POLICY) }
    var showPermanentDeleteDialog by remember { mutableStateOf(false) }
    var showGrievanceDialog by remember { mutableStateOf(false) }
    var showAuditLogDialog by remember { mutableStateOf(false) }
    var showJoinFamilyDialog by remember { mutableStateOf(false) }
    var joinFamilyCodeInput by remember { mutableStateOf("") }
    var joinFamilyNameInput by remember { mutableStateOf(userProfile.fullName) }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(settingsScrollState)
            .onGloballyPositioned { settingsRootY = it.positionInRoot().y }
            .padding(16.dp)
    ) {
        val accountIdDisplay = userProfile.accountId.ifBlank { "MSC2700001" }
        val expiryLabel = remember(userProfile, plans) { userProfile.formattedExpiryDateTime(plans) }
        val remainingDays = remember(userProfile, plans, nowMs) { userProfile.remainingPlanDays(plans, nowMs) }
        val isExpiredNow = remember(userProfile, plans, nowMs) { userProfile.isMembershipExpired(plans, nowMs) }
        val headerBadge = when {
            userProfile.membershipTier.equals("ACTIVE", true) && isExpiredNow ->
                tr(lang, "Plan Expired • Renew", "प्लान समाप्त • रिन्यू करें")
            userProfile.membershipTier.equals("ACTIVE", true) && remainingDays != null ->
                tr(lang, "ACTIVE • ${remainingDays.coerceAtLeast(0)}d left", "सक्रिय • ${remainingDays.coerceAtLeast(0)} दिन शेष")
            else -> tr(lang, "Membership: ${userProfile.membershipTier}", "सदस्यता: ${userProfile.membershipTier}")
        }
        BrandGradientHeader(
    title = when (section) {
        "REVIEWS" -> tr(lang, "Reviews and feedback", "रिव्यू और फ़ीडबैक")
        "PRIVACY" -> tr(lang, "Privacy, DPDP and consents", "गोपनीयता, DPDP और सहमति")
        "MEMBERSHIP" -> tr(lang, "Membership and plans", "सदस्यता और प्लान")
        "FAMILY" -> tr(lang, "Family care circle", "फैमिली केयर सर्कल")
        else -> tr(lang, "Settings, Voice & Privacy", "सेटिंग्स, वॉयस और गोपनीयता")
    },
            subtitle = "${userProfile.fullName} • $accountIdDisplay • ${userProfile.email}",
            badgeText = headerBadge
        )

        if (section == "SETTINGS") {
        CareSectionCard(
            title = tr(lang, "Profile & Language", "प्रोफाइल और भाषा", "Profile & Language", "प्रोफाइल आणि भाषा", "প্রোফাইল ও ভাষা", "சுயவிவரம் & மொழி"),
            icon = Icons.Outlined.Person,
            collapsible = true,
            action = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            profilePhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("settings_change_photo_btn").pressAnimation(PressStyle.BOUNCE)
                    ) {
                        Text(tr(lang, "Change photo", "फोटो बदलें", "Change photo"))
                    }
                    TextButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.testTag("settings_edit_profile_btn").pressAnimation(PressStyle.SCALE)
                    ) {
                        Text(tr(lang, "Edit", "बदलें", "Edit", "बदला", "সম্পাদনা", "திருத்து"))
                    }
                }
            }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().testTag("settings_profile_avatar_row")
            ) {
                ProfileAvatar(name = userProfile.fullName.ifBlank { "Maa See Care" }, size = 56.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = userProfile.fullName.ifBlank { "Maa See Care" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = if (profilePhotoPath.isNotBlank()) {
                            tr(lang, "Profile photo set", "प्रोफाइल फोटो सेट है", "Profile photo set hai")
                        } else {
                            tr(lang, "Add your profile photo", "अपनी प्रोफाइल फोटो जोड़ें", "Apni profile photo add karo")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(tr(lang, "App Language (Real UI, Baby Voice & Reports)", "ऐप की भाषा (ऐप, बेबी वॉयस व रिपोर्ट)", "App Language (UI, Baby Voice & Reports)"), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            LanguageTogglePill(currentLang = lang, onToggle = onLangChange)
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr(lang, "Unique Account ID: $accountIdDisplay", "यूनिक खाता ID: $accountIdDisplay"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (userProfile.spouseName.isNotBlank()) {
                Text(
                    text = tr(lang, "Husband / Spouse: ${userProfile.spouseName}", "पति का नाम: ${userProfile.spouseName}"),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text("Mobile: ${userProfile.mobileNumber.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
            Text("Emergency Contact: ${userProfile.emergencyContact.ifBlank { "Not set" }}", style = MaterialTheme.typography.bodySmall)
        }
        }

        if (section == "SETTINGS") {
        CareSectionCard(
            title = tr(lang, "Active Healthcare Journey", "वर्तमान स्वास्थ्य यात्रा"),
            icon = Icons.Outlined.SwapHoriz,
            collapsible = true,
        ) {
            Text(
                text = tr(
                    lang,
                    "Current: ${activeJourney.label(lang)}. Switching preserves all prior history safely.",
                    "वर्तमान: ${activeJourney.label(lang)}। बदलने पर भी आपका पिछला सारा रिकॉर्ड सुरक्षित रहता है।"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showJourneySwitchDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_switch_journey_btn")
            ) {
                Text(tr(lang, "Switch Healthcare Journey", "स्वास्थ्य यात्रा बदलें"))
            }
        }
        }

        if (section == "PRIVACY") {
        CareSectionCard(
            title = tr(lang, "Consent & Data Sharing (DPDP §6)", "सहमति और डेटा साझा नियंत्रण (DPDP धारा 6)"),
            icon = Icons.Outlined.PrivacyTip,
            collapsible = true,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    tr(lang, "AI Voice & Long-Term Memory Consent", "AI वॉयस व मेमोरी सहमति"),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = userProfile.aiVoiceConsent,
                    onCheckedChange = { allowed ->
                        onUpdateUserFields(
                            mapOf("aiVoiceConsent" to allowed),
                            tr(
                                lang,
                                if (allowed) "AI memory consent enabled" else "AI memory consent withdrawn",
                                if (allowed) "AI मेमोरी सहमति चालू हुई" else "AI मेमोरी सहमति वापस ली गई"
                            )
                        )
                        onLogAccess("PATIENT", if (allowed) "Granted AI memory consent" else "Withdrew AI memory consent", activeJourney.code)
                    }
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr(lang, "Partner Record Sharing Consent", "पार्टनर रिकॉर्ड साझा करने की अनुमति"), modifier = Modifier.weight(1f))
                Switch(
                    checked = userProfile.partnerSharingConsent,
                    onCheckedChange = { allowed ->
                        onUpdateUserFields(
                            mapOf("partnerSharingConsent" to allowed),
                            tr(lang, "Sharing preference updated", "साझा करने की सहमति अपडेट हुई")
                        )
                        onLogAccess("PATIENT", if (allowed) "Enabled partner sharing" else "Revoked partner sharing", activeJourney.code)
                    }
                )
            }
            if (currentJourneyProfile != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr(lang, "Caregiver Read Access", "केयरगिवर को देखने की अनुमति"), modifier = Modifier.weight(1f))
                    Switch(
                        checked = currentJourneyProfile.caregiverSharingEnabled,
                        onCheckedChange = { allowed ->
                            onUpdateJourneyProfile(
                                activeJourney,
                                currentJourneyProfile.copy(caregiverSharingEnabled = allowed),
                                tr(lang, "Caregiver permission updated", "केयरगिवर अनुमति अपडेट हुई")
                            )
                            onLogAccess("PATIENT", if (allowed) "Enabled caregiver read access" else "Revoked caregiver access", activeJourney.code)
                        }
                    )
                }
            }
        }
        }

        if (section == "PRIVACY") {
        CareSectionCard(
            title = tr(lang, "Live Clinic Controls & Staff Portal", "लाइव क्लिनिक कंट्रोल व स्टाफ पोर्टल"),
            icon = Icons.Outlined.AdminPanelSettings,
            collapsible = true,
        ) {
            val statusFlag = { label: String, on: Boolean ->
                "${if (on) "ON" else "OFF"} • $label"
            }
            Text(
                text = listOf(
                    statusFlag(tr(lang, "AI Voice", "AI वॉइस"), featureControls.aiVoiceEnabled),
                    statusFlag(tr(lang, "Report OCR", "रिपोर्ट OCR"), featureControls.ocrReportsEnabled),
                    statusFlag(tr(lang, "Reminders", "रिमाइंडर"), featureControls.remindersEnabled),
                    statusFlag(tr(lang, "Family Share", "फ़ैमिली शेयर"), featureControls.partnerSharingEnabled),
                    statusFlag(tr(lang, "Cry Guide", "क्राई गाइड"), featureControls.cryObservationPreviewEnabled)
                ).joinToString("\n"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (adminStaffSignedIn && adminStaffRoleLabel.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(lang, "Staff signed in: $adminStaffRoleLabel", "स्टाफ लॉग इन सक्रिय: $adminStaffRoleLabel"),
                    style = MaterialTheme.typography.labelMedium,
                    color = WellnessSage,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpenAdminAiDashboard,
                colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_admin_ai_dashboard_btn")
            ) {
                Icon(Icons.Outlined.AdminPanelSettings, contentDescription = "Staff Admin Portal", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (adminStaffSignedIn) {
                        tr(lang, "Open Staff & AI Control Dashboard", "स्टाफ व AI कंट्रोल डैशबोर्ड खोलें")
                    } else {
                        tr(lang, "Clinic Admin / Staff Sign In", "क्लिनिक एडमिन / स्टाफ लॉग इन")
                    }
                )
            }
            if (adminStaffSignedIn) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onSignOutAdminStaff,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_staff_signout_btn")
                ) {
                    Text(tr(lang, "Lock / Sign Out Staff Access", "स्टाफ एक्सेस लॉक करें"))
                }
            }
        }
        }

        if (section == "MEMBERSHIP") {
        CareSectionCard(
            title = tr(lang, "Membership & Payments (Youpi PG / Razorpay / Cashfree / MobiKwik)", "सदस्यता व पेमेंट (Youpi PG / Razorpay / Cashfree / MobiKwik)"),
            icon = Icons.Outlined.Payment,
            collapsible = true,
        ) {
            val activeGatewaysLabel = paymentConfig.enabledGateways.joinToString(" • ") { it.code }
            Text(
                text = tr(
                    lang,
                    "Tier: ${userProfile.membershipTier} • Active Plan: ${userProfile.activePlanId.ifBlank { "None" }} • Unlocked Sections: ${userProfile.unlockedJourneys.ifBlank { "None" }}. Gateways: $activeGatewaysLabel.",
                    "स्तर: ${userProfile.membershipTier} • प्लान: ${userProfile.activePlanId.ifBlank { "कोई नहीं" }} • सक्रिय सेक्शन: ${userProfile.unlockedJourneys.ifBlank { "कोई नहीं" }}।"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            if (userProfile.membershipTier.equals("ACTIVE", true) && expiryLabel.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isExpiredNow) MaterialTheme.colorScheme.errorContainer else WellnessSage.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().testTag("settings_plan_expiry_banner")
                ) {
                    Text(
                        text = if (isExpiredNow) {
                            tr(
                                lang,
                                "Expired on: $expiryLabel — Auto-locked until renewed.",
                                "समाप्त हुआ: $expiryLabel — रिन्यू होने तक ऑटो-लॉक।"
                            )
                        } else {
                            tr(
                                lang,
                                "Auto-Expires: $expiryLabel (${(remainingDays ?: 0).coerceAtLeast(0)} days remaining)",
                                "ऑटो-समाप्ति तिथि व समय: $expiryLabel (${(remainingDays ?: 0).coerceAtLeast(0)} दिन शेष)"
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isExpiredNow) MaterialTheme.colorScheme.error else WellnessSage,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpenMembershipPayment,
                colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_open_payment_btn")
            ) {
                Icon(Icons.Outlined.Payment, contentDescription = "Upgrade Membership", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    tr(
                        lang,
                        if (userProfile.membershipTier.equals("ACTIVE", true)) "Manage / Renew Membership Plan"
                        else "Upgrade to Plus Membership (Pay Now)",
                        if (userProfile.membershipTier.equals("ACTIVE", true)) "सदस्यता प्लान देखें / रिन्यू करें"
                        else "प्लस सदस्यता लें (Pay Now)"
                    )
                )
            }
        }
        }
if (section == "MEMBERSHIP") {

        com.example.ui.components.ReferEarnWalletCard(
            lang = lang,
            status = referEarnStatus,
            busy = referEarnBusy,
            onRefresh = onRefreshReferEarn,
            onOpenMembership = onOpenMembershipPayment,
            onStatusMessage = onStatusMessage,
            fallbackAccountId = accountIdDisplay
        )

        if (section == "REVIEWS") {
        Box(modifier = Modifier.onGloballyPositioned { sectionOffsets["reviews"] = (it.positionInRoot().y - settingsRootY).toInt().coerceAtLeast(0) }) {
            com.example.ui.components.ClientReviewFeedbackCard(
                lang = lang,
                defaultName = userProfile.fullName,
                activeJourney = activeJourney,
                workerBaseUrl = paymentConfig.cloudflareWorkerUrl,
                onStatusMessage = onStatusMessage
            )
        }
        }

        if (section == "SETTINGS") {
        CareSectionCard(
            title = tr(lang, "Celebration scrapbook", "यादों का स्क्रैपबुक", "Celebration scrapbook"),
            icon = Icons.Outlined.Star,
            collapsible = true
        ) {
        com.example.ui.components.CelebrationScrapbookCard(
            lang = lang,
            memories = celebrationMemories,
            mamaName = userProfile.fullName,
            babyNickname = userProfile.babyNickname,
            onReplayMemory = onReplayCelebration,
            onStatusMessage = onStatusMessage
        )
        }
        }

        if (section == "FAMILY") {
        CareSectionCard(
            title = tr(lang, "Family Care Circle (Husband + 2 Family Members)", "फ़ैमिली केयर सर्कल (पति + 2 परिवार सदस्य)"),
            icon = Icons.Outlined.SupervisorAccount,
            collapsible = true,
        ) {
            if (!featureControls.partnerSharingEnabled) {
                Text(
                    text = tr(
                        lang,
                        "Family & partner sharing is currently paused by Clinic Admin Feature Controls.",
                        "क्लिनिक एडमिन कंट्रोल द्वारा फ़ैमिली शेयरिंग अभी रोकी गई है।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    text = familyCircleSummary.ifBlank {
                        tr(
                            lang,
                            "Share reminders, contractions, IVF triggers, and reports safely with ₹499 (1 Share: Husband) or ₹799 (3 Shares: Husband + 2 Family).",
                            "दवाइयां, कॉन्ट्रैक्शन, IVF ट्रिगर और रिपोर्ट ₹499 (1 शेयर: पति) या ₹799 (3 शेयर: पति + 2 परिवार) प्लान से सुरक्षित शेयर करें।"
                        )
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onOpenFamilyCircle,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_open_family_circle_btn")
                ) {
                    Icon(Icons.Outlined.SupervisorAccount, contentDescription = "Open Family Care Circle", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(lang, "Manage Husband & Family Sharing", "पति व परिवार शेयरिंग खोलें"))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        joinFamilyNameInput = userProfile.fullName
                        showJoinFamilyDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_join_family_invite_btn")
                ) {
                    Icon(Icons.Outlined.SupervisorAccount, contentDescription = "Join Family Circle with Invite Code", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(lang, "Husband / Family? Join with Invite Code", "पति / परिवार सदस्य? इनवाइट कोड से जुड़ें"))
                }
            }
        }
        }
        }

        if (showJoinFamilyDialog) {
            AlertDialog(
                onDismissRequest = { showJoinFamilyDialog = false },
                title = {
                    Text(tr(lang, "Join Family Care Circle", "फ़ैमिली केयर सर्कल से जुड़ें"))
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = tr(
                                lang,
                                "Enter the invite code shared by your wife / family member (e.g. MSC-FAM-123456 or 123456) to link your account to Companion Mode.",
                                "अपनी पत्नी या परिवार सदस्य द्वारा भेजा गया इनवाइट कोड (जैसे MSC-FAM-123456 या 123456) दर्ज करें और Companion Mode से जुड़ें।"
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = joinFamilyCodeInput,
                            onValueChange = { raw ->
                                joinFamilyCodeInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(18)
                            },
                            label = { Text(tr(lang, "Family Invite Code *", "फ़ैमिली इनवाइट कोड *")) },
                            placeholder = { Text("MSC-FAM-123456") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_family_invite_code_input")
                        )
                        OutlinedTextField(
                            value = joinFamilyNameInput,
                            onValueChange = { joinFamilyNameInput = it.take(60) },
                            label = { Text(tr(lang, "Your Name (e.g. Rohan / Maa)", "आपका नाम (जैसे रोहन / माँ)")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("settings_family_member_name_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = joinFamilyCodeInput.trim().length >= 6,
                        onClick = {
                            val raw = joinFamilyCodeInput.trim().uppercase()
                            val normalized = if (raw.matches(Regex("^\\d{6}$"))) "MSC-FAM-$raw" else raw
                            onJoinFamilyWithCode(normalized, joinFamilyNameInput.trim())
                            joinFamilyCodeInput = ""
                            showJoinFamilyDialog = false
                        },
                        modifier = Modifier.pressAnimation(PressStyle.SINK).testTag("settings_family_invite_submit_btn")
                    ) {
                        Text(tr(lang, "Join Circle", "सर्कल से जुड़ें"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showJoinFamilyDialog = false }) {
                        Text(tr(lang, "Cancel", "रद्द"))
                    }
                }
            )
        }

        if (section == "SETTINGS") {
        CareSectionCard(
            title = tr(lang, "Cloudflare Cyber-Shield & APK Security", "Cloudflare साइबर-शील्ड व APK सुरक्षा"),
            icon = Icons.Outlined.VerifiedUser,
            collapsible = true,
        ) {
            val runtimeIntegrity = remember(context) { AppSecurityShield.inspectRuntimeIntegrity(context) }
            val wafLabel = when (remoteSecurityStatus.wafMode.uppercase()) {
                "BLOCK" -> tr(lang, "Active (Block Attacks)", "सक्रिय (हमले ब्लॉक)")
                "MONITOR" -> tr(lang, "Monitor Only", "निगरानी मोड")
                else -> remoteSecurityStatus.wafMode
            }
            val integrityLabel = if (remoteSecurityStatus.enforceApkIntegrity) {
                tr(lang, "Strict Anti-Replay Enforced", "सख्त एंटी-रीप्ले लागू")
            } else {
                tr(lang, "SHA-256 Signed Requests Ready", "SHA-256 साइंड रिक्वेस्ट सक्रिय")
            }
            Text(
                text = tr(
                    lang,
                    "• HTTPS-Only Network: ${if (runtimeIntegrity.httpsEnforced) "Enforced (Cleartext Blocked)" else "Default"}\n" +
                        "• Anti-Replay Signing: SHA-256 Request Digest + Nonce Active\n" +
                        "• Cloudflare Edge WAF: $wafLabel\n" +
                        "• APK Integrity Gate: $integrityLabel\n" +
                        "• Runtime Tamper Check: ${if (runtimeIntegrity.debuggerAttached) "Debugger Detected" else "Clean Environment"}\n" +
                        "• Signing Cert: ${runtimeIntegrity.apkSigningCertSha256.take(29)}...",
                    "• HTTPS सुरक्षा: ${if (runtimeIntegrity.httpsEnforced) "लागू (HTTP ब्लॉक)" else "सामान्य"}\n" +
                        "• एंटी-रीप्ले सुरक्षा: SHA-256 रिक्वेस्ट सिग्नेचर + नॉनस सक्रिय\n" +
                        "• Cloudflare Edge WAF: $wafLabel\n" +
                        "• APK अखंडता: $integrityLabel\n" +
                        "• रनटाइम जांच: ${if (runtimeIntegrity.debuggerAttached) "डीबगर सक्रिय" else "सुरक्षित वातावरण"}"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            if (userProfile.referralCode.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        lang,
                        "Linked Doctor / Clinic Referral: ${userProfile.referralCode}",
                        "लिंक्ड डॉक्टर रेफरल कोड: ${userProfile.referralCode}"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = WellnessSage,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        }

        if (section == "SETTINGS") {
        CareSectionCard(
            title = tr(lang, "App version & update", "ऐप वर्ज़न और अपडेट", "App version & update"),
            icon = Icons.Outlined.Download,
            collapsible = true,
        ) {
            val currentVersion = com.example.BuildConfig.VERSION_NAME
            val latestVersion = remoteApkStatus?.latestVersionName?.takeIf { it.isNotBlank() } ?: currentVersion
            val downloadUrl = remoteApkStatus?.apkDownloadUrl?.trim().orEmpty()
            val isUpdateAvailable = latestVersion != currentVersion && downloadUrl.isNotBlank()
            Text(
                text = tr(lang, "Current version: $currentVersion", "वर्तमान वर्ज़न: $currentVersion", "Current version: $currentVersion"),
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = tr(lang, "Latest version: $latestVersion", "नवीनतम वर्ज़न: $latestVersion", "Latest version: $latestVersion"),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (isUpdateAvailable) {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(downloadUrl)))
                        }
                    } else {
                        onStatusMessage(tr(lang, "You are on the latest version.", "आप नवीनतम वर्ज़न पर हैं।", "Aap latest version par hain."))
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("version_update_btn")
            ) {
                Text(
                    text = if (isUpdateAvailable) {
                        tr(lang, "Update to $latestVersion", "$latestVersion पर अपडेट करें", "Update to $latestVersion")
                    } else {
                        tr(lang, "Version update", "वर्ज़न अपडेट", "Version update")
                    }
                )
            }
        }
        }

        Box(modifier = Modifier.onGloballyPositioned { sectionOffsets["privacy"] = (it.positionInRoot().y - settingsRootY).toInt().coerceAtLeast(0) }) {
        if (section == "PRIVACY") {
        CareSectionCard(
            title = tr(lang, "Privacy Policy, Terms & DPDP 2023/2027 Rights", "गोपनीयता नीति, नियम व DPDP (2023/2027) अधिकार"),
            icon = Icons.Outlined.Gavel,
            collapsible = true,
        ) {
            Text(
                text = tr(
                    lang,
                    "Full control under India DPDP Act 2023 & DPDP Rules (May 2027 enforcement): read policies, export JSON (§11), inspect audit logs (Rule 6), submit a 90-day grievance (Rule 14), or permanently erase your account (§12).",
                    "DPDP Act 2023 और DPDP Rules (मई 2027 अनुपालन) के तहत पूरा नियंत्रण: नीति पढ़ें, JSON एक्सपोर्ट (§11), ऑडिट लॉग देखें (Rule 6), 90-दिन शिकायत दर्ज करें (Rule 14), या खाता स्थायी डिलीट करें (§12)।"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    policyDialogInitialTab = PolicyDocumentTab.PRIVACY_POLICY
                    showPolicyDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_view_policy_btn")
            ) {
                Icon(Icons.Outlined.PrivacyTip, contentDescription = "Read Policy", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "Read Privacy Policy, DPDP Rules (2027) & Medical Terms", "गोपनीयता नीति, DPDP नियम (2027) व सुरक्षा पढ़ें"))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showAuditLogDialog = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_audit_log_btn")
            ) {
                Icon(Icons.Outlined.History, contentDescription = "Access Audit Log", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "View Access & Consent Audit Log (Rule 6 • ${accessLogs.size})", "एक्सेस व सहमति ऑडिट लॉग देखें (Rule 6 • ${accessLogs.size})"))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onExportPortableJson,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_export_json_btn")
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = "Export JSON", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "Export JSON (§11)", "JSON एक्सपोर्ट"), maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showGrievanceDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_grievance_btn")
                ) {
                    Icon(Icons.Outlined.ReportProblem, contentDescription = "Log Grievance", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "Grievance (§13)", "शिकायत दर्ज"), maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (!planAccess.doctorPdfExport) {
                            onStatusMessage(
                                tr(lang, "Doctor PDF export requires a plan with Doctor PDF access.", "डॉक्टर PDF के लिए प्लान अपग्रेड करें।")
                            )
                            onOpenMembershipPayment()
                        } else {
                            val res = DoctorSummaryPdfExporter.exportAndSharePdf(
                                context = context,
                                userProfile = userProfile,
                                journeyProfile = currentJourneyProfile,
                                reports = reports,
                                logs = logs,
                                reminders = reminders,
                                expenses = expenses
                            )
                            if (res.isFailure) {
                                onStatusMessage(tr(lang, "Could not generate PDF", "PDF तैयार नहीं हो सका"))
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (planAccess.doctorPdfExport) WellnessSage else BrandRose
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_pdf_export_btn")
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Doctor PDF", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (planAccess.doctorPdfExport) tr(lang, "Doctor PDF", "डॉक्टर PDF")
                        else tr(lang, "PDF (Upgrade)", "PDF (अपग्रेड)"),
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = { showDataDeleteDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_data_delete_btn")
                ) {
                    Text(tr(lang, "Erase AI Chat", "AI चैट मिटाएं"), maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showPermanentDeleteDialog = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).pressAnimation(PressStyle.SINK).testTag("settings_permanent_account_delete_btn")
            ) {
                Icon(
                    Icons.Outlined.DeleteForever,
                    contentDescription = "Delete account permanently",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    tr(lang, "Delete Account & All Health Data Permanently (§12)", "पूरा खाता व सारा स्वास्थ्य डेटा स्थायी डिलीट करें (§12)"),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        }
        }

        if (section == "SETTINGS") {
        Button(
            onClick = { signOut(credentialManager, scope) },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).pressAnimation(PressStyle.SINK).testTag("settings_signout_btn")
        ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign Out", tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text(tr(lang, "Sign Out", "लॉग आउट करें"), color = Color.White)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Verified, contentDescription = "Verified privacy", tint = WellnessSage, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                tr(lang, "All journeys share one secure UID; switching never deletes prior records.", "सभी यात्राएं एक सुरक्षित खाते में रहती हैं।"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showJourneySwitchDialog) {
        AlertDialog(
            onDismissRequest = { showJourneySwitchDialog = false },
            title = { Text(tr(lang, "Switch Healthcare Journey", "स्वास्थ्य यात्रा बदलें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr(lang, "Choose your current care journey. All previous history will remain safely archived.", "अपनी वर्तमान यात्रा चुनें। आपका पुराना सारा इतिहास सुरक्षित रहेगा।"),
                        style = MaterialTheme.typography.bodySmall
                    )
                    JourneyType.entries.forEach { journey ->
                        OutlinedButton(
                            onClick = {
                                showJourneySwitchDialog = false
                                onSwitchJourney(journey)
                            },
                            modifier = Modifier.fillMaxWidth().testTag("switch_to_${journey.code.lowercase()}")
                        ) {
                            Text(journey.label(lang))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showJourneySwitchDialog = false }) {
                    Text(tr(lang, "Close", "बंद करें"))
                }
            }
        )
    }

    if (showEditProfileDialog) {
        var editName by remember { mutableStateOf(userProfile.fullName) }
        var editSpouse by remember { mutableStateOf(userProfile.spouseName) }
        var editMobile by remember { mutableStateOf(userProfile.mobileNumber) }
        var editEmergency by remember { mutableStateOf(userProfile.emergencyContact) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text(tr(lang, "Edit Personal Details", "व्यक्तिगत विवरण बदलें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it.take(100) },
                        isError = editName.isBlank(),
                        label = { Text(tr(lang, "Full Name", "पूरा नाम")) }
                    )
                    OutlinedTextField(value = editSpouse, onValueChange = { editSpouse = it.take(100) }, label = { Text(tr(lang, "Spouse / Partner", "पति / पार्टनर")) })
                    OutlinedTextField(value = editMobile, onValueChange = { editMobile = it.take(20) }, label = { Text(tr(lang, "Mobile Number", "मोबाइल नंबर")) })
                    OutlinedTextField(value = editEmergency, onValueChange = { editEmergency = it.take(100) }, label = { Text(tr(lang, "Emergency Contact", "आपातकालीन संपर्क")) })
                }
            },
            confirmButton = {
                Button(
                    enabled = editName.isNotBlank(),
                    onClick = {
                        onUpdateUserFields(
                            mapOf(
                                "fullName" to editName.trim().take(100),
                                "spouseName" to editSpouse.trim().take(100),
                                "mobileNumber" to editMobile.trim().take(20),
                                "emergencyContact" to editEmergency.trim().take(100)
                            ),
                            tr(lang, "Profile updated", "प्रोफाइल अपडेट हो गई")
                        )
                        showEditProfileDialog = false
                    }
                ) { Text(tr(lang, "Save", "सेव")) }
            },
            dismissButton = { TextButton(onClick = { showEditProfileDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) } }
        )
    }

    if (showDataDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDataDeleteDialog = false },
            title = { Text(tr(lang, "Erase AI Chat History & Memory", "AI चैट और मेमोरी डिलीट करें")) },
            text = {
                Text(
                    tr(
                        lang,
                        "This erases all AI conversation history, consented memories, and your offline encrypted AI cache while keeping your medical reports, daily logs, and account intact.",
                        "यह केवल आपकी AI चैट हिस्ट्री, मेमोरी और ऑफ़लाइन AI कैश को मिटाएगा—आपकी मेडिकल रिपोर्ट्स, दैनिक लॉग और खाता सुरक्षित रहेंगे।"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAllPrivacyData()
                        showDataDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.pressAnimation(PressStyle.SINK).testTag("settings_erase_ai_history_btn")
                ) {
                    Text(tr(lang, "Erase AI History", "AI हिस्ट्री डिलीट करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDataDeleteDialog = false }) {
                    Text(tr(lang, "Cancel", "रद्द करें"))
                }
            }
        )
    }

    if (showPolicyDialog) {
        PrivacyPolicyAndDpdpDialog(
            lang = lang,
            initialTab = policyDialogInitialTab,
            onDismiss = { showPolicyDialog = false }
        )
    }

    if (showGrievanceDialog) {
        DpdpGrievanceDialog(
            lang = lang,
            onDismiss = { showGrievanceDialog = false },
            onSubmitGrievance = { category, summary ->
                onLogAccess("PATIENT", "DPDP §13 [$category]: $summary".take(145), activeJourney.code)
                onStatusMessage(
                    tr(
                        lang,
                        "DPDP §13 request recorded in your audit log.",
                        "DPDP धारा 13 अनुरोध आपके ऑडिट लॉग में दर्ज हो गया।"
                    )
                )
            }
        )
    }

    if (showAuditLogDialog) {
        DpdpAccessAuditLogDialog(
            lang = lang,
            accessLogs = accessLogs,
            onDismiss = { showAuditLogDialog = false }
        )
    }

    if (showPermanentDeleteDialog) {
        PermanentAccountDeleteDialog(
            lang = lang,
            userEmail = userProfile.email,
            isDeleting = isDeletingAccount,
            onDismiss = { showPermanentDeleteDialog = false },
            onConfirmDelete = {
                onDeleteEntireAccount(credentialManager)
            }
        )
    }
}
}
