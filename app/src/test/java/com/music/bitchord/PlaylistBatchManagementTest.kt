package com.music.bitchord

import com.music.bitchord.data.model.Song
import com.music.bitchord.data.spotify.LocalPlaylistStore
import com.music.bitchord.ui.PlaylistAddSummary
import com.music.bitchord.ui.findPlaylistDuplicateEntries
import com.music.bitchord.ui.formatPlaylistAddNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistBatchManagementTest {

    @Test
    fun `formatPlaylistAddNotice names exact playlists and skipped duplicates`() {
        assertEquals(
            "Added to Workout",
            formatPlaylistAddNotice(
                PlaylistAddSummary(
                    addedTrackCount = 1,
                    alreadyThereCount = 0,
                    failedCount = 0,
                    addedPlaylistNames = listOf("Workout"),
                ),
                isBatch = false,
            ),
        )
        assertEquals(
            "Already in Workout",
            formatPlaylistAddNotice(
                PlaylistAddSummary(
                    addedTrackCount = 0,
                    alreadyThereCount = 1,
                    failedCount = 0,
                    alreadyTherePlaylistNames = listOf("Workout"),
                ),
                isBatch = false,
            ),
        )
        assertEquals(
            "Added 2 songs to Chill · 3 already in Chill",
            formatPlaylistAddNotice(
                PlaylistAddSummary(
                    addedTrackCount = 2,
                    alreadyThereCount = 3,
                    failedCount = 0,
                    addedPlaylistNames = listOf("Chill"),
                    alreadyTherePlaylistNames = listOf("Chill"),
                ),
                isBatch = true,
            ),
        )
        assertEquals(
            "All 4 songs already in Chill",
            formatPlaylistAddNotice(
                PlaylistAddSummary(
                    addedTrackCount = 0,
                    alreadyThereCount = 4,
                    failedCount = 0,
                    alreadyTherePlaylistNames = listOf("Chill"),
                ),
                isBatch = true,
            ),
        )
        assertNull(
            formatPlaylistAddNotice(
                PlaylistAddSummary(
                    addedTrackCount = 0,
                    alreadyThereCount = 0,
                    failedCount = 1,
                ),
                isBatch = true,
            ),
        )
    }

    @Test
    fun `findPlaylistDuplicateEntries catches duplicate videoIds and metadata while preserving first entry`() {
        val entries = listOf(
            Song(videoId = "v1", title = "Naatu Naatu", artist = "Rahul Sipligunj", thumbnailUrl = null, setVideoId = "s1"),
            Song(videoId = "v2", title = "Kesariya", artist = "Arijit Singh", thumbnailUrl = null, setVideoId = "s2"),
            Song(videoId = "v1", title = "Naatu Naatu", artist = "Rahul Sipligunj", thumbnailUrl = null, setVideoId = "s3"),
            Song(videoId = "v2_alt", title = "  kesariya ", artist = "arijit singh", thumbnailUrl = null, setVideoId = "s4"),
            Song(videoId = "v3", title = "Track No SetId", artist = "Artist", thumbnailUrl = null, setVideoId = null),
            Song(videoId = "v3", title = "Track No SetId", artist = "Artist", thumbnailUrl = null, setVideoId = "s5"),
        )

        val duplicates = findPlaylistDuplicateEntries(entries)
        assertEquals(
            listOf("s3" to "v1", "s4" to "v2_alt"),
            duplicates,
        )
    }

    @Test
    fun `local playlist store supports batch add, batch remove, export and merge import`() {
        val seedA = Song(videoId = "s1", title = "One", artist = "Artist A", thumbnailUrl = null)
        val seedB = Song(videoId = "s2", title = "Two", artist = "Artist B", thumbnailUrl = null)
        val seedC = Song(videoId = "s3", title = "Three", artist = "Artist C", thumbnailUrl = null)

        val created = LocalPlaylistStore.savePlaylist("Batch Mix", listOf(seedA), creatorName = "Likhith")
        try {
            val added = LocalPlaylistStore.addSongs(created.browseId, listOf(seedA, seedB, seedC))
            assertEquals(2, added)

            val loaded = LocalPlaylistStore.getPlaylist(created.browseId)!!
            assertEquals(listOf("s1", "s2", "s3"), loaded.songs.map { it.videoId })

            val exported = LocalPlaylistStore.exportJson()
            assertTrue(exported.contains("Batch Mix"))
            assertTrue(exported.contains("Likhith"))

            val removed = LocalPlaylistStore.removeSongs(created.browseId, setOf("s1", "s3"))
            assertEquals(2, removed)
            assertEquals(listOf("s2"), LocalPlaylistStore.getPlaylist(created.browseId)?.songs?.map { it.videoId })

            // Deleting and re-importing from the exported JSON restores the original playlist cleanly.
            LocalPlaylistStore.deletePlaylist(created.id)
            assertEquals(null, LocalPlaylistStore.getPlaylist(created.browseId))

            val restoredCount = LocalPlaylistStore.importMergeJson(exported)
            assertTrue(restoredCount >= 1)
            val restored = LocalPlaylistStore.getPlaylist(created.browseId)!!
            assertEquals("Batch Mix", restored.title)
            assertEquals(listOf("s1", "s2", "s3"), restored.songs.map { it.videoId })
        } finally {
            LocalPlaylistStore.deletePlaylist(created.id)
        }
    }
}
