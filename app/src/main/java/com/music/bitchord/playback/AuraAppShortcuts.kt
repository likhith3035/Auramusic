package com.music.bitchord.playback

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.music.bitchord.MainActivity
import com.music.bitchord.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlin.math.abs

/**
 * Target destination requested by a launcher long-press shortcut or pinned playlist icon.
 */
sealed class AuraShortcutTarget {
    data object ResumeLast : AuraShortcutTarget()
    data object LikedSongs : AuraShortcutTarget()
    data object Replay : AuraShortcutTarget()
    data class OpenPlaylist(
        val browseId: String,
        val title: String,
    ) : AuraShortcutTarget()
}

/**
 * Registers dynamic launcher shortcuts (long-press app icon) and supports pinning any
 * playlist directly to the Android home screen via [ShortcutManagerCompat].
 */
object AuraAppShortcuts {

    const val SCHEME = "auramusic"
    const val HOST = "shortcut"
    private const val EXTRA_CONSUMED = "auramusic.appShortcutConsumed"

    private const val ID_RESUME = "aura_resume_last"
    private const val ID_LIKED = "aura_liked_songs"
    private const val ID_REPLAY = "aura_replay"

    private val _pending = MutableStateFlow<AuraShortcutTarget?>(null)
    val pending: StateFlow<AuraShortcutTarget?> = _pending.asStateFlow()

    fun consume(intent: Intent?): Boolean {
        if (intent == null || intent.getBooleanExtra(EXTRA_CONSUMED, false)) return false
        val uri = intent.data ?: return false
        val target = parseShortcutTarget(
            scheme = uri.scheme,
            host = uri.host,
            path = uri.path,
            queryId = uri.getQueryParameter("id"),
            queryTitle = uri.getQueryParameter("title"),
        ) ?: return false
        intent.putExtra(EXTRA_CONSUMED, true)
        _pending.value = target
        return true
    }

    fun handled() {
        _pending.value = null
    }

    fun registerDynamicShortcuts(context: Context) {
        runCatching {
            val resumeIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(buildShortcutUriString("resume")),
                context,
                MainActivity::class.java,
            )
            val likedIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(buildShortcutUriString("liked")),
                context,
                MainActivity::class.java,
            )
            val replayIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse(buildShortcutUriString("replay")),
                context,
                MainActivity::class.java,
            )

            val shortcuts = listOf(
                ShortcutInfoCompat.Builder(context, ID_RESUME)
                    .setShortLabel("Resume")
                    .setLongLabel("Resume last track")
                    .setIcon(IconCompat.createWithResource(context, R.drawable.ic_widget_play))
                    .setIntent(resumeIntent)
                    .setRank(1)
                    .build(),
                ShortcutInfoCompat.Builder(context, ID_LIKED)
                    .setShortLabel("Liked Songs")
                    .setLongLabel("Open Liked Music")
                    .setIcon(IconCompat.createWithResource(context, R.drawable.ic_widget_heart_filled))
                    .setIntent(likedIntent)
                    .setRank(2)
                    .build(),
                ShortcutInfoCompat.Builder(context, ID_REPLAY)
                    .setShortLabel("Replay")
                    .setLongLabel("Your Listening Replay")
                    .setIcon(IconCompat.createWithResource(context, R.drawable.ic_logo))
                    .setIntent(replayIntent)
                    .setRank(3)
                    .build(),
            )
            shortcuts.forEach { ShortcutManagerCompat.pushDynamicShortcut(context, it) }
        }
    }

    /**
     * Prompts the user's launcher to pin [browseId] ("Pin to Home screen") as an icon.
     */
    fun pinPlaylistToHomeScreen(
        context: Context,
        browseId: String,
        title: String,
    ) {
        if (browseId.isBlank() || title.isBlank()) return
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            Toast.makeText(
                context,
                "Your home launcher doesn't support pinned shortcuts",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        val cleanId = "playlist_${abs(browseId.hashCode())}_${browseId.take(18)}"
        val uri = Uri.parse(buildShortcutUriString("playlist", id = browseId, title = title))
        val launchIntent = Intent(Intent.ACTION_VIEW, uri, context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val icon = runCatching {
            IconCompat.createWithAdaptiveBitmap(renderPlaylistMonogramBitmap(title))
        }.getOrElse {
            IconCompat.createWithResource(context, R.drawable.ic_logo)
        }
        val info = ShortcutInfoCompat.Builder(context, cleanId)
            .setShortLabel(title.take(24))
            .setLongLabel(title.take(48))
            .setIcon(icon)
            .setIntent(launchIntent)
            .build()
        val ok = runCatching {
            ShortcutManagerCompat.requestPinShortcut(context, info, null)
        }.getOrDefault(false)
        Toast.makeText(
            context,
            if (ok) "Pin \"${title.take(20)}\" to Home screen" else "Could not pin playlist shortcut",
            Toast.LENGTH_SHORT,
        ).show()
    }

    private fun renderPlaylistMonogramBitmap(title: String): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val palettes = listOf(
            0xFF1F2A44.toInt() to 0xFF4267B2.toInt(),
            0xFF3A1C3E.toInt() to 0xFFC04882.toInt(),
            0xFF12352C.toInt() to 0xFF2FA87E.toInt(),
            0xFF3C2618.toInt() to 0xFFD9823B.toInt(),
        )
        val (topColor, botColor) = palettes[abs(title.hashCode()) % palettes.size]
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), topColor, botColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), bgPaint)

        val letters = title.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "♪" }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val baseline = (size / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(letters, size / 2f, baseline, textPaint)
        return bmp
    }

    internal fun buildShortcutUriString(
        actionPath: String,
        id: String? = null,
        title: String? = null,
    ): String {
        val base = "$SCHEME://$HOST/$actionPath"
        if (id.isNullOrBlank()) return base
        val encId = URLEncoder.encode(id, StandardCharsets.UTF_8.name())
        val encTitle = URLEncoder.encode(title.orEmpty(), StandardCharsets.UTF_8.name())
        return "$base?id=$encId&title=$encTitle"
    }

    internal fun parseShortcutTarget(
        scheme: String?,
        host: String?,
        path: String?,
        queryId: String?,
        queryTitle: String?,
    ): AuraShortcutTarget? {
        if (!scheme.equals(SCHEME, ignoreCase = true)) return null
        if (!host.equals(HOST, ignoreCase = true)) return null
        val normalizedPath = path.orEmpty().trim('/').lowercase()
        return when (normalizedPath) {
            "resume" -> AuraShortcutTarget.ResumeLast
            "liked" -> AuraShortcutTarget.LikedSongs
            "replay" -> AuraShortcutTarget.Replay
            "playlist" -> {
                val id = queryId?.let {
                    runCatching { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }.getOrDefault(it)
                }?.takeIf { it.isNotBlank() } ?: return null
                val title = queryTitle?.let {
                    runCatching { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }.getOrDefault(it)
                }.orEmpty().ifBlank { "Playlist" }
                AuraShortcutTarget.OpenPlaylist(browseId = id, title = title)
            }
            else -> null
        }
    }
}
