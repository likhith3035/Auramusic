package com.music.bitchord.playback

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.music.bitchord.MainActivity
import com.music.bitchord.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Quick Settings tile displaying the active or last-played track and toggling
 * Play/Pause directly from the Android notification shade.
 */
class AuraPlaybackTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var pendingToggleOnConnect: Boolean = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            refreshTile(controller)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            refreshTile(controller)
        }
    }

    override fun onStartListening() {
        super.onStartListening()
        LastPlayed.init(applicationContext)
        refreshTile(controller)
        ensureController { connected ->
            connected.removeListener(playerListener)
            connected.addListener(playerListener)
            refreshTile(connected)
        }
    }

    override fun onStopListening() {
        super.onStopListening()
        releaseController()
    }

    override fun onDestroy() {
        releaseController()
        scope.cancel()
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        LastPlayed.init(applicationContext)
        val active = controller
        if (active != null) {
            handleToggle(active)
        } else {
            pendingToggleOnConnect = true
            ensureController { connected ->
                connected.addListener(playerListener)
                if (pendingToggleOnConnect) {
                    pendingToggleOnConnect = false
                    handleToggle(connected)
                }
            }
        }
    }

    private fun handleToggle(mediaController: MediaController) {
        if (mediaController.isPlaying) {
            mediaController.pause()
            refreshTile(mediaController)
            return
        }
        if (mediaController.mediaItemCount > 0) {
            mediaController.prepare()
            mediaController.play()
            refreshTile(mediaController)
            return
        }
        val snapshot = LastPlayed.load()
        if (snapshot != null && snapshot.songs.isNotEmpty()) {
            scope.launch {
                mediaController.playSongs(
                    songs = snapshot.songs,
                    startIndex = snapshot.index,
                    initialPositionMs = snapshot.positionMs,
                )
                refreshTile(mediaController)
            }
            return
        }
        openAppFallback()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openAppFallback() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun ensureController(onReady: (MediaController) -> Unit) {
        controller?.let {
            onReady(it)
            return
        }
        if (controllerFuture != null) return
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                val connected = runCatching { future.get() }.getOrNull()
                if (connected != null) {
                    controller = connected
                    onReady(connected)
                    if (pendingToggleOnConnect) {
                        pendingToggleOnConnect = false
                        handleToggle(connected)
                    }
                } else {
                    pendingToggleOnConnect = false
                    controllerFuture = null
                    refreshTile(null)
                }
            },
            ContextCompat.getMainExecutor(this),
        )
    }

    private fun releaseController() {
        pendingToggleOnConnect = false
        controller?.removeListener(playerListener)
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }

    private fun refreshTile(mediaController: MediaController?) {
        val tile = qsTile ?: return
        val isPlaying = mediaController?.isPlaying == true
        val liveMetadata = mediaController?.currentMediaItem?.mediaMetadata
        val liveTitle = liveMetadata?.title?.toString()?.takeIf { it.isNotBlank() }
        val liveArtist = liveMetadata?.artist?.toString()?.takeIf { it.isNotBlank() }

        val fallbackTrack = if (liveTitle == null) {
            runCatching {
                val snapshot = LastPlayed.load()
                snapshot?.songs?.getOrNull(snapshot.index)
            }.getOrNull()
        } else {
            null
        }

        val trackTitle = liveTitle ?: fallbackTrack?.title
        val trackArtist = liveArtist ?: fallbackTrack?.artist?.takeIf { it.isNotBlank() }

        tile.state = if (isPlaying) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = trackTitle ?: "Aura Play"
        tile.icon = Icon.createWithResource(
            this,
            if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                isPlaying -> trackArtist ?: "Playing"
                trackArtist != null -> "$trackArtist · Paused"
                trackTitle != null -> "Paused"
                else -> "Tap to open"
            }
        }
        tile.updateTile()
    }
}
