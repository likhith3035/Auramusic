package com.music.bitchord.data.cache

import android.content.Context
import android.os.StatFs
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import coil3.SingletonImageLoader
import com.music.bitchord.data.canvas.CanvasCache
import com.music.bitchord.data.lyrics.LyricsRepository
import com.music.bitchord.data.lyrics.LyricsTranslation
import com.music.bitchord.data.remote.RemoteArtworkStore
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.playback.AudioCache
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Centralized coordinator for every disposable disk cache under [Context.getCacheDir].
 *
 * Previously each subsystem managed (or forgot to manage) its own directory with no
 * shared reporting, no startup hygiene for orphaned temp files, no TTL/size cap for
 * temporary share images, and no response to low device storage. This object gives
 * Settings an accurate footprint breakdown, runs periodic startup maintenance, and
 * reacts cleanly to low-storage pressure and explicit clear actions.
 */
@OptIn(UnstableApi::class)
object CacheManager {

    const val COIL_MEMORY_CACHE_PERCENT = 0.15
    const val COIL_DISK_CACHE_BYTES = 64L * 1024 * 1024

    const val CANVAS_CACHE_BYTES = 64L * 1024 * 1024
    const val REMOTE_ART_CACHE_BYTES = 32L * 1024 * 1024
    const val SHARED_CACHE_MAX_BYTES = 16L * 1024 * 1024
    const val SHARED_CACHE_TTL_MS = 24L * 60 * 60 * 1000
    const val TEMP_FILE_TTL_MS = 60L * 60 * 1000

    const val LOW_STORAGE_FREE_BYTES = 1024L * 1024 * 1024
    const val LOW_STORAGE_FREE_RATIO = 0.10
    const val LOW_STORAGE_AUDIO_CAP_BYTES = 128L * 1024 * 1024
    const val LOW_STORAGE_LYRICS_CAP_BYTES = 8L * 1024 * 1024

    private const val DIR_AUDIO = "audio"
    private const val DIR_CANVAS = "canvas"
    private const val DIR_IMAGE = "image_cache"
    private const val DIR_REMOTE_ART = "remote_art"
    private const val DIR_LYRICS = "lyrics_cache"
    private const val DIR_LYRICS_TRANSLATION = "lyrics_translation_v3"
    private const val DIR_SHARED = "shared"
    private const val DIR_UPDATES = "updates"

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    data class CacheSnapshot(
        val audioBytes: Long,
        val canvasBytes: Long,
        val imageBytes: Long,
        val remoteArtBytes: Long,
        val lyricsBytes: Long,
        val sharedBytes: Long,
        val updatesBytes: Long,
        val tempBytes: Long,
    ) {
        val totalBytes: Long
            get() = audioBytes + canvasBytes + imageBytes + remoteArtBytes +
                lyricsBytes + sharedBytes + updatesBytes + tempBytes

        val otherBytes: Long
            get() = sharedBytes + updatesBytes + tempBytes
    }

    /** Computes the true on-disk footprint across all managed cache directories. */
    suspend fun snapshot(context: Context): CacheSnapshot = withContext(Dispatchers.IO) {
        val root = context.cacheDir
        val tempBytes = root.listFiles()
            ?.filter { it.isFile && isOrphanTempFile(it.name) }
            ?.sumOf { runCatching { it.length() }.getOrDefault(0L) }
            ?: 0L

        CacheSnapshot(
            audioBytes = directorySizeBytes(File(root, DIR_AUDIO)),
            canvasBytes = directorySizeBytes(File(root, DIR_CANVAS)),
            imageBytes = directorySizeBytes(File(root, DIR_IMAGE)),
            remoteArtBytes = directorySizeBytes(File(root, DIR_REMOTE_ART)),
            lyricsBytes = directorySizeBytes(File(root, DIR_LYRICS)) +
                directorySizeBytes(File(root, DIR_LYRICS_TRANSLATION)),
            sharedBytes = directorySizeBytes(File(root, DIR_SHARED)),
            updatesBytes = directorySizeBytes(File(root, DIR_UPDATES)),
            tempBytes = tempBytes,
        )
    }

    /**
     * Runs once at startup off the main thread:
     * 1. Sweeps orphaned temp staging files left behind by interrupted writes/recordings.
     * 2. Enforces TTL and max-size cap on `cacheDir/shared`.
     * 3. Trims disposable caches automatically when device storage is running low.
     */
    fun runStartupMaintenance(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            val root = appContext.cacheDir
            val now = System.currentTimeMillis()
            sweepRootTempFiles(root, maxAgeMs = TEMP_FILE_TTL_MS, nowMs = now)
            sweepDirectory(
                dir = File(root, DIR_SHARED),
                maxBytes = SHARED_CACHE_MAX_BYTES,
                maxAgeMs = SHARED_CACHE_TTL_MS,
                nowMs = now,
            )
            if (isDeviceLowOnStorage(root)) {
                trimForLowStorage(appContext)
            }
        }
    }

    /** Enforces the TTL and byte ceiling on `cacheDir/shared` right after a new share file is written. */
    fun trimSharedCache(context: Context) {
        val sharedDir = File(context.applicationContext.cacheDir, DIR_SHARED)
        scope.launch {
            sweepDirectory(
                dir = sharedDir,
                maxBytes = SHARED_CACHE_MAX_BYTES,
                maxAgeMs = SHARED_CACHE_TTL_MS,
                nowMs = System.currentTimeMillis(),
            )
        }
    }

    /** Clears both Coil's artwork cache and extracted remote/SMB/WebDAV cover art. */
    fun clearImageCaches(context: Context, onComplete: () -> Unit = {}) {
        val appContext = context.applicationContext
        val loader = SingletonImageLoader.get(appContext)
        loader.memoryCache?.clear()
        scope.launch {
            runCatching { loader.diskCache?.clear() }
            RemoteArtworkStore.clear(appContext)
            withContext(Dispatchers.Main) { onComplete() }
        }
    }

    /** Clears cached looping canvas video clips. */
    fun clearCanvasCache(onComplete: () -> Unit = {}) {
        scope.launch {
            runCatching { CanvasCache.clear() }
            withContext(Dispatchers.Main) { onComplete() }
        }
    }

    /** Clears cached lyrics and translated lyrics from memory and disk. */
    fun clearLyricsCache(onComplete: () -> Unit = {}) {
        scope.launch {
            runCatching { LyricsRepository.clearCache() }
            runCatching { LyricsTranslation.clearCache() }
            withContext(Dispatchers.Main) { onComplete() }
        }
    }

    /** Clears exported share images and stale orphan temporary files. */
    fun clearTempAndSharedCache(context: Context, onComplete: () -> Unit = {}) {
        val root = context.applicationContext.cacheDir
        scope.launch {
            runCatching { File(root, DIR_SHARED).deleteRecursively() }
            sweepRootTempFiles(root, maxAgeMs = 0L, nowMs = System.currentTimeMillis())
            withContext(Dispatchers.Main) { onComplete() }
        }
    }

    /**
     * Clears all disposable app caches (audio, canvas, images, remote art, lyrics,
     * translations, shared PNGs, and orphan temp files). Leaves downloaded songs,
     * settings, playlists, and active APK updates untouched.
     */
    fun clearAll(
        context: Context,
        includeLyrics: Boolean = true,
        onComplete: () -> Unit = {},
    ) {
        val appContext = context.applicationContext
        val loader = SingletonImageLoader.get(appContext)
        loader.memoryCache?.clear()
        AudioCache.clear {
            scope.launch {
                val root = appContext.cacheDir
                runCatching { CanvasCache.clear() }
                runCatching { loader.diskCache?.clear() }
                runCatching { RemoteArtworkStore.clear(appContext) }
                if (includeLyrics) {
                    runCatching { LyricsRepository.clearCache() }
                    runCatching { LyricsTranslation.clearCache() }
                }
                runCatching { File(root, DIR_SHARED).deleteRecursively() }
                sweepRootTempFiles(root, maxAgeMs = 0L, nowMs = System.currentTimeMillis())
                withContext(Dispatchers.Main) { onComplete() }
            }
        }
    }

    /**
     * Called once after an APK version bump so stale format/key entries from an
     * older build cannot linger across upgrades, while preserving offline lyrics
     * and translations so listeners keep 0ms cached lyrics after updating.
     */
    fun clearOnVersionUpgrade(context: Context) {
        clearAll(context, includeLyrics = false)
    }

    private suspend fun trimForLowStorage(context: Context) {
        val root = context.cacheDir
        // First shed purely cosmetic and ephemeral caches.
        runCatching { File(root, DIR_SHARED).deleteRecursively() }
        runCatching { CanvasCache.clear() }
        sweepDirectory(
            dir = File(root, DIR_REMOTE_ART),
            maxBytes = REMOTE_ART_CACHE_BYTES / 2,
            maxAgeMs = 0L,
            nowMs = System.currentTimeMillis(),
        )
        runCatching { LyricsRepository.trimTo(LOW_STORAGE_LYRICS_CAP_BYTES) }
        // Trim audio down temporarily without overwriting the user's saved limit.
        val effectiveAudioCap = minOf(
            AppSettings.audioCacheLimitBytes.value,
            LOW_STORAGE_AUDIO_CAP_BYTES,
        )
        AudioCache.trimTo(effectiveAudioCap)
    }

    private fun isDeviceLowOnStorage(dir: File): Boolean = runCatching {
        val stat = StatFs(dir.absolutePath)
        isLowStorage(
            availableBytes = stat.availableBytes,
            totalBytes = stat.totalBytes,
        )
    }.getOrDefault(false)

    internal fun isLowStorage(availableBytes: Long, totalBytes: Long): Boolean {
        if (totalBytes <= 0L) return false
        return availableBytes < LOW_STORAGE_FREE_BYTES ||
            (availableBytes.toDouble() / totalBytes.toDouble()) < LOW_STORAGE_FREE_RATIO
    }

    internal fun isOrphanTempFile(name: String): Boolean =
        (name.startsWith("jam_rec_") && name.endsWith(".m4a")) ||
            (name.startsWith("tagging-") && name.endsWith(".flac")) ||
            (name.startsWith("webdav-upload") && name.endsWith(".tmp")) ||
            name == "vosk-model-small-en-us.zip.part" ||
            name.endsWith(".tmp")

    internal fun sweepRootTempFiles(cacheDir: File, maxAgeMs: Long, nowMs: Long): Long {
        val files = cacheDir.listFiles() ?: return 0L
        var freed = 0L
        for (file in files) {
            if (!file.isFile || !isOrphanTempFile(file.name)) continue
            if (maxAgeMs > 0L && nowMs - file.lastModified() < maxAgeMs) continue
            val size = runCatching { file.length() }.getOrDefault(0L)
            if (runCatching { file.delete() }.getOrDefault(false)) {
                freed += size
            }
        }
        return freed
    }

    /**
     * Deletes files older than [maxAgeMs] (when > 0), then evicts least-recently-modified
     * files until total directory size fits within [maxBytes].
     */
    internal fun sweepDirectory(
        dir: File,
        maxBytes: Long,
        maxAgeMs: Long,
        nowMs: Long,
    ): Long {
        if (!dir.isDirectory) return 0L
        val files = dir.walkTopDown().filter { it.isFile }.toList()
        var freed = 0L
        val remaining = mutableListOf<File>()

        for (file in files) {
            if (maxAgeMs > 0L && nowMs - file.lastModified() >= maxAgeMs) {
                val size = runCatching { file.length() }.getOrDefault(0L)
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    freed += size
                    continue
                }
            }
            remaining += file
        }

        var total = remaining.sumOf { runCatching { it.length() }.getOrDefault(0L) }
        if (total <= maxBytes) return freed

        for (file in remaining.sortedBy { runCatching { it.lastModified() }.getOrDefault(0L) }) {
            if (total <= maxBytes) break
            val size = runCatching { file.length() }.getOrDefault(0L)
            if (runCatching { file.delete() }.getOrDefault(false)) {
                total -= size
                freed += size
            }
        }
        return freed
    }

    internal fun directorySizeBytes(target: File): Long {
        if (!target.exists()) return 0L
        if (target.isFile) return runCatching { target.length() }.getOrDefault(0L)
        return runCatching {
            target.walkTopDown()
                .filter { it.isFile }
                .sumOf { runCatching { it.length() }.getOrDefault(0L) }
        }.getOrDefault(0L)
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1024L * 1024L * 1024L ->
                "%.1f GB".format(Locale.ROOT, safe / (1024.0 * 1024.0 * 1024.0))
            safe >= 1024L * 1024L ->
                "%.1f MB".format(Locale.ROOT, safe / (1024.0 * 1024.0))
            safe >= 1024L ->
                "%.0f KB".format(Locale.ROOT, safe / 1024.0)
            else -> "$safe B"
        }
    }
}
