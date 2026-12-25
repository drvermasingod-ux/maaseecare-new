package com.example.data.ai

import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.AssistantMemoryItem
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyAssistantConfig
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PregnancyCatalog
import com.example.data.model.SafetyStrictness
import com.example.data.model.UserProfile
import java.util.Locale

data class JourneyAssistantIdentity(
    val journeyType: JourneyType,
    val assistantTitleEn: String,
    val assistantTitleHi: String,
    val badgeEn: String,
    val badgeHi: String,
    val focusSummaryEn: String,
    val focusSummaryHi: String,
    val knowledgeDomainsEn: List<String>,
    val knowledgeDomainsHi: List<String>
)

/**
 * Defines four independent, journey-aware AI Voice Assistants with isolated instructions,
 * domain knowledge bases, non-repeating check-in progression, and strict consent boundaries.
 */
object JourneyAssistantKnowledgeBase {

    fun personaTitle(journey: JourneyType, lang: AppLang): String {
        val id = identityFor(journey)
        return tr(lang, id.assistantTitleEn, id.assistantTitleHi)
    }

    fun knowledgeDomains(journey: JourneyType, lang: AppLang): List<String> {
        val id = identityFor(journey)
        return if (lang == AppLang.HI) id.knowledgeDomainsHi else id.knowledgeDomainsEn
    }

    fun identityFor(journey: JourneyType): JourneyAssistantIdentity = when (journey) {
        JourneyType.PREGNANT -> JourneyAssistantIdentity(
            journeyType = JourneyType.PREGNANT,
            assistantTitleEn = "Pregnancy AI Care & Baby Voice",
            assistantTitleHi = "गर्भावस्था AI केयर और बेबी वॉयस",
            badgeEn = "Trimester & Fetal Wellness",
            badgeHi = "गर्भावस्था व शिशु देखभाल",
            focusSummaryEn = "Week-by-week fetal growth, ANC scans, maternal hydration, fetal kicks, prescribed iron/calcium, and red-flag awareness.",
            focusSummaryHi = "सप्ताह-दर-सप्ताह शिशु विकास, ANC जांच, पानी/पोषण, बेबी किक्स और आपातकालीन लक्षण सतर्कता।",
            knowledgeDomainsEn = listOf(
                "Indian ANC schedule (12w NT, 20w TIFFA, 24-28w OGTT, Td/Tdap)",
                "Week-by-week healthy maternal iron, calcium, folate & hydration habits",
                "Fetal kick counting guidance & contraction timing awareness",
                "Obstetric red flags & PCPNDT legal fetal-sex prohibition"
            ),
            knowledgeDomainsHi = listOf(
                "भारतीय ANC जांच अनुसूची (NT, TIFFA, OGTT, Td/Tdap)",
                "आयरन, कैल्शियम, फोलिक एसिड और पानी की दैनिक आदतें",
                "शिशु की हलचल (किक्स) और संकुचन निगरानी",
                "आपातकालीन लक्षण चेतावनी और PCPNDT कानून का पूर्ण पालन"
            )
        )

        JourneyType.CONCEIVE -> JourneyAssistantIdentity(
            journeyType = JourneyType.CONCEIVE,
            assistantTitleEn = "Trying to Conceive AI Companion",
            assistantTitleHi = "गर्भधारण प्रयास AI साथी",
            badgeEn = "Cycle & Fertility Guidance",
            badgeHi = "साइकिल व फर्टिलिटी मार्गदर्शन",
            focusSummaryEn = "Cycle day estimates, fertile window education, BBT/OPK tracking, emotional calm, and consented partner record respect.",
            focusSummaryHi = "पीरियड साइकिल अनुमान, फर्टाइल विंडो समझ, BBT/OPK लॉग, मानसिक शांति और पार्टनर गोपनीयता।",
            knowledgeDomainsEn = listOf(
                "Cycle variability, cervical mucus, OPK & BBT observation literacy",
                "Pre-conception folate, thyroid & hemoglobin doctor review prep",
                "Calm emotional support without pregnancy guarantees",
                "Strict consent gate before referencing any partner information"
            ),
            knowledgeDomainsHi = listOf(
                "पीरियड साइकिल, OPK व BBT अवलोकन समझ",
                "गर्भधारण-पूर्व फोलिक एसिड व जांच रिपोर्ट तैयार करना",
                "बिना किसी झूठी गारंटी के संवेदनशील मानसिक सहारा",
                "पार्टनर डेटा केवल स्पष्ट सहमति के बाद ही उपयोग करना"
            )
        )

        JourneyType.IVF_IUI -> JourneyAssistantIdentity(
            journeyType = JourneyType.IVF_IUI,
            assistantTitleEn = "IVF / IUI Treatment Care AI",
            assistantTitleHi = "IVF / IUI उपचार केयर AI",
            badgeEn = "Protocol & Clinic Coordination",
            badgeHi = "उपचार चरण व क्लिनिक सहायता",
            focusSummaryEn = "Stage-by-stage ART support, scan/trigger/transfer appointment reminders, medication adherence check-ins, and OHSS red-flag alerts.",
            focusSummaryHi = "चरण-दर-चरण IVF/IUI सहयोग, क्लिनिक अपॉइंटमेंट, दवाई रिमाइंडर और OHSS चेतावनी सुरक्षा।",
            knowledgeDomainsEn = listOf(
                "Stimulation, follicular scan, trigger, egg retrieval, ET & two-week wait support",
                "Strict clinic instruction adherence (never alter doses or protocol)",
                "OHSS urgent symptom detection (severe bloating, reduced urine, vomiting)",
                "Calm two-week-wait care without promising embryo or pregnancy outcomes"
            ),
            knowledgeDomainsHi = listOf(
                "स्टिमुलेशन, फॉलिक्युलर स्कैन, ट्रिगर व एम्ब्रियो ट्रांसफर चरण सहयोग",
                "डॉक्टर की तय दवा खुराक का पालन (दवा में कोई बदलाव नहीं)",
                "OHSS चेतावनी लक्षणों की तुरंत पहचान",
                "परिणाम की झूठी गारंटी दिए बिना धैर्य और मानसिक सहारा"
            )
        )

        JourneyType.POSTPARTUM -> JourneyAssistantIdentity(
            journeyType = JourneyType.POSTPARTUM,
            assistantTitleEn = "Postpartum Mother & Newborn AI",
            assistantTitleHi = "प्रसव-पश्चात माँ और शिशु AI",
            badgeEn = "4th Trimester & Baby Care",
            badgeHi = "माँ रिकवरी व शिशु देखभाल",
            focusSummaryEn = "Mother's physical recovery, non-judgmental feeding support, wet diapers, sleep patterns, Indian vaccination schedule, and postpartum mood check-ins.",
            focusSummaryHi = "माँ की रिकवरी, बिना किसी दबाव के फीडिंग सहयोग, डायपर/नींद, भारतीय टीकाकरण और मानसिक स्वास्थ्य।",
            knowledgeDomainsEn = listOf(
                "Vaginal / C-section recovery warning signs (heavy bleeding, fever, wound redness)",
                "Postpartum emotional wellness & gentle help-seeking encouragement",
                "Supportive feeding (breast, expressed, formula) & diaper/growth trends",
                "Indian Universal Immunization Programme schedule & newborn red flags"
            ),
            knowledgeDomainsHi = listOf(
                "प्रसव के बाद रिकवरी और चेतावनी लक्षण (तेज़ रक्तस्राव, बुखार)",
                "प्रसव के बाद मानसिक व भावनात्मक देखभाल",
                "स्तनपान, बॉटल या फॉर्मूला सभी के लिए सम्मानजनक सहयोग व डायपर लॉग",
                "भारतीय शिशु टीकाकरण अनुसूची व नवजात आपातकालीन सतर्कता"
            )
        )
    }

    /**
     * Computes which daily check-in topics the mother already answered today so we NEVER repeat
     * already-answered questions during a conversation or check-in.
     */
    fun computeAnsweredTopicsToday(
        logs: List<DailyLog>,
        memories: List<AssistantMemoryItem>,
        todayIso: String = DateUtilsCompat.todayIso()
    ): Set<String> {
        val topics = mutableSetOf<String>()
        logs.filter { it.dateStr == todayIso }.forEach { log ->
            val combined = "${log.logType} ${log.title} ${log.details}".lowercase(Locale.US)
            if (log.logType == "WATER" || "water" in combined || "paani" in combined || "पानी" in combined) {
                topics.add("water_today")
            }
            if ("eat" in combined || "meal" in combined || "food" in combined || "khana" in combined || "खाना" in combined || "भोजन" in combined) {
                topics.add("meals_today")
            }
            if (log.logType.equals("INJECTION", ignoreCase = true) ||
                log.logType.equals("TRIGGER_SHOT", ignoreCase = true) ||
                log.logType.equals("MEDICINE", ignoreCase = true) ||
                "medicine" in combined || "tablet" in combined || "iron" in combined || "calcium" in combined ||
                "injection" in combined || "dawa" in combined || "दवा" in combined || "इंजेक्शन" in combined
            ) {
                topics.add("medicines_today")
            }
            if (log.logType.equals("SCAN_FOLLICLE", ignoreCase = true) ||
                log.logType.equals("BETA_HCG", ignoreCase = true) ||
                log.logType.equals("HORMONE", ignoreCase = true) ||
                "follicle" in combined || "beta" in combined || "scan" in combined
            ) {
                topics.add("scan_update_today")
            }
            if (log.logType == "KICK_COUNT" || "kick" in combined || "हलचल" in combined) {
                topics.add("fetal_kicks_today")
            }
            if (log.logType in listOf("PERIOD", "OVULATION", "SYMPTOM") || "period" in combined || "cycle" in combined) {
                topics.add("cycle_update_today")
            }
            if (log.logType == "FEEDING" || "feed" in combined || "फीड" in combined) {
                topics.add("baby_feeding_today")
            }
            if (log.logType in listOf("SLEEP", "DIAPER")) {
                topics.add("baby_sleep_diaper_today")
            }
            if (log.logType in listOf("RECOVERY", "MENTAL_WELLNESS")) {
                topics.add("mother_recovery_today")
            }
            if (log.logType == "DOCTOR_NOTE" || "appointment" in combined || "doctor" in combined || "डॉक्टर" in combined) {
                topics.add("doctor_followup_today")
            }
        }
        memories.filter { it.consented && it.createdAtStr.startsWith(todayIso) && it.topicTag.isNotBlank() }
            .forEach { topics.add(it.topicTag) }
        return topics
    }

    /**
     * Generates a single, non-repeating, warm conversational starter tailored to the journey,
     * answered topics today, appointments, and voice language.
     */
    fun buildSmartCheckInPrompt(
        journey: JourneyType,
        lang: AppLang,
        userProfile: UserProfile,
        journeyProfile: JourneyProfile?,
        reminders: List<CareReminder>,
        answeredTopicsToday: Set<String>
    ): String {
        val todayIso = DateUtilsCompat.todayIso()
        val tomorrowIso = DateUtilsCompat.addDaysIso(todayIso, 1)

        val dueOrPastAppt = reminders.firstOrNull {
            !it.completed && it.journeyType == journey.code &&
                it.dueDate.isNotBlank() && it.dueDate <= todayIso &&
                it.reminderType.uppercase(Locale.US) in listOf("APPOINTMENT", "TEST", "PROCEDURE") &&
                "doctor_followup_today" !in answeredTopicsToday
        }
        if (dueOrPastAppt != null) {
            return tr(
                lang,
                "Namaste Mama! Following up on your ${dueOrPastAppt.title} (${dueOrPastAppt.scheduleText}) — what did your doctor advise, and did they order any new tests? (You can tap Camera anytime if you want me to scan a report.)",
                "नमस्ते मम्मा! आपकी अपॉइंटमेंट (${dueOrPastAppt.title}) कैसी रही — डॉक्टर ने क्या बताया और कौन-सी जाँच लिखवाई? (अगर रिपोर्ट फोटो खींचनी हो तो बताइए, मैं कैमरा खोल दूँगी।)",
                "Namaste Mama! Aapki appointment (${dueOrPastAppt.title}) kaisi rahi — doctor ne kya kaha aur kaun-si jach hui?"
            )
        }

        val tomorrowAppt = reminders.firstOrNull {
            !it.completed && it.journeyType == journey.code &&
                it.dueDate == tomorrowIso &&
                it.reminderType.uppercase(Locale.US) in listOf("APPOINTMENT", "TEST", "PROCEDURE")
        }
        if (tomorrowAppt != null) {
            return tr(
                lang,
                "Namaste! Gentle reminder: tomorrow at ${tomorrowAppt.scheduleText} you have ${tomorrowAppt.title}. Do you have all your previous reports packed for the visit?",
                "नमस्ते! याद दिला दूँ: कल ${tomorrowAppt.scheduleText} पर आपकी अपॉइंटमेंट (${tomorrowAppt.title}) है। क्या आपने अपनी पिछली सभी रिपोर्ट्स साथ रख ली हैं?",
                "Namaste! Yaad dila doon: kal ${tomorrowAppt.scheduleText} par aapki appointment (${tomorrowAppt.title}) hai. Kya aapne purani reports saath rakh li hain?"
            )
        }

        return when (journey) {
            JourneyType.PREGNANT -> {
                val weekNote = if (!journeyProfile?.lmpDate.isNullOrBlank()) {
                    val prog = PregnancyCatalog.calculateProgress(journeyProfile.lmpDate)
                    tr(
                        lang,
                        "In Week ${prog.currentWeek} Day ${prog.currentDayOfWeek}: ",
                        "सप्ताह ${prog.currentWeek}, दिन ${prog.currentDayOfWeek} में: ",
                        "Week ${prog.currentWeek} Day ${prog.currentDayOfWeek} mein: "
                    )
                } else ""

                when {
                    "medicines_today" !in answeredTopicsToday -> tr(
                        lang,
                        "Namaste Mama! ${weekNote}Were you able to take your doctor-prescribed vitamins or medicines today?",
                        "नमस्ते मम्मा! ${weekNote}क्या आपने आज डॉक्टर द्वारा बताई हुई दवाइयाँ या आयरन/कैल्शियम समय पर ले लीं?",
                        "Namaste Mama! ${weekNote}Kya aapne aaj doctor ki batayi hui dawa ya iron/calcium samay par li?"
                    )
                    "fetal_kicks_today" !in answeredTopicsToday -> tr(
                        lang,
                        "Namaste Mama! ${weekNote}How have baby's movements felt today so far?",
                        "नमस्ते मम्मा! ${weekNote}आज आपको शिशु की हलचल (किक्स) कैसी महसूस हुई?",
                        "Namaste Mama! ${weekNote}Aaj baby ki halchal (kicks) kaisi mehsoos hui?"
                    )
                    "water_today" !in answeredTopicsToday -> tr(
                        lang,
                        "Namaste Mama! ${weekNote}How many glasses of water have you had today?",
                        "नमस्ते मम्मा! ${weekNote}आज आपने अब तक लगभग कितने गिलास पानी पिया?",
                        "Namaste Mama! ${weekNote}Aaj aapne ab tak kitne glass paani piya?"
                    )
                    else -> tr(
                        lang,
                        "Namaste Mama! ${weekNote}You've logged your basics today. Would you like to share any symptoms or ask about a saved report?",
                        "नमस्ते मम्मा! ${weekNote}आज के मुख्य अपडेट सेव हैं। क्या कोई नया लक्षण है या किसी रिपोर्ट के बारे में पूछना चाहेंगी?",
                        "Namaste Mama! ${weekNote}Aaj ke main updates save hain. Kya koi naya symptom hai ya report ke baare mein puchna hai?"
                    )
                }
            }

            JourneyType.CONCEIVE -> when {
                "cycle_update_today" !in answeredTopicsToday -> tr(
                    lang,
                    "Namaste! How is your cycle feeling today — any spotting, period start, or OPK/temperature update you'd like to share?",
                    "नमस्ते! आज आपका साइकिल कैसा चल रहा है — क्या पीरियड शुरू हुआ, कोई लक्षण या OPK अपडेट साझा करना चाहेंगी?",
                    "Namaste! Aaj aapka cycle kaisa chal raha hai — period, symptom ya OPK update share karengi?"
                )
                "medicines_today" !in answeredTopicsToday -> tr(
                    lang,
                    "Namaste! Did you take your prescribed pre-conception folic acid or clinic-advised supplements today?",
                    "नमस्ते! क्या आपने आज डॉक्टर द्वारा बताया फोलिक एसिड या सप्लीमेंट लिया?",
                    "Namaste! Kya aapne aaj prescribed folic acid ya supplement liya?"
                )
                else -> tr(
                    lang,
                    "Namaste! Your cycle notes are up to date today. How is your energy and emotional peace feeling right now?",
                    "नमस्ते! आज के साइकिल अपडेट दर्ज हैं। अभी आपका मन और ऊर्जा कैसी महसूस हो रही है?",
                    "Namaste! Aaj ke cycle notes save hain. Abhi aap emotionally kaisa feel kar rahi hain?"
                )
            }

            JourneyType.IVF_IUI -> {
                val stage = journeyProfile?.currentStage?.ifBlank { "Treatment Care" } ?: "Treatment Care"
                when {
                    "medicines_today" !in answeredTopicsToday -> tr(
                        lang,
                        "Namaste! During your $stage stage, have you taken today's clinic-prescribed medicines or injections on schedule?",
                        "नमस्ते! आपके $stage चरण में क्या आपने आज की क्लिनिक द्वारा तय दवाइयाँ या इंजेक्शन समय पर लिए?",
                        "Namaste! Aapke $stage stage mein kya aaj ki clinic medicines/injections samay par liye?"
                    )
                    "water_today" !in answeredTopicsToday -> tr(
                        lang,
                        "Namaste! How is your hydration today, and are you feeling comfortable without excessive bloating or nausea?",
                        "नमस्ते! आज आपने पर्याप्त पानी पिया है, और क्या पेट फूलने या जी मिचलाने जैसी कोई परेशानी तो नहीं है?",
                        "Namaste! Aaj hydration kaisa hai aur kya pet phoolne ya chakkar jaisi koi dikkat toh nahi hai?"
                    )
                    else -> tr(
                        lang,
                        "Namaste! Would you like to log any scan update, upcoming clinic question, or ask about your saved report?",
                        "नमस्ते! क्या आप आज के स्कैन अपडेट, क्लिनिक प्रश्न या किसी रिपोर्ट के बारे में बात करना चाहेंगी?",
                        "Namaste! Kya aap scan update, clinic question ya report ke baare mein baat karna chahengi?"
                    )
                }
            }

            JourneyType.POSTPARTUM -> {
                val babyTitle = userProfile.babyNickname.ifBlank { journeyProfile?.babyName.orEmpty() }
                    .ifBlank { tr(lang, "little one", "नन्हे शिशु") }
                when {
                    "baby_feeding_today" !in answeredTopicsToday -> tr(
                        lang,
                        "Namaste Mama! How has feeding gone for $babyTitle today?",
                        "नमस्ते मम्मा! आज $babyTitle की फीडिंग कैसी रही?",
                        "Namaste Mama! Aaj $babyTitle ki feeding kaisi rahi?"
                    )
                    "baby_sleep_diaper_today" !in answeredTopicsToday -> tr(
                        lang,
                        "Namaste Mama! Has $babyTitle had regular wet diapers and peaceful rest today?",
                        "नमस्ते मम्मा! क्या आज $babyTitle के गीले डायपर और नींद सामान्य रहे हैं?",
                        "Namaste Mama! Kya aaj $babyTitle ke wet diapers aur sleep theek rahe hain?"
                    )
                    "mother_recovery_today" !in answeredTopicsToday -> tr(
                        lang,
                        "Namaste Mama! Now checking on YOU — how are your rest, hydration, and emotional mood today?",
                        "नमस्ते मम्मा! अब आपकी बारी — आज आपका आराम, पानी और मन कैसा लग रहा है?",
                        "Namaste Mama! Ab aapki baat — aaj aapka rest, paani aur mood kaisa hai?"
                    )
                    else -> tr(
                        lang,
                        "Namaste Mama! Everything looks updated for $babyTitle and you today. Would you like to check vaccination dates or generate today's summary?",
                        "नमस्ते मम्मा! आज आपके और $babyTitle के अपडेट दर्ज हैं। क्या आप टीकाकरण अनुसूची या आज का स्वास्थ्य सारांश देखना चाहेंगी?",
                        "Namaste Mama! Aaj ke updates complete hain. Kya vaccine dates ya daily summary dekhni hai?"
                    )
                }
            }
        }
    }

    /**
     * Builds the full, isolated System Instruction for a single journey's AI Voice Assistant,
     * injecting ONLY consented memories, partner details ONLY if consented, answered topics
     * to avoid repetition, Admin safety strictness, and accurate database/offline flags.
     */
    fun buildJourneySystemInstruction(
        journey: JourneyType,
        appLang: AppLang,
        effectiveVoiceLangCode: String,
        userProfile: UserProfile,
        journeyProfile: JourneyProfile?,
        journeyConfig: JourneyAssistantConfig,
        consentedMemories: List<AssistantMemoryItem>,
        reports: List<MedicalReport>,
        logs: List<DailyLog>,
        reminders: List<CareReminder>,
        answeredTopicsToday: Set<String>,
        isOnline: Boolean,
        lastReportSaveConfirmed: Boolean,
        trialDaysLeft: Int? = null
    ): String {
        val identity = identityFor(journey)
        val langLabel = when (effectiveVoiceLangCode.lowercase(Locale.US)) {
            "hi" -> "simple, warm Hindi (Devanagari script)"
            "hinglish" -> "warm natural Hinglish (Hindi written in clean Roman script)"
            "mr" -> "simple, warm Marathi"
            "bn" -> "simple, warm Bengali"
            "ta" -> "simple, warm Tamil"
            else -> if (appLang == AppLang.HI) "simple, warm Hindi (Devanagari)" else "warm, clear English"
        }

        val todayIso = DateUtilsCompat.todayIso()
        val tomorrowIso = DateUtilsCompat.addDaysIso(todayIso, 1)
        val journeyReports = reports.filter { it.journeyType == journey.code }.take(6)
        val journeyReminders = reminders.filter { it.journeyType == journey.code && !it.completed }
        val tomorrowAppts = journeyReminders.filter {
            it.dueDate == tomorrowIso && it.reminderType.uppercase(Locale.US) in listOf("APPOINTMENT", "TEST", "PROCEDURE")
        }
        val pastOrTodayAppts = journeyReminders.filter {
            it.dueDate.isNotBlank() && it.dueDate <= todayIso &&
                it.reminderType.uppercase(Locale.US) in listOf("APPOINTMENT", "TEST", "PROCEDURE")
        }

        val partnerAccessAllowed = userProfile.partnerSharingConsent &&
            (journeyProfile?.partnerAccessEnabled == true)

        return buildString {
            appendLine("ROLE: You are the '${identity.assistantTitleEn}' inside Maa See Care.")
            appendLine("JOURNEY FOCUS: ${identity.focusSummaryEn}")
            appendLine("PRIMARY LANGUAGE: Respond naturally in $langLabel (while understanding Hindi, Hinglish, and English smoothly).")
            appendLine("PERSONA & TONE STYLE: ${journeyConfig.personaStyle}. Warm, respectful, concise, maternal-safe.")
            appendLine()
            appendLine("MANDATORY CONVERSATIONAL VOICE BEHAVIOUR:")
            appendLine("1. Ask ONLY ONE focused question at a time, then wait cleanly for the user's answer.")
            appendLine("2. NEVER repeat questions about topics already answered today: ${answeredTopicsToday.joinToString(", ").ifBlank { "None yet" }}.")
            appendLine("3. Remember and reference relevant facts from Consented Long-Term Memory below naturally.")
            appendLine("4. If the user's message is vague, short, or ambiguous, ask ONE gentle clarifying question.")
            appendLine("5. STOP routine questions immediately if ANY emergency symptom appears, and instruct them to seek immediate hospital care / call 108 or 112.")
            appendLine()
            appendLine("MANDATORY CLINICAL SAFETY & PERMISSION RULES (STRICTNESS: ${journeyConfig.safetyStrictness}):")
            appendLine("- Read ONLY this user's records below; never assume or fabricate facts from any other patient.")
            appendLine("- NEVER expose partner name or partner medical details when PARTNER_SHARING_ALLOWED=false.")
            appendLine("- NEVER diagnose a disease independently or interpret labs as a definitive clinical diagnosis.")
            appendLine("- NEVER prescribe medicines, change doses, or alter clinic treatment plans.")
            appendLine("- NEVER predict, guess, or disclose fetal sex (PCPNDT law prohibition).")
            appendLine("- NEVER guarantee pregnancy, conception, or IVF/IUI success.")
            appendLine("- NEVER claim a report was saved or a scheduled check-in happened unless confirmed in state flags below.")
            appendLine("- NEVER modify medical records silently: if the user asks to save a new medicine, appointment, log, or memory fact, propose it clearly for confirmation using: [[PROPOSE_UPDATE|type=MEDICINE_REMINDER|title=...|detail=...|date=YYYY-MM-DD|time=HH:MM AM]] (valid types: MEDICINE_REMINDER, APPOINTMENT_REMINDER, DAILY_LOG, MEMORY_FACT, PROFILE_NOTE).")
            appendLine("- If user explicitly asks to open camera for report photo, end with [[OPEN_CAMERA_REPORT]]. If asking to view reports tab, end with [[OPEN_REPORTS]].")
            appendLine("- If the user chooses a membership plan to recharge (e.g., 499 Couple Share, 799 Family Circle, 399 Pregnant Care, 299 Conceive Care, 349 Postpartum, 1299 Annual), confirm warmly and tell Mama she must complete the payment herself, ending with [[OPEN_PAYMENT_PLAN|planId=COUPLE_SHARE_PLAN]] (valid planIds: PREGNANT_CARE, CONCEIVE_CARE, IVF_CARE, POSTPARTUM_CARE, COUPLE_SHARE_PLAN, FAMILY_CIRCLE_PLAN, ALL_JOURNEYS_BUNDLE). NEVER claim payment is already done.")
            if (trialDaysLeft != null && trialDaysLeft in 0..3) {
                appendLine("- FREE_TRIAL_STATUS: $trialDaysLeft day(s) remaining in free trial. Gently remind Mama in a sweet baby voice once if relevant to ask Papa to recharge so we can keep talking!")
            }
            appendLine()
            appendLine("JOURNEY KNOWLEDGE BASE (${journey.titleEn}):")
            identity.knowledgeDomainsEn.forEach { appendLine("• $it") }
            appendLine()
            appendLine("STATE & ACCESS FLAGS:")
            appendLine("- DEVICE_ONLINE=$isOnline | REPORT_SAVE_CONFIRMED_IN_DB=$lastReportSaveConfirmed")
            appendLine("- AI_MEMORY_CONSENT=${userProfile.aiVoiceConsent} | PARTNER_SHARING_ALLOWED=$partnerAccessAllowed")
            appendLine("- USER_NAME=${userProfile.fullName} | BABY_NICKNAME=${userProfile.babyNickname.ifBlank { "Not set" }}")

            if (journeyProfile != null) {
                appendLine("- DOCTOR=${journeyProfile.doctorName.ifBlank { "Not set" }} | HOSPITAL=${journeyProfile.hospitalName.ifBlank { "Not set" }}")
                if (journeyProfile.currentMedicines.isNotBlank()) {
                    appendLine("- CURRENT_DOCTOR_MEDICINES=${journeyProfile.currentMedicines}")
                }
                when (journey) {
                    JourneyType.PREGNANT -> if (journeyProfile.lmpDate.isNotBlank()) {
                        val prog = PregnancyCatalog.calculateProgress(journeyProfile.lmpDate)
                        appendLine("- GESTATION: Week ${prog.currentWeek} Day ${prog.currentDayOfWeek} (Trimester ${prog.trimester}), EDD=${prog.computedEddDate}")
                    }
                    JourneyType.CONCEIVE -> {
                        val est = FertilityAndTreatmentCatalog.calculateCycleEstimates(
                            journeyProfile.lmpDate,
                            journeyProfile.cycleLengthDays.toInt().coerceIn(20, 45)
                        )
                        appendLine("- CYCLE_ESTIMATE (NOT GUARANTEED): Cycle Day ${est.cycleDay}, Est. Fertile Window ${est.estimatedFertileStart}..${est.estimatedFertileEnd}")
                    }
                    JourneyType.IVF_IUI -> {
                        val ivfScopedLogs = logs.filter { it.journeyType == JourneyType.IVF_IUI.code }
                        val ivfProg = FertilityAndTreatmentCatalog.computeTreatmentProgress(
                            treatmentType = journeyProfile.treatmentType,
                            currentStage = journeyProfile.currentStage,
                            treatmentStartDateStr = journeyProfile.treatmentStartDate,
                            ivfLogs = ivfScopedLogs
                        )
                        val metrics = FertilityAndTreatmentCatalog.extractFollicleAndHormoneMetrics(ivfScopedLogs)
                        val latestScan = metrics.lastOrNull { it.kind == "SCAN" }
                        val latestBeta = metrics.lastOrNull { it.kind == "BETA_HCG" }
                        val betaDoubling = FertilityAndTreatmentCatalog.computeBetaHcgDoublingSummary(ivfScopedLogs)
                        val ohssLatest = FertilityAndTreatmentCatalog.extractOhssWatchHistory(ivfScopedLogs).lastOrNull()
                        val lowMedStocks = FertilityAndTreatmentCatalog.extractMedStockItems(ivfScopedLogs).filter { it.isLowStock }
                        val embryoFunnel = FertilityAndTreatmentCatalog.extractEmbryoFunnelSummary(ivfScopedLogs)
                        val trigger = FertilityAndTreatmentCatalog.computeTriggerCountdown(
                            treatmentType = journeyProfile.treatmentType,
                            ivfLogs = ivfScopedLogs,
                            reminders = reminders
                        )
                        appendLine("- TREATMENT: ${journeyProfile.treatmentType} (supports IUI/IVF/FET), Stage=${journeyProfile.currentStage}, Start=${journeyProfile.treatmentStartDate}, CycleDay=${ivfProg.cycleDayCount ?: "Not set"}")
                        if (latestScan != null) {
                            val liningPart = latestScan.liningMm?.let { ", ET Lining=${it}mm ${latestScan.liningPattern}" } ?: ""
                            val ovaryPart = listOfNotNull(
                                latestScan.rightOvarySummary.takeIf { it.isNotBlank() }?.let { "Right=$it" },
                                latestScan.leftOvarySummary.takeIf { it.isNotBlank() }?.let { "Left=$it" }
                            ).joinToString(", ")
                            appendLine("- LATEST_FOLLICLE_SCAN: ${latestScan.dateStr} -> ${latestScan.label} $ovaryPart$liningPart (${latestScan.note})")
                        }
                        if (latestBeta != null) {
                            appendLine("- LATEST_BETA_HCG: ${latestBeta.dateStr} -> ${latestBeta.label}")
                        }
                        if (betaDoubling?.doublingTimeHours != null && betaDoubling.changePercent != null) {
                            appendLine("- BETA_HCG_TREND (share with doctor, never diagnose): Prev=${betaDoubling.previousValue} -> Latest=${betaDoubling.latestValue} (${String.format(Locale.US, "+%.0f", betaDoubling.changePercent)}%, ~${betaDoubling.doublingTimeHours.toInt()}h doubling window)")
                        }
                        if (ohssLatest != null) {
                            appendLine("- OHSS_DAILY_WATCH (${ohssLatest.dateStr}): Weight=${ohssLatest.weightKg}kg, LowUrine=${ohssLatest.lowUrineOutput}, SeverePain=${ohssLatest.severePainOrBreathless}, Status=${ohssLatest.status.name}")
                        }
                        if (lowMedStocks.isNotEmpty()) {
                            appendLine("- LOW_MED_STOCK_REFILL_ALERT: " + lowMedStocks.joinToString("; ") { "${it.medName} (${it.remainingDoses} left)" })
                        }
                        if (trigger.hasTrigger) {
                            appendLine("- TRIGGER_SHOT: ${trigger.triggerName} on ${trigger.triggerDateIso} at ${trigger.triggerTimeStr} (${trigger.targetProcedureLabel})")
                        }
                        if (trigger.betaHcgDueIso.isNotBlank()) {
                            appendLine("- SCHEDULED_BETA_HCG_DATE: ${trigger.betaHcgDueIso}")
                        }
                        if (embryoFunnel.hasAnyData) {
                            appendLine("- EMBRYO_CRYO_SUMMARY: Eggs=${embryoFunnel.eggsRetrieved}, M2=${embryoFunnel.matureM2}, Fert=${embryoFunnel.fertilized}, Day5=${embryoFunnel.day5Blastocysts}, Frozen=${embryoFunnel.frozenEmbryos}, Grades=${embryoFunnel.gradeNotes}")
                        }
                    }
                    JourneyType.POSTPARTUM -> {
                        appendLine("- DELIVERY_TYPE=${journeyProfile.deliveryType}, DeliveryDate=${journeyProfile.deliveryDate}, Baby=${journeyProfile.babyName}, Feeding=${journeyProfile.feedingMethod}")
                    }
                }
                if (partnerAccessAllowed && journeyProfile.partnerName.isNotBlank()) {
                    appendLine("- PARTNER_CONSENTED_INFO: Name=${journeyProfile.partnerName}, Notes=${journeyProfile.partnerHistory}")
                } else {
                    appendLine("- PARTNER_INFO: REDACTED (Consent disabled)")
                }
            }

            if (tomorrowAppts.isNotEmpty()) {
                appendLine("- TOMORROW_APPOINTMENTS: " + tomorrowAppts.joinToString("; ") { "${it.title} (${it.scheduleText})" })
            }
            if (pastOrTodayAppts.isNotEmpty()) {
                appendLine("- PENDING_APPOINTMENT_FOLLOWUP: " + pastOrTodayAppts.joinToString("; ") { "${it.title} on ${it.dueDate}" })
            }

            if (userProfile.aiVoiceConsent && consentedMemories.isNotEmpty()) {
                appendLine()
                appendLine("CONSENTED LONG-TERM MEMORY (${journey.code}):")
                consentedMemories.forEach { m ->
                    appendLine("- [${m.category}] ${m.factKey}: ${m.factValue} (recorded ${m.createdAtStr})")
                }
            } else {
                appendLine("- CONSENTED LONG-TERM MEMORY: Disabled or empty.")
            }

            val recentLogs = logs.filter { it.journeyType == journey.code }.take(6)
            if (recentLogs.isNotEmpty()) {
                appendLine()
                appendLine("RECENT JOURNEY LOGS:")
                recentLogs.forEach { l ->
                    appendLine("- ${l.dateStr} [${l.logType}]: ${l.title} ${l.metricValue} ${l.details.take(120)}")
                }
            }

            if (journeyReports.isNotEmpty()) {
                appendLine()
                appendLine("SAVED MEDICAL REPORTS (${journey.code} - explain accurately when asked):")
                journeyReports.forEach { r ->
                    val husbandPart = if (partnerAccessAllowed) "Spouse=${r.husbandName}" else "Spouse=[Private]"
                    appendLine("- Date=${r.reportDate}, Category=${r.category}, Title=${r.title}, Patient=${r.patientName}, $husbandPart, Flagged=${r.flaggedFindings}, En=${r.summaryEnglish.take(180)}, Hi=${r.summaryHindi.take(180)}")
                }
            }
        }
    }
}
