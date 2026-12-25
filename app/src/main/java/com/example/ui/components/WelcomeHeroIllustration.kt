package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.ui.theme.BrandIndigoLight
import com.example.ui.theme.BrandRose
import com.example.ui.theme.BrandRoseLight
import com.example.ui.theme.RoyalPurpleAccent
import com.example.ui.theme.RoyalPurpleDeep
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animated vector diagram of a caring expecting mother gently cradling
 * and playing with a smiling baby in her arms.
 */
@Composable
fun AnimatedMotherBabyPlayDiagram(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "mother_baby_play")

    val rockPhase by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rock_phase"
    )

    val playWave by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "play_wave"
    )

    val heartRise by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heart_rise"
    )

    Box(
        modifier = modifier.semantics {
            contentDescription = "Animated illustration of a caring pregnant mother holding and playing with a baby"
        }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val skinWarm = Color(0xFFF4C29F)
            val skinShadow = Color(0xFFE0A882)
            val hairColor = Color(0xFF2E1E38)
            val sareePrimary = RoyalPurpleDeep
            val sareeDrape = BrandRose
            val goldAccent = Color(0xFFFFC857)
            val babyWrap = Color(0xFFFFF3E6)
            val babyCap = BrandRoseLight

            // Soft glowing aura behind mother & baby
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.50f),
                        BrandRoseLight.copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.52f),
                    radius = w * 0.52f
                ),
                center = Offset(w * 0.50f, h * 0.52f),
                radius = w * 0.52f
            )

            // Gentle sparkles
            val sparkleAlpha = 0.45f + 0.45f * sin(playWave)
            drawCircle(
                color = goldAccent.copy(alpha = sparkleAlpha),
                radius = w * 0.020f,
                center = Offset(w * 0.17f, h * 0.22f)
            )
            drawCircle(
                color = Color.White.copy(alpha = sparkleAlpha),
                radius = w * 0.016f,
                center = Offset(w * 0.84f, h * 0.26f)
            )

            // Floating loving hearts rising gently between mother and baby
            fun drawMiniHeart(cx: Float, cy: Float, r: Float, color: Color) {
                val hp = Path().apply {
                    moveTo(cx, cy + r * 0.85f)
                    cubicTo(cx - r * 1.4f, cy - r * 0.1f, cx - r * 0.9f, cy - r * 1.1f, cx, cy - r * 0.35f)
                    cubicTo(cx + r * 0.9f, cy - r * 1.1f, cx + r * 1.4f, cy - r * 0.1f, cx, cy + r * 0.85f)
                    close()
                }
                drawPath(hp, color = color)
            }

            val h1Offset = heartRise
            drawMiniHeart(
                cx = w * (0.58f + 0.03f * sin(playWave)),
                cy = h * (0.36f - 0.18f * h1Offset),
                r = w * 0.038f,
                color = BrandRose.copy(alpha = (1f - h1Offset).coerceIn(0f, 0.95f))
            )
            val h2Offset = (heartRise + 0.5f) % 1f
            drawMiniHeart(
                cx = w * (0.68f - 0.025f * sin(playWave)),
                cy = h * (0.40f - 0.17f * h2Offset),
                r = w * 0.028f,
                color = goldAccent.copy(alpha = (1f - h2Offset).coerceIn(0f, 0.95f))
            )

            // Mother's gentle torso & maternity curve (visible warm silhouette)
            val gownPath = Path().apply {
                moveTo(w * 0.20f, h * 0.96f)
                // Back/left flowing drape
                quadraticTo(w * 0.18f, h * 0.56f, w * 0.29f, h * 0.39f)
                // Neckline & shoulder
                lineTo(w * 0.44f, h * 0.39f)
                // Gentle pregnant belly curve on right-front
                cubicTo(
                    w * 0.56f, h * 0.50f,
                    w * 0.65f, h * 0.72f,
                    w * 0.55f, h * 0.96f
                )
                close()
            }
            drawPath(
                path = gownPath,
                brush = Brush.verticalGradient(
                    colors = listOf(RoyalPurpleAccent, sareePrimary),
                    startY = h * 0.38f,
                    endY = h * 0.96f
                )
            )

            // Flowing rose-pink saree pallu drape
            val palluPath = Path().apply {
                moveTo(w * 0.25f, h * 0.43f)
                quadraticTo(w * 0.38f, h * 0.52f, w * 0.51f, h * 0.74f)
                quadraticTo(w * 0.36f, h * 0.82f, w * 0.21f, h * 0.76f)
                close()
            }
            drawPath(
                path = palluPath,
                brush = Brush.linearGradient(
                    colors = listOf(sareeDrape, sareeDrape.copy(alpha = 0.75f)),
                    start = Offset(w * 0.22f, h * 0.43f),
                    end = Offset(w * 0.50f, h * 0.78f)
                )
            )

            // Mother's neck
            drawRoundRect(
                color = skinShadow,
                topLeft = Offset(w * 0.33f, h * 0.31f),
                size = Size(w * 0.065f, h * 0.09f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )

            // Mother's hair & bun with floral accent
            val headCenter = Offset(w * 0.37f, h * 0.24f)
            drawCircle(
                color = hairColor,
                radius = w * 0.088f,
                center = Offset(w * 0.27f, h * 0.23f)
            )
            // Tiny jasmine/gajra flower dots on bun
            drawCircle(color = Color.White, radius = w * 0.015f, center = Offset(w * 0.29f, h * 0.17f))
            drawCircle(color = BrandRoseLight, radius = w * 0.015f, center = Offset(w * 0.25f, h * 0.19f))
            drawCircle(color = Color.White, radius = w * 0.015f, center = Offset(w * 0.23f, h * 0.23f))

            // Mother's head gently tilted toward baby
            rotate(degrees = 6f + rockPhase * 2.5f, pivot = headCenter) {
                drawCircle(
                    color = hairColor,
                    radius = w * 0.115f,
                    center = Offset(headCenter.x - w * 0.01f, headCenter.y - h * 0.01f)
                )
                drawCircle(
                    color = skinWarm,
                    radius = w * 0.10f,
                    center = Offset(headCenter.x + w * 0.01f, headCenter.y + h * 0.006f)
                )
                // Bindi
                drawCircle(
                    color = BrandRose,
                    radius = w * 0.011f,
                    center = Offset(headCenter.x + w * 0.055f, headCenter.y - h * 0.016f)
                )
                // Loving eye looking down at baby
                drawArc(
                    color = hairColor,
                    startAngle = 15f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(headCenter.x + w * 0.032f, headCenter.y - h * 0.008f),
                    size = Size(w * 0.035f, h * 0.020f),
                    style = Stroke(width = w * 0.011f, cap = StrokeCap.Round)
                )
                // Warm smile
                drawArc(
                    color = Color(0xFFA8425B),
                    startAngle = 20f,
                    sweepAngle = 135f,
                    useCenter = false,
                    topLeft = Offset(headCenter.x + w * 0.025f, headCenter.y + h * 0.025f),
                    size = Size(w * 0.045f, h * 0.024f),
                    style = Stroke(width = w * 0.011f, cap = StrokeCap.Round)
                )
            }

            // Cradling & playing group: Mother's arms + Baby + Playful Rattle
            val cradlePivot = Offset(w * 0.56f, h * 0.56f)
            val cradleAngle = rockPhase * 4.5f
            val babyBounceY = sin(playWave) * (h * 0.014f)

            rotate(degrees = cradleAngle, pivot = cradlePivot) {
                // Mother's left supporting arm holding baby
                val supportArm = Path().apply {
                    moveTo(w * 0.30f, h * 0.44f)
                    quadraticTo(w * 0.36f, h * 0.62f, w * 0.58f, h * 0.61f)
                }
                drawPath(
                    path = supportArm,
                    color = skinWarm,
                    style = Stroke(width = w * 0.072f, cap = StrokeCap.Round)
                )
                // Gold bangle on wrist
                drawCircle(
                    color = goldAccent,
                    radius = w * 0.024f,
                    center = Offset(w * 0.54f, h * 0.61f),
                    style = Stroke(width = w * 0.012f)
                )

                // Cute Swaddled Baby in mother's arms
                val babyCenterY = h * 0.53f + babyBounceY
                rotate(degrees = -14f, pivot = Offset(w * 0.62f, babyCenterY)) {
                    // Baby cozy swaddle body
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(babyWrap, BrandIndigoLight)),
                        topLeft = Offset(w * 0.52f, babyCenterY - h * 0.01f),
                        size = Size(w * 0.22f, h * 0.145f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                    )
                    // Baby head
                    val babyHead = Offset(w * 0.66f, babyCenterY - h * 0.045f)
                    drawCircle(
                        color = skinWarm,
                        radius = w * 0.068f,
                        center = babyHead
                    )
                    // Cute baby cap
                    drawArc(
                        color = babyCap,
                        startAngle = 190f,
                        sweepAngle = 175f,
                        useCenter = true,
                        topLeft = Offset(babyHead.x - w * 0.068f, babyHead.y - w * 0.068f),
                        size = Size(w * 0.136f, w * 0.12f)
                    )
                    // Rosy baby cheek & happy smile
                    drawCircle(
                        color = BrandRose.copy(alpha = 0.35f),
                        radius = w * 0.014f,
                        center = Offset(babyHead.x - w * 0.025f, babyHead.y + h * 0.012f)
                    )
                    drawCircle(
                        color = hairColor,
                        radius = w * 0.008f,
                        center = Offset(babyHead.x - w * 0.018f, babyHead.y - h * 0.006f)
                    )
                    drawCircle(
                        color = hairColor,
                        radius = w * 0.008f,
                        center = Offset(babyHead.x + w * 0.018f, babyHead.y - h * 0.006f)
                    )
                    drawArc(
                        color = Color(0xFFB33F5C),
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(babyHead.x - w * 0.018f, babyHead.y + h * 0.008f),
                        size = Size(w * 0.036f, h * 0.018f),
                        style = Stroke(width = w * 0.009f, cap = StrokeCap.Round)
                    )

                    // Baby's playful waving arm reaching up toward mother's toy/hand
                    val babyHandX = w * 0.56f + sin(playWave) * w * 0.022f
                    val babyHandY = babyCenterY - h * 0.065f - sin(playWave * 1.2f) * h * 0.015f
                    drawLine(
                        color = skinWarm,
                        start = Offset(w * 0.59f, babyCenterY + h * 0.01f),
                        end = Offset(babyHandX, babyHandY),
                        strokeWidth = w * 0.032f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = skinWarm, radius = w * 0.019f, center = Offset(babyHandX, babyHandY))
                }
            }

            // Mother's playful right hand dangling a gentle rattle toy above the baby ("khila rahi hai")
            val handWaveY = sin(playWave) * (h * 0.025f)
            val handEnd = Offset(w * 0.55f, h * 0.41f + handWaveY)
            val playArm = Path().apply {
                moveTo(w * 0.42f, h * 0.43f)
                quadraticTo(w * 0.49f, h * 0.39f + handWaveY * 0.5f, handEnd.x, handEnd.y)
            }
            drawPath(
                path = playArm,
                color = skinWarm,
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            )
            // Mother's playful rattle toy
            drawLine(
                color = goldAccent,
                start = handEnd,
                end = Offset(handEnd.x + w * 0.032f, handEnd.y - h * 0.022f),
                strokeWidth = w * 0.014f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = BrandRose,
                radius = w * 0.024f,
                center = Offset(handEnd.x + w * 0.042f, handEnd.y - h * 0.028f)
            )
            drawCircle(
                color = goldAccent,
                radius = w * 0.011f,
                center = Offset(handEnd.x + w * 0.042f, handEnd.y - h * 0.028f)
            )
        }
    }
}
