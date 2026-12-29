package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.CareReminder
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.PlanCatalogItem
import com.example.data.model.UserProfile
import com.example.ui.components.CareSectionCard
import com.example.ui.components.EmergencySosDialog
import com.example.ui.components.FamilyCircleSheetDialog
import com.example.ui.components.JourneyCorrectionDialog
import com.example.ui.components.MembershipPaymentDialog
import com.example.ui.components.MilestoneCelebrationOverlay
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.WellnessSage
import com.example.ui.viewmodel.AiNavAction
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState

@Composable
fun MainShellScreen(
    lang: AppLang,
    userProfile: UserProfile,
    viewModel: MainViewModel
) {
    val journeyProfilesState by viewModel.journeyProfilesState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val dailyLogsState by viewModel.dailyLogsState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val expensesState by viewModel.expensesState.collectAsStateWithLifecycle()
    val accessLogsState by viewModel.accessLogsState.collectAsStateWithLifecycle()
    val featureControls by viewModel.featureControls.collectAsStateWithLifecycle()
    val chatMessagesByJourney by viewModel.chatMessagesByJourney.collectAsStateWithLifecycle()
    val aiUiState by viewModel.aiUiState.collectAsStateWithLifecycle()
    val ocrUiState by viewModel.ocrUiState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingNavAction by viewModel.pendingNavAction.collectAsStateWithLifecycle()
    val kickCount by viewModel.kickCount.collectAsStateWithLifecycle()
    val kickElapsedSec by viewModel.kickElapsedSec.collectAsStateWithLifecycle()
    val contractionActiveStartMs by viewModel.contractionActiveStartMs.collectAsStateWithLifecycle()
    val contractionElapsedSec by viewModel.contractionElapsedSec.collectAsStateWithLifecycle()
    val contractionDurations by viewModel.contractionDurations.collectAsStateWithLifecycle()
    val contractionIntervals by viewModel.contractionIntervals.collectAsStateWithLifecycle()
    val reportTranslations by viewModel.reportTranslations.collectAsStateWithLifecycle()
    val translatingReportKey by viewModel.translatingReportKey.collectAsStateWithLifecycle()

    val coordinator = viewModel.assistantCoordinator
    val governanceConfig by coordinator.governanceConfig.collectAsStateWithLifecycle()
    val memoriesState by coordinator.memoriesState.collectAsStateWithLifecycle()
    val healthSummariesState by coordinator.healthSummariesState.collectAsStateWithLifecycle()
    val persistedConversationsState by coordinator.persistedConversationsState.collectAsStateWithLifecycle()
    val emergencyAlert by coordinator.emergencyAlert.collectAsStateWithLifecycle()
    val pendingRecordActions by coordinator.pendingRecordActions.collectAsStateWithLifecycle()
    val isOffline by coordinator.isOffline.collectAsStateWithLifecycle()
    val generatingSummary by coordinator.generatingSummary.collectAsStateWithLifecycle()
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()
    val paymentConfig by viewModel.paymentConfig.collectAsStateWithLifecycle()
    val paymentUiState by viewModel.paymentUiState.collectAsStateWithLifecycle()
    val backendHealth by viewModel.backendHealth.collectAsStateWithLifecycle()
    val checkingBackendHealth by viewModel.checkingBackendHealth.collectAsStateWithLifecycle()
    val voucherValidation by viewModel.voucherValidation.collectAsStateWithLifecycle()
    val validatingVoucher by viewModel.validatingVoucher.collectAsStateWithLifecycle()
    val redeemedVoucherCodes by viewModel.redeemedVoucherCodesState.collectAsStateWithLifecycle()
    val referralValidation by viewModel.referralValidation.collectAsStateWithLifecycle()
    val validatingReferral by viewModel.validatingReferral.collectAsStateWithLifecycle()
    val remoteApkStatus by viewModel.remoteApkStatus.collectAsStateWithLifecycle()
    val remoteCampaigns by viewModel.remoteCampaigns.collectAsStateWithLifecycle()
    val dismissedCampaignIds by viewModel.dismissedCampaignIds.collectAsStateWithLifecycle()
    val remoteSecurityStatus by viewModel.remoteSecurityStatus.collectAsStateWithLifecycle()
    val remotePlans by viewModel.remotePlans.collectAsStateWithLifecycle()
    val familyCircleState by viewModel.familyCircleState.collectAsStateWithLifecycle()
    val familyFeedState by viewModel.familyFeedState.collectAsStateWithLifecycle()
    val familyBusy by viewModel.familyBusy.collectAsStateWithLifecycle()
    val familyInviteOutcome by viewModel.familyInviteOutcome.collectAsStateWithLifecycle()
    val familyError by viewModel.familyError.collectAsStateWithLifecycle()
    val companionModeActive by viewModel.companionModeActive.collectAsStateWithLifecycle()
    val preselectedPaymentPlanId by viewModel.preselectedPaymentPlanId.collectAsStateWithLifecycle()
    val preselectedVoucherCode by viewModel.preselectedVoucherCode.collectAsStateWithLifecycle()
    val pendingJourneyCorrection by viewModel.pendingJourneyCorrection.collectAsStateWithLifecycle()
    val adminStaffSession by viewModel.adminStaffSession.collectAsStateWithLifecycle()
    val adminLoginBusy by viewModel.adminLoginBusy.collectAsStateWithLifecycle()
    val adminLoginError by viewModel.adminLoginError.collectAsStateWithLifecycle()
    val dailyAiQuotaState by viewModel.dailyAiQuotaState.collectAsStateWithLifecycle()
    val clockTickMs by viewModel.clockTickMs.collectAsStateWithLifecycle()
    val remoteFreeTrialConfig by viewModel.remoteFreeTrialConfig.collectAsStateWithLifecycle()
    val remoteTrialStatus by viewModel.remoteTrialStatus.collectAsStateWithLifecycle()
    val lastTrialVoiceMarker by viewModel.lastTrialVoiceMarkerState.collectAsStateWithLifecycle()
    val referEarnState by viewModel.referEarnState.collectAsStateWithLifecycle()
    val referEarnBusy by viewModel.referEarnBusy.collectAsStateWithLifecycle()
    val pendingCelebration by viewModel.pendingCelebration.collectAsStateWithLifecycle()
    val celebrationMemories by viewModel.celebrationMemoriesState.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.triggerLiveResumeSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val journeyProfiles = (journeyProfilesState as? UiState.Success)?.data ?: emptyList()
    val reports = (reportsState as? UiState.Success)?.data ?: emptyList()
    val logs = (dailyLogsState as? UiState.Success)?.data ?: emptyList()
    val reminders = (remindersState as? UiState.Success)?.data ?: emptyList()
    val expenses = (expensesState as? UiState.Success)?.data ?: emptyList()
    val accessLogs = (accessLogsState as? UiState.Success)?.data ?: emptyList()
    val memories = (memoriesState as? UiState.Success)?.data ?: emptyList()
    val healthSummaries = (healthSummariesState as? UiState.Success)?.data ?: emptyList()
    val persistedConversations = (persistedConversationsState as? UiState.Success)?.data ?: emptyList()

    val activeJourney = JourneyType.fromCode(userProfile.activeJourney)
    val activeJourneyCfg = governanceConfig.configFor(activeJourney)
    val activePlanAccess = remember(userProfile, remotePlans, governanceConfig, activeJourney, clockTickMs) {
        viewModel.effectivePlanAccess(userProfile, activeJourney, clockTickMs)
    }
    val isMembershipExpired = remember(userProfile, remotePlans, clockTickMs) {
        userProfile.isMembershipExpired(remotePlans, clockTickMs)
    }
    val hasActiveJourneyAccess = remember(userProfile, remotePlans, activeJourney, clockTickMs) {
        userProfile.hasJourneyAccess(activeJourney, remotePlans, clockTickMs)
    }
    val remainingAiTurns = remember(dailyAiQuotaState, activePlanAccess, activeJourney) {
        viewModel.remainingDailyAiTurns(userProfile, activeJourney)
    }
    val trialCountdownState = remember(userProfile, remotePlans, remoteFreeTrialConfig, remoteTrialStatus, clockTickMs) {
        viewModel.computeTrialState(userProfile, clockTickMs)
    }
    val journeyLockedByMembership = activeJourneyCfg.requireActiveMembership && !hasActiveJourneyAccess
    val journeyPausedByAdmin = !activeJourneyCfg.enabled

    val currentJourneyProfile = journeyProfiles.firstOrNull {
        it.journeyType == activeJourney.code && it.status == "ACTIVE"
    } ?: journeyProfiles.firstOrNull { it.journeyType == activeJourney.code }

    val archivedPregnancy = journeyProfiles.firstOrNull { it.journeyType == JourneyType.PREGNANT.code }
    val pregReports = remember(reports) { reports.filter { it.journeyType == JourneyType.PREGNANT.code } }
    val pregLogs = remember(logs) { logs.filter { it.journeyType == JourneyType.PREGNANT.code } }
    val hasPregnancyHistory = archivedPregnancy != null || pregReports.isNotEmpty() || pregLogs.isNotEmpty()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Home, 1=Records, 2=AI Care, 3=More
    var moreSubScreen by remember { mutableIntStateOf(0) } // 0=More hub, 1=Care Plan/Reminders, 2=Settings
    var moreSection by remember { mutableStateOf("SETTINGS") } // SETTINGS | REVIEWS | PRIVACY | MEMBERSHIP | FAMILY
    var showAdminAiDashboard by remember { mutableStateOf(false) }
    var showAdminAuthDialog by remember { mutableStateOf(false) }
    var dismissAnnouncementBanner by remember { mutableStateOf(false) }
    var cameraLaunchTrigger by remember { mutableIntStateOf(0) }
    var showPregnancyHistoryDialog by remember { mutableStateOf(false) }
    var showSosDialog by remember { mutableStateOf(false) }
    var showMembershipPaymentDialog by remember { mutableStateOf(false) }
    var showFamilyCircleDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var pendingReminderForPerm by remember { mutableStateOf<Pair<CareReminder, String>?>(null) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingReminderForPerm
        pendingReminderForPerm = null
        if (pending != null) {
            viewModel.addReminder(pending.first, pending.second)
        }
        if (!granted) {
            viewModel.showBanner(
                tr(
                    lang,
                    "Notification permission declined; reminder saved in Care Plan.",
                    "नोटिफिकेशन अनुमति नहीं मिली; रिमाइंडर केयर प्लान में सेव रहेगा।"
                )
            )
        }
    }
    val scheduleReminderWithPermission: (CareReminder, String) -> Unit = { rem, msg ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingReminderForPerm = rem to msg
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.addReminder(rem, msg)
        }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 2) {
            coordinator.refreshConnectivity()
        } else {
            showAdminAiDashboard = false
        }
    }

    LaunchedEffect(pendingNavAction) {
        when (pendingNavAction) {
            AiNavAction.OPEN_CAMERA_FOR_REPORT -> {
                selectedTab = 1
                cameraLaunchTrigger += 1
                viewModel.consumeNavAction()
            }
            AiNavAction.OPEN_REPORTS -> {
                selectedTab = 1
                viewModel.consumeNavAction()
            }
            AiNavAction.OPEN_PAYMENT_CHECKOUT -> {
                viewModel.resetPaymentUiState(clearVoucher = preselectedVoucherCode.isNullOrBlank())
                showMembershipPaymentDialog = true
                viewModel.consumeNavAction()
            }
            null -> Unit
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    if (companionModeActive && userProfile.onboardingCompleted) {
        BackHandler { viewModel.setCompanionMode(false) }
    } else if (showAdminAiDashboard) {
        BackHandler { showAdminAiDashboard = false }
    } else if (selectedTab == 3 && moreSubScreen != 0) {
        BackHandler { moreSubScreen = 0; moreSection = "SETTINGS" }
    } else if (selectedTab != 0) {
        BackHandler { selectedTab = 0; moreSubScreen = 0; moreSection = "SETTINGS" }
    }

    val pregDesign = activeJourney == JourneyType.PREGNANT
    val navLabels = listOf(
        tr(lang, "Home", "होम", "Home", "होम", "হোম", "முகப்பு"),
        if (pregDesign) tr(lang, "Report", "रिपोर्ट", "Report", "रिपोर्ट", "রিপোর্ট", "அறிக்கை")
        else tr(lang, "Records", "रिकॉर्ड", "Records", "नोंदी", "রিপোর্ট", "பதிவுகள்"),
        tr(lang, "AI Care", "AI साथी", "Baby AI", "AI साथी", "AI যত্ন", "AI பராமரிப்பு"),
        tr(lang, "More", "और", "More", "अधिक", "আরও", "மேலும்")
    )
    val navIcons = listOf(
        Icons.Filled.Home,
        Icons.Filled.Description,
        Icons.Filled.Mic,
        if (pregDesign) Icons.Filled.GridView else Icons.Filled.Menu
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = if (pregDesign) Color.White else NavigationBarDefaults.containerColor,
                        tonalElevation = if (pregDesign) 0.dp else NavigationBarDefaults.Elevation,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navLabels.forEachIndexed { idx, label ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(navIcons[idx], contentDescription = label) },
                                label = { Text(label, maxLines = 2, softWrap = true, fontSize = if (pregDesign) 9.sp else 12.sp) },
                                colors = if (pregDesign) {
                                    NavigationBarItemDefaults.colors(
                                        selectedIconColor = BrandIndigo,
                                        selectedTextColor = BrandIndigo,
                                        indicatorColor = com.example.ui.theme.BrandIndigoLight,
                                        unselectedIconColor = MutedPlum,
                                        unselectedTextColor = MutedPlum
                                    )
                                } else {
                                    NavigationBarItemDefaults.colors()
                                },
                                modifier = Modifier.testTag("nav_tab_$idx")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        navLabels.forEachIndexed { idx, label ->
                            NavigationRailItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = { Icon(navIcons[idx], contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_tab_$idx")
                            )
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val visibleCampaigns = remember(remoteCampaigns, dismissedCampaignIds) {
                        remoteCampaigns.filter { it.id !in dismissedCampaignIds }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        val activeBanner = remoteApkStatus?.takeIf {
                            it.bannerEnabled && it.bannerTitle.isNotBlank() && !dismissAnnouncementBanner
                        }
                        if (activeBanner != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BrandIndigo.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, BrandIndigo.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .testTag("admin_announcement_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Campaign,
                                        contentDescription = "Announcement",
                                        tint = BrandIndigo,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        val headline = listOf(activeBanner.bannerBadge, activeBanner.bannerTitle)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                        Text(
                                            text = headline,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (activeBanner.bannerSubtitle.isNotBlank()) {
                                            Text(
                                                text = activeBanner.bannerSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 2
                                            )
                                        }
                                    }
                                    IconButton(onClick = { dismissAnnouncementBanner = true }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Dismiss banner")
                                    }
                                }
                            }
                        }

                        val activeCampaign = visibleCampaigns.firstOrNull()
                        if (activeCampaign != null) {
                            val isUrgent = activeCampaign.priority.equals("HIGH", true) ||
                                activeCampaign.priority.equals("URGENT", true)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isUrgent) BrandRose.copy(alpha = 0.12f) else BrandIndigo.copy(alpha = 0.09f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isUrgent) BrandRose.copy(alpha = 0.5f) else BrandIndigo.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .testTag("remote_campaign_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Maa See Care broadcast",
                                        tint = if (isUrgent) BrandRose else BrandIndigo,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeCampaign.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = activeCampaign.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Button(
                                            onClick = {
                                                viewModel.dismissCampaign(activeCampaign.id)
                                                when (activeCampaign.deepLinkTab.uppercase()) {
                                                    "RECORDS", "REPORTS" -> selectedTab = 1
                                                    "VOICE", "AI" -> selectedTab = 2
                                                    "CARE", "REMINDERS" -> { selectedTab = 3; moreSubScreen = 1 }
                                                    "SETTINGS" -> { selectedTab = 3; moreSubScreen = 2; moreSection = "SETTINGS" }
                                                    "PRIVACY" -> { selectedTab = 3; moreSubScreen = 2; moreSection = "PRIVACY" }
                                                    "FAMILY" -> { selectedTab = 3; moreSubScreen = 2; moreSection = "FAMILY" }
                                                    "PAYMENT", "MEMBERSHIP" -> {
                                                        viewModel.resetPaymentUiState()
                                                        showMembershipPaymentDialog = true
                                                    }
                                                    else -> selectedTab = 0
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isUrgent) BrandRose else BrandIndigo
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 48.dp).testTag("campaign_cta_btn")
                                        ) {
                                            Text(activeCampaign.ctaLabel, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.dismissCampaign(activeCampaign.id) },
                                        modifier = Modifier.testTag("campaign_dismiss_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Dismiss notification banner"
                                        )
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            if (companionModeActive) {
                                FamilyCompanionDashboardScreen(
                                    lang = lang,
                                    feedState = familyFeedState,
                                    busy = familyBusy,
                                    errorMessage = familyError,
                                    canSwitchToPrimary = userProfile.onboardingCompleted && familyCircleState?.linkedMembership != null,
                                    onRefreshFeed = { viewModel.refreshFamilyFeed() },
                                    onSendCareNote = { kind, message -> viewModel.sendFamilyCareNote(kind, message, lang) },
                                    onJoinDifferentCode = { code, name -> viewModel.joinFamilyCircle(code, name, lang) },
                                    onSwitchToPrimaryMode = { viewModel.setCompanionMode(false) }
                                )
                            } else {
                            val effectiveTab = when {
                                selectedTab == 3 && moreSubScreen == 0 -> 5
                                selectedTab == 3 -> 2 + moreSubScreen
                                else -> selectedTab
                            }
                            when (effectiveTab) {
                                5 -> if (activeJourney == JourneyType.PREGNANT) ImPregnantMoreScreen(
                                    lang = lang,
                                    accountLabel = userProfile.fullName.ifBlank { "Maa See Care" },
                                    pregnancyProfile = currentJourneyProfile,
                                    onOpenCarePlan = { moreSubScreen = 1 },
                                    onOpenReviews = { moreSubScreen = 2; moreSection = "REVIEWS" },
                                    onOpenPrivacy = { moreSubScreen = 2; moreSection = "PRIVACY" },
                                    onOpenSettings = { moreSubScreen = 2; moreSection = "SETTINGS" },
                                    onOpenFamilyCircle = { moreSubScreen = 2; moreSection = "FAMILY" },
                                    onOpenMembership = { moreSubScreen = 2; moreSection = "MEMBERSHIP" },
                                    onOpenSos = { showSosDialog = true }
                                ) else if (activeJourney == JourneyType.IVF_IUI) IvfIuiMoreScreen(
                                    lang = lang,
                                    accountLabel = userProfile.fullName.ifBlank { "Maa See Care" },
                                    pregnancyProfile = currentJourneyProfile,
                                    onOpenCarePlan = { moreSubScreen = 1 },
                                    onOpenReviews = { moreSubScreen = 2; moreSection = "REVIEWS" },
                                    onOpenPrivacy = { moreSubScreen = 2; moreSection = "PRIVACY" },
                                    onOpenSettings = { moreSubScreen = 2; moreSection = "SETTINGS" },
                                    onOpenFamilyCircle = { moreSubScreen = 2; moreSection = "FAMILY" },
                                    onOpenMembership = { moreSubScreen = 2; moreSection = "MEMBERSHIP" },
                                    onOpenSos = { showSosDialog = true },
                                    logs = logs
                                ) else if (activeJourney == JourneyType.CONCEIVE) ConceiveMoreScreen(
                                    lang = lang,
                                    accountLabel = userProfile.fullName.ifBlank { "Maa See Care" },
                                    pregnancyProfile = currentJourneyProfile,
                                    onOpenCarePlan = { moreSubScreen = 1 },
                                    onOpenReviews = { moreSubScreen = 2; moreSection = "REVIEWS" },
                                    onOpenPrivacy = { moreSubScreen = 2; moreSection = "PRIVACY" },
                                    onOpenSettings = { moreSubScreen = 2; moreSection = "SETTINGS" },
                                    onOpenFamilyCircle = { moreSubScreen = 2; moreSection = "FAMILY" },
                                    onOpenMembership = { moreSubScreen = 2; moreSection = "MEMBERSHIP" },
                                    onOpenSos = { showSosDialog = true },
                                    logs = logs,
                                    onOpenCycleFertility = { selectedTab = 0 }
                                ) else if (activeJourney == JourneyType.POSTPARTUM) PostpartumMoreScreen(
                                    lang = lang,
                                    accountLabel = userProfile.fullName.ifBlank { "Maa See Care" },
                                    pregnancyProfile = currentJourneyProfile,
                                    onOpenCarePlan = { moreSubScreen = 1 },
                                    onOpenReviews = { moreSubScreen = 2; moreSection = "REVIEWS" },
                                    onOpenPrivacy = { moreSubScreen = 2; moreSection = "PRIVACY" },
                                    onOpenSettings = { moreSubScreen = 2; moreSection = "SETTINGS" },
                                    onOpenFamilyCircle = { moreSubScreen = 2; moreSection = "FAMILY" },
                                    onOpenMembership = { moreSubScreen = 2; moreSection = "MEMBERSHIP" },
                                    onOpenSos = { showSosDialog = true }
                                ) else MoreHubScreen(
                                    lang = lang,
                                    accountLabel = userProfile.fullName.ifBlank { "Maa See Care" },
                                    journeyLabel = if (lang == AppLang.HI) activeJourney.titleHi else activeJourney.titleEn,
                                    onOpenCarePlan = { moreSubScreen = 1 },
                                    onOpenReviews = { moreSubScreen = 2; moreSection = "REVIEWS" },
                                    onOpenPrivacy = { moreSubScreen = 2; moreSection = "PRIVACY" },
                                    onOpenSettings = { moreSubScreen = 2; moreSection = "SETTINGS" },
                                    onOpenFamilyCircle = { moreSubScreen = 2; moreSection = "FAMILY" },
                                    onOpenMembership = { moreSubScreen = 2; moreSection = "MEMBERSHIP" },
                                    onOpenSos = { showSosDialog = true }
                                )

                                0 -> if (journeyPausedByAdmin || journeyLockedByMembership) {
                                    JourneySectionGateCard(
                                        lang = lang,
                                        activeJourney = activeJourney,
                                        pausedByAdmin = journeyPausedByAdmin,
                                        expired = isMembershipExpired,
                                        onUnlockClick = {
                                            val defaultPlan = PlanCatalogItem.forJourney(remotePlans, activeJourney)
                                            viewModel.setPreselectedPaymentPlanId(defaultPlan.id)
                                            viewModel.resetPaymentUiState()
                                            showMembershipPaymentDialog = true
                                        }
                                    )
                                } else Column(modifier = Modifier.fillMaxSize()) {
                                    // Top Family Care Circle Strip + Latest Quick Care Note
                                    if (featureControls.partnerSharingEnabled && !pregDesign && activeJourney != JourneyType.CONCEIVE && activeJourney != JourneyType.IVF_IUI && activeJourney != JourneyType.POSTPARTUM) {
                                        val circle = familyCircleState
                                        val latestNote = circle?.careNotes?.firstOrNull()
                                        Surface(
                                            onClick = {
                                                viewModel.refreshFamilyCircle()
                                                showFamilyCircleDialog = true
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = BrandRose.copy(alpha = 0.08f),
                                            border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                                .heightIn(min = 48.dp)
                                                .testTag("home_family_circle_strip")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                    Icon(
                                                        imageVector = Icons.Filled.FamilyRestroom,
                                                        contentDescription = "Family Care Circle",
                                                        tint = BrandRose,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Column {
                                                        Text(
                                                            text = when {
                                                                circle != null && circle.seatLimit > 0 -> tr(
                                                                    lang,
                                                                    "Family Circle: ${circle.usedSeats}/${circle.seatLimit} Shared",
                                                                    "फ़ैमिली सर्कल: ${circle.usedSeats}/${circle.seatLimit} शेयर"
                                                                )
                                                                else -> tr(
                                                                    lang,
                                                                    "Share with Husband (₹499) / +2 Family (₹799)",
                                                                    "पति (₹499) व परिवार (₹799) से जोड़ें"
                                                                )
                                                            },
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = BrandRose
                                                        )
                                                        if (latestNote != null) {
                                                            Text(
                                                                text = "${latestNote.fromName}: ${latestNote.message}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = WellnessSage,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                if (circle?.linkedMembership != null) {
                                                    TextButton(
                                                        onClick = { viewModel.setCompanionMode(true) },
                                                        modifier = Modifier.heightIn(min = 48.dp)
                                                    ) {
                                                        Text(tr(lang, "Companion", "साथी मोड"))
                                                    }
                                                } else {
                                                    Text(
                                                        text = tr(lang, "Manage", "खोलें"),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = BrandIndigo
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    when (activeJourney) {
                                                                        JourneyType.PREGNANT -> ImPregnantHomeScreen(
                                        lang = lang,
                                        userProfile = userProfile,
                                        pregnancyProfile = currentJourneyProfile,
                                        reports = reports,
                                        logs = logs,
                                        reminders = reminders,
                                        kickCount = kickCount,
                                        onTapKick = { viewModel.tapKick() },
                                        onResetKick = { viewModel.resetKickCounter() },
                                        onSaveKickSession = { viewModel.saveKickSession(lang) },
                                        onOpenAiVoice = { selectedTab = 2 },
                                        onOpenReports = { selectedTab = 1 },
                                        onOpenCarePlan = { selectedTab = 3; moreSubScreen = 1 },
                                        onAddLog = { log, msg -> viewModel.addLog(log, msg) },
                                        onStatusMessage = { msg -> viewModel.showBanner(msg) }
                                    )

                                    JourneyType.CONCEIVE -> ConceiveHomeScreen(
                                    lang = lang,
                                    fertilityProfile = currentJourneyProfile,
                                    reports = reports,
                                    logs = logs,
                                    onOpenAiVoice = { selectedTab = 2 },
                                    onOpenReports = { selectedTab = 1 },
                                    onAddLog = { log, msg -> viewModel.addLog(log, msg) },
                                    onSaveJourneyProfile = { jp ->
                                        viewModel.saveJourneyDetails(
                                            JourneyType.CONCEIVE,
                                            jp,
                                            tr(lang, "Fertility details updated", "फर्टिलिटी विवरण अपडेट हो गया")
                                        )
                                    },
                                    onConfirmPregnancyTransition = { pregProfile ->
                                        viewModel.transitionJourney(
                                            from = JourneyType.CONCEIVE,
                                            to = JourneyType.PREGNANT,
                                            newProfile = pregProfile,
                                            msg = tr(
                                                lang,
                                                "Congratulations! Pregnancy journey activated (fertility records preserved).",
                                                "बधाई हो! आपकी गर्भावस्था यात्रा शुरू हो गई है (पिछला रिकॉर्ड सुरक्षित है)।"
                                            )
                                        )
                                    },
                                    userProfile = userProfile,
                                    reminders = reminders,
                                    onLaunchReportCameraFromHome = {
                                        viewModel.triggerNavAction(AiNavAction.OPEN_CAMERA_FOR_REPORT)
                                    },
                                    onStatusMessage = { msg -> viewModel.showBanner(msg) },
                                    onDeleteLog = { id, msg -> viewModel.deleteLog(id, msg) },
                                    onToggleGlobalPartnerConsent = { allowed ->
                                        viewModel.updateUserSettings(mapOf("partnerSharingConsent" to allowed))
                                    },
                                    onTransitionToIvf = { ivfProfile ->
                                        viewModel.transitionJourney(
                                            from = JourneyType.CONCEIVE,
                                            to = JourneyType.IVF_IUI,
                                            newProfile = ivfProfile,
                                            msg = tr(
                                                lang,
                                                "Switched to IUI / IVF Care (all Trying to Conceive history preserved).",
                                                "IUI / IVF देखभाल सक्रिय हो गई (पिछला फर्टिलिटी रिकॉर्ड सुरक्षित है)।"
                                            )
                                        )
                                    }
                                )

                                JourneyType.IVF_IUI -> IvfIuiHomeScreen(
                                    lang = lang,
                                    ivfProfile = currentJourneyProfile,
                                    expenses = expenses,
                                    onOpenAiVoice = { selectedTab = 2 },
                                    onOpenReports = { selectedTab = 1 },
                                    onSaveJourneyProfile = { jp ->
                                        viewModel.saveJourneyDetails(
                                            JourneyType.IVF_IUI,
                                            jp,
                                            tr(lang, "Treatment details updated", "उपचार विवरण अपडेट हो गया")
                                        )
                                    },
                                    onAddLog = { log, msg -> viewModel.addLog(log, msg) },
                                    onAddExpense = { exp, msg -> viewModel.addExpense(exp, msg) },
                                    onTransitionJourney = { target, newProf ->
                                        viewModel.transitionJourney(
                                            from = JourneyType.IVF_IUI,
                                            to = target,
                                            newProfile = newProf,
                                            msg = tr(
                                                lang,
                                                "Transitioned to ${target.label(lang)} (treatment history preserved).",
                                                "${target.label(lang)} शुरू हो गई (उपचार इतिहास सुरक्षित है)।"
                                            )
                                        )
                                    },
                                    userProfile = userProfile,
                                    reports = reports,
                                    logs = logs,
                                    reminders = reminders,
                                    onLaunchReportCameraFromHome = {
                                        viewModel.triggerNavAction(AiNavAction.OPEN_CAMERA_FOR_REPORT)
                                    },
                                    onAddReminder = scheduleReminderWithPermission,
                                    onUpsertLog = { docId, log, msg -> viewModel.upsertDailyLog(docId, log, msg) },
                                    onDeleteLog = { id, msg -> viewModel.deleteLog(id, msg) },
                                    onDeleteExpense = { id -> viewModel.deleteExpense(id) },
                                    onToggleGlobalPartnerConsent = { allowed ->
                                        viewModel.updateUserSettings(mapOf("partnerSharingConsent" to allowed))
                                    },
                                    onOpenEmergencySos = { showSosDialog = true },
                                    onStatusMessage = { msg -> viewModel.showBanner(msg) }
                                )

                                JourneyType.POSTPARTUM -> PostpartumHomeScreen(
                                    lang = lang,
                                    postpartumProfile = currentJourneyProfile,
                                    hasPregnancyHistory = hasPregnancyHistory,
                                    logs = logs,
                                    reminders = reminders,
                                    featureControls = featureControls,
                                    cryGuideAllowed = activePlanAccess.cryGuide,
                                    onOpenAiVoice = { selectedTab = 2 },
                                    onOpenPregnancyHistory = { showPregnancyHistoryDialog = true },
                                    onAddLog = { log, msg -> viewModel.addLog(log, msg) },
                                    onSaveJourneyProfile = { jp ->
                                        viewModel.saveJourneyDetails(
                                            JourneyType.POSTPARTUM,
                                            jp,
                                            tr(lang, "Baby & mother profile updated", "माँ और शिशु प्रोफाइल अपडेट")
                                        )
                                    },
                                    onToggleReminder = { id, done -> viewModel.toggleReminder(id, done) },
                                    userProfile = userProfile,
                                    reports = reports,
                                    onOpenReports = { selectedTab = 1 },
                                    onLaunchReportCameraFromHome = {
                                        viewModel.triggerNavAction(AiNavAction.OPEN_CAMERA_FOR_REPORT)
                                    },
                                    onDeleteLog = { id, msg -> viewModel.deleteLog(id, msg) },
                                    onAddReminder = scheduleReminderWithPermission,
                                    onOpenEmergencySos = { showSosDialog = true },
                                    onToggleGlobalPartnerConsent = { allowed ->
                                        viewModel.updateUserSettings(mapOf("partnerSharingConsent" to allowed))
                                    },
                                    onStatusMessage = { msg -> viewModel.showBanner(msg) },
                                    expenses = expenses,
                                    onUpsertLog = { docId, log, msg -> viewModel.upsertDailyLog(docId, log, msg) },
                                    onAddExpense = { exp, msg -> viewModel.addExpense(exp, msg) },
                                    onDeleteExpense = { id -> viewModel.deleteExpense(id) }
                                )
                            }
                                    }
                                }

                            1 -> if (journeyPausedByAdmin || journeyLockedByMembership) {
                                JourneySectionGateCard(
                                    lang = lang,
                                    activeJourney = activeJourney,
                                    pausedByAdmin = journeyPausedByAdmin,
                                    expired = isMembershipExpired,
                                    onUnlockClick = {
                                        val defaultPlan = PlanCatalogItem.forJourney(remotePlans, activeJourney)
                                        viewModel.setPreselectedPaymentPlanId(defaultPlan.id)
                                        viewModel.resetPaymentUiState()
                                        showMembershipPaymentDialog = true
                                    }
                                )
                            } else if (activeJourney == JourneyType.PREGNANT) ImPregnantReportScreen(
                                lang = lang,
                                userProfile = userProfile,
                                currentJourneyProfile = currentJourneyProfile,
                                reports = reports,
                                logs = logs,
                                reminders = reminders,
                                expenses = expenses,
                                accessLogs = accessLogs,
                                ocrUiState = ocrUiState,
                                featureControls = featureControls,
                                planAccess = activePlanAccess,
                                journeyOcrEnabled = activeJourneyCfg.ocrEnabled,
                                onOpenMembershipPayment = {
                                    val defaultPlan = PlanCatalogItem.forJourney(remotePlans, activeJourney)
                                    viewModel.setPreselectedPaymentPlanId(defaultPlan.id)
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                },
                                autoLaunchCameraToken = cameraLaunchTrigger,
                                onAnalyzeReport = { bmps, txt, src, silentSave ->
                                    viewModel.analyzeAndSaveReport(activeJourney, bmps, txt, src, lang, silentSave = silentSave)
                                },
                                onAskAiAboutReport = { report ->
                                    selectedTab = 2
                                    viewModel.askAboutReport(
                                        report = report,
                                        journey = activeJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage
                                    )
                                },
                                onAddExpense = { exp, msg -> viewModel.addExpense(exp, msg) },
                                onDeleteReport = { id, msg -> viewModel.deleteReport(id, msg) },
                                onDeleteLog = { id, msg -> viewModel.deleteLog(id, msg) },
                                onDeleteExpense = { id -> viewModel.deleteExpense(id) },
                                onResetOcr = { viewModel.resetOcrState() },
                                onStatusMessage = { viewModel.showBanner(it) }
                            ) else if (activeJourney == JourneyType.CONCEIVE) ConceiveReportScreen(
                                lang = lang,
                                userProfile = userProfile,
                                currentJourneyProfile = currentJourneyProfile,
                                reports = reports,
                                logs = logs,
                                reminders = reminders,
                                expenses = expenses,
                                accessLogs = accessLogs,
                                ocrUiState = ocrUiState,
                                featureControls = featureControls,
                                planAccess = activePlanAccess,
                                journeyOcrEnabled = activeJourneyCfg.ocrEnabled,
                                onOpenMembershipPayment = {
                                    val defaultPlan = PlanCatalogItem.forJourney(remotePlans, activeJourney)
                                    viewModel.setPreselectedPaymentPlanId(defaultPlan.id)
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                },
                                autoLaunchCameraToken = cameraLaunchTrigger,
                                onAnalyzeReport = { bmps, txt, src, silentSave ->
                                    viewModel.analyzeAndSaveReport(activeJourney, bmps, txt, src, lang, silentSave = silentSave)
                                },
                                onAskAiAboutReport = { report ->
                                    selectedTab = 2
                                    viewModel.askAboutReport(
                                        report = report,
                                        journey = activeJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage
                                    )
                                },
                                onAddExpense = { exp, msg -> viewModel.addExpense(exp, msg) },
                                onDeleteReport = { id, msg -> viewModel.deleteReport(id, msg) },
                                onDeleteLog = { id, msg -> viewModel.deleteLog(id, msg) },
                                onDeleteExpense = { id -> viewModel.deleteExpense(id) },
                                onResetOcr = { viewModel.resetOcrState() },
                                onStatusMessage = { viewModel.showBanner(it) }
                            ) else if (activeJourney == JourneyType.IVF_IUI) IvfIuiReportScreen(
                                lang = lang,
                                userProfile = userProfile,
                                currentJourneyProfile = currentJourneyProfile,
                                reports = reports,
                                logs = logs,
                                reminders = reminders,
                                expenses = expenses,
                                accessLogs = accessLogs,
                                ocrUiState = ocrUiState,
                                featureControls = featureControls,
                                planAccess = activePlanAccess,
                                journeyOcrEnabled = activeJourneyCfg.ocrEnabled,
                                onOpenMembershipPayment = {
                                    val defaultPlan = PlanCatalogItem.forJourney(remotePlans, activeJourney)
                                    viewModel.setPreselectedPaymentPlanId(defaultPlan.id)
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                },
                                autoLaunchCameraToken = cameraLaunchTrigger,
                                onAnalyzeReport = { bmps, txt, src, silentSave ->
                                    viewModel.analyzeAndSaveReport(activeJourney, bmps, txt, src, lang, silentSave = silentSave)
                                },
                                onAskAiAboutReport = { report ->
                                    selectedTab = 2
                                    viewModel.askAboutReport(
                                        report = report,
                                        journey = activeJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage
                                    )
                                },
                                onAddExpense = { exp, msg -> viewModel.addExpense(exp, msg) },
                                onDeleteReport = { id, msg -> viewModel.deleteReport(id, msg) },
                                onDeleteLog = { id, msg -> viewModel.deleteLog(id, msg) },
                                onDeleteExpense = { id -> viewModel.deleteExpense(id) },
                                onResetOcr = { viewModel.resetOcrState() },
                                onStatusMessage = { viewModel.showBanner(it) }
                            ) else if (activeJourney == JourneyType.POSTPARTUM) PostpartumReportScreen(
                                lang = lang,
                                userProfile = userProfile,
                                currentJourneyProfile = currentJourneyProfile,
                                reports = reports,
                                logs = logs,
                                reminders = reminders,
                                expenses = expenses,
                                accessLogs = accessLogs,
                                ocrUiState = ocrUiState,
                                featureControls = featureControls,
                                planAccess = activePlanAccess,
                                journeyOcrEnabled = activeJourneyCfg.ocrEnabled,
                                onOpenMembershipPayment = {
                                    val defaultPlan = PlanCatalogItem.forJourney(remotePlans, activeJourney)
                                    viewModel.setPreselectedPaymentPlanId(defaultPlan.id)
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                },
                                autoLaunchCameraToken = cameraLaunchTrigger,
                                onAnalyzeReport = { bmps, txt, src, silentSave ->
                                    viewModel.analyzeAndSaveReport(activeJourney, bmps, txt, src, lang, silentSave = silentSave)
                                },
                                onAskAiAboutReport = { report ->
                                    selectedTab = 2
                                    viewModel.askAboutReport(
                                        report = report,
                                        journey = activeJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage
                                    )
                                },
                                onAddExpense = { exp, msg -> viewModel.addExpense(exp, msg) },
                                onDeleteReport = { id, msg -> viewModel.deleteReport(id, msg) },
                                onDeleteLog = { id, msg -> viewModel.deleteLog(id, msg) },
                                onDeleteExpense = { id -> viewModel.deleteExpense(id) },
                                onResetOcr = { viewModel.resetOcrState() },
                                onStatusMessage = { viewModel.showBanner(it) }
                            ) else RecordsAndOcrScreen(
                                lang = lang,
                                userProfile = userProfile,
                                activeJourney = activeJourney,
                                currentJourneyProfile = currentJourneyProfile,
                                journeyProfiles = journeyProfiles,
                                reports = reports,
                                logs = logs,
                                reminders = reminders,
                                expenses = expenses,
                                accessLogs = accessLogs,
                                ocrUiState = ocrUiState,
                                featureControls = featureControls,
                                planAccess = activePlanAccess,
                                journeyOcrEnabled = activeJourneyCfg.ocrEnabled,
                                onOpenMembershipPayment = {
                                    val defaultPlan = PlanCatalogItem.forJourney(remotePlans, activeJourney)
                                    viewModel.setPreselectedPaymentPlanId(defaultPlan.id)
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                },
                                autoLaunchCameraToken = cameraLaunchTrigger,
                                reportTranslations = reportTranslations,
                                translatingReportKey = translatingReportKey,
                                onTranslateReport = { report, targetLang ->
                                    viewModel.explainReportInLanguage(report, targetLang)
                                },
                                onAnalyzeReport = { bmps, txt, src, silentSave ->
                                    viewModel.analyzeAndSaveReport(activeJourney, bmps, txt, src, lang, silentSave = silentSave)
                                },
                                onAskAiAboutReport = { report ->
                                    selectedTab = 2
                                    viewModel.askAboutReport(
                                        report = report,
                                        journey = activeJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage
                                    )
                                },
                                onAddExpense = { exp, msg -> viewModel.addExpense(exp, msg) },
                                onDeleteReport = { id, msg -> viewModel.deleteReport(id, msg) },
                                onDeleteLog = { id, msg -> viewModel.deleteLog(id, msg) },
                                onDeleteExpense = { id -> viewModel.deleteExpense(id) },
                                onResetOcr = { viewModel.resetOcrState() },
                                onStatusMessage = { viewModel.showBanner(it) }
                            )

                            2 -> if (activeJourney == JourneyType.PREGNANT) ImPregnantAiCareScreen(
                                lang = lang,
                                userProfile = userProfile,
                                activeJourney = activeJourney,
                                pregnancyProfile = currentJourneyProfile,
                                chatMessagesByJourney = chatMessagesByJourney,
                                aiUiState = aiUiState,
                                featureControls = featureControls,
                                governanceConfig = governanceConfig,
                                healthSummaries = healthSummaries,
                                generatingSummary = generatingSummary,
                                remainingDailyTurns = remainingAiTurns,
                                isMembershipExpired = isMembershipExpired,
                                planAccess = activePlanAccess,
                                onSendMessage = { targetJourney, text, onReply, onBabyReply ->
                                    viewModel.sendAiMessage(
                                        journey = targetJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage,
                                        userText = text,
                                        onReplyReady = onReply,
                                        onBabyPitchReply = onBabyReply
                                    )
                                },
                                onGenerateSummary = { targetJourney, periodType ->
                                    val targetProfile = journeyProfiles.firstOrNull {
                                        it.journeyType == targetJourney.code && it.status == "ACTIVE"
                                    } ?: journeyProfiles.firstOrNull { it.journeyType == targetJourney.code }
                                    coordinator.generateHealthSummary(
                                        journey = targetJourney,
                                        periodType = periodType,
                                        journeyProfile = targetProfile,
                                        logs = logs,
                                        reports = reports,
                                        reminders = reminders,
                                        lang = lang
                                    )
                                },
                                onOpenMembershipPayment = {
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                }
                            ) else if (activeJourney == JourneyType.CONCEIVE) ConceiveAiCareScreen(
                                lang = lang,
                                userProfile = userProfile,
                                activeJourney = activeJourney,
                                pregnancyProfile = currentJourneyProfile,
                                chatMessagesByJourney = chatMessagesByJourney,
                                aiUiState = aiUiState,
                                featureControls = featureControls,
                                governanceConfig = governanceConfig,
                                healthSummaries = healthSummaries,
                                generatingSummary = generatingSummary,
                                remainingDailyTurns = remainingAiTurns,
                                isMembershipExpired = isMembershipExpired,
                                planAccess = activePlanAccess,
                                onSendMessage = { targetJourney, text, onReply, onBabyReply ->
                                    viewModel.sendAiMessage(
                                        journey = targetJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage,
                                        userText = text,
                                        onReplyReady = onReply,
                                        onBabyPitchReply = onBabyReply
                                    )
                                },
                                onGenerateSummary = { targetJourney, periodType ->
                                    val targetProfile = journeyProfiles.firstOrNull {
                                        it.journeyType == targetJourney.code && it.status == "ACTIVE"
                                    } ?: journeyProfiles.firstOrNull { it.journeyType == targetJourney.code }
                                    coordinator.generateHealthSummary(
                                        journey = targetJourney,
                                        periodType = periodType,
                                        journeyProfile = targetProfile,
                                        logs = logs,
                                        reports = reports,
                                        reminders = reminders,
                                        lang = lang
                                    )
                                },
                                onOpenMembershipPayment = {
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                },
                                logs = logs
                            ) else if (activeJourney == JourneyType.IVF_IUI) IvfIuiAiCareScreen(
                                lang = lang,
                                userProfile = userProfile,
                                activeJourney = activeJourney,
                                pregnancyProfile = currentJourneyProfile,
                                chatMessagesByJourney = chatMessagesByJourney,
                                aiUiState = aiUiState,
                                featureControls = featureControls,
                                governanceConfig = governanceConfig,
                                healthSummaries = healthSummaries,
                                generatingSummary = generatingSummary,
                                remainingDailyTurns = remainingAiTurns,
                                isMembershipExpired = isMembershipExpired,
                                planAccess = activePlanAccess,
                                onSendMessage = { targetJourney, text, onReply, onBabyReply ->
                                    viewModel.sendAiMessage(
                                        journey = targetJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage,
                                        userText = text,
                                        onReplyReady = onReply,
                                        onBabyPitchReply = onBabyReply
                                    )
                                },
                                onGenerateSummary = { targetJourney, periodType ->
                                    val targetProfile = journeyProfiles.firstOrNull {
                                        it.journeyType == targetJourney.code && it.status == "ACTIVE"
                                    } ?: journeyProfiles.firstOrNull { it.journeyType == targetJourney.code }
                                    coordinator.generateHealthSummary(
                                        journey = targetJourney,
                                        periodType = periodType,
                                        journeyProfile = targetProfile,
                                        logs = logs,
                                        reports = reports,
                                        reminders = reminders,
                                        lang = lang
                                    )
                                },
                                onOpenMembershipPayment = {
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                },
                                logs = logs
                            ) else if (activeJourney == JourneyType.POSTPARTUM) PostpartumAiCareScreen(
                                lang = lang,
                                userProfile = userProfile,
                                activeJourney = activeJourney,
                                pregnancyProfile = currentJourneyProfile,
                                chatMessagesByJourney = chatMessagesByJourney,
                                aiUiState = aiUiState,
                                featureControls = featureControls,
                                governanceConfig = governanceConfig,
                                healthSummaries = healthSummaries,
                                generatingSummary = generatingSummary,
                                remainingDailyTurns = remainingAiTurns,
                                isMembershipExpired = isMembershipExpired,
                                planAccess = activePlanAccess,
                                onSendMessage = { targetJourney, text, onReply, onBabyReply ->
                                    viewModel.sendAiMessage(
                                        journey = targetJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage,
                                        userText = text,
                                        onReplyReady = onReply,
                                        onBabyPitchReply = onBabyReply
                                    )
                                },
                                onGenerateSummary = { targetJourney, periodType ->
                                    val targetProfile = journeyProfiles.firstOrNull {
                                        it.journeyType == targetJourney.code && it.status == "ACTIVE"
                                    } ?: journeyProfiles.firstOrNull { it.journeyType == targetJourney.code }
                                    coordinator.generateHealthSummary(
                                        journey = targetJourney,
                                        periodType = periodType,
                                        journeyProfile = targetProfile,
                                        logs = logs,
                                        reports = reports,
                                        reminders = reminders,
                                        lang = lang
                                    )
                                },
                                onOpenMembershipPayment = {
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                }
                            ) else AiVoiceAssistantScreen(
                                lang = lang,
                                userProfile = userProfile,
                                activeJourney = activeJourney,
                                chatMessagesByJourney = chatMessagesByJourney,
                                aiUiState = aiUiState,
                                featureControls = featureControls,
                                governanceConfig = governanceConfig,
                                memories = memories,
                                healthSummaries = healthSummaries,
                                persistedConversations = persistedConversations,
                                emergencyAlert = emergencyAlert,
                                pendingRecordActions = pendingRecordActions,
                                isOffline = isOffline,
                                generatingSummary = generatingSummary,
                                onStartDailyCheckIn = { targetJourney, speakCb ->
                                    viewModel.startDailyVoiceCheckIn(
                                        journey = targetJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage,
                                        babyNickname = userProfile.babyNickname,
                                        onSpeak = speakCb
                                    )
                                },
                                onSendMessage = { targetJourney, text, onReply, onBabyReply ->
                                    viewModel.sendAiMessage(
                                        journey = targetJourney,
                                        lang = lang,
                                        voiceLangCode = userProfile.voiceLanguage,
                                        userText = text,
                                        onReplyReady = onReply,
                                        onBabyPitchReply = onBabyReply
                                    )
                                },
                                onOpenReportCamera = {
                                    viewModel.triggerNavAction(AiNavAction.OPEN_CAMERA_FOR_REPORT)
                                },
                                onSaveConversationToRecord = { targetJourney ->
                                    viewModel.saveConversationToRecord(targetJourney, lang)
                                },
                                onDismissEmergencyAlert = { coordinator.dismissEmergencyAlert() },
                                onOpenEmergencySos = { showSosDialog = true },
                                onConfirmPendingAction = { action ->
                                    coordinator.confirmPendingRecordAction(action, lang)
                                },
                                onDiscardPendingAction = { actionId ->
                                    coordinator.discardPendingRecordAction(actionId)
                                },
                                onGenerateSummary = { targetJourney, periodType ->
                                    val targetProfile = journeyProfiles.firstOrNull {
                                        it.journeyType == targetJourney.code && it.status == "ACTIVE"
                                    } ?: journeyProfiles.firstOrNull { it.journeyType == targetJourney.code }
                                    coordinator.generateHealthSummary(
                                        journey = targetJourney,
                                        periodType = periodType,
                                        journeyProfile = targetProfile,
                                        logs = logs,
                                        reports = reports,
                                        reminders = reminders,
                                        lang = lang
                                    )
                                },
                                onSaveManualMemory = { targetJourney, k, v, tag ->
                                    coordinator.saveManualConsentedMemory(
                                        journey = targetJourney,
                                        factKey = k,
                                        factValue = v,
                                        topicTag = tag,
                                        lang = lang,
                                        consentGranted = userProfile.aiVoiceConsent
                                    )
                                },
                                onDeleteMemory = { memoryId ->
                                    coordinator.deleteMemoryItem(memoryId, lang)
                                },
                                onToggleMemoryConsent = { allowed ->
                                    viewModel.updateUserSettings(
                                        mapOf("aiVoiceConsent" to allowed),
                                        tr(
                                            lang,
                                            if (allowed) "AI long-term memory consent enabled" else "AI long-term memory consent disabled",
                                            if (allowed) "AI लॉन्ग-टर्म मेमोरी सहमति चालू हो गई" else "AI लॉन्ग-टर्म मेमोरी सहमति बंद हो गई"
                                        )
                                    )
                                },
                                onDeleteAllPrivacyData = {
                                    coordinator.deleteAllPrivacyData(lang) {
                                        viewModel.clearAllJourneyChats()
                                    }
                                },
                                onOpenMembershipPayment = {
                                    viewModel.resetPaymentUiState()
                                    showMembershipPaymentDialog = true
                                },
                                planAccess = activePlanAccess,
                                remainingDailyTurns = remainingAiTurns,
                                isMembershipExpired = isMembershipExpired,
                                freeTrialConfig = remoteFreeTrialConfig,
                                trialCountdownState = trialCountdownState,
                                lastTrialVoiceMarker = lastTrialVoiceMarker,
                                onTrialReminderSpoken = { daysLeft ->
                                    viewModel.markTrialReminderSpoken(daysLeft)
                                },
                                onAppendTrialReminder = { j, msg ->
                                    viewModel.appendBabyTrialReminderMessage(j, msg)
                                },
                                onAskPapaOnWhatsApp = {
                                    val defaultPlan = remotePlans.firstOrNull { it.id == "COUPLE_SHARE_PLAN" && it.active }
                                        ?: PlanCatalogItem.forJourney(remotePlans, activeJourney)
                                    viewModel.sharePaymentRequestToPapaOnWhatsApp(
                                        context = context,
                                        plan = defaultPlan,
                                        couponCode = preselectedVoucherCode.orEmpty(),
                                        lang = lang
                                    )
                                },
                                onSaveVoicePreferences = { fields, msg ->
                                    viewModel.updateUserSettings(fields, msg)
                                }
                            )

                            3 -> if (journeyPausedByAdmin || journeyLockedByMembership) {
                                JourneySectionGateCard(
                                    lang = lang,
                                    activeJourney = activeJourney,
                                    pausedByAdmin = journeyPausedByAdmin,
                                    expired = isMembershipExpired,
                                    onUnlockClick = {
                                        val defaultPlan = PlanCatalogItem.forJourney(remotePlans, activeJourney)
                                        viewModel.setPreselectedPaymentPlanId(defaultPlan.id)
                                        viewModel.resetPaymentUiState()
                                        showMembershipPaymentDialog = true
                                    }
                                )
                            } else RemindersScreen(
                                lang = lang,
                                activeJourney = activeJourney,
                                reminders = reminders,
                                featureControls = featureControls,
                                remindersAllowedByPlan = activePlanAccess.reminders,
                                onAddReminder = scheduleReminderWithPermission,
                                onToggleComplete = { id, done -> viewModel.toggleReminder(id, done) },
                                onToggleDoctorConfirmed = { id, conf -> viewModel.toggleDoctorConfirmed(id, conf) },
                                onDeleteReminder = { id -> viewModel.deleteReminder(id) }
                            )

                            4 -> if (showAdminAiDashboard && adminStaffSession != null) {
                                AdminAiDashboardScreen(
                                    lang = lang,
                                    userProfile = userProfile,
                                    governanceConfig = governanceConfig,
                                    paymentConfig = paymentConfig,
                                    backendHealth = backendHealth,
                                    checkingBackendHealth = checkingBackendHealth,
                                    onSaveGovernanceConfig = { cfg ->
                                        coordinator.updateGovernanceConfig(cfg, lang)
                                    },
                                    onUpdateMembershipTier = { tier ->
                                        viewModel.updateUserSettings(
                                            mapOf("membershipTier" to tier),
                                            tr(lang, "Membership tier updated to $tier", "सदस्यता स्तर $tier अपडेट किया गया")
                                        )
                                        viewModel.logAccess("ADMIN", "Updated membership tier to $tier", "MEMBERSHIP")
                                    },
                                    onUpdateSectionUnlocks = { tier, unlockedCsv, planId ->
                                        viewModel.updateUserSettings(
                                            mapOf(
                                                "membershipTier" to tier,
                                                "unlockedJourneys" to unlockedCsv,
                                                "activePlanId" to planId,
                                                "planActivatedAt" to if (tier == "ACTIVE") DateUtilsCompat.todayIso() else ""
                                            ),
                                            tr(
                                                lang,
                                                "Membership updated: $tier (${unlockedCsv.ifBlank { "None" }})",
                                                "सदस्यता अपडेट: $tier (${unlockedCsv.ifBlank { "कोई नहीं" }})"
                                            )
                                        )
                                        viewModel.logAccess("ADMIN", "Updated section unlocks: $tier [$unlockedCsv]", "MEMBERSHIP")
                                    },
                                    onSavePaymentConfig = { payCfg ->
                                        viewModel.savePaymentConfig(payCfg, lang)
                                    },
                                    onCheckPaymentBackendHealth = { workerUrl ->
                                        viewModel.refreshCloudflarePaymentHealth(workerUrl)
                                    },
                                    onSyncFromWebAdmin = { workerUrl ->
                                        viewModel.syncFromWebAdmin(notifyUser = true, workerUrlOverride = workerUrl)
                                    },
                                    adminStaffSession = adminStaffSession,
                                    onPushConfigToServer = { viewModel.pushAdminControlsToServer(lang) },
                                    onResetAnalytics = {
                                        coordinator.resetAnalytics(lang)
                                    },
                                    onBack = { showAdminAiDashboard = false }
                                )
                            } else {
                                SettingsScreen(
                                    lang = lang,
                                    userProfile = userProfile,
                                    activeJourney = activeJourney,
                                    currentJourneyProfile = currentJourneyProfile,
                                    reports = reports,
                                    logs = logs,
                                    reminders = reminders,
                                    expenses = expenses,
                                    accessLogs = accessLogs,
                                    featureControls = featureControls,
                                    paymentConfig = paymentConfig,
                                    remoteSecurityStatus = remoteSecurityStatus,
                                    remoteApkStatus = remoteApkStatus,
                                    onLangChange = { viewModel.setLanguage(it) },
                                    onUpdateUserFields = { fields, msg -> viewModel.updateUserSettings(fields, msg) },
                                    onUpdateJourneyProfile = { jt, jp, msg -> viewModel.saveJourneyDetails(jt, jp, msg) },
                                    onSwitchJourney = { target ->
                                        val base = journeyProfiles.firstOrNull { it.journeyType == target.code }
                                            ?: JourneyProfile(journeyType = target.code)
                                        viewModel.transitionJourney(
                                            from = activeJourney,
                                            to = target,
                                            newProfile = base,
                                            msg = tr(
                                                lang,
                                                "Switched to ${target.label(lang)} (all prior data preserved).",
                                                "${target.label(lang)} सक्रिय हो गई (पुराना डेटा सुरक्षित है)।"
                                            )
                                        )
                                        selectedTab = 0
                                    },
                                    onUpdateFeatureControls = { viewModel.updateFeatureControls(it) },
                                    onLogAccess = { role, action, scopeStr -> viewModel.logAccess(role, action, scopeStr) },
                                    onOpenAdminAiDashboard = {
                                        if (adminStaffSession != null) {
                                            showAdminAiDashboard = true
                                        } else {
                                            viewModel.clearAdminLoginError()
                                            showAdminAuthDialog = true
                                        }
                                    },
                                    onOpenMembershipPayment = {
                                        viewModel.setPreselectedPaymentPlanId(null)
                                        viewModel.resetPaymentUiState()
                                        viewModel.refreshReferEarnStatus()
                                        showMembershipPaymentDialog = true
                                    },
                                    referEarnStatus = referEarnState,
                                    referEarnBusy = referEarnBusy,
                                    onRefreshReferEarn = { viewModel.refreshReferEarnStatus() },
                                    celebrationMemories = celebrationMemories,
                                    onReplayCelebration = { ev -> viewModel.replayCelebration(ev) },
                                    familyCircleSummary = familyCircleState?.let { c ->
                                        tr(
                                            lang,
                                            "Active Seats: ${c.usedSeats}/${c.seatLimit} • Plan: ${c.activePlanTitle.ifBlank { "Free" }}",
                                            "सीट उपयोग: ${c.usedSeats}/${c.seatLimit} • प्लान: ${c.activePlanTitle.ifBlank { "फ्री" }}"
                                        )
                                    }.orEmpty(),
                                    onOpenFamilyCircle = {
                                        viewModel.refreshFamilyCircle()
                                        showFamilyCircleDialog = true
                                    },
                                    onJoinFamilyWithCode = { code, name ->
                                        viewModel.joinFamilyCircle(code, name, lang)
                                    },
                                    onDeleteAllPrivacyData = {
                                        coordinator.deleteAllPrivacyData(lang) {
                                            viewModel.clearAllJourneyChats()
                                        }
                                    },
                                    onExportPortableJson = {
                                        viewModel.exportPortableDpdpJson(context, lang)
                                    },
                                    isDeletingAccount = isDeletingAccount,
                                    onDeleteEntireAccount = { credManager ->
                                        viewModel.deleteAccountAndAllData(credManager, lang)
                                    },
                                    planAccess = activePlanAccess,
                                    plans = remotePlans,
                                    nowMs = clockTickMs,
                                    adminStaffSignedIn = adminStaffSession != null,
                                    adminStaffRoleLabel = adminStaffSession?.let { "${it.fullName} (${it.role})" }.orEmpty(),
                                    onSignOutAdminStaff = {
                                        showAdminAiDashboard = false
                                        viewModel.clearAdminStaffSession()
                                        viewModel.showBanner(tr(lang, "Staff access locked.", "स्टाफ एक्सेस लॉक कर दिया गया।"))
                                    },
                                    onStatusMessage = { viewModel.showBanner(it) },
                                    section = moreSection
                                )
                            }
                        }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSosDialog) {
        EmergencySosDialog(
            lang = lang,
            userProfile = userProfile,
            journeyProfile = currentJourneyProfile,
            onDismiss = { showSosDialog = false }
        )
    }

    if (showFamilyCircleDialog) {
        FamilyCircleSheetDialog(
            lang = lang,
            userProfile = userProfile,
            circleState = familyCircleState,
            inviteOutcome = familyInviteOutcome,
            busy = familyBusy,
            onInviteMember = { name, rel, email, phone, perms ->
                viewModel.inviteFamilyMember(name, rel, email, phone, perms, lang)
            },
            onMemberAction = { act, memberId, code, perms ->
                viewModel.performFamilyMemberAction(act, memberId, code, perms, lang)
            },
            onJoinWithCode = { code, name ->
                viewModel.joinFamilyCircle(code, name, lang)
                showFamilyCircleDialog = false
            },
            onOpenCompanionMode = {
                viewModel.setCompanionMode(true)
            },
            onSendOwnerReplyNote = { msg ->
                viewModel.sendFamilyCareNote("ENCOURAGEMENT", msg, lang)
            },
            onUpgradeToPlan = { planId ->
                viewModel.setPreselectedPaymentPlanId(planId)
                viewModel.resetPaymentUiState()
                showMembershipPaymentDialog = true
            },
            onRefresh = { viewModel.refreshFamilyCircle() },
            onClearInviteOutcome = { viewModel.clearFamilyInviteOutcome() },
            onShowMessage = { viewModel.showBanner(it) },
            onDismiss = { showFamilyCircleDialog = false }
        )
    }

    if (showMembershipPaymentDialog) {
        MembershipPaymentDialog(
            lang = lang,
            currentTier = userProfile.membershipTier,
            unlockedJourneys = userProfile.unlockedJourneys,
            activePlanId = userProfile.activePlanId,
            expiryDateTimeLabel = userProfile.formattedExpiryDateTime(remotePlans),
            remainingPlanDays = userProfile.remainingPlanDays(remotePlans, clockTickMs),
            defaultPlan = com.example.data.model.MembershipPlan.forJourney(activeJourney),
            preselectedPlanId = preselectedPaymentPlanId,
            preselectedVoucherCode = preselectedVoucherCode,
            plans = remotePlans,
            paymentConfig = paymentConfig,
            paymentUiState = paymentUiState,
            backendHealth = backendHealth,
            voucherValidation = voucherValidation,
            validatingVoucher = validatingVoucher,
            redeemedVoucherCodes = redeemedVoucherCodes,
            savedReferralCode = userProfile.referralCode,
            referralValidation = referralValidation,
            validatingReferral = validatingReferral,
            referEarnStatus = referEarnState,
            onApplyVoucher = { plan, code ->
                viewModel.applyVoucherCode(plan, code, lang)
            },
            onApplyVoucherPlan = { planItem, code ->
                viewModel.applyVoucherCode(planItem, code, lang)
            },
            onClearVoucher = {
                viewModel.clearAppliedVoucher()
            },
            onApplyReferral = { plan, code ->
                viewModel.applyReferralCode(plan, code, lang)
            },
            onApplyReferralPlan = { planItem, code ->
                viewModel.applyReferralCode(planItem, code, lang)
            },
            onClearReferral = {
                viewModel.clearAppliedReferral()
            },
            onStartPayment = { gateway, plan, voucherCode, referralCode ->
                viewModel.initiateMembershipPayment(
                    context = context,
                    gateway = gateway,
                    plan = plan,
                    userProfile = userProfile,
                    lang = lang,
                    voucherCode = voucherCode,
                    referralCode = referralCode
                )
            },
            onStartPaymentPlan = { gateway, planItem, voucherCode, referralCode ->
                viewModel.initiateMembershipPayment(
                    context = context,
                    gateway = gateway,
                    plan = planItem,
                    userProfile = userProfile,
                    lang = lang,
                    voucherCode = voucherCode,
                    referralCode = referralCode
                )
            },
            onStartPaymentPlanWithWallet = { gateway, planItem, voucherCode, referralCode, useWallet, useFreePlanCredit ->
                viewModel.initiateMembershipPayment(
                    context = context,
                    gateway = gateway,
                    plan = planItem,
                    userProfile = userProfile,
                    lang = lang,
                    voucherCode = voucherCode,
                    referralCode = referralCode,
                    useWallet = useWallet,
                    useFreePlanCredit = useFreePlanCredit
                )
            },
            onReopenCheckout = { session ->
                viewModel.reopenPaymentSession(context, session, lang)
            },
            onVerifyPayment = { utr ->
                viewModel.verifyMembershipPayment(utr, lang)
            },
            onResetPaymentState = {
                viewModel.resetPaymentUiState()
            },
            onShareToPapa = { planItem, couponCode ->
                viewModel.sharePaymentRequestToPapaOnWhatsApp(
                    context = context,
                    plan = planItem,
                    couponCode = couponCode,
                    lang = lang
                )
            },
            onDismiss = {
                viewModel.setPreselectedPaymentPlanId(null)
                viewModel.setPreselectedVoucherCode(null)
                showMembershipPaymentDialog = false
            }
        )
    }

    if (showPregnancyHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showPregnancyHistoryDialog = false },
            title = { Text(tr(lang, "Preserved Pregnancy History", "सुरक्षित गर्भावस्था इतिहास")) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    if (archivedPregnancy != null) {
                        Text(
                            "LMP: ${DateUtilsCompat.formatDisplay(archivedPregnancy.lmpDate)} • EDD: ${DateUtilsCompat.formatDisplay(archivedPregnancy.eddDate)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (archivedPregnancy.doctorName.isNotBlank()) {
                            Text("Doctor: ${archivedPregnancy.doctorName} (${archivedPregnancy.hospitalName})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(tr(lang, "Pregnancy Reports (${pregReports.size})", "गर्भावस्था रिपोर्ट्स (${pregReports.size})"), style = MaterialTheme.typography.labelLarge)
                    pregReports.take(5).forEach { r ->
                        Text("• ${DateUtilsCompat.formatDisplay(r.reportDate)}: ${r.title}", style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(tr(lang, "Pregnancy Logs & Check-ins (${pregLogs.size})", "लॉग और AI चेक-इन (${pregLogs.size})"), style = MaterialTheme.typography.labelLarge)
                    pregLogs.take(5).forEach { l ->
                        Text("• ${DateUtilsCompat.formatDisplay(l.dateStr)}: ${l.title} ${l.metricValue}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPregnancyHistoryDialog = false }) {
                    Text(tr(lang, "Close", "बंद करें"))
                }
            }
        )
    }

    val requiresForceUpdate = remoteApkStatus?.let { st ->
        BuildConfig.VERSION_CODE < st.minSupportedVersionCode ||
            (st.accessMode.equals("FORCE_UPDATE", ignoreCase = true) && BuildConfig.VERSION_CODE < st.latestVersionCode) ||
            (st.accessMode.equals("FORCE_UPDATE", ignoreCase = true) && st.apkDownloadUrl.isNotBlank() && BuildConfig.VERSION_CODE <= st.latestVersionCode && st.minSupportedVersionCode > BuildConfig.VERSION_CODE)
    } == true

    if (requiresForceUpdate && !showAdminAiDashboard) {
        val statusObj = remoteApkStatus!!
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(tr(lang, "Update Required (v${statusObj.latestVersionName})", "नया अपडेट आवश्यक है (v${statusObj.latestVersionName})"))
            },
            text = {
                Text(
                    statusObj.maintenanceMessage.ifBlank {
                        tr(
                            lang,
                            "A newer mandatory Maa See Care version (v${statusObj.latestVersionName}) is required to continue safely.",
                            "सुरक्षित उपयोग जारी रखने के लिए नया Maa See Care अपडेट (v${statusObj.latestVersionName}) डाउनलोड करें।"
                        )
                    }
                )
            },
            confirmButton = {
                if (statusObj.apkDownloadUrl.startsWith("https://", ignoreCase = true)) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(statusObj.apkDownloadUrl)))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandRose)
                    ) {
                        Text(tr(lang, "Update APK Now", "अभी अपडेट करें"))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.syncFromWebAdmin(notifyUser = true) }) {
                    Text(tr(lang, "Retry Sync", "पुनः जांचें"))
                }
            }
        )
    }

    val activeMaintenance = remoteApkStatus?.takeIf {
        it.accessMode.equals("MAINTENANCE_LOCK", ignoreCase = true)
    }
    if (activeMaintenance != null && !requiresForceUpdate && !showAdminAiDashboard) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    activeMaintenance.maintenanceTitle.ifBlank {
                        tr(lang, "Scheduled Maintenance", "ऐप मेंटेनेंस मोड में है")
                    }
                )
            },
            text = {
                Text(
                    activeMaintenance.maintenanceMessage.ifBlank {
                        tr(
                            lang,
                            "Maa See Care is temporarily paused by Admin for maintenance. Please retry shortly.",
                            "Maa See Care अभी एडमिन द्वारा मेंटेनेंस के लिए अस्थायी रूप से बंद है। कृपया थोड़ी देर बाद पुनः प्रयास करें।"
                        )
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.syncFromWebAdmin(notifyUser = true) }) {
                    Text(tr(lang, "Retry Sync", "पुनः जांचें"))
                }
            }
        )
    }

    if (showAdminAuthDialog) {
        AdminStaffAuthDialog(
            lang = lang,
            busy = adminLoginBusy,
            errorMessage = adminLoginError,
            onDismiss = { showAdminAuthDialog = false },
            onSubmit = { staffEmail, staffPass ->
                viewModel.authenticateAdminStaff(staffEmail, staffPass, lang) {
                    showAdminAuthDialog = false
                    showAdminAiDashboard = true
                }
            }
        )
    }

    val correctionSuggestion = pendingJourneyCorrection
    if (correctionSuggestion != null && activeMaintenance == null && !requiresForceUpdate) {
        JourneyCorrectionDialog(
            lang = lang,
            suggestion = correctionSuggestion,
            onAcceptSwitch = { suggestion ->
                viewModel.acceptJourneyCorrection(suggestion, lang)
                selectedTab = 0
            },
            onKeepCurrent = {
                viewModel.dismissJourneyCorrection()
            }
        )
    }

    val celebrationEvent = pendingCelebration
    if (celebrationEvent != null && activeMaintenance == null && !requiresForceUpdate) {
        MilestoneCelebrationOverlay(
            event = celebrationEvent,
            lang = lang,
            voiceAllowed = userProfile.voiceAssistantEnabled,
            freeTrialConfig = remoteFreeTrialConfig,
            mamaName = userProfile.fullName,
            babyNickname = userProfile.babyNickname,
            onDismiss = { viewModel.dismissCelebration() }
        )
    }
}

@Composable
private fun JourneySectionGateCard(
    lang: AppLang,
    activeJourney: JourneyType,
    pausedByAdmin: Boolean,
    expired: Boolean,
    onUnlockClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CareSectionCard(
            title = if (pausedByAdmin) {
                tr(lang, "${activeJourney.titleEn} Paused", "${activeJourney.titleHi} अभी रोका गया है")
            } else if (expired) {
                tr(lang, "Membership Plan Expired", "सदस्यता प्लान समाप्त हो गया")
            } else {
                tr(lang, "Unlock ${activeJourney.titleEn}", "${activeJourney.titleHi} प्लान चालू करें")
            },
            icon = Icons.Filled.Lock
        ) {
            Text(
                text = when {
                    pausedByAdmin -> tr(
                        lang,
                        "This care journey is temporarily paused by Clinic Admin controls.",
                        "यह केयर सेक्शन क्लिनिक एडमिन द्वारा अस्थायी रूप से रोका गया है।"
                    )
                    expired -> tr(
                        lang,
                        "Your previous membership period has ended. Renew now to resume full access.",
                        "आपकी पिछली सदस्यता अवधि समाप्त हो गई है। सभी सुविधाएं जारी रखने के लिए प्लान रिन्यू करें।"
                    )
                    else -> tr(
                        lang,
                        "Clinic Admin requires an active ${activeJourney.titleEn} membership plan to use this journey.",
                        "इस सेक्शन का उपयोग करने के लिए सक्रिय ${activeJourney.titleHi} सदस्यता प्लान आवश्यक है।"
                    )
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (!pausedByAdmin) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onUnlockClick,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("journey_gate_unlock_btn")
                ) {
                    Text(tr(lang, "Unlock / Renew Plan", "प्लान अनलॉक / रिन्यू करें"))
                }
            }
        }
    }
}

@Composable
private fun AdminStaffAuthDialog(
    lang: AppLang,
    busy: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(tr(lang, "Admin & Staff Verification", "एडमिन व स्टाफ सत्यापन")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr(
                        lang,
                        "Sign in with your verified Web Admin / Staff credentials to unlock clinical AI governance and membership overrides.",
                        "AI गवर्नेंस और सदस्यता नियंत्रण खोलने के लिए अपने सत्यापित वेब एडमिन / स्टाफ ईमेल और पासवर्ड से लॉग इन करें।"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(tr(lang, "Admin / Staff Email", "एडमिन / स्टाफ ईमेल")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_auth_email_input")
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(tr(lang, "Password", "पासवर्ड")) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_auth_password_input")
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = AlertCrimson,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(email, password) },
                enabled = !busy && email.isNotBlank() && password.length >= 4,
                colors = ButtonDefaults.buttonColors(containerColor = BrandRose),
                modifier = Modifier.heightIn(min = 48.dp).testTag("admin_auth_submit_btn")
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                } else {
                    Text(tr(lang, "Verify & Open", "सत्यापित करें"))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(tr(lang, "Cancel", "रद्द करें"))
            }
        }
    )
}
