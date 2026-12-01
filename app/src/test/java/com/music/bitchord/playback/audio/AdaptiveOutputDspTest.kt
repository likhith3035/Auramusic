package com.music.bitchord.playback.audio

import com.music.bitchord.playback.AudioRouting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class AdaptiveOutputDspTest {

    @Test
    fun `classifier detects car bluetooth devices and buds accurately`() {
        val car = AdaptiveAudioClassifier.resolve(
            enabled = true,
            overrideMode = AdaptiveOutputOverride.AUTO,
            routeKind = AudioRouting.Kind.BLUETOOTH,
            deviceName = "Maruti Suzuki Car Audio",
            bluetoothCodec = "SBC",
            isBitPerfectActive = false,
        )
        assertEquals(ResolvedAdaptiveProfile.CAR, car.profile)
        assertTrue(car.subBassDb > 3.0f)
        assertTrue(car.hfClarityAmount >= 0.25f)

        val budsSbc = AdaptiveAudioClassifier.resolve(
            enabled = true,
            overrideMode = AdaptiveOutputOverride.AUTO,
            routeKind = AudioRouting.Kind.BLUETOOTH,
            deviceName = "Nothing Ear (2)",
            bluetoothCodec = "AAC",
            isBitPerfectActive = false,
        )
        assertEquals(ResolvedAdaptiveProfile.TWS_EARBUDS, budsSbc.profile)

        val budsLdac = AdaptiveAudioClassifier.resolve(
            enabled = true,
            overrideMode = AdaptiveOutputOverride.AUTO,
            routeKind = AudioRouting.Kind.BLUETOOTH,
            deviceName = "Sony WF-1000XM5",
            bluetoothCodec = "LDAC",
            isBitPerfectActive = false,
        )
        assertEquals(ResolvedAdaptiveProfile.TWS_EARBUDS, budsLdac.profile)
        assertTrue("Lossy AAC should receive more HF recovery than LDAC", budsSbc.hfClarityAmount > budsLdac.hfClarityAmount)
    }

    @Test
    fun `bit-perfect mode always forces byte-identical bypass`() {
        val resolved = AdaptiveAudioClassifier.resolve(
            enabled = true,
            overrideMode = AdaptiveOutputOverride.CAR,
            routeKind = AudioRouting.Kind.USB,
            deviceName = "FiiO KA13",
            bluetoothCodec = null,
            isBitPerfectActive = true,
        )
        assertEquals(ResolvedAdaptiveProfile.BYPASS, resolved.profile)
        assertTrue(resolved.isBypass)
    }

    @Test
    fun `processor bypass passes audio block untouched`() {
        val proc = ClarityAndPunchProcessor()
        proc.configure(48000, 2)
        proc.setParams(AdaptiveDspParams.BYPASS)

        val frames = 128
        val block = AudioBlock(channelCount = 2, capacityFrames = frames)
        for (i in 0 until frames * 2) {
            block.samples[i] = ((i % 19) - 9) * 0.05f
        }
        val expected = block.samples.copyOf(frames * 2)
        block.reset(frames)

        proc.process(block)

        for (i in 0 until frames * 2) {
            assertEquals(expected[i], block.samples[i], 0f)
        }
    }

    @Test
    fun `car profile enhances low bass and limits extreme transients safely`() {
        val proc = ClarityAndPunchProcessor()
        proc.configure(48000, 2)
        val carParams = AdaptiveAudioClassifier.paramsFor(ResolvedAdaptiveProfile.CAR, "SBC")
        proc.setParams(carParams)
        assertTrue(proc.isActive)

        val frames = 2048
        val block = AudioBlock(channelCount = 2, capacityFrames = frames)
        for (f in 0 until frames) {
            val s = (0.35 * sin(2.0 * PI * 60.0 * f / 48000.0) +
                0.20 * sin(2.0 * PI * 9000.0 * f / 48000.0)).toFloat()
            block.samples[f * 2] = s
            block.samples[f * 2 + 1] = s
        }
        block.reset(frames)
        proc.process(block)

        var maxPeak = 0f
        for (f in 1024 until frames) {
            val amp = abs(block.samples[f * 2])
            assertFalse("Output must never be NaN", amp.isNaN())
            if (amp > maxPeak) maxPeak = amp
        }
        assertTrue("Car mode should keep healthy bounded output ceiling", maxPeak in 0.45f..1.05f)
    }

    @Test
    fun `party mix scales volume smoothly and splits stereo L-R channels cleanly`() {
        val proc = ClarityAndPunchProcessor()
        proc.configure(48000, 2)
        proc.setParams(AdaptiveDspParams.BYPASS)
        proc.setPartyMix(PartyAudioMix(volume = 0.5f, channelMode = PartyChannelMode.LEFT_ONLY, rampMs = 20))

        val frames = 2048
        val block = AudioBlock(channelCount = 2, capacityFrames = frames)
        for (f in 0 until frames) {
            block.samples[f * 2] = 0.8f
            block.samples[f * 2 + 1] = 0.8f
        }
        block.reset(frames)
        proc.process(block)

        // Settled frames should have Left at ~0.4f (0.8 * 0.5) and Right muted at 0f
        assertEquals(0.4f, block.samples[(frames - 1) * 2], 0.02f)
        assertEquals(0.0f, block.samples[(frames - 1) * 2 + 1], 1e-6f)
    }
}
