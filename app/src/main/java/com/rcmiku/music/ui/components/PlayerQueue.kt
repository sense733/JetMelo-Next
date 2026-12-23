package com.rcmiku.music.ui.components

import android.os.Bundle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.HapticFeedbackConstantsCompat
import androidx.core.view.ViewCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Timeline
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size
import com.rcmiku.music.LocalPlayerController
import com.rcmiku.music.LocalPlayerState
import com.rcmiku.music.R
import com.rcmiku.music.extensions.playMediaAt
import com.rcmiku.music.extensions.playMediaAtMediaId
import com.rcmiku.music.extensions.removeSong
import com.rcmiku.music.ui.design.ImmersiveBackground
import com.rcmiku.music.ui.design.LocalArtworkColors
import com.rcmiku.music.ui.design.rememberPlayerContentColors
import com.rcmiku.music.ui.icons.ChevronDown
import com.rcmiku.music.ui.icons.DragHandle
import com.rcmiku.music.ui.icons.Remove
import com.rcmiku.music.ui.theme.AdaptiveArtworkShape
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.utils.ImagePreloadUtil
import com.rcmiku.music.utils.SongListUtil
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.abs
import kotlin.math.roundToInt

internal const val QUEUE_SWIPE_DISMISS_THRESHOLD_FRACTION = 0.40f
internal const val QUEUE_SWIPE_MIN_FLING_DISTANCE_FRACTION = 0.15f
internal const val QUEUE_SWIPE_MAX_ALPHA_REDUCTION = 0.60f
internal const val QUEUE_SWIPE_ANIMATION_DURATION_MS = 260
internal const val QUEUE_SWIPE_FLYOUT_EXTRA_DP = 40f
internal const val QUEUE_SWIPE_FLING_VELOCITY_DP_PER_SEC = 600f
internal val QueueSwipeDismissEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

internal fun calculateQueueSwipeDragFraction(
    offsetX: Float,
    itemWidthPx: Float
): Float {
    if (itemWidthPx <= 0f) return 0f
    return (-offsetX / itemWidthPx).coerceIn(0f, 1f)
}

internal fun calculateQueueSwipeAlpha(dragFraction: Float): Float {
    val clamped = dragFraction.coerceIn(0f, 1f)
    return (1f - QUEUE_SWIPE_MAX_ALPHA_REDUCTION * clamped).coerceIn(
        1f - QUEUE_SWIPE_MAX_ALPHA_REDUCTION,
        1f
    )
}

internal fun shouldDismissQueueItemOnRelease(
    offsetX: Float,
    velocityXPxPerSec: Float,
    itemWidthPx: Float,
    flingVelocityThresholdPxPerSec: Float,
    fallbackDistancePx: Float
): Boolean {
    val dragDistancePx = (-offsetX).coerceAtLeast(0f)
    if (itemWidthPx <= 0f) {
        return dragDistancePx >= fallbackDistancePx
    }
    val dragFraction = calculateQueueSwipeDragFraction(offsetX, itemWidthPx)
    return dragFraction >= QUEUE_SWIPE_DISMISS_THRESHOLD_FRACTION
}

internal fun calculateQueueSwipeFlyoutOffsetPx(
    itemWidthPx: Float,
    extraPx: Float,
    fallbackOffsetPx: Float = -1500f
): Float {
    return if (itemWidthPx > 0f) {
        -(itemWidthPx + extraPx.coerceAtLeast(0f))
    } else {
        fallbackOffsetPx
    }
}

private val QUEUE_TOP_BAR_HEIGHT = 60.dp
private val DEFAULT_QUEUE_ROW_HEIGHT = 64.dp
private val QUEUE_ITEM_ARTWORK_LEFT = 18.dp
private val QUEUE_ITEM_ARTWORK_SIZE = 44.dp
private val QUEUE_ITEM_TEXT_SPACING = 12.dp
private val QUEUE_ITEM_HANDLE_WIDTH = 48.dp
private val QUEUE_ITEM_END_PADDING = 12.dp
private val QUEUE_ESTIMATED_TITLE_HEIGHT = 20.dp
private val QUEUE_ESTIMATED_ARTIST_HEIGHT = 16.dp

internal data class QueueAnchorRects(
    val artwork: Rect,
    val title: Rect,
    val artist: Rect
)

internal fun resolveActiveQueueIndex(
    mediaItemCount: Int,
    mediaIdAt: (Int) -> String,
    currentMediaId: String?,
    currentIndex: Int?
): Int {
    if (mediaItemCount <= 0) return -1
    if (currentIndex != null && currentIndex in 0 until mediaItemCount &&
        (currentMediaId == null || mediaIdAt(currentIndex) == currentMediaId)
    ) {
        return currentIndex
    }
    if (currentMediaId == null) return -1
    for (index in 0 until mediaItemCount) {
        if (mediaIdAt(index) == currentMediaId) return index
    }
    return -1
}

internal fun estimateInitialQueueAnchorRects(
    containerWidthPx: Float,
    topBarHeightPx: Float,
    rowHeightPx: Float,
    activeIndex: Int,
    initialFirstVisibleItemIndex: Int,
    density: Density
): QueueAnchorRects? {
    if (activeIndex < 0 || containerWidthPx <= 0f || rowHeightPx <= 0f) return null
    val visibleRowOffset = activeIndex - initialFirstVisibleItemIndex
    if (visibleRowOffset < 0) return null
    val rowTopPx = topBarHeightPx + visibleRowOffset * rowHeightPx
    val artLeftPx = with(density) { QUEUE_ITEM_ARTWORK_LEFT.toPx() }
    val artSizePx = with(density) { QUEUE_ITEM_ARTWORK_SIZE.toPx() }
    val artTopPx = rowTopPx + (rowHeightPx - artSizePx) * 0.5f
    val artRect = Rect(artLeftPx, artTopPx, artLeftPx + artSizePx, artTopPx + artSizePx)

    val textLeftPx = artRect.right + with(density) { QUEUE_ITEM_TEXT_SPACING.toPx() }
    val trailingReservedPx = with(density) { (QUEUE_ITEM_HANDLE_WIDTH + QUEUE_ITEM_END_PADDING).toPx() }
    val textRightPx = (containerWidthPx - trailingReservedPx).coerceAtLeast(textLeftPx + 1f)
    val titleHeightPx = with(density) { QUEUE_ESTIMATED_TITLE_HEIGHT.toPx() }
    val artistHeightPx = with(density) { QUEUE_ESTIMATED_ARTIST_HEIGHT.toPx() }
    val textTopPx = rowTopPx + (rowHeightPx - (titleHeightPx + artistHeightPx)) * 0.5f
    return QueueAnchorRects(
        artwork = artRect,
        title = Rect(textLeftPx, textTopPx, textRightPx, textTopPx + titleHeightPx),
        artist = Rect(textLeftPx, textTopPx + titleHeightPx, textRightPx, textTopPx + titleHeightPx + artistHeightPx)
    )
}

internal fun isQueueRectVisibleInViewport(
    rect: Rect,
    viewportTopPx: Float,
    viewportBottomPx: Float
): Boolean {
    if (rect.width <= 0f || rect.height <= 0f || viewportBottomPx <= viewportTopPx) return false
    val centerY = (rect.top + rect.bottom) * 0.5f
    return centerY in viewportTopPx..viewportBottomPx
}

internal fun shouldAutoScrollQueueToCurrentIndex(
    currentIndex: Int?,
    isScrollInProgress: Boolean,
    elapsedSinceManualScrollMs: Long,
    visibleIndices: List<Int>,
    manualScrollCooldownMs: Long = 3000L
): Boolean {
    if (currentIndex == null || isScrollInProgress || elapsedSinceManualScrollMs <= manualScrollCooldownMs) {
        return false
    }
    // Wait until the initial lazy layout has measured visible items so entry never overrides initialIndex.
    if (visibleIndices.isEmpty()) return false
    return currentIndex !in visibleIndices
}

private fun extractTimelineItems(timeline: Timeline?): List<MediaItem> {
    if (timeline == null || timeline.windowCount <= 0) return emptyList()
    val window = Timeline.Window()
    return List(timeline.windowCount) { index ->
        timeline.getWindow(index, window).mediaItem
    }
}

private fun rectsDiffer(current: Rect?, candidate: Rect): Boolean =
    current == null ||
        abs(current.left - candidate.left) > 0.5f ||
        abs(current.top - candidate.top) > 0.5f ||
        abs(current.width - candidate.width) > 0.5f ||
        abs(current.height - candidate.height) > 0.5f

private class QueueAnchorState {
    var artworkRect by mutableStateOf<Rect?>(null)
    var titleRect by mutableStateOf<Rect?>(null)
    var artistRect by mutableStateOf<Rect?>(null)
    var isReady by mutableStateOf(true)
}

private fun Modifier.placeInRect(rectProvider: () -> Rect?): Modifier = this.layout { measurable, constraints ->
    val rect = rectProvider()
    if (rect == null || rect.width <= 0f || rect.height <= 0f) {
        val placeable = measurable.measure(Constraints.fixed(0, 0))
        layout(0, 0) {
            placeable.place(0, 0)
        }
    } else {
        val w = rect.width.roundToInt().coerceAtLeast(1)
        val h = rect.height.roundToInt().coerceAtLeast(1)
        val placeable = measurable.measure(Constraints.fixed(w, h))
        val layoutW = if (constraints.hasBoundedWidth) constraints.maxWidth else w
        val layoutH = if (constraints.hasBoundedHeight) constraints.maxHeight else h
        layout(layoutW, layoutH) {
            placeable.place(rect.left.roundToInt(), rect.top.roundToInt())
        }
    }
}

@Composable
fun PlayerQueue(
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    artistModifier: Modifier = Modifier,
    isExitingToFullPlayer: Boolean = false,
    isTransitioningProvider: () -> Boolean = { false },
    estimatedRowHeightPx: Float = 0f,
    onRowHeightMeasured: ((Float) -> Unit)? = null,
    onAnchorReadyChanged: ((Boolean) -> Unit)? = null,
    indicatorAlpha: Float = 1f,
    indicatorAlphaProvider: (() -> Float)? = null,
    mediaMetadata: MediaMetadata,
    onBackPressed: () -> Unit = {},
    showBackground: Boolean = true,
    showTopBarControls: Boolean = true,
    headerRevealProgressProvider: (() -> Float)? = null,
) {
    val context = LocalContext.current
    val playerState = LocalPlayerState.current
    val mediaController = LocalPlayerController.current.controller
    val isPlaying = playerState?.isPlaying == true
    val repeatMode = playerState?.repeatMode ?: 0
    val shuffleMode = playerState?.shuffleModeEnabled == true
    val timeline = playerState?.timeline
    val currentMediaId = playerState?.currentMediaItem?.mediaId
    val currentIndex = playerState?.mediaItemIndex

    val timelineItems = remember(timeline) { extractTimelineItems(timeline) }
    var cacheMediaItems by remember { mutableStateOf(timelineItems) }
    val artworkColors = LocalArtworkColors.current
    val contentColors = rememberPlayerContentColors(artworkColors)
    val playMode = resolvePlayMode(repeatMode, shuffleMode)

    val queueContent: @Composable () -> Unit = {
        var queueRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
        val density = LocalDensity.current
        val topBarPx = with(density) { QUEUE_TOP_BAR_HEIGHT.toPx() }
        val fallbackRowHeightPx = if (estimatedRowHeightPx > 0f) {
            estimatedRowHeightPx
        } else {
            with(density) { DEFAULT_QUEUE_ROW_HEIGHT.toPx() }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .onGloballyPositioned { coords ->
                    queueRootCoords = coords
                }
        ) {
            val containerWidthPx = constraints.maxWidth.toFloat()
            val view = LocalView.current
            val activeIndex = remember(cacheMediaItems, currentMediaId, currentIndex) {
                resolveActiveQueueIndex(
                    mediaItemCount = cacheMediaItems.size,
                    mediaIdAt = { cacheMediaItems[it].mediaId },
                    currentMediaId = currentMediaId,
                    currentIndex = currentIndex
                )
            }
            val initialIndex = remember {
                val idx = when {
                    activeIndex >= 0 -> activeIndex
                    currentIndex != null && currentIndex >= 0 -> currentIndex
                    else -> 0
                }
                (idx - 1).coerceAtLeast(0)
            }
            val lazyListState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
            var dragInfo by remember {
                mutableStateOf<Triple<Int, Int, Int>?>(null)
            }
            var activeDeleteAnimations by remember { mutableIntStateOf(0) }
            var lastManualScrollMs by remember { mutableLongStateOf(0L) }

            LaunchedEffect(lazyListState.isScrollInProgress) {
                if (lazyListState.isScrollInProgress) {
                    lastManualScrollMs = System.currentTimeMillis()
                }
            }

            LaunchedEffect(currentIndex) {
                val targetIndex = currentIndex ?: return@LaunchedEffect
                val visibleIndices = lazyListState.layoutInfo.visibleItemsInfo.map { it.index }
                if (shouldAutoScrollQueueToCurrentIndex(
                        currentIndex = targetIndex,
                        isScrollInProgress = lazyListState.isScrollInProgress,
                        elapsedSinceManualScrollMs = System.currentTimeMillis() - lastManualScrollMs,
                        visibleIndices = visibleIndices
                    )
                ) {
                    lazyListState.animateScrollToItem(targetIndex)
                }
            }

            val reorderableLazyListState =
                rememberReorderableLazyListState(lazyListState) { from, to ->
                    val currentItems = cacheMediaItems.toMutableList()
                    if (from.index in currentItems.indices && to.index in currentItems.indices) {
                        currentItems.add(to.index, currentItems.removeAt(from.index))
                        cacheMediaItems = currentItems
                        val currentDragInfo = dragInfo
                        val baseCount = mediaController?.mediaItemCount ?: 0
                        dragInfo = if (currentDragInfo == null) {
                            Triple(from.index, to.index, baseCount)
                        } else {
                            Triple(currentDragInfo.first, to.index, baseCount)
                        }
                    }
                    ViewCompat.performHapticFeedback(
                        view,
                        HapticFeedbackConstantsCompat.SEGMENT_FREQUENT_TICK
                    )
                }

            LaunchedEffect(reorderableLazyListState.isAnyItemDragging) {
                if (!reorderableLazyListState.isAnyItemDragging) {
                    dragInfo?.let { (from, to, baseCount) ->
                        val controller = mediaController
                        if (controller != null && controller.mediaItemCount == baseCount &&
                            from in 0 until baseCount && to in 0 until baseCount && from != to
                        ) {
                            controller.moveMediaItem(from, to)
                        }
                        dragInfo = null
                    }
                }
            }

            LaunchedEffect(timelineItems, activeDeleteAnimations) {
                if (!reorderableLazyListState.isAnyItemDragging && activeDeleteAnimations == 0) {
                    cacheMediaItems = timelineItems
                }
            }

            LaunchedEffect(timelineItems, currentIndex) {
                if (timelineItems.isNotEmpty()) {
                    delay(350L)
                    val center = (currentIndex ?: 0).coerceIn(0, timelineItems.lastIndex)
                    val start = (center - 12).coerceAtLeast(0)
                    val end = (start + 24).coerceAtMost(timelineItems.size)
                    val windowStart = (end - 24).coerceAtLeast(0)
                    ImagePreloadUtil.preloadMediaItems(
                        context = context,
                        items = timelineItems.subList(windowStart, end),
                        limit = 24
                    )
                }
            }

            val isQueueEmpty = (timeline?.windowCount ?: 0) == 0 || cacheMediaItems.isEmpty()
            val queueKeys = remember(cacheMediaItems) {
                val size = cacheMediaItems.size
                val totalCounts = HashMap<String, Int>(size)
                for (item in cacheMediaItems) {
                    totalCounts[item.mediaId] = (totalCounts[item.mediaId] ?: 0) + 1
                }
                val seenCounts = HashMap<String, Int>()
                val keys = ArrayList<String>(size)
                for (item in cacheMediaItems) {
                    val id = item.mediaId
                    val count = totalCounts.getValue(id)
                    if (count == 1) {
                        keys.add(id)
                    } else {
                        val n = (seenCounts[id] ?: 0) + 1
                        seenCounts[id] = n
                        keys.add("$id#$n")
                    }
                }
                keys
            }

            val activeItemKey = queueKeys.getOrNull(activeIndex)
            val anchorState = remember(activeItemKey) { QueueAnchorState() }
            val estimatedAnchorRects = remember(
                containerWidthPx,
                topBarPx,
                fallbackRowHeightPx,
                activeIndex,
                initialIndex,
                density
            ) {
                estimateInitialQueueAnchorRects(
                    containerWidthPx = containerWidthPx,
                    topBarHeightPx = topBarPx,
                    rowHeightPx = fallbackRowHeightPx,
                    activeIndex = activeIndex,
                    initialFirstVisibleItemIndex = initialIndex,
                    density = density
                )
            }
            val activeMediaMetadata = cacheMediaItems.getOrNull(activeIndex)?.mediaMetadata ?: mediaMetadata
            val shouldShowAnchor: () -> Boolean = { isTransitioningProvider() && anchorState.isReady }

            LaunchedEffect(lazyListState, activeItemKey, activeIndex, isQueueEmpty, topBarPx, isExitingToFullPlayer, anchorState) {
                snapshotFlow {
                    if (isQueueEmpty || activeIndex < 0 || activeItemKey == null) {
                        false
                    } else {
                        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
                        if (visibleItems.isEmpty()) {
                            true
                        } else if (visibleItems.none { it.key == activeItemKey }) {
                            false
                        } else {
                            val measuredArt = anchorState.artworkRect
                            val viewportBottomPx = queueRootCoords?.size?.height?.toFloat() ?: 0f
                            if (measuredArt != null && viewportBottomPx > topBarPx) {
                                isQueueRectVisibleInViewport(measuredArt, topBarPx, viewportBottomPx)
                            } else {
                                true
                            }
                        }
                    }
                }
                    .distinctUntilChanged()
                    .collect { ready ->
                        anchorState.isReady = ready
                        if (!isExitingToFullPlayer) {
                            onAnchorReadyChanged?.invoke(ready)
                        }
                    }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(QUEUE_TOP_BAR_HEIGHT)
                        .padding(horizontal = 12.dp)
                ) {
                    if (showTopBarControls) {
                        IconButton(
                            onClick = onBackPressed,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = ChevronDown,
                                contentDescription = null,
                                tint = contentColors.primaryContent
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                val progress = (headerRevealProgressProvider?.invoke() ?: 1f).coerceIn(0f, 1f)
                                alpha = progress
                                translationX = (-14.dp).toPx() * (1f - progress)
                                translationY = 4.dp.toPx() * (1f - progress)
                                val scale = 0.96f + 0.04f * progress
                                scaleX = scale
                                scaleY = scale
                            }
                    ) {
                        Text(
                            text = stringResource(R.string.playing_list),
                            style = MaterialTheme.typography.titleLarge,
                            color = contentColors.primaryContent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.song_size, timelineItems.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColors.secondaryContent
                        )
                    }

                    if (showTopBarControls) {
                        PlayModeToggleButton(
                            playMode = playMode,
                            tint = contentColors.secondaryContent,
                            rippleColor = contentColors.accent,
                            onToggle = { applyPlayMode(mediaController, it) },
                            modifier = Modifier.size(48.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                if (isQueueEmpty) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val emptyText = if (mediaController == null || !mediaController.isConnected) {
                            "正在连接播放服务…"
                        } else {
                            "播放队列为空"
                        }
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = contentColors.secondaryContent
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        state = lazyListState,
                        contentPadding = WindowInsets.navigationBars.asPaddingValues()
                    ) {
                    itemsIndexed(
                        cacheMediaItems,
                        key = { index, _ -> queueKeys[index] }
                    ) { index, mediaItem ->
                        val itemKey = queueKeys[index]
                        val isCurrent = if (activeIndex >= 0) index == activeIndex else currentMediaId == mediaItem.mediaId
                        val isSharedAnchorSource = index == activeIndex
                        val density = LocalDensity.current
                        val fallbackDeleteDistancePx = with(density) { 140.dp.toPx() }
                        val flyoutExtraPx = with(density) { QUEUE_SWIPE_FLYOUT_EXTRA_DP.dp.toPx() }
                        val flingVelocityThresholdPx = with(density) { QUEUE_SWIPE_FLING_VELOCITY_DP_PER_SEC.dp.toPx() }

                        val coroutineScope = rememberCoroutineScope()
                        val offsetX = remember(itemKey) { Animatable(0f) }
                        val itemAlpha = remember(itemKey) { Animatable(1f) }
                        val heightFraction = remember(itemKey) { Animatable(1f) }
                        var isDeleting by remember(itemKey) { mutableStateOf(false) }
                        var itemWidthPx by remember(itemKey) { mutableFloatStateOf(0f) }
                        var isThresholdReached by remember(itemKey) { mutableStateOf(false) }

                        val songTitle = mediaItem.mediaMetadata.title?.toString().orEmpty()
                        val removeActionLabel = stringResource(R.string.remove_from_playing_list)
                        val removedAnnouncement = stringResource(R.string.removed_from_playing_list_announcement, songTitle)
                        val nowPlayingState = stringResource(R.string.now_playing)

                        val deleteIconScale by animateFloatAsState(
                            targetValue = if (isThresholdReached) 1.08f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "deleteScale"
                        )

                        val performDelete: () -> Unit = {
                            val controller = mediaController
                            if (controller != null) {
                                val resolvedIndex = cacheMediaItems.indexOfFirst { it === mediaItem }
                                    .takeIf { it >= 0 }
                                    ?: if (index in cacheMediaItems.indices && cacheMediaItems[index].mediaId == mediaItem.mediaId) {
                                        index
                                    } else {
                                        cacheMediaItems.indexOfFirst { it.mediaId == mediaItem.mediaId }
                                    }
                                if (resolvedIndex >= 0) {
                                    cacheMediaItems = cacheMediaItems.toMutableList().apply {
                                        removeAt(resolvedIndex)
                                    }
                                }
                                if (resolvedIndex >= 0 &&
                                    resolvedIndex < controller.mediaItemCount &&
                                    controller.getMediaItemAt(resolvedIndex).mediaId == mediaItem.mediaId
                                ) {
                                    controller.removeMediaItem(resolvedIndex)
                                    SongListUtil.removePlaylistItemAt(resolvedIndex, mediaItem.mediaId)
                                } else {
                                    controller.removeSong(mediaItem.mediaId)
                                }
                            }
                        }

                        val triggerDismiss: () -> Unit = {
                            if (!isDeleting) {
                                isDeleting = true
                                isThresholdReached = true
                                activeDeleteAnimations++
                                ViewCompat.performHapticFeedback(
                                    view,
                                    HapticFeedbackConstantsCompat.GESTURE_END
                                )
                                @Suppress("DEPRECATION")
                                view.announceForAccessibility(removedAnnouncement)
                                coroutineScope.launch {
                                    try {
                                        val targetOffset = calculateQueueSwipeFlyoutOffsetPx(
                                            itemWidthPx = itemWidthPx,
                                            extraPx = flyoutExtraPx
                                        )
                                        val flyoutSpec = tween<Float>(
                                            durationMillis = QUEUE_SWIPE_ANIMATION_DURATION_MS,
                                            easing = QueueSwipeDismissEasing
                                        )
                                        coroutineScope {
                                            launch { offsetX.animateTo(targetOffset, flyoutSpec) }
                                            launch { itemAlpha.animateTo(0f, flyoutSpec) }
                                        }
                                        heightFraction.animateTo(
                                            targetValue = 0f,
                                            animationSpec = tween(
                                                durationMillis = QUEUE_SWIPE_ANIMATION_DURATION_MS,
                                                easing = QueueSwipeDismissEasing
                                            )
                                        )
                                        performDelete()
                                    } finally {
                                        activeDeleteAnimations = (activeDeleteAnimations - 1).coerceAtLeast(0)
                                    }
                                }
                            }
                        }

                        val triggerSnapBack: () -> Unit = {
                            isThresholdReached = false
                            coroutineScope.launch {
                                val resetSpec = tween<Float>(
                                    durationMillis = QUEUE_SWIPE_ANIMATION_DURATION_MS,
                                    easing = QueueSwipeDismissEasing
                                )
                                coroutineScope {
                                    launch { offsetX.animateTo(0f, resetSpec) }
                                    launch { itemAlpha.animateTo(1f, resetSpec) }
                                }
                            }
                        }

                        val currentOffset = offsetX.value
                        val dragDistancePx = (-currentOffset).coerceAtLeast(0f)
                        val dragDistanceDp = with(density) { dragDistancePx.toDp() }
                        val maxBgWidthDp = with(density) { (if (itemWidthPx > 0f) itemWidthPx else Float.MAX_VALUE).toDp() }
                        val visualBackgroundWidthDp = dragDistanceDp.coerceAtMost(maxBgWidthDp)

                        ReorderableItem(
                            reorderableLazyListState,
                            key = itemKey,
                        ) { _ ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clipToBounds()
                                    .then(
                                        if (isDeleting) {
                                            Modifier.layout { measurable, constraints ->
                                                val placeable = measurable.measure(constraints)
                                                val fraction = heightFraction.value.coerceIn(0f, 1f)
                                                val collapsedHeight = (placeable.height * fraction).roundToInt()
                                                layout(placeable.width, collapsedHeight) {
                                                    if (collapsedHeight > 0) {
                                                        placeable.placeRelative(0, 0)
                                                    }
                                                }
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .onSizeChanged { size ->
                                        itemWidthPx = size.width.toFloat()
                                        if (isSharedAnchorSource && size.height > 0) {
                                            onRowHeightMeasured?.invoke(size.height.toFloat())
                                        }
                                    }
                                    .pointerInput(itemKey) {
                                        val velocityTracker = VelocityTracker()
                                        detectHorizontalDragGestures(
                                            onDragStart = {
                                                velocityTracker.resetTracking()
                                            },
                                            onDragEnd = {
                                                if (isDeleting || reorderableLazyListState.isAnyItemDragging) {
                                                    return@detectHorizontalDragGestures
                                                }
                                                val velocityX = velocityTracker.calculateVelocity().x
                                                val shouldDismiss = shouldDismissQueueItemOnRelease(
                                                    offsetX = offsetX.value,
                                                    velocityXPxPerSec = velocityX,
                                                    itemWidthPx = itemWidthPx,
                                                    flingVelocityThresholdPxPerSec = flingVelocityThresholdPx,
                                                    fallbackDistancePx = fallbackDeleteDistancePx
                                                )
                                                if (shouldDismiss) {
                                                    triggerDismiss()
                                                } else {
                                                    triggerSnapBack()
                                                }
                                            },
                                            onDragCancel = {
                                                if (!isDeleting) {
                                                    triggerSnapBack()
                                                }
                                            },
                                            onHorizontalDrag = { change, dragAmount ->
                                                if (isDeleting || reorderableLazyListState.isAnyItemDragging) {
                                                    return@detectHorizontalDragGestures
                                                }
                                                if (offsetX.value == 0f && dragAmount > 0f) {
                                                    return@detectHorizontalDragGestures
                                                }
                                                change.consume()
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                val newOffset = (offsetX.value + dragAmount).coerceIn(
                                                    minimumValue = if (itemWidthPx > 0f) -itemWidthPx else -2000f,
                                                    maximumValue = 0f
                                                )
                                                val dragFraction = calculateQueueSwipeDragFraction(newOffset, itemWidthPx)
                                                val nowOver = if (itemWidthPx > 0f) {
                                                    dragFraction >= QUEUE_SWIPE_DISMISS_THRESHOLD_FRACTION
                                                } else {
                                                    -newOffset >= fallbackDeleteDistancePx
                                                }
                                                if (nowOver != isThresholdReached) {
                                                    isThresholdReached = nowOver
                                                    ViewCompat.performHapticFeedback(
                                                        view,
                                                        HapticFeedbackConstantsCompat.CLOCK_TICK
                                                    )
                                                }
                                                val targetAlpha = calculateQueueSwipeAlpha(dragFraction)
                                                coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                    offsetX.snapTo(newOffset)
                                                    itemAlpha.snapTo(targetAlpha)
                                                }
                                            }
                                        )
                                    }
                            ) {
                                if (visualBackgroundWidthDp > 0.dp) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .matchParentSize()
                                            .graphicsLayer {
                                                alpha = if (isDeleting) heightFraction.value else 1f
                                            },
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .width(visualBackgroundWidthDp)
                                                .padding(top = 2.dp, bottom = 2.dp, end = 8.dp)
                                                .clip(JetMeloShapes.medium)
                                                .background(Color(0xFFD32F2F)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (visualBackgroundWidthDp > 36.dp) {
                                                val contentAlpha = ((visualBackgroundWidthDp - 36.dp) / 24.dp).coerceIn(0f, 1f)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                    modifier = Modifier
                                                        .graphicsLayer {
                                                            alpha = contentAlpha
                                                            scaleX = deleteIconScale
                                                            scaleY = deleteIconScale
                                                        }
                                                        .padding(horizontal = 4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Remove,
                                                        contentDescription = stringResource(R.string.delete),
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    if (visualBackgroundWidthDp > 72.dp) {
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = stringResource(R.string.delete),
                                                            color = Color.White,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            translationX = offsetX.value
                                            alpha = itemAlpha.value
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .clip(JetMeloShapes.medium)
                                        .background(
                                            if (isCurrent)
                                                contentColors.activeItemContainer
                                            else
                                                Color.Transparent
                                        )
                                        .semantics {
                                            if (isCurrent) {
                                                stateDescription = nowPlayingState
                                            }
                                            customActions = listOf(
                                                CustomAccessibilityAction(label = removeActionLabel) {
                                                    if (!isDeleting) {
                                                        triggerDismiss()
                                                        true
                                                    } else {
                                                        false
                                                    }
                                                }
                                            )
                                        }
                                        .onPreviewKeyEvent { keyEvent ->
                                            if (keyEvent.type == KeyEventType.KeyDown &&
                                                keyEvent.key == Key.Delete &&
                                                keyEvent.nativeKeyEvent.repeatCount == 0 &&
                                                !isDeleting
                                            ) {
                                                triggerDismiss()
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                        .clickable(enabled = !isDeleting && offsetX.value == 0f) {
                                            mediaController?.playMediaAt(index)
                                        }
                                        .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .padding(vertical = 4.dp)
                                                .size(44.dp)
                                                .then(
                                                    if (isSharedAnchorSource) {
                                                        Modifier
                                                            .onGloballyPositioned { coords ->
                                                                if (!isExitingToFullPlayer) {
                                                                    val root = queueRootCoords
                                                                    if (root != null && root.isAttached && coords.isAttached &&
                                                                        coords.size.width > 0 && coords.size.height > 0
                                                                    ) {
                                                                        val pos = root.localPositionOf(coords, Offset.Zero)
                                                                        val rect = Rect(
                                                                            left = pos.x,
                                                                            top = pos.y,
                                                                            right = pos.x + coords.size.width,
                                                                            bottom = pos.y + coords.size.height
                                                                        )
                                                                        if (rectsDiffer(anchorState.artworkRect, rect)) {
                                                                            anchorState.artworkRect = rect
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            .graphicsLayer {
                                                                alpha = if (shouldShowAnchor()) 0f else 1f
                                                            }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .clip(AdaptiveArtworkShape)
                                        ) {
                                            val context = LocalContext.current
                                            val artworkUri = mediaItem.mediaMetadata.artworkUri
                                            val imageRequest = remember(context, artworkUri) {
                                                val key = artworkUri?.toString()
                                                ImageRequest.Builder(context)
                                                    .data(artworkUri)
                                                    .size(ImagePreloadUtil.ThumbnailRequestSizePx)
                                                    .apply {
                                                        if (key != null) {
                                                            memoryCacheKey(key)
                                                            diskCacheKey(key)
                                                            placeholderMemoryCacheKey(key)
                                                        }
                                                    }
                                                    .crossfade(false)
                                                    .build()
                                            }
                                            AsyncImage(
                                                model = imageRequest,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            PlayingIndicatorBox(
                                                isActive = isCurrent,
                                                playWhenReady = isPlaying,
                                                color = Color.White,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        alpha = if (isCurrent) {
                                                            indicatorAlphaProvider?.invoke() ?: indicatorAlpha
                                                        } else {
                                                            1f
                                                        }
                                                    }
                                                    .background(
                                                        color = Color.Black.copy(alpha = ActiveBoxAlpha),
                                                        shape = AdaptiveArtworkShape
                                                    )
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = mediaItem.mediaMetadata.title?.toString() ?: "",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isCurrent) contentColors.accent else contentColors.primaryContent,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = if (isSharedAnchorSource) {
                                                    Modifier
                                                        .onGloballyPositioned { coords ->
                                                            if (!isExitingToFullPlayer) {
                                                                val root = queueRootCoords
                                                                if (root != null && root.isAttached && coords.isAttached &&
                                                                    coords.size.width > 0 && coords.size.height > 0
                                                                ) {
                                                                    val pos = root.localPositionOf(coords, Offset.Zero)
                                                                    val rect = Rect(
                                                                        left = pos.x,
                                                                        top = pos.y,
                                                                        right = pos.x + coords.size.width,
                                                                        bottom = pos.y + coords.size.height
                                                                    )
                                                                    if (rectsDiffer(anchorState.titleRect, rect)) {
                                                                        anchorState.titleRect = rect
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        .graphicsLayer {
                                                            alpha = if (shouldShowAnchor()) 0f else 1f
                                                        }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            Text(
                                                text = mediaItem.mediaMetadata.artist?.toString() ?: "",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isCurrent)
                                                    contentColors.accent.copy(alpha = 0.78f)
                                                else
                                                    contentColors.secondaryContent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = if (isSharedAnchorSource) {
                                                    Modifier
                                                        .onGloballyPositioned { coords ->
                                                            if (!isExitingToFullPlayer) {
                                                                val root = queueRootCoords
                                                                if (root != null && root.isAttached && coords.isAttached &&
                                                                    coords.size.width > 0 && coords.size.height > 0
                                                                ) {
                                                                    val pos = root.localPositionOf(coords, Offset.Zero)
                                                                    val rect = Rect(
                                                                        left = pos.x,
                                                                        top = pos.y,
                                                                        right = pos.x + coords.size.width,
                                                                        bottom = pos.y + coords.size.height
                                                                    )
                                                                    if (rectsDiffer(anchorState.artistRect, rect)) {
                                                                        anchorState.artistRect = rect
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        .graphicsLayer {
                                                            alpha = if (shouldShowAnchor()) 0f else 1f
                                                        }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .draggableHandle(
                                                    onDragStarted = {
                                                        ViewCompat.performHapticFeedback(
                                                            view,
                                                            HapticFeedbackConstantsCompat.GESTURE_START
                                                        )
                                                    },
                                                    onDragStopped = {
                                                        ViewCompat.performHapticFeedback(
                                                            view,
                                                            HapticFeedbackConstantsCompat.GESTURE_END
                                                        )
                                                    }
                                                )
                                                .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = DragHandle,
                                                contentDescription = null,
                                                tint = contentColors.mutedContent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            // Keep sharedElement/sharedBounds permanently mounted outside LazyColumn so
            // SubcomposeLayout lookahead quirks and detach/reattach never jump or drop transitions.
            Box(
                modifier = Modifier
                    .placeInRect { anchorState.artworkRect ?: estimatedAnchorRects?.artwork }
                    .clearAndSetSemantics {}
            ) {
                val activeArtworkUri = activeMediaMetadata.artworkUri
                val anchorImageRequest = remember(context, activeArtworkUri) {
                    val key = activeArtworkUri?.toString()
                    ImageRequest.Builder(context)
                        .data(activeArtworkUri)
                        .size(ImagePreloadUtil.ThumbnailRequestSizePx)
                        .apply {
                            if (key != null) {
                                memoryCacheKey(key)
                                diskCacheKey(key)
                                placeholderMemoryCacheKey(key)
                            }
                        }
                        .crossfade(false)
                        .build()
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(imageModifier)
                        .graphicsLayer {
                            alpha = if (shouldShowAnchor()) 1f else 0f
                        }
                        .clip(AdaptiveArtworkShape)
                ) {
                    AsyncImage(
                        model = anchorImageRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    PlayingIndicatorBox(
                        isActive = activeIndex >= 0,
                        playWhenReady = isPlaying,
                        color = Color.White,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = indicatorAlphaProvider?.invoke() ?: indicatorAlpha
                            }
                            .background(
                                color = Color.Black.copy(alpha = ActiveBoxAlpha),
                                shape = AdaptiveArtworkShape
                            )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .placeInRect { anchorState.titleRect ?: estimatedAnchorRects?.title }
                    .clearAndSetSemantics {}
            ) {
                Text(
                    text = activeMediaMetadata.title?.toString().orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColors.accent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(titleModifier)
                        .graphicsLayer {
                            alpha = if (shouldShowAnchor()) 1f else 0f
                        }
                )
            }

            Box(
                modifier = Modifier
                    .placeInRect { anchorState.artistRect ?: estimatedAnchorRects?.artist }
                    .clearAndSetSemantics {}
            ) {
                Text(
                    text = activeMediaMetadata.artist?.toString().orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColors.accent.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(artistModifier)
                        .graphicsLayer {
                            alpha = if (shouldShowAnchor()) 1f else 0f
                        }
                )
            }
        }
    }

    if (showBackground) {
        ImmersiveBackground(
            modifier = modifier.fillMaxSize(),
            artworkUri = mediaMetadata.artworkUri
        ) {
            queueContent()
        }
    } else {
        Box(modifier = modifier.fillMaxSize()) {
            queueContent()
        }
    }
}