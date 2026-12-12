package com.music.bitchord.data.stats

import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.replay.computeMusicDna
import com.music.bitchord.ui.screens.settings.MilestoneStoneTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ListeningStatsStreakAndDnaTest {

    @Test
    fun `streak crosses month boundary and preserves grace window from yesterday`() {
        val buckets = listOf(
            StoredBucket(
                month = "2026-11",
                days = mapOf(
                    28 to 120_000L,
                    29 to 90_000L,
                    30 to 60_000L,
                ),
            ),
            StoredBucket(
                month = "2026-12",
                days = mapOf(
                    1 to 180_000L,
                    2 to 50_000L,
                    5 to 240_000L, // brief earlier run not connected to 2026-11..12-02
                ),
            ),
        )
        // Evaluating on Dec 3 (haven't listened today yet, Dec 2 was active -> streak still intact: 5d? Wait: 28,29,30,1,2 = 5 days!)
        val onDec3 = computeListeningStreak(buckets, LocalDate.of(2026, 12, 3))
        assertEquals(5, onDec3.currentDays)
        assertEquals(5, onDec3.longestDays)
        assertFalse(onDec3.activeToday)

        // Evaluating on Dec 6 when Dec 5 is active and Dec 6 isn't yet:
        val onDec6 = computeListeningStreak(buckets, LocalDate.of(2026, 12, 6))
        assertEquals(1, onDec6.currentDays)
        assertEquals(5, onDec6.longestDays)
        assertTrue(onDec6.recentWeekMask[5]) // Dec 5 = index 5 (offset 1 from Dec 6)
        assertFalse(onDec6.recentWeekMask[6]) // Dec 6 = today
    }

    @Test
    fun `streak ignores negligible noise under 30 seconds`() {
        val buckets = listOf(
            StoredBucket(
                month = "2026-12",
                days = mapOf(
                    5 to 5_000L, // < 30s
                    6 to 90_000L,
                ),
            ),
        )
        val result = computeListeningStreak(buckets, LocalDate.of(2026, 12, 6))
        assertEquals(1, result.currentDays)
        assertTrue(result.activeToday)
        assertEquals(1, result.totalActiveDays)
    }

    @Test
    fun `computeMusicDna assigns midnight audiophile for late night peak`() {
        val hours = MutableList(24) { 0L }.apply { this[1] = 3_600_000L }
        val summary = ReplaySummary(
            period = ReplayPeriod.THIS_MONTH,
            label = "December 2026",
            totalMs = 3_600_000L,
            totalPlays = 10,
            songs = listOf(
                RankedSong(
                    Song(
                        videoId = "v1",
                        title = "Night Drive",
                        artist = "Kavinsky",
                        thumbnailUrl = null,
                        fromAutoplay = false,
                    ),
                    1_800_000L,
                    4,
                ),
            ),
            artists = listOf(
                RankedEntry("Kavinsky", null, null, null, 1_800_000L, 4),
            ),
            albums = emptyList(),
            genres = listOf(RankedEntry("Synthwave", null, null, null, 1_800_000L, 4)),
            hourOfDay = hours,
            busiestDay = "2026-12-06",
            busiestDayMs = 3_600_000L,
            distinctSongs = 8,
            distinctArtists = 4,
            distinctAlbums = 3,
            since = "2026-11",
        )
        val dna = computeMusicDna(summary, ListeningStreakSummary(currentDays = 3, longestDays = 3))
        assertEquals("Midnight Audiophile", dna.archetypeTitle)
        assertEquals("1 AM", dna.peakHourLabel)
        assertEquals(MilestoneStoneTheme.OBSIDIAN_GOLD, dna.theme)
    }
}
