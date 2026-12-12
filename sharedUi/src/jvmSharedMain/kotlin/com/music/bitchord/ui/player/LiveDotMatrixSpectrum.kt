package com.music.bitchord.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val SPECTRUM_COLUMNS = 16
private const val SPECTRUM_ROWS = 5

/**
 * Pure deterministic harmonic fallback envelope used when platform FFT access
 * is unavailable or while an ungranted session awaits audio capture permission.
 */
internal fun computeFallbackSpectrumBands(
    songKey: String,
    tickMs: Long,
    columns: Int = SPECTRUM_COLUMNS,
): List<Float> {
    val seed = abs(songKey.hashCode()) % 97
    val phase = tickMs / 240.0
    return List(columns) { idx ->
        val normIdx = idx.toFloat() / (columns - 1).coerceAtLeast(1)
        val archBias = 1f - abs(normIdx - 0.35f) * 0.65f
        val waveA = sin(phase * 1.15 + idx * 0.58 + seed * 0.13)
        val waveB = sin(phase * 1.9 - idx * 0.34 + seed * 0.07)
        val combined = ((waveA * 0.5 + waveB * 0.5) * 0.5 + 0.5).toFloat()
        (combined * archBias).coerceIn(0.12f, 0.96f)
    }
}

/**
 * Subtle Nothing-inspired 16x5 LED dot-matrix frequency visualizer pill floating cleanly on the sleeve.
 */
@Composable
fun LiveDotMatrixSpectrum(
    bands: List<Float>,
    songKey: String,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    var tickMs by remember(songKey) { mutableLongStateOf(0L) }
    val needFallbackClock = isPlaying && bands.isEmpty()

    LaunchedEffect(needFallbackClock, songKey) {
        if (!needFallbackClock) return@LaunchedEffect
        val start = System.currentTimeMillis()
        while (true) {
            tickMs = System.currentTimeMillis() - start
            delay(55L)
        }
    }

    val levels = remember(bands, tickMs, isPlaying, songKey) {
        when {
            !isPlaying -> List(SPECTRUM_COLUMNS) { 0.08f }
            bands.size >= SPECTRUM_COLUMNS -> bands.take(SPECTRUM_COLUMNS)
            else -> computeFallbackSpectrumBands(songKey, tickMs, SPECTRUM_COLUMNS)
        }
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.42f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        levels.forEach { raw ->
            val energy = raw.coerceIn(0.05f, 1f)
            val litRows = ((energy * SPECTRUM_ROWS) + 0.35f).toInt().coerceIn(if (isPlaying) 1 else 0, SPECTRUM_ROWS)
            Column(
                verticalArrangement = Arrangement.spacedBy(2.5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                for (row in (SPECTRUM_ROWS - 1) downTo 0) {
                    val lit = row < litRows
                    val dotColor = when {
                        !lit -> Color.White.copy(alpha = 0.15f)
                        row >= SPECTRUM_ROWS - 1 -> accentColor
                        else -> Color.White.copy(alpha = 0.92f)
                    }
                    Box(
                        modifier = Modifier
                            .size(3.5.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
        }
    }
}
