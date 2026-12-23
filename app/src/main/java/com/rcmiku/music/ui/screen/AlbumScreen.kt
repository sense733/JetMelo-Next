package com.rcmiku.music.ui.screen

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.rcmiku.music.R
import com.rcmiku.music.ui.components.MediaDetailScaffold
import com.rcmiku.music.ui.components.SongListItem
import com.rcmiku.music.ui.design.AlbumTrackItemSkeleton
import com.rcmiku.music.ui.design.SkeletonDefaults
import com.rcmiku.music.ui.design.SkeletonShimmerContainer
import com.rcmiku.music.ui.navigation.ArtistNav
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.utils.formatTimestamp
import com.rcmiku.music.viewModel.AlbumScreenViewModel

@OptIn(ExperimentalSharedTransitionApi::class)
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
    val albumInfoState by albumScreenViewModel.albumInfo.collectAsStateWithLifecycle()
    val detail = albumDetailState?.getOrNull()

    MediaDetailScaffold(
        navController = navController,
        sharedTransitionScope = sharedTransitionScope,
        animatedContentScope = animatedContentScope,
        contentId = albumId,
        resolvedContentId = detail?.album?.id ?: albumId,
        hasDetail = detail != null,
        isLoading = isLoading,
        songs = detail?.songs.orEmpty(),
        titleText = detail?.album?.name ?: initialTitle,
        artworkUri = detail?.album?.picUrl ?: initialArtworkUri,
        enableSharedTransition = true,
        dominantColorLabel = "album_dominant_color",
        isSubscribed = albumInfoState?.isSub,
        onToggleSubscribe = { isSub -> albumScreenViewModel.albumSub(isSub = isSub) },
        actionError = albumScreenViewModel.actionError,
        onRetry = { albumScreenViewModel.retry() },
        bottomContentPadding = bottomContentPadding,
        metaTopSpacing = 4.dp,
        metaSkeleton = { collapseFractionProvider ->
            AlbumMetaSkeleton(collapseFractionProvider = collapseFractionProvider)
        },
        metaContent = { collapseFractionProvider ->
            if (detail != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer {
                        alpha = (1f - (collapseFractionProvider() / 0.70f)).coerceIn(0f, 1f)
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
        },
        trackSkeleton = { rowIndex ->
            AlbumTrackItemSkeleton(rowIndex = rowIndex, shimmerEnabled = false)
        },
        trackItem = { index, song, isActive, isPlaying, isLiked, _, revealModifier, onPlayClick, onMoreClick ->
            SongListItem(
                song = song,
                isPlaying = isPlaying,
                showLikedIcon = isLiked,
                isActive = isActive,
                albumIndex = index + 1,
                modifier = revealModifier
                    .clip(JetMeloShapes.small)
                    .clickable(onClick = onPlayClick),
                trailingContent = {
                    IconButton(onClick = onMoreClick) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.more)
                        )
                    }
                }
            )
        }
    )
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
