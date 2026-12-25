package com.example.ui.components

import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.AppLang
import com.example.core.CelebrationKind
import com.example.core.GoodNewsPosterGenerator
import com.example.core.MilestoneCelebrationEvent
import com.example.core.RemoteFreeTrialConfig
import com.example.core.TrialVoiceAssistantHelper
import com.example.core.tr
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandRose
import com.example.ui.theme.WellnessSage
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class BalloonSpec(
    val xFraction: Float,
    val speed: Float,
    val phaseOffset: Float,
    val radiusDp: Float,
    val color: Color
)

private data class ConfettiSpec(
    val xFraction: Float,
    val speed: Float,
    val phase: Float,
    val color: Color,
    val sizeDp: Float
)

private data class FireworkSpec(
    val cxFraction: Float,
    val cyFraction: Float,
    val phaseOffset: Float,
    val color: Color
)

@Composable
fun MilestoneCelebrationOverlay(
    event: MilestoneCelebrationEvent,
    lang: AppLang,
    voiceAllowed: Boolean,
    freeTrialConfig: RemoteFreeTrialConfig,
    mamaName: String = "",
    babyNickname: String = "",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isGolden = event.kind == CelebrationKind.IVF_POSITIVE || event.kind == CelebrationKind.BABY_ARRIVAL
    val accentColor = if (isGolden) Color(0xFFD97706) else BrandRose

    // Entry pop spring
    val cardScale = remember { Animatable(0.75f) }
    LaunchedEffect(event.key) {
        runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        cardScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        )
    }

    // Soft Baby AI voice wish (respects Quiet Hours!)
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) ttsReady = true
        }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }
    LaunchedEffect(ttsReady, event.key) {
        val insideQuiet = TrialVoiceAssistantHelper.isInsideQuietHours(
            hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
            config = freeTrialConfig
        )
        if (ttsReady && voiceAllowed && !insideQuiet) {
            tts.language = Locale.forLanguageTag(lang.ttsTag)
            tts.setPitch(freeTrialConfig.voicePitchBaby.coerceIn(1.0f, 1.35f))
            tts.setSpeechRate(0.95f)
            tts.speak(event.voiceWish, TextToSpeech.QUEUE_FLUSH, null, "msc_celebrate_${event.key}")
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "celebration_loop")
    val balloonProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "balloons"
    )
    val fireworkProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fireworks"
    )
    val heartPulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_pulse"
    )

    val balloons = remember {
        listOf(
            BalloonSpec(0.10f, 1.0f, 0.0f, 24f, Color(0xFFFF7AA2)),
            BalloonSpec(0.24f, 0.85f, 0.35f, 20f, Color(0xFFFBBF24)),
            BalloonSpec(0.40f, 1.15f, 0.65f, 22f, Color(0xFFA78BFA)),
            BalloonSpec(0.58f, 0.9f, 0.15f, 25f, Color(0xFF34D399)),
            BalloonSpec(0.75f, 1.08f, 0.50f, 21f, Color(0xFFFB7185)),
            BalloonSpec(0.89f, 0.95f, 0.80f, 23f, Color(0xFF60A5FA)),
            BalloonSpec(0.17f, 1.12f, 0.72f, 18f, Color(0xFFFDE68A)),
            BalloonSpec(0.82f, 0.88f, 0.25f, 19f, Color(0xFFF9A8D4))
        )
    }
    val confetti = remember {
        val colors = listOf(
            Color(0xFFFF4D8D), Color(0xFFFBBF24), Color(0xFF34D399),
            Color(0xFF818CF8), Color(0xFFF472B6), Color(0xFF38BDF8)
        )
        List(36) { idx ->
            ConfettiSpec(
                xFraction = ((idx * 29) % 97) / 100f + 0.015f,
                speed = 0.8f + (idx % 5) * 0.18f,
                phase = (idx * 0.13f) % 1f,
                color = colors[idx % colors.size],
                sizeDp = 5f + (idx % 4) * 2f
            )
        }
    }
    val fireworks = remember {
        listOf(
            FireworkSpec(0.18f, 0.20f, 0.0f, Color(0xFFFBBF24)),
            FireworkSpec(0.82f, 0.22f, 0.35f, Color(0xFFFF7AA2)),
            FireworkSpec(0.50f, 0.14f, 0.65f, Color(0xFFA78BFA)),
            FireworkSpec(0.24f, 0.78f, 0.50f, Color(0xFF34D399)),
            FireworkSpec(0.79f, 0.76f, 0.18f, Color(0xFFF472B6))
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xE81C0E2E),
                            Color(0xE630143D),
                            Color(0xE8190D2B)
                        )
                    )
                )
                .testTag("celebration_overlay")
        ) {
            // Animated Balloons, Fireworks (Patake) & Confetti Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Fireworks bursts
                fireworks.forEach { fw ->
                    val localT = (fireworkProgress + fw.phaseOffset) % 1f
                    val alpha = (1f - localT).coerceIn(0f, 1f)
                    val maxRadius = w * 0.16f
                    val cx = fw.cxFraction * w
                    val cy = fw.cyFraction * h
                    val rays = 14
                    for (r in 0 until rays) {
                        val angle = (2.0 * PI * r) / rays
                        val distInner = maxRadius * 0.18f * localT
                        val distOuter = maxRadius * localT
                        drawLine(
                            color = fw.color.copy(alpha = alpha * 0.9f),
                            start = Offset(
                                cx + (cos(angle) * distInner).toFloat(),
                                cy + (sin(angle) * distInner).toFloat()
                            ),
                            end = Offset(
                                cx + (cos(angle) * distOuter).toFloat(),
                                cy + (sin(angle) * distOuter).toFloat()
                            ),
                            strokeWidth = 3.5f
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = 3.5f,
                            center = Offset(
                                cx + (cos(angle) * distOuter).toFloat(),
                                cy + (sin(angle) * distOuter).toFloat()
                            )
                        )
                    }
                }

                // Confetti rain
                confetti.forEach { cf ->
                    val yFrac = ((balloonProgress * cf.speed * 1.4f + cf.phase) % 1.15f) - 0.1f
                    val xDrift = sin((yFrac * 10f) + cf.phase * 6f) * 14f
                    val sz = cf.sizeDp * density
                    drawRect(
                        color = cf.color.copy(alpha = 0.85f),
                        topLeft = Offset(cf.xFraction * w + xDrift, yFrac * h),
                        size = Size(sz * 1.4f, sz * 0.7f)
                    )
                }

                // Rising Pastel Balloons (Gubbare)
                balloons.forEach { b ->
                    val yFrac = 1.18f - ((balloonProgress * b.speed + b.phaseOffset) % 1.38f)
                    val sway = sin(balloonProgress * 2f * PI.toFloat() + b.phaseOffset * 8f) * 18f
                    val cx = b.xFraction * w + sway
                    val cy = yFrac * h
                    val r = b.radiusDp * density

                    // String
                    val stringPath = Path().apply {
                        moveTo(cx, cy + r * 1.15f)
                        quadraticTo(cx + 12f, cy + r * 1.75f, cx - 8f, cy + r * 2.3f)
                    }
                    drawPath(stringPath, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = 2.2f))

                    // Balloon body
                    drawOval(
                        color = b.color.copy(alpha = 0.90f),
                        topLeft = Offset(cx - r * 0.85f, cy - r * 1.05f),
                        size = Size(r * 1.7f, r * 2.1f)
                    )
                    // Gloss highlight
                    drawOval(
                        color = Color.White.copy(alpha = 0.42f),
                        topLeft = Offset(cx - r * 0.48f, cy - r * 0.65f),
                        size = Size(r * 0.38f, r * 0.65f)
                    )
                }
            }

            // Heart-Touching Congratulatory Card
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                border = BorderStroke(2.dp, accentColor.copy(alpha = 0.65f)),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(20.dp)
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                    }
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp)
                ) {
                    // Pulsing glowing badge icon
                    Surface(
                        shape = CircleShape,
                        color = accentColor.copy(alpha = 0.14f),
                        modifier = Modifier
                            .size(82.dp)
                            .graphicsLayer {
                                scaleX = heartPulse
                                scaleY = heartPulse
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (event.kind) {
                                    CelebrationKind.BABY_ARRIVAL, CelebrationKind.POSTPARTUM_WELCOME -> Icons.Filled.ChildFriendly
                                    CelebrationKind.IVF_POSITIVE -> Icons.Filled.AutoAwesome
                                    else -> Icons.Filled.Favorite
                                },
                                contentDescription = "Celebration",
                                tint = accentColor,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    // Verification Badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (event.doctorVerified) WellnessSage.copy(alpha = 0.15f) else BrandIndigo.copy(alpha = 0.12f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (event.doctorVerified) Icons.Filled.Verified else Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = if (event.doctorVerified) WellnessSage else BrandIndigo,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = event.badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (event.doctorVerified) WellnessSage else BrandIndigo
                            )
                        }
                    }

                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color = accentColor
                    )
                    Text(
                        text = event.subtitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = event.message,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("celebration_continue_btn")
                    ) {
                        Text(
                            text = tr(lang, "Begin This Beautiful Chapter", "इस खूबसूरत सफर की शुरुआत करें"),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            GoodNewsPosterGenerator.generateAndSharePoster(
                                context = context,
                                event = event,
                                mamaName = mamaName,
                                babyNickname = babyNickname,
                                lang = lang
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("celebration_share_poster_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = "Share Good News Poster Card",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(lang, "Share Good News Poster (Status Card)", "खुशखबरी पोस्टर कार्ड शेयर करें"),
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, event.whatsAppShareText)
                                setPackage("com.whatsapp")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            if (runCatching { context.startActivity(sendIntent) }.isFailure) {
                                val chooser = Intent.createChooser(
                                    Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, event.whatsAppShareText)
                                    },
                                    tr(lang, "Share Good News", "खुशखबरी साझा करें")
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                runCatching { context.startActivity(chooser) }
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("celebration_share_whatsapp_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share good news on WhatsApp",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(tr(lang, "Share Text Wish on WhatsApp", "WhatsApp पर शुभ संदेश भेजें"))
                    }
                }
            }
        }
    }
}
