package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CycleArchiveSummary
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.ui.theme.BrandRose
import com.example.ui.theme.BrandRoseLight
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.RoyalPurpleAccent
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SoftLavenderBg
import com.example.ui.theme.WellnessSage
import com.example.ui.theme.WellnessSageLight

@Composable
fun CycleArchiveComparisonCard(
    lang: AppLang,
    treatmentType: String,
    treatmentStartDate: String,
    ivfLogs: List<DailyLog>,
    totalSpentInr: Double,
    onArchiveCurrentCycle: (cycleLabel: String, outcomeNote: String, embryoSummary: String) -> Unit
) {
    val archives = remember(ivfLogs) { FertilityAndTreatmentCatalog.extractArchivedCycles(ivfLogs) }
    val currentEmbryo = remember(ivfLogs) { FertilityAndTreatmentCatalog.extractEmbryoFunnelSummary(ivfLogs) }
    var showArchiveDialog by remember { mutableStateOf(false) }

    CareSectionCard(
        title = tr(
            lang,
            "Multi-Cycle Archive & Side-by-Side History",
            "पिछले साइकिल तुलना व इतिहास (Cycle Archive)",
            "Multi-Cycle Archive & Compare",
            "मागील सायकल तुलना",
            "পূর্ববর্তী চক্র ও তুলনা",
            "கடந்த சுழற்சி ஒப்பீடு"
        ),
        icon = Icons.Filled.CompareArrows,
        action = {
            TextButton(
                onClick = { showArchiveDialog = true },
                modifier = Modifier.testTag("ivf_archive_cycle_btn")
            ) {
                Text(tr(lang, "+ Archive", "+ सेव करें"))
            }
        }
    ) {
        if (archives.isEmpty()) {
            Text(
                text = tr(
                    lang,
                    "Keep a clean snapshot of each IVF, IUI, or FET cycle (eggs retrieved, frozen embryos, outcome & spend) so your doctor can compare cycles anytime.",
                    "हर IUI, IVF या FET चक्र का सारांश (अंडे, फ्रोजन एम्ब्रियो, खर्च व परिणाम) यहाँ सेव करें ताकि भविष्य में तुलना आसान रहे।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MutedPlum
            )
        } else {
            archives.take(4).forEach { cyc: CycleArchiveSummary ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SoftLavenderBg,
                    border = BorderStroke(1.dp, LavenderBorder),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${cyc.cycleLabel} (${cyc.treatmentType})",
                                style = MaterialTheme.typography.titleSmall,
                                color = RoyalPurpleDeep
                            )
                            Text(
                                text = "₹${cyc.totalSpendInr.toInt()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = WellnessSage
                            )
                        }
                        Text(
                            text = "${DateUtilsCompat.formatDisplay(cyc.startDate)} → ${DateUtilsCompat.formatDisplay(cyc.endDate)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedPlum
                        )
                        if (cyc.embryoSummary.isNotBlank()) {
                            Text(cyc.embryoSummary, style = MaterialTheme.typography.bodySmall, color = DeepPlumInk)
                        }
                        if (cyc.outcomeNote.isNotBlank()) {
                            Text(
                                text = tr(lang, "Outcome / Note: ${cyc.outcomeNote}", "परिणाम / नोट: ${cyc.outcomeNote}"),
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalPurpleAccent
                            )
                        }
                    }
                }
            }
        }
    }

    if (showArchiveDialog) {
        val defaultEmbryoStr = if (currentEmbryo.hasAnyData) {
            "Eggs=${currentEmbryo.eggsRetrieved}, M2=${currentEmbryo.matureM2}, Day5=${currentEmbryo.day5Blastocysts}, Frozen=${currentEmbryo.frozenEmbryos}"
        } else ""
        var cycleLabel by remember { mutableStateOf("Cycle #${archives.size + 1} ($treatmentType)") }
        var outcomeNote by remember { mutableStateOf("Frozen embryos stored") }
        var embryoNote by remember { mutableStateOf(defaultEmbryoStr) }

        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text(tr(lang, "Save Cycle Snapshot", "वर्तमान चक्र सारांश सेव करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cycleLabel,
                        onValueChange = { cycleLabel = it },
                        label = { Text(tr(lang, "Cycle Label (e.g. Cycle #1 IVF)", "चक्र का नाम")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = embryoNote,
                        onValueChange = { embryoNote = it },
                        label = { Text(tr(lang, "Embryo / Follicle Summary", "फॉलिकल / एम्ब्रियो विवरण")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            tr(lang, "Positive Beta", "पॉजिटिव बीटा"),
                            tr(lang, "Freeze-All (FET)", "फ्रोजन FET"),
                            tr(lang, "Try Next Cycle", "अगला प्रयास")
                        ).forEach { opt ->
                            FilterChip(selected = outcomeNote == opt, onClick = { outcomeNote = opt }, label = { Text(opt, maxLines = 1) })
                        }
                    }
                    OutlinedTextField(
                        value = outcomeNote,
                        onValueChange = { outcomeNote = it },
                        label = { Text(tr(lang, "Outcome / Doctor Debrief Note", "डॉक्टर समीक्षा नोट")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = tr(
                            lang,
                            "Start: ${treatmentStartDate.ifBlank { DateUtilsCompat.todayIso() }} • Spend: ₹${totalSpentInr.toInt()}",
                            "शुरू: ${treatmentStartDate.ifBlank { DateUtilsCompat.todayIso() }} • कुल खर्च: ₹${totalSpentInr.toInt()}"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedPlum
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (cycleLabel.isNotBlank()) {
                            onArchiveCurrentCycle(cycleLabel.trim(), outcomeNote.trim(), embryoNote.trim())
                            showArchiveDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Text(tr(lang, "Save Snapshot", "सेव करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showArchiveDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }
}

@Composable
fun TwwPrivacyAndCompassionateSupportCard(
    lang: AppLang,
    treatmentType: String,
    stageOrder: Int,
    onOpenAiVoice: () -> Unit
) {
    var privacyGuardOn by remember { mutableStateOf(true) }
    var showCompassionateDialog by remember { mutableStateOf(false) }

    val (affirmation, tips) = remember(treatmentType, stageOrder, lang) {
        FertilityAndTreatmentCatalog.getTwwAffirmationAndPrivacyTips(treatmentType, stageOrder, lang)
    }

    CareSectionCard(
        title = tr(
            lang,
            "2-Week Wait Peace & Emotional Care",
            "प्रतीक्षा अवधि शांति, निजता व मानसिक सहयोग",
            "TWW Privacy & Emotional Care",
            "प्रतीक्षा काळ शांतता व मानसिक आधार",
            "অপেক্ষার সময় মানসিক যত্ন ও গোপনীয়তা",
            "காத்திருப்பு கால அமைதி & மனநல ஆதரவு"
        ),
        icon = Icons.Filled.Favorite
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = BrandRoseLight,
            border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = affirmation,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = DeepPlumInk,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Lock, contentDescription = "Privacy boundary shield", tint = RoyalPurpleAccent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr(lang, "Discreet TWW Boundary Mode", "निजी प्रतीक्षा शांति मोड"),
                    style = MaterialTheme.typography.labelLarge,
                    color = RoyalPurpleDeep
                )
            }
            Switch(
                checked = privacyGuardOn,
                onCheckedChange = { privacyGuardOn = it },
                modifier = Modifier.testTag("ivf_tww_privacy_switch")
            )
        }

        if (privacyGuardOn) {
            Spacer(Modifier.height(4.dp))
            tips.forEach { tip ->
                Text(
                    text = "• $tip",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPlum,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = { showCompassionateDialog = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("ivf_compassionate_support_btn")
        ) {
            Text(
                text = tr(
                    lang,
                    "Feeling Overwhelmed or Cycle Didn't Work? Open Gentle Support",
                    "मन भारी है या परिणाम अनुकूल नहीं आया? कोमल सहयोग खोलें",
                    "Delayed / Negative Result? Open Gentle Support"
                ),
                maxLines = 2
            )
        }
    }

    if (showCompassionateDialog) {
        val (message, nextSteps) = remember(treatmentType, lang) {
            FertilityAndTreatmentCatalog.getCompassionateCycleSupportMessage(treatmentType, lang)
        }
        AlertDialog(
            onDismissRequest = { showCompassionateDialog = false },
            title = { Text(tr(lang, "Gentle Support — You Are Not Alone", "हौसला रखें — आप अकेली नहीं हैं")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = WellnessSageLight) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepPlumInk,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    nextSteps.forEach { step ->
                        Text("• $step", style = MaterialTheme.typography.bodySmall, color = MutedPlum)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCompassionateDialog = false
                        onOpenAiVoice()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent)
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = "Talk to Care AI", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr(lang, "Talk to AI Gently", "AI से बात करें"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompassionateDialog = false }) { Text(tr(lang, "Close", "बंद करें")) }
            }
        )
    }
}
