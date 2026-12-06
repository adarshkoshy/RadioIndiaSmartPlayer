package `in`.radioindia.smartplayer.ui

import android.animation.ValueAnimator
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize

/**
 * Provides whether the user has disabled or minimized system animations
 * (`animator_duration_scale == 0f` or `!ValueAnimator.areAnimatorsEnabled()`).
 */
val LocalReducedMotion: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/**
 * Exact motion tokens for the Warm Broadcast Console interface.
 * Every spring uses zero bounce (`Spring.DampingRatioNoBouncy`).
 */
object StudioMotionTokens {
    const val PRESS_SCALE = 0.96f
    const val PRESS_DURATION_MS = 120
    const val BAR_ENTER_DURATION_MS = 260
    const val BAR_EXIT_DURATION_MS = 150
    const val ICON_ENTER_DURATION_MS = 220
    const val ICON_EXIT_DURATION_MS = 140
    const val REDUCED_FADE_DURATION_MS = 120
    const val SIGNAL_PULSE_DURATION_MS = 1600

    fun <T> noBounceSpring(
        stiffness: Float = Spring.StiffnessMediumLow
    ): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = stiffness
    )
}

private fun readSystemReducedMotion(context: Context): Boolean {
    val scaleZero = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)
    val animatorsDisabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching { !ValueAnimator.areAnimatorsEnabled() }.getOrDefault(false)
    } else {
        false
    }
    return scaleZero || animatorsDisabled
}

/**
 * Observes system reduced-motion settings and provides [LocalReducedMotion]
 * to the Compose hierarchy.
 */
@Composable
fun ProvideStudioMotion(content: @Composable () -> Unit) {
    val context = LocalContext.current
    var reducedMotion by remember(context) {
        mutableStateOf(readSystemReducedMotion(context))
    }

    DisposableEffect(context) {
        val resolver = runCatching { context.contentResolver }.getOrNull()
        val uri = runCatching {
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        }.getOrNull()
        val observer = if (resolver != null && uri != null) {
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    reducedMotion = readSystemReducedMotion(context)
                }
            }
        } else {
            null
        }
        if (resolver != null && uri != null && observer != null) {
            runCatching { resolver.registerContentObserver(uri, false, observer) }
        }
        onDispose {
            if (resolver != null && observer != null) {
                runCatching { resolver.unregisterContentObserver(observer) }
            }
        }
    }

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion, content = content)
}

/**
 * Tactile 0.96f press scale over 120ms using an existing [InteractionSource].
 * Disabled controls and reduced-motion environments keep scale at 1.0f.
 */
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    reducedMotion: Boolean? = null
): Modifier = composed {
    val isReduced = reducedMotion ?: LocalReducedMotion.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val targetScale = if (enabled && !isReduced && isPressed) {
        StudioMotionTokens.PRESS_SCALE
    } else {
        1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(
            durationMillis = StudioMotionTokens.PRESS_DURATION_MS,
            easing = FastOutSlowInEasing
        ),
        label = "studio_press_scale"
    )
    if (scale == 1f) this else graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Standalone 0.96f press scale over 120ms observing initial pointer pass without
 * consuming click events. Disabled controls and reduced-motion keep scale at 1.0f.
 */
fun Modifier.pressScale(
    enabled: Boolean = true,
    reducedMotion: Boolean? = null
): Modifier = composed {
    val isReduced = reducedMotion ?: LocalReducedMotion.current
    var pressed by remember { mutableStateOf(false) }
    val targetScale = if (enabled && !isReduced && pressed) {
        StudioMotionTokens.PRESS_SCALE
    } else {
        1f
    }
    val scale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(
            durationMillis = StudioMotionTokens.PRESS_DURATION_MS,
            easing = FastOutSlowInEasing
        ),
        label = "studio_pointer_press_scale"
    )
    val pointerModifier = if (!enabled || isReduced) {
        Modifier
    } else {
        Modifier.pointerInput(enabled, isReduced) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val anyDown = event.changes.any { it.pressed }
                    if (pressed != anyDown) {
                        pressed = anyDown
                    }
                }
            }
        }
    }
    if (scale == 1f) {
        pointerModifier
    } else {
        pointerModifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    }
}

/**
 * Calm live signal pulse (0.55f..1.0f over 1600ms) active only while playing
 * and reduced motion is off.
 */
@Composable
fun rememberLiveSignalAlpha(isPlaying: Boolean): Float {
    val reducedMotion = LocalReducedMotion.current
    if (!isPlaying || reducedMotion) return 1f
    val transition = rememberInfiniteTransition(label = "studio_live_signal")
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = StudioMotionTokens.SIGNAL_PULSE_DURATION_MS,
                easing = EaseInOutSine
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "studio_live_signal_alpha"
    )
    return alpha
}

/**
 * Zero-bounce spring container resize that snaps immediately under reduced motion.
 */
fun Modifier.studioAnimateContentSize(): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        this
    } else {
        animateContentSize(
            animationSpec = StudioMotionTokens.noBounceSpring<IntSize>()
        )
    }
}

/**
 * Contextual icon swap transition for Play/Pause, Mute/Unmute, and Retry buttons.
 * Uses crisp 120ms cross-fade under reduced motion.
 */
fun <S> AnimatedContentTransitionScope<S>.studioIconSwapTransform(
    reducedMotion: Boolean
): ContentTransform = if (reducedMotion) {
    fadeIn(tween(StudioMotionTokens.REDUCED_FADE_DURATION_MS)) togetherWith
        fadeOut(tween(StudioMotionTokens.REDUCED_FADE_DURATION_MS))
} else {
    (fadeIn(tween(StudioMotionTokens.ICON_ENTER_DURATION_MS)) +
        scaleIn(
            initialScale = 0.85f,
            animationSpec = tween(
                durationMillis = StudioMotionTokens.ICON_ENTER_DURATION_MS,
                easing = FastOutSlowInEasing
            )
        )) togetherWith fadeOut(tween(StudioMotionTokens.ICON_EXIT_DURATION_MS))
}
