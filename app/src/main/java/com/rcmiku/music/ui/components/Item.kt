package com.rcmiku.music.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.kyant.capsule.ContinuousRoundedRectangle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaMetadata
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.rcmiku.music.R
import com.rcmiku.music.constants.GridThumbnailHeight
import com.rcmiku.music.constants.ListItemHeight
import com.rcmiku.music.constants.ListThumbnailSize
import com.rcmiku.music.constants.ThumbnailCornerRadius
import com.rcmiku.music.ui.design.ShimmerAsyncImage
import com.rcmiku.music.ui.icons.FavoriteFill
import com.rcmiku.music.ui.icons.Payment
import com.rcmiku.music.ui.icons.Vip
import com.rcmiku.music.utils.ImagePreloadUtil
import com.rcmiku.music.utils.formatPlayCount
import com.rcmiku.music.utils.formatTimestamp
import com.rcmiku.ncmapi.model.Album
import com.rcmiku.ncmapi.model.CloudSong
import com.rcmiku.ncmapi.model.Playlist
import com.rcmiku.ncmapi.model.PlaylistV1
import com.rcmiku.ncmapi.model.Radio
import com.rcmiku.ncmapi.model.SearchArtist
import com.rcmiku.ncmapi.model.Song
import com.rcmiku.ncmapi.model.SubAlbum
import com.rcmiku.ncmapi.model.VoiceBaseInfo
import java.util.Locale

const val ActiveBoxAlpha = 0.6f
private val ListItemThumbnailShape = ContinuousRoundedRectangle(ThumbnailCornerRadius)

@Composable
inline fun ListItem(
    modifier: Modifier = Modifier,
    title: String,
    noinline subtitle: (@Composable RowScope.() -> Unit)? = null,
    thumbnailContent: @Composable () -> Unit,
    trailingContent: @Composable RowScope.() -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(ListItemHeight)
            .padding(horizontal = 6.dp),
    ) {
        Box(
            modifier = Modifier.padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            thumbnailContent()
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (subtitle != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    subtitle()
                }
            }
        }

        Spacer(Modifier.width(4.dp))
        trailingContent()
    }
}

@Composable
fun ListItem(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String?,
    badges: (@Composable RowScope.() -> Unit)? = null,
    thumbnailContent: @Composable () -> Unit,
    trailingContent: @Composable RowScope.() -> Unit = {},
) {
    val subtitleContent: (@Composable RowScope.() -> Unit)? =
        if (badges == null && subtitle.isNullOrEmpty()) {
            null
        } else {
            {
                badges?.invoke(this)
                if (!subtitle.isNullOrEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

    ListItem(
        title = title,
        subtitle = subtitleContent,
        thumbnailContent = thumbnailContent,
        trailingContent = trailingContent,
        modifier = modifier
    )
}

@Composable
fun GridItem(
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    subtitle: @Composable (() -> Unit)?,
    badges: (@Composable RowScope.() -> Unit)? = null,
    thumbnailContent: @Composable BoxWithConstraintsScope.() -> Unit,
    thumbnailRatio: Float = 1f,
    fillMaxWidth: Boolean = false,
) {
    Column(
        modifier = if (fillMaxWidth) {
            modifier
                .padding(12.dp)
                .fillMaxWidth()
        } else {
            modifier
                .padding(12.dp)
                .width(GridThumbnailHeight * thumbnailRatio)
        }
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = if (fillMaxWidth) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.height(GridThumbnailHeight)
            }
                .aspectRatio(thumbnailRatio)
        ) {
            thumbnailContent()
        }

        Spacer(modifier = Modifier.height(6.dp))

        title()

        if (badges != null || subtitle != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                badges?.invoke(this)

                subtitle?.invoke()
            }
        }
    }
}

@Composable
fun GridItem(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    thumbnailContent: @Composable (BoxWithConstraintsScope.() -> Unit),
    thumbnailRatio: Float = 1f,
    fillMaxWidth: Boolean = false,
    textAlign: TextAlign = TextAlign.Start,
    maxLine: Int = 1
) = GridItem(
    modifier = modifier,
    title = {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            maxLines = maxLine,
            overflow = TextOverflow.Ellipsis,
            textAlign = textAlign,
            modifier = Modifier.fillMaxWidth()
        )
    },
    subtitle = {
        subtitle?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
            )
        }
    },
    thumbnailContent = thumbnailContent,
    thumbnailRatio = thumbnailRatio,
    fillMaxWidth = fillMaxWidth
)

@Composable
fun ArtistListItem(
    artist: SearchArtist,
    modifier: Modifier = Modifier,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = artist.name,
    thumbnailContent = {
        ListThumbnailImage(
            url = artist.picUrl,
            shape = CircleShape,
            contentDescription = artist.name
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun AlbumListItem(
    album: Album,
    modifier: Modifier = Modifier,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = album.name,
    subtitle = stringResource(
        R.string.album_size,
        album.size
    ) + " " + album.artists.joinToString("/") { it.name },
    thumbnailContent = {
        ListThumbnailImage(
            url = album.picUrl,
            shape = ListItemThumbnailShape,
            contentDescription = album.name
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun AlbumListItem(
    album: SubAlbum,
    modifier: Modifier = Modifier,
    trailingContent: @Composable RowScope.() -> Unit = {},
    thumbnailContent: @Composable () -> Unit
) = ListItem(
    title = album.name,
    subtitle = stringResource(
        R.string.album_size,
        album.size
    ) + " " + album.artists.joinToString("/") { it.name },
    thumbnailContent = thumbnailContent,
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun VoiceListItem(
    voice: VoiceBaseInfo,
    modifier: Modifier = Modifier,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = voice.name,
    subtitle = stringResource(R.string.voice_count, voice.programCount),
    thumbnailContent = {
        ListThumbnailImage(
            url = voice.picUrl,
            shape = ListItemThumbnailShape,
            contentDescription = voice.name
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun PlaylistListItem(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = playlist.name,
    subtitle = formatPlayCount(playlist.playCount).let {
        stringResource(
            R.string.total_play_count,
            it
        )
    },
    thumbnailContent = {
        ListThumbnailImage(
            url = playlist.cover,
            shape = ListItemThumbnailShape,
            contentDescription = playlist.name
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)


@Composable
fun PlaylistV1ListItem(
    playlist: PlaylistV1,
    modifier: Modifier = Modifier,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = playlist.name,
    subtitle = stringResource(
        R.string.track_count,
        playlist.trackCount
    ),
    thumbnailContent = {
        ListThumbnailImage(
            url = playlist.coverImgUrl,
            shape = ListItemThumbnailShape,
            contentDescription = playlist.name
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun PlaylistGridItem(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    thumbnailContent: @Composable (BoxWithConstraintsScope.() -> Unit)
) = GridItem(
    modifier = modifier,
    title = playlist.name,
    thumbnailContent = thumbnailContent,
    fillMaxWidth = true
)

@Composable
fun PlaylistGridItem(
    playlist: Playlist,
    modifier: Modifier = Modifier,
    thumbnailContent: @Composable (BoxWithConstraintsScope.() -> Unit),
    maxLine: Int = 1
) = GridItem(
    modifier = modifier,
    title = playlist.name,
    thumbnailContent = thumbnailContent,
    fillMaxWidth = true,
    textAlign = TextAlign.Center,
    maxLine = maxLine
)


@Composable
fun NewestAlbumItem(
    album: Album,
    modifier: Modifier = Modifier,
    thumbnailContent: @Composable (BoxWithConstraintsScope.() -> Unit)
) = GridItem(
    modifier = modifier,
    title = album.name,
    subtitle = album.artist.name,
    thumbnailContent = thumbnailContent
)

@Composable
fun SongListItem(
    song: Song,
    modifier: Modifier = Modifier,
    albumIndex: Int? = null,
    songIndex: Int? = null,
    showLikedIcon: Boolean = false,
    badges: (@Composable RowScope.() -> Unit)? = if (showLikedIcon) {
        {
            Icon(
                imageVector = FavoriteFill,
                contentDescription = stringResource(R.string.like),
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .size(16.dp)
                    .padding(end = 4.dp)
            )
        }
    } else null,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
) {
    val formattedTitle = remember(songIndex, song.name) {
        if (songIndex != null) String.format(java.util.Locale.getDefault(), "%d. ", songIndex) + song.name else song.name
    }
    val formattedSubtitle = remember(song.id, song.ar) {
        song.ar.joinToString("/") { it.name }
    }
    ListItem(
        title = formattedTitle,
        subtitle = formattedSubtitle,
        badges = badges,
        thumbnailContent = {
            ItemThumbnail(
                thumbnailUrl = song.al.picUrl,
                cacheKey = song.al.picUrl.ifEmpty { song.id.toString() },
                albumIndex = albumIndex,
                isActive = isActive,
                isPlaying = isPlaying,
                shape = ListItemThumbnailShape,
                modifier = Modifier.size(ListThumbnailSize)
            )
        },
        trailingContent = trailingContent,
        modifier = modifier
    )
}


@Composable
fun RadioListItem(
    radio: Radio,
    modifier: Modifier = Modifier,
    albumIndex: Int? = null,
    radioIndex: Int? = null,
    badges: (@Composable RowScope.() -> Unit)? = null,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
) {
    val formattedTitle = remember(radioIndex, radio.mainSong.name) {
        if (radioIndex != null) String.format(java.util.Locale.getDefault(), "%d. ", radioIndex) + radio.mainSong.name else radio.mainSong.name
    }
    val formattedSubtitle = remember(radio.id, radio.createTime, radio.mainSong.artists) {
        formatTimestamp(radio.createTime) + " " + radio.mainSong.artists.joinToString("/") { it.name }
    }
    ListItem(
        title = formattedTitle,
        subtitle = formattedSubtitle,
        badges = badges,
        thumbnailContent = {
            ItemThumbnail(
                thumbnailUrl = radio.coverUrl,
                cacheKey = radio.coverUrl.ifEmpty { radio.id.toString() },
                albumIndex = albumIndex,
                isActive = isActive,
                isPlaying = isPlaying,
                shape = ListItemThumbnailShape,
                modifier = Modifier.size(ListThumbnailSize)
            )
        },
        trailingContent = trailingContent,
        modifier = modifier
    )
}


@Composable
fun CloudSongListItem(
    cloudSong: CloudSong,
    modifier: Modifier = Modifier,
    albumIndex: Int? = null,
    songIndex: Int? = null,
    badges: (@Composable RowScope.() -> Unit)? = null,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = if (songIndex != null) String.format(java.util.Locale.getDefault(), "%d. ", songIndex) + cloudSong.simpleSong.name else cloudSong.simpleSong.name,
    subtitle = cloudSong.artist,
    badges = badges,
    thumbnailContent = {
        ItemThumbnail(
            thumbnailUrl = cloudSong.simpleSong.al.picUrl,
            cacheKey = cloudSong.simpleSong.al.picUrl.ifEmpty { cloudSong.simpleSong.id.toString() },
            albumIndex = albumIndex,
            isActive = isActive,
            isPlaying = isPlaying,
            shape = ListItemThumbnailShape,
            modifier = Modifier.size(ListThumbnailSize)
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)

@Composable
fun MediaItemListItem(
    mediaMetadata: MediaMetadata,
    modifier: Modifier = Modifier,
    albumIndex: Int? = null,
    badges: (@Composable RowScope.() -> Unit)? = null,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
) = ListItem(
    title = mediaMetadata.title?.toString().orEmpty(),
    subtitle = mediaMetadata.artist?.toString().orEmpty(),
    badges = badges,
    thumbnailContent = {
        ItemThumbnail(
            thumbnailUrl = mediaMetadata.artworkUri?.toString(),
            cacheKey = mediaMetadata.artworkUri?.toString().orEmpty(),
            albumIndex = albumIndex,
            isActive = isActive,
            isPlaying = isPlaying,
            shape = ListItemThumbnailShape,
            modifier = Modifier.size(ListThumbnailSize)
        )
    },
    trailingContent = trailingContent,
    modifier = modifier
)


@Composable
fun ItemThumbnail(
    thumbnailUrl: String?,
    cacheKey: String?,
    isActive: Boolean,
    isPlaying: Boolean,
    shape: Shape,
    modifier: Modifier = Modifier,
    albumIndex: Int? = null,
) {
    val hasAlbumIndex = albumIndex != null
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        if (hasAlbumIndex) {
            AnimatedVisibility(
                visible = !isActive,
                enter = fadeIn() + expandIn(expandFrom = Alignment.Center),
                exit = shrinkOut(shrinkTowards = Alignment.Center) + fadeOut()
            ) {
                Text(
                    text = albumIndex.toString(),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        } else {
            val context = LocalContext.current
            val imageRequest = remember(context, thumbnailUrl, cacheKey) {
                ImageRequest.Builder(context)
                    .data(thumbnailUrl)
                    .size(ImagePreloadUtil.ThumbnailRequestSizePx)
                    .crossfade(false)
                    .memoryCacheKey(cacheKey)
                    .diskCacheKey(cacheKey)
                    .build()
            }
            ShimmerAsyncImage(
                model = imageRequest,
                contentDescription = null,
                shape = shape,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        PlayingIndicatorBox(
            isActive = isActive,
            playWhenReady = isPlaying,
            color = if (hasAlbumIndex) MaterialTheme.colorScheme.onBackground else Color.White,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    color = if (hasAlbumIndex) Color.Transparent else Color.Black.copy(alpha = ActiveBoxAlpha),
                    shape = shape
                )
        )
    }
}