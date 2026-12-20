package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.CareReminder
import com.example.data.model.DailyLog
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.PregnancyCatalog
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import java.io.File
import java.io.FileOutputStream

object DoctorSummaryPdfExporter {

    fun exportAndSharePdf(
        context: Context,
        userProfile: UserProfile,
        journeyProfile: JourneyProfile?,
        reports: List<MedicalReport>,
        logs: List<DailyLog>,
        reminders: List<CareReminder>,
        expenses: List<TreatmentExpense>
    ): Result<File> {
        return try {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(exportDir, "MaaSeeCare_Doctor_Summary.pdf")

            val document = PdfDocument()
            val pageWidth = 595 // A4 width at 72 dpi
            val pageHeight = 842 // A4 height at 72 dpi
            val margin = 36f
            val maxLineWidth = pageWidth - margin * 2

            val headerPaint = Paint().apply {
                color = Color.rgb(46, 39, 142) // BrandIndigo
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subHeaderPaint = Paint().apply {
                color = Color.rgb(224, 43, 122) // BrandRose
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(32, 30, 52)
                textSize = 10.5f
            }
            val mutedPaint = Paint().apply {
                color = Color.rgb(100, 95, 125)
                textSize = 9.5f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(220, 214, 232)
                strokeWidth = 1f
            }

            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas: Canvas = page.canvas
            var y = 48f

            fun ensureSpace(needed: Float) {
                if (y + needed > pageHeight - 44f) {
                    document.finishPage(page)
                    pageNumber += 1
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = 48f
                }
            }

            fun drawWrappedText(text: String, paint: Paint, lineHeight: Float = 15f) {
                if (text.isBlank()) return
                val words = text.split(Regex("\\s+"))
                var currentLine = StringBuilder()
                for (word in words) {
                    val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
                    if (paint.measureText(candidate) <= maxLineWidth) {
                        currentLine.append(if (currentLine.isEmpty()) word else " $word")
                    } else {
                        ensureSpace(lineHeight)
                        canvas.drawText(currentLine.toString(), margin, y, paint)
                        y += lineHeight
                        currentLine = StringBuilder(word)
                    }
                }
                if (currentLine.isNotEmpty()) {
                    ensureSpace(lineHeight)
                    canvas.drawText(currentLine.toString(), margin, y, paint)
                    y += lineHeight
                }
            }

            fun drawSectionTitle(title: String) {
                ensureSpace(32f)
                y += 8f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 18f
                canvas.drawText(title, margin, y, subHeaderPaint)
                y += 16f
            }

            // Title Banner
            canvas.drawText("Maa See Care — Doctor Visit Summary", margin, y, headerPaint)
            y += 16f
            canvas.drawText("Generated: ${DateUtilsCompat.formatDisplay(DateUtilsCompat.todayIso())} • ${DateUtilsCompat.nowTime()}", margin, y, mutedPaint)
            y += 18f

            val activeJourney = JourneyType.fromCode(
                journeyProfile?.journeyType?.takeIf { it.isNotBlank() } ?: userProfile.activeJourney
            )
            val scopedReports = filterReportsForJourney(reports, activeJourney)
            val scopedLogs = filterLogsForJourney(logs, activeJourney)
            val scopedReminders = filterRemindersForJourney(reminders, activeJourney)
            val scopedExpenses = filterExpensesForJourney(expenses, activeJourney)

            drawSectionTitle("1. Patient & Care Profile")
            drawWrappedText("Patient Name: ${userProfile.fullName} | Spouse/Partner: ${userProfile.spouseName.ifBlank { "—" }}", bodyPaint)
            drawWrappedText("Mobile: ${userProfile.mobileNumber.ifBlank { "—" }} | Emergency Contact: ${userProfile.emergencyContact.ifBlank { "Not set" }}", bodyPaint)
            drawWrappedText("Active Journey: ${activeJourney.titleEn}", bodyPaint)
            if (journeyProfile != null) {
                drawWrappedText("Doctor: ${journeyProfile.doctorName.ifBlank { "Not set" }} | Hospital/Clinic: ${journeyProfile.hospitalName.ifBlank { "Not set" }}", bodyPaint)
                drawWrappedText("Blood Group: ${journeyProfile.bloodGroup.ifBlank { "—" }} | Allergies: ${journeyProfile.allergies.ifBlank { "None noted" }}", bodyPaint)
                drawWrappedText("Medical Conditions: ${journeyProfile.medicalConditions.ifBlank { "None noted" }}", bodyPaint)
                drawWrappedText("Current Medicines: ${journeyProfile.currentMedicines.ifBlank { "None noted" }}", bodyPaint)
                when (activeJourney) {
                    JourneyType.PREGNANT -> {
                        val prog = PregnancyCatalog.calculateProgress(journeyProfile.lmpDate)
                        drawWrappedText("LMP: ${DateUtilsCompat.formatDisplay(journeyProfile.lmpDate)} | Estimated EDD: ${DateUtilsCompat.formatDisplay(prog.computedEddDate)} | Week ${prog.currentWeek} Day ${prog.currentDayOfWeek} (${journeyProfile.pregnancyType})", bodyPaint)
                        val pregLogs = scopedLogs
                        val latestVitals = pregLogs.firstOrNull { it.logType == "VITALS" }
                        if (latestVitals != null) {
                            drawWrappedText("Latest Vitals (${DateUtilsCompat.formatDisplay(latestVitals.dateStr)}): ${latestVitals.title} ${latestVitals.metricValue} ${latestVitals.details}".trim(), bodyPaint)
                        }
                        val latestScan = pregLogs.firstOrNull { it.logType == "ULTRASOUND_METRICS" }
                        if (latestScan != null) {
                            drawWrappedText("Latest Ultrasound Metrics (${DateUtilsCompat.formatDisplay(latestScan.dateStr)}): ${latestScan.title} ${latestScan.metricValue} ${latestScan.details}".trim(), bodyPaint)
                        }
                        val kicksCount = pregLogs.count { it.logType == "KICK_COUNT" }
                        val contractionsCount = pregLogs.count { it.logType == "CONTRACTION" }
                        val ancDoneCount = pregLogs.filter { it.logType == "ANC_CHECK" }.map { it.title }.distinct().size
                        drawWrappedText("Kick Sessions Logged: $kicksCount | Contractions Logged: $contractionsCount | ANC Milestones Completed: $ancDoneCount / ${PregnancyCatalog.ancMilestones.size}", bodyPaint)
                    }
                    JourneyType.CONCEIVE -> {
                        drawWrappedText("Last Period: ${DateUtilsCompat.formatDisplay(journeyProfile.lmpDate)} | Cycle: ${journeyProfile.cycleLengthDays} days | Regular: ${journeyProfile.cycleRegular}", bodyPaint)
                    }
                    JourneyType.IVF_IUI -> {
                        drawWrappedText("Treatment: ${journeyProfile.treatmentType} | Current Stage: ${journeyProfile.currentStage} | Started: ${DateUtilsCompat.formatDisplay(journeyProfile.treatmentStartDate)}", bodyPaint)
                        val ivfLogs = scopedLogs
                        val metrics = com.example.data.model.FertilityAndTreatmentCatalog.extractFollicleAndHormoneMetrics(ivfLogs)
                        val latestScan = metrics.lastOrNull { it.kind == "SCAN" }
                        if (latestScan != null) {
                            val liningText = latestScan.liningMm?.let { " | Lining: ${it}mm ${latestScan.liningPattern}" } ?: ""
                            val bilateral = listOfNotNull(
                                latestScan.rightOvarySummary.takeIf { it.isNotBlank() }?.let { "Right=$it" },
                                latestScan.leftOvarySummary.takeIf { it.isNotBlank() }?.let { "Left=$it" }
                            ).joinToString(", ")
                            drawWrappedText("Latest Follicle Scan (${DateUtilsCompat.formatDisplay(latestScan.dateStr)}): ${latestScan.label} $bilateral$liningText", bodyPaint)
                        }
                        val betaTrend = com.example.data.model.FertilityAndTreatmentCatalog.computeBetaHcgDoublingSummary(ivfLogs)
                        if (betaTrend != null) {
                            val dblText = if (betaTrend.doublingTimeHours != null && betaTrend.changePercent != null) {
                                " (Prev=${betaTrend.previousValue?.toInt()}, +${betaTrend.changePercent.toInt()}%, ~${betaTrend.doublingTimeHours.toInt()}h doubling)"
                            } else ""
                            drawWrappedText("Beta-hCG Record (${DateUtilsCompat.formatDisplay(betaTrend.latestDateStr)}): ${betaTrend.latestValue.toInt()} mIU/mL$dblText", bodyPaint)
                        }
                        val embryo = com.example.data.model.FertilityAndTreatmentCatalog.extractEmbryoFunnelSummary(ivfLogs)
                        if (embryo.hasAnyData) {
                            drawWrappedText("Embryo Funnel: Eggs=${embryo.eggsRetrieved}, Mature=${embryo.matureM2}, Fertilized=${embryo.fertilized}, Day5=${embryo.day5Blastocysts}, Frozen=${embryo.frozenEmbryos} (${embryo.gradeNotes})", bodyPaint)
                        }
                        val trig = com.example.data.model.FertilityAndTreatmentCatalog.computeTriggerCountdown(journeyProfile.treatmentType, ivfLogs, scopedReminders)
                        if (trig.hasTrigger) {
                            drawWrappedText("Trigger Shot: ${trig.triggerName} on ${DateUtilsCompat.formatDisplay(trig.triggerDateIso)} at ${trig.triggerTimeStr}", bodyPaint)
                        }
                        if (trig.betaHcgDueIso.isNotBlank()) {
                            drawWrappedText("Scheduled Beta-hCG Test Date: ${DateUtilsCompat.formatDisplay(trig.betaHcgDueIso)}", bodyPaint)
                        }
                        val (lastInjSite, nextInjSite) = com.example.data.model.FertilityAndTreatmentCatalog.computeNextInjectionSite(ivfLogs)
                        if (lastInjSite != null) {
                            drawWrappedText("Injection Rotation: Last=${lastInjSite.name}, Next=${nextInjSite.name}", bodyPaint)
                        }
                        val latestOhss = com.example.data.model.FertilityAndTreatmentCatalog.extractOhssWatchHistory(ivfLogs).lastOrNull()
                        if (latestOhss != null) {
                            drawWrappedText("OHSS Daily Watch (${DateUtilsCompat.formatDisplay(latestOhss.dateStr)}): Weight=${latestOhss.weightKg}kg, LowUrine=${latestOhss.lowUrineOutput}, Status=${latestOhss.status.name}", bodyPaint)
                        }
                        val archives = com.example.data.model.FertilityAndTreatmentCatalog.extractArchivedCycles(ivfLogs)
                        if (archives.isNotEmpty()) {
                            archives.take(3).forEach { cyc ->
                                drawWrappedText("Archived Cycle (${cyc.cycleLabel} - ${cyc.treatmentType}): ${cyc.embryoSummary} | Outcome=${cyc.outcomeNote} | Spend=INR ${cyc.totalSpendInr.toInt()}", mutedPaint)
                            }
                        }
                    }
                    JourneyType.POSTPARTUM -> {
                        drawWrappedText("Delivery Date: ${DateUtilsCompat.formatDisplay(journeyProfile.deliveryDate)} (${journeyProfile.deliveryType}) | Baby: ${journeyProfile.babyName.ifBlank { "Baby" }} | Feeding: ${journeyProfile.feedingMethod.ifBlank { "—" }}", bodyPaint)
                        val ppLogs = scopedLogs
                        val growthDelta = com.example.data.model.PostpartumCatalog.computeGrowthComparison(
                            journeyProfile.babyBirthWeightKg,
                            journeyProfile.babyCurrentWeightKg,
                            ppLogs
                        )
                        val hcTag = if (growthDelta.latestHeadCircCm.isNotBlank()) " | Head Circ: ${growthDelta.latestHeadCircCm} cm" else ""
                        drawWrappedText("Birth Weight: ${journeyProfile.babyBirthWeightKg.ifBlank { "—" }} kg | Current Weight: ${journeyProfile.babyCurrentWeightKg.ifBlank { "—" }} kg (${growthDelta.deltaKgText}) | Length: ${journeyProfile.babyCurrentLengthCm.ifBlank { "—" }} cm$hcTag | Pediatrician: ${journeyProfile.pediatricianName.ifBlank { "Not set" }}", bodyPaint)
                        val feedsCount = ppLogs.count { it.logType == "FEEDING" }
                        val diapersCount = ppLogs.count { it.logType == "DIAPER" }
                        val sleepCount = ppLogs.count { it.logType == "SLEEP" }
                        val cryCount = ppLogs.count { it.logType == "CRY_OBS" || it.logType == "CRY_OBSERVATION" }
                        val weaningCount = ppLogs.count { it.logType == "WEANING_FOOD" }
                        val latestMood = ppLogs.firstOrNull { it.logType == "MENTAL_WELLNESS" || it.logType == "RECOVERY" }
                        drawWrappedText("Baby Care Totals: Feeds=$feedsCount, Diapers=$diapersCount, Sleep=$sleepCount, Cry Notes=$cryCount, Weaning Foods=$weaningCount", bodyPaint)
                        val latestWatch = ppLogs.firstOrNull { it.logType == "NEWBORN_WATCH" }
                        if (latestWatch != null) {
                            drawWrappedText("Newborn Safety Watch (${DateUtilsCompat.formatDisplay(latestWatch.dateStr)}): ${latestWatch.title} | Temp=${latestWatch.metricValue} | ${latestWatch.details}", bodyPaint)
                        }
                        if (latestMood != null) {
                            drawWrappedText("Mother Recovery / Wellness (${DateUtilsCompat.formatDisplay(latestMood.dateStr)}): ${latestMood.title} ${latestMood.metricValue} (${latestMood.mood})", bodyPaint)
                        }
                        val ppVaccines = scopedReminders.filter { it.reminderType == "VACCINATION" }
                        val vaxDone = ppVaccines.count { it.completed }
                        drawWrappedText("Immunizations Completed: $vaxDone / ${ppVaccines.size}", bodyPaint)
                    }
                }
            }

            drawSectionTitle("2. Active Care Plan & Doctor-Confirmed Medicines (${scopedReminders.count { !it.completed }} pending)")
            if (scopedReminders.isEmpty()) {
                drawWrappedText("No scheduled reminders recorded.", mutedPaint)
            } else {
                scopedReminders.take(12).forEach { rem ->
                    val status = if (rem.completed) "[Done]" else "[Active]"
                    val docTag = if (rem.doctorConfirmed) " (Doctor-confirmed)" else ""
                    drawWrappedText("• $status ${rem.reminderType}: ${rem.title} — ${rem.scheduleText} (${DateUtilsCompat.formatDisplay(rem.dueDate)})$docTag", bodyPaint)
                }
            }

            drawSectionTitle("3. Medical Reports & Flagged Findings (${scopedReports.size} saved)")
            if (scopedReports.isEmpty()) {
                drawWrappedText("No medical reports uploaded yet.", mutedPaint)
            } else {
                scopedReports.take(10).forEach { rep ->
                    drawWrappedText("• [${DateUtilsCompat.formatDisplay(rep.reportDate)}] ${rep.category}: ${rep.title}", bodyPaint)
                    if (rep.flaggedFindings.isNotBlank()) {
                        drawWrappedText("  Flagged values: ${rep.flaggedFindings}", bodyPaint)
                    }
                    if (rep.summaryEnglish.isNotBlank()) {
                        drawWrappedText("  Summary: ${rep.summaryEnglish.take(260)}", mutedPaint)
                    }
                }
            }

            drawSectionTitle("4. Recent Daily Logs, Kicks & Vitals (${scopedLogs.size} total)")
            if (scopedLogs.isEmpty()) {
                drawWrappedText("No daily logs recorded yet.", mutedPaint)
            } else {
                scopedLogs.take(15).forEach { log ->
                    drawWrappedText("• [${DateUtilsCompat.formatDisplay(log.dateStr)} ${log.timeStr}] ${log.logType}: ${log.title} ${log.metricValue} ${log.details.take(140)}".trim(), bodyPaint)
                }
            }

            if (scopedExpenses.isNotEmpty() || activeJourney == JourneyType.IVF_IUI) {
                val totalInr = scopedExpenses.sumOf { it.amountInr }
                val ivfExpensesOnly = scopedExpenses.filter { it.journeyType == JourneyType.IVF_IUI.code }
                val ivfLogsForBudget = scopedLogs.filter { it.journeyType == JourneyType.IVF_IUI.code }
                val budget = com.example.data.model.FertilityAndTreatmentCatalog.computeIvfBudgetSummary(ivfLogsForBudget, ivfExpensesOnly)
                drawSectionTitle("5. Expenses & Cost Summary (Total: INR ${totalInr.toInt()})")
                if (activeJourney == JourneyType.IVF_IUI && budget.budgetCapInr > 0.0) {
                    val statusLine = if (budget.isOverBudget) {
                        "Package Budget Cap: INR ${budget.budgetCapInr.toInt()} | Exceeded by INR ${(-budget.remainingInr).toInt()}"
                    } else {
                        "Package Budget Cap: INR ${budget.budgetCapInr.toInt()} | Remaining: INR ${budget.remainingInr.toInt()}"
                    }
                    drawWrappedText(statusLine, bodyPaint)
                }
                scopedExpenses.take(12).forEach { exp ->
                    drawWrappedText("• [${DateUtilsCompat.formatDisplay(exp.expenseDate)}] (${exp.journeyType}) ${exp.category}: ${exp.title} — INR ${exp.amountInr.toInt()}", bodyPaint)
                }
            }

            drawSectionTitle("Medical Safety Disclaimer")
            drawWrappedText("Generated by Maa See Care as a patient-maintained record organizer. It does not replace clinical diagnosis, ultrasound interpretation, or physician prescription.", mutedPaint)

            document.finishPage(page)
            FileOutputStream(pdfFile).use { out ->
                document.writeTo(out)
            }
            document.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Maa See Care Doctor Summary - ${userProfile.fullName}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Doctor Visit PDF"))
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun filterReportsForJourney(
        reports: List<MedicalReport>,
        journey: JourneyType
    ): List<MedicalReport> = reports.filter { it.journeyType == journey.code }

    internal fun filterLogsForJourney(
        logs: List<DailyLog>,
        journey: JourneyType
    ): List<DailyLog> = logs.filter { it.journeyType == journey.code }

    internal fun filterRemindersForJourney(
        reminders: List<CareReminder>,
        journey: JourneyType
    ): List<CareReminder> = reminders.filter { it.journeyType == journey.code }

    internal fun filterExpensesForJourney(
        expenses: List<TreatmentExpense>,
        journey: JourneyType
    ): List<TreatmentExpense> = expenses.filter { it.journeyType == journey.code }
}
