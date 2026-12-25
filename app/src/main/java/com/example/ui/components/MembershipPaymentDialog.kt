package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.MembershipPlan
import com.example.data.model.PaymentBackendHealth
import com.example.data.model.PaymentGateway
import com.example.data.model.PaymentGatewayConfig
import com.example.data.model.PaymentOrderSession
import com.example.data.model.PaymentUiState
import com.example.data.model.PlanCatalogItem
import com.example.data.model.ReferralValidationResult
import com.example.data.model.VoucherValidationResult
import com.example.data.repository.ReferEarnStatus
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WellnessSage

@Composable
fun MembershipPaymentDialog(
    lang: AppLang,
    currentTier: String,
    unlockedJourneys: String = "",
    activePlanId: String = "",
    expiryDateTimeLabel: String = "",
    remainingPlanDays: Int? = null,
    defaultPlan: MembershipPlan = MembershipPlan.PREGNANT_CARE,
    preselectedPlanId: String? = null,
    preselectedVoucherCode: String? = null,
    plans: List<PlanCatalogItem> = PlanCatalogItem.defaultCatalog(),
    paymentConfig: PaymentGatewayConfig,
    paymentUiState: PaymentUiState,
    backendHealth: PaymentBackendHealth?,
    voucherValidation: VoucherValidationResult? = null,
    validatingVoucher: Boolean = false,
    redeemedVoucherCodes: Set<String> = emptySet(),
    savedReferralCode: String = "",
    referralValidation: ReferralValidationResult? = null,
    validatingReferral: Boolean = false,
    referEarnStatus: ReferEarnStatus? = null,
    onApplyVoucher: (MembershipPlan, String) -> Unit = { _, _ -> },
    onApplyVoucherPlan: ((PlanCatalogItem, String) -> Unit)? = null,
    onClearVoucher: () -> Unit = {},
    onApplyReferral: (MembershipPlan, String) -> Unit = { _, _ -> },
    onApplyReferralPlan: ((PlanCatalogItem, String) -> Unit)? = null,
    onClearReferral: () -> Unit = {},
    onStartPayment: (PaymentGateway, MembershipPlan, String, String) -> Unit,
    onStartPaymentPlan: ((PaymentGateway, PlanCatalogItem, String, String) -> Unit)? = null,
    onStartPaymentPlanWithWallet: ((PaymentGateway, PlanCatalogItem, String, String, Boolean, Boolean) -> Unit)? = null,
    onReopenCheckout: (PaymentOrderSession) -> Unit,
    onVerifyPayment: (String) -> Unit,
    onResetPaymentState: () -> Unit,
    onShareToPapa: (PlanCatalogItem, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val activePlanCatalog = remember(plans) {
        plans.filter { it.active }.ifEmpty { PlanCatalogItem.defaultCatalog() }
    }
    val initialPlanItem = remember(defaultPlan, preselectedPlanId, activePlanCatalog) {
        if (!preselectedPlanId.isNullOrBlank()) {
            activePlanCatalog.firstOrNull { it.id.equals(preselectedPlanId, ignoreCase = true) }
        } else {
            null
        } ?: activePlanCatalog.firstOrNull { it.id.equals(defaultPlan.id, ignoreCase = true) }
            ?: activePlanCatalog.firstOrNull { it.journeyScope.equals(defaultPlan.journeyScope, ignoreCase = true) }
            ?: activePlanCatalog.first()
    }
    val availableGateways = remember(paymentConfig, backendHealth) {
        val serverGateways = backendHealth?.takeIf { it.ok }?.enabledGatewaysOnServer?.toSet()
        val combined = if (serverGateways != null && serverGateways.isNotEmpty()) {
            paymentConfig.enabledGateways.intersect(serverGateways).ifEmpty { serverGateways }
        } else {
            paymentConfig.enabledGateways
        }
        PaymentGateway.entries.filter { it in combined }.ifEmpty { listOf(PaymentGateway.YOUPI) }
    }

    val unlockedTokens = remember(unlockedJourneys, currentTier) {
        if (!currentTier.equals("ACTIVE", ignoreCase = true)) {
            emptySet()
        } else {
            unlockedJourneys.split(",").map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
        }
    }

    var selectedPlan by remember(initialPlanItem) { mutableStateOf(initialPlanItem) }
    var selectedGateway by remember(availableGateways, paymentConfig.primaryGateway) {
        mutableStateOf(
            if (paymentConfig.primaryGateway in availableGateways) paymentConfig.primaryGateway
            else availableGateways.first()
        )
    }
    var voucherInput by remember(preselectedVoucherCode) {
        mutableStateOf(preselectedVoucherCode.orEmpty().trim().uppercase())
    }
    var referralInput by remember(savedReferralCode) { mutableStateOf(savedReferralCode) }
    var useWalletChecked by remember { mutableStateOf(false) }
    var utrInput by remember { mutableStateOf("") }

    val appliedVoucher = voucherValidation?.takeIf {
        it.valid && it.planId == selectedPlan.id && it.code.equals(voucherInput.trim(), ignoreCase = true)
    }
    val appliedReferral = referralValidation?.takeIf {
        it.valid && it.code.equals(referralInput.trim(), ignoreCase = true)
    }
    val voucherDiscount = appliedVoucher?.discountInr ?: 0
    val referralDiscount = appliedReferral?.discountInr ?: 0
    val preWalletPayableInr = when {
        appliedVoucher != null && voucherDiscount >= referralDiscount -> appliedVoucher.finalAmountInr
        appliedReferral != null -> appliedReferral.finalAmountInr
        else -> selectedPlan.amountInr
    }
    val usableWalletInr = referEarnStatus?.usableWalletForPlan(preWalletPayableInr) ?: 0
    val walletAppliedInr = if (useWalletChecked) usableWalletInr else 0
    val effectivePayableInr = (preWalletPayableInr - walletAppliedInr).coerceAtLeast(0)
    val canRedeemFreePlan = referEarnStatus?.canRedeemFreePlan(selectedPlan.id) == true
    val effectiveVoucherCode = if (appliedVoucher != null && voucherDiscount >= referralDiscount) appliedVoucher.code else ""
    val effectiveReferralCode = appliedReferral?.code ?: referralInput.trim().uppercase()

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
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Payment, contentDescription = "Membership Payment", tint = BrandRose)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = tr(lang, "Maa See Care Section Plans", "Maa See Care सेक्शन प्लान"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    lang,
                                    "Tier: $currentTier • Unlocked: ${unlockedJourneys.ifBlank { "None" }}",
                                    "स्तर: $currentTier • सक्रिय सेक्शन: ${unlockedJourneys.ifBlank { "कोई नहीं" }}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (currentTier.equals("ACTIVE", true)) WellnessSage else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (currentTier.equals("ACTIVE", true) && expiryDateTimeLabel.isNotBlank()) {
                                val expiredNow = (remainingPlanDays ?: 1) <= 0
                                val countdownText = when {
                                    remainingPlanDays == null -> ""
                                    expiredNow -> tr(lang, " • Expired", " • समाप्त")
                                    else -> tr(lang, " • ${remainingPlanDays}d left", " • $remainingPlanDays दिन शेष")
                                }
                                Text(
                                    text = tr(
                                        lang,
                                        "Expires: $expiryDateTimeLabel$countdownText",
                                        "समाप्ति तिथि व समय: $expiryDateTimeLabel$countdownText"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (expiredNow) MaterialTheme.colorScheme.error else BrandIndigo
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("payment_dialog_close_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = "Close payment dialog")
                    }
                }

                when (paymentUiState) {
                    is PaymentUiState.VerifiedSuccess -> {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = WellnessSage.copy(alpha = 0.12f)),
                            border = BorderStroke(1.dp, WellnessSage)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth().padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Payment Verified", tint = WellnessSage)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        tr(lang, "Plan Automatically Activated!", "प्लान ऑटोमैटिक सक्रिय हो गया!"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = WellnessSage,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(paymentUiState.message, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Order: ${paymentUiState.session.orderId} • Paid ₹${paymentUiState.session.finalAmountInr}" +
                                        (if (paymentUiState.session.walletUsedInr > 0) " + Wallet ₹${paymentUiState.session.walletUsedInr}" else "") +
                                        " • Full Plan ₹${paymentUiState.session.baseAmountInr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        onResetPaymentState()
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("payment_success_done_btn")
                                ) {
                                    Text(tr(lang, "Done", "ठीक है"))
                                }
                            }
                        }
                    }

                    is PaymentUiState.AwaitingCompletion -> {
                        val session = paymentUiState.session
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BrandIndigo.copy(alpha = 0.08f)),
                            border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.35f))
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "${session.gateway.label(lang)} • ₹${session.finalAmountInr}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandIndigo
                                )
                                if (session.discountInr > 0 || session.walletUsedInr > 0) {
                                    val parts = buildList {
                                        add("Plan ₹${session.baseAmountInr}")
                                        if (session.discountInr > 0) add("Discount -₹${session.discountInr}")
                                        if (session.walletUsedInr > 0) add("Wallet -₹${session.walletUsedInr}")
                                    }.joinToString(" ")
                                    Text(
                                        text = "$parts = ${tr(lang, "Payable", "देय")} ₹${session.finalAmountInr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WellnessSage,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(paymentUiState.infoMessage, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Order ID: ${session.orderId} • Plan: ${session.effectivePlanTitleEn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (session.finalAmountInr > 0) {
                                    OutlinedButton(
                                        onClick = { onReopenCheckout(session) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("payment_reopen_checkout_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Reopen checkout", modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(tr(lang, "Re-open Payment Page / UPI App", "पेमेंट पेज / UPI ऐप फिर से खोलें"))
                                    }
                                }

                                if (session.gateway == PaymentGateway.UPI || session.gateway == PaymentGateway.YOUPI) {
                                    OutlinedTextField(
                                        value = utrInput,
                                        onValueChange = { ch ->
                                            utrInput = ch.filter { it.isDigit() }.take(12)
                                        },
                                        label = {
                                            Text(
                                                if (session.gateway == PaymentGateway.YOUPI) {
                                                    tr(lang, "12-Digit UTR (optional for Youpi PG)", "12-अंकों का UTR (वैकल्पिक - Youpi PG)")
                                                } else {
                                                    tr(lang, "12-Digit UPI UTR (requires bank webhook confirm)", "12-अंकों का UPI UTR नंबर")
                                                }
                                            )
                                        },
                                        placeholder = { Text("e.g. 412345678901") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("payment_utr_input")
                                    )
                                }

                                Button(
                                    onClick = { onVerifyPayment(utrInput) },
                                    enabled = session.gateway != PaymentGateway.UPI || utrInput.length == 12,
                                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("payment_verify_btn")
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = "Verify payment", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr(lang, "Verify & Activate Plan", "सत्यापित करें और प्लान चालू करें"))
                                }

                                TextButton(
                                    onClick = {
                                        utrInput = ""
                                        onResetPaymentState()
                                    },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text(tr(lang, "Change Gateway / Plan", "गेटवे या प्लान बदलें"))
                                }
                            }
                        }
                    }

                    else -> {
                        if (paymentUiState is PaymentUiState.Error) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = paymentUiState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    val recSession = paymentUiState.recoverableSession
                                    if (recSession != null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onReopenCheckout(recSession) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(tr(lang, "Retry Open", "फिर खोलें"))
                                            }
                                            Button(
                                                onClick = { onVerifyPayment(utrInput) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(tr(lang, "Retry Verify", "फिर जांचें"))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = tr(lang, "1. Select Section Plan (All 4 Journeys Supported)", "1. सेक्शन प्लान चुनें (सभी 4 यात्राएं)"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activePlanCatalog.forEach { plan ->
                                val isSelected = selectedPlan.id == plan.id
                                val isPlanUnlocked = "ALL" in unlockedTokens ||
                                    plan.journeyScope in unlockedTokens ||
                                    (activePlanId.equals(plan.id, ignoreCase = true) && currentTier.equals("ACTIVE", true))
                                val accessLabels = plan.access.grantedLabels(lang)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) BrandRose.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) BrandRose else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedPlan = plan
                                            if (voucherValidation != null) onClearVoucher()
                                            if (referralValidation != null) onClearReferral()
                                        }
                                        .testTag("plan_card_${plan.id.lowercase()}")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                 Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(plan.title(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                    if (isPlanUnlocked) {
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = WellnessSage.copy(alpha = 0.16f)
                                                        ) {
                                                            Text(
                                                                text = tr(lang, "Unlocked", "सक्रिय"),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = WellnessSage,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(plan.badgeEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (plan.maxSharedMembers >= 3) BrandRose.copy(alpha = 0.14f)
                                                        else if (plan.maxSharedMembers >= 1) BrandIndigo.copy(alpha = 0.12f)
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    ) {
                                                        Text(
                                                            text = plan.shareBadge(lang),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = if (plan.maxSharedMembers >= 3) BrandRose
                                                            else if (plan.maxSharedMembers >= 1) BrandIndigo
                                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "₹${plan.amountInr}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandIndigo
                                            )
                                        }
                                        if (accessLabels.isNotEmpty()) {
                                            accessLabels.chunked(3).forEach { rowItems ->
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    rowItems.forEach { featLabel ->
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = WellnessSage.copy(alpha = 0.12f)
                                                        ) {
                                                            Text(
                                                                text = "✓ $featLabel",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = WellnessSage,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (plan.highlights.isNotEmpty()) {
                                            Text(
                                                text = plan.highlights.take(3).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = tr(lang, "2. Promo / Voucher Code (1-Time Use Only)", "2. वाउचर / कूपन कोड (केवल 1 बार उपयोग)"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = voucherInput,
                                onValueChange = { raw ->
                                    voucherInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(32)
                                    if (voucherValidation != null) onClearVoucher()
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.LocalOffer, contentDescription = "Voucher code", modifier = Modifier.size(18.dp))
                                },
                                label = { Text(tr(lang, "Enter Coupon Code", "कूपन कोड लिखें")) },
                                placeholder = { Text("MAA50") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                modifier = Modifier.weight(1f).testTag("payment_voucher_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    if (onApplyVoucherPlan != null) onApplyVoucherPlan(selectedPlan, voucherInput.trim())
                                    else onApplyVoucher(selectedPlan.toLegacyPlan(), voucherInput.trim())
                                },
                                enabled = !validatingVoucher && voucherInput.trim().length >= 3,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 52.dp).testTag("payment_apply_voucher_btn")
                            ) {
                                if (validatingVoucher) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Text(tr(lang, "Apply", "लागू करें"))
                                }
                            }
                        }

                        if (redeemedVoucherCodes.isNotEmpty()) {
                            Text(
                                text = tr(
                                    lang,
                                    "Already used on your account: ${redeemedVoucherCodes.joinToString(", ")}",
                                    "आपके खाते पर पहले उपयोग हो चुके वाउचर: ${redeemedVoucherCodes.joinToString(", ")}"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (voucherValidation != null && voucherValidation.planId == selectedPlan.id) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (voucherValidation.valid) WellnessSage.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (voucherValidation.valid) {
                                        "${voucherValidation.discountLabel}: -₹${voucherValidation.discountInr} (${tr(lang, "Payable", "देय")}: ₹${voucherValidation.finalAmountInr})"
                                    } else {
                                        voucherValidation.message
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (voucherValidation.valid) WellnessSage else MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Text(
                            text = tr(lang, "Doctor / Partner Clinic Referral Code (Optional)", "डॉक्टर / क्लिनिक रेफरल कोड (वैकल्पिक)"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = referralInput,
                                onValueChange = { raw ->
                                    referralInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(24)
                                    if (referralValidation != null) onClearReferral()
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.LocalHospital, contentDescription = "Doctor referral", modifier = Modifier.size(18.dp))
                                },
                                label = { Text(tr(lang, "Doctor / Clinic Code", "डॉक्टर रेफरल कोड")) },
                                placeholder = { Text("DRMEERA10") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                modifier = Modifier.weight(1f).testTag("payment_referral_input")
                            )
                            OutlinedButton(
                                onClick = {
                                    if (onApplyReferralPlan != null) onApplyReferralPlan(selectedPlan, referralInput.trim())
                                    else onApplyReferral(selectedPlan.toLegacyPlan(), referralInput.trim())
                                },
                                enabled = !validatingReferral && referralInput.trim().length >= 3,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 52.dp).testTag("payment_apply_referral_btn")
                            ) {
                                if (validatingReferral) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Text(tr(lang, "Verify", "जांचें"))
                                }
                            }
                        }

                        if (referralValidation != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (referralValidation.valid) WellnessSage.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val docMeta = listOf(referralValidation.doctorName, referralValidation.clinicName)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                Text(
                                    text = if (referralValidation.valid) {
                                        "${docMeta.ifBlank { referralValidation.code }}: -${referralValidation.discountPercent}% (-₹${referralValidation.discountInr}, ${tr(lang, "Payable", "देय")}: ₹${referralValidation.finalAmountInr})"
                                    } else {
                                        referralValidation.message
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (referralValidation.valid) WellnessSage else MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Text(
                            text = tr(lang, "3. Choose Payment Gateway", "3. पेमेंट गेटवे चुनें"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            availableGateways.forEach { gw ->
                                val isSelected = selectedGateway == gw
                                val secretReady = backendHealth?.secretConfiguredMap?.get(gw)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) BrandIndigo.copy(alpha = 0.09f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) BrandIndigo else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedGateway = gw }
                                        .testTag("gateway_card_${gw.code.lowercase()}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(
                                                Icons.Filled.AccountBalanceWallet,
                                                contentDescription = gw.titleEn,
                                                tint = if (isSelected) BrandIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                Text(gw.label(lang), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                                Text(gw.subtitle(lang), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        if (secretReady != null) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (secretReady) WellnessSage.copy(alpha = 0.16f) else Color.Gray.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = if (secretReady) "Live" else "Key needed",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (secretReady) WellnessSage else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedGateway == PaymentGateway.UPI && effectivePayableInr > 0) {
                            Text(
                                text = tr(
                                    lang,
                                    "Note: Direct UPI requires confirmed bank/webhook settlement to prevent fake UTR edits. Choose Youpi PG, Razorpay, Cashfree, or MobiKwik for instant auto-activation.",
                                    "नोट: नकली UTR रोकने के लिए Direct UPI में बैंक/वेबहुक पुष्टि जरूरी है। तुरंत ऑटो-एक्टिवेशन के लिए Youpi PG, Razorpay, Cashfree या MobiKwik चुनें।"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Refer & Earn Wallet Deduction & Free Plan Reward Section
                        if (referEarnStatus?.config?.enabled == true && (usableWalletInr > 0 || canRedeemFreePlan)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WellnessSage.copy(alpha = 0.11f),
                                border = BorderStroke(1.dp, WellnessSage.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                                    if (usableWalletInr > 0) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = tr(lang, "Use Refer & Earn Wallet Credit", "रेफर एंड अर्न वॉलेट बैलेंस उपयोग करें"),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = WellnessSage
                                                )
                                                Text(
                                                    text = tr(
                                                        lang,
                                                        "Available: ₹${referEarnStatus.wallet.balanceInr} • Deduct ₹$usableWalletInr on this ₹${selectedPlan.amountInr} plan",
                                                        "उपलब्ध: ₹${referEarnStatus.wallet.balanceInr} • ₹${selectedPlan.amountInr} प्लान पर ₹$usableWalletInr घटाएं"
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = useWalletChecked,
                                                onCheckedChange = { useWalletChecked = it },
                                                modifier = Modifier.testTag("payment_use_wallet_switch")
                                            )
                                        }
                                        if (useWalletChecked) {
                                            Text(
                                                text = tr(
                                                    lang,
                                                    "Plan ₹${selectedPlan.amountInr} − Wallet ₹$walletAppliedInr = Payable ₹$effectivePayableInr (Full ₹${selectedPlan.amountInr} plan activates!)",
                                                    "प्लान ₹${selectedPlan.amountInr} − वॉलेट ₹$walletAppliedInr = देय ₹$effectivePayableInr (पूरा ₹${selectedPlan.amountInr} प्लान चालू होगा!)"
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandIndigo
                                            )
                                        }
                                    }
                                    if (canRedeemFreePlan) {
                                        Button(
                                            onClick = {
                                                onStartPaymentPlanWithWallet?.invoke(
                                                    selectedGateway,
                                                    selectedPlan,
                                                    effectiveVoucherCode,
                                                    effectiveReferralCode,
                                                    false,
                                                    true
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("payment_redeem_free_plan_btn")
                                        ) {
                                            Text(
                                                tr(
                                                    lang,
                                                    "🎉 Activate FREE with Milestone Reward (${referEarnStatus.wallet.freePlanCredits} left)",
                                                    "🎉 रेफरल रिवॉर्ड से FREE चालू करें (${referEarnStatus.wallet.freePlanCredits} शेष)"
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val isLoading = paymentUiState is PaymentUiState.CreatingOrder || paymentUiState is PaymentUiState.Verifying
                        Button(
                            onClick = {
                                if (onStartPaymentPlanWithWallet != null) {
                                    onStartPaymentPlanWithWallet(
                                        selectedGateway,
                                        selectedPlan,
                                        effectiveVoucherCode,
                                        effectiveReferralCode,
                                        useWalletChecked && usableWalletInr > 0,
                                        false
                                    )
                                } else if (onStartPaymentPlan != null) {
                                    onStartPaymentPlan(selectedGateway, selectedPlan, effectiveVoucherCode, effectiveReferralCode)
                                } else {
                                    onStartPayment(selectedGateway, selectedPlan.toLegacyPlan(), effectiveVoucherCode, effectiveReferralCode)
                                }
                            },
                            enabled = !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (effectivePayableInr == 0) WellnessSage else BrandRose
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("payment_pay_now_btn")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(tr(lang, "Connecting securely...", "सुरक्षित कनेक्शन हो रहा है..."))
                            } else if (effectivePayableInr == 0 && walletAppliedInr > 0) {
                                Text(
                                    tr(
                                        lang,
                                        "Activate Plan with ₹$walletAppliedInr Wallet Credit",
                                        "वॉलेट ₹$walletAppliedInr से प्लान चालू करें"
                                    )
                                )
                            } else if (effectivePayableInr == 0) {
                                Text(
                                    tr(
                                        lang,
                                        "Activate Free with Voucher ($effectiveVoucherCode)",
                                        "वाउचर ($effectiveVoucherCode) से मुफ्त चालू करें"
                                    )
                                )
                            } else {
                                Text(
                                    tr(
                                        lang,
                                        "Pay ₹$effectivePayableInr via ${selectedGateway.titleEn}",
                                        "${selectedGateway.titleHi} से ₹$effectivePayableInr भुगतान करें"
                                    )
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                onShareToPapa(
                                    selectedPlan,
                                    effectiveVoucherCode.ifBlank { voucherInput.trim().uppercase() }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("payment_share_papa_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Ask Papa to pay on WhatsApp",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                tr(
                                    lang,
                                    "Ask Papa to Pay on WhatsApp",
                                    "पापा को WhatsApp पर पेमेंट लिंक भेजें"
                                )
                            )
                        }

                        Text(
                            text = tr(
                                lang,
                                "Tamper-proof pricing: Cloudflare verifies the exact plan price, signed HMAC order token, single-use voucher lock & paid gateway amount before unlocking.",
                                "सख्त सुरक्षा: Cloudflare सर्वर से सही कीमत, साइंड ऑर्डर टोकन, 1-बार कूपन लॉक और पेमेंट राशि जांचने के बाद ही प्लान चालू होता है।"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
