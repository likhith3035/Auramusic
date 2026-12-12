package com.music.bitchord.data.spotify

import android.content.Context
import android.content.SharedPreferences
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

data class LocalPlaylist(
    val id: String,
    val title: String,
    val songs: List<Song>,
    val creatorName: String? = null,
) {
    val browseId: String get() = "local:playlist:$id"
}

object LocalPlaylistStore {
    private const val PREF_NAME = "bitchord_local_playlists"
    private const val KEY_PLAYLISTS = "playlists_json"

    private lateinit var prefs: SharedPreferences
    private val lock = Any()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val writer = CoroutineScope(
        SupervisorJob() + java.util.concurrent.Executors.newSingleThreadExecutor { Thread(it, "LocalPlaylistStore-IO") }.asCoroutineDispatcher(),
    )

    private val _playlists = MutableStateFlow<List<LocalPlaylist>>(emptyList())
    val playlists = _playlists.asStateFlow()

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        writer.launch { load() }
    }

    private fun load() {
        if (!this::prefs.isInitialized) return
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return
        runCatching {
            val list = parsePlaylistsJson(raw)
            synchronized(lock) {
                if (_playlists.value.isEmpty()) {
                    _playlists.value = list
                }
            }
        }
    }

    fun savePlaylist(title: String, songs: List<Song>, creatorName: String? = null): LocalPlaylist {
        val id = "sp_local_" + System.currentTimeMillis()
        val playlist = LocalPlaylist(
            id = id,
            title = title,
            songs = songs,
            creatorName = creatorName?.trim()?.takeIf { it.isNotEmpty() },
        )
        val updated = synchronized(lock) {
            val next = listOf(playlist) + _playlists.value.filterNot { it.id == id }
            _playlists.value = next
            next
        }
        persistAsync(updated)
        return playlist
    }

    fun deletePlaylist(id: String) {
        val updated = synchronized(lock) {
            val next = _playlists.value.filterNot { it.id == id || it.browseId == id || it.id == id.removePrefix("local:playlist:") }
            _playlists.value = next
            next
        }
        persistAsync(updated)
    }

    fun renamePlaylist(id: String, newTitle: String) {
        val cleanId = id.removePrefix("local:playlist:").removePrefix("VL")
        val updated = synchronized(lock) {
            val next = _playlists.value.map {
                if (it.id == cleanId || it.id == id || it.browseId == id) {
                    it.copy(title = newTitle)
                } else it
            }
            _playlists.value = next
            next
        }
        persistAsync(updated)
    }

    fun getPlaylist(id: String): LocalPlaylist? {
        val cleanId = id.removePrefix("local:playlist:").removePrefix("VL")
        return _playlists.value.firstOrNull { it.id == cleanId || it.id == id || it.browseId == id }
    }

    /** Appends [song] to the matching local playlist if not already present. */
    fun addSong(id: String, song: Song): Boolean = addSongs(id, listOf(song)) > 0

    /** Appends [songs] to the matching local playlist, skipping tracks already present. */
    fun addSongs(id: String, songs: List<Song>): Int {
        if (songs.isEmpty()) return 0
        val cleanId = id.removePrefix("local:playlist:").removePrefix("VL")
        var addedCount = 0
        val updated = synchronized(lock) {
            _playlists.value.map { playlist ->
                if (playlist.id == cleanId || playlist.id == id || playlist.browseId == id) {
                    val existing = playlist.songs.mapTo(HashSet()) { it.videoId }
                    val fresh = songs.filter { existing.add(it.videoId) }
                    if (fresh.isEmpty()) {
                        playlist
                    } else {
                        addedCount = fresh.size
                        playlist.copy(songs = playlist.songs + fresh)
                    }
                } else {
                    playlist
                }
            }.also { next ->
                if (addedCount > 0) _playlists.value = next
            }
        }
        if (addedCount > 0) persistAsync(updated)
        return addedCount
    }

    /** Removes tracks with [videoIds] from the matching local playlist. */
    fun removeSongs(id: String, videoIds: Set<String>): Int {
        if (videoIds.isEmpty()) return 0
        val cleanId = id.removePrefix("local:playlist:").removePrefix("VL")
        var removedCount = 0
        val updated = synchronized(lock) {
            _playlists.value.map { playlist ->
                if (playlist.id == cleanId || playlist.id == id || playlist.browseId == id) {
                    val kept = playlist.songs.filterNot { it.videoId in videoIds }
                    val diff = playlist.songs.size - kept.size
                    if (diff <= 0) {
                        playlist
                    } else {
                        removedCount = diff
                        playlist.copy(songs = kept)
                    }
                } else {
                    playlist
                }
            }.also { next ->
                if (removedCount > 0) _playlists.value = next
            }
        }
        if (removedCount > 0) persistAsync(updated)
        return removedCount
    }

    fun exportJson(): String = serializePlaylists(_playlists.value)

    /**
     * Merges backed-up local playlists onto this device (avoiding duplicate IDs).
     * Existing local playlists with the same ID are preserved while missing ones are restored.
     */
    fun importMergeJson(raw: String): Int {
        val parsed = runCatching { parsePlaylistsJson(raw) }.getOrDefault(emptyList())
        if (parsed.isEmpty()) return 0
        var importedCount = 0
        val updated = synchronized(lock) {
            val existingIds = _playlists.value.mapTo(HashSet()) { it.id }
            val newEntries = parsed.filter { it.id !in existingIds }
            if (newEntries.isEmpty()) return@synchronized _playlists.value
            importedCount = newEntries.size
            val next = _playlists.value + newEntries
            _playlists.value = next
            next
        }
        if (importedCount > 0) persistAsync(updated)
        return importedCount
    }

    @Serializable
    private data class SerializedSong(
        val videoId: String = "",
        val title: String = "",
        val artist: String = "",
        val thumbnailUrl: String? = null,
        val durationText: String? = null,
        val artistId: String? = null,
        val albumId: String? = null,
        val albumName: String? = null,
        val isVideo: Boolean = false,
    )

    @Serializable
    private data class SerializedPlaylist(
        val id: String,
        val title: String,
        val creatorName: String? = null,
        val songs: List<SerializedSong> = emptyList(),
    )

    private fun parsePlaylistsJson(raw: String): List<LocalPlaylist> {
        val decoded = json.decodeFromString(ListSerializer(SerializedPlaylist.serializer()), raw)
        return decoded.map { p ->
            LocalPlaylist(
                id = p.id,
                title = p.title,
                creatorName = p.creatorName?.takeIf { it.isNotBlank() && it != "null" },
                songs = p.songs.map { s ->
                    Song(
                        videoId = s.videoId,
                        title = s.title,
                        artist = s.artist,
                        thumbnailUrl = s.thumbnailUrl?.takeIf { it.isNotBlank() && it != "null" },
                        durationText = s.durationText?.takeIf { it.isNotBlank() && it != "null" },
                        artistId = s.artistId?.takeIf { it.isNotBlank() && it != "null" },
                        albumId = s.albumId?.takeIf { it.isNotBlank() && it != "null" },
                        albumName = s.albumName?.takeIf { it.isNotBlank() && it != "null" },
                        isVideo = s.isVideo,
                    )
                },
            )
        }
    }

    private fun serializePlaylists(list: List<LocalPlaylist>): String {
        val payload = list.map { p ->
            SerializedPlaylist(
                id = p.id,
                title = p.title,
                creatorName = p.creatorName,
                songs = p.songs.map { s ->
                    SerializedSong(
                        videoId = s.videoId,
                        title = s.title,
                        artist = s.artist,
                        thumbnailUrl = s.thumbnailUrl,
                        durationText = s.durationText,
                        artistId = s.artistId,
                        albumId = s.albumId,
                        albumName = s.albumName,
                        isVideo = s.isVideo,
                    )
                },
            )
        }
        return json.encodeToString(ListSerializer(SerializedPlaylist.serializer()), payload)
    }

    private fun persistAsync(list: List<LocalPlaylist>) {
        if (!this::prefs.isInitialized) return
        writer.launch { persist(list) }
    }

    private fun persist(list: List<LocalPlaylist>) {
        if (!this::prefs.isInitialized) return
        runCatching {
            prefs.edit().putString(KEY_PLAYLISTS, serializePlaylists(list)).apply()
        }
    }
}
