package com.example.ui.screens

import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.DoctorSummaryPdfExporter
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PregnancyCatalog
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.example.ui.components.AlexaBabyVoiceOrb
import com.example.ui.components.CareSectionCard
import com.example.ui.components.CycleArchiveComparisonCard
import com.example.ui.components.DoctorVisitChecklistAndCalmBreathingCard
import com.example.ui.components.EditIvfProfileDialog
import com.example.ui.components.EggToEmbryoFunnelCryoCard
import com.example.ui.components.ExpenseBreakdownChartCard
import com.example.ui.components.FollicleAndBetaHcgTrackerCard
import com.example.ui.components.InjectionSiteRotationCard
import com.example.ui.components.InteractiveTreatmentCalendarCard
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.IvfDailyCheckInCard
import com.example.ui.components.IvfDietAndHydrationPlanCard
import com.example.ui.components.IvfHomeReportAndTtsCard
import com.example.ui.components.IvfMedicationInjectionAndOhssCard
import com.example.ui.components.IvfPartnerAndQuickAlarmCard
import com.example.ui.components.IvfQuickAlarmDialog
import com.example.ui.components.IvfTreatmentProgressHeroCard
import com.example.ui.components.JourneyAssistantStatusBanner
import com.example.ui.components.LogTreatmentMetricDialog
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.components.MedicationStockRefillCard
import com.example.ui.components.OhssDailyWatchCard
import com.example.ui.components.PreProcedurePrepChecklistCard
import com.example.ui.components.TriggerAndBetaHcgCountdownCard
import com.example.ui.components.TwwPrivacyAndCompassionateSupportCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.RoyalPurpleAccent
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SoftLavenderBg
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WellnessSage
import java.util.Locale

private enum class IvfHomeSection {
    ALL, TIMELINE_SCANS, MEDS_DIET, EXPENSES_REPORTS
}

@Composable
fun IvfTreatmentDashboardScreen(
    lang: AppLang,
    ivfProfile: JourneyProfile?,
    expenses: List<TreatmentExpense>,
    onOpenAiVoice: () -> Unit,
    onOpenReports: () -> Unit,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onAddExpense: (TreatmentExpense, String) -> Unit,
    onTransitionJourney: (JourneyType, JourneyProfile) -> Unit,
    userProfile: UserProfile = UserProfile(),
    reports: List<MedicalReport> = emptyList(),
    logs: List<DailyLog> = emptyList(),
    reminders: List<CareReminder> = emptyList(),
    onLaunchReportCameraFromHome: () -> Unit = onOpenReports,
    onAddReminder: (CareReminder, String) -> Unit = { _, _ -> },
    onUpsertLog: (String, DailyLog, String) -> Unit = { _, log, msg -> onAddLog(log, msg) },
    onDeleteLog: (String, String) -> Unit = { _, _ -> },
    onDeleteExpense: (String) -> Unit = {},
    onToggleGlobalPartnerConsent: (Boolean) -> Unit = {},
    onOpenEmergencySos: () -> Unit = {},
    onStatusMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val ivfLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.IVF_IUI.code } }
    val ivfReports = remember(reports) { reports.filter { it.journeyType == JourneyType.IVF_IUI.code } }
    val ivfReminders = remember(reminders) { reminders.filter { it.journeyType == JourneyType.IVF_IUI.code && !it.completed } }
    val ivfExpenses = remember(expenses) { expenses.filter { it.journeyType == JourneyType.IVF_IUI.code } }

    val treatmentType = ivfProfile?.treatmentType?.ifBlank { "IVF" } ?: "IVF"
    val stages = remember(treatmentType) {
        FertilityAndTreatmentCatalog.stagesFor(treatmentType)
    }
    val currentStageTitle = ivfProfile?.currentStage?.ifBlank { stages.first().titleEn } ?: stages.first().titleEn
    val progress = remember(treatmentType, currentStageTitle, ivfProfile?.treatmentStartDate, ivfLogs) {
        FertilityAndTreatmentCatalog.computeTreatmentProgress(
            treatmentType = treatmentType,
            currentStage = currentStageTitle,
            treatmentStartDateStr = ivfProfile?.treatmentStartDate.orEmpty(),
            ivfLogs = ivfLogs
        )
    }
    val currentStageObj = stages[progress.stageIndex]

    val todayIso = remember { DateUtilsCompat.todayIso() }
    val tomorrowIso = remember(todayIso) { DateUtilsCompat.addDaysIso(todayIso, 1) }
    val todayLogs = remember(ivfLogs, todayIso) { ivfLogs.filter { it.dateStr == todayIso } }
    val activeMedReminders = remember(ivfReminders) {
        ivfReminders.filter { it.reminderType == "MEDICINE" }
    }
    val nextAppointment = remember(ivfReminders) {
        ivfReminders.filter { it.reminderType == "APPOINTMENT" || it.reminderType == "TEST" }
            .sortedBy { it.dueDate }
            .firstOrNull()
    }
    val totalExpenses = remember(ivfExpenses) { ivfExpenses.sumOf { it.amountInr } }
    val budgetSummary = remember(ivfLogs, ivfExpenses) {
        FertilityAndTreatmentCatalog.computeIvfBudgetSummary(ivfLogs, ivfExpenses)
    }

    var activeSection by remember { mutableStateOf(IvfHomeSection.ALL) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var logMetricInitialType by remember { mutableStateOf<String?>(null) }
    var logMetricInitialDate by remember { mutableStateOf(todayIso) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showQuickAlarmDialog by remember { mutableStateOf(false) }
    var showStageUpdateDialog by remember { mutableStateOf(false) }
    var selectedStageName by remember(currentStageObj.titleEn) { mutableStateOf(currentStageObj.titleEn) }
    var showTransitionDialog by remember { mutableStateOf(false) }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) ttsReady = true
        }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }
    val speakInLang: (String) -> Unit = { text ->
        if (ttsReady && text.isNotBlank()) {
            tts.language = Locale.forLanguageTag(lang.ttsTag)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ivf_home_tts")
        }
    }

    val hydrationTarget = if (currentStageObj.order <= 7) 10 else 8

    val addWaterLog: () -> Unit = {
        onAddLog(
            DailyLog(
                journeyType = JourneyType.IVF_IUI.code,
                logType = "WATER",
                dateStr = todayIso,
                timeStr = DateUtilsCompat.nowTime(),
                title = tr(lang, "Electrolyte / Water Intake (+1 Glass)", "पानी / इलेक्ट्रोलाइट (+1 गिलास)"),
                metricValue = "250 ml"
            ),
            tr(lang, "Hydration glass logged!", "पानी का गिलास दर्ज हो गया!")
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 1. Royal Purple / Lavender Hero Card + Setup Prompt
        IvfTreatmentProgressHeroCard(
            lang = lang,
            ivfProfile = ivfProfile,
            progress = progress,
            localizedStageTitle = currentStageObj.localizedTitle(lang),
            onEditProfile = { showEditProfileDialog = true }
        )

        // 2. Alexa-style Rotating Voice Orb right on Home
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.dp, LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp)
            ) {
                AlexaBabyVoiceOrb(
                    lang = lang,
                    isListening = false,
                    isThinking = false,
                    isSpeaking = false,
                    babyNickname = tr(lang, "$treatmentType Care AI", "$treatmentType साथी AI", "$treatmentType Care AI"),
                    onTapOrb = onOpenAiVoice
                )
            }
        }

        // 3. Quick Action Row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onOpenAiVoice,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("ivf_ai_voice_btn")
            ) {
                Icon(Icons.Filled.Mic, contentDescription = "AI Treatment Voice", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "$treatmentType Voice", "AI सहायता", "$treatmentType AI"), maxLines = 1)
            }
            OutlinedButton(
                onClick = addWaterLog,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(0.85f).heightIn(min = 50.dp).testTag("ivf_water_btn")
            ) {
                Icon(Icons.Filled.LocalDrink, contentDescription = "Log Water", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "+1 Water", "+1 पानी"), maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    logMetricInitialDate = todayIso
                    logMetricInitialType = "SCAN_FOLLICLE"
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("ivf_log_metric_btn")
            ) {
                Icon(Icons.Filled.Biotech, contentDescription = "Log Scan or Dose", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "Log Scan", "लॉग/स्कैन", "Log Scan", "स्कॅन", "স্ক্যান", "ஸ்கேன்"), maxLines = 1)
            }
        }

        // 4. Quick Glance 4 Tiles
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            IvfGlanceTile(
                label = tr(lang, "Cycle Day", "साइकिल दिन", "Cycle", "दिवस", "সাইকেল দিন", "நாள்"),
                value = progress.cycleDayCount?.let { "D$it" } ?: "—",
                modifier = Modifier.weight(1f)
            )
            IvfGlanceTile(
                label = tr(lang, "Stage", "चरण", "Stage", "टप्पा", "ধাপ", "நிலை"),
                value = "${progress.stageIndex + 1}/${progress.totalStages}",
                modifier = Modifier.weight(1f)
            )
            IvfGlanceTile(
                label = tr(lang, "Reports", "रिपोर्ट", "Reports", "रिपोर्ट्स", "রিপোর্ট", "அறிக்கை"),
                value = "${ivfReports.size}",
                modifier = Modifier.weight(1f)
            )
            IvfGlanceTile(
                label = tr(lang, "Spent", "खर्च", "Spent", "खर्च", "খরচ", "செலவு"),
                value = "₹${totalExpenses.toInt()}",
                modifier = Modifier.weight(1f)
            )
        }

        // 5. Tomorrow / Due Clinic Scan or Appointment Follow-Up Banner
        if (nextAppointment != null && (nextAppointment.dueDate == tomorrowIso || nextAppointment.dueDate <= todayIso)) {
            val isTomorrow = nextAppointment.dueDate == tomorrowIso
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, RoyalPurpleAccent.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTomorrow) {
                                tr(lang, "Tomorrow at Clinic: ${nextAppointment.title}", "कल क्लिनिक विज़िट: ${nextAppointment.title}")
                            } else {
                                tr(lang, "After Clinic Visit: ${nextAppointment.title}", "क्लिनिक जांच के बाद: डॉक्टर ने क्या बताया?")
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${DateUtilsCompat.formatDisplay(nextAppointment.dueDate)} • ${nextAppointment.scheduleText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedPlum
                        )
                    }
                    TextButton(onClick = onOpenAiVoice) {
                        Text(tr(lang, "Tell AI", "AI को बताएं"))
                    }
                }
            }
        }

        // 6. Section Filter Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            val filters = listOf(
                IvfHomeSection.ALL to tr(lang, "All Sections", "सभी भाग", "All", "सर्व", "সব", "அனைத்தும்"),
                IvfHomeSection.TIMELINE_SCANS to tr(lang, "Timeline & Scans", "चरण व स्कैन", "Stages & Scans", "टप्पे व स्कॅन", "ধাপ ও স্ক্যান", "நிலை & ஸ்கேன்"),
                IvfHomeSection.MEDS_DIET to tr(lang, "Meds & Diet", "दवा, डाइट व OHSS", "Meds & Diet", "औषधे व आहार", "ওষুধ ও ডায়েট", "மருந்து & உணவு"),
                IvfHomeSection.EXPENSES_REPORTS to tr(lang, "Expenses & Reports", "खर्च व रिपोर्ट", "Expenses & PDF", "खर्च व रिपोर्ट", "খরচ ও রিপোর্ট", "செலவு & அறிக்கை")
            )
            filters.forEach { (sec, label) ->
                FilterChip(
                    selected = activeSection == sec,
                    onClick = { activeSection = sec },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("ivf_filter_${sec.name.lowercase()}")
                )
            }
        }

        JourneyAssistantStatusBanner(
            journey = JourneyType.IVF_IUI,
            lang = lang,
            subtitle = tr(
                lang,
                "Stage: ${currentStageObj.localizedTitle(lang)} • Scan & Beta-hCG OCR, dose schedule & calm support",
                "चरण: ${currentStageObj.localizedTitle(lang)} • दवा/स्कैन OCR, इंजेक्शन ट्रैकिंग और मानसिक सहयोग"
            ),
            onOpenAssistant = onOpenAiVoice
        )

        // SECTION A: TRIGGER COUNTDOWN, INTERACTIVE CALENDAR, SCANS, EMBRYO FUNNEL & TIMELINE
        if (activeSection == IvfHomeSection.ALL || activeSection == IvfHomeSection.TIMELINE_SCANS) {
            TriggerAndBetaHcgCountdownCard(
                lang = lang,
                treatmentType = treatmentType,
                ivfLogs = ivfLogs,
                ivfReminders = ivfReminders,
                onSaveTriggerAndBeta = { triggerName, triggerDateIso, triggerTimeStr, targetProc, betaDueIso ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = "TRIGGER_SHOT",
                            dateStr = triggerDateIso,
                            timeStr = triggerTimeStr,
                            title = triggerName,
                            metricValue = targetProc
                        ),
                        tr(lang, "Trigger schedule saved", "ट्रिगर समय सेव हो गया")
                    )
                    if (betaDueIso.isNotBlank()) {
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.IVF_IUI.code,
                                logType = "BETA_HCG_DUE",
                                dateStr = todayIso,
                                timeStr = DateUtilsCompat.nowTime(),
                                title = "Scheduled Beta-hCG Test",
                                metricValue = betaDueIso
                            ),
                            tr(lang, "Beta-hCG test date saved", "बीटा-hCG तारीख सेव हो गई")
                        )
                    }
                }
            )

            InteractiveTreatmentCalendarCard(
                lang = lang,
                treatmentStartDateStr = ivfProfile?.treatmentStartDate.orEmpty(),
                ivfLogs = ivfLogs,
                ivfReminders = ivfReminders,
                onOpenLogDialogForDate = { pickedIso ->
                    logMetricInitialDate = pickedIso
                    logMetricInitialType = "INJECTION"
                },
                treatmentType = treatmentType,
                onDeleteLog = onDeleteLog
            )

            FollicleAndBetaHcgTrackerCard(
                lang = lang,
                ivfLogs = ivfLogs,
                onOpenLogScanDialog = {
                    logMetricInitialDate = todayIso
                    logMetricInitialType = "SCAN_FOLLICLE"
                }
            )

            EggToEmbryoFunnelCryoCard(
                lang = lang,
                ivfLogs = ivfLogs,
                onSaveEmbryoBank = { eggs, mature, fert, d3, d5, frozen, grades, renewal ->
                    val encoded = FertilityAndTreatmentCatalog.encodeEmbryoFunnelDetails(
                        eggsRetrieved = eggs,
                        matureM2 = mature,
                        fertilized = fert,
                        day3Embryos = d3,
                        day5Blastocysts = d5,
                        frozenEmbryos = frozen,
                        gradeNotes = grades,
                        cryoRenewalDate = renewal
                    )
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = "EMBRYO_BANK",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = "Lab Embryo Funnel",
                            details = encoded,
                            metricValue = "Day5: $d5 | Frozen: $frozen"
                        ),
                        tr(lang, "Embryo lab summary updated", "एम्ब्रियो लैब विवरण सेव हो गया")
                    )
                }
            )

            PreProcedurePrepChecklistCard(
                lang = lang,
                treatmentType = treatmentType,
                stageOrder = currentStageObj.order,
                ivfLogs = ivfLogs,
                onSavePrepProgress = { checkedIds, checklistTitle ->
                    onUpsertLog(
                        "ivf_prep_${todayIso}_s${currentStageObj.order}",
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = "PREP_CHECKLIST",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = checklistTitle,
                            details = checkedIds.joinToString(","),
                            metricValue = "${checkedIds.size} done"
                        ),
                        tr(lang, "Checklist progress saved", "तैयारी सूची सेव हो गई")
                    )
                }
            )

            CareSectionCard(
                title = tr(lang, "$treatmentType Treatment Timeline", "$treatmentType उपचार टाइमलाइन", "$treatmentType Timeline", "$treatmentType उपचार टप्पे", "$treatmentType সময়রেখা", "$treatmentType சிகிச்சை நிலைகள்"),
                icon = Icons.Filled.Timeline
            ) {
                Text(
                    text = tr(
                        lang,
                        "Tap any stage to update your current milestone or add clinic notes.",
                        "अपना वर्तमान चरण अपडेट करने या डॉक्टर के नोट्स जोड़ने के लिए किसी भी चरण पर टैप करें।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )
                Spacer(Modifier.height(10.dp))
                stages.forEachIndexed { idx, stage ->
                    val isCompleted = idx < progress.stageIndex
                    val isCurrent = idx == progress.stageIndex
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isCurrent -> SoftLavenderBg
                            isCompleted -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        },
                        border = if (isCurrent) BorderStroke(1.5.dp, RoyalPurpleAccent) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedStageName = stage.titleEn
                                showStageUpdateDialog = true
                            }
                            .testTag("ivf_stage_${stage.order}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isCompleted || isCurrent) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = stage.titleEn,
                                tint = if (isCompleted) WellnessSage else if (isCurrent) RoyalPurpleAccent else MutedPlum,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${stage.order}. ${stage.localizedTitle(lang)}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = stage.localizedInfo(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedPlum
                                )
                            }
                        }
                    }
                }
            }
        }

        // SECTION B: INJECTIONS, SITE ROTATION, HYDRATION, OHSS SAFETY, DAILY CHECK-IN, DIET & BREATHING
        if (activeSection == IvfHomeSection.ALL || activeSection == IvfHomeSection.MEDS_DIET) {
            IvfMedicationInjectionAndOhssCard(
                lang = lang,
                treatmentType = treatmentType,
                todayLogs = todayLogs,
                activeMedReminders = activeMedReminders,
                hydrationTarget = hydrationTarget,
                onLogInjectionOrMed = {
                    logMetricInitialDate = todayIso
                    logMetricInitialType = "INJECTION"
                },
                onAddWaterGlass = addWaterLog,
                onOpenEmergencySos = onOpenEmergencySos,
                onOpenQuickAlarm = { showQuickAlarmDialog = true }
            )

            InjectionSiteRotationCard(
                lang = lang,
                ivfLogs = ivfLogs,
                onLogInjectionAtSite = { site, medName ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = "INJECTION",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = medName.ifBlank { "$treatmentType Injection" },
                            details = "Site: ${site.label(lang)}",
                            metricValue = site.label(lang),
                            mood = site.code
                        ),
                        tr(lang, "Logged injection at ${site.label(lang)}", "${site.label(lang)} पर इंजेक्शन दर्ज हुआ")
                    )
                }
            )

            MedicationStockRefillCard(
                lang = lang,
                ivfLogs = ivfLogs,
                onUpdateStock = { stockId, medName, newRemaining, totalDoses, unitLabel, logDoseTaken ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = "MED_STOCK",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = medName,
                            details = FertilityAndTreatmentCatalog.encodeMedStockDetails(totalDoses, unitLabel),
                            metricValue = newRemaining.toString(),
                            mood = stockId
                        ),
                        tr(lang, "$medName stock updated ($newRemaining left)", "$medName स्टॉक अपडेट ($newRemaining शेष)")
                    )
                    if (logDoseTaken) {
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.IVF_IUI.code,
                                logType = "INJECTION",
                                dateStr = todayIso,
                                timeStr = DateUtilsCompat.nowTime(),
                                title = medName,
                                details = "Logged from Med Stock ($newRemaining left)",
                                metricValue = "Taken"
                            ),
                            tr(lang, "$medName dose logged", "$medName की खुराक दर्ज")
                        )
                    }
                }
            )

            OhssDailyWatchCard(
                lang = lang,
                ivfLogs = ivfLogs,
                onSaveOhssWatch = { weightKg, waistCm, lowUrine, severePain ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = "OHSS_WATCH",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = "Morning OHSS Check",
                            details = FertilityAndTreatmentCatalog.encodeOhssWatchDetails(
                                weightKg = weightKg,
                                waistCm = waistCm,
                                lowUrineOutput = lowUrine,
                                severePainOrBreathless = severePain
                            ),
                            metricValue = "$weightKg kg"
                        ),
                        tr(lang, "Morning OHSS check saved", "सुबह का OHSS चेक-इन सेव हुआ")
                    )
                },
                onOpenEmergencySos = onOpenEmergencySos
            )

            IvfDailyCheckInCard(
                lang = lang,
                treatmentType = treatmentType,
                stageOrder = currentStageObj.order,
                todayLogs = todayLogs,
                onAnswerQuestion = { q, option ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = q.logType,
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = q.question.take(48),
                            metricValue = option
                        ),
                        tr(lang, "Saved: $option", "दर्ज हो गया: $option")
                    )
                    if (option.contains("Severe", ignoreCase = true) || option.contains("तेज दर्द")) {
                        onOpenEmergencySos()
                    }
                },
                onOpenAiVoice = onOpenAiVoice
            )

            IvfDietAndHydrationPlanCard(
                lang = lang,
                stageOrder = currentStageObj.order,
                onLogProteinMeal = { phaseLabel ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = "MEAL",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = "$phaseLabel Protein Meal",
                            metricValue = "Taken"
                        ),
                        tr(lang, "High-protein meal logged!", "प्रोटीन आहार दर्ज किया गया!")
                    )
                },
                treatmentType = treatmentType
            )

            DoctorVisitChecklistAndCalmBreathingCard(
                lang = lang,
                stageOrder = currentStageObj.order,
                onSaveVisitNotes = { noteBody ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = "DOCTOR_NOTE",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = "$treatmentType Clinic Visit Q&A",
                            details = noteBody,
                            metricValue = "Clinic Visit"
                        ),
                        tr(lang, "Clinic visit notes saved", "डॉक्टर विज़िट नोट्स सेव हो गए")
                    )
                },
                treatmentType = treatmentType
            )

            TwwPrivacyAndCompassionateSupportCard(
                lang = lang,
                treatmentType = treatmentType,
                stageOrder = currentStageObj.order,
                onOpenAiVoice = onOpenAiVoice
            )
        }

        // SECTION C: PARTNER PRIVACY, HOME OCR + TTS REPORTS, BUDGET + EXPENSE MANAGER, DOCTOR PDF & TRANSITION
        if (activeSection == IvfHomeSection.ALL || activeSection == IvfHomeSection.EXPENSES_REPORTS) {
            IvfPartnerAndQuickAlarmCard(
                lang = lang,
                treatmentType = treatmentType,
                userProfile = userProfile,
                ivfProfile = ivfProfile,
                onSaveJourneyProfile = onSaveJourneyProfile,
                onLaunchReportCameraFromHome = onLaunchReportCameraFromHome,
                onAddReminder = onAddReminder,
                onToggleGlobalPartnerConsent = onToggleGlobalPartnerConsent
            )

            IvfHomeReportAndTtsCard(
                lang = lang,
                treatmentType = treatmentType,
                ivfReports = ivfReports,
                onLaunchReportCameraFromHome = onLaunchReportCameraFromHome,
                onOpenReports = onOpenReports,
                onSpeakSummary = speakInLang
            )

            CareSectionCard(
                title = tr(lang, "Treatment Expense & Package Budget", "उपचार खर्च व पैकेज बजट", "Expenses & IVF Budget", "खर्च व पॅकेज बजेट", "খরচ ও প্যাকেজ বাজেট", "சிகிச்சை செலவு & பட்ஜெட்"),
                icon = Icons.Filled.AccountBalanceWallet,
                action = {
                    Row {
                        TextButton(
                            onClick = { showBudgetDialog = true },
                            modifier = Modifier.testTag("ivf_set_budget_btn")
                        ) {
                            Text(tr(lang, "Budget", "बजट"))
                        }
                        TextButton(
                            onClick = { showExpenseDialog = true },
                            modifier = Modifier.testTag("ivf_add_expense_btn")
                        ) {
                            Text(tr(lang, "+ Add", "+ जोड़ें"))
                        }
                    }
                }
            ) {
                Text(
                    text = tr(
                        lang,
                        "Total Recorded: ₹${String.format("%.0f", totalExpenses)} (${ivfExpenses.size} entries)",
                        "कुल दर्ज खर्च: ₹${String.format("%.0f", totalExpenses)} (${ivfExpenses.size} प्रविष्टियाँ)"
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyalPurpleDeep
                )
                if (budgetSummary.budgetCapInr > 0.0) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { budgetSummary.usedFraction },
                        color = if (budgetSummary.isOverBudget) AlertCrimson else RoyalPurpleAccent,
                        trackColor = SoftLavenderBg,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (budgetSummary.isOverBudget) {
                            tr(
                                lang,
                                "Package Cap ₹${budgetSummary.budgetCapInr.toInt()} exceeded by ₹${(-budgetSummary.remainingInr).toInt()}",
                                "बजट ₹${budgetSummary.budgetCapInr.toInt()} से ₹${(-budgetSummary.remainingInr).toInt()} अधिक खर्च हुआ"
                            )
                        } else {
                            tr(
                                lang,
                                "Budget Cap: ₹${budgetSummary.budgetCapInr.toInt()} • Remaining: ₹${budgetSummary.remainingInr.toInt()}",
                                "तय पैकेज बजट: ₹${budgetSummary.budgetCapInr.toInt()} • शेष: ₹${budgetSummary.remainingInr.toInt()}"
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (budgetSummary.isOverBudget) AlertCrimson else WellnessSage
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (ivfExpenses.isNotEmpty()) {
                    ivfExpenses.take(8).forEach { exp ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = "${exp.title} (${exp.category})",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "₹${String.format("%.0f", exp.amountInr)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (exp.id.isNotBlank()) {
                                IconButton(
                                    onClick = { onDeleteExpense(exp.id) },
                                    modifier = Modifier.size(48.dp).testTag("ivf_delete_expense_${exp.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete expense ${exp.title}",
                                        tint = AlertCrimson,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = onLaunchReportCameraFromHome,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ivf_scan_bill_ocr_btn")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Scan bill or receipt", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "Scan Pharmacy / Clinic Bill (OCR)", "दवा या क्लिनिक बिल स्कैन करें (OCR)"))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (ivfExpenses.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                val reportText = buildString {
                                    appendLine("Maa See Care - $treatmentType Expense Summary")
                                    appendLine("Total: INR ${String.format("%.2f", totalExpenses)}")
                                    if (budgetSummary.budgetCapInr > 0.0) {
                                        appendLine("Package Budget Cap: INR ${String.format("%.0f", budgetSummary.budgetCapInr)}")
                                    }
                                    ivfExpenses.forEach {
                                        appendLine("- ${it.expenseDate}: ${it.title} [${it.category}] = INR ${it.amountInr}")
                                    }
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Maa See Care Treatment Expense Summary")
                                    putExtra(Intent.EXTRA_TEXT, reportText)
                                }
                                try {
                                    context.startActivity(Intent.createChooser(intent, tr(lang, "Export Expense Report", "खर्च रिपोर्ट साझा करें")))
                                } catch (_: Exception) {
                                    onStatusMessage(tr(lang, "No sharing app found", "शेयर करने वाला ऐप उपलब्ध नहीं है"))
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = "Share Expense Summary", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr(lang, "Share Expenses", "खर्च भेजें"), maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val res = DoctorSummaryPdfExporter.exportAndSharePdf(
                                context = context,
                                userProfile = userProfile,
                                journeyProfile = ivfProfile,
                                reports = ivfReports,
                                logs = ivfLogs,
                                reminders = ivfReminders,
                                expenses = ivfExpenses
                            )
                            onStatusMessage(
                                res.fold(
                                    onSuccess = { tr(lang, "$treatmentType Doctor Summary PDF ready!", "डॉक्टर समरी PDF तैयार है!") },
                                    onFailure = { it.localizedMessage ?: "PDF export failed" }
                                )
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ivf_export_pdf_btn")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export Treatment Doctor PDF", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr(lang, "Doctor PDF", "डॉक्टर PDF"), maxLines = 1)
                    }
                }
            }

            ExpenseBreakdownChartCard(lang = lang, expenses = ivfExpenses)

            CycleArchiveComparisonCard(
                lang = lang,
                treatmentType = treatmentType,
                treatmentStartDate = ivfProfile?.treatmentStartDate.orEmpty(),
                ivfLogs = ivfLogs,
                totalSpentInr = totalExpenses,
                onArchiveCurrentCycle = { cycleLabel, outcomeNote, embryoSummary ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.IVF_IUI.code,
                            logType = "CYCLE_ARCHIVE",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = cycleLabel,
                            details = FertilityAndTreatmentCatalog.encodeCycleArchiveDetails(
                                treatmentType = treatmentType,
                                startDate = ivfProfile?.treatmentStartDate.orEmpty().ifBlank { todayIso },
                                endDate = todayIso,
                                embryoSummary = embryoSummary,
                                outcomeNote = outcomeNote,
                                totalSpendInr = totalExpenses
                            ),
                            metricValue = outcomeNote
                        ),
                        tr(lang, "Cycle archived: $cycleLabel", "साइकिल इतिहास सेव: $cycleLabel")
                    )
                }
            )

            CareSectionCard(
                title = tr(lang, "Treatment Outcome & Next Step", "उपचार परिणाम और अगला चरण", "Outcome & Next Journey", "उपचार निकाल व पुढील टप्पा", "ফলাফল ও পরবর্তী ধাপ", "சிகிச்சை முடிவு & அடுத்த கட்டம்"),
                icon = Icons.Filled.MedicalServices
            ) {
                Text(
                    text = tr(
                        lang,
                        "We never change your treatment status automatically. Confirm when transitioning to I'm Pregnant or Trying to Conceive — all $treatmentType records remain saved.",
                        "आपका स्टेटस कभी अपने-आप नहीं बदलता। गर्भावस्था कन्फर्म होने या आगे का चरण चुनने पर सभी $treatmentType रिकॉर्ड सुरक्षित रहेंगे।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { showTransitionDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ivf_transition_btn")
                ) {
                    Text(tr(lang, "Update Outcome / Transition Journey", "अगला चरण चुनें (यात्रा बदलें)"), color = Color.White)
                }
            }
        }

        MedicalSafetyBanner(
            lang = lang,
            customText = tr(
                lang,
                "Treatment Note: Hormone doses and clinical decisions remain strictly with your fertility specialist. Outcomes cannot be guaranteed.",
                "उपचार सूचना: हार्मोन दवा की खुराक और सभी मेडिकल निर्णय केवल आपके डॉक्टर के अनुसार ही होंगे।"
            )
        )
    }

    if (showEditProfileDialog) {
        EditIvfProfileDialog(
            lang = lang,
            profile = ivfProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveJourneyProfile(updated)
                showEditProfileDialog = false
            }
        )
    }

    if (logMetricInitialType != null) {
        LogTreatmentMetricDialog(
            lang = lang,
            initialType = logMetricInitialType!!,
            initialDateIso = logMetricInitialDate,
            onDismiss = { logMetricInitialType = null },
            onSave = { entryType, dateStr, metricValue, details ->
                onAddLog(
                    DailyLog(
                        journeyType = JourneyType.IVF_IUI.code,
                        logType = entryType,
                        dateStr = dateStr,
                        timeStr = DateUtilsCompat.nowTime(),
                        title = "$treatmentType $entryType: $metricValue",
                        details = details,
                        metricValue = metricValue
                    ),
                    tr(lang, "$treatmentType entry saved", "$treatmentType रिकॉर्ड सेव हो गया")
                )
                logMetricInitialType = null
            }
        )
    }

    if (showBudgetDialog) {
        var capInput by remember {
            mutableStateOf(
                if (budgetSummary.budgetCapInr > 0.0) budgetSummary.budgetCapInr.toInt().toString() else ""
            )
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text(tr(lang, "Set $treatmentType Package Budget", "$treatmentType पैकेज बजट तय करें")) },
            text = {
                OutlinedTextField(
                    value = capInput,
                    onValueChange = { capInput = it.filter(Char::isDigit).take(7) },
                    label = { Text(tr(lang, "Estimated Package Budget (₹ INR)", "कुल अनुमानित बजट (₹)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val valCap = capInput.toIntOrNull() ?: 0
                        if (valCap > 0) {
                            onAddLog(
                                DailyLog(
                                    journeyType = JourneyType.IVF_IUI.code,
                                    logType = "IVF_BUDGET",
                                    dateStr = todayIso,
                                    timeStr = DateUtilsCompat.nowTime(),
                                    title = "$treatmentType Package Budget",
                                    metricValue = valCap.toString()
                                ),
                                tr(lang, "Package budget set to ₹$valCap", "पैकेज बजट ₹$valCap सेव हो गया")
                            )
                            showBudgetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Text(tr(lang, "Save", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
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

    if (showStageUpdateDialog) {
        var stageNotes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStageUpdateDialog = false },
            title = { Text(tr(lang, "Update Stage: $selectedStageName", "चरण अपडेट करें: $selectedStageName")) },
            text = {
                OutlinedTextField(
                    value = stageNotes,
                    onValueChange = { stageNotes = it },
                    label = { Text(tr(lang, "Doctor / Clinic Notes (optional)", "डॉक्टर / क्लिनिक नोट्स")) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val base = ivfProfile ?: JourneyProfile(journeyType = JourneyType.IVF_IUI.code, treatmentType = treatmentType)
                        onSaveJourneyProfile(base.copy(currentStage = selectedStageName))
                        onAddLog(
                            DailyLog(
                                journeyType = JourneyType.IVF_IUI.code,
                                logType = "STAGE_UPDATE",
                                dateStr = DateUtilsCompat.todayIso(),
                                timeStr = DateUtilsCompat.nowTime(),
                                title = "$treatmentType Stage: $selectedStageName",
                                details = stageNotes
                            ),
                            tr(lang, "Stage updated to $selectedStageName", "चरण अपडेट हो गया")
                        )
                        showStageUpdateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Text(tr(lang, "Confirm Stage", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStageUpdateDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }

    if (showExpenseDialog) {
        var category by remember { mutableStateOf("CONSULTATION") }
        var title by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var dateStr by remember { mutableStateOf(DateUtilsCompat.todayIso()) }

        AlertDialog(
            onDismissRequest = { showExpenseDialog = false },
            title = { Text(tr(lang, "Add Treatment Expense", "उपचार खर्च जोड़ें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("CONSULTATION", "TESTS", "MEDICINES", "PROCEDURE").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.take(6)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(tr(lang, "Description", "विवरण")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Amount (₹ INR)", "राशि (₹)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                        lang = lang,
                        testTag = "ivf_expense_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                val amt = amount.toDoubleOrNull() ?: -1.0
                val validExpense = title.isNotBlank() && amt >= 0.0 && DateUtilsCompat.parseIso(dateStr.trim()) != null
                Button(
                    enabled = validExpense,
                    onClick = {
                        onAddExpense(
                            TreatmentExpense(
                                journeyType = JourneyType.IVF_IUI.code,
                                category = category,
                                title = title.trim(),
                                amountInr = amt,
                                expenseDate = dateStr.trim()
                            ),
                            tr(lang, "Expense recorded", "खर्च दर्ज किया गया")
                        )
                        showExpenseDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Text(tr(lang, "Save", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExpenseDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }

    if (showTransitionDialog) {
        var target by remember { mutableStateOf(JourneyType.PREGNANT) }
        var lmpDate by remember { mutableStateOf(DateUtilsCompat.todayIso()) }
        var confirmed by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showTransitionDialog = false },
            title = { Text(tr(lang, "Confirm Journey Transition", "अगला चरण कन्फर्म करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = target == JourneyType.PREGNANT,
                            onClick = { target = JourneyType.PREGNANT },
                            label = { Text(tr(lang, "I'm Pregnant", "गर्भवती हूँ")) }
                        )
                        FilterChip(
                            selected = target == JourneyType.CONCEIVE,
                            onClick = { target = JourneyType.CONCEIVE },
                            label = { Text(tr(lang, "Trying to Conceive", "प्रयास जारी")) }
                        )
                    }
                    if (target == JourneyType.PREGNANT) {
                        IsoDatePickerField(
                            value = lmpDate,
                            onValueChange = { lmpDate = it },
                            label = tr(lang, "Reference LMP / Transfer Date", "LMP / संदर्भ तारीख"),
                            lang = lang,
                            testTag = "ivf_transition_lmp_input",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                        Text(tr(lang, "Confirm transition (all $treatmentType history stays saved)", "कन्फर्म करें (सारा पिछला डेटा सुरक्षित रहेगा)"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                val isValidTarget = target != JourneyType.PREGNANT || DateUtilsCompat.parseIso(lmpDate.trim()) != null
                Button(
                    enabled = confirmed && isValidTarget,
                    onClick = {
                        val nextProfile = if (target == JourneyType.PREGNANT) {
                            JourneyProfile(
                                journeyType = JourneyType.PREGNANT.code,
                                status = "ACTIVE",
                                doctorName = ivfProfile?.doctorName.orEmpty(),
                                hospitalName = ivfProfile?.hospitalName.orEmpty(),
                                lmpDate = lmpDate,
                                eddDate = PregnancyCatalog.calculateProgress(lmpDate).computedEddDate
                            )
                        } else {
                            JourneyProfile(
                                journeyType = JourneyType.CONCEIVE.code,
                                status = "ACTIVE",
                                doctorName = ivfProfile?.doctorName.orEmpty(),
                                hospitalName = ivfProfile?.hospitalName.orEmpty(),
                                lmpDate = DateUtilsCompat.todayIso()
                            )
                        }
                        onTransitionJourney(target, nextProfile)
                        showTransitionDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage)
                ) {
                    Text(tr(lang, "Confirm", "कन्फर्म"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTransitionDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }
}

@Composable
private fun IvfGlanceTile(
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
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RoyalPurpleDeep, maxLines = 1)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedPlum, maxLines = 1)
        }
    }
}
