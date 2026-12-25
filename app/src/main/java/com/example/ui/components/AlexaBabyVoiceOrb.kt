package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLang
import com.example.core.tr
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WellnessSage

@Composable
fun AlexaBabyVoiceOrb(
    lang: AppLang,
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    babyNickname: String,
    onTapOrb: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = isListening || isThinking || isSpeaking
    val transition = rememberInfiniteTransition(label = "alexa_baby_orb")
    val spinDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 2200 else 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_spin"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (active) 650 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val statusText = when {
        isListening -> tr(
            lang,
            "Listening to you... Speak naturally",
            "मैं ध्यान से सुन रहा/रही हूँ... बोलिए मम्मा",
            "Main sun raha hoon... boliye Mama",
            "मी लक्षपूर्वक ऐकत आहे... बोला आई",
            "আমি মন দিয়ে শুনছি... বলো মা",
            "நான் கவனமாகக் கேட்கிறேன்... பேசுங்கள் அம்மா"
        )
        isThinking -> tr(
            lang,
            "Baby AI is thinking kindly...",
            "बेबी AI जवाब तैयार कर रहा है...",
            "Baby AI jawab tayyar kar raha hai...",
            "बेबी AI उत्तर तयार करत आहे...",
            "বেবি AI উত্তর তৈরি করছে...",
            "குழந்தை AI பதில் தயாரிக்கிறது..."
        )
        isSpeaking -> tr(
            lang,
            "Baby AI is speaking...",
            "बेबी AI आपसे बात कर रहा है...",
            "Baby AI aapse baat kar raha hai...",
            "बेबी AI तुमच्याशी बोलत आहे...",
            "বেবি AI তোমার সাথে কথা বলছে...",
            "குழந்தை AI உங்களிடம் பேசுகிறது..."
        )
        else -> tr(
            lang,
            "Tap Baby Avatar to Speak",
            "बात करने के लिए बेबी पर टैप करें",
            "Baat karne ke liye Baby par tap karein",
            "बोलण्यासाठी बाळावर टॅप करा",
            "কথা বলতে বেবিতে ট্যাপ করুন",
            "பேச குழந்தையின் படத்தைத் தொடவும்"
        )
    }

    val ringColors = when {
        isListening -> listOf(Color(0xFF00E5FF), Color(0xFF2979FF), BrandRose, Color(0xFF00E5FF))
        isSpeaking -> listOf(BrandRose, Color(0xFFFF80AB), Color(0xFF7C4DFF), BrandRose)
        isThinking -> listOf(Color(0xFFFFB74D), BrandRose, BrandIndigo, Color(0xFFFFB74D))
        else -> listOf(Color(0xFF4FC3F7), BrandIndigo, BrandRose, Color(0xFF4FC3F7))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(164.dp)
                .clip(CircleShape)
                .clickable(onClick = onTapOrb)
                .testTag("alexa_baby_voice_orb")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = (size.minDimension / 2f) * if (active) pulse.coerceAtMost(1f) else 0.94f
                // Outer ambient Alexa glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ringColors.first().copy(alpha = if (active) 0.34f else 0.16f),
                            Color.Transparent
                        ),
                        radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f
                )
                // Continuously rotating dual Alexa-style ring
                rotate(degrees = spinDeg) {
                    drawCircle(
                        brush = Brush.sweepGradient(colors = ringColors),
                        radius = r - 7.dp.toPx(),
                        style = Stroke(width = (if (active) 8.dp else 5.dp).toPx(), cap = StrokeCap.Round)
                    )
                }
                rotate(degrees = -spinDeg * 0.65f) {
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.85f),
                                Color.Transparent,
                                WellnessSage.copy(alpha = 0.7f),
                                Color.Transparent
                            )
                        ),
                        radius = r - 15.dp.toPx(),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Centered circular Baby Avatar image
            Surface(
                shape = CircleShape,
                shadowElevation = 6.dp,
                modifier = Modifier.size(116.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_baby_voice_avatar),
                    contentDescription = "Baby Voice Assistant Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = if (active) BrandRose.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Text(
                text = if (babyNickname.isNotBlank() && !active) "$babyNickname • $statusText" else statusText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (active) BrandRose else BrandIndigo,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}
