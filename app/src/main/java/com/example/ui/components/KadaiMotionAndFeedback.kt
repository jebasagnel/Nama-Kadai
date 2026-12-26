package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KadaiTheme

@Immutable
class KadaiHaptics(
    private val haptic: HapticFeedback,
    private val enabled: Boolean = true
) {
    /** Crisp subtle tick for steppers, tab pills, chips, and dish toggles. */
    fun tick() {
        if (!enabled) return
        runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }

    /** Firm confirmation pulse for completed payment, order placed, or Ready bump. */
    fun confirm() {
        if (!enabled) return
        runCatching { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    }
}

@Composable
fun rememberKadaiHaptics(enabled: Boolean = true): KadaiHaptics {
    val haptic = LocalHapticFeedback.current
    return remember(haptic, enabled) { KadaiHaptics(haptic, enabled) }
}

/**
 * Fires a distinct double-tap vibration waveform when a new order or mid-meal add-on reaches
 * the Kitchen device. Uses API-appropriate VibratorManager / VibrationEffect safely.
 */
@Suppress("DEPRECATION")
fun triggerKitchenOrderVibration(context: android.content.Context) {
    runCatching {
        val vibrator: android.os.Vibrator? = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            context.getSystemService(android.os.VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        }
        if (vibrator == null || !vibrator.hasVibrator()) return@runCatching
        val timings = longArrayOf(0L, 110L, 70L, 150L)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val amplitudes = intArrayOf(0, 180, 0, 220)
            vibrator.vibrate(android.os.VibrationEffect.createWaveform(timings, amplitudes, -1))
        } else {
            vibrator.vibrate(timings, -1)
        }
    }
}

/**
 * Applies smooth spring press-down compression synchronized with [interactionSource].
 * Never modifies layout bounds or semantics, preserving testTags and 48dp touch targets.
 */
fun Modifier.tactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.972f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactilePressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Native surface depth helpers:
 * - Light mode uses soft elevated white cards with minimal hairline stroke instead of heavy 1dp boxes.
 * - Dark mode uses subtle obsidian edge delineation.
 */
@Composable
fun kadaiCardElevation(
    isSelected: Boolean = false,
    isInteractive: Boolean = true
): Dp {
    val isDark = KadaiTheme.colors.isDark
    return when {
        isDark -> if (isSelected) 4.dp else 1.dp
        isSelected -> 5.dp
        isInteractive -> 2.dp
        else -> 1.dp
    }
}

@Composable
fun kadaiCardBorder(
    highlightColor: Color? = null,
    highlightWidth: Dp = 1.5.dp
): BorderStroke {
    if (highlightColor != null) {
        return BorderStroke(highlightWidth, highlightColor)
    }
    val colors = KadaiTheme.colors
    return if (colors.isDark) {
        BorderStroke(0.75.dp, colors.steel.copy(alpha = 0.85f))
    } else {
        BorderStroke(0.5.dp, colors.steel.copy(alpha = 0.45f))
    }
}

/**
 * Smooth vertical rolling number counter for live bill totals, quantities, and KPI figures.
 * Tracks [numericValue] so increases roll upward and decreases roll downward.
 */
@Composable
fun RollingNumberText(
    numericValue: Long,
    formattedText: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    AnimatedContent(
        targetState = numericValue to formattedText,
        transitionSpec = {
            val increasing = targetState.first >= initialState.first
            val enter = slideInVertically(
                animationSpec = tween(durationMillis = 190)
            ) { height -> if (increasing) height / 2 else -height / 2 } +
                fadeIn(animationSpec = tween(160))
            val exit = slideOutVertically(
                animationSpec = tween(durationMillis = 160)
            ) { height -> if (increasing) -height / 2 else height / 2 } +
                fadeOut(animationSpec = tween(130))
            ContentTransform(targetContentEnter = enter, initialContentExit = exit)
        },
        label = "rollingNumberText",
        modifier = modifier
    ) { (_, text) ->
        Text(
            text = text,
            style = style,
            fontWeight = fontWeight,
            color = color,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow
        )
    }
}
