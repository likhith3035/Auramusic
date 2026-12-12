package com.music.bitchord.ui.player

import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionShareHelpersTest {

    @Test
    fun `resolveCollectionShareUrl encodes local playlists and preserves creator on remote ones`() {
        val songs = listOf(
            Song(videoId = "dQw4w9WgXcQ", title = "Song One", artist = "Artist One", thumbnailUrl = null, durationText = "3:30"),
            Song(videoId = "kJQP7kiw5Fk", title = "Song Two", artist = "Artist Two", thumbnailUrl = null, durationText = "4:00"),
        )
        val localTarget = CollectionShareTarget(
            title = "Road Trip",
            creatorName = "Likhith",
            type = BrowseType.PLAYLIST,
            browseId = "local:playlist:123",
            songs = songs,
        )
        val localUrl = resolveCollectionShareUrl(localTarget, "Kami Likhith")
        assertTrue(localUrl.contains("/playlist?d="))

        val remoteTarget = CollectionShareTarget(
            title = "Top Telugu",
            creatorName = null,
            type = BrowseType.PLAYLIST,
            browseId = "VLPLabc123",
            songs = songs,
        )
        val remoteUrl = resolveCollectionShareUrl(remoteTarget, "Kami Likhith")
        assertTrue(remoteUrl.endsWith("/playlist?list=PLabc123&by=Kami%20Likhith"))
    }

    @Test
    fun `formatCollectionDuration and formatCollectionTracklistText format cleanly`() {
        val songs = listOf(
            Song(videoId = "a1", title = "Track A", artist = "Artist A", thumbnailUrl = null, durationText = "45:00"),
            Song(videoId = "b2", title = "Track B", artist = "Artist B", thumbnailUrl = null, durationText = "35:00"),
        )
        assertEquals("1h 20m", formatCollectionDuration(songs))
        assertNull(formatCollectionDuration(listOf(Song(videoId = "c3", title = "X", artist = "Y", thumbnailUrl = null))))

        val formatted = formatCollectionTracklistText(
            target = CollectionShareTarget(
                title = "Focus Flow",
                type = BrowseType.PLAYLIST,
                songs = songs,
            ),
            creatorOverride = "Likhith",
            shareUrl = "https://auramusic-web-psi.vercel.app/playlist?list=PL1",
        )
        assertTrue(formatted.contains("Curated by Likhith · 2 tracks · 1h 20m"))
        assertTrue(formatted.contains("1. Track A — Artist A"))
        assertTrue(formatted.contains("2. Track B — Artist B"))
    }
}
