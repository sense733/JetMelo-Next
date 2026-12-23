package com.rcmiku.music.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rcmiku.music.LocalPlayerController
import com.rcmiku.music.LocalPlayerState
import com.rcmiku.music.R
import com.rcmiku.music.constants.NAV_TRANSITION_DURATION
import com.rcmiku.music.data.favoriteSongIdsDatastore
import com.rcmiku.music.extensions.playMediaAt
import com.rcmiku.music.extensions.playMediaAtId
import com.rcmiku.music.extensions.setPlaylist
import com.rcmiku.music.ui.design.DetailCoverSkeleton
import com.rcmiku.music.ui.design.DetailPlayBarSkeleton
import com.rcmiku.music.ui.design.SKELETON_EXIT_CUTOFF
import com.rcmiku.music.ui.design.SkeletonBlurInBox
import com.rcmiku.music.ui.design.SkeletonDefaults
import com.rcmiku.music.ui.design.SkeletonShimmerContainer
import com.rcmiku.music.ui.design.blurInReveal
import com.rcmiku.music.ui.design.computeBlurInAlpha
import com.rcmiku.music.ui.design.computeSkeletonExitAlpha
import com.rcmiku.music.ui.design.quantizedBlurInLevelIndex
import com.rcmiku.music.ui.design.rememberArtworkColors
import com.rcmiku.music.ui.design.rememberBlurInEffects
import com.rcmiku.music.ui.design.rememberSkeletonBlurInProgress
import com.rcmiku.music.ui.icons.LibraryAdd
import com.rcmiku.music.ui.icons.LibraryAddCheck
import com.rcmiku.music.ui.navigation.JetMeloBoundsTransform
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.utils.ImagePreloadUtil
import com.rcmiku.ncmapi.model.Song
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.map

/**
 * Shared scaffold for album and playlist detail screens, providing the collapsing hero artwork,
 * scroll-linked title top bar, artwork-tinted gradient backdrop, sticky play-all bar, skeleton
 * blur-in transitions, track list container, error retry state, and song menu bottom sheet.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun MediaDetailScaffold(
    navController: NavHostController,
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    contentId: Long?,
    resolvedContentId: Long?,
    hasDetail: Boolean,
    isLoading: Boolean,
    songs: List<Song>,
    titleText: String?,
    artworkUri: String?,
    enableSharedTransition: Boolean,
    dominantColorLabel: String,
    isSubscribed: Boolean?,
    onToggleSubscribe: (Boolean) -> Unit,
    actionError: SharedFlow<Unit>,
    onRetry: () -> Unit,
    bottomContentPadding: Dp = 0.dp,
    snackbarHost: @Composable () -> Unit = {},
    metaTopSpacing: Dp = 0.dp,
    metaSkeleton: @Composable (collapseFractionProvider: () -> Float) -> Unit,
    metaContent: @Composable (collapseFractionProvider: () -> Float) -> Unit,
    trackSkeleton: @Composable (rowIndex: Int) -> Unit,
    trackItem: @Composable (
        index: Int,
        song: Song,
        isActive: Boolean,
        isPlaying: Boolean,
        isLiked: Boolean,
        accentColor: Color,
        revealModifier: Modifier,
        onPlayClick: () -> Unit,
        onMoreClick: () -> Unit
    ) -> Unit
) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var headerHeightPx by remember(density) { mutableFloatStateOf(with(density) { 320.dp.toPx() }) }
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else if (listState.firstVisibleItemScrollOffset == 0) {
                0f
            } else if (headerHeightPx > 0f) {
                (listState.firstVisibleItemScrollOffset.toFloat() / headerHeightPx).coerceIn(0f, 1f)
            } else {
                0f
            }
        }
    }
    val isSticky by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || collapseFraction >= 0.99f
        }
    }

    val mediaController = LocalPlayerController.current.controller
    val playerState = LocalPlayerState.current
    val isPlaying = playerState?.isPlaying == true
    val currentMediaId = playerState?.currentMediaItem?.mediaId?.toLongOrNull()
    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    var selectedSongId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectSong = songs.firstOrNull { it.id == selectedSongId }
    val context = LocalContext.current
    val songIds by remember(context) {
        context.favoriteSongIdsDatastore.data.map { it.songIdsList.toSet() }
    }.collectAsStateWithLifecycle(emptySet())

    LaunchedEffect(actionError) {
        actionError.collect {
            Toast.makeText(context, context.getString(R.string.operation_failed), Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(artworkUri, resolvedContentId) {
        if (!artworkUri.isNullOrEmpty()) {
            ImagePreloadUtil.preloadCover(context, resolvedContentId, artworkUri)
        }
    }

    LaunchedEffect(songs) {
        if (songs.isNotEmpty()) {
            delay(NAV_TRANSITION_DURATION.toLong())
            ImagePreloadUtil.preloadSongThumbnails(context, songs)
        }
    }

    val pageArtworkColors = rememberArtworkColors(
        artworkUri = artworkUri,
        songId = resolvedContentId?.toString()
    )
    val baseColor = MaterialTheme.colorScheme.background
    val animatedDominantColorState = animateColorAsState(
        targetValue = pageArtworkColors.dominantColor,
        animationSpec = tween(durationMillis = 350),
        label = dominantColorLabel
    )
    val artworkOverlayShape = remember { RoundedCornerShape(16.dp) }
    val artworkAmbientShadowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val artworkSpotShadowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    val hasArtwork = !artworkUri.isNullOrEmpty()
    var sawCoverSkeleton by remember(contentId) { mutableStateOf(!hasArtwork) }
    if (!hasArtwork) {
        sawCoverSkeleton = true
    }
    var coverImageReady by remember(contentId, artworkUri) { mutableStateOf(!sawCoverSkeleton) }
    val isCoverLoading = !hasArtwork || (sawCoverSkeleton && !coverImageReady)
    val coverBlurInProgress = rememberSkeletonBlurInProgress(
        isSkeletonVisible = isCoverLoading,
        key = contentId
    )
    val titleBlurInProgress = rememberSkeletonBlurInProgress(
        isSkeletonVisible = titleText.isNullOrEmpty(),
        key = contentId
    )
    val tracksBlurInProgress = rememberSkeletonBlurInProgress(
        isSkeletonVisible = !hasDetail && isLoading,
        key = contentId
    )
    val decalBlurEffects = rememberBlurInEffects(edgeTreatment = TileMode.Decal)
    val clampBlurEffects = rememberBlurInEffects(edgeTreatment = TileMode.Clamp)

    with(sharedTransitionScope) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(48.dp)
                ) {
                    IconButton(
                        onClick = { navController.navigateUp() },
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.CenterStart)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null
                        )
                    }

                    if (!titleText.isNullOrEmpty()) {
                        val targetDistancePx = remember(density) { with(density) { 296.dp.toPx() } }

                        val currentScroll by remember {
                            derivedStateOf {
                                if (listState.firstVisibleItemIndex == 0) {
                                    listState.firstVisibleItemScrollOffset.toFloat()
                                } else {
                                    targetDistancePx
                                }
                            }
                        }

                        val travelFraction by remember {
                            derivedStateOf {
                                (currentScroll / targetDistancePx).coerceIn(0f, 1f)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 52.dp)
                                .align(Alignment.Center),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .graphicsLayer {
                                        val s = 1f + (1f - travelFraction) * 0.571f
                                        translationY = (targetDistancePx - currentScroll).coerceAtLeast(0f)
                                        scaleX = s
                                        scaleY = s
                                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                                        val progress = titleBlurInProgress.value
                                        alpha = computeBlurInAlpha(progress)
                                        val blurIndex = quantizedBlurInLevelIndex(progress)
                                        renderEffect = if (decalBlurEffects != null && blurIndex >= 0) {
                                            decalBlurEffects[blurIndex]
                                        } else {
                                            null
                                        }
                                    }
                            )
                        }
                    }
                }
            },
            snackbarHost = snackbarHost
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(baseColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .graphicsLayer {
                            alpha = (1f - (collapseFraction / 0.70f)).coerceIn(0f, 1f)
                        }
                        .drawBehind {
                            val topColor = animatedDominantColorState.value.copy(alpha = 0.65f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(topColor, baseColor)
                                )
                            )
                        }
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = padding.calculateTopPadding()),
                    contentPadding = PaddingValues(
                        bottom = bottomContentPadding
                    ),
                    state = listState
                ) {
                    item(key = "hero_header") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onSizeChanged { size ->
                                    if (size.height > 0) {
                                        headerHeightPx = size.height.toFloat()
                                    }
                                }
                                .padding(horizontal = 20.dp, vertical = 16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(220.dp)
                                        .graphicsLayer {
                                            val offset = if (listState.firstVisibleItemIndex == 0) {
                                                listState.firstVisibleItemScrollOffset.toFloat()
                                            } else {
                                                0f
                                            }
                                            translationY = offset * 0.85f
                                            val fraction = collapseFraction
                                            scaleX = (1f - fraction * 0.25f).coerceIn(0.75f, 1f)
                                            scaleY = scaleX
                                            alpha = (1f - (fraction / 0.70f)).coerceIn(0f, 1f)
                                        }
                                ) {
                                    if (isCoverLoading || coverBlurInProgress.value < SKELETON_EXIT_CUTOFF) {
                                        Box(
                                            modifier = if (isCoverLoading) {
                                                Modifier.fillMaxSize()
                                            } else {
                                                Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        alpha = computeSkeletonExitAlpha(coverBlurInProgress.value)
                                                    }
                                            }
                                        ) {
                                            DetailCoverSkeleton(shimmerEnabled = isCoverLoading)
                                        }
                                    }
                                    if (hasArtwork) {
                                        val coverKey = remember(resolvedContentId) {
                                            resolvedContentId?.let { "cover_$it" }
                                        }
                                        val imageRequest = remember(context, artworkUri, coverKey) {
                                            ImageRequest.Builder(context)
                                                .data(artworkUri?.takeIf { it.isNotEmpty() })
                                                .size(ImagePreloadUtil.CoverRequestSizePx)
                                                .crossfade(false)
                                                .apply {
                                                    if (coverKey != null) {
                                                        memoryCacheKey(coverKey)
                                                        placeholderMemoryCacheKey(coverKey)
                                                    }
                                                }
                                                .build()
                                        }
                                        AsyncImage(
                                            model = imageRequest,
                                            contentDescription = titleText,
                                            contentScale = ContentScale.Crop,
                                            onState = { state ->
                                                if (
                                                    state is AsyncImagePainter.State.Success ||
                                                    state is AsyncImagePainter.State.Error ||
                                                    (state is AsyncImagePainter.State.Loading && state.painter != null)
                                                ) {
                                                    coverImageReady = true
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .then(
                                                    if (enableSharedTransition && resolvedContentId != null) {
                                                        Modifier.sharedElement(
                                                            sharedTransitionScope.rememberSharedContentState(
                                                                key = "cover_$resolvedContentId"
                                                            ),
                                                            animatedVisibilityScope = animatedContentScope,
                                                            boundsTransform = JetMeloBoundsTransform,
                                                            placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                                                            clipInOverlayDuringTransition = OverlayClip(artworkOverlayShape)
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .graphicsLayer {
                                                    if (sawCoverSkeleton) {
                                                        if (isCoverLoading) {
                                                            alpha = 0f
                                                            renderEffect = null
                                                        } else {
                                                            val progress = coverBlurInProgress.value
                                                            alpha = computeBlurInAlpha(progress)
                                                            val blurIndex = quantizedBlurInLevelIndex(progress)
                                                            renderEffect = if (clampBlurEffects != null && blurIndex >= 0) {
                                                                clampBlurEffects[blurIndex]
                                                            } else {
                                                                null
                                                            }
                                                        }
                                                    }
                                                    shadowElevation = if (sharedTransitionScope.isTransitionActive) {
                                                        0f
                                                    } else {
                                                        6.dp.toPx()
                                                    }
                                                    shape = JetMeloShapes.medium
                                                    clip = true
                                                    ambientShadowColor = artworkAmbientShadowColor
                                                    spotShadowColor = artworkSpotShadowColor
                                                }
                                        )
                                    }
                                }

                                Spacer(Modifier.height(16.dp))

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (titleText.isNullOrEmpty()) {
                                        DetailTitleSkeleton(
                                            collapseFractionProvider = { collapseFraction }
                                        )
                                    } else {
                                        if (titleBlurInProgress.value < SKELETON_EXIT_CUTOFF) {
                                            Box(
                                                modifier = Modifier.graphicsLayer {
                                                    alpha = computeSkeletonExitAlpha(titleBlurInProgress.value)
                                                }
                                            ) {
                                                DetailTitleSkeleton(
                                                    collapseFractionProvider = { collapseFraction }
                                                )
                                            }
                                        }
                                        Text(
                                            text = titleText,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 28.sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.alpha(0f)
                                        )
                                    }
                                }

                                if (metaTopSpacing > 0.dp) {
                                    Spacer(Modifier.height(metaTopSpacing))
                                }

                                SkeletonBlurInBox(
                                    isLoading = !hasDetail && isLoading,
                                    key = contentId,
                                    contentAlignment = Alignment.Center,
                                    skeleton = {
                                        metaSkeleton { collapseFraction }
                                    }
                                ) {
                                    if (hasDetail) {
                                        metaContent { collapseFraction }
                                    }
                                }
                            }
                        }
                    }

                    when {
                        hasDetail -> {
                            val showExitingTracksSkeleton = tracksBlurInProgress.value < SKELETON_EXIT_CUTOFF
                            stickyHeader(key = "sticky_play_all") {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (showExitingTracksSkeleton) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    alpha = computeSkeletonExitAlpha(tracksBlurInProgress.value)
                                                }
                                        ) {
                                            DetailPlayBarSkeleton(shimmerEnabled = false)
                                        }
                                    }
                                    StickyPlayAllBar(
                                        trackCount = songs.size,
                                        onPlayAllClick = {
                                            if (songs.isNotEmpty()) {
                                                mediaController?.setPlaylist(songs)
                                                mediaController?.playMediaAt(0)
                                            }
                                        },
                                        isSticky = isSticky,
                                        collapseFractionProvider = { collapseFraction },
                                        accentColor = pageArtworkColors.accentColor,
                                        onAccentColor = pageArtworkColors.onAccentColor,
                                        isLoading = isLoading,
                                        modifier = Modifier.blurInReveal(
                                            progressProvider = { tracksBlurInProgress.value },
                                            blurEffects = decalBlurEffects
                                        ),
                                        trailingContent = {
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = 4.dp)
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        enabled = isSubscribed != null,
                                                        role = Role.Button
                                                    ) {
                                                        isSubscribed?.let(onToggleSubscribe)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                FilledTonalIconButton(
                                                    onClick = {
                                                        isSubscribed?.let(onToggleSubscribe)
                                                    },
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSubscribed == true)
                                                            LibraryAddCheck
                                                        else
                                                            LibraryAdd,
                                                        contentDescription = stringResource(R.string.favorite),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            itemsIndexed(
                                songs,
                                key = { index, song -> "${song.id}_$index" }
                            ) { index, song ->
                                val revealModifier = Modifier.blurInReveal(
                                    progressProvider = { tracksBlurInProgress.value },
                                    blurEffects = decalBlurEffects
                                )
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (showExitingTracksSkeleton) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    alpha = computeSkeletonExitAlpha(tracksBlurInProgress.value)
                                                }
                                        ) {
                                            trackSkeleton(index)
                                        }
                                    }
                                    trackItem(
                                        index,
                                        song,
                                        currentMediaId == song.id,
                                        isPlaying,
                                        song.id in songIds,
                                        pageArtworkColors.accentColor,
                                        revealModifier,
                                        {
                                            mediaController?.setPlaylist(songs)
                                            mediaController?.playMediaAtId(song.id)
                                        },
                                        {
                                            selectedSongId = song.id
                                            openBottomSheet = true
                                        }
                                    )
                                }
                            }
                        }
                        isLoading -> {
                            item(key = "skeleton_tracks") {
                                SkeletonShimmerContainer(modifier = Modifier.fillMaxWidth()) {
                                    Column {
                                        DetailPlayBarSkeleton(shimmerEnabled = false)
                                        repeat(8) { index ->
                                            trackSkeleton(index)
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            item(key = "error_retry") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 48.dp)
                                        .clickable(role = Role.Button) {
                                            onRetry()
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.operation_failed),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(openBottomSheet, selectSong) {
        if (openBottomSheet && selectSong == null) openBottomSheet = false
    }

    SongMenuBottomSheet(
        navController = navController,
        song = selectSong,
        onDismiss = { openBottomSheet = false },
        openBottomSheet = openBottomSheet
    )
}

@Composable
private fun DetailTitleSkeleton(
    collapseFractionProvider: () -> Float
) {
    val baseColor = SkeletonDefaults.translucentBaseColor()
    SkeletonShimmerContainer(
        modifier = Modifier
            .width(180.dp)
            .height(28.dp)
            .clip(JetMeloShapes.small)
            .graphicsLayer {
                alpha = (1f - (collapseFractionProvider() / 0.70f)).coerceIn(0f, 1f)
            },
        announceLoading = false,
        shineColor = SkeletonDefaults.translucentShineColor()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(baseColor, shape = JetMeloShapes.small)
        )
    }
}
