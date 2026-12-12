package com.music.bitchord.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.ToneGenerator
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Offline "Hey Aura" wake-word spotter built on Vosk grammar-constrained recognition paired with
 * hardware AcousticEchoCanceler. Supports both pause-then-speak (wake chime + HUD/SpeechRecognizer)
 * and zero-pause one-breath commands (e.g., "Hey Aura skip this song").
 */
class AuraWakeWordDetector(
    private val context: Context,
    private val onWakeDetected: () -> Unit,
    private val onOneBreathProgress: ((partial: String, rmsDb: Float) -> Unit)? = null,
    private val onOneBreathCommand: ((commandText: String) -> Unit)? = null,
    private val onError: (String) -> Unit,
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)

    @Volatile
    private var workerThread: Thread? = null

    @Volatile
    private var lastTriggerAtMs: Long = 0L

    val isActive: Boolean get() = running.get()

    @SuppressLint("MissingPermission")
    fun start(modelDir: File) {
        if (running.getAndSet(true)) return

        val thread = Thread({
            var audioRecord: AudioRecord? = null
            var aec: AcousticEchoCanceler? = null
            var ns: NoiseSuppressor? = null
            var wakeRecognizer: Recognizer? = null
            var commandRecognizer: Recognizer? = null
            var wakeOnlyTriggered = false
            var oneBreathResult: String? = null

            try {
                val model: Model = AuraVoskEngine.getOrLoadModel(modelDir)
                wakeRecognizer = Recognizer(model, SAMPLE_RATE_HZ.toFloat(), WAKE_GRAMMAR_JSON).apply {
                    setWords(false)
                }

                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE_HZ,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(BUFFER_SIZE_BYTES)

                audioRecord = AuraVoskEngine.openBestAudioRecord(SAMPLE_RATE_HZ, minBuf)
                if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                    throw IllegalStateException("Microphone input could not initialize.")
                }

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

                while (running.get()) {
                    if (isCallInProgress()) {
                        Thread.sleep(250L)
                        continue
                    }

                    val read = audioRecord.read(shortBuf, 0, shortBuf.size)
                    if (read <= 0) continue

                    val completed = wakeRecognizer.acceptWaveForm(shortBuf, read)
                    val jsonText = if (completed) wakeRecognizer.result else wakeRecognizer.partialResult
                    val field = if (completed) "text" else "partial"
                    val heard = AuraVoskEngine.extractVoskText(jsonText, field).lowercase()

                    if (isWakeMatch(heard)) {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastTriggerAtMs > COOLDOWN_MS) {
                            lastTriggerAtMs = now
                            Log.d(TAG, "Wake word heard: '$heard'")

                            val tailCommand = captureOneBreathContinuation(
                                model = model,
                                audioRecord = audioRecord,
                                shortBuf = shortBuf,
                                onRecognizerCreated = { commandRecognizer = it },
                            )
                            if (tailCommand != null) {
                                oneBreathResult = tailCommand
                            } else if (running.get()) {
                                wakeOnlyTriggered = true
                            }
                            running.set(false)
                            break
                        } else {
                            wakeRecognizer.reset()
                        }
                    }
                }
            } catch (err: Throwable) {
                if (running.get()) {
                    Log.w(TAG, "Wake word loop stopped: ${err.message}")
                    running.set(false)
                    mainHandler.post { onError(err.message ?: "Wake listener failed.") }
                }
            } finally {
                runCatching { aec?.release() }
                runCatching { ns?.release() }
                runCatching { audioRecord?.stop() }
                runCatching { audioRecord?.release() }
                runCatching { wakeRecognizer?.close() }
                runCatching { commandRecognizer?.close() }
            }

            when {
                !oneBreathResult.isNullOrBlank() -> {
                    val cmd = oneBreathResult!!
                    playWakeChime()
                    mainHandler.post {
                        onOneBreathCommand?.invoke(cmd) ?: onWakeDetected()
                    }
                }
                wakeOnlyTriggered -> {
                    playWakeChime()
                    // Brief settle after releasing AudioRecord so command SpeechRecognizer acquires the mic cleanly.
                    mainHandler.postDelayed({ onWakeDetected() }, 80L)
                }
            }
        }, "AuraWakeSpotter")

        workerThread = thread
        thread.start()
    }

    /**
     * Checks up to [ONE_BREATH_PROBE_MS] right after the wake phrase. If the user keeps speaking
     * in the same breath (e.g. "Hey Aura skip this song"), continues capturing cleanly in the same
     * AudioRecord stream; if silent, returns null so full SpeechRecognizer opens right away.
     */
    private fun captureOneBreathContinuation(
        model: Model,
        audioRecord: AudioRecord,
        shortBuf: ShortArray,
        onRecognizerCreated: (Recognizer) -> Unit,
    ): String? {
        if (onOneBreathCommand == null) return null

        val probeStart = SystemClock.elapsedRealtime()
        val openRec = Recognizer(model, SAMPLE_RATE_HZ.toFloat()).apply { setWords(false) }
        onRecognizerCreated(openRec)

        var detectedContinuation = false
        var lastChangeAt = probeStart
        var latestText = ""

        while (running.get()) {
            val now = SystemClock.elapsedRealtime()
            val read = audioRecord.read(shortBuf, 0, shortBuf.size)
            if (read <= 0) continue

            val rmsDb = AuraVoskEngine.computeRmsDb(shortBuf, read)
            val finalized = openRec.acceptWaveForm(shortBuf, read)
            val raw = if (finalized) {
                AuraVoskEngine.extractVoskText(openRec.result, "text")
            } else {
                AuraVoskEngine.extractVoskText(openRec.partialResult, "partial")
            }
            val cleaned = stripWakeWords(raw)

            if (!detectedContinuation) {
                if (cleaned.length >= 2) {
                    detectedContinuation = true
                    latestText = cleaned
                    lastChangeAt = now
                    mainHandler.post { onOneBreathProgress?.invoke(cleaned, rmsDb) }
                } else if (now - probeStart > ONE_BREATH_PROBE_MS) {
                    // User paused after saying "Hey Aura" -> switch to crisp chime + full recognizer.
                    return null
                }
            } else {
                if (cleaned.isNotBlank() && cleaned != latestText) {
                    latestText = cleaned
                    lastChangeAt = now
                }
                mainHandler.post { onOneBreathProgress?.invoke(latestText, rmsDb) }

                if (finalized && latestText.isNotBlank()) break
                if (now - lastChangeAt > ONE_BREATH_SILENCE_MS) {
                    val flushed = stripWakeWords(AuraVoskEngine.extractVoskText(openRec.finalResult, "text"))
                    if (flushed.isNotBlank()) latestText = flushed
                    break
                }
                if (now - probeStart > ONE_BREATH_MAX_MS) break
            }
        }

        return latestText.takeIf { detectedContinuation && it.isNotBlank() }
    }

    private fun isCallInProgress(): Boolean =
        when (audioManager.mode) {
            AudioManager.MODE_IN_CALL,
            AudioManager.MODE_IN_COMMUNICATION,
            AudioManager.MODE_RINGTONE -> true
            else -> false
        }

    fun stop() {
        running.set(false)
        workerThread?.interrupt()
        workerThread = null
    }

    fun release() {
        stop()
    }

    private fun playWakeChime() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 65)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
            mainHandler.postDelayed({ runCatching { tone.release() } }, 250L)
        }
    }

    companion object {
        private const val TAG = "AuraWake"
        private const val SAMPLE_RATE_HZ = 16_000
        private const val CHUNK_SAMPLES = 2_000
        private const val BUFFER_SIZE_BYTES = 8_192
        private const val COOLDOWN_MS = 2_500L
        private const val ONE_BREATH_PROBE_MS = 380L
        private const val ONE_BREATH_SILENCE_MS = 800L
        private const val ONE_BREATH_MAX_MS = 5_500L

        private const val WAKE_GRAMMAR_JSON = """["hey aura", "aura music", "ok aura", "[unk]"]"""

        internal fun isWakeMatch(heard: String): Boolean {
            if (heard.isBlank()) return false
            val words = heard.split(' ').filter { it.isNotBlank() }
            return ("hey" in words && "aura" in words) ||
                ("ok" in words && "aura" in words) ||
                ("aura" in words && "music" in words)
        }

        internal fun stripWakeWords(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            return trimmed
                .replace(Regex("""^(?:hey\s+aura|ok\s+aura|aura\s+music)\b[\s,]*""", RegexOption.IGNORE_CASE), "")
                .trim()
        }
    }
}
