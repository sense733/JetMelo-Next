package com.rcmiku.music.ui.screen

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import com.rcmiku.music.ui.design.PaletteExtractor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rcmiku.music.LocalPlayerController
import com.rcmiku.music.LocalPlayerState
import com.rcmiku.music.R
import com.rcmiku.music.constants.ListItemHeight
import com.rcmiku.music.constants.NAV_TRANSITION_DURATION
import com.rcmiku.music.constants.ncmCookieKey
import com.rcmiku.music.data.favoriteSongIdsDatastore
import com.rcmiku.music.extensions.playMediaAtId
import com.rcmiku.music.extensions.setPlaylist
import com.rcmiku.music.ui.components.ExpandingSearchTrigger
import com.rcmiku.music.ui.components.SongListItem
import com.rcmiku.music.ui.components.SongMenuBottomSheet
import com.rcmiku.music.ui.design.DailySongsGridSkeleton
import com.rcmiku.music.ui.design.PlaylistsRowSkeleton
import com.rcmiku.music.ui.design.SectionHeader
import com.rcmiku.music.ui.design.ShimmerAsyncImage
import com.rcmiku.music.ui.design.SkeletonBlurInBox
import com.rcmiku.music.ui.navigation.ExpandingSearchEasing
import com.rcmiku.music.ui.navigation.JetMeloBoundsTransform
import com.rcmiku.music.ui.navigation.PlaylistNav
import com.rcmiku.music.ui.navigation.SEARCH_SPRING_DAMPING
import com.rcmiku.music.ui.navigation.SEARCH_SPRING_STIFFNESS
import com.rcmiku.music.ui.navigation.SHARED_SEARCH_BAR_KEY
import com.rcmiku.music.ui.navigation.Screen
import com.rcmiku.music.ui.navigation.SearchBarBoundsTransform
import com.rcmiku.music.ui.navigation.SearchNav
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.utils.ImagePreloadUtil
import com.rcmiku.music.utils.formatPlayCount
import com.rcmiku.music.utils.rememberPreference
import com.rcmiku.music.viewModel.HomeScreenViewModel
import com.rcmiku.ncmapi.model.Song
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import java.util.Calendar

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavHostController,
    homeScreenViewModel: HomeScreenViewModel = hiltViewModel(),
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    bottomContentPadding: Dp = 0.dp
) {
    val recommendSongsState by homeScreenViewModel.recommendSongs.collectAsStateWithLifecycle()
    val recommendPlaylistState by homeScreenViewModel.recommendPlaylist.collectAsStateWithLifecycle()
    val personalizedPlaylistState by homeScreenViewModel.personalizedPlaylist.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val mediaController = LocalPlayerController.current.controller
    val playerState = LocalPlayerState.current
    val ncmCookie by rememberPreference(ncmCookieKey, "")
    val isPlaying = playerState?.isPlaying == true
    val currentMediaId = playerState?.currentMediaItem?.mediaId?.toLongOrNull()
    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    var selectSong by remember { mutableStateOf<Song?>(null) }
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val isCurrentSearch = currentBackStackEntry?.destination?.hasRoute<SearchNav>() == true ||
        currentBackStackEntry?.destination?.route == Screen.Search.route
    var returnFromSearchPending by rememberSaveable { mutableStateOf(false) }
    val morphAnimatable = remember {
        Animatable(if (returnFromSearchPending && !isCurrentSearch) 1f else 0f)
    }
    val isSearchMorph = isCurrentSearch || returnFromSearchPending
    val searchMorphProgress = morphAnimatable.value

    LaunchedEffect(isCurrentSearch, returnFromSearchPending) {
        if (isCurrentSearch) {
            morphAnimatable.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = SEARCH_SPRING_DAMPING,
                    stiffness = SEARCH_SPRING_STIFFNESS
                )
            )
        } else if (returnFromSearchPending) {
            morphAnimatable.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = SEARCH_SPRING_DAMPING,
                    stiffness = SEARCH_SPRING_STIFFNESS
                )
            )
            returnFromSearchPending = false
        } else if (morphAnimatable.value != 0f) {
            morphAnimatable.snapTo(0f)
        }
    }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val state = rememberPullToRefreshState()
    val isRefreshing by homeScreenViewModel.isRefreshing.collectAsStateWithLifecycle()
    val songIds by remember(context) {
        context.favoriteSongIdsDatastore.data.map { it.songIdsList.toSet() }
    }.collectAsStateWithLifecycle(emptySet())

    val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when (currentHour) {
        in 5..11 -> stringResource(R.string.greeting_morning)
        in 12..17 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
    }

    val onRefresh: () -> Unit = {
        homeScreenViewModel.refresh()
    }

    with(sharedTransitionScope) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = greeting,
                            modifier = Modifier
                                .renderInSharedTransitionScopeOverlay(
                                    renderInOverlay = { isTransitionActive && isSearchMorph },
                                    zIndexInOverlay = 1f
                                )
                                .graphicsLayer {
                                    translationX = -220.dp.toPx() * searchMorphProgress
                                    alpha = (1f - searchMorphProgress * 1.15f).coerceIn(0f, 1f)
                                },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black
                        )
                    },
                    actions = {
                        ExpandingSearchTrigger(
                            onClick = {
                                returnFromSearchPending = true
                                navController.navigate(SearchNav(fromHomeExpandingBar = true))
                            },
                            containerReveal = (searchMorphProgress * 3f).coerceIn(0f, 1f),
                            modifier = Modifier.sharedBounds(
                                sharedTransitionScope.rememberSharedContentState(key = SHARED_SEARCH_BAR_KEY),
                                animatedVisibilityScope = animatedContentScope,
                                enter = fadeIn(
                                    tween(
                                        durationMillis = 220,
                                        delayMillis = 40,
                                        easing = ExpandingSearchEasing
                                    )
                                ),
                                exit = fadeOut(
                                    tween(
                                        durationMillis = 140,
                                        easing = ExpandingSearchEasing
                                    )
                                ),
                                boundsTransform = SearchBarBoundsTransform,
                                zIndexInOverlay = 2f,
                                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                                clipInOverlayDuringTransition = OverlayClip(JetMeloShapes.full)
                            )
                        )
                        IconButton(
                            onClick = { navController.navigate(Screen.Settings.route) },
                            modifier = Modifier.graphicsLayer {
                                translationX = 56.dp.toPx() * searchMorphProgress
                                val s = (1f - 0.25f * searchMorphProgress).coerceIn(0.6f, 1.05f)
                                scaleX = s
                                scaleY = s
                                alpha = (1f - searchMorphProgress * 1.6f).coerceIn(0f, 1f)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.settings)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            PullToRefreshBox(
                modifier = Modifier
                    .padding(top = padding.calculateTopPadding())
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = 32.dp.toPx() * searchMorphProgress
                        val s = (1f - 0.04f * searchMorphProgress).coerceIn(0.92f, 1.02f)
                        scaleX = s
                        scaleY = s
                        alpha = (1f - searchMorphProgress * 1.25f).coerceIn(0f, 1f)
                    },
                state = state,
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                indicator = {
                    Indicator(
                        modifier = Modifier.align(Alignment.TopCenter),
                        isRefreshing = isRefreshing,
                        state = state
                    )
                }
            ) {
                val dailyData = recommendSongsState?.getOrNull()
                val recommendData = recommendPlaylistState?.getOrNull()
                val personalizedData = personalizedPlaylistState?.getOrNull()

                LaunchedEffect(dailyData) {
                    dailyData?.data?.dailySongs?.let { songs ->
                        if (songs.isNotEmpty()) {
                            delay(NAV_TRANSITION_DURATION.toLong())
                            ImagePreloadUtil.preloadSongThumbnails(context, songs)
                        }
                    }
                }

                LaunchedEffect(recommendData) {
                    recommendData?.recommend?.let { playlists ->
                        if (playlists.isNotEmpty()) {
                            delay(NAV_TRANSITION_DURATION.toLong())
                            ImagePreloadUtil.preloadPlaylistCovers(context, playlists)
                        }
                    }
                }

                LaunchedEffect(personalizedData) {
                    personalizedData?.result?.let { playlists ->
                        if (playlists.isNotEmpty()) {
                            delay(NAV_TRANSITION_DURATION.toLong())
                            ImagePreloadUtil.preloadPlaylistCovers(context, playlists)
                        }
                    }
                }

                val playlistOverlayShape = remember { RoundedCornerShape(24.dp) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        val playlistTarget = recommendData?.recommend ?: personalizedData?.result
                        val fallbackDominant = MaterialTheme.colorScheme.surfaceContainer
                        val fallbackAccent = MaterialTheme.colorScheme.primary

                        LaunchedEffect(playlistTarget, fallbackDominant, fallbackAccent) {
                            val playlists = playlistTarget ?: return@LaunchedEffect
                            delay(NAV_TRANSITION_DURATION.toLong())
                            PaletteExtractor.preloadBatch(
                                context = context,
                                items = playlists.take(10).map { it.cover to it.id.toString() },
                                fallbackDominant = fallbackDominant,
                                fallbackAccent = fallbackAccent
                            )
                        }

                        val isPlaylistsFailure =
                            recommendPlaylistState?.isFailure == true && personalizedPlaylistState?.isFailure == true
                        val isPlaylistsLoading = playlistTarget == null && !isPlaylistsFailure

                        SkeletonBlurInBox(
                            isLoading = isPlaylistsLoading,
                            modifier = Modifier.fillMaxWidth(),
                            skeleton = { PlaylistsRowSkeleton() }
                        ) {
                            val playlists = playlistTarget
                            if (playlists != null) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(playlists, key = { it.id }) { playlist ->
                                        Column(
                                            modifier = Modifier
                                                .width(160.dp)
                                                .clip(JetMeloShapes.medium)
                                                .clickable(role = Role.Button) {
                                                    coroutineScope.launch {
                                                        PaletteExtractor.preload(
                                                            context = context,
                                                            artworkUri = playlist.cover,
                                                            songId = playlist.id.toString(),
                                                            fallbackDominant = fallbackDominant,
                                                            fallbackAccent = fallbackAccent
                                                        )
                                                    }
                                                    navController.navigate(
                                                        PlaylistNav(
                                                            playlistId = playlist.id,
                                                            limit = playlist.trackCount.takeIf { it > 0 } ?: 999,
                                                            coverImgUrl = playlist.cover,
                                                            title = playlist.name,
                                                            enableSharedTransition = true
                                                        )
                                                    )
                                                }
                                        ) {
                                            val context = LocalContext.current
                                            val coverKey = remember(playlist.id) { "cover_${playlist.id}" }
                                            val imageRequest = remember(context, playlist.cover, coverKey) {
                                                ImageRequest.Builder(context)
                                                    .data(playlist.cover.takeIf { it.isNotEmpty() })
                                                    .size(ImagePreloadUtil.CoverRequestSizePx)
                                                    .crossfade(false)
                                                    .memoryCacheKey(coverKey)
                                                    .placeholderMemoryCacheKey(coverKey)
                                                    .build()
                                            }
                                            ShimmerAsyncImage(
                                                model = imageRequest,
                                                contentDescription = playlist.name,
                                                shape = JetMeloShapes.large,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(160.dp),
                                                imageModifier = Modifier
                                                    .sharedElement(
                                                        sharedTransitionScope.rememberSharedContentState(
                                                            key = coverKey
                                                        ),
                                                        animatedVisibilityScope = animatedContentScope,
                                                        boundsTransform = JetMeloBoundsTransform,
                                                        placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                                                        clipInOverlayDuringTransition = OverlayClip(playlistOverlayShape)
                                                    )
                                            )

                                            Spacer(Modifier.height(8.dp))

                                            Text(
                                                text = playlist.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            val countText = if (playlist.playCount > 0) {
                                                formatPlayCount(playlist.playCount)
                                            } else if (playlist.trackCount > 0) {
                                                stringResource(R.string.song_size, playlist.trackCount)
                                            } else {
                                                ""
                                            }
                                            Text(
                                                modifier = Modifier.padding(bottom = 8.dp),
                                                text = countText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Button(onClick = {
                                        homeScreenViewModel.fetchRecommendPlaylist()
                                        homeScreenViewModel.fetchPersonalizedPlaylist()
                                    }) {
                                        Text(text = "重试")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(
                            title = stringResource(R.string.recommend_songs)
                        )

                        val isDailyLoading = dailyData == null && recommendSongsState?.isFailure != true

                        SkeletonBlurInBox(
                            isLoading = isDailyLoading,
                            modifier = Modifier.fillMaxWidth(),
                            skeleton = { DailySongsGridSkeleton() }
                        ) {
                            val data = dailyData
                            if (data != null) {
                                val songs = data.data.dailySongs
                                LazyHorizontalGrid(
                                    rows = GridCells.Fixed(4),
                                    state = gridState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(ListItemHeight * 4),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    flingBehavior = rememberSnapFlingBehavior(
                                        gridState,
                                        snapPosition = SnapPosition.Start
                                    )
                                ) {
                                    itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                                        SongListItem(
                                            isPlaying = isPlaying,
                                            isActive = currentMediaId == song.id,
                                            showLikedIcon = song.id in songIds,
                                            song = song,
                                            songIndex = index + 1,
                                            modifier = Modifier
                                                .clip(JetMeloShapes.small)
                                                .width(340.dp)
                                                .clickable {
                                                    mediaController?.setPlaylist(songs)
                                                    mediaController?.playMediaAtId(song.id)
                                                },
                                            trailingContent = {
                                                IconButton(onClick = {
                                                    selectSong = song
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
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(ListItemHeight * 2),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Button(onClick = { homeScreenViewModel.fetchRecommendSongs() }) {
                                        Text(text = "重试")
                                    }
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