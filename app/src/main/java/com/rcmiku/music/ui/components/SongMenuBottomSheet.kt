package com.rcmiku.music.ui.components

import android.widget.Toast
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.rcmiku.music.LocalPlayerController
import com.rcmiku.music.R
import com.rcmiku.music.data.favoriteSongIdsDatastore
import com.rcmiku.music.extensions.addToPlaylist
import com.rcmiku.music.extensions.insertToPlaylist
import com.rcmiku.music.ui.icons.Album
import com.rcmiku.music.ui.icons.Artist
import com.rcmiku.music.ui.icons.Favorite
import com.rcmiku.music.ui.icons.FavoriteFill
import com.rcmiku.music.ui.icons.PlaylistAdd
import com.rcmiku.music.ui.icons.PlaylistInsert
import com.rcmiku.music.ui.icons.SongListAdd
import com.rcmiku.music.ui.navigation.AlbumNav
import com.rcmiku.music.ui.navigation.ArtistNav
import com.rcmiku.music.utils.FavoriteSongIdsUtil
import com.rcmiku.music.utils.makeTimeString
import com.rcmiku.ncmapi.api.account.AccountApi
import com.rcmiku.ncmapi.model.Song
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun SongMenuBottomSheet(
    song: Song?,
    openBottomSheet: Boolean,
    onDismiss: () -> Unit,
    navController: NavHostController,
) {
    var openArtistBottomSheet by rememberSaveable { mutableStateOf(false) }
    var openSongListBottomSheet by rememberSaveable { mutableStateOf(false) }
    val mediaController = LocalPlayerController.current.controller

    SongMenuSheetContainer(
        openBottomSheet = openBottomSheet,
        onDismiss = onDismiss,
    ) {
        item {
            song?.let { SongMenuHeader(song = it) }
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))
        }

        item {
            SongMenuActionRow(
                icon = Artist,
                label = stringResource(R.string.view_artist),
                position = MenuItemPosition.First,
                onClick = {
                    openArtistBottomSheet = true
                    onDismiss()
                }
            )
        }

        item {
            SongMenuActionRow(
                icon = Album,
                label = stringResource(R.string.view_album),
                onClick = {
                    song?.al?.id?.takeIf { it != 0L }?.let { albumId ->
                        navController.navigate(
                            AlbumNav(
                                albumId = albumId,
                                coverImgUrl = song.al.picUrl,
                                title = song.al.name
                            )
                        )
                    }
                    onDismiss()
                }
            )
        }

        item {
            SongMenuActionRow(
                icon = SongListAdd,
                label = stringResource(R.string.add_to_songList),
                onClick = {
                    openSongListBottomSheet = true
                    onDismiss()
                }
            )
        }

        item {
            SongMenuActionRow(
                icon = PlaylistInsert,
                label = stringResource(R.string.insert_to_playlist),
                onClick = {
                    song?.let { mediaController?.insertToPlaylist(song = it) }
                    onDismiss()
                }
            )
        }

        item {
            SongMenuActionRow(
                icon = PlaylistAdd,
                label = stringResource(R.string.add_to_playlist),
                onClick = {
                    song?.let { mediaController?.addToPlaylist(song = it) }
                    onDismiss()
                }
            )
        }

        item {
            LikeMenuRow(song = song)
        }

        item {
            SongShareMenuRow(songId = song?.id)
        }
    }

    song?.let {
        ArtistBottomSheet(
            currentSong = it,
            onClick = { artist ->
                navController.navigate(ArtistNav(artistId = artist.id))
            },
            onDismiss = { openArtistBottomSheet = false },
            openBottomSheet = openArtistBottomSheet,
            onAlbumClick = { album ->
                navController.navigate(
                    AlbumNav(
                        albumId = album.id,
                        coverImgUrl = album.picUrl,
                        title = album.name
                    )
                )
            }
        )
        SongListBottomSheet(
            song = it,
            onDismiss = { openSongListBottomSheet = false },
            openBottomSheet = openSongListBottomSheet
        )
    }
}

@Composable
private fun SongMenuHeader(song: Song) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(64.dp)
            .fillMaxWidth()
    ) {
        AsyncImage(
            model = song.al.picUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(64.dp)
                .clip(MaterialTheme.shapes.small)
        )

        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = song.name,
                maxLines = 1,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.basicMarquee()
            )
            Text(
                text = song.ar.joinToString("/") { it.name },
                maxLines = 1,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.basicMarquee(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = makeTimeString(song.dt),
                maxLines = 1,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.basicMarquee(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LikeMenuRow(
    song: Song?,
    onLikeDone: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val songIds by remember(context) {
        context.favoriteSongIdsDatastore.data.map { it.songIdsList.toSet() }
    }.collectAsStateWithLifecycle(emptySet())
    val isLiked = song?.id?.let { it in songIds } == true

    SongMenuActionRow(
        icon = if (isLiked) FavoriteFill else Favorite,
        label = stringResource(if (isLiked) R.string.unlike else R.string.like),
        onClick = {
            song?.id?.let { songId ->
                scope.launch {
                    val willLike = !isLiked
                    if (willLike) {
                        FavoriteSongIdsUtil.addSongId(context, songId)
                    } else {
                        FavoriteSongIdsUtil.removeSongId(context, songId)
                    }
                    AccountApi.songLike(willLike, songId).onSuccess {
                        onLikeDone()
                    }.onFailure {
                        if (willLike) {
                            FavoriteSongIdsUtil.removeSongId(context, songId)
                        } else {
                            FavoriteSongIdsUtil.addSongId(context, songId)
                        }
                        Toast.makeText(
                            context,
                            context.getString(R.string.operation_failed),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    )
}
