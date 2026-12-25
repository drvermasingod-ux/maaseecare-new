package com.example.ui.screens

import android.speech.tts.TextToSpeech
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PregnantWoman
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLang
import com.example.core.DoctorSummaryPdfExporter
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.CyclePhase
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PregnancyCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.AlexaBabyVoiceOrb
import com.example.ui.components.BbtAndOpkChartCard
import com.example.ui.components.CareSectionCard
import com.example.ui.components.CycleObservationsChartCard
import com.example.ui.components.DetailedCycleLogDialog
import com.example.ui.components.EditFertilityProfileDialog
import com.example.ui.components.FertilityDailyCheckInCard
import com.example.ui.components.FertilityDietAndSupplementCard
import com.example.ui.components.FertilityHomeReportAndTtsCard
import com.example.ui.components.FertilityPhaseVisualizerCard
import com.example.ui.components.InteractiveCycleCalendarCard
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.IvfBridgeDialog
import com.example.ui.components.JourneyAssistantStatusBanner
import com.example.ui.components.MedicalSafetyBanner
import com.example.ui.components.TwoWeekWaitGuideCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.RoyalPurpleAccent
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SoftLavenderBg
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage
import java.util.Locale

private enum class FertilityHomeSection {
    ALL, CYCLE_CALENDAR, DIET_DAILY, COUPLE_REPORTS
}

@Composable
fun FertilityDashboardScreen(
    lang: AppLang,
    fertilityProfile: JourneyProfile?,
    reports: List<MedicalReport>,
    logs: List<DailyLog>,
    onOpenAiVoice: () -> Unit,
    onOpenReports: () -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onConfirmPregnancyTransition: (JourneyProfile) -> Unit,
    userProfile: UserProfile = UserProfile(),
    reminders: List<CareReminder> = emptyList(),
    onLaunchReportCameraFromHome: () -> Unit = onOpenReports,
    onStatusMessage: (String) -> Unit = {},
    onTransitionToIvf: (JourneyProfile) -> Unit = {},
    onDeleteLog: (String, String) -> Unit = { _, _ -> },
    onToggleGlobalPartnerConsent: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val ttcLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.CONCEIVE.code } }
    val ttcReports = remember(reports) { reports.filter { it.journeyType == JourneyType.CONCEIVE.code } }
    val ttcReminders = remember(reminders) { reminders.filter { it.journeyType == JourneyType.CONCEIVE.code && !it.completed } }

    val lmp = fertilityProfile?.lmpDate.orEmpty()
    val cycleLen = (fertilityProfile?.cycleLengthDays ?: 28L).toInt()
    val periodDur = (fertilityProfile?.periodDurationDays ?: 5L).toInt()

    val analysis = remember(lmp, cycleLen, periodDur, ttcLogs) {
        FertilityAndTreatmentCatalog.computeAdaptiveCycleAnalysis(
            lmpDateStr = lmp,
            defaultCycleDays = cycleLen,
            periodDurationDays = periodDur,
            ttcLogs = ttcLogs
        )
    }
    val estimate = analysis.estimate

    val todayIso = remember { DateUtilsCompat.todayIso() }
    val tomorrowIso = remember(todayIso) { DateUtilsCompat.addDaysIso(todayIso, 1) }
    val todayLogs = remember(ttcLogs, todayIso) { ttcLogs.filter { it.dateStr == todayIso } }
    val todayWaterCount = remember(todayLogs) { todayLogs.count { it.logType.equals("WATER", ignoreCase = true) } }
    val folicTakenToday = remember(todayLogs) { todayLogs.any { it.logType.equals("MEDICINE", ignoreCase = true) } }

    val nextAppointment = remember(ttcReminders) {
        ttcReminders.filter {
            it.reminderType == "APPOINTMENT" || it.reminderType == "TEST"
        }.sortedBy { it.dueDate }.firstOrNull()
    }

    var activeSection by remember { mutableStateOf(FertilityHomeSection.ALL) }
    var logDialogDateIso by remember { mutableStateOf<String?>(null) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPartnerDialog by remember { mutableStateOf(false) }
    var showPregTransitionDialog by remember { mutableStateOf(false) }
    var showIvfBridgeDialog by remember { mutableStateOf(false) }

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
            val tag = lang.ttsTag
            tts.language = Locale.forLanguageTag(tag)
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ttc_home_tts")
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // 1. Hero Cycle Card with Live Cycle Day, Phase & Edit Profile
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SoftLavenderBg),
            border = BorderStroke(1.dp, LavenderBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                AsyncImage(
                    model = R.drawable.img_fertility_wellness,
                    contentDescription = "Fertility wellness illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                )
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(
                                    lang,
                                    "Cycle Day ${estimate.cycleDay} of ~${analysis.effectiveCycleLengthDays}",
                                    "साइकिल दिन ${estimate.cycleDay} (~${analysis.effectiveCycleLengthDays} दिन)",
                                    "Cycle Day ${estimate.cycleDay} / ~${analysis.effectiveCycleLengthDays}",
                                    "सायकल दिवस ${estimate.cycleDay} (~${analysis.effectiveCycleLengthDays})",
                                    "সাইকেল দিন ${estimate.cycleDay} (~${analysis.effectiveCycleLengthDays})",
                                    "சுழற்சி நாள் ${estimate.cycleDay} (~${analysis.effectiveCycleLengthDays})"
                                ),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoyalPurpleDeep
                            )
                            Text(
                                text = analysis.currentPhase.label(lang),
                                style = MaterialTheme.typography.titleSmall,
                                color = RoyalPurpleAccent
                            )
                        }
                        IconButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.size(48.dp).testTag("ttc_hero_edit_profile_btn")
                        ) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Edit cycle & fertility settings",
                                tint = RoyalPurpleDeep
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr(
                            lang,
                            "Est. Fertile Window: ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileStart)} – ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileEnd)}",
                            "अनुमानित फर्टाइल विंडो: ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileStart)} – ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileEnd)}",
                            "Fertile Window: ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileStart)} – ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileEnd)}",
                            "सुपीक काळ: ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileStart)} – ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileEnd)}",
                            "উর্বর সময়: ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileStart)} – ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileEnd)}",
                            "கருவுறும் காலம்: ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileStart)} – ${DateUtilsCompat.formatDisplay(estimate.estimatedFertileEnd)}"
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = BrandIndigo
                    )
                    Text(
                        text = tr(
                            lang,
                            "Est. Ovulation: ${DateUtilsCompat.formatDisplay(estimate.estimatedOvulation)} • Est. Next Period: ${DateUtilsCompat.formatDisplay(estimate.estimatedNextPeriod)} (Estimates only)",
                            "अनुमानित ओव्यूलेशन: ${DateUtilsCompat.formatDisplay(estimate.estimatedOvulation)} • अगला पीरियड: ${DateUtilsCompat.formatDisplay(estimate.estimatedNextPeriod)} (केवल अनुमान)"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (estimate.cycleDay.toFloat() / analysis.effectiveCycleLengthDays.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                        color = RoyalPurpleAccent,
                        trackColor = Color.White
                    )
                }
            }
        }

        // Missing LMP Prompt Banner
        if (!analysis.hasValidLmp) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WarmAmberLight,
                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("ttc_missing_lmp_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = "Set LMP date", tint = AlertCrimson, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr(
                            lang,
                            "Set your Last Period Start Date (LMP) and cycle length so fertile & ovulation windows update accurately!",
                            "सही फर्टाइल विंडो व ओव्यूलेशन अनुमान के लिए अपनी आखिरी पीरियड की तारीख (LMP) और साइकिल अवधि सेट करें!"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showEditProfileDialog = true },
                        modifier = Modifier.testTag("ttc_set_lmp_quick_btn")
                    ) {
                        Text(tr(lang, "Set LMP", "तारीख चुनें"))
                    }
                }
            }
        }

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
                    babyNickname = tr(lang, "Conceive AI", "गर्भधारण साथी", "Conceive AI"),
                    onTapOrb = onOpenAiVoice
                )
            }
        }

        // Quick Action Row: AI Voice + Water + Log Cycle/OPK
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onOpenAiVoice,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("ttc_ai_voice_btn")
            ) {
                Icon(Icons.Filled.Mic, contentDescription = "AI Fertility Voice", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "Fertility AI", "AI वॉयस", "Fertility AI"), maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.CONCEIVE.code,
                            logType = "WATER",
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = tr(lang, "Water Intake (+1 Glass)", "पानी का सेवन (+1 गिलास)"),
                            metricValue = "250 ml"
                        ),
                        tr(lang, "Water glass logged!", "पानी का गिलास दर्ज किया गया!")
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(0.85f).heightIn(min = 50.dp).testTag("ttc_water_log_btn")
            ) {
                Icon(Icons.Filled.LocalDrink, contentDescription = "Log Water", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "+1 Water", "+1 पानी"), maxLines = 1)
            }
            OutlinedButton(
                onClick = { logDialogDateIso = todayIso },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("ttc_log_cycle_btn")
            ) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = "Log Cycle", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(tr(lang, "Log OPK", "लॉग/OPK"), maxLines = 1)
            }
        }

        // Quick Glance 4 Tiles
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FertilityGlanceTile(
                label = tr(lang, "Cycle", "साइकिल", "Cycle"),
                value = "D${estimate.cycleDay}/${analysis.effectiveCycleLengthDays}",
                modifier = Modifier.weight(1f)
            )
            FertilityGlanceTile(
                label = tr(lang, "Water", "पानी", "Paani"),
                value = "$todayWaterCount/8",
                modifier = Modifier.weight(1f)
            )
            FertilityGlanceTile(
                label = tr(lang, "Folic Acid", "फॉलिक", "Folic"),
                value = if (folicTakenToday) "✓" else tr(lang, "Due", "बाकी"),
                modifier = Modifier.weight(1f)
            )
            FertilityGlanceTile(
                label = tr(lang, "Reports", "रिपोर्ट", "Reports"),
                value = "${ttcReports.size}",
                modifier = Modifier.weight(1f)
            )
        }

        // Tomorrow / Due Doctor Appointment Follow-Up Banner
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
                                tr(lang, "Tomorrow: ${nextAppointment.title}", "कल आपकी डॉक्टर विज़िट है: ${nextAppointment.title}")
                            } else {
                                tr(lang, "Follow-up after ${nextAppointment.title}", "विज़िट के बाद: डॉक्टर ने क्या बोला व कौन सी जाँच हुई?")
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

        // Section Filter Chips (same clean pattern as Pregnancy)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            val filters = listOf(
                FertilityHomeSection.ALL to tr(lang, "All Sections", "सभी भाग", "All", "सर्व", "সব", "அனைத்தும்"),
                FertilityHomeSection.CYCLE_CALENDAR to tr(lang, "Cycle & BBT", "साइकिल व BBT", "Cycle & BBT", "कॅलेंडर व BBT", "ক্যালেন্ডার ও BBT", "சுழற்சி & BBT"),
                FertilityHomeSection.DIET_DAILY to tr(lang, "Diet & Check-In", "डाइट व दिनचर्या", "Diet & Care", "आहार व काळजी", "খাদ্য ও যত্ন", "உணவு & பராமரிப்பு"),
                FertilityHomeSection.COUPLE_REPORTS to tr(lang, "Reports & Couple", "रिपोर्ट व पार्टनर", "Reports & Couple", "रिपोर्ट व जोडीदार", "রিপোর্ট ও পার্টনার", "அறிக்கை & துணை")
            )
            filters.forEach { (sec, label) ->
                FilterChip(
                    selected = activeSection == sec,
                    onClick = { activeSection = sec },
                    label = { Text(label, maxLines = 1) },
                    modifier = Modifier.testTag("ttc_filter_${sec.name.lowercase()}")
                )
            }
        }

        // Journey Assistant Status Banner
        JourneyAssistantStatusBanner(
            journey = JourneyType.CONCEIVE,
            lang = lang,
            subtitle = tr(
                lang,
                "Cycle insights, hormone & semen OCR, daily Q&A & voice support • ${ttcReports.size} report(s)",
                "साइकिल गाइड, हार्मोन/सीमन रिपोर्ट OCR, दैनिक सवाल व वॉयस सहायता • ${ttcReports.size} रिपोर्ट"
            ),
            onOpenAssistant = onOpenAiVoice
        )

        // SECTION A: CYCLE PHASE, INTERACTIVE CALENDAR, BBT CHART & TWW
        if (activeSection == FertilityHomeSection.ALL || activeSection == FertilityHomeSection.CYCLE_CALENDAR) {
            FertilityPhaseVisualizerCard(lang = lang, analysis = analysis)

            InteractiveCycleCalendarCard(
                lang = lang,
                effectiveLmp = fertilityProfile?.lmpDate.orEmpty(),
                analysis = analysis,
                ttcLogs = ttcLogs,
                onOpenLogDialogForDate = { iso -> logDialogDateIso = iso },
                onDeleteLog = onDeleteLog
            )

            BbtAndOpkChartCard(
                lang = lang,
                ttcLogs = ttcLogs,
                onOpenBbtLog = { logDialogDateIso = todayIso }
            )

            if (analysis.currentPhase == CyclePhase.LUTEAL || activeSection == FertilityHomeSection.CYCLE_CALENDAR) {
                TwoWeekWaitGuideCard(
                    lang = lang,
                    dpoCount = analysis.dpoCount,
                    estimatedNextPeriod = estimate.estimatedNextPeriod
                )
            }

            CycleObservationsChartCard(lang = lang, logs = ttcLogs)
        }

        // SECTION B: DIET, SEED CYCLING, SUPPLEMENTS & DAILY CHECK-IN
        if (activeSection == FertilityHomeSection.ALL || activeSection == FertilityHomeSection.DIET_DAILY) {
            FertilityDailyCheckInCard(
                lang = lang,
                phase = analysis.currentPhase,
                todayLogs = todayLogs,
                onAnswerQuestion = { q, option ->
                    onAddLog(
                        DailyLog(
                            journeyType = JourneyType.CONCEIVE.code,
                            logType = q.logType,
                            dateStr = todayIso,
                            timeStr = DateUtilsCompat.nowTime(),
                            title = q.question.take(48),
                            metricValue = option
                        ),
                        tr(lang, "Saved: $option", "दर्ज हो गया: $option")
                    )
                },
                onOpenAiVoice = onOpenAiVoice
            )

            FertilityDietAndSupplementCard(
                lang = lang,
                currentPhase = analysis.currentPhase,
                todayWaterCount = todayWaterCount,
                folicTakenToday = folicTakenToday,
                onAddLog = onAddLog
            )
        }

        // SECTION C: REPORTS OCR + TTS, PARTNER PROFILE, DOCTOR PDF, IVF BRIDGE & PREGNANCY TRANSITION
        if (activeSection == FertilityHomeSection.ALL || activeSection == FertilityHomeSection.COUPLE_REPORTS) {
            FertilityHomeReportAndTtsCard(
                lang = lang,
                ttcReports = ttcReports,
                onLaunchReportCameraFromHome = onLaunchReportCameraFromHome,
                onOpenReports = onOpenReports,
                onSpeakSummary = speakInLang
            )

            // Consented Partner Profile Card
            CareSectionCard(
                title = tr(lang, "Partner Fertility & Semen Report Profile", "पार्टनर फर्टिलिटी व सीमन रिपोर्ट प्रोफ़ाइल"),
                icon = Icons.Filled.People,
                action = {
                    TextButton(
                        onClick = { showPartnerDialog = true },
                        modifier = Modifier.testTag("ttc_edit_partner_btn")
                    ) {
                        Text(tr(lang, "Manage", "संपादित करें"))
                    }
                }
            ) {
                val partnerEnabled = userProfile.partnerSharingConsent && (fertilityProfile?.partnerAccessEnabled == true)
                Text(
                    text = tr(
                        lang,
                        "Partner: ${fertilityProfile?.partnerName?.ifBlank { "Not linked" } ?: "Not linked"} • Sharing Consent: ${if (partnerEnabled) "Enabled" else "Private"}",
                        "पार्टनर: ${fertilityProfile?.partnerName?.ifBlank { "लिंक नहीं" } ?: "लिंक नहीं"} • डेटा साझा सहमति: ${if (partnerEnabled) "सक्रिय" else "निजी"}"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                if (!fertilityProfile?.partnerHistory.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = fertilityProfile.partnerHistory,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPlum
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onLaunchReportCameraFromHome,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = "Scan partner report", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr(lang, "Scan Semen/Lab", "रिपोर्ट स्कैन"), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val res = DoctorSummaryPdfExporter.exportAndSharePdf(
                                context = context,
                                userProfile = userProfile,
                                journeyProfile = fertilityProfile,
                                reports = ttcReports,
                                logs = ttcLogs,
                                reminders = ttcReminders,
                                expenses = emptyList()
                            )
                            onStatusMessage(
                                res.fold(
                                    onSuccess = { tr(lang, "Fertility summary PDF ready to share!", "डॉक्टर समरी PDF तैयार है!") },
                                    onFailure = { it.localizedMessage ?: "PDF export failed" }
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ttc_export_pdf_btn")
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = "Doctor summary PDF", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr(lang, "Doctor PDF", "डॉक्टर PDF"), maxLines = 1)
                    }
                }
            }

            // Optional Bridge to IUI / IVF Support
            CareSectionCard(
                title = tr(lang, "Need Clinical Fertility Support?", "क्या डॉक्टर ने IUI / IVF की सलाह दी है?"),
                icon = Icons.Filled.MedicalServices
            ) {
                Text(
                    text = tr(
                        lang,
                        "If your doctor suggests IUI or IVF, switch smoothly with all cycle logs and reports preserved.",
                        "यदि डॉक्टर ने IUI या IVF उपचार की सलाह दी है, तो अपने सभी पुराने रिकॉर्ड सुरक्षित रखकर अगले सेक्शन में जाएं।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showIvfBridgeDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ttc_to_ivf_btn")
                ) {
                    Text(tr(lang, "Switch to IUI / IVF Care", "IUI / IVF देखभाल शुरू करें"))
                }
            }

            // Confirmed Pregnancy Transition
            CareSectionCard(
                title = tr(lang, "Confirmed Pregnancy?", "गर्भावस्था की पुष्टि हुई?"),
                icon = Icons.Filled.PregnantWoman
            ) {
                Text(
                    text = tr(
                        lang,
                        "We never assume pregnancy from a missed period. Only switch after confirmation — all your fertility history stays preserved.",
                        "हम केवल पीरियड मिस होने से गर्भावस्था नहीं मानते। पुष्टि होने पर ही स्विच करें — आपका पूरा फर्टिलिटी इतिहास सुरक्षित रहेगा।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { showPregTransitionDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ttc_to_pregnant_btn")
                ) {
                    Text(tr(lang, "Transition to I'm Pregnant", "मैं गर्भवती हूँ में बदलें"), color = Color.White)
                }
            }
        }

        MedicalSafetyBanner(
            lang = lang,
            customText = tr(
                lang,
                "Fertility Note: Cycle & ovulation dates are estimates, not guarantees. Never diagnose infertility automatically.",
                "फर्टिलिटी सूचना: साइकिल व ओव्यूलेशन तारीखें केवल अनुमान हैं, गारंटी नहीं। कृपया डॉक्टर से परामर्श लें।"
            )
        )
    }

    if (logDialogDateIso != null) {
        DetailedCycleLogDialog(
            lang = lang,
            initialDateIso = logDialogDateIso!!,
            onDismiss = { logDialogDateIso = null },
            onSave = { entryType, dateStr, metricValue, details, mood ->
                if (entryType == "PERIOD" &&
                    FertilityAndTreatmentCatalog.shouldUpdateLmpFromPeriodLog(
                        existingLmpIso = fertilityProfile?.lmpDate.orEmpty(),
                        loggedDateIso = dateStr,
                        todayIso = todayIso
                    )
                ) {
                    val base = fertilityProfile ?: JourneyProfile(journeyType = JourneyType.CONCEIVE.code)
                    onSaveJourneyProfile(base.copy(lmpDate = dateStr))
                }
                onAddLog(
                    DailyLog(
                        journeyType = JourneyType.CONCEIVE.code,
                        logType = entryType,
                        dateStr = dateStr,
                        timeStr = DateUtilsCompat.nowTime(),
                        title = "$entryType: $metricValue",
                        details = details,
                        metricValue = metricValue,
                        mood = mood
                    ),
                    tr(lang, "Fertility log saved", "फर्टिलिटी रिकॉर्ड सेव हो गया")
                )
                logDialogDateIso = null
            }
        )
    }

    if (showEditProfileDialog) {
        EditFertilityProfileDialog(
            lang = lang,
            profile = fertilityProfile,
            onDismiss = { showEditProfileDialog = false },
            onSave = { updated ->
                onSaveJourneyProfile(updated)
                showEditProfileDialog = false
            }
        )
    }

    if (showPartnerDialog) {
        var pName by remember { mutableStateOf(fertilityProfile?.partnerName.orEmpty()) }
        var pDob by remember { mutableStateOf(fertilityProfile?.partnerDob.orEmpty()) }
        var pHist by remember { mutableStateOf(fertilityProfile?.partnerHistory.orEmpty()) }
        var pConsent by remember {
            mutableStateOf(userProfile.partnerSharingConsent && (fertilityProfile?.partnerAccessEnabled == true))
        }

        AlertDialog(
            onDismissRequest = { showPartnerDialog = false },
            title = { Text(tr(lang, "Partner Profile & Permissions", "पार्टनर प्रोफ़ाइल और अनुमति")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pName,
                        onValueChange = { pName = it },
                        label = { Text(tr(lang, "Partner Name", "पार्टनर का नाम")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    IsoDatePickerField(
                        value = pDob,
                        onValueChange = { pDob = it },
                        label = tr(lang, "Partner DOB (optional)", "जन्म तिथि (वैकल्पिक)"),
                        lang = lang,
                        allowBlank = true,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ttc_partner_dob_input"
                    )
                    OutlinedTextField(
                        value = pHist,
                        onValueChange = { pHist = it },
                        label = { Text(tr(lang, "Medical / Semen Analysis Notes (optional)", "मेडिकल / सीमन रिपोर्ट नोट्स")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = pConsent, onCheckedChange = { pConsent = it })
                        Spacer(Modifier.width(8.dp))
                        Text(tr(lang, "Allow consented partner access", "पार्टनर एक्सेस अनुमति दें"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = pDob.isBlank() || DateUtilsCompat.parseIso(pDob.trim()) != null,
                    onClick = {
                        val base = fertilityProfile ?: JourneyProfile(journeyType = JourneyType.CONCEIVE.code)
                        onToggleGlobalPartnerConsent(pConsent)
                        onSaveJourneyProfile(
                            base.copy(
                                partnerName = pName.trim(),
                                partnerDob = pDob.trim(),
                                partnerHistory = pHist.trim(),
                                partnerAccessEnabled = pConsent
                            )
                        )
                        showPartnerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Text(tr(lang, "Save", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPartnerDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }

    if (showIvfBridgeDialog) {
        IvfBridgeDialog(
            lang = lang,
            currentProfile = fertilityProfile,
            onDismiss = { showIvfBridgeDialog = false },
            onConfirmSwitch = { ivfProfile ->
                onTransitionToIvf(ivfProfile)
                showIvfBridgeDialog = false
            }
        )
    }

    if (showPregTransitionDialog) {
        var newLmp by remember { mutableStateOf(fertilityProfile?.lmpDate?.ifBlank { DateUtilsCompat.todayIso() } ?: DateUtilsCompat.todayIso()) }
        var confirmed by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPregTransitionDialog = false },
            title = { Text(tr(lang, "Confirm Pregnancy Transition", "गर्भावस्था कन्फर्म करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IsoDatePickerField(
                        value = newLmp,
                        onValueChange = { newLmp = it },
                        label = tr(lang, "LMP Date (YYYY-MM-DD)", "आखिरी पीरियड की तारीख"),
                        lang = lang,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "ttc_transition_lmp_input"
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = confirmed, onCheckedChange = { confirmed = it })
                        Text(tr(lang, "Pregnancy confirmed by test/doctor", "टेस्ट/डॉक्टर द्वारा गर्भावस्था की पुष्टि हो चुकी है"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = confirmed && DateUtilsCompat.parseIso(newLmp.trim()) != null,
                    onClick = {
                        val cleanLmp = newLmp.trim()
                        val edd = PregnancyCatalog.calculateProgress(cleanLmp).computedEddDate
                        onConfirmPregnancyTransition(
                            JourneyProfile(
                                journeyType = JourneyType.PREGNANT.code,
                                status = "ACTIVE",
                                doctorName = fertilityProfile?.doctorName.orEmpty(),
                                hospitalName = fertilityProfile?.hospitalName.orEmpty(),
                                lmpDate = cleanLmp,
                                eddDate = edd,
                                pregnancyType = "Single"
                            )
                        )
                        showPregTransitionDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage)
                ) {
                    Text(tr(lang, "Start Pregnancy Care", "प्रेग्नेंसी केयर शुरू करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPregTransitionDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }
}

@Composable
private fun FertilityGlanceTile(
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
