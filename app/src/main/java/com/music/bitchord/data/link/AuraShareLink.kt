package com.music.bitchord.data.link

import com.music.bitchord.BuildConfig
import java.net.URI
import java.net.URLEncoder

/**
 * Builds canonical AuraMusic share URLs so recipients tap straight into AuraMusic
 * (or the branded web landing + APK showcase page when they don't have the app yet)
 * rather than being routed out to YouTube Music.
 */
object AuraShareLink {

    const val FALLBACK_ORIGIN = "https://auramusic-web-psi.vercel.app"

    @Volatile
    private var overrideOrigin: String? = null

    val origin: String
        get() = (overrideOrigin ?: BuildConfig.SHARE_WEB_ORIGIN)
            .trim()
            .trimEnd('/')
            .ifEmpty { FALLBACK_ORIGIN }

    val webHost: String
        get() = runCatching { URI(origin).host?.lowercase()?.removePrefix("www.") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "auramusic-web-psi.vercel.app"

    internal fun setOriginForTest(value: String?) {
        overrideOrigin = value
    }

    private fun urlEncode(value: String): String =
        runCatching { URLEncoder.encode(value, "UTF-8").replace("+", "%20") }.getOrDefault(value)

    fun songUrl(videoId: String, startSeconds: Long = 0L): String {
        val cleanId = videoId.trim()
        val base = "$origin/watch?v=${urlEncode(cleanId)}"
        return if (startSeconds > 0L) "$base&t=$startSeconds" else base
    }

    fun playlistUrl(playlistId: String, creatorName: String? = null): String {
        val clean = playlistId.trim().removePrefix("VL")
        val base = "$origin/playlist?list=${urlEncode(clean)}"
        val by = creatorName?.trim()?.takeIf { it.isNotEmpty() } ?: return base
        return "$base&by=${urlEncode(by)}"
    }

    fun localPlaylistUrl(payload: SharedPlaylistPayload): String =
        "$origin/playlist?d=${SharedPlaylistPayload.encode(payload)}"

    fun albumOrBrowseUrl(browseId: String, creatorName: String? = null): String {
        val base = "$origin/browse/${urlEncode(browseId.trim())}"
        val by = creatorName?.trim()?.takeIf { it.isNotEmpty() } ?: return base
        return "$base?by=${urlEncode(by)}"
    }

    fun artistUrl(channelId: String): String =
        "$origin/channel/${urlEncode(channelId.trim())}"

    fun partyUrl(code: String, customServer: String? = null): String {
        val baseUrl = "$origin/invite/${code.trim().uppercase()}"
        val partyServer = customServer?.trim()?.trimEnd('/')
            ?.takeIf { it.isNotEmpty() && !it.equals(origin, ignoreCase = true) }
            ?: return baseUrl
        return "$baseUrl?server=${urlEncode(partyServer)}"
    }
}
