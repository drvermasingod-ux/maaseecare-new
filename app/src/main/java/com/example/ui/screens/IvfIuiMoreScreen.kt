package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.firebase.signOut
import com.example.data.model.JourneyProfile
import com.example.data.model.PregnancyCatalog
import com.example.data.model.DailyLog
import com.example.data.model.JourneyType
import com.example.data.model.FertilityAndTreatmentCatalog
import androidx.compose.material.icons.filled.MedicalServices
import com.example.ui.theme.PlayfairDisplayFontFamily

@Composable
fun IvfIuiMoreScreen(
    lang: AppLang,
    accountLabel: String,
    pregnancyProfile: JourneyProfile?,
    onOpenCarePlan: () -> Unit,
    onOpenReviews: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFamilyCircle: () -> Unit,
    onOpenMembership: () -> Unit,
    onOpenSos: () -> Unit,
    modifier: Modifier = Modifier,
    logs: List<DailyLog> = emptyList()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val ivfLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.IVF_IUI.code } }
    val treatmentType = pregnancyProfile?.treatmentType?.ifBlank { "IVF" } ?: "IVF"
    val ivfStages = remember(treatmentType) { FertilityAndTreatmentCatalog.stagesFor(treatmentType) }
    val ivfStageTitle = pregnancyProfile?.currentStage?.ifBlank { ivfStages.first().titleEn } ?: ivfStages.first().titleEn
    val ivfProgress = remember(treatmentType, ivfStageTitle, pregnancyProfile?.treatmentStartDate, ivfLogs) {
        FertilityAndTreatmentCatalog.computeTreatmentProgress(
            treatmentType = treatmentType,
            currentStage = ivfStageTitle,
            treatmentStartDateStr = pregnancyProfile?.treatmentStartDate.orEmpty(),
            ivfLogs = ivfLogs
        )
    }
    val ivfStageObj = ivfStages[ivfProgress.stageIndex]
    val ivfDay = ivfProgress.cycleDayCount ?: (ivfProgress.stageIndex + 1)
    var showHelpDialog by remember { mutableStateOf(false) }
    val name = accountLabel.trim().ifBlank { "Maa See Care" }
    val initial = name.firstOrNull()?.uppercase() ?: "M"

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = tr(lang, "More", "और", "More"),
            color = DsInk,
            fontFamily = PlayfairDisplayFontFamily,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        // Profile card
        DsCard(padding = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF5B3FE0), Color(0xFFE0458C)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initial, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        color = DsInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "IUI / IVF · ${tr(lang, "Day", "दिन", "Day")} $ivfDay · ${ivfStageObj.localizedTitle(lang)}",
                        color = DsIndigo,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                DsPill(
                    text = "$treatmentType",
                    bg = DsRoseLight,
                    fg = DsRoseDark
                )
            }
        }

        // Care & tools
        Text(
            text = tr(lang, "CARE & TOOLS", "देखभाल और टूल", "CARE & TOOLS"),
            color = DsMuted,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
        )
        MoreGroup {
            MoreDesignRow(
                icon = Icons.Filled.MedicalServices,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Treatment & scans", "ट्रीटमेंट और स्कैन", "Treatment & scans"),
                sub = tr(lang, "Stages, follicles, medicines & scans", "स्टेज, फॉलिकल, दवाएं और स्कैन", "Stages, follicles, medicines & scans"),
                tag = "ivf_more_treatment_scans",
                onClick = onOpenCarePlan
            )
            MoreDivider()
            MoreDesignRow(
                icon = Icons.Filled.Alarm,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Care plan & reminders", "केयर प्लान और रिमाइंडर", "Care plan & reminders"),
                sub = tr(lang, "Appointments, tests, medicines", "जांच, दवाइयां, अपॉइंटमेंट", "Appointments, tests, medicines"),
                tag = "preg_more_care_plan",
                onClick = onOpenCarePlan
            )
            MoreDivider()
            MoreDesignRow(
                icon = Icons.Filled.People,
                tint = DsRose,
                bg = DsRoseLight,
                title = tr(lang, "Family circle", "फैमिली सर्कल", "Family circle"),
                sub = tr(lang, "Partner sharing & consent", "पार्टनर शेयरिंग और सहमति", "Partner sharing & consent"),
                tag = "preg_more_family_circle",
                onClick = onOpenFamilyCircle
            )
            MoreDivider()
            MoreDesignRow(
                icon = Icons.Filled.CreditCard,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Membership & plans", "सदस्यता और प्लान", "Membership & plans"),
                sub = tr(lang, "Active plan, vouchers, payments", "सक्रिय प्लान, वाउचर, भुगतान", "Active plan, vouchers, payments"),
                tag = "preg_more_membership",
                onClick = onOpenMembership
            )
            MoreDivider()
            MoreDesignRow(
                icon = Icons.Filled.Star,
                tint = DsRose,
                bg = DsRoseLight,
                title = tr(lang, "Reviews & feedback", "रिव्यू और फ़ीडबैक", "Reviews & feedback"),
                sub = tr(lang, "Share your experience with consent", "सहमति से अपना अनुभव साझा करें", "Share your experience"),
                tag = "preg_more_reviews",
                onClick = onOpenReviews
            )
        }

        // Settings & privacy
        Text(
            text = tr(lang, "SETTINGS & PRIVACY", "सेटिंग्स और गोपनीयता", "SETTINGS & PRIVACY"),
            color = DsMuted,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
        )
        MoreGroup {
            MoreDesignRow(
                icon = Icons.Filled.Settings,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Settings", "सेटिंग्स", "Settings"),
                sub = tr(lang, "Language, notifications & journey", "भाषा, सूचनाएँ और यात्रा", "Language, notifications & journey"),
                tag = "preg_more_settings",
                onClick = onOpenSettings
            )
            MoreDivider()
            MoreDesignRow(
                icon = Icons.Filled.Shield,
                tint = DsSage,
                bg = DsSageBg,
                title = tr(lang, "Privacy & consent", "गोपनीयता और सहमति", "Privacy & consent"),
                sub = tr(lang, "Data, DPDP, export & erase", "डेटा, DPDP, एक्सपोर्ट और मिटाना", "Data, DPDP, export & erase"),
                tag = "preg_more_privacy",
                onClick = onOpenPrivacy
            )
            MoreDivider()
            MoreDesignRow(
                icon = Icons.Filled.Phone,
                tint = DsIndigo,
                bg = DsIndigoLight,
                title = tr(lang, "Help & support", "मदद और सहायता", "Help & support"),
                sub = tr(lang, "Quick help & emergency numbers", "जल्दी मदद और इमरजेंसी नंबर", "Quick help & emergency numbers"),
                tag = "preg_more_help",
                onClick = { showHelpDialog = true }
            )
        }

        // Emergency SOS
        Surface(
            onClick = onOpenSos,
            shape = RoundedCornerShape(16.dp),
            color = DsCrimsonBg,
            border = BorderStroke(1.dp, Color(0xFFF6C9D2)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("preg_more_sos")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFFFFE0E6)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Emergency, contentDescription = null, tint = DsCrimson, modifier = Modifier.size(17.dp))
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "Emergency SOS", "आपातकालीन SOS", "Emergency SOS"),
                        color = Color(0xFFB3261E),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(lang, "Call doctor or 108 right away", "डॉक्टर या 108 को तुरंत कॉल करें", "Doctor ya 108 ko turant call karo"),
                        color = DsMuted,
                        fontSize = 9.sp
                    )
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = DsCrimson, modifier = Modifier.size(18.dp))
            }
        }

        TextButton(
            onClick = { signOut(credentialManager, scope) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).testTag("preg_more_signout")
        ) {
            Text(
                text = tr(lang, "Sign out", "लॉग आउट करें", "Sign out"),
                color = DsMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(4.dp))
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            title = { Text(tr(lang, "Help & support", "मदद और सहायता", "Help & support")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = tr(
                            lang,
                            "1. In an emergency, call 108 or your doctor right away.\n2. For app help, open Settings to change language, notifications or journey.\n3. For privacy and data requests, open Privacy & consent.",
                            "1. इमरजेंसी में तुरंत 108 या अपने डॉक्टर को कॉल करें।\n2. ऐप की मदद के लिए सेटिंग्स में भाषा, सूचनाएँ या यात्रा बदलें।\n3. प्राइवेसी और डेटा के लिए Privacy & consent खोलें।",
                            "1. Emergency me turant 108 ya apne doctor ko call karo.\n2. App help ke liye Settings me language, notifications ya journey badlo.\n3. Privacy aur data ke liye Privacy & consent kholo."
                        ),
                        color = DsMuted,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showHelpDialog = false
                        onOpenSos()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DsCrimson)
                ) {
                    Text(tr(lang, "Open Emergency SOS", "इमरजेंसी SOS खोलें", "Open Emergency SOS"), color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text(tr(lang, "Close", "बंद करें", "Close"))
                }
            }
        )
    }
}

@Composable
private fun MoreGroup(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, DsBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { content() }
    }
}

@Composable
private fun MoreDivider() {
    Box(modifier = Modifier.fillMaxWidth().padding(start = 50.dp).height(1.dp).background(DsBorder))
}

@Composable
private fun MoreDesignRow(
    icon: ImageVector,
    tint: Color,
    bg: Color,
    title: String,
    sub: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = DsInk, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(sub, color = DsMuted, fontSize = 8.5.sp, maxLines = 1)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = DsMuted, modifier = Modifier.size(17.dp))
        }
    }
}
