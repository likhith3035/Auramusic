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

    fun applyBassBoost(enabled: Boolean?): String {
        val currentlyBoosted = AppSettings.equalizerEnabled.value &&
            AppSettings.equalizerPreset.value == EqualizerPreset.BASS_BOOST
        val desired = enabled ?: !currentlyBoosted
        if (desired) {
            AppSettings.setEqualizerMode(EqualizerMode.MANUAL)
            AppSettings.setEqualizerPreset(EqualizerPreset.BASS_BOOST)
            AppSettings.setEqualizerEnabled(true)
            return "Bass boost on"
        } else {
            AppSettings.setEqualizerPreset(EqualizerPreset.FLAT)
            return "Bass boost off"
        }
    }

    fun applyPlaybackPresetMode(mode: String): String = when (mode) {
        "SLOWED_REVERB" -> {
            AppSettings.setPlaybackSpeed(0.84f)
            AppSettings.setEqualizerMode(EqualizerMode.MANUAL)
            AppSettings.setEqualizerPreset(EqualizerPreset.LATE_NIGHT)
            AppSettings.setEqualizerEnabled(true)
            "Slowed and reverb mode"
        }
        "NIGHTCORE" -> {
            AppSettings.setPlaybackSpeed(1.22f)
            AppSettings.setEqualizerMode(EqualizerMode.MANUAL)
            AppSettings.setEqualizerPreset(EqualizerPreset.TREBLE_BOOST)
            AppSettings.setEqualizerEnabled(true)
            "Nightcore mode"
        }
        else -> {
            AppSettings.setPlaybackSpeed(1.0f)
            AppSettings.setEqualizerPreset(EqualizerPreset.FLAT)
            "Normal playback restored"
        }
    }

    fun applyDataQuality(qualityKey: String): String {
        val target = when (qualityKey) {
            "STANDARD" -> com.music.bitchord.data.settings.AudioQuality.LOW
            "LOSSLESS" -> com.music.bitchord.data.settings.AudioQuality.LOSSLESS
            else -> com.music.bitchord.data.settings.AudioQuality.HIGH
        }
        AppSettings.setAudioQualityCellular(target)
        AppSettings.setAudioQualityWifi(target)
        return when (target) {
            com.music.bitchord.data.settings.AudioQuality.LOW -> "Data saver on (Low quality)"
            com.music.bitchord.data.settings.AudioQuality.LOSSLESS -> "Lossless audio quality"
            else -> "High audio quality"
        }
    }

    fun describeUpNext(controller: MediaController?, count: Int = 3): String {
        if (controller == null || controller.mediaItemCount == 0) return "Queue is empty."
        val start = controller.currentMediaItemIndex + 1
        if (start >= controller.mediaItemCount) return "Nothing queued after this song."
        val end = (start + count).coerceAtMost(controller.mediaItemCount)
        val titles = (start until end).mapNotNull { idx ->
            controller.getMediaItemAt(idx).mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
        }
        return if (titles.isEmpty()) "Nothing queued after this song." else "Up next: ${titles.joinToString(", ")}"
    }

    fun removeNextFromQueue(controller: MediaController?): String {
        if (controller == null || controller.mediaItemCount == 0) return "Queue is empty."
        val nextIdx = controller.currentMediaItemIndex + 1
        if (nextIdx >= controller.mediaItemCount) return "No next song in queue."
        val title = controller.getMediaItemAt(nextIdx).mediaMetadata.title?.toString().orEmpty()
        controller.removeMediaItem(nextIdx)
        return if (title.isNotBlank()) "Removed $title from queue" else "Removed next song from queue"
    }

    fun removeCurrentFromQueue(controller: MediaController?): String {
        if (controller == null || controller.mediaItemCount == 0) return "Queue is empty."
        val curIdx = controller.currentMediaItemIndex
        val title = controller.getMediaItemAt(curIdx).mediaMetadata.title?.toString().orEmpty()
        controller.removeMediaItem(curIdx)
        return if (title.isNotBlank()) "Removed $title" else "Removed current song"
    }

    private const val VOL_PREFS = "aura_voice_prefs"
    private const val KEY_LAST_VOLUME_INDEX = "last_nonzero_volume_index"

    fun applyVolume(
        context: Context,
        percent: Int?,
        deltaSteps: Int,
        deltaPercent: Int = 0,
        unmute: Boolean = false,
        controller: MediaController? = null,
    ): String {
        val uiContext = com.music.bitchord.MainActivity.activeActivity() ?: context
        val am = uiContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val prefs = context.getSharedPreferences(VOL_PREFS, Context.MODE_PRIVATE)
        val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val currentVol = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
        val isMutedNow = runCatching { am.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(false) || currentVol == 0

        fun saveNonZero(vol: Int) {
            if (vol > 0) prefs.edit().putInt(KEY_LAST_VOLUME_INDEX, vol).apply()
        }

        fun applyHardwareVolume(targetVol: Int): Pair<Int, Boolean> {
            val clamped = targetVol.coerceIn(0, maxVol)
            val uiFlag = AudioManager.FLAG_SHOW_UI
            if (clamped == 0) {
                if (currentVol > 0) saveNonZero(currentVol)
                // Try the exact slider signature first (flags = 0), then ADJUST_MUTE with UI flag.
                runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0) }
                if (am.getStreamVolume(AudioManager.STREAM_MUSIC) > 0 &&
                    runCatching { !am.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(true)
                ) {
                    runCatching { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, uiFlag) }
                }
                if (am.getStreamVolume(AudioManager.STREAM_MUSIC) > 0 &&
                    runCatching { !am.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(true)
                ) {
                    runCatching { am.adjustVolume(AudioManager.ADJUST_MUTE, uiFlag) }
                }
                val after = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
                val mutedAfter = runCatching { am.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(false) || after == 0
                android.util.Log.i("AuraVoice", "vol MUTE max=$maxVol cur=$currentVol after=$after muted=$mutedAfter fixed=${am.isVolumeFixed}")
                return after to mutedAfter
            }

            saveNonZero(clamped)
            if (runCatching { am.isStreamMute(AudioManager.STREAM_MUSIC) }.getOrDefault(false)) {
                runCatching { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0) }
                runCatching { am.adjustVolume(AudioManager.ADJUST_UNMUTE, 0) }
            }
            // Method 1: exact same signature as AndroidPlayerHost's working slider (flags = 0)
            runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0) }
            var nowVol = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
            var method = "setStreamVolume(0)"

            // Method 2: setStreamVolume with FLAG_SHOW_UI
            if (nowVol != clamped) {
                method = "setStreamVolume(UI)"
                runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, uiFlag) }
                nowVol = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
            }

            // Method 3: adjustStreamVolume loop
            if (nowVol != clamped) {
                method = "adjustStreamVolume"
                var steps = 0
                while (nowVol != clamped && steps++ < maxVol) {
                    val before = nowVol
                    val dir = if (clamped > nowVol) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                    runCatching { am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, uiFlag) }
                    nowVol = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
                    if (nowVol == before) break
                }
            }

            // Method 4: adjustVolume using MainActivity.volumeControlStream = STREAM_MUSIC
            if (nowVol != clamped) {
                method = "adjustVolume"
                var steps = 0
                while (nowVol != clamped && steps++ < maxVol) {
                    val before = nowVol
                    val dir = if (clamped > nowVol) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                    runCatching { am.adjustVolume(dir, uiFlag) }
                    nowVol = am.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
                    if (nowVol == before) break
                }
            }

            android.util.Log.i("AuraVoice", "vol SET method=$method max=$maxVol cur=$currentVol target=$clamped after=$nowVol fixed=${am.isVolumeFixed}")
            return nowVol to (nowVol == clamped)
        }

        val targetVol: Int = when {
            unmute -> prefs.getInt(KEY_LAST_VOLUME_INDEX, (maxVol * 0.5f).roundToInt()).coerceIn(1, maxVol)
            percent != null -> ((percent / 100f) * maxVol).roundToInt().coerceIn(0, maxVol)
            deltaPercent != 0 -> {
                val baseVol = if (isMutedNow && deltaPercent > 0) 0 else currentVol
                val rawDelta = (deltaPercent / 100f) * maxVol
                val stepDelta = when {
                    rawDelta > 0f -> kotlin.math.ceil(rawDelta.toDouble()).toInt().coerceAtLeast(1)
                    rawDelta < 0f -> kotlin.math.floor(rawDelta.toDouble()).toInt().coerceAtMost(-1)
                    else -> 0
                }
                (baseVol + stepDelta).coerceIn(0, maxVol)
            }
            else -> (currentVol + deltaSteps).coerceIn(0, maxVol)
        }

        val (actualVol, applied) = applyHardwareVolume(targetVol)
        if (actualVol > 0) saveNonZero(actualVol)

        if (applied) {
            if (controller != null && controller.volume < 0.99f && targetVol > 0) {
                runCatching { controller.volume = 1.0f }
            }
            val actualPct = ((actualVol * 100f) / maxVol).roundToInt().coerceIn(0, 100)
            return if (targetVol == 0) "Muted" else "Volume $actualPct%"
        }

        val reqPct = ((targetVol * 100f) / maxVol).roundToInt().coerceIn(0, 100)
        // Honest fallback on OriginOS 6 when system volume requires a physical screen touch:
        if (targetVol <= currentVol && controller != null) {
            val gain = if (currentVol > 0) (targetVol.toFloat() / currentVol).coerceIn(0f, 1f) else 0f
            runCatching { controller.volume = gain }
            android.util.Log.w("AuraVoice", "vol HONEST_DOWN controller.volume=$gain (req=$reqPct%, hw=${((currentVol * 100f) / maxVol).roundToInt()}%)")
            return if (targetVol == 0) "App muted" else "App volume $reqPct%"
        }

        // Cannot raise hardware volume past OriginOS lock — be honest and open Android's native volume panel.
        if (controller != null) runCatching { controller.volume = 1.0f }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            runCatching {
                val panelIntent = android.content.Intent(android.provider.Settings.Panel.ACTION_VOLUME).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                uiContext.startActivity(panelIntent)
            }
        }
        android.util.Log.w("AuraVoice", "vol PANEL_FALLBACK hw=$currentVol/$maxVol req=$targetVol/$maxVol")
        return "Swipe slider for $reqPct%"
    }

    fun quitApp(context: Context, controller: MediaController?): String {
        runCatching { controller?.pause() }
        runCatching {
            val svcIntent = android.content.Intent(context, com.music.bitchord.playback.PlaybackService::class.java)
            context.stopService(svcIntent)
        }
        if (context is android.app.Activity) {
            context.runOnUiThread { runCatching { context.finishAndRemoveTask() } }
        } else {
            com.music.bitchord.MainActivity.finishApp()
        }
        return "Closing AuraMusic"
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
