package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.FamilyCircleState
import com.example.data.model.FamilyInviteOutcome
import com.example.data.model.FamilyPermissions
import com.example.data.model.FamilyRelation
import com.example.data.model.UserProfile
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WellnessSage

@Composable
fun FamilyCircleSheetDialog(
    lang: AppLang,
    userProfile: UserProfile,
    circleState: FamilyCircleState?,
    inviteOutcome: FamilyInviteOutcome?,
    busy: Boolean,
    onInviteMember: (String, FamilyRelation, String, String, FamilyPermissions) -> Unit,
    onMemberAction: (String, String, String, FamilyPermissions?) -> Unit,
    onJoinWithCode: (String, String) -> Unit,
    onOpenCompanionMode: () -> Unit,
    onSendOwnerReplyNote: (String) -> Unit,
    onUpgradeToPlan: (String) -> Unit,
    onRefresh: () -> Unit,
    onClearInviteOutcome: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var memberName by remember { mutableStateOf("") }
    var selectedRelation by remember { mutableStateOf(FamilyRelation.HUSBAND) }
    var memberEmail by remember { mutableStateOf("") }
    var memberPhone by remember { mutableStateOf("") }
    var permReports by remember { mutableStateOf(true) }
    var permReminders by remember { mutableStateOf(true) }
    var permAppointments by remember { mutableStateOf(true) }
    var permExpenses by remember { mutableStateOf(false) }
    var permSos by remember { mutableStateOf(true) }
    var permCycleIvf by remember { mutableStateOf(true) }
    var permContractionBag by remember { mutableStateOf(true) }

    var joinCodeInput by remember { mutableStateOf("") }
    var joinNameInput by remember { mutableStateOf(userProfile.fullName) }
    var quickNoteInput by remember { mutableStateOf("") }

    val seatLimit = circleState?.seatLimit ?: 0
    val usedSeats = circleState?.usedSeats ?: 0
    val availableSeats = circleState?.availableSeats ?: 0
    val isActivePlan = circleState?.isActivePlan ?: userProfile.membershipTier.equals("ACTIVE", true)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .safeDrawingPadding()
                .padding(vertical = 12.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.FamilyRestroom, contentDescription = "Family Care Circle", tint = BrandRose)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = tr(lang, "Family Care Circle (Husband & Family)", "फ़ैमिली केयर सर्कल (पति व परिवार)"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    lang,
                                    "Active Plan: ${circleState?.activePlanTitle?.ifBlank { userProfile.activePlanId.ifBlank { "Free" } } ?: userProfile.activePlanId.ifBlank { "Free" }}",
                                    "सक्रिय प्लान: ${circleState?.activePlanTitle?.ifBlank { userProfile.activePlanId.ifBlank { "फ्री" } } ?: userProfile.activePlanId.ifBlank { "फ्री" }}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("family_dialog_close_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close family circle")
                    }
                }

                // Linked Companion Banner if this user joined someone else's circle
                val linked = circleState?.linkedMembership
                if (linked != null) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = WellnessSage.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, WellnessSage)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = tr(
                                    lang,
                                    "You are linked to ${linked.ownerName} (${linked.ownerAccountId}) as ${linked.relation.label(lang)}",
                                    "आप ${linked.ownerName} (${linked.ownerAccountId}) के केयर सर्कल से जुड़े हैं"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WellnessSage
                            )
                            Button(
                                onClick = {
                                    onOpenCompanionMode()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("open_companion_from_sheet_btn")
                            ) {
                                Text(tr(lang, "Open Husband / Family Companion Dashboard", "Husband / Family कंपैनियन डैशबोर्ड खोलें"))
                            }
                        }
                    }
                }

                // Seat Meter Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = BrandIndigo.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.3f))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr(
                                    lang,
                                    "Family Share Seats: $usedSeats / $seatLimit Used",
                                    "फ़ैमिली शेयर सीटें: $usedSeats / $seatLimit उपयोग"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandIndigo
                            )
                            TextButton(
                                onClick = onRefresh,
                                enabled = !busy,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(tr(lang, "Refresh", "रीफ्रेश"))
                            }
                        }
                        if (seatLimit > 0) {
                            LinearProgressIndicator(
                                progress = { (usedSeats.toFloat() / seatLimit.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                color = if (availableSeats > 0) WellnessSage else BrandRose,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp).clip(RoundedCornerShape(8.dp))
                            )
                        }
                        Text(
                            text = when {
                                !isActivePlan || seatLimit <= 0 -> tr(
                                    lang,
                                    "Your current plan allows Solo Lady use only. Choose ₹499 (1 Share: Husband) or ₹799 (3 Shares: Husband + 2 Family).",
                                    "वर्तमान प्लान में केवल सोलो उपयोग है। ₹499 (1 शेयर: पति) या ₹799 (3 शेयर: पति + 2 परिवार) चुनें।"
                                )
                                availableSeats == 0 -> tr(
                                    lang,
                                    "All $seatLimit family seats are in use. Upgrade to ₹799 (3 Shares) for Husband + 2 Family Members!",
                                    "सभी $seatLimit सीटें भर चुकी हैं। पति + 2 परिवार सदस्यों के लिए ₹799 (3 शेयर) अपग्रेड करें!"
                                )
                                else -> tr(
                                    lang,
                                    "$availableSeats share seat(s) free! Invite your Husband or Mother/Sister with DPDP privacy toggles.",
                                    "$availableSeats शेयर सीट खाली है! गोपनीयता नियंत्रण के साथ अपने पति या माँ/बहन को जोड़ें।"
                                )
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Point-5 Smart Seat Upgrade Card
                if (!isActivePlan || seatLimit <= 1 && availableSeats == 0) {
                    val suggestedPlanId = circleState?.upgradeSuggestion?.planId ?: "FAMILY_CIRCLE_PLAN"
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = BrandRose.copy(alpha = 0.08f)),
                        border = BorderStroke(1.2.dp, BrandRose.copy(alpha = 0.45f))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Upgrade, contentDescription = "Smart Upgrade", tint = BrandRose)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tr(
                                        lang,
                                        "Smart Seat Upgrade Available",
                                        "स्मार्ट फ़ैमिली सीट अपग्रेड उपलब्ध"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandRose
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (seatLimit == 0) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onUpgradeToPlan("COUPLE_SHARE_PLAN")
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("upgrade_499_btn")
                                    ) {
                                        Text(tr(lang, "₹499 • 1 Share", "₹499 • 1 शेयर"), maxLines = 1)
                                    }
                                }
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onUpgradeToPlan(suggestedPlanId)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("upgrade_799_btn")
                                ) {
                                    Text(tr(lang, "₹799 • 3 Shares", "₹799 • 3 शेयर"), color = Color.White, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Outcome Alert (either newly created invite code OR 403/409 Smart Upgrade prompt)
                if (inviteOutcome != null) {
                    val createdMember = inviteOutcome.member
                    if (inviteOutcome.ok && createdMember != null) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = WellnessSage.copy(alpha = 0.14f)),
                            border = BorderStroke(1.2.dp, WellnessSage)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = "Invite Created", tint = WellnessSage)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = tr(
                                            lang,
                                            "Invite Code Ready for ${createdMember.name}!",
                                            "${createdMember.name} के लिए इनवाइट कोड तैयार!"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WellnessSage
                                    )
                                }
                                Text(
                                    text = "${createdMember.inviteCode} (${createdMember.memberId})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandIndigo
                                )
                                Text(
                                    text = tr(
                                        lang,
                                        "Send this code to ${createdMember.name}. They tap 'Husband / Family? Join with Invite Code' on Login screen, enter ${createdMember.inviteCode}, and sign in!",
                                        "यह कोड ${createdMember.name} को भेजें। वे लॉगिन स्क्रीन पर 'पति / परिवार सदस्य? इनवाइट कोड से जुड़ें' दबाकर ${createdMember.inviteCode} डालेंगे।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(createdMember.inviteCode))
                                            onShowMessage(tr(lang, "Code ${createdMember.inviteCode} copied!", "कोड कॉपी हो गया!"))
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Code", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr(lang, "Copy", "कॉपी"))
                                    }
                                    Button(
                                        onClick = {
                                            val shareBody = "Maa See Care Family Care Invite\nName: ${createdMember.name} (${createdMember.relation.label(lang)})\nInvite Code: ${createdMember.inviteCode}\nMember ID: ${createdMember.memberId}\n\nOpen Maa See Care -> Login -> 'Husband / Family? Join with Invite Code' -> enter ${createdMember.inviteCode} and sign in with Google/Email."
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, shareBody)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share Family Invite Code"))
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = "Share Invite", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr(lang, "Share", "शेयर करें"))
                                    }
                                }
                                TextButton(onClick = onClearInviteOutcome, modifier = Modifier.align(Alignment.End)) {
                                    Text(tr(lang, "Dismiss", "बंद करें"))
                                }
                            }
                        }
                    } else if (!inviteOutcome.ok) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AlertCrimson.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, AlertCrimson)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                                Text(inviteOutcome.message, style = MaterialTheme.typography.bodySmall, color = AlertCrimson)
                                val sug = inviteOutcome.upgradeSuggestion
                                if (sug != null) {
                                    Button(
                                        onClick = {
                                            onClearInviteOutcome()
                                            onDismiss()
                                            onUpgradeToPlan(sug.planId)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            tr(
                                                lang,
                                                "Upgrade to ${sug.title} (₹${sug.amountInr})",
                                                "${sug.title} (₹${sug.amountInr}) में अपग्रेड करें"
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Invite New Family Member Form (only active when seats available, or let it trigger Smart Upgrade on submit)
                HorizontalDivider()
                Text(
                    text = tr(lang, "Add Husband or Family Member", "पति या परिवार सदस्य जोड़ें"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    FamilyRelation.entries.forEach { rel ->
                        FilterChip(
                            selected = selectedRelation == rel,
                            onClick = { selectedRelation = rel },
                            label = {
                                Text(
                                    when (rel) {
                                        FamilyRelation.HUSBAND -> tr(lang, "Husband", "पति")
                                        FamilyRelation.MOTHER -> tr(lang, "Mother / Elder", "माँ / सासू माँ")
                                        FamilyRelation.CAREGIVER -> tr(lang, "Caregiver", "बहन / सदस्य")
                                    },
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("family_relation_${rel.code.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = memberName,
                    onValueChange = { memberName = it.take(60) },
                    label = { Text(tr(lang, "Member Full Name *", "सदस्य का नाम *")) },
                    placeholder = { Text(tr(lang, "e.g. Rohan / Sunita Maa", "जैसे रोहन / सुनीता माँ")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("family_invite_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = memberPhone,
                        onValueChange = { memberPhone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                        label = { Text(tr(lang, "Phone (Optional)", "फ़ोन (वैकल्पिक)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = memberEmail,
                        onValueChange = { memberEmail = it.take(100) },
                        label = { Text(tr(lang, "Email (Optional)", "ईमेल (वैकल्पिक)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = tr(lang, "DPDP Privacy Controls for ${memberName.ifBlank { selectedRelation.label(lang) }}", "गोपनीयता नियंत्रण (${memberName.ifBlank { selectedRelation.label(lang) }})"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        PermissionToggleRow(tr(lang, "Medical Reports (Read-Only)", "मेडिकल रिपोर्ट (केवल देखने हेतु)"), permReports) { permReports = it }
                        PermissionToggleRow(tr(lang, "Medicine & Missed-Dose Alerts", "दवाई व छूटी खुराक अलर्ट"), permReminders) { permReminders = it }
                        PermissionToggleRow(tr(lang, "Doctor Visits & Hospital Schedule", "डॉक्टर विज़िट व अस्पताल समय"), permAppointments) { permAppointments = it }
                        PermissionToggleRow(tr(lang, "Contractions & Hospital Bag Sync", "लेबर कॉन्ट्रैक्शन व हॉस्पिटल बैग"), permContractionBag) { permContractionBag = it }
                        PermissionToggleRow(tr(lang, "TTC Fertile Window / IVF Trigger Time", "TTC फर्टाइल विंडो / IVF ट्रिगर समय"), permCycleIvf) { permCycleIvf = it }
                        PermissionToggleRow(tr(lang, "Emergency SOS & Blood Group", "आपातकालीन SOS व ब्लड ग्रुप"), permSos) { permSos = it }
                        PermissionToggleRow(tr(lang, "Hospital / Treatment Expenses", "इलाज व अस्पताल खर्च"), permExpenses) { permExpenses = it }
                    }
                }

                Button(
                    onClick = {
                        onInviteMember(
                            memberName,
                            selectedRelation,
                            memberEmail,
                            memberPhone,
                            FamilyPermissions(
                                reports = permReports,
                                reminders = permReminders,
                                appointments = permAppointments,
                                expenses = permExpenses,
                                sos = permSos,
                                cycleAndIvf = permCycleIvf,
                                contractionAndBag = permContractionBag
                            )
                        )
                        memberName = ""
                        memberEmail = ""
                        memberPhone = ""
                    },
                    enabled = !busy && memberName.trim().length >= 2,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("family_generate_invite_btn")
                ) {
                    if (busy) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Filled.AddCircleOutline, contentDescription = "Generate Invite Code", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr(lang, "Generate Family Invite Code", "फ़ैमिली इनवाइट कोड बनाएं"))
                    }
                }

                // Active & Pending Members List
                val members = circleState?.members.orEmpty()
                if (members.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = tr(lang, "Your Family Members (${members.size})", "आपके परिवार के सदस्य (${members.size})"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    members.forEach { m ->
                        val isPaused = m.status.equals("PAUSED", true)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().testTag("family_member_card_${m.memberId}")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${m.name} • ${m.relation.label(lang)}", fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "ID: ${m.memberId} • Code: ${m.inviteCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandIndigo
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = when (m.status) {
                                            "ACTIVE" -> WellnessSage.copy(alpha = 0.16f)
                                            "PAUSED" -> WarmAmber.copy(alpha = 0.18f)
                                            else -> BrandIndigo.copy(alpha = 0.12f)
                                        }
                                    ) {
                                        Text(
                                            text = m.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = when (m.status) {
                                                "ACTIVE" -> WellnessSage
                                                "PAUSED" -> WarmAmber
                                                else -> BrandIndigo
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(m.inviteCode))
                                            onShowMessage(tr(lang, "Copied ${m.inviteCode}", "${m.inviteCode} कॉपी हो गया"))
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy member code", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr(lang, "Code", "कोड"), maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onMemberAction(if (isPaused) "RESUME" else "PAUSE", m.memberId, m.inviteCode, null)
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPaused) Icons.Filled.PlayCircleOutline else Icons.Filled.PauseCircleOutline,
                                            contentDescription = if (isPaused) "Resume access" else "Pause access",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isPaused) tr(lang, "Resume", "शुरू") else tr(lang, "Pause", "रोकें"), maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onMemberAction("REMOVE", m.memberId, m.inviteCode, null)
                                        },
                                        border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.5f)),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove member", tint = AlertCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(tr(lang, "Remove", "हटाएं"), color = AlertCrimson, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bidirectional Care Notes
                val careNotes = circleState?.careNotes.orEmpty()
                if (careNotes.isNotEmpty() || members.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = tr(lang, "Family Care Notes & Quick Status", "परिवार केयर संदेश और स्थिति"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    careNotes.take(5).forEach { note ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WellnessSage.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${note.fromName} (${note.relation})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = WellnessSage
                                )
                                Text(note.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = quickNoteInput,
                            onValueChange = { quickNoteInput = it.take(180) },
                            label = { Text(tr(lang, "Reply to Husband / Family", "परिवार को संदेश लिखें")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onSendOwnerReplyNote(quickNoteInput)
                                quickNoteInput = ""
                            },
                            enabled = quickNoteInput.isNotBlank() && !busy,
                            modifier = Modifier.heightIn(min = 52.dp)
                        ) {
                            Text(tr(lang, "Send", "भेजें"))
                        }
                    }
                }

                // Join Another Family Circle (for Husband / Mother-in-law already logged in)
                HorizontalDivider()
                Text(
                    text = tr(lang, "Or Enter Family Invite Code to Switch to Companion Mode", "या इनवाइट कोड डालकर Husband / Family मोड खोलें"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { raw ->
                            joinCodeInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(18)
                        },
                        label = { Text("MSC-FAM-XXXXXX") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("sheet_join_invite_input")
                    )
                    OutlinedTextField(
                        value = joinNameInput,
                        onValueChange = { joinNameInput = it.take(40) },
                        label = { Text(tr(lang, "Your Name", "आपका नाम")) },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        onJoinWithCode(joinCodeInput, joinNameInput)
                    },
                    enabled = joinCodeInput.trim().length >= 6 && !busy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("sheet_join_invite_submit_btn")
                ) {
                    Text(tr(lang, "Join Family Care Circle", "फ़ैमिली सर्कल से जुड़ें"))
                }
            }
        }
    }
}

@Composable
private fun PermissionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
