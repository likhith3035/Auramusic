package com.music.bitchord.data.cache

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CacheManagerTest {

    @Test
    fun `isOrphanTempFile matches known temporary artifacts only`() {
        assertTrue(CacheManager.isOrphanTempFile("jam_rec_123456.m4a"))
        assertTrue(CacheManager.isOrphanTempFile("tagging-999-123.flac"))
        assertTrue(CacheManager.isOrphanTempFile("webdav-upload123.tmp"))
        assertTrue(CacheManager.isOrphanTempFile("vosk-model-small-en-us.zip.part"))
        assertTrue(CacheManager.isOrphanTempFile("abc.tmp"))

        assertFalse(CacheManager.isOrphanTempFile("audio.db"))
        assertFalse(CacheManager.isOrphanTempFile("song.flac"))
        assertFalse(CacheManager.isOrphanTempFile("party_photo_123.png"))
        assertFalse(CacheManager.isOrphanTempFile("cache.journal"))
    }

    @Test
    fun `sweepRootTempFiles removes expired temp files and keeps recent or non-temp files`() {
        val dir = Files.createTempDirectory("cache-root-test").toFile()
        try {
            val now = 1_000_000_000L
            val expired = File(dir, "jam_rec_old.m4a").apply {
                writeBytes(ByteArray(100))
                setLastModified(now - 2 * CacheManager.TEMP_FILE_TTL_MS)
            }
            val recent = File(dir, "jam_rec_new.m4a").apply {
                writeBytes(ByteArray(100))
                setLastModified(now - 5_000L)
            }
            val keep = File(dir, "important.json").apply {
                writeBytes(ByteArray(100))
                setLastModified(now - 10 * CacheManager.TEMP_FILE_TTL_MS)
            }

            val freed = CacheManager.sweepRootTempFiles(dir, CacheManager.TEMP_FILE_TTL_MS, now)

            assertEquals(100L, freed)
            assertFalse(expired.exists())
            assertTrue(recent.exists())
            assertTrue(keep.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `sweepDirectory enforces TTL and LRU maxBytes cap`() {
        val dir = Files.createTempDirectory("cache-shared-test").toFile()
        try {
            val now = 2_000_000_000L
            val expired = File(dir, "expired.png").apply {
                writeBytes(ByteArray(40))
                setLastModified(now - 2 * CacheManager.SHARED_CACHE_TTL_MS)
            }
            val oldest = File(dir, "oldest.png").apply {
                writeBytes(ByteArray(60))
                setLastModified(now - 30_000L)
            }
            val middle = File(dir, "middle.png").apply {
                writeBytes(ByteArray(60))
                setLastModified(now - 20_000L)
            }
            val newest = File(dir, "newest.png").apply {
                writeBytes(ByteArray(60))
                setLastModified(now - 10_000L)
            }

            val freed = CacheManager.sweepDirectory(
                dir = dir,
                maxBytes = 120L,
                maxAgeMs = CacheManager.SHARED_CACHE_TTL_MS,
                nowMs = now,
            )

            assertEquals(100L, freed)
            assertFalse(expired.exists())
            assertFalse(oldest.exists())
            assertTrue(middle.exists())
            assertTrue(newest.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `isLowStorage triggers under absolute floor or ratio threshold`() {
        val gb = 1024L * 1024L * 1024L
        assertTrue(CacheManager.isLowStorage(availableBytes = 512L * 1024L * 1024L, totalBytes = 128 * gb))
        assertTrue(CacheManager.isLowStorage(availableBytes = 5 * gb, totalBytes = 100 * gb))
        assertFalse(CacheManager.isLowStorage(availableBytes = 20 * gb, totalBytes = 100 * gb))
        assertFalse(CacheManager.isLowStorage(availableBytes = 0L, totalBytes = 0L))
    }

    @Test
    fun `formatBytes renders readable units`() {
        assertEquals("0 B", CacheManager.formatBytes(0))
        assertEquals("512 B", CacheManager.formatBytes(512))
        assertEquals("2 KB", CacheManager.formatBytes(2048))
        assertEquals("1.5 MB", CacheManager.formatBytes((1.5 * 1024 * 1024).toLong()))
        assertEquals("2.0 GB", CacheManager.formatBytes(2L * 1024 * 1024 * 1024))
    }
}
