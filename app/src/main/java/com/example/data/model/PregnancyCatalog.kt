package com.example.data.model

import com.example.core.AppLang
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class PregnancyWeekInfo(
    val week: Int,
    val trimester: Int,
    val fruitEn: String,
    val fruitHi: String,
    val lengthCm: String,
    val weightDesc: String,
    val brainDevEn: String,
    val brainDevHi: String,
    val organDevEn: String,
    val organDevHi: String,
    val movementEn: String,
    val movementHi: String,
    val motherChangesEn: String,
    val motherChangesHi: String,
    val nutritionEn: String,
    val nutritionHi: String,
    val precautionsEn: String,
    val precautionsHi: String,
    val doctorTopicsEn: String,
    val doctorTopicsHi: String
)

data class PregnancyProgress(
    val currentWeek: Int,
    val currentDayOfWeek: Int,
    val totalDaysPregnant: Int,
    val remainingDaysToEdd: Int,
    val computedEddDate: String,
    val trimester: Int,
    val hasValidLmp: Boolean = true
)

object DateUtilsCompat {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    private val displayFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.US)

    private val strictIsoRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun todayIso(): String = isoFormat.format(Date())
    fun nowTime(): String = timeFormat.format(Date())

    fun parseIso(dateStr: String): Date? {
        val trimmed = dateStr.trim()
        if (!strictIsoRegex.matches(trimmed)) return null
        return try {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(trimmed)
        } catch (_: Exception) {
            null
        }
    }

    fun formatDisplay(dateStr: String): String {
        val d = parseIso(dateStr) ?: return dateStr
        return displayFormat.format(d)
    }

    fun addDaysIso(dateStr: String, days: Int): String {
        val base = parseIso(dateStr) ?: Date()
        val cal = Calendar.getInstance().apply {
            time = base
            add(Calendar.DAY_OF_YEAR, days)
        }
        return isoFormat.format(cal.time)
    }

    fun daysBetween(startIso: String, endDate: Date = Date()): Int? {
        val start = parseIso(startIso) ?: return null
        val diffMs = endDate.time - start.time
        return TimeUnit.MILLISECONDS.toDays(diffMs).toInt()
    }

    fun calculateAgeYears(dobIso: String, referenceDate: Date = Date()): Int? {
        val dob = parseIso(dobIso) ?: return null
        val birthCal = Calendar.getInstance().apply { time = dob }
        val refCal = Calendar.getInstance().apply { time = referenceDate }
        if (birthCal.after(refCal)) return null
        var age = refCal.get(Calendar.YEAR) - birthCal.get(Calendar.YEAR)
        val refMonth = refCal.get(Calendar.MONTH)
        val birthMonth = birthCal.get(Calendar.MONTH)
        if (refMonth < birthMonth || (refMonth == birthMonth && refCal.get(Calendar.DAY_OF_MONTH) < birthCal.get(Calendar.DAY_OF_MONTH))) {
            age--
        }
        return age.coerceAtLeast(0)
    }

    fun doReportNamesMatchAccount(
        accountName: String,
        accountSpouseName: String,
        reportPatientName: String,
        reportHusbandName: String
    ): Pair<Boolean, String> {
        fun tokenize(raw: String): Set<String> {
            val honorifics = setOf("mrs", "mr", "ms", "smt", "shri", "kumari", "dr", "wo", "w", "o", "do", "so", "wife", "of", "husband")
            return raw.lowercase()
                .replace(Regex("[^a-z\\s]"), " ")
                .split(Regex("\\s+"))
                .map { it.trim() }
                .filter { it.length >= 2 && it !in honorifics }
                .toSet()
        }

        fun hasOverlap(expected: String, actual: String): Boolean {
            val expTokens = tokenize(expected)
            val actTokens = tokenize(actual)
            if (expTokens.isEmpty() || actTokens.isEmpty()) return true
            return expTokens.any { e ->
                actTokens.any { a ->
                    a == e || (e.length >= 4 && a.startsWith(e.take(4))) || (a.length >= 4 && e.startsWith(a.take(4)))
                }
            }
        }

        if (accountName.isNotBlank() && reportPatientName.isNotBlank() && !hasOverlap(accountName, reportPatientName)) {
            return false to "Patient name mismatch"
        }
        if (accountSpouseName.isNotBlank() && reportHusbandName.isNotBlank() && !hasOverlap(accountSpouseName, reportHusbandName)) {
            return false to "Husband/Spouse name mismatch"
        }
        return true to ""
    }
}

object PregnancyCatalog {
    fun calculateProgress(lmpDateStr: String): PregnancyProgress {
        val lmp = DateUtilsCompat.parseIso(lmpDateStr)
        if (lmp == null) {
            return PregnancyProgress(
                currentWeek = 20,
                currentDayOfWeek = 0,
                totalDaysPregnant = 140,
                remainingDaysToEdd = 140,
                computedEddDate = DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), 140),
                trimester = 2,
                hasValidLmp = false
            )
        }
        val calEdd = Calendar.getInstance().apply {
            time = lmp
            add(Calendar.DAY_OF_YEAR, 280)
        }
        val eddIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calEdd.time)
        val rawDays = (DateUtilsCompat.daysBetween(lmpDateStr) ?: 140).coerceIn(7, 294)
        val week = (rawDays / 7).coerceIn(1, 42)
        val dayOfWeek = rawDays % 7
        val remaining = (280 - rawDays).coerceAtLeast(0)
        val trimester = when {
            week <= 12 -> 1
            week <= 27 -> 2
            else -> 3
        }
        return PregnancyProgress(
            currentWeek = week,
            currentDayOfWeek = dayOfWeek,
            totalDaysPregnant = rawDays,
            remainingDaysToEdd = remaining,
            computedEddDate = eddIso,
            trimester = trimester,
            hasValidLmp = true
        )
    }

    fun calculateLmpFromEdd(eddDateStr: String): String? {
        val edd = DateUtilsCompat.parseIso(eddDateStr) ?: return null
        val cal = Calendar.getInstance().apply {
            time = edd
            add(Calendar.DAY_OF_YEAR, -280)
        }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private data class FruitAnchor(
        val week: Int,
        val fruitEn: String,
        val fruitHi: String,
        val length: String,
        val weight: String
    )

    private val anchors = listOf(
        FruitAnchor(1, "Microscopic cell cluster", "सूक्ष्म कोशिका समूह", "< 0.1 cm", "< 1 g"),
        FruitAnchor(2, "Pinpoint", "सुई की नोक", "< 0.1 cm", "< 1 g"),
        FruitAnchor(3, "Tiny vanilla seed", "वेनिला के दाने जैसा", "0.1 cm", "< 1 g"),
        FruitAnchor(4, "Poppy seed", "खसखस का दाना", "0.2 cm", "< 1 g"),
        FruitAnchor(5, "Sesame seed", "तिल का दाना", "0.3 cm", "< 1 g"),
        FruitAnchor(6, "Lentil", "मसूर की दाल", "0.6 cm", "< 1 g"),
        FruitAnchor(7, "Blueberry", "ब्लूबेरी", "1.3 cm", "1 g"),
        FruitAnchor(8, "Raspberry", "रसभरी", "1.6 cm", "1 g"),
        FruitAnchor(9, "Grape", "अंगूर", "2.3 cm", "2 g"),
        FruitAnchor(10, "Kumquat / Strawberry", "स्ट्रॉबेरी", "3.1 cm", "4 g"),
        FruitAnchor(11, "Fig", "अंजीर", "4.1 cm", "7 g"),
        FruitAnchor(12, "Lime", "नींबू", "5.4 cm", "14 g"),
        FruitAnchor(13, "Pea pod", "मटर की फली", "7.4 cm", "23 g"),
        FruitAnchor(14, "Lemon", "बड़ा नींबू", "8.7 cm", "43 g"),
        FruitAnchor(15, "Apple", "सेब", "10.1 cm", "70 g"),
        FruitAnchor(16, "Avocado", "एवोकाडो", "11.6 cm", "100 g"),
        FruitAnchor(17, "Turnip / Pear", "नाशपाती", "13.0 cm", "140 g"),
        FruitAnchor(18, "Bell pepper", "शिमला मिर्च", "14.2 cm", "190 g"),
        FruitAnchor(19, "Mango", "आम", "15.3 cm", "240 g"),
        FruitAnchor(20, "Banana", "केला", "25.6 cm", "300 g"),
        FruitAnchor(21, "Carrot", "गाजर", "26.7 cm", "360 g"),
        FruitAnchor(22, "Spaghetti squash / Small papaya", "छोटा पपीता", "27.8 cm", "430 g"),
        FruitAnchor(23, "Large mango", "बड़ा आम", "28.9 cm", "500 g"),
        FruitAnchor(24, "Corn cob", "भुट्टा", "30.0 cm", "600 g"),
        FruitAnchor(25, "Cauliflower", "फूलगोभी", "34.6 cm", "660 g"),
        FruitAnchor(26, "Scallion / Lettuce head", "पत्तागोभी", "35.6 cm", "760 g"),
        FruitAnchor(27, "Broccoli head", "ब्रोकोली", "36.6 cm", "875 g"),
        FruitAnchor(28, "Eggplant", "बड़ा बैंगन", "37.6 cm", "1.0 kg"),
        FruitAnchor(29, "Butternut squash", "कद्दू (छोटा)", "38.6 cm", "1.15 kg"),
        FruitAnchor(30, "Cabbage", "बंदगोभी", "39.9 cm", "1.3 kg"),
        FruitAnchor(31, "Coconut", "नारियल", "41.1 cm", "1.5 kg"),
        FruitAnchor(32, "Jicama / Squash", "शकरकंद / लौकी", "42.4 cm", "1.7 kg"),
        FruitAnchor(33, "Pineapple", "अनानास", "43.7 cm", "1.9 kg"),
        FruitAnchor(34, "Cantaloupe", "खरबूजा", "45.0 cm", "2.1 kg"),
        FruitAnchor(35, "Honeydew melon", "मीठा खरबूजा", "46.2 cm", "2.4 kg"),
        FruitAnchor(36, "Romaine lettuce / Papaya", "पका पपीता", "47.4 cm", "2.6 kg"),
        FruitAnchor(37, "Swiss chard / Winter melon", "पेठा", "48.6 cm", "2.9 kg"),
        FruitAnchor(38, "Leek / Mini watermelon", "छोटा तरबूज", "49.8 cm", "3.1 kg"),
        FruitAnchor(39, "Mini pumpkin", "कद्दू", "50.7 cm", "3.3 kg"),
        FruitAnchor(40, "Watermelon", "तरबूज", "51.2 cm", "3.5 kg"),
        FruitAnchor(41, "Jackfruit (medium)", "कटहल (मध्यम)", "51.7 cm", "3.6 kg"),
        FruitAnchor(42, "Full-term Watermelon", "पूर्ण तरबूज", "52.0 cm", "3.7 kg")
    )

    fun getWeekInfo(weekNumber: Int, lang: AppLang = AppLang.EN): PregnancyWeekInfo {
        val w = weekNumber.coerceIn(1, 42)
        val anchor = anchors[w - 1]
        val trimester = when {
            w <= 12 -> 1
            w <= 27 -> 2
            else -> 3
        }

        val (brainEn, brainHi) = when {
            w <= 8 -> "Neural tube and early brain vesicles begin forming." to "न्यूरल ट्यूब और मस्तिष्क की प्रारंभिक संरचना बननी शुरू होती है।"
            w <= 16 -> "Rapid neuron connections form; early facial and swallow reflexes develop." to "मस्तिष्क में तंत्रिका संपर्क तेजी से बनते हैं और निगलने की प्रतिक्रिया विकसित होती है।"
            w <= 27 -> "Sensory areas for hearing, touch, and sleep-wake rhythms mature." to "सुनने, स्पर्श और नींद-जागने की लय से जुड़े मस्तिष्क के हिस्से विकसित होते हैं।"
            else -> "Brain folds deepen rapidly and memory, breathing regulation, and temperature control mature." to "मस्तिष्क की परतें तेजी से विकसित होती हैं और सांस व तापमान नियंत्रण मजबूत होता है।"
        }

        val (organEn, organHi) = when {
            w <= 12 -> "Heart chambers beat steadily; early kidneys, liver, and limb buds form." to "दिल की धड़कन नियमित होती है और किडनी, लिवर व अंगों की बुनियाद बनती है।"
            w <= 27 -> "Lungs branch into air sacs (alveoli) and digestive tract practices swallowing." to "फेफड़ों में वायु कोशिकाएं बनती हैं और पाचन तंत्र अभ्यास करता है।"
            else -> "Lungs produce surfactant for breathing after birth; fat layers build for warmth." to "जन्म के बाद सांस लेने के लिए फेफड़े तैयार होते हैं और शरीर में सुरक्षात्मक चर्बी जमती है।"
        }

        val (moveEn, moveHi) = when {
            w <= 12 -> "Tiny spontaneous stretches happen, usually too small to feel yet." to "शिशु हल्की हलचल करता है, जो अभी बाहर से महसूस नहीं होती।"
            w <= 20 -> "First gentle flutters ('quickening') and coordinated arm/leg kicks begin." to "पहली हल्की फड़फड़ाहट और हाथ-पैर चलाने की हलचल शुरू होती है।"
            w <= 28 -> "Distinct kicks, rolls, and responses to mother's voice and soothing music." to "स्पष्ट लात, करवट और माँ की आवाज़ पर प्रतिक्रिया महसूस होने लगती है।"
            else -> "Strong stretches and rhythmic movements; track daily kick patterns as advised." to "मजबूत हलचल महसूस होती है; डॉक्टर की सलाह अनुसार रोज़ाना हलचल पर ध्यान दें।"
        }

        val (motherEn, motherHi) = when (trimester) {
            1 -> "Fatigue, tender breasts, nausea, and emotional shifts are common as hormones adapt." to "हार्मोनल बदलाव से थकान, मतली और मूड में बदलाव सामान्य हैं।"
            2 -> "Energy often improves as the bump grows; round-ligament stretch or backache may occur." to "ऊर्जा बेहतर हो सकती है; पेट बढ़ने से हल्का कमर या खिंचाव दर्द हो सकता है।"
            else -> "Increased fullness, pelvic pressure, mild ankle swelling, and Braxton Hicks practice contractions." to "पेट में भारीपन, पेल्विक दबाव, पैरों में हल्की सूजन और अभ्यास संकुचन हो सकते हैं।"
        }

        val (nutrEn, nutrHi) = when (trimester) {
            1 -> "Folate-rich greens, small frequent protein snacks, ginger/lemon for nausea, and 8-10 glasses water." to "फोलेट युक्त हरी सब्जियां, थोड़ा-थोड़ा प्रोटीन, अदरक/नींबू और 8-10 गिलास पानी।"
            2 -> "Iron + Vitamin C (dates, lentils, amla), calcium (milk, curd, ragi), and balanced whole grains." to "आयरन + विटामिन C (दाल, खजूर, आंवला), कैल्शियम (दूध, दही, रागी) और साबुत अनाज।"
            else -> "Omega-3 seeds/walnuts, fiber to ease constipation, hydration, and small nutrient-dense meals." to "अखरोट/बीज, कब्ज से बचने के लिए फाइबर, पर्याप्त पानी और हल्का पौष्टिक भोजन।"
        }

        val (precEn, precHi) = when (trimester) {
            1 -> "Avoid self-medication; report severe vomiting, spotting, or sharp abdominal pain promptly." to "बिना डॉक्टर की सलाह दवा न लें; तेज उल्टी, ब्लीडिंग या पेट दर्द पर तुरंत जांच कराएं।"
            2 -> "Sleep on your side (prefer left side), wear supportive footwear, and monitor blood pressure." to "बाईं करवट सोएं, आरामदायक चप्पल पहनें और बीपी व शुगर की नियमित जांच कराएं।"
            else -> "Watch for reduced baby kicks, sudden swelling, blurred vision, or fluid leak—contact hospital immediately." to "शिशु की हलचल कम होने, अचानक सूजन, धुंधली दृष्टि या पानी रिसाव पर तुरंत अस्पताल संपर्क करें।"
        }

        val (docEn, docHi) = when {
            w <= 12 -> "Confirm viability scan, NT/NB screening timeline, folic acid, and thyroid/CBC baseline." to "अल्ट्रासाउंड डेट, NT स्कैन, फोलिक एसिड और थायरॉइड/CBC जांच पर चर्चा करें।"
            w <= 20 -> "Plan anomaly scan (18-20 wks), iron/calcium supplements, and TT/Tdap schedule." to "एनोमली स्कैन (18-20 सप्ताह), आयरन/कैल्शियम और टीकाकरण शेड्यूल पूछें।"
            w <= 28 -> "Discuss glucose tolerance test (GTT), hemoglobin check, and kick-counting guidance." to "शुगर जांच (GTT), हीमोग्लोबिन और किक काउंटिंग के बारे में पूछें।"
            else -> "Review birth plan, hospital bag, labor warning signs, and weekly antenatal checkups." to "डिलीवरी प्लान, अस्पताल बैग, लेबर के लक्षण और साप्ताहिक जांच पर चर्चा करें।"
        }

        val base = PregnancyWeekInfo(
            week = w,
            trimester = trimester,
            fruitEn = anchor.fruitEn,
            fruitHi = anchor.fruitHi,
            lengthCm = anchor.length,
            weightDesc = anchor.weight,
            brainDevEn = brainEn,
            brainDevHi = brainHi,
            organDevEn = organEn,
            organDevHi = organHi,
            movementEn = moveEn,
            movementHi = moveHi,
            motherChangesEn = motherEn,
            motherChangesHi = motherHi,
            nutritionEn = nutrEn,
            nutritionHi = nutrHi,
            precautionsEn = precEn,
            precautionsHi = precHi,
            doctorTopicsEn = docEn,
            doctorTopicsHi = docHi
        )
        return PregnancyMultilingualData.getLocalizedBullets(w, trimester, base, lang)
    }

    fun getWeeklySummaryLabel(info: PregnancyWeekInfo, lang: AppLang): String {
        val fruit = PregnancyMultilingualData.getFruitLabel(info.week, info.fruitEn, info.fruitHi, lang)
        return PregnancyMultilingualData.getWeekSummary(info.week, fruit, info.lengthCm, info.weightDesc, lang)
    }

    fun getWeeklyBabyLetter(
        weekNumber: Int,
        babyNickname: String,
        lang: AppLang,
        voiceLangCode: String = lang.code
    ): String {
        val effectiveLang = AppLang.fromCode(voiceLangCode.ifBlank { lang.code })
        val info = getWeekInfo(weekNumber, effectiveLang)
        val fruit = PregnancyMultilingualData.getFruitLabel(info.week, info.fruitEn, info.fruitHi, effectiveLang)
        val brain = if (effectiveLang == AppLang.HI) info.brainDevHi else info.brainDevEn
        val move = if (effectiveLang == AppLang.HI) info.movementHi else info.movementEn
        return PregnancyMultilingualData.getWeeklyBabyLetter(
            week = info.week,
            nickname = babyNickname,
            fruitLabel = fruit,
            brainDev = brain,
            movement = move,
            lang = effectiveLang
        )
    }

    data class AncMilestoneItem(
        val code: String,
        val trimester: Int,
        val weekWindow: String,
        val titleEn: String,
        val titleHi: String,
        val reminderType: String
    )

    val ancMilestones = listOf(
        AncMilestoneItem("ANC_VIABILITY", 1, "W6–8", "Viability / Dating Ultrasound", "वायबिलिटी / डेटिंग अल्ट्रासाउंड", "TEST"),
        AncMilestoneItem("ANC_NT_SCAN", 1, "W11–13", "NT / NB Ultrasound Scan", "NT / NB गर्भ स्कैन (11–13 सप्ताह)", "TEST"),
        AncMilestoneItem("ANC_TT_1", 2, "W14–20", "TT / Tdap Vaccine (as advised)", "TT / Tdap टीकाकरण (डॉक्टर सलाह अनुसार)", "VACCINATION"),
        AncMilestoneItem("ANC_ANOMALY", 2, "W18–20", "TIFFA / Anomaly Ultrasound", "एनोमली / TIFFA स्कैन (18–20 सप्ताह)", "TEST"),
        AncMilestoneItem("ANC_OGTT", 2, "W24–28", "Glucose Tolerance Test (OGTT) & Hb", "शुगर जांच (OGTT) व हीमोग्लोबिन", "TEST"),
        AncMilestoneItem("ANC_GROWTH", 3, "W32–36", "3rd Trimester Fetal Growth Scan", "तीसरी तिमाही ग्रोथ और पानी स्कैन", "TEST")
    )

    data class HospitalBagItem(
        val code: String,
        val titleEn: String,
        val titleHi: String
    )

    val hospitalBagItems = listOf(
        HospitalBagItem("BAG_DOCS", "Saved Reports File, ID Card & Insurance", "पुरानी रिपोर्ट फाइल, आधार व बीमा कार्ड"),
        HospitalBagItem("BAG_MOTHER", "2–3 Front-Open Kurtis / Gowns & Maternity Pads", "माँ के आरामदायक कपड़े व मैटरनिटी पैड्स"),
        HospitalBagItem("BAG_BABY", "Soft Cotton Newborn Clothes, Cap, Socks & Swaddle", "नवजात के सूती कपड़े, टोपी, मोज़े व स्वैडल"),
        HospitalBagItem("BAG_DIAPERS", "Newborn Diapers, Gentle Wipes & Rash Cream", "नवजात डायपर, वाइप्स व रेश क्रीम"),
        HospitalBagItem("BAG_TOILET", "Towels, Slippers, Water Bottle & Toiletries", "तौलिया, चप्पल, पानी की बोतल व जरूरी सामान"),
        HospitalBagItem("BAG_CHARGER", "Phone Charger, Power Bank & Emergency Cash", "फ़ोन चार्जर, पावर बैंक व इमरजेंसी कैश")
    )
}
