package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext

/**
 * Distinct press motions for buttons so each control gives its own feedback.
 * Movement is small (max 5dp, 3 deg, 0.90-1.05 scale) so nothing jumps.
 */
enum class PressStyle {
    SCALE, SINK, LIFT, TILT, SQUEEZE, BOUNCE, SLIDE, ROTATE, POP
}

/**
 * True when the device animator duration scale is 0 (system reduce-motion setting on).
 */
@Composable
fun isReduceMotionOn(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun Modifier.pressAnimation(style: PressStyle): Modifier {
    if (isReduceMotionOn()) return this
    val pressedState = remember { mutableStateOf(false) }
    val pressed = pressedState.value

    val spec = when (style) {
        PressStyle.BOUNCE -> spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        PressStyle.POP -> spring<Float>(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium)
        else -> spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
    }

    val scaleTarget = when (style) {
        PressStyle.SCALE -> if (pressed) 0.96f else 1f
        PressStyle.SINK -> if (pressed) 0.98f else 1f
        PressStyle.LIFT -> if (pressed) 1.03f else 1f
        PressStyle.SQUEEZE -> if (pressed) 0.92f else 1f
        PressStyle.BOUNCE -> if (pressed) 0.90f else 1f
        PressStyle.SLIDE -> if (pressed) 0.97f else 1f
        PressStyle.ROTATE -> if (pressed) 0.95f else 1f
        PressStyle.TILT -> if (pressed) 0.97f else 1f
        PressStyle.POP -> if (pressed) 1.05f else 1f
    }
    val pressScale by animateFloatAsState(scaleTarget, spec, label = "pressScale")
    val pressScaleX by animateFloatAsState(
        if (pressed && style == PressStyle.SQUEEZE) 0.90f else pressScale,
        spec,
        label = "pressScaleX"
    )
    val pressTranslateY by animateFloatAsState(
        if (pressed) when (style) {
            PressStyle.SINK -> 3f
            PressStyle.LIFT -> -4f
            else -> 0f
        } else 0f,
        spec,
        label = "pressTranslateY"
    )
    val pressTranslateX by animateFloatAsState(
        if (pressed && style == PressStyle.SLIDE) 5f else 0f,
        spec,
        label = "pressTranslateX"
    )
    val pressRotation by animateFloatAsState(
        if (pressed) when (style) {
            PressStyle.TILT -> -2.5f
            PressStyle.ROTATE -> 3f
            else -> 0f
        } else 0f,
        spec,
        label = "pressRotation"
    )

    return this
        .graphicsLayer {
            scaleX = pressScaleX
            scaleY = pressScale
            translationX = pressTranslateX
            translationY = pressTranslateY
            rotationZ = pressRotation
        }
        .pointerInput(style) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val down = event.changes.any { it.pressed }
                    if (pressedState.value != down) pressedState.value = down
                }
            }
        }
}
