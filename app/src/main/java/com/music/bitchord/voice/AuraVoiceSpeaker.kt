package com.music.bitchord.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

/**
 * Speaks brief playback confirmations over ducked audio focus without blocking player controls.
 */
class AuraVoiceSpeaker(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingText: String? = null
    private var activeFocusRequest: AudioFocusRequest? = null

    private val speechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANT)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    fun speak(message: String) {
        val text = message.trim()
        if (text.isEmpty()) return

        ensureInitialized()
        if (!ready) {
            pendingText = text
            return
        }
        dispatchUtterance(text)
    }

    fun stop() {
        pendingText = null
        tts?.stop()
        abandonDuckFocus()
    }

    fun release() {
        stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    private fun ensureInitialized() {
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val langStatus = engine.setLanguage(Locale.getDefault())
                ready = langStatus != TextToSpeech.LANG_MISSING_DATA &&
                    langStatus != TextToSpeech.LANG_NOT_SUPPORTED
                if (ready) {
                    engine.setAudioAttributes(speechAttributes)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) = abandonDuckFocus()
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) = abandonDuckFocus()
                        override fun onError(utteranceId: String?, errorCode: Int) = abandonDuckFocus()
                    })
                    pendingText?.let { queued ->
                        pendingText = null
                        dispatchUtterance(queued)
                    }
                }
            }
        }
    }

    private fun dispatchUtterance(text: String) {
        requestDuckFocus()
        val id = UUID.randomUUID().toString()
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
    }

    private fun requestDuckFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(speechAttributes)
                .build()
            activeFocusRequest = req
            audioManager.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
            )
        }
    }

    private fun abandonDuckFocus() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            activeFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            activeFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            audioManager.abandonAudioFocus(null)
        }
    }
}
