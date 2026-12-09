package com.rcmiku.music.ui.design

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import kotlinx.coroutines.CancellationException
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

internal const val SKELETON_BLUR_IN_DURATION_MS = 700
internal const val SKELETON_BLUR_IN_RADIUS_DP = 14f
internal const val SKELETON_BLUR_IN_QUANTIZED_LEVELS = 24
internal const val SKELETON_EXIT_CUTOFF = 0.85f

val SkeletonBlurInEasing: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

private data class BlurEffectCacheKey(
    val density: Float,
    val maxBlurDp: Float,
    val edgeTreatment: TileMode
)

private val blurEffectCache = ConcurrentHashMap<BlurEffectCacheKey, Array<BlurEffect>>()

internal fun computeBlurInAlpha(progress: Float): Float {
    if (!progress.isFinite()) return 1f
    return progress.coerceIn(0f, 1f)
}

internal fun computeBlurInRadiusDp(
    progress: Float,
    maxBlurDp: Float = SKELETON_BLUR_IN_RADIUS_DP
): Float {
    if (!progress.isFinite() || progress >= 1f || !maxBlurDp.isFinite() || maxBlurDp <= 0f) {
        return 0f
    }
    return maxBlurDp * (1f - progress.coerceIn(0f, 1f))
}

internal fun quantizedBlurInLevelIndex(
    progress: Float,
    levels: Int = SKELETON_BLUR_IN_QUANTIZED_LEVELS
): Int {
    if (!progress.isFinite() || progress >= 0.995f || levels <= 0) return -1
    val blurFraction = 1f - progress.coerceIn(0f, 1f)
    if (blurFraction <= 0.005f) return -1
    return ((blurFraction * levels).roundToInt() - 1).coerceIn(0, levels - 1)
}

internal fun computeSkeletonExitAlpha(progress: Float): Float {
    if (!progress.isFinite()) return 0f
    return (1f - (progress.coerceIn(0f, 1f) / SKELETON_EXIT_CUTOFF)).coerceIn(0f, 1f)
}

internal fun shouldPlaySkeletonBlurIn(
    armed: Boolean,
    isInspectionMode: Boolean
): Boolean = armed && !isInspectionMode

/**
 * Returns a cached table of quantized [BlurEffect] instances for GPU-friendly blur-in transitions
 * on Android 12+ (API 31+), or `null` on older API levels.
 */
@Composable
fun rememberBlurInEffects(
    maxBlurDp: Float = SKELETON_BLUR_IN_RADIUS_DP,
    edgeTreatment: TileMode = TileMode.Decal
): Array<BlurEffect>? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || maxBlurDp <= 0f) return null
    val density = LocalDensity.current.density
    if (!density.isFinite() || density <= 0f) return null
    val key = BlurEffectCacheKey(density = density, maxBlurDp = maxBlurDp, edgeTreatment = edgeTreatment)
    return remember(key) {
        blurEffectCache.getOrPut(key) {
            Array(SKELETON_BLUR_IN_QUANTIZED_LEVELS) { index ->
                val radiusPx = (
                    maxBlurDp *
                        ((index + 1).toFloat() / SKELETON_BLUR_IN_QUANTIZED_LEVELS) *
                        density
                    ).coerceAtLeast(0.5f)
                BlurEffect(
                    radiusX = radiusPx,
                    radiusY = radiusPx,
                    edgeTreatment = edgeTreatment
                )
            }
        }
    }
}

/**
 * Applies fail-safe blur-in opacity and quantized blur [RenderEffect] driven by [progressProvider].
 * When progress reaches 1f, `renderEffect` is cleared to `null` and `alpha` settles at `1f`.
 */
fun Modifier.blurInReveal(
    progressProvider: () -> Float,
    blurEffects: Array<BlurEffect>?
): Modifier = graphicsLayer {
    val progress = progressProvider()
    alpha = computeBlurInAlpha(progress)
    val blurIndex = quantizedBlurInLevelIndex(progress)
    renderEffect = if (blurEffects != null && blurIndex >= 0) blurEffects[blurIndex] else null
}

/**
 * Tracks a fail-safe blur-in progress state from `0f` to `1f` when transitioning out of a visible
 * skeleton state. Defaults to `1f` so content stays visible if effects do not run or fail.
 */
@Composable
fun rememberSkeletonBlurInProgress(
    isSkeletonVisible: Boolean,
    key: Any? = Unit,
    durationMillis: Int = SKELETON_BLUR_IN_DURATION_MS
): State<Float> {
    val isInspectionMode = LocalInspectionMode.current
    val animatable = remember(key) { Animatable(1f) }
    var armed by remember(key) { mutableStateOf(false) }

    val settledState = rememberUpdatedState(1f)

    LaunchedEffect(key, isSkeletonVisible, isInspectionMode) {
        if (isInspectionMode) {
            armed = false
            animatable.snapTo(1f)
        } else if (isSkeletonVisible) {
            armed = true
            animatable.snapTo(0f)
        } else if (armed) {
            armed = false
            try {
                animatable.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMillis,
                        easing = SkeletonBlurInEasing
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                animatable.snapTo(1f)
            }
        } else if (animatable.value < 1f) {
            animatable.snapTo(1f)
        }
    }

    return if (isInspectionMode) {
        settledState
    } else {
        animatable.asState()
    }
}

/**
 * Transitions from [skeleton] to [content] using a blur-in reveal on [content] and a smooth exit
 * fade on the outgoing [skeleton] without affecting [content] measurement or layout.
 */
@Composable
fun SkeletonBlurInBox(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    key: Any? = Unit,
    maxBlurDp: Float = SKELETON_BLUR_IN_RADIUS_DP,
    edgeTreatment: TileMode = TileMode.Decal,
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val revealProgress = rememberSkeletonBlurInProgress(
        isSkeletonVisible = isLoading,
        key = key
    )
    val blurEffects = rememberBlurInEffects(
        maxBlurDp = maxBlurDp,
        edgeTreatment = edgeTreatment
    )
    val showExitingSkeleton by remember(key, revealProgress) {
        derivedStateOf { revealProgress.value < SKELETON_EXIT_CUTOFF }
    }

    Box(
        modifier = modifier,
        contentAlignment = contentAlignment
    ) {
        if (isLoading) {
            skeleton()
        } else {
            if (showExitingSkeleton) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clipToBounds()
                        .graphicsLayer {
                            alpha = computeSkeletonExitAlpha(revealProgress.value)
                        },
                    contentAlignment = contentAlignment
                ) {
                    skeleton()
                }
            }
            Box(
                modifier = Modifier.blurInReveal(
                    progressProvider = { revealProgress.value },
                    blurEffects = blurEffects
                ),
                contentAlignment = contentAlignment
            ) {
                content()
            }
        }
    }
}
