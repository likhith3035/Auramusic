package com.music.bitchord.data.scrobbling

import com.music.bitchord.data.model.Song
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.math.min

@Serializable
enum class PendingScrobbleService {
    LASTFM,
    LISTENBRAINZ,
}

@Serializable
data class PendingScrobbleItem(
    val id: String,
    val service: PendingScrobbleService,
    val songId: String = "",
    val artist: String,
    val title: String,
    val album: String? = null,
    val timestampSec: Long,
    val durationSeconds: Int = 0,
    val startMs: Long = 0L,
    val endMs: Long = 0L,
    val durationMs: Long? = null,
    val primaryArtistOnly: Boolean = false,
    val attempts: Int = 0,
    val enqueuedAtMs: Long = 0L,
    val nextRetryAtMs: Long = 0L,
) {
    fun toReplaySong(): Song =
        Song(
            videoId = songId.ifBlank { "scrobble:$timestampSec" },
            title = title,
            artist = artist,
            thumbnailUrl = null,
            durationText = null,
            albumName = album,
        )
}

data class ScrobbleFlushSummary(
    val succeeded: Int = 0,
    val rescheduled: Int = 0,
    val dropped: Int = 0,
)

/**
 * File-backed FIFO retry queue for failed/offline Last.fm and ListenBrainz scrobbles.
 * Uses exponential backoff up to [MAX_ATTEMPTS] or [MAX_AGE_MS] (14 days).
 */
class PendingScrobbleStore(
    private val file: File,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun enqueue(item: PendingScrobbleItem): Boolean = mutex.withLock {
        val now = clockMs()
        val items = pruneLocked(readLocked(), now).toMutableList()
        if (items.any { it.id == item.id }) return@withLock false
        val prepared = item.copy(
            enqueuedAtMs = if (item.enqueuedAtMs > 0L) item.enqueuedAtMs else now,
            nextRetryAtMs = if (item.nextRetryAtMs > 0L) item.nextRetryAtMs else now + retryDelayMs(item.attempts),
        )
        items.add(prepared)
        while (items.size > MAX_ITEMS) {
            items.removeAt(0)
        }
        writeLocked(items)
        true
    }

    suspend fun pendingCount(service: PendingScrobbleService? = null): Int = mutex.withLock {
        val now = clockMs()
        val items = pruneLocked(readLocked(), now)
        if (service == null) items.size else items.count { it.service == service }
    }

    suspend fun snapshot(service: PendingScrobbleService? = null): List<PendingScrobbleItem> = mutex.withLock {
        val now = clockMs()
        val items = pruneLocked(readLocked(), now)
        if (service == null) items else items.filter { it.service == service }
    }

    suspend fun flush(
        service: PendingScrobbleService? = null,
        forceDue: Boolean = false,
        submit: suspend (PendingScrobbleItem) -> Boolean,
    ): ScrobbleFlushSummary = mutex.withLock {
        val now = clockMs()
        val existing = pruneLocked(readLocked(), now)
        if (existing.isEmpty()) return@withLock ScrobbleFlushSummary()

        val remaining = mutableListOf<PendingScrobbleItem>()
        var succeeded = 0
        var rescheduled = 0
        var dropped = 0
        var stopFurtherForNetwork = false

        for (item in existing) {
            val matchesService = service == null || item.service == service
            if (!matchesService || stopFurtherForNetwork || (!forceDue && item.nextRetryAtMs > now)) {
                remaining.add(item)
                continue
            }

            val ok = try {
                submit(item)
            } catch (_: Throwable) {
                false
            }

            if (ok) {
                succeeded++
            } else {
                val nextAttempts = item.attempts + 1
                if (nextAttempts >= MAX_ATTEMPTS) {
                    dropped++
                } else {
                    rescheduled++
                    remaining.add(
                        item.copy(
                            attempts = nextAttempts,
                            nextRetryAtMs = now + retryDelayMs(nextAttempts),
                        ),
                    )
                    // Avoid hammering an offline endpoint when the first due item fails.
                    stopFurtherForNetwork = true
                }
            }
        }

        writeLocked(remaining)
        ScrobbleFlushSummary(
            succeeded = succeeded,
            rescheduled = rescheduled,
            dropped = dropped,
        )
    }

    private fun pruneLocked(items: List<PendingScrobbleItem>, nowMs: Long): List<PendingScrobbleItem> =
        items.filter { item ->
            val ageMs = nowMs - item.enqueuedAtMs
            item.attempts < MAX_ATTEMPTS && (item.enqueuedAtMs <= 0L || ageMs <= MAX_AGE_MS)
        }

    private fun readLocked(): List<PendingScrobbleItem> {
        if (!file.exists()) return emptyList()
        return try {
            val text = file.readText()
            if (text.isBlank()) emptyList() else json.decodeFromString<List<PendingScrobbleItem>>(text)
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun writeLocked(items: List<PendingScrobbleItem>) {
        file.parentFile?.mkdirs()
        if (items.isEmpty()) {
            if (file.exists()) file.delete()
            return
        }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(json.encodeToString(items))
        if (!tmp.renameTo(file)) {
            file.writeText(json.encodeToString(items))
            tmp.delete()
        }
    }

    companion object {
        const val MAX_ITEMS = 500
        const val MAX_ATTEMPTS = 8
        const val MAX_AGE_MS = 14L * 24L * 60L * 60L * 1000L

        fun retryDelayMs(attempts: Int): Long = when {
            attempts <= 0 -> 30_000L
            attempts == 1 -> 2L * 60_000L
            attempts == 2 -> 10L * 60_000L
            attempts == 3 -> 30L * 60_000L
            else -> min(2L * 60L * 60_000L, (1L shl (attempts - 3)) * 30L * 60_000L)
        }

        fun dedupId(
            service: PendingScrobbleService,
            timestampSec: Long,
            artist: String,
            title: String,
        ): String = "${service.name}:$timestampSec:${artist.trim().lowercase()}:${title.trim().lowercase()}"
    }
}

object PendingScrobbleQueue {
    @Volatile
    private var store: PendingScrobbleStore? = null

    fun init(storageDir: File) {
        val file = File(storageDir, "pending_scrobbles.json")
        store = PendingScrobbleStore(file)
    }

    suspend fun enqueueLastFm(
        artist: String,
        track: String,
        album: String?,
        durationSeconds: Int,
        timestampSec: Long,
    ): Boolean {
        val target = store ?: return false
        return target.enqueue(
            PendingScrobbleItem(
                id = PendingScrobbleStore.dedupId(
                    service = PendingScrobbleService.LASTFM,
                    timestampSec = timestampSec,
                    artist = artist,
                    title = track,
                ),
                service = PendingScrobbleService.LASTFM,
                artist = artist,
                title = track,
                album = album,
                timestampSec = timestampSec,
                durationSeconds = durationSeconds,
            ),
        )
    }

    suspend fun enqueueListenBrainz(
        song: Song,
        startMs: Long,
        endMs: Long,
        durationMs: Long?,
        primaryArtistOnly: Boolean,
    ): Boolean {
        val target = store ?: return false
        val timestampSec = (startMs / 1000L).coerceAtLeast(1L)
        return target.enqueue(
            PendingScrobbleItem(
                id = PendingScrobbleStore.dedupId(
                    service = PendingScrobbleService.LISTENBRAINZ,
                    timestampSec = timestampSec,
                    artist = song.artist,
                    title = song.title,
                ),
                service = PendingScrobbleService.LISTENBRAINZ,
                songId = song.videoId,
                artist = song.artist,
                title = song.title,
                album = song.albumName,
                timestampSec = timestampSec,
                startMs = startMs,
                endMs = endMs,
                durationMs = durationMs,
                primaryArtistOnly = primaryArtistOnly,
            ),
        )
    }

    suspend fun flushLastFm(
        forceDue: Boolean = false,
        submit: suspend (PendingScrobbleItem) -> Boolean,
    ): ScrobbleFlushSummary = store?.flush(PendingScrobbleService.LASTFM, forceDue, submit) ?: ScrobbleFlushSummary()

    suspend fun flushListenBrainz(
        forceDue: Boolean = false,
        submit: suspend (PendingScrobbleItem) -> Boolean,
    ): ScrobbleFlushSummary = store?.flush(PendingScrobbleService.LISTENBRAINZ, forceDue, submit) ?: ScrobbleFlushSummary()

    suspend fun pendingCount(service: PendingScrobbleService? = null): Int = store?.pendingCount(service) ?: 0
}
