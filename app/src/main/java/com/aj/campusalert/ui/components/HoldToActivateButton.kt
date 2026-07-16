package com.aj.campusalert.ui.components

import android.media.SoundPool
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutCubic
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aj.campusalert.R
import com.aj.campusalert.holdtimer.HoldTimer
import com.aj.campusalert.holdtimer.HoldTimerState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A premium, Apple-inspired hold-to-activate button with:
 * - Multi-layer soft radial glow
 * - Circular progress ring with spring animations
 * - Gradient button surface
 * - Center text / success icon
 * - Haptic feedback and sound effects
 * - Configurable duration, size, color, and callbacks
 */
@Composable
fun HoldToActivateButton(
    // Visual
    title: String? = null,
    description: String? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 200.dp,
    centerText: String = "HOLD",
    successIcon: @Composable (() -> Unit)? = null,

    // Interaction
    durationMs: Long = 3000L,
    showProgress: Boolean = true,
    showGlow: Boolean = true,
    disabled: Boolean = false,
    loading: Boolean = false,

    // Feedback
    hapticEnabled: Boolean = true,
    soundEnabled: Boolean = true,

    // Callbacks
    onHoldStart: () -> Unit = {},
    onHoldCancel: () -> Unit = {},
    onProgress: (Float) -> Unit = {},
    onComplete: () -> Unit = {},

    // Accessibility
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    // --- State (declare before timer so timer's callback captures it) ---
    var isHolding by remember { mutableStateOf(false) }
    val completedState: MutableState<Boolean> = remember { mutableStateOf(false) }
    var hasCompleted by completedState
    var showSuccess by remember { mutableStateOf(false) }

    val timer = remember {
        HoldTimer(
            durationMs = durationMs,
            onComplete = {
                onComplete()
                completedState.value = true
            },
        )
    }

    // --- Animation values ---
    val animProgress = remember { Animatable(0f) }
    val buttonScale = remember { Animatable(1f) }
    val glowIntensity = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val breathingScale = remember { Animatable(1f) }

    // --- SoundPool (released when composable leaves composition) ---
    val soundPool = remember {
        SoundPool.Builder().setMaxStreams(2).build()
    }
    val clickSoundId = remember { soundPool.load(context, R.raw.hold_start, 1) }
    val completeSoundId = remember { soundPool.load(context, R.raw.hold_complete, 1) }
    DisposableEffect(Unit) {
        onDispose { soundPool.release() }
    }

    // --- Breathing pulse while holding ---
    LaunchedEffect(isHolding) {
        if (isHolding) {
            while (true) {
                breathingScale.animateTo(0.98f, tween(1000, easing = EaseInOutCubic))
                breathingScale.animateTo(1.0f, tween(1000, easing = EaseInOutCubic))
            }
        } else {
            breathingScale.snapTo(1f)
        }
    }

    // --- Success animation ---
    LaunchedEffect(hasCompleted) {
        if (hasCompleted) {
            showSuccess = true
            // Success pulse
            buttonScale.animateTo(1.05f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
            if (soundEnabled) {
                soundPool.play(completeSoundId, 1f, 1f, 1, 0, 1f)
            }
            if (hapticEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            }
            buttonScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))

            // Auto-reset after delay
            delay(2000L)
            showSuccess = false
            hasCompleted = false
            timer.reset()
            scope.launch { animProgress.animateTo(0f, spring(dampingRatio = 0.7f)) }
            scope.launch { glowIntensity.animateTo(0f, tween(durationMillis = 250)) }
            isHolding = false
        }
    }

    // --- Gesture handling ---
    val gestureModifier =
        if (!disabled) {
            Modifier.pointerInput(durationMs, disabled) {
                detectTapGestures(
                    onPress = {
                        if (disabled) return@detectTapGestures
                        if (hasCompleted) return@detectTapGestures

                        val startTimeMs = System.currentTimeMillis()
                        timer.start(startTimeMs)
                        isHolding = true
                        onHoldStart()

                        // Haptic on press
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        // Sound on press
                        if (soundEnabled) {
                            soundPool.play(clickSoundId, 1f, 1f, 1, 0, 1f)
                        }

                        // Animate scale down and glow up
                        scope.launch { buttonScale.animateTo(0.97f, spring(dampingRatio = 0.7f)) }
                        scope.launch { glowIntensity.animateTo(1f, tween(durationMillis = 250)) }
                        scope.launch {
                            rippleProgress.snapTo(0f)
                            rippleProgress.animateTo(1f, tween(durationMillis = 500))
                        }

                        // Mark halfway haptic tick
                        var hapticTickFired = false

                        // Progress update loop
                        val progressJob = scope.launch {
                            while (true) {
                                timer.update(System.currentTimeMillis())
                                animProgress.animateTo(
                                    timer.progress,
                                    spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow),
                                )
                                onProgress(timer.progress)

                                // Haptic tick at ~50%
                                if (hapticEnabled &&
                                    !hapticTickFired &&
                                    timer.progress >= 0.45f
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    hapticTickFired = true
                                }

                                if (timer.state == HoldTimerState.Completed) break
                                if (timer.state == HoldTimerState.Cancelled) break
                                delay(16L)
                            }
                        }

                        // Wait for finger release
                        tryAwaitRelease()

                        // If completed, the onComplete callback already fired
                        if (timer.state != HoldTimerState.Completed) {
                            isHolding = false
                            timer.cancel()
                            onHoldCancel()
                            progressJob.cancel()
                            scope.launch { animProgress.animateTo(0f, spring(dampingRatio = 0.7f)) }
                            scope.launch { buttonScale.animateTo(1f, spring(dampingRatio = 0.7f)) }
                            scope.launch { glowIntensity.animateTo(0f, tween(durationMillis = 250)) }
                        }
                    },
                )
            }
        } else {
            Modifier
        }

    // --- Computed glow colors ---
    val baseGlowAlpha = 0.08f
    val glowAlpha1 = (baseGlowAlpha + glowIntensity.value * 0.12f).coerceIn(0f, 0.3f)
    val glowAlpha2 = (0.12f + glowIntensity.value * 0.16f).coerceIn(0f, 0.4f)
    val glowAlpha3 = (0.18f + glowIntensity.value * 0.20f).coerceIn(0f, 0.5f)

    // --- Main layout ---
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Optional title
        title?.let { t ->
            Text(
                text = t,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        // Optional description
        description?.let { d ->
            Text(
                text = d,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // --- Circular button ---
        Box(
            modifier =
                Modifier
                    .then(
                        if (contentDescription != null) {
                            Modifier.semantics {
                                semanticsContentDescription = contentDescription
                            }
                        } else {
                            Modifier
                        }
                    ).graphicsLayer {
                        scaleX = buttonScale.value * breathingScale.value
                        scaleY = buttonScale.value * breathingScale.value
                    }.then(gestureModifier)
                    .size(size),
            contentAlignment = Alignment.Center,
        ) {
            // 1. Outer Glow layers (behind the button)
            if (showGlow) {
                Canvas(modifier = Modifier.size(size * 1.8f)) {
                    val glowColor = color

                    // Layer 1 - outermost, most transparent
                    drawCircle(
                        color = glowColor.copy(alpha = glowAlpha1),
                        radius = size.toPx() * 0.9f,
                    )
                    // Layer 2 - middle
                    drawCircle(
                        color = glowColor.copy(alpha = glowAlpha2),
                        radius = size.toPx() * 0.75f,
                    )
                    // Layer 3 - innermost, most opaque
                    drawCircle(
                        color = glowColor.copy(alpha = glowAlpha3),
                        radius = size.toPx() * 0.6f,
                    )
                }
            }

            // 2. Progress Ring
            if (showProgress) {
                Canvas(modifier = Modifier.size(size)) {
                    val strokeWidth = 12.dp.toPx()
                    val arcSize = size.toPx() - strokeWidth
                    val topLeft = strokeWidth / 2f

                    // Track (background ring)
                    drawArc(
                        color = color.copy(alpha = 0.12f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(topLeft, topLeft),
                        size = Size(arcSize, arcSize),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    // Progress (filled arc)
                    val progressAngle = 360f * animProgress.value
                    drawArc(
                        color = color,
                        startAngle = -90f,
                        sweepAngle = progressAngle,
                        useCenter = false,
                        topLeft = Offset(topLeft, topLeft),
                        size = Size(arcSize, arcSize),
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }

            // 3. Button Surface (circular gradient)
            Box(
                modifier =
                    Modifier
                        .size(size * 0.85f)
                        .clip(CircleShape)
                        .background(
                            brush =
                                Brush.verticalGradient(
                                    colors =
                                        listOf(
                                            color.lighten(0.15f),
                                            color.darken(0.10f),
                                        ),
                                ),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                // 4. Center content
                when {
                    loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(size * 0.3f),
                            color = Color.White,
                            strokeWidth = 3.dp,
                        )
                    }

                    showSuccess && successIcon != null -> {
                        successIcon()
                    }

                    showSuccess -> {
                        Text(
                            text = "\u2713", // checkmark
                            fontSize = (size.value * 0.35f).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }

                    else -> {
                        Text(
                            text = centerText,
                            fontSize = (size.value * 0.18f).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // 5. Ripple effect on press
            Canvas(modifier = Modifier.size(size * 1.2f)) {
                val rippleRadius = size.toPx() * 0.6f * rippleProgress.value
                val rippleAlpha = (0.3f * (1f - rippleProgress.value)).coerceIn(0f, 1f)

                drawCircle(
                    color = Color.White.copy(alpha = rippleAlpha),
                    radius = rippleRadius,
                )
            }
        }

        // Status / instruction
        if (description == null && title == null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = when {
                    disabled -> "Unavailable"
                    loading -> "Loading..."
                    hasCompleted -> "Complete"
                    isHolding -> "Release to cancel"
                    else -> "Press and hold"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Lighten a color by a fraction (0..1) towards white. */
private fun Color.lighten(fraction: Float): Color {
    val r = (red + (1f - red) * fraction).coerceIn(0f, 1f)
    val g = (green + (1f - green) * fraction).coerceIn(0f, 1f)
    val b = (blue + (1f - blue) * fraction).coerceIn(0f, 1f)
    return Color(r, g, b, alpha)
}

/** Darken a color by a fraction (0..1) towards black. */
private fun Color.darken(fraction: Float): Color {
    val r = (red * (1f - fraction)).coerceIn(0f, 1f)
    val g = (green * (1f - fraction)).coerceIn(0f, 1f)
    val b = (blue * (1f - fraction)).coerceIn(0f, 1f)
    return Color(r, g, b, alpha)
}
