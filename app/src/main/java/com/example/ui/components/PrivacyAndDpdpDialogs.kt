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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.ComplianceAndDpdpCatalog
import com.example.core.PolicyDocumentTab
import com.example.core.tr
import com.example.data.model.AccessLog
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.SoftLavenderBg
import com.example.ui.theme.WellnessSage

@Composable
fun PrivacyPolicyAndDpdpDialog(
    lang: AppLang,
    initialTab: PolicyDocumentTab = PolicyDocumentTab.PRIVACY_POLICY,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    val sections = remember(selectedTab) { ComplianceAndDpdpCatalog.sectionsFor(selectedTab) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (selectedTab) {
                        PolicyDocumentTab.PRIVACY_POLICY -> Icons.Filled.PrivacyTip
                        PolicyDocumentTab.DPDP_ACT -> Icons.Filled.Gavel
                        PolicyDocumentTab.TERMS_AND_SAFETY -> Icons.Filled.VerifiedUser
                    },
                    contentDescription = "Policy & DPDP Compliance",
                    tint = BrandIndigo,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = tr(
                            lang,
                            "Privacy, DPDP Act & 2027 Rules",
                            "गोपनीयता, DPDP कानून व 2027 नियम"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = ComplianceAndDpdpCatalog.POLICY_VERSION,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PolicyDocumentTab.entries.forEach { tab ->
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(tab.label(lang), maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("policy_tab_${tab.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = LavenderBorder)

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    sections.forEach { section ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SoftLavenderBg.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, LavenderBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text(
                                    text = section.title(lang),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandIndigo
                                )
                                section.bullets(lang).forEach { bullet ->
                                    Text(
                                        text = "• $bullet",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WellnessSage.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                lang,
                                "You remain the owner of your records. Export JSON or permanently erase your account anytime in Settings -> DPDP Rights. Grievance Officer / DPO: ${ComplianceAndDpdpCatalog.GRIEVANCE_OFFICER_EMAIL} (Rule 14 SLA: max 90 days).",
                                "आपके डेटा की मालिक केवल आप हैं। Settings -> डेटा अधिकार से कभी भी JSON एक्सपोर्ट या स्थायी डिलीट करें। Grievance Officer: ${ComplianceAndDpdpCatalog.GRIEVANCE_OFFICER_EMAIL} (90-दिन समाधान सीमा)।"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("policy_dialog_close_btn")
            ) {
                Text(tr(lang, "I Understand", "समझ गई"))
            }
        }
    )
}

@Composable
fun PermanentAccountDeleteDialog(
    lang: AppLang,
    userEmail: String,
    isDeleting: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    var confirmInput by remember { mutableStateOf("") }
    val canDelete = confirmInput.trim().equals("DELETE", ignoreCase = true) && !isDeleting

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Permanent deletion warning",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tr(
                        lang,
                        "Delete Account & All Data",
                        "खाता और सारा डेटा हमेशा के लिए डिलीट करें"
                    ),
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = tr(
                        lang,
                        "Under DPDP Act §12 & Google Play Policy, this permanently erases ALL records linked to $userEmail:",
                        "DPDP कानून धारा 12 और Google Play नियमों के तहत यह $userEmail से जुड़ा सारा डेटा हमेशा के लिए मिटा देगा:"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = tr(
                        lang,
                        "• All 4 journeys (Pregnancy, Trying to Conceive, IUI/IVF, Postpartum & Baby)\n• Medical reports, OCR summaries, daily logs, reminders & expenses\n• AI chat history, memories, health summaries & encrypted offline vault\n• Scheduled alarms and your account link (cannot be undone)",
                        "• सभी 4 स्वास्थ्य यात्राएं (गर्भावस्था, TTC, IVF/IUI, प्रसवोत्तर)\n• सभी मेडिकल रिपोर्ट्स, दैनिक लॉग, रिमाइंडर और खर्च\n• AI चैट, मेमोरी, सारांश और एन्क्रिप्टेड कैश\n• सभी अलार्म और आपका खाता (वापस नहीं लाया जा सकेगा)"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = tr(
                        lang,
                        "Tip: Cancel and tap 'Export My Health Data (JSON)' first if you want a backup copy.",
                        "सुझाव: यदि बैकअप चाहिए तो पहले 'Export My Health Data (JSON)' से अपनी कॉपी डाउनलोड कर लें।"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandIndigo
                )
                OutlinedTextField(
                    value = confirmInput,
                    onValueChange = { confirmInput = it.take(16) },
                    enabled = !isDeleting,
                    singleLine = true,
                    label = { Text(tr(lang, "Type DELETE to confirm", "पुष्टि के लिए DELETE लिखें")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("permanent_delete_confirm_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = canDelete,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("permanent_delete_confirm_btn")
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(tr(lang, "Deleting...", "डिलीट हो रहा है..."), color = Color.White)
                } else {
                    Icon(
                        imageVector = Icons.Filled.DeleteForever,
                        contentDescription = "Confirm permanent delete",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(tr(lang, "Delete Forever", "स्थायी डिलीट करें"), color = Color.White)
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(tr(lang, "Cancel", "रद्द करें"))
            }
        }
    )
}

@Composable
fun DpdpGrievanceDialog(
    lang: AppLang,
    onDismiss: () -> Unit,
    onSubmitGrievance: (category: String, summary: String) -> Unit
) {
    val categories = remember {
        listOf(
            "DATA_CORRECTION" to tr(lang, "Data Correction", "डेटा सुधार"),
            "CONSENT_WITHDRAWAL" to tr(lang, "Consent Issue", "सहमति शिकायत"),
            "PRIVACY_GRIEVANCE" to tr(lang, "Privacy Grievance", "गोपनीयता शिकायत")
        )
    }
    var selectedCategory by remember { mutableStateOf(categories.first().first) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = tr(
                    lang,
                    "DPDP §13 Grievance & Correction",
                    "DPDP धारा 13 शिकायत व सुधार अनुरोध"
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr(
                        lang,
                        "Log a formal data correction or privacy grievance in your immutable Access Audit Log, or contact DPO at ${ComplianceAndDpdpCatalog.GRIEVANCE_OFFICER_EMAIL}. Under DPDP Rules (Rule 14), grievances must be resolved within max 90 days.",
                        "अपने ऑडिट लॉग में औपचारिक डेटा सुधार/शिकायत दर्ज करें या DPO (${ComplianceAndDpdpCatalog.GRIEVANCE_OFFICER_EMAIL}) को लिखें। DPDP नियम 14 के तहत समाधान अधिकतम 90 दिनों में अनिवार्य है।"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    categories.forEach { (code, label) ->
                        FilterChip(
                            selected = selectedCategory == code,
                            onClick = { selectedCategory = code },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(120) },
                    label = { Text(tr(lang, "Describe your request *", "अपना अनुरोध लिखें *")) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dpdp_grievance_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = details.isNotBlank(),
                onClick = {
                    onSubmitGrievance(selectedCategory, details.trim())
                    onDismiss()
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dpdp_grievance_submit_btn")
            ) {
                Text(tr(lang, "Log Request", "अनुरोध दर्ज करें"))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(tr(lang, "Cancel", "रद्द करें"))
            }
        }
    )
}

@Composable
fun DpdpAccessAuditLogDialog(
    lang: AppLang,
    accessLogs: List<AccessLog>,
    onDismiss: () -> Unit
) {
    val sorted = remember(accessLogs) { accessLogs.sortedByDescending { it.timestampStr } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = tr(
                    lang,
                    "Access & Consent Audit Log (Rule 6)",
                    "एक्सेस व सहमति ऑडिट लॉग (Rule 6)"
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = tr(
                        lang,
                        "Per DPDP Rule 6, every consent change, journey transition, JSON export, and DPDP grievance is logged under your private UID.",
                        "DPDP Rule 6 के अनुसार आपकी हर सहमति, यात्रा बदलाव, JSON एक्सपोर्ट और शिकायत आपके निजी खाते में दर्ज रहती है।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (sorted.isEmpty()) {
                    Text(
                        text = tr(lang, "No audit events recorded yet.", "अभी कोई ऑडिट लॉग दर्ज नहीं है।"),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    sorted.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftLavenderBg.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, LavenderBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Text(
                                    text = entry.action,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${entry.actorRole} • ${entry.scope} • ${entry.timestampStr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("dpdp_audit_log_close_btn")
            ) {
                Text(tr(lang, "Close", "बंद करें"))
            }
        }
    )
}
