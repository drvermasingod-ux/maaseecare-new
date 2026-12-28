package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLang
import com.example.core.FeaturePreferencesStore
import com.example.core.ErrorDiagnostics
import com.example.core.LocalAppLang
import com.example.core.LocalEncryptedVault
import com.example.core.ReminderNotificationHelper
import com.example.core.tr
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOut
import com.example.data.model.UserProfile
import com.example.data.repository.AiCareRepository
import com.example.data.repository.AssistantMemoryAndSummaryRepository
import com.example.data.repository.MaaSeeCareRepository
import com.example.ui.screens.AccountCreatedSuccessScreen
import com.example.ui.screens.MainShellScreen
import com.example.ui.screens.OnboardingWizardScreen
import com.example.ui.screens.PendingSignupDraft
import com.example.ui.screens.WelcomeAndAuthScreen
import com.example.ui.theme.MaaSeeCareTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import androidx.lifecycle.lifecycleScope
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ErrorDiagnostics.install(applicationContext)
        // Must configure Firebase App Check before Firebase.ai / setContent
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = androidx.activity.SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        lifecycleScope.launch(Dispatchers.Default) {
            ReminderNotificationHelper.ensureChannel(applicationContext)
        }

        setContent {
            MaaSeeCareAppRoot()
        }
    }
}

@Composable
private fun MaaSeeCareAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { FeaturePreferencesStore(context.applicationContext) }
    val savedLang by prefsStore.preferredLanguageFlow.collectAsStateWithLifecycle(initialValue = AppLang.EN)
    val paymentConfig by prefsStore.paymentConfigFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.model.PaymentGatewayConfig()
    )

    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }
    var holdAuthTransition by remember { mutableStateOf(false) }
    var preferredLang by remember(savedLang) { mutableStateOf(savedLang) }
    var pendingSignupDraft by remember { mutableStateOf(PendingSignupDraft()) }

    DisposableEffect(auth, holdAuthTransition) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            if (!holdAuthTransition) {
                currentUser = firebaseAuth.currentUser
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(holdAuthTransition) {
        if (!holdAuthTransition) {
            currentUser = auth.currentUser
        }
    }

    val darkTheme = isSystemInDarkTheme()
    MaaSeeCareTheme(darkTheme = darkTheme) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            val user = if (holdAuthTransition) null else currentUser
            LaunchedEffect(user?.uid) {
                if (user != null) ErrorDiagnostics.flushPending(context.applicationContext, auth)
            }
            if (user == null) {
                CompositionLocalProvider(LocalAppLang provides preferredLang) {
                    WelcomeAndAuthScreen(
                        lang = preferredLang,
                        workerBaseUrl = paymentConfig.cloudflareWorkerUrl,
                        onHoldAuthTransition = { hold -> holdAuthTransition = hold },
                        onLangChange = { newLang ->
                            preferredLang = newLang
                            scope.launch { prefsStore.savePreferredLanguage(newLang) }
                        },
                        onSaveSignupDraft = { draft ->
                            pendingSignupDraft = draft
                        },
                        onSavePendingFamilyInvite = { code, name ->
                            scope.launch { prefsStore.savePendingFamilyInvite(code, name) }
                        },
                        onAuthSuccess = {
                            if (!holdAuthTransition) {
                                currentUser = auth.currentUser
                            }
                        }
                    )
                }
            } else {
                key(user.uid) {
                    AuthenticatedMaaSeeCareContent(
                        user = user,
                        prefsStore = prefsStore,
                        fallbackLang = preferredLang,
                        pendingSignupDraft = pendingSignupDraft,
                        onClearSignupDraft = { pendingSignupDraft = PendingSignupDraft() },
                        onFallbackLangChange = { newLang ->
                            preferredLang = newLang
                            scope.launch { prefsStore.savePreferredLanguage(newLang) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedMaaSeeCareContent(
    user: FirebaseUser,
    prefsStore: FeaturePreferencesStore,
    fallbackLang: AppLang,
    pendingSignupDraft: PendingSignupDraft,
    onClearSignupDraft: () -> Unit,
    onFallbackLangChange: (AppLang) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                val repo = MaaSeeCareRepository(db = db, auth = Firebase.auth, workerBaseUrlProvider = { prefsStore.paymentConfigFlow.first().cloudflareWorkerUrl })
                val vault = LocalEncryptedVault(appContext)
                val memoryRepo = AssistantMemoryAndSummaryRepository(
                    db = db,
                    auth = Firebase.auth,
                    encryptedVault = vault
                )
                val aiRepo = AiCareRepository()
                MainViewModel(
                    appContext = appContext,
                    prefsStore = prefsStore,
                    repository = repo,
                    memoryRepository = memoryRepo,
                    aiRepository = aiRepo,
                    currentUserId = user.uid
                )
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val onboardingSaveState by viewModel.onboardingSaveState.collectAsStateWithLifecycle()
    val familyCircleState by viewModel.familyCircleState.collectAsStateWithLifecycle()
    val familyBusy by viewModel.familyBusy.collectAsStateWithLifecycle()
    val pendingFamilyInvite by prefsStore.pendingFamilyInviteFlow.collectAsStateWithLifecycle(initialValue = "" to "")
    var showAccountCreatedScreen by remember(user.uid) { mutableStateOf(false) }

    when (val state = profileState) {
        UiState.Loading -> {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(24.dp)
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(14.dp))
                Text(
                    text = tr(fallbackLang, "Loading your Maa See Care records...", "आपके Maa See Care रिकॉर्ड लोड हो रहे हैं..."),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }

        is UiState.Error -> {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(24.dp)
            ) {
                Text(
                    text = tr(fallbackLang, "Could not load account data", "खाता डेटा लोड नहीं हो सका"),
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = { signOut(credentialManager, scope) }) {
                    Text(tr(fallbackLang, "Sign Out & Try Another Account", "लॉग आउट करें"))
                }
            }
        }

        is UiState.Success<UserProfile?> -> {
            val profile = state.data
            val activeLang = if (profile != null) AppLang.fromCode(profile.language) else fallbackLang

            CompositionLocalProvider(LocalAppLang provides activeLang) {
                val linkedFamily = familyCircleState?.linkedMembership
                if (profile == null || !profile.onboardingCompleted) {
                    if (linkedFamily != null) {
                        val companionProfile = profile ?: UserProfile(
                            userId = user.uid,
                            accountId = linkedFamily.memberId,
                            fullName = linkedFamily.memberName.ifBlank { user.displayName.orEmpty().ifBlank { "Family Member" } },
                            email = user.email.orEmpty(),
                            language = activeLang.code,
                            onboardingCompleted = true
                        )
                        MainShellScreen(
                            lang = activeLang,
                            userProfile = companionProfile,
                            viewModel = viewModel
                        )
                    } else if (pendingFamilyInvite.first.isNotBlank() || familyBusy) {
                        Column(
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxSize()
                                .safeDrawingPadding()
                                .padding(24.dp)
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = tr(activeLang, "Connecting to Family Care Circle...", "फ़ैमिली केयर सर्कल से जुड़ रहे हैं..."),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        OnboardingWizardScreen(
                            uid = user.uid,
                            defaultEmail = user.email.orEmpty(),
                            defaultName = user.displayName.orEmpty(),
                            lang = activeLang,
                            onLangChange = onFallbackLangChange,
                            pendingDraft = pendingSignupDraft,
                            existingProfile = profile,
                            isSubmitting = onboardingSaveState.isSaving,
                            submitError = onboardingSaveState.errorMessage,
                            onDetectJourneyFromReport = viewModel::detectJourneyFromReport,
                            onSubmit = { userProf, journeyProf ->
                                viewModel.saveRegistrationAndJourney(
                                    profile = userProf.copy(language = activeLang.code),
                                    journeyProfile = journeyProf,
                                    onComplete = {
                                        showAccountCreatedScreen = false
                                        onClearSignupDraft()
                                    }
                                )
                            }
                        )
                    }
                } else if (showAccountCreatedScreen) {
                    AccountCreatedSuccessScreen(
                        lang = activeLang,
                        userName = profile.fullName,
                        accountId = profile.accountId,
                        ctaText = tr(activeLang, "Continue to Dashboard", "डैशबोर्ड पर जाएं"),
                        onContinue = { showAccountCreatedScreen = false }
                    )
                } else {
                    MainShellScreen(
                        lang = activeLang,
                        userProfile = profile,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}
