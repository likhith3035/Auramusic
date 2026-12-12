package com.music.bitchord.playback.dj

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural PCM one-shot DJ drop sampler.
 * Generates punchy studio drops/risers in memory using [AudioTrack] without external sound assets.
 */
internal object DjOneShotSampler {

    const val PAD_SUB_DROP = "sub_drop"
    const val PAD_RISER = "riser"
    const val PAD_HORN = "horn"
    const val PAD_CLAP = "clap"

    private const val SAMPLE_RATE = 44_100
    private val pcmCache = HashMap<String, ShortArray>(4)

    fun trigger(padId: String, scope: CoroutineScope) {
        scope.launch(Dispatchers.Default) {
            val samples = pcmCache.getOrPut(padId) { generatePcm(padId) }
            playPcm(samples)
        }
    }

    internal fun generatePcm(padId: String): ShortArray = when (padId) {
        PAD_SUB_DROP -> synthesizeSubDrop()
        PAD_RISER -> synthesizeRiser()
        PAD_HORN -> synthesizeHorn()
        else -> synthesizeImpactClap()
    }

    private fun synthesizeSubDrop(): ShortArray {
        val count = (SAMPLE_RATE * 0.95f).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 115.0 * exp(-t * 2.6) + 34.0
            val env = exp(-t * 3.4) * minOf(1.0, t / 0.008)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val s = sin(phase) * env * 0.88
            out[i] = (s.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthesizeRiser(): ShortArray {
        val count = (SAMPLE_RATE * 1.15f).toInt()
        val out = ShortArray(count)
        val rng = Random(42)
        var phase = 0.0
        var lp = 0.0
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val env = progress * progress * (if (progress > 0.94) (1.0 - progress) / 0.06 else 1.0)
            val sweepFreq = 180.0 + progress * progress * 2400.0
            phase += 2.0 * PI * sweepFreq / SAMPLE_RATE
            val white = rng.nextDouble(-1.0, 1.0)
            lp += (0.04 + progress * 0.45) * (white - lp)
            val s = (lp * 0.55 + sin(phase) * 0.35) * env
            out[i] = (s.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthesizeHorn(): ShortArray {
        val count = (SAMPLE_RATE * 0.52f).toInt()
        val out = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        var p3 = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = minOf(1.0, t / 0.015)
            val tail = if (t > 0.35) exp(-(t - 0.35) * 14.0) else 1.0
            val env = attack * tail * 0.7
            val vib = 1.0 + 0.008 * sin(2.0 * PI * 9.0 * t)
            p1 += 2.0 * PI * (440.0 * vib) / SAMPLE_RATE
            p2 += 2.0 * PI * (554.37 * vib) / SAMPLE_RATE
            p3 += 2.0 * PI * (659.25 * vib) / SAMPLE_RATE
            val chord = (sin(p1) + 0.65 * sin(p1 * 2.0) + sin(p2) + sin(p3)) / 3.4
            out[i] = (chord * env).coerceIn(-1.0, 1.0).times(32767.0).toInt().toShort()
        }
        return out
    }

    private fun synthesizeImpactClap(): ShortArray {
        val count = (SAMPLE_RATE * 0.34f).toInt()
        val out = ShortArray(count)
        val rng = Random(99)
        var hp = 0.0
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val burst = if (t < 0.045 && (i / 480) % 2 == 0) 1.0 else exp(-t * 18.0)
            val white = rng.nextDouble(-1.0, 1.0)
            hp = 0.85 * (hp + white - prev)
            prev = white
            val s = hp * burst * 0.82
            out[i] = (s.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
        val byteCount = samples.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val bufferSize = maxOf(byteCount, minBuf)
        val track = runCatching {
            AudioTrack(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
                bufferSize,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE,
            )
        }.getOrNull() ?: return

        runCatching {
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((samples.size * 1000L / SAMPLE_RATE) + 40L)
        }
        runCatching {
            track.stop()
            track.release()
        }
    }
}
