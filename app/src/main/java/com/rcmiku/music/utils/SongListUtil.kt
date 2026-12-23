package com.rcmiku.music.utils

import android.util.AtomicFile
import androidx.media3.common.MediaItem
import com.rcmiku.music.extensions.toMediaItem
import com.rcmiku.ncmapi.model.CloudSong
import com.rcmiku.ncmapi.model.Radio
import com.rcmiku.ncmapi.model.Song
import com.rcmiku.ncmapi.utils.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

@Serializable
enum class PlaylistItemType {
    SONG,
    CLOUD,
    RADIO
}

@Serializable
data class PlaylistItem(
    val type: PlaylistItemType = PlaylistItemType.SONG,
    val song: Song? = null,
    val cloudSong: CloudSong? = null,
    val uid: Long? = null,
    val radio: Radio? = null
) {
    val mediaId: String?
        get() = when (type) {
            PlaylistItemType.SONG -> song?.id?.toString()
            PlaylistItemType.CLOUD -> cloudSong?.simpleSong?.id?.toString()
            PlaylistItemType.RADIO -> radio?.mainSong?.id?.toString()
        }

    fun toMediaItem(): MediaItem? {
        return when (type) {
            PlaylistItemType.SONG -> song?.toMediaItem()
            PlaylistItemType.CLOUD -> uid?.let { cloudSong?.toMediaItem(it) }
            PlaylistItemType.RADIO -> radio?.toMediaItem()
        }
    }
}

object SongListUtil {

    private const val SONG_LIST = "song_list.json"
    @Volatile
    private var file: File? = null
    private var playlistItems: List<PlaylistItem> = emptyList()
    private var lastPersistedItems: List<PlaylistItem> = emptyList()
    private var isLoaded = false
    private val lock = Any()
    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistChannel = Channel<Pair<File, List<PlaylistItem>>>(Channel.CONFLATED)

    private val strictJson = Json {
        ignoreUnknownKeys = false
        coerceInputValues = false
    }

    init {
        persistScope.launch {
            for ((dir, snapshot) in persistChannel) {
                if (writePlaylistToDisk(dir, snapshot)) {
                    synchronized(lock) {
                        lastPersistedItems = snapshot
                    }
                } else {
                    synchronized(lock) {
                        if (playlistItems === snapshot) {
                            playlistItems = lastPersistedItems
                        }
                    }
                }
            }
        }
    }

    fun init(file: File) = synchronized(lock) {
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            file.mkdir()
        }
        this.file = file
        playlistItems = emptyList()
        lastPersistedItems = emptyList()
        isLoaded = false
    }

    fun saveSong(song: Song) = synchronized(lock) {
        ensureLoadedLocked()
        val updated = playlistItems.toMutableList()
        updated.add(PlaylistItem(type = PlaylistItemType.SONG, song = song))
        enqueueSaveLocked(updated)
    }

    fun saveSong(song: Song, index: Int) = synchronized(lock) {
        ensureLoadedLocked()
        val updated = playlistItems.toMutableList()
        val targetIndex = index.coerceIn(0, updated.size)
        updated.add(targetIndex, PlaylistItem(type = PlaylistItemType.SONG, song = song))
        enqueueSaveLocked(updated)
    }

    fun movePlaylistItem(fromIndex: Int, toIndex: Int) = synchronized(lock) {
        ensureLoadedLocked()
        if (fromIndex !in playlistItems.indices) return
        val updated = playlistItems.toMutableList()
        val item = updated.removeAt(fromIndex)
        val targetIndex = toIndex.coerceIn(0, updated.size)
        updated.add(targetIndex, item)
        enqueueSaveLocked(updated)
    }

    fun removeSong(songId: Long) = synchronized(lock) {
        ensureLoadedLocked()
        val updated = playlistItems.toMutableList()
        updated.removeIf { item ->
            item.song?.id == songId ||
                item.cloudSong?.simpleSong?.id == songId ||
                item.radio?.mainSong?.id == songId
        }
        enqueueSaveLocked(updated)
    }

    fun removePlaylistItem(mediaId: String) = synchronized(lock) {
        ensureLoadedLocked()
        val updated = playlistItems.toMutableList()
        updated.removeIf { it.mediaId == mediaId }
        enqueueSaveLocked(updated)
    }

    fun removePlaylistItemAt(index: Int, expectedMediaId: String) = synchronized(lock) {
        ensureLoadedLocked()
        val updated = playlistItems.toMutableList()
        val match = updated.getOrNull(index)?.toMediaItem()?.mediaId == expectedMediaId
        if (match) {
            updated.removeAt(index)
        } else {
            val fallbackIndex = updated.indexOfFirst { it.mediaId == expectedMediaId }
            if (fallbackIndex != -1) {
                updated.removeAt(fallbackIndex)
            }
        }
        enqueueSaveLocked(updated)
    }

    fun saveSongList(songList: List<Song>) {
        savePlaylist(songList.map { PlaylistItem(type = PlaylistItemType.SONG, song = it) })
    }

    fun savePlaylist(items: List<PlaylistItem>) = synchronized(lock) {
        isLoaded = true
        enqueueSaveLocked(items)
    }

    fun loadSongList(): List<Song>? = synchronized(lock) {
        val items = loadPlaylist() ?: return null
        return items.mapNotNull { it.song }.ifEmpty { null }
    }

    fun loadPlaylist(): List<PlaylistItem>? = synchronized(lock) {
        if (isLoaded) return playlistItems
        val parsed = readPlaylistFromDiskLocked() ?: return null
        playlistItems = parsed
        lastPersistedItems = parsed
        isLoaded = true
        return parsed
    }

    private fun ensureLoadedLocked() {
        if (isLoaded) return
        val parsed = readPlaylistFromDiskLocked()
        if (parsed != null) {
            playlistItems = parsed
            lastPersistedItems = parsed
        }
        isLoaded = true
    }

    private fun enqueueSaveLocked(items: List<PlaylistItem>) {
        val dir = file ?: return
        playlistItems = items
        persistChannel.trySend(dir to items)
    }

    private fun readPlaylistFromDiskLocked(): List<PlaylistItem>? {
        val dir = file ?: return null
        val targetFile = File(dir, SONG_LIST)
        if (!targetFile.exists()) return null
        val atomicFile = AtomicFile(targetFile)
        return runCatching {
            val content = atomicFile.readFully().toString(Charsets.UTF_8)
            runCatching {
                val items = strictJson.decodeFromString<List<PlaylistItem>>(content)
                if (items.isNotEmpty() && items.all { it.song == null && it.cloudSong == null && it.radio == null }) {
                    error("empty-shell playlist items, fallback to v1")
                }
                items
            }.getOrElse {
                json.decodeFromString<List<Song>>(content).map {
                    PlaylistItem(type = PlaylistItemType.SONG, song = it)
                }
            }
        }.getOrElse {
            targetFile.renameTo(targetFile.resolveSibling("song_list.json.bak"))
            emptyList()
        }
    }

    private fun writePlaylistToDisk(dir: File, items: List<PlaylistItem>): Boolean {
        val jsonStr = json.encodeToString<List<PlaylistItem>>(items)
        val atomicFile = AtomicFile(File(dir, SONG_LIST))
        var stream: FileOutputStream? = null
        return try {
            stream = atomicFile.startWrite()
            stream.write(jsonStr.toByteArray(Charsets.UTF_8))
            atomicFile.finishWrite(stream)
            true
        } catch (_: Exception) {
            if (stream != null) {
                atomicFile.failWrite(stream)
            }
            false
        }
    }
}
