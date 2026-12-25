package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.repository.ReferEarnStatus
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WellnessSage

@Composable
fun ReferEarnWalletCard(
    lang: AppLang,
    status: ReferEarnStatus?,
    busy: Boolean,
    onRefresh: () -> Unit,
    onOpenMembership: () -> Unit,
    onStatusMessage: (String) -> Unit,
    fallbackAccountId: String = ""
) {
    val context = LocalContext.current
    var showTermsDialog by remember { mutableStateOf(false) }

    CareSectionCard(
        title = tr(lang, "Refer & Earn Wallet", "रेफर और कमाएं (वॉलेट)"),
        icon = Icons.Filled.CardGiftcard,
        action = {
            IconButton(
                onClick = onRefresh,
                enabled = !busy,
                modifier = Modifier.size(48.dp).testTag("refer_earn_refresh_btn")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Refresh referral wallet")
            }
        }
    ) {
        if (status == null) {
            if (fallbackAccountId.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(lang, "Your Permanent Invite Code (Account ID)", "आपका स्थायी इनवाइट कोड (Account ID)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = fallbackAccountId,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = BrandIndigo,
                                modifier = Modifier.testTag("refer_earn_code_text")
                            )
                        }
                        IconButton(
                            onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cb?.setPrimaryClip(ClipData.newPlainText("Invite Code", fallbackAccountId))
                                onStatusMessage(tr(lang, "Invite code copied: $fallbackAccountId", "इनवाइट कोड कॉपी हो गया: $fallbackAccountId"))
                            },
                            modifier = Modifier.size(48.dp).testTag("refer_earn_copy_btn")
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy permanent invite code", tint = BrandIndigo)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            Text(
                text = tr(
                    lang,
                    "Invite friends, mothers, husbands or family members using your permanent Account ID above and earn wallet credits you can use directly while buying any plan.",
                    "अपनी सहेलियों, माताओं, पति या परिवार के सदस्यों को ऊपर दिए गए अपने स्थायी Account ID से जोड़ें और वॉलेट बैलेंस कमाएं जिसे प्लान लेते समय सीधे घटा सकते हैं।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onRefresh,
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("refer_earn_load_btn")
            ) {
                Text(if (busy) tr(lang, "Loading...", "लोड हो रहा है...") else tr(lang, "Load Wallet & Referral Earnings", "वॉलेट और रेफरल कमाई देखें"))
            }
            return@CareSectionCard
        }

        val cfg = status.config
        val w = status.wallet
        val isHindi = lang == AppLang.HI

        if (!cfg.enabled) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr(
                        lang,
                        "Refer & Earn is currently paused by Clinic Admin. Your existing wallet balance (₹${w.balanceInr}) stays safe.",
                        "रेफर एंड अर्न अभी एडमिन द्वारा अस्थायी रूप से बंद है। आपका मौजूदा वॉलेट बैलेंस (₹${w.balanceInr}) सुरक्षित है।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
            return@CareSectionCard
        }

        if (!status.roleEligible) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = tr(
                        lang,
                        "Your account role (${status.userRole}) is not currently enabled for referrals by Admin rules. Eligible roles: ${cfg.eligibleRoles.joinToString(", ")}.",
                        "एडमिन नियमों के अनुसार अभी आपका रोल (${status.userRole}) रेफरल के लिए योग्य नहीं है। योग्य रोल: ${cfg.eligibleRoles.joinToString(", ")}।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = { showTermsDialog = true }) {
                Text(tr(lang, "View Terms & Conditions", "नियम व शर्तें (T&C) देखें"))
            }
            return@CareSectionCard
        }

        // Wallet summary banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WellnessSage.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, WellnessSage.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = WellnessSage, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = tr(lang, "Wallet Balance", "वॉलेट बैलेंस"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "₹${w.balanceInr}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = WellnessSage,
                            modifier = Modifier.testTag("refer_earn_balance_text")
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BrandIndigo.copy(alpha = 0.14f),
                        modifier = Modifier.testTag("refer_earn_badge_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Milestone badge",
                                tint = BrandIndigo,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = status.badge.label(isHindi),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = BrandIndigo
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr(lang, "${w.qualifiedReferrals} Active Referrals", "${w.qualifiedReferrals} सफल रेफरल"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandIndigo
                    )
                    Text(
                        text = tr(lang, "Total earned: ₹${w.totalEarnedInr}", "कुल कमाई: ₹${w.totalEarnedInr}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (w.freePlanCredits > 0) {
            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BrandRose.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, BrandRose),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = tr(
                            lang,
                            "🎉 ${w.freePlanCredits} FREE Plan Reward ready! (${w.freePlanId})",
                            "🎉 ${w.freePlanCredits} FREE प्लान रिवॉर्ड तैयार है! (${w.freePlanId})"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = BrandRose,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onOpenMembership,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(tr(lang, "Redeem", "इस्तेमाल करें"))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = cfg.rewardSummary(isHindi),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = BrandIndigo
        )

        if (cfg.friendWelcomeDiscountInr > 0) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = BrandRose.copy(alpha = 0.09f),
                modifier = Modifier.fillMaxWidth().testTag("refer_earn_friend_bonus_text")
            ) {
                Text(
                    text = tr(
                        lang,
                        "🎁 Double Benefit: Your friend gets ₹${cfg.friendWelcomeDiscountInr} Welcome Discount too!",
                        "🎁 डबल फायदा: आपके दोस्त को भी तुरंत ₹${cfg.friendWelcomeDiscountInr} की छूट मिलेगी!"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandRose,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Milestone progress bar when in milestone mode
        if (cfg.rewardMode.startsWith("MILESTONE", ignoreCase = true) && cfg.milestoneCount > 0) {
            val doneInCycle = w.qualifiedReferrals % cfg.milestoneCount
            val progress = (doneInCycle.toFloat() / cfg.milestoneCount.toFloat()).coerceIn(0f, 1f)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = BrandRose,
                trackColor = BrandRose.copy(alpha = 0.15f),
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = tr(
                    lang,
                    "$doneInCycle / ${cfg.milestoneCount} referrals completed towards next reward",
                    "अगले रिवॉर्ड के लिए $doneInCycle / ${cfg.milestoneCount} रेफरल पूरे हुए"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Extra Streak Surprise Bonus progress
        if (cfg.streakTargetCount > 0 && cfg.streakBonusInr > 0) {
            val streakDone = w.qualifiedReferrals % cfg.streakTargetCount
            val streakProgress = (streakDone.toFloat() / cfg.streakTargetCount.toFloat()).coerceIn(0f, 1f)
            Spacer(Modifier.height(8.dp))
            Column(modifier = Modifier.fillMaxWidth().testTag("refer_earn_streak_progress")) {
                LinearProgressIndicator(
                    progress = { streakProgress },
                    color = BrandIndigo,
                    trackColor = BrandIndigo.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tr(
                        lang,
                        "🔥 Streak Bonus: $streakDone / ${cfg.streakTargetCount} referrals to +₹${cfg.streakBonusInr} extra (Earned: ${w.streakBonusCount}x)",
                        "🔥 स्ट्रीक बोनस: +₹${cfg.streakBonusInr} एक्स्ट्रा पाने के लिए $streakDone / ${cfg.streakTargetCount} रेफरल (अब तक: ${w.streakBonusCount}x)"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandIndigo
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        val permanentCode = fallbackAccountId.ifBlank { w.code }.trim().uppercase()
        // Permanent Invite Code box (Client Account ID)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(lang, "Your Permanent Invite Code (Account ID)", "आपका स्थायी इनवाइट कोड (Account ID)"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = permanentCode.ifBlank { "—" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandIndigo,
                        modifier = Modifier.testTag("refer_earn_code_text")
                    )
                }
                IconButton(
                    onClick = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cb?.setPrimaryClip(ClipData.newPlainText("Invite Code", permanentCode))
                        onStatusMessage(tr(lang, "Permanent invite code copied: $permanentCode", "स्थायी इनवाइट कोड कॉपी हो गया: $permanentCode"))
                    },
                    modifier = Modifier.size(48.dp).testTag("refer_earn_copy_btn")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy permanent invite code", tint = BrandIndigo)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val shareText = tr(
                        lang,
                        "Join me on Maa See Care for pregnancy, IVF & baby care guidance! Enter my invite code $permanentCode ${if (status.shareLink.isNotBlank()) "or link: ${status.shareLink}" else ""} during signup to connect with me.",
                        "गर्भावस्था, IVF और शिशु देखभाल के लिए Maa See Care से जुड़ें! साइनअप करते समय मेरा इनवाइट कोड $permanentCode ${if (status.shareLink.isNotBlank()) "या लिंक: ${status.shareLink}" else ""} डालें।"
                    )
                    val waIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        setPackage("com.whatsapp")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (runCatching { context.startActivity(waIntent) }.isFailure) {
                        val chooser = Intent.createChooser(
                            Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            },
                            tr(lang, "Share Referral Link", "रेफरल लिंक शेयर करें")
                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        runCatching { context.startActivity(chooser) }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("refer_earn_share_btn")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(lang, "Share", "शेयर करें"))
            }
            OutlinedButton(
                onClick = onOpenMembership,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("refer_earn_use_wallet_btn")
            ) {
                Text(tr(lang, "Use in Plan", "प्लान में घटाएं"))
            }
        }

        if (w.transactions.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = tr(lang, "Recent Wallet Activity", "हाल की वॉलेट गतिविधि"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            w.transactions.take(4).forEach { tx ->
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                ) {
                    Text(tx.note.ifBlank { tx.type }, style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                    val sign = if (tx.amountInr >= 0) "+" else ""
                    Text(
                        text = "$sign₹${tx.amountInr}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (tx.amountInr >= 0) WellnessSage else MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = { showTermsDialog = true },
            modifier = Modifier.heightIn(min = 48.dp).testTag("refer_earn_terms_btn")
        ) {
            Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(tr(lang, "Terms, Eligibility & Rules (T&C)", "नियम, योग्यता और शर्तें (T&C)"))
        }
    }

    if (showTermsDialog && status != null) {
        val cfg = status.config
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text(tr(lang, "Refer & Earn Terms & Conditions", "रेफर एंड अर्न नियम व शर्तें")) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = if (lang == AppLang.HI) cfg.termsTextHi.ifBlank { cfg.termsTextEn }
                        else cfg.termsTextEn.ifBlank { cfg.termsTextHi },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(10.dp)) {
                            Text("• ${tr(lang, "Reward Rule", "रिवॉर्ड नियम")}: ${cfg.rewardSummary(lang == AppLang.HI)}", style = MaterialTheme.typography.labelSmall)
                            if (cfg.friendWelcomeDiscountInr > 0) {
                                Text("• ${tr(lang, "Friend Welcome Discount", "दोस्त को वेलकम छूट")}: ₹${cfg.friendWelcomeDiscountInr}", style = MaterialTheme.typography.labelSmall)
                            }
                            if (cfg.streakTargetCount > 0 && cfg.streakBonusInr > 0) {
                                Text("• ${tr(lang, "Streak Surprise Bonus", "स्ट्रीक सरप्राइज़ बोनस")}: +₹${cfg.streakBonusInr} ${tr(lang, "every", "हर")} ${cfg.streakTargetCount} ${tr(lang, "referrals", "रेफरल पर")}", style = MaterialTheme.typography.labelSmall)
                            }
                            Text("• ${tr(lang, "Min Plan to Earn", "कमाने के लिए न्यूनतम प्लान")}: ₹${cfg.minPlanAmountToEarnInr}", style = MaterialTheme.typography.labelSmall)
                            Text("• ${tr(lang, "Min Plan to Redeem", "उपयोग के लिए न्यूनतम प्लान")}: ₹${cfg.minPlanAmountToRedeemInr}", style = MaterialTheme.typography.labelSmall)
                            Text("• ${tr(lang, "Max Wallet Use / Order", "प्रति ऑर्डर अधिकतम उपयोग")}: ₹${cfg.maxWalletUsePerOrderInr}", style = MaterialTheme.typography.labelSmall)
                            Text("• ${tr(lang, "Eligible Roles", "योग्य सदस्य")}: ${cfg.eligibleRoles.joinToString(", ")}", style = MaterialTheme.typography.labelSmall)
                            Text("• ${tr(lang, "Paid Activation Required", "भुगतान के बाद क्रेडिट")}: ${if (cfg.requirePaidActivation) tr(lang, "Yes", "हाँ") else tr(lang, "No", "नहीं")}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showTermsDialog = false }) {
                    Text(tr(lang, "Got It", "समझ गए"))
                }
            }
        )
    }
}
