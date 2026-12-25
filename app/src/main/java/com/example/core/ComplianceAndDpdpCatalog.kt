package com.example.core

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.AccessLog
import com.example.data.model.AssistantMemoryItem
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.HealthSummaryRecord
import com.example.data.model.JourneyProfile
import com.example.data.model.MedicalReport
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import java.io.File
import java.util.Locale

enum class PolicyDocumentTab {
    PRIVACY_POLICY,
    DPDP_ACT,
    TERMS_AND_SAFETY;

    fun label(lang: AppLang): String = when (this) {
        PRIVACY_POLICY -> tr(lang, "Privacy Policy", "गोपनीयता नीति", "Privacy Policy", "गोपनीयता धोरण", "গোপনীয়তা নীতি", "தனியுரிமைக் கொள்கை")
        DPDP_ACT -> tr(lang, "DPDP Act & 2027 Rules", "DPDP कानून व 2027 नियम", "DPDP Act & 2027 Rules", "DPDP कायदा व २०२७ नियम", "DPDP আইন ও ২০২৭ বিধি", "DPDP சட்டம் & 2027 விதிகள்")
        TERMS_AND_SAFETY -> tr(lang, "Terms & Safety", "नियम व सुरक्षा", "Terms & Safety", "अटी व सुरक्षा", "শর্তাবলী ও সুরক্ষা", "விதிகள் & பாதுகாப்பு")
    }
}

data class PolicySection(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val bulletsEn: List<String>,
    val bulletsHi: List<String>
) {
    fun title(lang: AppLang): String = tr(lang, titleEn, titleHi)
    fun bullets(lang: AppLang): List<String> = if (lang == AppLang.HI) bulletsHi else bulletsEn
}

object ComplianceAndDpdpCatalog {

    const val POLICY_VERSION = "2026.2 (DPDP Act 2023, DPDP Rules 2025 & May 2027 Full Compliance)"
    const val GRIEVANCE_OFFICER_EMAIL = "grievance@maaseecare.app"

    val privacyPolicySections: List<PolicySection> = listOf(
        PolicySection(
            id = "privacy_scope",
            titleEn = "1. Data We Collect & Purpose Limitation",
            titleHi = "1. एकत्रित डेटा और सीमित उद्देश्य",
            bulletsEn = listOf(
                "Account identity: Name, email, Google Account UID, optional mobile number, date of birth, and emergency contact provided by you during sign-in or onboarding.",
                "Maternal & family care records you enter: Pregnancy dates (LMP/EDD), cycle/TTC logs, IUI/IVF stage notes & expenses, postpartum & newborn growth/feeding logs, reminders, and medical report summaries.",
                "Microphone audio is processed only when you tap Speak for live speech recognition; raw voice audio is not permanently stored on our servers.",
                "Uploaded medical report images/PDFs are selected strictly via Android Photo Picker or system Document Picker (no broad storage scan) and analyzed only to generate your structured summary."
            ),
            bulletsHi = listOf(
                "खाता पहचान: आपका नाम, ईमेल, Google UID, वैकल्पिक मोबाइल नंबर, जन्म तिथि और आपातकालीन संपर्क जो आप स्वयं दर्ज करती हैं।",
                "स्वास्थ्य रिकॉर्ड: गर्भावस्था (LMP/EDD), पीरियड/TTC लॉग, IUI/IVF चरण व खर्च, प्रसवोत्तर व शिशु ग्रोथ/फीडिंग लॉग, रिमाइंडर और मेडिकल रिपोर्ट सारांश।",
                "माइक्रोफ़ोन का उपयोग केवल तब होता है जब आप बोलने के लिए टैप करती हैं; कच्चा वॉयस ऑडियो हमारे सर्वर पर स्थायी रूप से सेव नहीं होता।",
                "मेडिकल रिपोर्ट फ़ोटो या PDF केवल आपकी चुनी हुई फ़ाइल से पढ़ी जाती है (पूरे फ़ोन की स्टोरेज स्कैन नहीं होती)।"
            )
        ),
        PolicySection(
            id = "privacy_zero_ads",
            titleEn = "2. Zero Data Sale, Zero Third-Party Ads",
            titleHi = "2. डेटा की कोई बिक्री या विज्ञापन नहीं",
            bulletsEn = listOf(
                "Maa See Care never sells, rents, or trades your personal or reproductive health data to advertisers, data brokers, or third parties.",
                "No behavioral advertising SDKs or third-party ad trackers are embedded in this application.",
                "Partner and caregiver visibility remains OFF by default unless you explicitly enable sharing in Consent Settings."
            ),
            bulletsHi = listOf(
                "Maa See Care आपका व्यक्तिगत या स्वास्थ्य डेटा कभी भी विज्ञापनदाताओं, डेटा ब्रोकर या किसी तीसरे पक्ष को नहीं बेचता या साझा नहीं करता।",
                "ऐप में कोई भी थर्ड-पार्टी विज्ञापन SDK या विज्ञापन ट्रैकर नहीं है।",
                "पार्टनर और केयरगिवर शेयरिंग डिफ़ॉल्ट रूप से बंद रहती है जब तक आप स्वयं सहमति चालू न करें।"
            )
        ),
        PolicySection(
            id = "privacy_security",
            titleEn = "3. Cloud & On-Device Security Safeguards",
            titleHi = "3. क्लाउड और डिवाइस सुरक्षा उपाय",
            bulletsEn = listOf(
                "Authentication uses verified Google Sign-In via Android Credential Manager; all Firestore cloud records are strictly isolated under your authenticated UID (owner-only security rules).",
                "All network requests use HTTPS/TLS encryption in transit, protected by Firebase App Check.",
                "Offline medical summaries and consented AI memories stored locally are encrypted with Android Keystore AES-256-GCM and excluded from Android Cloud Auto Backup and device transfer.",
                "Gemini AI requests (voice chat and report OCR) are processed via Firebase AI Logic strictly to answer your health guidance request and never to train public ad profiles."
            ),
            bulletsHi = listOf(
                "प्रमाणीकरण सुरक्षित Google Sign-In से होता है; Firestore क्लाउड डेटा केवल आपके प्रमाणित UID तक सीमित रहता है।",
                "सभी नेटवर्क संचार HTTPS/TLS और Firebase App Check से सुरक्षित हैं।",
                "डिवाइस पर ऑफ़लाइन स्वास्थ्य सारांश Android Keystore AES-256-GCM से एन्क्रिप्ट रहते हैं और Android ऑटो-बैकअप से बाहर रखे गए हैं।",
                "Gemini AI का उपयोग केवल आपके प्रश्न और रिपोर्ट समझाने के लिए Firebase AI Logic के माध्यम से होता है।"
            )
        )
    )

    val dpdpActSections: List<PolicySection> = listOf(
        PolicySection(
            id = "dpdp_phased_2027",
            titleEn = "DPDP Rules 2025 -> May 13, 2027 Full Enforcement Alignment",
            titleHi = "DPDP नियम 2025 व 13 मई 2027 पूर्ण अनुपालन (Phase 1–3)",
            bulletsEn = listOf(
                "Note: India's data law is the DPDP Act, 2023 enacted with the DPDP Rules, 2025 — Phase 1 (Nov 2025: Data Protection Board), Phase 2 (Nov 2026: Consent Managers), and Phase 3 (May 13, 2027: mandatory full fiduciary & rights enforcement).",
                "Maa See Care already implements May 2027 Phase 3 mandates: multilingual notice (Rule 3), encryption & 1-year audit logging (Rule 6), 72-hour breach protocol (Rule 7), verifiable adult/parent consent for newborn records (Rule 10), and 90-day grievance resolution (Rule 14)."
            ),
            bulletsHi = listOf(
                "महत्वपूर्ण जानकारी: भारत में डेटा कानून DPDP Act, 2023 और DPDP Rules, 2025 के तहत लागू है — Phase 1 (नवंबर 2025), Phase 2 (नवंबर 2026: Consent Manager), और Phase 3 (13 मई 2027: पूर्ण अनिवार्य अनुपालन)।",
                "Maa See Care में मई 2027 के सभी नियम पहले से शामिल हैं: बहुभाषी सूचना (Rule 3), एन्क्रिप्शन व ऑडिट लॉग (Rule 6), 72-घंटे डेटा ब्रीच सूचना नियम (Rule 7), शिशु डेटा हेतु वयस्क/अभिभावक सहमति (Rule 10), व 90-दिन शिकायत निवारण (Rule 14)।"
            )
        ),
        PolicySection(
            id = "dpdp_consent_rule3",
            titleEn = "Rule 3 & §5–6: Multilingual Itemized Notice & Consent Managers",
            titleHi = "नियम 3 व धारा 5–6: बहुभाषी स्पष्ट सूचना व सहमति वापसी",
            bulletsEn = listOf(
                "In accordance with Rule 3, itemized notice is provided in English and Eighth Schedule Indian languages (Hindi, Marathi, Bengali, Tamil) plus Hinglish before health data collection.",
                "Optional consents (AI Voice & Long-Term Memory, Partner Record Sharing, Caregiver Read Access) are unbundled and withdrawable anytime in Settings -> Consent & Data Sharing.",
                "Consent logs and structured rights architecture are designed for Phase 2 Consent Manager interoperability (§6(9))."
            ),
            bulletsHi = listOf(
                "Rule 3 के अनुसार डेटा लेने से पहले अंग्रेज़ी और आठवीं अनुसूची की भारतीय भाषाओं (हिंदी, मराठी, बंगाली, तमिल) में स्पष्ट व अलग-अलग सहमति सूचना दी जाती है।",
                "AI वॉयस मेमोरी, पार्टनर शेयरिंग और केयरगिवर एक्सेस के लिए अलग-अलग स्विच हैं जिन्हें Settings में एक टैप से कभी भी बंद किया जा सकता है।",
                "ऐप का सहमति मॉडल Phase 2 Consent Manager (§6(9)) मानकों के अनुरूप तैयार किया गया है।"
            )
        ),
        PolicySection(
            id = "dpdp_security_breach_rule6_7",
            titleEn = "Rule 6 & 7: Security Safeguards, 1-Year Audit Logs & 72h Breach Notice",
            titleHi = "नियम 6 व 7: सुरक्षा उपाय, 1-वर्षीय ऑडिट लॉग व 72 घंटे में ब्रीच सूचना",
            bulletsEn = listOf(
                "Rule 6 Safeguards: AES-256-GCM hardware Keystore encryption for local vaults, TLS in transit, owner-only Firestore security rules, and zero Android Cloud Auto Backup of sensitive files.",
                "Rule 6 Processing Logs: Every consent change, journey transition, JSON export, and DPDP grievance is recorded in your viewable Access Audit Log (retained securely unless you erase your account).",
                "Rule 7 Breach Protocol: In the event of any personal data breach, affected users will be notified without undue delay and reported to the Data Protection Board of India within 72 hours."
            ),
            bulletsHi = listOf(
                "Rule 6 सुरक्षा: लोकल डेटा AES-256-GCM से एन्क्रिप्ट रहता है, क्लाउड में केवल आपके UID के अंतर्गत सुरक्षित रहता है और ऑटो-बैकअप से बाहर रखा गया है।",
                "Rule 6 ऑडिट लॉग: आपकी हर सहमति, बदलाव, डेटा एक्सपोर्ट और शिकायत आपके Access Audit Log में समय के साथ दर्ज रहती है जिसे आप ऐप में कभी भी देख सकती हैं।",
                "Rule 7 ब्रीच सूचना: किसी भी डेटा सुरक्षा उल्लंघन की स्थिति में उपयोगकर्ता को बिना देरी के और Data Protection Board of India को 72 घंटे के भीतर सूचित करना अनिवार्य है।"
            )
        ),
        PolicySection(
            id = "dpdp_children_rule10",
            titleEn = "§9 & Rule 10: Verifiable Parent/Guardian Consent for Newborn Data",
            titleHi = "धारा 9 व नियम 10: नवजात शिशु डेटा हेतु सत्यापित अभिभावक सहमति",
            bulletsEn = listOf(
                "Under §9 & Rule 10, Postpartum newborn details (birth weight, feeding, sleep, immunization dates) may only be entered by a Google-authenticated parent or legal guardian who confirms they are 18+ years old.",
                "No tracking, behavioral monitoring, or targeted advertising is ever performed on mother or child health records."
            ),
            bulletsHi = listOf(
                "धारा 9 व नियम 10 के तहत शिशु के स्वास्थ्य रिकॉर्ड केवल Google-सत्यापित वयस्क (18+) माता-पिता या कानूनी अभिभावक ही दर्ज कर सकते हैं।",
                "माँ या शिशु के डेटा पर कभी भी किसी प्रकार की ट्रैकिंग, प्रोफाइलिंग या विज्ञापन नहीं किया जाता।"
            )
        ),
        PolicySection(
            id = "dpdp_rights_rule14",
            titleEn = "§11–13 & Rule 14: Portability, Erasure & 90-Day Grievance Redressal",
            titleHi = "धारा 11–13 व नियम 14: डेटा एक्सपोर्ट, डिलीट व 90-दिन शिकायत समाधान",
            bulletsEn = listOf(
                "Right to Access & Portability (§11): Download a machine-readable JSON copy of all 9 health data categories from Settings anytime.",
                "Right to Correction & Permanent Erasure (§12): Edit profile details or permanently erase your entire account, 9 Firestore subcollections, local encrypted vault, and scheduled alarms.",
                "Grievance Redressal (Rule 14): Published Grievance Officer / DPO (grievance@maaseecare.app) requests must be resolved within a maximum statutory timeline of 90 days; unresolved matters can be escalated to the Data Protection Board of India."
            ),
            bulletsHi = listOf(
                "डेटा पोर्टेबिलिटी (§11): Settings से एक क्लिक में अपने सभी रिकॉर्ड्स की JSON कॉपी कभी भी डाउनलोड करें।",
                "सुधार व स्थायी डिलीट (§12): प्रोफाइल तुरंत सुधारें या पूरे खाते, सभी 9 क्लाउड कलेक्शन, लोकल वॉल्ट और अलार्म को हमेशा के लिए मिटा दें।",
                "शिकायत निवारण (Rule 14): Grievance Officer / DPO (grievance@maaseecare.app) को दर्ज हर शिकायत का समाधान अधिकतम 90 दिनों के भीतर अनिवार्य है; समाधान न होने पर Data Protection Board of India में अपील की जा सकती है।"
            )
        )
    )

    val termsAndSafetySections: List<PolicySection> = listOf(
        PolicySection(
            id = "terms_medical_disclaimer",
            titleEn = "1. Non-Diagnostic Medical & AI Safety Disclaimer",
            titleHi = "1. चिकित्सकीय और AI सुरक्षा अस्वीकरण",
            bulletsEn = listOf(
                "Maa See Care is a maternal, fertility, IVF, and postpartum health organizer & educational companion—NOT a licensed medical device, diagnostic clinic, or prescription service.",
                "AI responses and OCR report summaries can occasionally misread blurry handwriting or unfamiliar lab formats; always verify original lab reports with your OB/GYN, fertility specialist, or pediatrician.",
                "For severe warning signs (heavy bleeding, severe abdominal pain, fever, seizures, reduced fetal movement, high BP, or baby breathing trouble), seek immediate hospital care or call 108 / 112."
            ),
            bulletsHi = listOf(
                "Maa See Care केवल स्वास्थ्य रिकॉर्ड संभालने और सामान्य मार्गदर्शन का साथी है—यह कोई मेडिकल डिवाइस, डॉक्टर या निदान सेवा नहीं है।",
                "AI चैट या OCR रिपोर्ट सारांश में धुंधली लिखावट के कारण त्रुटि हो सकती है; हर चिकित्सीय निर्णय के लिए अपने डॉक्टर और मूल रिपोर्ट से पुष्टि अवश्य करें।",
                "किसी भी गंभीर लक्षण (तेज़ रक्तस्राव, तेज़ दर्द, बुखार, शिशु हलचल में कमी या सांस की तकलीफ) पर तुरंत नजदीकी अस्पताल जाएं या 108 / 112 पर कॉल करें।"
            )
        ),
        PolicySection(
            id = "terms_pcpndt_and_lawful_use",
            titleEn = "2. Compliance with Indian Law (PCPNDT Act) & User Conduct",
            titleHi = "2. भारतीय कानून (PCPNDT Act) व सुरक्षित उपयोग",
            bulletsEn = listOf(
                "In compliance with India's PCPNDT Act, 1994, Maa See Care strictly prohibits and blocks any attempt to determine, predict, or request fetal sex identification.",
                "Account holders confirm they are at least 18 years old and enter accurate information for themselves or their dependent child.",
                "Expenses, treatment milestones, and doctor-confirmed schedule flags are user-managed tools and do not constitute billing invoices or clinical orders."
            ),
            bulletsHi = listOf(
                "भारत के PCPNDT Act, 1994 के अनुसार ऐप गर्भस्थ शिशु के लिंग की पहचान या अनुमान से जुड़े किसी भी प्रश्न को सख्ती से रोकता है।",
                "उपयोगकर्ता पुष्टि करती हैं कि उनकी आयु कम से कम 18 वर्ष है और वे अपने या अपने शिशु का सही विवरण दर्ज कर रही हैं।",
                "खर्च और कैलेंडर रिमाइंडर आपकी व्यक्तिगत सुविधा के लिए हैं और इन्हें अस्पताल बिल या डॉक्टर के प्रिस्क्रिप्शन का विकल्प न मानें।"
            )
        )
    )

    fun sectionsFor(tab: PolicyDocumentTab): List<PolicySection> = when (tab) {
        PolicyDocumentTab.PRIVACY_POLICY -> privacyPolicySections
        PolicyDocumentTab.DPDP_ACT -> dpdpActSections
        PolicyDocumentTab.TERMS_AND_SAFETY -> termsAndSafetySections
    }

    private fun jsonStr(value: String): String {
        val sb = StringBuilder(value.length + 2)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun jsonObject(indentLevel: Int, fields: List<Pair<String, String>>): String {
        val pad = "  ".repeat(indentLevel)
        val innerPad = "  ".repeat(indentLevel + 1)
        if (fields.isEmpty()) return "{}"
        return buildString {
            append("{\n")
            fields.forEachIndexed { idx, (k, rawVal) ->
                append(innerPad).append(jsonStr(k)).append(": ").append(rawVal)
                if (idx < fields.lastIndex) append(",")
                append("\n")
            }
            append(pad).append("}")
        }
    }

    private fun jsonArray(indentLevel: Int, items: List<String>): String {
        val pad = "  ".repeat(indentLevel)
        val innerPad = "  ".repeat(indentLevel + 1)
        if (items.isEmpty()) return "[]"
        return buildString {
            append("[\n")
            items.forEachIndexed { idx, item ->
                append(innerPad).append(item)
                if (idx < items.lastIndex) append(",")
                append("\n")
            }
            append(pad).append("]")
        }
    }

    fun buildPortableHealthDataJson(
        uid: String,
        userProfile: UserProfile,
        journeyProfiles: List<JourneyProfile>,
        reports: List<MedicalReport>,
        logs: List<DailyLog>,
        reminders: List<CareReminder>,
        expenses: List<TreatmentExpense>,
        memories: List<AssistantMemoryItem>,
        healthSummaries: List<HealthSummaryRecord>,
        accessLogs: List<AccessLog>,
        exportedAtIso: String = "${DateUtilsCompat.todayIso()} ${DateUtilsCompat.nowTime()}"
    ): String {
        val userObj = jsonObject(
            1,
            listOf(
                "fullName" to jsonStr(userProfile.fullName),
                "spouseName" to jsonStr(userProfile.spouseName),
                "email" to jsonStr(userProfile.email),
                "mobileNumber" to jsonStr(userProfile.mobileNumber),
                "dateOfBirth" to jsonStr(userProfile.dateOfBirth),
                "activeJourney" to jsonStr(userProfile.activeJourney),
                "language" to jsonStr(userProfile.language),
                "membershipTier" to jsonStr(userProfile.membershipTier),
                "unlockedJourneys" to jsonStr(userProfile.unlockedJourneys),
                "activePlanId" to jsonStr(userProfile.activePlanId),
                "planActivatedAt" to jsonStr(userProfile.planActivatedAt),
                "consentAccepted" to userProfile.consentAccepted.toString(),
                "aiVoiceConsent" to userProfile.aiVoiceConsent.toString(),
                "partnerSharingConsent" to userProfile.partnerSharingConsent.toString(),
                "voiceLanguage" to jsonStr(userProfile.voiceLanguage),
                "voiceScheduleSlot" to jsonStr(userProfile.voiceScheduleSlot),
                "voiceReminderTime" to jsonStr(userProfile.voiceReminderTime),
                "voiceAssistantEnabled" to userProfile.voiceAssistantEnabled.toString(),
                "babyNickname" to jsonStr(userProfile.babyNickname),
                "emergencyContact" to jsonStr(userProfile.emergencyContact)
            )
        )

        val journeysArr = jsonArray(
            1,
            journeyProfiles.map { jp ->
                jsonObject(
                    2,
                    listOf(
                        "id" to jsonStr(jp.id),
                        "journeyType" to jsonStr(jp.journeyType),
                        "status" to jsonStr(jp.status),
                        "doctorName" to jsonStr(jp.doctorName),
                        "hospitalName" to jsonStr(jp.hospitalName),
                        "bloodGroup" to jsonStr(jp.bloodGroup),
                        "medicalConditions" to jsonStr(jp.medicalConditions),
                        "currentMedicines" to jsonStr(jp.currentMedicines),
                        "allergies" to jsonStr(jp.allergies),
                        "lmpDate" to jsonStr(jp.lmpDate),
                        "eddDate" to jsonStr(jp.eddDate),
                        "treatmentType" to jsonStr(jp.treatmentType),
                        "currentStage" to jsonStr(jp.currentStage),
                        "babyDob" to jsonStr(jp.babyDob),
                        "babyName" to jsonStr(jp.babyName),
                        "caregiverSharingEnabled" to jp.caregiverSharingEnabled.toString(),
                        "partnerAccessEnabled" to jp.partnerAccessEnabled.toString()
                    )
                )
            }
        )

        val reportsArr = jsonArray(
            1,
            reports.map { rep ->
                jsonObject(
                    2,
                    listOf(
                        "id" to jsonStr(rep.id),
                        "journeyType" to jsonStr(rep.journeyType),
                        "category" to jsonStr(rep.category),
                        "title" to jsonStr(rep.title),
                        "patientName" to jsonStr(rep.patientName),
                        "husbandName" to jsonStr(rep.husbandName),
                        "reportDate" to jsonStr(rep.reportDate),
                        "extractedText" to jsonStr(rep.extractedText),
                        "summaryEnglish" to jsonStr(rep.summaryEnglish),
                        "summaryHindi" to jsonStr(rep.summaryHindi),
                        "flaggedFindings" to jsonStr(rep.flaggedFindings),
                        "uncertainFields" to jsonStr(rep.uncertainFields)
                    )
                )
            }
        )

        val logsArr = jsonArray(
            1,
            logs.map { log ->
                jsonObject(
                    2,
                    listOf(
                        "id" to jsonStr(log.id),
                        "journeyType" to jsonStr(log.journeyType),
                        "logType" to jsonStr(log.logType),
                        "dateStr" to jsonStr(log.dateStr),
                        "timeStr" to jsonStr(log.timeStr),
                        "title" to jsonStr(log.title),
                        "details" to jsonStr(log.details),
                        "metricValue" to jsonStr(log.metricValue),
                        "mood" to jsonStr(log.mood)
                    )
                )
            }
        )

        val remindersArr = jsonArray(
            1,
            reminders.map { rem ->
                jsonObject(
                    2,
                    listOf(
                        "id" to jsonStr(rem.id),
                        "journeyType" to jsonStr(rem.journeyType),
                        "reminderType" to jsonStr(rem.reminderType),
                        "title" to jsonStr(rem.title),
                        "scheduleText" to jsonStr(rem.scheduleText),
                        "dueDate" to jsonStr(rem.dueDate),
                        "notes" to jsonStr(rem.notes),
                        "completed" to rem.completed.toString(),
                        "doctorConfirmed" to rem.doctorConfirmed.toString()
                    )
                )
            }
        )

        val expensesArr = jsonArray(
            1,
            expenses.map { exp ->
                jsonObject(
                    2,
                    listOf(
                        "id" to jsonStr(exp.id),
                        "journeyType" to jsonStr(exp.journeyType),
                        "category" to jsonStr(exp.category),
                        "title" to jsonStr(exp.title),
                        "amountInr" to String.format(Locale.US, "%.2f", exp.amountInr),
                        "expenseDate" to jsonStr(exp.expenseDate),
                        "notes" to jsonStr(exp.notes)
                    )
                )
            }
        )

        val memoriesArr = jsonArray(
            1,
            memories.map { mem ->
                jsonObject(
                    2,
                    listOf(
                        "id" to jsonStr(mem.id),
                        "journeyType" to jsonStr(mem.journeyType),
                        "category" to jsonStr(mem.category),
                        "factKey" to jsonStr(mem.factKey),
                        "factValue" to jsonStr(mem.factValue),
                        "consented" to mem.consented.toString(),
                        "createdAtStr" to jsonStr(mem.createdAtStr)
                    )
                )
            }
        )

        val summariesArr = jsonArray(
            1,
            healthSummaries.map { sum ->
                jsonObject(
                    2,
                    listOf(
                        "id" to jsonStr(sum.id),
                        "journeyType" to jsonStr(sum.journeyType),
                        "periodType" to jsonStr(sum.periodType),
                        "periodLabel" to jsonStr(sum.periodLabel),
                        "summaryEn" to jsonStr(sum.summaryEn),
                        "summaryHi" to jsonStr(sum.summaryHi),
                        "generatedAtStr" to jsonStr(sum.generatedAtStr)
                    )
                )
            }
        )

        val accessLogsArr = jsonArray(
            1,
            accessLogs.map { log ->
                jsonObject(
                    2,
                    listOf(
                        "id" to jsonStr(log.id),
                        "actorRole" to jsonStr(log.actorRole),
                        "action" to jsonStr(log.action),
                        "scope" to jsonStr(log.scope),
                        "timestampStr" to jsonStr(log.timestampStr)
                    )
                )
            }
        )

        return jsonObject(
            0,
            listOf(
                "dpdpActExportSchema" to jsonStr("MaaSeeCare-DPDP-2023-Section11-v1"),
                "policyVersion" to jsonStr(POLICY_VERSION),
                "exportedAt" to jsonStr(exportedAtIso),
                "accountUid" to jsonStr(uid),
                "userProfile" to userObj,
                "journeyProfiles" to journeysArr,
                "medicalReports" to reportsArr,
                "dailyLogs" to logsArr,
                "careReminders" to remindersArr,
                "treatmentExpenses" to expensesArr,
                "consentedAiMemories" to memoriesArr,
                "healthSummaries" to summariesArr,
                "accessAndConsentAuditLogs" to accessLogsArr
            )
        )
    }

    fun exportPortableJsonAndShare(
        context: Context,
        uid: String,
        userProfile: UserProfile,
        journeyProfiles: List<JourneyProfile>,
        reports: List<MedicalReport>,
        logs: List<DailyLog>,
        reminders: List<CareReminder>,
        expenses: List<TreatmentExpense>,
        memories: List<AssistantMemoryItem>,
        healthSummaries: List<HealthSummaryRecord>,
        accessLogs: List<AccessLog>
    ): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val jsonFile = File(exportDir, "MaaSeeCare_DPDP_Data_Export.json")
            val jsonContent = buildPortableHealthDataJson(
                uid = uid,
                userProfile = userProfile,
                journeyProfiles = journeyProfiles,
                reports = reports,
                logs = logs,
                reminders = reminders,
                expenses = expenses,
                memories = memories,
                healthSummaries = healthSummaries,
                accessLogs = accessLogs
            )
            jsonFile.writeText(jsonContent, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                jsonFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Maa See Care - DPDP Act Data Export")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Export Maa See Care Data (JSON)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success(jsonFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
