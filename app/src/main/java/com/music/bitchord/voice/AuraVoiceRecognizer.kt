package com.music.bitchord.voice

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale

sealed interface VoiceSessionState {
    data object Idle : VoiceSessionState
    data class Listening(
        val partialText: String = "",
        val rmsDb: Float = 0f,
        val defaultToSearch: Boolean = false,
        val compactHud: Boolean = false,
        val promptHint: String? = null,
        val isOfflineMode: Boolean = false,
    ) : VoiceSessionState
    data class Executing(
        val transcript: String,
        val compactHud: Boolean = false,
    ) : VoiceSessionState
    data class Feedback(
        val message: String,
        val isError: Boolean = false,
        val compactHud: Boolean = false,
    ) : VoiceSessionState
}

/**
 * Manages inline Android speech capture with automatic on-device Vosk offline fallback
 * (for Airplane mode, poor connectivity, or devices without Google Speech Services) and system UI fallback.
 */
class AuraVoiceRecognizer(
    private val context: Context,
    private val onTranscriptReady: (transcript: String, defaultToSearch: Boolean) -> Unit,
    private val onFallbackToSystemSheet: (defaultToSearch: Boolean) -> Unit,
    private val onSessionAborted: () -> Unit,
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private var offlineRecognizer: AuraOfflineVoiceRecognizer? = null

    private var activeDefaultToSearch = false
    private var activeCompactHud = false
    private var activePromptHint: String? = null
    private var activeOfflineModelDir: File? = null

    private val _state = MutableStateFlow<VoiceSessionState>(VoiceSessionState.Idle)
    val state: StateFlow<VoiceSessionState> = _state.asStateFlow()

    val isCurrentSessionCompact: Boolean get() = activeCompactHud

    fun isInlineAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(appContext)

    fun startInline(
        defaultToSearch: Boolean,
        compactHud: Boolean = false,
        promptHint: String? = null,
        offlineModelDir: File? = null,
    ) {
        activeDefaultToSearch = defaultToSearch
        activeCompactHud = compactHud
        activePromptHint = promptHint
        activeOfflineModelDir = offlineModelDir

        val online = hasInternetConnection()
        if (!online && offlineModelDir != null) {
            startOfflineCapture(offlineModelDir)
            return
        }

        if (!isInlineAvailable()) {
            if (offlineModelDir != null) {
                startOfflineCapture(offlineModelDir)
            } else {
                _state.value = VoiceSessionState.Idle
                onFallbackToSystemSheet(defaultToSearch)
            }
            return
        }

        destroyRecognizers()
        val instance = runCatching { SpeechRecognizer.createSpeechRecognizer(appContext) }.getOrNull()
        if (instance == null) {
            if (offlineModelDir != null) {
                startOfflineCapture(offlineModelDir)
            } else {
                _state.value = VoiceSessionState.Idle
                onFallbackToSystemSheet(defaultToSearch)
            }
            return
        }

        recognizer = instance
        instance.setRecognitionListener(listener)
        _state.value = VoiceSessionState.Listening(
            defaultToSearch = defaultToSearch,
            compactHud = compactHud,
            promptHint = promptHint,
            isOfflineMode = false,
        )

        val intent = buildSpeechIntent(defaultToSearch)
        runCatching { instance.startListening(intent) }.onFailure {
            destroyRecognizers()
            if (offlineModelDir != null) {
                startOfflineCapture(offlineModelDir)
            } else {
                _state.value = VoiceSessionState.Idle
                onFallbackToSystemSheet(defaultToSearch)
            }
        }
    }

    private fun startOfflineCapture(modelDir: File) {
        destroyRecognizers()
        _state.value = VoiceSessionState.Listening(
            defaultToSearch = activeDefaultToSearch,
            compactHud = activeCompactHud,
            promptHint = activePromptHint,
            isOfflineMode = true,
        )
        val offline = AuraOfflineVoiceRecognizer(
            onPartialResult = { partial, rmsDb ->
                val cur = _state.value
                if (cur is VoiceSessionState.Listening) {
                    _state.value = cur.copy(
                        partialText = partial.ifEmpty { cur.partialText },
                        rmsDb = rmsDb,
                    )
                }
            },
            onResult = { transcript ->
                offlineRecognizer = null
                _state.value = VoiceSessionState.Executing(transcript, compactHud = activeCompactHud)
                onTranscriptReady(transcript, activeDefaultToSearch)
            },
            onError = { message ->
                offlineRecognizer = null
                _state.value = VoiceSessionState.Feedback(
                    message = message,
                    isError = true,
                    compactHud = activeCompactHud,
                )
                onSessionAborted()
            },
        )
        offlineRecognizer = offline
        offline.start(modelDir)
    }

    fun showOneBreathListeningProgress(partial: String, rmsDb: Float) {
        activeCompactHud = true
        activeDefaultToSearch = false
        _state.value = VoiceSessionState.Listening(
            partialText = partial,
            rmsDb = rmsDb,
            defaultToSearch = false,
            compactHud = true,
            promptHint = null,
            isOfflineMode = true,
        )
    }

    fun stopListening() {
        recognizer?.stopListening()
        offlineRecognizer?.stopAndFinish()
    }

    fun cancel() {
        destroyRecognizers()
        _state.value = VoiceSessionState.Idle
        onSessionAborted()
    }

    fun showFeedback(
        message: String,
        isError: Boolean = false,
        compactHud: Boolean = activeCompactHud,
    ) {
        activeCompactHud = compactHud
        _state.value = VoiceSessionState.Feedback(
            message = message,
            isError = isError,
            compactHud = compactHud,
        )
    }

    fun showExecuting(transcript: String, compactHud: Boolean = activeCompactHud) {
        activeCompactHud = compactHud
        _state.value = VoiceSessionState.Executing(transcript, compactHud = compactHud)
    }

    fun dismiss() {
        destroyRecognizers()
        _state.value = VoiceSessionState.Idle
    }

    fun release() {
        destroyRecognizers()
        _state.value = VoiceSessionState.Idle
    }

    private fun destroyRecognizers() {
        recognizer?.setRecognitionListener(null)
        runCatching { recognizer?.destroy() }
        recognizer = null
        offlineRecognizer?.cancel()
        offlineRecognizer = null
    }

    private fun hasInternetConnection(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = VoiceSessionState.Listening(
                defaultToSearch = activeDefaultToSearch,
                compactHud = activeCompactHud,
                promptHint = activePromptHint,
                isOfflineMode = false,
            )
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            val current = _state.value
            if (current is VoiceSessionState.Listening) {
                _state.value = current.copy(rmsDb = rmsdB)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            destroyRecognizers()
            val canOfflineFallback = activeOfflineModelDir != null && (
                error == SpeechRecognizer.ERROR_NETWORK ||
                    error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_SERVER ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                )
            if (canOfflineFallback) {
                startOfflineCapture(activeOfflineModelDir!!)
                return
            }
            if (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_SERVER) {
                _state.value = VoiceSessionState.Idle
                onFallbackToSystemSheet(activeDefaultToSearch)
                return
            }
            val msg = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Microphone audio could not be recorded."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Check your connection or enable offline \"Hey Aura\" engine."
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                    "Didn't catch that. Tap mic to try again."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "Microphone permission is required."
                else -> "Speech recognition unavailable."
            }
            _state.value = VoiceSessionState.Feedback(msg, isError = true, compactHud = activeCompactHud)
            onSessionAborted()
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val best = matches?.firstOrNull()?.trim().orEmpty()
            destroyRecognizers()
            if (best.isBlank()) {
                _state.value = VoiceSessionState.Feedback(
                    "Didn't catch any speech.",
                    isError = true,
                    compactHud = activeCompactHud,
                )
                onSessionAborted()
            } else {
                _state.value = VoiceSessionState.Executing(best, compactHud = activeCompactHud)
                onTranscriptReady(best, activeDefaultToSearch)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            val current = _state.value
            if (partial.isNotEmpty() && current is VoiceSessionState.Listening) {
                _state.value = current.copy(partialText = partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    companion object {
        fun buildSpeechIntent(defaultToSearch: Boolean): Intent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    if (defaultToSearch) {
                        RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH
                    } else {
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    },
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    if (defaultToSearch) "Say a song, artist, or command" else "Listening for music command...",
                )
            }
    }
}
