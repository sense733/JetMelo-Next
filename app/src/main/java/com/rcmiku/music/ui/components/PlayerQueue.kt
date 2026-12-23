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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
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

@Composable
fun PlayerQueue(
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    artistModifier: Modifier = Modifier,
    indicatorAlpha: Float = 1f,
    indicatorAlphaProvider: (() -> Float)? = null,
    mediaMetadata: MediaMetadata,
    onBackPressed: () -> Unit = {},
    showBackground: Boolean = true,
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

    var timelineItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    LaunchedEffect(timeline) {
        timelineItems = if (timeline != null && timeline.windowCount > 0) {
            withContext(Dispatchers.Default) {
                val window = Timeline.Window()
                List(timeline.windowCount) {
                    timeline.getWindow(it, window).mediaItem
                }
            }
        } else {
            emptyList()
        }
    }

    var cacheMediaItems by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    val artworkColors = LocalArtworkColors.current
    val contentColors = rememberPlayerContentColors(artworkColors)
    val playMode = resolvePlayMode(repeatMode, shuffleMode)

    val queueContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                IconButton(onClick = onBackPressed) {
                    Icon(
                        imageVector = ChevronDown,
                        contentDescription = null,
                        tint = contentColors.primaryContent
                    )
                }

                Column(
                    modifier = Modifier.weight(1f)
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

                PlayModeToggleButton(
                    playMode = playMode,
                    tint = contentColors.secondaryContent,
                    rippleColor = contentColors.accent,
                    onToggle = { applyPlayMode(mediaController, it) }
                )
            }

            val view = LocalView.current
            val initialIndex = remember {
                val idx = currentIndex ?: 0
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
                val now = System.currentTimeMillis()
                if (currentIndex != null && !lazyListState.isScrollInProgress && now - lastManualScrollMs > 3000L) {
                    val visibleIndices = lazyListState.layoutInfo.visibleItemsInfo.map { it.index }
                    if (currentIndex !in visibleIndices) {
                        lazyListState.animateScrollToItem(currentIndex)
                    }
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

            if (isQueueEmpty) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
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
                        val isCurrent = currentMediaId == mediaItem.mediaId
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
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(constraints)
                                        val fraction = heightFraction.value.coerceIn(0f, 1f)
                                        val collapsedHeight = (placeable.height * fraction).roundToInt()
                                        layout(placeable.width, collapsedHeight) {
                                            if (collapsedHeight > 0) {
                                                placeable.placeRelative(0, 0)
                                            }
                                        }
                                    }
                                    .onSizeChanged { size ->
                                        itemWidthPx = size.width.toFloat()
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
                                                .then(if (isCurrent) imageModifier else Modifier)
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
                                                modifier = if (isCurrent) titleModifier else Modifier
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
                                                modifier = if (isCurrent) artistModifier else Modifier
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