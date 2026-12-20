package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DailyTreatmentQuestion
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.TreatmentProgressSummary
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonLight
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.BrandRoseLight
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

@Composable
fun IvfTreatmentProgressHeroCard(
    lang: AppLang,
    ivfProfile: JourneyProfile?,
    progress: TreatmentProgressSummary,
    localizedStageTitle: String,
    onEditProfile: () -> Unit
) {
    val clinicText = ivfProfile?.hospitalName?.ifBlank {
        tr(lang, "Clinic not set", "क्लिनिक सेट नहीं")
    } ?: tr(lang, "Clinic not set", "क्लिनिक सेट नहीं")
    val doctorText = ivfProfile?.doctorName?.ifBlank { "" } ?: ""

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SoftLavenderBg),
        border = BorderStroke(1.dp, LavenderBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            AsyncImage(
                model = R.drawable.img_fertility_wellness,
                contentDescription = "IUI and IVF care illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            )
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = RoyalPurpleAccent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = tr(
                                    lang,
                                    "${progress.treatmentType} Stage ${progress.stageIndex + 1} of ${progress.totalStages}",
                                    "${progress.treatmentType} चरण ${progress.stageIndex + 1} / ${progress.totalStages}",
                                    "${progress.treatmentType} Stage ${progress.stageIndex + 1}/${progress.totalStages}",
                                    "${progress.treatmentType} टप्पा ${progress.stageIndex + 1}/${progress.totalStages}",
                                    "${progress.treatmentType} ধাপ ${progress.stageIndex + 1}/${progress.totalStages}",
                                    "${progress.treatmentType} நிலை ${progress.stageIndex + 1}/${progress.totalStages}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoyalPurpleDeep,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = localizedStageTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = RoyalPurpleDeep
                        )
                    }
                    IconButton(
                        onClick = onEditProfile,
                        modifier = Modifier.size(48.dp).testTag("ivf_edit_profile_btn")
                    ) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit treatment profile",
                            tint = RoyalPurpleDeep
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                val cycleLine = buildString {
                    if (progress.cycleDayCount != null) {
                        append(
                            tr(
                                lang,
                                "Cycle Day ${progress.cycleDayCount}",
                                "उपचार दिन ${progress.cycleDayCount}",
                                "Cycle Day ${progress.cycleDayCount}"
                            )
                        )
                    } else {
                        append(tr(lang, "Cycle start date pending", "उपचार शुरू तारीख सेट करें"))
                    }
                    append(" • ")
                    append(clinicText)
                    if (doctorText.isNotBlank()) {
                        append(" • Dr. $doctorText")
                    }
                }
                Text(
                    text = cycleLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )

                if (progress.daysSinceTransferOrIui != null) {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WellnessSageLight,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                lang,
                                "${progress.daysSinceTransferOrIui} day(s) post-procedure • Stay calm & follow clinic Beta-hCG test schedule.",
                                "प्रक्रिया को ${progress.daysSinceTransferOrIui} दिन हुए • क्लिनिक द्वारा बताई तारीख पर ही बीटा-hCG टेस्ट करें।"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = WellnessSage,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress.completionFraction },
                    color = RoyalPurpleAccent,
                    trackColor = Color.White,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                )
            }
        }
    }

    if (ivfProfile == null || ivfProfile.treatmentStartDate.isBlank() || ivfProfile.hospitalName.isBlank()) {
        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WarmAmberLight,
            border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("ivf_missing_setup_banner")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(12.dp)
            ) {
                Icon(Icons.Filled.Warning, contentDescription = "Setup treatment profile", tint = AlertCrimson, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr(
                        lang,
                        "Set your clinic name, doctor, & cycle start date for accurate day counts & emergency cards.",
                        "सटीक उपचार दिन और क्लिनिक कार्ड के लिए अपनी क्लिनिक, डॉक्टर व साइकिल शुरू तारीख सेट करें।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onEditProfile,
                    modifier = Modifier.testTag("ivf_quick_setup_btn")
                ) {
                    Text(tr(lang, "Setup", "सेट करें"))
                }
            }
        }
    }
}

@Composable
fun IvfMedicationInjectionAndOhssCard(
    lang: AppLang,
    treatmentType: String,
    todayLogs: List<DailyLog>,
    activeMedReminders: List<CareReminder>,
    hydrationTarget: Int,
    onLogInjectionOrMed: () -> Unit,
    onAddWaterGlass: () -> Unit,
    onOpenEmergencySos: () -> Unit,
    onOpenQuickAlarm: () -> Unit = {}
) {
    val todayWaterCount = remember(todayLogs) {
        todayLogs.count { it.logType.equals("WATER", ignoreCase = true) }
    }
    val todayMedCount = remember(todayLogs) {
        todayLogs.count {
            it.logType.equals("INJECTION", ignoreCase = true) || it.logType.equals("MEDICINE", ignoreCase = true)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ivf_med_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ohss_alert_pulse"
    )

    CareSectionCard(
        title = tr(
            lang,
            "Hormone Schedule, Hydration & Safety Watch",
            "दवा / इंजेक्शन शेड्यूल, पानी व सुरक्षा निगरानी",
            "Injections, Hydration & Safety",
            "औषधे, पाणी व सुरक्षा तपासणी",
            "ইনজেকশন, জল ও নিরাপত্তা",
            "மருந்து, தண்ணீர் & பாதுகாப்பு"
        ),
        icon = Icons.Filled.Medication,
        action = {
            TextButton(onClick = onLogInjectionOrMed, modifier = Modifier.testTag("ivf_log_med_action_btn")) {
                Text(tr(lang, "+ Log Dose", "+ खुराक लिखें"))
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftLavenderBg,
                border = BorderStroke(1.dp, LavenderBorder),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = tr(lang, "Today's Doses", "आज की दवा / इंजेक्शन"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedPlum
                    )
                    Text(
                        text = "$todayMedCount logged",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = RoyalPurpleDeep
                    )
                    Text(
                        text = tr(lang, "Clinic-prescribed only", "केवल डॉक्टर की बताई"),
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalPurpleAccent
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WellnessSageLight,
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = tr(lang, "Electrolyte / Water", "इलेक्ट्रोलाइट / पानी"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedPlum
                    )
                    Text(
                        text = "$todayWaterCount / $hydrationTarget",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = WellnessSage
                    )
                    Text(
                        text = tr(lang, "Helps comfort & recovery", "सूजन से बचाव में सहायक"),
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepPlumInk
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onLogInjectionOrMed,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ivf_log_injection_btn")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Log prescribed injection", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(lang, "Log $treatmentType Dose", "इंजेक्शन दर्ज"), color = Color.White, maxLines = 1)
            }
            OutlinedButton(
                onClick = onAddWaterGlass,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(0.9f).heightIn(min = 48.dp).testTag("ivf_med_water_btn")
            ) {
                Icon(Icons.Filled.LocalDrink, contentDescription = "Add water", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(lang, "+1 Water", "+1 पानी"), maxLines = 1)
            }
        }

        if (activeMedReminders.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr(lang, "Scheduled $treatmentType Reminders:", "निर्धारित $treatmentType रिमाइंडर:"),
                style = MaterialTheme.typography.labelMedium,
                color = DeepPlumInk
            )
            activeMedReminders.take(3).forEach { rem ->
                Text(
                    text = "• ${rem.title} (${rem.scheduleText})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onOpenQuickAlarm,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ivf_med_quick_alarm_btn")
        ) {
            Icon(Icons.Filled.AlarmAdd, contentDescription = "Set hormone alarm", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                tr(
                    lang,
                    "1-Tap Set Hormone / Trigger Alarm",
                    "1-टैप दवा / ट्रिगर अलार्म लगाएं",
                    "1-Tap Hormone / Trigger Alarm",
                    "१-टॅप हार्मोन / ट्रिगर अलार्म",
                    "১-ট্যাপ হরমোন / ট্রিগার অ্যালার্ম",
                    "1-தட்டு ஹார்மோன் / டிரிகர் அலாரம்"
                ),
                maxLines = 1
            )
        }

        Spacer(Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AlertCrimsonLight.copy(alpha = pulseAlpha),
            border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "OHSS & Urgent Red-Flag Check", "OHSS व आपातकालीन चेतावनी"),
                        style = MaterialTheme.typography.labelLarge,
                        color = AlertCrimson
                    )
                    Text(
                        text = tr(
                            lang,
                            "Severe tummy swelling/pain, breathlessness, vomiting, fever, or heavy bleeding -> call your IVF clinic immediately.",
                            "पेट में तेज सूजन/दर्द, सांस फूलना, लगातार उल्टी, बुखार या तेज ब्लीडिंग होने पर तुरंत क्लिनिक/SOS पर कॉल करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepPlumInk
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onOpenEmergencySos,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("ivf_ohss_sos_btn")
                ) {
                    Icon(Icons.Filled.Emergency, contentDescription = "Emergency SOS", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SOS", color = AlertCrimson, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun FollicleAndBetaHcgTrackerCard(
    lang: AppLang,
    ivfLogs: List<DailyLog>,
    onOpenLogScanDialog: () -> Unit
) {
    val metrics = remember(ivfLogs) {
        FertilityAndTreatmentCatalog.extractFollicleAndHormoneMetrics(ivfLogs)
    }
    val scanMetrics = remember(metrics) { metrics.filter { it.kind == "SCAN" } }
    val latestBeta = remember(metrics) { metrics.lastOrNull { it.kind == "BETA_HCG" } }
    val latestScan = scanMetrics.lastOrNull()
    val betaDoubling = remember(ivfLogs) {
        FertilityAndTreatmentCatalog.computeBetaHcgDoublingSummary(ivfLogs)
    }

    CareSectionCard(
        title = tr(
            lang,
            "Bilateral Follicles, Lining & Beta-hCG",
            "बायाँ-दायाँ फॉलिकल, लाइनिंग व बीटा-hCG",
            "Bilateral Follicles, ET & Beta-hCG",
            "फॉलिकल, आवरण व बीटा-hCG",
            "ফলিকল, লাইনিং ও বিটা-hCG",
            "கருமுட்டை, உள்வரி & பீட்டா-hCG"
        ),
        icon = Icons.Filled.Biotech,
        action = {
            TextButton(onClick = onOpenLogScanDialog, modifier = Modifier.testTag("ivf_add_scan_metric_btn")) {
                Text(tr(lang, "+ Log Scan", "+ स्कैन लिखें"))
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Surface(shape = RoundedCornerShape(12.dp), color = SoftLavenderBg, modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(tr(lang, "Lining (ET)", "लाइनिंग (ET)"), style = MaterialTheme.typography.labelSmall, color = MutedPlum)
                    Text(
                        text = latestScan?.liningMm?.let { "$it mm" } ?: "${scanMetrics.size} scans",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = RoyalPurpleDeep,
                        maxLines = 1
                    )
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = BrandRoseLight, modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(tr(lang, "Lead Follicle", "ताज़ा स्कैन"), style = MaterialTheme.typography.labelSmall, color = MutedPlum)
                    Text(
                        text = latestScan?.label ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandRose,
                        maxLines = 1
                    )
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = WellnessSageLight, modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(tr(lang, "Beta-hCG", "बीटा-hCG"), style = MaterialTheme.typography.labelSmall, color = MutedPlum)
                    Text(
                        text = latestBeta?.label ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = WellnessSage,
                        maxLines = 1
                    )
                }
            }
        }

        if (latestScan != null &&
            (latestScan.rightOvarySummary.isNotBlank() || latestScan.leftOvarySummary.isNotBlank() || latestScan.liningPattern.isNotBlank())
        ) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SoftLavenderBg,
                border = BorderStroke(1.dp, LavenderBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (latestScan.rightOvarySummary.isNotBlank() || latestScan.leftOvarySummary.isNotBlank()) {
                        Text(
                            text = tr(
                                lang,
                                "Right Ovary: ${latestScan.rightOvarySummary.ifBlank { "—" }} | Left Ovary: ${latestScan.leftOvarySummary.ifBlank { "—" }}",
                                "दायाँ अंडाशय: ${latestScan.rightOvarySummary.ifBlank { "—" }} | बायाँ: ${latestScan.leftOvarySummary.ifBlank { "—" }}"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = DeepPlumInk
                        )
                    }
                    if (latestScan.liningMm != null || latestScan.liningPattern.isNotBlank()) {
                        Text(
                            text = tr(
                                lang,
                                "Uterine Lining: ${latestScan.liningMm?.let { "$it mm" } ?: "—"} ${latestScan.liningPattern}".trim(),
                                "गर्भाशय लाइनिंग: ${latestScan.liningMm?.let { "$it mm" } ?: "—"} ${latestScan.liningPattern}".trim()
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalPurpleAccent
                        )
                    }
                }
            }
        }

        if (betaDoubling != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WellnessSageLight,
                border = BorderStroke(1.dp, WellnessSage.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("ivf_beta_doubling_card")
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val dblHeadline = if (betaDoubling.doublingTimeHours != null && betaDoubling.changePercent != null) {
                        tr(
                            lang,
                            "Beta-hCG Trend: ${betaDoubling.previousValue?.toInt()} → ${betaDoubling.latestValue.toInt()} mIU/mL (+${betaDoubling.changePercent.toInt()}%, ~${betaDoubling.doublingTimeHours.toInt()}h doubling)",
                            "बीटा-hCG ट्रेंड: ${betaDoubling.previousValue?.toInt()} → ${betaDoubling.latestValue.toInt()} mIU/mL (+${betaDoubling.changePercent.toInt()}%, ~${betaDoubling.doublingTimeHours.toInt()} घंटे में दोगुना)"
                        )
                    } else if (betaDoubling.changePercent != null) {
                        tr(
                            lang,
                            "Beta-hCG Change: ${betaDoubling.previousValue?.toInt()} → ${betaDoubling.latestValue.toInt()} (${betaDoubling.changePercent.toInt()}%)",
                            "बीटा-hCG बदलाव: ${betaDoubling.previousValue?.toInt()} → ${betaDoubling.latestValue.toInt()}"
                        )
                    } else {
                        tr(
                            lang,
                            "1st Beta-hCG Saved (${betaDoubling.latestValue.toInt()} mIU/mL) — log 48h repeat result to see doubling rate.",
                            "पहली बीटा-hCG (${betaDoubling.latestValue.toInt()} mIU/mL) सेव — 48 घंटे बाद अगली रिपोर्ट जोड़कर बढ़त देखें।"
                        )
                    }
                    Text(dblHeadline, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = DeepPlumInk)
                    Text(
                        text = tr(
                            lang,
                            "Educational tracking only — always share serial Beta-hCG reports with your doctor for confirmation.",
                            "यह केवल गणितीय रिकॉर्ड है — अंतिम मूल्यांकन हमेशा अपने क्लिनिक डॉक्टर से ही कराएं।"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedPlum
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (scanMetrics.size >= 2) {
            val minV = (scanMetrics.minOf { it.primaryValue } - 2f).coerceAtLeast(0f)
            val maxV = (scanMetrics.maxOf { it.primaryValue } + 2f).coerceAtLeast(minV + 4f)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SoftLavenderBg)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                val w = size.width
                val h = size.height
                val range = (maxV - minV).coerceAtLeast(1f)
                val pts = scanMetrics.mapIndexed { idx, m ->
                    val x = (idx.toFloat() / (scanMetrics.size - 1)) * w
                    val y = h - ((m.primaryValue - minV) / range) * h
                    Offset(x, y.coerceIn(4f, h - 4f))
                }
                val path = Path()
                pts.forEachIndexed { i, off -> if (i == 0) path.moveTo(off.x, off.y) else path.lineTo(off.x, off.y) }
                drawPath(path, color = RoyalPurpleAccent, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                pts.forEach { off ->
                    drawCircle(Color.White, radius = 6.dp.toPx(), center = off)
                    drawCircle(BrandRose, radius = 4.dp.toPx(), center = off)
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        if (metrics.isEmpty()) {
            Text(
                text = tr(
                    lang,
                    "Record Right & Left ovary follicle sizes, uterine lining (ET mm), or clinic Beta-hCG results here.",
                    "क्लिनिक अल्ट्रासाउंड में दायाँ-बायाँ अंडाशय फॉलिकल साइज, लाइनिंग (mm) या बीटा-hCG रिपोर्ट यहाँ सेव करें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )
        } else {
            metrics.takeLast(4).reversed().forEach { m ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                ) {
                    val liningSuffix = m.liningMm?.let { " (ET ${it}mm)" } ?: ""
                    Text(
                        text = "• ${DateUtilsCompat.formatDisplay(m.dateStr)}: ${m.label}$liningSuffix",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepPlumInk,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = m.kind,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalPurpleAccent
                    )
                }
            }
        }
    }
}

@Composable
fun IvfDailyCheckInCard(
    lang: AppLang,
    treatmentType: String,
    stageOrder: Int,
    todayLogs: List<DailyLog>,
    onAnswerQuestion: (DailyTreatmentQuestion, String) -> Unit,
    onOpenAiVoice: () -> Unit
) {
    val answeredTopics = remember(todayLogs) {
        buildSet {
            if (todayLogs.any { it.logType.equals("INJECTION", ignoreCase = true) || it.logType.equals("MEDICINE", ignoreCase = true) }) {
                add("meds_taken_today")
            }
            if (todayLogs.any { it.logType.equals("MEAL", ignoreCase = true) }) {
                add("hydration_protein_today")
            }
            if (todayLogs.any { it.logType.equals("SYMPTOM", ignoreCase = true) }) {
                add("symptoms_ohss_today")
            }
        }
    }
    val nextQ = remember(treatmentType, stageOrder, answeredTopics, lang) {
        FertilityAndTreatmentCatalog.getDailyTreatmentQuestion(
            treatmentType = treatmentType,
            stageOrder = stageOrder,
            answeredTopicsToday = answeredTopics,
            lang = lang
        )
    }

    CareSectionCard(
        title = tr(
            lang,
            "Daily $treatmentType Care Check-In",
            "दैनिक $treatmentType देखभाल सवाल",
            "Daily $treatmentType Care Check-In",
            "दैनिक $treatmentType काळजी तपासणी",
            "দৈনিক $treatmentType যত্ন চেক-ইন",
            "தினசரி $treatmentType பராமரிப்பு"
        ),
        icon = Icons.Filled.Quiz
    ) {
        if (nextQ == null) {
            Text(
                text = tr(
                    lang,
                    "Today's medicines, diet & symptom check-in is saved! Talk to $treatmentType AI anytime if you feel anxious.",
                    "आज के सभी $treatmentType चेक-इन सेव हो चुके हैं! मन शांत रखने या किसी सवाल के लिए AI से बात करें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = WellnessSage
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenAiVoice,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text(tr(lang, "Talk to $treatmentType AI", "$treatmentType AI से बात करें"))
            }
        } else {
            Text(
                text = nextQ.question,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = DeepPlumInk
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                nextQ.quickOptions.forEach { opt ->
                    Button(
                        onClick = { onAnswerQuestion(nextQ, opt) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(opt, color = Color.White, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
fun IvfDietAndHydrationPlanCard(
    lang: AppLang,
    stageOrder: Int,
    onLogProteinMeal: (String) -> Unit,
    treatmentType: String = "IVF"
) {
    var isVeg by remember { mutableStateOf(true) }
    val plan = remember(stageOrder, isVeg, lang, treatmentType) {
        FertilityAndTreatmentCatalog.getTreatmentDietPlan(stageOrder, isVeg, lang, treatmentType)
    }

    CareSectionCard(
        title = tr(
            lang,
            "Phase Diet & Protein Plan",
            "उपचार चरण अनुसार प्रोटीन व डाइट प्लान",
            "Phase Diet & Protein Plan",
            "टप्प्यानुसार प्रथिने आहार",
            "ধাপ অনুযায়ী প্রোটিন ডায়েট",
            "சிகிச்சை நிலை புரத உணவு"
        ),
        icon = Icons.Filled.RestaurantMenu
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = plan.phaseLabel,
                style = MaterialTheme.typography.labelLarge,
                color = RoyalPurpleDeep,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = isVeg, onClick = { isVeg = true }, label = { Text(tr(lang, "Veg", "शाकाहारी")) })
                FilterChip(selected = !isVeg, onClick = { isVeg = false }, label = { Text(tr(lang, "Non-Veg", "मांसाहारी")) })
            }
        }

        Surface(shape = RoundedCornerShape(12.dp), color = WellnessSageLight, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = plan.proteinFocusNote,
                style = MaterialTheme.typography.bodySmall,
                color = DeepPlumInk,
                modifier = Modifier.padding(10.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        IvfMealRow(tr(lang, "Morning", "सुबह"), plan.morning)
        IvfMealRow(tr(lang, "Breakfast", "नाश्ता"), plan.breakfast)
        IvfMealRow(tr(lang, "Lunch", "दोपहर"), plan.lunch)
        IvfMealRow(tr(lang, "Evening", "शाम"), plan.eveningSnack)
        IvfMealRow(tr(lang, "Dinner", "रात"), plan.dinner)

        Spacer(Modifier.height(8.dp))
        Surface(shape = RoundedCornerShape(10.dp), color = WarmAmberLight, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = plan.safetyReminder,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF5C3400),
                modifier = Modifier.padding(8.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onLogProteinMeal(plan.phaseLabel) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ivf_log_meal_btn")
        ) {
            Text(tr(lang, "Mark High-Protein Meal Taken", "आज का प्रोटीन आहार दर्ज करें"))
        }
    }
}

@Composable
private fun IvfMealRow(label: String, text: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text("$label: ", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RoyalPurpleDeep)
        Text(text, style = MaterialTheme.typography.bodySmall, color = DeepPlumInk)
    }
}

@Composable
fun IvfHomeReportAndTtsCard(
    lang: AppLang,
    treatmentType: String,
    ivfReports: List<MedicalReport>,
    onLaunchReportCameraFromHome: () -> Unit,
    onOpenReports: () -> Unit,
    onSpeakSummary: (String) -> Unit
) {
    val latest = ivfReports.firstOrNull()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SoftLavenderBg,
        border = BorderStroke(1.dp, LavenderBorder),
        modifier = Modifier.fillMaxWidth().testTag("ivf_home_check_report_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = tr(
                    lang,
                    "Check $treatmentType Prescriptions, Embryo & Beta-hCG Reports",
                    "$treatmentType पर्चा, स्कैन, एम्ब्रियो व बीटा-hCG रिपोर्ट जाँचें",
                    "$treatmentType Reports & Prescriptions Check Karein",
                    "$treatmentType प्रिस्क्रिप्शन व रिपोर्ट तपासा",
                    "$treatmentType প্রেসক্রিপশন ও রিপোর্ট দেখুন",
                    "$treatmentType மருந்துச்சீட்டு & அறிக்கைகளைப் பார்"
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = RoyalPurpleDeep
            )
            Text(
                text = tr(
                    lang,
                    "Scan prescriptions, follicular scan sheets, embryo summary, or Beta-hCG lab slips (${ivfReports.size} saved) & listen in your language.",
                    "दवा पर्चा, फॉलिक्युलर स्कैन या बीटा-hCG लैब रिपोर्ट (${ivfReports.size} सेव) फोटो खींचकर जांचें या बोलकर सुनें।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )

            if (latest != null) {
                val summary = if (lang == AppLang.HI || lang == AppLang.MR) {
                    latest.summaryHindi.ifBlank { latest.summaryEnglish }
                } else {
                    latest.summaryEnglish.ifBlank { latest.summaryHindi }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, LavenderBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${latest.title} (${DateUtilsCompat.formatDisplay(latest.reportDate)})",
                                style = MaterialTheme.typography.labelLarge,
                                color = DeepPlumInk,
                                modifier = Modifier.weight(1f)
                            )
                            if (summary.isNotBlank()) {
                                IconButton(
                                    onClick = { onSpeakSummary(summary) },
                                    modifier = Modifier.size(48.dp).testTag("ivf_home_read_report_tts")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Listen to latest treatment report",
                                        tint = RoyalPurpleAccent
                                    )
                                }
                            }
                        }
                        if (summary.isNotBlank()) {
                            Text(
                                text = summary.take(180) + if (summary.length > 180) "…" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedPlum
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onLaunchReportCameraFromHome,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ivf_home_camera_report_btn")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Scan treatment report", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "Check Report", "रिपोर्ट जाँचें", "Report Jachein"), color = Color.White, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenReports,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("ivf_reports_btn")
                ) {
                    Icon(Icons.Filled.Description, contentDescription = "All treatment reports", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "All (${ivfReports.size})", "सभी (${ivfReports.size})"), maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun EditIvfProfileDialog(
    lang: AppLang,
    profile: JourneyProfile?,
    onDismiss: () -> Unit,
    onSave: (JourneyProfile) -> Unit
) {
    var treatmentType by remember { mutableStateOf(profile?.treatmentType?.ifBlank { "IVF" } ?: "IVF") }
    var firstCycle by remember { mutableStateOf(profile?.firstTreatment != false) }
    var startDate by remember { mutableStateOf(profile?.treatmentStartDate?.ifBlank { DateUtilsCompat.todayIso() } ?: DateUtilsCompat.todayIso()) }
    var doctorName by remember { mutableStateOf(profile?.doctorName.orEmpty()) }
    var hospitalName by remember { mutableStateOf(profile?.hospitalName.orEmpty()) }
    var prevHistory by remember { mutableStateOf(profile?.previousTreatmentHistory.orEmpty()) }

    val availableStages = remember(treatmentType) {
        FertilityAndTreatmentCatalog.stagesFor(treatmentType)
    }
    var selectedStage by remember(treatmentType) {
        val existing = profile?.currentStage.orEmpty()
        mutableStateOf(
            availableStages.firstOrNull { it.titleEn.equals(existing, ignoreCase = true) }?.titleEn
                ?: availableStages.first().titleEn
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Edit IUI / IVF / FET Profile", "IUI / IVF / FET प्रोफ़ाइल बदलें")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("IVF", "IUI", "FET").forEach { option ->
                        FilterChip(
                            selected = treatmentType == option,
                            onClick = { treatmentType = option },
                            label = { Text(option) },
                            modifier = Modifier.testTag("ivf_protocol_chip_${option.lowercase()}")
                        )
                    }
                }
                IsoDatePickerField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = tr(lang, "Cycle Start Date (YYYY-MM-DD)", "साइकिल शुरू तारीख (YYYY-MM-DD)"),
                    lang = lang,
                    testTag = "edit_ivf_start_date_input",
                    modifier = Modifier.fillMaxWidth()
                )
                Text(tr(lang, "Current Stage", "वर्तमान चरण"), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    availableStages.forEach { st ->
                        FilterChip(
                            selected = selectedStage == st.titleEn,
                            onClick = { selectedStage = st.titleEn },
                            label = { Text("${st.order}. ${st.localizedTitle(lang)}", maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text(tr(lang, "Treating Doctor Name", "डॉक्टर का नाम")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = hospitalName,
                    onValueChange = { hospitalName = it },
                    label = { Text(tr(lang, "IVF / Fertility Centre", "IVF क्लिनिक / अस्पताल")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = firstCycle, onCheckedChange = { firstCycle = it })
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (firstCycle) tr(lang, "First Treatment Cycle", "पहला उपचार चक्र")
                        else tr(lang, "Follow-up / Repeat Cycle", "दूसरा / फॉलो-अप चक्र"),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                OutlinedTextField(
                    value = prevHistory,
                    onValueChange = { prevHistory = it },
                    label = { Text(tr(lang, "Previous Cycle / Frozen Embryo Notes", "पिछले चक्र / फ्रोजन एम्ब्रियो नोट्स")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = DateUtilsCompat.parseIso(startDate.trim()) != null,
                onClick = {
                    val base = profile ?: JourneyProfile(journeyType = JourneyType.IVF_IUI.code)
                    onSave(
                        base.copy(
                            treatmentType = treatmentType,
                            firstTreatment = firstCycle,
                            currentStage = selectedStage,
                            treatmentStartDate = startDate.trim(),
                            doctorName = doctorName.trim(),
                            hospitalName = hospitalName.trim(),
                            previousTreatmentHistory = prevHistory.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
            ) {
                Text(tr(lang, "Save", "सेव करें"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Cancel", "रद्द")) }
        }
    )
}

@Composable
fun LogTreatmentMetricDialog(
    lang: AppLang,
    initialType: String = "INJECTION",
    initialDateIso: String = DateUtilsCompat.todayIso(),
    onDismiss: () -> Unit,
    onSave: (entryType: String, dateStr: String, metricValue: String, details: String) -> Unit
) {
    var entryType by remember(initialType) { mutableStateOf(initialType) }
    var dateStr by remember(initialDateIso) { mutableStateOf(initialDateIso.ifBlank { DateUtilsCompat.todayIso() }) }
    var primaryInput by remember { mutableStateOf("") }
    var rightOvaryInput by remember { mutableStateOf("") }
    var leftOvaryInput by remember { mutableStateOf("") }
    var liningMmInput by remember { mutableStateOf("") }
    var trilaminarPattern by remember { mutableStateOf(true) }
    var detailsInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(lang, "Log Dose, Scan or Beta-hCG", "दवा, स्कैन या बीटा-hCG दर्ज करें")) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    listOf("INJECTION", "SCAN_FOLLICLE", "BETA_HCG", "HORMONE", "SYMPTOM").forEach { t ->
                        FilterChip(
                            selected = entryType == t,
                            onClick = { entryType = t },
                            label = {
                                Text(
                                    when (t) {
                                        "SCAN_FOLLICLE" -> tr(lang, "Scan (mm)", "स्कैन (mm)")
                                        "BETA_HCG" -> "Beta-hCG"
                                        "INJECTION" -> tr(lang, "Dose/Inj", "दवा/इंजेक्शन")
                                        "HORMONE" -> "E2 / P4"
                                        else -> tr(lang, "Symptom", "लक्षण")
                                    },
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
                IsoDatePickerField(
                    value = dateStr,
                    onValueChange = { dateStr = it },
                    label = tr(lang, "Date (YYYY-MM-DD)", "तारीख"),
                    lang = lang,
                    testTag = "ivf_metric_date_input",
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = primaryInput,
                    onValueChange = { primaryInput = it },
                    label = {
                        Text(
                            when (entryType) {
                                "SCAN_FOLLICLE" -> tr(lang, "Lead Follicle Size (e.g., 18 mm)", "मुख्य फॉलिकल साइज (जैसे 18 mm)")
                                "BETA_HCG" -> tr(lang, "Beta-hCG Reading (e.g., 145 mIU/mL)", "बीटा-hCG मान (जैसे 145 mIU/mL)")
                                "INJECTION" -> tr(lang, "Prescribed Medicine / Injection Name", "डॉक्टर की बताई दवा / इंजेक्शन नाम")
                                "HORMONE" -> tr(lang, "Hormone Result (e.g., E2 1200 pg/mL)", "हार्मोन मान (जैसे E2 1200 pg/mL)")
                                else -> tr(lang, "How do you feel? (Bloating / Calm / Pain)", "कैसा महसूस हो रहा है?")
                            }
                        )
                    },
                    keyboardOptions = if (entryType == "BETA_HCG") KeyboardOptions(keyboardType = KeyboardType.Text) else KeyboardOptions.Default,
                    modifier = Modifier.fillMaxWidth()
                )
                if (entryType == "SCAN_FOLLICLE") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = rightOvaryInput,
                            onValueChange = { rightOvaryInput = it },
                            label = { Text(tr(lang, "Right Ovary", "दायाँ अंडाशय")) },
                            placeholder = { Text("18, 15mm") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = leftOvaryInput,
                            onValueChange = { leftOvaryInput = it },
                            label = { Text(tr(lang, "Left Ovary", "बायाँ अंडाशय")) },
                            placeholder = { Text("17, 14mm") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = liningMmInput,
                        onValueChange = { liningMmInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(tr(lang, "Endometrial Lining ET (mm)", "गर्भाशय लाइनिंग मोटाई (mm)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = trilaminarPattern,
                            onClick = { trilaminarPattern = true },
                            label = { Text(tr(lang, "Trilaminar", "ट्रायलॅमिनर")) }
                        )
                        FilterChip(
                            selected = !trilaminarPattern,
                            onClick = { trilaminarPattern = false },
                            label = { Text(tr(lang, "Regular", "सामान्य")) }
                        )
                    }
                }
                OutlinedTextField(
                    value = detailsInput,
                    onValueChange = { detailsInput = it },
                    label = { Text(tr(lang, "Clinic Notes / Side Effects (optional)", "नोट्स / समय (वैकल्पिक)")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = DateUtilsCompat.parseIso(dateStr.trim()) != null,
                onClick = {
                    val value = primaryInput.ifBlank {
                        when (entryType) {
                            "INJECTION" -> tr(lang, "Prescribed Dose Taken", "खुराक ली गई")
                            "SCAN_FOLLICLE" -> if (liningMmInput.isNotBlank()) "ET ${liningMmInput}mm" else "18 mm"
                            "BETA_HCG" -> "Pending review"
                            else -> "Logged"
                        }
                    }
                    val finalDetails = if (entryType == "SCAN_FOLLICLE" &&
                        (rightOvaryInput.isNotBlank() || leftOvaryInput.isNotBlank() || liningMmInput.isNotBlank())
                    ) {
                        FertilityAndTreatmentCatalog.encodeFollicleScanDetails(
                            leadMm = value,
                            rightOvary = rightOvaryInput,
                            leftOvary = leftOvaryInput,
                            liningMm = liningMmInput,
                            liningPattern = if (trilaminarPattern) "Trilaminar" else "Regular",
                            extraNote = detailsInput
                        )
                    } else {
                        detailsInput.trim()
                    }
                    onSave(entryType, dateStr.trim(), value.trim(), finalDetails)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
            ) {
                Text(tr(lang, "Save", "सेव करें"), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(lang, "Cancel", "रद्द")) }
        }
    )
}
