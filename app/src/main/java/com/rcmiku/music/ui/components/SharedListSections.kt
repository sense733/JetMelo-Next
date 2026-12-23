package com.rcmiku.music.ui.components

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rcmiku.music.R
import com.rcmiku.music.ui.design.PaletteExtractor
import com.rcmiku.music.ui.design.ShimmerAsyncImage
import com.rcmiku.music.ui.navigation.JetMeloBoundsTransform
import com.rcmiku.music.ui.navigation.PlaylistNav
import com.rcmiku.music.ui.theme.JetMeloShapes
import com.rcmiku.music.utils.ImagePreloadUtil
import kotlinx.coroutines.launch

/**
 * Centered full-screen loading indicator offset below a top app bar.
 */
@Composable
fun FullScreenLoadingState(
    topPadding: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topPadding),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

/**
 * Centered full-screen clickable error prompt that triggers [onRetry].
 */
@Composable
fun FullScreenErrorState(
    topPadding: Dp,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    message: String = stringResource(R.string.operation_failed)
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(top = topPadding)
            .clickable(role = Role.Button, onClick = onRetry),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Centered loading spinner item for use inside scrollable list sections.
 */
@Composable
fun ListLoadingIndicator(
    padding: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(padding),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

/**
 * Centered empty-state message item for use inside scrollable list sections.
 */
@Composable
fun ListEmptyState(
    message: String = stringResource(R.string.no_brief),
    padding: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(padding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Centered retry action button item for use inside scrollable list sections.
 */
@Composable
fun ListRetryButton(
    onRetry: () -> Unit,
    label: String = stringResource(R.string.operation_failed),
    padding: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(padding),
        contentAlignment = Alignment.Center
    ) {
        Button(onClick = onRetry) {
            Text(text = label)
        }
    }
}

/**
 * Appends a [LazyPagingItems] collection to a [LazyListScope] with unified refresh, error,
 * empty, and append-loading states using compound item keys (`"${itemId}_$index"`).
 */
fun <T : Any> LazyListScope.pagedListItems(
    items: LazyPagingItems<T>,
    itemId: (T) -> Any,
    itemContent: @Composable LazyItemScope.(T) -> Unit
) {
    val loadState = items.loadState
    when {
        loadState.refresh is LoadState.Loading && items.itemCount == 0 -> {
            item { ListLoadingIndicator() }
        }
        loadState.refresh is LoadState.Error && items.itemCount == 0 -> {
            item { ListRetryButton(onRetry = { items.retry() }) }
        }
        loadState.refresh is LoadState.NotLoading &&
            loadState.append.endOfPaginationReached &&
            items.itemCount == 0 -> {
            item { ListEmptyState() }
        }
        else -> {
            items(
                count = items.itemCount,
                key = { index -> items.peek(index)?.let { "${itemId(it)}_$index" } ?: index }
            ) { index ->
                items[index]?.let { itemContent(it) }
            }
            if (loadState.append is LoadState.Loading) {
                item { ListLoadingIndicator(padding = 16.dp) }
            }
        }
    }
}

/**
 * Shared playlist cover card with shared-element transition and palette preloading on click.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PlaylistCoverCard(
    playlistId: Long,
    title: String,
    coverUrl: String,
    trackCount: Int,
    subtitle: String,
    navController: NavHostController,
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    imageShape: Shape,
    overlayShape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val fallbackDominant = MaterialTheme.colorScheme.surfaceContainer
    val fallbackAccent = MaterialTheme.colorScheme.primary
    val coverKey = remember(playlistId) { "cover_$playlistId" }
    val imageRequest = remember(context, coverUrl, coverKey) {
        ImageRequest.Builder(context)
            .data(coverUrl.takeIf { it.isNotEmpty() })
            .size(ImagePreloadUtil.CoverRequestSizePx)
            .crossfade(false)
            .memoryCacheKey(coverKey)
            .placeholderMemoryCacheKey(coverKey)
            .build()
    }

    with(sharedTransitionScope) {
        Column(
            modifier = modifier
                .clip(JetMeloShapes.medium)
                .clickable(role = Role.Button) {
                    coroutineScope.launch {
                        PaletteExtractor.preload(
                            context = context,
                            artworkUri = coverUrl,
                            songId = playlistId.toString(),
                            fallbackDominant = fallbackDominant,
                            fallbackAccent = fallbackAccent
                        )
                    }
                    navController.navigate(
                        PlaylistNav(
                            playlistId = playlistId,
                            limit = trackCount.takeIf { it > 0 } ?: 999,
                            coverImgUrl = coverUrl,
                            title = title,
                            enableSharedTransition = true
                        )
                    )
                }
        ) {
            ShimmerAsyncImage(
                model = imageRequest,
                contentDescription = title,
                shape = imageShape,
                contentScale = ContentScale.Crop,
                modifier = imageModifier,
                imageModifier = Modifier.sharedElement(
                    sharedTransitionScope.rememberSharedContentState(key = coverKey),
                    animatedVisibilityScope = animatedContentScope,
                    boundsTransform = JetMeloBoundsTransform,
                    placeholderSize = SharedTransitionScope.PlaceholderSize.ContentSize,
                    clipInOverlayDuringTransition = OverlayClip(overlayShape)
                )
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                modifier = Modifier.padding(bottom = 8.dp),
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
