package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.AdminAiGovernanceConfig
import com.example.data.model.AiModelOption
import com.example.data.model.JourneyAssistantConfig
import com.example.data.model.JourneyType
import com.example.data.model.PaymentBackendHealth
import com.example.data.model.PaymentGateway
import com.example.data.model.PaymentGatewayConfig
import com.example.data.model.SafetyStrictness
import com.example.data.model.UserProfile
import com.example.data.repository.AdminStaffSession
import com.example.ui.components.BrandGradientHeader
import com.example.ui.components.CareSectionCard
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WellnessSage
import kotlin.math.roundToInt

@Composable
fun AdminAiDashboardScreen(
    lang: AppLang,
    userProfile: UserProfile,
    governanceConfig: AdminAiGovernanceConfig,
    paymentConfig: PaymentGatewayConfig = PaymentGatewayConfig(),
    backendHealth: PaymentBackendHealth? = null,
    checkingBackendHealth: Boolean = false,
    onSaveGovernanceConfig: (AdminAiGovernanceConfig) -> Unit,
    onUpdateMembershipTier: (String) -> Unit,
    onUpdateSectionUnlocks: (tier: String, unlockedJourneys: String, activePlanId: String) -> Unit = { tier, _, _ ->
        onUpdateMembershipTier(tier)
    },
    onSavePaymentConfig: (PaymentGatewayConfig) -> Unit = {},
    onCheckPaymentBackendHealth: (String) -> Unit = {},
    onSyncFromWebAdmin: (String) -> Unit = {},
    adminStaffSession: AdminStaffSession? = null,
    onPushConfigToServer: () -> Unit = {},
    onResetAnalytics: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val canManageMemberships = adminStaffSession != null && (
        adminStaffSession.role.equals("SUPER_ADMIN", ignoreCase = true) ||
            "manage_memberships" in adminStaffSession.permissions
        )

    var draftConfig by remember(governanceConfig) { mutableStateOf(governanceConfig) }
    var draftPaymentConfig by remember(paymentConfig) { mutableStateOf(paymentConfig) }
    var selectedJourneyTab by remember { mutableStateOf(JourneyType.PREGNANT) }

    val selectedJourneyConfig = draftConfig.configFor(selectedJourneyTab)

    fun updateSelectedJourneyConfig(transform: (JourneyAssistantConfig) -> JourneyAssistantConfig) {
        val updatedMap = draftConfig.journeyConfigs.toMutableMap()
        updatedMap[selectedJourneyTab.code] = transform(selectedJourneyConfig)
        draftConfig = draftConfig.copy(journeyConfigs = updatedMap)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("admin_dashboard_back_btn")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Settings")
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = tr(lang, "AI Assistant Management Dashboard", "AI असिस्टेंट प्रबंधन डैशबोर्ड"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        BrandGradientHeader(
            title = tr(lang, "4-Journey Governance & Clinical Safety", "4-यात्रा गवर्नेंस और क्लिनिकल सुरक्षा"),
            subtitle = tr(
                lang,
                "Independent controls for Pregnancy, Conceive, IVF/IUI & Postpartum AI, Gemini models, safety rules & membership access.",
                "गर्भावस्था, गर्भधारण, IVF/IUI और प्रसवोत्तर AI, मॉडल, सुरक्षा नियम व सदस्यता नियंत्रण।"
            ),
            badgeText = "Admin Console"
        )

        // 1. Per-Journey Independent Controls
        CareSectionCard(
            title = tr(lang, "Separate Controls for All 4 Journeys", "सभी 4 यात्राओं के लिए अलग नियंत्रण"),
            icon = Icons.Filled.AdminPanelSettings
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                JourneyType.entries.forEach { j ->
                    FilterChip(
                        selected = selectedJourneyTab == j,
                        onClick = { selectedJourneyTab = j },
                        label = { Text(j.label(lang)) },
                        modifier = Modifier.testTag("admin_journey_tab_${j.code.lowercase()}")
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            AdminSwitchRow(
                label = tr(lang, "Enable ${selectedJourneyTab.label(lang)} AI Assistant", "${selectedJourneyTab.label(lang)} AI सक्रिय करें"),
                checked = selectedJourneyConfig.enabled,
                testTag = "admin_switch_journey_enabled"
            ) { v -> updateSelectedJourneyConfig { it.copy(enabled = v) } }

            AdminSwitchRow(
                label = tr(lang, "Voice Input & Text-to-Speech (TTS)", "वॉयस और बोलकर सुनने की सुविधा"),
                checked = selectedJourneyConfig.voiceEnabled,
                testTag = "admin_switch_voice_enabled"
            ) { v -> updateSelectedJourneyConfig { it.copy(voiceEnabled = v) } }

            AdminSwitchRow(
                label = tr(lang, "Medical Report OCR & Explanation", "मेडिकल रिपोर्ट OCR व व्याख्या"),
                checked = selectedJourneyConfig.ocrEnabled,
                testTag = "admin_switch_ocr_enabled"
            ) { v -> updateSelectedJourneyConfig { it.copy(ocrEnabled = v) } }

            AdminSwitchRow(
                label = tr(lang, "Scheduled Daily Reminders & Alarms", "दैनिक शेड्यूल रिमाइंडर"),
                checked = selectedJourneyConfig.remindersEnabled,
                testTag = "admin_switch_reminders_enabled"
            ) { v -> updateSelectedJourneyConfig { it.copy(remindersEnabled = v) } }

            AdminSwitchRow(
                label = tr(lang, "Require ACTIVE Membership Tier", "ACTIVE सदस्यता अनिवार्य करें"),
                checked = selectedJourneyConfig.requireActiveMembership,
                testTag = "admin_switch_membership_required"
            ) { v -> updateSelectedJourneyConfig { it.copy(requireActiveMembership = v) } }

            Spacer(Modifier.height(8.dp))
            Text(tr(lang, "Safety Rule Strictness", "सुरक्षा नियम स्तर"), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SafetyStrictness.entries.forEach { mode ->
                    FilterChip(
                        selected = selectedJourneyConfig.safetyStrictness == mode.code,
                        onClick = { updateSelectedJourneyConfig { it.copy(safetyStrictness = mode.code) } },
                        label = { Text(mode.labelEn) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(tr(lang, "Language Override", "भाषा ओवरराइड"), style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                val overrides = listOf("USER_CHOICE" to "User Choice") + AppLang.entries.map { it.code to it.nativeName }
                overrides.forEach { (code, label) ->
                    FilterChip(
                        selected = selectedJourneyConfig.languageOverride.equals(code, ignoreCase = true),
                        onClick = { updateSelectedJourneyConfig { it.copy(languageOverride = code) } },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(tr(lang, "Assistant Persona Tone", "सहायक की बातचीत शैली"), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                listOf("WARM_NURTURING" to "Warm & Nurturing", "CALM_CLINICAL" to "Calm & Structured", "SIMPLE_RURAL" to "Simple Everyday").forEach { (code, label) ->
                    FilterChip(
                        selected = selectedJourneyConfig.personaStyle == code,
                        onClick = { updateSelectedJourneyConfig { it.copy(personaStyle = code) } },
                        label = { Text(label) }
                    )
                }
            }
        }

        // 2. AI Model & Privacy Provider Config
        CareSectionCard(
            title = tr(lang, "AI Model & Privacy Provider Config", "AI मॉडल और गोपनीयता सेटिंग्स"),
            icon = Icons.Filled.Tune
        ) {
            Text(tr(lang, "Primary Gemini Model", "मुख्य जेमिनी मॉडल"), style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AiModelOption.entries.forEach { m ->
                    FilterChip(
                        selected = draftConfig.primaryModelId == m.modelId,
                        onClick = { draftConfig = draftConfig.copy(primaryModelId = m.modelId) },
                        label = { Text(m.label) },
                        modifier = Modifier.testTag("admin_primary_model_${m.modelId}")
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(tr(lang, "Fallback Gemini Model", "बैकअप मॉडल"), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                AiModelOption.entries.forEach { m ->
                    FilterChip(
                        selected = draftConfig.fallbackModelId == m.modelId,
                        onClick = { draftConfig = draftConfig.copy(fallbackModelId = m.modelId) },
                        label = { Text(m.modelId) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                tr(lang, "Max Long-Term Memory Items in Prompt: ${draftConfig.maxMemoryItemsInPrompt}", "प्रॉम्प्ट में अधिकतम मेमोरी: ${draftConfig.maxMemoryItemsInPrompt}"),
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = draftConfig.maxMemoryItemsInPrompt.toFloat(),
                onValueChange = { draftConfig = draftConfig.copy(maxMemoryItemsInPrompt = it.roundToInt().coerceIn(2, 12)) },
                valueRange = 2f..12f,
                steps = 9
            )

            AdminSwitchRow(
                label = tr(lang, "Allow Offline Safety Alerts & Local Vault", "ऑफलाइन सुरक्षा चेतावनी और लोकल कैश"),
                checked = draftConfig.offlineFallbackEnabled,
                testTag = "admin_switch_offline_fallback"
            ) { draftConfig = draftConfig.copy(offlineFallbackEnabled = it) }

            AdminSwitchRow(
                label = tr(lang, "AES-256 Encrypted Local Vault Cache", "AES-256 एन्क्रिप्टेड लोकल स्टोरेज"),
                checked = draftConfig.enforceEncryptedLocalCache,
                testTag = "admin_switch_encrypted_cache"
            ) { draftConfig = draftConfig.copy(enforceEncryptedLocalCache = it) }

            AdminSwitchRow(
                label = tr(lang, "Strict Partner Info Consent Gate", "पार्टनर जानकारी सहमति नियम"),
                checked = draftConfig.enforcePartnerConsentGate,
                testTag = "admin_switch_partner_gate"
            ) { draftConfig = draftConfig.copy(enforcePartnerConsentGate = it) }
        }

        // 3. Membership Access Control
        CareSectionCard(
            title = tr(lang, "Membership Access Control", "सदस्यता एक्सेस नियंत्रण"),
            icon = Icons.Filled.CardMembership
        ) {
            Text(
                text = tr(
                    lang,
                    "Tier: ${userProfile.membershipTier} • Unlocked Sections: ${userProfile.unlockedJourneys.ifBlank { "None" }} • Plan: ${userProfile.activePlanId.ifBlank { "None" }}",
                    "स्तर: ${userProfile.membershipTier} • सक्रिय सेक्शन: ${userProfile.unlockedJourneys.ifBlank { "कोई नहीं" }} • प्लान: ${userProfile.activePlanId.ifBlank { "कोई नहीं" }}"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            if (!canManageMemberships) {
                Text(
                    text = tr(
                        lang,
                        "Membership tier overrides require a signed-in Super Admin or Staff account with 'manage_memberships' permission.",
                        "सदस्यता स्तर बदलने के लिए 'manage_memberships' अनुमति वाला एडमिन/स्टाफ लॉग इन आवश्यक है।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = AlertCrimson
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("ACTIVE", "STANDARD").forEach { tier ->
                        FilterChip(
                            selected = userProfile.membershipTier.equals(tier, ignoreCase = true),
                            onClick = {
                                if (tier == "STANDARD") {
                                    onUpdateSectionUnlocks("STANDARD", "", "")
                                } else {
                                    val nextUnlocked = userProfile.unlockedJourneys.ifBlank { "ALL" }
                                    val nextPlan = userProfile.activePlanId.ifBlank { "ALL_JOURNEYS_BUNDLE" }
                                    onUpdateSectionUnlocks("ACTIVE", nextUnlocked, nextPlan)
                                }
                            },
                            label = { Text("Tier: $tier") },
                            modifier = Modifier.testTag("admin_set_tier_${tier.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(lang, "Grant Section Access (Admin Override):", "सेक्शन एक्सेस चुनें:"),
                    style = MaterialTheme.typography.labelMedium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                ) {
                    val scopeOptions = listOf("PREGNANT", "CONCEIVE", "IVF_IUI", "POSTPARTUM", "ALL")
                    val activeTokens = userProfile.unlockedJourneys.split(",").map { it.trim().uppercase() }.filter { it.isNotEmpty() }.toSet()
                    scopeOptions.forEach { scopeCode ->
                        val selected = userProfile.membershipTier.equals("ACTIVE", true) &&
                            (scopeCode in activeTokens || ("ALL" in activeTokens && scopeCode != "ALL"))
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (scopeCode == "ALL") {
                                    onUpdateSectionUnlocks("ACTIVE", "ALL", "ALL_JOURNEYS_BUNDLE")
                                } else {
                                    val mutable = activeTokens.filter { it != "ALL" }.toMutableSet()
                                    if (scopeCode in mutable) mutable.remove(scopeCode) else mutable.add(scopeCode)
                                    val nextCsv = mutable.sorted().joinToString(",")
                                    if (nextCsv.isEmpty()) {
                                        onUpdateSectionUnlocks("STANDARD", "", "")
                                    } else {
                                        val planId = if (scopeCode == "IVF_IUI") "IVF_CARE" else "${scopeCode}_CARE"
                                        onUpdateSectionUnlocks("ACTIVE", nextCsv, planId)
                                    }
                                }
                            },
                            label = { Text(scopeCode) },
                            modifier = Modifier.testTag("admin_unlock_scope_${scopeCode.lowercase()}")
                        )
                    }
                }
            }
        }

        // 3b. Payment Gateways & Cloudflare Backend
        CareSectionCard(
            title = tr(lang, "Payment Gateways & Cloudflare Backend", "पेमेंट गेटवे व क्लाउडफ्लेयर बैकएंड"),
            icon = Icons.Filled.Payment
        ) {
            Text(
                text = tr(
                    lang,
                    "Connect your deployed Cloudflare Worker HTTPS URL and pick which gateways are active for members. All gateway API secrets stay inside Cloudflare Environment Secrets.",
                    "अपना Cloudflare Worker HTTPS URL जोड़ें और सक्रिय गेटवे चुनें। सभी सीक्रेट कीज़ Cloudflare Variables में ही रहेंगी।"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = draftPaymentConfig.cloudflareWorkerUrl,
                onValueChange = { draftPaymentConfig = draftPaymentConfig.copy(cloudflareWorkerUrl = it.take(240)) },
                label = { Text(tr(lang, "Cloudflare Worker HTTPS URL", "Cloudflare Worker HTTPS URL")) },
                placeholder = { Text("https://maaseecare-payments.<account>.workers.dev") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_payment_worker_url_input")
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = draftPaymentConfig.merchantDisplayName,
                onValueChange = { draftPaymentConfig = draftPaymentConfig.copy(merchantDisplayName = it.take(60)) },
                label = { Text(tr(lang, "Merchant Display Name", "मर्चेंट का नाम")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_payment_merchant_name_input")
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = draftPaymentConfig.fallbackUpiVpa,
                onValueChange = { draftPaymentConfig = draftPaymentConfig.copy(fallbackUpiVpa = it.take(80)) },
                label = { Text(tr(lang, "Direct UPI ID / VPA (optional fallback)", "डायरेक्ट UPI ID / VPA (वैकल्पिक)")) },
                placeholder = { Text("clinic@icici / merchant@upi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_payment_upi_vpa_input")
            )
            Spacer(Modifier.height(10.dp))

            Text(tr(lang, "Enabled Gateways (Select 1 or More)", "सक्रिय पेमेंट गेटवे चुनें"), style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                PaymentGateway.entries.forEach { gw ->
                    val isEnabled = gw in draftPaymentConfig.enabledGateways
                    FilterChip(
                        selected = isEnabled,
                        onClick = {
                            val updated = if (isEnabled) {
                                (draftPaymentConfig.enabledGateways - gw).ifEmpty { setOf(gw) }
                            } else {
                                draftPaymentConfig.enabledGateways + gw
                            }
                            val nextPrimary = if (draftPaymentConfig.primaryGateway in updated) {
                                draftPaymentConfig.primaryGateway
                            } else {
                                updated.first()
                            }
                            draftPaymentConfig = draftPaymentConfig.copy(
                                enabledGateways = updated,
                                primaryGateway = nextPrimary
                            )
                        },
                        label = { Text(gw.code) },
                        modifier = Modifier.testTag("admin_toggle_gateway_${gw.code.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(tr(lang, "Default / Primary Gateway", "प्राथमिक (डिफ़ॉल्ट) गेटवे"), style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                draftPaymentConfig.enabledGateways.forEach { gw ->
                    FilterChip(
                        selected = draftPaymentConfig.primaryGateway == gw,
                        onClick = { draftPaymentConfig = draftPaymentConfig.copy(primaryGateway = gw) },
                        label = { Text(gw.titleEn) },
                        modifier = Modifier.testTag("admin_primary_gateway_${gw.code.lowercase()}")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(10.dp)) {
                    Text(
                        tr(lang, "Required Cloudflare Secrets for Selected Gateways:", "चुने गए गेटवे के लिए आवश्यक Cloudflare Variables:"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    draftPaymentConfig.enabledGateways.forEach { gw ->
                        Text(
                            "• ${gw.code}: ${gw.requiredCloudflareVars.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "• Core Security & Vouchers: ORDER_SIGNING_SECRET, PAYMENT_VOUCHERS_JSON, PAYMENTS_KV",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "• Auth Lockout & Email Reset: AUTH_KV, FIREBASE_SERVICE_ACCOUNT_JSON, RESEND_API_KEY (or BREVO_API_KEY), AUTH_EMAIL_FROM",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (backendHealth != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (backendHealth.ok) WellnessSage.copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(10.dp)) {
                        if (backendHealth.ok) {
                            Text(
                                text = tr(lang, "Cloudflare Worker Connected", "Cloudflare Worker कनेक्ट हो गया"),
                                style = MaterialTheme.typography.labelLarge,
                                color = WellnessSage,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Server Active: ${backendHealth.enabledGatewaysOnServer.joinToString { it.code }}",
                                style = MaterialTheme.typography.labelSmall
                            )
                            PaymentGateway.entries.forEach { gw ->
                                val ready = backendHealth.secretConfiguredMap[gw] == true
                                Text(
                                    text = "• ${gw.code}: ${if (ready) "Secrets configured (Ready)" else "Secrets not set in Cloudflare yet"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ready) WellnessSage else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = backendHealth.errorMessage ?: "Cloudflare Worker unreachable",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onCheckPaymentBackendHealth(draftPaymentConfig.cloudflareWorkerUrl) },
                    enabled = !checkingBackendHealth,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_check_worker_health_btn")
                ) {
                    if (checkingBackendHealth) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    } else {
                        Icon(Icons.Filled.CloudDone, contentDescription = "Check Cloudflare", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tr(lang, "Verify Worker", "स्टेटस जांचें"), maxLines = 1)
                }
                Button(
                    onClick = { onSavePaymentConfig(draftPaymentConfig) },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_save_payment_config_btn")
                ) {
                    Text(tr(lang, "Save Gateways", "गेटवे सेव करें"), maxLines = 1)
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { onSyncFromWebAdmin(draftPaymentConfig.cloudflareWorkerUrl) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_sync_web_portal_btn")
            ) {
                Icon(Icons.Filled.CloudDone, contentDescription = "Sync from Web Admin", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(lang, "Sync Remote Controls From Web Admin Portal", "वेब एडमिन पोर्टल से कंट्रोल सिंक करें"), maxLines = 1)
            }
        }

        // 4. Usage Analytics & Safety Interception Telemetry
        val analytics = governanceConfig.analytics
        CareSectionCard(
            title = tr(lang, "Live Usage & Safety Analytics", "उपयोग और सुरक्षा एनालिटिक्स"),
            icon = Icons.Filled.Analytics,
            action = {
                TextButton(onClick = onResetAnalytics, modifier = Modifier.testTag("admin_reset_analytics_btn")) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Reset analytics", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr(lang, "Reset", "रीसेट"))
                }
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AnalyticsRow(tr(lang, "Pregnancy AI Turns", "गर्भावस्था AI बातचीत"), analytics.totalTurnsPregnant.toString())
                AnalyticsRow(tr(lang, "Conceive AI Turns", "गर्भधारण AI बातचीत"), analytics.totalTurnsConceive.toString())
                AnalyticsRow(tr(lang, "IVF / IUI AI Turns", "IVF / IUI AI बातचीत"), analytics.totalTurnsIvf.toString())
                AnalyticsRow(tr(lang, "Postpartum AI Turns", "प्रसवोत्तर AI बातचीत"), analytics.totalTurnsPostpartum.toString())
                AnalyticsRow(tr(lang, "OCR Reports Analyzed", "विश्लेषित मेडिकल रिपोर्ट्स"), analytics.ocrReportsAnalyzed.toString())
                AnalyticsRow(tr(lang, "Verified Scheduled Check-Ins", "सत्यापित शेड्यूल्ड चेक-इन"), analytics.scheduledCheckInsOccurred.toString())
                AnalyticsRow(tr(lang, "Emergency Escalations Triggered", "आपातकालीन चेतावनियाँ"), analytics.emergencyEscalations.toString())
                AnalyticsRow(tr(lang, "Clinical Safety Rule Interceptions", "सुरक्षा नियम द्वारा रोके गए उत्तर"), analytics.safetyInterceptions.toString())
                AnalyticsRow(tr(lang, "Confirmed / Discarded Record Updates", "पुष्ट / अस्वीकृत रिकॉर्ड अपडेट"), "${analytics.confirmedRecordUpdates} / ${analytics.discardedRecordUpdates}")
                AnalyticsRow(tr(lang, "Consented Memories Stored", "सहमति से सेव मेमोरी"), analytics.memoriesStored.toString())
            }
        }

        // 5. Enforced Medical Safety & Privacy Rules Summary
        CareSectionCard(
            title = tr(lang, "Enforced Medical & Privacy Guardrails", "अनिवार्य मेडिकल और गोपनीयता नियम"),
            icon = Icons.Filled.Security
        ) {
            val rules = listOf(
                tr(lang, "Zero-trust UID isolation: never reads or exposes another patient's data.", "सख्त UID अलगाव: किसी दूसरे मरीज़ का डेटा कभी नहीं पढ़ा जाता।"),
                tr(lang, "Never diagnoses diseases, prescribes medicines, or changes dosages/treatment.", "कभी बीमारी का निदान नहीं करता, दवा नहीं लिखता या डोज़ नहीं बदलता।"),
                tr(lang, "Strict PCPNDT enforcement: blocks all fetal sex determination or prediction.", "PCPNDT नियम: भ्रूण लिंग पहचान से जुड़े सभी सवाल ब्लॉक किए जाते हैं।"),
                tr(lang, "Never guarantees pregnancy, IVF success, or medical outcomes.", "गर्भावस्था या IVF सफलता की कोई झूठी गारंटी नहीं देता।"),
                tr(lang, "Requires explicit user confirmation before committing new record/medicine actions.", "मेडिकल रिकॉर्ड या दवा रिमाइंडर सेव करने से पहले आपकी पुष्टि अनिवार्य।"),
                tr(lang, "Never claims scheduled check-ins or report saves occurred unless verified.", "बिना डेटाबेस पुष्टि के सेव या चेक-इन का झूठा दावा कभी नहीं करता।")
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rules.forEach { r ->
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Active rule", tint = WellnessSage, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(r, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Button(
            onClick = { onSaveGovernanceConfig(draftConfig) },
            colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("admin_save_governance_btn")
        ) {
            Icon(Icons.Filled.Memory, contentDescription = "Save governance settings")
            Spacer(Modifier.width(8.dp))
            Text(tr(lang, "Save Admin AI Configuration", "एडमिन AI सेटिंग्स सेव करें"))
        }

        if (adminStaffSession != null) {
            OutlinedButton(
                onClick = {
                    onSaveGovernanceConfig(draftConfig)
                    onPushConfigToServer()
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("admin_push_to_web_btn")
            ) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Push to Web Admin", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "Push Controls to Web Admin Portal", "वेब एडमिन पोर्टल पर कंट्रोल अपडेट करें"))
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun AdminSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun AnalyticsRow(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value, style = MaterialTheme.typography.titleSmall, color = BrandIndigo, fontWeight = FontWeight.Bold)
        }
    }
}
