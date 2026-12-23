package com.rcmiku.music.ui.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import com.kyant.capsule.ContinuousRoundedRectangle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.rcmiku.music.R
import com.rcmiku.music.constants.ListItemHeight
import com.rcmiku.music.constants.ListThumbnailSize
import com.rcmiku.music.ui.theme.AdaptiveArtworkShape
import com.rcmiku.music.constants.ThumbnailCornerRadius
import com.rcmiku.music.ui.theme.JetMeloShapes
import kotlin.math.roundToInt

@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    icon: ImageVector? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.height(16.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        if (description != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        if (actionText != null && onActionClick != null) {
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onActionClick,
                shape = JetMeloShapes.full
            ) {
                Text(text = actionText)
            }
        }
    }
}

internal const val SKELETON_SHIMMER_DURATION_MS = 1500
internal const val SKELETON_SHINE_WIDTH_FRACTION = 0.40f
internal const val SKELETON_SHINE_SLANT_TAN = 0.35f

internal fun computeSkeletonShineLayerWidthPx(
    containerWidthPx: Float,
    containerHeightPx: Float
): Float {
    if (containerWidthPx <= 0f || containerHeightPx <= 0f) return 0f
    return containerWidthPx * SKELETON_SHINE_WIDTH_FRACTION +
        containerHeightPx * SKELETON_SHINE_SLANT_TAN
}

internal fun computeSkeletonShineTranslationX(
    containerWidthPx: Float,
    layerWidthPx: Float,
    progress: Float
): Float {
    if (containerWidthPx <= 0f || layerWidthPx <= 0f) return 0f
    val clampedProgress = progress.coerceIn(0f, 1f)
    return -layerWidthPx + (containerWidthPx + layerWidthPx) * clampedProgress
}

/**
 * Default color tokens and helpers for skeleton placeholder shapes and shimmer highlight overlays.
 */
object SkeletonDefaults {
    @Composable
    fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

    /**
     * Returns an opaque placeholder fill matching 7% black on light surfaces and 8% white on dark
     * surfaces so [BlendMode.SrcAtop] can composite the sweep strictly inside placeholder bounds.
     */
    @Composable
    fun baseColor(
        surfaceBackground: Color = MaterialTheme.colorScheme.background
    ): Color {
        val overlay = if (isDarkTheme()) {
            Color.White.copy(alpha = 0.08f)
        } else {
            Color.Black.copy(alpha = 0.07f)
        }
        return overlay.compositeOver(surfaceBackground)
    }

    /**
     * Returns a translucent placeholder fill for skeletons rendered over non-uniform washes.
     */
    @Composable
    fun translucentBaseColor(): Color = if (isDarkTheme()) {
        Color(0xFF8A8D96).copy(alpha = 0.16f)
    } else {
        Color.Black.copy(alpha = 0.07f)
    }

    @Composable
    fun shineColor(): Color = if (isDarkTheme()) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color.White.copy(alpha = 0.75f)
    }

    @Composable
    fun translucentShineColor(): Color = if (isDarkTheme()) {
        Color.White.copy(alpha = 0.45f)
    } else {
        Color.White.copy(alpha = 0.75f)
    }
}

/**
 * Returns an infinite 0..1 progress state for a 1500ms linear sweep, or `null` when disabled.
 */
@Composable
fun rememberSkeletonShimmerProgress(enabled: Boolean = true): State<Float>? {
    if (!enabled) return null
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = SKELETON_SHIMMER_DURATION_MS,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "skeleton_shimmer_progress"
    )
}

/**
 * Wraps static grey skeleton placeholders and sweeps a single GPU-translated horizontal shine band
 * across them without recomposing child placeholders or re-allocating brushes per frame.
 */
@Composable
fun SkeletonShimmerContainer(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    announceLoading: Boolean = true,
    shape: Shape = RectangleShape,
    shineColor: Color = SkeletonDefaults.shineColor(),
    progressState: State<Float>? = rememberSkeletonShimmerProgress(enabled = enabled),
    content: @Composable BoxScope.() -> Unit
) {
    val loadingDescription = if (announceLoading) stringResource(R.string.loading) else null
    val containerModifier = modifier
        .then(
            if (shape == RectangleShape) {
                Modifier.clipToBounds()
            } else {
                Modifier.clip(shape)
            }
        )
        .then(
            if (loadingDescription != null) {
                Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = loadingDescription
                }
            } else {
                Modifier
            }
        )
        .then(
            if (progressState != null) {
                Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            } else {
                Modifier
            }
        )

    Box(modifier = containerModifier) {
        content()
        if (progressState != null) {
            var containerWidthPx by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val containerW = constraints.maxWidth.coerceAtLeast(0)
                        val containerH = constraints.maxHeight.coerceAtLeast(0)
                        containerWidthPx = containerW.toFloat()
                        val layerW = computeSkeletonShineLayerWidthPx(
                            containerWidthPx = containerW.toFloat(),
                            containerHeightPx = containerH.toFloat()
                        ).roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(
                            Constraints.fixed(layerW, containerH)
                        )
                        layout(containerW, containerH) {
                            placeable.place(0, 0)
                        }
                    }
                    .graphicsLayer {
                        translationX = computeSkeletonShineTranslationX(
                            containerWidthPx = containerWidthPx,
                            layerWidthPx = size.width,
                            progress = progressState.value
                        )
                        blendMode = BlendMode.SrcAtop
                    }
                    .drawWithCache {
                        val slantOffset = size.height * SKELETON_SHINE_SLANT_TAN
                        val shineWidth = (size.width - slantOffset).coerceAtLeast(0f)
                        val brush = if (shineWidth > 0f) {
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, shineColor, Color.Transparent),
                                startX = 0f,
                                endX = shineWidth
                            )
                        } else {
                            null
                        }
                        onDrawBehind {
                            if (brush != null && shineWidth > 0f && size.height > 0f) {
                                withTransform({
                                    translate(left = slantOffset)
                                }) {
                                    drawContext.canvas.skew(-SKELETON_SHINE_SLANT_TAN, 0f)
                                    drawRect(
                                        brush = brush,
                                        size = Size(shineWidth, size.height)
                                    )
                                }
                            }
                        }
                    }
            )
        }
    }
}

@Composable
fun SkeletonPlaceholder(
    modifier: Modifier = Modifier,
    shape: CornerBasedShape = JetMeloShapes.medium
) {
    val baseColor = SkeletonDefaults.baseColor()
    SkeletonShimmerContainer(
        modifier = modifier.clip(shape),
        announceLoading = false
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(baseColor, shape = shape)
        )
    }
}

private val SkeletonListItemThumbnailShape: Shape by lazy {
    ContinuousRoundedRectangle(ThumbnailCornerRadius)
}

internal val SkeletonTitleWidthFractions = floatArrayOf(0.68f, 0.52f, 0.78f, 0.60f, 0.74f, 0.48f, 0.64f, 0.56f)
internal val SkeletonSubtitleWidthFractions = floatArrayOf(0.42f, 0.34f, 0.50f, 0.38f, 0.46f, 0.30f, 0.44f, 0.36f)

private fun skeletonTitleWidthFraction(rowIndex: Int): Float {
    val index = ((rowIndex % SkeletonTitleWidthFractions.size) + SkeletonTitleWidthFractions.size) %
        SkeletonTitleWidthFractions.size
    return SkeletonTitleWidthFractions[index]
}

private fun skeletonSubtitleWidthFraction(rowIndex: Int): Float {
    val index = ((rowIndex % SkeletonSubtitleWidthFractions.size) + SkeletonSubtitleWidthFractions.size) %
        SkeletonSubtitleWidthFractions.size
    return SkeletonSubtitleWidthFractions[index]
}

/**
 * Renders an [AsyncImage] backed by a matching shimmer skeleton while the image is loading,
 * falling back to a calm static surface on error or missing data, and fading in smoothly only
 * when the image transitioned through a loading state without a cached placeholder.
 */
@Composable
fun ShimmerAsyncImage(
    model: Any?,
    contentDescription: String?,
    shape: Shape,
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderColor: Color = SkeletonDefaults.baseColor(),
    shineColor: Color = SkeletonDefaults.shineColor()
) {
    var painterState by remember(model) {
        mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty)
    }
    var sawLoading by remember(model) { mutableStateOf(false) }

    val isSuccess = painterState is AsyncImagePainter.State.Success
    val hasPlaceholderPainter = (painterState as? AsyncImagePainter.State.Loading)?.painter != null
    val hasDisplayableImage = isSuccess || hasPlaceholderPainter
    val isError = painterState is AsyncImagePainter.State.Error || model == null
    val showShimmer = !hasDisplayableImage && !isError

    val revealProgress = rememberSkeletonBlurInProgress(
        isSkeletonVisible = showShimmer && sawLoading,
        key = model
    )
    val blurEffects = rememberBlurInEffects(edgeTreatment = TileMode.Clamp)
    val showExitingSkeleton by remember(model, revealProgress) {
        derivedStateOf { revealProgress.value < SKELETON_EXIT_CUTOFF }
    }

    Box(modifier = modifier.clip(shape)) {
        if (!hasDisplayableImage || (sawLoading && showExitingSkeleton)) {
            val effectivePlaceholderColor = if (showShimmer || hasDisplayableImage) {
                placeholderColor
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f)
            }
            SkeletonShimmerContainer(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = if (hasDisplayableImage) {
                            computeSkeletonExitAlpha(revealProgress.value)
                        } else {
                            1f
                        }
                    },
                enabled = showShimmer,
                announceLoading = false,
                shape = shape,
                shineColor = shineColor
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color = effectivePlaceholderColor, shape = shape)
                )
            }
        }

        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onState = { state ->
                if (state is AsyncImagePainter.State.Loading && state.painter == null) {
                    sawLoading = true
                }
                painterState = state
            },
            modifier = Modifier
                .fillMaxSize()
                .then(imageModifier)
                .graphicsLayer {
                    if (!hasDisplayableImage) {
                        alpha = 0f
                        renderEffect = null
                    } else {
                        val progress = revealProgress.value
                        alpha = computeBlurInAlpha(progress)
                        val blurIndex = quantizedBlurInLevelIndex(progress)
                        renderEffect = if (blurEffects != null && blurIndex >= 0) {
                            blurEffects[blurIndex]
                        } else {
                            null
                        }
                    }
                }
        )
    }
}

@Composable
fun HeroBannerSkeleton(
    modifier: Modifier = Modifier
) {
    val cardSurface = MaterialTheme.colorScheme.surfaceContainerHigh
    val baseColor = SkeletonDefaults.baseColor(surfaceBackground = cardSurface)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(JetMeloShapes.extraLarge)
                .background(cardSurface)
                .padding(12.dp)
        ) {
            SkeletonShimmerContainer(
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                            .clip(JetMeloShapes.medium)
                            .background(baseColor)
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(16.dp)
                                    .clip(JetMeloShapes.full)
                                    .background(baseColor)
                            )
                            Box(
                                modifier = Modifier
                                    .width(130.dp)
                                    .height(18.dp)
                                    .clip(JetMeloShapes.small)
                                    .background(baseColor)
                            )
                            Box(
                                modifier = Modifier
                                    .width(180.dp)
                                    .height(14.dp)
                                    .clip(JetMeloShapes.small)
                                    .background(baseColor)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(JetMeloShapes.full)
                                    .background(baseColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistsRowSkeleton(
    modifier: Modifier = Modifier
) {
    val baseColor = SkeletonDefaults.baseColor()
    SkeletonShimmerContainer(modifier = modifier) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false
        ) {
            items(4) { index ->
                Column(
                    modifier = Modifier.width(160.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(JetMeloShapes.large)
                            .background(baseColor)
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(skeletonTitleWidthFraction(index).coerceAtLeast(0.68f))
                            .height(16.dp)
                            .clip(JetMeloShapes.extraSmall)
                            .background(baseColor)
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(skeletonSubtitleWidthFraction(index))
                            .height(14.dp)
                            .clip(JetMeloShapes.extraSmall)
                            .background(baseColor)
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun DailySongsGridSkeleton(
    modifier: Modifier = Modifier
) {
    val baseColor = SkeletonDefaults.baseColor()
    SkeletonShimmerContainer(
        modifier = modifier
            .fillMaxWidth()
            .height(ListItemHeight * 4)
    ) {
        LazyHorizontalGrid(
            rows = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 10.dp),
            userScrollEnabled = false
        ) {
            items(8) { index ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .width(340.dp)
                        .height(ListItemHeight)
                        .padding(horizontal = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(6.dp)
                            .size(ListThumbnailSize)
                            .clip(SkeletonListItemThumbnailShape)
                            .background(baseColor)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(skeletonTitleWidthFraction(index))
                                .height(16.dp)
                                .clip(JetMeloShapes.extraSmall)
                                .background(baseColor)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(skeletonSubtitleWidthFraction(index))
                                .height(12.dp)
                                .clip(JetMeloShapes.extraSmall)
                                .background(baseColor)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(JetMeloShapes.full)
                                .background(baseColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistDetailSkeleton(
    modifier: Modifier = Modifier,
    showCoverSkeleton: Boolean = true,
    bottomContentPadding: Dp = 0.dp
) {
    val baseColor = SkeletonDefaults.baseColor()
    SkeletonShimmerContainer(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomContentPadding),
            userScrollEnabled = false
        ) {
            item(key = "skeleton_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (showCoverSkeleton) {
                        DetailCoverSkeleton(shimmerEnabled = false)
                    } else {
                        Spacer(Modifier.size(220.dp))
                    }

                    Spacer(Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .width(180.dp)
                            .height(24.dp)
                            .clip(JetMeloShapes.small)
                            .background(baseColor)
                    )

                    Spacer(Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .width(130.dp)
                            .height(14.dp)
                            .clip(JetMeloShapes.extraSmall)
                            .background(baseColor)
                    )

                    Spacer(Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .width(220.dp)
                            .height(12.dp)
                            .clip(JetMeloShapes.extraSmall)
                            .background(baseColor)
                    )

                    Spacer(Modifier.height(16.dp))
                }
            }

            item(key = "skeleton_play_bar") {
                DetailPlayBarSkeleton(shimmerEnabled = false)
            }

            items(count = 8, key = { index -> "skeleton_track_$index" }) { index ->
                PlaylistTrackItemSkeleton(rowIndex = index, shimmerEnabled = false)
            }
        }
    }
}

@Composable
fun DetailCoverSkeleton(
    modifier: Modifier = Modifier,
    shimmerEnabled: Boolean = true
) {
    val baseColor = SkeletonDefaults.baseColor(
        surfaceBackground = MaterialTheme.colorScheme.surfaceContainerHigh
    )
    SkeletonShimmerContainer(
        modifier = modifier
            .size(220.dp)
            .shadow(
                elevation = 6.dp,
                shape = JetMeloShapes.medium,
                ambientColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                spotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            )
            .clip(JetMeloShapes.medium),
        enabled = shimmerEnabled,
        announceLoading = shimmerEnabled
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    color = baseColor,
                    shape = JetMeloShapes.medium
                )
        )
    }
}

@Composable
fun DetailPlayBarSkeleton(
    modifier: Modifier = Modifier,
    shimmerEnabled: Boolean = true
) {
    val baseColor = SkeletonDefaults.baseColor()
    val barShape = remember { ContinuousRoundedRectangle(topStart = 16.dp, topEnd = 16.dp) }
    SkeletonShimmerContainer(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(barShape)
            .background(MaterialTheme.colorScheme.background),
        enabled = shimmerEnabled,
        announceLoading = false
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(baseColor, shape = CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .width(72.dp)
                            .height(16.dp)
                            .clip(JetMeloShapes.extraSmall)
                            .background(baseColor, shape = JetMeloShapes.extraSmall)
                    )
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(12.dp)
                            .clip(JetMeloShapes.extraSmall)
                            .background(baseColor, shape = JetMeloShapes.extraSmall)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .offset(x = 4.dp)
                    .size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(baseColor, shape = CircleShape)
                )
            }
        }
    }
}

/**
 * Matches a track row inside `PlaylistScreen` (leading track index, 44dp artwork, staggered text,
 * and trailing action slot).
 */
@Composable
fun PlaylistTrackItemSkeleton(
    modifier: Modifier = Modifier,
    rowIndex: Int = 0,
    shimmerEnabled: Boolean = true
) {
    val baseColor = SkeletonDefaults.baseColor()
    SkeletonShimmerContainer(
        modifier = modifier.fillMaxWidth(),
        enabled = shimmerEnabled,
        announceLoading = false
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.width(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(14.dp)
                        .height(12.dp)
                        .clip(JetMeloShapes.extraSmall)
                        .background(baseColor, shape = JetMeloShapes.extraSmall)
                )
            }

            Spacer(Modifier.width(6.dp))

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(AdaptiveArtworkShape)
                    .background(baseColor, shape = AdaptiveArtworkShape)
            )

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(skeletonTitleWidthFraction(rowIndex))
                        .height(15.dp)
                        .clip(JetMeloShapes.extraSmall)
                        .background(baseColor, shape = JetMeloShapes.extraSmall)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(skeletonSubtitleWidthFraction(rowIndex))
                        .height(12.dp)
                        .clip(JetMeloShapes.extraSmall)
                        .background(baseColor, shape = JetMeloShapes.extraSmall)
                )
            }

            Spacer(Modifier.width(4.dp))

            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(baseColor, shape = CircleShape)
                )
            }
        }
    }
}

/**
 * Matches a track row inside `AlbumScreen` (`SongListItem` with `albumIndex`, displaying only a
 * centered index inside the thumbnail slot and no cover image).
 */
@Composable
fun AlbumTrackItemSkeleton(
    modifier: Modifier = Modifier,
    rowIndex: Int = 0,
    shimmerEnabled: Boolean = true
) {
    val baseColor = SkeletonDefaults.baseColor()
    SkeletonShimmerContainer(
        modifier = modifier.fillMaxWidth(),
        enabled = shimmerEnabled,
        announceLoading = false
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ListItemHeight)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .padding(6.dp)
                    .size(ListThumbnailSize),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(16.dp)
                        .height(14.dp)
                        .clip(JetMeloShapes.extraSmall)
                        .background(baseColor, shape = JetMeloShapes.extraSmall)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(skeletonTitleWidthFraction(rowIndex))
                        .height(16.dp)
                        .clip(JetMeloShapes.extraSmall)
                        .background(baseColor, shape = JetMeloShapes.extraSmall)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(skeletonSubtitleWidthFraction(rowIndex))
                        .height(12.dp)
                        .clip(JetMeloShapes.extraSmall)
                        .background(baseColor, shape = JetMeloShapes.extraSmall)
                )
            }

            Spacer(Modifier.width(4.dp))

            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(baseColor, shape = CircleShape)
                )
            }
        }
    }
}

/**
 * Matches standard `ListItem` rows used by search results and collection lists.
 */
@Composable
fun SearchListItemSkeleton(
    modifier: Modifier = Modifier,
    rowIndex: Int = 0,
    thumbnailShape: Shape = SkeletonListItemThumbnailShape,
    showSubtitle: Boolean = true,
    showTrailingAction: Boolean = false,
    shimmerEnabled: Boolean = true
) {
    val baseColor = SkeletonDefaults.baseColor()
    SkeletonShimmerContainer(
        modifier = modifier.fillMaxWidth(),
        enabled = shimmerEnabled,
        announceLoading = false
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ListItemHeight)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .padding(6.dp)
                    .size(ListThumbnailSize)
                    .clip(thumbnailShape)
                    .background(baseColor, shape = thumbnailShape)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(skeletonTitleWidthFraction(rowIndex))
                        .height(16.dp)
                        .clip(JetMeloShapes.extraSmall)
                        .background(baseColor, shape = JetMeloShapes.extraSmall)
                )
                if (showSubtitle) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(skeletonSubtitleWidthFraction(rowIndex))
                            .height(12.dp)
                            .clip(JetMeloShapes.extraSmall)
                            .background(baseColor, shape = JetMeloShapes.extraSmall)
                    )
                }
            }

            if (showTrailingAction) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(baseColor, shape = CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun DetailTrackItemSkeleton(
    modifier: Modifier = Modifier,
    rowIndex: Int = 0,
    shimmerEnabled: Boolean = true
) {
    SearchListItemSkeleton(
        modifier = modifier,
        rowIndex = rowIndex,
        thumbnailShape = SkeletonListItemThumbnailShape,
        showSubtitle = true,
        showTrailingAction = true,
        shimmerEnabled = shimmerEnabled
    )
}
