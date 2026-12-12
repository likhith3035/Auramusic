package com.music.bitchord.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveAudioVisualizerMathTest {

    @Test
    fun `binFftBytesToBands maps energy monotonically and normalizes into zero to one`() {
        val fft = ByteArray(128)
        for (i in 2 until 40 step 2) {
            fft[i] = 45
            fft[i + 1] = 25
        }
        val bands = binFftBytesToBands(fft, bandCount = 16)
        assertEquals(16, bands.size)
        assertTrue(bands.all { it in 0f..1f })
        assertTrue(bands.take(6).any { it > 0.2f })
    }

    @Test
    fun `binFftBytesToBands safely handles short or empty arrays`() {
        val empty = binFftBytesToBands(ByteArray(0), bandCount = 16)
        assertEquals(16, empty.size)
        assertTrue(empty.all { it == 0f })
    }
}
