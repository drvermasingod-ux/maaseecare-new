package com.example

import com.example.data.model.JourneyType
import com.example.data.model.MembershipPlan
import com.example.data.model.PaymentGateway
import com.example.data.model.PaymentGatewayConfig
import com.example.data.model.PlanCatalogItem
import com.example.data.repository.AuthBackendRepository
import com.example.data.repository.PaymentGatewayRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentGatewayTest {

    private val repo = PaymentGatewayRepository()
    private val authRepo = AuthBackendRepository()

    @Test
    fun `normalizeWorkerBaseUrl trims trailing slashes and whitespace`() {
        assertEquals(
            "https://maaseecare-pay.example.workers.dev",
            repo.normalizeWorkerBaseUrl("  https://maaseecare-pay.example.workers.dev///  ")
        )
    }

    @Test
    fun `all 4 journeys have dedicated membership plans plus all-access annual pass`() {
        assertEquals(MembershipPlan.PREGNANT_CARE, MembershipPlan.forJourney(JourneyType.PREGNANT))
        assertEquals(MembershipPlan.CONCEIVE_CARE, MembershipPlan.forJourney(JourneyType.CONCEIVE))
        assertEquals(MembershipPlan.IVF_CARE, MembershipPlan.forJourney(JourneyType.IVF_IUI))
        assertEquals(MembershipPlan.POSTPARTUM_CARE, MembershipPlan.forJourney(JourneyType.POSTPARTUM))
        assertEquals("ALL", MembershipPlan.ALL_JOURNEYS_BUNDLE.journeyScope)
        assertEquals(MembershipPlan.PREGNANT_CARE, MembershipPlan.fromId("MONTHLY_CARE"))
        assertEquals(MembershipPlan.IVF_CARE, MembershipPlan.fromId("QUARTERLY_MATERNAL"))
    }

    @Test
    fun `buildDirectUpiIntentUri formats merchant VPA and INR amount properly`() {
        val uri = repo.buildDirectUpiIntentUri(
            vpa = "clinic@icici",
            merchantName = "Maa See Care",
            orderId = "MSC_UPI_1001",
            amountInr = 399,
            note = "Pregnancy Care Plan"
        )
        assertTrue(uri.startsWith("upi://pay?"))
        assertTrue(uri.contains("pa=clinic%40icici"))
        assertTrue(uri.contains("am=399.00"))
        assertTrue(uri.contains("cu=INR"))
        assertTrue(uri.contains("tr=MSC_UPI_1001"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `buildDirectUpiIntentUri rejects invalid VPA without at-sign`() {
        repo.buildDirectUpiIntentUri(
            vpa = "invalid_vpa",
            merchantName = "Maa See Care",
            orderId = "ORD1",
            amountInr = 299,
            note = "Test"
        )
    }

    @Test
    fun `parseHealthResponse extracts enabled gateways and per-gateway secret flags`() {
        val json = """
            {
              "ok": true,
              "service": "Maa See Care Secure Payment, Voucher & Auth Worker",
              "enabledGateways": ["YOUPI", "RAZORPAY", "CASHFREE", "UPI"],
              "configured": {
                "YOUPI": true,
                "RAZORPAY": true,
                "CASHFREE": false,
                "MOBIKWIK": false,
                "UPI": true
              }
            }
        """.trimIndent()

        val health = repo.parseHealthResponse(json)
        assertTrue(health.ok)
        assertEquals(
            listOf(PaymentGateway.YOUPI, PaymentGateway.RAZORPAY, PaymentGateway.CASHFREE, PaymentGateway.UPI),
            health.enabledGatewaysOnServer
        )
        assertEquals(true, health.secretConfiguredMap[PaymentGateway.YOUPI])
        assertEquals(true, health.secretConfiguredMap[PaymentGateway.RAZORPAY])
        assertEquals(false, health.secretConfiguredMap[PaymentGateway.CASHFREE])
        assertEquals(true, health.secretConfiguredMap[PaymentGateway.UPI])
    }

    @Test
    fun `parseOrderResponse parses checkoutUrl orderToken discount and finalAmountInr accurately`() {
        val json = """
            {
              "ok": true,
              "gateway": "CASHFREE",
              "orderId": "MSC_CAS_123",
              "gatewayOrderId": "cf_link_999",
              "checkoutUrl": "https://payments.cashfree.com/links/cf_link_999",
              "upiIntentUri": "",
              "status": "CREATED",
              "baseAmountInr": 399,
              "discountInr": 200,
              "finalAmountInr": 199,
              "voucherCode": "MAA50",
              "orderToken": "signed_hmac_token_abc"
            }
        """.trimIndent()

        val session = repo.parseOrderResponse(json, PaymentGateway.CASHFREE, MembershipPlan.PREGNANT_CARE)
        assertEquals(PaymentGateway.CASHFREE, session.gateway)
        assertEquals(MembershipPlan.PREGNANT_CARE, session.plan)
        assertEquals("MSC_CAS_123", session.orderId)
        assertEquals("cf_link_999", session.gatewayOrderId)
        assertEquals("https://payments.cashfree.com/links/cf_link_999", session.checkoutUrl)
        assertEquals(399, session.baseAmountInr)
        assertEquals(200, session.discountInr)
        assertEquals(199, session.finalAmountInr)
        assertEquals("MAA50", session.voucherCode)
        assertEquals("signed_hmac_token_abc", session.orderToken)
    }

    @Test
    fun `parseOrderResponse parses Youpi PG checkoutUrl and intent_link accurately`() {
        val json = """
            {
              "ok": true,
              "gateway": "YOUPI",
              "orderId": "MSC_YOU_555",
              "gatewayOrderId": "yp_ord_7788",
              "checkoutUrl": "https://pay.youpipg.example/checkout/yp_ord_7788",
              "upiIntentUri": "upi://pay?pa=merchant@okaxis&am=499.00",
              "status": "PENDING",
              "baseAmountInr": 499,
              "discountInr": 0,
              "finalAmountInr": 499
            }
        """.trimIndent()

        val session = repo.parseOrderResponse(json, PaymentGateway.YOUPI, MembershipPlan.IVF_CARE)
        assertEquals(PaymentGateway.YOUPI, session.gateway)
        assertEquals("yp_ord_7788", session.gatewayOrderId)
        assertEquals("https://pay.youpipg.example/checkout/yp_ord_7788", session.checkoutUrl)
        assertEquals("upi://pay?pa=merchant@okaxis&am=499.00", session.upiIntentUri)
        assertEquals("PENDING", session.status)
        assertEquals(499, session.finalAmountInr)
    }

    @Test
    fun `PaymentGatewayConfig checks https worker url properly`() {
        assertFalse(PaymentGatewayConfig(cloudflareWorkerUrl = "").hasCloudflareBackend)
        assertFalse(PaymentGatewayConfig(cloudflareWorkerUrl = "http://insecure.workers.dev").hasCloudflareBackend)
        assertTrue(PaymentGatewayConfig(cloudflareWorkerUrl = "https://pay.maaseecare.workers.dev").hasCloudflareBackend)
    }

    @Test
    fun `all five payment gateways including Youpi PG expose required Cloudflare variable names`() {
        assertEquals(5, PaymentGateway.entries.size)
        assertTrue(PaymentGateway.YOUPI.requiredCloudflareVars.contains("YOUPI_BASE_URL"))
        assertTrue(PaymentGateway.YOUPI.requiredCloudflareVars.contains("YOUPI_API_KEY"))
        PaymentGateway.entries.forEach { gw ->
            assertTrue(gw.requiredCloudflareVars.isNotEmpty())
        }
    }

    @Test
    fun `auth backend parser tracks wrong credentials attempt counter and 3-strike block`() {
        val strike2Json = """
            {
              "ok": false,
              "errorCode": "WRONG_CREDENTIALS",
              "blocked": false,
              "failedAttempts": 2,
              "maxAttempts": 3,
              "remainingAttempts": 1,
              "message": "Wrong username or password. Failed attempt 2 of 3 (1 attempt left before account block)."
            }
        """.trimIndent()
        val strike2 = authRepo.parseLoginResponse(401, strike2Json)
        assertFalse(strike2.ok)
        assertFalse(strike2.blocked)
        assertEquals("WRONG_CREDENTIALS", strike2.errorCode)
        assertEquals(2, strike2.failedAttempts)
        assertEquals(1, strike2.remainingAttempts)

        val blockedJson = """
            {
              "ok": false,
              "errorCode": "ACCOUNT_BLOCKED",
              "blocked": true,
              "failedAttempts": 3,
              "maxAttempts": 3,
              "remainingAttempts": 0,
              "message": "Your account is blocked after 3 wrong password attempts."
            }
        """.trimIndent()
        val blocked = authRepo.parseLoginResponse(423, blockedJson)
        assertFalse(blocked.ok)
        assertTrue(blocked.blocked)
        assertEquals("ACCOUNT_BLOCKED", blocked.errorCode)
        assertEquals(3, blocked.failedAttempts)
        assertEquals(0, blocked.remainingAttempts)
    }

    @Test
    fun `AppSecurityShield attaches canonical SHA-256 anti-replay headers`() {
        com.example.core.AppSecurityShield.setInstallId("apk_test_install_1")
        assertEquals("apk_test_install_1", com.example.core.AppSecurityShield.getInstallId())
        val hashA = com.example.core.AppSecurityShield.sha256Hex("POST|/api/app/heartbeat|1700000000|nonce1|apk_test_install_1|e3b0c442")
        val hashB = com.example.core.AppSecurityShield.sha256Hex("POST|/api/app/heartbeat|1700000000|nonce1|apk_test_install_1|e3b0c442")
        assertEquals(64, hashA.length)
        assertEquals(hashA, hashB)
    }

    @Test
    fun `ReferralValidationResult captures doctor discount and final amount`() {
        val res = com.example.data.model.ReferralValidationResult(
            valid = true,
            code = "DRMEERA10",
            doctorName = "Dr. Meera Sharma",
            clinicName = "Care Mother Clinic",
            discountPercent = 10,
            discountInr = 40,
            finalAmountInr = 359,
            message = "Referral applied"
        )
        assertTrue(res.valid)
        assertEquals("DRMEERA10", res.code)
        assertEquals(40, res.discountInr)
        assertEquals(359, res.finalAmountInr)
    }

    @Test
    fun `PlanCatalogItem exposes dynamic per-plan access labels and custom order metadata`() {
        val defaults = PlanCatalogItem.defaultCatalog()
        assertEquals(7, defaults.size)
        val postpartum = PlanCatalogItem.forJourney(defaults, JourneyType.POSTPARTUM)
        assertEquals("POSTPARTUM_CARE", postpartum.id)
        val couple499 = defaults.first { it.id == "COUPLE_SHARE_PLAN" }
        assertEquals(499, couple499.amountInr)
        assertEquals(1, couple499.maxSharedMembers)
        val family799 = defaults.first { it.id == "FAMILY_CIRCLE_PLAN" }
        assertEquals(799, family799.amountInr)
        assertEquals(3, family799.maxSharedMembers)

        val custom = PlanCatalogItem(
            id = "DIWALI_VIP_180",
            titleEn = "Diwali Maternal VIP",
            titleHi = "दिवाली मातृत्व VIP",
            badgeEn = "All 4 Sections • 180 Days",
            amountInr = 799,
            durationDays = 180,
            journeyScope = "ALL",
            active = true,
            maxSharedMembers = 3,
            highlights = listOf("AI Voice", "Cry Guide"),
            access = com.example.data.model.PlanAccessSpec(
                aiVoice = true,
                ocrReports = true,
                reminders = false,
                partnerSharing = true,
                cryGuide = true,
                doctorPdfExport = false,
                unlimitedAiChat = true
            )
        )
        val labelsEn = custom.access.grantedLabels(com.example.core.AppLang.EN)
        assertTrue(labelsEn.contains("AI Voice"))
        assertTrue(labelsEn.contains("Cry Guide"))
        assertFalse(labelsEn.contains("Reminders"))
        assertFalse(labelsEn.contains("Doctor PDF"))

        val session = com.example.data.model.PaymentOrderSession(
            gateway = PaymentGateway.YOUPI,
            plan = custom.toLegacyPlan(),
            orderId = "MSC_VIP_1",
            gatewayOrderId = "yp_1",
            checkoutUrl = "https://pay.example/1",
            upiIntentUri = "",
            status = "CREATED",
            baseAmountInr = 799,
            discountInr = 0,
            finalAmountInr = 799,
            customPlanId = custom.id,
            customPlanTitle = custom.titleEn,
            customPlanTitleHi = custom.titleHi,
            customJourneyScope = custom.journeyScope
        )
        assertEquals("DIWALI_VIP_180", session.effectivePlanId)
        assertEquals("ALL", session.effectiveJourneyScope)
        assertEquals("Diwali Maternal VIP", session.effectivePlanTitleEn)
    }

    @Test
    fun `FamilyModels parse relations and default DPDP permissions safely`() {
        assertEquals(com.example.data.model.FamilyRelation.HUSBAND, com.example.data.model.FamilyRelation.fromCode("husband"))
        assertEquals(com.example.data.model.FamilyRelation.MOTHER, com.example.data.model.FamilyRelation.fromCode("MOTHER"))
        assertEquals(com.example.data.model.FamilyRelation.CAREGIVER, com.example.data.model.FamilyRelation.fromCode("unknown"))

        val perms = com.example.data.model.FamilyPermissions()
        assertTrue(perms.reports)
        assertTrue(perms.reminders)
        assertTrue(perms.sos)
        assertTrue(perms.cycleAndIvf)
        assertTrue(perms.contractionAndBag)
        assertFalse(perms.expenses)
    }
}

