package com.example.ui.components

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.ai.JourneyAssistantKnowledgeBase
import com.example.data.model.AssistantMemoryItem
import com.example.data.model.HealthSummaryRecord
import com.example.data.model.InputSafetyAssessment
import com.example.data.model.JourneyType
import com.example.data.model.PendingRecordAction
import com.example.data.model.PersistedChatTurn
import com.example.data.model.SummaryPeriodType
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.AlertCrimsonLight
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberLight
import com.example.ui.theme.WellnessSage

@Composable
fun JourneyAssistantStatusBanner(
    journey: JourneyType,
    lang: AppLang,
    subtitle: String,
    onOpenAssistant: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAssistant)
            .testTag("journey_assistant_banner_${journey.code.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = "Open ${journey.label(lang)} AI Voice",
                tint = BrandRose,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = JourneyAssistantKnowledgeBase.personaTitle(journey, lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandIndigo
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text(
                text = tr(lang, "Open", "खोलें"),
                style = MaterialTheme.typography.labelLarge,
                color = BrandRose,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun EmergencyEscalationAlertCard(
    lang: AppLang,
    assessment: InputSafetyAssessment,
    onOpenEmergencySos: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = AlertCrimsonLight,
        border = BorderStroke(2.dp, AlertCrimson),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("emergency_escalation_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Emergency, contentDescription = "Urgent medical alert", tint = AlertCrimson, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr(
                        lang,
                        "Urgent Care Alert — Routine Chat Paused",
                        "आपातकालीन चेतावनी — सामान्य बातचीत रोकी गई"
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = AlertCrimson,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp).testTag("dismiss_emergency_alert_btn")) {
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss alert", tint = AlertCrimson)
                }
            }
            Text(
                text = if (lang == AppLang.HI) assessment.emergencyGuidanceHi else assessment.emergencyGuidanceEn,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF5A0A0A)
            )
            if (assessment.matchedEmergencySignals.isNotEmpty()) {
                Text(
                    text = tr(lang, "Detected warning signs: ", "पहचाने गए संकेत: ") + assessment.matchedEmergencySignals.joinToString(", "),
                    style = MaterialTheme.typography.labelSmall,
                    color = AlertCrimson
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:108")))
                        } catch (_: Exception) {
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("emergency_dial_108_btn")
                ) {
                    Icon(Icons.Filled.Phone, contentDescription = "Call 108", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("108", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenEmergencySos,
                    border = BorderStroke(1.dp, AlertCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("emergency_open_sos_btn")
                ) {
                    Text(tr(lang, "SOS Contacts", "SOS संपर्क"), color = AlertCrimson, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun PendingRecordConfirmationCard(
    lang: AppLang,
    actions: List<PendingRecordAction>,
    onConfirm: (PendingRecordAction) -> Unit,
    onDiscard: (String) -> Unit
) {
    if (actions.isEmpty()) return
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = WarmAmberLight,
        border = BorderStroke(1.dp, WarmAmber),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_record_confirmation_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = "Confirm record update", tint = WarmAmber)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr(
                        lang,
                        "Confirm Before Saving to Records (${actions.size})",
                        "मेडिकल रिकॉर्ड में सेव करने से पहले पुष्टि करें (${actions.size})"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            actions.forEach { action ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${action.actionType.name} • ${action.title}",
                            style = MaterialTheme.typography.titleSmall,
                            color = BrandIndigo
                        )
                        Text(
                            text = "${action.dueDate} ${if (action.scheduleText.isNotBlank()) "• ${action.scheduleText}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (action.detail.isNotBlank()) {
                            Text(action.detail, style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { onConfirm(action) },
                                colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("confirm_pending_action_${action.id}")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Confirm save", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tr(lang, "Confirm & Save", "पुष्टि कर सेव करें"), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onDiscard(action.id) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("discard_pending_action_${action.id}")
                            ) {
                                Text(tr(lang, "Discard", "हटाएं"), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JourneyAssistantIdentityCard(
    journey: JourneyType,
    lang: AppLang,
    isOffline: Boolean,
    memoryConsent: Boolean,
    scheduleSlot: String,
    modelId: String,
    isAuthorized: Boolean,
    authError: String?
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (isAuthorized) Icons.Filled.Psychology else Icons.Filled.Lock,
                        contentDescription = "Journey assistant persona",
                        tint = if (isAuthorized) BrandIndigo else AlertCrimson,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = JourneyAssistantKnowledgeBase.personaTitle(journey, lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = BrandIndigo
                    )
                }
                if (isOffline) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudOff, contentDescription = "Offline mode", tint = WarmAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr(lang, "Offline", "ऑफलाइन"), style = MaterialTheme.typography.labelSmall, color = WarmAmber)
                    }
                } else {
                    Text(
                        text = modelId,
                        style = MaterialTheme.typography.labelSmall,
                        color = WellnessSage
                    )
                }
            }
            Text(
                text = JourneyAssistantKnowledgeBase.knowledgeDomains(journey, lang).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
                    Text(
                        text = if (memoryConsent) tr(lang, "Memory: Consented", "मेमोरी: सहमति सक्रिय")
                        else tr(lang, "Memory: Off", "मेमोरी: बंद"),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
                    Text(
                        text = tr(lang, "Schedule: $scheduleSlot", "शेड्यूल: $scheduleSlot"),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface) {
                    Text(
                        text = tr(lang, "Mic: Tap-Only (Private)", "माइक: केवल टैप पर"),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (!isAuthorized && !authError.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = "Access locked", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(authError, style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                }
            }
        }
    }
}

@Composable
fun AssistantMemoryAndSummaryPanel(
    journey: JourneyType,
    lang: AppLang,
    memoryConsentGranted: Boolean,
    generatingSummary: Boolean,
    memories: List<AssistantMemoryItem>,
    summaries: List<HealthSummaryRecord>,
    conversations: List<PersistedChatTurn>,
    onToggleMemoryConsent: (Boolean) -> Unit,
    onGenerateSummary: (SummaryPeriodType) -> Unit,
    onSpeakText: (String) -> Unit,
    onSaveManualMemory: (String, String, String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onDeleteAllPrivacyData: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(0) } // 0=Summaries, 1=Memories, 2=Full History & Privacy
    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var showEraseAllDialog by remember { mutableStateOf(false) }

    val journeyMemories = remember(memories, journey) {
        memories.filter { it.journeyType == journey.code }
    }
    val journeySummaries = remember(summaries, journey) {
        summaries.filter { it.journeyType == journey.code }
    }
    val journeyHistory = remember(conversations, journey) {
        conversations.filter { it.journeyType == journey.code }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        TabRow(selectedTabIndex = subTab, containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            Tab(
                selected = subTab == 0,
                onClick = { subTab = 0 },
                icon = { Icon(Icons.Filled.Summarize, contentDescription = "Summaries", modifier = Modifier.size(18.dp)) },
                text = { Text(tr(lang, "Summaries", "सारांश"), maxLines = 1) },
                modifier = Modifier.testTag("assistant_subtab_summaries")
            )
            Tab(
                selected = subTab == 1,
                onClick = { subTab = 1 },
                icon = { Icon(Icons.Filled.Memory, contentDescription = "Memory", modifier = Modifier.size(18.dp)) },
                text = { Text(tr(lang, "Memory (${journeyMemories.size})", "मेमोरी (${journeyMemories.size})"), maxLines = 1) },
                modifier = Modifier.testTag("assistant_subtab_memory")
            )
            Tab(
                selected = subTab == 2,
                onClick = { subTab = 2 },
                icon = { Icon(Icons.Filled.History, contentDescription = "History & Privacy", modifier = Modifier.size(18.dp)) },
                text = { Text(tr(lang, "History", "इतिहास"), maxLines = 1) },
                modifier = Modifier.testTag("assistant_subtab_history")
            )
        }

        when (subTab) {
            0 -> {
                CareSectionCard(
                    title = tr(lang, "Daily, Weekly & Monthly Health Summaries", "दैनिक, साप्ताहिक और मासिक स्वास्थ्य सारांश"),
                    icon = Icons.Filled.Summarize
                ) {
                    Text(
                        text = tr(
                            lang,
                            "Generate a structured clinical-safe summary stored to your account & AES-256 encrypted local vault.",
                            "अपने लॉग्स, रिपोर्ट्स और रिमाइंडर से सुरक्षित दैनिक, साप्ताहिक या मासिक सारांश तैयार करें।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SummaryPeriodType.entries.forEach { period ->
                            Button(
                                onClick = { onGenerateSummary(period) },
                                enabled = !generatingSummary,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("generate_summary_${period.code.lowercase()}")
                            ) {
                                Text(period.code, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                    if (generatingSummary) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(tr(lang, "Encrypting & saving summary...", "सारांश सुरक्षित सेव हो रहा है..."), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                if (journeySummaries.isEmpty()) {
                    Text(
                        text = tr(lang, "No summaries generated for ${journey.label(lang)} yet. Tap Daily, Weekly, or Monthly above.", "अभी कोई सारांश नहीं बना है। ऊपर से किसी बटन पर टैप करें।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(4.dp)
                    )
                } else {
                    journeySummaries.forEach { s ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${s.periodType} • ${s.periodLabel}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = BrandRose
                                    )
                                    val spokenText = if (lang == AppLang.HI) s.summaryHi else s.summaryEn
                                    IconButton(onClick = { onSpeakText(spokenText) }, modifier = Modifier.size(40.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read summary aloud", tint = BrandIndigo)
                                    }
                                }
                                Text(
                                    text = if (lang == AppLang.HI) s.summaryHi else s.summaryEn,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                if (s.highlights.isNotBlank()) {
                                    Text(
                                        text = s.highlights,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandIndigo
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                CareSectionCard(
                    title = tr(lang, "Long-Term Assistant Memory (Consent Controlled)", "लॉन्ग-टर्म मेमोरी (आपकी सहमति से)"),
                    icon = Icons.Filled.Memory,
                    action = {
                        TextButton(
                            onClick = { showAddMemoryDialog = true },
                            enabled = memoryConsentGranted,
                            modifier = Modifier.testTag("add_consented_memory_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add memory", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr(lang, "Add", "जोड़ें"))
                        }
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr(lang, "Allow Long-Term Memory", "लॉन्ग-टर्म मेमोरी अनुमति"), style = MaterialTheme.typography.titleSmall)
                            Text(
                                tr(lang, "Remember your check-ins & doctor notes to avoid repeating questions.", "पिछली बातें याद रखे ताकि वही सवाल दोबारा न पूछना पड़े।"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = memoryConsentGranted,
                            onCheckedChange = onToggleMemoryConsent,
                            modifier = Modifier.testTag("memory_consent_switch")
                        )
                    }
                }

                if (journeyMemories.isEmpty()) {
                    Text(
                        text = tr(lang, "No memories stored for ${journey.label(lang)} yet.", "इस यात्रा के लिए अभी कोई मेमोरी सेव नहीं है।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    journeyMemories.forEach { m ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${m.factKey} • ${m.createdAtStr}", style = MaterialTheme.typography.labelLarge, color = BrandIndigo)
                                    Text(m.factValue, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(
                                    onClick = { onDeleteMemory(m.id) },
                                    modifier = Modifier.size(44.dp).testTag("delete_memory_${m.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete memory", tint = AlertCrimson)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                CareSectionCard(
                    title = tr(lang, "Conversation History & Privacy Control", "वार्तालाप इतिहास और डेटा डिलीट नियंत्रण"),
                    icon = Icons.Filled.History
                ) {
                    Text(
                        text = tr(
                            lang,
                            "Complete persisted turns for ${journey.label(lang)}: ${journeyHistory.size}. You can permanently erase all AI chat history, consented memories, and local encrypted vaults.",
                            "इस यात्रा की कुल सुरक्षित बातचीत: ${journeyHistory.size}। आप कभी भी सभी AI चैट, मेमोरी और लोकल एन्क्रिप्टेड कैश डिलीट कर सकती हैं।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { showEraseAllDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("erase_all_ai_data_btn")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = "Erase AI Data", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "Erase All AI History & Memory", "सभी AI हिस्ट्री व मेमोरी डिलीट करें"))
                    }
                }

                if (journeyHistory.isEmpty()) {
                    Text(
                        text = tr(lang, "No persisted voice turns yet for this journey.", "अभी कोई सुरक्षित बातचीत दर्ज नहीं हुई है।"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    journeyHistory.take(30).forEach { turn ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (turn.safetyFlagged) AlertCrimsonLight else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${turn.role} • ${turn.occurredAtStr} ${if (turn.isScheduledCheckIn) "• Scheduled" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (turn.safetyFlagged) AlertCrimson else BrandIndigo
                                )
                                Text(turn.text, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMemoryDialog) {
        var keyText by remember { mutableStateOf("") }
        var valText by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("user_preference") }

        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            title = { Text(tr(lang, "Save Consented Care Fact", "महत्वपूर्ण जानकारी याद रखें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = keyText,
                        onValueChange = { keyText = it },
                        label = { Text(tr(lang, "Title (e.g. Vegetarian Diet / Doctor Name)", "शीर्षक (जैसे डॉक्टर सलाह / भोजन पसंद)")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = valText,
                        onValueChange = { valText = it },
                        label = { Text(tr(lang, "Detail to remember", "विवरण")) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf("user_preference", "doctor_note", "diet_preference", "allergy").forEach { t ->
                            FilterChip(selected = topic == t, onClick = { topic = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = keyText.isNotBlank() && valText.isNotBlank(),
                    onClick = {
                        onSaveManualMemory(keyText.trim(), valText.trim(), topic)
                        showAddMemoryDialog = false
                    }
                ) { Text(tr(lang, "Save", "सेव")) }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemoryDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }

    if (showEraseAllDialog) {
        AlertDialog(
            onDismissRequest = { showEraseAllDialog = false },
            title = { Text(tr(lang, "Erase All AI History & Memories?", "क्या सभी AI हिस्ट्री व मेमोरी डिलीट करें?")) },
            text = {
                Text(
                    tr(
                        lang,
                        "This permanently deletes all AI voice chat history, consented memories, summaries, and local encrypted vault copies across your account. Medical reports remain untouched.",
                        "यह आपकी सभी AI वॉयस चैट, मेमोरी और स्थानीय एन्क्रिप्टेड डेटा को स्थायी रूप से हटा देगा। आपकी मेडिकल रिपोर्ट सुरक्षित रहेंगी।"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                    onClick = {
                        onDeleteAllPrivacyData()
                        showEraseAllDialog = false
                    },
                    modifier = Modifier.testTag("confirm_erase_all_ai_data_btn")
                ) {
                    Text(tr(lang, "Erase Permanently", "स्थायी डिलीट करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEraseAllDialog = false }) { Text(tr(lang, "Cancel", "रद्द")) }
            }
        )
    }
}
