package com.rcmiku.music.ui.screen

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rcmiku.music.R
import com.rcmiku.music.ui.components.ActiveBoxAlpha
import com.rcmiku.music.ui.components.MediaDetailScaffold
import com.rcmiku.music.ui.components.PlayingIndicatorBox
import com.rcmiku.music.ui.design.PlaylistTrackItemSkeleton
import com.rcmiku.music.ui.design.SkeletonDefaults
import com.rcmiku.music.ui.design.SkeletonShimmerContainer
import com.rcmiku.music.ui.icons.FavoriteFill
import com.rcmiku.music.ui.theme.AdaptiveArtworkShape
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.utils.ImagePreloadUtil
import com.rcmiku.music.utils.formatPlayCount
import com.rcmiku.music.utils.formatTimestamp
import com.rcmiku.music.viewModel.PlaylistScreenViewModel

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PlaylistScreen(
    navController: NavHostController,
    playlistScreenViewModel: PlaylistScreenViewModel = hiltViewModel(),
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    bottomContentPadding: Dp = 0.dp,
    playlistId: Long? = null,
    initialArtworkUri: String? = null,
    initialTitle: String? = null,
    enableSharedTransition: Boolean = false
) {
    val playlistDetailState by playlistScreenViewModel.playlistDetail.collectAsStateWithLifecycle()
    val tracks by playlistScreenViewModel.tracks.collectAsStateWithLifecycle()
    val isLoading by playlistScreenViewModel.isLoading.collectAsStateWithLifecycle()
    val playlistInfoState by playlistScreenViewModel.playlistInfo.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val detail = playlistDetailState

    MediaDetailScaffold(
        navController = navController,
        sharedTransitionScope = sharedTransitionScope,
        animatedContentScope = animatedContentScope,
        contentId = playlistId,
        resolvedContentId = detail?.playlist?.id ?: playlistId,
        hasDetail = detail != null,
        isLoading = isLoading,
        songs = tracks,
        titleText = detail?.playlist?.name ?: initialTitle,
        artworkUri = detail?.playlist?.coverImgUrl ?: initialArtworkUri,
        enableSharedTransition = enableSharedTransition,
        dominantColorLabel = "playlist_dominant_color",
        isSubscribed = playlistInfoState?.subscribed,
        onToggleSubscribe = { isSubscribed -> playlistScreenViewModel.playlistSub(isSub = isSubscribed) },
        actionError = playlistScreenViewModel.actionError,
        onRetry = { playlistScreenViewModel.retry() },
        bottomContentPadding = bottomContentPadding,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        metaSkeleton = { collapseFractionProvider ->
            PlaylistMetaSkeleton(collapseFractionProvider = collapseFractionProvider)
        },
        metaContent = { collapseFractionProvider ->
            if (detail != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = (1f - (collapseFractionProvider() / 0.70f)).coerceIn(0f, 1f)
                            },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                R.string.total_play_count,
                                formatPlayCount(detail.playlist.playCount)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = " • ",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatTimestamp(detail.playlist.trackUpdateTime),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    val description = detail.playlist.description
                    if (!description.isNullOrEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .graphicsLayer {
                                    alpha = (1f - (collapseFractionProvider() / 0.70f)).coerceIn(0f, 1f)
                                }
                        )
                    }
                }
            }
        },
        trackSkeleton = { rowIndex ->
            PlaylistTrackItemSkeleton(rowIndex = rowIndex, shimmerEnabled = false)
        },
        trackItem = { index, song, isActive, isPlaying, isLiked, accentColor, revealModifier, onPlayClick, onMoreClick ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(revealModifier)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .clip(JetMeloShapes.medium)
                    .background(
                        if (isActive)
                            accentColor.copy(alpha = 0.16f)
                        else
                            Color.Transparent
                    )
                    .clickable(onClick = onPlayClick)
                    .padding(start = 8.dp, top = 8.dp, bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.width(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (index + 1).toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isActive)
                                accentColor
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(AdaptiveArtworkShape)
                    ) {
                        val context = LocalContext.current
                        val artworkUrl = song.al.picUrl
                        val imageKey = remember(artworkUrl, song.id) { artworkUrl.ifEmpty { song.id.toString() } }
                        val imageRequest = remember(context, artworkUrl, imageKey) {
                            ImageRequest.Builder(context)
                                .data(artworkUrl)
                                .size(ImagePreloadUtil.ThumbnailRequestSizePx)
                                .memoryCacheKey(imageKey)
                                .diskCacheKey(imageKey)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = imageRequest,
                            contentDescription = song.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        PlayingIndicatorBox(
                            isActive = isActive,
                            playWhenReady = isPlaying,
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxSize()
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
                            text = song.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isActive)
                                accentColor
                            else
                                MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isLiked) {
                                Icon(
                                    imageVector = FavoriteFill,
                                    contentDescription = stringResource(R.string.like),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .size(12.dp)
                                        .padding(end = 4.dp)
                                )
                            }
                            Text(
                                text = song.ar.joinToString("/") { it.name },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive)
                                    accentColor.copy(alpha = 0.8f)
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(onClick = onMoreClick) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.more),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun PlaylistMetaSkeleton(
    collapseFractionProvider: () -> Float
) {
    val baseColor = SkeletonDefaults.translucentBaseColor()
    Column(
        modifier = Modifier.graphicsLayer {
            alpha = (1f - (collapseFractionProvider() / 0.70f)).coerceIn(0f, 1f)
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(6.dp))
        SkeletonShimmerContainer(
            announceLoading = false,
            shineColor = SkeletonDefaults.translucentShineColor()
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(16.dp)
                    .clip(JetMeloShapes.extraSmall)
                    .background(baseColor, shape = JetMeloShapes.extraSmall)
            )
        }
    }
}
