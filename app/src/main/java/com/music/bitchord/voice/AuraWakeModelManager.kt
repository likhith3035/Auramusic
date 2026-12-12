package com.music.bitchord.voice

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

sealed interface WakeModelState {
    data object NotDownloaded : WakeModelState
    data class Downloading(val progress: Float) : WakeModelState
    data class Ready(val modelDir: File) : WakeModelState
    data class Error(val message: String) : WakeModelState
}

/**
 * Downloads and verifies the offline Vosk small English acoustic model once into internal storage,
 * keeping the base APK free of a 40 MB model asset unless the user enables "Hey Aura" wake.
 */
class AuraWakeModelManager(context: Context) {
    private val appContext = context.applicationContext
    private val modelRoot = File(appContext.filesDir, "aura_vosk_model/en-us")
    private val readyMarker = File(modelRoot, ".ready")

    private val _state = MutableStateFlow<WakeModelState>(initialState())
    val state: StateFlow<WakeModelState> = _state.asStateFlow()

    private fun initialState(): WakeModelState =
        if (isModelInstalled()) WakeModelState.Ready(modelRoot) else WakeModelState.NotDownloaded

    fun isModelInstalled(): Boolean =
        readyMarker.isFile && File(modelRoot, "conf").isDirectory

    fun refresh() {
        if (_state.value !is WakeModelState.Downloading) {
            _state.value = initialState()
        }
    }

    suspend fun ensureModelReady(): Result<File> = withContext(Dispatchers.IO) {
        if (isModelInstalled()) {
            _state.value = WakeModelState.Ready(modelRoot)
            return@withContext Result.success(modelRoot)
        }

        val tempZip = File(appContext.cacheDir, "vosk-model-small-en-us.zip.part")
        val stagingDir = File(appContext.filesDir, "aura_vosk_model/staging")
        runCatching {
            _state.value = WakeModelState.Downloading(0f)
            val conn = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            try {
                if (conn.responseCode !in 200..299) {
                    error("Download failed (HTTP ${conn.responseCode})")
                }
                val totalBytes = conn.contentLengthLong.coerceAtLeast(0L)
                var downloadedBytes = 0L
                val buf = ByteArray(16 * 1024)
                BufferedInputStream(conn.inputStream).use { input ->
                    FileOutputStream(tempZip).use { output ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0L) {
                                _state.value = WakeModelState.Downloading(
                                    (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.92f),
                                )
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            _state.value = WakeModelState.Downloading(0.94f)
            stagingDir.deleteRecursively()
            stagingDir.mkdirs()

            val stagingCanonical = stagingDir.canonicalPath
            ZipInputStream(BufferedInputStream(tempZip.inputStream())).use { zip ->
                var entry = zip.nextEntry
                val buf = ByteArray(16 * 1024)
                while (entry != null) {
                    val stripped = entry.name.substringAfter('/', entry.name)
                    if (stripped.isNotBlank()) {
                        val outFile = File(stagingDir, stripped)
                        val outCanonical = outFile.canonicalPath
                        if (!outCanonical.startsWith(stagingCanonical + File.separator)) {
                            throw SecurityException("Invalid zip entry: ${entry.name}")
                        }
                        if (entry.isDirectory) {
                            outFile.mkdirs()
                        } else {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { out ->
                                while (true) {
                                    val count = zip.read(buf)
                                    if (count <= 0) break
                                    out.write(buf, 0, count)
                                }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }

            if (!File(stagingDir, "conf").isDirectory) {
                error("Downloaded wake model archive was incomplete.")
            }

            modelRoot.deleteRecursively()
            modelRoot.parentFile?.mkdirs()
            if (!stagingDir.renameTo(modelRoot)) {
                stagingDir.copyRecursively(modelRoot, overwrite = true)
                stagingDir.deleteRecursively()
            }
            readyMarker.writeText("ok")
            tempZip.delete()

            _state.value = WakeModelState.Ready(modelRoot)
            modelRoot
        }.onFailure { err ->
            tempZip.delete()
            stagingDir.deleteRecursively()
            _state.value = WakeModelState.Error(err.message ?: "Failed to download offline wake model.")
        }
    }

    fun deleteModel() {
        modelRoot.deleteRecursively()
        _state.value = WakeModelState.NotDownloaded
    }

    companion object {
        const val MODEL_URL = "https://alphacephei.com/vosk/models/vosk-model-small-en-us-0.15.zip"
    }
}
