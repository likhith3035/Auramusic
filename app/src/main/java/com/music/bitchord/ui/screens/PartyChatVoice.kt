package com.music.bitchord.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

private const val MAX_VOICE_NOTE_MS = 12_000L
private const val MIN_VOICE_NOTE_MS = 450L
private const val WAVEFORM_BAR_COUNT = 18

private class ActiveVoiceRecorder(
    private val recorder: MediaRecorder,
    val outputFile: File,
    val startedAtMs: Long,
) {
    val samples = ArrayList<Int>(48)

    fun sampleAmplitude() {
        val raw = runCatching { recorder.maxAmplitude }.getOrDefault(0)
        val norm = ((raw / 18_000f) * 90f + 10f).toInt().coerceIn(8, 100)
        samples.add(norm)
    }

    fun stopAndEncode(): Pair<Long, String>? {
        val elapsedMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
        runCatching { recorder.stop() }
        runCatching { recorder.release() }
        if (elapsedMs < MIN_VOICE_NOTE_MS || !outputFile.exists() || outputFile.length() <= 128L) {
            runCatching { outputFile.delete() }
            return null
        }
        val encoded = runCatching {
            val bytes = outputFile.readBytes()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
        runCatching { outputFile.delete() }
        if (encoded.isNullOrBlank()) return null
        return elapsedMs to encoded
    }

    fun cancel() {
        runCatching { recorder.stop() }
        runCatching { recorder.release() }
        runCatching { outputFile.delete() }
    }
}

private fun startPlatformRecorder(context: Context): ActiveVoiceRecorder? {
    val file = File(context.cacheDir, "jam_rec_${System.currentTimeMillis()}.m4a")
    val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
    } else {
        @Suppress("DEPRECATION")
        MediaRecorder()
    }
    return runCatching {
        recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        recorder.setAudioSamplingRate(22_050)
        recorder.setAudioEncodingBitRate(16_000)
        recorder.setAudioChannels(1)
        recorder.setOutputFile(file.absolutePath)
        recorder.prepare()
        recorder.start()
        ActiveVoiceRecorder(recorder, file, System.currentTimeMillis())
    }.onFailure {
        runCatching { recorder.release() }
        runCatching { file.delete() }
    }.getOrNull()
}

private fun quantizeWaveform(samples: List<Int>, bars: Int = WAVEFORM_BAR_COUNT): List<Int> {
    if (samples.isEmpty()) return List(bars) { 28 + (it % 4) * 14 }
    if (samples.size <= bars) {
        return List(bars) { idx -> samples[(idx * samples.size) / bars] }
    }
    return List(bars) { idx ->
        val start = (idx * samples.size) / bars
        val end = (((idx + 1) * samples.size) / bars).coerceAtLeast(start + 1).coerceAtMost(samples.size)
        samples.subList(start, end).average().toInt().coerceIn(10, 100)
    }
}

/**
 * Compact status pill rendered above the Jam Chat composer while holding the Mic button.
 */
@Composable
fun JamVoiceRecordingBanner(
    recording: Boolean,
    elapsedMs: Long,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = recording,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            color = Color(0xFF2B1216),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF4D67)),
                )
                Text(
                    text = "Recording ${PartyChatCodec.formatTimestampMs(elapsedMs)} / 0:12 • Release to send",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Hold-to-record microphone trigger sized for the composer action slot.
 */
@Composable
fun JamVoiceMicControl(
    onRecordingStateChange: (recording: Boolean, elapsedMs: Long) -> Unit,
    onSendVoiceNote: (PartyVoicePayload) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeRecorder by remember { mutableStateOf<ActiveVoiceRecorder?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        Toast.makeText(
            context,
            if (granted) "Mic ready — hold the mic icon to send a voice note" else "Microphone permission required for voice notes",
            Toast.LENGTH_SHORT,
        ).show()
    }

    LaunchedEffect(isRecording) {
        if (!isRecording) {
            onRecordingStateChange(false, 0L)
            return@LaunchedEffect
        }
        while (isRecording) {
            val rec = activeRecorder ?: break
            rec.sampleAmplitude()
            elapsedMs = System.currentTimeMillis() - rec.startedAtMs
            onRecordingStateChange(true, elapsedMs)
            if (elapsedMs >= MAX_VOICE_NOTE_MS) {
                isRecording = false
                val finished = rec
                activeRecorder = null
                onRecordingStateChange(false, 0L)
                val samples = finished.samples.toList()
                scope.launch {
                    val result = withContext(Dispatchers.IO) { finished.stopAndEncode() }
                    if (result != null) {
                        onSendVoiceNote(
                            PartyVoicePayload(
                                durationMs = result.first,
                                audioBase64 = result.second,
                                waveform = quantizeWaveform(samples),
                            ),
                        )
                    }
                }
                break
            }
            delay(75L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeRecorder?.cancel()
            activeRecorder = null
        }
    }

    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(
                if (isRecording) Color(0xFFFF4D67) else MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            return@detectTapGestures
                        }

                        val started = startPlatformRecorder(context)
                        if (started == null) {
                            Toast.makeText(context, "Could not access microphone", Toast.LENGTH_SHORT).show()
                            return@detectTapGestures
                        }
                        activeRecorder = started
                        elapsedMs = 0L
                        isRecording = true

                        try {
                            tryAwaitRelease()
                        } finally {
                            val current = activeRecorder
                            if (current === started) {
                                isRecording = false
                                activeRecorder = null
                                onRecordingStateChange(false, 0L)
                                val samples = started.samples.toList()
                                scope.launch {
                                    val result = withContext(Dispatchers.IO) { started.stopAndEncode() }
                                    if (result != null) {
                                        onSendVoiceNote(
                                            PartyVoicePayload(
                                                durationMs = result.first,
                                                audioBase64 = result.second,
                                                waveform = quantizeWaveform(samples),
                                            ),
                                        )
                                    } else {
                                        Toast.makeText(context, "Hold mic slightly longer to send voice note", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isRecording) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
            contentDescription = "Hold to send voice note",
            tint = if (isRecording) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
    }
}

/**
 * Inline voice note message bubble with MediaPlayer playback and live waveform progress bars.
 */
@Composable
fun PartyVoiceBubbleCard(
    voice: PartyVoicePayload,
    isMe: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var playing by remember(voice.audioBase64) { mutableStateOf(false) }
    var progress by remember(voice.audioBase64) { mutableFloatStateOf(0f) }
    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var cachedFile by remember { mutableStateOf<File?>(null) }

    val bars = remember(voice) {
        if (voice.waveform.isNotEmpty()) quantizeWaveform(voice.waveform, WAVEFORM_BAR_COUNT)
        else List(WAVEFORM_BAR_COUNT) { idx -> 24 + ((idx * 17) % 58) }
    }

    LaunchedEffect(playing) {
        while (playing) {
            val mp = playerRef
            if (mp == null || !mp.isPlaying) {
                delay(80L)
                continue
            }
            val dur = mp.duration.takeIf { it > 0 } ?: voice.durationMs.toInt().coerceAtLeast(1)
            progress = (mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            delay(65L)
        }
    }

    DisposableEffect(voice.audioBase64) {
        onDispose {
            runCatching { playerRef?.release() }
            playerRef = null
            runCatching { cachedFile?.delete() }
            cachedFile = null
        }
    }

    val fgColor = if (isMe) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(
            onClick = {
                val existing = playerRef
                if (playing && existing != null) {
                    runCatching { existing.pause() }
                    playing = false
                } else if (existing != null) {
                    runCatching { existing.start() }
                    playing = true
                } else {
                    val file = runCatching {
                        val bytes = Base64.decode(voice.audioBase64, Base64.DEFAULT)
                        val out = File(context.cacheDir, "jam_play_${abs(voice.audioBase64.hashCode())}.m4a")
                        out.writeBytes(bytes)
                        out
                    }.getOrNull()
                    if (file == null) {
                        Toast.makeText(context, "Could not decode voice note", Toast.LENGTH_SHORT).show()
                        return@IconButton
                    }
                    cachedFile = file
                    val mp = MediaPlayer()
                    runCatching {
                        mp.setDataSource(file.absolutePath)
                        mp.prepare()
                        mp.setOnCompletionListener {
                            playing = false
                            progress = 0f
                            runCatching { mp.seekTo(0) }
                        }
                        mp.start()
                        playerRef = mp
                        playing = true
                    }.onFailure {
                        runCatching { mp.release() }
                        Toast.makeText(context, "Unable to play voice note", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
        ) {
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Pause voice note" else "Play voice note",
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                bars.forEachIndexed { idx, level ->
                    val frac = idx.toFloat() / bars.size.toFloat()
                    val lit = frac <= progress && (playing || progress > 0f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(((level / 100f) * 22f).coerceAtLeast(4f).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (lit) accent else fgColor.copy(alpha = 0.34f)),
                    )
                }
            }
            Text(
                text = "Voice note • ${PartyChatCodec.formatTimestampMs(voice.durationMs)}",
                color = fgColor.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
