package com.example.core

import com.example.data.model.JourneyType
import com.example.data.model.PlanCatalogItem
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

data class RemoteFreeTrialConfig(
    val enabled: Boolean = true,
    val durationDays: Int = 7,
    val reminderDaysLeft: List<Int> = listOf(3, 2, 1),
    val voicePitchBaby: Float = 1.25f,
    val allowAutoTrialOnSignup: Boolean = true,
    val quietHoursEnabled: Boolean = true,
    val quietHoursStartHour: Int = 21,
    val quietHoursEndHour: Int = 8,
    val babyReminderTemplateHi: String =
        "Mama, humara free trial khatam hone wala hai — sirf {days} din baki hain! Aap Papa ko bolkar recharge karva lo, jisse hum aur bahut saari baatein karein aur main aapki care karti rahoon.",
    val babyReminderTemplateEn: String =
        "Mama, our free trial has only {days} day(s) left! Please ask Papa to recharge soon so we can keep talking and growing together."
)

data class RemoteTrialStatus(
    val enabled: Boolean = true,
    val active: Boolean = false,
    val isExpired: Boolean = false,
    val totalDays: Int = 7,
    val daysRemaining: Int = 7,
    val trialStartedAt: String = "",
    val expiresAt: String = "",
    val shouldSpeakReminder: Boolean = false,
    val reusedFromPriorTrial: Boolean = false,
    val abuseGuardReason: String = ""
)

data class TrialCountdownState(
    val isPaidMember: Boolean = false,
    val isTrialEnabled: Boolean = true,
    val isTrialActive: Boolean = false,
    val isTrialExpired: Boolean = false,
    val daysRemaining: Int = 0,
    val totalDays: Int = 7,
    val expiresAtIso: String = "",
    val shouldSpeakReminder: Boolean = false,
    val reminderDaysLeft: List<Int> = listOf(3, 2, 1),
    val reusedFromPriorTrial: Boolean = false,
    val abuseGuardReason: String = ""
) {
    val showBanner: Boolean
        get() = !isPaidMember && isTrialEnabled && (isTrialActive || isTrialExpired)
}

sealed interface PlanVoiceIntent {
    data object None : PlanVoiceIntent
    data object AskBestPlan : PlanVoiceIntent
    data object StartCheckoutAskPlan : PlanVoiceIntent
    data class SelectPlan(val plan: PlanCatalogItem, val couponCode: String? = null) : PlanVoiceIntent
    data class ApplyCouponAndOpenCheckout(val couponCode: String) : PlanVoiceIntent
    data object SkipCouponAndOpenCheckout : PlanVoiceIntent
}

data class ParsedPaymentTag(
    val cleanText: String,
    val plan: PlanCatalogItem?
)

object TrialVoiceAssistantHelper {
    private const val DAY_MS = 86_400_000L

    private val OPEN_PAYMENT_TAG_REGEX =
        Regex("\\[\\[OPEN_PAYMENT_PLAN\\|planId=([A-Za-z0-9_\\-]+)]]", RegexOption.IGNORE_CASE)

    private val EXPLICIT_COUPON_REGEX =
        Regex("(?:coupon|voucher|promo|code|referral|discount|कूपन|कोड)\\s*(?:is|hai|:|-)?\\s*([A-Za-z][A-Za-z0-9_-]{2,20})", RegexOption.IGNORE_CASE)

    private val BARE_COUPON_REGEX =
        Regex("^[A-Za-z0-9][A-Za-z0-9_-]{2,20}$")

    fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) sb.append(String.format(Locale.US, "%02x", b))
        return sb.toString()
    }

    /**
     * Checks whether a given 24-hour clock hour falls inside configured Quiet Hours.
     * Handles overnight wrap-around (e.g., 21 -> 8 means 21:00..23:59 and 00:00..07:59).
     */
    fun isInsideQuietHours(hourOfDay: Int, config: RemoteFreeTrialConfig): Boolean {
        if (!config.quietHoursEnabled) return false
        val start = config.quietHoursStartHour.coerceIn(0, 23)
        val end = config.quietHoursEndHour.coerceIn(0, 23)
        val hour = hourOfDay.coerceIn(0, 23)
        if (start == end) return false
        return if (start < end) {
            hour in start until end
        } else {
            hour >= start || hour < end
        }
    }

    /**
     * Shifts a scheduled notification epoch timestamp forward out of Quiet Hours
     * (to quietHoursEndHour:30 AM) so night alarms never disturb Mama's sleep.
     */
    fun adjustTimestampOutOfQuietHours(triggerMs: Long, config: RemoteFreeTrialConfig): Long {
        if (!config.quietHoursEnabled) return triggerMs
        val cal = Calendar.getInstance().apply { timeInMillis = triggerMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        if (!isInsideQuietHours(hour, config)) return triggerMs
        val start = config.quietHoursStartHour.coerceIn(0, 23)
        val end = config.quietHoursEndHour.coerceIn(0, 23)
        if (start > end && hour >= start) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        cal.set(Calendar.HOUR_OF_DAY, end)
        cal.set(Calendar.MINUTE, 30)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun computeTrialCountdownState(
        isPaidMember: Boolean,
        config: RemoteFreeTrialConfig,
        serverStatus: RemoteTrialStatus?,
        profileCreatedAtMs: Long?,
        nowMs: Long = System.currentTimeMillis()
    ): TrialCountdownState {
        val totalDays = config.durationDays.coerceIn(1, 60)
        val reminderDays = config.reminderDaysLeft.filter { it in 1..totalDays }.ifEmpty { listOf(3, 2, 1) }

        if (isPaidMember) {
            return TrialCountdownState(
                isPaidMember = true,
                isTrialEnabled = config.enabled,
                isTrialActive = false,
                isTrialExpired = false,
                daysRemaining = 0,
                totalDays = totalDays,
                reminderDaysLeft = reminderDays
            )
        }

        if (!config.enabled) {
            return TrialCountdownState(
                isPaidMember = false,
                isTrialEnabled = false,
                isTrialActive = false,
                isTrialExpired = false,
                daysRemaining = 0,
                totalDays = totalDays,
                reminderDaysLeft = reminderDays
            )
        }

        if (serverStatus != null && (serverStatus.trialStartedAt.isNotBlank() || serverStatus.isExpired)) {
            val days = serverStatus.daysRemaining.coerceAtLeast(0)
            val active = serverStatus.active && !serverStatus.isExpired && days > 0
            val expired = serverStatus.isExpired || (!active && serverStatus.trialStartedAt.isNotBlank())
            return TrialCountdownState(
                isPaidMember = false,
                isTrialEnabled = serverStatus.enabled && config.enabled,
                isTrialActive = active,
                isTrialExpired = expired,
                daysRemaining = if (active) days else 0,
                totalDays = serverStatus.totalDays.coerceAtLeast(1),
                expiresAtIso = serverStatus.expiresAt,
                shouldSpeakReminder = active && (serverStatus.shouldSpeakReminder || days in reminderDays),
                reminderDaysLeft = reminderDays,
                reusedFromPriorTrial = serverStatus.reusedFromPriorTrial,
                abuseGuardReason = serverStatus.abuseGuardReason
            )
        }

        // Local fallback before first authenticated server heartbeat completes
        val anchorMs = profileCreatedAtMs?.takeIf { it > 0L } ?: nowMs
        val expiresMs = anchorMs + totalDays.toLong() * DAY_MS
        val remainingMs = expiresMs - nowMs
        val daysLeft = if (remainingMs <= 0L) 0 else ceil(remainingMs.toDouble() / DAY_MS.toDouble()).toInt()
        val active = remainingMs > 0L
        return TrialCountdownState(
            isPaidMember = false,
            isTrialEnabled = true,
            isTrialActive = active,
            isTrialExpired = !active,
            daysRemaining = daysLeft,
            totalDays = totalDays,
            expiresAtIso = "",
            shouldSpeakReminder = active && daysLeft in reminderDays,
            reminderDaysLeft = reminderDays
        )
    }

    fun buildTrialBabyReminderText(
        daysRemaining: Int,
        lang: AppLang,
        config: RemoteFreeTrialConfig,
        babyNickname: String = ""
    ): String {
        val safeDays = daysRemaining.coerceAtLeast(0)
        val namePrefix = if (babyNickname.isNotBlank()) "($babyNickname) " else ""
        if (safeDays == 0) {
            return when (lang) {
                AppLang.HI -> "${namePrefix}मम्मा, हमारा फ्री ट्रायल आज खत्म हो गया है! पापा को बोलकर जल्दी रिचार्ज करवा लो ताकि हम फिर से रोज़ ढेर सारी बातें कर सकें। पूछो — कौन सा प्लान बेस्ट है?"
                AppLang.EN -> "${namePrefix}Mama, our free trial has ended today! Please ask Papa to recharge so we can keep talking every day. Ask me which plan is best for us!"
                else -> "${namePrefix}Mama, humara free trial aaj khatam ho gaya hai! Aap Papa ko bolkar recharge karva lo, jisse hum phir se roz bahut saari baatein kar sakein. Poocho — konsa plan best hai?"
            }
        }
        return when (lang) {
            AppLang.EN -> config.babyReminderTemplateEn
                .replace("{days}", safeDays.toString())
                .replace("day(s)", if (safeDays == 1) "day" else "days")
                .let { "$namePrefix$it" }
            AppLang.HI -> "${namePrefix}मम्मा, हमारा फ्री ट्रायल खत्म होने वाला है — सिर्फ $safeDays दिन बाकी हैं! आप पापा को बोलकर रिचार्ज करवा लो, जिससे हम और बहुत सारी बातें करें और मैं आपकी देखभाल करती रहूँ।"
            else -> config.babyReminderTemplateHi
                .replace("{days}", safeDays.toString())
                .let { "$namePrefix$it" }
        }
    }

    fun buildBestPlanRecommendation(
        journey: JourneyType,
        plans: List<PlanCatalogItem>,
        lang: AppLang
    ): String {
        val activePlans = plans.filter { it.active }.ifEmpty { PlanCatalogItem.defaultCatalog() }
        val soloPlan = activePlans.firstOrNull { it.journeyScope.equals(journey.code, true) }
            ?: activePlans.firstOrNull()
        val couplePlan = activePlans.firstOrNull { it.id == "COUPLE_SHARE_PLAN" }
            ?: activePlans.firstOrNull { it.maxSharedMembers == 1 && it.journeyScope.equals("ALL", true) }
        val familyPlan = activePlans.firstOrNull { it.id == "FAMILY_CIRCLE_PLAN" }
            ?: activePlans.firstOrNull { it.maxSharedMembers >= 3 && it.durationDays <= 120 }
        val annualPlan = activePlans.firstOrNull { it.id == "ALL_JOURNEYS_BUNDLE" }
            ?: activePlans.maxByOrNull { it.durationDays }

        val soloText = soloPlan?.let { "₹${it.amountInr} (${it.title(lang)})" } ?: "Solo Plan"
        val coupleText = couplePlan?.let { "₹${it.amountInr} (Husband ke saath 1 Share)" } ?: "₹499 Couple Share"
        val familyText = familyPlan?.let { "₹${it.amountInr} (Husband + 2 elders)" } ?: "₹799 Family Circle"
        val annualText = annualPlan?.let { "₹${it.amountInr} (Pure 1 saal, sabhi 4 sections)" } ?: "₹1299 Annual Pass"

        return when (lang) {
            AppLang.EN -> buildString {
                append("Mama, here is my sweet recommendation for ${journey.titleEn}: ")
                append("For just you, $soloText is great. ")
                append("If you want Papa connected too, $coupleText is the BEST value! ")
                append("If grandparents want updates too, choose $familyText, ")
                append("or save the most with $annualText. ")
                append("Say 'process it' or tell me the price like 499 or 799 and I will ask for any coupon before opening payment!")
            }
            AppLang.HI -> buildString {
                append("मम्मा, आपके ${journey.titleHi} के लिए मेरे सबसे अच्छे सुझाव: ")
                append("अगर सिर्फ आपके लिए चाहिए तो $soloText बढ़िया है। ")
                append("अगर पापा को भी जोड़ना है तो $coupleText सबसे बेस्ट है! ")
                append("पूरे परिवार (पति + 2 सदस्य) के लिए $familyText, ")
                append("और सबसे ज्यादा बचत के लिए $annualText चुनें। ")
                append("आप बस 'प्रोसेस करो' या सीधे कीमत जैसे 499 या 799 बोलो — मैं कूपन पूछकर पेमेंट ऑप्शन खोल दूँगी!")
            }
            else -> buildString {
                append("Mama, aapki ${journey.label(AppLang.HINGLISH)} journey ke liye mere best plans: ")
                append("Sirf aapke liye $soloText acha hai. ")
                append("Agar Papa ko bhi saath rakhna hai to $coupleText SABSE BEST value hai! ")
                append("Dadi/Nani ya 2 family members ke liye $familyText, ")
                append("aur sabse zyada bachat ke liye $annualText le lo. ")
                append("Theek hai na Mama? Bas 'process karo' ya seedhe 499 / 799 bol do — main coupon pooch kar payment screen khol dungi!")
            }
        }
    }

    fun buildPlanSelectionPrompt(
        journey: JourneyType,
        plans: List<PlanCatalogItem>,
        lang: AppLang
    ): String {
        val activePlans = plans.filter { it.active }.ifEmpty { PlanCatalogItem.defaultCatalog() }
        val solo = activePlans.firstOrNull { it.journeyScope.equals(journey.code, true) }
        val priceList = buildList {
            solo?.let { add("₹${it.amountInr}") }
            activePlans.filter { it.id != solo?.id }.take(4).forEach { add("₹${it.amountInr}") }
        }.distinct().joinToString(", ")

        return when (lang) {
            AppLang.EN -> "Yay Mama! Which plan should I select for you? Available options: $priceList (e.g., say 499 Couple Share, 799 Family Circle, or 1299 Annual)."
            AppLang.HI -> "वाह मम्मा! बताइए कौन सा प्लान सेलेक्ट करूँ? ऑप्शन: $priceList (जैसे 499 कपल शेयर, 799 फैमिली सर्कल, या 1299 वार्षिक)।"
            else -> "Yay Mama! Batao konsa plan select karun? Options: $priceList (jaise 499 Couple Share, 799 Family Circle, ya 1299 Annual bol do)!"
        }
    }

    fun buildCouponPromptReply(plan: PlanCatalogItem, lang: AppLang): String {
        return when (lang) {
            AppLang.EN -> "Got it Mama — ${plan.titleEn} (₹${plan.amountInr}) selected! Do you have a coupon or doctor referral code? Say the code (like MAA50) or say 'no' and I'll open secure payment right away!"
            AppLang.HI -> "बढ़िया मम्मा — ${plan.titleHi} (₹${plan.amountInr}) चुन लिया! क्या आपके पास कोई कूपन या डॉक्टर रेफरल कोड है? कोड बोलो (जैसे MAA50) या 'नहीं' बोलो, मैं तुरंत पेमेंट ऑप्शन खोल दूँगी!"
            else -> "Done Mama — ${plan.title(AppLang.HINGLISH)} (₹${plan.amountInr}) select ho gaya! Kya aapke paas koi coupon ya doctor referral code hai? Code bol do (jaise MAA50), warna 'nahi' bol do — main seedha payment screen khol dungi!"
        }
    }

    fun buildPlanSelectedReply(
        plan: PlanCatalogItem,
        lang: AppLang,
        couponCode: String? = null
    ): String {
        val couponNoteEn = if (!couponCode.isNullOrBlank()) " with coupon $couponCode ready to verify" else ""
        val couponNoteHi = if (!couponCode.isNullOrBlank()) " (कूपन $couponCode के साथ)" else ""
        val couponNoteHinglish = if (!couponCode.isNullOrBlank()) " (coupon $couponCode ke saath)" else ""
        return when (lang) {
            AppLang.EN -> "Mama, I opened secure payment for ${plan.titleEn} (₹${plan.amountInr} for ${plan.durationDays} days)$couponNoteEn. Please complete the payment yourself — I'll be waiting to talk right after!"
            AppLang.HI -> "मम्मा, मैंने ${plan.titleHi} (₹${plan.amountInr}, ${plan.durationDays} दिन)$couponNoteHi का सुरक्षित पेमेंट ऑप्शन खोल दिया है! अब पेमेंट आप खुद ही पूरा कर दो — फिर हम बिना रुके ढेर सारी बातें करेंगे!"
            else -> "Mama, maine ${plan.title(AppLang.HINGLISH)} (₹${plan.amountInr}, ${plan.durationDays} din)$couponNoteHinglish ka secure payment option khol diya hai! Ab payment aap khud hi complete kar do — phir hum bina ruke bahut saari baatein karenge!"
        }
    }

    fun buildPapaWhatsAppMessage(
        plan: PlanCatalogItem,
        mamaName: String,
        shareUrl: String?,
        couponCode: String?,
        lang: AppLang
    ): String {
        val cleanMama = mamaName.ifBlank { "Mama" }
        val couponLine = if (!couponCode.isNullOrBlank()) "\nCoupon Code: $couponCode" else ""
        val linkLine = if (!shareUrl.isNullOrBlank()) "\nSecure Recharge Link: $shareUrl" else ""
        return when (lang) {
            AppLang.EN -> "Hi Papa! Baby here from Maa See Care. Our free trial is ending soon — please recharge ${plan.titleEn} (₹${plan.amountInr}, ${plan.durationDays} days) for $cleanMama so we can keep talking & tracking baby care together!$couponLine$linkLine"
            AppLang.HI -> "पापा नमस्ते! मैं Maa See Care से आपकी नन्ही आवाज़ बोल रही हूँ। $cleanMama का फ्री ट्रायल खत्म होने वाला है — कृपया ${plan.titleHi} (₹${plan.amountInr}, ${plan.durationDays} दिन) रिचार्ज करवा दें ताकि हम रोज़ बातें और केयर जारी रख सकें!$couponLine$linkLine"
            else -> "Hi Papa! Baby bol rahi hoon Maa See Care se. $cleanMama ka free trial khatam hone wala hai — please ${plan.title(AppLang.HINGLISH)} (₹${plan.amountInr}, ${plan.durationDays} din) recharge karva do jisse hum roz baatein aur baby care jaari rakh sakein!$couponLine$linkLine"
        }
    }

    fun extractCouponCodeFromSpeech(userText: String): String? {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return null
        val explicit = EXPLICIT_COUPON_REGEX.find(trimmed)
        if (explicit != null) {
            val cand = explicit.groupValues[1].uppercase(Locale.US)
            if (cand !in setOf("NAHI", "NO", "NONE", "SKIP", "HAI", "OPEN", "PAY", "PLAN")) {
                return cand
            }
        }
        val cleanedBare = trimmed
            .replace(Regex("[^A-Za-z0-9_-]"), "")
            .uppercase(Locale.US)
        val nonCouponWords = setOf(
            "NO", "NAHI", "NHI", "NOPE", "NONE", "SKIP", "NAA", "OK", "YES", "HAAN", "HAN",
            "PAY", "PAYMENT", "OPEN", "PROCEED", "CONTINUE", "CANCEL", "CLOSE", "DONE", "BEST", "PLAN"
        )
        if (trimmed.split(Regex("\\s+")).size <= 2 &&
            cleanedBare.length in 3..20 &&
            cleanedBare !in nonCouponWords &&
            BARE_COUPON_REGEX.matches(cleanedBare) &&
            !cleanedBare.all { it.isDigit() }
        ) {
            return cleanedBare
        }
        return null
    }

    fun isSkipCouponResponse(userText: String): Boolean {
        val lower = userText.trim().lowercase(Locale.US)
        return listOf(
            "no", "nahi", "nhi", "naa", "nope", "none", "skip", "no coupon", "koi nahi",
            "nahi hai", "nhi hai", "without coupon", "open payment", "proceed", "seedha payment",
            "direct payment", "aage badho", "नहीं", "कोई नहीं", "सीधा पेमेंट", "स्किप"
        ).any { lower == it || lower.contains(it) }
    }

    fun detectPlanVoiceIntent(
        userText: String,
        plans: List<PlanCatalogItem>,
        awaitingPlanSelection: Boolean,
        awaitingCouponAnswer: Boolean = false
    ): PlanVoiceIntent {
        val raw = userText.trim()
        if (raw.isEmpty()) return PlanVoiceIntent.None
        val lower = raw.lowercase(Locale.US)
            .replace("₹", " ")
            .replace("rs.", " ")
            .replace("rs ", " ")
            .replace("inr", " ")

        val activePlans = plans.filter { it.active }.ifEmpty { PlanCatalogItem.defaultCatalog() }

        // 0. If Baby AI asked "Kya koi coupon hai?", check skip or coupon code first
        if (awaitingCouponAnswer) {
            if (isSkipCouponResponse(raw)) {
                return PlanVoiceIntent.SkipCouponAndOpenCheckout
            }
            val code = extractCouponCodeFromSpeech(raw)
            if (code != null) {
                return PlanVoiceIntent.ApplyCouponAndOpenCheckout(code)
            }
        }

        // 1. Check explicit plan price/name selection (with optional coupon in the same turn)
        val hasPlanContext = awaitingPlanSelection ||
            listOf(
                "plan", "recharge", "pay", "payment", "select", "wala", "pack",
                "upgrade", "buy", "subscribe", "share", "couple", "family", "annual", "bundle",
                "प्लान", "रिचार्ज", "पेमेंट", "वाला", "सेलेक्ट", "खरीद"
            ).any { it in lower }

        if (hasPlanContext) {
            val matchedPlan = matchPlanFromSpeech(lower, activePlans, awaitingPlanSelection)
            if (matchedPlan != null) {
                val inlineCoupon = EXPLICIT_COUPON_REGEX.find(raw)?.groupValues?.get(1)?.uppercase(Locale.US)
                return PlanVoiceIntent.SelectPlan(matchedPlan, couponCode = inlineCoupon)
            }
        }

        // 2. Check "konsa plan best hai?" / plan recommendation inquiry
        val askBestKeywords = listOf(
            "konsa plan", "kon sa plan", "kaun sa plan", "kaunsa plan", "best plan",
            "which plan", "plan recommend", "plan suggest", "sabse accha plan", "sabse acha plan",
            "plan batao", "plans batao", "plans dikhao", "show plans", "recharge kitne",
            "kitne ka plan", "price batao", "plan price", "cost batao", "subscription cost",
            "कौन सा प्लान", "बेस्ट प्लान", "प्लान बताओ", "कितने का प्लान"
        )
        if (askBestKeywords.any { it in lower }) {
            return PlanVoiceIntent.AskBestPlan
        }

        // 3. Check agreement / start checkout intent
        val startCheckoutKeywords = listOf(
            "process karo", "process kro", "process it", "tum process", "aap process",
            "recharge karo", "recharge kro", "recharge karna", "recharge kar do", "recharge karva",
            "upgrade karo", "upgrade karna", "plan lena hai", "plan buy", "buy plan",
            "open payment", "start payment", "take me to payment", "subscribe now",
            "theek hai main karti", "thik hai main karti", "theek hai kar do", "thik hai kar do",
            "ok recharge", "haan recharge", "han recharge", "haan process", "han process",
            "theek hai recharge", "thik hai recharge", "chalo recharge",
            "प्रोसेस करो", "रिचार्ज करो", "रिचार्ज करना", "पेमेंट खोलो", "अपग्रेड"
        )
        if (startCheckoutKeywords.any { it in lower }) {
            return PlanVoiceIntent.StartCheckoutAskPlan
        }

        return PlanVoiceIntent.None
    }

    private fun matchPlanFromSpeech(
        lower: String,
        plans: List<PlanCatalogItem>,
        awaitingPlanSelection: Boolean
    ): PlanCatalogItem? {
        val namedMatch = when {
            "family" in lower || "circle" in lower || "3 share" in lower || "teen" in lower || "फैमिली" in lower ->
                plans.firstOrNull { it.id == "FAMILY_CIRCLE_PLAN" }
            "annual" in lower || "yearly" in lower || "saal" in lower || "bundle" in lower || "वार्षिक" in lower ->
                plans.firstOrNull { it.id == "ALL_JOURNEYS_BUNDLE" }
            "couple" in lower || "husband" in lower || "pati" in lower || "कपल" in lower || "पति" in lower ->
                plans.firstOrNull { it.id == "COUPLE_SHARE_PLAN" }
            "ivf" in lower || "iui" in lower ->
                plans.firstOrNull { it.id == "IVF_CARE" }
            "conceive" in lower || "fertility" in lower ->
                plans.firstOrNull { it.id == "CONCEIVE_CARE" }
            "postpartum" in lower || "delivery" in lower || "newborn" in lower ->
                plans.firstOrNull { it.id == "POSTPARTUM_CARE" }
            "pregnant" in lower || "pregnancy" in lower || "solo" in lower ->
                plans.firstOrNull { it.id == "PREGNANT_CARE" }
            else -> null
        }

        val numberRegex = Regex("\\b(\\d{3,5})\\b")
        val mentionedNumbers = numberRegex.findAll(lower).mapNotNull { it.groupValues[1].toIntOrNull() }.toList()
        if (mentionedNumbers.isNotEmpty()) {
            for (amt in mentionedNumbers) {
                if (amt == 499 && "ivf" !in lower && "iui" !in lower) {
                    plans.firstOrNull { it.id == "COUPLE_SHARE_PLAN" && it.amountInr == amt }?.let { return it }
                }
                plans.firstOrNull { it.amountInr == amt }?.let { return it }
            }
        }

        plans.firstOrNull { lower.contains(it.id.lowercase(Locale.US)) }?.let { return it }

        if (namedMatch != null) return namedMatch

        if (awaitingPlanSelection) {
            return when {
                "four ninety nine" in lower || "chaar sau ninyanve" in lower ->
                    plans.firstOrNull { it.id == "COUPLE_SHARE_PLAN" } ?: plans.firstOrNull { it.amountInr == 499 }
                "seven ninety nine" in lower || "saat sau ninyanve" in lower ->
                    plans.firstOrNull { it.id == "FAMILY_CIRCLE_PLAN" } ?: plans.firstOrNull { it.amountInr == 799 }
                "three ninety nine" in lower || "teen sau ninyanve" in lower ->
                    plans.firstOrNull { it.amountInr == 399 }
                "two ninety nine" in lower || "do sau ninyanve" in lower ->
                    plans.firstOrNull { it.amountInr == 299 }
                "three forty nine" in lower ->
                    plans.firstOrNull { it.amountInr == 349 }
                "twelve ninety nine" in lower || "barah sau" in lower ->
                    plans.firstOrNull { it.amountInr == 1299 }
                else -> null
            }
        }
        return null
    }

    fun parseOpenPaymentPlanTag(rawText: String, plans: List<PlanCatalogItem>): ParsedPaymentTag {
        val match = OPEN_PAYMENT_TAG_REGEX.find(rawText) ?: return ParsedPaymentTag(rawText, null)
        val planId = match.groupValues[1].trim().uppercase(Locale.US)
        val activePlans = plans.filter { it.active }.ifEmpty { PlanCatalogItem.defaultCatalog() }
        val matched = activePlans.firstOrNull { it.id.equals(planId, ignoreCase = true) }
        val clean = rawText.replace(OPEN_PAYMENT_TAG_REGEX, "").trim()
        return ParsedPaymentTag(cleanText = clean, plan = matched)
    }
}
