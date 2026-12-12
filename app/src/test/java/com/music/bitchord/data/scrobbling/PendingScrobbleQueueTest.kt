package com.music.bitchord.data.scrobbling

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class PendingScrobbleQueueTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun enqueuePersistsAcrossStoreInstancesAndDeduplicates() = runTest {
        var now = 1_700_000_000_000L
        val file = File(tempFolder.root, "pending_scrobbles.json")
        val storeA = PendingScrobbleStore(file) { now }

        val id = PendingScrobbleStore.dedupId(
            PendingScrobbleService.LASTFM,
            1_700_000_000L,
            "Daft Punk",
            "Instant Crush",
        )
        assertTrue(
            storeA.enqueue(
                PendingScrobbleItem(
                    id = id,
                    service = PendingScrobbleService.LASTFM,
                    artist = "Daft Punk",
                    title = "Instant Crush",
                    album = "Random Access Memories",
                    timestampSec = 1_700_000_000L,
                    durationSeconds = 337,
                ),
            ),
        )
        assertFalse(
            storeA.enqueue(
                PendingScrobbleItem(
                    id = id,
                    service = PendingScrobbleService.LASTFM,
                    artist = "Daft Punk",
                    title = "Instant Crush",
                    timestampSec = 1_700_000_000L,
                ),
            ),
        )

        val storeB = PendingScrobbleStore(file) { now }
        assertEquals(1, storeB.pendingCount(PendingScrobbleService.LASTFM))
        assertEquals("Instant Crush", storeB.snapshot().single().title)
    }

    @Test
    fun flushRespectsBackoffAndForceDueRetries() = runTest {
        var now = 1_700_000_000_000L
        val file = File(tempFolder.root, "pending_scrobbles.json")
        val store = PendingScrobbleStore(file) { now }

        store.enqueue(
            PendingScrobbleItem(
                id = "lfm-1",
                service = PendingScrobbleService.LASTFM,
                artist = "The Weeknd",
                title = "Blinding Lights",
                timestampSec = 1_700_000_000L,
                durationSeconds = 200,
            ),
        )
        store.enqueue(
            PendingScrobbleItem(
                id = "lb-1",
                service = PendingScrobbleService.LISTENBRAINZ,
                songId = "vid123",
                artist = "Tame Impala",
                title = "Let It Happen",
                timestampSec = 1_700_000_100L,
                startMs = 1_700_000_100_000L,
                endMs = 1_700_000_200_000L,
            ),
        )

        // Too early before 30s initial backoff expires
        val early = store.flush(PendingScrobbleService.LASTFM, forceDue = false) { true }
        assertEquals(0, early.succeeded)
        assertEquals(1, store.pendingCount(PendingScrobbleService.LASTFM))

        // Failed retry advances backoff without touching ListenBrainz item
        now += 31_000L
        val failed = store.flush(PendingScrobbleService.LASTFM, forceDue = false) { false }
        assertEquals(0, failed.succeeded)
        assertEquals(1, failed.rescheduled)
        assertEquals(1, store.snapshot(PendingScrobbleService.LASTFM).single().attempts)

        // forceDue retries immediately on recovery and removes succeeded Last.fm item
        val recovered = store.flush(PendingScrobbleService.LASTFM, forceDue = true) { true }
        assertEquals(1, recovered.succeeded)
        assertEquals(0, store.pendingCount(PendingScrobbleService.LASTFM))
        assertEquals(1, store.pendingCount(PendingScrobbleService.LISTENBRAINZ))
    }

    @Test
    fun expiredAndExhaustedScrobblesArePruned() = runTest {
        var now = 1_700_000_000_000L
        val file = File(tempFolder.root, "pending_scrobbles.json")
        val store = PendingScrobbleStore(file) { now }

        store.enqueue(
            PendingScrobbleItem(
                id = "old",
                service = PendingScrobbleService.LASTFM,
                artist = "Artist",
                title = "Old Song",
                timestampSec = 1_700_000_000L,
            ),
        )
        now += PendingScrobbleStore.MAX_AGE_MS + 1_000L
        assertEquals(0, store.pendingCount())
    }
}
