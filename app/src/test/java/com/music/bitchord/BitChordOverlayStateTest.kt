package com.music.bitchord

import androidx.compose.runtime.saveable.SaverScope
import com.music.bitchord.ui.replay.ReplayStoryPage
import com.music.bitchord.ui.screens.settings.SettingsRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BitChordOverlayStateTest {

    private val allowAllSaverScope = SaverScope { true }

    @Test
    fun `saver preserves navigation and modal state across dark-light recreation`() {
        val original = BitChordOverlayState().apply {
            selectedTab = 2
            showNowPlaying = true
            showSettings = true
            settingsInitialRoute = SettingsRoute.APPEARANCE
            showReplay = true
            replayLandingPage = ReplayStoryPage.ARTISTS
            replayStory = ReplayStoryPage.SONGS
            showReplayShare = true
            replaySharePage = ReplayStoryPage.SUMMARY
            settingsSubScreen = "equalizer"
            showAccountScrobbling = true
            showSources = true
            showListenTogether = true
            showEqualizer = true
            showSleepTimer = true
            showAuraChat = true
            showAuraRadar = true
            showAuraKaraoke = true
            showAuraDj = true
            showHistory = true
            showDiscord = true
            showSpotify = true
            activeJamInviteCode = "JAM-42"
            activeJamInviteServer = "https://auramusic-kjov.onrender.com"
        }

        val saved = with(BitChordOverlayState.Saver) { allowAllSaverScope.save(original) }!!
        val restored = BitChordOverlayState.Saver.restore(saved)!!

        assertEquals(2, restored.selectedTab)
        assertTrue(restored.showNowPlaying)
        assertTrue(restored.showSettings)
        assertEquals(SettingsRoute.APPEARANCE, restored.settingsInitialRoute)
        assertTrue(restored.showReplay)
        assertEquals(ReplayStoryPage.ARTISTS, restored.replayLandingPage)
        assertEquals(ReplayStoryPage.SONGS, restored.replayStory)
        assertTrue(restored.showReplayShare)
        assertEquals(ReplayStoryPage.SUMMARY, restored.replaySharePage)
        assertEquals("equalizer", restored.settingsSubScreen)
        assertTrue(restored.showAccountScrobbling)
        assertTrue(restored.showSources)
        assertTrue(restored.showListenTogether)
        assertTrue(restored.showEqualizer)
        assertTrue(restored.showSleepTimer)
        assertTrue(restored.showAuraChat)
        assertTrue(restored.showAuraRadar)
        assertTrue(restored.showAuraKaraoke)
        assertTrue(restored.showAuraDj)
        assertTrue(restored.showHistory)
        assertTrue(restored.showDiscord)
        assertTrue(restored.showSpotify)
        assertEquals("JAM-42", restored.activeJamInviteCode)
        assertEquals("https://auramusic-kjov.onrender.com", restored.activeJamInviteServer)
    }

    @Test
    fun `saver falls back safely on unknown enum ids or truncated bundles`() {
        val corrupted = listOf<Any?>(3, false, true, "unknown_route", false, "BAD_PAGE", "ALSO_BAD")
        val restored = BitChordOverlayState.Saver.restore(corrupted)!!

        assertEquals(3, restored.selectedTab)
        assertFalse(restored.showNowPlaying)
        assertTrue(restored.showSettings)
        assertEquals(SettingsRoute.HUB, restored.settingsInitialRoute)
        assertEquals(ReplayStoryPage.INTRO, restored.replayLandingPage)
        assertNull(restored.replayStory)
        assertNull(restored.settingsSubScreen)
        assertNull(restored.activeJamInviteCode)
    }
}
