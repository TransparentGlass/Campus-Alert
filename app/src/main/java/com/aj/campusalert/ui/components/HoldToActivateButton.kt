package com.aj.campusalert.ui.components

import android.media.SoundPool
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aj.campusalert.R
import com.aj.campusalert.holdtimer.HoldTimer
import com.aj.campusalert.holdtimer.HoldTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.contentDescription as semanticsContentDescription

// ---------------------------------------------------------------------------
// Named constants
// ---------------------------------------------------------------------------

private object AnimConstants {
    const val BREATHING_DURATION_MS = 1000
    const val BREATHING_MIN_SCALE = 0.98f
    const val BREATHING_MAX_SCALE = 1.0f
    const val SUCCESS_PULSE_SCALE = 1.05f
    const val SUCCESS_PULSE_DELAY_MS = 2000L
    const val PRESS_SCALE = 0.97f
    const val GLOW_FADE_DURATION_MS = 250
    const val RIPPLE_DURATION_MS = 500
    const val PROGRESS_UPDATE_INTERVAL_MS = 16L
    const val SPRING_DAMPING = 0.7f
    const val SUCCESS_DAMPING = 0.5f
    const val PROGRESS_DAMPING = 1f
}

private object GlowConstants {
    const val BASE_ALPHA = 0.08f
    const val INTENSITY_ALPHA_1 = 0.12f
    const val INTENSITY_ALPHA_2 = 0.16f
    const val INTENSITY_ALPHA_3 = 0.20f
    const val MAX_ALPHA_1 = 0.3f
    const val MAX_ALPHA_2 = 0.4f
    const val MAX_ALPHA_3 = 0.5f
    const val RADIUS_SCALE_1 = 0.9f
    const val RADIUS_SCALE_2 = 0.75f
    const val RADIUS_SCALE_3 = 0.6f
    const val OUTER_SIZE_SCALE = 1.8f
    const val MIDDLE_ALPHA_BASE = 0.12f
    const val INNER_ALPHA_BASE = 0.18f
}

private object RingConstants {
    val STROKE_WIDTH = 12.dp
    const val TRACK_ALPHA = 0.12f
}

private object ButtonSurfaceConstants {
    const val SIZE_SCALE = 0.85f
    const val GRADIENT_LIGHTEN = 0.15f
    const val GRADIENT_DARKEN = 0.10f
}

private object CenterContentConstants {
    const val LOADING_SIZE_SCALE = 0.3f
    const val SUCCESS_CHECK_SIZE_SCALE = 0.35f
    const val CENTER_TEXT_SIZE_SCALE = 0.18f
    val LOADING_STROKE_WIDTH = 3.dp
}

private object HapticConstants {
    const val TICK_THRESHOLD = 0.45f
}

private object RippleConstants {
    const val OUTER_SIZE_SCALE = 1.2f
    const val MAX_RADIUS_SCALE = 0.6f
    const val ALPHA_MULTIPLIER = 0.3f
}

// ---------------------------------------------------------------------------
// Config data class
// ---------------------------------------------------------------------------

data class HoldToActivateButtonConfig(
    val title: String? = null,
    val description: String? = null,
    val color: Color? = null,
    val size: Dp = 200.dp,
    val centerText: String = "HOLD",
    val successIcon: @Composable (() -> Unit)? = null,
    val durationMs: Long = 3000L,
    val showProgress: Boolean = true,
    val showGlow: Boolean = true,
    val disabled: Boolean = false,
    val loading: Boolean = false,
    val hapticEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val onProgress: (Float) -> Unit = {},
    val contentDescription: String? = null,
)

// ---------------------------------------------------------------------------
// Parameter-bundle data classes
// ---------------------------------------------------------------------------

private data class GestureInput(
    val timer: HoldTimer,
    val animProgress: Animatable<Float, AnimationVector1D>,
    val buttonScale: Animatable<Float, AnimationVector1D>,
    val glowIntensity: Animatable<Float, AnimationVector1D>,
    val rippleProgress: Animatable<Float, AnimationVector1D>,
    val soundPool: SoundPool,
    val clickSoundId: Int,
)

private data class SuccessInput(
    val hasCompleted: Boolean,
    val buttonScale: Animatable<Float, AnimationVector1D>,
    val glowIntensity: Animatable<Float, AnimationVector1D>,
    val animProgress: Animatable<Float, AnimationVector1D>,
    val soundPool: SoundPool,
    val completeSoundId: Int,
    val soundEnabled: Boolean,
    val hapticEnabled: Boolean,
)

private data class ContentVisuals(
    val resolvedColor: Color,
    val glowAlphas: GlowAlphas,
    val animProgressValue: Float,
    val showSuccess: Boolean,
    val rippleProgressValue: Float,
    val isHolding: Boolean,
    val hasCompleted: Boolean,
)

// ---------------------------------------------------------------------------
// Public composable
// ---------------------------------------------------------------------------

@Composable
fun HoldToActivateButton(
    config: HoldToActivateButtonConfig = HoldToActivateButtonConfig(),
    onHoldStart: () -> Unit = {},
    onHoldCancel: () -> Unit = {},
    onComplete: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val resolvedColor = config.color ?: MaterialTheme.colorScheme.primary
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    var isHolding by remember { mutableStateOf(false) }
    var hasCompleted by remember { mutableStateOf(false) }
    var showSuccess by remember { mutableStateOf(false) }

    val timer =
        remember {
            HoldTimer(durationMs = config.durationMs, onComplete = {
                onComplete()
                hasCompleted = true
            })
        }

    val animProgress = remember { Animatable(0f) }
    val buttonScale = remember { Animatable(1f) }
    val glowIntensity = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val breathingScale = remember { Animatable(1f) }

    val soundPool = remember { SoundPool.Builder().setMaxStreams(2).build() }
    val clickSoundId = remember { soundPool.load(context, R.raw.hold_start, 1) }
    val completeSoundId = remember { soundPool.load(context, R.raw.hold_complete, 1) }
    DisposableEffect(Unit) { onDispose { soundPool.release() } }

    HoldButtonBreathingAnimation(isHolding = isHolding, breathingScale = breathingScale)
    HoldButtonSuccessAnimation(
        input =
            SuccessInput(
                hasCompleted,
                buttonScale,
                glowIntensity,
                animProgress,
                soundPool,
                completeSoundId,
                config.soundEnabled,
                config.hapticEnabled,
            ),
        showSuccess = { showSuccess = it },
        onResetComplete = {
            hasCompleted = false
            timer.reset()
            isHolding = false
        },
        coroutineScope = coroutineScope,
        haptic = haptic,
    )

    val gestureModifier =
        createGestureModifier(
            config = config,
            input = GestureInput(timer, animProgress, buttonScale, glowIntensity, rippleProgress, soundPool, clickSoundId),
            coroutineScope = coroutineScope,
            haptic = haptic,
            onHoldStart = onHoldStart,
            onHoldCancel = onHoldCancel,
            hasCompleted = { hasCompleted },
        )

    val glowOuter =
        (GlowConstants.BASE_ALPHA + glowIntensity.value * GlowConstants.INTENSITY_ALPHA_1).coerceIn(
            0f,
            GlowConstants.MAX_ALPHA_1,
        )
    val glowMiddle =
        (GlowConstants.MIDDLE_ALPHA_BASE + glowIntensity.value * GlowConstants.INTENSITY_ALPHA_2).coerceIn(
            0f,
            GlowConstants.MAX_ALPHA_2,
        )
    val glowInner =
        (GlowConstants.INNER_ALPHA_BASE + glowIntensity.value * GlowConstants.INTENSITY_ALPHA_3).coerceIn(
            0f,
            GlowConstants.MAX_ALPHA_3,
        )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        HeaderSection(title = config.title, description = config.description)
        HoldToActivateButtonContent(
            config = config,
            visuals =
                ContentVisuals(
                    resolvedColor,
                    GlowAlphas(glowOuter, glowMiddle, glowInner),
                    animProgress.value,
                    showSuccess,
                    rippleProgress.value,
                    isHolding,
                    hasCompleted,
                ),
            boxModifier =
                Modifier
                    .then(
                        if (config.contentDescription !=
                            null
                        ) {
                            Modifier.semantics { semanticsContentDescription = config.contentDescription }
                        } else {
                            Modifier
                        },
                    ).graphicsLayer {
                        scaleX = buttonScale.value * breathingScale.value
                        scaleY = buttonScale.value * breathingScale.value
                    }.then(gestureModifier)
                    .size(config.size),
        )
    }
}

// ---------------------------------------------------------------------------
// Animation side-effects
// ---------------------------------------------------------------------------

@Composable
private fun HoldButtonBreathingAnimation(
    isHolding: Boolean,
    breathingScale: Animatable<Float, AnimationVector1D>,
) {
    LaunchedEffect(isHolding) {
        if (isHolding) {
            while (true) {
                breathingScale.animateTo(
                    AnimConstants.BREATHING_MIN_SCALE,
                    tween(AnimConstants.BREATHING_DURATION_MS, easing = EaseInOutCubic),
                )
                breathingScale.animateTo(
                    AnimConstants.BREATHING_MAX_SCALE,
                    tween(AnimConstants.BREATHING_DURATION_MS, easing = EaseInOutCubic),
                )
            }
        } else {
            breathingScale.snapTo(1f)
        }
    }
}

@Composable
private fun HoldButtonSuccessAnimation(
    input: SuccessInput,
    showSuccess: (Boolean) -> Unit,
    onResetComplete: () -> Unit,
    coroutineScope: CoroutineScope,
    haptic: HapticFeedback,
) {
    LaunchedEffect(input.hasCompleted) {
        if (!input.hasCompleted) return@LaunchedEffect
        showSuccess(true)
        input.buttonScale.animateTo(
            AnimConstants.SUCCESS_PULSE_SCALE,
            spring(dampingRatio = AnimConstants.SUCCESS_DAMPING, stiffness = Spring.StiffnessMedium),
        )
        if (input.soundEnabled) input.soundPool.play(input.completeSoundId, 1f, 1f, 1, 0, 1f)
        if (input.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        input.buttonScale.animateTo(1f, spring(dampingRatio = AnimConstants.SUCCESS_DAMPING, stiffness = Spring.StiffnessMedium))
        delay(AnimConstants.SUCCESS_PULSE_DELAY_MS)
        showSuccess(false)
        coroutineScope.launch { input.animProgress.animateTo(0f, spring(dampingRatio = AnimConstants.SPRING_DAMPING)) }
        coroutineScope.launch { input.glowIntensity.animateTo(0f, tween(durationMillis = AnimConstants.GLOW_FADE_DURATION_MS)) }
        onResetComplete()
    }
}

// ---------------------------------------------------------------------------
// Extracted sub-composables
// ---------------------------------------------------------------------------

@Composable
private fun HeaderSection(
    title: String?,
    description: String?,
) {
    title?.let { t ->
        Text(
            text = t,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
    description?.let { d ->
        Text(
            text = d,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun HoldToActivateButtonContent(
    config: HoldToActivateButtonConfig,
    visuals: ContentVisuals,
    boxModifier: Modifier,
) {
    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        if (config.showGlow) {
            HoldToActivateButtonGlow(dpSize = config.size, color = visuals.resolvedColor, glowAlphas = visuals.glowAlphas)
        }
        if (config.showProgress) {
            HoldToActivateButtonProgressRing(dpSize = config.size, color = visuals.resolvedColor, progress = visuals.animProgressValue)
        }
        HoldToActivateButtonButtonSurface(
            dpSize = config.size,
            color = visuals.resolvedColor,
            loading = config.loading,
            showSuccess = visuals.showSuccess,
            successIcon = config.successIcon,
            centerText = config.centerText,
        )
        // Ripple (inlined to reduce function count)
        Canvas(modifier = Modifier.size(config.size * RippleConstants.OUTER_SIZE_SCALE)) {
            val canvasSize = this.size
            val rippleRadius = (canvasSize.width / 2f) * RippleConstants.MAX_RADIUS_SCALE * visuals.rippleProgressValue
            val rippleAlpha = (RippleConstants.ALPHA_MULTIPLIER * (1f - visuals.rippleProgressValue)).coerceIn(0f, 1f)
            drawCircle(color = Color.White.copy(alpha = rippleAlpha), radius = rippleRadius)
        }
        if (config.title == null && config.description == null) {
            HoldToActivateButtonStatusText(
                loading = config.loading,
                disabled = config.disabled,
                hasCompleted = visuals.hasCompleted,
                isHolding = visuals.isHolding,
            )
        }
    }
}

@Composable
private fun HoldToActivateButtonGlow(
    dpSize: Dp,
    color: Color,
    glowAlphas: GlowAlphas,
) {
    Canvas(modifier = Modifier.size(dpSize * GlowConstants.OUTER_SIZE_SCALE)) {
        val px = dpSize.toPx()
        drawCircle(color = color.copy(alpha = glowAlphas.outer), radius = px * GlowConstants.RADIUS_SCALE_1)
        drawCircle(color = color.copy(alpha = glowAlphas.middle), radius = px * GlowConstants.RADIUS_SCALE_2)
        drawCircle(color = color.copy(alpha = glowAlphas.inner), radius = px * GlowConstants.RADIUS_SCALE_3)
    }
}

@Composable
private fun HoldToActivateButtonProgressRing(
    dpSize: Dp,
    color: Color,
    progress: Float,
) {
    Canvas(modifier = Modifier.size(dpSize)) {
        val strokeWidth = RingConstants.STROKE_WIDTH.toPx()
        val arcSize = dpSize.toPx() - strokeWidth
        val topLeft = strokeWidth / 2f
        drawArc(
            color = color.copy(alpha = RingConstants.TRACK_ALPHA),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(topLeft, topLeft),
            size = Size(arcSize, arcSize),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 360f * progress,
            useCenter = false,
            topLeft = Offset(topLeft, topLeft),
            size = Size(arcSize, arcSize),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun HoldToActivateButtonButtonSurface(
    dpSize: Dp,
    color: Color,
    loading: Boolean,
    showSuccess: Boolean,
    successIcon: @Composable (() -> Unit)?,
    centerText: String,
) {
    Box(
        modifier =
            Modifier.size(dpSize * ButtonSurfaceConstants.SIZE_SCALE).clip(CircleShape).background(
                brush =
                    Brush.verticalGradient(
                        colors =
                            listOf(
                                color.shiftBrightness(ButtonSurfaceConstants.GRADIENT_LIGHTEN),
                                color.shiftBrightness(-ButtonSurfaceConstants.GRADIENT_DARKEN),
                            ),
                    ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            loading ->
                CircularProgressIndicator(
                    modifier = Modifier.size(dpSize * CenterContentConstants.LOADING_SIZE_SCALE),
                    color = Color.White,
                    strokeWidth = CenterContentConstants.LOADING_STROKE_WIDTH,
                )
            showSuccess && successIcon != null -> successIcon()
            showSuccess ->
                Text(
                    text = "\u2713",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    fontSize = (dpSize.value * CenterContentConstants.SUCCESS_CHECK_SIZE_SCALE).sp,
                )
            else ->
                Text(
                    text = centerText,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    fontSize = (dpSize.value * CenterContentConstants.CENTER_TEXT_SIZE_SCALE).sp,
                )
        }
    }
}

@Composable
private fun HoldToActivateButtonStatusText(
    loading: Boolean,
    disabled: Boolean,
    hasCompleted: Boolean,
    isHolding: Boolean,
) {
    Spacer(modifier = Modifier.height(12.dp))
    Text(
        text =
            when {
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

// ---------------------------------------------------------------------------
// Gesture modifier
// ---------------------------------------------------------------------------

@Composable
private fun createGestureModifier(
    config: HoldToActivateButtonConfig,
    input: GestureInput,
    coroutineScope: CoroutineScope,
    haptic: HapticFeedback,
    onHoldStart: () -> Unit,
    onHoldCancel: () -> Unit,
    hasCompleted: () -> Boolean,
): Modifier {
    if (config.disabled) return Modifier
    return Modifier.pointerInput(config.durationMs, config.disabled) {
        detectTapGestures(onPress = {
            if (hasCompleted()) return@detectTapGestures
            input.timer.start(System.currentTimeMillis())
            onHoldStart()
            if (config.hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            if (config.soundEnabled) input.soundPool.play(input.clickSoundId, 1f, 1f, 1, 0, 1f)

            coroutineScope.launch {
                input.buttonScale.animateTo(
                    AnimConstants.PRESS_SCALE,
                    spring(dampingRatio = AnimConstants.SPRING_DAMPING),
                )
            }
            coroutineScope.launch { input.glowIntensity.animateTo(1f, tween(durationMillis = AnimConstants.GLOW_FADE_DURATION_MS)) }
            coroutineScope.launch {
                input.rippleProgress.snapTo(0f)
                input.rippleProgress.animateTo(1f, tween(durationMillis = AnimConstants.RIPPLE_DURATION_MS))
            }

            var hapticTickFired = false

            val progressJob =
                coroutineScope.launch {
                    while (input.timer.state != HoldTimerState.Completed && input.timer.state != HoldTimerState.Cancelled) {
                        input.timer.update(System.currentTimeMillis())
                        input.animProgress.animateTo(
                            input.timer.progress,
                            spring(dampingRatio = AnimConstants.PROGRESS_DAMPING, stiffness = Spring.StiffnessMediumLow),
                        )
                        config.onProgress(input.timer.progress)
                        if (config.hapticEnabled && !hapticTickFired && input.timer.progress >= HapticConstants.TICK_THRESHOLD) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            hapticTickFired = true
                        }
                        delay(AnimConstants.PROGRESS_UPDATE_INTERVAL_MS)
                    }
                }

            tryAwaitRelease()

            if (input.timer.state != HoldTimerState.Completed) {
                input.timer.cancel()
                onHoldCancel()
                progressJob.cancel()
                coroutineScope.launch { input.animProgress.animateTo(0f, spring(dampingRatio = AnimConstants.SPRING_DAMPING)) }
                coroutineScope.launch { input.buttonScale.animateTo(1f, spring(dampingRatio = AnimConstants.SPRING_DAMPING)) }
                coroutineScope.launch { input.glowIntensity.animateTo(0f, tween(durationMillis = AnimConstants.GLOW_FADE_DURATION_MS)) }
            }
        })
    }
}

// ---------------------------------------------------------------------------
// GlowAlphas data class
// ---------------------------------------------------------------------------

private data class GlowAlphas(
    val outer: Float,
    val middle: Float,
    val inner: Float,
)

// ---------------------------------------------------------------------------
// Color utility
// ---------------------------------------------------------------------------

private fun Color.shiftBrightness(fraction: Float): Color =
    Color(
        red = if (fraction >= 0f) (red + (1f - red) * fraction).coerceIn(0f, 1f) else (red * (1f + fraction)).coerceIn(0f, 1f),
        green = if (fraction >= 0f) (green + (1f - green) * fraction).coerceIn(0f, 1f) else (green * (1f + fraction)).coerceIn(0f, 1f),
        blue = if (fraction >= 0f) (blue + (1f - blue) * fraction).coerceIn(0f, 1f) else (blue * (1f + fraction)).coerceIn(0f, 1f),
        alpha = alpha,
    )
