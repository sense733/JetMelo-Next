package com.rcmiku.music.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

const val THEME_REVEAL_DURATION_MS = 600
val ThemeRevealEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
internal val REVEAL_MASK_COLOR = Color.Black
private const val CAPTURE_TIMEOUT_MS = 250L

internal enum class ThemeRevealDirection {
    EXPAND_NEW,
    CONTRACT_OLD
}

internal fun resolveDarkTheme(mode: ThemeMode, isSystemDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

internal fun resolveThemeRevealDirection(
    currentMode: ThemeMode,
    targetMode: ThemeMode,
    isSystemDark: Boolean
): ThemeRevealDirection? {
    val currentDark = resolveDarkTheme(currentMode, isSystemDark)
    val targetDark = resolveDarkTheme(targetMode, isSystemDark)
    if (currentDark == targetDark) return null
    return if (targetDark) {
        ThemeRevealDirection.EXPAND_NEW
    } else {
        ThemeRevealDirection.CONTRACT_OLD
    }
}

internal fun clampRevealOrigin(
    origin: Offset?,
    containerWidth: Float,
    containerHeight: Float
): Offset {
    if (containerWidth <= 0f || containerHeight <= 0f) return Offset.Zero
    val fallback = Offset(containerWidth / 2f, containerHeight / 2f)
    if (origin == null || origin == Offset.Unspecified || !origin.x.isFinite() || !origin.y.isFinite()) {
        return fallback
    }
    return Offset(
        x = origin.x.coerceIn(0f, containerWidth),
        y = origin.y.coerceIn(0f, containerHeight)
    )
}

internal fun computeMaxRevealRadius(
    origin: Offset,
    containerWidth: Float,
    containerHeight: Float
): Float {
    if (containerWidth <= 0f || containerHeight <= 0f) return 0f
    val clamped = clampRevealOrigin(origin, containerWidth, containerHeight)
    val maxX = max(clamped.x, containerWidth - clamped.x)
    val maxY = max(clamped.y, containerHeight - clamped.y)
    return hypot(maxX, maxY)
}

internal fun computeRevealCircleRadius(
    maxRadius: Float,
    progress: Float,
    direction: ThemeRevealDirection
): Float {
    if (maxRadius <= 0f) return 0f
    val clampedProgress = progress.coerceIn(0f, 1f)
    return when (direction) {
        ThemeRevealDirection.EXPAND_NEW -> maxRadius * clampedProgress
        ThemeRevealDirection.CONTRACT_OLD -> maxRadius * (1f - clampedProgress)
    }
}

/**
 * Coordinates circular theme transitions from a screen-space origin.
 */
@Stable
interface ThemeTransitionController {
    /**
     * Effective theme mode currently displayed by [ThemeTransitionHost].
     */
    val currentThemeMode: ThemeMode

    /**
     * Requests a switch to [targetMode], optionally revealing from [originOnScreen].
     *
     * @param targetMode Target theme mode to apply and persist.
     * @param originOnScreen Screen-space touch origin in pixels, or null to fall back to center.
     */
    fun requestThemeChange(targetMode: ThemeMode, originOnScreen: Offset? = null)
}

/**
 * Provides the nearest [ThemeTransitionController] hosted by [ThemeTransitionHost], or null if none.
 */
val LocalThemeTransitionController = staticCompositionLocalOf<ThemeTransitionController?> { null }

@Immutable
private data class ThemeRevealOverlayState(
    val snapshot: ImageBitmap,
    val origin: Offset,
    val maxRadius: Float,
    val direction: ThemeRevealDirection
)

/**
 * Hosts a full-screen circular reveal transition when switching between light and dark themes.
 *
 * @param persistedThemeMode Persisted theme mode backed by preferences storage.
 * @param onPersistThemeMode Suspend callback invoked to persist the selected [ThemeMode].
 * @param content Application content receiving the active effective [ThemeMode].
 */
@Composable
fun ThemeTransitionHost(
    persistedThemeMode: ThemeMode,
    onPersistThemeMode: suspend (ThemeMode) -> Unit,
    content: @Composable (effectiveThemeMode: ThemeMode) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val captureGraphicsLayer = rememberGraphicsLayer()
    val isSystemDark by rememberUpdatedState(isSystemInDarkTheme())
    val latestOnPersist by rememberUpdatedState(onPersistThemeMode)
    val latestPersistedMode by rememberUpdatedState(persistedThemeMode)

    var overrideThemeMode by remember { mutableStateOf<ThemeMode?>(null) }
    var captureSignal by remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }
    var activeOverlay by remember { mutableStateOf<ThemeRevealOverlayState?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var rootCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    val revealProgress = remember { Animatable(0f) }

    val effectiveThemeMode = overrideThemeMode ?: persistedThemeMode

    LaunchedEffect(persistedThemeMode, overrideThemeMode, isBusy) {
        if (!isBusy && overrideThemeMode != null && persistedThemeMode == overrideThemeMode) {
            overrideThemeMode = null
        }
    }

    val controller = remember {
        object : ThemeTransitionController {
            override val currentThemeMode: ThemeMode
                get() = overrideThemeMode ?: latestPersistedMode

            override fun requestThemeChange(targetMode: ThemeMode, originOnScreen: Offset?) {
                val previousMode = currentThemeMode
                val persistUpdate: () -> Unit = {
                    overrideThemeMode = targetMode
                    coroutineScope.launch {
                        latestOnPersist(targetMode)
                    }
                }

                if (isBusy) {
                    activeJob?.cancel()
                    activeJob = null
                    captureSignal = null
                    activeOverlay = null
                    isBusy = false
                    persistUpdate()
                    return
                }

                if (targetMode == previousMode) return

                val direction = resolveThemeRevealDirection(
                    currentMode = previousMode,
                    targetMode = targetMode,
                    isSystemDark = isSystemDark
                )

                if (direction == null) {
                    persistUpdate()
                    return
                }

                val coords = rootCoordinates?.takeIf { it.isAttached }
                val containerWidth = coords?.size?.width?.toFloat() ?: 0f
                val containerHeight = coords?.size?.height?.toFloat() ?: 0f
                if (coords == null || containerWidth <= 0f || containerHeight <= 0f) {
                    persistUpdate()
                    return
                }

                isBusy = true
                activeJob = coroutineScope.launch {
                    try {
                        val signal = CompletableDeferred<Unit>()
                        captureSignal = signal
                        val capturedSignal = withTimeoutOrNull(CAPTURE_TIMEOUT_MS) {
                            signal.await()
                            true
                        } == true
                        captureSignal = null

                        if (!capturedSignal) {
                            persistUpdate()
                            return@launch
                        }

                        // Wait one frame so the recorded graphics layer finishes committing before rasterization.
                        withFrameNanos {}
                        val snapshot = runCatching { captureGraphicsLayer.toImageBitmap() }.getOrNull()
                        if (snapshot == null || snapshot.width <= 0 || snapshot.height <= 0) {
                            persistUpdate()
                            return@launch
                        }

                        val localOrigin = if (originOnScreen != null && originOnScreen != Offset.Unspecified) {
                            runCatching { coords.screenToLocal(originOnScreen) }.getOrNull()
                        } else {
                            null
                        }
                        val clampedOrigin = clampRevealOrigin(localOrigin, containerWidth, containerHeight)
                        val maxRadius = computeMaxRevealRadius(clampedOrigin, containerWidth, containerHeight)
                        if (maxRadius <= 0f) {
                            persistUpdate()
                            return@launch
                        }

                        revealProgress.snapTo(0f)
                        activeOverlay = ThemeRevealOverlayState(
                            snapshot = snapshot,
                            origin = clampedOrigin,
                            maxRadius = maxRadius,
                            direction = direction
                        )
                        persistUpdate()

                        withFrameNanos {}
                        revealProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = THEME_REVEAL_DURATION_MS,
                                easing = ThemeRevealEasing
                            )
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        persistUpdate()
                    } finally {
                        captureSignal = null
                        activeOverlay = null
                        isBusy = false
                        activeJob = null
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalThemeTransitionController provides controller) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates ->
                    rootCoordinates = coordinates
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val signal = captureSignal
                        if (signal != null) {
                            captureGraphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(captureGraphicsLayer)
                            if (!signal.isCompleted) {
                                signal.complete(Unit)
                            }
                        } else {
                            drawContent()
                        }
                    }
            ) {
                content(effectiveThemeMode)
            }

            activeOverlay?.let { overlay ->
                ThemeCircleRevealOverlay(
                    overlay = overlay,
                    progressProvider = { revealProgress.value }
                )
            }
        }
    }
}

@Composable
private fun ThemeCircleRevealOverlay(
    overlay: ThemeRevealOverlayState,
    progressProvider: () -> Float
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
    ) {
        val progress = progressProvider().coerceIn(0f, 1f)
        if (progress >= 1f) return@Canvas

        val dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
        if (dstSize.width <= 0 || dstSize.height <= 0) return@Canvas

        val radius = computeRevealCircleRadius(
            maxRadius = overlay.maxRadius,
            progress = progress,
            direction = overlay.direction
        )

        when (overlay.direction) {
            ThemeRevealDirection.EXPAND_NEW -> {
                drawImage(
                    image = overlay.snapshot,
                    dstSize = dstSize
                )
                if (radius > 0f) {
                    drawCircle(
                        color = REVEAL_MASK_COLOR,
                        radius = radius,
                        center = overlay.origin,
                        blendMode = BlendMode.DstOut
                    )
                }
            }

            ThemeRevealDirection.CONTRACT_OLD -> {
                if (progress <= 0f) {
                    drawImage(
                        image = overlay.snapshot,
                        dstSize = dstSize
                    )
                } else if (radius > 0f) {
                    drawCircle(
                        color = REVEAL_MASK_COLOR,
                        radius = radius,
                        center = overlay.origin
                    )
                    drawImage(
                        image = overlay.snapshot,
                        dstSize = dstSize,
                        blendMode = BlendMode.SrcIn
                    )
                }
            }
        }
    }
}
