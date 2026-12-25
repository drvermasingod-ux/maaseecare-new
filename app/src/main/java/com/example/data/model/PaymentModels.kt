package com.example.data.model

import com.example.core.AppLang
import com.example.core.tr

enum class PaymentGateway(
    val code: String,
    val titleEn: String,
    val titleHi: String,
    val subtitleEn: String,
    val subtitleHi: String,
    val requiredCloudflareVars: List<String>
) {
    YOUPI(
        code = "YOUPI",
        titleEn = "Youpi PG",
        titleHi = "यू्पी पीजी (Youpi PG)",
        subtitleEn = "Youpi PG Payment Gateway (Dynamic QR, UPI Intent & Bank Verify)",
        subtitleHi = "Youpi PG गेटवे (डायनामिक QR, UPI व ऑटो सत्यापन)",
        requiredCloudflareVars = listOf("YOUPI_BASE_URL", "YOUPI_API_KEY", "YOUPI_WEBHOOK_SECRET")
    ),
    UPI(
        code = "UPI",
        titleEn = "Direct UPI Intent",
        titleHi = "डायरेक्ट UPI ऐप (GPay / PhonePe)",
        subtitleEn = "Direct UPI pay intent (GPay, PhonePe, Paytm, BHIM)",
        subtitleHi = "सीधे अपने UPI ऐप से भुगतान करें",
        requiredCloudflareVars = listOf("UPI_VPA", "UPI_MERCHANT_NAME")
    ),
    RAZORPAY(
        code = "RAZORPAY",
        titleEn = "Razorpay",
        titleHi = "रेज़रपे (Razorpay)",
        subtitleEn = "Cards, NetBanking, UPI & Wallets via Razorpay",
        subtitleHi = "कार्ड, नेटबैंकिंग, UPI और वॉलेट",
        requiredCloudflareVars = listOf("RAZORPAY_KEY_ID", "RAZORPAY_KEY_SECRET", "RAZORPAY_WEBHOOK_SECRET")
    ),
    CASHFREE(
        code = "CASHFREE",
        titleEn = "Cashfree Payments",
        titleHi = "कैशफ्री पेमेंट्स (Cashfree)",
        subtitleEn = "Instant UPI Links, Cards & NetBanking via Cashfree",
        subtitleHi = "तुरंत UPI लिंक, कार्ड और बैंक भुगतान",
        requiredCloudflareVars = listOf("CASHFREE_CLIENT_ID", "CASHFREE_CLIENT_SECRET", "CASHFREE_WEBHOOK_SECRET", "CASHFREE_ENV")
    ),
    MOBIKWIK(
        code = "MOBIKWIK",
        titleEn = "MobiKwik / Zaakpay",
        titleHi = "मोबिक्विक / ज़ैकपे (MobiKwik)",
        subtitleEn = "MobiKwik Wallet, Zip, UPI & Cards via Zaakpay PG",
        subtitleHi = "मोबिक्विक वॉलेट, UPI और कार्ड भुगतान",
        requiredCloudflareVars = listOf("MOBIKWIK_MERCHANT_ID", "MOBIKWIK_SECRET_KEY", "MOBIKWIK_ENV")
    );

    fun label(lang: AppLang): String = tr(lang, titleEn, titleHi)
    fun subtitle(lang: AppLang): String = tr(lang, subtitleEn, subtitleHi)

    companion object {
        fun fromCode(code: String?): PaymentGateway =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: YOUPI
    }
}

enum class MembershipPlan(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val amountInr: Int,
    val durationDays: Int,
    val journeyScope: String,
    val badgeEn: String,
    val maxSharedMembers: Int = 0
) {
    PREGNANT_CARE(
        id = "PREGNANT_CARE",
        titleEn = "Pregnancy Care Plan",
        titleHi = "गर्भावस्था केयर प्लान",
        amountInr = 399,
        durationDays = 90,
        journeyScope = "PREGNANT",
        badgeEn = "I'm Pregnant • 90 Days • Solo",
        maxSharedMembers = 0
    ),
    CONCEIVE_CARE(
        id = "CONCEIVE_CARE",
        titleEn = "Fertility & Conceive Plan",
        titleHi = "गर्भधारण व फर्टिलिटी प्लान",
        amountInr = 299,
        durationDays = 90,
        journeyScope = "CONCEIVE",
        badgeEn = "Trying to Conceive • 90 Days • Solo",
        maxSharedMembers = 0
    ),
    IVF_CARE(
        id = "IVF_CARE",
        titleEn = "IUI / IVF Treatment Plan",
        titleHi = "IUI / IVF ट्रीटमेंट प्लान (1 शेयर)",
        amountInr = 499,
        durationDays = 90,
        journeyScope = "IVF_IUI",
        badgeEn = "IUI / IVF • 90 Days • Share 1 Person",
        maxSharedMembers = 1
    ),
    POSTPARTUM_CARE(
        id = "POSTPARTUM_CARE",
        titleEn = "Postpartum & Baby Plan",
        titleHi = "प्रसवोत्तर माँ-शिशु प्लान",
        amountInr = 349,
        durationDays = 90,
        journeyScope = "POSTPARTUM",
        badgeEn = "Postpartum • 90 Days • Solo",
        maxSharedMembers = 0
    ),
    COUPLE_SHARE_PLAN(
        id = "COUPLE_SHARE_PLAN",
        titleEn = "Couple Care Plan (1 Share)",
        titleHi = "कपल केयर प्लान (पति के साथ 1 शेयर)",
        amountInr = 499,
        durationDays = 90,
        journeyScope = "ALL",
        badgeEn = "All 4 Sections • 90 Days • Share 1 Person (Husband)",
        maxSharedMembers = 1
    ),
    FAMILY_CIRCLE_PLAN(
        id = "FAMILY_CIRCLE_PLAN",
        titleEn = "Family Circle Plan (3 Shares)",
        titleHi = "फैमिली सर्कल प्लान (पति + 2 परिवार)",
        amountInr = 799,
        durationDays = 90,
        journeyScope = "ALL",
        badgeEn = "All 4 Sections • 90 Days • Share 3 Persons (Husband + 2 Family)",
        maxSharedMembers = 3
    ),
    ALL_JOURNEYS_BUNDLE(
        id = "ALL_JOURNEYS_BUNDLE",
        titleEn = "All 4 Journeys Annual Pass",
        titleHi = "सभी 4 सेक्शन वार्षिक पास (3 शेयर)",
        amountInr = 1299,
        durationDays = 365,
        journeyScope = "ALL",
        badgeEn = "All 4 Sections • 365 Days • Share 3 Persons",
        maxSharedMembers = 3
    );

    fun title(lang: AppLang): String = tr(lang, titleEn, titleHi)

    companion object {
        fun forJourney(journey: JourneyType): MembershipPlan = when (journey) {
            JourneyType.PREGNANT -> PREGNANT_CARE
            JourneyType.CONCEIVE -> CONCEIVE_CARE
            JourneyType.IVF_IUI -> IVF_CARE
            JourneyType.POSTPARTUM -> POSTPARTUM_CARE
        }

        fun fromId(id: String?): MembershipPlan? {
            val norm = id?.trim()?.uppercase().orEmpty()
            return when (norm) {
                "MONTHLY_CARE" -> PREGNANT_CARE
                "QUARTERLY_MATERNAL" -> IVF_CARE
                "ANNUAL_FAMILY" -> ALL_JOURNEYS_BUNDLE
                else -> entries.firstOrNull { it.id == norm }
            }
        }
    }
}

@androidx.compose.runtime.Immutable
data class PlanAccessSpec(
    val aiVoice: Boolean = true,
    val ocrReports: Boolean = true,
    val reminders: Boolean = true,
    val partnerSharing: Boolean = true,
    val cryGuide: Boolean = false,
    val doctorPdfExport: Boolean = true,
    val unlimitedAiChat: Boolean = true
) {
    fun grantedLabels(lang: AppLang): List<String> = buildList {
        if (aiVoice) add(tr(lang, "AI Voice", "AI वॉइस"))
        if (ocrReports) add(tr(lang, "OCR Reports", "रिपोर्ट OCR"))
        if (reminders) add(tr(lang, "Reminders", "रिमाइंडर"))
        if (partnerSharing) add(tr(lang, "Partner Mode", "पार्टनर मोड"))
        if (cryGuide) add(tr(lang, "Cry Guide", "शिशु क्राई गाइड"))
        if (doctorPdfExport) add(tr(lang, "Doctor PDF", "डॉक्टर PDF"))
        if (unlimitedAiChat) add(tr(lang, "Unlimited AI", "अनलिमिटेड AI"))
    }
}

@androidx.compose.runtime.Immutable
data class PlanCatalogItem(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val badgeEn: String,
    val amountInr: Int,
    val durationDays: Int,
    val journeyScope: String,
    val maxSharedMembers: Int = 0,
    val active: Boolean = true,
    val highlights: List<String> = emptyList(),
    val access: PlanAccessSpec = PlanAccessSpec()
) {
    fun title(lang: AppLang): String = tr(lang, titleEn, titleHi.ifBlank { titleEn })

    fun shareBadge(lang: AppLang): String = when {
        maxSharedMembers <= 0 -> tr(lang, "Solo (Lady Only)", "सोलो (केवल महिला)")
        maxSharedMembers == 1 -> tr(lang, "Share 1 Person (Husband)", "1 शेयर (पति)")
        else -> tr(lang, "Share $maxSharedMembers Persons (Family)", "$maxSharedMembers शेयर (परिवार)")
    }

    fun toLegacyPlan(): MembershipPlan =
        MembershipPlan.fromId(id)
            ?: MembershipPlan.entries.firstOrNull { it.journeyScope.equals(journeyScope, ignoreCase = true) }
            ?: MembershipPlan.PREGNANT_CARE

    companion object {
        fun fromPreset(preset: MembershipPlan): PlanCatalogItem = PlanCatalogItem(
            id = preset.id,
            titleEn = preset.titleEn,
            titleHi = preset.titleHi,
            badgeEn = preset.badgeEn,
            amountInr = preset.amountInr,
            durationDays = preset.durationDays,
            journeyScope = preset.journeyScope,
            maxSharedMembers = preset.maxSharedMembers,
            active = true,
            highlights = when (preset) {
                MembershipPlan.PREGNANT_CARE -> listOf("AI Baby Voice & Check-ins", "Medical Report OCR", "Hospital Bag + Doctor PDF")
                MembershipPlan.CONCEIVE_CARE -> listOf("Ovulation & Fertility AI", "Lab Report OCR", "Cycle Reminders")
                MembershipPlan.IVF_CARE -> listOf("Injection & Trigger Alarms", "1-Person Husband Sync", "Beta-hCG OCR + Calm AI")
                MembershipPlan.POSTPARTUM_CARE -> listOf("Cry Observation Guide", "Feeding & Vaccine Alarms", "Postpartum AI Coach")
                MembershipPlan.COUPLE_SHARE_PLAN -> listOf("Share Care with Husband (1 Seat)", "Live Contraction & IVF Trigger Alerts", "All 4 Journeys + SOS Card")
                MembershipPlan.FAMILY_CIRCLE_PLAN -> listOf("Add Husband + 2 Family Members", "Hindi Voice Summary for Elders", "Live Contraction, IVF & Night-Shift Sync")
                MembershipPlan.ALL_JOURNEYS_BUNDLE -> listOf("All 4 Journeys • 365 Days", "3 Family Share Seats Included", "Unlimited AI, OCR & Doctor PDF")
            },
            access = PlanAccessSpec(
                aiVoice = true,
                ocrReports = true,
                reminders = true,
                partnerSharing = preset.maxSharedMembers > 0,
                cryGuide = preset == MembershipPlan.POSTPARTUM_CARE ||
                    preset == MembershipPlan.COUPLE_SHARE_PLAN ||
                    preset == MembershipPlan.FAMILY_CIRCLE_PLAN ||
                    preset == MembershipPlan.ALL_JOURNEYS_BUNDLE,
                doctorPdfExport = true,
                unlimitedAiChat = true
            )
        )

        fun defaultCatalog(): List<PlanCatalogItem> = MembershipPlan.entries.map(::fromPreset)

        fun forJourney(catalog: List<PlanCatalogItem>, journey: JourneyType): PlanCatalogItem {
            val activePlans = catalog.filter { it.active }.ifEmpty { defaultCatalog() }
            return activePlans.firstOrNull { it.journeyScope.equals(journey.code, ignoreCase = true) }
                ?: activePlans.firstOrNull { it.journeyScope.equals("ALL", ignoreCase = true) }
                ?: activePlans.first()
        }
    }
}

data class PaymentGatewayConfig(
    val cloudflareWorkerUrl: String = "",
    val enabledGateways: Set<PaymentGateway> = PaymentGateway.entries.toSet(),
    val primaryGateway: PaymentGateway = PaymentGateway.YOUPI,
    val merchantDisplayName: String = "Maa See Care",
    val fallbackUpiVpa: String = ""
) {
    val hasCloudflareBackend: Boolean
        get() = cloudflareWorkerUrl.trim().startsWith("https://", ignoreCase = true)
}

data class PaymentBackendHealth(
    val ok: Boolean = false,
    val service: String = "",
    val enabledGatewaysOnServer: List<PaymentGateway> = emptyList(),
    val secretConfiguredMap: Map<PaymentGateway, Boolean> = emptyMap(),
    val errorMessage: String? = null
)

data class VoucherValidationResult(
    val valid: Boolean = false,
    val code: String = "",
    val planId: String = "",
    val baseAmountInr: Int = 0,
    val discountInr: Int = 0,
    val finalAmountInr: Int = 0,
    val discountLabel: String = "",
    val message: String = "",
    val alreadyRedeemed: Boolean = false
)

data class ReferralValidationResult(
    val valid: Boolean = false,
    val code: String = "",
    val doctorName: String = "",
    val clinicName: String = "",
    val discountPercent: Int = 0,
    val discountInr: Int = 0,
    val finalAmountInr: Int = 0,
    val message: String = ""
)

data class PaymentOrderSession(
    val gateway: PaymentGateway,
    val plan: MembershipPlan,
    val orderId: String,
    val gatewayOrderId: String,
    val checkoutUrl: String,
    val upiIntentUri: String,
    val status: String,
    val baseAmountInr: Int = plan.amountInr,
    val discountInr: Int = 0,
    val finalAmountInr: Int = plan.amountInr,
    val voucherCode: String = "",
    val referralCode: String = "",
    val orderToken: String = "",
    val customPlanId: String = plan.id,
    val customPlanTitle: String = plan.titleEn,
    val customPlanTitleHi: String = plan.titleHi,
    val customJourneyScope: String = plan.journeyScope,
    val walletUsedInr: Int = 0,
    val freePlanRedeemed: Boolean = false
) {
    val effectivePlanId: String
        get() = customPlanId.ifBlank { plan.id }

    val effectivePlanTitleEn: String
        get() = customPlanTitle.ifBlank { plan.titleEn }

    val effectivePlanTitleHi: String
        get() = customPlanTitleHi.ifBlank { plan.titleHi }

    val effectiveJourneyScope: String
        get() = customJourneyScope.ifBlank { plan.journeyScope }
}

sealed interface PaymentUiState {
    data object Idle : PaymentUiState
    data object CreatingOrder : PaymentUiState
    data class AwaitingCompletion(val session: PaymentOrderSession, val infoMessage: String) : PaymentUiState
    data object Verifying : PaymentUiState
    data class VerifiedSuccess(val session: PaymentOrderSession, val message: String) : PaymentUiState
    data class Error(val message: String, val recoverableSession: PaymentOrderSession? = null) : PaymentUiState
}
