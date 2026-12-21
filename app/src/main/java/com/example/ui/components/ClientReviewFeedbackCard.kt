package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AppLang
import com.example.core.tr
import com.example.data.model.JourneyType
import com.example.data.repository.ClientReviewPayload
import com.example.data.repository.ReviewsRepository
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.WellnessSage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private data class StarPromptSpec(
    val badgeEn: String,
    val badgeHi: String,
    val f1LabelEn: String,
    val f1LabelHi: String,
    val f2LabelEn: String,
    val f2LabelHi: String,
    val f3LabelEn: String,
    val f3LabelHi: String
)

private fun promptSpecForRating(rating: Int): StarPromptSpec = when (rating) {
    1 -> StarPromptSpec(
        badgeEn = "1★ — We are sorry! Tell us what went wrong",
        badgeHi = "1★ — माफ़ करें! हमें अपनी दिक्कत बताएं",
        f1LabelEn = "What problem / issue did you face?",
        f1LabelHi = "आपको क्या दिक्कत या प्रॉब्लम हुई?",
        f2LabelEn = "What did you need from Maa See Care?",
        f2LabelHi = "आपको इस ऐप से क्या चाहिए था?",
        f3LabelEn = "What should we fix right now?",
        f3LabelHi = "अब हमें तुरंत क्या सुधार करना चाहिए?"
    )
    2 -> StarPromptSpec(
        badgeEn = "2★ — Tell us what is missing",
        badgeHi = "2★ — बताएं क्या कमी लगी",
        f1LabelEn = "Which feature or help felt missing?",
        f1LabelHi = "कौन-सा फीचर या मदद अधूरी लगी?",
        f2LabelEn = "What new options/updates do you need?",
        f2LabelHi = "आपके लिए क्या-क्या नए ऑप्शन लाने होंगे?",
        f3LabelEn = "One fix that would make you happy?",
        f3LabelHi = "कौन-सी एक चीज़ सुधारने से आप खुश होंगी?"
    )
    3 -> StarPromptSpec(
        badgeEn = "3★ — Average! Help us make it great",
        badgeHi = "3★ — ठीक है! इसे और बेहतर बनाएं",
        f1LabelEn = "What felt useful so far?",
        f1LabelHi = "अब तक क्या ठीक या उपयोगी लगा?",
        f2LabelEn = "What felt average and needs polish?",
        f2LabelHi = "क्या चीज़ साधारण लगी जिसे बेहतर बनाएं?",
        f3LabelEn = "What feature would turn this into 5★?",
        f3LabelHi = "ऐसा क्या जोड़ें जिससे यह 5★ लगे?"
    )
    4 -> StarPromptSpec(
        badgeEn = "4★ — Good! Glad we helped you",
        badgeHi = "4★ — अच्छा लगा! खुशी हुई हम मदद कर पाए",
        f1LabelEn = "What did you like the most?",
        f1LabelHi = "आपको ऐप में सबसे अच्छा क्या लगा?",
        f2LabelEn = "How did Maa See Care help in your care?",
        f2LabelHi = "इसने आपकी देखभाल में कैसे मदद की?",
        f3LabelEn = "One small tip to reach 5★?",
        f3LabelHi = "5★ बनने के लिए एक छोटा सुझाव?"
    )
    else -> StarPromptSpec(
        badgeEn = "5★ — Loved it! Share your joyful story",
        badgeHi = "5★ — दिल से खुश! अपनी खुशी साझा करें",
        f1LabelEn = "What did you love the most?",
        f1LabelHi = "आपको सबसे ज़्यादा क्या पसंद आया?",
        f2LabelEn = "How did Maa See Care help you / baby / family?",
        f2LabelHi = "Maa See Care ने आपकी, बेबी या परिवार की कैसे मदद की?",
        f3LabelEn = "Warm message for other mothers",
        f3LabelHi = "दूसरी माताओं और परिवारों के लिए संदेश"
    )
}

@Composable
fun ClientReviewFeedbackCard(
    lang: AppLang,
    defaultName: String,
    activeJourney: JourneyType,
    workerBaseUrl: String,
    onStatusMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { ReviewsRepository() }

    var rating by remember { mutableIntStateOf(5) }
    var displayName by remember(defaultName) { mutableStateOf(defaultName) }
    var district by remember { mutableStateOf("") }
    var stateName by remember { mutableStateOf("") }
    var field1 by remember { mutableStateOf("") }
    var field2 by remember { mutableStateOf("") }
    var field3 by remember { mutableStateOf("") }
    var consentPublic by remember { mutableStateOf(true) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var submittedNote by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) photoUri = uri
    }

    val spec = promptSpecForRating(rating)
    val starAccent = when {
        rating >= 4 -> WellnessSage
        rating == 3 -> Color(0xFFE09100)
        else -> MaterialTheme.colorScheme.error
    }

    CareSectionCard(
        title = tr(lang, "Rate & Review Maa See Care (1–5★)", "रिव्यू और फ़ीडबैक दें (1–5★)"),
        icon = Icons.Filled.RateReview
    ) {
        Text(
            text = tr(
                lang,
                "Share your honest experience. Your feedback saves securely and can appear on our website with your photo, name, District/State & stars.",
                "अपना सच्चा अनुभव साझा करें। आपकी सहमति से आपका रिव्यू फोटो, नाम, जिला/राज्य और स्टार के साथ हमारी वेबसाइट पर दिखेगा।"
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        // 1–5 Star Selector (each target >= 48.dp for accessibility)
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            (1..5).forEach { star ->
                val selected = star <= rating
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) starAccent.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        )
                        .clickable {
                            if (rating != star) {
                                rating = star
                                field1 = ""
                                field2 = ""
                                field3 = ""
                                errorText = null
                                submittedNote = null
                            }
                        }
                        .testTag("review_star_$star")
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "$star Star",
                        tint = if (selected) starAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = starAccent.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, starAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = tr(lang, spec.badgeEn, spec.badgeHi),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Dynamic rating-specific prompts
        AnimatedContent(targetState = rating, label = "review_prompts") { activeRating ->
            val activeSpec = promptSpecForRating(activeRating)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = field1,
                    onValueChange = { field1 = it },
                    label = { Text(tr(lang, activeSpec.f1LabelEn, activeSpec.f1LabelHi)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("review_field_1")
                )
                OutlinedTextField(
                    value = field2,
                    onValueChange = { field2 = it },
                    label = { Text(tr(lang, activeSpec.f2LabelEn, activeSpec.f2LabelHi)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("review_field_2")
                )
                OutlinedTextField(
                    value = field3,
                    onValueChange = { field3 = it },
                    label = { Text(tr(lang, activeSpec.f3LabelEn, activeSpec.f3LabelHi)) },
                    minLines = 1,
                    modifier = Modifier.fillMaxWidth().testTag("review_field_3")
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text(tr(lang, "Your Name (Shown on Website)", "आपका नाम (वेबसाइट पर दिखेगा)")) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("review_name_input")
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = district,
                onValueChange = { district = it },
                label = { Text(tr(lang, "District", "जिला")) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("review_district_input")
            )
            OutlinedTextField(
                value = stateName,
                onValueChange = { stateName = it },
                label = { Text(tr(lang, "State", "राज्य")) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("review_state_input")
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (photoUri != null) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Selected review photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(54.dp).clip(CircleShape)
                )
            }
            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("review_pick_photo_btn")
            ) {
                Icon(Icons.Filled.AddAPhoto, contentDescription = "Attach Photo", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (photoUri == null) tr(lang, "Add Your Photo (Optional)", "अपनी फोटो लगाएं (वैकल्पिक)")
                    else tr(lang, "Change Photo", "फोटो बदलें")
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = tr(
                    lang,
                    "Publish on website feedback wall (Photo, Name, District/State)",
                    "वेबसाइट फ़ीडबैक सेक्शन पर दिखाने की अनुमति दें"
                ),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Switch(
                checked = consentPublic,
                onCheckedChange = { consentPublic = it },
                modifier = Modifier.testTag("review_public_consent_switch")
            )
        }

        if (!errorText.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = errorText!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        if (!submittedNote.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Saved", tint = WellnessSage, modifier = Modifier.size(18.dp))
                Text(
                    text = submittedNote!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = WellnessSage,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            enabled = !submitting,
            onClick = {
                errorText = null
                submittedNote = null
                if (displayName.isBlank() || district.isBlank() || stateName.isBlank()) {
                    errorText = tr(lang, "Please enter your Name, District, and State.", "कृपया नाम, जिला और राज्य दर्ज करें।")
                    return@Button
                }
                if (field1.isBlank() && field2.isBlank() && field3.isBlank()) {
                    errorText = tr(lang, "Please share a short answer in the feedback box.", "कृपया कम से कम एक बॉक्स में अपना फ़ीडबैक लिखें।")
                    return@Button
                }
                scope.launch {
                    submitting = true
                    try {
                        val token = Firebase.auth.currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                        val photoPair = photoUri?.let { repo.compressPhotoToBase64(context, it) }
                        val payload = when (rating) {
                            1, 2 -> ClientReviewPayload(
                                rating = rating,
                                displayName = displayName,
                                district = district,
                                state = stateName,
                                journey = activeJourney.code,
                                problemFaced = field1,
                                expectedWhat = field2,
                                whatToFixNext = field3,
                                consentPublic = consentPublic,
                                photoBase64 = photoPair?.first.orEmpty(),
                                photoMimeType = photoPair?.second ?: "image/jpeg"
                            )
                            3 -> ClientReviewPayload(
                                rating = rating,
                                displayName = displayName,
                                district = district,
                                state = stateName,
                                journey = activeJourney.code,
                                whatWorkedWell = field1,
                                whatToImprove = field2,
                                expectedWhat = field3,
                                consentPublic = consentPublic,
                                photoBase64 = photoPair?.first.orEmpty(),
                                photoMimeType = photoPair?.second ?: "image/jpeg"
                            )
                            4 -> ClientReviewPayload(
                                rating = rating,
                                displayName = displayName,
                                district = district,
                                state = stateName,
                                journey = activeJourney.code,
                                whatWorkedWell = field1,
                                howItHelped = field2,
                                whatToImprove = field3,
                                consentPublic = consentPublic,
                                photoBase64 = photoPair?.first.orEmpty(),
                                photoMimeType = photoPair?.second ?: "image/jpeg"
                            )
                            else -> ClientReviewPayload(
                                rating = rating,
                                displayName = displayName,
                                district = district,
                                state = stateName,
                                journey = activeJourney.code,
                                whatWorkedWell = field1,
                                howItHelped = field2,
                                message = field3,
                                consentPublic = consentPublic,
                                photoBase64 = photoPair?.first.orEmpty(),
                                photoMimeType = photoPair?.second ?: "image/jpeg"
                            )
                        }
                        repo.submitReview(workerBaseUrl, token, payload)
                            .onSuccess { res ->
                                submittedNote = res.message
                                onStatusMessage(res.message)
                                field1 = ""
                                field2 = ""
                                field3 = ""
                                photoUri = null
                            }
                            .onFailure { err ->
                                errorText = err.localizedMessage ?: "Failed to submit feedback."
                            }
                    } catch (e: Exception) {
                        errorText = e.localizedMessage ?: "Unable to submit review."
                    } finally {
                        submitting = false
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("review_submit_button")
        ) {
            if (submitting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text(tr(lang, "Saving Feedback...", "फ़ीडबैक सेव हो रहा है..."))
            } else {
                Text(
                    tr(
                        lang,
                        "Submit $rating★ Feedback & Publish",
                        "$rating★ फ़ीडबैक भेजें"
                    )
                )
            }
        }
    }
}
