package com.music.bitchord.voice

import android.app.PendingIntent
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.music.bitchord.MainActivity
import com.music.bitchord.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Relays Quick Settings Tile, Home Widget Mic, App Shortcut, and Google Assistant
 * MEDIA_PLAY_FROM_SEARCH voice intents safely into Compose and the voice command router.
 */
object VoiceLaunchRelay {
    const val SCHEME = "auramusic"
    const val HOST = "voice"
    private const val EXTRA_CONSUMED = "auramusic.voiceShortcutConsumed"
    private const val SHORTCUT_ID = "aura_voice_command"
    private const val ACTION_MEDIA_PLAY_FROM_SEARCH = "android.media.action.MEDIA_PLAY_FROM_SEARCH"

    private val _pending = MutableStateFlow(false)
    val pending: StateFlow<Boolean> = _pending.asStateFlow()

    private val _pendingExternalCommand = MutableStateFlow<String?>(null)
    val pendingExternalCommand: StateFlow<String?> = _pendingExternalCommand.asStateFlow()

    fun consume(intent: Intent?): Boolean {
        if (intent == null || intent.getBooleanExtra(EXTRA_CONSUMED, false)) return false

        // 1. Google Assistant / Android Auto structured voice play intent
        if (intent.action == ACTION_MEDIA_PLAY_FROM_SEARCH) {
            val command = buildCommandFromMediaSearchIntent(intent) ?: run {
                intent.putExtra(EXTRA_CONSUMED, true)
                _pending.value = true
                return true
            }
            intent.putExtra(EXTRA_CONSUMED, true)
            _pendingExternalCommand.value = command
            return true
        }

        // 2. Direct mic launch from QS Tile, Home Widget, Shortcut, or auramusic://voice
        val uri = intent.data
        val isVoiceUri = uri?.scheme.equals(SCHEME, ignoreCase = true) &&
            uri?.host.equals(HOST, ignoreCase = true)
        val isVoiceAction = intent.action == Intent.ACTION_VOICE_COMMAND
        if (!isVoiceUri && !isVoiceAction) return false

        intent.putExtra(EXTRA_CONSUMED, true)
        _pending.value = true
        return true
    }

    fun handled() {
        _pending.value = false
    }

    fun handledExternalCommand() {
        _pendingExternalCommand.value = null
    }

    /** Triggers in-app mic listening directly (e.g. from Screen-Off service handoff). */
    fun triggerVoiceCapture() {
        _pending.value = true
    }

    fun buildLaunchIntent(context: Context): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("$SCHEME://$HOST"), context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

    fun buildLaunchPendingIntent(context: Context, requestCode: Int = 99): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            buildLaunchIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun registerDynamicShortcut(context: Context) {
        runCatching {
            val shortcut = ShortcutInfoCompat.Builder(context, SHORTCUT_ID)
                .setShortLabel("Voice Control")
                .setLongLabel("Aura Voice Control")
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_voice_shortcut))
                .setIntent(
                    Intent(Intent.ACTION_VIEW, Uri.parse("$SCHEME://$HOST"), context, MainActivity::class.java),
                )
                .build()
            ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
        }
    }

    internal fun buildCommandFromMediaSearchIntent(intent: Intent): String? {
        val rawQuery = intent.getStringExtra(SearchManager.QUERY)?.trim().orEmpty()
        val focus = intent.getStringExtra(MediaStore.EXTRA_MEDIA_FOCUS)?.trim().orEmpty()
        val artist = intent.getStringExtra(MediaStore.EXTRA_MEDIA_ARTIST)?.trim().orEmpty()
        val album = intent.getStringExtra(MediaStore.EXTRA_MEDIA_ALBUM)?.trim().orEmpty()
        val title = intent.getStringExtra(MediaStore.EXTRA_MEDIA_TITLE)?.trim().orEmpty()
        val playlist = intent.getStringExtra(MediaStore.EXTRA_MEDIA_PLAYLIST)?.trim().orEmpty()

        return when {
            focus == MediaStore.Audio.Playlists.ENTRY_CONTENT_TYPE && playlist.isNotBlank() ->
                "play playlist $playlist"
            focus == MediaStore.Audio.Albums.ENTRY_CONTENT_TYPE && album.isNotBlank() ->
                "play album $album ${artist}".trim()
            focus == MediaStore.Audio.Artists.ENTRY_CONTENT_TYPE && artist.isNotBlank() ->
                "play songs by $artist"
            title.isNotBlank() ->
                if (artist.isNotBlank()) "play $title $artist" else "play $title"
            rawQuery.isNotBlank() ->
                if (AuraVoiceCommandParser.parse(rawQuery, defaultToSearch = false) is VoiceCommand.PlayQuery &&
                    !rawQuery.lowercase().startsWith("play ")
                ) {
                    "play $rawQuery"
                } else {
                    rawQuery
                }
            artist.isNotBlank() -> "play songs by $artist"
            album.isNotBlank() -> "play album $album"
            playlist.isNotBlank() -> "play playlist $playlist"
            else -> null
        }
    }
}
