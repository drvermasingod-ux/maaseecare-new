package com.example.data.model

import com.example.core.AppLang

data class PregnancyDietPlan(
    val trimesterTitle: String,
    val earlyMorning: String,
    val breakfast: String,
    val midMorning: String,
    val lunch: String,
    val eveningSnack: String,
    val dinner: String,
    val avoidTip: String
)

object PregnancyMultilingualData {

    private val fruitsMr = listOf(
        "सूक्ष्म पेशी समूह", "सुईचे टोक", "व्हॅनिलाचा छोटा दाणा", "खसखसीचा दाणा",
        "तिळाचा दाणा", "मसूर डाळीचा दाणा", "ब्लूबेरी", "रासबेरी",
        "द्राक्ष", "स्ट्रॉबेरी", "अंजीर", "लिंबू",
        "वाटाण्याची शेंग", "मोठे लिंबू", "सफरचंद", "अ‍ॅव्होकॅडो / चिकू",
        "नासपती", "ढोबळी मिरची", "आंबा", "केळे",
        "गाजर", "छोटी पपई", "मोठा आंबा", "मक्याचे कणीस",
        "फ्लॉवर", "कोबी", "ब्रोकोली", "वांगे",
        "छोटा भोपळा", "मोठा कोबी", "नारळ", "रताळे / दुधी",
        "अननस", "खरबूज", "गोड खरबूज", "पिकलेली पपई",
        "कोहळा", "छोटे कलिंगड", "भोपळा", "कलिंगड",
        "मध्यम फणस", "पूर्ण वाढलेले कलिंगड"
    )

    private val fruitsBn = listOf(
        "ক্ষুদ্র কোষ গুচ্ছ", "সূচের ডগা", "ছোট ভ্যানিলা দানা", "পোস্ত দানা",
        "তিলের দানা", "মসুর ডাল", "ব্লুবেরি", "রাস্পবেরি",
        "আঙুর", "স্ট্রবেরি", "ডুমুর", "পাতিলেবু",
        "মটরশুঁটি", "বড় লেবু", "আপেল", "সবেদা / অ্যাভোকাডো",
        "নাশপাতি", "ক্যাপসিকাম", "আম", "কলা",
        "গাজর", "ছোট পেঁপে", "বড় আম", "ভুট্টা",
        "ফুলকপি", "বাঁধাকপি", "ব্রকলি", "বেগুন",
        "ছোট মিষ্টি কুমড়ো", "বড় বাঁধাকপি", "নারকেল", "রাঙা আলু / লাউ",
        "আনারস", "বাঙ্গি / ফুটি", "মিষ্টি খরবুজ", "পাকা পেঁপে",
        "চালকুমড়ো", "ছোট তরমুজ", "বড় কুমড়ো", "তরমুজ",
        "মাঝারি কাঁঠাল", "পূর্ণ তরমুজ"
    )

    private val fruitsTa = listOf(
        "நுண்ணிய செல் தொகுப்பு", "ஊசி முனை", "சிறிய வெனிலா விதை", "கசகசா விதை",
        "எள் விதை", "மைசூர் பருப்பு", "அவுரிநெல்லி", "ராஸ்பெர்ரி",
        "திராட்சை", "ஸ்ட்ராபெரி", "அத்திப்பழம்", "எலுமிச்சை",
        "பட்டாணி காய்", "பெரிய எலுமிச்சை", "ஆப்பிள்", "சப்போட்டா / வெண்ணெய் பழம்",
        "பேரிக்காய்", "குடைமிளகாய்", "மாம்பழம்", "வாழைப்பழம்",
        "கேரட்", "சிறிய பப்பாளி", "பெரிய மாம்பழம்", "சோளக்கதிர்",
        "காலிஃபிளவர்", "முட்டைக்கோஸ்", "ப்ரோக்கோலி", "கத்திரிக்காய்",
        "சிறிய பூசணி", "பெரிய முட்டைக்கோஸ்", "தேங்காய்", "சர்க்கரைவள்ளி / சுரைக்காய்",
        "அன்னாசிப்பழம்", "முலாம்பழம்", "இனிப்பு முலாம்பழம்", "நன்கு பழுத்த பப்பாளி",
        "வெண்பூசணி", "சிறிய தர்பூசணி", "பூசணிக்காய்", "தர்பூசணி",
        "நடுத்தர பலாப்பழம்", "முழு தர்பூசணி"
    )

    fun getFruitLabel(week: Int, fruitEn: String, fruitHi: String, lang: AppLang): String {
        val idx = (week - 1).coerceIn(0, 41)
        return when (lang) {
            AppLang.EN -> fruitEn
            AppLang.HI -> fruitHi
            AppLang.HINGLISH -> "$fruitEn ($fruitHi)"
            AppLang.MR -> fruitsMr.getOrElse(idx) { fruitHi }
            AppLang.BN -> fruitsBn.getOrElse(idx) { fruitEn }
            AppLang.TA -> fruitsTa.getOrElse(idx) { fruitEn }
        }
    }

    fun getWeekSummary(week: Int, fruitLabel: String, lengthCm: String, weightDesc: String, lang: AppLang): String =
        when (lang) {
            AppLang.EN -> "Week $week: Baby is comparable in size to a $fruitLabel ($lengthCm, ~$weightDesc). Estimates only; verify exact growth on your ultrasound."
            AppLang.HI -> "सप्ताह $week: शिशु का आकार लगभग $fruitLabel जैसा है ($lengthCm, ~$weightDesc)। यह एक अनुमान है; सटीक माप के लिए अल्ट्रासाउंड रिपोर्ट देखें।"
            AppLang.HINGLISH -> "Week $week: Baby ka aakar lagbhag $fruitLabel jaisa hai ($lengthCm, ~$weightDesc). Sahi jaankari ke liye apne doctor ki ultrasound report dekhein."
            AppLang.MR -> "आठवडा $week: बाळाचा आकार साधारण $fruitLabel एवढा आहे ($lengthCm, ~$weightDesc). ही माहिती अंदाजे आहे; अचूक वाढीसाठी सोनोग्राफी रिपोर्ट पहा."
            AppLang.BN -> "সপ্তাহ $week: আপনার শিশুর আকার এখন প্রায় $fruitLabel-এর মতো ($lengthCm, ~$weightDesc)। সঠিক বৃদ্ধির জন্য ডাক্তারের আল্ট্রাসাউন্ড রিপোর্ট দেখুন।"
            AppLang.TA -> "வாரம் $week: குழந்தையின் அளவு சுமார் $fruitLabel போல உள்ளது ($lengthCm, ~$weightDesc). இது ஒரு மதிப்பீடு மட்டுமே; சரியான வளர்ச்சிக்கு ஸ்கேன் அறிக்கையைப் பார்க்கவும்."
        }

    fun getWeeklyBabyLetter(week: Int, nickname: String, fruitLabel: String, brainDev: String, movement: String, lang: AppLang): String {
        val nick = nickname.ifBlank {
            when (lang) {
                AppLang.EN -> "Your Little One"
                AppLang.HI -> "आपका नन्हा मेहमान"
                AppLang.HINGLISH -> "Aapka Nanha Baby"
                AppLang.MR -> "तुमचे गोंडस बाळ"
                AppLang.BN -> "আপনার ছোট্ট সোনা"
                AppLang.TA -> "உங்கள் செல்லக் குழந்தை"
            }
        }
        return when (lang) {
            AppLang.EN -> "Namaste Mama! It's $nick from Week $week! Today I'm roughly the size of a $fruitLabel. $brainDev $movement Please eat nourishing meals on time, sip water well, and take rest!"
            AppLang.HI -> "नमस्ते मम्मा! मैं $nick बोल रहा/रही हूँ। आज सप्ताह $week में मेरा आकार लगभग $fruitLabel जैसा हो गया है! $brainDev $movement कृपया समय पर खाना खाएं, पानी पिएं और डॉक्टर की दवा न भूलें!"
            AppLang.HINGLISH -> "Namaste Mama! Main $nick bol raha hoon. Aaj Week $week mein mera size lagbhag $fruitLabel jitna ho gaya hai! $brainDev Please samay par khana khayein, paani piyein aur doctor ki batai dawa zaroor lein!"
            AppLang.MR -> "नमस्कार आई! मी तुमचे $nick आठवडा $week मधून बोलत आहे! आज माझा आकार जवळपास $fruitLabel एवढा झाला आहे. $brainDev $movement कृपया वेळेवर पौष्टिक जेवण घ्या, भरपूर पाणी प्या आणि डॉक्टरांचे औषध विसरू नका!"
            AppLang.BN -> "নমস্কার মা! আমি তোমার $nick সপ্তাহ $week থেকে বলছি! আজ আমার আকার প্রায় $fruitLabel-এর মতো হয়েছে। $brainDev $movement দয়া করে সময়মতো পুষ্টিকর খাবার খেও, জল পান করো এবং ডাক্তারের ওষুধ নিতে ভুলো না!"
            AppLang.TA -> "வணக்கம் அம்மா! வாரம் $week-லிருந்து உங்கள் $nick பேசுகிறேன்! இன்று என் அளவு சுமார் $fruitLabel போல உள்ளது. $brainDev $movement தயவுசெய்து நேரத்திற்கு சத்தான உணவு சாப்பிடுங்கள், தண்ணீர் குடியுங்கள், மருந்துகளை மறக்காதீர்கள்!"
        }
    }

    fun localizeBrain(week: Int, en: String, hi: String, lang: AppLang): String = when (lang) {
        AppLang.EN -> en
        AppLang.HI -> hi
        AppLang.HINGLISH -> when {
            week <= 8 -> "Neural tube aur dimag ki shuruati banawat ban rahi hai."
            week <= 16 -> "Brain neurons tezi se jud rahe hain aur face reflexes ban rahe hain."
            week <= 27 -> "Sunne, touch aur neend-jaagne ke brain hisse vikasit ho rahe hain."
            else -> "Dimag tezi se develop ho raha hai aur saans-tapman control majboot ho raha hai."
        }
        AppLang.MR -> when {
            week <= 8 -> "न्यूरल ट्यूब आणि मेंदूची प्राथमिक रचना तयार होत आहे."
            week <= 16 -> "मेंदूतील नसा वेगाने जोडल्या जात आहेत आणि गिळण्याची क्रिया सुरू होत आहे."
            week <= 27 -> "ऐकणे, स्पर्श आणि झोप-जागण्याची लय नियंत्रित करणारा मेंदू विकसित होत आहे."
            else -> "मेंदूच्या घड्या वेगाने विकसित होत आहेत आणि श्वास व तापमान नियंत्रण पक्के होत आहे."
        }
        AppLang.BN -> when {
            week <= 8 -> "নিউরাল টিউব এবং মস্তিষ্কের প্রাথমিক গঠন তৈরি হচ্ছে।"
            week <= 16 -> "মস্তিষ্কে স্নায়ু সংযোগ দ্রুত বাড়ছে এবং মুখের নড়াচড়া তৈরি হচ্ছে।"
            week <= 27 -> "শোনা, স্পর্শ এবং ঘুম-জাগার ছন্দ নিয়ন্ত্রণকারী মস্তিষ্কের অংশ বিকশিত হচ্ছে।"
            else -> "মস্তিষ্কের ভাঁজ দ্রুত তৈরি হচ্ছে এবং শ্বাস ও তাপমাত্রা নিয়ন্ত্রণ উন্নত হচ্ছে।"
        }
        AppLang.TA -> when {
            week <= 8 -> "நரம்புக் குழாய் மற்றும் ஆரம்ப மூளை அமைப்பு உருவாகத் தொடங்குகிறது."
            week <= 16 -> "மூளை நரம்பு இணைப்புகள் வேகமாக வளர்ந்து விழுங்கும் திறன் உருவாகிறது."
            week <= 27 -> "கேட்டல், தொடுதல் மற்றும் தூக்க-விழிப்பு ஒழுங்கைக் கட்டுப்படுத்தும் பகுதிகள் வளர்கின்றன."
            else -> "மூளை மடிப்புகள் வேகமாக வளர்ந்து சுவாசம் மற்றும் உடல் வெப்பநிலை கட்டுப்பாடு மேம்படுகிறது."
        }
    }

    fun localizeOrgan(week: Int, en: String, hi: String, lang: AppLang): String = when (lang) {
        AppLang.EN -> en
        AppLang.HI -> hi
        AppLang.HINGLISH -> when {
            week <= 12 -> "Dil ki dhadkan niyamit ho rahi hai; kidney, liver aur haath-pair ban rahe hain."
            week <= 27 -> "Phephdon (lungs) mein air sacs ban rahe hain aur pet-pachan abhyas kar raha hai."
            else -> "Janam ke baad saans lene ke liye lungs tayyar ho rahe hain aur sharir mein garmahat ki parat ban rahi hai."
        }
        AppLang.MR -> when {
            week <= 12 -> "हृदयाचे ठोके नियमित होत आहेत आणि मूत्रपिंड, यकृत व हात-पाय तयार होत आहेत."
            week <= 27 -> "फुफ्फुसात हवेच्या पिशव्या तयार होत आहेत आणि पचनसंस्था सराव करत आहे."
            else -> "जन्मानंतर श्वास घेण्यासाठी फुफ्फुसे तयार होत आहेत आणि शरीरावर संरक्षण देणारी चरबी वाढत आहे."
        }
        AppLang.BN -> when {
            week <= 12 -> "হৃদস্পন্দন নিয়মিত হচ্ছে এবং কিডনি, লিভার ও অঙ্গপ্রত্যঙ্গ গঠিত হচ্ছে।"
            week <= 27 -> "ফুসফুসে বায়ুথলি তৈরি হচ্ছে এবং পরিপাকতন্ত্র অনুশীলন করছে।"
            else -> "জন্মের পর শ্বাস নেওয়ার জন্য ফুসফুস প্রস্তুত হচ্ছে এবং শরীরে উষ্ণতার স্তর জমছে।"
        }
        AppLang.TA -> when {
            week <= 12 -> "இதயத் துடிப்பு சீராகிறது; சிறுநீரகம், கல்லீரல் மற்றும் கை-கால் பகுதிகள் உருவாகின்றன."
            week <= 27 -> "நுரையீரலில் காற்றுப் பைகள் உருவாகி செரிமான மண்டலம் பயிற்சி செய்கிறது."
            else -> "பிறந்த பின் சுவாசிக்க நுரையீரல் தயாராகி உடலில் வெப்பப் பாதுகாப்பு அடுக்கு உருவாகிறது."
        }
    }

    fun localizeMovement(week: Int, en: String, hi: String, lang: AppLang): String = when (lang) {
        AppLang.EN -> en
        AppLang.HI -> hi
        AppLang.HINGLISH -> when {
            week <= 12 -> "Choti-choti halchal shuru ho gayi hai, jo abhi bahar se mehsoos nahi hoti."
            week <= 20 -> "Pehli halki phadphadahat (quickening) aur haath-pair chalana shuru!"
            week <= 28 -> "Saaf kicks, karwat badalna aur Maa ki aawaz par reaction shuru ho gaya hai."
            else -> "Tez kicks aur niyamit halchal; doctor ki salah se rozana kicks count karein."
        }
        AppLang.MR -> when {
            week <= 12 -> "छोट्या हालचाली सुरू झाल्या आहेत, पण त्या अजून बाहेरून जाणवत नाहीत."
            week <= 20 -> "पहिली हलकी फडफड आणि हात-पाय हलवण्याची सुरुवात होत आहे."
            week <= 28 -> "स्पष्ट लाथा, वळणे आणि आईच्या आवाजावर प्रतिसाद जाणवू लागतो."
            else -> "ठळक हालचाली आणि लाथा जाणवतात; डॉक्टरांच्या सल्ल्याने रोजच्या किकची नोंद ठेवा."
        }
        AppLang.BN -> when {
            week <= 12 -> "খুব হালকা নড়াচড়া শুরু হয়েছে, তবে এখনো বাইরে থেকে বোঝা যায় না।"
            week <= 20 -> "প্রথম হালকা কাঁপুনি ও হাত-পা নাড়াচাড়া শুরু হয়েছে।"
            week <= 28 -> "স্পষ্ট লাথি, পাশ ফেরা এবং মায়ের কণ্ঠে সাড়া দেওয়া শুরু হয়েছে।"
            else -> "শক্তিশালী নড়াচড়া অনুভূত হয়; ডাক্তারের পরামর্শ অনুযায়ী দৈনিক কিক গুনুন।"
        }
        AppLang.TA -> when {
            week <= 12 -> "சிறிய அசைவுகள் தொடங்குகின்றன, ஆனால் இன்னும் வெளியில் தெரியாது."
            week <= 20 -> "முதல் மென்மையான அசைவும் கை-கால் உதைப்பும் தொடங்குகிறது."
            week <= 28 -> "தெளிவான உதைகள், புரளுதல் மற்றும் அம்மாவின் குரலுக்கு பதில் அசைவு தெரியும்."
            else -> "வலுவான அசைவுகள் தெரியும்; மருத்துவர் அறிவுரைப்படி தினசரி கிக் எண்ணுங்கள்."
        }
    }

    fun getLocalizedBullets(
        week: Int,
        trimester: Int,
        fallback: PregnancyWeekInfo,
        lang: AppLang
    ): PregnancyWeekInfo {
        if (lang == AppLang.EN || lang == AppLang.HI) return fallback
        val fruit = getFruitLabel(week, fallback.fruitEn, fallback.fruitHi, lang)
        val brain = localizeBrain(week, fallback.brainDevEn, fallback.brainDevHi, lang)
        val organ = localizeOrgan(week, fallback.organDevEn, fallback.organDevHi, lang)
        val move = localizeMovement(week, fallback.movementEn, fallback.movementHi, lang)

        val mother = when (lang) {
            AppLang.HINGLISH -> when (trimester) {
                1 -> "Thakaan, matli (morning sickness) aur mood badalna aam baat hai."
                2 -> "Energy behtar hoti hai; pet badhne se halka kamar ya khinchav ho sakta hai."
                else -> "Pet mein bharipan, pairon mein halki sujan aur nakli dard (Braxton Hicks) ho sakte hain."
            }
            AppLang.MR -> when (trimester) {
                1 -> "थकवा, मळमळ आणि मूड बदलणे या काळात सामान्य आहे."
                2 -> "ऊर्जा वाढते; पोट वाढल्यामुळे हलकी कंबर किंवा ओटीपोटात ताण जाणवू शकतो."
                else -> "पोटात जडपणा, पायांवर हलकी सूज आणि सराव कळा (Braxton Hicks) जाणवू शकतात."
            }
            AppLang.BN -> when (trimester) {
                1 -> "ক্লান্তি, বমি বমি ভাব এবং মেজাজের পরিবর্তন এই সময়ে স্বাভাবিক।"
                2 -> "শক্তি কিছুটা ফিরে আসে; পেট বাড়ায় হালকা কোমর ব্যথা বা টান অনুভব হতে পারে।"
                else -> "পেটে ভারী ভাব, পায়ে হালকা ফোলা ও ব্র্যাক্সটন হিকস সংকোচন হতে পারে।"
            }
            AppLang.TA -> when (trimester) {
                1 -> "சோர்வு, காலை மசக்கை மற்றும் மனநிலை மாற்றம் இக்காலத்தில் இயல்பானது."
                2 -> "உடல் ஆற்றல் மேம்படும்; வயிறு வளர்வதால் லேசான முதுகு வலி இருக்கலாம்."
                else -> "வயிற்றில் பாரம், காலில் லேசான வீக்கம் மற்றும் பயிற்சி சுருக்கங்கள் ஏற்படலாம்."
            }
            else -> fallback.motherChangesEn
        }

        val nutr = when (lang) {
            AppLang.HINGLISH -> when (trimester) {
                1 -> "Hari sabziyan (folate), thoda-thoda protein, adrak/nimbu aur 8-10 glass paani."
                2 -> "Iron + Vitamin C (daal, khajoor, amla), Calcium (doodh, dahi, ragi) aur sabut anaaj."
                else -> "Akhrot/beej, kabz se bachne ke liye fiber, paani aur halka paushtik khana."
            }
            AppLang.MR -> when (trimester) {
                1 -> "पालेभाज्या (फोलेट), थोडे-थोडे प्रथिने, लिंबू/आले आणि ८-१० ग्लास पाणी."
                2 -> "लोह व व्हिटॅमिन C (डाळी, खजूर, आवळा), कॅल्शियम (दूध, दही, नाचणी) आणि संपूर्ण धान्य."
                else -> "अक्रोड/बिया, बद्धकोष्ठतेसाठी फायबरयुक्त आहार, भरपूर पाणी आणि हलके पौष्टिक जेवण."
            }
            AppLang.BN -> when (trimester) {
                1 -> "সবুজ শাকসবজি (ফোলেট), অল্প অল্প প্রোটিন, আদা/লেবু ও ৮-১০ গ্লাস জল।"
                2 -> "আয়রন ও ভিটামিন C (ডাল, খেজুর, আমলকী), ক্যালসিয়াম (দুধ, দই, রাগি) ও দানাশস্য।"
                else -> "আখরোট/বীজ, কোষ্ঠকাঠিন্য এড়াতে ফাইবার, পর্যাপ্ত জল এবং হালকা পুষ্টিকর খাবার।"
            }
            AppLang.TA -> when (trimester) {
                1 -> "கீரை வகைகள் (ஃபோலேட்), சிறிது புரதம், இஞ்சி/எலுமிச்சை மற்றும் 8-10 கிளாஸ் தண்ணீர்."
                2 -> "இரும்புச்சத்து + வைட்டமின் C (பருப்பு, பேரீச்சை, நெல்லிக்காய்), கால்சியம் (பால், தயிர், ராகி)."
                else -> "வால்நட்/விதைகள், நார்ச்சத்து உணவு, போதுமான தண்ணீர் மற்றும் சத்தான சிறிய உணவுகள்."
            }
            else -> fallback.nutritionEn
        }

        val prec = when (lang) {
            AppLang.HINGLISH -> when (trimester) {
                1 -> "Bina doctor ki salah dawa na lein; bleeding, tez ulti ya pet dard par turant doctor dekhein."
                2 -> "Left side karwat soyein, comfortable footwear pehnein aur BP/Sugar check karwayein."
                else -> "Kicks kam hone, achanak sujan, dhundhla dikhne ya paani behne par turant hospital jayein."
            }
            AppLang.MR -> when (trimester) {
                1 -> "डॉक्टरांच्या सल्ल्याशिवाय औषध घेऊ नका; रक्तस्त्राव किंवा तीव्र पोटदुखी असल्यास त्वरित दाखवा."
                2 -> "डाव्या कुशीवर झोपा, आरामदायी चप्पल वापरा आणि बीपी व शुगरची नियमित तपासणी करा."
                else -> "बाळाची हालचाल कमी होणे, अचानक सूज, अंधुक दिसणे किंवा पाणी गळती झाल्यास त्वरित रुग्णालयात जा."
            }
            AppLang.BN -> when (trimester) {
                1 -> "ডাক্তারের পরামর্শ ছাড়া ওষুধ খাবেন না; রক্তপাত বা তীব্র পেটব্যথা হলে দ্রুত ডাক্তার দেখান।"
                2 -> "বাম কাত হয়ে ঘুমান, আরামদায়ক জুতো পরুন এবং নিয়মিত বিপি ও সুগার পরীক্ষা করুন।"
                else -> "নড়াচড়া কমে গেলে, হঠাৎ ফোলা, ঝাপসা দেখা বা জল ভাঙলে অবিলম্বে হাসপাতালে যান।"
            }
            AppLang.TA -> when (trimester) {
                1 -> "மருத்துவர் ஆலோசனையின்றி மருந்து சாப்பிடாதீர்கள்; ரத்தப்போக்கு அல்லது கடும் வலி இருந்தால் உடனே செல்லவும்."
                2 -> "இடது பக்கமாகத் திரும்பிப் படுக்கவும், வசதியான காலணி அணியவும், BP/சர்க்கரை சரிபார்க்கவும்."
                else -> "குழந்தை அசைவு குறைந்தாலோ, திடீர் வீக்கம், மங்கலான பார்வை அல்லது நீர் கசிந்தாலோ உடனே மருத்துவமனை செல்லவும்."
            }
            else -> fallback.precautionsEn
        }

        val doc = when (lang) {
            AppLang.HINGLISH -> when {
                week <= 12 -> "Viability scan, NT scan timeline, Folic Acid aur Thyroid/CBC test par baat karein."
                week <= 20 -> "Anomaly scan (18-20 wks), Iron/Calcium aur TT/Tdap vaccine ke baare mein puchein."
                week <= 28 -> "Sugar jach (OGTT), Hemoglobin check aur kick-counting seekhein."
                else -> "Delivery plan, hospital bag, labor ke lakshan aur weekly checkup par charcha karein."
            }
            AppLang.MR -> when {
                week <= 12 -> "व्हायबिलिटी स्कॅन, NT स्कॅन वेळ, फॉलिक अ‍ॅसिड आणि थायरॉईड/CBC तपासणीबद्दल विचारा."
                week <= 20 -> "अ‍ॅनोमली स्कॅन (१८-२० आठवडे), आयर्न/कॅल्शियम आणि TT/Tdap लसीकरणाबद्दल बोला."
                week <= 28 -> "साखर तपासणी (OGTT), हिमोग्लोबिन आणि किक मोजण्याबद्दल माहिती घ्या."
                else -> "प्रसूती योजना, हॉस्पिटल बॅग, प्रसूतीची लक्षणे आणि साप्ताहिक तपासणीबद्दल चर्चा करा."
            }
            AppLang.BN -> when {
                week <= 12 -> "ভায়াবিলিটি স্ক্যান, NT স্ক্যানের সময়, ফলিক অ্যাসিড ও থাইরয়েড/CBC নিয়ে কথা বলুন।"
                week <= 20 -> "অ্যানোমালি স্ক্যান (১৮-২০ সপ্তাহ), আয়রন/ক্যালসিয়াম এবং TT/Tdap টিকার বিষয়ে জানুন।"
                week <= 28 -> "ডায়াবেটিস পরীক্ষা (OGTT), হিমোগ্লোবিন এবং কিক গোনার নিয়ম জেনে নিন।"
                else -> "ডেলিভারি পরিকল্পনা, হসপিটাল ব্যাগ, প্রসবের লক্ষণ ও সাপ্তাহিক চেকআপ নিয়ে আলোচনা করুন।"
            }
            AppLang.TA -> when {
                week <= 12 -> "ஆரம்ப ஸ்கேன், NT ஸ்கேன் நேரம், ஃபோலிக் அமிலம் மற்றும் தைராய்டு/CBC பற்றி கேளுங்கள்."
                week <= 20 -> "அனாமலி ஸ்கேன் (18-20 வாரம்), இரும்பு/கால்சியம் மற்றும் TT/Tdap தடுப்பூசி பற்றி கேளுங்கள்."
                week <= 28 -> "சர்க்கரை பரிசோதனை (OGTT), ஹீமோகுளோபின் மற்றும் கிக் எண்ணும் முறை பற்றி கேளுங்கள்."
                else -> "பிரசவத் திட்டம், மருத்துவமனை பை, பிரசவ அறிகுறிகள் மற்றும் வாராந்திர பரிசோதனை பற்றி பேசுங்கள்."
            }
            else -> fallback.doctorTopicsEn
        }

        return fallback.copy(
            fruitEn = if (lang == AppLang.EN) fallback.fruitEn else fruit,
            fruitHi = fruit,
            brainDevEn = brain,
            brainDevHi = brain,
            organDevEn = organ,
            organDevHi = organ,
            movementEn = move,
            movementHi = move,
            motherChangesEn = mother,
            motherChangesHi = mother,
            nutritionEn = nutr,
            nutritionHi = nutr,
            precautionsEn = prec,
            precautionsHi = prec,
            doctorTopicsEn = doc,
            doctorTopicsHi = doc
        )
    }

    fun getDietPlan(trimester: Int, isVeg: Boolean, lang: AppLang): PregnancyDietPlan {
        val tri = trimester.coerceIn(1, 3)
        return when (lang) {
            AppLang.EN -> when (tri) {
                1 -> PregnancyDietPlan(
                    "Trimester 1 • Folate & Light Digestion",
                    "Warm lemon-ginger water + 4 soaked almonds & 2 raisins",
                    if (isVeg) "Moong dal chilla / vegetable poha + curd" else "Boiled egg / omelette + whole wheat toast + fruit",
                    "Coconut water or fresh seasonal citrus fruit",
                    if (isVeg) "2 phulkas, palak/methi sabzi, yellow dal & salad" else "2 phulkas, grilled fish/chicken curry, dal & greens",
                    "Roasted makhana or fruit chaat with lemon",
                    "Light khichdi / dalia with ghee & steamed veggies",
                    "Avoid papaya (raw/unripe), excess caffeine, and street/raw salads."
                )
                2 -> PregnancyDietPlan(
                    "Trimester 2 • Iron, Calcium & Growth Boost",
                    "Soaked almonds, walnuts + 1 date + warm milk",
                    if (isVeg) "Paneer paratha or ragi idli + sambar" else "Egg bhurji / chicken sandwich + milk",
                    "Amla / orange juice (Vitamin C) or roasted chana",
                    if (isVeg) "Rajma/chole or dal, curd, green sabzi & rice/roti" else "Chicken/fish curry, dal, spinach & roti/rice",
                    "Sprouts chaat or buttermilk (chaas) with peanuts",
                    "2 rotis, paneer/tofu bhurji or lentil soup & salad",
                    "Space tea/coffee away from iron tablets by 1+ hour."
                )
                else -> PregnancyDietPlan(
                    "Trimester 3 • High Fiber, Omega-3 & Energy",
                    "2 walnuts, 4 almonds + lukewarm milk or jeera water",
                    if (isVeg) "Oats vegetable upma / besan chilla + curd" else "2 boiled eggs + oats porridge or multigrain toast",
                    "Fresh pomegranate / banana or coconut water",
                    if (isVeg) "2 multigrain rotis, dal tadka, curd & seasonal sabzi" else "2 rotis, soft fish/chicken stew, dal & greens",
                    "Small bowl sweet corn / fruit & roasted seeds",
                    "Light moong khichdi / vegetable soup (small portion to ease acidity)",
                    "Eat small frequent meals (5–6x/day) and stay upright 30 min after dinner."
                )
            }
            AppLang.HI -> when (tri) {
                1 -> PregnancyDietPlan(
                    "पहली तिमाही • फोलेट व हल्का पाचन",
                    "गुनगुना नींबू-अदरक पानी + 4 भीगे बादाम व 2 किशमिश",
                    if (isVeg) "मूंग दाल चीला / सब्जी पोहा + दही" else "उबला अंडा / ऑमलेट + रोटी/ब्रेड + फल",
                    "नारियल पानी या ताज़ा मौसमी फल (संतरा/सेब)",
                    if (isVeg) "2 रोटी, पालक/मेथी की सब्जी, मूंग-अरहर दाल व सलाद" else "2 रोटी, हल्का चिकन/मछली करी, दाल व हरी सब्जी",
                    "भुना मखाना या हल्का फल चाट",
                    "हल्की मूंग खिचड़ी या दलिया (घी व उबली सब्जियों के साथ)",
                    "कच्चा पपीता, अधिक चाय-कॉफी व बाहर का खुला खाना टालें।"
                )
                2 -> PregnancyDietPlan(
                    "दूसरी तिमाही • आयरन, कैल्शियम व विकास",
                    "भीगे बादाम, 2 अखरोट + 1 खजूर + गुनगुना दूध",
                    if (isVeg) "पनीर पराठा या रागी इडली + सांभर" else "अंडा भुर्जी / चिकन टोस्ट + दूध",
                    "आंवला/संतरा (विटामिन C) या भुना चना",
                    if (isVeg) "दाल/राजमा, कटोरी दही, हरी सब्जी व रोटी/चावल" else "मछली/चिकन, दाल, पालक व रोटी/चावल",
                    "अंकुरित मूंग चाट या छाछ व भुनी मूंगफली",
                    "2 रोटी, पनीर भुर्जी या दाल सूप व सलाद",
                    "आयरन की गोली के 1 घंटे आगे-पीछे चाय/कॉफी व दूध न लें।"
                )
                else -> PregnancyDietPlan(
                    "तीसरी तिमाही • फाइबर, ओमेगा-3 व ऊर्जा",
                    "2 अखरोट, 4 बादाम + गुनगुना दूध या जीरा पानी",
                    if (isVeg) "ओट्स उपमा / बेसन चीला + दही" else "2 उबले अंडे + ओट्स दलिया या ब्रेड",
                    "अनार / केला या ताज़ा नारियल पानी",
                    if (isVeg) "2 मल्टीग्रेन रोटी, दाल तड़का, दही व मौसमी सब्जी" else "2 रोटी, हल्का फिश/चिकन स्टू, दाल व हरी सब्जी",
                    "उबला भुट्टा / मखाना व कद्दू के बीज",
                    "हल्की खिचड़ी / वेजिटेबल सूप (सीने में जलन से बचने हेतु कम मात्रा)",
                    "दिन में 5–6 बार थोड़ा-थोड़ा खाएं और रात के खाने के 30 मिनट बाद तक टहलें।"
                )
            }
            AppLang.HINGLISH -> when (tri) {
                1 -> PregnancyDietPlan(
                    "Trimester 1 • Folate aur Halka Khana",
                    "Gunguna nimbu-adrak paani + 4 bheege badam & 2 kishmish",
                    if (isVeg) "Moong dal chilla / vegetable poha + dahi" else "Ubla anda / omelette + brown bread + fruit",
                    "Nariyal paani ya fresh citrus fruit (santra/seb)",
                    if (isVeg) "2 roti, palak/methi sabzi, daal aur salad" else "2 roti, light chicken/fish curry, daal aur sabzi",
                    "Roasted makhana ya fruit chaat",
                    "Halki moong khichdi ya dalia ghee ke saath",
                    "Kachcha papita, zyada chai/coffee aur bahar ka tala-bhuna avoid karein."
                )
                2 -> PregnancyDietPlan(
                    "Trimester 2 • Iron, Calcium & Baby Growth",
                    "Bheege badam, 2 akhrot + 1 khajoor + doodh",
                    if (isVeg) "Paneer paratha / ragi idli + sambar" else "Egg bhurji / chicken sandwich + milk",
                    "Amla / santra (Vitamin C) ya bhuna chana",
                    if (isVeg) "Daal/rajma, dahi, hari sabzi aur roti/chawal" else "Chicken/fish, daal, palak aur roti/chawal",
                    "Sprouts chaat ya chaas (buttermilk)",
                    "2 roti, paneer bhurji ya dal soup",
                    "Iron tablet aur chai/doodh ke beech 1 ghante ka gap rakhein."
                )
                else -> PregnancyDietPlan(
                    "Trimester 3 • High Fiber, Omega-3 & Energy",
                    "2 akhrot, 4 badam + gunguna doodh",
                    if (isVeg) "Oats upma / besan chilla + dahi" else "2 boiled eggs + oats ya multigrain toast",
                    "Anar / kela ya nariyal paani",
                    if (isVeg) "2 multigrain roti, dal tadka, dahi & sabzi" else "2 roti, light fish/chicken stew, daal & greens",
                    "Sweet corn ya roasted makhana & seeds",
                    "Halki khichdi ya vegetable soup (acidity se bachne ke liye)",
                    "Din mein 5–6 baar thoda-thoda khayein aur sone se pehle 30 min baithein."
                )
            }
            AppLang.MR -> when (tri) {
                1 -> PregnancyDietPlan(
                    "तिमाही १ • फोलेट व हलके पचन",
                    "कोमट लिंबू-आले पाणी + ४ भिजवलेले बदाम व २ मनुका",
                    if (isVeg) "मुगडाळीचा घावण / भाज्यांचे पोहे + दही" else "उकडलेले अंडे + पोळी/टोस्ट + फळ",
                    "नारळ पाणी किंवा ताजे फळ (संत्रे/सफरचंद)",
                    if (isVeg) "२ पोळ्या, पालक/मेथी भाजी, मूग-तूर डाळ व कोशिंबीर" else "२ पोळ्या, हलके चिकन/मासे रस्सा, वरण व भाजी",
                    "भाजलेले मखाणे किंवा फळ चाट",
                    "हलकी मुगडाळीची खिचडी किंवा लापशी तूप घालून",
                    "कच्ची पपई, जास्त चहा-कॉफी व बाहेरील उघडे पदार्थ टाळा."
                )
                2 -> PregnancyDietPlan(
                    "तिमाही २ • लोह, कॅल्शियम व वाढ",
                    "भिजवलेले बदाम, २ अक्रोड + १ खजूर + कोमट दूध",
                    if (isVeg) "पनीर पराठा / नाचणी इडली + सांबार" else "अंडा भुर्जी / चिकन सँडविच + दूध",
                    "आवळा/संत्रे किंवा भाजलेले हरभरे",
                    if (isVeg) "डाळ/राजमा, दही, पालेभाजी व पोळी/भात" else "मासे/चिकन, डाळ, पालक व पोळी/भात",
                    "मोड आलेली कडधान्ये किंवा ताक व शेंगदाणे",
                    "२ पोळ्या, पनीर भुर्जी किंवा डाळीचे सूप",
                    "लोहाची गोळी आणि चहा/दूध यामध्ये १ तासाचे अंतर ठेवा."
                )
                else -> PregnancyDietPlan(
                    "तिमाही ३ • फायबर, ओमेगा-३ व ऊर्जा",
                    "२ अक्रोड, ४ बदाम + कोमट दूध",
                    if (isVeg) "ओट्स उपमा / बेसन पोळा + दही" else "२ उकडलेली अंडी + ओट्स किंवा मल्टीग्रेन टोस्ट",
                    "डाळिंब / केळे किंवा नारळ पाणी",
                    if (isVeg) "२ मल्टीग्रेन भाकरी/पोळी, वरण, दही व भाजी" else "२ पोळ्या, हलके मासे/चिकन सूप, वरण व भाजी",
                    "उकडलेला मका / मखाणे व भोपळ्याच्या बिया",
                    "हलकी खिचडी किंवा भाज्यांचे सूप (अ‍ॅसिडिटी टाळण्यासाठी)",
                    "दिवसातून ५–६ वेळा थोडे थोडे खा आणि रात्रीच्या जेवणानंतर ३० मिनिटे बसा/फिरा."
                )
            }
            AppLang.BN -> when (tri) {
                1 -> PregnancyDietPlan(
                    "প্রথম ত্রৈমাসিক • ফোলেট ও হালকা খাবার",
                    "হালকা গরম লেবু-আদা জল + ৪টি ভেজানো বাদাম ও ২টি কিশমিশ",
                    if (isVeg) "মুগ ডালের চিলা / সবজি পোহা + দই" else "সেদ্ধ ডিম / অমলেট + রুটি/টোস্ট + ফল",
                    "ডাবের জল বা তাজা মৌসুমি ফল",
                    if (isVeg) "২টি রুটি, পালং শাক, মুগ ডাল ও স্যালাড" else "২টি রুটি/ভাত, হালকা মাছের ঝোল বা চিকেন, ডাল ও শাক",
                    "ভাজা মাখানা বা ফলের চাট",
                    "হালকা মুগ খিচুড়ি বা সবজি ডালিয়া ঘি দিয়ে",
                    "কাঁচা পেঁপে, অতিরিক্ত চা-কফি ও বাইরের খোলা খাবার এড়িয়ে চলুন।"
                )
                2 -> PregnancyDietPlan(
                    "দ্বিতীয় ত্রৈমাসিক • আয়রন, ক্যালসিয়াম ও বৃদ্ধি",
                    "ভেজানো বাদাম, ২টি আখরোট + ১টি খেজুর + গরম দুধ",
                    if (isVeg) "পনির পরোটা / রাগি ইডলি + সম্বর" else "ডিম ভুর্জি / চিকেন স্যান্ডউইচ + দুধ",
                    "আমলকী/কমলালেবু (ভিটামিন C) বা ভাজা ছোলা",
                    if (isVeg) "ডাল/রাজমা, টক দই, শাকসবজি ও রুটি/ভাত" else "মাছ/মুরগি, ডাল, পালং শাক ও ভাত/রুটি",
                    "অঙ্কুরিত ছোলা বা ঘোল (ছাঁচ) ও বাদাম",
                    "২টি রুটি, পনির ভুর্জি বা ডালের স্যুপ",
                    "আয়রন ট্যাবলেটের ১ ঘণ্টার মধ্যে চা/কফি বা দুধ খাবেন না।"
                )
                else -> PregnancyDietPlan(
                    "তৃতীয় ত্রৈমাসিক • ফাইবার, ওমেগা-৩ ও শক্তি",
                    "২টি আখরোট, ৪টি বাদাম + হালকা গরম দুধ",
                    if (isVeg) "ওটস উপমা / বেসন চিলা + দই" else "২টি সেদ্ধ ডিম + ওটস বা মাল্টিগ্রেন টোস্ট",
                    "বেদানা / কলা বা ডাবের জল",
                    if (isVeg) "২টি মাল্টিগ্রেন রুটি, ডাল, দই ও সবজি" else "২টি রুটি/ভাত, হালকা মাছ/চিকেন স্টু, ডাল ও শাক",
                    "সেদ্ধ ভুট্টা বা মাখানা ও কুমড়োর বীজ",
                    "হালকা খিচুড়ি / সবজির স্যুপ (অ্যাসিডিটি এড়াতে অল্প করে)",
                    "দিনে ৫–৬ বার অল্প অল্প খান এবং রাতের খাবারের পর ৩০ মিনিট সোজা থাকুন।"
                )
            }
            AppLang.TA -> when (tri) {
                1 -> PregnancyDietPlan(
                    "முதல் மூன்று மாதம் • ஃபோலேட் & எளிய உணவு",
                    "வெதுவெதுப்பான எலுமிச்சை-இஞ்சி நீர் + 4 ஊறவைத்த பாதாம்",
                    if (isVeg) "பாசிப்பருப்பு தோசை / காய்கறி அவல் + தயிர்" else "வேகவைத்த முட்டை + கோதுமை தோசை/பிரெட் + பழம்",
                    "இளநீர் அல்லது புதிய ஆரஞ்சு / ஆப்பிள் பழம்",
                    if (isVeg) "2 சப்பாத்தி / சாதம், கீரை கூட்டு, பருப்பு & சாலட்" else "2 சப்பாத்தி, லேசான மீன்/சிக்கன் குழம்பு, பருப்பு & கீரை",
                    "வறுத்த தாமரை விதை (மக்கானா) அல்லது பழத் துண்டுகள்",
                    "லேசான பாசிப்பருப்பு கிச்சடி அல்லது காய்கறி கஞ்சி",
                    "பச்சை பப்பாளி, அதிக காபி/டீ மற்றும் வெளி உணவைத் தவிர்க்கவும்."
                )
                2 -> PregnancyDietPlan(
                    "இரண்டாம் மூன்று மாதம் • இரும்பு & கால்சியம்",
                    "ஊறவைத்த பாதாம், 2 வால்நட் + 1 பேரீச்சை + வெதுவெதுப்பான பால்",
                    if (isVeg) "பன்னீர் சப்பாத்தி அல்லது ராகி இட்லி + சாம்பார்" else "முட்டை பொரியல் / சிக்கன் சாண்ட்விச் + பால்",
                    "நெல்லிக்காய் / ஆரஞ்சு ஜூஸ் அல்லது வறுத்த கொண்டைக்கடலை",
                    if (isVeg) "பருப்பு/ராஜ்மா, தயிர், பச்சைக் காய்கறி & சாதம்/சப்பாத்தி" else "மீன்/சிக்கன், பருப்பு, கீரை & சாதம்/சப்பாத்தி",
                    "முளைகட்டிய பயறு அல்லது மோர் & வேர்க்கடலை",
                    "2 சப்பாத்தி, பன்னீர் பொரியல் அல்லது பருப்பு சூப்",
                    "இரும்புச்சத்து மாத்திரையுடன் டீ/காபி/பால் சேர்த்து சாப்பிட வேண்டாம் (1 மணி நேர இடைவெளி)."
                )
                else -> PregnancyDietPlan(
                    "மூன்றாம் மூன்று மாதம் • நார்ச்சத்து & ஆற்றல்",
                    "2 வால்நட், 4 பாதாம் + வெதுவெதுப்பான பால்",
                    if (isVeg) "ஓட்ஸ் உப்புமா / கடலை மாவு தோசை + தயிர்" else "2 வேகவைத்த முட்டை + ஓட்ஸ் அல்லது பிரெட்",
                    "மாதுளை / வாழைப்பழம் அல்லது இளநீர்",
                    if (isVeg) "2 சிறுதானிய ரொட்டி, பருப்பு, தயிர் & காய்கறி" else "2 ரொட்டி, லேசான மீன்/சிக்கன் சூப், பருப்பு & கீரை",
                    "வேகவைத்த மக்காச்சோளம் அல்லது பூசணி விதைகள்",
                    "லேசான கிச்சடி / காய்கறி சூப் (நெஞ்செரிச்சல் தவிர்க்க சிறிய அளவு)",
                    "ஒரு நாளில் 5–6 முறை சிறிது சிறிதாக சாப்பிட்டு இரவு உணவிற்கு பின் 30 நிமிடம் நடக்கவும்/உட்காரவும்."
                )
            }
        }
    }
}
