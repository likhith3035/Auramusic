package com.music.bitchord.playback

/**
 * Pure state machine coordinating playback pause/auto-resume across cellular
 * and VoIP calls (SIM, WhatsApp, Snapchat, Instagram, Telegram, Meet, Zoom).
 *
 * Solves two Android quirks:
 * 1. [android.media.AudioManager.OnAudioFocusChangeListener] often receives
 *    `AUDIOFOCUS_LOSS_TRANSIENT` / `AUDIOFOCUS_LOSS` milliseconds *before*
 *    `AudioManager.getMode()` switches to `MODE_RINGTONE`, `MODE_IN_CALL`, or
 *    `MODE_IN_COMMUNICATION`.
 * 2. Multi-minute calls can bounce through `MODE_NORMAL` mid-handoff and may
 *    end without delivering `AUDIOFOCUS_GAIN`.
 */
class CallResumeTracker(
    private val focusToCallWindowMs: Long = FOCUS_TO_CALL_WINDOW_MS,
) {
    enum class CallModeAction {
        NONE,
        PAUSE_FOR_CALL,
        SCHEDULE_RESUME,
        CANCEL_RESUME,
    }

    var wasPlayingBeforeCall: Boolean = false
        private set

    private var pendingFocusLossWasPlaying: Boolean = false
    private var pausedByFocusLossAtMs: Long = NO_TIMESTAMP
    private var inCallSession: Boolean = false

    fun onFocusLost(
        wasPlaying: Boolean,
        callActiveNow: Boolean,
        nowMs: Long,
    ) {
        if (callActiveNow) {
            inCallSession = true
            if (wasPlaying) {
                wasPlayingBeforeCall = true
            } else if (isPendingFocusLossFresh(nowMs)) {
                wasPlayingBeforeCall = true
            }
            clearPendingFocusLoss()
        } else if (wasPlaying) {
            pendingFocusLossWasPlaying = true
            pausedByFocusLossAtMs = nowMs
        }
    }

    fun onCallModeChanged(
        callActive: Boolean,
        playerCurrentlyPlaying: Boolean,
        nowMs: Long,
    ): CallModeAction {
        if (callActive) {
            inCallSession = true
            if (playerCurrentlyPlaying || isPendingFocusLossFresh(nowMs)) {
                wasPlayingBeforeCall = true
            }
            clearPendingFocusLoss()
            return if (playerCurrentlyPlaying) {
                CallModeAction.PAUSE_FOR_CALL
            } else {
                CallModeAction.CANCEL_RESUME
            }
        }

        val hadCall = inCallSession
        inCallSession = false
        return if ((hadCall || wasPlayingBeforeCall) && wasPlayingBeforeCall) {
            CallModeAction.SCHEDULE_RESUME
        } else {
            CallModeAction.NONE
        }
    }

    /**
     * Called when Android delivers `AUDIOFOCUS_GAIN`.
     * Returns `true` if playback should resume now.
     */
    fun onFocusGain(callActiveNow: Boolean): Boolean {
        clearPendingFocusLoss()
        if (callActiveNow) return false
        if (!wasPlayingBeforeCall) return false
        wasPlayingBeforeCall = false
        inCallSession = false
        return true
    }

    /**
     * Called after [CALL_END_SETTLE_DELAY_MS] once the audio mode leaves call state.
     * Returns `true` if playback should resume now.
     */
    fun consumeScheduledResume(callActiveNow: Boolean): Boolean {
        if (callActiveNow || !wasPlayingBeforeCall) return false
        wasPlayingBeforeCall = false
        inCallSession = false
        return true
    }

    /** Clears pending auto-resume when the user manually pauses, plays, or destroys the player. */
    fun clear() {
        wasPlayingBeforeCall = false
        inCallSession = false
        clearPendingFocusLoss()
    }

    private fun isPendingFocusLossFresh(nowMs: Long): Boolean {
        if (!pendingFocusLossWasPlaying || pausedByFocusLossAtMs == NO_TIMESTAMP) return false
        val elapsed = nowMs - pausedByFocusLossAtMs
        return elapsed in 0L..focusToCallWindowMs
    }

    private fun clearPendingFocusLoss() {
        pendingFocusLossWasPlaying = false
        pausedByFocusLossAtMs = NO_TIMESTAMP
    }

    companion object {
        const val FOCUS_TO_CALL_WINDOW_MS = 5_000L
        const val CALL_END_SETTLE_DELAY_MS = 600L
        private const val NO_TIMESTAMP = -1L
    }
}
