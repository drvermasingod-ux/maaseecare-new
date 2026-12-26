package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLang
import com.example.core.tr
import com.example.ui.components.enterOnce
import com.example.ui.components.pressScale
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.CardSurface
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.WarmIvory

/**
 * "More" tab hub (Design A). Every row opens an existing screen or action —
 * no feature is dropped when the bottom navigation moves from 5 tabs to 4.
 */
@Composable
fun MoreHubScreen(
    lang: AppLang,
    accountLabel: String,
    journeyLabel: String,
    onOpenCarePlan: () -> Unit,
    onOpenReviews: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFamilyCircle: () -> Unit,
    onOpenMembership: () -> Unit,
    onOpenSos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = tr(lang, "More", "और", "More", "अधिक", "আরও", "மேலும்"),
            color = DeepPlumInk,
            fontSize = 25.sp,
            fontWeight = FontWeight.SemiBold
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WarmIvory,
                    border = BorderStroke(1.dp, SoftBorder),
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.People,
                        contentDescription = null,
                        tint = BrandIndigo,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(accountLabel, color = DeepPlumInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    Text(journeyLabel, color = BrandIndigo, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Text(
            text = tr(lang, "Care and tools", "देखभाल और टूल", "Care and tools", "काळजी व साधने", "যত্ন ও টুল", "பராமரிப்பு மற்றும் கருவிகள்"),
            color = MutedPlum,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
        )

        MoreRow(Icons.Filled.Alarm,
            tr(lang, "Care plan and reminders", "केयर प्लान और रिमाइंडर"),
            tr(lang, "Calendar and alarms", "कैलेंडर और अलार्म"), lang, onOpenCarePlan, 1)
        MoreRow(Icons.Filled.People,
            tr(lang, "Family circle", "फैमिली सर्कल"),
            tr(lang, "Partner sharing and consent", "पार्टनर शेयरिंग और सहमति"), lang, onOpenFamilyCircle, 2)
        MoreRow(Icons.Filled.CreditCard,
            tr(lang, "Membership and plans", "सदस्यता और प्लान"),
            tr(lang, "Active plan, vouchers and payments", "सक्रिय प्लान, वाउचर और भुगतान"), lang, onOpenMembership, 3)
        MoreRow(Icons.Filled.Star,
            tr(lang, "Reviews and feedback", "रिव्यू और फ़ीडबैक"),
            tr(lang, "Share your experience with consent", "सहमति से अपना अनुभव साझा करें"), lang, onOpenReviews, 4)

        Text(
            text = tr(lang, "Privacy and settings", "गोपनीयता और सेटिंग्स", "Privacy and settings", "गोपनीयता व सेटिंग्ज", "গোপনীয়তা ও সেটিংস্", "தனியுரிமை மற்றும் அமைப்புகள்"),
            color = MutedPlum,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
        )

        MoreRow(Icons.Filled.Shield,
            tr(lang, "Privacy, DPDP and consents", "गोपनीयता, DPDP और सहमति"),
            tr(lang, "Language, memory, export and erasure", "भाषा, मेमोरी, निर्यात और हटाना"), lang, onOpenPrivacy, 5)
        MoreRow(Icons.Filled.Settings,
            tr(lang, "Settings", "सेटिंग्स"),
            tr(lang, "Notifications, journey switch, sign out", "सूचनाएँ, यात्रा बदलें, लॉग आउट"), lang, onOpenSettings, 6)

        Spacer(Modifier.height(8.dp))
        Surface(
            onClick = onOpenSos,
            shape = RoundedCornerShape(12.dp),
            color = CardSurface,
            border = BorderStroke(1.dp, SoftBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(14.dp)
            ) {
                Icon(Icons.Filled.Emergency, contentDescription = null, tint = BrandIndigo, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = tr(lang, "Emergency SOS · Call doctor or 108", "आपातकालीन SOS · डॉक्टर या 108 कॉल करें"),
                    color = BrandIndigo,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MoreRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    lang: AppLang,
    onClick: () -> Unit,
    staggerIndex: Int = 0,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, SoftBorder),
        modifier = Modifier.fillMaxWidth().pressScale().enterOnce(staggerIndex)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MutedPlum, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = DeepPlumInk, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = MutedPlum, fontSize = 11.sp)
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MutedPlum,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
