package com.rcmiku.music.ui.screen

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.rcmiku.music.R
import com.rcmiku.music.constants.NAV_TRANSITION_DURATION
import com.rcmiku.music.ui.components.FullScreenErrorState
import com.rcmiku.music.ui.components.FullScreenLoadingState
import com.rcmiku.music.ui.components.PlaylistCoverCard
import com.rcmiku.music.ui.design.PaletteExtractor
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.utils.ImagePreloadUtil
import com.rcmiku.music.viewModel.UserPlaylistScreenViewModel
import com.rcmiku.ncmapi.api.account.UserPlaylistType
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun UserPlaylistScreen(
    navController: NavHostController,
    userPlaylistScreenViewModel: UserPlaylistScreenViewModel = hiltViewModel(),
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    bottomContentPadding: Dp = 0.dp
) {
    val type = userPlaylistScreenViewModel.userPlaylistType
    val playlistState by userPlaylistScreenViewModel.playlist.collectAsStateWithLifecycle()
    val isLoading by userPlaylistScreenViewModel.isLoading.collectAsStateWithLifecycle()
    val context = LocalContext.current

    with(sharedTransitionScope) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = when (type) {
                                UserPlaylistType.CREATE -> stringResource(R.string.create_playlist)
                                UserPlaylistType.COLLECT -> stringResource(R.string.collect_playlist)
                                null -> stringResource(R.string.my_playlists)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null
                            )
                        }
                    }
                )
            }
        ) { padding ->
            val playlistResponse = playlistState
            val fallbackDominant = MaterialTheme.colorScheme.surfaceContainer
            val fallbackAccent = MaterialTheme.colorScheme.primary

            LaunchedEffect(playlistResponse, fallbackDominant, fallbackAccent) {
                val playlists = playlistResponse?.data?.playlist ?: return@LaunchedEffect
                val items = playlists.take(15).map { it.cover to it.id.toString() }
                if (items.isNotEmpty()) {
                    delay(NAV_TRANSITION_DURATION.toLong())
                    PaletteExtractor.preloadBatch(
                        context = context,
                        items = items,
                        fallbackDominant = fallbackDominant,
                        fallbackAccent = fallbackAccent
                    )
                }
            }

            LaunchedEffect(playlistResponse) {
                playlistResponse?.data?.playlist?.let { playlists ->
                    if (playlists.isNotEmpty()) {
                        delay(NAV_TRANSITION_DURATION.toLong())
                        ImagePreloadUtil.preloadPlaylistCovers(context, playlists)
                    }
                }
            }

            val cardOverlayShape = remember { RoundedCornerShape(16.dp) }

            when {
                playlistResponse == null && isLoading -> {
                    FullScreenLoadingState(topPadding = padding.calculateTopPadding())
                }
                playlistResponse == null -> {
                    FullScreenErrorState(
                        topPadding = padding.calculateTopPadding(),
                        onRetry = { userPlaylistScreenViewModel.retry() }
                    )
                }
                else -> {
                    LazyVerticalGrid(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = padding.calculateTopPadding()),
                        columns = GridCells.Adaptive(150.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 12.dp,
                            end = 16.dp,
                            bottom = 12.dp + bottomContentPadding
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        itemsIndexed(playlistResponse.data.playlist, key = { index, playlist -> "${playlist.id}_$index" }) { _, playlist ->
                            PlaylistCoverCard(
                                playlistId = playlist.id,
                                title = playlist.name,
                                coverUrl = playlist.cover,
                                trackCount = playlist.trackCount,
                                subtitle = stringResource(R.string.song_size, playlist.trackCount),
                                navController = navController,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedContentScope = animatedContentScope,
                                imageShape = JetMeloShapes.medium,
                                overlayShape = cardOverlayShape,
                                modifier = Modifier.fillMaxWidth(),
                                imageModifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}