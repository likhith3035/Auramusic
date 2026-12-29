package com.music.bitchord.voice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.music.bitchord.R
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.model.PlaybackSourceType
import com.music.bitchord.data.model.Song
import com.music.bitchord.download.Downloads
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.playback.PlaybackService
import com.music.bitchord.playback.QueueCoordinator
import com.music.bitchord.playback.QueueSource
import com.music.bitchord.playback.playSongs
import com.music.bitchord.playback.toSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

/**
 * Optional foreground microphone service for Screen-Off Driving / Workout "Hey Aura" hands-free mode.
 *
 * Only runs when explicitly enabled by the user after RECORD_AUDIO is granted and the offline
 * Vosk acoustic model is installed. Executes transport, DSP, playlist, album, artist, and catalog
 * commands headlessly via MediaController even when the screen is off or Maps is on screen.
 */
class AuraWakeService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var modelManager: AuraWakeModelManager
    private lateinit var speaker: AuraVoiceSpeaker
    private lateinit var wakeDetector: AuraWakeWordDetector
    private var offlineCapture: AuraOfflineVoiceRecognizer? = null
    private var controller: MediaController? = null
    private var activeModelDir: File? = null
    private var pausedPlaybackForCapture = false

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        modelManager = AuraWakeModelManager(applicationContext)
        speaker = AuraVoiceSpeaker(applicationContext)
        wakeDetector = AuraWakeWordDetector(
            context = applicationContext,
            onWakeDetected = { handleWakePaused() },
            onOneBreathCommand = { cmdText ->
                scope.launch {
                    executeHeadlessCommand(cmdText, speakConfirm = true)
                    delay(900L)
                    rearmIfRunning()
                }
            },
            onError = { err ->
                Log.w(TAG, "Wake error: $err")
                _isRunning.value = false
                stopSelf()
            },
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopServiceGracefully(clearPref = true)
                return START_NOT_STICKY
            }
            ACTION_PAUSE_MIC -> {
                pausedByUi.value = true
                wakeDetector.stop()
                offlineCapture?.cancel()
                offlineCapture = null
                return START_STICKY
            }
            ACTION_RESUME_MIC -> {
                pausedByUi.value = false
                rearmIfRunning()
                return START_STICKY
            }
        }

        val hasPerm = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm || !modelManager.isModelInstalled()) {
            stopSelf()
            return START_NOT_STICKY
        }

        val modelDir = File(filesDir, "aura_vosk_model/en-us")
        activeModelDir = modelDir
        promoteForeground("Listening hands-free for \"Hey Aura\"")
        _isRunning.value = true
        pausedByUi.value = false
        rearmIfRunning()
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        pausedByUi.value = false
        offlineCapture?.cancel()
        offlineCapture = null
        wakeDetector.release()
        speaker.release()
        controller?.release()
        controller = null
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun handleWakePaused() {
        val modelDir = activeModelDir ?: return
        scope.launch {
            val c = ensureController()
            if (c?.playWhenReady == true) {
                pausedPlaybackForCapture = true
                c.pause()
            } else {
                pausedPlaybackForCapture = false
            }
            promoteForeground("Listening for command...")

            val capture = AuraOfflineVoiceRecognizer(
                onPartialResult = { _, _ -> },
                onResult = { transcript ->
                    offlineCapture = null
                    scope.launch {
                        executeHeadlessCommand(transcript, speakConfirm = true)
                        promoteForeground("Listening hands-free for \"Hey Aura\"")
                        delay(800L)
                        rearmIfRunning()
                    }
                },
                onError = {
                    offlineCapture = null
                    if (pausedPlaybackForCapture) {
                        pausedPlaybackForCapture = false
                        controller?.play()
                    }
                    promoteForeground("Listening hands-free for \"Hey Aura\"")
                    rearmIfRunning()
                },
            )
            offlineCapture = capture
            capture.start(modelDir)
        }
    }

    private fun rearmIfRunning() {
        val dir = activeModelDir ?: return
        if (_isRunning.value && !pausedByUi.value && offlineCapture == null && !wakeDetector.isActive) {
            wakeDetector.start(dir)
        }
    }

    private suspend fun ensureController(): MediaController? {
        controller?.takeIf { it.isConnected }?.let { return it }
        return runCatching {
            val token = SessionToken(applicationContext, ComponentName(applicationContext, PlaybackService::class.java))
            withTimeoutOrNull(2500L) {
                MediaController.Builder(applicationContext, token).buildAsync().await()
            }?.also { controller = it }
        }.getOrNull()
    }

    private suspend fun executeHeadlessCommand(raw: String, speakConfirm: Boolean) {
        val cmd = AuraVoiceCommandParser.parse(raw, defaultToSearch = false)
        if (cmd == null) {
            if (pausedPlaybackForCapture) {
                pausedPlaybackForCapture = false
                controller?.play()
            }
            if (speakConfirm) speaker.speak("Didn't catch that")
            return
        }

        val speakReplies = getSharedPreferences("aura_voice_prefs", Context.MODE_PRIVATE)
            .getBoolean("speak_replies", true)

        fun confirm(msg: String, resume: Boolean = true, speak: Boolean = true) {
            if (resume && pausedPlaybackForCapture) {
                pausedPlaybackForCapture = false
                controller?.play()
            } else if (!resume) {
                pausedPlaybackForCapture = false
            }
            if (speakConfirm && speak && speakReplies && msg.isNotBlank()) {
                speaker.speak(msg)
            }
        }

        suspend fun playHeadlessCollection(songs: List<Song>, label: String, shuffle: Boolean) {
            if (songs.isEmpty()) {
                confirm("No songs found in $label")
                return
            }
            val ordered = if (shuffle) songs.shuffled() else songs
            val c = ensureController() ?: return
            pausedPlaybackForCapture = false
            c.playSongs(ordered, 0, initialPositionMs = 0L)
            confirm(if (shuffle) "Shuffling $label" else "Playing $label", resume = false, speak = false)
        }

        val c = ensureController()
        when (cmd) {
            VoiceCommand.Pause -> {
                pausedPlaybackForCapture = false
                c?.pause()
                confirm("Paused", resume = false)
            }
            VoiceCommand.Resume -> {
                if (c != null && c.mediaItemCount > 0) {
                    pausedPlaybackForCapture = false
                    c.play()
                    confirm("Resuming", resume = false, speak = false)
                } else {
                    confirm("Queue is empty")
                }
            }
            VoiceCommand.Next -> {
                if (c?.hasNextMediaItem() == true) {
                    pausedPlaybackForCapture = false
                    c.seekToNextMediaItem()
                    c.play()
                    confirm("Skipped", resume = false, speak = false)
                } else {
                    confirm("No next track")
                }
            }
            VoiceCommand.Previous -> {
                if (c != null && (c.hasPreviousMediaItem() || c.currentPosition > 3000L)) {
                    pausedPlaybackForCapture = false
                    c.seekToPrevious()
                    c.play()
                    confirm("Previous", resume = false, speak = false)
                } else {
                    confirm("At start of queue")
                }
            }
            VoiceCommand.Restart -> {
                if (c != null && c.mediaItemCount > 0) {
                    pausedPlaybackForCapture = false
                    c.seekTo(0L)
                    c.play()
                    confirm("Restarted", resume = false, speak = false)
                } else {
                    confirm("Nothing is playing")
                }
            }
            is VoiceCommand.SeekRelative -> {
                if (c != null && c.mediaItemCount > 0) {
                    confirm(AuraVoiceExecutor.seekRelative(c, cmd.deltaMs))
                } else {
                    confirm("Nothing is playing")
                }
            }
            is VoiceCommand.SetShuffle -> confirm(AuraVoiceExecutor.applyShuffle(c, cmd.enabled))
            VoiceCommand.ToggleShuffle -> confirm(AuraVoiceExecutor.applyShuffle(c, null))
            is VoiceCommand.SetRepeat -> confirm(AuraVoiceExecutor.applyRepeat(c, cmd.target))
            is VoiceCommand.SetSleepTimer,
            is VoiceCommand.SetSleepTimerUntilTime,
            is VoiceCommand.SetSleepTimerSongs,
            is VoiceCommand.AddSleepTimerMinutes,
            VoiceCommand.SleepAfterCurrentTrack,
            VoiceCommand.PauseSleepTimer,
            VoiceCommand.ResumeSleepTimer,
            VoiceCommand.CancelSleepTimer,
            is VoiceCommand.SetSleepInactivityDetection,
            is VoiceCommand.SetSleepFadeOut,
            is VoiceCommand.SetSleepFinishCurrentSong,
            VoiceCommand.CheckSleepTimerStatus -> {
                val msg = AuraVoiceExecutor.executeSleepTimerCommand(applicationContext, cmd).orEmpty()
                confirm(msg)
            }
            VoiceCommand.StopListening -> confirm("Listening paused", resume = true, speak = false)
            VoiceCommand.AnnounceUpNext -> confirm(AuraVoiceExecutor.describeUpNext(c))
            VoiceCommand.AnnounceSongDetails -> {
                val meta = c?.currentMediaItem?.mediaMetadata
                val title = meta?.title?.toString().orEmpty()
                val artist = meta?.artist?.toString().orEmpty()
                val album = meta?.albumTitle?.toString().orEmpty()
                if (title.isNotBlank()) {
                    val parts = buildList {
                        add(title)
                        if (artist.isNotBlank()) add("by $artist")
                        if (album.isNotBlank()) add("from $album")
                    }
                    confirm(parts.joinToString(" "))
                } else {
                    confirm("Nothing is playing")
                }
            }
            VoiceCommand.PlayCurrentArtist -> {
                val artistQuery = c?.currentMediaItem?.mediaMetadata?.artist?.toString()
                    ?.split(",", "&")?.firstOrNull()?.trim().orEmpty()
                val match = if (artistQuery.isNotBlank()) AuraCatalogResolver.findArtistSongs(artistQuery) else null
                playHeadlessCollection(match?.songs.orEmpty(), match?.title ?: artistQuery, false)
            }
            VoiceCommand.PlayCurrentAlbum -> {
                val meta = c?.currentMediaItem?.mediaMetadata
                val albumQuery = meta?.albumTitle?.toString()?.takeIf { it.isNotBlank() }
                    ?: listOfNotNull(meta?.title?.toString(), meta?.artist?.toString()).joinToString(" ").trim()
                val match = if (albumQuery.isNotBlank()) AuraCatalogResolver.findAlbumTracks(albumQuery) else null
                playHeadlessCollection(match?.songs.orEmpty(), match?.title ?: albumQuery, false)
            }
            VoiceCommand.RemoveNextFromQueue -> confirm(AuraVoiceExecutor.removeNextFromQueue(c))
            VoiceCommand.RemoveCurrentFromQueue -> confirm(AuraVoiceExecutor.removeCurrentFromQueue(c))
            is VoiceCommand.SaveQueueAsPlaylist -> {
                if (c != null && c.mediaItemCount > 0) {
                    val songs = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toSong() }
                    val saved = com.music.bitchord.data.spotify.LocalPlaylistStore.savePlaylist(
                        title = cmd.name,
                        songs = songs.distinctBy { it.videoId },
                    )
                    confirm("Saved ${saved.songs.size} songs to ${saved.title}")
                } else {
                    confirm("Queue is empty")
                }
            }
            is VoiceCommand.CreatePlaylist -> {
                com.music.bitchord.data.spotify.LocalPlaylistStore.savePlaylist(title = cmd.name, songs = emptyList())
                confirm("Created playlist ${cmd.name}")
            }
            VoiceCommand.DeleteCurrentDownload -> {
                val videoId = c?.currentMediaItem?.mediaId
                val title = c?.currentMediaItem?.mediaMetadata?.title?.toString().orEmpty()
                if (!videoId.isNullOrBlank()) {
                    val deleted = Downloads.delete(applicationContext, videoId)
                    confirm(if (deleted) "Deleted download for $title" else "Not downloaded")
                } else {
                    confirm("Nothing is playing")
                }
            }
            is VoiceCommand.SetBassBoost -> confirm(AuraVoiceExecutor.applyBassBoost(cmd.enabled))
            is VoiceCommand.SetPlaybackPresetMode -> confirm(AuraVoiceExecutor.applyPlaybackPresetMode(cmd.mode))
            is VoiceCommand.SetDataQuality -> confirm(AuraVoiceExecutor.applyDataQuality(cmd.quality))
            is VoiceCommand.SetSpatialAudio -> confirm(AuraVoiceExecutor.applySpatialAudio(cmd.enabled))
            is VoiceCommand.SetEqualizerPreset -> confirm(AuraVoiceExecutor.applyEqualizerPreset(cmd.preset))
            is VoiceCommand.SetPlaybackSpeed -> confirm(AuraVoiceExecutor.applyPlaybackSpeed(cmd.speed))
            is VoiceCommand.SeekToPercent -> {
                if (c != null && c.duration > 0L) {
                    val targetMs = (c.duration * (cmd.percent.coerceIn(0, 100) / 100f)).toLong()
                    c.seekTo(targetMs)
                    confirm("Jumped to ${cmd.percent}%")
                } else {
                    confirm("No song playing")
                }
            }
            is VoiceCommand.SeekToTime -> {
                if (c != null && c.mediaItemCount > 0) {
                    val maxMs = c.duration.takeIf { it > 0L } ?: cmd.positionMs
                    c.seekTo(cmd.positionMs.coerceIn(0L, maxMs))
                    confirm("Jumped")
                } else {
                    confirm("No song playing")
                }
            }
            VoiceCommand.CheckTimeRemaining -> {
                if (c != null && c.duration > 0L) {
                    val remMs = (c.duration - c.currentPosition).coerceAtLeast(0L)
                    val m = remMs / 60_000L
                    val s = (remMs / 1_000L) % 60L
                    confirm(if (m > 0) "$m minutes $s seconds left" else "$s seconds left")
                } else {
                    confirm("No song playing")
                }
            }
            is VoiceCommand.SetLyricsTranslation -> {
                val desired = cmd.enabled ?: !AppSettings.bilingualLyrics.value
                AppSettings.setBilingualLyrics(desired)
                confirm(if (desired) "Lyrics translation on" else "Lyrics translation off")
            }
            is VoiceCommand.SetAutoplay -> {
                val desired = cmd.enabled ?: !AppSettings.autoplay.value
                AppSettings.setAutoplay(desired)
                confirm(if (desired) "Autoplay on" else "Autoplay off")
            }
            is VoiceCommand.SetNothingOsTheme -> {
                AppSettings.setNothingOsMode(cmd.enabled)
                confirm(if (cmd.enabled) "Nothing OS theme on" else "Default theme on")
            }
            is VoiceCommand.SetThemeAppearance -> {
                val mode = when (cmd.mode) {
                    "LIGHT" -> com.music.bitchord.data.settings.ThemeMode.LIGHT
                    "SYSTEM" -> com.music.bitchord.data.settings.ThemeMode.SYSTEM
                    else -> com.music.bitchord.data.settings.ThemeMode.DARK
                }
                AppSettings.setThemeMode(mode)
                confirm("${mode.label} theme")
            }
            is VoiceCommand.SetCrossfade -> {
                val secs = cmd.seconds.coerceIn(0, 12)
                AppSettings.setCrossfadeSeconds(secs)
                confirm(if (secs == 0) "Crossfade off" else "Crossfade ${secs}s")
            }
            is VoiceCommand.SetLiquidGlass -> {
                AppSettings.setLiquidGlass(cmd.enabled)
                confirm(if (cmd.enabled) "Liquid glass on" else "Liquid glass off")
            }
            is VoiceCommand.SetVideoMode -> {
                AppSettings.setUserPrefersVideoMode(cmd.enabled)
                confirm(if (cmd.enabled) "Video mode on" else "Audio only mode")
            }
            is VoiceCommand.SetHiResAudioOverVideo -> {
                AppSettings.setHiResAudioOverVideo(cmd.enabled)
                confirm(if (cmd.enabled) "Hi-Res studio audio on" else "Standard audio")
            }
            is VoiceCommand.SetPerformanceMode -> {
                AppSettings.setHighPerformanceMode(cmd.enabled)
                AppSettings.setReduceAnimation(cmd.enabled)
                confirm(if (cmd.enabled) "Smooth battery saver on" else "Full visuals restored")
            }
            VoiceCommand.ShareCurrentSong -> confirm("Open AuraMusic to share the current song")
            VoiceCommand.ShowVoiceHelp -> confirm("Try play, skip 30 seconds, crossfade 6 seconds, audio only, or quit app")
            is VoiceCommand.AdjustVolume -> confirm(
                AuraVoiceExecutor.applyVolume(applicationContext, cmd.percent, cmd.deltaSteps, cmd.deltaPercent, cmd.unmute, controller = c),
            )
            VoiceCommand.QuitApp -> confirm(AuraVoiceExecutor.quitApp(applicationContext, c))
            is VoiceCommand.LikeCurrentSong -> {
                if (c != null && c.mediaItemCount > 0) {
                    AuraVoiceExecutor.toggleFavoriteFromController(c)
                    confirm(if (cmd.like) "Liked current song" else "Toggled favorite")
                } else {
                    confirm("Nothing is playing")
                }
            }
            VoiceCommand.StartRadio -> {
                if (c != null && c.mediaItemCount > 0) {
                    pausedPlaybackForCapture = false
                    AuraVoiceExecutor.startStationFromController(c)
                    confirm("Starting radio", resume = false, speak = false)
                } else {
                    confirm("Nothing is playing")
                }
            }
            VoiceCommand.ClearQueue -> {
                if (c != null) {
                    QueueCoordinator.clearUserQueue(c)
                    confirm("Cleared queue")
                } else {
                    confirm("Player is not connected")
                }
            }
            VoiceCommand.AnnounceCurrentSong -> {
                val meta = c?.currentMediaItem?.mediaMetadata
                val title = meta?.title?.toString().orEmpty()
                val artist = meta?.artist?.toString().orEmpty()
                if (title.isNotBlank()) {
                    val by = artist.takeIf { it.isNotBlank() }?.let { " by $it" }.orEmpty()
                    confirm("$title$by")
                } else {
                    confirm("Nothing is playing")
                }
            }
            is VoiceCommand.PlayDownloads -> {
                playHeadlessCollection(Downloads.getDownloadedSongs(applicationContext), "Downloads", cmd.shuffle)
            }
            is VoiceCommand.PlayLikedSongs -> {
                val songs = YtMusicRepository.library().getOrNull()?.likedSongs.orEmpty()
                playHeadlessCollection(songs, "Liked Songs", cmd.shuffle)
            }
            is VoiceCommand.PlayPlaylist -> {
                val match = AuraCatalogResolver.findPlaylistTracks(cmd.name)
                playHeadlessCollection(match?.songs.orEmpty(), match?.title ?: cmd.name, cmd.shuffle)
            }
            is VoiceCommand.PlayAlbum -> {
                val match = AuraCatalogResolver.findAlbumTracks(cmd.query)
                playHeadlessCollection(match?.songs.orEmpty(), match?.title ?: cmd.query, cmd.shuffle)
            }
            is VoiceCommand.PlayArtist -> {
                val match = AuraCatalogResolver.findArtistSongs(cmd.query)
                playHeadlessCollection(match?.songs.orEmpty(), match?.title ?: cmd.query, cmd.shuffle)
            }
            is VoiceCommand.PlayMoodOrMix -> {
                val match = AuraCatalogResolver.findMoodOrMixTracks(cmd.query)
                playHeadlessCollection(match?.songs.orEmpty(), match?.title ?: cmd.query, false)
            }
            is VoiceCommand.PlayQuery -> {
                val track = AuraCatalogResolver.findBestTrack(cmd.query)
                if (track != null && c != null) {
                    val timeline = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toSong() }
                    val oneOff = QueueCoordinator.buildOneOffQueue(
                        currentTimeline = timeline,
                        currentIndex = c.currentMediaItemIndex,
                        tappedSong = track,
                        source = QueueSource("Voice", PlaybackSourceType.SEARCH),
                    )
                    pausedPlaybackForCapture = false
                    c.playSongs(oneOff, 0, initialPositionMs = 0L)
                    confirm("Playing ${track.title}", resume = false, speak = false)
                } else {
                    confirm("Could not find ${cmd.query}")
                }
            }
            else -> {
                // Commands needing UI (e.g. open equalizer / party / add to playlist / search) open app sheet cleanly.
                pausedPlaybackForCapture = false
                startActivity(VoiceLaunchRelay.buildLaunchIntent(applicationContext))
            }
        }
    }

    private fun stopServiceGracefully(clearPref: Boolean) {
        if (clearPref) {
            getSharedPreferences("aura_voice_prefs", Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_DRIVING_WAKE_ENABLED, false)
                .apply()
        }
        _isRunning.value = false
        offlineCapture?.cancel()
        offlineCapture = null
        wakeDetector.stop()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun promoteForeground(statusText: String) {
        val notification = buildNotification(statusText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val askPendingIntent = VoiceLaunchRelay.buildLaunchPendingIntent(applicationContext, 97)
        val stopIntent = Intent(applicationContext, AuraWakeService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            applicationContext,
            98,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_voice_shortcut)
            .setContentTitle("Hey Aura Driving Mode")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(askPendingIntent)
            .addAction(0, "Speak now", askPendingIntent)
            .addAction(0, "Stop", stopPendingIntent)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Hey Aura Hands-Free",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Keeps offline \"Hey Aura\" wake active during driving or with the screen off."
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        private const val TAG = "AuraWakeService"
        private const val CHANNEL_ID = "aura_wake_driving_mode"
        private const val NOTIFICATION_ID = 9412
        const val KEY_DRIVING_WAKE_ENABLED = "hey_aura_driving_mode_enabled"

        const val ACTION_START = "com.music.bitchord.voice.WAKE_START"
        const val ACTION_STOP = "com.music.bitchord.voice.WAKE_STOP"
        const val ACTION_PAUSE_MIC = "com.music.bitchord.voice.WAKE_PAUSE_MIC"
        const val ACTION_RESUME_MIC = "com.music.bitchord.voice.WAKE_RESUME_MIC"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val pausedByUi = MutableStateFlow(false)

        fun start(context: Context) {
            val intent = Intent(context, AuraWakeService::class.java).apply { action = ACTION_START }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, AuraWakeService::class.java).apply { action = ACTION_STOP }
            runCatching { context.startService(intent) }
        }

        fun pauseForUiCapture(context: Context) {
            if (!_isRunning.value) return
            val intent = Intent(context, AuraWakeService::class.java).apply { action = ACTION_PAUSE_MIC }
            runCatching { context.startService(intent) }
        }

        fun resumeAfterUiCapture(context: Context) {
            if (!_isRunning.value) return
            val intent = Intent(context, AuraWakeService::class.java).apply { action = ACTION_RESUME_MIC }
            runCatching { context.startService(intent) }
        }
    }
}
