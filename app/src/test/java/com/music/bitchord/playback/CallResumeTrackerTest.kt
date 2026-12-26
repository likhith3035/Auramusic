package com.music.bitchord.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallResumeTrackerTest {

    @Test
    fun `focus loss before call mode promotes and resumes after call ends`() {
        val tracker = CallResumeTracker()

        // Android sends AUDIOFOCUS_LOSS_TRANSIENT 200ms BEFORE switching audio mode
        tracker.onFocusLost(wasPlaying = true, callActiveNow = false, nowMs = 1_000L)
        val enterCall = tracker.onCallModeChanged(callActive = true, playerCurrentlyPlaying = false, nowMs = 1_200L)
        assertEquals(CallResumeTracker.CallModeAction.CANCEL_RESUME, enterCall)
        assertTrue(tracker.wasPlayingBeforeCall)

        // Call ends after 4 minutes without AUDIOFOCUS_GAIN
        val exitCall = tracker.onCallModeChanged(callActive = false, playerCurrentlyPlaying = false, nowMs = 241_200L)
        assertEquals(CallResumeTracker.CallModeAction.SCHEDULE_RESUME, exitCall)
        assertTrue(tracker.consumeScheduledResume(callActiveNow = false))
        assertFalse(tracker.wasPlayingBeforeCall)
    }

    @Test
    fun `focus loss from YouTube or Reels never resumes without call mode`() {
        val tracker = CallResumeTracker()

        tracker.onFocusLost(wasPlaying = true, callActiveNow = false, nowMs = 1_000L)
        assertFalse(tracker.wasPlayingBeforeCall)
        assertFalse(tracker.onFocusGain(callActiveNow = false))
        assertFalse(tracker.consumeScheduledResume(callActiveNow = false))
    }

    @Test
    fun `stale focus loss older than window does not promote on later call`() {
        val tracker = CallResumeTracker()

        tracker.onFocusLost(wasPlaying = true, callActiveNow = false, nowMs = 1_000L)
        // User opens a call 12 seconds later (outside 5s grace window)
        tracker.onCallModeChanged(callActive = true, playerCurrentlyPlaying = false, nowMs = 13_000L)
        assertFalse(tracker.wasPlayingBeforeCall)
        val exitCall = tracker.onCallModeChanged(callActive = false, playerCurrentlyPlaying = false, nowMs = 60_000L)
        assertEquals(CallResumeTracker.CallModeAction.NONE, exitCall)
    }

    @Test
    fun `mid-call mode bounce cancels premature resume and resumes cleanly once`() {
        val tracker = CallResumeTracker()

        // Incoming ring while playing
        assertEquals(
            CallResumeTracker.CallModeAction.PAUSE_FOR_CALL,
            tracker.onCallModeChanged(callActive = true, playerCurrentlyPlaying = true, nowMs = 1_000L),
        )
        // Brief MODE_NORMAL bounce during answer handoff
        assertEquals(
            CallResumeTracker.CallModeAction.SCHEDULE_RESUME,
            tracker.onCallModeChanged(callActive = false, playerCurrentlyPlaying = false, nowMs = 1_300L),
        )
        // Enters MODE_IN_CALL before 600ms timer fires
        assertEquals(
            CallResumeTracker.CallModeAction.CANCEL_RESUME,
            tracker.onCallModeChanged(callActive = true, playerCurrentlyPlaying = false, nowMs = 1_500L),
        )
        // Stale timer callback while in call must NOT resume
        assertFalse(tracker.consumeScheduledResume(callActiveNow = true))
        assertTrue(tracker.wasPlayingBeforeCall)

        // Call finally completes
        assertEquals(
            CallResumeTracker.CallModeAction.SCHEDULE_RESUME,
            tracker.onCallModeChanged(callActive = false, playerCurrentlyPlaying = false, nowMs = 300_000L),
        )
        assertTrue(tracker.consumeScheduledResume(callActiveNow = false))
    }

    @Test
    fun `AUDIOFOCUS_GAIN consumes pending resume and prevents double resume`() {
        val tracker = CallResumeTracker()

        tracker.onFocusLost(wasPlaying = true, callActiveNow = true, nowMs = 1_000L)
        assertTrue(tracker.onFocusGain(callActiveNow = false))
        assertFalse(tracker.consumeScheduledResume(callActiveNow = false))
    }

    @Test
    fun `manual pause clears pending auto-resume`() {
        val tracker = CallResumeTracker()

        tracker.onFocusLost(wasPlaying = true, callActiveNow = false, nowMs = 1_000L)
        tracker.onCallModeChanged(callActive = true, playerCurrentlyPlaying = false, nowMs = 1_200L)
        tracker.clear()

        assertEquals(
            CallResumeTracker.CallModeAction.NONE,
            tracker.onCallModeChanged(callActive = false, playerCurrentlyPlaying = false, nowMs = 60_000L),
        )
        assertFalse(tracker.consumeScheduledResume(callActiveNow = false))
    }
}
