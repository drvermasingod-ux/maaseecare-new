package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.core.AppLang
import com.example.data.model.AiModelOption
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCareRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class OcrReportAnalysis(
    val category: String,
    val title: String,
    val patientName: String,
    val husbandName: String,
    val reportDate: String,
    val extractedText: String,
    val summaryHindi: String,
    val summaryEnglish: String,
    val flaggedFindings: String,
    val uncertainFields: String,
    val detectedJourneyType: String = "",
    val journeyConfidence: String = "",
    val journeyMatchReasonHi: String = "",
    val journeyMatchReasonEn: String = "",
    val detectedTreatmentType: String = "",
    val detectedStage: String = "",
    val detectedDoctorName: String = "",
    val detectedHospitalName: String = "",
    val gestationalWeeks: Int = 0
)

data class JourneyAutoDetectResult(
    val detectedJourney: JourneyType,
    val confidence: String = "HIGH",
    val treatmentType: String = "",
    val currentStage: String = "",
    val doctorName: String = "",
    val hospitalName: String = "",
    val lmpDate: String = "",
    val deliveryDate: String = "",
    val gestationalWeeks: Int = 0,
    val reasonHi: String = "",
    val reasonEn: String = "",
    val planGuideHi: String = "",
    val planGuideEn: String = "",
    val extractedSummaryHi: String = "",
    val extractedSummaryEn: String = ""
)

data class JourneyCorrectionSuggestion(
    val currentJourney: JourneyType,
    val suggestedJourney: JourneyType,
    val confidence: String,
    val reportTitle: String,
    val reasonHi: String,
    val reasonEn: String,
    val detectedTreatmentType: String = "",
    val detectedStage: String = "",
    val detectedDoctorName: String = "",
    val detectedHospitalName: String = "",
    val gestationalWeeks: Int = 0
)

object JourneyAutoDetectorHelper {

    fun parseJourneyCodeOrNull(raw: String?): JourneyType? {
        return when (raw.orEmpty().trim().uppercase()) {
            "PREGNANT" -> JourneyType.PREGNANT
            "CONCEIVE" -> JourneyType.CONCEIVE
            "IVF_IUI", "IVF", "IUI", "FET" -> JourneyType.IVF_IUI
            "POSTPARTUM" -> JourneyType.POSTPARTUM
            else -> null
        }
    }

    fun recommendFromTwoQuestions(
        confirmedPregnancyOrDelivered: Boolean,
        babyAlreadyDelivered: Boolean,
        takingIuiOrIvfTreatment: Boolean
    ): JourneyAutoDetectResult {
        val detected = when {
            confirmedPregnancyOrDelivered && babyAlreadyDelivered -> JourneyType.POSTPARTUM
            confirmedPregnancyOrDelivered -> JourneyType.PREGNANT
            takingIuiOrIvfTreatment -> JourneyType.IVF_IUI
            else -> JourneyType.CONCEIVE
        }
        return when (detected) {
            JourneyType.POSTPARTUM -> JourneyAutoDetectResult(
                detectedJourney = JourneyType.POSTPARTUM,
                confidence = "HIGH",
                reasonHi = "आपने बताया कि शिशु का जन्म हो चुका है, इसलिए माँ की रिकवरी और बेबी केयर प्लान सबसे सही रहेगा।",
                reasonEn = "Since your baby has arrived, the Postpartum Mother & Newborn Care journey fits you best.",
                planGuideHi = "इसमें माँ की डिलीवरी रिकवरी, ब्रेस्टफीडिंग/फीडिंग लॉग, शिशु की नींद व वजन और टीकाकरण कैलेंडर मिलेगा।",
                planGuideEn = "Unlocks mother recovery tracking, feeding & sleep logs, newborn growth, and vaccination calendar."
            )
            JourneyType.PREGNANT -> JourneyAutoDetectResult(
                detectedJourney = JourneyType.PREGNANT,
                confidence = "HIGH",
                reasonHi = "आपने बताया कि प्रेगनेंसी कन्फर्म हो चुकी है, इसलिए गर्भावस्था केयर प्लान चुना गया है।",
                reasonEn = "Since pregnancy is confirmed, the Pregnancy Care journey is the right fit for you.",
                planGuideHi = "इसमें हर सप्ताह बेबी की ग्रोथ, किक काउंटर, संकुचन टाइमर, स्कैन/रिपोर्ट OCR और डॉक्टर रिमाइंडर मिलेंगे।",
                planGuideEn = "Unlocks week-by-week fetal growth, kick counter, contraction timer, scan OCR, and prenatal reminders."
            )
            JourneyType.IVF_IUI -> JourneyAutoDetectResult(
                detectedJourney = JourneyType.IVF_IUI,
                confidence = "HIGH",
                treatmentType = "IVF",
                currentStage = "Initial Consultation",
                reasonHi = "आपने बताया कि क्लिनिक में IUI / IVF ट्रीटमेंट या इंजेक्शन/फॉलिकल स्कैन चल रहे हैं।",
                reasonEn = "Since you are undergoing IUI, IVF, embryo transfer, or fertility clinic monitoring, the IUI / IVF Treatment journey fits best.",
                planGuideHi = "इसमें ट्रीटमेंट के हर चरण, इंजेक्शन रिमाइंडर, फॉलिकल/हार्मोन स्कैन ट्रैकिंग और खर्च लॉग मिलेगा।",
                planGuideEn = "Unlocks step-by-step protocol stages, injection reminders, follicle & hormone scan logs, and cycle expense tracking."
            )
            JourneyType.CONCEIVE -> JourneyAutoDetectResult(
                detectedJourney = JourneyType.CONCEIVE,
                confidence = "HIGH",
                reasonHi = "आप अभी प्राकृतिक रूप से गर्भधारण की कोशिश कर रही हैं (बिना IUI/IVF उपचार के)।",
                reasonEn = "Since you are tracking natural cycles to conceive without IUI/IVF procedures, Trying to Conceive is right for you.",
                planGuideHi = "इसमें पीरियड साइकिल कैलेंडर, अनुमानित फर्टाइल विंडो, ओव्यूलेशन टिप्स और पार्टनर रिकॉर्ड शेयरिंग मिलेगी।",
                planGuideEn = "Unlocks period cycle calendar, estimated fertile window, preconception checklists, and partner support."
            )
        }
    }

    private fun extractJsonString(json: String, key: String): String? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        val match = pattern.find(json) ?: return null
        return match.groupValues[1]
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\/", "/")
            .replace("\\n", "\n")
            .replace("\\r", "")
            .replace("\\u0026", "&")
    }

    private fun extractJsonInt(json: String, key: String): Int? {
        val pattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*(-?\\d+)")
        return pattern.find(json)?.groupValues?.get(1)?.toIntOrNull()
    }

    fun parseAutoDetectJson(jsonString: String): JourneyAutoDetectResult {
        val clean = jsonString.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        fun str(key: String, default: String = ""): String =
            extractJsonString(clean, key) ?: default
        val rawCode = str("detectedJourneyCode", "PREGNANT")
        val detected = parseJourneyCodeOrNull(rawCode) ?: JourneyType.PREGNANT
        val cleanTreatment = str("treatmentType", "").trim().uppercase().let {
            if (it in setOf("IUI", "IVF", "FET")) it else ""
        }
        val weeks = extractJsonInt(clean, "gestationalWeeks") ?: 0
        return JourneyAutoDetectResult(
            detectedJourney = detected,
            confidence = str("confidence", "MEDIUM").trim().uppercase().ifBlank { "MEDIUM" },
            treatmentType = cleanTreatment,
            currentStage = str("currentStage", "").trim(),
            doctorName = str("doctorName", "").trim(),
            hospitalName = str("hospitalName", "").trim(),
            lmpDate = str("lmpDate", "").trim(),
            deliveryDate = str("deliveryDate", "").trim(),
            gestationalWeeks = weeks.coerceIn(0, 44),
            reasonHi = str("reasonHi", ""),
            reasonEn = str("reasonEn", ""),
            planGuideHi = str("planGuideHi", ""),
            planGuideEn = str("planGuideEn", ""),
            extractedSummaryHi = str("extractedSummaryHi", ""),
            extractedSummaryEn = str("extractedSummaryEn", "")
        )
    }

    fun evaluateJourneyMismatch(
        activeJourney: JourneyType,
        analysis: OcrReportAnalysis
    ): JourneyCorrectionSuggestion? {
        val detected = parseJourneyCodeOrNull(analysis.detectedJourneyType) ?: return null
        if (detected == activeJourney) return null
        val confidence = analysis.journeyConfidence.trim().uppercase()
        if (confidence !in setOf("HIGH", "MEDIUM")) return null
        val reasonHi = analysis.journeyMatchReasonHi.ifBlank {
            "आपकी अपलोड की गई रिपोर्ट '${analysis.title}' (${detected.titleHi}) से जुड़ी प्रतीत होती है, जबकि अभी आपका ऐप '${activeJourney.titleHi}' पर सेट है।"
        }
        val reasonEn = analysis.journeyMatchReasonEn.ifBlank {
            "Your uploaded report '${analysis.title}' looks tailored to ${detected.titleEn} rather than your current ${activeJourney.titleEn} plan."
        }
        return JourneyCorrectionSuggestion(
            currentJourney = activeJourney,
            suggestedJourney = detected,
            confidence = confidence,
            reportTitle = analysis.title,
            reasonHi = reasonHi,
            reasonEn = reasonEn,
            detectedTreatmentType = analysis.detectedTreatmentType,
            detectedStage = analysis.detectedStage,
            detectedDoctorName = analysis.detectedDoctorName,
            detectedHospitalName = analysis.detectedHospitalName,
            gestationalWeeks = analysis.gestationalWeeks
        )
    }
}

class AiCareRepository {

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "category" to Schema.string(description = "Report category e.g. Ultrasound, Blood Test, Thyroid, Sugar, AMH / Hormone, Semen Analysis, Embryology, Prescription"),
            "title" to Schema.string(description = "Short descriptive report title"),
            "patientName" to Schema.string(description = "Patient full name printed on the report, or empty if not shown"),
            "husbandName" to Schema.string(description = "Husband or spouse name printed on the report (e.g. W/O, Husband, S/O), or empty if not shown"),
            "reportDate" to Schema.string(description = "Date shown on report (prefer YYYY-MM-DD or exact printed date) or empty if illegible"),
            "extractedText" to Schema.string(description = "Readable test names, values, units, and reference ranges extracted faithfully"),
            "summaryHindi" to Schema.string(description = "Simple, respectful explanation in Hindi encouraging doctor review; never diagnose"),
            "summaryEnglish" to Schema.string(description = "Simple, respectful explanation in English encouraging doctor review; never diagnose"),
            "flaggedFindings" to Schema.string(description = "Values clearly outside the printed reference range, or 'None noted / कृपया डॉक्टर से जांच कराएं'"),
            "uncertainFields" to Schema.string(description = "Any blurred, missing, or uncertain OCR values without guessing"),
            "detectedJourneyType" to Schema.string(description = "Best matching stage code strictly from PREGNANT, CONCEIVE, IVF_IUI, POSTPARTUM, or UNCLEAR"),
            "journeyConfidence" to Schema.string(description = "HIGH, MEDIUM, or LOW based on clear clinical markers on the report"),
            "journeyMatchReasonHi" to Schema.string(description = "Short plain Hindi reason why this report matches detectedJourneyType, or empty if UNCLEAR"),
            "journeyMatchReasonEn" to Schema.string(description = "Short plain English reason why this report matches detectedJourneyType, or empty if UNCLEAR"),
            "detectedTreatmentType" to Schema.string(description = "If IVF_IUI, one of IUI, IVF, FET, else empty string"),
            "detectedStage" to Schema.string(description = "If IVF_IUI, likely stage title e.g. Ovarian Stimulation, Follicular Monitoring, Egg Retrieval, Embryo Transfer, Beta hCG Wait, else empty"),
            "detectedDoctorName" to Schema.string(description = "Treating doctor name printed on report/prescription if visible, else empty"),
            "detectedHospitalName" to Schema.string(description = "Clinic/Hospital/Lab name printed on report if visible, else empty"),
            "gestationalWeeks" to Schema.integer(description = "Integer pregnancy weeks (1-42) if mentioned on obstetric ultrasound/report, else 0")
        )
    )

    private val autoDetectJourneySchema = Schema.obj(
        properties = mapOf(
            "detectedJourneyCode" to Schema.string(description = "Strictly one of: PREGNANT, CONCEIVE, IVF_IUI, POSTPARTUM"),
            "confidence" to Schema.string(description = "Strictly one of: HIGH, MEDIUM, LOW"),
            "treatmentType" to Schema.string(description = "If IVF_IUI, strictly IUI, IVF, or FET; otherwise empty string"),
            "currentStage" to Schema.string(description = "If IVF_IUI, stage name such as Initial Consultation, Ovarian Stimulation, Follicular Monitoring, Trigger Shot, IUI Procedure, Egg Retrieval, Embryo Transfer, Beta hCG Wait; else empty"),
            "doctorName" to Schema.string(description = "Doctor name printed on report/prescription, else empty"),
            "hospitalName" to Schema.string(description = "Clinic or hospital name printed on report, else empty"),
            "lmpDate" to Schema.string(description = "LMP date in YYYY-MM-DD if clearly printed or reliably shown, else empty"),
            "deliveryDate" to Schema.string(description = "Baby delivery/birth date in YYYY-MM-DD if Postpartum discharge report shows it, else empty"),
            "gestationalWeeks" to Schema.integer(description = "Pregnancy weeks integer 0-42 if PREGNANT report shows gestational age, else 0"),
            "reasonHi" to Schema.string(description = "Warm, easy-to-understand Hindi (Devanagari) explanation telling the client WHY this stage was selected from her report"),
            "reasonEn" to Schema.string(description = "Warm, easy-to-understand English explanation telling the client WHY this stage was selected from her report"),
            "planGuideHi" to Schema.string(description = "Short Hindi summary of what Maa See Care plan features and reminders will start automatically for her"),
            "planGuideEn" to Schema.string(description = "Short English summary of what Maa See Care plan features and reminders will start automatically for her"),
            "extractedSummaryHi" to Schema.string(description = "2-line Hindi summary of key findings printed on the uploaded report advising doctor review"),
            "extractedSummaryEn" to Schema.string(description = "2-line English summary of key findings printed on the uploaded report advising doctor review")
        )
    )

    private fun thinkingLevelFor(modelId: String): ThinkingLevel {
        val opt = AiModelOption.fromId(modelId)
        return if (opt.supportsLowThinking) ThinkingLevel.LOW else ThinkingLevel.MINIMAL
    }

    private fun buildDefaultInstruction(
        journey: JourneyType,
        lang: AppLang,
        voiceLangCode: String,
        careContextSummary: String
    ): Content {
        val preferredLanguageInstruction = when (voiceLangCode.lowercase()) {
            "hi" -> "simple, warm Hindi (Devanagari)"
            "hinglish" -> "natural, warm Hinglish (Hindi written in clean Roman script)"
            "mr" -> "simple, warm Marathi"
            "bn" -> "simple, warm Bengali"
            "ta" -> "simple, warm Tamil"
            else -> if (lang == AppLang.HI) "simple, warm Hindi (Devanagari)" else "clear, warm English"
        }

        val full = buildString {
            appendLine("You are Maa See Care AI Companion for ${journey.titleEn}.")
            appendLine("Respond warmly in $preferredLanguageInstruction. Ask 1 focused question at a time.")
            appendLine("NEVER diagnose, prescribe, alter medicine doses, predict fetal sex, or guarantee pregnancy/IVF outcomes.")
            if (careContextSummary.isNotBlank()) {
                appendLine()
                appendLine(careContextSummary)
            }
        }
        return content { text(full) }
    }

    private fun createChatModel(
        modelOption: AiModelOption,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelOption.modelId,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = thinkingLevelFor(modelOption.modelId)
            }
        },
        systemInstruction = systemInstruction
    )

    private fun ocrConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reportSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createOcrModel(modelOption: AiModelOption): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelOption.modelId,
        generationConfig = ocrConfig(thinkingLevelFor(modelOption.modelId))
    )

    private fun autoDetectConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = autoDetectJourneySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createAutoDetectModel(modelOption: AiModelOption): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelOption.modelId,
        generationConfig = autoDetectConfig(thinkingLevelFor(modelOption.modelId))
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChatTurn(
        journey: JourneyType,
        lang: AppLang,
        voiceLangCode: String = lang.code,
        careContextSummary: String = "",
        systemInstructionOverride: String? = null,
        primaryModelId: String = AiModelOption.GEMINI_4_HYDROGEN.modelId,
        fallbackModelId: String = AiModelOption.GEMINI_3_5_FLASH_LITE.modelId,
        historyPairs: List<Pair<String, String>>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): String {
        val sysInstruction = if (!systemInstructionOverride.isNullOrBlank()) {
            content { text(systemInstructionOverride) }
        } else {
            buildDefaultInstruction(journey, lang, voiceLangCode, careContextSummary)
        }

        val primaryOpt = AiModelOption.fromId(primaryModelId)
        val fallbackOpt = AiModelOption.fromId(fallbackModelId)
        val primary = createChatModel(primaryOpt, sysInstruction)
        val fallback = createChatModel(fallbackOpt, sysInstruction)

        val history = historyPairs.flatMap { (userMsg, modelMsg) ->
            buildList {
                if (userMsg.isNotBlank()) add(content("user") { text(userMsg) })
                if (modelMsg.isNotBlank()) add(content("model") { text(modelMsg) })
            }
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun analyzeMedicalReport(
        journey: JourneyType,
        bitmaps: List<Bitmap>,
        rawReportText: String,
        primaryModelId: String = AiModelOption.GEMINI_4_HYDROGEN.modelId,
        fallbackModelId: String = AiModelOption.GEMINI_3_5_FLASH_LITE.modelId
    ): OcrReportAnalysis {
        val instructions = """
            Extract medical report information accurately from the provided ${if (bitmaps.isNotEmpty()) "${bitmaps.size} page image(s) and text" else "text"}.
            Current active journey in app: ${journey.code} (${journey.titleEn}).
            STRICT RULES:
            - Extract printed patientName and husbandName (spouse/W/O/S/O) faithfully if visible, otherwise empty string.
            - Extract reportDate accurately (prefer printed date or YYYY-MM-DD).
            - Read every provided page carefully; combine multi-page results without duplicating headers.
            - Never invent missing lab values or units. Preserve exact units and reference ranges when printed.
            - Clearly list uncertain or illegible fields in uncertainFields.
            - Highlight any value outside the printed reference range in flaggedFindings.
            - Never diagnose a disease, never claim AI replaces a doctor, and never predict fetal sex.
            - Provide summaryHindi in simple patient-friendly Hindi and summaryEnglish in simple English, both advising doctor review.
            - Also classify which stage this report truly belongs to in detectedJourneyType (PREGNANT, CONCEIVE, IVF_IUI, POSTPARTUM, or UNCLEAR):
              * PREGNANT: antenatal/obstetric scan (CRL, BPD, FL, gestational age, FHR, placenta, NT/TIFFA, EDD, positive pregnancy confirmation with weeks).
              * IVF_IUI: fertility clinic follicular scan, ovarian stimulation (FSH/HMG/Letrozole), hCG trigger, IUI, OPU/egg retrieval, embryo transfer/FET, blastocyst grading, post-transfer beta-hCG order.
              * POSTPARTUM: delivery discharge summary, newborn birth weight/APGAR, pediatrician/vaccine card, maternal postnatal checkup.
              * CONCEIVE: natural cycle hormone tests (AMH, Day-2/3 FSH/LH, TSH/prolactin, HSG, semen analysis) without active IUI/IVF procedure or confirmed pregnancy.
              * Set journeyConfidence to HIGH only when clear medical evidence supports detectedJourneyType, MEDIUM if likely, LOW/UNCLEAR for generic blood counts/CBC/glucose without stage cues.
              * Fill detectedDoctorName, detectedHospitalName, detectedTreatmentType (IUI/IVF/FET if IVF_IUI), detectedStage, and gestationalWeeks (1-42) if printed.
        """.trimIndent()

        val prompt = content {
            text(instructions)
            bitmaps.take(4).forEach { bmp ->
                image(bmp)
            }
            if (rawReportText.isNotBlank()) {
                text("Additional report text provided by user:\n$rawReportText")
            }
        }

        val primary = createOcrModel(AiModelOption.fromId(primaryModelId))
        val fallback = createOcrModel(AiModelOption.fromId(fallbackModelId))

        val jsonString = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI report analysis returned an empty response.")
        }

        val json = JSONObject(jsonString)
        return OcrReportAnalysis(
            category = json.optString("category", "Medical Report"),
            title = json.optString("title", "Medical Report"),
            patientName = json.optString("patientName", ""),
            husbandName = json.optString("husbandName", ""),
            reportDate = json.optString("reportDate", ""),
            extractedText = json.optString("extractedText", rawReportText),
            summaryHindi = json.optString("summaryHindi", "कृपया इस रिपोर्ट की समीक्षा अपने डॉक्टर से करवाएं।"),
            summaryEnglish = json.optString("summaryEnglish", "Please review this report with your doctor."),
            flaggedFindings = json.optString("flaggedFindings", ""),
            uncertainFields = json.optString("uncertainFields", ""),
            detectedJourneyType = json.optString("detectedJourneyType", "UNCLEAR").trim().uppercase(),
            journeyConfidence = json.optString("journeyConfidence", "LOW").trim().uppercase(),
            journeyMatchReasonHi = json.optString("journeyMatchReasonHi", "").trim(),
            journeyMatchReasonEn = json.optString("journeyMatchReasonEn", "").trim(),
            detectedTreatmentType = json.optString("detectedTreatmentType", "").trim().uppercase(),
            detectedStage = json.optString("detectedStage", "").trim(),
            detectedDoctorName = json.optString("detectedDoctorName", "").trim(),
            detectedHospitalName = json.optString("detectedHospitalName", "").trim(),
            gestationalWeeks = json.optInt("gestationalWeeks", 0).coerceIn(0, 44)
        )
    }

    suspend fun detectJourneyFromReport(
        bitmaps: List<Bitmap>,
        rawText: String,
        primaryModelId: String = AiModelOption.GEMINI_4_HYDROGEN.modelId,
        fallbackModelId: String = AiModelOption.GEMINI_3_5_FLASH_LITE.modelId
    ): JourneyAutoDetectResult {
        val instructions = """
            A new mother/patient is unsure which care stage to pick in Maa See Care.
            Carefully examine the uploaded prescription, ultrasound, lab report, or discharge summary (${if (bitmaps.isNotEmpty()) "${bitmaps.size} page(s)" else "text"}).
            Classify her into strictly ONE of these 4 stages:
            1. PREGNANT: Confirmed ongoing pregnancy (obstetric ultrasound showing gestational sac/fetal pole/CRL/BPD/FHR/gestational weeks, NT/anomaly/growth scan, ANC card, EDD).
            2. IVF_IUI: Undergoing fertility procedures at a clinic (IUI, IVF, ICSI, FET, ovarian stimulation injections, follicular monitoring scan, trigger shot, OPU/egg pickup, embryo transfer, beta-hCG after IUI/IVF).
            3. CONCEIVE: Preconception or trying naturally to conceive (period/ovulation tracking, Day-2/3 hormone/AMH/TSH/PCOS evaluation, HSG, or semen analysis WITHOUT active IUI/IVF protocol or confirmed pregnancy).
            4. POSTPARTUM: Already delivered baby (delivery discharge card, LSCS/vaginal delivery summary, newborn birth weight, vaccination schedule, postnatal checkup).

            STRICT RULES:
            - Extract printed doctorName, hospitalName, lmpDate (YYYY-MM-DD), deliveryDate (YYYY-MM-DD), gestationalWeeks (0-42), treatmentType (IUI/IVF/FET if IVF_IUI), and currentStage if clearly visible. Do NOT invent unprinted dates.
            - Never diagnose a disease, prescribe medicines, or predict fetal sex.
            - Write reasonHi and planGuideHi in warm, simple Hindi (Devanagari) so any Indian mother can immediately understand why this plan fits her and what the app will set up.
            - Write reasonEn and planGuideEn in clear, warm English.
        """.trimIndent()

        val prompt = content {
            text(instructions)
            bitmaps.take(4).forEach { bmp -> image(bmp) }
            if (rawText.isNotBlank()) {
                text("Patient-entered or pasted report notes:\n$rawText")
            }
        }

        val primary = createAutoDetectModel(AiModelOption.fromId(primaryModelId))
        val fallback = createAutoDetectModel(AiModelOption.fromId(fallbackModelId))

        val jsonString = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI journey detection returned an empty response.")
        }

        return JourneyAutoDetectorHelper.parseAutoDetectJson(jsonString)
    }

    suspend fun translateReportSummary(
        report: MedicalReport,
        targetLang: AppLang,
        primaryModelId: String = AiModelOption.GEMINI_4_HYDROGEN.modelId,
        fallbackModelId: String = AiModelOption.GEMINI_3_5_FLASH_LITE.modelId
    ): String {
        val targetLangLabel = when (targetLang) {
            AppLang.EN -> "simple, warm English"
            AppLang.HI -> "simple, warm Hindi (Devanagari script)"
            AppLang.HINGLISH -> "natural conversational Hinglish (Hindi written in clean Roman script)"
            AppLang.MR -> "simple, warm Marathi (मराठी Devanagari script)"
            AppLang.BN -> "simple, warm Bengali (বাংলা script)"
            AppLang.TA -> "simple, warm Tamil (தமிழ் script)"
        }
        val prompt = """
            Explain the saved medical report below clearly for the patient in $targetLangLabel.
            RULES:
            - Include patient name, date, key values/findings that are actually printed below, and a gentle explanation of what they mean.
            - NEVER invent missing numbers, NEVER diagnose disease, NEVER prescribe medicines, and NEVER mention fetal sex.
            - End with one short sentence advising doctor review.
            
            Title: ${report.title} (${report.category})
            Date: ${report.reportDate}
            Patient: ${report.patientName}
            Flagged: ${report.flaggedFindings}
            Extracted text: ${report.extractedText}
            English summary: ${report.summaryEnglish}
            Hindi summary: ${report.summaryHindi}
        """.trimIndent()

        val primaryOpt = AiModelOption.fromId(primaryModelId)
        val fallbackOpt = AiModelOption.fromId(fallbackModelId)
        val primary = Firebase.ai.generativeModel(
            modelName = primaryOpt.modelId,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = thinkingLevelFor(primaryOpt.modelId) }
            }
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = fallbackOpt.modelId,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = thinkingLevelFor(fallbackOpt.modelId) }
            }
        )
        return runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString().trim()
        }
    }
}
