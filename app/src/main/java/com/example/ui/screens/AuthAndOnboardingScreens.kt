package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BabyChangingStation
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PregnantWoman
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLang
import com.example.core.PolicyDocumentTab
import com.example.core.tr
import com.example.data.model.DateUtilsCompat
import com.example.data.model.FertilityAndTreatmentCatalog
import com.example.data.model.JourneyProfile
import com.example.data.model.JourneyType
import com.example.data.model.PregnancyCatalog
import com.example.data.model.UserProfile
import com.example.data.repository.AiCareRepository
import com.example.data.repository.JourneyAutoDetectResult
import com.example.ui.components.IsoDatePickerField
import com.example.ui.components.JourneyAutoDetectDialog
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.PrivacyPolicyAndDpdpDialog
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.RoyalPurpleAccent
import com.example.ui.theme.VerifiedGreen

@Composable
fun OnboardingWizardScreen(
    uid: String,
    defaultEmail: String,
    defaultName: String,
    lang: AppLang,
    onLangChange: (AppLang) -> Unit,
    pendingDraft: PendingSignupDraft = PendingSignupDraft(),
    existingProfile: UserProfile? = null,
    onDetectJourneyFromReport: (suspend (List<Bitmap>, String) -> Result<JourneyAutoDetectResult>)? = null,
    onSubmit: (UserProfile, JourneyProfile) -> Unit,
    isSubmitting: Boolean = false,
    submitError: String? = null
) {
    val fallbackAiRepo = remember { AiCareRepository() }
    val hasPrefilledProfile = existingProfile != null &&
        existingProfile.fullName.isNotBlank() &&
        (DateUtilsCompat.calculateAgeYears(existingProfile.dateOfBirth) ?: 0) >= 18 &&
        existingProfile.consentAccepted

    var step by remember {
        mutableIntStateOf(if (hasPrefilledProfile || pendingDraft.hasBasicSignupFields) 2 else 1)
    }

    // Step 1: Account & Personal Details
    var fullName by remember {
        mutableStateOf(
            existingProfile?.fullName?.takeIf { it.isNotBlank() }
                ?: pendingDraft.fullName.ifBlank { defaultName }
        )
    }
    var spouseName by remember {
        mutableStateOf(
            existingProfile?.spouseName?.takeIf { it.isNotBlank() }
                ?: pendingDraft.spouseName
        )
    }
    var mobile by remember {
        mutableStateOf(
            existingProfile?.mobileNumber?.takeIf { it.isNotBlank() }
                ?: pendingDraft.mobileNumber
        )
    }
    var email by remember {
        mutableStateOf(
            existingProfile?.email?.takeIf { it.isNotBlank() }
                ?: defaultEmail.ifBlank { pendingDraft.email }
        )
    }
    var dob by remember {
        mutableStateOf(
            existingProfile?.dateOfBirth?.takeIf { it.isNotBlank() }
                ?: pendingDraft.dateOfBirth
        )
    }
    var emergencyContact by remember { mutableStateOf(existingProfile?.emergencyContact.orEmpty()) }
    var termsAccepted by remember {
        mutableStateOf(existingProfile?.consentAccepted == true || pendingDraft.termsAccepted)
    }
    var aiVoiceConsent by remember { mutableStateOf(true) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Step 2: Journey Selection
    var selectedJourney by remember { mutableStateOf(JourneyType.PREGNANT) }
    var showAutoDetectDialog by remember { mutableStateOf(false) }
    var autoDetectedBadgeText by remember { mutableStateOf<String?>(null) }

    // Step 3: Journey-Specific Fields
    // Pregnant
    var pregLmp by remember { mutableStateOf(DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -175)) }
    var pregType by remember { mutableStateOf("Single") }
    var firstPregnancy by remember { mutableStateOf(true) }
    var prevDeliveryInfo by remember { mutableStateOf("") }
    var heightCm by remember { mutableStateOf("") }
    var doctorName by remember { mutableStateOf("") }
    var hospitalName by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("") }
    var bloodGroupExpanded by remember { mutableStateOf(false) }
    var conditions by remember { mutableStateOf("") }
    var medicines by remember { mutableStateOf("") }
    var allergies by remember { mutableStateOf("") }

    // Trying to Conceive
    var ttcLmp by remember { mutableStateOf(DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -10)) }
    var cycleLength by remember { mutableStateOf("28") }
    var periodDuration by remember { mutableStateOf("5") }
    var cycleRegular by remember { mutableStateOf(true) }
    var tryingDuration by remember { mutableStateOf("") }
    var prevEval by remember { mutableStateOf("") }
    var prevTreat by remember { mutableStateOf("") }
    var prevSurgeries by remember { mutableStateOf("") }
    var partnerName by remember { mutableStateOf("") }
    var partnerDob by remember { mutableStateOf("") }
    var partnerSharingConsent by remember { mutableStateOf(false) }

    // IUI / IVF
    var treatmentType by remember { mutableStateOf("IVF") }
    var firstTreatment by remember { mutableStateOf(true) }
    var currentStage by remember { mutableStateOf("Initial Consultation") }
    var treatmentStartDate by remember { mutableStateOf(DateUtilsCompat.todayIso()) }
    var prevTreatmentHistory by remember { mutableStateOf("") }

    // Postpartum
    var deliveryDate by remember { mutableStateOf(DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -7)) }
    var deliveryType by remember { mutableStateOf("Vaginal") }
    var babyName by remember { mutableStateOf("") }
    var babyBirthWeight by remember { mutableStateOf("") }
    var feedingMethod by remember { mutableStateOf("Breastfeeding") }
    var recoveryNotes by remember { mutableStateOf("") }

    if (step > 1) {
        BackHandler { step -= 1 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (step > 1) {
                    IconButton(onClick = { step -= 1 }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Text(
                    text = tr(lang, "Setup Step $step of 3", "सेटअप चरण $step / 3"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LanguageTogglePill(currentLang = lang, onToggle = onLangChange)
        }

        Spacer(Modifier.height(14.dp))

        when (step) {
            1 -> {
                Text(
                    text = tr(lang, "Complete Your Sign Up", "अपना साइन-अप पूरा करें"),
                    style = MaterialTheme.typography.headlineMedium
                )
                if (defaultEmail.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VerifiedGreen.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, VerifiedGreen.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().testTag("gmail_verified_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MarkEmailRead,
                                contentDescription = "Gmail Verified",
                                tint = VerifiedGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(lang, "Gmail Verified Successfully", "Gmail सफलतापूर्वक सत्यापित हो गया"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = VerifiedGreen
                                )
                                Text(
                                    text = defaultEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(tr(lang, "Full Name *", "पूरा नाम *")) },
                    modifier = Modifier.fillMaxWidth().testTag("signup_full_name")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = spouseName,
                    onValueChange = { spouseName = it },
                    label = { Text(tr(lang, "Spouse / Partner Name", "पति / पार्टनर का नाम")) },
                    modifier = Modifier.fillMaxWidth().testTag("signup_spouse_name")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                    label = { Text(tr(lang, "Mobile Number *", "मोबाइल नंबर *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("signup_mobile")
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(tr(lang, "Email Address *", "ईमेल पता *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("signup_email")
                )
                Spacer(Modifier.height(10.dp))
                IsoDatePickerField(
                    value = dob,
                    onValueChange = { dob = it },
                    label = tr(lang, "Date of Birth (YYYY-MM-DD, 18+ Only) *", "जन्म तिथि (YYYY-MM-DD, 18+ आयु) *"),
                    lang = lang,
                    allowBlank = true,
                    testTag = "signup_dob",
                    modifier = Modifier.fillMaxWidth()
                )
                val step1Age = remember(dob) { DateUtilsCompat.calculateAgeYears(dob) }
                if (step1Age != null) {
                    Spacer(Modifier.height(6.dp))
                    val under18 = step1Age < 18
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (under18) MaterialTheme.colorScheme.errorContainer else VerifiedGreen.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (under18) {
                                tr(
                                    lang,
                                    "Age: $step1Age yrs — This app does not accept users under 18. Please try again after turning 18.",
                                    "आयु: $step1Age वर्ष — यह ऐप 18 वर्ष से कम उम्र स्वीकार नहीं करता है, कृपया 18 के बाद प्रयास करें।"
                                )
                            } else {
                                tr(lang, "Calculated Age: $step1Age years ✓ (18+ Eligible)", "आयु: $step1Age वर्ष ✓ (18+ मान्य)")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (under18) MaterialTheme.colorScheme.onErrorContainer else VerifiedGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text(tr(lang, "Emergency Contact", "आपातकालीन संपर्क")) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = termsAccepted,
                        onCheckedChange = { termsAccepted = it },
                        modifier = Modifier.testTag("signup_terms_checkbox")
                    )
                    Text(
                        text = tr(
                            lang,
                            "I confirm I am 18+ (parent/guardian if entering newborn data) and agree to Terms, Privacy Policy & DPDP Rules (2025/2027).",
                            "मैं पुष्टि करती हूँ कि मेरी आयु 18+ है (शिशु डेटा हेतु अभिभावक) और मैं नियम, गोपनीयता नीति व DPDP नियम (2025/2027) से सहमत हूँ।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showPolicyDialog = true }
                    )
                }
                TextButton(
                    onClick = { showPolicyDialog = true },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("onboarding_read_policy_btn")
                ) {
                    Text(
                        tr(
                            lang,
                            "Read Full Privacy Policy, DPDP Rules (2027) & Medical Safety",
                            "पूरी गोपनीयता नीति, DPDP नियम (2027) व सुरक्षा नियम पढ़ें"
                        )
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = aiVoiceConsent,
                        onCheckedChange = { aiVoiceConsent = it }
                    )
                    Text(
                        text = tr(
                            lang,
                            "Enable AI Voice Assistant guidance & consented memory (withdrawable anytime in Settings).",
                            "AI वॉयस असिस्टेंट और सहमति-आधारित मेमोरी सक्रिय करें (Settings में कभी भी बंद कर सकती हैं)।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (!validationError.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = {
                        val digits = mobile.filter { it.isDigit() }
                        val parsedAge = DateUtilsCompat.calculateAgeYears(dob.trim())
                        when {
                            fullName.isBlank() -> validationError = tr(lang, "Please enter your full name.", "कृपया अपना पूरा नाम लिखें।")
                            spouseName.isBlank() -> validationError = tr(lang, "Please enter spouse/husband name matching your reports.", "कृपया रिपोर्ट के अनुसार पति का नाम लिखें।")
                            digits.length < 10 -> validationError = tr(lang, "Please enter a valid 10-digit mobile number.", "कृपया सही 10 अंकों का मोबाइल नंबर लिखें।")
                            !email.contains("@") -> validationError = tr(lang, "Please enter a valid email address.", "कृपया सही ईमेल पता लिखें।")
                            dob.isBlank() || parsedAge == null -> validationError = tr(lang, "Please select a valid Date of Birth (YYYY-MM-DD).", "कृपया सही जन्म तिथि (YYYY-MM-DD) चुनें।")
                            parsedAge < 18 -> validationError = tr(lang, "This application does not accept users under 18. Please try again after turning 18.", "यह एप्लिकेशन 18 वर्ष से कम उम्र स्वीकार नहीं करता है। कृपया 18 वर्ष के बाद दोबारा प्रयास करें।")
                            !termsAccepted -> validationError = tr(lang, "Please accept Terms & Privacy Policy.", "कृपया नियम व गोपनीयता नीति स्वीकार करें।")
                            else -> {
                                validationError = null
                                step = 2
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("onboarding_next_step1")
                ) {
                    Text(tr(lang, "Select Your Journey", "अपनी यात्रा चुनें"))
                }
            }

            2 -> {
                Text(
                    text = tr(lang, "Choose Your Healthcare Journey", "अपनी स्वास्थ्य यात्रा चुनें"),
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tr(
                        lang,
                        "Your dashboard, questions, AI assistant, and reminders adapt specifically to this stage.",
                        "आपका डैशबोर्ड, सवाल, AI सहायक और रिमाइंडर इसी चरण के अनुसार बदलेंगे।"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))

                // Prominent 5th Option: Smart "I'm Not Sure — Detect from My Report"
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = BrandIndigo.copy(alpha = 0.08f)),
                    border = BorderStroke(1.5.dp, RoyalPurpleAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showAutoDetectDialog = true }
                        .testTag("journey_card_not_sure")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HelpOutline,
                            contentDescription = "I'm Not Sure — Detect from My Report",
                            tint = RoyalPurpleAccent,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = RoyalPurpleAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = tr(
                                        lang,
                                        "I'm Not Sure — Detect from My Report",
                                        "मुझे नहीं पता — मेरी रिपोर्ट देखकर बताएं"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalPurpleAccent
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = tr(
                                    lang,
                                    "Upload prescription/scan or answer 2 easy questions — AI picks & explains in Voice.",
                                    "पर्ची या रिपोर्ट अपलोड करें या 2 आसान सवाल चुनें — ऐप बोलकर सही प्लान चुनेगा।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                JourneyType.entries.forEach { journey ->
                    val isSelected = selectedJourney == journey
                    val icon = when (journey) {
                        JourneyType.PREGNANT -> Icons.Filled.PregnantWoman
                        JourneyType.CONCEIVE -> Icons.Filled.Favorite
                        JourneyType.IVF_IUI -> Icons.Filled.MedicalServices
                        JourneyType.POSTPARTUM -> Icons.Filled.BabyChangingStation
                    }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { selectedJourney = journey }
                            .testTag("journey_card_${journey.code.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = journey.label(lang),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(journey.label(lang), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    journey.subtitle(lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { step = 3 },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("onboarding_next_step2")
                ) {
                    Text(tr(lang, "Continue to ${selectedJourney.titleEn}", "आगे बढ़ें"))
                }
            }

            3 -> {
                Text(
                    text = selectedJourney.label(lang),
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr(
                        lang,
                        "Share what you know — optional fields can be skipped anytime.",
                        "जो जानकारी उपलब्ध हो वह भरें — वैकल्पिक फ़ील्ड आप छोड़ भी सकती हैं।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!autoDetectedBadgeText.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VerifiedGreen.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, VerifiedGreen.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_autodetect_prefill_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = VerifiedGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = autoDetectedBadgeText!!,
                                style = MaterialTheme.typography.labelMedium,
                                color = VerifiedGreen
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))

                when (selectedJourney) {
                    JourneyType.PREGNANT -> {
                        val calc = remember(pregLmp) { PregnancyCatalog.calculateProgress(pregLmp) }
                        IsoDatePickerField(
                            value = pregLmp,
                            onValueChange = { pregLmp = it },
                            label = tr(lang, "Last Menstrual Period (YYYY-MM-DD)", "आखिरी पीरियड की तारीख (LMP)"),
                            lang = lang,
                            testTag = "onboarding_preg_lmp",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr(
                                    lang,
                                    "Auto-calculated: Week ${calc.currentWeek}, Day ${calc.currentDayOfWeek} • Estimated EDD: ${DateUtilsCompat.formatDisplay(calc.computedEddDate)}",
                                    "अनुमानित सप्ताह: ${calc.currentWeek} (दिन ${calc.currentDayOfWeek}) • संभावित डिलीवरी (EDD): ${DateUtilsCompat.formatDisplay(calc.computedEddDate)}"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(tr(lang, "Pregnancy Type", "गर्भावस्था का प्रकार"), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Single", "Twins", "Not Sure").forEach { option ->
                                FilterChip(
                                    selected = pregType == option,
                                    onClick = { pregType = option },
                                    label = { Text(option) }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = firstPregnancy, onCheckedChange = { firstPregnancy = it })
                            Spacer(Modifier.width(8.dp))
                            Text(tr(lang, "First pregnancy", "पहली गर्भावस्था"))
                        }
                        if (!firstPregnancy) {
                            OutlinedTextField(
                                value = prevDeliveryInfo,
                                onValueChange = { prevDeliveryInfo = it },
                                label = { Text(tr(lang, "Previous delivery info (optional)", "पिछले प्रसव की जानकारी (वैकल्पिक)")) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        OutlinedTextField(
                            value = heightCm,
                            onValueChange = { heightCm = it },
                            label = { Text(tr(lang, "Height in cm (optional)", "लंबाई सेमी में (वैकल्पिक)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    JourneyType.CONCEIVE -> {
                        IsoDatePickerField(
                            value = ttcLmp,
                            onValueChange = { ttcLmp = it },
                            label = tr(lang, "Last Menstrual Period (YYYY-MM-DD)", "आखिरी पीरियड की तारीख (LMP)"),
                            lang = lang,
                            testTag = "onboarding_ttc_lmp",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = cycleLength,
                                onValueChange = { cycleLength = it.filter(Char::isDigit).take(2) },
                                label = { Text(tr(lang, "Cycle Length (days)", "साइकिल अवधि (दिन)")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = periodDuration,
                                onValueChange = { periodDuration = it.filter(Char::isDigit).take(2) },
                                label = { Text(tr(lang, "Period Days", "पीरियड दिन")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = cycleRegular, onCheckedChange = { cycleRegular = it })
                            Spacer(Modifier.width(8.dp))
                            Text(tr(lang, "Regular cycle", "नियमित पीरियड साइकिल"))
                        }
                        OutlinedTextField(
                            value = tryingDuration,
                            onValueChange = { tryingDuration = it },
                            label = { Text(tr(lang, "Trying duration (e.g., 6 months)", "प्रयास की अवधि (जैसे 6 माह)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = prevEval,
                            onValueChange = { prevEval = it },
                            label = { Text(tr(lang, "Previous fertility evaluation (optional)", "पिछली फर्टिलिटी जांच (वैकल्पिक)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = prevTreat,
                            onValueChange = { prevTreat = it },
                            label = { Text(tr(lang, "Previous fertility treatment (optional)", "पिछला उपचार (वैकल्पिक)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = prevSurgeries,
                            onValueChange = { prevSurgeries = it },
                            label = { Text(tr(lang, "Previous surgeries (optional)", "पिछली सर्जरी (वैकल्पिक)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = partnerName,
                            onValueChange = { partnerName = it },
                            label = { Text(tr(lang, "Partner Name (optional)", "पार्टनर का नाम (वैकल्पिक)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = partnerSharingConsent,
                                onCheckedChange = { partnerSharingConsent = it }
                            )
                            Text(
                                tr(lang, "Consent for consented partner record sharing", "सहमति से पार्टनर रिकॉर्ड साझा करने की अनुमति"),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    JourneyType.IVF_IUI -> {
                        val availableStages = remember(treatmentType) {
                            FertilityAndTreatmentCatalog.stagesFor(treatmentType)
                        }
                        Text(tr(lang, "Treatment Type", "उपचार का प्रकार"), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("IUI", "IVF", "FET").forEach { option ->
                                FilterChip(
                                    selected = treatmentType == option,
                                    onClick = {
                                        treatmentType = option
                                        currentStage = FertilityAndTreatmentCatalog.stagesFor(option).first().titleEn
                                    },
                                    label = { Text(option) },
                                    modifier = Modifier.testTag("onboarding_protocol_${option.lowercase()}")
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = firstTreatment, onCheckedChange = { firstTreatment = it })
                            Spacer(Modifier.width(8.dp))
                            Text(tr(lang, "First treatment cycle", "पहला उपचार चक्र"))
                        }
                        Text(tr(lang, "Current Treatment Stage", "वर्तमान उपचार चरण"), style = MaterialTheme.typography.labelLarge)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            availableStages.forEach { st ->
                                FilterChip(
                                    selected = currentStage == st.titleEn,
                                    onClick = { currentStage = st.titleEn },
                                    label = { Text("${st.order}. ${st.localizedTitle(lang)}", maxLines = 1) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        IsoDatePickerField(
                            value = treatmentStartDate,
                            onValueChange = { treatmentStartDate = it },
                            label = tr(lang, "Treatment Start Date (YYYY-MM-DD)", "शुरुआत की तारीख"),
                            lang = lang,
                            testTag = "onboarding_ivf_start_date",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = prevTreatmentHistory,
                            onValueChange = { prevTreatmentHistory = it },
                            label = { Text(tr(lang, "Previous IUI/IVF history (optional)", "पिछले उपचार की जानकारी (वैकल्पिक)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    JourneyType.POSTPARTUM -> {
                        IsoDatePickerField(
                            value = deliveryDate,
                            onValueChange = { deliveryDate = it },
                            label = tr(lang, "Delivery Date (YYYY-MM-DD)", "प्रसव की तारीख (YYYY-MM-DD)"),
                            lang = lang,
                            testTag = "onboarding_pp_delivery_date",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(tr(lang, "Delivery Type", "प्रसव का प्रकार"), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Vaginal", "C-section", "Other").forEach { option ->
                                FilterChip(
                                    selected = deliveryType == option,
                                    onClick = { deliveryType = option },
                                    label = { Text(option) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = babyName,
                            onValueChange = { babyName = it },
                            label = { Text(tr(lang, "Baby Name / Nickname (optional)", "बेबी का नाम (वैकल्पिक)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = babyBirthWeight,
                            onValueChange = { babyBirthWeight = it },
                            label = { Text(tr(lang, "Birth Weight in kg (optional)", "जन्म के समय वजन किग्रा (वैकल्पिक)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(tr(lang, "Feeding Method", "फीडिंग का तरीका"), style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Breastfeeding", "Bottle / Formula", "Mixed").forEach { option ->
                                FilterChip(
                                    selected = feedingMethod == option,
                                    onClick = { feedingMethod = option },
                                    label = { Text(option) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = recoveryNotes,
                            onValueChange = { recoveryNotes = it },
                            label = { Text(tr(lang, "Mother recovery notes (optional)", "माँ की रिकवरी नोट्स (वैकल्पिक)")) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = doctorName,
                    onValueChange = { doctorName = it },
                    label = { Text(tr(lang, "Doctor Name (optional)", "डॉक्टर का नाम (वैकल्पिक)")) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = hospitalName,
                    onValueChange = { hospitalName = it },
                    label = { Text(tr(lang, "Hospital / Clinic (optional)", "अस्पताल / क्लिनिक (वैकल्पिक)")) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedTextField(
                            value = bloodGroup,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(tr(lang, "Blood Group", "ब्लड ग्रुप")) },
                            trailingIcon = {
                                TextButton(onClick = { bloodGroupExpanded = true }) { Text("▼") }
                            },
                            modifier = Modifier.fillMaxWidth().clickable { bloodGroupExpanded = true }
                        )
                        DropdownMenu(
                            expanded = bloodGroupExpanded,
                            onDismissRequest = { bloodGroupExpanded = false }
                        ) {
                            listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "Not known").forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        bloodGroup = if (option == "Not known") "" else option
                                        bloodGroupExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = allergies,
                        onValueChange = { allergies = it },
                        label = { Text(tr(lang, "Allergies", "एलर्जी")) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = conditions,
                    onValueChange = { conditions = it },
                    label = { Text(tr(lang, "Existing Medical Conditions (optional)", "मौजूदा स्वास्थ्य समस्या (वैकल्पिक)")) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = medicines,
                    onValueChange = { medicines = it },
                    label = { Text(tr(lang, "Current Prescribed Medicines (optional)", "वर्तमान दवाइयां (वैकल्पिक)")) },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(20.dp))
                val step3Valid = when (selectedJourney) {
                    JourneyType.PREGNANT -> DateUtilsCompat.parseIso(pregLmp.trim()) != null
                    JourneyType.CONCEIVE -> DateUtilsCompat.parseIso(ttcLmp.trim()) != null
                    JourneyType.IVF_IUI -> DateUtilsCompat.parseIso(treatmentStartDate.trim()) != null
                    JourneyType.POSTPARTUM -> DateUtilsCompat.parseIso(deliveryDate.trim()) != null
                }
                Button(
                    enabled = step3Valid && !isSubmitting,
                    onClick = {
                        val edd = if (selectedJourney == JourneyType.PREGNANT) {
                            PregnancyCatalog.calculateProgress(pregLmp.trim()).computedEddDate
                        } else ""
                        val preservedAccountId = existingProfile?.accountId?.takeIf { it.isNotBlank() }
                            ?: pendingDraft.accountId
                        val preservedReferral = existingProfile?.referralCode?.takeIf { it.isNotBlank() }
                            ?: pendingDraft.referralCode
                        val userProfile = UserProfile(
                            userId = uid,
                            accountId = preservedAccountId,
                            fullName = fullName,
                            spouseName = spouseName,
                            mobileNumber = mobile,
                            email = email,
                            dateOfBirth = dob,
                            activeJourney = selectedJourney.code,
                            language = lang.code,
                            membershipTier = "STANDARD",
                            unlockedJourneys = "",
                            activePlanId = "",
                            planActivatedAt = "",
                            consentAccepted = termsAccepted,
                            aiVoiceConsent = aiVoiceConsent,
                            partnerSharingConsent = partnerSharingConsent,
                            voiceLanguage = lang.code,
                            babyNickname = babyName,
                            emergencyContact = emergencyContact,
                            referralCode = preservedReferral,
                            onboardingCompleted = true
                        )
                        val journeyProfile = JourneyProfile(
                            userId = uid,
                            journeyType = selectedJourney.code,
                            status = "ACTIVE",
                            doctorName = doctorName,
                            hospitalName = hospitalName,
                            bloodGroup = bloodGroup,
                            medicalConditions = conditions,
                            currentMedicines = medicines,
                            allergies = allergies,
                            lmpDate = if (selectedJourney == JourneyType.PREGNANT) pregLmp else ttcLmp,
                            eddDate = edd,
                            pregnancyType = pregType,
                            firstPregnancy = firstPregnancy,
                            previousDeliveryInfo = prevDeliveryInfo,
                            heightCm = heightCm,
                            cycleLengthDays = cycleLength.toLongOrNull() ?: 28L,
                            periodDurationDays = periodDuration.toLongOrNull() ?: 5L,
                            cycleRegular = cycleRegular,
                            tryingDuration = tryingDuration,
                            previousEvaluation = prevEval,
                            previousTreatment = prevTreat,
                            previousSurgeries = prevSurgeries,
                            partnerName = partnerName.ifBlank { spouseName },
                            partnerDob = partnerDob,
                            partnerAccessEnabled = partnerSharingConsent,
                            treatmentType = treatmentType,
                            firstTreatment = firstTreatment,
                            currentStage = currentStage,
                            treatmentStartDate = treatmentStartDate,
                            previousTreatmentHistory = prevTreatmentHistory,
                            deliveryDate = deliveryDate,
                            deliveryType = deliveryType,
                            babyDob = deliveryDate,
                            babyBirthWeightKg = babyBirthWeight,
                            babyCurrentWeightKg = babyBirthWeight,
                            babyName = babyName,
                            feedingMethod = feedingMethod,
                            recoveryNotes = recoveryNotes
                        )
                        onSubmit(userProfile, journeyProfile)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurpleAccent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("onboarding_complete_button")
                ) {
                    if (isSubmitting) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tr(lang, "Saving your details...", "आपकी जानकारी सेव हो रही है..."),
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    } else {
                        Text(
                            text = tr(lang, "Complete Setup & Open Dashboard", "सेटअप पूरा करें"),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                if (!submitError.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = submitError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_submit_error")
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showPolicyDialog) {
        PrivacyPolicyAndDpdpDialog(
            lang = lang,
            initialTab = PolicyDocumentTab.PRIVACY_POLICY,
            onDismiss = { showPolicyDialog = false }
        )
    }

    if (showAutoDetectDialog) {
        JourneyAutoDetectDialog(
            lang = lang,
            onAnalyzeReport = { bitmaps, rawText ->
                if (onDetectJourneyFromReport != null) {
                    onDetectJourneyFromReport(bitmaps, rawText)
                } else {
                    try {
                        Result.success(fallbackAiRepo.detectJourneyFromReport(bitmaps, rawText))
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                }
            },
            onConfirmDetected = { detected ->
                selectedJourney = detected.detectedJourney
                if (detected.doctorName.isNotBlank()) doctorName = detected.doctorName
                if (detected.hospitalName.isNotBlank()) hospitalName = detected.hospitalName
                when (detected.detectedJourney) {
                    JourneyType.PREGNANT -> {
                        if (detected.lmpDate.isNotBlank() && DateUtilsCompat.parseIso(detected.lmpDate) != null) {
                            pregLmp = detected.lmpDate
                        } else if (detected.gestationalWeeks > 0) {
                            pregLmp = DateUtilsCompat.addDaysIso(DateUtilsCompat.todayIso(), -(detected.gestationalWeeks * 7))
                        }
                    }
                    JourneyType.CONCEIVE -> {
                        if (detected.lmpDate.isNotBlank() && DateUtilsCompat.parseIso(detected.lmpDate) != null) {
                            ttcLmp = detected.lmpDate
                        }
                    }
                    JourneyType.IVF_IUI -> {
                        if (detected.treatmentType in listOf("IUI", "IVF", "FET")) {
                            treatmentType = detected.treatmentType
                        }
                        if (detected.currentStage.isNotBlank()) {
                            currentStage = detected.currentStage
                        } else {
                            currentStage = FertilityAndTreatmentCatalog.stagesFor(treatmentType).first().titleEn
                        }
                    }
                    JourneyType.POSTPARTUM -> {
                        if (detected.deliveryDate.isNotBlank() && DateUtilsCompat.parseIso(detected.deliveryDate) != null) {
                            deliveryDate = detected.deliveryDate
                        }
                    }
                }
                autoDetectedBadgeText = tr(
                    lang,
                    "Auto-selected ${detected.detectedJourney.titleEn} from your report",
                    "रिपोर्ट से '${detected.detectedJourney.titleHi}' चुना गया"
                )
                showAutoDetectDialog = false
                step = 3
            },
            onDismiss = { showAutoDetectDialog = false }
        )
    }
}
