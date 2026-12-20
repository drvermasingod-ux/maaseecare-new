package com.example

import com.example.data.model.JourneyType
import com.example.data.repository.JourneyAutoDetectorHelper
import com.example.data.repository.OcrReportAnalysis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class JourneyAutoDetectorTest {

    @Test
    fun `two question helper maps all four maternal journeys accurately`() {
        val postpartum = JourneyAutoDetectorHelper.recommendFromTwoQuestions(
            confirmedPregnancyOrDelivered = true,
            babyAlreadyDelivered = true,
            takingIuiOrIvfTreatment = false
        )
        assertEquals(JourneyType.POSTPARTUM, postpartum.detectedJourney)

        val pregnant = JourneyAutoDetectorHelper.recommendFromTwoQuestions(
            confirmedPregnancyOrDelivered = true,
            babyAlreadyDelivered = false,
            takingIuiOrIvfTreatment = false
        )
        assertEquals(JourneyType.PREGNANT, pregnant.detectedJourney)

        val ivf = JourneyAutoDetectorHelper.recommendFromTwoQuestions(
            confirmedPregnancyOrDelivered = false,
            babyAlreadyDelivered = false,
            takingIuiOrIvfTreatment = true
        )
        assertEquals(JourneyType.IVF_IUI, ivf.detectedJourney)

        val conceive = JourneyAutoDetectorHelper.recommendFromTwoQuestions(
            confirmedPregnancyOrDelivered = false,
            babyAlreadyDelivered = false,
            takingIuiOrIvfTreatment = false
        )
        assertEquals(JourneyType.CONCEIVE, conceive.detectedJourney)
    }

    @Test
    fun `parseAutoDetectJson extracts IVF protocol stage doctor and bilingual guidance`() {
        val json = """
            {
              "detectedJourneyCode": "IVF_IUI",
              "confidence": "HIGH",
              "treatmentType": "IVF",
              "currentStage": "Follicular Monitoring",
              "doctorName": "Meera Sharma",
              "hospitalName": "Indira Fertility Clinic",
              "lmpDate": "",
              "deliveryDate": "",
              "gestationalWeeks": 0,
              "reasonHi": "रिपोर्ट में फॉलिक्यूलर स्कैन और IVF इंजेक्शन लिखे हैं।",
              "reasonEn": "Report mentions follicular scan and IVF stimulation.",
              "planGuideHi": "इंजेक्शन रिमाइंडर और स्टेज ट्रैकर शुरू होगा।",
              "planGuideEn": "Injection reminders and stage tracker will start."
            }
        """.trimIndent()

        val parsed = JourneyAutoDetectorHelper.parseAutoDetectJson(json)
        assertEquals(JourneyType.IVF_IUI, parsed.detectedJourney)
        assertEquals("HIGH", parsed.confidence)
        assertEquals("IVF", parsed.treatmentType)
        assertEquals("Follicular Monitoring", parsed.currentStage)
        assertEquals("Meera Sharma", parsed.doctorName)
        assertEquals("Indira Fertility Clinic", parsed.hospitalName)
    }

    @Test
    fun `evaluateJourneyMismatch triggers correction for CONCEIVE user scanning HIGH confidence IVF report`() {
        val analysis = OcrReportAnalysis(
            category = "Follicle Scan",
            title = "Day 9 Follicular Monitoring USG",
            patientName = "Priya Verma",
            husbandName = "Rahul Verma",
            reportDate = "2026-04-10",
            extractedText = "Right ovary 4 follicles 14mm, Inj Gonal-F 150 IU",
            summaryHindi = "कृपया डॉक्टर से मिलें",
            summaryEnglish = "Please review with doctor",
            flaggedFindings = "",
            uncertainFields = "",
            detectedJourneyType = "IVF_IUI",
            journeyConfidence = "HIGH",
            journeyMatchReasonHi = "यह रिपोर्ट IVF फॉलिकल स्कैन की है।",
            journeyMatchReasonEn = "This report is an IVF follicular scan.",
            detectedTreatmentType = "IVF",
            detectedStage = "Follicular Monitoring",
            detectedDoctorName = "Dr. Kavita"
        )

        val mismatch = JourneyAutoDetectorHelper.evaluateJourneyMismatch(
            activeJourney = JourneyType.CONCEIVE,
            analysis = analysis
        )
        assertNotNull(mismatch)
        assertEquals(JourneyType.IVF_IUI, mismatch?.suggestedJourney)
        assertEquals("IVF", mismatch?.detectedTreatmentType)

        // Same journey should NOT trigger correction
        val sameJourney = JourneyAutoDetectorHelper.evaluateJourneyMismatch(
            activeJourney = JourneyType.IVF_IUI,
            analysis = analysis
        )
        assertNull(sameJourney)

        // LOW confidence generic report should NOT trigger correction
        val lowConf = JourneyAutoDetectorHelper.evaluateJourneyMismatch(
            activeJourney = JourneyType.CONCEIVE,
            analysis = analysis.copy(detectedJourneyType = "PREGNANT", journeyConfidence = "LOW")
        )
        assertNull(lowConf)
    }
}
