package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BabyChangingStation
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.FamilyFeedState
import com.example.data.model.FamilyRelation
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WellnessSage
import java.util.Locale

private enum class CompanionPersonaMode {
    HUSBAND_ACTION,
    ELDER_HINDI_VOICE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyCompanionDashboardScreen(
    lang: AppLang,
    feedState: FamilyFeedState?,
    busy: Boolean,
    errorMessage: String?,
    canSwitchToPrimary: Boolean,
    onRefreshFeed: () -> Unit,
    onSendCareNote: (String, String) -> Unit,
    onJoinDifferentCode: (String, String) -> Unit,
    onSwitchToPrimaryMode: () -> Unit
) {
    val context = LocalContext.current
    val linked = feedState?.link
    val member = feedState?.member
    val snapshot = feedState?.snapshot

    var personaMode by remember(member?.relation) {
        mutableStateOf(
            if (member?.relation == FamilyRelation.MOTHER) CompanionPersonaMode.ELDER_HINDI_VOICE
            else CompanionPersonaMode.HUSBAND_ACTION
        )
    }
    var customCareMessage by remember { mutableStateOf("") }
    var newCodeInput by remember { mutableStateOf("") }
    var newNameInput by remember { mutableStateOf("") }
    var isSpeakingHindi by remember { mutableStateOf(false) }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var inst: TextToSpeech? = null
        inst = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) ttsReady = true
        }
        inst
    }
    DisposableEffect(tts) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    val speakHindiSummary: (String) -> Unit = { summary ->
        if (ttsReady && summary.isNotBlank()) {
            isSpeakingHindi = true
            runCatching {
                tts.language = Locale.forLanguageTag("hi-IN")
                tts.setSpeechRate(0.9f)
                tts.speak(summary, TextToSpeech.QUEUE_FLUSH, null, "elder_hindi_summary")
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("family_companion_dashboard")
    ) {
        // Companion Header Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = BrandIndigo.copy(alpha = 0.09f)),
            border = BorderStroke(1.2.dp, BrandIndigo.copy(alpha = 0.35f))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (snapshot != null) {
                                "${snapshot.ownerName} • ${snapshot.stageTitle}"
                            } else {
                                tr(lang, "Family Companion Mode", "फ़ैमिली कंपैनियन मोड")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = BrandIndigo
                        )
                        Text(
                            text = buildString {
                                append(member?.relation?.label(lang) ?: "Family Care")
                                if (!linked?.ownerAccountId.isNullOrBlank()) append(" • ${linked?.ownerAccountId}")
                                if (!member?.memberId.isNullOrBlank()) append(" (${member?.memberId})")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onRefreshFeed,
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("companion_refresh_btn")
                    ) {
                        if (busy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh live feed", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (snapshot != null && snapshot.stageSubtitle.isNotBlank()) {
                    Text(snapshot.stageSubtitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                }

                if (canSwitchToPrimary) {
                    OutlinedButton(
                        onClick = onSwitchToPrimaryMode,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("switch_back_primary_btn")
                    ) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = "Switch to primary mode", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "Switch Back to Primary Care Dashboard", "मुख्य केयर डैशबोर्ड पर वापस जाएं"))
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AlertCrimson.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, AlertCrimson)
            ) {
                Text(errorMessage, color = AlertCrimson, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        if (snapshot == null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = tr(
                            lang,
                            "Waiting for live sync or enter a Family Invite Code below:",
                            "लाइव सिंक की प्रतीक्षा है या नीचे नया फ़ैमिली कोड दर्ज करें:"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = newCodeInput,
                        onValueChange = { raw -> newCodeInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(18) },
                        label = { Text("MSC-FAM-XXXXXX") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newNameInput,
                        onValueChange = { newNameInput = it.take(40) },
                        label = { Text(tr(lang, "Your Name", "आपका नाम")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onJoinDifferentCode(newCodeInput, newNameInput) },
                        enabled = newCodeInput.trim().length >= 6 && !busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(tr(lang, "Connect Family Circle", "फ़ैमिली सर्कल जोड़ें"))
                    }
                }
            }
            return@Column
        }

        // Point-5 Role-Adapted Mode Switcher: Husband Action Mode vs Elder Hindi Voice Mode
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilterChip(
                selected = personaMode == CompanionPersonaMode.HUSBAND_ACTION,
                onClick = { personaMode = CompanionPersonaMode.HUSBAND_ACTION },
                label = { Text(tr(lang, "Husband Action Mode", "पति सहायता मोड")) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mode_husband_chip")
            )
            FilterChip(
                selected = personaMode == CompanionPersonaMode.ELDER_HINDI_VOICE,
                onClick = { personaMode = CompanionPersonaMode.ELDER_HINDI_VOICE },
                label = { Text(tr(lang, "Elder Hindi Voice", "माँ / बुजुर्ग हिंदी वॉयस")) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("mode_elder_hindi_chip")
            )
        }

        if (personaMode == CompanionPersonaMode.ELDER_HINDI_VOICE) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = BrandRose.copy(alpha = 0.08f)),
                border = BorderStroke(1.2.dp, BrandRose.copy(alpha = 0.45f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "माँ / परिवार के लिए सरल हिंदी सारांश",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandRose
                    )
                    Text(
                        text = snapshot.elderHindiSummary.ifBlank {
                            "${snapshot.ownerName} की सेहत की जानकारी सिंक हो रही है। समय पर दवाई, आराम और पानी का ध्यान रखें।"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { speakHindiSummary(snapshot.elderHindiSummary) },
                            colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("elder_listen_hindi_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Listen in Hindi", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("सुनिए (Listen in Hindi)", color = Color.White)
                        }
                        if (isSpeakingHindi) {
                            OutlinedButton(
                                onClick = {
                                    isSpeakingHindi = false
                                    runCatching { tts.stop() }
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = "Stop speaking")
                            }
                        }
                    }
                }
            }
        } else {
            // Husband Support Tip Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WellnessSage.copy(alpha = 0.12f)),
                border = BorderStroke(1.dp, WellnessSage)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Favorite, contentDescription = "Husband Action Tip", tint = WellnessSage)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(lang, "Today's Husband Care Role", "आज पति की मुख्य भूमिका"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WellnessSage
                        )
                    }
                    Text(
                        text = snapshot.husbandTip.ifBlank { tr(lang, "Check pending reminders and offer calm support today.", "आज की दवाइयां व आराम सुनिश्चित करें।") },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Live Journey-Specific Cards across ALL 4 Journeys
        when (snapshot.activeJourney.uppercase()) {
            "PREGNANT" -> if (member?.permissions?.contractionAndBag != false) {
                if (snapshot.contractionAlertReady || snapshot.contractionActive || snapshot.contractionCount > 0) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (snapshot.contractionAlertReady || snapshot.contractionActive) {
                                AlertCrimson.copy(alpha = 0.12f)
                            } else {
                                BrandIndigo.copy(alpha = 0.08f)
                            }
                        ),
                        border = BorderStroke(
                            1.2.dp,
                            if (snapshot.contractionAlertReady || snapshot.contractionActive) AlertCrimson else BrandIndigo.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.Timer,
                                    contentDescription = "Live Contraction Sync",
                                    tint = if (snapshot.contractionAlertReady) AlertCrimson else BrandIndigo
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (snapshot.contractionAlertReady) {
                                        tr(lang, "LABOR ALERT: Contractions Every ~${snapshot.contractionAvgIntervalMin} min!", "लेबर अलर्ट: संकुचन हर ~${snapshot.contractionAvgIntervalMin} मिनट में!")
                                    } else if (snapshot.contractionActive) {
                                        tr(lang, "LIVE Contraction Active (${snapshot.contractionElapsedSec}s)", "लाइव कॉन्ट्रैक्शन चालू (${snapshot.contractionElapsedSec}s)")
                                    } else {
                                        tr(lang, "Contraction Tracker Sync (${snapshot.contractionCount} logged)", "कॉन्ट्रैक्शन सिंक (${snapshot.contractionCount} दर्ज)")
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (snapshot.contractionAvgIntervalMin > 0) {
                                Text(
                                    text = tr(
                                        lang,
                                        "Avg interval: ~${snapshot.contractionAvgIntervalMin} min • Keep Hospital Bag ready.",
                                        "औसत अंतराल: ~${snapshot.contractionAvgIntervalMin} मिनट • हॉस्पिटल बैग तैयार रखें।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                // Hospital Bag Checklist Sync
                if (snapshot.hospitalBagItems.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Luggage, contentDescription = "Hospital Bag Sync", tint = BrandRose)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tr(
                                        lang,
                                        "Hospital Bag Checklist (${snapshot.hospitalBagPackedCount ?: 0}/${snapshot.hospitalBagTotalCount ?: snapshot.hospitalBagItems.size})",
                                        "अस्पताल बैग तैयारी (${snapshot.hospitalBagPackedCount ?: 0}/${snapshot.hospitalBagTotalCount ?: snapshot.hospitalBagItems.size})"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            snapshot.hospitalBagItems.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.packed) Icons.Outlined.Check else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = if (item.packed) "Packed" else "Not packed",
                                        tint = if (item.packed) WellnessSage else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (item.packed) item.title else "${item.title} (${tr(lang, "Not packed", "बाकी")})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (item.packed) WellnessSage else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "IVF_IUI" -> if (member?.permissions?.cycleAndIvf != false) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = WarmAmber.copy(alpha = 0.14f)),
                    border = BorderStroke(1.2.dp, WarmAmber)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.MedicalServices, contentDescription = "IVF Trigger Sync", tint = BrandRose)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr(lang, "IVF / IUI Critical Care Sync", "IVF / IUI जरूरी देखभाल सिंक"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("${tr(lang, "Current Stage", "वर्तमान चरण")}: ${snapshot.ivfStage}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        if (snapshot.ivfTriggerTime.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(10.dp), color = AlertCrimson.copy(alpha = 0.12f)) {
                                Text(
                                    text = tr(
                                        lang,
                                        "CRITICAL hCG Trigger Shot: ${snapshot.ivfTriggerTime} (Verify exact minute!)",
                                        "अति-जरूरी ट्रिगर इंजेक्शन समय: ${snapshot.ivfTriggerTime} (1 मिनट भी न चूकें!)"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AlertCrimson,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (snapshot.expensesTotalInr != null && member?.permissions?.expenses == true) {
                            Text(
                                text = tr(lang, "Logged Treatment Expenses: ₹${snapshot.expensesTotalInr}", "दर्ज उपचार खर्च: ₹${snapshot.expensesTotalInr}"),
                                style = MaterialTheme.typography.labelMedium,
                                color = BrandIndigo
                            )
                        }
                    }
                }
            }

            "CONCEIVE" -> if (member?.permissions?.cycleAndIvf != false) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = BrandRose.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.4f))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = "Fertile Window Sync", tint = BrandRose)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr(lang, "Trying to Conceive — Partner Sync", "गर्भधारण प्रयास — पार्टनर सिंक"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (snapshot.ttcFertileWindow.isNotBlank()) {
                            Text(snapshot.ttcFertileWindow, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = BrandIndigo)
                        }
                        Text(
                            text = tr(
                                lang,
                                "Support with folic acid reminders, balanced sleep, and zero-pressure positivity.",
                                "समय पर फोलिक एसिड, अच्छी नींद और बिना तनाव के सकारात्मक सहयोग दें।"
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            "POSTPARTUM" -> {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = WellnessSage.copy(alpha = 0.1f)),
                    border = BorderStroke(1.dp, WellnessSage.copy(alpha = 0.45f))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.BabyChangingStation, contentDescription = "Postpartum Sync", tint = WellnessSage)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr(lang, "Newborn & Mother Recovery Sync", "शिशु व माँ रिकवरी सिंक"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (snapshot.postpartumLastFeed.isNotBlank()) {
                            Text("${tr(lang, "Last Baby Feed", "आखिरी फीड")}: ${snapshot.postpartumLastFeed}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (snapshot.postpartumLastDiaper.isNotBlank()) {
                            Text("${tr(lang, "Last Diaper Log", "आखिरी डायपर")}: ${snapshot.postpartumLastDiaper}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Reminders & Missed-Dose Escalations
        if (snapshot.reminders.isNotEmpty() && (member?.permissions?.reminders != false || member.permissions.appointments)) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Alarm, contentDescription = "Shared Reminders", tint = BrandIndigo)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(lang, "Medicines & Appointments (${snapshot.reminders.size})", "दवाई व डॉक्टर रिमाइंडर (${snapshot.reminders.size})"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    snapshot.reminders.forEach { rem ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (rem.missedEscalation) AlertCrimson.copy(alpha = 0.1f) else Color.White,
                            border = BorderStroke(1.dp, if (rem.missedEscalation) AlertCrimson.copy(alpha = 0.5f) else Color.Transparent)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rem.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text("${rem.type} • ${rem.dueDate} ${rem.time}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (rem.completed) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = "Completed", tint = WellnessSage, modifier = Modifier.size(18.dp))
                                } else if (rem.missedEscalation) {
                                    Text(
                                        text = tr(lang, "Remind gently!", "याद दिलाएं!"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AlertCrimson,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Read-Only Shared Reports
        if (snapshot.reports.isNotEmpty() && member?.permissions?.reports != false) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Description, contentDescription = "Shared Reports", tint = BrandIndigo)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(lang, "Shared Medical Reports (Read-Only)", "साझा की गई रिपोर्ट्स (केवल पढ़ने हेतु)"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    snapshot.reports.forEach { rep ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("${rep.title} (${rep.date})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                if (rep.summary.isNotBlank()) {
                                    Text(rep.summary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Point-5 1-Tap Quick Care Status & Encouragement Notes
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = BrandIndigo.copy(alpha = 0.06f)),
            border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.3f))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = "Quick Care Note", tint = BrandIndigo)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = tr(lang, "1-Tap Care Update to ${snapshot.ownerName}", "${snapshot.ownerName} को 1-टैप केयर अपडेट भेजें"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                val quickPresets = listOf(
                    tr(lang, "Medicines le aaya hoon 💊", "दवाई ले आया हूँ 💊"),
                    tr(lang, "Clinic pahunch raha hoon 🏥", "क्लिनिक पहुँच रहा हूँ 🏥"),
                    tr(lang, "Poshtik khana ready hai 🍲", "पौष्टिक खाना तैयार है 🍲"),
                    tr(lang, "Aap aaram karein, main hoon ❤️", "आप आराम करें, मैं साथ हूँ ❤️")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    quickPresets.forEachIndexed { idx, preset ->
                        OutlinedButton(
                            onClick = { onSendCareNote("QUICK_STATUS", preset) },
                            enabled = !busy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("quick_care_preset_$idx")
                        ) {
                            Text(preset, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = customCareMessage,
                        onValueChange = { customCareMessage = it.take(180) },
                        label = { Text(tr(lang, "Or send custom note...", "या अपना संदेश लिखें...")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("companion_custom_note_input")
                    )
                    Button(
                        onClick = {
                            onSendCareNote("ENCOURAGEMENT", customCareMessage)
                            customCareMessage = ""
                        },
                        enabled = customCareMessage.isNotBlank() && !busy,
                        modifier = Modifier.heightIn(min = 52.dp).testTag("companion_send_note_btn")
                    ) {
                        Icon(Icons.Outlined.Send, contentDescription = "Send care note", modifier = Modifier.size(18.dp))
                    }
                }

                if (!feedState?.careNotes.isNullOrEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    feedState?.careNotes?.take(4)?.forEach { note ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Text(
                                text = "${note.fromName}: ${note.message}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth().padding(8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Emergency SOS & Hospital Info Card
        if (member?.permissions?.sos != false) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = AlertCrimson.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.45f))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Emergency, contentDescription = "Emergency Card", tint = AlertCrimson)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(lang, "Emergency Hospital & Blood Group", "आपातकालीन अस्पताल व ब्लड ग्रुप"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AlertCrimson
                        )
                    }
                    if (snapshot.doctorName.isNotBlank() || snapshot.hospitalName.isNotBlank()) {
                        Text(
                            text = "Dr. ${snapshot.doctorName.ifBlank { "Doctor" }} • ${snapshot.hospitalName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (snapshot.bloodGroup.isNotBlank() || snapshot.allergies.isNotBlank()) {
                        Text(
                            text = "Blood: ${snapshot.bloodGroup.ifBlank { "N/A" }} • Allergies: ${snapshot.allergies.ifBlank { "None" }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (snapshot.emergencyContact.isNotBlank()) {
                        Button(
                            onClick = {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${snapshot.emergencyContact}"))
                                context.startActivity(dialIntent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Outlined.LocalHospital, contentDescription = "Call Emergency Contact", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr(lang, "Call ${snapshot.emergencyContact}", "कॉल करें ${snapshot.emergencyContact}"), color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
