package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.core.AppLang
import com.example.data.model.DailyLog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.MedicalReport
import com.example.data.model.TreatmentExpense
import com.example.data.model.UserProfile
import com.example.data.model.CareReminder

@Composable
fun IvfIuiHomeScreen(
    lang: AppLang,
    ivfProfile: JourneyProfile?,
    expenses: List<TreatmentExpense>,
    onOpenAiVoice: () -> Unit,
    onOpenReports: () -> Unit,
    onSaveJourneyProfile: (JourneyProfile) -> Unit,
    onAddLog: (DailyLog, String) -> Unit,
    onAddExpense: (TreatmentExpense, String) -> Unit,
    onTransitionJourney: (JourneyType, JourneyProfile) -> Unit,
    userProfile: UserProfile = UserProfile(),
    reports: List<MedicalReport> = emptyList(),
    logs: List<DailyLog> = emptyList(),
    reminders: List<CareReminder> = emptyList(),
    onLaunchReportCameraFromHome: () -> Unit = onOpenReports,
    onAddReminder: (CareReminder, String) -> Unit = { _, _ -> },
    onUpsertLog: (String, DailyLog, String) -> Unit = { _, log, msg -> onAddLog(log, msg) },
    onDeleteLog: (String, String) -> Unit = { _, _ -> },
    onDeleteExpense: (String) -> Unit = {},
    onToggleGlobalPartnerConsent: (Boolean) -> Unit = {},
    onOpenEmergencySos: () -> Unit = {},
    onStatusMessage: (String) -> Unit = {}
) {
    IvfTreatmentDashboardScreen(
        lang = lang,
        ivfProfile = ivfProfile,
        expenses = expenses,
        onOpenAiVoice = onOpenAiVoice,
        onOpenReports = onOpenReports,
        onSaveJourneyProfile = onSaveJourneyProfile,
        onAddLog = onAddLog,
        onAddExpense = onAddExpense,
        onTransitionJourney = onTransitionJourney,
        userProfile = userProfile,
        reports = reports,
        logs = logs,
        reminders = reminders,
        onLaunchReportCameraFromHome = onLaunchReportCameraFromHome,
        onAddReminder = onAddReminder,
        onUpsertLog = onUpsertLog,
        onDeleteLog = onDeleteLog,
        onDeleteExpense = onDeleteExpense,
        onToggleGlobalPartnerConsent = onToggleGlobalPartnerConsent,
        onOpenEmergencySos = onOpenEmergencySos,
        onStatusMessage = onStatusMessage
    )
}