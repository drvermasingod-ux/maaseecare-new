package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Motion & 3D design tokens for Maa See Care, combining:
 * - unslop: quiet chrome, one richness moment, no looping glows
 * - make-interfaces-feel-better: 0.96 press scale, ~100ms stagger, interruptible springs
 * - ui-ux-pro-max: reduced motion respected, 44dp+ hit areas
 * - motionsites-web-builder: one signature 3D depth moment, scroll/pointer linked
 */

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

/** Tactile 0.96 scale on press — interruptible, no bounce, respects reduced motion. */
fun Modifier.pressScale(enabled: Boolean = true): Modifier = composed {
    val reduced = rememberReducedMotion()
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (enabled && !reduced && pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
    this
        .scale(scale)
        .pointerInput(enabled) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                }
            )
        }
}

/**
 * Signature 3D moment: subtle pointer-driven tilt on the Design A hero card.
 * ±5 degrees, camera distance 8*density, spring back to rest on release.
 * Not a loop — motion only happens when the user touches the card.
 */
fun Modifier.tilt3D(enabled: Boolean = true): Modifier = composed {
    val reduced = rememberReducedMotion()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val rotX = remember { Animatable(0f) }
    val rotY = remember { Animatable(0f) }
    val camera = with(density) { 8.dp.toPx() }

    if (!enabled || reduced) {
        this
    } else {
        this
            .graphicsLayer {
                this.cameraDistance = camera
                rotationX = rotX.value
                rotationY = rotY.value
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            rotY.animateTo((rotY.value + dragAmount.x * 0.035f).coerceIn(-5f, 5f))
                            rotX.animateTo((rotX.value - dragAmount.y * 0.035f).coerceIn(-4f, 4f))
                        }
                    },
                    onDragEnd = {
                        scope.launch { rotX.animateTo(0f, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessLow)) }
                        scope.launch { rotY.animateTo(0f, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessLow)) }
                    },
                    onDragCancel = {
                        scope.launch { rotX.animateTo(0f) }
                        scope.launch { rotY.animateTo(0f) }
                    }
                )
            }
    }
}

/**
 * One-shot entrance: 8dp rise + fade, ~100ms stagger per index.
 * Runs once on first composition; skipped entirely under reduced motion.
 */
fun Modifier.enterOnce(staggerIndex: Int = 0): Modifier = composed {
    val reduced = rememberReducedMotion()
    val alpha = remember { Animatable(if (reduced) 1f else 0f) }
    val offsetY = remember { Animatable(if (reduced) 0f else 8f) }
    LaunchedEffect(reduced) {
        if (!reduced) {
            val delay = (staggerIndex * 100).coerceAtMost(400)
            launch {
                kotlinx.coroutines.delay(delay.toLong())
                alpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            }
            launch {
                kotlinx.coroutines.delay(delay.toLong())
                offsetY.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            }
        }
    }
    this.graphicsLayer {
        this.alpha = alpha.value
        this.translationY = offsetY.value
    }
}
