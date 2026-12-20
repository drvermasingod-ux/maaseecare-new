package com.example.data.model

import com.example.core.AppLang
import com.example.core.tr
import java.util.Date

data class LastFeedSummary(
    val hasAnyFeed: Boolean,
    val lastSide: String,
    val recommendedNextSide: String,
    val lastMethod: String,
    val minutesSinceLastFeed: Int?,
    val timeAgoLabel: String,
    val todayFeedsCount: Int,
    val isLongGapAlert: Boolean
)

data class NewbornSafetySummary(
    val todayWetDiapers: Int,
    val todayStoolDiapers: Int,
    val needsHydrationCheck: Boolean,
    val latestTempF: Float?,
    val hasFeverOrRedFlag: Boolean,
    val latestJaundiceStatus: String,
    val latestCordStatus: String,
    val latestCheckDate: String
)

data class PostpartumRoadmapGuide(
    val phaseBadge: String,
    val headline: String,
    val keyPoints: List<String>,
    val warningReminder: String
)

data class PostpartumDietPlan(
    val phaseTitle: String,
    val morning: String,
    val breakfast: String,
    val lunch: String,
    val lactationSnack: String,
    val dinner: String,
    val ironCalciumTip: String
)

data class BabyMilestoneGroup(
    val groupId: String,
    val ageTitle: String,
    val tummyTimeTip: String,
    val milestones: List<Pair<String, String>>
)

data class WeaningFoodGuide(
    val isReadyAge: Boolean,
    val title: String,
    val safetyRules: String,
    val firstFoods: List<String>
)

data class GrowthDeltaSummary(
    val deltaKgText: String,
    val isGaining: Boolean,
    val latestHeadCircCm: String
)

data class WhoGrowthBandSummary(
    val ageMonths: Int,
    val weightP3Kg: Float,
    val weightMedianKg: Float,
    val weightP97Kg: Float,
    val lengthP3Cm: Float,
    val lengthP97Cm: Float,
    val currentWeightKg: Float?,
    val weightFractionInBand: Float,
    val bandStatusLabel: String,
    val isWithinHealthyBand: Boolean
)

data class DoctorVisitQuestion(
    val id: String,
    val question: String,
    val reasonTag: String
)

object PostpartumCatalog {

    fun computeLastFeedStatus(
        ppLogs: List<DailyLog>,
        todayIso: String = DateUtilsCompat.todayIso(),
        nowMillis: Long = System.currentTimeMillis(),
        lang: AppLang = AppLang.EN
    ): LastFeedSummary {
        val feeds = ppLogs
            .filter { it.logType == "FEEDING" }
            .sortedByDescending { "${it.dateStr} ${it.timeStr}" }
        val todayCount = feeds.count { it.dateStr == todayIso }
        val latest = feeds.firstOrNull()
        if (latest == null) {
            return LastFeedSummary(
                hasAnyFeed = false,
                lastSide = "",
                recommendedNextSide = tr(lang, "Left or Right", "बायाँ या दायाँ", "Left ya Right", "डावी किंवा उजवी", "বাম বা ডান", "இடது அல்லது வலது"),
                lastMethod = "",
                minutesSinceLastFeed = null,
                timeAgoLabel = tr(lang, "No feeds logged yet", "अभी कोई फीड दर्ज नहीं", "Abhi feed log nahi", "अजून फीड नोंद नाही", "এখনও ফিড নেই", "உணவுப் பதிவு இல்லை"),
                todayFeedsCount = 0,
                isLongGapAlert = false
            )
        }

        val combinedMeta = "${latest.title} ${latest.details} ${latest.metricValue}".lowercase()
        val lastSide = when {
            "left" in combinedMeta -> "Left"
            "right" in combinedMeta -> "Right"
            "both" in combinedMeta -> "Both"
            else -> ""
        }
        val nextSide = when (lastSide) {
            "Left" -> "Right"
            "Right" -> "Left"
            "Both" -> "Left / Right"
            else -> "Left"
        }

        val feedMillis = parseIsoAndTimeMillis(latest.dateStr, latest.timeStr)
        val diffMins = if (feedMillis != null && nowMillis >= feedMillis) {
            ((nowMillis - feedMillis) / 60_000L).toInt()
        } else null

        val agoText = when {
            diffMins == null -> "${DateUtilsCompat.formatDisplay(latest.dateStr)} ${latest.timeStr}".trim()
            diffMins < 60 -> tr(lang, "${diffMins}m ago", "${diffMins} मिनट पहले", "${diffMins}m pehle", "${diffMins} मिनिटांपूर्वी", "${diffMins} মি. আগে", "${diffMins} நிமிடம் முன்")
            else -> {
                val hrs = diffMins / 60
                val rem = diffMins % 60
                tr(lang, "${hrs}h ${rem}m ago", "${hrs} घंटे ${rem} मि पहले", "${hrs}h ${rem}m pehle", "${hrs} तास ${rem} मि आधी", "${hrs} ঘণ্টা ${rem} মি আগে", "${hrs}ம ${rem}நி முன்")
            }
        }

        return LastFeedSummary(
            hasAnyFeed = true,
            lastSide = lastSide,
            recommendedNextSide = nextSide,
            lastMethod = latest.title.ifBlank { "Feeding" },
            minutesSinceLastFeed = diffMins,
            timeAgoLabel = agoText,
            todayFeedsCount = todayCount,
            isLongGapAlert = diffMins != null && diffMins >= 240 // 4+ hours gap gentle alert
        )
    }

    fun computeNewbornSafetyStatus(
        daysSinceDelivery: Int,
        ppLogs: List<DailyLog>,
        todayIso: String = DateUtilsCompat.todayIso()
    ): NewbornSafetySummary {
        val todayDiapers = ppLogs.filter { it.logType == "DIAPER" && it.dateStr == todayIso }
        val wetCount = todayDiapers.count {
            val txt = "${it.title} ${it.details} ${it.metricValue}".lowercase()
            "wet" in txt || "both" in txt || "urine" in txt || "गीला" in txt || "मिक्स" in txt
        }
        val stoolCount = todayDiapers.count {
            val txt = "${it.title} ${it.details} ${it.metricValue}".lowercase()
            "stool" in txt || "poop" in txt || "both" in txt || "पॉटी" in txt || "मिक्स" in txt
        }

        // Day 5+ newborns normally have 6+ wet diapers/day; flag gently only if user logged some diapers or check explicitly
        val needsHydration = daysSinceDelivery in 5..30 && todayDiapers.isNotEmpty() && wetCount < 6

        val watchLogs = ppLogs
            .filter { it.logType == "NEWBORN_WATCH" }
            .sortedByDescending { "${it.dateStr} ${it.timeStr}" }
        val latestWatch = watchLogs.firstOrNull()
        val tempF = latestWatch?.metricValue?.let {
            Regex("([0-9]+\\.?[0-9]*)").find(it)?.groupValues?.getOrNull(1)?.toFloatOrNull()
        }
        val redFlag = (tempF != null && (tempF >= 100.4f || tempF < 96.8f)) ||
            (latestWatch?.mood?.contains("Alert", ignoreCase = true) == true) ||
            (latestWatch?.details?.contains("Lethargic", ignoreCase = true) == true) ||
            (latestWatch?.details?.contains("Redness", ignoreCase = true) == true)

        return NewbornSafetySummary(
            todayWetDiapers = wetCount,
            todayStoolDiapers = stoolCount,
            needsHydrationCheck = needsHydration,
            latestTempF = tempF,
            hasFeverOrRedFlag = redFlag,
            latestJaundiceStatus = latestWatch?.title.orEmpty(),
            latestCordStatus = latestWatch?.details.orEmpty(),
            latestCheckDate = latestWatch?.dateStr.orEmpty()
        )
    }

    fun computeGrowthComparison(
        birthWeightKg: String,
        currentWeightKg: String,
        ppLogs: List<DailyLog>
    ): GrowthDeltaSummary {
        val birth = birthWeightKg.toFloatOrNull()
        val current = currentWeightKg.toFloatOrNull()
        val deltaText = if (birth != null && current != null && birth > 0f) {
            val diffGrams = ((current - birth) * 1000f).toInt()
            if (diffGrams >= 0) "+${diffGrams}g from birth" else "${diffGrams}g from birth"
        } else {
            "—"
        }
        val latestHead = ppLogs
            .filter { it.logType == "GROWTH" }
            .sortedByDescending { "${it.dateStr} ${it.timeStr}" }
            .firstNotNullOfOrNull { log ->
                Regex("HC\\s*([0-9]+\\.?[0-9]*)\\s*cm", RegexOption.IGNORE_CASE)
                    .find("${log.metricValue} ${log.details}")
                    ?.groupValues?.getOrNull(1)
            }.orEmpty()
        return GrowthDeltaSummary(
            deltaKgText = deltaText,
            isGaining = (current ?: 0f) >= (birth ?: 0f),
            latestHeadCircCm = latestHead
        )
    }

    fun getDeliveryRecoveryRoadmap(
        deliveryType: String,
        daysSinceDelivery: Int,
        lang: AppLang
    ): PostpartumRoadmapGuide {
        val isCSection = deliveryType.contains("C-section", ignoreCase = true) ||
            deliveryType.contains("Cesarean", ignoreCase = true)
        val week = (daysSinceDelivery / 7) + 1

        return if (isCSection) {
            when {
                daysSinceDelivery <= 14 -> PostpartumRoadmapGuide(
                    phaseBadge = tr(lang, "C-Section • Week $week (Days 1–14 Healing)", "सी-सेक्शन • सप्ताह $week (शुरुआती रिकवरी)", "C-Section • Week $week (Days 1-14)", "सी-सेक्शन • आठवडा $week", "সি-সেকশন • সপ্তাহ $week", "சி-செக்ஷன் • வாரம் $week"),
                    headline = tr(lang, "Protect Incision & Gentle Mobility", "टांकों की सुरक्षा और हल्की चहलकदमी", "Stitches Care & Light Walk", "टाक्यांची काळजी आणि हलकी हालचाल", "সেলাইয়ের যত্ন ও হালকা হাঁটা", "தையல் பராமரிப்பு & மெதுவான நடை"),
                    keyPoints = listOf(
                        tr(lang, "Keep incision clean & pat completely dry after bath; wear loose breathable cotton clothes.", "टांकों को सूखा और साफ रखें; ढीले सूती कपड़े पहनें।", "Stitches sukha aur saaf rakhein; dheele cotton kapde pehnein."),
                        tr(lang, "Do NOT lift anything heavier than your baby; support incision with a pillow when coughing or feeding.", "बेबी से भारी सामान न उठाएं; खांसते या दूध पिलाते समय पेट पर तकिया लगाएं।", "Baby se bhari saman na uthayein; khansne par pillow support lein."),
                        tr(lang, "Take short 5-minute indoor walks to prevent blood clots and relieve gas; keep stool soft with warm water & fiber.", "गैस और क्लॉटिंग से बचने के लिए 5 मिनट घर में टहलें और गुनगुना पानी पिएं।", "5-min indoor walk aur gunguna paani gas se bachayega.")
                    ),
                    warningReminder = tr(lang, "Call doctor immediately for incision pus/redness, fever >100.4°F, leg swelling, or heavy soaking bleeding.", "टांकों से मवाद/लालिमा, तेज बुखार, पैर में सूजन या तेज ब्लीडिंग पर तुरंत डॉक्टर को दिखाएं।")
                )
                daysSinceDelivery <= 42 -> PostpartumRoadmapGuide(
                    phaseBadge = tr(lang, "C-Section • Week $week (Core Rebuilding)", "सी-सेक्शन • सप्ताह $week (ताकत वापसी)", "C-Section • Week $week (Weeks 3-6)", "सी-सेक्शन • आठवडा $week", "সি-সেকশন • সপ্তাহ $week", "சி-செக்ஷன் • வாரம் $week"),
                    headline = tr(lang, "Steady Strength & Posture Care", "धीरे-धीरे ताकत और कमर का सहारा", "Dheere-Dheere Strength Recovery", "हळूहळू ताकद वाढवणे", "ধীরে ধীরে শক্তি ফিরে পাওয়া", "மெதுவாக வலிமை பெறுதல்"),
                    keyPoints = listOf(
                        tr(lang, "Continue Iron, Calcium, and protein-rich meals for tissue repair & breastmilk energy.", "घाव भरने और दूध बढ़ाने के लिए आयरन, कैल्शियम और प्रोटीन युक्त भोजन जारी रखें।", "Iron, Calcium aur protein khana jari rakhein."),
                        tr(lang, "Use feeding pillow for back support; begin gentle breathing & walking only as cleared by doctor.", "फीडिंग के समय कमर के पीछे तकिया लगाएं; डॉक्टर की सलाह के बाद ही व्यायाम बढ़ाएं।", "Feeding pillow lagayein; doctor approval ke baad exercise karein."),
                        tr(lang, "Book 6-week postnatal checkup for scar check, hemoglobin, thyroid, and birth spacing advice.", "6 सप्ताह पर टांकों, हीमोग्लोबिन और थायरॉइड जांच के लिए डॉक्टर विज़िट प्लान करें।", "6-week postnatal checkup aur Hb/Thyroid test plan karein.")
                    ),
                    warningReminder = tr(lang, "Wait for OB/GYN 6-week clearance before abdominal crunches, heavy work, or driving.", "6 सप्ताह के डॉक्टर चेकअप से पहले भारी काम या पेट की एक्सरसाइज न करें।")
                )
                else -> PostpartumRoadmapGuide(
                    phaseBadge = tr(lang, "C-Section • Month ${(daysSinceDelivery / 30).coerceAtLeast(2)} Recovery", "सी-सेक्शन • माह ${(daysSinceDelivery / 30).coerceAtLeast(2)}", "C-Section • Month ${(daysSinceDelivery / 30).coerceAtLeast(2)}", "सी-सेक्शन • महिना ${(daysSinceDelivery / 30).coerceAtLeast(2)}", "সি-সেকশন • মাস ${(daysSinceDelivery / 30).coerceAtLeast(2)}", "சி-செக்ஷன் • மாதம் ${(daysSinceDelivery / 30).coerceAtLeast(2)}"),
                    headline = tr(lang, "Long-Term Core, Pelvic & Anemia Watch", "कोर मजबूती और आयरन स्तर की देखभाल", "Core Recovery & Iron Care", "दीर्घकालीन आरोग्य काळजी", "দীর্ঘমেয়াদী সুস্থতা ও আয়রন যত্ন", "நீண்டகால உடல் நலன்"),
                    keyPoints = listOf(
                        tr(lang, "Gradually strengthen pelvic floor & core after doctor OK; avoid sudden back strain.", "डॉक्टर की अनुमति के बाद हल्की कोर/पेल्विक एक्सरसाइज शुरू करें।", "Doctor OK ke baad halka pelvic/core exercise shuru karein."),
                        tr(lang, "Notice mood dips, hair fall, or fatigue — check Vitamin D, B12, Thyroid & Hemoglobin.", "ज्यादा थकान या बाल झड़ने पर विटामिन D, B12 और हीमोग्लोबिन जांच करवाएं।", "Thakan ya hair fall par Vit-D, B12 aur Hb check karwayein.")
                    ),
                    warningReminder = tr(lang, "Discuss recommended birth-spacing (usually 18–24 months post C-section) with your OB/GYN.", "अगली योजना से पहले कम से कम 18–24 माह के अंतर के बारे में डॉक्टर से सलाह लें।")
                )
            }
        } else {
            when {
                daysSinceDelivery <= 14 -> PostpartumRoadmapGuide(
                    phaseBadge = tr(lang, "$deliveryType • Week $week (Days 1–14 Healing)", "$deliveryType • सप्ताह $week (शुरुआती आराम)", "$deliveryType • Week $week (Days 1-14)", "$deliveryType • आठवडा $week", "$deliveryType • সপ্তাহ $week", "$deliveryType • வாரம் $week"),
                    headline = tr(lang, "Perineal Care, Sitz Bath & Lochia Watch", "टांकों की सिंकाई और ब्लीडिंग अवलोकन", "Sitz Bath & Bleeding Watch", "शेकोटी (Sitz Bath) आणि रक्तस्राव काळजी", "সিৎজ বাথ ও রক্তপাত পর্যবেক্ষণ", "சிட்ஸ் பாத் & உதிரப்போக்கு கவனிப்பு"),
                    keyPoints = listOf(
                        tr(lang, "Take warm water sitz bath (clean tub) 10–15 mins if advised by doctor for perineal comfort.", "डॉक्टर की सलाह पर गुनगुने पानी से सिंकाई (Sitz bath) और साफ पैड हर 3–4 घंटे में बदलें।", "Gungune paani se sitz bath aur pad har 3-4 ghante badlein."),
                        tr(lang, "Lochia bleeding turns from bright red -> pink/brown -> creamy yellow over weeks; never use tampons.", "ब्लीडिंग धीरे-धीरे लाल से गुलाबी/भूरे रंग में हल्की होती है; केवल पैड का उपयोग करें।", "Bleeding dheere-dheere kam hoti hai; sirf sanitary pads use karein."),
                        tr(lang, "Drink warm fluids & eat soft fiber to avoid constipation strain on stitches.", "कब्ज़ से बचने के लिए फाइबर युक्त भोजन और भरपूर गुनगुना पानी लें।", "Kabz se bachne ke liye fiber aur gunguna paani lein.")
                    ),
                    warningReminder = tr(lang, "Seek urgent care if soaking >1 pad/hour, golf-ball clots, foul-smelling discharge, or fever.", "1 घंटे में 1 पैड पूरा भीगने, बड़े थक्के, बदबूदार स्राव या बुखार पर तुरंत अस्पताल जाएं।")
                )
                else -> PostpartumRoadmapGuide(
                    phaseBadge = tr(lang, "$deliveryType • Week $week Recovery", "$deliveryType • सप्ताह $week रिकवरी", "$deliveryType • Week $week", "$deliveryType • आठवडा $week", "$deliveryType • সপ্তাহ $week", "$deliveryType • வாரம் $week"),
                    headline = tr(lang, "Pelvic Floor, Stamina & 6-Week Review", "पेल्विक मजबूती और 6-सप्ताह डॉक्टर जांच", "Pelvic Care & 6-Week Checkup", "पेल्विक काळजी व ६-आठवड्यांची तपासणी", "পেলভিক যত্ন ও ৬-সপ্তাহের চেকআপ", "இடுப்புத் தசை வலுப்படுத்துதல்"),
                    keyPoints = listOf(
                        tr(lang, "Begin gentle Kegel pelvic floor squeezes once pain-free and cleared by your OB/GYN.", "दर्द कम होने व डॉक्टर की सलाह के बाद हल्के Kegel व्यायाम शुरू कर सकती हैं।", "Doctor OK ke baad halke Kegel exercise shuru karein."),
                        tr(lang, "Prioritize afternoon naps while baby sleeps; accept family help for household chores.", "जब शिशु सोए तब आप भी झपकी लें और घर के कामों में परिवार की मदद लें।", "Baby ke sote samay aaram karein aur ghar mein madad lein.")
                    ),
                    warningReminder = tr(lang, "Schedule your 6-week postnatal checkup even if you feel fine.", "स्वस्थ महसूस करने पर भी 6 सप्ताह की पोस्टनेटल जांच जरूर करवाएं।")
                )
            }
        }
    }

    fun getPostpartumJaapaDietPlan(
        deliveryType: String,
        daysSinceDelivery: Int,
        lang: AppLang
    ): PostpartumDietPlan {
        val isCSection = deliveryType.contains("C-section", ignoreCase = true)
        return when {
            daysSinceDelivery <= 7 -> PostpartumDietPlan(
                phaseTitle = tr(lang, "Days 1–7: Warm & Light Healing Diet", "दिन 1–7: हल्का व सुपाच्य गर्माहट वाला आहार", "Days 1-7: Light & Warm Healing Diet", "दिवस १–७: हलका गरम आहार", "দিন ১–৭: হালকা ও গরম খাবার", "நாள் 1–7: எளிய சூடான உணவு"),
                morning = tr(lang, "Warm ajwain/jeera infused water (plain warm water if C-section gas)", "गुनगुना अजवाइन या जीरा पानी (सी-सेक्शन में हल्का गुनगुना पानी)", "Gunguna ajwain/jeera water", "ओवा / जिऱ्याचे कोमट पाणी", "হালকা গরম জোয়ান বা জিরার জল", "சீரகம் / ஓமம் சுடுதண்ணீர்"),
                breakfast = tr(lang, "Soft sweet/savory suji or wheat dalia + soaked almonds", "नरम गेहूं दलिया या सूजी उपमा + भीगे बादाम", "Naram dalia ya suji + bheege badam", "मऊ लापशी / उपमा + भिजवलेले बदाम", "নরম ডালিয়া বা সুজি + ভেজানো বাদাম", "மென்மையான கோதுமை கஞ்சி + பாதாம்"),
                lunch = tr(lang, "Thin moong dal khichdi with 1 tsp ghee & cookedbottle-gourd (lauki)", "पतली मूंग दाल खिचड़ी 1 चम्मच घी के साथ और लौकी की सब्जी", "Patli moong dal khichdi + ghee + lauki", "पातळ मूग डाळीची खिचडी + तूप + दुधी भोपळा", "পাতলা মুগ ডালের খিচুড়ি, ঘি ও লাউ", "பாசிப்பருப்பு கிச்சடி + நெய் + சுரைக்காய்"),
                lactationSnack = tr(lang, "Warm milk with pinch of turmeric + fennel (saunf) water", "हल्दी वाला गुनगुना दूध + सौंफ पानी (दूध बढ़ाने में सहायक)", "Haldi doodh + saunf paani", "हळदीचे दूध + बडीशेपचे पाणी", "হলুদ দুধ ও মৌরি জল", "மஞ்சள் பால் & சோம்பு தண்ணீர்"),
                dinner = tr(lang, if (isCSection) "Warm veg soup / soft dalia (avoid gassy pulses early post-C-section)" else "Soft phulka, masoor/moong dal & jeera soup", "रात में हल्का दलिया या मूंग दाल सूप (गैस बनने वाली चीज़ों से बचें)", "Raat mein halka dalia ya moong dal soup", "रात्री हलकी खिचडी किंवा सूप", "রাতে হালকা স্যুপ বা ডালিয়া", "இரவில் மென்மையான சூப் / கஞ்சி"),
                ironCalciumTip = tr(lang, "Never swallow Iron and Calcium tablets together — keep a 2+ hour gap (take Iron with lemon/orange Vitamin C).", "आयरन और कैल्शियम की गोली एक साथ न लें — कम से कम 2 घंटे का अंतर रखें।", "Iron aur Calcium goli saath na lein — 2 ghante ka gap rakhein.")
            )
            daysSinceDelivery <= 21 -> PostpartumDietPlan(
                phaseTitle = tr(lang, "Weeks 2–3: Lactation & Strength (Jaapa)", "सप्ताह 2–3: दूध बढ़ाने व ताकत वाला जापा आहार", "Weeks 2-3: Lactation & Jaapa Care", "आठवडा २–३: दूध वाढवणारा व पौष्टिक आहार", "সপ্তাহ ২–৩: স্তন্যদুগ্ধ ও শক্তির খাবার", "வாரம் 2–3: தாய்ப்பால் & சத்து உணவு"),
                morning = tr(lang, "Warm methi-fennel soaked water + 2 dates & 4 soaked almonds", "गुनगुना मेथी-सौंफ पानी + 2 खजूर और 4 भीगे बादाम", "Methi-saunf water + khajoor + badam", "मेथी-बडीशेप पाणी + खजूर + बदाम", "মেথি-মৌরি জল + খেজুর ও বাদাম", "வெந்தயம்-சோம்பு நீர் + பேரீச்சை + பாதாம்"),
                breakfast = tr(lang, "Oats / Ragi porridge or moong chilla + paneer/curd (at room temp)", "रागी/ओट्स दलिया या मूंग दाल चीला + पनीर", "Ragi/Oats dalia ya moong chilla + paneer", "नाचणी सत्व किंवा मूग डाळ धिरडे + पनीर", "রাগি/ওটস বা মুগ চিলা + পনির", "ராகி கஞ்சி அல்லது பாசிப்பருப்பு தோசை"),
                lunch = tr(lang, "2 rotis, palak/masoor dal, garlic-cumin tadka, curd & seasonal sabzi", "2 रोटी, लहसुन-जीरा तड़का पालक/मसूर दाल और हरी सब्जी", "2 roti, lehsun-jeera dal aur hari sabzi", "२ पोळ्या, लसूण-जिऱ्याची डाळ व पालेभाजी", "২টো রুটি, রসুন-জিরা ডাল ও শাকসবজি", "2 சப்பாத்தி, பூண்டு-சீரக பருப்பு & கீரை"),
                lactationSnack = tr(lang, "1 small Gond/Methi/Sesame laddu + warm milk or roasted makhana", "1 छोटा गोंद/मेथी/तिल लड्डू + गुनगुना दूध या भुने मखाने", "1 chhota gond/methi laddu + doodh / makhana", "१ डिंक/मेथी लाडू + दूध किंवा मखाणा", "১টি গঁদ/মেথি লাড্ডু + গরম দুধ বা মাখানা", "சிறு வெந்தய/பாதாம் உருண்டை + பால்"),
                dinner = tr(lang, "Warm khichdi or dal-roti + warm water 30 mins after meal", "गर्म खिचड़ी या दाल-रोटी और पर्याप्त पानी", "Garam khichdi ya dal-roti", "गरम खिचडी किंवा डाळ-भाकरी", "গরম খিচুড়ি বা ডাল-রুটি", "சூடான கிச்சடி அல்லது பருப்பு-சப்பாத்தி"),
                ironCalciumTip = tr(lang, "Drink 1 glass water every time you breastfeed (aim 10–12 glasses/day).", "हर बार फीडिंग करवाने पर 1 गिलास पानी जरूर पिएं (दिन में 10–12 गिलास)।", "Har feed ke waqt 1 glass paani zaroor piyein.")
            )
            else -> PostpartumDietPlan(
                phaseTitle = tr(lang, "Week 4+: Complete Maternal Nutrition & Bone Health", "सप्ताह 4+: संपूर्ण मातृ पोषण और हड्डियों की मजबूती", "Week 4+: Full Nutrition & Bone Care", "आठवडा ४+: संपूर्ण पोषण व हाडांची काळजी", "সপ্তাহ ৪+: সম্পূর্ণ পুষ্টি ও হাড়ের যত্ন", "வாரம் 4+: முழு சத்து & எலும்பு ஆரோக்கியம்"),
                morning = tr(lang, "Warm water + soaked walnuts/almonds + 15-min morning sun", "गुनगुना पानी + भीगे अखरोट/बादाम + सुबह की 15 मिनट धूप", "Warm water + badam/akhrot + dhoop", "कोमट पाणी + अक्रोड/बदाम + कोवळे ऊन", "গরম জল + আখরোট/বাদাম + সকালের রোদ", "சுடுதண்ணீர் + வால்நட்/பாதாம் + காலை வெயில்"),
                breakfast = tr(lang, "2 stuffed paneer/methi parathas (less oil) OR eggs/besan chilla + fruit", "पनीर/मेथी पराठा या बेसन चीला/अंडा + ताजा फल", "Paneer/methi paratha ya besan chilla + fruit", "मेथी/पनीर पराठा किंवा अंडी/बेसन पोळी + फळ", "মেথি/পনির পরোটা বা বেসন চিলা/ডিম + ফল", "பன்னீர்/வெந்தய சப்பாத்தி அல்லது முட்டை + பழம்"),
                lunch = tr(lang, "Roti/brown rice, rajma/chole/fish/chicken/tofu, green salad & buttermilk", "रोटी/चावल, दाल/राजमा/अंडा/मछली, सलाद और ताजा छाछ", "Roti/rice, dal/rajma/protein, salad aur chaach", "पोळी/भात, डाळ/कडधान्य, कोशिंबीर व ताक", "রুটি/ভাত, ডাল/মাছ/ডিম, স্যালাড ও ঘোল", "சாதம்/சப்பாத்தி, பருப்பு/புரதம், சாலட் & மோர்"),
                lactationSnack = tr(lang, "Sprouts chaat, roasted chana, sesame-jaggery chikki, or fruit smoothie", "अंकुरित चाट, भुना चना, तिल-गुड़ चिक्की या मखाना", "Sprouts, bhuna chana ya til-gud chikki", "मोड आलेली कडधान्ये किंवा तीळ-गूळ चिक्की", "অঙ্কুরিত ছোলা, ভাজা ছোলা বা তিল-গুড়", "முளைகட்டிய பயறு, பொட்டுக்கடலை அல்லது எள்ளு உருண்டை"),
                dinner = tr(lang, "Light balanced meal 2 hours before sleep + warm milk/turmeric", "सोने से 2 घंटे पहले हल्का संतुलित डिनर + गुनगुना दूध", "Sone se 2 hr pehle halka dinner + doodh", "झोपण्यापूर्वी २ तास आधी हलके जेवण", "ঘুমানোর ২ ঘণ্টা আগে হালকা রাতের খাবার", "தூங்குவதற்கு 2 மணி முன் எளிய இரவு உணவு"),
                ironCalciumTip = tr(lang, "Balance high-calorie ghee/laddus now with protein, greens, and gentle walks to support healthy energy.", "अब भारी घी/लड्डू कम करके प्रोटीन, हरी सब्जी और हल्की सैर बढ़ाएं।", "Ab protein, hari sabzi aur walk par dhyan dein.")
            )
        }
    }

    fun getPostpartumMotherChecklistItems(
        deliveryType: String,
        lang: AppLang
    ): List<Pair<String, String>> {
        val isCSection = deliveryType.contains("C-section", ignoreCase = true)
        return listOf(
            "iron" to tr(lang, "Iron & Folic Acid tablet (with Vit-C, gap from Calcium)", "आयरन की गोली ली (कैल्शियम से अलग समय पर)", "Iron goli li (Calcium se gap)", "लोह गोळी घेतली", "আয়রন ট্যাবলেট খাওয়া হয়েছে", "இரும்புச்சத்து மாத்திரை"),
            "calcium" to tr(lang, "Calcium + Vitamin D3 tablet", "कैल्शियम व विटामिन D3 गोली ली", "Calcium + Vit D3 goli li", "कॅल्शियम व व्हिटॅमिन D3", "ক্যালসিয়াম ও ভিটামিন D3", "கால்சியம் + வைட்டமின் D3"),
            "sunlight" to tr(lang, "15-min Morning Sunlight (Maa & Baby Vitamin D)", "15 मिनट सुबह की हल्की धूप (माँ व शिशु)", "15-min subah ki dhoop", "१५ मिनिटे कोवळे ऊन", "১৫ মিনিট সকালের রোদ", "15 நிமிடம் காலை வெயில்"),
            "wound" to if (isCSection) {
                tr(lang, "C-Section incision checked: clean, dry, no redness", "सी-सेक्शन टांके साफ और सूखे हैं", "Stitches saaf aur sukhe hain", "टाके स्वच्छ व कोरडे आहेत", "সেলাই পরিষ্কার ও শুকনো", "தையல் சுத்தமாக & உலர்வாக உள்ளது")
            } else {
                tr(lang, "Perineal hygiene / Sitz bath & pad changed timely", "सफाई, सिंकाई और समय पर पैड बदला", "Sitz bath / safai aur pad change", "स्वच्छता व पॅड बदलणे", "পরিচ্ছন্নতা ও সিৎজ বাথ", "சுத்தம் & சிட்ஸ் பாத்")
            },
            "fluids" to tr(lang, "10+ glasses warm water / lactation fluids", "10+ गिलास गुनगुना पानी व तरल पदार्थ", "10+ glass paani / liquid", "१०+ ग्लास पाणी", "১০+ গ্লাস জল ও পানীয়", "10+ டம்ளர் தண்ணீர்"),
            "rest" to tr(lang, "At least one daytime nap / 10-min breathing & gentle walk", "दिन में आराम व 10 मिनट हल्की सैर / सांस अभ्यास", "Din mein aaram aur halka walk", "दुपारची झोप व हलके चालणे", "দিনের বিশ্রাম ও হালকা হাঁটা", "பகல் ஓய்வு & மெதுவான நடை")
        )
    }

    fun getBabyMilestonesForAge(
        babyDays: Int,
        lang: AppLang
    ): BabyMilestoneGroup {
        return when {
            babyDays <= 35 -> BabyMilestoneGroup(
                groupId = "m0_1",
                ageTitle = tr(lang, "0–1 Month Milestones & Sensory Care", "0–1 माह विकास और देखभाल", "0-1 Month Milestones", "०–१ महिना वाढ व टप्पे", "০–১ মাস শিশুর বিকাশ", "0–1 மாதம் வளர்ச்சி படிகள்"),
                tummyTimeTip = tr(lang, "2–3 minutes of chest-to-chest tummy time daily while awake & calm.", "जागते समय माँ/पिता के सीने पर 2–3 मिनट पेट के बल लेटाना (Tummy Time)।"),
                milestones = listOf(
                    "focus" to tr(lang, "Focuses briefly on faces 8–12 inches away", "8–12 इंच दूर चेहरे पर थोड़ी देर ध्यान लगाना"),
                    "sound" to tr(lang, "Turns or quiets to familiar mother/father voice", "माँ/पिता की आवाज़ सुनकर प्रतिक्रिया देना"),
                    "reflex" to tr(lang, "Rooting/sucking reflex strong & moves arms/legs evenly", "दोनों हाथ-पैर बराबर हिलाना और अच्छा चूसना")
                )
            )
            babyDays <= 75 -> BabyMilestoneGroup(
                groupId = "m1_2",
                ageTitle = tr(lang, "1–2.5 Months Milestones", "1–2.5 माह विकास चरण", "1-2.5 Months Milestones", "१–२.५ महिने टप्पे", "১–২.৫ মাস শিশুর বিকাশ", "1–2.5 மாதம் வளர்ச்சி"),
                tummyTimeTip = tr(lang, "5 mins tummy time on firm mat twice daily to strengthen neck muscles.", "गर्दन मजबूत करने के लिए रोज़ 2 बार 5 मिनट टमी टाइम दें।"),
                milestones = listOf(
                    "smile" to tr(lang, "First real social smile when you talk or smile", "बात करने या मुस्कुराने पर वापस मुस्कुराना"),
                    "coo" to tr(lang, "Starts soft cooing ('ooo', 'aaa') sounds", "हल्की 'ऊ-आ' जैसी प्यारी आवाज़ें निकालना"),
                    "head45" to tr(lang, "Lifts head briefly (~45°) during tummy time", "पेट के बल लेटने पर थोड़ा सिर ऊपर उठाना")
                )
            )
            babyDays <= 135 -> BabyMilestoneGroup(
                groupId = "m3_4",
                ageTitle = tr(lang, "3–4.5 Months Milestones", "3–4.5 माह विकास चरण", "3-4.5 Months Milestones", "३–४.५ महिने टप्पे", "৩–৪.५ মাস শিশুর বিকাশ", "3–4.5 மாதம் வளர்ச்சி"),
                tummyTimeTip = tr(lang, "10–15 mins supervised tummy time with colorful rattle in front.", "रंगीन खिलौना दिखाकर 10–15 मिनट टमी टाइम कराएं।"),
                milestones = listOf(
                    "head_steady" to tr(lang, "Holds head steady when held upright", "गोद में सीधा लेने पर गर्दन संभालना"),
                    "grasp" to tr(lang, "Brings hands to mouth & reaches for dangling toys", "हाथ मुंह में ले जाना और खिलौना पकड़ने की कोशिश"),
                    "laugh" to tr(lang, "Laughs out loud & rolls tummy-to-back attempts", "खिलखिलाकर हंसना और करवट लेने की कोशिश")
                )
            )
            babyDays <= 195 -> BabyMilestoneGroup(
                groupId = "m5_6",
                ageTitle = tr(lang, "5–6 Months & Sitting Readiness", "5–6 माह विकास चरण", "5-6 Months Milestones", "५–६ महिने टप्पे", "৫–৬ মাস শিশুর বিকাশ", "5–6 மாதம் வளர்ச்சி"),
                tummyTimeTip = tr(lang, "Practice supported floor sitting with pillows around & rolling games.", "तकिये के सहारे बैठने का अभ्यास और करवट खेल।"),
                milestones = listOf(
                    "roll" to tr(lang, "Rolls both ways & pushes chest up on straight arms", "दोनों तरफ पलटना और हाथों के सहारे उठना"),
                    "sit_support" to tr(lang, "Sits with light support & passes toy hand-to-hand", "सहारे से बैठना और एक हाथ से दूसरे हाथ में खिलौना लेना"),
                    "solids_ready" to tr(lang, "Head steady & curious about family food (6-month readiness)", "गर्दन पूरी तरह संभालना और खाने में रुचि दिखाना")
                )
            )
            babyDays <= 285 -> BabyMilestoneGroup(
                groupId = "m7_9",
                ageTitle = tr(lang, "7–9 Months Milestones", "7–9 माह विकास चरण", "7-9 Months Milestones", "७–९ महिने टप्पे", "৭–৯ মাস শিশুর বিকাশ", "7–9 மாதம் வளர்ச்சி"),
                tummyTimeTip = tr(lang, "Floor play with cushion obstacles to encourage crawling & reaching.", "घुटनों के बल चलने के लिए सुरक्षित फर्श पर खेल।"),
                milestones = listOf(
                    "sit_solo" to tr(lang, "Sits independently without support", "बिना सहारे के खुद बैठना"),
                    "babble" to tr(lang, "Babbles 'ma-ma', 'ba-ba' & responds to own name", "'मा-मा', 'बा-बा' बोलना और अपने नाम पर मुड़ना"),
                    "crawl" to tr(lang, "Scoots, crawls, or pulls up holding furniture", "रेंगना / घुटनों चलना या सहारे से खड़ा होना")
                )
            )
            else -> BabyMilestoneGroup(
                groupId = "m10_plus",
                ageTitle = tr(lang, "10–24 Months Walking & Words", "10–24 माह चलना और शब्द", "10-24 Months Milestones", "१०–२४ महिने टप्पे", "১০–২৪ মাস শিশুর বিকাশ", "10–24 மாதம் வளர்ச்சி"),
                tummyTimeTip = tr(lang, "Daily barefoot safe indoor walking, stacking cups & picture book reading.", "घर के अंदर सुरक्षित चलना, ब्लॉक खेल और चित्र वाली किताब पढ़ना।"),
                milestones = listOf(
                    "pincer" to tr(lang, "Pincer grasp (thumb + finger) to self-feed soft pieces", "उंगली-अंगूठे से छोटा निवाला उठाकर खाना"),
                    "stand_walk" to tr(lang, "Stands holding on / takes first independent steps", "सहारे से खड़ा होना या पहले कदम चलना"),
                    "words" to tr(lang, "Waves bye-bye, points & speaks 1–3 meaningful words", "बाय-बाय करना और 1–3 सार्थक शब्द बोलना")
                )
            )
        }
    }

    fun getWeaningGuide(
        babyMonths: Int,
        lang: AppLang
    ): WeaningFoodGuide {
        val ready = babyMonths >= 6
        return WeaningFoodGuide(
            isReadyAge = ready,
            title = if (ready) {
                tr(lang, "6+ Months First Foods & Allergy Watch (Unlocked!)", "6+ माह पहला ठोस आहार (अन्नप्राशन) व एलर्जी जाँच", "6+ Months First Foods Guide", "६+ महिने पहिला घन आहार", "৬+ মাস প্রথম খাবার গাইড", "6+ மாதம் முதல் திட உணவு")
            } else {
                tr(lang, "6-Month First Foods Preview (Exclusive Milk Until 6 Months)", "6 माह आहार झलक (6 माह तक केवल माँ का दूध/फॉर्मूला)", "6m+ Weaning Preview", "६ महिन्यांपर्यंत फक्त दूध", "৬ মাস পর্যন্ত শুধু দুধ", "6 மாதம் வரை பால் மட்டும்")
            },
            safetyRules = tr(
                lang,
                "Pediatrician Rule: NO honey, NO added salt, NO added sugar/jaggery under 1 year; mash well (no whole nuts/grapes) & introduce 1 new food for 3 days.",
                "बाल रोग नियम: 1 साल से छोटे शिशु को शहद, नमक या चीनी बिल्कुल न दें; भोजन अच्छी तरह मैश करें और एक नया खाना लगातार 3 दिन देकर रिएक्शन देखें।",
                "1 saal se pehle shahad, namak ya chini bilkul na dein; 1 naya food 3 din try karein."
            ),
            firstFoods = listOf(
                tr(lang, "Week 1–2: Thin moong dal soup, mashed ripe banana, steamed mashed apple/pear.", "सप्ताह 1–2: पतला मूंग दाल पानी, पका मैश्ड केला, उबला मैश्ड सेब/नाशपाती।"),
                tr(lang, "Week 3–4: Roasted ragi / suji porridge (in breastmilk or water), soft rice-moong khichdi.", "सप्ताह 3–4: रागी/सूजी हलवा (बिना चीनी), नरम मूंग-चावल खिचड़ी।"),
                tr(lang, "Month 7–8+: Mashed sweet potato, pumpkin, oats, curd & small soft finger foods.", "माह 7–8+: शकरकंद, कद्दू, ओट्स, ताजा दही और नरम मैश्ड सब्जियां।")
            )
        )
    }

    // Combined WHO Child Growth Reference Bands (0..24m approximate P3, P50, P97 Weight kg & Length cm)
    private data class WhoAgeRef(val month: Int, val wP3: Float, val wP50: Float, val wP97: Float, val lP3: Float, val lP97: Float)
    private val whoRefTable = listOf(
        WhoAgeRef(0, 2.4f, 3.3f, 4.4f, 45.5f, 54.0f),
        WhoAgeRef(1, 3.3f, 4.3f, 5.7f, 50.0f, 58.6f),
        WhoAgeRef(2, 4.1f, 5.4f, 7.0f, 53.5f, 62.4f),
        WhoAgeRef(3, 4.8f, 6.1f, 7.9f, 56.0f, 65.5f),
        WhoAgeRef(4, 5.3f, 6.7f, 8.6f, 58.0f, 68.0f),
        WhoAgeRef(5, 5.7f, 7.2f, 9.2f, 59.8f, 70.2f),
        WhoAgeRef(6, 6.1f, 7.6f, 9.7f, 61.5f, 72.0f),
        WhoAgeRef(9, 7.0f, 8.6f, 10.9f, 65.5f, 76.5f),
        WhoAgeRef(12, 7.5f, 9.3f, 11.8f, 69.0f, 80.5f),
        WhoAgeRef(18, 8.5f, 10.6f, 13.4f, 75.0f, 87.5f),
        WhoAgeRef(24, 9.4f, 11.8f, 15.0f, 79.5f, 93.5f)
    )

    fun computeWhoGrowthBand(
        babyMonths: Int,
        currentWeightKg: String,
        currentLengthCm: String = "",
        lang: AppLang = AppLang.EN
    ): WhoGrowthBandSummary {
        val clampedM = babyMonths.coerceIn(0, 24)
        val ref = whoRefTable.minByOrNull { kotlin.math.abs(it.month - clampedM) } ?: whoRefTable.first()
        val w = currentWeightKg.trim().toFloatOrNull()
        val l = currentLengthCm.trim().toFloatOrNull()

        val fraction = if (w != null && ref.wP97 > ref.wP3) {
            ((w - ref.wP3) / (ref.wP97 - ref.wP3)).coerceIn(0f, 1f)
        } else 0.5f

        val (statusLabel, healthy) = when {
            w == null -> tr(
                lang,
                "Log baby weight to see WHO P3–P97 band",
                "WHO ग्रोथ बैंड देखने के लिए शिशु का वजन दर्ज करें",
                "WHO band dekhne ke liye baby weight darj karein"
            ) to true
            w < ref.wP3 -> tr(
                lang,
                "Below WHO 3rd percentile (${ref.wP3} kg) — check feeding latch & weigh-in with pediatrician",
                "WHO 3rd पर्सेन्टाइल (${ref.wP3} किग्रा) से कम — दूध पीने और वजन की डॉक्टर से जाँच कराएं",
                "WHO 3rd percentile (${ref.wP3} kg) se kam — pediatrician se check karwayein"
            ) to false
            w > ref.wP97 -> tr(
                lang,
                "Above WHO 97th percentile (${ref.wP97} kg) — healthy big baby or confirm curve at next visit",
                "WHO 97th पर्सेन्टाइल (${ref.wP97} किग्रा) से अधिक — अगली विज़िट पर डॉक्टर से ग्रोथ कर्व देखें",
                "WHO 97th percentile (${ref.wP97} kg) se zyada — doctor se curve confirm karein"
            ) to true
            else -> {
                val lenNote = if (l != null && (l < ref.lP3 || l > ref.lP97)) {
                    tr(lang, " • Confirm length at next visit", " • अगली विज़िट पर लंबाई भी चेक कराएं")
                } else ""
                tr(
                    lang,
                    "Within Healthy WHO P3–P97 Reference Band (Median ~${ref.wP50} kg)$lenNote",
                    "स्वस्थ WHO P3–P97 सामान्य श्रेणी में (मध्य मान ~${ref.wP50} किग्रा)$lenNote",
                    "Healthy WHO P3-P97 range mein hai (Median ~${ref.wP50} kg)$lenNote",
                    "निरोगी WHO P3–P97 मर्यादेत आहे (~${ref.wP50} किग्रॅ)$lenNote",
                    "সুস্থ WHO P3–P97 সীমার মধ্যে (~${ref.wP50} কেজি)$lenNote",
                    "ஆரோக்கியமான WHO P3–P97 வரம்பில் உள்ளது (~${ref.wP50} கிகி)$lenNote"
                ) to true
            }
        }

        return WhoGrowthBandSummary(
            ageMonths = clampedM,
            weightP3Kg = ref.wP3,
            weightMedianKg = ref.wP50,
            weightP97Kg = ref.wP97,
            lengthP3Cm = ref.lP3,
            lengthP97Cm = ref.lP97,
            currentWeightKg = w,
            weightFractionInBand = fraction,
            bandStatusLabel = statusLabel,
            isWithinHealthyBand = healthy
        )
    }

    fun buildCaregiverShiftSummary(
        babyName: String,
        babyAgeLabel: String,
        lastFeed: LastFeedSummary,
        safety: NewbornSafetySummary,
        todayDiapersTotal: Int,
        todayNapsCount: Int,
        nextPendingVax: CareReminder?,
        motherChecklistDone: Int,
        motherChecklistTotal: Int,
        lang: AppLang
    ): String {
        val displayBaby = babyName.ifBlank { tr(lang, "Baby", "शिशु") }
        val feedLine = if (lastFeed.hasAnyFeed) {
            "${lastFeed.timeAgoLabel} (${lastFeed.lastSide.ifBlank { lastFeed.lastMethod }}) • Next: ${lastFeed.recommendedNextSide} • Today: ${lastFeed.todayFeedsCount}"
        } else {
            tr(lang, "None logged yet today", "आज अभी दर्ज नहीं")
        }
        val tempLine = safety.latestTempF?.let { "${it}°F" } ?: tr(lang, "Not logged", "दर्ज नहीं")
        val vaxLine = nextPendingVax?.let { "${it.title} (${DateUtilsCompat.formatDisplay(it.dueDate)})" }
            ?: tr(lang, "Up to date", "पूर्ण")

        return tr(
            lang,
            """
            Maa See Care — Family Shift Handoff
            Baby: $displayBaby ($babyAgeLabel)
            • Last Feed: $feedLine
            • Diapers Today: $todayDiapersTotal (Wet ${safety.todayWetDiapers}, Stool ${safety.todayStoolDiapers})
            • Baby Naps Today: $todayNapsCount
            • Latest Temp: $tempLine
            • Mother Care Done: $motherChecklistDone / $motherChecklistTotal
            • Next Vaccine: $vaxLine
            """.trimIndent(),
            """
            Maa See Care — परिवार केयर शिफ्ट सारांश
            शिशु: $displayBaby ($babyAgeLabel)
            • पिछली फीड: $feedLine
            • आज डायपर: $todayDiapersTotal (गीले ${safety.todayWetDiapers}, पॉटी ${safety.todayStoolDiapers})
            • आज शिशु की नींद: $todayNapsCount बार
            • अंतिम तापमान: $tempLine
            • माँ की देखभाल पूर्ण: $motherChecklistDone / $motherChecklistTotal
            • अगला टीका: $vaxLine
            """.trimIndent()
        )
    }

    fun buildDoctorVisitQuestions(
        visitKind: String, // "PEDIATRIC" or "OBGYN"
        babyDays: Int,
        postpartumProfile: JourneyProfile?,
        ppLogs: List<DailyLog>,
        ppReminders: List<CareReminder>,
        lang: AppLang
    ): List<DoctorVisitQuestion> {
        if (visitKind == "OBGYN") {
            val deliveryType = postpartumProfile?.deliveryType?.ifBlank { "Vaginal" } ?: "Vaginal"
            val isCSec = deliveryType.contains("C-section", ignoreCase = true)
            val list = mutableListOf<DoctorVisitQuestion>()

            list += DoctorVisitQuestion(
                id = "ob_healing",
                question = if (isCSec) {
                    tr(lang, "Please examine my C-section incision — when is it safe to lift heavier objects or exercise core?", "कृपया मेरे सी-सेक्शन टांकों की जाँच करें — मैं कब से सामान्य काम या व्यायाम शुरू कर सकती हूँ?")
                } else {
                    tr(lang, "Please check my stitches/perineal healing and lochia recovery — am I ready for Kegels & walks?", "कृपया टांकों की रिकवरी जाँचें — क्या मैं Kegel एक्सरसाइज व सैर बढ़ा सकती हूँ?")
                },
                reasonTag = deliveryType
            )
            list += DoctorVisitQuestion(
                id = "ob_labs",
                question = tr(lang, "Should I repeat Hemoglobin (anemia), Thyroid, Vitamin D3, or blood sugar tests now?", "क्या मुझे अभी हीमोग्लोबिन, थायरॉइड, विटामिन D3 या शुगर की जाँच दोबारा करवानी चाहिए?"),
                reasonTag = tr(lang, "6-Week Labs", "लैब जाँच")
            )
            val highMoodFlag = ppLogs.any { it.logType == "MENTAL_WELLNESS" && it.mood.contains("Support", ignoreCase = true) }
            if (highMoodFlag) {
                list += DoctorVisitQuestion(
                    id = "ob_mood",
                    question = tr(lang, "I felt overwhelmed / anxious recently — what safe emotional support & sleep options fit breastfeeding?", "हाल ही में मुझे तनाव/चिंता महसूस हुई — स्तनपान के साथ सुरक्षित मानसिक सहायता क्या है?"),
                    reasonTag = tr(lang, "From Wellness Log", "मूड लॉग से")
                )
            }
            list += DoctorVisitQuestion(
                id = "ob_spacing",
                question = tr(lang, "Which birth-spacing / contraception option is safest while breastfeeding?", "स्तनपान के दौरान कौन सा परिवार नियोजन विकल्प सबसे सुरक्षित रहेगा?"),
                reasonTag = tr(lang, "Family Planning", "परिवार नियोजन")
            )
            return list
        }

        // PEDIATRIC visit questions
        val list = mutableListOf<DoctorVisitQuestion>()
        val growth = computeGrowthComparison(
            postpartumProfile?.babyBirthWeightKg.orEmpty(),
            postpartumProfile?.babyCurrentWeightKg.orEmpty(),
            ppLogs
        )
        if (!growth.isGaining && postpartumProfile?.babyBirthWeightKg?.isNotBlank() == true) {
            list += DoctorVisitQuestion(
                id = "ped_weight",
                question = tr(lang, "Baby weight is ${growth.deltaKgText} — is feeding latch & intake adequate for age?", "शिशु का वजन ${growth.deltaKgText} है — क्या दूध पीने का तरीका और मात्रा पर्याप्त है?"),
                reasonTag = tr(lang, "From Growth Log", "ग्रोथ लॉग से")
            )
        } else {
            list += DoctorVisitQuestion(
                id = "ped_growth",
                question = tr(lang, "Is baby's weight, length & head circumference tracking well on the WHO growth curve?", "क्या शिशु का वजन, लंबाई और सिर का घेरा सामान्य विकास के अनुसार बढ़ रहा है?"),
                reasonTag = tr(lang, "WHO Growth", "विकास जाँच")
            )
        }

        val safety = computeNewbornSafetyStatus(babyDays, ppLogs)
        if (safety.latestJaundiceStatus.contains("Yellow", ignoreCase = true) || safety.needsHydrationCheck) {
            list += DoctorVisitQuestion(
                id = "ped_jaundice_diaper",
                question = tr(lang, "Please check newborn skin/eye yellowness (${safety.latestJaundiceStatus.ifBlank { "Watch" }}) and today's wet diaper count (${safety.todayWetDiapers}).", "कृपया शिशु के पीलापन व गीले डायपर की संख्या (${safety.todayWetDiapers}) की जाँच करें।"),
                reasonTag = tr(lang, "From Safety Watch", "सुरक्षा लॉग से")
            )
        }

        val nextVax = ppReminders.filter { it.reminderType == "VACCINATION" && !it.completed }.minByOrNull { it.dueDate }
        if (nextVax != null) {
            list += DoctorVisitQuestion(
                id = "ped_vax_dose",
                question = tr(lang, "For upcoming '${nextVax.title}', what post-vaccine care & exact fever-drop dose (by baby weight) should I keep ready?", "आने वाले '${nextVax.title}' टीके के बाद देखभाल और बुखार की दवा की सही मात्रा क्या रखें?"),
                reasonTag = tr(lang, "Upcoming Vaccine", "टीका तैयारी")
            )
        }

        list += DoctorVisitQuestion(
            id = "ped_vitd",
            question = if (babyDays >= 150) {
                tr(lang, "Should baby continue Vitamin D3 drops, and is baby ready to start soft complementary foods at 6 months?", "क्या विटामिन D3 ड्रॉप्स जारी रखनी हैं, और क्या 6 माह पर ठोस आहार शुरू कर सकते हैं?")
            } else {
                tr(lang, "What exact daily dose of Vitamin D3 (400 IU) drops should we give, and how much tummy time?", "शिशु को विटामिन D3 ड्रॉप्स की सही खुराक क्या दें और टमी टाइम कितना कराएं?")
            },
            reasonTag = tr(lang, "Supplements", "पोषण व ड्रॉप्स")
        )
        return list
    }

    private fun parseIsoAndTimeMillis(dateIso: String, timeStr: String): Long? {
        val cleanDate = dateIso.trim()
        val cleanTime = timeStr.trim()
        val patterns = listOf("yyyy-MM-dd hh:mm a", "yyyy-MM-dd h:mm a", "yyyy-MM-dd HH:mm")
        for (pat in patterns) {
            try {
                val sdf = java.text.SimpleDateFormat(pat, java.util.Locale.US).apply { isLenient = false }
                val parsed = sdf.parse("$cleanDate $cleanTime")
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return DateUtilsCompat.parseIso(cleanDate)?.time
    }
}
