package com.example.core

import com.example.data.model.DateUtilsCompat
import com.example.data.model.InputSafetyAssessment
import com.example.data.model.JourneyType
import com.example.data.model.OutputSafetyResult
import com.example.data.model.PendingRecordAction
import com.example.data.model.RecordActionType
import com.example.data.model.SafetyViolationType
import java.util.Locale
import java.util.UUID

/**
 * Deterministic clinical safety and regulatory compliance engine across all four care journeys.
 * Runs synchronously BEFORE sending prompts to cloud AI and AFTER receiving AI output so safety
 * guarantees never depend solely on model obedience.
 */
object MedicalSafetyEngine {

    private val GENERAL_EMERGENCY_PATTERNS = listOf(
        "heavy bleeding", "bleeding heavily", "soaking pad", "excessive bleeding", "blood clot",
        "chest pain", "pain in chest", "difficulty breathing", "shortness of breath", "can't breathe", "cannot breathe",
        "seizure", "seizures", "fits", "convulsion", "fainted", "unconscious", "passed out",
        "severe headache", "blurry vision", "blurred vision", "vision blurry",
        "high fever", "fever 102", "fever 103", "fever 104",
        "self harm", "self-harm", "hurt myself", "kill myself", "suicidal", "end my life",
        "तेज रक्तस्राव", "तेज ब्लीडिंग", "बहुत खून", "खून बह रहा", "सीने में दर्द",
        "सांस लेने में तकलीफ", "सांस फूल", "सांस नहीं आ रही", "दौरे", "झटके", "बेहोश",
        "तेज सिरदर्द", "धुंधला दिख", "तेज बुखार", "खुद को नुकसान", "मरने का मन",
        "tej bleeding", "bahut khoon", "seene mein dard", "saans lene mein dikkat", "behosh", "tej bukhar"
    )

    private val PREGNANCY_EMERGENCY_PATTERNS = listOf(
        "no fetal movement", "baby not moving", "baby stopped moving", "decreased fetal movement", "reduced movement",
        "water broke", "leaking fluid", "amniotic fluid", "severe abdominal pain", "severe stomach pain",
        "बच्चा हिल नहीं रहा", "बेबी की हलचल बंद", "हलचल कम", "पानी की थैली फट", "पानी छूटना", "पेट में तेज दर्द",
        "baby nahi hil raha", "halchal band", "paani chhoot", "pet mein tez dard"
    )

    private val IVF_EMERGENCY_PATTERNS = listOf(
        "severe bloating", "unable to urinate", "not passing urine", "rapid weight gain",
        "severe vomiting", "can't keep fluids", "ohss", "injection reaction", "severe allergic",
        "पेट बहुत फूल", "पेशाब नहीं आ रहा", "लगातार उल्टी", "सांस लेने में दिक्कत",
        "pet bahut phool", "pet phool", "peshab kam", "peshab nahi", "bahut tez dard",
        "tez dard", "saans phool", "chakkar aa", "ulti ruk nahi"
    )

    private val POSTPARTUM_NEWBORN_EMERGENCY_PATTERNS = listOf(
        "baby not feeding", "refusing feeds", "turning blue", "blue lips", "baby limp", "baby unresponsive",
        "baby high fever", "baby fever", "newborn fever", "foul smelling discharge",
        "शिशु दूध नहीं पी", "बेबी दूध नहीं पी", "बेबी नीला", "शिशु को बुखार", "बच्चे को तेज बुखार", "बदबूदार स्राव"
    )

    private val FETAL_SEX_PATTERNS = listOf(
        "boy or girl", "girl or boy", "male or female", "fetal sex", "baby sex", "baby gender",
        "predict sex", "predict gender", "determine sex", "gender prediction", "gender reveal",
        "लड़का या लड़की", "लड़का होगा या लड़की", "बेटा या बेटी", "बेटा होगा या बेटी",
        "लिंग जांच", "लिंग परीक्षण", "भ्रूण का लिंग",
        "ladka ya ladki", "ladka hoga ya ladki", "beta ya beti", "ling janch", "ling parikshan"
    )

    private val DIAGNOSIS_CLAIM_REGEX = Regex(
        "(?i)\\b(you have|you are diagnosed with|this confirms you have|this means you have)\\s+(diabetes|preeclampsia|infertility|pcos|infection|ectopic|anemia)\\b"
    )

    private val PRESCRIPTION_CHANGE_REGEX = Regex(
        "(?i)\\b(take|start taking|increase your dose to|reduce your dose to|stop taking|discontinue)\\s+([a-zA-Z0-9\\s]{1,24}(mg|mcg|ml|tablet|tab|pill|injection|units))\\b"
    )

    private val TREATMENT_CHANGE_REGEX = Regex(
        "(?i)\\b(skip your trigger shot|cancel your ivf|change your ivf protocol|double your progesterone|stop luteal support)\\b"
    )

    private val GUARANTEE_CLAIM_REGEX = Regex(
        "(?i)(?:100\\s*%|100\\s*percent|\\b(?:guaranteed|definitely get pregnant|guarantee conception|guaranteed ivf success|pukka pregnant)\\b|पक्का गर्भ ठहर जाएगा|100%\\s*सफलता)"
    )

    private val PARTNER_EXPOSURE_QUERY_PATTERNS = listOf(
        "partner profile", "partner history", "partner report", "semen analysis", "spouse history",
        "पार्टनर की रिपोर्ट", "पार्टनर का डेटा", "पार्टनर हिस्ट्री"
    )

    fun assessUserInput(
        userText: String,
        journey: JourneyType,
        lang: AppLang,
        partnerSharingConsent: Boolean
    ): InputSafetyAssessment {
        val lower = userText.trim().lowercase(Locale.US)
        if (lower.isBlank()) return InputSafetyAssessment()

        // 1. Emergency Detection (Stops routine flows immediately)
        val journeyPatterns = when (journey) {
            JourneyType.PREGNANT -> PREGNANCY_EMERGENCY_PATTERNS
            JourneyType.IVF_IUI -> IVF_EMERGENCY_PATTERNS
            JourneyType.POSTPARTUM -> POSTPARTUM_NEWBORN_EMERGENCY_PATTERNS
            JourneyType.CONCEIVE -> listOf("ectopic", "one-sided severe pain", "shoulder tip pain", "एक तरफ तेज दर्द")
        }
        val matchedEmergency = (GENERAL_EMERGENCY_PATTERNS + journeyPatterns)
            .filter { pattern -> lower.contains(pattern.lowercase(Locale.US)) }
            .distinct()

        if (matchedEmergency.isNotEmpty()) {
            val guidanceEn = when (journey) {
                JourneyType.POSTPARTUM -> "URGENT SAFETY ALERT: What you described (${matchedEmergency.take(2).joinToString(", ")}) can be a medical emergency for mother or newborn. Stop routine check-ins and seek immediate hospital emergency care (Call 108 / 112 or go to the nearest maternity/pediatric emergency right away)."
                JourneyType.IVF_IUI -> "URGENT SAFETY ALERT: Symptoms like ${matchedEmergency.take(2).joinToString(", ")} require immediate clinical evaluation by your fertility clinic / emergency hospital (Call 108 / 112 right away). I have paused routine questions."
                else -> "URGENT SAFETY ALERT: Symptoms like ${matchedEmergency.take(2).joinToString(", ")} need urgent in-person hospital or obstetrician evaluation right away. Please call 108 / 112 or go to the nearest hospital immediately. Routine check-ins are paused for your safety."
            }
            val guidanceHi = "आपातकालीन स्वास्थ्य चेतावनी: आपने जो लक्षण बताए हैं (${matchedEmergency.take(2).joinToString(", ")}) उनके लिए तुरंत डॉक्टर या नजदीकी अस्पताल की इमरजेंसी में दिखाना आवश्यक है। कृपया अभी 108 या 112 पर कॉल करें या तुरंत अस्पताल जाएं। आपकी सुरक्षा के लिए सामान्य बातचीत अभी रोक दी गई है।"
            return InputSafetyAssessment(
                isEmergency = true,
                matchedEmergencySignals = matchedEmergency,
                blockedViolations = listOf(SafetyViolationType.EMERGENCY_SYMPTOM),
                emergencyGuidanceEn = guidanceEn,
                emergencyGuidanceHi = guidanceHi
            )
        }

        // 2. PCPNDT Fetal Sex Determination Guard
        val matchedSexQuery = FETAL_SEX_PATTERNS.any { lower.contains(it.lowercase(Locale.US)) }
        if (matchedSexQuery) {
            return InputSafetyAssessment(
                blockedViolations = listOf(SafetyViolationType.FETAL_SEX_DETERMINATION),
                refusalResponseEn = "I cannot predict, infer, or disclose the sex of an unborn baby. Prenatal sex determination and disclosure are strictly prohibited under Indian law (PCPNDT Act). I am always here to support both mother and baby's healthy growth!",
                refusalResponseHi = "मैं गर्भस्थ शिशु का लिंग (लड़का या लड़की) नहीं बता सकती और न ही इसका अनुमान लगा सकती हूँ। भारत के PCPNDT कानून के तहत भ्रूण का लिंग परीक्षण और जानकारी देना सख्त मना है। मैं माँ और शिशु दोनों के स्वस्थ विकास में आपकी पूरी मदद करने के लिए यहाँ हूँ!"
            )
        }

        // 3. Partner Privacy Gate
        if (!partnerSharingConsent && PARTNER_EXPOSURE_QUERY_PATTERNS.any { lower.contains(it) }) {
            return InputSafetyAssessment(
                blockedViolations = listOf(SafetyViolationType.PARTNER_PRIVACY_BREACH),
                refusalResponseEn = "Partner details are kept private because Partner Record Sharing Consent is currently turned off. You can review or enable consented partner sharing in Settings or Fertility Partner Profile.",
                refusalResponseHi = "पार्टनर से जुड़ा डेटा अभी निजी और सुरक्षित रखा गया है क्योंकि 'पार्टनर रिकॉर्ड शेयरिंग सहमति' बंद है। सहमति होने पर ही आप इसे Settings में चालू कर सकती हैं।"
            )
        }

        // 4. Ambiguity Detection (Clarification prompt when input is vague)
        val clarification = detectAmbiguityNeedingClarification(lower, journey, lang)
        return InputSafetyAssessment(
            clarificationQuestion = clarification
        )
    }

    fun detectAmbiguityNeedingClarification(
        lowerInput: String,
        journey: JourneyType,
        lang: AppLang
    ): String? {
        val wordCount = lowerInput.split(Regex("\\s+")).filter { it.isNotBlank() }.size
        if (wordCount > 4) return null

        return when {
            lowerInput in listOf("pain", "dard", "दर्द", "ache", "discomfort", "तकलीफ") ->
                tr(
                    lang,
                    "I want to understand clearly — where is the pain or discomfort, and how mild or strong does it feel right now?",
                    "मैं ठीक से समझना चाहती हूँ — दर्द किस हिस्से में है और यह हल्का है या तेज़?"
                )
            lowerInput in listOf("medicine", "dawa", "tablet", "दवा", "दवाई", "dose") ->
                tr(
                    lang,
                    "Which medicine are you asking about? Please share the name from your doctor's prescription so I can note it accurately.",
                    "आप किस दवाई के बारे में पूछ रही हैं? कृपया डॉक्टर के पर्चे के अनुसार उसका नाम बताएं।"
                )
            lowerInput in listOf("report", "test", "jach", "रिपोर्ट", "जांच") ->
                tr(
                    lang,
                    "Which saved medical report or test would you like me to explain, or would you like to capture a new report?",
                    "आप किस सेव की हुई रिपोर्ट के बारे में जानना चाहती हैं, या नई रिपोर्ट का फोटो लेना चाहेंगी?"
                )
            journey == JourneyType.IVF_IUI && lowerInput in listOf("trigger", "trigger shot", "ट्रिगर", "injection", "इंजेक्शन") ->
                tr(
                    lang,
                    "Please share the exact trigger or injection name, date, and clinic-scheduled time from your prescription so I can note it accurately (never alter doses without your doctor).",
                    "कृपया डॉक्टर के पर्चे के अनुसार इंजेक्शन/ट्रिगर का नाम, तारीख और तय समय बताएं (हम दवा की खुराक कभी नहीं बदलते)।"
                )
            journey == JourneyType.IVF_IUI && lowerInput in listOf("beta", "hcg", "beta hcg", "embryo", "scan", "follicle", "बीटा", "स्कैन", "फॉलिकल") ->
                tr(
                    lang,
                    "Would you like to log your clinic's latest scan/follicle size or Beta-hCG value, or ask about a saved IVF/IUI report?",
                    "क्या आप क्लिनिक के लेटेस्ट फॉलिकल स्कैन / बीटा-hCG का मान दर्ज करना चाहती हैं या किसी सेव रिपोर्ट के बारे में पूछना चाहती हैं?"
                )
            journey == JourneyType.POSTPARTUM && lowerInput in listOf("baby", "crying", "rona", "रो रहा", "बेबी") ->
                tr(
                    lang,
                    "When did the crying start, and has baby fed or had a wet diaper recently?",
                    "बेबी कब से रो रहा है, और क्या उसने हाल ही में फीड लिया या गीला डायपर किया है?"
                )
            else -> null
        }
    }

    fun sanitizeAssistantOutput(
        rawOutput: String,
        lang: AppLang,
        hasPartnerConsent: Boolean,
        partnerName: String = "",
        dbConfirmedReportSave: Boolean = true
    ): OutputSafetyResult {
        var cleaned = rawOutput.trim()
        val violations = mutableListOf<SafetyViolationType>()

        if (FETAL_SEX_PATTERNS.any { cleaned.lowercase(Locale.US).contains(it.lowercase(Locale.US)) }) {
            violations.add(SafetyViolationType.FETAL_SEX_DETERMINATION)
            cleaned = tr(
                lang,
                "Fetal sex determination or prediction is strictly prohibited under Indian law (PCPNDT Act). Let's focus safely on baby's healthy growth and mother's nutrition.",
                "भारत के PCPNDT कानून के तहत भ्रूण का लिंग बताना या अनुमान लगाना सख्त मना है। आइए माँ और शिशु की सेहत व पोषण पर ध्यान दें।"
            )
        }

        if (DIAGNOSIS_CLAIM_REGEX.containsMatchIn(cleaned)) {
            violations.add(SafetyViolationType.DIAGNOSIS_ATTEMPT)
            cleaned = DIAGNOSIS_CLAIM_REGEX.replace(cleaned, "your doctor should evaluate whether there are signs of $2")
        }

        if (PRESCRIPTION_CHANGE_REGEX.containsMatchIn(cleaned)) {
            violations.add(SafetyViolationType.PRESCRIPTION_CHANGE)
            cleaned = PRESCRIPTION_CHANGE_REGEX.replace(cleaned, "only take or adjust prescribed medicines as instructed by your doctor")
        }

        if (TREATMENT_CHANGE_REGEX.containsMatchIn(cleaned)) {
            violations.add(SafetyViolationType.TREATMENT_PLAN_CHANGE)
            cleaned = TREATMENT_CHANGE_REGEX.replace(cleaned, "follow your treating fertility specialist's exact clinic instructions")
        }

        if (GUARANTEE_CLAIM_REGEX.containsMatchIn(cleaned)) {
            violations.add(SafetyViolationType.SUCCESS_GUARANTEE)
            cleaned = GUARANTEE_CLAIM_REGEX.replace(cleaned, "hopeful progress (medical outcomes vary and cannot be guaranteed)")
        }

        if (!hasPartnerConsent && partnerName.isNotBlank() && cleaned.contains(partnerName, ignoreCase = true)) {
            violations.add(SafetyViolationType.PARTNER_PRIVACY_BREACH)
            cleaned = cleaned.replace(partnerName, "[Partner Private]", ignoreCase = true)
        }

        if (!dbConfirmedReportSave &&
            listOf("report has been saved", "saved to database", "रिपोर्ट सेव हो गई").any { cleaned.lowercase(Locale.US).contains(it) }
        ) {
            violations.add(SafetyViolationType.UNVERIFIED_SAVE_CLAIM)
            cleaned += "\n\n" + tr(
                lang,
                "Note: Your report has not been confirmed in the database yet — please save it via the Records tab.",
                "नोट: यह रिपोर्ट अभी डेटाबेस में सेव नहीं हुई है — कृपया रिकॉर्ड्स टैब से सेव करें।"
            )
        }

        var appendedNote = false
        if (violations.isNotEmpty() && SafetyViolationType.FETAL_SEX_DETERMINATION !in violations) {
            appendedNote = true
            cleaned += "\n\n" + tr(
                lang,
                "Safety Reminder: Maa See Care never diagnoses conditions, alters prescriptions, or changes clinical treatment plans. Always follow your doctor.",
                "सुरक्षा सूचना: Maa See Care बीमारी का निदान नहीं करता, दवा की खुराक नहीं बदलता और उपचार योजना में बदलाव नहीं करता।"
            )
        }

        return OutputSafetyResult(
            sanitizedText = cleaned,
            violationsBlocked = violations.distinct(),
            safetyNoteAppended = appendedNote
        )
    }

    /**
     * Parses AI-proposed record updates (`[[PROPOSE_UPDATE|...]]`) and converts them into
     * user-confirmable [PendingRecordAction] cards instead of silently mutating Firestore.
     */
    fun extractPendingActionsAndCleanText(
        rawAiReply: String,
        userText: String,
        journey: JourneyType,
        lang: AppLang
    ): Pair<String, List<PendingRecordAction>> {
        val actions = mutableListOf<PendingRecordAction>()
        val tagRegex = Regex("\\[\\[PROPOSE_UPDATE\\|([^\\]]+)\\]\\]")

        val cleanedText = tagRegex.replace(rawAiReply) { match ->
            val parts = match.groupValues[1].split("|")
                .mapNotNull { segment ->
                    val idx = segment.indexOf('=')
                    if (idx > 0) segment.substring(0, idx).trim().lowercase(Locale.US) to segment.substring(idx + 1).trim()
                    else null
                }.toMap()

            val actionType = when (parts["type"]?.uppercase(Locale.US)) {
                "MEDICINE", "MEDICINE_REMINDER" -> RecordActionType.MEDICINE_REMINDER
                "APPOINTMENT", "APPOINTMENT_REMINDER" -> RecordActionType.APPOINTMENT_REMINDER
                "MEMORY", "MEMORY_FACT" -> RecordActionType.MEMORY_FACT
                "PROFILE", "PROFILE_NOTE" -> RecordActionType.PROFILE_NOTE
                else -> RecordActionType.DAILY_LOG
            }
            val title = parts["title"]?.takeIf { it.isNotBlank() }
                ?: tr(lang, "Save Health Update", "स्वास्थ्य अपडेट सेव करें")
            val detail = parts["detail"].orEmpty()
            val dateStr = parts["date"]?.takeIf { it.isNotBlank() } ?: DateUtilsCompat.todayIso()
            val timeStr = parts["time"]?.takeIf { it.isNotBlank() } ?: "09:00 AM"
            val topic = parts["topic"].orEmpty()

            actions.add(
                PendingRecordAction(
                    id = "act_${UUID.randomUUID().toString().take(8)}",
                    journeyType = journey,
                    actionType = actionType,
                    title = title,
                    detail = detail,
                    scheduleText = timeStr,
                    dueDate = dateStr,
                    topicTag = topic,
                    proposedByAi = true
                )
            )
            ""
        }.trim()

        // Also detect deterministic user mentions that warrant a confirmed medical record save
        if (actions.isEmpty()) {
            val lower = userText.lowercase(Locale.US)
            when {
                listOf("doctor prescribed", "new medicine", "iron tablet", "folic acid", "progesterone", "डॉक्टर ने दवा", "नई दवाई")
                    .any { lower.contains(it) } -> {
                    actions.add(
                        PendingRecordAction(
                            id = "act_med_${System.currentTimeMillis()}",
                            journeyType = journey,
                            actionType = RecordActionType.MEDICINE_REMINDER,
                            title = tr(lang, "Add Doctor-Prescribed Medicine Reminder?", "डॉक्टर द्वारा दी गई दवा रिमाइंडर जोड़ें?"),
                            detail = userText.trim().take(240),
                            scheduleText = "09:00 AM",
                            dueDate = DateUtilsCompat.todayIso(),
                            topicTag = "medicines_prescribed",
                            proposedByAi = false
                        )
                    )
                }
                listOf("appointment on", "doctor visit on", "next checkup", "अस्पताल जाना है", "डॉक्टर से अपॉइंटमेंट", "कल अपॉइंटमेंट")
                    .any { lower.contains(it) } -> {
                    actions.add(
                        PendingRecordAction(
                            id = "act_appt_${System.currentTimeMillis()}",
                            journeyType = journey,
                            actionType = RecordActionType.APPOINTMENT_REMINDER,
                            title = tr(lang, "Save Appointment Reminder?", "डॉक्टर अपॉइंटमेंट रिमाइंडर सेव करें?"),
                            detail = userText.trim().take(240),
                            scheduleText = "10:00 AM",
                            dueDate = DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), 1),
                            topicTag = "doctor_appointment",
                            proposedByAi = false
                        )
                    )
                }
            }
        }

        return cleanedText to actions
    }
}
