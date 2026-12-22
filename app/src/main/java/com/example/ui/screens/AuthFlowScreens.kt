package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLang
import com.example.core.PolicyDocumentTab
import com.example.core.tr
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.data.firebase.signInWithGoogleIdToken
import com.example.data.firebase.signInWithWorkerCustomToken
import com.example.data.firebase.verifyGoogleAccountOnlyForSignup
import com.example.data.model.DateUtilsCompat
import com.example.data.model.JourneyType
import com.example.data.model.UserProfile
import com.example.data.repository.AuthBackendRepository
import com.example.data.repository.MaaSeeCareRepository
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.PrivacyPolicyAndDpdpDialog
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.BrandRose
import com.example.ui.theme.DeepPlumInk
import com.example.ui.theme.LavenderBorder
import com.example.ui.theme.MutedPlum
import com.example.ui.theme.RoyalPurpleAccent
import com.example.ui.theme.RoyalPurpleDeep
import com.example.ui.theme.SoftLavenderBg
import com.example.ui.theme.VerifiedGreen
import com.example.ui.theme.WellnessSage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

data class PendingSignupDraft(
    val fullName: String = "",
    val spouseName: String = "",
    val email: String = "",
    val mobileNumber: String = "",
    val dateOfBirth: String = "",
    val accountId: String = "",
    val referralCode: String = "",
    val termsAccepted: Boolean = false
) {
    val hasBasicSignupFields: Boolean
        get() = fullName.isNotBlank() &&
            mobileNumber.filter(Char::isDigit).length >= 10 &&
            (DateUtilsCompat.calculateAgeYears(dateOfBirth) ?: 0) >= 18 &&
            termsAccepted
}

private enum class AuthScreenMode {
    SPLASH,
    SIGN_IN,
    SIGN_UP,
    ACCOUNT_CREATED
}

@Composable
fun WelcomeAndAuthScreen(
    lang: AppLang,
    workerBaseUrl: String = "",
    onSaveWorkerUrl: (String) -> Unit = {},
    onHoldAuthTransition: (Boolean) -> Unit = {},
    onLangChange: (AppLang) -> Unit,
    onSaveSignupDraft: (PendingSignupDraft) -> Unit = {},
    onSavePendingFamilyInvite: (String, String) -> Unit = { _, _ -> },
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val authRepo = remember { AuthBackendRepository() }

    var authMode by remember { mutableStateOf(AuthScreenMode.SPLASH) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var signInEmail by remember { mutableStateOf("") }
    var signInPassword by remember { mutableStateOf("") }
    var signInPasswordVisible by remember { mutableStateOf(false) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var maxAttempts by remember { mutableIntStateOf(3) }
    var accountBlocked by remember { mutableStateOf(false) }

    var showAccountHelpDialog by remember { mutableStateOf(false) }
    var workerUrlInput by remember(workerBaseUrl) { mutableStateOf(workerBaseUrl) }

    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var forgotEmail by remember { mutableStateOf("") }
    var forgotSending by remember { mutableStateOf(false) }
    var forgotStatusMessage by remember { mutableStateOf<String?>(null) }
    var forgotStatusIsError by remember { mutableStateOf(false) }

    // Full Sign-Up Page state
    var signupName by remember { mutableStateOf("") }
    var signupHusbandName by remember { mutableStateOf("") }
    var signupEmail by remember { mutableStateOf("") }
    var signupMobile by remember { mutableStateOf("") }
    var signupDob by remember { mutableStateOf("") }
    var signupPassword by remember { mutableStateOf("") }
    var signupConfirmPassword by remember { mutableStateOf("") }
    var signupPasswordVisible by remember { mutableStateOf(false) }
    var signupConfirmPasswordVisible by remember { mutableStateOf(false) }
    var signupReferralCode by remember { mutableStateOf("") }
    var inviteLookup by remember { mutableStateOf<com.example.data.repository.InviteCodeLookupResult?>(null) }
    var inviteLookupLoading by remember { mutableStateOf(false) }
    var signupTermsAccepted by remember { mutableStateOf(false) }
    var gmailVerifiedViaGoogle by remember { mutableStateOf(false) }
    var pendingGoogleIdToken by remember { mutableStateOf("") }

    var createdAccountId by remember { mutableStateOf("") }
    var createdUserName by remember { mutableStateOf("") }

    var showTermsDialog by remember { mutableStateOf(false) }
    var policyInitialTab by remember { mutableStateOf(PolicyDocumentTab.PRIVACY_POLICY) }

    var showFamilyJoinDialog by remember { mutableStateOf(false) }
    var familyInviteCodeInput by remember { mutableStateOf("") }
    var familyMemberNameInput by remember { mutableStateOf("") }
    var activePendingFamilyCode by remember { mutableStateOf("") }

    LaunchedEffect(signupReferralCode, workerBaseUrl, workerUrlInput, authMode) {
        if (authMode != AuthScreenMode.SIGN_UP) return@LaunchedEffect
        val cleaned = signupReferralCode.trim().uppercase()
        if (cleaned.length < 4) {
            inviteLookup = null
            inviteLookupLoading = false
            return@LaunchedEffect
        }
        inviteLookupLoading = true
        delay(450L)
        val activeUrl = workerBaseUrl.ifBlank { workerUrlInput }.trim()
        val result = authRepo.lookupInviteCode(activeUrl, cleaned)
        inviteLookup = result
        inviteLookupLoading = false
    }

    LaunchedEffect(Unit) {
        delay(450L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    if (authMode != AuthScreenMode.SPLASH) {
        BackHandler {
            authError = null
            authMode = when (authMode) {
                AuthScreenMode.ACCOUNT_CREATED -> AuthScreenMode.SIGN_IN
                AuthScreenMode.SIGN_UP -> AuthScreenMode.SIGN_IN
                AuthScreenMode.SIGN_IN -> AuthScreenMode.SPLASH
                AuthScreenMode.SPLASH -> AuthScreenMode.SPLASH
            }
        }
    }

    val startGoogleSignIn: () -> Unit = {
        authError = null
        isSigningIn = true
        verifyGoogleAccountOnlyForSignup(
            context = context,
            credentialManager = credentialManager,
            onVerified = { verified ->
                scope.launch {
                    val result = authRepo.loginWithGoogleToken(
                        workerBaseUrl = workerBaseUrl.ifBlank { workerUrlInput },
                        idToken = verified.idToken
                    )
                    if (result.ok && result.customToken.isNotBlank()) {
                        val tokenResult = signInWithWorkerCustomToken(result.customToken)
                        isSigningIn = false
                        if (tokenResult.isSuccess) {
                            failedAttempts = 0
                            accountBlocked = false
                            authError = null
                            onAuthSuccess()
                        } else {
                            authError = tokenResult.exceptionOrNull()?.localizedMessage
                                ?: tr(lang, "Secure Google login could not be completed.", "सुरक्षित Google लॉगिन पूरा नहीं हो सका।")
                        }
                    } else {
                        isSigningIn = false
                        authError = result.message.ifBlank {
                            tr(lang, "Google login could not be verified by the server.", "सर्वर Google लॉगिन सत्यापित नहीं कर सका।")
                        }
                    }
                }
            },
            onError = { err ->
                isSigningIn = false
                authError = err
            },
            scope = scope,
            onCancelled = {
                isSigningIn = false
                authError = tr(
                    lang,
                    "Sign-in was cancelled. Please select your Google account to continue.",
                    "साइन-इन रद्द किया गया। आगे बढ़ने के लिए कृपया अपना Google खाता चुनें।"
                )
            }
        )
    }

    // Gmail Verification FIRST -> opens Full Sign-Up Page with Gmail auto-filled!
    val startGoogleSignUpVerification: () -> Unit = {
        authError = null
        isSigningIn = true
        verifyGoogleAccountOnlyForSignup(
            context = context,
            credentialManager = credentialManager,
            onVerified = { verified ->
                isSigningIn = false
                signupEmail = verified.email
                if (signupName.isBlank() && verified.displayName.isNotBlank()) {
                    signupName = verified.displayName
                }
                gmailVerifiedViaGoogle = true
                pendingGoogleIdToken = verified.idToken
                authError = null
                authMode = AuthScreenMode.SIGN_UP
            },
            onError = { err ->
                isSigningIn = false
                authError = err
            },
            scope = scope,
            onCancelled = {
                isSigningIn = false
                authError = tr(
                    lang,
                    "Gmail verification was cancelled. Please select your Google account to continue Sign Up.",
                    "Gmail सत्यापन रद्द किया गया। साइन अप आगे बढ़ाने के लिए कृपया अपना Google खाता चुनें।"
                )
            }
        )
    }

    val startPasswordSignIn: () -> Unit = {
        val cleanEmail = signInEmail.trim().lowercase()
        when {
            !cleanEmail.contains("@") -> {
                authError = tr(lang, "Please enter a valid email address.", "कृपया सही ईमेल पता लिखें।")
            }
            signInPassword.isBlank() -> {
                authError = tr(lang, "Please enter your password.", "कृपया अपना पासवर्ड लिखें।")
            }
            else -> {
                authError = null
                isSigningIn = true
                scope.launch {
                    val res = authRepo.loginWithPassword(
                        workerBaseUrl = workerBaseUrl.ifBlank { workerUrlInput },
                        email = cleanEmail,
                        password = signInPassword
                    )
                    if (res.ok && res.customToken.isNotBlank()) {
                        val tokenRes = signInWithWorkerCustomToken(res.customToken)
                        isSigningIn = false
                        if (tokenRes.isSuccess) {
                            failedAttempts = 0
                            accountBlocked = false
                            authError = null
                            onAuthSuccess()
                        } else {
                            authError = tokenRes.exceptionOrNull()?.localizedMessage
                                ?: tr(lang, "Could not complete secure login.", "सुरक्षित लॉगिन पूरा नहीं हो सका।")
                        }
                    } else {
                        isSigningIn = false
                        failedAttempts = res.failedAttempts
                        maxAttempts = res.maxAttempts.coerceAtLeast(1)
                        accountBlocked = res.blocked
                        authError = when {
                            res.blocked -> tr(
                                lang,
                                "Account blocked after ${res.failedAttempts.coerceAtLeast(3)} wrong attempts. Use 'Forgot Password' to receive a reset link on your email ID.",
                                "${res.failedAttempts.coerceAtLeast(3)} बार गलत पासवर्ड के कारण खाता ब्लॉक कर दिया गया है। 'Forgot Password' से अपनी ईमेल पर रीसेट लिंक पाएं।"
                            )
                            (res.errorCode == "WRONG_CREDENTIALS" || res.errorCode == "INVALID_CREDENTIALS") && res.failedAttempts > 0 -> tr(
                                lang,
                                "Wrong username or password (Attempt ${res.failedAttempts} of ${res.maxAttempts}). Account will block after ${res.maxAttempts} failed attempts.",
                                "गलत ईमेल या पासवर्ड (प्रयास ${res.failedAttempts}/${res.maxAttempts})। ${res.maxAttempts} गलत प्रयास के बाद खाता ब्लॉक हो जाएगा।"
                            )
                            else -> res.message
                        }
                    }
                }
            }
        }
    }

    val startCreateAccount: () -> Unit = {
        val digits = signupMobile.filter(Char::isDigit)
        val cleanEmail = signupEmail.trim().lowercase()
        val computedAge = DateUtilsCompat.calculateAgeYears(signupDob)
        when {
            signupName.isBlank() -> {
                authError = tr(
                    lang,
                    "Please enter your full name exactly as on your medical reports.",
                    "कृपया अपना पूरा नाम लिखें (सभी रिपोर्ट के अनुसार)।"
                )
            }
            signupHusbandName.isBlank() -> {
                authError = tr(
                    lang,
                    "Please enter your husband's name exactly as printed on your medical reports.",
                    "कृपया पति का नाम लिखें (सभी मेडिकल रिपोर्ट के अनुसार)।"
                )
            }
            !cleanEmail.contains("@") || !cleanEmail.contains(".") -> {
                authError = tr(
                    lang,
                    "Please enter a valid Gmail / email address.",
                    "कृपया सही ईमेल पता लिखें।"
                )
            }
            digits.length < 10 -> {
                authError = tr(
                    lang,
                    "Please enter a valid 10-digit mobile number.",
                    "कृपया सही 10 अंकों का मोबाइल नंबर लिखें।"
                )
            }
            signupDob.isBlank() || computedAge == null -> {
                authError = tr(
                    lang,
                    "Please select a valid Date of Birth (YYYY-MM-DD).",
                    "कृपया सही जन्म तिथि (YYYY-MM-DD) चुनें।"
                )
            }
            computedAge < 18 -> {
                authError = tr(
                    lang,
                    "This application does not accept users under 18 years of age (Current age: $computedAge). Please try again after turning 18.",
                    "यह एप्लिकेशन 18 वर्ष से कम उम्र स्वीकार नहीं करता है (आयु: $computedAge वर्ष)। कृपया 18 वर्ष के बाद दोबारा प्रयास करें।"
                )
            }
            signupPassword.length < 8 -> {
                authError = tr(
                    lang,
                    "Please create a password of at least 8 characters.",
                    "कृपया कम से कम 8 अक्षरों का पासवर्ड बनाएं।"
                )
            }
            signupPassword != signupConfirmPassword -> {
                authError = tr(
                    lang,
                    "Password and Confirm Password do not match.",
                    "पासवर्ड और कन्फर्म पासवर्ड मेल नहीं खा रहे हैं।"
                )
            }
            !gmailVerifiedViaGoogle || pendingGoogleIdToken.isBlank() -> {
                authError = tr(
                    lang,
                    "Please verify this email with Sign Up with Google before creating your account.",
                    "खाता बनाने से पहले Sign Up with Google से इस ईमेल का सत्यापन करें।"
                )
            }
            !signupTermsAccepted -> {
                authError = tr(
                    lang,
                    "Please click and tick the Consent & Terms checkbox before creating your account.",
                    "कृपया सहमति (Consent) और नियम चेकबॉक्स पर टिक करें।"
                )
            }
            else -> {
                authError = null
                isSigningIn = true
                val activeWorkerUrl = workerBaseUrl.ifBlank { workerUrlInput }.trim().trimEnd('/')
                scope.launch {
                    onHoldAuthTransition(true)
                    try {
                        var assignedAccountId = ""
                        var signedInMomentarily = false
                        var registrationFailedMsg: String? = null

                        if (activeWorkerUrl.startsWith("https://", ignoreCase = true)) {
                            val res = authRepo.registerWithPassword(
                                workerBaseUrl = activeWorkerUrl,
                                fullName = signupName.trim(),
                                spouseName = signupHusbandName.trim(),
                                email = cleanEmail,
                                mobileNumber = signupMobile.trim(),
                                dateOfBirth = signupDob.trim(),
                                password = signupPassword,
                                referralCode = signupReferralCode.trim().uppercase()
                            )
                            if (res.ok && res.customToken.isNotBlank()) {
                                assignedAccountId = res.accountId
                                val tokenRes = signInWithWorkerCustomToken(res.customToken)
                                if (tokenRes.isSuccess) {
                                    signedInMomentarily = true
                                } else {
                                    registrationFailedMsg = tokenRes.exceptionOrNull()?.localizedMessage
                                }
                            } else {
                                registrationFailedMsg = res.message
                            }
                        } else if (pendingGoogleIdToken.isNotBlank()) {
                            registrationFailedMsg = tr(
                                lang,
                                "Secure sign-up needs the Maa See Care authentication server. Set the Worker URL in Server / Help and try again.",
                                "सुरक्षित साइन अप के लिए Maa See Care सर्वर आवश्यक है। Server / Help में Worker URL सेट करके दोबारा प्रयास करें।"
                            )
                        } else {
                            registrationFailedMsg = tr(
                                lang,
                                "Please verify your Gmail using 'Sign Up with Google' OR set your Cloudflare Worker URL in Server / Help for Email-Password signup.",
                                "कृपया 'Sign Up with Google' से Gmail सत्यापित करें या Email-Password साइनअप हेतु Cloudflare Worker URL सेट करें।"
                            )
                        }

                        if (registrationFailedMsg != null) {
                            authError = registrationFailedMsg
                        } else {
                            if (signedInMomentarily) {
                                val currentUid = Firebase.auth.currentUser?.uid.orEmpty()
                                if (currentUid.isNotBlank()) {
                                    val fsRepo = MaaSeeCareRepository(context.applicationContext)
                                    val initialProfile = UserProfile(
                                        userId = currentUid,
                                        accountId = assignedAccountId,
                                        fullName = signupName.trim(),
                                        spouseName = signupHusbandName.trim(),
                                        mobileNumber = signupMobile.trim(),
                                        email = cleanEmail,
                                        dateOfBirth = signupDob.trim(),
                                        activeJourney = JourneyType.PREGNANT.code,
                                        language = lang.code,
                                        membershipTier = "STANDARD",
                                        consentAccepted = true,
                                        aiVoiceConsent = true,
                                        voiceLanguage = lang.code,
                                        referralCode = signupReferralCode.trim().uppercase(),
                                        onboardingCompleted = false
                                    )
                                    fsRepo.saveOrCreateUserProfile(initialProfile)
                                }
                            }

                            // Keep the authenticated session active: the user must complete
                            // one of the four journey forms before the Dashboard is unlocked.


                            onSaveSignupDraft(
                                PendingSignupDraft(
                                    fullName = signupName.trim(),
                                    spouseName = signupHusbandName.trim(),
                                    email = cleanEmail,
                                    mobileNumber = signupMobile.trim(),
                                    dateOfBirth = signupDob.trim(),
                                    accountId = assignedAccountId,
                                    referralCode = signupReferralCode.trim().uppercase(),
                                    termsAccepted = true
                                )
                            )
                            createdAccountId = assignedAccountId
                            createdUserName = signupName.trim()
                            signInEmail = cleanEmail
                            signInPassword = ""
                            onAuthSuccess()
                        }
                    } finally {
                        isSigningIn = false
                        onHoldAuthTransition(false)
                    }
                }
            }
        }
    }

    AnimatedContent(
        targetState = authMode,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "auth_flow_transition"
    ) { mode ->
        when (mode) {
            AuthScreenMode.SPLASH -> {
                SplashWelcomeLayout(
                    lang = lang,
                    onLangChange = onLangChange,
                    onGetStarted = {
                        authError = null
                        authMode = AuthScreenMode.SIGN_IN
                    },
                    onCreateAccount = {
                        authError = null
                        authMode = AuthScreenMode.SIGN_UP
                    }
                )
            }

            AuthScreenMode.SIGN_IN -> {
                SignInLayout(
                    lang = lang,
                    email = signInEmail,
                    password = signInPassword,
                    passwordVisible = signInPasswordVisible,
                    isSigningIn = isSigningIn,
                    authError = authError,
                    failedAttempts = failedAttempts,
                    maxAttempts = maxAttempts,
                    accountBlocked = accountBlocked,
                    onEmailChange = {
                        signInEmail = it
                        if (accountBlocked) accountBlocked = false
                    },
                    onPasswordChange = { signInPassword = it },
                    onTogglePasswordVisible = { signInPasswordVisible = !signInPasswordVisible },
                    onLangChange = onLangChange,
                    onBack = { authMode = AuthScreenMode.SPLASH },
                    onForgotPassword = {
                        forgotEmail = signInEmail.trim()
                        forgotStatusMessage = null
                        forgotStatusIsError = false
                        showForgotPasswordDialog = true
                    },
                    onForgotHelp = { showAccountHelpDialog = true },
                    onPasswordSignInClick = startPasswordSignIn,
                    onGoogleSignInClick = startGoogleSignIn,
                    onGoogleSignUpWithVerificationClick = startGoogleSignUpVerification,
                    onCreateNewAccountClick = {
                        authError = null
                        if (signInEmail.isNotBlank() && signupEmail.isBlank()) {
                            signupEmail = signInEmail
                        }
                        authMode = AuthScreenMode.SIGN_UP
                    },
                    pendingFamilyCodeBanner = activePendingFamilyCode,
                    onJoinFamilyClick = {
                        showFamilyJoinDialog = true
                    },
                    onViewPrivacyPolicy = {
                        policyInitialTab = PolicyDocumentTab.PRIVACY_POLICY
                        showTermsDialog = true
                    }
                )
            }

            AuthScreenMode.SIGN_UP -> {
                CreateAccountLayout(
                    lang = lang,
                    fullName = signupName,
                    husbandName = signupHusbandName,
                    email = signupEmail,
                    gmailVerifiedViaGoogle = gmailVerifiedViaGoogle,
                    mobile = signupMobile,
                    dob = signupDob,
                    password = signupPassword,
                    confirmPassword = signupConfirmPassword,
                    passwordVisible = signupPasswordVisible,
                    confirmPasswordVisible = signupConfirmPasswordVisible,
                    referralCode = signupReferralCode,
                    inviteLookup = inviteLookup,
                    inviteLookupLoading = inviteLookupLoading,
                    termsAccepted = signupTermsAccepted,
                    isSigningIn = isSigningIn,
                    authError = authError,
                    onFullNameChange = { signupName = it },
                    onHusbandNameChange = { signupHusbandName = it },
                    onEmailChange = {
                        signupEmail = it
                        gmailVerifiedViaGoogle = false
                        pendingGoogleIdToken = ""
                    },
                    onMobileChange = { signupMobile = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                    onDobChange = { signupDob = it },
                    onPasswordChange = { signupPassword = it.take(64) },
                    onConfirmPasswordChange = { signupConfirmPassword = it.take(64) },
                    onTogglePasswordVisible = { signupPasswordVisible = !signupPasswordVisible },
                    onToggleConfirmPasswordVisible = { signupConfirmPasswordVisible = !signupConfirmPasswordVisible },
                    onReferralCodeChange = { raw ->
                        signupReferralCode = raw.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' }.take(24)
                    },
                    onTermsChange = { signupTermsAccepted = it },
                    onViewTerms = { showTermsDialog = true },
                    onLangChange = onLangChange,
                    onBack = {
                        authError = null
                        authMode = AuthScreenMode.SIGN_IN
                    },
                    onPasswordSignUpClick = startCreateAccount,
                    onGoogleSignUpClick = startGoogleSignUpVerification,
                    onSwitchToSignIn = {
                        authError = null
                        authMode = AuthScreenMode.SIGN_IN
                    }
                )
            }

            AuthScreenMode.ACCOUNT_CREATED -> {
                AccountCreatedSuccessScreen(
                    lang = lang,
                    userName = createdUserName,
                    accountId = createdAccountId,
                    ctaText = tr(lang, "Continue to Login", "लॉगिन पेज पर जाएं"),
                    onContinue = {
                        authError = null
                        authMode = AuthScreenMode.SIGN_IN
                    }
                )
            }
        }
    }

    if (showForgotPasswordDialog) {
        val activeUrl = workerBaseUrl.ifBlank { workerUrlInput }.trim()
        AlertDialog(
            onDismissRequest = { if (!forgotSending) showForgotPasswordDialog = false },
            title = {
                Text(tr(lang, "Forgot Password & Unlock Account", "पासवर्ड रीसेट व खाता अनलॉक"))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr(
                            lang,
                            "Enter your registered email ID. We will email you a secure password reset link. Setting a new password automatically unblocks your account.",
                            "अपना पंजीकृत ईमेल पता लिखें। हम आपकी ईमेल पर पासवर्ड रीसेट लिंक भेजेंगे। नया पासवर्ड सेट होते ही आपका खाता अनलॉक हो जाएगा।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = forgotEmail,
                        onValueChange = { forgotEmail = it },
                        label = { Text(tr(lang, "Registered Email ID", "पंजीकृत ईमेल पता")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("forgot_password_email_input")
                    )
                    if (!activeUrl.startsWith("https://", ignoreCase = true)) {
                        OutlinedTextField(
                            value = workerUrlInput,
                            onValueChange = { workerUrlInput = it.take(240) },
                            label = { Text(tr(lang, "Cloudflare Worker HTTPS URL", "Cloudflare Worker URL")) },
                            placeholder = { Text("https://maaseecare-payments.<account>.workers.dev") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (!forgotStatusMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (forgotStatusIsError) MaterialTheme.colorScheme.errorContainer else WellnessSage.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                if (!forgotStatusIsError) {
                                    Icon(Icons.Filled.MarkEmailRead, contentDescription = "Reset email sent", tint = WellnessSage, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = forgotStatusMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (forgotStatusIsError) MaterialTheme.colorScheme.onErrorContainer else WellnessSage
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !forgotSending && forgotEmail.contains("@"),
                    onClick = {
                        val effectiveUrl = workerUrlInput.trim().trimEnd('/')
                        if (effectiveUrl.startsWith("https://", ignoreCase = true) && effectiveUrl != workerBaseUrl) {
                            onSaveWorkerUrl(effectiveUrl)
                        }
                        forgotSending = true
                        forgotStatusMessage = null
                        scope.launch {
                            val res = authRepo.sendForgotPasswordEmail(
                                workerBaseUrl = effectiveUrl.ifBlank { workerBaseUrl },
                                email = forgotEmail
                            )
                            forgotSending = false
                            if (res.isSuccess) {
                                forgotStatusIsError = false
                                forgotStatusMessage = res.getOrThrow()
                                accountBlocked = false
                                failedAttempts = 0
                            } else {
                                forgotStatusIsError = true
                                forgotStatusMessage = res.exceptionOrNull()?.localizedMessage
                                    ?: tr(lang, "Could not send password reset email.", "ईमेल रीसेट लिंक भेजा नहीं जा सका।")
                            }
                        }
                    },
                    modifier = Modifier.testTag("forgot_password_send_btn")
                ) {
                    if (forgotSending) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tr(lang, "Send Reset Link", "रीसेट लिंक भेजें"))
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !forgotSending,
                    onClick = { showForgotPasswordDialog = false }
                ) {
                    Text(tr(lang, "Close", "बंद करें"))
                }
            }
        )
    }

    if (showAccountHelpDialog) {
        AlertDialog(
            onDismissRequest = { showAccountHelpDialog = false },
            title = { Text(tr(lang, "Sign-In Security & Server Setup", "साइन-इन सुरक्षा व सर्वर सेटिंग")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        tr(
                            lang,
                            "• Sign in with Google (instant) OR Email + Password.\n• Wrong password attempts are counted (1/3, 2/3). On 3 failed attempts, the account locks.\n• Use 'Forgot Password?' to email a 15-min reset link to unlock your account.",
                            "• Google या ईमेल + पासवर्ड दोनों से लॉगिन करें।\n• गलत पासवर्ड पर 1/3, 2/3 काउंट दिखता है और 3 बार के बाद खाता ब्लॉक हो जाता है।\n• 'Forgot Password?' से अपनी ईमेल पर रीसेट लिंक पाकर नया पासवर्ड बनाएं।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = workerUrlInput,
                        onValueChange = { workerUrlInput = it.take(240) },
                        label = { Text(tr(lang, "Cloudflare Worker HTTPS URL", "Cloudflare Worker HTTPS URL")) },
                        placeholder = { Text("https://maaseecare-payments.<account>.workers.dev") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("auth_worker_url_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveWorkerUrl(workerUrlInput)
                        showAccountHelpDialog = false
                    }
                ) {
                    Text(tr(lang, "Save & Close", "सेव करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccountHelpDialog = false }) {
                    Text(tr(lang, "Cancel", "रद्द"))
                }
            }
        )
    }

    if (showFamilyJoinDialog) {
        AlertDialog(
            onDismissRequest = { showFamilyJoinDialog = false },
            title = {
                Text(tr(lang, "Join Family Care Circle", "फ़ैमिली केयर सर्कल से जुड़ें"))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr(
                            lang,
                            "Enter the 6-digit invite code shared by your wife / family member (e.g. MSC-FAM-123456 or 123456). Then sign in with Google or Email below — you will land directly on the Husband & Family Companion Dashboard.",
                            "अपनी पत्नी या परिवार सदस्य द्वारा भेजा गया 6-अंकों का कोड (जैसे MSC-FAM-123456 या 123456) लिखें। फिर नीचे Google या Email से लॉगिन करें — आप सीधे Husband / Family मोड में जाएंगे।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = familyInviteCodeInput,
                        onValueChange = { raw ->
                            familyInviteCodeInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(18)
                        },
                        label = { Text(tr(lang, "Family Invite Code *", "फ़ैमिली इनवाइट कोड *")) },
                        placeholder = { Text("MSC-FAM-123456") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("auth_family_invite_code_input")
                    )
                    OutlinedTextField(
                        value = familyMemberNameInput,
                        onValueChange = { familyMemberNameInput = it.take(60) },
                        label = { Text(tr(lang, "Your Name (e.g. Rohan / Maa)", "आपका नाम (जैसे रोहन / माँ)")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("auth_family_member_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = familyInviteCodeInput.trim().length >= 6,
                    onClick = {
                        val raw = familyInviteCodeInput.trim().uppercase()
                        val normalized = if (raw.matches(Regex("^\\d{6}$"))) "MSC-FAM-$raw" else raw
                        activePendingFamilyCode = normalized
                        onSavePendingFamilyInvite(normalized, familyMemberNameInput.trim())
                        showFamilyJoinDialog = false
                    },
                    modifier = Modifier.testTag("auth_family_invite_save_btn")
                ) {
                    Text(tr(lang, "Link Code & Sign In", "कोड जोड़ें और लॉगिन करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFamilyJoinDialog = false }) {
                    Text(tr(lang, "Cancel", "रद्द"))
                }
            }
        )
    }

    if (showTermsDialog) {
        PrivacyPolicyAndDpdpDialog(
            lang = lang,
            initialTab = policyInitialTab,
            onDismiss = { showTermsDialog = false }
        )
    }
}

@Composable
private fun SignInLayout(
    lang: AppLang,
    email: String,
    password: String,
    passwordVisible: Boolean,
    isSigningIn: Boolean,
    authError: String?,
    failedAttempts: Int,
    maxAttempts: Int,
    accountBlocked: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onLangChange: (AppLang) -> Unit,
    onBack: () -> Unit,
    onForgotPassword: () -> Unit,
    onForgotHelp: () -> Unit,
    onPasswordSignInClick: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onGoogleSignUpWithVerificationClick: () -> Unit,
    onCreateNewAccountClick: () -> Unit,
    pendingFamilyCodeBanner: String = "",
    onJoinFamilyClick: () -> Unit = {},
    onViewPrivacyPolicy: () -> Unit
) {
    val fieldColors = authHighContrastFieldColors()

    CompositionLocalProvider(LocalContentColor provides DeepPlumInk) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.White, SoftLavenderBg.copy(alpha = 0.65f), Color.White)
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to welcome",
                        tint = DeepPlumInk
                    )
                }
                LanguageTogglePill(currentLang = lang, onToggle = onLangChange)
            }

            Spacer(Modifier.height(6.dp))

            AuthBrandEmblem(sizeDp = 94)

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Maa See Care",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = RoyalPurpleDeep
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = tr(lang, "Welcome Back!", "वापस स्वागत है!"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = DeepPlumInk,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = tr(lang, "Sign in with Email & Password or Google", "ईमेल व पासवर्ड या Google से साइन इन करें"),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedPlum,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                leadingIcon = {
                    Icon(Icons.Outlined.Email, contentDescription = "Email icon", tint = MutedPlum)
                },
                label = { Text(tr(lang, "Email Address", "ईमेल पता")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signin_email_input")
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                leadingIcon = {
                    Icon(Icons.Outlined.Lock, contentDescription = "Password icon", tint = MutedPlum)
                },
                trailingIcon = {
                    IconButton(onClick = onTogglePasswordVisible) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = MutedPlum
                        )
                    }
                },
                label = { Text(tr(lang, "Password", "पासवर्ड")) },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signin_password_input")
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = onForgotPassword,
                    modifier = Modifier.testTag("signin_forgot_password_btn")
                ) {
                    Text(
                        text = tr(lang, "Forgot Password?", "पासवर्ड भूल गए?"),
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandRose,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TextButton(
                    onClick = onForgotHelp,
                    modifier = Modifier.testTag("signin_account_help_btn")
                ) {
                    Text(
                        text = tr(lang, "Server / Help?", "सर्वर व सहायता?"),
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalPurpleAccent
                    )
                }
            }

            if (accountBlocked) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AlertCrimson.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AlertCrimson),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Block, contentDescription = "Account blocked", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    lang,
                                    "Account Blocked ($failedAttempts/$maxAttempts failed attempts)",
                                    "खाता ब्लॉक ($failedAttempts/$maxAttempts गलत प्रयास)"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AlertCrimson
                            )
                        }
                        Text(
                            text = tr(
                                lang,
                                "Too many wrong username/password attempts. Request a password reset link on your email ID to create a new password and unlock.",
                                "3 बार से अधिक गलत पासवर्ड के कारण खाता ब्लॉक है। नया पासवर्ड बनाने के लिए ईमेल पर रीसेट लिंक मंगाएं।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepPlumInk
                        )
                        Button(
                            onClick = onForgotPassword,
                            colors = ButtonDefaults.buttonColors(containerColor = AlertCrimson),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("blocked_forgot_password_btn")
                        ) {
                            Text(tr(lang, "Send Password Reset Link to Email", "ईमेल पर पासवर्ड रीसेट लिंक भेजें"), color = Color.White)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            } else if (failedAttempts > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandRose.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            lang,
                            "Attempt $failedAttempts of $maxAttempts used — ${(maxAttempts - failedAttempts).coerceAtLeast(0)} left before account block.",
                            "गलत प्रयास $failedAttempts/$maxAttempts — ${(maxAttempts - failedAttempts).coerceAtLeast(0)} अवसर शेष।"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandRose,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            Button(
                onClick = onPasswordSignInClick,
                enabled = !isSigningIn && !accountBlocked,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("password_signin_button")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = tr(lang, "Sign In with Email & Password", "ईमेल व पासवर्ड से साइन इन करें"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = LavenderBorder)
                Text(
                    text = "  ${tr(lang, "or", "या")}  ",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedPlum
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = LavenderBorder)
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onGoogleSignInClick,
                enabled = !isSigningIn,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, LavenderBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("google_signin_login_button")
            ) {
                Text(
                    text = tr(lang, "Sign In with Google", "Google से लॉगिन करें"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RoyalPurpleDeep
                )
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onGoogleSignUpWithVerificationClick,
                enabled = !isSigningIn,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoftLavenderBg,
                    contentColor = RoyalPurpleDeep
                ),
                border = BorderStroke(1.2.dp, RoyalPurpleAccent.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("google_signup_from_login_button")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = tr(lang, "Sign Up with Google", "Google से साइन अप करें"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = RoyalPurpleDeep
                    )
                    Text(
                        text = tr(
                            lang,
                            "Verifies Gmail first, then auto-fills Sign Up page",
                            "पहले Gmail सत्यापन होगा, फिर पूरा साइन-अप पेज स्वतः भरेगा"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedPlum
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedButton(
                onClick = onCreateNewAccountClick,
                enabled = !isSigningIn,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, LavenderBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("go_to_create_account_button")
            ) {
                Text(
                    text = tr(lang, "Create Account with Email & Password", "ईमेल व पासवर्ड से नया खाता बनाएं"),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepPlumInk
                )
            }

            Spacer(Modifier.height(10.dp))

            if (!authError.isNullOrBlank()) {
                Spacer(Modifier.height(14.dp))
                AuthErrorBanner(authError)
            }

            Spacer(Modifier.height(22.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Secure & Private",
                    tint = MutedPlum,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr(lang, "Secure & Private • Your Data is Safe", "सुरक्षित व निजी • आपका डेटा सुरक्षित है"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedPlum
                )
            }

            TextButton(
                onClick = onViewPrivacyPolicy,
                modifier = Modifier.heightIn(min = 48.dp).testTag("signin_privacy_policy_link")
            ) {
                Text(
                    text = tr(
                        lang,
                        "Privacy Policy • DPDP Act & 2027 Rules • Medical Terms",
                        "गोपनीयता नीति • DPDP कानून व 2027 नियम • सुरक्षा"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyalPurpleAccent
                )
            }
        }
    }
    }
}

@Composable
private fun authHighContrastFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = DeepPlumInk,
    unfocusedTextColor = DeepPlumInk,
    disabledTextColor = MutedPlum,
    errorTextColor = DeepPlumInk,
    cursorColor = RoyalPurpleDeep,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    disabledContainerColor = SoftLavenderBg,
    errorContainerColor = Color.White,
    focusedBorderColor = RoyalPurpleAccent,
    unfocusedBorderColor = LavenderBorder,
    errorBorderColor = AlertCrimson,
    focusedLabelColor = RoyalPurpleDeep,
    unfocusedLabelColor = MutedPlum,
    errorLabelColor = AlertCrimson,
    focusedPlaceholderColor = MutedPlum,
    unfocusedPlaceholderColor = MutedPlum,
    focusedLeadingIconColor = RoyalPurpleDeep,
    unfocusedLeadingIconColor = MutedPlum,
    focusedTrailingIconColor = DeepPlumInk,
    unfocusedTrailingIconColor = MutedPlum
)

@Composable
private fun CreateAccountLayout(
    lang: AppLang,
    fullName: String,
    husbandName: String,
    email: String,
    gmailVerifiedViaGoogle: Boolean,
    mobile: String,
    dob: String,
    password: String,
    confirmPassword: String,
    passwordVisible: Boolean,
    confirmPasswordVisible: Boolean,
    referralCode: String = "",
    inviteLookup: com.example.data.repository.InviteCodeLookupResult? = null,
    inviteLookupLoading: Boolean = false,
    termsAccepted: Boolean,
    isSigningIn: Boolean,
    authError: String?,
    onFullNameChange: (String) -> Unit,
    onHusbandNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onMobileChange: (String) -> Unit,
    onDobChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onToggleConfirmPasswordVisible: () -> Unit,
    onReferralCodeChange: (String) -> Unit = {},
    onTermsChange: (Boolean) -> Unit,
    onViewTerms: () -> Unit,
    onLangChange: (AppLang) -> Unit,
    onBack: () -> Unit,
    onPasswordSignUpClick: () -> Unit,
    onGoogleSignUpClick: () -> Unit,
    onSwitchToSignIn: () -> Unit
) {
    val context = LocalContext.current
    var ttsReady by remember { mutableStateOf(false) }
    var voiceActive by remember { mutableStateOf(true) }
    var hasAutoSpoken by remember { mutableStateOf(false) }
    var spokenUnder18Once by remember { mutableStateOf(false) }

    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    val speakBilingualSignupGuide: () -> Unit = {
        if (ttsReady) {
            voiceActive = true
            val hindiAdvisory =
                "नमस्ते! कृपया अपना नाम, पति का नाम और जन्म तिथि बहुत ध्यान से भरें। यदि आपका और आपके पति का नाम आपकी सभी मेडिकल रिपोर्ट से मेल नहीं खाएगा, तो आपकी रिपोर्ट का जवाब नहीं दिया जाएगा। आपकी सभी रिपोर्ट में आपका और पति का नाम एक जैसा होना चाहिए, इसलिए कृपया सही जानकारी भरें। यह ऐप केवल 18 वर्ष या उससे अधिक उम्र के लिए है।"
            val englishAdvisory =
                "Please fill your full name, husband name, and date of birth very carefully. If your name or husband name mismatches your medical reports, report responses will not be provided. Ensure both names match all your reports accurately. Users under 18 years are not accepted."
            runCatching {
                tts.language = Locale.forLanguageTag("hi-IN")
                tts.speak(hindiAdvisory, TextToSpeech.QUEUE_FLUSH, null, "signup_guide_hi")
                tts.language = Locale.forLanguageTag("en-IN")
                tts.speak(englishAdvisory, TextToSpeech.QUEUE_ADD, null, "signup_guide_en")
            }
        }
    }

    // Automatically start Hindi + English Voice guidance when Sign-Up page opens
    LaunchedEffect(ttsReady) {
        if (ttsReady && !hasAutoSpoken && voiceActive) {
            hasAutoSpoken = true
            speakBilingualSignupGuide()
        }
    }

    val calculatedAge = remember(dob) { DateUtilsCompat.calculateAgeYears(dob) }
    val isUnder18 = calculatedAge != null && calculatedAge < 18

    LaunchedEffect(isUnder18, calculatedAge) {
        if (isUnder18 && ttsReady && voiceActive && !spokenUnder18Once) {
            spokenUnder18Once = true
            runCatching {
                tts.language = Locale.forLanguageTag("hi-IN")
                tts.speak(
                    "यह एप्लिकेशन 18 वर्ष से कम उम्र स्वीकार नहीं करता है। कृपया 18 वर्ष के बाद दोबारा प्रयास करें।",
                    TextToSpeech.QUEUE_FLUSH,
                    null,
                    "under18_hi"
                )
                tts.language = Locale.forLanguageTag("en-IN")
                tts.speak(
                    "This application does not accept users under 18 years. Please try again after turning 18.",
                    TextToSpeech.QUEUE_ADD,
                    null,
                    "under18_en"
                )
            }
        } else if (!isUnder18) {
            spokenUnder18Once = false
        }
    }

    CompositionLocalProvider(LocalContentColor provides DeepPlumInk) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.White, SoftLavenderBg.copy(alpha = 0.65f), Color.White)
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to sign in",
                        tint = DeepPlumInk
                    )
                }
                LanguageTogglePill(currentLang = lang, onToggle = onLangChange)
            }

            AuthBrandEmblem(sizeDp = 78)

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Maa See Care",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = RoyalPurpleDeep
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = tr(lang, "Create Your Account", "अपना खाता बनाएं"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = DeepPlumInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = tr(lang, "Join our caring community", "हमारे देखभाल परिवार से जुड़ें"),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedPlum,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(12.dp))

            // Hindi + English Voice Advisory Banner
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftLavenderBg,
                border = BorderStroke(1.dp, RoyalPurpleAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().testTag("signup_voice_advisory_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (voiceActive) {
                                voiceActive = false
                                runCatching { tts.stop() }
                            } else {
                                speakBilingualSignupGuide()
                            }
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (voiceActive) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle signup voice guidance",
                            tint = RoyalPurpleAccent
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr(
                                lang,
                                "Important Name & DOB Voice Guide (Hindi + English)",
                                "ज़रूरी सूचना (हिंदी व अंग्रेज़ी वॉयस गाइड)"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = RoyalPurpleDeep
                        )
                        Text(
                            text = tr(
                                lang,
                                "Fill your & husband's name carefully matching your medical reports; mismatched names will not get report analysis responses.",
                                "अपना व पति का नाम सभी मेडिकल रिपोर्ट के अनुसार सही भरें; नाम मेल न खाने पर रिपोर्ट का जवाब नहीं दिया जाएगा।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepPlumInk
                        )
                    }
                    TextButton(onClick = speakBilingualSignupGuide) {
                        Text(tr(lang, "Replay", "सुनें"), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (gmailVerifiedViaGoogle && email.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VerifiedGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VerifiedGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth().testTag("signup_gmail_verified_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = "Gmail Verified", tint = VerifiedGreen, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(lang, "Gmail Verified & Auto-Filled ✓", "Gmail सत्यापित व स्वतः भरा गया ✓"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = VerifiedGreen
                            )
                            Text(email, style = MaterialTheme.typography.bodySmall, color = DeepPlumInk)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            val fieldColors = authHighContrastFieldColors()

            OutlinedTextField(
                value = fullName,
                onValueChange = onFullNameChange,
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = "Full Name icon", tint = MutedPlum) },
                label = { Text(tr(lang, "Full Name (Match Medical Reports) *", "पूरा नाम (रिपोर्ट के अनुसार) *")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("pre_signup_full_name")
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = husbandName,
                onValueChange = onHusbandNameChange,
                leadingIcon = { Icon(Icons.Outlined.FamilyRestroom, contentDescription = "Husband Name icon", tint = MutedPlum) },
                label = { Text(tr(lang, "Husband / Spouse Name (Match Reports) *", "पति का नाम (रिपोर्ट के अनुसार) *")) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("pre_signup_husband_name")
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = "Email icon", tint = MutedPlum) },
                label = { Text(tr(lang, "Gmail / Email Address *", "Gmail / ईमेल पता *")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("pre_signup_email")
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = mobile,
                onValueChange = onMobileChange,
                leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = "Mobile Number icon", tint = MutedPlum) },
                label = { Text(tr(lang, "Mobile Number *", "मोबाइल नंबर *")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("pre_signup_mobile")
            )

            Spacer(Modifier.height(10.dp))

            IsoDatePickerField(
                value = dob,
                onValueChange = onDobChange,
                label = tr(lang, "Date of Birth (YYYY-MM-DD, 18+ Only) *", "जन्म तिथि (YYYY-MM-DD, 18+ आयु) *"),
                lang = lang,
                allowBlank = true,
                testTag = "pre_signup_dob",
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (calculatedAge != null) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isUnder18) AlertCrimson.copy(alpha = 0.12f) else VerifiedGreen.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, if (isUnder18) AlertCrimson else VerifiedGreen.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().testTag("signup_age_status_badge")
                ) {
                    Text(
                        text = if (isUnder18) {
                            tr(
                                lang,
                                "Calculated Age: $calculatedAge yrs — Under 18 NOT Accepted! This application does not accept users under 18. Please try again after turning 18.",
                                "गणित आयु: $calculatedAge वर्ष — 18 वर्ष से कम मान्य नहीं! यह ऐप 18 से कम उम्र को स्वीकार नहीं करता है, कृपया 18 के बाद दोबारा प्रयास करें।"
                            )
                        } else {
                            tr(
                                lang,
                                "Calculated Age: $calculatedAge years ✓ (18+ Eligible)",
                                "गणित आयु: $calculatedAge वर्ष ✓ (18+ मान्य)"
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnder18) AlertCrimson else VerifiedGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = password,
                onValueChange = onPasswordChange,
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = "Password icon", tint = MutedPlum) },
                trailingIcon = {
                    IconButton(onClick = onTogglePasswordVisible) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = MutedPlum
                        )
                    }
                },
                label = { Text(tr(lang, "Password (min 8 chars) *", "पासवर्ड (कम से कम 8 अक्षर) *")) },
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("pre_signup_password")
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = onConfirmPasswordChange,
                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = "Confirm Password icon", tint = MutedPlum) },
                trailingIcon = {
                    IconButton(onClick = onToggleConfirmPasswordVisible) {
                        Icon(
                            imageVector = if (confirmPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (confirmPasswordVisible) "Hide confirm password" else "Show confirm password",
                            tint = MutedPlum
                        )
                    }
                },
                label = { Text(tr(lang, "Confirm Password *", "पासवर्ड की पुष्टि करें *")) },
                isError = confirmPassword.isNotEmpty() && password != confirmPassword,
                supportingText = if (confirmPassword.isNotEmpty() && password != confirmPassword) {
                    { Text(tr(lang, "Passwords do not match", "पासवर्ड मेल नहीं खा रहे"), color = AlertCrimson) }
                } else null,
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("pre_signup_confirm_password")
            )

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = referralCode,
                onValueChange = onReferralCodeChange,
                leadingIcon = { Icon(Icons.Filled.VerifiedUser, contentDescription = "Invite Code icon", tint = MutedPlum) },
                label = { Text(tr(lang, "Enter Invite Code (Optional)", "इनवाइट कोड दर्ज करें (वैकल्पिक)")) },
                placeholder = { Text("e.g. MSC2700001 or DRMEERA10") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("pre_signup_referral_code")
            )

            if (inviteLookupLoading && referralCode.trim().length >= 4) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(lang, "Checking invite code...", "इनवाइट कोड जांचा जा रहा है..."),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedPlum,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).testTag("invite_code_lookup_loading")
                )
            } else if (inviteLookup != null && inviteLookup.checked && referralCode.trim().length >= 4) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (inviteLookup.valid) VerifiedGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                    border = BorderStroke(
                        1.dp,
                        if (inviteLookup.valid) VerifiedGreen.copy(alpha = 0.55f) else MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("invite_code_lookup_banner")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(
                            text = if (inviteLookup.valid) {
                                if (inviteLookup.isDoctorCode) {
                                    tr(
                                        lang,
                                        "✓ Referred by: ${inviteLookup.ownerName}${if (inviteLookup.clinicName.isNotBlank()) " (${inviteLookup.clinicName})" else ""}",
                                        "✓ रेफर करने वाले: ${inviteLookup.ownerName}${if (inviteLookup.clinicName.isNotBlank()) " (${inviteLookup.clinicName})" else ""}"
                                    )
                                } else {
                                    tr(
                                        lang,
                                        "✓ Invited by: ${inviteLookup.ownerName} (${inviteLookup.code})",
                                        "✓ इनवाइट करने वाले: ${inviteLookup.ownerName} (${inviteLookup.code})"
                                    )
                                }
                            } else {
                                tr(
                                    lang,
                                    inviteLookup.message.ifBlank { "Invite code not found." },
                                    if (inviteLookup.message.contains("offline", true)) inviteLookup.message else "यह इनवाइट कोड नहीं मिला।"
                                )
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (inviteLookup.valid) VerifiedGreen else MaterialTheme.colorScheme.error
                        )
                        if (inviteLookup.valid && inviteLookup.friendWelcomeDiscountInr > 0) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tr(
                                    lang,
                                    "🎁 Welcome Bonus: ₹${inviteLookup.friendWelcomeDiscountInr} off on your plan!",
                                    "🎁 वेलकम बोनस: आपके प्लान पर ₹${inviteLookup.friendWelcomeDiscountInr} की छूट!"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepPlumInk
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = onTermsChange,
                    colors = CheckboxDefaults.colors(checkedColor = RoyalPurpleAccent),
                    modifier = Modifier.testTag("pre_signup_terms")
                )
                Text(
                    text = tr(
                        lang,
                        "I confirm I am 18+ and agree to the Terms & Conditions, Privacy Policy & DPDP Rules (2025/2027).",
                        "मैं पुष्टि करती हूँ कि मेरी आयु 18+ है और मैं सहमति, गोपनीयता नीति व DPDP नियम (2025/2027) से सहमत हूँ।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepPlumInk,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onViewTerms() }
                )
            }

            Row(
                horizontalArrangement = Arrangement.Start,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = onViewTerms,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("pre_signup_read_policy_btn")
                ) {
                    Text(
                        text = tr(
                            lang,
                            "Read Full Privacy Policy, DPDP Rules (2027) & Consent Terms",
                            "पूरी गोपनीयता नीति, DPDP नियम (2027) व सहमति पढ़ें"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalPurpleAccent
                    )
                }
            }

            if (!authError.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                AuthErrorBanner(authError)
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onPasswordSignUpClick,
                enabled = !isSigningIn && !isUnder18,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("password_signup_button")
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = tr(lang, "Create Account", "खाता बनाएं (Sign Up)"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (!gmailVerifiedViaGoogle) {
                OutlinedButton(
                    onClick = onGoogleSignUpClick,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, LavenderBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("google_signin_signup_button")
                ) {
                    Text(
                        text = tr(lang, "Verify Gmail with Google First", "पहले Google से Gmail सत्यापित करें"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = RoyalPurpleDeep
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            TextButton(
                onClick = onSwitchToSignIn,
                modifier = Modifier.heightIn(min = 48.dp).testTag("go_to_signin_link")
            ) {
                Text(
                    text = tr(lang, "Already have an account? Sign In", "पहले से खाता है? साइन इन करें"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RoyalPurpleAccent,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
    }
}

@Composable
private fun AuthBrandEmblem(sizeDp: Int) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, LavenderBorder),
        modifier = Modifier.size(sizeDp.dp)
    ) {
        AsyncImage(
            model = R.drawable.img_maa_see_care_logo,
            contentDescription = "Maa See Care Emblem",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        )
    }
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
}
