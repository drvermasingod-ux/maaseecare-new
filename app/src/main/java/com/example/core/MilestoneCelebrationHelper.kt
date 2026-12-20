package com.example.core

import com.example.data.model.JourneyType
import java.util.Locale

enum class CelebrationKind(val code: String) {
    CONCEIVE_TO_PREGNANT("CONCEIVE_TO_PREGNANT"),
    IVF_POSITIVE("IVF_POSITIVE"),
    PREGNANCY_REPORT_VERIFIED("PREGNANCY_REPORT_VERIFIED"),
    BABY_ARRIVAL("BABY_ARRIVAL"),
    POSTPARTUM_WELCOME("POSTPARTUM_WELCOME")
}

data class MilestoneCelebrationEvent(
    val key: String,
    val kind: CelebrationKind,
    val title: String,
    val subtitle: String,
    val message: String,
    val badgeText: String,
    val voiceWish: String,
    val whatsAppShareText: String,
    val doctorVerified: Boolean
)

object MilestoneCelebrationHelper {

    private val NEGATIVE_OR_LOSS_MARKERS = listOf(
        "negative", "not pregnant", "non-reactive", "absent", "no cardiac",
        "no fetal", "miscarriage", "abortion", "ectopic", "blighted", "failed",
        "chemical pregnancy", "borderline", "equivocal", "doubtful", "loss",
        "no gestational", "unsuccessful", "नकारात्मक", "गर्भपात", "असफल", "नहीं है"
    )

    private val PREGNANCY_POSITIVE_MARKERS = listOf(
        "upt positive", "urine pregnancy test positive", "pregnancy test positive",
        "beta hcg positive", "β-hcg positive", "single live intrauterine",
        "live intrauterine gestation", "intrauterine pregnancy", "fetal cardiac activity present",
        "fetal heart rate", "fhr", "embryo seen", "gestational sac seen",
        "cardiac activity seen", "live fetus", "positive for pregnancy",
        "प्रेग्नेंसी पॉजिटिव", "गर्भावस्था पॉजिटिव", "धड़कन सुनाई"
    )

    private val DELIVERY_CONFIRMED_MARKERS = listOf(
        "discharge summary", "delivered", "live baby", "live male", "live female",
        "birth weight", "apgar", "lscs", "caesarean delivery", "cesarean delivery",
        "vaginal delivery", "normal delivery", "ftnd", "newborn", "birth certificate",
        "delivery date", "प्रसव", "शिशु का जन्म", "डिलीवरी"
    )

    fun containsSensitiveLossOrNegative(text: String): Boolean {
        val lower = text.lowercase(Locale.US)
        return NEGATIVE_OR_LOSS_MARKERS.any { it in lower }
    }

    fun isPositivePregnancyReportText(text: String): Boolean {
        val lower = text.lowercase(Locale.US)
        if (containsSensitiveLossOrNegative(lower)) return false
        if (PREGNANCY_POSITIVE_MARKERS.any { it in lower }) return true
        // Handle structured Beta-hCG numeric positivity (e.g., "beta hcg 145 mIU/mL")
        val hcgMatch = Regex("(?:beta|β)[-\\s]*hcg[^0-9]{0,20}(\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
            .find(lower)
        val hcgVal = hcgMatch?.groupValues?.get(1)?.toDoubleOrNull()
        return hcgVal != null && hcgVal >= 25.0
    }

    fun isDeliveryConfirmedReportText(text: String): Boolean {
        val lower = text.lowercase(Locale.US)
        if (containsSensitiveLossOrNegative(lower)) return false
        return DELIVERY_CONFIRMED_MARKERS.any { it in lower }
    }

    fun evaluateReportCelebration(
        activeJourney: JourneyType,
        detectedJourney: JourneyType?,
        reportTitle: String,
        extractedText: String,
        flaggedFindings: String,
        mamaName: String,
        lang: AppLang,
        alreadyVerifiedPregnancy: Boolean,
        celebratedKeys: Set<String>
    ): MilestoneCelebrationEvent? {
        val combined = "$reportTitle\n$extractedText\n$flaggedFindings"
        if (containsSensitiveLossOrNegative(combined)) return null

        val isPregPositive = isPositivePregnancyReportText(combined) ||
            (detectedJourney == JourneyType.PREGNANT && !alreadyVerifiedPregnancy && isPositivePregnancyReportText(reportTitle + " " + extractedText))
        val isDeliveryConfirmed = isDeliveryConfirmedReportText(combined) ||
            detectedJourney == JourneyType.POSTPARTUM

        return when (activeJourney) {
            JourneyType.PREGNANT -> {
                if (isPregPositive && !alreadyVerifiedPregnancy) {
                    val key = "preg_verified_${activeJourney.code}"
                    if (key in celebratedKeys) return null
                    buildEvent(
                        key = key,
                        kind = CelebrationKind.PREGNANCY_REPORT_VERIFIED,
                        mamaName = mamaName,
                        lang = lang,
                        doctorVerified = true
                    )
                } else {
                    null
                }
            }
            JourneyType.POSTPARTUM -> {
                if (isDeliveryConfirmed) {
                    val key = "postpartum_welcome"
                    if (key in celebratedKeys) return null
                    buildEvent(
                        key = key,
                        kind = CelebrationKind.POSTPARTUM_WELCOME,
                        mamaName = mamaName,
                        lang = lang,
                        doctorVerified = true
                    )
                } else {
                    null
                }
            }
            JourneyType.CONCEIVE, JourneyType.IVF_IUI -> null
        }
    }

    fun buildTransitionCelebration(
        from: JourneyType,
        to: JourneyType,
        mamaName: String,
        babyNickname: String,
        lang: AppLang,
        doctorVerified: Boolean,
        celebratedKeys: Set<String> = emptySet()
    ): MilestoneCelebrationEvent? {
        val kind = when {
            from == JourneyType.IVF_IUI && to == JourneyType.PREGNANT -> CelebrationKind.IVF_POSITIVE
            from == JourneyType.CONCEIVE && to == JourneyType.PREGNANT -> CelebrationKind.CONCEIVE_TO_PREGNANT
            from == JourneyType.PREGNANT && to == JourneyType.POSTPARTUM -> CelebrationKind.BABY_ARRIVAL
            from == JourneyType.IVF_IUI && to == JourneyType.POSTPARTUM -> CelebrationKind.BABY_ARRIVAL
            else -> return null
        }
        val key = "${kind.code}_${if (doctorVerified) "doc" else "self"}"
        if (key in celebratedKeys) return null
        return buildEvent(
            key = key,
            kind = kind,
            mamaName = mamaName,
            babyNickname = babyNickname,
            lang = lang,
            doctorVerified = doctorVerified
        )
    }

    fun buildEvent(
        key: String,
        kind: CelebrationKind,
        mamaName: String,
        babyNickname: String = "",
        lang: AppLang,
        doctorVerified: Boolean
    ): MilestoneCelebrationEvent {
        val cleanMama = mamaName.trim().ifBlank { tr(lang, "Mama", "मम्मा", "Mama") }
        val cleanBaby = babyNickname.trim()
        val verifiedBadge = if (doctorVerified) {
            tr(lang, "Doctor Report Verified", "डॉक्टर रिपोर्ट से प्रमाणित")
        } else {
            tr(lang, "Self-Confirmed • Upload report anytime", "स्वयं कन्फर्म • रिपोर्ट बाद में अपलोड करें")
        }

        return when (kind) {
            CelebrationKind.CONCEIVE_TO_PREGNANT -> MilestoneCelebrationEvent(
                key = key,
                kind = kind,
                title = tr(lang, "Congratulations, $cleanMama!", "बधाई हो, $cleanMama!"),
                subtitle = tr(lang, "Your Pregnancy Journey Begins", "आपकी गर्भावस्था का शुभ सफर शुरू"),
                message = tr(
                    lang,
                    "Every prayer and wait led to this beautiful moment! Wishing you a peaceful, healthy, and joyful pregnancy. We'll walk every week beside you.",
                    "हर दुआ और इंतज़ार आज इस सबसे खूबसूरत पल में बदल गया! आपकी स्वस्थ और खुशहाल गर्भावस्था के लिए ढेरों शुभकामनाएं। हम हर सप्ताह आपके साथ हैं।",
                    "Aapki duaon aur intezaar ka sabse khoobsurat din aa gaya! Sukoon bhari, healthy aur khushhaal pregnancy ke liye dher saari badhai — hum har week aapke saath hain."
                ),
                badgeText = verifiedBadge,
                voiceWish = tr(
                    lang,
                    "Congratulations Mama! Welcome to your pregnancy journey. I am so happy to grow with you every week!",
                    "बधाई हो मम्मा! आपकी गर्भावस्था का सबसे सुंदर सफर शुरू हो गया है। अब मैं हर हफ्ते आपके साथ रहूँगी!",
                    "Badhai ho Mama! Aapki pregnancy ka sabse pyara safar shuru ho gaya hai. Ab main har week aapke saath rahungi!"
                ),
                whatsAppShareText = tr(
                    lang,
                    "Good News! We are joyfully expecting a little miracle! Thank you for all your blessings & love.",
                    "खुशखबरी! हमारे घर नन्ही खुशी आने वाली है! आप सबके आशीर्वाद और प्यार के लिए धन्यवाद।",
                    "Good News! Hamare ghar nanhi khushi aane wali hai! Aap sabke pyaar aur aashirvaad ke liye thank you!"
                ),
                doctorVerified = doctorVerified
            )

            CelebrationKind.IVF_POSITIVE -> MilestoneCelebrationEvent(
                key = key,
                kind = kind,
                title = tr(lang, "A Miracle Confirmed!", "आपकी मेहनत रंग लायी!"),
                subtitle = tr(lang, "IUI / IVF Positive Milestone", "IUI / IVF पॉजिटिव खुशखबरी"),
                message = tr(
                    lang,
                    "Every injection, scan, hope, and courageous step brought you to this shining day, $cleanMama! All your treatment records stay safely preserved as your pregnancy dashboard opens.",
                    "हर इंजेक्शन, हर स्कैन, हर उम्मीद और आपका हौसला आज रंग लाया, $cleanMama! आपके सभी ट्रीटमेंट रिकॉर्ड सुरक्षित रखकर प्रेग्नेंसी केयर शुरू कर दी गई है।",
                    "Har injection, har scan, har ummeed aur aapka hausla aaj rang laaya, $cleanMama! Saare treatment records safe rakhkar aapka Pregnancy Care shuru ho gaya hai."
                ),
                badgeText = verifiedBadge,
                voiceWish = tr(
                    lang,
                    "Congratulations Mama and Papa! All your hope and patience turned into the brightest miracle today!",
                    "ढेर सारी बधाई मम्मा और पापा! आपका धैर्य और उम्मीद आज सबसे खूबसूरत चमक बनकर आया है!",
                    "Dher saari badhai Mama aur Papa! Aapki ummeed aur sabar aaj sabse pyara tohfa bankar aaya hai!"
                ),
                whatsAppShareText = tr(
                    lang,
                    "With grateful hearts, we share our joyful news — our journey has been blessed with a positive pregnancy milestone!",
                    "सच्चे दिल से खुशखबरी साझा कर रहे हैं — हमारी मेहनत और दुआओं से आज पॉज़िटिव रिपोर्ट आई है!",
                    "Dil se good news share kar rahe hain — humari mehnat aur duaon se aaj positive news mili hai!"
                ),
                doctorVerified = doctorVerified
            )

            CelebrationKind.PREGNANCY_REPORT_VERIFIED -> MilestoneCelebrationEvent(
                key = key,
                kind = kind,
                title = tr(lang, "Officially Confirmed!", "रिपोर्ट से पक्की खुशखबरी!"),
                subtitle = tr(lang, "Verified by Doctor's Report", "डॉक्टर की रिपोर्ट से प्रमाणित"),
                message = tr(
                    lang,
                    "What a reassuring moment, $cleanMama! Your doctor's report officially confirms your pregnancy. Track weekly baby milestones with extra peace of mind.",
                    "कितना सुकून भरा पल है, $cleanMama! आपकी डॉक्टर रिपोर्ट ने भी इस खुशखबरी की पुष्टि कर दी है। अब और भरोसे के साथ हर हफ्ते शिशु की ग्रोथ देखें।",
                    "Kitna sukoon bhara pal hai, $cleanMama! Aapki doctor report ne bhi is khushkhabri ko pakka kar diya hai. Ab aur bharose ke saath har week baby growth track karein."
                ),
                badgeText = verifiedBadge,
                voiceWish = tr(
                    lang,
                    "Yay Mama! Doctor's report confirmed our happy news today. Take good care and smile!",
                    "वाह मम्मा! डॉक्टर की रिपोर्ट से भी आज हमारी खुशखबरी पक्की हो गई। अपना खूब ध्यान रखना!",
                    "Yay Mama! Doctor ki report se bhi aaj humari khushkhabri pakki ho gayi. Apna khoob dhyaan rakhna!"
                ),
                whatsAppShareText = tr(
                    lang,
                    "Doctor's report officially confirmed our happy pregnancy news! Keep sending your warm blessings.",
                    "डॉक्टर रिपोर्ट से हमारी खुशखबरी पक्की हो गई है! अपना आशीर्वाद बनाए रखें।",
                    "Doctor report se humari pregnancy khushkhabri pakki ho gayi hai! Apna aashirvaad banaye rakhein."
                ),
                doctorVerified = true
            )

            CelebrationKind.BABY_ARRIVAL -> MilestoneCelebrationEvent(
                key = key,
                kind = kind,
                title = tr(
                    lang,
                    if (cleanBaby.isNotBlank()) "Welcome, $cleanBaby!" else "Welcome Little One!",
                    if (cleanBaby.isNotBlank()) "स्वागत है, $cleanBaby!" else "नन्ही जान का स्वागत है!"
                ),
                subtitle = tr(lang, "Congratulations on Becoming a Mother!", "माँ बनने पर ढेर सारी बधाई!"),
                message = tr(
                    lang,
                    "Your sweetest chapter begins today, $cleanMama! Your Postpartum recovery care, newborn feeding & vaccine calendar are now ready—and your entire pregnancy history is safely saved.",
                    "आज से आपके जीवन का सबसे प्यारा अध्याय शुरू हो गया, $cleanMama! माँ की रिकवरी, फीडिंग लॉग और शिशु टीकाकरण कैलेंडर तैयार है — और आपका गर्भावस्था इतिहास सुरक्षित है।",
                    "Aaj se aapki zindagi ka sabse pyara safar shuru ho gaya, $cleanMama! Postpartum recovery, feeding logs aur baby vaccine calendar ready hain — pregnancy history safe hai."
                ),
                badgeText = verifiedBadge,
                voiceWish = tr(
                    lang,
                    "Welcome to the world, little angel! Congratulations Mama — you did wonderfully!",
                    "दुनिया में स्वागत है नन्हे फरिश्ते! बधाई हो मम्मा — आपने कमाल कर दिखाया!",
                    "Duniya mein swagat hai nanhe farishte! Badhai ho Mama — aapne kamaal kar dikhaya!"
                ),
                whatsAppShareText = tr(
                    lang,
                    "Our little bundle of joy has arrived! Both baby and Mama are starting this wonderful new chapter.",
                    "हमारे घर नन्हा फरिश्ता आ गया है! आप सबके आशीर्वाद के लिए हृदय से धन्यवाद।",
                    "Hamare ghar nanha farishta aa gaya hai! Aap sabke pyaar aur aashirvaad ke liye thank you!"
                ),
                doctorVerified = doctorVerified
            )

            CelebrationKind.POSTPARTUM_WELCOME -> MilestoneCelebrationEvent(
                key = key,
                kind = kind,
                title = tr(lang, "Welcome, Mama & Baby!", "आप और शिशु का दिल से स्वागत!"),
                subtitle = tr(lang, "Postpartum Recovery Verified", "डिलीवरी रिपोर्ट से प्रमाणित"),
                message = tr(
                    lang,
                    "So glad you're here, $cleanMama! Your delivery report is safely stored and your healing, feeding, sleep, and vaccine timeline are ready to support you.",
                    "आप और आपके नन्हे शिशु का स्वागत है, $cleanMama! आपकी डिलीवरी रिपोर्ट सुरक्षित सेव है और रिकवरी, फीडिंग व टीकाकरण गाइड तैयार है।",
                    "Aap aur aapke baby ka swagat hai, $cleanMama! Aapki delivery report safe hai aur recovery, feeding, sleep aur vaccine calendar ready hain."
                ),
                badgeText = verifiedBadge,
                voiceWish = tr(
                    lang,
                    "Welcome Mama and baby! Rest gently — I am right here to help with every feeding and milestone.",
                    "स्वागत है मम्मा और बेबी! आराम से रिकवरी करें — मैं हर फीडिंग और देखभाल में आपके साथ हूँ।",
                    "Welcome Mama aur baby! Aaram se recovery karein — main har feeding aur milestone mein saath hoon."
                ),
                whatsAppShareText = tr(
                    lang,
                    "We are blessed with our little one! Celebrating the start of our beautiful parenthood journey.",
                    "हमारे घर नन्ही मुस्कान आ गई है! आप सबके आशीर्वाद के लिए धन्यवाद।",
                    "Hamare ghar nanhi muskaan aa gayi hai! Aap sabke aashirvaad ke liye thank you!"
                ),
                doctorVerified = doctorVerified
            )
        }
    }
}
