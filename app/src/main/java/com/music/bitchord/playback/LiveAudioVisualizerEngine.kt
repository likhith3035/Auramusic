package com.music.bitchord.playback

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import android.util.Log
import androidx.core.content.ContextCompat
import com.music.bitchord.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow

/**
 * Pure FFT-to-band log-binning math, extracted for JVM unit tests and Android FFT callbacks.
 */
internal fun binFftBytesToBands(
    fft: ByteArray,
    bandCount: Int = 16,
    previous: FloatArray? = null,
    smoothing: Float = 0.42f,
): FloatArray {
    val out = FloatArray(bandCount)
    if (fft.size < 4 || bandCount <= 0) return out
    val usableBins = (fft.size / 2) - 1
    if (usableBins <= 1) return out

    for (band in 0 until bandCount) {
        val loFrac = (band.toDouble() / bandCount).pow(1.65)
        val hiFrac = ((band + 1).toDouble() / bandCount).pow(1.65)
        val loIdx = (loFrac * usableBins).toInt().coerceIn(1, usableBins - 1)
        val hiIdx = (hiFrac * usableBins).toInt().coerceIn(loIdx + 1, usableBins)

        var magSum = 0.0
        var count = 0
        for (bin in loIdx until hiIdx) {
            val reIdx = bin * 2
            val imIdx = bin * 2 + 1
            if (imIdx >= fft.size) break
            val re = fft[reIdx].toDouble()
            val im = fft[imIdx].toDouble()
            magSum += hypot(re, im)
            count++
        }
        val avgMag = if (count > 0) magSum / count else 0.0
        val db = if (avgMag > 0.5) (ln(1.0 + avgMag) / ln(128.0)) else 0.0
        val target = db.toFloat().coerceIn(0f, 1f)
        val prev = previous?.getOrNull(band) ?: 0f
        out[band] = (prev * smoothing + target * (1f - smoothing)).coerceIn(0f, 1f)
    }
    return out
}

/**
 * Attaches Android's [Visualizer] to ExoPlayer's audio session ID when active + permitted,
 * streaming 16 smoothed frequency bands for NowPlaying's dot-matrix spectrum view.
 */
class LiveAudioVisualizerEngine(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _active = MutableStateFlow(false)
    private val _bands = MutableStateFlow<List<Float>>(emptyList())
    val bands: StateFlow<List<Float>> = _bands.asStateFlow()

    private var visualizer: Visualizer? = null
    private var attachedSessionId: Int = 0
    private var prevLevels = FloatArray(16)
    private var collectorJob: Job? = null

    init {
        collectorJob = scope.launch {
            combine(
                _active,
                AppSettings.liveVisualizerEnabled,
                AppSettings.audioSessionId,
            ) { active, enabled, sessionId ->
                Triple(active && enabled, sessionId, hasRecordAudioPermission())
            }.collect { (shouldCapture, sessionId, permitted) ->
                if (!shouldCapture || !permitted || sessionId <= 0) {
                    releasePlatformVisualizer()
                    if (!shouldCapture) _bands.value = emptyList()
                } else if (attachedSessionId != sessionId || visualizer == null) {
                    attachPlatformVisualizer(sessionId)
                }
            }
        }
    }

    fun setActive(active: Boolean) {
        _active.value = active
        if (!active) {
            releasePlatformVisualizer()
            _bands.value = emptyList()
        }
    }

    private fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

    private fun attachPlatformVisualizer(sessionId: Int) {
        releasePlatformVisualizer()
        runCatching {
            val captureSize = Visualizer.getCaptureSizeRange().let { range ->
                128.coerceIn(range[0], range[1])
            }
            val instance = Visualizer(sessionId).apply {
                this.captureSize = captureSize
                setDataCaptureListener(
                    object : Visualizer.OnDataCaptureListener {
                        override fun onWaveFormDataCapture(
                            visualizer: Visualizer?,
                            waveform: ByteArray?,
                            samplingRate: Int,
                        ) = Unit

                        override fun onFftDataCapture(
                            visualizer: Visualizer?,
                            fft: ByteArray?,
                            samplingRate: Int,
                        ) {
                            if (fft == null || !_active.value) return
                            val next = binFftBytesToBands(fft, bandCount = 16, previous = prevLevels)
                            prevLevels = next
                            // If audio driver delivers all zeros (e.g. offloaded pipeline), keep empty so UI uses deterministic envelope.
                            if (next.any { it > 0.02f }) {
                                _bands.value = next.toList()
                            }
                        }
                    },
                    (Visualizer.getMaxCaptureRate() / 2).coerceAtLeast(8_000),
                    false,
                    true,
                )
                enabled = true
            }
            visualizer = instance
            attachedSessionId = sessionId
        }.onFailure { err ->
            Log.d(TAG, "Visualizer unavailable on session $sessionId, using fallback envelope", err)
            releasePlatformVisualizer()
        }
    }

    private fun releasePlatformVisualizer() {
        runCatching {
            visualizer?.enabled = false
            visualizer?.release()
        }
        visualizer = null
        attachedSessionId = 0
    }

    companion object {
        private const val TAG = "LiveAudioVisualizer"
    }
}
