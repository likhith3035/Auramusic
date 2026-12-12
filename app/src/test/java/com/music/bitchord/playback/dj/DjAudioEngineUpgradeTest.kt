package com.music.bitchord.playback.dj

import com.music.bitchord.playback.TransitionFilterProcessor
import com.music.bitchord.playback.audio.AudioBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class DjAudioEngineUpgradeTest {

    @Test
    fun `quantize snap and phase alignment math align within half beat`() {
        // 120 BPM at 1.0x = 500ms per beat
        assertEquals(1500L, snapToNearestBeatMs(1380L, bpm = 120, speed = 1.0f))
        assertEquals(2000L, snapToNearestBeatMs(1890L, bpm = 120, speed = 1.0f))

        // Deck A at 100ms past beat (phase 0.2), Deck B at 350ms past beat (phase 0.7) -> delta = -250ms (or +250ms)
        val delta = computeBeatPhaseDeltaMs(
            posAMs = 1_100L,
            bpmA = 120,
            speedA = 1.0f,
            posBMs = 1_350L,
            bpmB = 120,
            speedB = 1.0f,
        )
        assertTrue(abs(abs(delta) - 250L) <= 2L)
    }

    @Test
    fun `transition filter 3-band EQ isolates bass without dulling midrange`() {
        val sampleRate = 44_100
        val frames = 2048
        val processor = TransitionFilterProcessor()
        processor.configure(sampleRate, channelCount = 2)

        fun fillSineBlock(freqHz: Double): AudioBlock {
            val block = AudioBlock(channelCount = 2, capacityFrames = frames)
            block.reset(frames)
            for (f in 0 until frames) {
                val v = sin(2.0 * PI * freqHz * f / sampleRate).toFloat() * 0.5f
                block.samples[f * 2] = v
                block.samples[f * 2 + 1] = v
            }
            return block
        }

        // Kill Low band (80 Hz sub bass should drop sharply once glide settles)
        processor.setEqBands(lowGain = 0f, midGain = 1f, highGain = 1f)
        repeat(8) {
            processor.process(fillSineBlock(80.0))
        }
        val finalBassBlock = fillSineBlock(80.0)
        processor.process(finalBassBlock)
        val tailRmsBass = finalBassBlock.samples.takeLast(512).map { abs(it) }.average()
        assertTrue("80Hz bass should be heavily attenuated (<0.12 avg), was $tailRmsBass", tailRmsBass < 0.12)

        // Midrange 1000 Hz should remain strong while Low is killed
        val midBlock = fillSineBlock(1000.0)
        processor.process(midBlock)
        val tailRmsMid = midBlock.samples.takeLast(512).map { abs(it) }.average()
        assertTrue("1kHz midrange should stay intact (>0.22 avg), was $tailRmsMid", tailRmsMid > 0.22)
        assertTrue("VU peak meter should report non-zero signal", processor.outputPeakLevel > 0.1f)
    }

    @Test
    fun `one shot sampler generates bounded audio buffers for all pads`() {
        listOf(
            DjOneShotSampler.PAD_SUB_DROP,
            DjOneShotSampler.PAD_RISER,
            DjOneShotSampler.PAD_HORN,
            DjOneShotSampler.PAD_CLAP,
        ).forEach { pad ->
            val pcm = DjOneShotSampler.generatePcm(pad)
            assertTrue("$pad PCM should not be empty", pcm.size > 4000)
            assertTrue("$pad should contain non-zero signal", pcm.any { abs(it.toInt()) > 500 })
        }
    }
}
