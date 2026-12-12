package com.music.bitchord.voice

import android.content.Context
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.UserPlaylist
import com.music.bitchord.data.spotify.LocalPlaylistStore
import com.music.bitchord.download.Downloads

internal data class ResolvedCollection(
    val title: String,
    val songs: List<Song>,
)

/**
 * Shared smart music catalog resolver for voice UI, Google Assistant MEDIA_PLAY_FROM_SEARCH,
 * and Android Auto / headless PlaybackService search queries.
 */
internal object AuraCatalogResolver {

    suspend fun findBestTrack(query: String): Song? {
        suspend fun queryFilter(filter: SearchFilter): Song? =
            YtMusicRepository.search(query, filter).getOrNull()?.firstNotNullOfOrNull { item ->
                when (item) {
                    is SearchResult.TopTrack -> item.song
                    is SearchResult.Track -> item.song
                    else -> null
                }
            }
        return queryFilter(SearchFilter.SONGS) ?: queryFilter(SearchFilter.ALL)
    }

    suspend fun findAlbumTracks(query: String): ResolvedCollection? {
        val albumBrowse = YtMusicRepository.search(query, SearchFilter.ALBUMS).getOrNull()
            ?.firstNotNullOfOrNull { (it as? SearchResult.Browse)?.item }
            ?: return null
        val songs = YtMusicRepository.browseSongs(albumBrowse.browseId).getOrNull()?.songs.orEmpty()
        if (songs.isEmpty()) return null
        return ResolvedCollection(title = albumBrowse.title, songs = songs)
    }

    suspend fun findArtistSongs(query: String): ResolvedCollection? {
        val artistBrowse = YtMusicRepository.search(query, SearchFilter.ARTISTS).getOrNull()
            ?.firstNotNullOfOrNull { (it as? SearchResult.Browse)?.item }
        if (artistBrowse != null) {
            val songs = YtMusicRepository.browseSongs(artistBrowse.browseId).getOrNull()?.songs.orEmpty()
            if (songs.isNotEmpty()) {
                return ResolvedCollection(title = artistBrowse.title, songs = songs)
            }
        }
        // Fallback: query top songs mentioning artist
        val track = findBestTrack(query) ?: return null
        return ResolvedCollection(title = track.artist.ifBlank { query }, songs = listOf(track))
    }

    suspend fun findPlaylistTracks(
        targetName: String,
        cachedUserPlaylists: List<UserPlaylist> = emptyList(),
    ): ResolvedCollection? {
        val trimmed = targetName.trim()
        val localMatch = LocalPlaylistStore.playlists.value.firstOrNull {
            it.title.equals(trimmed, ignoreCase = true)
        } ?: LocalPlaylistStore.playlists.value.firstOrNull {
            it.title.contains(trimmed, ignoreCase = true)
        }
        if (localMatch != null && localMatch.songs.isNotEmpty()) {
            return ResolvedCollection(title = localMatch.title, songs = localMatch.songs)
        }

        val ytList = cachedUserPlaylists.ifEmpty {
            YtMusicRepository.userPlaylists().getOrNull().orEmpty()
        }
        val ytMatch = ytList.firstOrNull { it.title.equals(trimmed, ignoreCase = true) }
            ?: ytList.firstOrNull { it.title.contains(trimmed, ignoreCase = true) }
        if (ytMatch != null) {
            val tracks = YtMusicRepository.browseSongs(ytMatch.browseId).getOrNull()?.songs.orEmpty()
            if (tracks.isNotEmpty()) {
                return ResolvedCollection(title = ytMatch.title, songs = tracks)
            }
        }

        // Public catalog playlist fallback
        val publicMatch = YtMusicRepository.search(trimmed, SearchFilter.PLAYLISTS).getOrNull()
            ?.firstNotNullOfOrNull { (it as? SearchResult.Browse)?.item }
            ?: return null
        val publicTracks = YtMusicRepository.browseSongs(publicMatch.browseId).getOrNull()?.songs.orEmpty()
        if (publicTracks.isEmpty()) return null
        return ResolvedCollection(title = publicMatch.title, songs = publicTracks)
    }

    suspend fun findMoodOrMixTracks(
        query: String,
        homeShelves: List<HomeShelf> = emptyList(),
    ): ResolvedCollection? {
        val shelves = homeShelves.ifEmpty {
            YtMusicRepository.home().getOrNull()?.shelves.orEmpty()
        }
        val needle = query.trim()
        val matchingCard = shelves.asSequence().flatMap { it.items.asSequence() }.firstOrNull { item ->
            item.title.contains(needle, ignoreCase = true)
        }
        if (matchingCard != null) {
            matchingCard.browseId?.let { bId ->
                val tracks = YtMusicRepository.browseSongs(bId).getOrNull()?.songs.orEmpty()
                if (tracks.isNotEmpty()) {
                    return ResolvedCollection(title = matchingCard.title, songs = tracks)
                }
            }
            matchingCard.videoId?.let { vId ->
                val track = findBestTrack("${matchingCard.title} ${matchingCard.subtitle}")
                if (track != null && track.videoId == vId) {
                    return ResolvedCollection(title = matchingCard.title, songs = listOf(track))
                }
            }
        }

        return findPlaylistTracks(targetName = needle)
            ?: findBestTrack("$needle music")?.let { song ->
                ResolvedCollection(title = "$needle Mix", songs = listOf(song))
            }
    }

    /**
     * Headless resolver used by [PlaybackService] for Android Auto / Assistant search items.
     */
    suspend fun resolveCommandSongs(
        context: Context,
        rawQuery: String,
        cachedLikedSongs: suspend () -> List<Song>,
    ): List<Song> {
        return when (val cmd = AuraVoiceCommandParser.parse(rawQuery, defaultToSearch = false)) {
            is VoiceCommand.PlayLikedSongs -> cachedLikedSongs()
            is VoiceCommand.PlayDownloads -> Downloads.getDownloadedSongs(context)
            is VoiceCommand.PlayPlaylist -> findPlaylistTracks(cmd.name)?.songs.orEmpty()
            is VoiceCommand.PlayAlbum -> findAlbumTracks(cmd.query)?.songs.orEmpty()
            is VoiceCommand.PlayArtist -> findArtistSongs(cmd.query)?.songs.orEmpty()
            is VoiceCommand.PlayMoodOrMix -> findMoodOrMixTracks(cmd.query)?.songs.orEmpty()
            is VoiceCommand.PlayQuery -> {
                YtMusicRepository.search(cmd.query, SearchFilter.SONGS).getOrNull()
                    ?.mapNotNull { if (it is SearchResult.Track) it.song else null }
                    .orEmpty()
            }
            else -> {
                YtMusicRepository.search(rawQuery, SearchFilter.SONGS).getOrNull()
                    ?.mapNotNull { if (it is SearchResult.Track) it.song else null }
                    .orEmpty()
            }
        }
    }
}
