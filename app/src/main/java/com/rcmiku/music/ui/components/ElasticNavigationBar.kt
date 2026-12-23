package com.rcmiku.music.ui.components

import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private const val LEAD_STIFFNESS = 300f
private const val LEAD_DAMPING = 20f
private const val TRAIL_STIFFNESS = 90f
private const val TRAIL_DAMPING = 17f
private const val SUBSTEP_SEC = 1f / 240f
private const val POSITION_EPSILON_PX = 0.25f
private const val VELOCITY_EPSILON_PX_PER_SEC = 1f
private const val MAX_FRAME_DELTA_SEC = 0.05f
private const val ACTIVE_SCALE_BOOST = 0.08f
private const val SPEED_NORM_REFERENCE_PX_PER_SEC = 1800f
private const val MAX_STRETCH_SQUASH = 0.09f
private const val MIN_SQUASH_SCALE = 0.88f

private val PillWidth = 64.dp
private val PillHeight = 32.dp
private val IconSize = 24.dp
private val IconLabelSpacing = 4.dp
private val PillLiftMax = 1.5.dp
private val PillShadowOffsetMax = 2.5.dp

internal data class PillDepthMetrics(
    val heightScale: Float,
    val motionActivity: Float
)

internal fun computePillDepthMetrics(
    widthPx: Float,
    restingWidthPx: Float,
    velLeftPxPerSec: Float,
    velRightPxPerSec: Float
): PillDepthMetrics {
    val safeResting = restingWidthPx.coerceAtLeast(1f)
    val stretchRatio = ((widthPx - safeResting) / safeResting).coerceIn(0f, 1.5f)
    val avgSpeed = (abs(velLeftPxPerSec) + abs(velRightPxPerSec)) * 0.5f
    val speedNorm = (avgSpeed / SPEED_NORM_REFERENCE_PX_PER_SEC).coerceIn(0f, 1f)
    val heightScale = (1f - MAX_STRETCH_SQUASH * stretchRatio).coerceIn(MIN_SQUASH_SCALE, 1f)
    val motionActivity = maxOf(stretchRatio * 0.85f, speedNorm).coerceIn(0f, 1f)
    return PillDepthMetrics(
        heightScale = heightScale,
        motionActivity = motionActivity
    )
}

internal fun stepSpring(
    x: Float,
    v: Float,
    target: Float,
    stiffness: Float,
    damping: Float,
    dt: Float
): Pair<Float, Float> {
    val a = -stiffness * (x - target) - damping * v
    val nextV = v + a * dt
    val nextX = x + nextV * dt
    return nextX to nextV
}

internal fun interpolateTabIndex(center: Float, centers: List<Float>): Float {
    if (centers.size <= 1) return 0f
    if (center <= centers.first()) {
        val span = (centers[1] - centers[0]).takeIf { it != 0f } ?: 1f
        return (center - centers[0]) / span
    }
    val last = centers.lastIndex
    if (center >= centers[last]) {
        val span = (centers[last] - centers[last - 1]).takeIf { it != 0f } ?: 1f
        return last + (center - centers[last]) / span
    }
    for (i in 0 until last) {
        if (center >= centers[i] && center <= centers[i + 1]) {
            val span = (centers[i + 1] - centers[i]).takeIf { it != 0f } ?: 1f
            return i + (center - centers[i]) / span
        }
    }
    return 0f
}

private class ElasticPillSpringState {
    var initialized by mutableStateOf(false)
    var curLeft by mutableFloatStateOf(0f)
    var curRight by mutableFloatStateOf(0f)
    var velLeft = 0f
    var velRight = 0f
    var lastSettledIndex = -1
    var lastWidthPx = 0f
}

/**
 * Bottom navigation bar with a dual-spring elastic pill indicator.
 *
 * The leading edge of the pill uses a stiffer spring that slightly overshoots the target tab,
 * while the trailing edge uses a softer spring that stretches and catches up.
 */
@Composable
fun ElasticNavigationBar(
    tabs: List<BottomBarTab>,
    selectedIndex: Int,
    onTabSelected: (BottomBarTab) -> Unit,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
    containerColor: Color = MaterialTheme.colorScheme.background,
    indicatorColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    selectedIconColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    unselectedIconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedLabelColor: Color = MaterialTheme.colorScheme.onSurface,
    unselectedLabelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    if (tabs.isEmpty()) return
    val clampedIndex = selectedIndex.coerceIn(0, tabs.lastIndex)

    val context = LocalContext.current
    val density = LocalDensity.current
    val isDarkTheme = containerColor.luminance() < 0.5f
    val pillWidthPx = with(density) { PillWidth.toPx() }
    val pillHeightPx = with(density) { PillHeight.toPx() }
    val minPillWidthPx = pillHeightPx
    val pillLiftMaxPx = with(density) { PillLiftMax.toPx() }
    val pillShadowOffsetMaxPx = with(density) { PillShadowOffsetMax.toPx() }

    val springState = remember { ElasticPillSpringState() }
    var rowWidthPx by remember { mutableFloatStateOf(0f) }
    var pillTopPx by remember { mutableFloatStateOf(-1f) }

    val centers = remember(rowWidthPx, tabs.size) {
        if (rowWidthPx <= 0f) {
            emptyList()
        } else {
            val slotWidth = rowWidthPx / tabs.size
            List(tabs.size) { index -> (index + 0.5f) * slotWidth }
        }
    }

    LaunchedEffect(clampedIndex, rowWidthPx, pillWidthPx) {
        if (rowWidthPx <= 0f || centers.isEmpty()) return@LaunchedEffect

        val targetCenter = centers[clampedIndex]
        val targetLeft = targetCenter - pillWidthPx / 2f
        val targetRight = targetCenter + pillWidthPx / 2f

        val animatorScale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)

        val widthChanged = abs(rowWidthPx - springState.lastWidthPx) > 0.5f
        val shouldSnap = !springState.initialized || widthChanged || animatorScale <= 0f

        springState.lastWidthPx = rowWidthPx

        if (shouldSnap) {
            springState.curLeft = targetLeft
            springState.curRight = targetRight
            springState.velLeft = 0f
            springState.velRight = 0f
            springState.initialized = true
            springState.lastSettledIndex = clampedIndex
            return@LaunchedEffect
        }

        if (springState.lastSettledIndex == clampedIndex &&
            abs(springState.curLeft - targetLeft) < POSITION_EPSILON_PX &&
            abs(springState.curRight - targetRight) < POSITION_EPSILON_PX
        ) {
            return@LaunchedEffect
        }

        springState.lastSettledIndex = clampedIndex

        val currentCenter = (springState.curLeft + springState.curRight) / 2f
        val movingRight = targetCenter >= currentCenter
        val (kL, dL) = if (movingRight) TRAIL_STIFFNESS to TRAIL_DAMPING else LEAD_STIFFNESS to LEAD_DAMPING
        val (kR, dR) = if (movingRight) LEAD_STIFFNESS to LEAD_DAMPING else TRAIL_STIFFNESS to TRAIL_DAMPING

        var lastFrameNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            if (lastFrameNanos == 0L) {
                lastFrameNanos = frameNanos
                continue
            }
            val frameDt = ((frameNanos - lastFrameNanos) / 1_000_000_000f)
                .coerceIn(0f, MAX_FRAME_DELTA_SEC)
            lastFrameNanos = frameNanos

            var xL = springState.curLeft
            var vL = springState.velLeft
            var xR = springState.curRight
            var vR = springState.velRight

            var remaining = frameDt
            while (remaining > 0f) {
                val dt = minOf(remaining, SUBSTEP_SEC)
                val (nextL, nextVL) = stepSpring(xL, vL, targetLeft, kL, dL, dt)
                val (nextR, nextVR) = stepSpring(xR, vR, targetRight, kR, dR, dt)
                xL = nextL
                vL = nextVL
                xR = nextR
                vR = nextVR
                remaining -= dt
            }

            if (abs(xL - targetLeft) < POSITION_EPSILON_PX &&
                abs(vL) < VELOCITY_EPSILON_PX_PER_SEC &&
                abs(xR - targetRight) < POSITION_EPSILON_PX &&
                abs(vR) < VELOCITY_EPSILON_PX_PER_SEC
            ) {
                springState.curLeft = targetLeft
                springState.curRight = targetRight
                springState.velLeft = 0f
                springState.velRight = 0f
                break
            }

            springState.curLeft = xL
            springState.curRight = xR
            springState.velLeft = vL
            springState.velRight = vR
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = bottomInset)
                .onSizeChanged { rowWidthPx = it.width.toFloat() }
                .drawBehind {
                    if (!springState.initialized || centers.isEmpty()) return@drawBehind
                    val left = springState.curLeft
                    val right = springState.curRight
                    val width = (right - left).coerceAtLeast(minPillWidthPx)
                    val restingTop = if (pillTopPx >= 0f) {
                        pillTopPx
                    } else {
                        val contentHeight = pillHeightPx + IconLabelSpacing.toPx() + 16.dp.toPx()
                        ((size.height - contentHeight) / 2f).coerceAtLeast(0f)
                    }

                    val depth = computePillDepthMetrics(
                        widthPx = width,
                        restingWidthPx = pillWidthPx,
                        velLeftPxPerSec = springState.velLeft,
                        velRightPxPerSec = springState.velRight
                    )
                    val activity = depth.motionActivity
                    val currentHeight = pillHeightPx * depth.heightScale
                    val liftOffset = -pillLiftMaxPx * activity
                    val top = restingTop + (pillHeightPx - currentHeight) * 0.5f + liftOffset
                    val cornerRadius = CornerRadius(currentHeight / 2f, currentHeight / 2f)

                    if (activity > 0.01f) {
                        val shadowExpand = 1.dp.toPx() * activity
                        val shadowAlpha = (if (isDarkTheme) 0.26f else 0.11f) * activity
                        drawRoundRect(
                            color = Color.Black.copy(alpha = shadowAlpha),
                            topLeft = Offset(
                                left - shadowExpand * 0.5f,
                                top + pillShadowOffsetMaxPx * activity
                            ),
                            size = Size(width + shadowExpand, currentHeight + shadowExpand * 0.5f),
                            cornerRadius = cornerRadius
                        )
                    }

                    val topHighlightMix = (0.03f + 0.14f * activity) * (if (isDarkTheme) 0.75f else 1f)
                    val bottomShadeMix = (0.02f + 0.08f * activity) * (if (isDarkTheme) 1.15f else 0.65f)
                    val pillBrush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(indicatorColor, Color.White, topHighlightMix),
                            indicatorColor,
                            lerp(indicatorColor, Color.Black, bottomShadeMix)
                        ),
                        startY = top,
                        endY = top + currentHeight
                    )

                    drawRoundRect(
                        brush = pillBrush,
                        topLeft = Offset(left, top),
                        size = Size(width, currentHeight),
                        cornerRadius = cornerRadius
                    )

                    if (activity > 0.01f) {
                        val rimAlpha = (if (isDarkTheme) 0.22f else 0.42f) * activity
                        val strokeWidth = 1.dp.toPx()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = rimAlpha),
                                    Color.Transparent
                                ),
                                startY = top,
                                endY = top + currentHeight * 0.7f
                            ),
                            topLeft = Offset(left + strokeWidth * 0.5f, top + strokeWidth * 0.5f),
                            size = Size(
                                (width - strokeWidth).coerceAtLeast(0f),
                                (currentHeight - strokeWidth).coerceAtLeast(0f)
                            ),
                            cornerRadius = cornerRadius,
                            style = Stroke(width = strokeWidth)
                        )
                    }
                }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = index == clampedIndex
                    val linkageProgress = if (springState.initialized && centers.isNotEmpty()) {
                        val center = (springState.curLeft + springState.curRight) / 2f
                        val p = interpolateTabIndex(center, centers)
                        (1f - abs(index - p)).coerceIn(0f, 1f)
                    } else {
                        if (isSelected) 1f else 0f
                    }

                    val iconTint = lerp(unselectedIconColor, selectedIconColor, linkageProgress)
                    val labelTint = lerp(unselectedLabelColor, selectedLabelColor, linkageProgress)
                    val itemScale = 1f + ACTIVE_SCALE_BOOST * linkageProgress
                    val labelWeight = if (linkageProgress > 0.5f) FontWeight.SemiBold else FontWeight.Medium
                    val labelText = stringResource(id = tab.titleRes)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onTabSelected(tab) }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(PillWidth)
                                .height(PillHeight)
                                .then(
                                    if (index == 0) {
                                        Modifier.onGloballyPositioned { coordinates ->
                                            pillTopPx = coordinates.positionInParent().y
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = labelText,
                                tint = iconTint,
                                modifier = Modifier
                                    .size(IconSize)
                                    .graphicsLayer {
                                        scaleX = itemScale
                                        scaleY = itemScale
                                    }
                            )
                        }
                        Spacer(modifier = Modifier.height(IconLabelSpacing))
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = labelWeight,
                            color = labelTint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                scaleX = 1f + (ACTIVE_SCALE_BOOST * 0.5f) * linkageProgress
                                scaleY = 1f + (ACTIVE_SCALE_BOOST * 0.5f) * linkageProgress
                            }
                        )
                    }
                }
            }
        }
    }
}
