package com.example

import com.example.core.AppLang
import com.example.core.CelebrationKind
import com.example.core.CelebrationScrapbookStore
import com.example.core.MilestoneCelebrationEvent
import com.example.core.MilestoneCelebrationHelper
import com.example.core.PlanVoiceIntent
import com.example.core.RemoteFreeTrialConfig
import com.example.core.RemoteTrialStatus
import com.example.core.TrialVoiceAssistantHelper
import com.example.data.model.AdminAiGovernanceConfig
import com.example.data.model.JourneyAssistantConfig
import com.example.data.model.JourneyType
import com.example.data.model.PlanAccessSpec
import com.example.data.model.PlanCatalogItem
import com.example.data.model.UserProfile
import com.example.data.repository.ReferEarnConfig
import com.example.data.repository.ReferEarnRepository
import com.example.data.repository.ReferEarnStatus
import com.example.data.repository.ReferEarnWallet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class AuditFixesTest {

    private fun utcIsoDaysAgo(daysAgo: Int): String {
        val ms = System.currentTimeMillis() - daysAgo.toLong() * 86_400_000L
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(ms))
    }

    @Test
    fun `membership expiration revokes journey access even when tier is ACTIVE`() {
        val expiredUser = UserProfile(
            membershipTier = "ACTIVE",
            activePlanId = "PREGNANT_CARE",
            unlockedJourneys = "PREGNANT",
            planActivatedAt = utcIsoDaysAgo(120)
        )
        assertTrue(expiredUser.isMembershipExpired())
        assertFalse(expiredUser.hasJourneyAccess(JourneyType.PREGNANT))

        val validUser = expiredUser.copy(planActivatedAt = utcIsoDaysAgo(10))
        assertFalse(validUser.isMembershipExpired())
        assertTrue(validUser.hasJourneyAccess(JourneyType.PREGNANT))
        assertFalse(validUser.hasJourneyAccess(JourneyType.IVF_IUI))
    }

    @Test
    fun `custom PlanAccessSpec flags accurately govern activePlanAccess`() {
        val restrictedPlan = PlanCatalogItem(
            id = "LITE_CARE_30",
            titleEn = "Lite Care 30",
            titleHi = "लाइट केयर 30",
            badgeEn = "30 Days",
            amountInr = 149,
            durationDays = 30,
            journeyScope = "PREGNANT",
            maxSharedMembers = 0,
            active = true,
            access = PlanAccessSpec(
                aiVoice = false,
                ocrReports = false,
                reminders = true,
                partnerSharing = false,
                cryGuide = false,
                doctorPdfExport = false,
                unlimitedAiChat = false
            )
        )
        val user = UserProfile(
            membershipTier = "ACTIVE",
            activePlanId = "LITE_CARE_30",
            unlockedJourneys = "PREGNANT",
            planActivatedAt = utcIsoDaysAgo(5)
        )

        val access = user.activePlanAccess(plans = listOf(restrictedPlan))
        assertFalse(access.aiVoice)
        assertFalse(access.ocrReports)
        assertTrue(access.reminders)
        assertFalse(access.doctorPdfExport)
        assertFalse(access.unlimitedAiChat)
    }

    @Test
    fun `admin governance blocks AI voice when plan expired or planAiVoiceAllowed is false`() {
        val gov = AdminAiGovernanceConfig(
            journeyConfigs = mapOf(
                JourneyType.PREGNANT.code to JourneyAssistantConfig(
                    journeyType = JourneyType.PREGNANT.code,
                    enabled = true,
                    requireActiveMembership = true
                )
            )
        )

        val expiredResult = gov.isJourneyAuthorized(
            journey = JourneyType.PREGNANT,
            membershipTier = "ACTIVE",
            globalVoiceEnabled = true,
            unlockedJourneysCsv = "PREGNANT",
            isMembershipExpired = true,
            planAiVoiceAllowed = true
        )
        assertFalse(expiredResult.first)
        assertTrue(expiredResult.second?.contains("expired", ignoreCase = true) == true)

        val disallowedVoiceResult = gov.isJourneyAuthorized(
            journey = JourneyType.PREGNANT,
            membershipTier = "ACTIVE",
            globalVoiceEnabled = true,
            unlockedJourneysCsv = "PREGNANT",
            isMembershipExpired = false,
            planAiVoiceAllowed = false
        )
        assertFalse(disallowedVoiceResult.first)
        assertEquals(
            "Your active plan does not include AI Voice Assistant. Upgrade to a plan with AI Voice.",
            disallowedVoiceResult.second
        )
    }

    @Test
    fun `exact timestamp expiry locks access at the exact expiration millisecond and formats date time`() {
        val plan = PlanCatalogItem(
            id = "PREGNANT_CARE",
            titleEn = "Pregnancy Care",
            titleHi = "गर्भावस्था केयर",
            badgeEn = "90 Days",
            amountInr = 399,
            durationDays = 30,
            journeyScope = "PREGNANT",
            maxSharedMembers = 0,
            active = true,
            access = PlanAccessSpec(
                aiVoice = true,
                ocrReports = true,
                reminders = true,
                partnerSharing = false,
                cryGuide = true,
                doctorPdfExport = true,
                unlimitedAiChat = true
            )
        )
        val activatedIso = "2026-01-01T10:30:00Z"
        val user = UserProfile(
            membershipTier = "ACTIVE",
            activePlanId = "PREGNANT_CARE",
            unlockedJourneys = "PREGNANT",
            planActivatedAt = activatedIso
        )

        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val expectedExpiryMs = fmt.parse(activatedIso)!!.time + 30L * 86_400_000L
        assertEquals(expectedExpiryMs, user.expiresAtEpochMs(listOf(plan)))

        val label = user.formattedExpiryDateTime(listOf(plan), Locale.US)
        assertTrue(label.contains("2026"))

        // At exact expiry millisecond -> still valid, 0 remaining days
        assertFalse(user.isMembershipExpired(listOf(plan), nowMs = expectedExpiryMs))
        assertTrue(user.hasJourneyAccess(JourneyType.PREGNANT, listOf(plan), nowMs = expectedExpiryMs))
        assertEquals(0, user.remainingPlanDays(listOf(plan), nowMs = expectedExpiryMs))

        // 1 millisecond past exact expiry -> automatically expired & locked!
        assertTrue(user.isMembershipExpired(listOf(plan), nowMs = expectedExpiryMs + 1L))
        assertFalse(user.hasJourneyAccess(JourneyType.PREGNANT, listOf(plan), nowMs = expectedExpiryMs + 1L))
        val lockedAccess = user.activePlanAccess(
            plans = listOf(plan),
            requireActiveForFree = true,
            nowMs = expectedExpiryMs + 1L
        )
        assertFalse(lockedAccess.aiVoice)
        assertFalse(lockedAccess.ocrReports)
        assertFalse(lockedAccess.reminders)
    }

    @Test
    fun `7-day free trial countdown triggers baby voice reminder at 3, 2, 1 days left and expires cleanly`() {
        val cfg = RemoteFreeTrialConfig(enabled = true, durationDays = 7, reminderDaysLeft = listOf(3, 2, 1))
        val now = 1_760_000_000_000L

        val day7 = TrialVoiceAssistantHelper.computeTrialCountdownState(
            isPaidMember = false,
            config = cfg,
            serverStatus = null,
            profileCreatedAtMs = now,
            nowMs = now
        )
        assertTrue(day7.isTrialActive)
        assertEquals(7, day7.daysRemaining)
        assertFalse(day7.shouldSpeakReminder)

        val day3 = TrialVoiceAssistantHelper.computeTrialCountdownState(
            isPaidMember = false,
            config = cfg,
            serverStatus = null,
            profileCreatedAtMs = now - 4L * 86_400_000L - 3_600_000L,
            nowMs = now
        )
        assertTrue(day3.isTrialActive)
        assertEquals(3, day3.daysRemaining)
        assertTrue(day3.shouldSpeakReminder)

        val expired = TrialVoiceAssistantHelper.computeTrialCountdownState(
            isPaidMember = false,
            config = cfg,
            serverStatus = RemoteTrialStatus(
                enabled = true,
                active = false,
                isExpired = true,
                totalDays = 7,
                daysRemaining = 0,
                trialStartedAt = "2025-10-01T00:00:00Z"
            ),
            profileCreatedAtMs = now,
            nowMs = now
        )
        assertFalse(expired.isTrialActive)
        assertTrue(expired.isTrialExpired)
        assertEquals(0, expired.daysRemaining)

        val paid = TrialVoiceAssistantHelper.computeTrialCountdownState(
            isPaidMember = true,
            config = cfg,
            serverStatus = null,
            profileCreatedAtMs = now - 4L * 86_400_000L,
            nowMs = now
        )
        assertFalse(paid.showBanner)
        assertFalse(paid.shouldSpeakReminder)

        val hiReminder = TrialVoiceAssistantHelper.buildTrialBabyReminderText(2, AppLang.HINGLISH, cfg)
        assertTrue(hiReminder.contains("2"))
        assertTrue(hiReminder.contains("Papa", ignoreCase = true))
    }

    @Test
    fun `conversational baby voice assistant recommends best plan and selects exact plan for checkout`() {
        val plans = PlanCatalogItem.defaultCatalog()

        val askIntent = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = "Mama ko batao konsa plan best hai?",
            plans = plans,
            awaitingPlanSelection = false
        )
        assertEquals(PlanVoiceIntent.AskBestPlan, askIntent)

        val recText = TrialVoiceAssistantHelper.buildBestPlanRecommendation(
            journey = JourneyType.PREGNANT,
            plans = plans,
            lang = AppLang.HINGLISH
        )
        assertTrue(recText.contains("399"))
        assertTrue(recText.contains("499"))
        assertTrue(recText.contains("799"))
        assertTrue(recText.contains("1299"))

        val processIntent = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = "Theek hai main karti hoon tum process karo",
            plans = plans,
            awaitingPlanSelection = false
        )
        assertEquals(PlanVoiceIntent.StartCheckoutAskPlan, processIntent)

        val pick499 = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = "499",
            plans = plans,
            awaitingPlanSelection = true
        )
        assertTrue(pick499 is PlanVoiceIntent.SelectPlan)
        assertEquals("COUPLE_SHARE_PLAN", (pick499 as PlanVoiceIntent.SelectPlan).plan.id)

        val pick799 = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = "799 wala plan select karo",
            plans = plans,
            awaitingPlanSelection = false
        )
        assertTrue(pick799 is PlanVoiceIntent.SelectPlan)
        assertEquals("FAMILY_CIRCLE_PLAN", (pick799 as PlanVoiceIntent.SelectPlan).plan.id)

        val waterNotPlan = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = "Aaj maine 399 ml paani piya",
            plans = plans,
            awaitingPlanSelection = false
        )
        assertEquals(PlanVoiceIntent.None, waterNotPlan)

        val parsedTag = TrialVoiceAssistantHelper.parseOpenPaymentPlanTag(
            rawText = "Great Mama! [[OPEN_PAYMENT_PLAN|planId=FAMILY_CIRCLE_PLAN]]",
            plans = plans
        )
        assertEquals("Great Mama!", parsedTag.cleanText)
        assertEquals("FAMILY_CIRCLE_PLAN", parsedTag.plan?.id)
    }

    @Test
    fun `quiet hours handles overnight wrap-around and shifts night alarms to morning`() {
        val cfg = RemoteFreeTrialConfig(
            quietHoursEnabled = true,
            quietHoursStartHour = 21,
            quietHoursEndHour = 8
        )
        assertTrue(TrialVoiceAssistantHelper.isInsideQuietHours(21, cfg))
        assertTrue(TrialVoiceAssistantHelper.isInsideQuietHours(23, cfg))
        assertTrue(TrialVoiceAssistantHelper.isInsideQuietHours(0, cfg))
        assertTrue(TrialVoiceAssistantHelper.isInsideQuietHours(7, cfg))
        assertFalse(TrialVoiceAssistantHelper.isInsideQuietHours(8, cfg))
        assertFalse(TrialVoiceAssistantHelper.isInsideQuietHours(14, cfg))
        assertFalse(TrialVoiceAssistantHelper.isInsideQuietHours(20, cfg))

        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.JUNE, 15, 23, 15, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val shiftedMs = TrialVoiceAssistantHelper.adjustTimestampOutOfQuietHours(cal.timeInMillis, cfg)
        val shiftedCal = java.util.Calendar.getInstance().apply { timeInMillis = shiftedMs }
        assertEquals(16, shiftedCal.get(java.util.Calendar.DAY_OF_MONTH))
        assertEquals(8, shiftedCal.get(java.util.Calendar.HOUR_OF_DAY))
        assertEquals(30, shiftedCal.get(java.util.Calendar.MINUTE))

        val daytimeCal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.JUNE, 15, 11, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertEquals(
            daytimeCal.timeInMillis,
            TrialVoiceAssistantHelper.adjustTimestampOutOfQuietHours(daytimeCal.timeInMillis, cfg)
        )
    }

    @Test
    fun `voice coupon flow supports 2-turn prompt, skip, and inline coupon commands`() {
        val plans = PlanCatalogItem.defaultCatalog()

        val pick499NoCoupon = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = "499",
            plans = plans,
            awaitingPlanSelection = true,
            awaitingCouponAnswer = false
        )
        assertTrue(pick499NoCoupon is PlanVoiceIntent.SelectPlan)
        assertEquals("COUPLE_SHARE_PLAN", (pick499NoCoupon as PlanVoiceIntent.SelectPlan).plan.id)
        assertEquals(null, pick499NoCoupon.couponCode)

        val spokenCoupon = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = "MAA50",
            plans = plans,
            awaitingPlanSelection = false,
            awaitingCouponAnswer = true
        )
        assertTrue(spokenCoupon is PlanVoiceIntent.ApplyCouponAndOpenCheckout)
        assertEquals("MAA50", (spokenCoupon as PlanVoiceIntent.ApplyCouponAndOpenCheckout).couponCode)

        val skipCoupon = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = "nahi hai seedha payment kholo",
            plans = plans,
            awaitingPlanSelection = false,
            awaitingCouponAnswer = true
        )
        assertEquals(PlanVoiceIntent.SkipCouponAndOpenCheckout, skipCoupon)

        val inlineCombo = TrialVoiceAssistantHelper.detectPlanVoiceIntent(
            userText = "499 plan coupon SAVE20",
            plans = plans,
            awaitingPlanSelection = false,
            awaitingCouponAnswer = false
        )
        assertTrue(inlineCombo is PlanVoiceIntent.SelectPlan)
        assertEquals("COUPLE_SHARE_PLAN", (inlineCombo as PlanVoiceIntent.SelectPlan).plan.id)
        assertEquals("SAVE20", inlineCombo.couponCode)
    }

    @Test
    fun `papa whatsapp message and sha256 fingerprint helper work accurately`() {
        val plan = PlanCatalogItem.defaultCatalog().first { it.id == "COUPLE_SHARE_PLAN" }
        val msg = TrialVoiceAssistantHelper.buildPapaWhatsAppMessage(
            plan = plan,
            mamaName = "Priya",
            shareUrl = "https://pay.maaseecare.workers.dev/api/app/papa-checkout?token=abc123",
            couponCode = "MAA50",
            lang = AppLang.HINGLISH
        )
        assertTrue(msg.contains("Priya"))
        assertTrue(msg.contains("499"))
        assertTrue(msg.contains("MAA50"))
        assertTrue(msg.contains("https://pay.maaseecare.workers.dev/api/app/papa-checkout?token=abc123"))

        val h1 = TrialVoiceAssistantHelper.sha256Hex("android_id:sample123")
        val h2 = TrialVoiceAssistantHelper.sha256Hex("android_id:sample123")
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
    }

    @Test
    fun `milestone celebration helper verifies positive reports and strictly blocks negative or loss reports`() {
        assertTrue(MilestoneCelebrationHelper.isPositivePregnancyReportText("UPT Positive at clinic"))
        assertTrue(MilestoneCelebrationHelper.isPositivePregnancyReportText("Beta-hCG: 185 mIU/mL"))
        assertTrue(MilestoneCelebrationHelper.isPositivePregnancyReportText("Single live intrauterine pregnancy, FHR 152 bpm"))
        assertFalse(MilestoneCelebrationHelper.isPositivePregnancyReportText("Beta-hCG: 4 mIU/mL"))
        assertFalse(MilestoneCelebrationHelper.isPositivePregnancyReportText("Urine pregnancy test negative"))
        assertFalse(MilestoneCelebrationHelper.isPositivePregnancyReportText("Beta-hCG 185 mIU/mL - suspected ectopic pregnancy"))
        assertFalse(MilestoneCelebrationHelper.isPositivePregnancyReportText("Miscarriage / no cardiac activity seen"))
        assertFalse(MilestoneCelebrationHelper.isPositivePregnancyReportText("Borderline result repeat after 1 week"))

        // First positive doctor report in PREGNANT verifies & celebrates once
        val firstVerify = MilestoneCelebrationHelper.evaluateReportCelebration(
            activeJourney = JourneyType.PREGNANT,
            detectedJourney = JourneyType.PREGNANT,
            reportTitle = "Early Dating Ultrasound",
            extractedText = "Single live intrauterine gestation with fetal heart rate 148 bpm",
            flaggedFindings = "",
            mamaName = "Ananya",
            lang = AppLang.HINGLISH,
            alreadyVerifiedPregnancy = false,
            celebratedKeys = emptySet()
        )
        assertNotNull(firstVerify)
        assertEquals(CelebrationKind.PREGNANCY_REPORT_VERIFIED, firstVerify!!.kind)
        assertTrue(firstVerify.doctorVerified)

        // Already verified -> NO repeat celebration
        val repeatVerify = MilestoneCelebrationHelper.evaluateReportCelebration(
            activeJourney = JourneyType.PREGNANT,
            detectedJourney = JourneyType.PREGNANT,
            reportTitle = "Anomaly Scan",
            extractedText = "Single live intrauterine gestation, FHR 150 bpm",
            flaggedFindings = "",
            mamaName = "Ananya",
            lang = AppLang.HINGLISH,
            alreadyVerifiedPregnancy = true,
            celebratedKeys = emptySet()
        )
        assertNull(repeatVerify)

        // Sensitive loss report -> STRICTLY NO celebration
        val lossEvent = MilestoneCelebrationHelper.evaluateReportCelebration(
            activeJourney = JourneyType.PREGNANT,
            detectedJourney = JourneyType.PREGNANT,
            reportTitle = "Urgent Ultrasound",
            extractedText = "No cardiac activity seen, suspected miscarriage",
            flaggedFindings = "Urgent consult",
            mamaName = "Ananya",
            lang = AppLang.HINGLISH,
            alreadyVerifiedPregnancy = false,
            celebratedKeys = emptySet()
        )
        assertNull(lossEvent)

        // Postpartum discharge summary welcome (deduplicated)
        val ppWelcome = MilestoneCelebrationHelper.evaluateReportCelebration(
            activeJourney = JourneyType.POSTPARTUM,
            detectedJourney = JourneyType.POSTPARTUM,
            reportTitle = "Delivery Discharge Summary",
            extractedText = "Live female baby delivered by normal delivery, birth weight 3.1 kg",
            flaggedFindings = "",
            mamaName = "Ananya",
            lang = AppLang.HI,
            alreadyVerifiedPregnancy = false,
            celebratedKeys = emptySet()
        )
        assertNotNull(ppWelcome)
        assertEquals(CelebrationKind.POSTPARTUM_WELCOME, ppWelcome!!.kind)
        assertNull(
            MilestoneCelebrationHelper.evaluateReportCelebration(
                activeJourney = JourneyType.POSTPARTUM,
                detectedJourney = JourneyType.POSTPARTUM,
                reportTitle = "Delivery Discharge Summary",
                extractedText = "Live baby delivered",
                flaggedFindings = "",
                mamaName = "Ananya",
                lang = AppLang.HI,
                alreadyVerifiedPregnancy = false,
                celebratedKeys = setOf(ppWelcome.key)
            )
        )
    }

    @Test
    fun `journey transitions celebrate joy milestones and stay gentle on conceive to ivf switch`() {
        val c2p = MilestoneCelebrationHelper.buildTransitionCelebration(
            from = JourneyType.CONCEIVE,
            to = JourneyType.PREGNANT,
            mamaName = "Priya",
            babyNickname = "",
            lang = AppLang.HINGLISH,
            doctorVerified = true
        )
        assertEquals(CelebrationKind.CONCEIVE_TO_PREGNANT, c2p?.kind)

        val ivfPos = MilestoneCelebrationHelper.buildTransitionCelebration(
            from = JourneyType.IVF_IUI,
            to = JourneyType.PREGNANT,
            mamaName = "Neha",
            babyNickname = "",
            lang = AppLang.EN,
            doctorVerified = true
        )
        assertEquals(CelebrationKind.IVF_POSITIVE, ivfPos?.kind)

        val delivery = MilestoneCelebrationHelper.buildTransitionCelebration(
            from = JourneyType.PREGNANT,
            to = JourneyType.POSTPARTUM,
            mamaName = "Ritu",
            babyNickname = "Laddu",
            lang = AppLang.HI,
            doctorVerified = false
        )
        assertEquals(CelebrationKind.BABY_ARRIVAL, delivery?.kind)
        assertTrue(delivery!!.title.contains("Laddu"))

        // Medical escalation CONCEIVE -> IVF_IUI MUST NOT pop fireworks/balloons
        val c2Ivf = MilestoneCelebrationHelper.buildTransitionCelebration(
            from = JourneyType.CONCEIVE,
            to = JourneyType.IVF_IUI,
            mamaName = "Priya",
            babyNickname = "",
            lang = AppLang.EN,
            doctorVerified = true
        )
        assertNull(c2Ivf)
    }

    @Test
    fun `refer and earn wallet math caps deductions correctly for plan checkout`() {
        val status = ReferEarnStatus(
            config = ReferEarnConfig(
                enabled = true,
                minPlanAmountToRedeemInr = 199,
                maxWalletUsePerOrderInr = 500,
                milestoneFreePlanId = "PREGNANT_CARE"
            ),
            wallet = ReferEarnWallet(
                code = "MSCRTEST01",
                balanceInr = 200,
                freePlanCredits = 1,
                freePlanId = "PREGNANT_CARE"
            )
        )
        // ₹399 plan with ₹200 wallet -> ₹200 deducted, ₹199 payable
        assertEquals(200, status.usableWalletForPlan(399))
        // ₹149 plan below minPlanAmountToRedeemInr (199) -> ₹0 usable
        assertEquals(0, status.usableWalletForPlan(149))
        // Free plan credit matches PREGNANT_CARE, not IVF_CARE
        assertTrue(status.canRedeemFreePlan("PREGNANT_CARE"))
        assertFalse(status.canRedeemFreePlan("IVF_CARE"))
    }

    @Test
    fun `celebration scrapbook deduplicates by key, preserves newest-first order, caps list, and converts back to event`() {
        val ev1 = MilestoneCelebrationEvent(
            key = "PREGNANCY_VERIFIED_2026",
            kind = CelebrationKind.PREGNANCY_REPORT_VERIFIED,
            title = "Congratulations Mama!",
            subtitle = "Confirmed Positive",
            message = "Heart-touching wish",
            badgeText = "Doctor Verified",
            voiceWish = "Badhai ho Mama!",
            whatsAppShareText = "Good news!",
            doctorVerified = true
        )
        val ev2 = ev1.copy(
            key = "BABY_ARRIVAL_2026",
            kind = CelebrationKind.BABY_ARRIVAL,
            title = "Welcome Little Star!",
            doctorVerified = false
        )

        var list = CelebrationScrapbookStore.upsertMemory(emptyList(), ev1, "2026-03-10")
        list = CelebrationScrapbookStore.upsertMemory(list, ev2, "2026-11-20")
        assertEquals(2, list.size)
        assertEquals("BABY_ARRIVAL_2026", list[0].key)

        // Re-saving ev1 moves it to top without duplicating
        list = CelebrationScrapbookStore.upsertMemory(list, ev1.copy(title = "Updated Title"), "2026-11-21")
        assertEquals(2, list.size)
        assertEquals("PREGNANCY_VERIFIED_2026", list[0].key)
        assertEquals("Updated Title", list[0].title)
        assertEquals("2026-11-21", list[0].dateIso)

        // Cap check
        val capped = (1..30).fold(emptyList<com.example.core.CelebrationMemory>()) { acc, idx ->
            CelebrationScrapbookStore.upsertMemory(acc, ev1.copy(key = "K_$idx"), "2026-01-01", maxItems = 25)
        }
        assertEquals(25, capped.size)
        assertEquals("K_30", capped.first().key)

        // Round-trip back to MilestoneCelebrationEvent for replay & poster generation
        val replayed = list[0].toEvent()
        assertEquals(CelebrationKind.PREGNANCY_REPORT_VERIFIED, replayed.kind)
        assertTrue(replayed.doctorVerified)
        assertEquals("Good news!", replayed.whatsAppShareText)
        assertEquals("Heart-touching wish", replayed.message)
        assertEquals("Badhai ho Mama!", replayed.voiceWish)

        // Blank/null raw JSON returns empty safely
        assertTrue(CelebrationScrapbookStore.parseMemories("").isEmpty())
        assertTrue(CelebrationScrapbookStore.parseMemories(null).isEmpty())
    }

    @Test
    fun `refer earn badge labels and double-sided streak config defaults behave accurately`() {
        val status = ReferEarnStatus(
            config = ReferEarnConfig(
                enabled = true,
                rewardMode = "PER_REFERRAL",
                rewardPerReferralInr = 50,
                friendWelcomeDiscountInr = 50,
                streakTargetCount = 3,
                streakBonusInr = 75,
                minPlanAmountToEarnInr = 299,
                minPlanAmountToRedeemInr = 199,
                eligibleRoles = listOf("MOTHER", "HUSBAND")
            ),
            userRole = "HUSBAND",
            roleEligible = true,
            shareLink = "https://maaseecare.app/?ref=MSCR99",
            badge = com.example.data.repository.ReferEarnBadge(
                id = "PROUD_PAPA",
                titleEn = "Proud Papa",
                titleHi = "प्राउड पापा",
                nextTarget = 3
            ),
            wallet = ReferEarnWallet(
                code = "MSCR99",
                balanceInr = 225,
                totalEarnedInr = 225,
                qualifiedReferrals = 3,
                streakBonusCount = 1
            )
        )

        assertEquals(50, status.config.friendWelcomeDiscountInr)
        assertEquals(3, status.config.streakTargetCount)
        assertEquals(75, status.config.streakBonusInr)
        assertEquals("PROUD_PAPA", status.badge.id)
        assertEquals("Proud Papa", status.badge.label(isHindi = false))
        assertEquals("प्राउड पापा", status.badge.label(isHindi = true))
        assertEquals(1, status.wallet.streakBonusCount)
        assertEquals(225, status.usableWalletForPlan(399))
    }

    @Test
    fun `public invite code lookup parser accurately reads referrer name and welcome bonus`() {
        val repo = com.example.data.repository.AuthBackendRepository()
        val validJson = """{"ok":true,"valid":true,"isDoctorCode":false,"code":"MSC2700001","ownerName":"Priya Sharma","ownerRole":"MOTHER","friendWelcomeDiscountInr":50,"message":"Invited by Priya Sharma"}"""
        val valid = repo.parseInviteCodeLookupResponse(validJson)
        assertTrue(valid.checked)
        assertTrue(valid.valid)
        assertEquals("MSC2700001", valid.code)
        assertEquals("Priya Sharma", valid.ownerName)
        assertEquals(50, valid.friendWelcomeDiscountInr)
        assertFalse(valid.isDoctorCode)

        val invalidJson = """{"ok":true,"valid":false,"code":"BADCODE","message":"Invite code not found."}"""
        val invalid = repo.parseInviteCodeLookupResponse(invalidJson)
        assertTrue(invalid.checked)
        assertFalse(invalid.valid)
        assertEquals("BADCODE", invalid.code)
        assertEquals("Invite code not found.", invalid.message)
    }
}



