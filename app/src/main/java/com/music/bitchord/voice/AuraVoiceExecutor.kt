package com.music.bitchord.voice

import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import com.music.bitchord.R
import com.music.bitchord.data.model.ShuffleMode
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.EqualizerMode
import com.music.bitchord.playback.ACTION_START_STATION
import com.music.bitchord.playback.ACTION_TOGGLE_FAVORITE
import com.music.bitchord.playback.EqualizerPreset
import com.music.bitchord.playback.QueueShuffle
import com.music.bitchord.playback.SleepTimerMode
import com.music.bitchord.playback.SleepTimerStatus
import com.music.bitchord.playback.SmartSleepTimer
import com.music.bitchord.playback.toggleShuffle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class VoiceBannerNotice(
    val id: Int,
    val message: String,
)

/**
 * Shared playback, queue, and DSP command helpers reused by both [MainActivityVoiceBridge]
 * and the optional background [AuraWakeService].
 */
internal object AuraVoiceExecutor {

    private val _confirmationBanner = MutableStateFlow<VoiceBannerNotice?>(null)
    val confirmationBanner: StateFlow<VoiceBannerNotice?> = _confirmationBanner.asStateFlow()
    private var nextBannerId = 0

    fun emitConfirmation(message: String) {
        nextBannerId += 1
        _confirmationBanner.value = VoiceBannerNotice(nextBannerId, message)
    }

    fun clearConfirmation(id: Int) {
        if (_confirmationBanner.value?.id == id) {
            _confirmationBanner.value = null
        }
    }

    fun seekRelative(controller: MediaController, deltaMs: Long): String {
        val maxPos = (controller.duration - 1000L).coerceAtLeast(0L)
        val target = (controller.currentPosition + deltaMs).coerceIn(
            0L,
            if (maxPos > 0L) maxPos else Long.MAX_VALUE,
        )
        controller.seekTo(target)
        val sec = abs(deltaMs / 1000L)
        val dir = if (deltaMs >= 0L) "Skipped forward" else "Rewound"
        return "$dir ${sec}s"
    }

    suspend fun applyShuffle(controller: MediaController?, enabled: Boolean?): String {
        if (enabled == null) {
            controller?.toggleShuffle()
            val turningOn = QueueShuffle.mode.value == ShuffleMode.OFF
            return if (turningOn) "Shuffle on" else "Shuffle off"
        }
        val current = QueueShuffle.mode.value
        if (enabled && current == ShuffleMode.OFF) {
            controller?.toggleShuffle()
        } else if (!enabled) {
            when (current) {
                ShuffleMode.STANDARD -> {
                    controller?.toggleShuffle()
                    delay(60L)
                    controller?.toggleShuffle()
                }
                ShuffleMode.SMART -> controller?.toggleShuffle()
                ShuffleMode.OFF -> Unit
            }
        }
        return if (enabled) "Shuffle on" else "Shuffle off"
    }

    fun applyRepeat(controller: MediaController?, target: VoiceCommand.RepeatTarget): String {
        val targetMode = when (target) {
            VoiceCommand.RepeatTarget.OFF -> Player.REPEAT_MODE_OFF
            VoiceCommand.RepeatTarget.ONE -> Player.REPEAT_MODE_ONE
            VoiceCommand.RepeatTarget.ALL -> Player.REPEAT_MODE_ALL
            VoiceCommand.RepeatTarget.CYCLE -> when (controller?.repeatMode ?: Player.REPEAT_MODE_OFF) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
        AppSettings.setRepeatMode(targetMode)
        controller?.repeatMode = targetMode
        return when (targetMode) {
            Player.REPEAT_MODE_ONE -> "Repeat one"
            Player.REPEAT_MODE_ALL -> "Repeat all"
            else -> "Repeat off"
        }
    }

    fun applySpatialAudio(enabled: Boolean?): String {
        val desired = enabled ?: !AppSettings.spatialAudio.value
        AppSettings.setSpatialAudio(desired)
        return if (desired) "Spatial audio on" else "Spatial audio off"
    }

    fun applyEqualizerPreset(preset: EqualizerPreset): String {
        AppSettings.setEqualizerMode(EqualizerMode.MANUAL)
        AppSettings.setEqualizerPreset(preset)
        AppSettings.setEqualizerEnabled(true)
        val pretty = preset.name.lowercase().replace('_', ' ')
            .replaceFirstChar { it.uppercaseChar() }
        return "Equalizer set to $pretty"
    }

    fun applyPlaybackSpeed(speed: Float?): String {
        val desired = (speed ?: 1.0f).coerceIn(0.5f, 2.0f)
        AppSettings.setPlaybackSpeed(desired)
        return "Playback speed ${desired}x"
    }

    fun applyVolume(context: Context, percent: Int?, deltaSteps: Int): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        if (percent != null) {
            val target = ((percent / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
            return "Volume set to $percent%"
        }
        val dir = if (deltaSteps >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        repeat(abs(deltaSteps)) {
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
        }
        return if (deltaSteps >= 0) "Volume up" else "Volume down"
    }

    fun startStationFromController(controller: MediaController) {
        controller.sendCustomCommand(SessionCommand(ACTION_START_STATION, Bundle.EMPTY), Bundle.EMPTY)
    }

    fun toggleFavoriteFromController(controller: MediaController) {
        controller.sendCustomCommand(SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY), Bundle.EMPTY)
    }

    /**
     * Executes any sleep-timer or detection voice command and emits a small visual confirmation pill.
     * Returns the localized confirmation message, or null if [cmd] is not a timer command.
     */
    fun executeSleepTimerCommand(context: Context, cmd: VoiceCommand): String? {
        val message = when (cmd) {
            is VoiceCommand.SetSleepTimer -> {
                SmartSleepTimer.startDuration(cmd.minutes)
                context.getString(R.string.voice_timer_set_duration, formatMinutesFriendly(context, cmd.minutes))
            }
            is VoiceCommand.SetSleepTimerUntilTime -> {
                val (resolvedTime, diffMinutes) = resolveUpcomingClockTime(
                    hour24 = cmd.hour24,
                    minute = cmd.minute,
                    meridiemSpecified = cmd.meridiemSpecified,
                )
                SmartSleepTimer.startDuration(diffMinutes)
                val formatted = resolvedTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
                context.getString(
                    R.string.voice_timer_set_until,
                    formatted,
                    formatMinutesFriendly(context, diffMinutes),
                )
            }
            is VoiceCommand.SetSleepTimerSongs -> {
                SmartSleepTimer.startSongCount(cmd.songCount)
                if (cmd.songCount == 1) {
                    context.getString(R.string.voice_timer_set_song_one)
                } else {
                    context.getString(R.string.voice_timer_set_songs, cmd.songCount)
                }
            }
            is VoiceCommand.AddSleepTimerMinutes -> {
                SmartSleepTimer.addMinutes(cmd.minutes)
                val remainingMs = SmartSleepTimer.remainingMs() ?: 0L
                val remainingMins = ((remainingMs + 30_000L) / 60_000L).toInt()
                if (remainingMins > 0) {
                    context.getString(R.string.voice_timer_added_with_left, cmd.minutes, remainingMins)
                } else {
                    context.getString(R.string.voice_timer_added, cmd.minutes)
                }
            }
            VoiceCommand.SleepAfterCurrentTrack -> {
                SmartSleepTimer.startAfterCurrentSong()
                context.getString(R.string.voice_timer_after_song)
            }
            VoiceCommand.PauseSleepTimer -> {
                if (SmartSleepTimer.pause()) {
                    context.getString(R.string.voice_timer_paused)
                } else {
                    context.getString(R.string.voice_timer_none_to_pause)
                }
            }
            VoiceCommand.ResumeSleepTimer -> {
                if (SmartSleepTimer.resume()) {
                    context.getString(R.string.voice_timer_resumed)
                } else {
                    context.getString(R.string.voice_timer_none_to_resume)
                }
            }
            VoiceCommand.CancelSleepTimer -> {
                SmartSleepTimer.cancel()
                context.getString(R.string.voice_timer_cancelled)
            }
            is VoiceCommand.SetSleepInactivityDetection -> {
                val targetEnabled = cmd.enabled ?: !SmartSleepTimer.inactivityDetectionEnabled.value
                cmd.minutes?.let { SmartSleepTimer.setInactivityThresholdMinutes(it) }
                SmartSleepTimer.setInactivityDetectionEnabled(targetEnabled)
                val threshold = SmartSleepTimer.inactivityThresholdMinutes.value
                if (targetEnabled) {
                    context.getString(R.string.voice_detection_on, threshold)
                } else {
                    context.getString(R.string.voice_detection_off)
                }
            }
            is VoiceCommand.SetSleepFadeOut -> {
                val target = cmd.enabled ?: !SmartSleepTimer.fadeOutEnabled.value
                SmartSleepTimer.fadeOutEnabled.value = target
                context.getString(if (target) R.string.voice_fade_on else R.string.voice_fade_off)
            }
            is VoiceCommand.SetSleepFinishCurrentSong -> {
                val target = cmd.enabled ?: !SmartSleepTimer.finishCurrentSongOnExpiry.value
                SmartSleepTimer.finishCurrentSongOnExpiry.value = target
                context.getString(if (target) R.string.voice_finish_song_on else R.string.voice_finish_song_off)
            }
            VoiceCommand.CheckSleepTimerStatus -> formatSleepTimerStatus(context)
            else -> return null
        }
        emitConfirmation(message)
        return message
    }

    private fun formatSleepTimerStatus(context: Context): String {
        val base = when (SmartSleepTimer.status.value) {
            SleepTimerStatus.OFF -> context.getString(R.string.voice_timer_status_off)
            SleepTimerStatus.PAUSED -> {
                val left = SmartSleepTimer.formatRemaining(SmartSleepTimer.remainingMs() ?: 0L)
                context.getString(R.string.voice_timer_status_paused, left)
            }
            SleepTimerStatus.FINISHING_CURRENT_SONG ->
                context.getString(R.string.voice_timer_status_finishing)
            SleepTimerStatus.RUNNING -> when (SmartSleepTimer.mode.value) {
                is SleepTimerMode.SongCount -> {
                    val left = SmartSleepTimer.remainingSongs.value
                    if (left == 1) {
                        context.getString(R.string.voice_timer_status_songs_one)
                    } else {
                        context.getString(R.string.voice_timer_status_songs, left)
                    }
                }
                else -> {
                    val left = SmartSleepTimer.formatRemaining(SmartSleepTimer.remainingMs() ?: 0L)
                    context.getString(R.string.voice_timer_status_time, left)
                }
            }
        }
        return if (SmartSleepTimer.inactivityDetectionEnabled.value) {
            base + context.getString(
                R.string.voice_timer_status_detection_suffix,
                SmartSleepTimer.inactivityThresholdMinutes.value,
            )
        } else {
            base
        }
    }

    private fun resolveUpcomingClockTime(
        hour24: Int,
        minute: Int,
        meridiemSpecified: Boolean,
    ): Pair<LocalTime, Int> {
        val now = LocalTime.now()
        val nowTotalMin = now.hour * 60 + now.minute
        if (!meridiemSpecified && hour24 in 1..12) {
            val hAm = if (hour24 == 12) 0 else hour24
            val hPm = if (hour24 == 12) 12 else hour24 + 12
            val amDiff = ((hAm * 60 + minute - nowTotalMin) + 1440) % 1440
            val pmDiff = ((hPm * 60 + minute - nowTotalMin) + 1440) % 1440
            val amNorm = if (amDiff == 0) 1440 else amDiff
            val pmNorm = if (pmDiff == 0) 1440 else pmDiff
            val usePm = pmNorm < amNorm
            val chosenHour = if (usePm) hPm else hAm
            val chosenDiff = (if (usePm) pmNorm else amNorm).coerceAtLeast(1)
            return LocalTime.of(chosenHour, minute) to chosenDiff
        }
        val targetMin = hour24 * 60 + minute
        var diff = targetMin - nowTotalMin
        if (diff <= 0) diff += 1440
        return LocalTime.of(hour24, minute) to diff.coerceAtLeast(1)
    }

    private fun formatMinutesFriendly(context: Context, minutes: Int): String {
        val hrs = minutes / 60
        val rem = minutes % 60
        return when {
            hrs > 0 && rem > 0 -> context.getString(R.string.voice_duration_hrs_mins, hrs, rem)
            hrs > 0 -> if (hrs == 1) {
                context.getString(R.string.voice_duration_1_hour)
            } else {
                context.getString(R.string.voice_duration_hours, hrs)
            }
            else -> if (minutes == 1) {
                context.getString(R.string.voice_duration_1_min)
            } else {
                context.getString(R.string.voice_duration_mins, minutes)
            }
        }
    }
}
