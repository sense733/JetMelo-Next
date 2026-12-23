package com.rcmiku.music.extensions

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.rcmiku.music.constants.currentPlayMediaIdKey
import com.rcmiku.music.playback.PlayerController
import com.rcmiku.music.utils.ImagePreloadUtil
import com.rcmiku.music.utils.PlaylistItem
import com.rcmiku.music.utils.PlaylistItemType
import com.rcmiku.music.utils.SongListUtil
import com.rcmiku.music.utils.dataStore
import com.rcmiku.ncmapi.model.CloudSong
import com.rcmiku.ncmapi.model.Radio
import com.rcmiku.ncmapi.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

internal val Player.currentMediaItems: List<MediaItem>
    get() {
        return List(mediaItemCount, ::getMediaItemAt)
    }

internal val cacheSongs: MutableStateFlow<List<Song>?> = MutableStateFlow(null)

suspend fun Player.init(context: Context) {
    val (playlist, index) = withContext(Dispatchers.IO) {
        val currentPlayMediaId = context.dataStore.data
            .map { it[currentPlayMediaIdKey] }
            .first()
        val playlist = SongListUtil.loadPlaylist()?.mapNotNull { it.toMediaItem() }?.takeIf { it.isNotEmpty() }
        val index = if (playlist != null && currentPlayMediaId != null) {
            playlist.indexOfFirst { it.mediaId == currentPlayMediaId.toString() }
        } else -1
        playlist to index
    }
    withContext(Dispatchers.Main.immediate) {
        if (playlist != null && currentMediaItems.isEmpty()) {
            setMediaItems(playlist)
            ImagePreloadUtil.preloadMediaItems(context, playlist)
            if (index != -1) {
                seekToDefaultPosition(index)
            }
            prepare()
        }
    }
}

fun Player.setPlaylist(songs: List<Song>) {
    val cached = cacheSongs.value
    if (cached != null && cached.size == songs.size && cached.map { it.id } == songs.map { it.id }) return
    cacheSongs.value = songs
    setMediaItems(songs.toMediaItemList())
    SongListUtil.saveSongList(songs)
    PlayerController.context?.let { ctx ->
        ImagePreloadUtil.preloadSongThumbnails(ctx, songs)
    }
}
fun Player.setCloudSongPlaylist(uid: Long, cloudSongs: List<CloudSong>) {
    cacheSongs.value = null
    setMediaItems(cloudSongs.toCloudSongMediaItemList(uid = uid))
    SongListUtil.savePlaylist(cloudSongs.map { PlaylistItem(type = PlaylistItemType.CLOUD, cloudSong = it, uid = uid) })
}

fun Player.setRadioPlaylist(radio: List<Radio>) {
    cacheSongs.value = null
    setMediaItems(radio.toRadioMediaItemList())
    SongListUtil.savePlaylist(radio.map { PlaylistItem(type = PlaylistItemType.RADIO, radio = it) })
}

fun Player.addSong(song: Song) {
    PlayerController.context?.let { ctx -> ImagePreloadUtil.preloadSongThumbnail(ctx, song) }
    val songMediaId = song.id.toString()
    val targetIndex = nextMediaItemIndex
    if (targetIndex != C.INDEX_UNSET) {
        val songIndex = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == songMediaId } ?: -1
        if (songIndex != -1) {
            playMediaAt(songIndex)
        } else {
            val clampedIndex = targetIndex.coerceIn(0, mediaItemCount)
            addMediaItem(clampedIndex, song.toMediaItem())
            playMediaAt(clampedIndex)
            SongListUtil.saveSong(song, clampedIndex)
        }
    } else {
        setMediaItem(song.toMediaItem())
        playMediaAt()
        SongListUtil.saveSongList(listOf(song))
    }
}

fun Player.addToPlaylist(song: Song) {
    PlayerController.context?.let { ctx -> ImagePreloadUtil.preloadSongThumbnail(ctx, song) }
    val songMediaId = song.id.toString()
    if (mediaItemCount > 0) {
        val songIndex = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == songMediaId } ?: -1
        if (songIndex != -1) {
            val targetIndex = (mediaItemCount - 1).coerceAtLeast(0)
            moveMediaItem(songIndex, targetIndex)
            SongListUtil.movePlaylistItem(songIndex, targetIndex)
        } else {
            addMediaItem(song.toMediaItem())
            SongListUtil.saveSong(song)
        }
    } else {
        setMediaItem(song.toMediaItem())
        SongListUtil.saveSongList(listOf(song))
    }
}

fun Player.insertToPlaylist(song: Song) {
    PlayerController.context?.let { ctx -> ImagePreloadUtil.preloadSongThumbnail(ctx, song) }
    val songMediaId = song.id.toString()
    val nextIndex = nextMediaItemIndex
    if (nextIndex != C.INDEX_UNSET) {
        val songIndex = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == songMediaId } ?: -1
        val targetIndex = nextIndex.coerceIn(0, mediaItemCount)
        if (songIndex != -1) {
            val moveTarget = targetIndex.coerceIn(0, (mediaItemCount - 1).coerceAtLeast(0))
            moveMediaItem(songIndex, moveTarget)
            SongListUtil.movePlaylistItem(songIndex, moveTarget)
        } else {
            addMediaItem(targetIndex, song.toMediaItem())
            SongListUtil.saveSong(song, targetIndex)
        }
    } else {
        setMediaItem(song.toMediaItem())
        SongListUtil.saveSongList(listOf(song))
    }
}

fun Player.removeSong(mediaId: String) {
    val songIndex = currentMediaItems.indexOfFirst { it.mediaId == mediaId }
    if (songIndex != -1) {
        removeMediaItem(songIndex)
        SongListUtil.removePlaylistItemAt(songIndex, mediaId)
    }
}

fun Player.playMediaAt(index: Int? = null) {
    if (index != null) {
        if (index !in 0 until mediaItemCount) return
        seekToDefaultPosition(index)
    }
    prepare()
    play()
}

fun Player.playMediaAtId(id: Long? = null) {
    if (id == null) return
    val targetId = id.toString()
    val index = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == targetId } ?: return
    seekToDefaultPosition(index)
    prepare()
    play()
}

fun Player.playMediaAtMediaId(mediaId: String) {
    val index = (0 until mediaItemCount).firstOrNull { getMediaItemAt(it).mediaId == mediaId } ?: return
    seekToDefaultPosition(index)
    prepare()
    play()
}