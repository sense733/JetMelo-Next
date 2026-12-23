package com.rcmiku.music.ui.screen

import android.widget.Toast
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.ui.unit.sp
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
import androidx.compose.ui.graphics.RectangleShape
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
import androidx.hilt.navigation.compose.hiltViewModel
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
import com.rcmiku.music.ui.components.SongListItem
import com.rcmiku.music.ui.components.SongMenuBottomSheet
import com.rcmiku.music.ui.components.StickyPlayAllBar
import com.rcmiku.music.ui.design.AlbumTrackItemSkeleton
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
import com.rcmiku.music.ui.navigation.ArtistNav
import com.rcmiku.music.ui.navigation.JetMeloBoundsTransform
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.utils.ImagePreloadUtil
import com.rcmiku.music.utils.formatTimestamp
import com.rcmiku.music.viewModel.AlbumScreenViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map


@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AlbumScreen(
    navController: NavHostController,
    albumScreenViewModel: AlbumScreenViewModel = hiltViewModel(),
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    bottomContentPadding: Dp = 0.dp,
    albumId: Long? = null,
    initialArtworkUri: String? = null,
    initialTitle: String? = null
) {
    val albumDetailState by albumScreenViewModel.albumDetail.collectAsStateWithLifecycle()
    val isLoading by albumScreenViewModel.isLoading.collectAsStateWithLifecycle()
    val loadError by albumScreenViewModel.loadError.collectAsStateWithLifecycle()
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
    val albumInfoState by albumScreenViewModel.albumInfo.collectAsStateWithLifecycle()
    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    var selectedSongId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selectSong = albumDetailState?.getOrNull()?.songs?.firstOrNull { it.id == selectedSongId }
    val context = LocalContext.current
    val songIds by remember(context) {
        context.favoriteSongIdsDatastore.data.map { it.songIdsList.toSet() }
    }.collectAsStateWithLifecycle(emptySet())

    LaunchedEffect(Unit) {
        albumScreenViewModel.actionError.collect {
            Toast.makeText(context, context.getString(R.string.operation_failed), Toast.LENGTH_SHORT).show()
        }
    }

    val pageArtworkUri = albumDetailState?.getOrNull()?.album?.picUrl ?: initialArtworkUri
    val currentAlbumId = albumDetailState?.getOrNull()?.album?.id ?: albumId

    LaunchedEffect(pageArtworkUri, currentAlbumId) {
        if (!pageArtworkUri.isNullOrEmpty()) {
            ImagePreloadUtil.preloadCover(context, currentAlbumId, pageArtworkUri)
        }
    }

    LaunchedEffect(albumDetailState) {
        albumDetailState?.getOrNull()?.songs?.let { songs ->
            if (songs.isNotEmpty()) {
                delay(NAV_TRANSITION_DURATION.toLong())
                ImagePreloadUtil.preloadSongThumbnails(context, songs)
            }
        }
    }

    val pageArtworkColors = rememberArtworkColors(
        artworkUri = pageArtworkUri,
        songId = currentAlbumId?.toString()
    )
    val baseColor = MaterialTheme.colorScheme.background
    val animatedDominantColorState = animateColorAsState(
        targetValue = pageArtworkColors.dominantColor,
        animationSpec = tween(durationMillis = 350),
        label = "album_dominant_color"
    )
    val artworkOverlayShape = remember { RoundedCornerShape(16.dp) }
    val artworkAmbientShadowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val artworkSpotShadowColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    val detail = albumDetailState?.getOrNull()
    val titleText = detail?.album?.name ?: initialTitle
    val artworkUri = detail?.album?.picUrl ?: initialArtworkUri
    val hasArtwork = !artworkUri.isNullOrEmpty()
    var sawCoverSkeleton by remember(albumId) { mutableStateOf(!hasArtwork) }
    if (!hasArtwork) {
        sawCoverSkeleton = true
    }
    var coverImageReady by remember(albumId, artworkUri) { mutableStateOf(!sawCoverSkeleton) }
    val isCoverLoading = !hasArtwork || (sawCoverSkeleton && !coverImageReady)
    val coverBlurInProgress = rememberSkeletonBlurInProgress(
        isSkeletonVisible = isCoverLoading,
        key = albumId
    )
    val titleBlurInProgress = rememberSkeletonBlurInProgress(
        isSkeletonVisible = titleText.isNullOrEmpty(),
        key = albumId
    )
    val tracksBlurInProgress = rememberSkeletonBlurInProgress(
        isSkeletonVisible = detail == null && isLoading,
        key = albumId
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
                        val density = LocalDensity.current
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
                                        val id = detail?.album?.id ?: albumId
                                        val coverKey = remember(id) { id?.let { "cover_$it" } }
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
                                            contentDescription = detail?.album?.name ?: initialTitle,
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
                                                    if (id != null) {
                                                        Modifier.sharedElement(
                                                            sharedTransitionScope.rememberSharedContentState(
                                                                key = "cover_$id"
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
                                        AlbumTitleSkeleton(
                                            collapseFractionProvider = { collapseFraction }
                                        )
                                    } else {
                                        if (titleBlurInProgress.value < SKELETON_EXIT_CUTOFF) {
                                            Box(
                                                modifier = Modifier.graphicsLayer {
                                                    alpha = computeSkeletonExitAlpha(titleBlurInProgress.value)
                                                }
                                            ) {
                                                AlbumTitleSkeleton(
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

                                Spacer(Modifier.height(4.dp))

                                SkeletonBlurInBox(
                                    isLoading = detail == null && isLoading,
                                    key = albumId,
                                    contentAlignment = Alignment.Center,
                                    skeleton = {
                                        AlbumMetaSkeleton(
                                            collapseFractionProvider = { collapseFraction }
                                        )
                                    }
                                ) {
                                    if (detail != null) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.graphicsLayer {
                                                alpha = (1f - (collapseFraction / 0.70f)).coerceIn(0f, 1f)
                                            }
                                        ) {
                                            Text(
                                                text = detail.album.artist.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .clip(JetMeloShapes.small)
                                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                    .clickable(role = Role.Button) {
                                                        navController.navigate(ArtistNav(artistId = detail.album.artist.id))
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            )

                                            Spacer(Modifier.height(4.dp))

                                            Text(
                                                text = formatTimestamp(detail.album.publishTime),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    when {
                        detail != null -> {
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
                                        trackCount = detail.songs.size,
                                        onPlayAllClick = {
                                            if (detail.songs.isNotEmpty()) {
                                                mediaController?.setPlaylist(detail.songs)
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
                                            val isSub = albumInfoState?.isSub
                                            Box(
                                                modifier = Modifier
                                                    .offset(x = 4.dp)
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .clickable(
                                                        enabled = isSub != null,
                                                        role = Role.Button
                                                    ) {
                                                        isSub?.let {
                                                            albumScreenViewModel.albumSub(isSub = it)
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                FilledTonalIconButton(
                                                    onClick = {
                                                        isSub?.let {
                                                            albumScreenViewModel.albumSub(isSub = it)
                                                        }
                                                    },
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (isSub == true)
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
                                detail.songs,
                                key = { index, song -> "${song.id}_$index" }
                            ) { index, song ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (showExitingTracksSkeleton) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    alpha = computeSkeletonExitAlpha(tracksBlurInProgress.value)
                                                }
                                        ) {
                                            AlbumTrackItemSkeleton(rowIndex = index, shimmerEnabled = false)
                                        }
                                    }
                                    SongListItem(
                                        song = song,
                                        isPlaying = isPlaying,
                                        showLikedIcon = song.id in songIds,
                                        isActive = currentMediaId == song.id,
                                        albumIndex = index + 1,
                                        modifier = Modifier
                                            .blurInReveal(
                                                progressProvider = { tracksBlurInProgress.value },
                                                blurEffects = decalBlurEffects
                                            )
                                            .clip(JetMeloShapes.small)
                                            .clickable {
                                                mediaController?.setPlaylist(detail.songs)
                                                mediaController?.playMediaAtId(song.id)
                                            },
                                        trailingContent = {
                                            IconButton(onClick = {
                                                selectedSongId = song.id
                                                openBottomSheet = true
                                            }) {
                                                Icon(
                                                    imageVector = Icons.Default.MoreVert,
                                                    contentDescription = stringResource(R.string.more)
                                                )
                                            }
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
                                            AlbumTrackItemSkeleton(rowIndex = index, shimmerEnabled = false)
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
                                            albumScreenViewModel.retry()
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
private fun AlbumTitleSkeleton(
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

@Composable
private fun AlbumMetaSkeleton(
    collapseFractionProvider: () -> Float
) {
    val baseColor = SkeletonDefaults.translucentBaseColor()
    SkeletonShimmerContainer(
        modifier = Modifier.graphicsLayer {
            alpha = (1f - (collapseFractionProvider() / 0.70f)).coerceIn(0f, 1f)
        },
        announceLoading = false,
        shineColor = SkeletonDefaults.translucentShineColor()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .width(104.dp)
                        .height(20.dp)
                        .clip(JetMeloShapes.small)
                        .background(baseColor, shape = JetMeloShapes.small)
                )
            }
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(76.dp)
                    .height(14.dp)
                    .clip(JetMeloShapes.extraSmall)
                    .background(baseColor, shape = JetMeloShapes.extraSmall)
            )
        }
    }
}