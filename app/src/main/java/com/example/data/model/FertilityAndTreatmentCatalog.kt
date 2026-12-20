package com.example.data.model

import com.example.core.AppLang
import com.example.core.tr
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class FertilityEstimate(
    val cycleDay: Int,
    val estimatedNextPeriod: String,
    val estimatedOvulation: String,
    val estimatedFertileStart: String,
    val estimatedFertileEnd: String
)

enum class CyclePhase(val code: String) {
    MENSTRUAL("MENSTRUAL"),
    FOLLICULAR("FOLLICULAR"),
    OVULATION("OVULATION"),
    LUTEAL("LUTEAL");

    fun label(lang: AppLang): String = when (this) {
        MENSTRUAL -> tr(lang, "Menstrual Phase", "पीरियड चरण", "Period Phase", "मासिक पाळी टप्पा", "ঋতুস্রাব পর্যায়", "மாதவிடாய் நிலை")
        FOLLICULAR -> tr(lang, "Follicular Phase", "फॉलिक्युलर चरण", "Follicular Phase", "फॉलिक्युलर टप्पा", "ফলিকুলার পর্যায়", "நுண்ணறை வளர்ச்சி நிலை")
        OVULATION -> tr(lang, "Ovulation Window", "ओव्यूलेशन विंडो", "Ovulation Window", "ओव्हुलेशन विंडो", "ওভুলেশন উইন্ডো", "கருமுட்டை வெளியாகும் காலம்")
        LUTEAL -> tr(lang, "Luteal / 2-Week Wait", "ल्यूटियल / 2-सप्ताह प्रतीक्षा", "Luteal / 2-Week Wait", "ल्यूटियल / प्रतीक्षा टप्पा", "লুটিয়াল / ২-সপ্তাহ অপেক্ষা", "லூட்டியல் / 2-வார காத்திருப்பு")
    }

    fun probabilityBadge(lang: AppLang): String = when (this) {
        MENSTRUAL -> tr(lang, "Cycle Reset • Low", "साइकिल रीसेट • कम", "Reset • Low", "सुरुवात • कमी", "নতুন চক্র • কম", "சுழற்சி தொடக்கம் • குறைவு")
        FOLLICULAR -> tr(lang, "Egg Maturing • Rising", "अंडा विकसित • बढ़ता अवसर", "Growing • Rising", "वाढ होत आहे", "ডিম্বাণু তৈরি হচ্ছে", "வளர்ச்சி • உயர்கிறது")
        OVULATION -> tr(lang, "Fertile Window • Peak", "फर्टाइल विंडो • सर्वोत्तम", "Peak Fertile Window", "सर्वाधिक सुपीक काळ", "উর্বর সময় • সর্বোচ্চ", "உச்ச கருவுறுதல் காலம்")
        LUTEAL -> tr(lang, "Implantation Watch • TWW", "इम्प्लांटेशन चरण • प्रतीक्षा", "2-Week Wait • Calm Care", "इम्प्लांटेशन प्रतीक्षा", "ইমপ্ল্যান্টেশন অপেক্ষা", "கருப்பதிவு காத்திருப்பு")
    }

    fun bodyExplanation(lang: AppLang): String = when (this) {
        MENSTRUAL -> tr(
            lang,
            "Uterine lining sheds cleanly to start a fresh cycle. Focus on warm iron-rich food, gentle rest, and hydration.",
            "नए साइकिल की शुरुआत हो रही है। आयरन युक्त गर्म भोजन, पर्याप्त पानी और हल्के आराम पर ध्यान दें।",
            "Naye cycle ki shuruat ho rahi hai. Garam iron-rich khana, paani aur halka aaram zaroori hai.",
            "नवीन सायकल सुरू झाले आहे. लोहयुक्त गरम आहार, पाणी आणि विश्रांतीवर लक्ष द्या.",
            "নতুন সাইকেল শুরু হয়েছে। আয়রনযুক্ত গরম খাবার, জল ও বিশ্রামে মন দিন।",
            "புதிய சுழற்சி தொடங்குகிறது. இரும்புச்சத்து உணவு, தண்ணீர் மற்றும் ஓய்வில் கவனம் செலுத்துங்கள்."
        )
        FOLLICULAR -> tr(
            lang,
            "FSH hormone helps ovarian follicles grow and uterine lining rebuild. Great time for OPK preparation and balanced folate nutrition.",
            "ओवरी में फॉलिकल (अंडे) विकसित हो रहे हैं और गर्भाशय की परत तैयार हो रही है। फॉलिक एसिड और ताजे भोजन का उत्तम समय।",
            "Ovary mein follicle develop ho raha hai aur uterus lining ban rahi hai. Folic acid aur healthy diet lein.",
            "बीजांडकोषात फॉलिकल वाढत आहे आणि गर्भाशयाचे आवरण तयार होत आहे. फॉलिक ॲसिड व संतुलित आहार घ्या.",
            "ডিম্বাশয়ে ফলিকল বড় হচ্ছে ও জরায়ুর স্তর তৈরি হচ্ছে। ফলিক অ্যাসিড ও পুষ্টিকর খাবার খান।",
            "சினைப்பையில் கருமுட்டை வளர்ந்து வருகிறது. ஃபோலிக் அமிலம் மற்றும் சத்தான உணவு எடுக்கவும்."
        )
        OVULATION -> tr(
            lang,
            "LH surge triggers mature egg release! Track OPK surge strips, stretchy egg-white cervical mucus, and stay well hydrated.",
            "LH हार्मोन बढ़ने से परिपक्व अंडा निकलने का समय है। OPK किट में डार्क लाइन, एग-व्हाइट म्यूकस और हल्की BBT बढ़त देखें।",
            "LH surge se mature egg release hota hai! OPK strip, egg-white cervical mucus aur hydration track karein.",
            "LH हार्मोन वाढून परिपक्व अंडं बाहेर पडण्याचा काळ आहे. OPK स्ट्रिप आणि सर्व्हायकल म्युकस तपासा.",
            "LH হরমোন বৃদ্ধিতে ডিম্বাণু নির্গত হওয়ার সময়। OPK কিট, সার্ভিক্যাল মিউকাস ও জলপান ট্র্যাক করুন।",
            "LH ஹார்மோன் உயர்ந்து கருமுட்டை வெளியாகும் நேரம்! OPK சோதனை மற்றும் சளி மாற்றத்தை கவனிக்கவும்."
        )
        LUTEAL -> tr(
            lang,
            "Progesterone warms the body slightly (BBT rise) to support potential implantation. Avoid stress and wait until missed period / 14 DPO before testing.",
            "प्रोजेस्टेरोन से शरीर का तापमान (BBT) हल्का बढ़ता है। शांत रहें और पीरियड डेट निकलने या 14 दिन बाद ही टेस्ट करें।",
            "Progesterone se BBT halka badhta hai. Tension na lein aur missed period / 14 DPO ke baad hi test karein.",
            "प्रोजेस्टेरॉनमुळे तापमान किंचित वाढते. शांत राहा आणि पाळी चुकल्यानंतर किंवा १४ दिवसांनीच चाचणी करा.",
            "প্রজেস্টেরনের কারণে BBT সামান্য বাড়ে। মানসিক চাপ এড়িয়ে চলুন এবং পিরিয়ড মিস হওয়ার পর টেস্ট করুন।",
            "புரோஜெஸ்ட்டிரோன் காரணமாக உடல் வெப்பம் சற்று உயரும். அமைதியாக இருந்து 14 நாட்களுக்குப் பிறகு பரிசோதனை செய்யவும்."
        )
    }
}

data class AdaptiveCycleAnalysis(
    val estimate: FertilityEstimate,
    val effectiveCycleLengthDays: Int,
    val periodDurationDays: Int,
    val currentPhase: CyclePhase,
    val cyclesObserved: Int,
    val isAdaptiveAverage: Boolean,
    val hasValidLmp: Boolean,
    val daysToOvulation: Int,
    val dpoCount: Int?
)

enum class CycleDayKind {
    NORMAL,
    PERIOD,
    FERTILE,
    OVULATION,
    LUTEAL_TWW
}

data class CalendarDayCell(
    val dayOfMonth: Int,
    val isoDate: String,
    val kind: CycleDayKind,
    val isToday: Boolean,
    val hasLoggedPeriod: Boolean,
    val hasLoggedOpk: Boolean,
    val hasLoggedBbt: Boolean,
    val hasLoggedSymptomOrIntimacy: Boolean
)

data class BbtDataPoint(
    val dateStr: String,
    val tempFahrenheit: Float,
    val note: String = ""
)

data class FertilityDietPlan(
    val phaseTitle: String,
    val seedCyclingNote: String,
    val morning: String,
    val breakfast: String,
    val lunch: String,
    val eveningSnack: String,
    val dinner: String,
    val supplementTip: String
)

data class DailyFertilityQuestion(
    val topicKey: String,
    val logType: String,
    val question: String,
    val quickOptions: List<String>
)

data class TreatmentStageTemplate(
    val order: Int,
    val titleEn: String,
    val titleHi: String,
    val infoEn: String,
    val infoHi: String,
    val titleHinglish: String = "",
    val titleMr: String = "",
    val titleBn: String = "",
    val titleTa: String = "",
    val infoHinglish: String = "",
    val infoMr: String = "",
    val infoBn: String = "",
    val infoTa: String = ""
) {
    fun localizedTitle(lang: AppLang): String {
        if (titleMr.isNotBlank()) {
            return tr(
                lang,
                titleEn,
                titleHi,
                titleHinglish.ifBlank { titleEn },
                titleMr,
                titleBn.ifBlank { titleEn },
                titleTa.ifBlank { titleEn }
            )
        }
        return when (order) {
            1 -> tr(lang, titleEn, titleHi, titleEn, "प्रारंभिक सल्लामसलत", "প্রাথমিক পরামর্শ", "ஆரம்ப ஆலோசனை")
            2 -> tr(lang, titleEn, titleHi, titleEn, "वैद्यकीय तपासणी", "চিকিৎসা মূল্যায়ন", "மருத்துவ மதிப்பீடு")
            3 -> tr(lang, titleEn, titleHi, titleEn, "सायकल व उत्तेजन देखरेख", "চক্র ও স্টিমুলেশন পর্যবেক্ষণ", "சுழற்சி & தூண்டல் கண்காணிப்பு")
            4 -> tr(lang, titleEn, titleHi, titleEn, "फॉलिक्युलर मॉनिटरिंग", "ফলিকুলার মনিটরিং", "கருமுட்டை வளர்ச்சி ஸ்கேன்")
            5 -> tr(lang, titleEn, titleHi, titleEn, "डॉक्टरांचे औषध व प्रक्रिया", "চিকিৎসকের ওষুধ ও প্রক্রিয়া", "மருத்துவர் பரிந்துரைத்த சிகிச்சை")
            6 -> tr(lang, titleEn, titleHi, titleEn, "ट्रिगर / लॅब अपडेट", "ট্রিগার / ল্যাব আপডেট", "டிரிகர் / ஆய்வக நிலை")
            7 -> tr(lang, titleEn, titleHi, titleEn, "प्रक्रिया / भ्रूण विकास", "প্রক্রিয়া / ভ্রূণ বৃদ্ধি", "சிகிச்சை / கரு வளர்ச்சி")
            8 -> tr(lang, titleEn, titleHi, titleEn, "ट्रान्सफर व फॉलो-अप", "ট্রান্সফার ও ফলো-আপ", "கரு பரிமாற்றம் & தொடர் பராமரிப்பு")
            9 -> tr(lang, titleEn, titleHi, titleEn, "गर्भधारणा चाचणी / काळजी", "গর্ভাবস্থা পরীক্ষা / যত্ন", "பரிசோதனை & பின் பராமரிப்பு")
            10 -> tr(lang, titleEn, titleHi, titleEn, "चाचणी व डॉक्टर आढावा", "প্রেগন্যান্সি টেস্ট ও পর্যালোচনা", "பீட்டா-hCG பரிசோதனை")
            else -> tr(lang, titleEn, titleHi, titleEn, "डॉक्टर फॉलो-अप", "চিকিৎসকের ফলো-আপ", "மருத்துவர் மறுஆய்வு")
        }
    }

    fun localizedInfo(lang: AppLang): String {
        if (infoMr.isNotBlank()) {
            return tr(
                lang,
                infoEn,
                infoHi,
                infoHinglish.ifBlank { infoEn },
                infoMr,
                infoBn.ifBlank { infoEn },
                infoTa.ifBlank { infoEn }
            )
        }
        return when (order) {
            1 -> tr(lang, infoEn, infoHi, "Doctor fertility history aur baseline plan review karte hain.", "डॉक्टर प्रजनन इतिहास व प्रारंभिक योजना तपासतात.", "ডাক্তার ফার্টিলিটি ইতিহাস ও প্রাথমিক পরিকল্পনা দেখেন।", "மருத்துவர் மருத்துவ வரலாறு மற்றும் ஆரம்பத் திட்டத்தை மதிப்பாய்வு செய்வார்.")
            2 -> tr(lang, infoEn, infoHi, "Hormone panel, AMH, ultrasound aur partner tests.", "हार्मोन चाचणी, AMH, सोनोग्राफी व जोडीदाराची तपासणी.", "হরমোন টেস্ট, AMH, আল্ট্রাসাউন্ড ও পার্টনার পরীক্ষা।", "ஹார்மோன், AMH, ஸ்கேன் மற்றும் துணை பரிசோதனைகள்.")
            3 -> tr(lang, infoEn, infoHi, "Doctor-prescribed cycle ya stimulation medication monitoring.", "डॉक्टरांच्या सल्ल्यानुसार सायकल व औषधांची देखरेख.", "চিকিৎসকের নির্ধারিত চক্র ও ওষুধ পর্যবেক্ষণ।", "மருத்துவர் பரிந்துரைத்த மருந்து மற்றும் சுழற்சி கண்காணிப்பு.")
            4 -> tr(lang, infoEn, infoHi, "Follicle growth dekhne ke liye serial ultrasound scans.", "फॉलिकल वाढ पाहण्यासाठी नियमित सोनोग्राफी तपासणी.", "ফলিকল বৃদ্ধি দেখতে নিয়মিত আল্ট্রাসাউন্ড স্ক্যান।", "கருமுட்டை வளர்ச்சியை அறிய தொடர் அல்ட்ராசவுண்ட் ஸ்கேன்.")
            5 -> tr(lang, infoEn, infoHi, "Prescribed dawa timing ya egg retrieval recovery care.", "डॉक्टरांनी दिलेली औषधे किंवा प्रक्रिया रिकव्हरी काळजी.", "নির্ধারিত ওষুধের সময় বা প্রক্রিয়া পরবর্তী যত্ন।", "பரிந்துரைத்த மருந்து நேரம் மற்றும் சிகிச்சைக்குப் பிந்தைய பராமரிப்பு.")
            6 -> tr(lang, infoEn, infoHi, "Clinic-scheduled trigger timing ya fertilization lab update.", "क्लिनिकने दिलेली ट्रिगर वेळ किंवा लॅब अपडेट.", "ক্লিনিকের ট্রিগার সময় বা ল্যাব আপডেট।", "மருத்துவமனை குறிப்பிட்ட டிரிகர் நேரம் அல்லது ஆய்வக தகவல்.")
            7 -> tr(lang, infoEn, infoHi, "Procedure visit ya Day 3 / Day 5 embryo development notes.", "प्रक्रिया भेट किंवा दिवस ३ / ५ भ्रूण वाढीच्या नोंदी.", "প্রক্রিয়া বা দিন ৩/৫ ভ্রূণ বৃদ্ধির তথ্য।", "சிகிச்சை வருகை அல்லது நாள் 3 / நாள் 5 கரு வளர்ச்சி குறிப்புகள்.")
            8 -> tr(lang, infoEn, infoHi, "Follow-up instructions ya Fresh / Frozen embryo transfer.", "फॉलो-अप सूचना किंवा फ्रेश/फ्रोझन भ्रूण ट्रान्सफर.", "ফলো-আপ নির্দেশ বা ফ্রেশ/ফ্রোজেন ভ্রূণ ট্রান্সফার।", "தொடர் ஆலோசனை அல்லது கரு பரிமாற்றம்.")
            9 -> tr(lang, infoEn, infoHi, "Beta-hCG test ya post-transfer luteal support & calm rest.", "बीटा-hCG चाचणी किंवा ट्रान्सफरनंतरची शांत काळजी.", "বিটা-hCG টেস্ট বা ট্রান্সফার পরবর্তী বিশ্রাম।", "பீட்டா-hCG சோதனை அல்லது பரிமாற்றத்திற்குப் பிந்தைய ஓய்வு.")
            10 -> tr(lang, infoEn, infoHi, "Doctor review ya clinic-scheduled Beta-hCG pregnancy testing.", "डॉक्टरांचा आढावा किंवा क्लिनिकने दिलेली बीटा-hCG चाचणी.", "ডাক্তারের পর্যালোচনা বা বিটা-hCG পরীক্ষা।", "மருத்துவர் மறுஆய்வு அல்லது பீட்டா-hCG பரிசோதனை.")
            else -> tr(lang, infoEn, infoHi, "Doctor ke saath outcome aur aage ke kadam discuss karein.", "परिणाम व पुढील प्रवासाबद्दल डॉक्टरांशी चर्चा करा.", "ফলাফল ও পরবর্তী পদক্ষেপ নিয়ে ডাক্তারের সাথে আলোচনা।", "முடிவுகள் மற்றும் அடுத்த கட்டம் குறித்து மருத்துவரிடம் ஆலோசிக்கவும்.")
        }
    }
}

data class TreatmentProgressSummary(
    val treatmentType: String,
    val stageIndex: Int,
    val totalStages: Int,
    val currentStageTitle: String,
    val cycleDayCount: Int?,
    val completionFraction: Float,
    val loggedInjectionsCount: Int,
    val loggedScansCount: Int,
    val daysSinceTransferOrIui: Int?
)

data class FollicleHormoneMetric(
    val dateStr: String,
    val kind: String, // "SCAN" or "BETA_HCG" or "HORMONE"
    val primaryValue: Float,
    val label: String,
    val note: String,
    val leftOvarySummary: String = "",
    val rightOvarySummary: String = "",
    val liningMm: Float? = null,
    val liningPattern: String = ""
)

data class BetaHcgDoublingSummary(
    val latestValue: Float,
    val latestDateStr: String,
    val previousValue: Float?,
    val previousDateStr: String?,
    val hoursBetween: Int?,
    val changePercent: Float?,
    val doublingTimeHours: Float?,
    val isRising: Boolean
)

data class PreProcedurePrepItem(
    val id: String,
    val timingBadge: String,
    val text: String
)

enum class OhssRiskStatus {
    NORMAL, WATCH, ALERT
}

data class OhssDailyWatchEntry(
    val dateStr: String,
    val weightKg: Float,
    val waistCm: Float?,
    val lowUrineOutput: Boolean,
    val severePainOrBreathless: Boolean,
    val weightGainFromFirstKg: Float,
    val status: OhssRiskStatus
)

data class MedStockItem(
    val stockId: String,
    val medName: String,
    val remainingDoses: Int,
    val totalDoses: Int,
    val unitLabel: String,
    val lastUpdatedDate: String
) {
    val isLowStock: Boolean get() = remainingDoses <= 2
}

data class CycleArchiveSummary(
    val cycleLabel: String,
    val treatmentType: String,
    val startDate: String,
    val endDate: String,
    val embryoSummary: String,
    val outcomeNote: String,
    val totalSpendInr: Double
)

data class ReceiptExpenseSuggestion(
    val suggestedTitle: String,
    val category: String,
    val amountInr: Double,
    val dateIso: String
)

data class TreatmentDietPlan(
    val phaseLabel: String,
    val hydrationTargetGlasses: Int,
    val proteinFocusNote: String,
    val morning: String,
    val breakfast: String,
    val lunch: String,
    val eveningSnack: String,
    val dinner: String,
    val safetyReminder: String
)

data class DailyTreatmentQuestion(
    val topicKey: String,
    val logType: String,
    val question: String,
    val quickOptions: List<String>
)

data class TriggerCountdownSummary(
    val hasTrigger: Boolean,
    val triggerName: String,
    val triggerDateIso: String,
    val triggerTimeStr: String,
    val targetProcedureLabel: String,
    val hoursRemainingTo36hWindow: Int?,
    val minutesRemainingPart: Int,
    val windowElapsed: Boolean,
    val betaHcgDueIso: String,
    val daysUntilBetaHcg: Int?
)

data class EmbryoFunnelSummary(
    val eggsRetrieved: Int,
    val matureM2: Int,
    val fertilized: Int,
    val day3Embryos: Int,
    val day5Blastocysts: Int,
    val frozenEmbryos: Int,
    val gradeNotes: String,
    val cryoRenewalDate: String,
    val hasAnyData: Boolean
)

enum class InjectionSite(val code: String) {
    LEFT_ABDOMEN("LEFT_ABDOMEN"),
    RIGHT_ABDOMEN("RIGHT_ABDOMEN"),
    LEFT_HIP_THIGH("LEFT_HIP_THIGH"),
    RIGHT_HIP_THIGH("RIGHT_HIP_THIGH");

    fun label(lang: AppLang): String = when (this) {
        LEFT_ABDOMEN -> tr(lang, "Left Abdomen", "बायाँ पेट (नाभि के पास)", "Left Pet", "डावे पोट", "বাম পেট", "இடது வயிறு")
        RIGHT_ABDOMEN -> tr(lang, "Right Abdomen", "दायाँ पेट (नाभि के पास)", "Right Pet", "उजवे पोट", "ডান পেট", "வலது வயிறு")
        LEFT_HIP_THIGH -> tr(lang, "Left Thigh / Hip", "बायाँ कूल्हा / जाँघ", "Left Hip/Thigh", "डावी मांडी", "বাম উরু/কোমর", "இடது தொடை/இடுப்பு")
        RIGHT_HIP_THIGH -> tr(lang, "Right Thigh / Hip", "दायाँ कूल्हा / जाँघ", "Right Hip/Thigh", "उजवी मांडी", "ডান উরু/কোমর", "வலது தொடை/இடுப்பு")
    }

    fun nextRecommended(): InjectionSite = when (this) {
        LEFT_ABDOMEN -> RIGHT_ABDOMEN
        RIGHT_ABDOMEN -> LEFT_HIP_THIGH
        LEFT_HIP_THIGH -> RIGHT_HIP_THIGH
        RIGHT_HIP_THIGH -> LEFT_ABDOMEN
    }
}

enum class IvfCalendarDayKind {
    NORMAL, STIM_DAY, TRIGGER_DAY, PROCEDURE_DAY, BETA_HCG_DAY
}

data class IvfCalendarDayCell(
    val dayOfMonth: Int,
    val isoDate: String,
    val kind: IvfCalendarDayKind,
    val stimDayNumber: Int?,
    val isToday: Boolean,
    val hasInjectionLog: Boolean,
    val hasScanOrLabLog: Boolean,
    val hasAppointment: Boolean
)

data class IvfBudgetSummary(
    val budgetCapInr: Double,
    val totalSpentInr: Double,
    val remainingInr: Double,
    val usedFraction: Float,
    val isOverBudget: Boolean
)

data class VaccineScheduleItem(
    val code: String,
    val nameEn: String,
    val nameHi: String,
    val ageLabelEn: String,
    val ageLabelHi: String,
    val dueDaysFromBirth: Int
)

object FertilityAndTreatmentCatalog {

    fun calculateCycleEstimates(lmpDateStr: String, cycleLengthDays: Int): FertilityEstimate {
        val len = cycleLengthDays.coerceIn(18, 60)
        val lmpDate = DateUtilsCompat.parseIso(lmpDateStr)
        if (lmpDate == null) {
            val today = DateUtilsCompat.todayIso()
            return FertilityEstimate(
                cycleDay = 12,
                estimatedNextPeriod = DateUtilsCompat.addDaysIso(today, 16),
                estimatedOvulation = DateUtilsCompat.addDaysIso(today, 2),
                estimatedFertileStart = DateUtilsCompat.addDaysIso(today, -3),
                estimatedFertileEnd = DateUtilsCompat.addDaysIso(today, 3)
            )
        }
        val elapsed = ((DateUtilsCompat.daysBetween(lmpDateStr, Date()) ?: 0) + 1).coerceAtLeast(1)
        val cycleIndex = (elapsed - 1) / len
        val cycleDay = ((elapsed - 1) % len) + 1
        val currentCycleStart = DateUtilsCompat.addDaysIso(lmpDateStr, cycleIndex * len)
        val nextPeriod = DateUtilsCompat.addDaysIso(currentCycleStart, len)
        val ovulationOffset = (len - 14).coerceIn(8, len - 5)
        val ovulation = DateUtilsCompat.addDaysIso(currentCycleStart, ovulationOffset)
        val fertileStart = DateUtilsCompat.addDaysIso(currentCycleStart, (ovulationOffset - 5).coerceAtLeast(1))
        val fertileEnd = DateUtilsCompat.addDaysIso(currentCycleStart, ovulationOffset + 1)

        return FertilityEstimate(
            cycleDay = cycleDay,
            estimatedNextPeriod = nextPeriod,
            estimatedOvulation = ovulation,
            estimatedFertileStart = fertileStart,
            estimatedFertileEnd = fertileEnd
        )
    }

    /**
     * Computes adaptive cycle length using distinct logged PERIOD start dates (>= 14 days apart)
     * plus determines current CyclePhase and DPO (days past ovulation).
     */
    fun computeAdaptiveCycleAnalysis(
        lmpDateStr: String,
        defaultCycleDays: Int,
        periodDurationDays: Int,
        ttcLogs: List<DailyLog>
    ): AdaptiveCycleAnalysis {
        val safePeriodDur = periodDurationDays.coerceIn(2, 12)
        val baseLen = defaultCycleDays.coerceIn(18, 60)

        val sortedPeriodDates = ttcLogs
            .filter { it.logType.equals("PERIOD", ignoreCase = true) }
            .mapNotNull { log -> DateUtilsCompat.parseIso(log.dateStr)?.let { log.dateStr.trim() to it } }
            .sortedBy { it.second.time }

        // Group adjacent bleeding logs within 10 days into a single period start
        val distinctStarts = mutableListOf<Pair<String, Date>>()
        sortedPeriodDates.forEach { pair ->
            val prev = distinctStarts.lastOrNull()
            if (prev == null) {
                distinctStarts.add(pair)
            } else {
                val gapDays = ((pair.second.time - prev.second.time) / 86_400_000L).toInt()
                if (gapDays >= 14) {
                    distinctStarts.add(pair)
                }
            }
        }

        val observedIntervals = distinctStarts.zipWithNext().mapNotNull { (a, b) ->
            val gap = ((b.second.time - a.second.time) / 86_400_000L).toInt()
            if (gap in 18..60) gap else null
        }

        val effectiveLen = if (observedIntervals.isNotEmpty()) {
            observedIntervals.takeLast(6).average().toInt().coerceIn(18, 60)
        } else {
            baseLen
        }

        // Latest known period start: take most recent between profile LMP and distinctStarts
        val profileLmpDate = DateUtilsCompat.parseIso(lmpDateStr)
        val latestLogged = distinctStarts.lastOrNull()
        val effectiveLmp = when {
            profileLmpDate != null && latestLogged != null ->
                if (latestLogged.second.after(profileLmpDate)) latestLogged.first else lmpDateStr.trim()
            profileLmpDate != null -> lmpDateStr.trim()
            latestLogged != null -> latestLogged.first
            else -> ""
        }

        val hasValid = DateUtilsCompat.parseIso(effectiveLmp) != null
        val estimate = calculateCycleEstimates(effectiveLmp, effectiveLen)
        val ovulationDayInCycle = (effectiveLen - 14).coerceIn(8, effectiveLen - 5) + 1
        val fertileStartDay = (ovulationDayInCycle - 5).coerceAtLeast(safePeriodDur + 1)
        val fertileEndDay = (ovulationDayInCycle + 1).coerceAtMost(effectiveLen - 1)

        val phase = when {
            estimate.cycleDay <= safePeriodDur -> CyclePhase.MENSTRUAL
            estimate.cycleDay in fertileStartDay..fertileEndDay -> CyclePhase.OVULATION
            estimate.cycleDay < fertileStartDay -> CyclePhase.FOLLICULAR
            else -> CyclePhase.LUTEAL
        }

        val daysToOv = (ovulationDayInCycle - estimate.cycleDay)
        val dpo = if (estimate.cycleDay > ovulationDayInCycle) estimate.cycleDay - ovulationDayInCycle else null

        return AdaptiveCycleAnalysis(
            estimate = estimate,
            effectiveCycleLengthDays = effectiveLen,
            periodDurationDays = safePeriodDur,
            currentPhase = phase,
            cyclesObserved = observedIntervals.size,
            isAdaptiveAverage = observedIntervals.isNotEmpty(),
            hasValidLmp = hasValid,
            daysToOvulation = daysToOv,
            dpoCount = dpo
        )
    }

    /**
     * Generates all days for a given calendar month (year, monthZeroBased) annotated with
     * predicted cycle phase (Period / Fertile / Ovulation / Luteal) and real user logs.
     */
    fun buildCycleCalendarCells(
        year: Int,
        monthZeroBased: Int,
        lmpDateStr: String,
        effectiveCycleLengthDays: Int,
        periodDurationDays: Int,
        ttcLogs: List<DailyLog>
    ): List<CalendarDayCell> {
        val len = effectiveCycleLengthDays.coerceIn(18, 60)
        val pDur = periodDurationDays.coerceIn(2, 12)
        val todayIso = DateUtilsCompat.todayIso()
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val parsedLmp = DateUtilsCompat.parseIso(lmpDateStr)

        val logsByDate = ttcLogs.groupBy { it.dateStr.trim() }
        val ovDayIndex = (len - 14).coerceIn(8, len - 5) // 0-based offset from cycle start
        val fertStartIdx = (ovDayIndex - 5).coerceAtLeast(pDur)
        val fertEndIdx = (ovDayIndex + 1).coerceAtMost(len - 2)

        return (1..maxDay).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            val iso = isoFmt.format(cal.time)
            val dayLogs = logsByDate[iso].orEmpty()
            val hasPeriodLog = dayLogs.any { it.logType.equals("PERIOD", ignoreCase = true) }
            val hasOpkLog = dayLogs.any {
                it.logType.equals("OPK", ignoreCase = true) ||
                    it.logType.equals("OVULATION", ignoreCase = true)
            }
            val hasBbtLog = dayLogs.any {
                it.logType.equals("BBT", ignoreCase = true) ||
                    extractFahrenheitFromLog(it) != null
            }
            val hasOtherLog = dayLogs.any {
                it.logType.equals("SYMPTOM", ignoreCase = true) ||
                    it.logType.equals("INTIMACY", ignoreCase = true) ||
                    it.logType.equals("MUCUS", ignoreCase = true)
            }

            val kind = when {
                hasPeriodLog -> CycleDayKind.PERIOD
                parsedLmp == null -> CycleDayKind.NORMAL
                else -> {
                    val diffDays = ((cal.timeInMillis - parsedLmp.time) / 86_400_000L).toInt()
                    val offsetInCycle = ((diffDays % len) + len) % len
                    when {
                        offsetInCycle < pDur -> CycleDayKind.PERIOD
                        offsetInCycle == ovDayIndex -> CycleDayKind.OVULATION
                        offsetInCycle in fertStartIdx..fertEndIdx -> CycleDayKind.FERTILE
                        offsetInCycle > fertEndIdx -> CycleDayKind.LUTEAL_TWW
                        else -> CycleDayKind.NORMAL
                    }
                }
            }

            CalendarDayCell(
                dayOfMonth = day,
                isoDate = iso,
                kind = kind,
                isToday = iso == todayIso,
                hasLoggedPeriod = hasPeriodLog,
                hasLoggedOpk = hasOpkLog,
                hasLoggedBbt = hasBbtLog,
                hasLoggedSymptomOrIntimacy = hasOtherLog
            )
        }
    }

    fun extractFahrenheitFromLog(log: DailyLog): Float? {
        val raw = "${log.metricValue} ${log.details}".trim()
        val match = Regex("(\\d{2,3}(?:\\.\\d{1,2})?)").find(raw) ?: return null
        val v = match.groupValues[1].toFloatOrNull() ?: return null
        return when {
            v in 95.0f..103.0f -> v
            v in 35.0f..40.0f -> ((v * 9f / 5f) + 32f)
            else -> null
        }
    }

    fun extractBbtDataPoints(ttcLogs: List<DailyLog>): List<BbtDataPoint> {
        return ttcLogs
            .filter {
                it.logType.equals("BBT", ignoreCase = true) ||
                    it.logType.equals("OVULATION", ignoreCase = true) ||
                    it.metricValue.contains("°") ||
                    it.details.contains("°")
            }
            .mapNotNull { log ->
                val temp = extractFahrenheitFromLog(log) ?: return@mapNotNull null
                BbtDataPoint(
                    dateStr = log.dateStr,
                    tempFahrenheit = temp,
                    note = log.details.ifBlank { log.metricValue }
                )
            }
            .sortedBy { it.dateStr }
            .distinctBy { it.dateStr }
            .takeLast(14)
    }

    fun getFertilityDietPlan(phase: CyclePhase, isVeg: Boolean, lang: AppLang): FertilityDietPlan {
        return when (phase) {
            CyclePhase.MENSTRUAL -> FertilityDietPlan(
                phaseTitle = phase.label(lang),
                seedCyclingNote = tr(
                    lang,
                    "Seed Cycling Day 1–14: 1 tbsp Flaxseed + 1 tbsp Pumpkin seeds daily.",
                    "सीड साइकलिंग (दिन 1–14): रोज़ 1 चम्मच अलसी व 1 चम्मच कद्दू के बीज।",
                    "Seed Cycling: Roz 1 chamach flaxseed + 1 chamach pumpkin seeds.",
                    "सीड सायकलिंग: रोज १ चमचा जवस आणि १ चमचा भोपळ्याच्या बिया.",
                    "সিড সাইক্লিং: প্রতিদিন ১ চামচ তিসি ও ১ চামচ কুমড়োর বীজ।",
                    "விதை சுழற்சி: தினமும் 1 ஸ்பூன் ஆளி & பூசணி விதைகள்."
                ),
                morning = tr(lang, "Warm ajwain/jeera water + 4 soaked raisins", "गुनगुना अजवाइन/जीरा पानी + 4 भीगी किशमिश", "Gunguna jeera water + 4 soaked raisins"),
                breakfast = tr(lang, "Poha / Moong chilla with lemon + spinach", "पोहा या मूंग चीला + पालक व नींबू", "Poha / Moong chilla + palak"),
                lunch = if (isVeg) tr(lang, "Beetroot-palak dal, 2 rotis, curd & salad", "चुकंदर-पालक दाल, 2 रोटी, दही व सलाद", "Palak dal, 2 roti, dahi & salad")
                else tr(lang, "Grilled chicken/egg curry + palak dal + 2 rotis", "अंडा/चिकन करी + पालक दाल + 2 रोटी", "Egg/chicken curry + dal + 2 roti"),
                eveningSnack = tr(lang, "Roasted makhana + 1 tsp jaggery-sesame chikki", "भुना मखाना + गुड़ व तिल", "Roasted makhana + gud"),
                dinner = tr(lang, "Warm vegetable khichdi with ghee & haldi milk", "सब्ज़ी खिचड़ी + हल्दी वाला दूध", "Warm veg khichdi + haldi milk"),
                supplementTip = tr(lang, "Take doctor-prescribed Folic Acid 400mcg daily.", "डॉक्टर की बताई फॉलिक एसिड 400mcg रोज़ लें।", "Doctor ki Folic Acid roz lein.")
            )
            CyclePhase.FOLLICULAR -> FertilityDietPlan(
                phaseTitle = phase.label(lang),
                seedCyclingNote = tr(
                    lang,
                    "Follicular Boost: 1 tbsp ground Flaxseed + Pumpkin seeds in smoothie or curd.",
                    "फॉलिक्युलर सहारा: दही या स्मूदी में पिसी अलसी व कद्दू के बीज।",
                    "Dahi ya smoothie mein pisi alsi aur pumpkin seeds lein.",
                    "फॉलिक्युलर टप्प्यात दह्यासोबत जवस व भोपळ्याच्या बिया घ्या.",
                    "ফলিকুলার পর্যায়ে দইয়ের সাথে তিসি ও কুমড়োর বীজ খান।",
                    "கருமுட்டை வளர்ச்சிக்கு தயிருடன் ஆளி & பூசணி விதைகள் சேர்க்கவும்."
                ),
                morning = tr(lang, "Soaked 5 almonds + 2 walnuts + warm water", "5 भीगे बादाम + 2 अखरोट + गुनगुना पानी", "5 badam + 2 akhrot + warm water"),
                breakfast = if (isVeg) tr(lang, "Sprouts chaat + paneer bhurji / oats with berries", "अंकुरित मूंग चाट + पनीर भुर्जी / ओट्स", "Sprouts + paneer / oats")
                else tr(lang, "2 boiled eggs + avocado/paneer toast + fruit", "2 उबले अंडे + टोस्ट + ताज़ा फल", "2 boiled eggs + fruit"),
                lunch = tr(lang, "Rajma/Chana + brown rice or millet roti + greens", "राजमा/छोले + ब्राउन राइस या बाजरा रोटी + हरी सब्ज़ी", "Rajma/Chana + millet roti + greens"),
                eveningSnack = tr(lang, "Pomegranate / citrus bowl + pumpkin seeds", "अनार या संतरा + कद्दू के बीज", "Anaar + pumpkin seeds"),
                dinner = tr(lang, "Paneer/tofu stir-fry or dal-tadka + lauki/tinda", "पनीर/दाल तड़का + लौकी-तोरई की सब्ज़ी + 2 रोटी", "Dal + lauki/sabzi + 2 roti"),
                supplementTip = tr(lang, "Folate + Iron + Vitamin D as advised by your doctor.", "डॉक्टर की सलाह से फोलेट, आयरन व विटामिन D लें।", "Doctor advise ke anusar Folate & Vitamin D lein.")
            )
            CyclePhase.OVULATION -> FertilityDietPlan(
                phaseTitle = phase.label(lang),
                seedCyclingNote = tr(
                    lang,
                    "Ovulation Zinc & Hydration: Pumpkins seeds, coconut water & electrolyte-rich fluids improve cervical mucus quality.",
                    "ओव्यूलेशन टिप: नारियल पानी, कद्दू के बीज और भरपूर पानी सर्वाइकल म्यूकस को बेहतर बनाते हैं।",
                    "Nariyal paani, pumpkin seeds aur khoob paani cervical mucus ke liye best hain.",
                    "नारळपाणी, भोपळ्याच्या बिया व भरपूर पाणी सर्व्हायकल म्युकससाठी उत्तम आहे.",
                    "ডাবের জল, কুমড়োর বীজ ও পর্যাপ্ত জল সার্ভিক্যাল মিউকাস ভালো রাখে।",
                    "இளநீர், பூசணி விதைகள் மற்றும் அதிக தண்ணீர் கருவுறுதலுக்கு உதவும்."
                ),
                morning = tr(lang, "Fresh coconut water + soaked chia/pumpkin seeds", "ताज़ा नारियल पानी + भीगे चिया/कद्दू के बीज", "Coconut water + chia seeds"),
                breakfast = if (isVeg) tr(lang, "Besan vegetable chilla + mint chutney + curd", "बेसन वेजिटेबल चीला + पुदीना चटनी + दही", "Besan chilla + dahi")
                else tr(lang, "2 egg omelette with spinach & bell peppers", "पालक-शिमला मिर्च अंडा ऑमलेट + टोस्ट", "Palak egg omelette + toast"),
                lunch = tr(lang, "Quinoa/roti + mixed dal + broccoli/bhindi + buttermilk", "दाल + भिंडी/ब्रोकली + रोटी + छाछ", "Dal + bhindi/broccoli + chhaach"),
                eveningSnack = tr(lang, "Walnuts + fresh berries or guava", "अखरोट + अमरूद या बेरीज़", "Walnuts + amrood"),
                dinner = tr(lang, "Light moong dal soup + sautéed veggies + phulka", "हल्का मूंग दाल सूप + हल्की भुनी सब्ज़ी + रोटी", "Moong soup + veggies + roti"),
                supplementTip = tr(lang, "Drink 8–10 glasses of water today for fertile cervical mucus.", "आज 8–10 गिलास पानी ज़रूर पिएं।", "Aaj 8–10 glass paani zaroor piyein.")
            )
            CyclePhase.LUTEAL -> FertilityDietPlan(
                phaseTitle = phase.label(lang),
                seedCyclingNote = tr(
                    lang,
                    "Seed Cycling Day 15–28: 1 tbsp Sunflower seeds + 1 tbsp Sesame seeds (zinc & selenium for luteal support).",
                    "सीड साइकलिंग (दिन 15–28): 1 चम्मच सूरजमुखी + 1 चम्मच तिल के बीज (ल्यूटियल सहारे हेतु)।",
                    "Day 15-28: 1 chamach sunflower + 1 chamach sesame seeds lein.",
                    "ल्यूटियल टप्प्यात रोज १ चमचा सूर्यफूल आणि १ चमचा तीळ खा.",
                    "লুটিয়াল পর্যায়ে ১ চামচ সূর্যমুখী ও ১ চামচ তিলের বীজ খান।",
                    "லூட்டியல் நிலையில் சூரியகாந்தி & எள் விதைகள் சேர்த்துக் கொள்ளவும்."
                ),
                morning = tr(lang, "Warm water + 2 soaked walnuts + 1 date", "गुनगुना पानी + 2 भीगे अखरोट + 1 खजूर", "Warm water + walnuts + 1 khajoor"),
                breakfast = tr(lang, "Vegetable daliya / oats with banana & sunflower seeds", "वेज दलिया / ओट्स + केला व सूरजमुखी के बीज", "Veg daliya / oats + banana"),
                lunch = if (isVeg) tr(lang, "Sweet potato / roti + palak paneer + cucumber salad", "रोटी + पालक पनीर + खीरा सलाद + शकरकंद", "Roti + palak paneer + salad")
                else tr(lang, "Fish/egg bhurji + palak sabzi + 2 rotis", "अंडा/फिश + पालक सब्ज़ी + 2 रोटी", "Egg/fish + palak + 2 roti"),
                eveningSnack = tr(lang, "Chamomile or ginger herbal tea (no excess caffeine) + roasted chana", "बिना ज़्यादा कैफीन अदरक चाय + भुने चने", "Ginger herbal tea + bhuna chana"),
                dinner = tr(lang, "Warm yellow dal + bottle gourd + rice/roti + 10 min slow breathing", "अरहर/मूंग दाल + लौकी + रोटी + 10 मिनट शांत प्राणायाम", "Yellow dal + lauki + 10 min calm breathing"),
                supplementTip = tr(lang, "Continue Folic Acid daily, avoid self-medication, and sleep 7–8 hrs.", "फॉलिक एसिड जारी रखें, बिना डॉक्टर दवा न लें, 7–8 घंटे सोएं।", "Folic acid jaari rakhein aur 7-8 ghante soyein.")
            )
        }
    }

    fun getDailyFertilityQuestion(
        phase: CyclePhase,
        answeredTopicsToday: Set<String>,
        lang: AppLang
    ): DailyFertilityQuestion? {
        val candidates = buildList {
            if ("folic_today" !in answeredTopicsToday) {
                add(
                    DailyFertilityQuestion(
                        topicKey = "folic_today",
                        logType = "MEDICINE",
                        question = tr(
                            lang,
                            "Did you take your daily Folic Acid / prescribed fertility supplement today?",
                            "क्या आपने आज अपनी फॉलिक एसिड / डॉक्टर की बताई गोली ली?",
                            "Kya aapne aaj apni Folic Acid / supplement li?",
                            "तुम्ही आज फॉलिक ॲसिड किंवा डॉक्टरांची गोळी घेतली का?",
                            "আপনি কি আজ ফলিক অ্যাসিড বা নির্ধারিত ওষুধ খেয়েছেন?",
                            "இன்று ஃபோலிக் அமிலம் / மருந்து எடுத்துக் கொண்டீர்களா?"
                        ),
                        quickOptions = listOf(
                            tr(lang, "Yes, Taken", "हाँ, ले ली", "Haan, Le Li", "हो, घेतली", "হ্যাঁ, খেয়েছি", "ஆம், எடுத்தேன்"),
                            tr(lang, "Will Take Later", "थोड़ी देर में लूंगी", "Baad Mein Lungi", "नंतर घेईन", "পরে খাব", "பிறகு எடுப்பேன்")
                        )
                    )
                )
            }
            if ((phase == CyclePhase.FOLLICULAR || phase == CyclePhase.OVULATION) && "opk_today" !in answeredTopicsToday) {
                add(
                    DailyFertilityQuestion(
                        topicKey = "opk_today",
                        logType = "OPK",
                        question = tr(
                            lang,
                            "Did you check an Ovulation (OPK) strip today?",
                            "क्या आज आपने ओव्यूलेशन किट (OPK स्ट्रिप) जाँची?",
                            "Kya aaj aapne Ovulation (OPK) strip check ki?",
                            "आज तुम्ही ओव्हुलेशन किट (OPK) तपासले का?",
                            "আজ কি আপনি ওভুলেশন কিট (OPK) পরীক্ষা করেছেন?",
                            "இன்று OPK கருமுட்டை சோதனை செய்தீர்களா?"
                        ),
                        quickOptions = listOf(
                            tr(lang, "OPK: Peak / Dark+", "OPK: पीक / गहरी लाइन", "Peak / Dark+", "पीक / गडद रेष", "পিক / পজিটিভ", "உச்சம் / பாசிட்டிவ்"),
                            tr(lang, "OPK: High", "OPK: हाई", "High", "जास्त", "বেশি", "அதிகம்"),
                            tr(lang, "OPK: Negative", "OPK: निगेटिव", "Negative", "निगेटिव्ह", "নেগেটিভ", "நெகட்டிவ்")
                        )
                    )
                )
            }
            if ("bbt_today" !in answeredTopicsToday) {
                add(
                    DailyFertilityQuestion(
                        topicKey = "bbt_today",
                        logType = "SYMPTOM",
                        question = tr(
                            lang,
                            "How are you feeling physically & emotionally today?",
                            "आज आप शारीरिक और मानसिक रूप से कैसा महसूस कर रही हैं?",
                            "Aaj aap physically aur emotionally kaisa feel kar rahi hain?",
                            "आज तुम्हाला शारीरिक आणि मानसिक कसे वाटत आहे?",
                            "আজ শারীরিক ও মানসিকভাবে কেমন অনুভব করছেন?",
                            "இன்று உங்கள் உடல் மற்றும் மனநிலை எப்படி உள்ளது?"
                        ),
                        quickOptions = listOf(
                            tr(lang, "Calm & Energetic", "शांत व ऊर्जावान", "Calm & Fresh", "शांत व उत्साही", "শান্ত ও সতেজ", "அமைதி & சுறுசுறுப்பு"),
                            tr(lang, "Mild Cramps", "हल्का दर्द/ऐंठन", "Halka Dard", "सौम्य वेदना", "হালকা ব্যথা", "லேசான வலி"),
                            tr(lang, "Anxious / Tired", "थकान / तनाव", "Tired / Stress", "थकवा / ताण", "ক্লান্ত / চিন্তিত", "சோர்வு / பதற்றம்")
                        )
                    )
                )
            }
        }
        return candidates.firstOrNull()
    }

    val iuiStages = listOf(
        TreatmentStageTemplate(1, "Initial Consultation", "प्रारंभिक परामर्श", "Doctor reviews fertility history & baseline plan.", "डॉक्टर आपकी हिस्ट्री और योजना की समीक्षा करते हैं।"),
        TreatmentStageTemplate(2, "Medical Evaluation", "मेडिकल जांच", "Hormone panel, AMH, ultrasound & partner tests.", "हार्मोन टेस्ट, AMH, अल्ट्रासाउंड व पार्टनर जांच।"),
        TreatmentStageTemplate(3, "Cycle Monitoring", "साइकिल मॉनिटरिंग", "Tracking natural or medicated menstrual cycle.", "पीरियड साइकिल की निगरानी।"),
        TreatmentStageTemplate(4, "Follicular Monitoring", "फॉलिक्युलर मॉनिटरिंग", "Serial ultrasounds to observe follicle growth.", "फॉलिकल की वृद्धि देखने के लिए अल्ट्रासाउंड।"),
        TreatmentStageTemplate(5, "Doctor-Prescribed Medication", "डॉक्टर द्वारा निर्धारित दवा", "Take only medicines prescribed by your doctor.", "केवल डॉक्टर द्वारा बताई गई दवाइयां ही लें।"),
        TreatmentStageTemplate(6, "Trigger Injection Record", "ट्रिगर इंजेक्शन रिकॉर्ड", "Log clinic-scheduled trigger timing.", "क्लिनिक द्वारा तय ट्रिगर इंजेक्शन का समय दर्ज करें।"),
        TreatmentStageTemplate(7, "IUI Procedure", "IUI प्रक्रिया", "Scheduled intrauterine insemination visit.", "निर्धारित IUI प्रक्रिया।"),
        TreatmentStageTemplate(8, "Follow-up", "फॉलो-अप", "Post-procedure support & doctor instructions.", "प्रक्रिया के बाद आराम व डॉक्टर के निर्देश।"),
        TreatmentStageTemplate(9, "Pregnancy Test", "प्रेग्नेंसी टेस्ट", "Beta-hCG or clinic test on recommended date.", "डॉक्टर की बताई तारीख पर टेस्ट।"),
        TreatmentStageTemplate(10, "Doctor Review", "डॉक्टर समीक्षा", "Discuss results and next clinical steps.", "परिणाम व आगे के कदमों पर डॉक्टर से चर्चा।")
    )

    val ivfStages = listOf(
        TreatmentStageTemplate(1, "Initial Consultation", "प्रारंभिक परामर्श", "Specialist review of fertility goals & reports.", "फर्टिलिटी विशेषज्ञ द्वारा रिपोर्ट व योजना की समीक्षा।"),
        TreatmentStageTemplate(2, "Pre-treatment Evaluation", "प्री-ट्रीटमेंट मूल्यांकन", "Baseline blood, hormone, uterine & semen tests.", "हार्मोन, अल्ट्रासाउंड और सीमन विश्लेषण जांच।"),
        TreatmentStageTemplate(3, "Ovarian Stimulation", "ओवेरियन स्टिमुलेशन", "Doctor-prescribed hormone schedule & daily tracking.", "डॉक्टर द्वारा तय दवा शेड्यूल और ट्रैकिंग।"),
        TreatmentStageTemplate(4, "Follicular Monitoring", "फॉलिक्युलर मॉनिटरिंग", "Ultrasound & estradiol monitoring visits.", "अल्ट्रासाउंड और हार्मोन मॉनिटरिंग।"),
        TreatmentStageTemplate(5, "Egg Retrieval", "एग रिट्रीवल", "Clinic procedure record & recovery check.", "क्लिनिक प्रक्रिया रिकॉर्ड और रिकवरी देखभाल।"),
        TreatmentStageTemplate(6, "Fertilization", "फर्टिलाइजेशन अपडेट", "Lab update recorded as shared by clinic.", "क्लिनिक द्वारा साझा लैब अपडेट।"),
        TreatmentStageTemplate(7, "Embryo Development Updates", "भ्रूण विकास अपडेट", "Day 3 / Day 5 updates documented with notes.", "डे 3 / डे 5 विकास नोट्स सुरक्षित रखें।"),
        TreatmentStageTemplate(8, "Embryo Transfer", "एम्ब्रियो ट्रांसफर", "Fresh or frozen transfer visit & notes.", "एम्ब्रियो ट्रांसफर की तारीख और निर्देश।"),
        TreatmentStageTemplate(9, "Post-transfer Care", "ट्रांसफर के बाद देखभाल", "Prescribed support medicines & gentle rest.", "डॉक्टर की दवा और हल्का आराम।"),
        TreatmentStageTemplate(10, "Pregnancy Testing", "प्रेग्नेंसी टेस्टिंग", "Clinic-scheduled Beta-hCG test.", "निर्धारित समय पर बीटा-hCG टेस्ट।"),
        TreatmentStageTemplate(11, "Follow-up", "फॉलो-अप", "Doctor review of outcome & next journey.", "परिणाम और आगे की यात्रा पर डॉक्टर से परामर्श।")
    )

    val fetStages = listOf(
        TreatmentStageTemplate(
            order = 1,
            titleEn = "Cryo & FET Consultation",
            titleHi = "क्रायो व FET परामर्श",
            infoEn = "Doctor reviews frozen embryo grade & uterine readiness plan.",
            infoHi = "डॉक्टर फ्रोजन एम्ब्रियो ग्रेड और गर्भाशय तैयारी योजना की समीक्षा करते हैं।",
            titleHinglish = "Cryo & FET Consultation",
            titleMr = "क्रायो व FET सल्लामसलत",
            titleBn = "ক্রায়ো ও FET পরামর্শ",
            titleTa = "உறை கரு & FET ஆலோசனை",
            infoHinglish = "Doctor frozen embryo grade aur FET plan review karte hain.",
            infoMr = "डॉक्टर फ्रोझन भ्रूण ग्रेड व गर्भाशय तयारी तपासतात.",
            infoBn = "ডাক্তার ফ্রোজেন ভ্রূণ ও জরায়ু প্রস্তুতি পর্যালোচনা করেন।",
            infoTa = "மருத்துவர் உறைந்த கரு தரம் மற்றும் FET திட்டத்தை மதிப்பாய்வு செய்வார்."
        ),
        TreatmentStageTemplate(
            order = 2,
            titleEn = "Baseline Suppression Check",
            titleHi = "बेसलाइन जांच (डे 2 स्कैन)",
            infoEn = "Day 2/3 ultrasound & hormone check before lining preparation.",
            infoHi = "लाइनिंग तैयारी से पहले डे 2/3 अल्ट्रासाउंड व हार्मोन जांच।",
            titleHinglish = "Baseline Scan Check",
            titleMr = "बेसलाइन तपासणी",
            titleBn = "বেসলাইন স্ক্যান পরীক্ষা",
            titleTa = "அடிப்படை ஸ்கேன் பரிசோதனை",
            infoHinglish = "Lining preparation se pehle Day 2/3 ultrasound aur hormone test.",
            infoMr = "आवरण तयारीपूर्वी दिवस २/३ सोनोग्राफी व हार्मोन तपासणी.",
            infoBn = "স্তর প্রস্তুতির আগে দিন ২/৩ আল্ট্রাসাউন্ড ও হরমোন টেস্ট।",
            infoTa = "கருப்பை உள்வரி தயாரிப்புக்கு முன் நாள் 2/3 ஸ்கேன் & ஹார்மோன் சோதனை."
        ),
        TreatmentStageTemplate(
            order = 3,
            titleEn = "Estrogen Lining Preparation",
            titleHi = "एस्ट्रोजेन लाइनिंग तैयारी",
            infoEn = "Doctor-prescribed estrogen tablets/gels/patches to build lining.",
            infoHi = "गर्भाशय की परत तैयार करने के लिए डॉक्टर द्वारा तय एस्ट्रोजेन दवा।",
            titleHinglish = "Estrogen Lining Prep",
            titleMr = "इस्ट्रोजेन आवरण तयारी",
            titleBn = "ইস্ট্রোজেন লাইনিং প্রস্তুতি",
            titleTa = "ஈஸ்ட்ரோஜன் உள்வரி தயாரிப்பு",
            infoHinglish = "Lining badhane ke liye clinic-prescribed estrogen tablets ya patches.",
            infoMr = "गर्भाशयाचे आवरण तयार करण्यासाठी डॉक्टरांचे इस्ट्रोजेन औषध.",
            infoBn = "জরায়ুর স্তর তৈরিতে চিকিৎসকের দেওয়া ইস্ট্রোজেন ওষুধ।",
            infoTa = "கருப்பை உள்வரி வளர்ச்சிக்காக மருத்துவர் பரிந்துரைத்த ஈஸ்ட்ரோஜன்."
        ),
        TreatmentStageTemplate(
            order = 4,
            titleEn = "Endometrial Lining & Hormone Scan",
            titleHi = "एंडोमेट्रियल लाइनिंग व हार्मोन जांच",
            infoEn = "Ultrasound measuring lining thickness (mm), trilaminar pattern & E2/P4.",
            infoHi = "सोनोग्राफी द्वारा लाइनिंग की मोटाई (mm), पैटर्न व E2/P4 जांच।",
            titleHinglish = "Lining (ET mm) & P4 Scan",
            titleMr = "एंडोमेट्रियल आवरण स्कॅन",
            titleBn = "এন্ডোমেট্রিয়াল লাইনিং স্ক্যান",
            titleTa = "உள்வரி தடிமன் & ஹார்மோன் ஸ்கேன்",
            infoHinglish = "Ultrasound mein ET lining thickness (mm) aur trilaminar pattern dekha jata hai.",
            infoMr = "सोनोग्राफीत आवरणाची जाडी (mm) व ट्रायलॅमिनर पॅटर्न तपासला जातो.",
            infoBn = "আল্ট্রাসাউন্ডে জরায়ুর স্তরের পুরুত্ব (mm) ও ধরন দেখা হয়।",
            infoTa = "அல்ட்ராசவுண்டில் உள்வரி தடிமன் (mm) மற்றும் ஹார்மோன் நிலை சரிபார்க்கப்படும்."
        ),
        TreatmentStageTemplate(
            order = 5,
            titleEn = "Progesterone Start & Window",
            titleHi = "प्रोजेस्टेरोन शुरुआत (इम्प्लांटेशन विंडो)",
            infoEn = "Clinic locks exact first progesterone dose timing before embryo thaw.",
            infoHi = "एम्ब्रियो थॉ से पहले क्लिनिक प्रोजेस्टेरोन शुरू करने का सटीक समय तय करता है।",
            titleHinglish = "Progesterone Initiation",
            titleMr = "प्रोजेस्टेरॉन सुरुवात",
            titleBn = "প্রজেস্টেরন শুরু",
            titleTa = "புரோஜெஸ்ட்டிரோன் தொடக்கம்",
            infoHinglish = "Thaw se pehle exact progesterone start time clinic fix karta hai.",
            infoMr = "भ्रूण थॉ करण्यापूर्वी क्लिनिक प्रोजेस्टेरॉनची अचूक वेळ ठरवते.",
            infoBn = "ভ্রূণ থ-এর আগে ক্লিনিক প্রজেস্টেরন শুরুর সঠিক সময় ঠিক করে।",
            infoTa = "கரு உருகுவதற்கு முன் புரோஜெஸ்ட்டிரோன் தொடங்கும் சரியான நேரம் நிர்ணயிக்கப்படும்."
        ),
        TreatmentStageTemplate(
            order = 6,
            titleEn = "Frozen Embryo Transfer",
            titleHi = "फ्रोजन एम्ब्रियो ट्रांसफर (FET)",
            infoEn = "Lab thaws frozen blastocyst and gentle ultrasound-guided transfer.",
            infoHi = "लैब में फ्रोजन एम्ब्रियो थॉ कर अल्ट्रासाउंड की मदद से ट्रांसफर।",
            titleHinglish = "Embryo Thaw & FET Transfer",
            titleMr = "फ्रोझन भ्रूण ट्रान्सफर",
            titleBn = "ফ্রোজেন ভ্রূণ ট্রান্সফার",
            titleTa = "உறை கரு பரிமாற்றம் (FET)",
            infoHinglish = "Lab frozen embryo thaw karti hai aur gentle transfer hota hai.",
            infoMr = "लॅब फ्रोझन भ्रूण थॉ करून शांतपणे गर्भाशयात ट्रान्सफर करते.",
            infoBn = "ল্যাব ফ্রোজেন ভ্রূণ থ করে আল্ট্রাসাউন্ডের সাহায্যে ট্রান্সফার করে।",
            infoTa = "ஆய்வகத்தில் உறைந்த கரு தயார் செய்யப்பட்டு மென்மையாக பரிமாற்றம் செய்யப்படும்."
        ),
        TreatmentStageTemplate(
            order = 7,
            titleEn = "Post-FET Luteal Support",
            titleHi = "FET के बाद ल्यूटियल देखभाल",
            infoEn = "Continue clinic estrogen/progesterone doses steadily & rest calmly.",
            infoHi = "ट्रांसफर के बाद डॉक्टर की एस्ट्रोजेन/प्रोजेस्टेरोन दवा समय पर जारी रखें।",
            titleHinglish = "Post-FET Luteal Support",
            titleMr = "FET नंतरची काळजी",
            titleBn = "FET পরবর্তী লুটিয়াল যত্ন",
            titleTa = "FET பிந்தைய ஆதரவு பராமரிப்பு",
            infoHinglish = "Clinic ki estrogen aur progesterone doses time par jaari rakhein.",
            infoMr = "क्लिनिकची इस्ट्रोजेन व प्रोजेस्टेरॉन औषधे वेळेवर घ्या आणि विश्रांती घ्या.",
            infoBn = "ক্লিনিকের দেওয়া ইস্ট্রোজেন ও প্রজেস্টেরন সময়মতো চালিয়ে যান।",
            infoTa = "மருத்துவர் பரிந்துரைத்த ஈஸ்ட்ரோஜன், புரோஜெஸ்ட்டிரோன் மருந்துகளைத் தொடரவும்."
        ),
        TreatmentStageTemplate(
            order = 8,
            titleEn = "Beta-hCG & Follow-up",
            titleHi = "बीटा-hCG टेस्ट व फॉलो-अप",
            infoEn = "Clinic-scheduled Beta-hCG blood test and doctor review of next steps.",
            infoHi = "निर्धारित दिन बीटा-hCG ब्लड टेस्ट और डॉक्टर द्वारा आगे का मार्गदर्शन।",
            titleHinglish = "Beta-hCG Test & Review",
            titleMr = "बीटा-hCG चाचणी व आढावा",
            titleBn = "বিটা-hCG টেস্ট ও পর্যালোচনা",
            titleTa = "பீட்டா-hCG பரிசோதனை & ஆலோசனை",
            infoHinglish = "Scheduled Beta-hCG blood test aur doctor review.",
            infoMr = "नियोजित बीटा-hCG रक्त चाचणी आणि डॉक्टरांचा आढावा.",
            infoBn = "নির্ধারিত দিনে বিটা-hCG রক্ত পরীক্ষা ও ডাক্তারের পরামর্শ।",
            infoTa = "திட்டமிட்ட பீட்டா-hCG ரத்தப் பரிசோதனை மற்றும் மருத்துவர் ஆலோசனை."
        )
    )

    fun stagesFor(treatmentType: String): List<TreatmentStageTemplate> = when {
        treatmentType.equals("IUI", ignoreCase = true) -> iuiStages
        treatmentType.equals("FET", ignoreCase = true) -> fetStages
        else -> ivfStages
    }

    fun computeTreatmentProgress(
        treatmentType: String,
        currentStage: String,
        treatmentStartDateStr: String,
        ivfLogs: List<DailyLog>
    ): TreatmentProgressSummary {
        val type = when {
            treatmentType.equals("IUI", ignoreCase = true) -> "IUI"
            treatmentType.equals("FET", ignoreCase = true) -> "FET"
            else -> "IVF"
        }
        val stages = stagesFor(type)
        val idx = stages.indexOfFirst { it.titleEn.equals(currentStage.trim(), ignoreCase = true) }
            .takeIf { it >= 0 } ?: 0
        val startDate = DateUtilsCompat.parseIso(treatmentStartDateStr)
        val cycleDays = if (startDate != null) {
            ((DateUtilsCompat.daysBetween(treatmentStartDateStr.trim(), Date()) ?: 0) + 1).coerceAtLeast(1)
        } else {
            null
        }
        val injections = ivfLogs.count {
            it.logType.equals("INJECTION", ignoreCase = true) || it.logType.equals("MEDICINE", ignoreCase = true)
        }
        val scans = ivfLogs.count {
            it.logType.equals("SCAN_FOLLICLE", ignoreCase = true) ||
                it.logType.equals("BETA_HCG", ignoreCase = true) ||
                it.logType.equals("HORMONE", ignoreCase = true)
        }

        val procedureLog = ivfLogs
            .filter {
                it.logType.equals("STAGE_UPDATE", ignoreCase = true) &&
                    (it.title.contains("Transfer", ignoreCase = true) ||
                        it.title.contains("IUI Procedure", ignoreCase = true))
            }
            .sortedByDescending { it.dateStr }
            .firstOrNull()
        val daysSinceProc = procedureLog?.let { log ->
            DateUtilsCompat.daysBetween(log.dateStr, Date())?.coerceAtLeast(0)
        }

        return TreatmentProgressSummary(
            treatmentType = type,
            stageIndex = idx,
            totalStages = stages.size,
            currentStageTitle = stages[idx].titleEn,
            cycleDayCount = cycleDays,
            completionFraction = ((idx + 1).toFloat() / stages.size.toFloat()).coerceIn(0.08f, 1f),
            loggedInjectionsCount = injections,
            loggedScansCount = scans,
            daysSinceTransferOrIui = daysSinceProc
        )
    }

    fun encodeFollicleScanDetails(
        leadMm: String,
        rightOvary: String,
        leftOvary: String,
        liningMm: String,
        liningPattern: String,
        extraNote: String
    ): String {
        fun clean(v: String) = v.replace("|", "/").replace("=", ":").trim()
        return "lead=${clean(leadMm)}|right=${clean(rightOvary)}|left=${clean(leftOvary)}|lining=${clean(liningMm)}|pattern=${clean(liningPattern)}|note=${clean(extraNote)}"
    }

    fun extractFollicleAndHormoneMetrics(ivfLogs: List<DailyLog>): List<FollicleHormoneMetric> {
        return ivfLogs
            .filter {
                it.logType.equals("SCAN_FOLLICLE", ignoreCase = true) ||
                    it.logType.equals("BETA_HCG", ignoreCase = true) ||
                    it.logType.equals("HORMONE", ignoreCase = true) ||
                    it.metricValue.contains("mm", ignoreCase = true) ||
                    it.metricValue.contains("hcg", ignoreCase = true)
            }
            .mapNotNull { log ->
                val raw = "${log.metricValue} ${log.details}".trim()
                val numMatch = Regex("(\\d{1,5}(?:\\.\\d{1,2})?)").find(raw)
                val value = numMatch?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: return@mapNotNull null
                val kind = when {
                    log.logType.equals("BETA_HCG", ignoreCase = true) ||
                        raw.contains("hcg", ignoreCase = true) ||
                        raw.contains("miu", ignoreCase = true) -> "BETA_HCG"
                    log.logType.equals("HORMONE", ignoreCase = true) -> "HORMONE"
                    else -> "SCAN"
                }
                val segMap = if (log.details.contains("=")) {
                    log.details.split("|").mapNotNull { seg ->
                        val idx = seg.indexOf('=')
                        if (idx > 0) seg.substring(0, idx).trim().lowercase(Locale.US) to seg.substring(idx + 1).trim() else null
                    }.toMap()
                } else emptyMap()
                val liningVal = segMap["lining"]?.let { Regex("(\\d{1,2}(?:\\.\\d{1,2})?)").find(it)?.groupValues?.getOrNull(1)?.toFloatOrNull() }
                    ?: Regex("(?:lining|et)\\s*[:=-]?\\s*(\\d{1,2}(?:\\.\\d{1,2})?)\\s*mm", RegexOption.IGNORE_CASE)
                        .find(raw)?.groupValues?.getOrNull(1)?.toFloatOrNull()
                val noteDisplay = segMap["note"]?.ifBlank { null } ?: log.details.ifBlank { log.title }
                FollicleHormoneMetric(
                    dateStr = log.dateStr,
                    kind = kind,
                    primaryValue = value,
                    label = log.metricValue.ifBlank { "${value.toInt()}" },
                    note = noteDisplay,
                    leftOvarySummary = segMap["left"].orEmpty(),
                    rightOvarySummary = segMap["right"].orEmpty(),
                    liningMm = liningVal,
                    liningPattern = segMap["pattern"].orEmpty()
                )
            }
            .sortedBy { it.dateStr }
            .takeLast(12)
    }

    fun computeBetaHcgDoublingSummary(ivfLogs: List<DailyLog>): BetaHcgDoublingSummary? {
        val betas = ivfLogs
            .filter {
                it.logType.equals("BETA_HCG", ignoreCase = true) ||
                    it.metricValue.contains("hcg", ignoreCase = true) ||
                    it.metricValue.contains("miu", ignoreCase = true)
            }
            .mapNotNull { log ->
                val raw = "${log.metricValue} ${log.details}".trim()
                val v = Regex("(\\d{1,6}(?:\\.\\d{1,2})?)").find(raw)?.groupValues?.getOrNull(1)?.toFloatOrNull()
                    ?: return@mapNotNull null
                val d = DateUtilsCompat.parseIso(log.dateStr) ?: return@mapNotNull null
                Triple(log.dateStr.trim(), d.time, v)
            }
            .sortedBy { it.second }
        val latest = betas.lastOrNull() ?: return null
        val prev = betas.dropLast(1).lastOrNull()
        if (prev == null || prev.third <= 0f) {
            return BetaHcgDoublingSummary(
                latestValue = latest.third,
                latestDateStr = latest.first,
                previousValue = null,
                previousDateStr = null,
                hoursBetween = null,
                changePercent = null,
                doublingTimeHours = null,
                isRising = false
            )
        }
        val hrs = (((latest.second - prev.second) / 3_600_000L).toInt()).coerceAtLeast(24)
        val pct = ((latest.third - prev.third) / prev.third) * 100f
        val rising = latest.third > prev.third
        val dblHrs = if (rising && hrs > 0) {
            val ratio = (latest.third / prev.third).toDouble()
            (hrs.toDouble() * kotlin.math.ln(2.0) / kotlin.math.ln(ratio)).toFloat().coerceIn(8f, 360f)
        } else null
        return BetaHcgDoublingSummary(
            latestValue = latest.third,
            latestDateStr = latest.first,
            previousValue = prev.third,
            previousDateStr = prev.first,
            hoursBetween = hrs,
            changePercent = pct,
            doublingTimeHours = dblHrs,
            isRising = rising
        )
    }

    fun getTreatmentDietPlan(
        stageOrder: Int,
        isVeg: Boolean,
        lang: AppLang,
        treatmentType: String = "IVF"
    ): TreatmentDietPlan {
        if (treatmentType.equals("FET", ignoreCase = true) && stageOrder <= 5) {
            return TreatmentDietPlan(
                phaseLabel = tr(
                    lang,
                    "FET Endometrial Lining & Warmth Plan",
                    "FET गर्भाशय लाइनिंग तैयारी डाइट",
                    "FET Lining Prep Diet",
                    "FET आवरण तयारी आहार",
                    "FET লাইনিং প্রস্তুতি ডায়েট",
                    "FET கருப்பை உள்வரி உணவு"
                ),
                hydrationTargetGlasses = 9,
                proteinFocusNote = tr(
                    lang,
                    "Warm nourishing meals, pomegranate/beetroot antioxidants, folate greens & Brazil/walnut selenium gently support uterine blood flow while following clinic estrogen/progesterone.",
                    "गर्म ताज़ा भोजन, अनार/चुकंदर, हरी पत्तेदार सब्ज़ियां और अखरोट गर्भाशय की लाइनिंग व रक्त प्रवाह में सहायक हैं।",
                    "Garam ghar ka khana, anaar/chukandar, hari sabzi aur akhrot lining prep ke liye acche hain.",
                    "गरम ताजे अन्न, डाळिंब/बीट, पालेभाज्या व अक्रोड गर्भाशय आवरण तयार ठेवतात.",
                    "গরম তাজা খাবার, বেদানা/বিট ও আখরোট জরায়ুর রক্তসঞ্চালনে সাহায্য করে।",
                    "சூடான சத்தான உணவு, மாதுளை, பீட்ரூட் மற்றும் வால்நட் கருப்பை உள்வரி வளர்ச்சிக்கு உதவும்."
                ),
                morning = tr(lang, "Warm water + 5 soaked almonds, 2 walnuts & 1 cup pomegranate", "गुनगुना पानी + 5 भीगे बादाम, 2 अखरोट व अनार", "Warm water + badam, akhrot & anaar"),
                breakfast = if (isVeg) tr(lang, "Beetroot-spinach moong chilla + curd & sesame/flaxseed pinch", "चुकंदर-पालक मूंग चीला + दही", "Beetroot-palak moong chilla + dahi")
                else tr(lang, "2 boiled eggs + spinach toast + pomegranate bowl", "2 उबले अंडे + पालक टोस्ट + अनार", "2 eggs + palak toast + anaar"),
                lunch = if (isVeg) tr(lang, "2 phulkas, palak/masoor dal, paneer & lightly spiced veggies", "2 रोटी, पालक-मसूर दाल, पनीर व हरी सब्ज़ी", "2 roti, palak dal, paneer & sabzi")
                else tr(lang, "Grilled fish/chicken + warm dal + spinach + 2 rotis", "ग्रिल्ड चिकन/फिश + दाल + पालक + 2 रोटी", "Chicken/fish + dal + palak + 2 roti"),
                eveningSnack = tr(lang, "Roasted makhana + ginger/chamomile warm drink + pumpkin seeds", "भुना मखाना + कद्दू के बीज + अदरक का गर्म पेय", "Makhana + pumpkin seeds + warm drink"),
                dinner = tr(lang, "Warm vegetable khichdi with ghee & gentle 10-min breathing", "गर्म घी वाली वेज खिचड़ी व 10 मिनट शांत प्राणायाम", "Warm veg khichdi + 10 min calm breathing"),
                safetyReminder = tr(
                    lang,
                    "Never skip or shift clinic-prescribed estrogen/progesterone timing during FET lining preparation.",
                    "FET लाइनिंग तैयारी के दौरान क्लिनिक की तय एस्ट्रोजेन/प्रोजेस्टेरोन दवा का समय न बदलें।"
                )
            )
        }
        return when {
            stageOrder <= 4 -> TreatmentDietPlan(
                phaseLabel = tr(
                    lang,
                    "Stimulation & Follicle Support",
                    "स्टिमुलेशन व फॉलिकल सपोर्ट डाइट",
                    "Stimulation & Follicle Support",
                    "फॉलिकल वाढ आहार",
                    "স্টিমুলেশন ও ফলিকল ডায়েট",
                    "தூண்டல் & கருமுட்டை வளர்ச்சி உணவு"
                ),
                hydrationTargetGlasses = 10,
                proteinFocusNote = tr(
                    lang,
                    "High protein + ORS/coconut water hydration helps support ovarian response and comfort during stimulation (follow clinic fluid limits if advised).",
                    "अधिक प्रोटीन व नारियल पानी/ओआरएस स्टिमुलेशन के दौरान शरीर को आराम और संतुलन देते हैं।",
                    "High protein aur coconut water/ORS stimulation ke time comfort dete hain.",
                    "उच्च प्रथिने आणि नारळपाणी या टप्प्यात आराम व ताकद देतात.",
                    "উচ্চ প্রোটিন ও ডাবের জল স্টিমুলেশনের সময় শরীর সুস্থ রাখে।",
                    "அதிக புரதம் மற்றும் இளநீர் இந்த நிலையில் உடலுக்கு ஆற்றல் தரும்."
                ),
                morning = tr(lang, "Electrolyte/coconut water + 5 soaked almonds & 2 walnuts", "नारियल पानी या हल्का नींबू-नमक पानी + 5 भीगे बादाम व 2 अखरोट", "Coconut water + 5 soaked almonds & 2 walnuts"),
                breakfast = if (isVeg) tr(lang, "Paneer bhurji / moong dal chilla with curd", "पनीर भुर्जी या मूंग दाल चीला + दही", "Paneer bhurji / moong chilla + dahi")
                else tr(lang, "2 boiled egg whites + vegetable oats / toast", "2 उबले अंडे + वेजिटेबल ओट्स", "2 boiled eggs + veg oats"),
                lunch = if (isVeg) tr(lang, "Soya/paneer/rajma bowl, 2 rotis, spinach sabzi & buttermilk", "राजमा/सोया/पनीर, 2 रोटी, पालक सब्ज़ी व छाछ", "Rajma/paneer, 2 roti, palak sabzi & chhaach")
                else tr(lang, "Grilled chicken/fish + dal + brown rice/roti + salad", "ग्रिल्ड चिकन/फिश + दाल + रोटी + सलाद", "Chicken/fish + dal + roti + salad"),
                eveningSnack = tr(lang, "Roasted makhana + chaas / fruit (guava or pomegranate)", "भुना मखाना + छाछ / अनार", "Roasted makhana + chaas / anaar"),
                dinner = tr(lang, "Warm dal khichdi or mixed vegetable soup + 2 phulkas", "गर्म दाल खिचड़ी या मिक्स वेज सूप + 2 रोटी", "Warm dal khichdi + veggies + 2 roti"),
                safetyReminder = tr(
                    lang,
                    "Follow only clinic-prescribed hormone timings. Contact your IVF clinic immediately if sudden bloating, severe tummy pain, or shortness of breath appears.",
                    "केवल क्लिनिक द्वारा बताए समय पर ही दवा/इंजेक्शन लें। अचानक पेट फूलने, तेज दर्द या सांस फूलने पर तुरंत क्लिनिक से संपर्क करें।"
                )
            )
            stageOrder in 5..7 -> TreatmentDietPlan(
                phaseLabel = tr(
                    lang,
                    "Retrieval & Lab Wait Recovery",
                    "रिट्रीवल / प्रक्रिया रिकवरी आहार",
                    "Retrieval & Lab Recovery",
                    "रिट्रीव्हल नंतरचा आहार",
                    "রিট্রিভাল ও ল্যাব অপেক্ষা ডায়েট",
                    "சிகிச்சைக்குப் பிந்தைய மீட்பு உணவு"
                ),
                hydrationTargetGlasses = 10,
                proteinFocusNote = tr(
                    lang,
                    "Prioritize electrolyte drinks, small protein-rich meals & gentle fiber to prevent post-procedure constipation or bloating.",
                    "प्रक्रिया के बाद कब्ज़ और सूजन से बचने के लिए इलेक्ट्रोलाइट पानी, हल्का प्रोटीन व फाइबर भोजन लें।",
                    "Procedure ke baad bloating se bachne ke liye ORS, protein aur halka fiber lein.",
                    "प्रक्रियेनंतर इलेक्ट्रोलाइट्स, हलके प्रथिने व फायबर घ्या.",
                    "প্রক্রিয়ার পর ইলেক্ট্রোলাইট ও সহজপাচ্য প্রোটিন খাবার খান।",
                    "பரிசோதனைக்குப் பின் நீர்ச்சத்து, நார்ச்சத்து மற்றும் எளிய புரத உணவுகள் எடுக்கவும்."
                ),
                morning = tr(lang, "Warm ORS/jeera water + 4 soaked raisins", "ओआरएस या गुनगुना जीरा पानी + 4 भीगी किशमिश", "Warm ORS/jeera water + 4 raisins"),
                breakfast = if (isVeg) tr(lang, "Soft upma / vegetable daliya + roasted nuts", "सॉफ्ट उपमा / वेजिटेबल दलिया + मेवे", "Soft upma / daliya + nuts")
                else tr(lang, "Scrambled eggs / moong soup + toast", "अंडा भुर्जी / मूंग सूप + टोस्ट", "Egg bhurji / moong soup + toast"),
                lunch = tr(lang, "Warm moong dal, bottle gourd/tinda sabzi, rice + curd", "मूंग दाल, लौकी-तोरई की सब्ज़ी, चावल व दही", "Moong dal, lauki sabzi, rice & dahi"),
                eveningSnack = tr(lang, "Fresh coconut water + papaya-free soft fruit (banana/apple)", "ताज़ा नारियल पानी + सेब या केला", "Coconut water + apple/banana"),
                dinner = tr(lang, "Light khichdi with ghee & ajwain", "हल्की घी-अजवाइन वाली खिचड़ी", "Light ghee-ajwain khichdi"),
                safetyReminder = tr(
                    lang,
                    "Mild tenderness can happen after retrieval/IUI, but severe pain, fever, or heavy bleeding requires immediate clinic care.",
                    "हल्का दर्द सामान्य हो सकता है, पर तेज दर्द, बुखार या ज़्यादा ब्लीडिंग होने पर तुरंत डॉक्टर को दिखाएं।"
                )
            )
            else -> TreatmentDietPlan(
                phaseLabel = tr(
                    lang,
                    "Post-Transfer / Beta-hCG Wait",
                    "ट्रांसफर के बाद व बीटा-hCG प्रतीक्षा",
                    "Post-Transfer & TWW Diet",
                    "ट्रान्सफरनंतरचा शांत आहार",
                    "ট্রান্সফার পরবর্তী শান্ত ডায়েট",
                    "கரு பரிமாற்றத்திற்குப் பிந்தைய உணவு"
                ),
                hydrationTargetGlasses = 8,
                proteinFocusNote = tr(
                    lang,
                    "Focus on freshly cooked warm home meals, folate-rich greens, omega-3 walnuts & peaceful sleep — never self-stop prescribed luteal support.",
                    "ताज़ा घर का गर्म भोजन, हरी सब्ज़ियां, अखरोट व पूरी नींद लें — डॉक्टर की दी सपोर्ट दवाइयां अपने-आप बंद न करें।",
                    "Ghar ka taaza garam khana, hari sabzi aur 8 hr sleep lein. Prescribed support med kabhi khud na rokein.",
                    "ताजे घरगुती अन्न, पालेभाज्या व शांत झोप घ्या. डॉक्टरांची औषधे स्वतःहून बंद करू नका.",
                    "বাড়ির তৈরি গরম খাবার, সবুজ শাকসবজি ও পর্যাপ্ত ঘুম বজায় রাখুন।",
                    "வீட்டில் சமைத்த சத்தான உணவு, கீரைகள் மற்றும் அமைதியான தூக்கம் அவசியம்."
                ),
                morning = tr(lang, "Warm plain water + 5 soaked almonds + 2 walnuts", "गुनगुना सादा पानी + 5 भीगे बादाम + 2 अखरोट", "Warm water + 5 badam + 2 akhrot"),
                breakfast = if (isVeg) tr(lang, "Besan/moong chilla or paneer sandwich + milk", "बेसन/मूंग चीला या पनीर सैंडविच + दूध", "Moong chilla / paneer sandwich + doodh")
                else tr(lang, "Well-cooked egg omelette + spinach + whole grain toast", "अच्छी तरह पका अंडा ऑमलेट + पालक + टोस्ट", "Well-cooked omelette + palak + toast"),
                lunch = tr(lang, "2 rotis, yellow/palak dal, steamed greens & fresh curd", "2 रोटी, दाल, हरी सब्ज़ी व ताज़ा दही", "2 roti, dal, greens & fresh dahi"),
                eveningSnack = tr(lang, "Steamed corn / makhana + seasonal fruit (orange/pomegranate)", "मखाना / भुट्टा + संतरा या अनार", "Makhana / corn + anaar"),
                dinner = tr(lang, "Warm dal-roti & calm 10-min deep breathing before bed", "गर्म दाल-रोटी और सोने से पहले 10 मिनट शांत प्राणायाम", "Warm dal-roti + 10 min calm breathing"),
                safetyReminder = tr(
                    lang,
                    "Wait calmly until your clinic's scheduled Beta-hCG date. Early home tests can be misleading due to trigger hormones.",
                    "क्लिनिक की बताई बीटा-hCG तारीख तक शांत मन से इंतज़ार करें। समय से पहले होम टेस्ट ट्रिगर इंजेक्शन के कारण भ्रमित कर सकता है।"
                )
            )
        }
    }

    fun getDailyTreatmentQuestion(
        treatmentType: String,
        stageOrder: Int,
        answeredTopicsToday: Set<String>,
        lang: AppLang
    ): DailyTreatmentQuestion? {
        val candidates = buildList {
            if ("meds_taken_today" !in answeredTopicsToday) {
                add(
                    DailyTreatmentQuestion(
                        topicKey = "meds_taken_today",
                        logType = "INJECTION",
                        question = tr(
                            lang,
                            "Did you take today's doctor-prescribed $treatmentType medicine / injection on schedule?",
                            "क्या आपने आज की डॉक्टर द्वारा बताई $treatmentType दवा / इंजेक्शन समय पर लिया?",
                            "Kya aapne aaj ki prescribed $treatmentType medicine / injection time par li?",
                            "आजचे डॉक्टरांनी दिलेले $treatmentType औषध किंवा इंजेक्शन वेळेवर घेतले का?",
                            "আজকে ডাক্তারের নির্ধারিত $treatmentType ওষুধ বা ইনজেকশন সময়মতো নিয়েছেন কি?",
                            "இன்று மருத்துவர் பரிந்துரைத்த $treatmentType மருந்து / ஊசியை சரியான நேரத்தில் எடுத்தீர்களா?"
                        ),
                        quickOptions = listOf(
                            tr(lang, "Yes, On Time", "हाँ, समय पर लिया", "Haan, Time Par", "हो, वेळेवर", "হ্যাঁ, সময়মতো", "ஆம், சரியான நேரத்தில்"),
                            tr(lang, "Upcoming Today", "आज बाद में लेना है", "Aaj Baad Mein", "आज नंतर", "আজ পরে", "இன்று பின்னர்")
                        )
                    )
                )
            }
            if ("hydration_protein_today" !in answeredTopicsToday) {
                add(
                    DailyTreatmentQuestion(
                        topicKey = "hydration_protein_today",
                        logType = "MEAL",
                        question = tr(
                            lang,
                            "Have you included protein-rich food & electrolytes / water today?",
                            "क्या आपने आज प्रोटीन युक्त भोजन व पर्याप्त पानी / इलेक्ट्रोलाइट लिया?",
                            "Kya aaj protein-rich khana aur hydration poora hua?",
                            "आज प्रथिनेयुक्त आहार आणि पुरेसे पाणी घेतले का?",
                            "আজ কি প্রোটিনযুক্ত খাবার ও পর্যাপ্ত জল পান করেছেন?",
                            "இன்று புரதச்சத்து உணவு மற்றும் போதிய தண்ணீர் எடுத்துக் கொண்டீர்களா?"
                        ),
                        quickOptions = listOf(
                            tr(lang, "Yes, Protein + Water", "हाँ, प्रोटीन व पानी पूरा", "Haan, Poora Hua", "हो, घेतले", "হ্যাঁ, হয়েছে", "ஆம், எடுத்தேன்"),
                            tr(lang, "Will Add Now", "अभी लेती हूँ", "Abhi Leti Hoon", "आता घेते", "এখনই নেব", "இப்போது எடுக்கிறேன்")
                        )
                    )
                )
            }
            if ("symptoms_ohss_today" !in answeredTopicsToday) {
                val focusText = if (stageOrder >= 8) {
                    tr(
                        lang,
                        "How are you feeling physically & emotionally during post-transfer care?",
                        "ट्रांसफर के बाद आज आपका शारीरिक और मानसिक स्वास्थ्य कैसा है?",
                        "Post-transfer care mein aaj aap kaisa feel kar rahi hain?",
                        "ट्रान्सफरनंतर आज तुम्हाला कसे वाटत आहे?",
                        "ট্রান্সফারের পর আজ শারীরিক ও মানসিকভাবে কেমন আছেন?",
                        "கரு பரிமாற்றத்திற்குப் பிறகு இன்று எப்படி உணர்கிறீர்கள்?"
                    )
                } else {
                    tr(
                        lang,
                        "Any bloating, nausea, pelvic discomfort, or severe pain today?",
                        "क्या आज पेट फूलना, जी मिचलाना या कोई तेज दर्द महसूस हो रहा है?",
                        "Kya aaj bloating, nausea ya koi tez dard feel ho raha hai?",
                        "आज पोट फुगणे, मळमळ किंवा तीव्र वेदना आहेत का?",
                        "আজ কি পেট ফাঁপা, বমিভাব বা কোনো তীব্র ব্যথা হচ্ছে?",
                        "இன்று வயிறு உப்புசம், குமட்டல் அல்லது கடுமையான வலி உள்ளதா?"
                    )
                }
                add(
                    DailyTreatmentQuestion(
                        topicKey = "symptoms_ohss_today",
                        logType = "SYMPTOM",
                        question = focusText,
                        quickOptions = listOf(
                            tr(lang, "Comfortable / Calm", "आरामदायक व शांत", "Comfortable", "आरामदायी", "স্বাভাবিক ও শান্ত", "நலமாக உள்ளேன்"),
                            tr(lang, "Mild Bloating", "हल्का पेट फूलना", "Halka Bloating", "सौम्य सूज", "হালকা অস্বস্তি", "லேசான உப்புசம்"),
                            tr(lang, "Severe Pain (Alert)", "तेज दर्द / सांस फूलना", "Severe Pain", "तीव्र वेदना", "তীব্র ব্যথা", "கடுமையான வலி")
                        )
                    )
                )
            }
        }
        return candidates.firstOrNull()
    }

    fun computeTriggerCountdown(
        treatmentType: String,
        ivfLogs: List<DailyLog>,
        reminders: List<CareReminder>,
        nowMillis: Long = System.currentTimeMillis()
    ): TriggerCountdownSummary {
        val triggerLog = ivfLogs
            .filter { it.logType.equals("TRIGGER_SHOT", ignoreCase = true) }
            .maxByOrNull { "${it.dateStr} ${it.timeStr}" }

        val betaLog = ivfLogs
            .filter { it.logType.equals("BETA_HCG_DUE", ignoreCase = true) }
            .maxByOrNull { it.dateStr }
        val betaReminder = reminders.firstOrNull {
            !it.completed && it.journeyType == JourneyType.IVF_IUI.code &&
                (it.title.contains("Beta", ignoreCase = true) || it.title.contains("hCG", ignoreCase = true))
        }
        val betaDueIso = betaLog?.metricValue?.takeIf { DateUtilsCompat.parseIso(it) != null }
            ?: betaReminder?.dueDate?.takeIf { DateUtilsCompat.parseIso(it) != null }
            ?: ""
        val daysToBeta = if (betaDueIso.isNotBlank()) {
            val todayMidnight = DateUtilsCompat.parseIso(DateUtilsCompat.todayIso())
            val betaMidnight = DateUtilsCompat.parseIso(betaDueIso)
            if (todayMidnight != null && betaMidnight != null) {
                ((betaMidnight.time - todayMidnight.time) / 86_400_000L).toInt()
            } else null
        } else null

        if (triggerLog == null || DateUtilsCompat.parseIso(triggerLog.dateStr) == null) {
            return TriggerCountdownSummary(
                hasTrigger = false,
                triggerName = "",
                triggerDateIso = "",
                triggerTimeStr = "",
                targetProcedureLabel = when {
                    treatmentType.equals("IUI", ignoreCase = true) -> "IUI Procedure"
                    treatmentType.equals("FET", ignoreCase = true) -> "FET Transfer"
                    else -> "Egg Retrieval"
                },
                hoursRemainingTo36hWindow = null,
                minutesRemainingPart = 0,
                windowElapsed = false,
                betaHcgDueIso = betaDueIso,
                daysUntilBetaHcg = daysToBeta
            )
        }

        val triggerMillis = parseDateAndTimeMillis(triggerLog.dateStr, triggerLog.timeStr)
            ?: (DateUtilsCompat.parseIso(triggerLog.dateStr)?.time ?: nowMillis)
        val targetMillis = triggerMillis + 36L * 3_600_000L
        val diffMillis = targetMillis - nowMillis
        val elapsed = diffMillis <= 0L
        val absMins = (kotlin.math.abs(diffMillis) / 60_000L).toInt()
        val hrs = absMins / 60
        val mins = absMins % 60

        return TriggerCountdownSummary(
            hasTrigger = true,
            triggerName = triggerLog.title.ifBlank { "Trigger Shot" },
            triggerDateIso = triggerLog.dateStr,
            triggerTimeStr = triggerLog.timeStr.ifBlank { "10:00 PM" },
            targetProcedureLabel = triggerLog.metricValue.ifBlank {
                when {
                    treatmentType.equals("IUI", ignoreCase = true) -> "IUI Procedure (~36h)"
                    treatmentType.equals("FET", ignoreCase = true) -> "FET Transfer (~36h)"
                    else -> "Egg Retrieval (~36h)"
                }
            },
            hoursRemainingTo36hWindow = hrs,
            minutesRemainingPart = mins,
            windowElapsed = elapsed,
            betaHcgDueIso = betaDueIso,
            daysUntilBetaHcg = daysToBeta
        )
    }

    private fun parseDateAndTimeMillis(dateIso: String, timeStr: String): Long? {
        val cleanDate = dateIso.trim()
        val cleanTime = timeStr.trim()
        val patterns = listOf(
            "yyyy-MM-dd hh:mm a",
            "yyyy-MM-dd h:mm a",
            "yyyy-MM-dd HH:mm"
        )
        for (pat in patterns) {
            try {
                val sdf = SimpleDateFormat(pat, Locale.US).apply { isLenient = false }
                val parsed = sdf.parse("$cleanDate $cleanTime")
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return DateUtilsCompat.parseIso(cleanDate)?.time
    }

    fun encodeEmbryoFunnelDetails(
        eggsRetrieved: Int,
        matureM2: Int,
        fertilized: Int,
        day3Embryos: Int,
        day5Blastocysts: Int,
        frozenEmbryos: Int,
        gradeNotes: String,
        cryoRenewalDate: String
    ): String {
        val safeGrades = gradeNotes.replace("|", "/").trim()
        val safeRenewal = cryoRenewalDate.replace("|", "-").trim()
        return "retrieved=${eggsRetrieved.coerceAtLeast(0)}|mature=${matureM2.coerceAtLeast(0)}|fertilized=${fertilized.coerceAtLeast(0)}|day3=${day3Embryos.coerceAtLeast(0)}|day5=${day5Blastocysts.coerceAtLeast(0)}|frozen=${frozenEmbryos.coerceAtLeast(0)}|grades=$safeGrades|renewal=$safeRenewal"
    }

    fun extractEmbryoFunnelSummary(ivfLogs: List<DailyLog>): EmbryoFunnelSummary {
        val latest = ivfLogs
            .filter { it.logType.equals("EMBRYO_BANK", ignoreCase = true) }
            .maxByOrNull { "${it.dateStr} ${it.timeStr}" }
            ?: return EmbryoFunnelSummary(0, 0, 0, 0, 0, 0, "", "", hasAnyData = false)

        val map = latest.details.split("|").mapNotNull { seg ->
            val idx = seg.indexOf('=')
            if (idx > 0) seg.substring(0, idx).trim() to seg.substring(idx + 1).trim() else null
        }.toMap()

        val retrieved = map["retrieved"]?.toIntOrNull() ?: 0
        val mature = map["mature"]?.toIntOrNull() ?: 0
        val fertilized = map["fertilized"]?.toIntOrNull() ?: 0
        val day3 = map["day3"]?.toIntOrNull() ?: 0
        val day5 = map["day5"]?.toIntOrNull() ?: 0
        val frozen = map["frozen"]?.toIntOrNull() ?: 0
        val grades = map["grades"].orEmpty()
        val renewal = map["renewal"].orEmpty()
        val any = retrieved > 0 || mature > 0 || fertilized > 0 || day3 > 0 || day5 > 0 || frozen > 0 || grades.isNotBlank()

        return EmbryoFunnelSummary(
            eggsRetrieved = retrieved,
            matureM2 = mature,
            fertilized = fertilized,
            day3Embryos = day3,
            day5Blastocysts = day5,
            frozenEmbryos = frozen,
            gradeNotes = grades,
            cryoRenewalDate = renewal,
            hasAnyData = any
        )
    }

    fun computeNextInjectionSite(ivfLogs: List<DailyLog>): Pair<InjectionSite?, InjectionSite> {
        val lastLog = ivfLogs
            .filter { it.logType.equals("INJECTION", ignoreCase = true) }
            .maxByOrNull { "${it.dateStr} ${it.timeStr}" }
        val lastSite = lastLog?.let { log ->
            val combined = "${log.mood} ${log.details}".uppercase(Locale.US)
            InjectionSite.entries.firstOrNull { combined.contains(it.code) }
        }
        val next = lastSite?.nextRecommended() ?: InjectionSite.LEFT_ABDOMEN
        return lastSite to next
    }

    fun buildTreatmentCalendarCells(
        year: Int,
        monthZeroBased: Int,
        treatmentStartDateStr: String,
        ivfLogs: List<DailyLog>,
        ivfReminders: List<CareReminder>,
        triggerDateIso: String = "",
        betaHcgDueIso: String = ""
    ): List<IvfCalendarDayCell> {
        val todayIso = DateUtilsCompat.todayIso()
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val parsedStart = DateUtilsCompat.parseIso(treatmentStartDateStr)
        val logsByDate = ivfLogs.groupBy { it.dateStr.trim() }
        val apptsByDate = ivfReminders.filter { !it.completed }.groupBy { it.dueDate.trim() }

        val procDates = ivfLogs.filter {
            it.logType.equals("STAGE_UPDATE", ignoreCase = true) &&
                (it.title.contains("Retrieval", ignoreCase = true) ||
                    it.title.contains("Transfer", ignoreCase = true) ||
                    it.title.contains("IUI Procedure", ignoreCase = true))
        }.map { it.dateStr.trim() }.toSet()

        return (1..maxDay).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            val iso = isoFmt.format(cal.time)
            val dayLogs = logsByDate[iso].orEmpty()
            val dayAppts = apptsByDate[iso].orEmpty()

            val hasInj = dayLogs.any { it.logType.equals("INJECTION", ignoreCase = true) || it.logType.equals("MEDICINE", ignoreCase = true) }
            val hasScan = dayLogs.any {
                it.logType.equals("SCAN_FOLLICLE", ignoreCase = true) ||
                    it.logType.equals("BETA_HCG", ignoreCase = true) ||
                    it.logType.equals("HORMONE", ignoreCase = true)
            }
            val hasTrig = triggerDateIso == iso || dayLogs.any { it.logType.equals("TRIGGER_SHOT", ignoreCase = true) }
            val hasBeta = betaHcgDueIso == iso || dayLogs.any { it.logType.equals("BETA_HCG", ignoreCase = true) }
            val isProc = iso in procDates || dayAppts.any { it.reminderType.equals("PROCEDURE", ignoreCase = true) }

            val stimDay = if (parsedStart != null) {
                val diff = ((cal.timeInMillis - parsedStart.time) / 86_400_000L).toInt() + 1
                if (diff in 1..20) diff else null
            } else null

            val kind = when {
                hasBeta -> IvfCalendarDayKind.BETA_HCG_DAY
                isProc -> IvfCalendarDayKind.PROCEDURE_DAY
                hasTrig -> IvfCalendarDayKind.TRIGGER_DAY
                stimDay != null && stimDay in 1..14 -> IvfCalendarDayKind.STIM_DAY
                else -> IvfCalendarDayKind.NORMAL
            }

            IvfCalendarDayCell(
                dayOfMonth = day,
                isoDate = iso,
                kind = kind,
                stimDayNumber = stimDay,
                isToday = iso == todayIso,
                hasInjectionLog = hasInj,
                hasScanOrLabLog = hasScan,
                hasAppointment = dayAppts.isNotEmpty()
            )
        }
    }

    fun getIvfVisitQuestions(
        stageOrder: Int,
        lang: AppLang,
        treatmentType: String = "IVF"
    ): List<String> = when {
        treatmentType.equals("FET", ignoreCase = true) -> listOf(
            tr(lang, "What is my endometrial lining thickness (mm) & trilaminar appearance today?", "आज मेरी गर्भाशय लाइनिंग (mm) व ट्रायलैमिनर पैटर्न कैसा है?", "Endometrial lining thickness (mm) aur pattern kaisa hai?", "गर्भाशय आवरणाची जाडी (mm) कशी आहे?", "এন্ডোমেট্রিয়াল লাইনিং কত মিমি ও ধরন কেমন?", "கருப்பை உள்வரி தடிமன் (mm) மற்றும் அமைப்பு எப்படி உள்ளது?"),
            tr(lang, "Exact hour to start first progesterone dose before thawed embryo transfer?", "एम्ब्रियो थॉ से पहले प्रोजेस्टेरोन दवा शुरू करने का सटीक समय क्या है?", "Progesterone start karne ka exact time kya rahega?", "प्रोजेस्टेरॉन सुरू करण्याची अचूक वेळ काय आहे?", "প্রজেস্টেরন শুরুর সঠিক সময় কোনটা?", "புரோஜெஸ்ட்டிரோன் தொடங்கும் சரியான நேரம் என்ன?"),
            tr(lang, "How did our frozen embryo(s) grade after thawing & when is Beta-hCG scheduled?", "थॉ होने के बाद फ्रोजन एम्ब्रियो की स्थिति कैसी रही और बीटा-hCG टेस्ट किस दिन है?", "Thaw ke baad embryo kaisa raha aur Beta-hCG test kab hoga?", "थॉ केल्यावर भ्रूण स्थिती कशी आहे आणि बीटा-hCG कधी आहे?", "থ করার পর ভ্রূণের অবস্থা ও বিটা-hCG পরীক্ষার তারিখ কবে?", "கரு உருகிய பின் அதன் தரம் மற்றும் பீட்டா-hCG தேதி என்ன?")
        )
        stageOrder <= 4 -> listOf(
            tr(lang, "How many growing follicles are visible & what are their sizes (mm)?", "कुल कितने फॉलिकल बढ़ रहे हैं और उनकी साइज (mm) क्या है?", "Kitne follicles badh rahe hain aur size (mm) kya hai?", "किती फॉलिकल्स वाढत आहेत आणि आकार (mm) किती आहे?", "কতগুলো ফলিকল বাড়ছে ও সাইজ (mm) কত?", "எத்தனை கருமுட்டைகள் வளர்கின்றன, அளவு (mm) என்ன?"),
            tr(lang, "What is my endometrial lining thickness (mm) today?", "आज मेरी गर्भाशय लाइनिंग (Endometrial thickness) कितनी है?", "Endometrial lining kitne mm ki hai?", "एंडोमेट्रियल लाइनिंग किती mm आहे?", "এন্ডোমেট্রিয়াল লাইনিং কত মিমি?", "கருப்பை உள்வரி தடிமன் (mm) எவ்வளவு?"),
            tr(lang, "Any adjustment needed in injection timing or E2 blood test before next scan?", "अगले स्कैन से पहले इंजेक्शन समय या E2 ब्लड टेस्ट की ज़रूरत है?", "Next scan se pehle injection timing ya E2 test zaroori hai?", "पुढच्या स्कॅनआधी इंजेक्शन वेळ किंवा E2 चाचणी आवश्यक आहे का?", "পরের স্ক্যানের আগে ইনজেকশনের সময় বা E2 টেস্ট লাগবে?", "அடுத்த ஸ்கேனுக்கு முன் ஊசி நேரம் அல்லது E2 பரிசோதனை தேவையா?")
        )
        stageOrder in 5..7 -> listOf(
            tr(lang, "How many mature eggs (M2) were retrieved & fertilized cleanly?", "कितने परिपक्व अंडे (M2) मिले और कितने फर्टिलाइज़ हुए?", "Kitne mature eggs (M2) mile aur kitne fertilize hue?", "किती परिपक्व अंडी (M2) मिळाली व फलित झाली?", "কতগুলো পরিপক্ব ডিম্বাণু (M2) ও নিষিক্ত ভ্রূণ হয়েছে?", "எத்தனை முதிர்ந்த கருமுட்டைகள் (M2) சேகரிக்கப்பட்டு கருவுற்றன?"),
            tr(lang, "Are we planning a Fresh transfer or Freeze-All for FET recovery?", "क्या फ्रेश ट्रांसफर होगा या रिकवरी के लिए एम्ब्रियो फ्रीज़ (FET) करेंगे?", "Fresh transfer hoga ya Freeze-All (FET) plan hai?", "फ्रेश ट्रान्सफर होणार की फ्रोझन (FET) करणार?", "ফ্রেশ ট্রান্সফার হবে নাকি ফ্রিজ-অল (FET)?", "நேரடி பரிமாற்றமா அல்லது உறைநிலையில் (FET) சேமிக்கலாமா?"),
            tr(lang, "What OHSS signs or fluid intake target should I follow after retrieval?", "रिट्रीवल के बाद मुझे कितना पानी/इलेक्ट्रोलाइट पीना है और OHSS पर क्या ध्यान रखूँ?", "Retrieval ke baad fluid target aur OHSS precautions kya hain?", "रिट्रीव्हलनंतर किती पाणी प्यावे आणि OHSS साठी काय काळजी घ्यावी?", "রিট্রিভালের পর কতটুকু জল ও OHSS সতর্কতা মানবো?", "சிகிச்சைக்குப் பின் தண்ணீர் அளவு மற்றும் OHSS எச்சரிக்கை என்ன?")
        )
        else -> listOf(
            tr(lang, "Exact date & morning lab timing for my Beta-hCG blood test?", "बीटा-hCG ब्लड टेस्ट की सटीक तारीख और सुबह का समय क्या रहेगा?", "Beta-hCG blood test ki exact date aur time kya hai?", "बीटा-hCG चाचणीची अचूक तारीख व वेळ काय आहे?", "বিটা-hCG ব্লাড টেস্টের সঠিক তারিখ ও সময় কবে?", "பீட்டா-hCG ரத்தப் பரிசோதனைக்கான சரியான தேதி & நேரம் என்ன?"),
            tr(lang, "Should progesterone / luteal support medicines stay at the same schedule?", "क्या प्रोजेस्टेरोन व सपोर्ट दवाइयाँ उसी समय पर जारी रखनी हैं?", "Progesterone aur luteal support dawa same time par chalegi?", "प्रोजेस्टेरॉन सपोर्ट औषधे त्याच वेळेवर चालू ठेवायची का?", "প্রজেস্টেরন ও সাপোর্ট ওষুধ একই সময়ে চলবে কি?", "புரோஜெஸ்ட்டிரோன் ஆதரவு மருந்துகள் அதே நேரத்தில் தொடருமா?"),
            tr(lang, "What light travel, stairs, or work activity guidelines apply right now?", "अभी हल्के चलने, सीढ़ियाँ चढ़ने या काम के क्या नियम हैं?", "Abhi walk, stairs aur kaam ke liye kya guidelines hain?", "सध्या चालणे, जिने व कामाबद्दल काय नियम आहेत?", "এখন হাঁটা, সিঁড়ি ও কাজের ব্যাপারে কী নিয়ম মানবো?", "நடைபயிற்சி, மாடிப்படி மற்றும் வேலை குறித்து என்ன வழிகாட்டுதல்?")
        )
    }

    fun getPreProcedurePrepChecklist(
        treatmentType: String,
        stageOrder: Int,
        lang: AppLang
    ): Pair<String, List<PreProcedurePrepItem>> {
        val isRetrievalPhase = !treatmentType.equals("IUI", ignoreCase = true) &&
            !treatmentType.equals("FET", ignoreCase = true) && stageOrder in 4..6
        val isTransferOrFet = treatmentType.equals("FET", ignoreCase = true) ||
            (!treatmentType.equals("IUI", ignoreCase = true) && stageOrder in 7..9)

        return when {
            isRetrievalPhase -> tr(
                lang,
                "Egg Retrieval Pre-Procedure Checklist",
                "एग रिट्रीवल से पहले तैयारी चेकलिस्ट",
                "Egg Retrieval Prep Checklist",
                "अंडी संकलन पूर्व तयारी",
                "ডিম্বাণু সংগ্রহের প্রস্তুতি চেকলিস্ট",
                "கருமுட்டை சேகரிப்பு முன் சரிபார்ப்பு"
            ) to listOf(
                PreProcedurePrepItem(
                    "ret_fast",
                    tr(lang, "Night Before", "एक रात पहले"),
                    tr(lang, "Follow clinic fasting window (empty stomach, zero water after clinic cut-off for anesthesia).", "क्लिनिक द्वारा बताए समय से खाली पेट रहें (एनेस्थीसिया के लिए रात के बाद पानी भी न पिएं)।")
                ),
                PreProcedurePrepItem(
                    "ret_scent",
                    tr(lang, "Morning Of", "सुबह प्रक्रिया से पहले"),
                    tr(lang, "Skip perfume, deodorant, makeup, nail polish & remove all jewelry for IVF lab safety.", "लैब में एम्ब्रियो सुरक्षा हेतु परफ्यूम, डियो, नेल पॉलिश, मेकअप न लगाएं और गहने घर पर रखें।")
                ),
                PreProcedurePrepItem(
                    "ret_docs",
                    tr(lang, "Folder Ready", "दस्तावेज़ व फ़ाइल"),
                    tr(lang, "Pack Aadhaar/IDs of both partners, consent papers & clinic reports folder.", "दोनों पार्टनर के ID कार्ड, सहमति फॉर्म और पुरानी रिपोर्ट फ़ाइल साथ रखें।")
                ),
                PreProcedurePrepItem(
                    "ret_escort",
                    tr(lang, "Support Plan", "साथी और वापसी"),
                    tr(lang, "Have your partner or family member with you to drive home comfortably after sedation.", "प्रक्रिया के बाद घर ले जाने के लिए जीवनसाथी या परिजन का साथ होना सुनिश्चित करें।")
                )
            )
            isTransferOrFet -> tr(
                lang,
                "Embryo Transfer / FET Prep Checklist",
                "एम्ब्रियो ट्रांसफर / FET तैयारी चेकलिस्ट",
                "Embryo Transfer / FET Prep Checklist",
                "भ्रूण ट्रान्सफर / FET पूर्व तयारी",
                "ভ্রূণ ট্রান্সফার / FET প্রস্তুতি",
                "கரு பரிமாற்றம் / FET முன் சரிபார்ப்பு"
            ) to listOf(
                PreProcedurePrepItem(
                    "fet_bladder",
                    tr(lang, "Morning Of", "सुबह विज़िट"),
                    tr(lang, "Drink water only as clinic guides for a comfortably full bladder (helps ultrasound view).", "अल्ट्रासाउंड में स्पष्ट दिखने हेतु क्लिनिक के अनुसार हल्का भरा हुआ ब्लैडर रखें।")
                ),
                PreProcedurePrepItem(
                    "fet_meds",
                    tr(lang, "Med Timing", "दवा समय"),
                    tr(lang, "Verify whether your morning progesterone/estrogen dose should be taken before or after transfer.", "क्लिनिक से कन्फर्म करें कि सुबह की प्रोजेस्टेरोन दवा ट्रांसफर से पहले लेनी है या बाद में।")
                ),
                PreProcedurePrepItem(
                    "fet_scent",
                    tr(lang, "No Fragrance", "बिना खुशबू"),
                    tr(lang, "Avoid scented creams, perfumes, or talcum powder on transfer day.", "ट्रांसफर वाले दिन परफ्यूम, सेंटेड क्रीम या खुशबूदार पाउडर न लगाएं।")
                ),
                PreProcedurePrepItem(
                    "fet_calm",
                    tr(lang, "Calm Mind", "शांत मन"),
                    tr(lang, "Wear loose comfortable cotton clothes and keep gentle calm breaths during the 10-minute visit.", "ढीले सूती कपड़े पहनें और प्रक्रिया के दौरान गहरी शांत सांसें लें।")
                )
            )
            else -> tr(
                lang,
                "IUI & Clinic Procedure Prep Checklist",
                "IUI व क्लिनिक विज़िट तैयारी चेकलिस्ट",
                "IUI & Clinic Visit Prep",
                "IUI प्रक्रिया पूर्व तयारी",
                "IUI ক্লিনিক প্রস্তুতি চেকলিস্ট",
                "IUI சிகிச்சை முன் சரிபார்ப்பு"
            ) to listOf(
                PreProcedurePrepItem(
                    "iui_time",
                    tr(lang, "Reporting Time", "समय पालन"),
                    tr(lang, "Arrive on exact clinic reporting time so semen sample prep & insemination align cleanly.", "क्लिनिक के बताए ठीक समय पर पहुंचें ताकि लैब तैयारी और IUI समय पर हो।")
                ),
                PreProcedurePrepItem(
                    "iui_trig",
                    tr(lang, "Trigger Check", "ट्रिगर पुष्टि"),
                    tr(lang, "Double-check exact date/hour when trigger shot was taken to share with nurse.", "नर्स को बताने के लिए ट्रिगर इंजेक्शन का सटीक समय चेक रखें।")
                ),
                PreProcedurePrepItem(
                    "iui_docs",
                    tr(lang, "Partner ID & Consent", "पार्टनर ID व फॉर्म"),
                    tr(lang, "Carry ID proof of both partners and recent scan/hormone reports.", "दोनों के ID कार्ड और ताज़ा स्कैन व हार्मोन रिपोर्ट साथ रखें।")
                ),
                PreProcedurePrepItem(
                    "iui_rest",
                    tr(lang, "Post-Visit Care", "प्रक्रिया के बाद"),
                    tr(lang, "Confirm post-IUI luteal support tablets and Beta-hCG date before leaving clinic.", "क्लिनिक से निकलने से पहले आगे की दवाइयाँ और टेस्ट तारीख लिख लें।")
                )
            )
        }
    }

    fun encodeOhssWatchDetails(
        weightKg: Float,
        waistCm: Float?,
        lowUrineOutput: Boolean,
        severePainOrBreathless: Boolean
    ): String {
        val waistPart = waistCm?.let { String.format(Locale.US, "%.1f", it) } ?: ""
        return "weight=${String.format(Locale.US, "%.1f", weightKg)}|waist=$waistPart|lowUrine=$lowUrineOutput|severe=$severePainOrBreathless"
    }

    fun extractOhssWatchHistory(ivfLogs: List<DailyLog>): List<OhssDailyWatchEntry> {
        val parsed = ivfLogs
            .filter { it.logType.equals("OHSS_WATCH", ignoreCase = true) }
            .mapNotNull { log ->
                val map = log.details.split("|").mapNotNull { seg ->
                    val idx = seg.indexOf('=')
                    if (idx > 0) seg.substring(0, idx).trim().lowercase(Locale.US) to seg.substring(idx + 1).trim() else null
                }.toMap()
                val weight = map["weight"]?.toFloatOrNull()
                    ?: Regex("(\\d{2,3}(?:\\.\\d{1,2})?)").find(log.metricValue)?.groupValues?.getOrNull(1)?.toFloatOrNull()
                    ?: return@mapNotNull null
                val waist = map["waist"]?.toFloatOrNull()
                val lowUrine = map["lowurine"]?.toBooleanStrictOrNull() == true
                val severe = map["severe"]?.toBooleanStrictOrNull() == true
                Triple(log.dateStr.trim(), log.timeStr.trim(), Triple(weight, waist, lowUrine to severe))
            }
            .sortedBy { "${it.first} ${it.second}" }
            .distinctBy { it.first }
            .takeLast(7)

        val baselineWeight = parsed.firstOrNull()?.third?.first ?: 0f
        return parsed.map { item ->
            val weight = item.third.first
            val waist = item.third.second
            val lowUrine = item.third.third.first
            val severe = item.third.third.second
            val gain = weight - baselineWeight
            val risk = when {
                severe || lowUrine || gain >= 1.5f -> OhssRiskStatus.ALERT
                gain >= 0.9f -> OhssRiskStatus.WATCH
                else -> OhssRiskStatus.NORMAL
            }
            OhssDailyWatchEntry(
                dateStr = item.first,
                weightKg = weight,
                waistCm = waist,
                lowUrineOutput = lowUrine,
                severePainOrBreathless = severe,
                weightGainFromFirstKg = gain,
                status = risk
            )
        }
    }

    fun normalizeMedStockId(medName: String): String {
        val trimmed = medName.trim()
        val slug = trimmed.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
        return if (slug.isNotBlank()) {
            slug.take(48)
        } else {
            "med_${trimmed.hashCode().toUInt()}"
        }
    }

    fun encodeMedStockDetails(totalDoses: Int, unitLabel: String): String {
        val cleanUnit = unitLabel.replace("|", "/").replace("=", ":").trim().ifBlank { "doses" }
        return "total=${totalDoses.coerceAtLeast(1)}|unit=$cleanUnit"
    }

    fun extractMedStockItems(ivfLogs: List<DailyLog>): List<MedStockItem> {
        val stockLogs = ivfLogs
            .filter { it.logType.equals("MED_STOCK", ignoreCase = true) }
            .sortedBy { "${it.dateStr} ${it.timeStr}" }
        val latestByKey = linkedMapOf<String, MedStockItem>()
        stockLogs.forEach { log ->
            val key = log.mood.ifBlank { log.title.lowercase(Locale.US).trim() }
            if (key.isBlank()) return@forEach
            val remaining = log.metricValue.filter { it.isDigit() }.toIntOrNull() ?: 0
            val map = log.details.split("|").mapNotNull { seg ->
                val idx = seg.indexOf('=')
                if (idx > 0) seg.substring(0, idx).trim().lowercase(Locale.US) to seg.substring(idx + 1).trim() else null
            }.toMap()
            val total = (map["total"]?.toIntOrNull() ?: remaining).coerceAtLeast(remaining.coerceAtLeast(1))
            val unit = map["unit"].orEmpty().ifBlank { "doses" }
            latestByKey[key] = MedStockItem(
                stockId = key,
                medName = log.title.ifBlank { key },
                remainingDoses = remaining.coerceAtLeast(0),
                totalDoses = total,
                unitLabel = unit,
                lastUpdatedDate = log.dateStr
            )
        }
        return latestByKey.values.toList()
    }

    fun encodeCycleArchiveDetails(
        treatmentType: String,
        startDate: String,
        endDate: String,
        embryoSummary: String,
        outcomeNote: String,
        totalSpendInr: Double
    ): String {
        fun clean(v: String) = v.replace("|", "/").replace("=", ":").trim()
        return "type=${clean(treatmentType)}|start=${clean(startDate)}|end=${clean(endDate)}|embryo=${clean(embryoSummary)}|outcome=${clean(outcomeNote)}|spend=${totalSpendInr.toInt()}"
    }

    fun extractArchivedCycles(ivfLogs: List<DailyLog>): List<CycleArchiveSummary> {
        return ivfLogs
            .filter { it.logType.equals("CYCLE_ARCHIVE", ignoreCase = true) }
            .sortedByDescending { "${it.dateStr} ${it.timeStr}" }
            .map { log ->
                val map = log.details.split("|").mapNotNull { seg ->
                    val idx = seg.indexOf('=')
                    if (idx > 0) seg.substring(0, idx).trim().lowercase(Locale.US) to seg.substring(idx + 1).trim() else null
                }.toMap()
                CycleArchiveSummary(
                    cycleLabel = log.title.ifBlank { "Archived Cycle" },
                    treatmentType = map["type"].orEmpty().ifBlank { "IVF" },
                    startDate = map["start"].orEmpty().ifBlank { log.dateStr },
                    endDate = map["end"].orEmpty().ifBlank { log.dateStr },
                    embryoSummary = map["embryo"].orEmpty(),
                    outcomeNote = map["outcome"].orEmpty().ifBlank { log.metricValue },
                    totalSpendInr = map["spend"]?.toDoubleOrNull() ?: 0.0
                )
            }
    }

    fun extractReceiptExpenseSuggestion(
        title: String,
        category: String,
        reportDate: String,
        extractedText: String,
        summaryEnglish: String
    ): ReceiptExpenseSuggestion? {
        val combined = "$title $category $extractedText $summaryEnglish".trim()
        if (combined.isBlank()) return null
        val lower = combined.lowercase(Locale.US)
        val hasBillHint = listOf(
            "bill", "receipt", "invoice", "pharmacy", "chemist", "paid", "payable",
            "total", "inr", "rs.", "rs ", "₹", "charge", "fee", "consultation", "scan fee"
        ).any { it in lower }
        if (!hasBillHint) return null

        val explicitTotalMatch = Regex(
            "(?:grand\\s*total|net\\s*payable|total\\s*amount|amount\\s*paid|bill\\s*total|total)\\s*[:=-]?\\s*(?:₹|rs\\.?|inr)?\\s*([\\d,]+(?:\\.\\d{1,2})?)",
            RegexOption.IGNORE_CASE
        ).findAll(combined)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .filter { it in 10.0..1_000_000.0 }
            .lastOrNull()

        val currencyMatch = Regex(
            "(?:₹|rs\\.?|inr)\\s*([\\d,]+(?:\\.\\d{1,2})?)",
            RegexOption.IGNORE_CASE
        ).findAll(combined)
            .mapNotNull { it.groupValues[1].replace(",", "").toDoubleOrNull() }
            .filter { it in 10.0..1_000_000.0 }
            .maxOrNull()

        val amount = explicitTotalMatch ?: currencyMatch ?: return null

        val inferredCategory = when {
            listOf("pharmacy", "chemist", "medicine", "tablet", "injection", "gonal", "menopur", "clexane", "gel")
                .any { it in lower } -> "MEDICINES"
            listOf("lab", "pathology", "ultrasound", "scan", "blood", "beta", "hcg", "amh")
                .any { it in lower } -> "TESTS"
            listOf("retrieval", "transfer", "iui", "fet", "ivf", "procedure", "package", "cryo")
                .any { it in lower } -> "PROCEDURE"
            else -> "CONSULTATION"
        }

        val cleanTitle = title.ifBlank {
            when (inferredCategory) {
                "MEDICINES" -> "Pharmacy Bill (OCR)"
                "TESTS" -> "Clinic Scan / Lab Bill (OCR)"
                "PROCEDURE" -> "Clinic Procedure Receipt (OCR)"
                else -> "Doctor Consultation Bill (OCR)"
            }
        }
        return ReceiptExpenseSuggestion(
            suggestedTitle = cleanTitle.take(80),
            category = inferredCategory,
            amountInr = amount,
            dateIso = reportDate.ifBlank { DateUtilsCompat.todayIso() }
        )
    }

    fun getTwwAffirmationAndPrivacyTips(
        treatmentType: String,
        stageOrder: Int,
        lang: AppLang
    ): Pair<String, List<String>> {
        val affirmation = if (stageOrder >= 7) {
            tr(
                lang,
                "\"One calm breath at a time. Today my only job is gentle care, steady medicines, and patience with my body.\"",
                "\"एक समय में केवल एक शांत सांस। आज मेरा काम सिर्फ अपना ख्याल रखना, दवा समय पर लेना और धैर्य बनाए रखना है।\"",
                "\"Ek time par bas ek shant saans. Aaj mera kaam sirf apna khayal aur sabr rakhna hai.\"",
                "\"एका वेळी एक शांत श्वास. आज माझे काम फक्त स्वतःची काळजी आणि संयम ठेवणे आहे.\"",
                "\"এক সময়ে একটি শান্ত শ্বাস। আজ আমার কাজ শুধু নিজের যত্ন নেওয়া ও ধৈর্য ধরা।\"",
                "\"ஒரு நேரத்தில் ஒரு அமைதியான மூச்சு. இன்று என் பணி அன்பான ஓய்வும் பொறுமையுமே.\""
            )
        } else {
            tr(
                lang,
                "\"Each scan and step is bringing us clearer information. My body and heart deserve gentleness today.\"",
                "\"हर दिन और हर जांच हमें सही दिशा दे रही है। आज मुझे अपने शरीर और मन से कोमल व्यवहार करना है।\"",
                "\"Har din aur har step humein aage le ja raha hai. Aaj khud par narmi rakhein.\"",
                "\"प्रत्येक तपासणी आपल्याला पुढे नेत आहे. आज स्वतःशी प्रेमळ राहा.\"",
                "\"প্রতিটি দিন আমাদের এগিয়ে নিয়ে যাচ্ছে। আজ নিজের প্রতি কোমল থাকুন।\"",
                "\"ஒவ்வொரு நாளும் நம்பிக்கையுடன் நம்மை முன்னோக்கி அழைத்துச் செல்கிறது.\""
            )
        }
        val tips = listOf(
            tr(
                lang,
                "Polite Boundary Line for Relatives: \"Thank you for your blessings — our doctor has advised private rest during this phase.\"",
                "रिश्तेदारों से विनम्र बात: \"आपकी दुआओं के लिए शुक्रिया — डॉक्टर ने अभी हमें शांत और निजी विश्राम की सलाह दी है।\"",
                "Relatives ke liye polite jawab: \"Duaon ke liye shukriya — doctor ne abhi shant aur private rest kaha hai.\""
            ),
            tr(
                lang,
                "Protect Your Peace: Mute constant symptom googling during the 2-week wait; progesterone causes similar mild sensations either way.",
                "मन शांत रखें: इस समय बार-बार लक्षण इंटरनेट पर न खोजें — प्रोजेस्टेरोन दवा से हल्के लक्षण होना सामान्य है।",
                "2-week wait mein symptom googling kam karein — progesterone se halka sensation common hota hai."
            ),
            tr(
                lang,
                "Keep $treatmentType updates strictly between you, your partner (when consented), and your clinic.",
                "$treatmentType से जुड़ी जानकारी केवल अपने, जीवनसाथी और डॉक्टर तक सुरक्षित रखें।",
                "$treatmentType updates sirf apne, partner aur doctor tak private rakhein."
            )
        )
        return affirmation to tips
    }

    fun getCompassionateCycleSupportMessage(
        treatmentType: String,
        lang: AppLang
    ): Pair<String, List<String>> {
        val headerMessage = tr(
            lang,
            "Your body worked with tremendous courage in this $treatmentType cycle. A delayed result or negative test is never your fault — please give yourself space to grieve and heal gently.",
            "आपने और आपके शरीर ने इस $treatmentType चक्र में बहुत हिम्मत दिखाई है। यदि इस बार परिणाम अनुकूल नहीं आया, तो यह बिल्कुल भी आपकी गलती नहीं है — खुद को समय और अपनापन दें।",
            "Aapne is $treatmentType cycle mein bahut himmat dikhayi hai. Agar result is baar positive nahi aaya toh yeh aapki galti bilkul nahi hai.",
            "या $treatmentType चक्रात तुम्ही खूप धैर्य दाखवले. निकाल मनासारखा नसल्यास ती तुमची चूक अजिबात नाही — स्वतःला सावरायला वेळ द्या.",
            "এই $treatmentType চক্রে আপনি অনেক সাহস দেখিয়েছেন। ফলাফল অনুকূল না হলে তা কখনোই আপনার দোষ নয় — নিজেকে সময় দিন।",
            "இந்த $treatmentType சுழற்சியில் நீங்கள் மிகுந்த தைரியத்துடன் இருந்தீர்கள். முடிவு எதிர்பார்த்தபடி வரவில்லை என்றால் அது உங்கள் தவறல்ல."
        )
        val questions = listOf(
            tr(
                lang,
                "Wait calmly for your doctor's confirmation before stopping prescribed progesterone or estrogen.",
                "डॉक्टर की अंतिम सलाह के बिना अपनी तय प्रोजेस्टेरोन/एस्ट्रोजेन दवा तुरंत बंद न करें।"
            ),
            tr(
                lang,
                "Ask at debrief: \"What did egg/embryo quality & uterine lining teach us for the next step?\"",
                "डॉक्टर से पूछें: \"इस चक्र में एम्ब्रियो क्वालिटी और गर्भाशय की परत से हमें आगे के लिए क्या सीख मिली?\""
            ),
            tr(
                lang,
                "When ready, you can save this cycle in 'Multi-Cycle Archive' so all reports stay preserved before trying a frozen FET or new plan.",
                "जब आप मानसिक रूप से तैयार हों, तो 'Multi-Cycle Archive' में इस चक्र को सेव कर आगे की योजना बना सकती हैं।"
            )
        )
        return headerMessage to questions
    }

    fun computeIvfBudgetSummary(
        ivfLogs: List<DailyLog>,
        expenses: List<TreatmentExpense>
    ): IvfBudgetSummary {
        val latestBudget = ivfLogs
            .filter { it.logType.equals("IVF_BUDGET", ignoreCase = true) }
            .maxByOrNull { "${it.dateStr} ${it.timeStr}" }
            ?.metricValue?.filter { it.isDigit() || it == '.' }?.toDoubleOrNull() ?: 0.0
        val spent = expenses.sumOf { it.amountInr }
        val remaining = latestBudget - spent
        val frac = if (latestBudget > 0.0) (spent / latestBudget).toFloat().coerceIn(0f, 1f) else 0f
        return IvfBudgetSummary(
            budgetCapInr = latestBudget,
            totalSpentInr = spent,
            remainingInr = remaining,
            usedFraction = frac,
            isOverBudget = latestBudget > 0.0 && spent > latestBudget
        )
    }

    // Indian Universal Immunization Programme (UIP) & IAP reference schedule
    val indianImmunizationSchedule = listOf(
        VaccineScheduleItem("BIRTH_BCG_OPV_HEPB", "BCG, OPV-0 & Hep-B (Birth dose)", "BCG, OPV-0 और हेप-B (जन्म पर)", "At Birth", "जन्म के समय", 0),
        VaccineScheduleItem("W6_PENTA_OPV_ROTA_PCV", "Pentavalent-1, OPV-1, Rotavirus-1, fIPV-1, PCV-1", "पेंटावेलेंट-1, OPV-1, रोटावायरस-1, fIPV-1, PCV-1", "6 Weeks", "6 सप्ताह", 42),
        VaccineScheduleItem("W10_PENTA_OPV_ROTA", "Pentavalent-2, OPV-2, Rotavirus-2", "पेंटावेलेंट-2, OPV-2, रोटावायरस-2", "10 Weeks", "10 सप्ताह", 70),
        VaccineScheduleItem("W14_PENTA_OPV_ROTA_PCV", "Pentavalent-3, OPV-3, Rotavirus-3, fIPV-2, PCV-2", "पेंटावेलेंट-3, OPV-3, रोटावायरस-3, fIPV-2, PCV-2", "14 Weeks", "14 सप्ताह", 98),
        VaccineScheduleItem("M6_FLU_CHECK", "Pediatrician Growth & Influenza-1 Check", "6 माह ग्रोथ व इन्फ्लुएंजा-1 जांच", "6 Months", "6 महीने", 180),
        VaccineScheduleItem("M9_MR_PCV_VITA", "MR-1, PCV Booster, Vitamin A-1", "MR-1, PCV बूस्टर, विटामिन A-1", "9 Months", "9 महीने", 270),
        VaccineScheduleItem("M15_MMR_VARICELLA", "MR-2 / MMR, DPT Booster-1, OPV Booster", "MR-2 / MMR, DPT बूस्टर-1, OPV बूस्टर", "16–24 Months", "16–24 महीने", 480)
    )

    fun babyAgeDisplay(babyDobIso: String, lang: AppLang): String {
        val days = (DateUtilsCompat.daysBetween(babyDobIso, Date()) ?: 0).coerceAtLeast(0)
        val weeks = days / 7
        val months = days / 30
        return when {
            days < 14 -> tr(
                lang,
                "$days days ($weeks wks)",
                "$days दिन ($weeks सप्ताह)",
                "$days din ($weeks wks)",
                "$days दिवस ($weeks आठवडे)",
                "$days দিন ($weeks সপ্তাহ)",
                "$days நாட்கள் ($weeks வாரம்)"
            )
            months < 2 -> tr(
                lang,
                "$days days • $weeks weeks",
                "$days दिन • $weeks सप्ताह",
                "$days din • $weeks weeks",
                "$days दिवस • $weeks आठवडे",
                "$days দিন • $weeks সপ্তাহ",
                "$days நாட்கள் • $weeks வாரம்"
            )
            else -> tr(
                lang,
                "$months months ($weeks wks / $days days)",
                "$months महीने ($weeks सप्ताह / $days दिन)",
                "$months maheene ($weeks wks / $days din)",
                "$months महिने ($weeks आठवडे / $days दिवस)",
                "$months মাস ($weeks সপ্তাহ / $days দিন)",
                "$months மாதம் ($weeks வாரம் / $days நாட்கள்)"
            )
        }
    }

    /**
     * Prevents a historical or future-dated period log from accidentally overwriting
     * a more recent LMP date in the Trying to Conceive profile.
     */
    fun shouldUpdateLmpFromPeriodLog(
        existingLmpIso: String,
        loggedDateIso: String,
        todayIso: String = DateUtilsCompat.todayIso()
    ): Boolean {
        val cleanLog = loggedDateIso.trim()
        if (DateUtilsCompat.parseIso(cleanLog) == null) return false
        if (DateUtilsCompat.parseIso(todayIso) != null && cleanLog > todayIso.trim()) return false
        val cleanExisting = existingLmpIso.trim()
        if (DateUtilsCompat.parseIso(cleanExisting) == null) return true
        return cleanLog >= cleanExisting
    }
}
