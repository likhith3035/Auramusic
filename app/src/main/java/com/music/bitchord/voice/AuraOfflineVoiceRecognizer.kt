package com.music.bitchord.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Shared thread-safe holder for the Vosk acoustic [Model] plus an offline speech-to-text capture loop
 * used automatically when Google Speech Services or an internet connection is unavailable.
 */
object AuraVoskEngine {
    private val modelLock = Any()

    @Volatile
    private var cachedDir: File? = null

    @Volatile
    private var cachedModel: Model? = null

    fun getOrLoadModel(modelDir: File): Model = synchronized(modelLock) {
        val existing = cachedModel
        if (existing != null && cachedDir == modelDir) {
            return existing
        }
        runCatching { existing?.close() }
        val created = Model(modelDir.absolutePath)
        cachedModel = created
        cachedDir = modelDir
        return created
    }

    fun releaseModel() = synchronized(modelLock) {
        runCatching { cachedModel?.close() }
        cachedModel = null
        cachedDir = null
    }

    internal fun computeRmsDb(samples: ShortArray, count: Int): Float {
        if (count <= 0) return -2f
        var sumSq = 0.0
        for (i in 0 until count) {
            val s = samples[i].toDouble()
            sumSq += s * s
        }
        val rms = sqrt(sumSq / count).coerceAtLeast(1.0)
        // Map typical mic PCM RMS (~50..12000) into Android SpeechRecognizer's ~ -2..10 dB band.
        val db = (20.0 * log10(rms / 32768.0) + 50.0) * 0.25
        return db.toFloat().coerceIn(-2f, 10f)
    }

    internal fun extractVoskText(rawJson: String?, key: String): String {
        if (rawJson.isNullOrBlank()) return ""
        return runCatching { JSONObject(rawJson).optString(key, "").trim() }
            .getOrDefault("")
    }

    @SuppressLint("MissingPermission")
    internal fun openBestAudioRecord(sampleRateHz: Int, bufferBytes: Int): AudioRecord? {
        val sources = listOf(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )
        for (source in sources) {
            val record = runCatching {
                AudioRecord(
                    source,
                    sampleRateHz,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes,
                )
            }.getOrNull()
            if (record != null && record.state == AudioRecord.STATE_INITIALIZED) {
                return record
            }
            runCatching { record?.release() }
        }
        return null
    }
}

class AuraOfflineVoiceRecognizer(
    private val onPartialResult: (partial: String, rmsDb: Float) -> Unit,
    private val onResult: (transcript: String) -> Unit,
    private val onError: (message: String) -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val capturing = AtomicBoolean(false)

    @Volatile
    private var captureThread: Thread? = null

    @SuppressLint("MissingPermission")
    fun start(modelDir: File) {
        if (capturing.getAndSet(true)) return

        val thread = Thread({
            var audioRecord: AudioRecord? = null
            var aec: AcousticEchoCanceler? = null
            var ns: NoiseSuppressor? = null
            var recognizer: Recognizer? = null
            var emitted = false

            try {
                val model = AuraVoskEngine.getOrLoadModel(modelDir)
                recognizer = Recognizer(model, SAMPLE_RATE_HZ.toFloat())
                recognizer.setWords(false)

                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(BUFFER_BYTES)

                audioRecord = AuraVoskEngine.openBestAudioRecord(SAMPLE_RATE_HZ, minBuf)
                    ?: throw IllegalStateException("Microphone could not initialize for offline speech.")

                if (AcousticEchoCanceler.isAvailable()) {
                    aec = runCatching {
                        AcousticEchoCanceler.create(audioRecord.audioSessionId)?.apply { enabled = true }
                    }.getOrNull()
                }
                if (NoiseSuppressor.isAvailable()) {
                    ns = runCatching {
                        NoiseSuppressor.create(audioRecord.audioSessionId)?.apply { enabled = true }
                    }.getOrNull()
                }

                audioRecord.startRecording()
                val shortBuf = ShortArray(CHUNK_SAMPLES)
                val startedAt = SystemClock.elapsedRealtime()
                var lastSpeechChangeAt = startedAt
                var latestTranscript = ""

                while (capturing.get()) {
                    val now = SystemClock.elapsedRealtime()
                    if (now - startedAt > MAX_CAPTURE_MS) break

                    val read = audioRecord.read(shortBuf, 0, shortBuf.size)
                    if (read <= 0) continue

                    val rmsDb = AuraVoskEngine.computeRmsDb(shortBuf, read)
                    val finalized = recognizer.acceptWaveForm(shortBuf, read)
                    val currentText = if (finalized) {
                        AuraVoskEngine.extractVoskText(recognizer.result, "text")
                    } else {
                        AuraVoskEngine.extractVoskText(recognizer.partialResult, "partial")
                    }

                    if (currentText.isNotBlank() && currentText != latestTranscript) {
                        latestTranscript = currentText
                        lastSpeechChangeAt = now
                        mainHandler.post { onPartialResult(latestTranscript, rmsDb) }
                    } else {
                        mainHandler.post { onPartialResult(latestTranscript, rmsDb) }
                    }

                    if (finalized && latestTranscript.isNotBlank()) {
                        emitted = true
                        break
                    }
                    if (latestTranscript.isNotBlank() && now - lastSpeechChangeAt > ENDPOINT_SILENCE_MS) {
                        val flushed = AuraVoskEngine.extractVoskText(recognizer.finalResult, "text")
                        if (flushed.isNotBlank()) latestTranscript = flushed
                        emitted = latestTranscript.isNotBlank()
                        break
                    }
                    if (latestTranscript.isBlank() && now - startedAt > NO_SPEECH_TIMEOUT_MS) {
                        break
                    }
                }

                if (!emitted && latestTranscript.isBlank() && capturing.get()) {
                    val finalFlush = runCatching {
                        AuraVoskEngine.extractVoskText(recognizer.finalResult, "text")
                    }.getOrDefault("")
                    if (finalFlush.isNotBlank()) {
                        latestTranscript = finalFlush
                        emitted = true
                    }
                } else if (!emitted && latestTranscript.isNotBlank() && !capturing.get()) {
                    // User tapped Stop mid-utterance -> deliver what was already captured.
                    val flushed = runCatching {
                        AuraVoskEngine.extractVoskText(recognizer.finalResult, "text")
                    }.getOrDefault("")
                    if (flushed.isNotBlank()) latestTranscript = flushed
                    emitted = true
                }

                capturing.set(false)
                val delivered = latestTranscript.trim()
                if (emitted && delivered.isNotBlank()) {
                    mainHandler.post { onResult(delivered) }
                } else {
                    mainHandler.post { onError("Didn't catch that. Tap mic to try again.") }
                }
            } catch (err: Throwable) {
                if (capturing.getAndSet(false)) {
                    mainHandler.post { onError(err.message ?: "Offline speech capture failed.") }
                }
            } finally {
                runCatching { aec?.release() }
                runCatching { ns?.release() }
                runCatching { audioRecord?.stop() }
                runCatching { audioRecord?.release() }
                runCatching { recognizer?.close() }
            }
        }, "AuraOfflineVoice")

        captureThread = thread
        thread.start()
    }

    fun stopAndFinish() {
        capturing.set(false)
    }

    fun cancel() {
        capturing.set(false)
        captureThread?.interrupt()
        captureThread = null
    }

    companion object {
        private const val SAMPLE_RATE_HZ = 16_000
        private const val CHUNK_SAMPLES = 1_600
        private const val BUFFER_BYTES = 8_192
        private const val MAX_CAPTURE_MS = 7_500L
        private const val ENDPOINT_SILENCE_MS = 1_050L
        private const val NO_SPEECH_TIMEOUT_MS = 4_200L
    }
}
