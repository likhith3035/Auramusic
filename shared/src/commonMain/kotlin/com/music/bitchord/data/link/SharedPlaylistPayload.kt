package com.music.bitchord.data.link

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** Compact track descriptor carried inside a local/custom playlist share link. */
data class SharedPlaylistTrack(
    val videoId: String,
    val title: String = "",
    val artist: String = "",
)

/**
 * Self-contained local/imported playlist payload serialized into `auramusic://playlist?d=...` and
 * `https://auramusic-web-psi.vercel.app/playlist?d=...` URLs so friends can preview, play, and save
 * user-created or Spotify-imported playlists without requiring a backend database.
 */
data class SharedPlaylistPayload(
    val title: String,
    val creatorName: String? = null,
    val tracks: List<SharedPlaylistTrack>,
) {
    @Serializable
    private data class WirePayload(
        val t: String,
        val b: String? = null,
        val s: List<List<String>>,
    )

    companion object {
        private const val MAX_URL_TOKEN_CHARS = 1800
        private val SAFE_ID_REGEX = Regex("^[A-Za-z0-9_-]{3,80}$")

        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = false
        }

        @OptIn(ExperimentalEncodingApi::class)
        private val base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

        @OptIn(ExperimentalEncodingApi::class)
        fun encode(payload: SharedPlaylistPayload): String {
            val cleanTitle = payload.title.trim().take(80).ifEmpty { "AuraMusic Playlist" }
            val cleanCreator = payload.creatorName?.trim()?.take(48)?.takeIf { it.isNotEmpty() }
            val validTracks = payload.tracks
                .filter { SAFE_ID_REGEX.matches(it.videoId.trim()) }
                .distinctBy { it.videoId.trim() }
                .take(80)

            fun encodeRows(rows: List<List<String>>): String {
                val wire = WirePayload(t = cleanTitle, b = cleanCreator, s = rows)
                val rawJson = json.encodeToString(wire)
                return base64Url.encode(rawJson.encodeToByteArray())
            }

            // 1. Try full metadata (title + artist) for compact playlists.
            val fullRows = validTracks.map { tr ->
                val vid = tr.videoId.trim()
                val title = tr.title.trim().take(42)
                val artist = tr.artist.trim().take(30)
                when {
                    title.isNotEmpty() && artist.isNotEmpty() -> listOf(vid, title, artist)
                    title.isNotEmpty() -> listOf(vid, title)
                    else -> listOf(vid)
                }
            }
            val fullToken = encodeRows(fullRows)
            if (fullToken.length <= MAX_URL_TOKEN_CHARS) return fullToken

            // 2. Keep metadata for top 15 tracks and videoIds for the rest so long playlists still fit URL/QR limits.
            val hybridRows = validTracks.mapIndexed { idx, tr ->
                val vid = tr.videoId.trim()
                if (idx < 15 && tr.title.isNotBlank()) {
                    val title = tr.title.trim().take(36)
                    val artist = tr.artist.trim().take(24)
                    if (artist.isNotEmpty()) listOf(vid, title, artist) else listOf(vid, title)
                } else {
                    listOf(vid)
                }
            }
            val hybridToken = encodeRows(hybridRows)
            if (hybridToken.length <= MAX_URL_TOKEN_CHARS) return hybridToken

            // 3. Fallback: ids-only trimmed smoothly until within token budget.
            val mutable = validTracks.map { listOf(it.videoId.trim()) }.toMutableList()
            while (mutable.size > 1) {
                val attempt = encodeRows(mutable)
                if (attempt.length <= MAX_URL_TOKEN_CHARS) return attempt
                mutable.removeAt(mutable.lastIndex)
            }
            return encodeRows(mutable)
        }

        @OptIn(ExperimentalEncodingApi::class)
        fun decode(token: String?): SharedPlaylistPayload? {
            val cleanToken = token?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            return runCatching {
                val rawJson = base64Url.decode(cleanToken).decodeToString()
                val wire = json.decodeFromString<WirePayload>(rawJson)
                val tracks = wire.s.mapNotNull { entry ->
                    val vid = entry.getOrNull(0)?.trim().orEmpty()
                    if (!SAFE_ID_REGEX.matches(vid)) return@mapNotNull null
                    SharedPlaylistTrack(
                        videoId = vid,
                        title = entry.getOrNull(1)?.trim().orEmpty(),
                        artist = entry.getOrNull(2)?.trim().orEmpty(),
                    )
                }.distinctBy { it.videoId }
                if (tracks.isEmpty()) return null
                SharedPlaylistPayload(
                    title = wire.t.trim().ifEmpty { "Shared Playlist" },
                    creatorName = wire.b?.trim()?.takeIf { it.isNotEmpty() },
                    tracks = tracks,
                )
            }.getOrNull()
        }
    }
}
