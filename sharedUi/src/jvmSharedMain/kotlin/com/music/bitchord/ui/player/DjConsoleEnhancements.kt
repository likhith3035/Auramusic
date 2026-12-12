package com.music.bitchord.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.dj.AutoMixStyle
import com.music.bitchord.data.dj.DjSetEntry
import com.music.bitchord.sharedui.resources.*
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.theme.NothingHardwareFader
import com.music.bitchord.ui.theme.NothingThemeTokens
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

internal val HotCueColors = listOf(
    Color(0xFF00E5FF),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFFF3B5C),
    Color(0xFFA855F7),
    Color(0xFFEC4899),
)

/**
 * Deterministic multi-band waveform envelope height for scrolling deck lanes.
 */
private fun waveformBarHeight(seed: Int, bucketIndex: Int): Float {
    val a = sin(bucketIndex * 0.43 + (seed % 31) * 0.19)
    val b = sin(bucketIndex * 1.17 - (seed % 17) * 0.27)
    val kickPulse = if (bucketIndex % 4 == 0) 0.35f else 0.0f
    return (0.28f + 0.38f * abs(a).toFloat() + 0.18f * abs(b).toFloat() + kickPulse).coerceIn(0.18f, 1.0f)
}

/**
 * Live 10-segment post-DSP LED VU peak bar for a DJ channel.
 */
@Composable
fun StereoVuMeterBar(
    level: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val segments = 10
    val litCount = (level.coerceIn(0f, 1.05f) * segments).roundToInt().coerceIn(0, segments)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(NothingThemeTokens.Black)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (idx in 0 until segments) {
            val active = idx < litCount
            val segColor = when {
                !active -> NothingThemeTokens.SurfaceElevated
                idx >= 8 -> Color(0xFFFF3B5C)
                idx >= 6 -> Color(0xFFF59E0B)
                else -> accentColor
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(segColor),
            )
        }
    }
}

/**
 * Dual parallel scrolling waveform + beatgrid strip with live hot cue flags under a center playhead.
 */
@Composable
fun StackedParallelWaveformCanvas(
    deckASeed: Int,
    deckAPosMs: Long,
    deckABpm: Int,
    deckACues: List<Long?>,
    deckAColor: Color,
    deckBSeed: Int,
    deckBPosMs: Long,
    deckBBpm: Int,
    deckBCues: List<Long?>,
    deckBColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f
        val centerX = w / 2f
        val beatDistPx = 36f
        val subDiv = 4 // 4 bars per beat for lush waveform density

        val beatMsA = 60_000f / deckABpm.coerceAtLeast(60)
        val offsetBeatsA = deckAPosMs.toFloat() / beatMsA
        val stepPx = beatDistPx / subDiv
        val totalSlotsHalf = (centerX / stepPx).toInt() + 2

        val centerSlotA = (offsetBeatsA * subDiv).toInt()
        for (slot in (centerSlotA - totalSlotsHalf)..(centerSlotA + totalSlotsHalf)) {
            val x = centerX + (slot.toFloat() / subDiv - offsetBeatsA) * beatDistPx
            if (x in 0f..w) {
                val amp = waveformBarHeight(deckASeed, slot)
                val barH = (midY - 3f) * amp
                val downbeat = slot % (subDiv * 4) == 0
                drawLine(
                    color = if (downbeat) deckAColor else deckAColor.copy(alpha = 0.58f),
                    start = Offset(x, midY - 1.5f),
                    end = Offset(x, midY - 1.5f - barH),
                    strokeWidth = if (downbeat) 2.4f else 1.8f,
                )
            }
        }

        // Draw hot cue flags on Deck A timeline
        deckACues.forEachIndexed { idx, cueMs ->
            if (cueMs != null) {
                val x = centerX + ((cueMs.toFloat() / beatMsA) - offsetBeatsA) * beatDistPx
                if (x in 2f..(w - 2f)) {
                    val c = HotCueColors.getOrElse(idx) { deckAColor }
                    drawLine(c, Offset(x, 2f), Offset(x, midY - 2f), strokeWidth = 2f)
                    drawCircle(c, radius = 3.2f, center = Offset(x, 4f))
                }
            }
        }

        // Divider
        drawLine(
            color = NothingThemeTokens.BorderSubtle,
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1f,
        )

        val beatMsB = 60_000f / deckBBpm.coerceAtLeast(60)
        val offsetBeatsB = deckBPosMs.toFloat() / beatMsB
        val centerSlotB = (offsetBeatsB * subDiv).toInt()
        for (slot in (centerSlotB - totalSlotsHalf)..(centerSlotB + totalSlotsHalf)) {
            val x = centerX + (slot.toFloat() / subDiv - offsetBeatsB) * beatDistPx
            if (x in 0f..w) {
                val amp = waveformBarHeight(deckBSeed, slot)
                val barH = (midY - 3f) * amp
                val downbeat = slot % (subDiv * 4) == 0
                drawLine(
                    color = if (downbeat) deckBColor else deckBColor.copy(alpha = 0.58f),
                    start = Offset(x, midY + 1.5f),
                    end = Offset(x, midY + 1.5f + barH),
                    strokeWidth = if (downbeat) 2.4f else 1.8f,
                )
            }
        }

        deckBCues.forEachIndexed { idx, cueMs ->
            if (cueMs != null) {
                val x = centerX + ((cueMs.toFloat() / beatMsB) - offsetBeatsB) * beatDistPx
                if (x in 2f..(w - 2f)) {
                    val c = HotCueColors.getOrElse(idx) { deckBColor }
                    drawLine(c, Offset(x, midY + 2f), Offset(x, h - 2f), strokeWidth = 2f)
                    drawCircle(c, radius = 3.2f, center = Offset(x, h - 4f))
                }
            }
        }

        // Crisp Playhead needle
        drawLine(
            color = NothingThemeTokens.White,
            start = Offset(centerX, 0f),
            end = Offset(centerX, h),
            strokeWidth = 2f,
        )
    }
}

/**
 * True 3-Band Isolator EQ control column featuring continuous gain sliders (`0%..135%`)
 * plus instant tactile KILL toggles per frequency band. Double-tap resets all 3 bands to 100%.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Deck3BandEqIsolatorPanel(
    title: String,
    accentColor: Color,
    lowEq: Float,
    midEq: Float,
    highEq: Float,
    lowKill: Boolean,
    midKill: Boolean,
    hiKill: Boolean,
    onEqChange: (low: Float, mid: Float, high: Float) -> Unit,
    onToggleLowKill: () -> Unit,
    onToggleMidKill: () -> Unit,
    onToggleHiKill: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(NothingThemeTokens.SurfaceElevated)
            .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {},
                    onDoubleClick = {
                        haptics.play(Haptic.Select)
                        onEqChange(1f, 1f, 1f)
                    },
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = accentColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            )
            Text(
                text = "2x tap reset",
                color = NothingThemeTokens.MutedText.copy(alpha = 0.7f),
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
            )
        }

        listOf(
            QuadEqBand("HI", highEq, hiKill, { v -> onEqChange(lowEq, midEq, v) }, onToggleHiKill),
            QuadEqBand("MID", midEq, midKill, { v -> onEqChange(lowEq, v, highEq) }, onToggleMidKill),
            QuadEqBand("LOW", lowEq, lowKill, { v -> onEqChange(v, midEq, highEq) }, onToggleLowKill),
        ).forEach { band ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (band.killed) accentColor.copy(alpha = 0.24f) else NothingThemeTokens.Surface)
                        .border(
                            1.dp,
                            if (band.killed) accentColor else NothingThemeTokens.BorderSubtle,
                            RoundedCornerShape(6.dp),
                        )
                        .clickable {
                            haptics.play(Haptic.Select)
                            band.onToggleKill()
                        }
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = band.label,
                        color = if (band.killed) accentColor else NothingThemeTokens.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                NothingHardwareFader(
                    value = if (band.killed) 0f else band.value,
                    onValueChange = band.onChange,
                    valueRange = 0f..1.35f,
                    centerDetent = 1.0f,
                    detentSnapThreshold = 0.05f,
                    trackHeightDp = 12.dp,
                    capWidthDp = 16.dp,
                    capHeightDp = 16.dp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private data class QuadEqBand(
    val label: String,
    val value: Float,
    val killed: Boolean,
    val onChange: (Float) -> Unit,
    val onToggleKill: () -> Unit,
)

/**
 * Interactive FX, Slip-Mode Stutter Rolls (`1/2 · 1/4 · 1/8` beats), and One-Shot Drop Sampler Pads.
 */
@Composable
fun DjFxAndSamplerRack(
    deckAFilter: Float,
    deckBFilter: Float,
    stutterA: Float?,
    stutterB: Float?,
    onDeckAFilterChange: (Float) -> Unit,
    onDeckBFilterChange: (Float) -> Unit,
    onStartBeatRoll: (deckA: Boolean, fraction: Float) -> Unit,
    onStopBeatRoll: (deckA: Boolean) -> Unit,
    onTriggerPad: (padId: String) -> Unit,
) {
    val haptics = rememberHaptics()
    var padX by remember { mutableFloatStateOf(0.5f) }
    var padY by remember { mutableFloatStateOf(0.5f) }
    var targetDeckAForXy by remember { mutableFloatStateOf(0f) } // 0 = A, 1 = B

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1. XY Kaoss-style Filter Sweep Pad
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(NothingThemeTokens.SurfaceElevated)
                .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val activeAccent = if (targetDeckAForXy < 0.5f) Color(0xFF00E5FF) else Color(0xFFFF3B5C)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "XY FILTER SWEEP PAD (SPRING RELEASE)",
                    color = NothingThemeTokens.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("FX: A" to 0f, "FX: B" to 1f).forEach { (lbl, valSel) ->
                        val active = abs(targetDeckAForXy - valSel) < 0.1f
                        val c = if (valSel == 0f) Color(0xFF00E5FF) else Color(0xFFFF3B5C)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) c.copy(alpha = 0.22f) else NothingThemeTokens.Surface)
                                .border(1.dp, if (active) c else NothingThemeTokens.BorderSubtle, RoundedCornerShape(6.dp))
                                .clickable {
                                    haptics.play(Haptic.Tick)
                                    targetDeckAForXy = valSel
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(lbl, color = if (active) c else NothingThemeTokens.MutedText, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NothingThemeTokens.Black)
                    .border(1.dp, activeAccent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                    .pointerInput(targetDeckAForXy) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                padX = (offset.x / size.width).coerceIn(0f, 1f)
                                padY = (offset.y / size.height).coerceIn(0f, 1f)
                                val sweep = (padX * 2f - 1f).coerceIn(-1f, 1f)
                                if (targetDeckAForXy < 0.5f) onDeckAFilterChange(sweep) else onDeckBFilterChange(sweep)
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                padX = (change.position.x / size.width).coerceIn(0f, 1f)
                                padY = (change.position.y / size.height).coerceIn(0f, 1f)
                                val sweep = (padX * 2f - 1f).coerceIn(-1f, 1f)
                                if (targetDeckAForXy < 0.5f) onDeckAFilterChange(sweep) else onDeckBFilterChange(sweep)
                            },
                            onDragEnd = {
                                padX = 0.5f
                                padY = 0.5f
                                if (targetDeckAForXy < 0.5f) onDeckAFilterChange(0f) else onDeckBFilterChange(0f)
                            },
                            onDragCancel = {
                                padX = 0.5f
                                padY = 0.5f
                                if (targetDeckAForXy < 0.5f) onDeckAFilterChange(0f) else onDeckBFilterChange(0f)
                            },
                        )
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                        NothingThemeTokens.BorderSubtle,
                        Offset(size.width / 2f, 0f),
                        Offset(size.width / 2f, size.height),
                        strokeWidth = 1f,
                    )
                    drawLine(
                        NothingThemeTokens.BorderSubtle,
                        Offset(0f, size.height / 2f),
                        Offset(size.width, size.height / 2f),
                        strokeWidth = 1f,
                    )
                    val cx = padX * size.width
                    val cy = padY * size.height
                    drawCircle(activeAccent.copy(alpha = 0.25f), radius = 22f, center = Offset(cx, cy))
                    drawCircle(activeAccent, radius = 9f, center = Offset(cx, cy), style = Stroke(width = 3f))
                }
            }
        }

        // 2. Hold-to-Roll Slip Stutter Strip (A & B)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                Triple("A STUTTER ROLL", true, stutterA to Color(0xFF00E5FF)),
                Triple("B STUTTER ROLL", false, stutterB to Color(0xFFFF3B5C)),
            ).forEach { (title, isA, statePair) ->
                val (activeFrac, accent) = statePair
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NothingThemeTokens.SurfaceElevated)
                        .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(10.dp))
                        .padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(title, color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(0.5f to "1/2", 0.25f to "1/4", 0.125f to "1/8").forEach { (frac, lbl) ->
                            val held = activeFrac == frac
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (held) accent else NothingThemeTokens.Surface)
                                    .border(
                                        1.dp,
                                        if (held) accent else NothingThemeTokens.BorderSubtle,
                                        RoundedCornerShape(7.dp),
                                    )
                                    .pointerInput(isA, frac) {
                                        detectTapGestures(
                                            onPress = {
                                                haptics.play(Haptic.Select)
                                                onStartBeatRoll(isA, frac)
                                                tryAwaitRelease()
                                                onStopBeatRoll(isA)
                                            },
                                        )
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (held) NothingThemeTokens.Black else NothingThemeTokens.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. One-Shot Drop Sampler Pads
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                Triple("sub_drop", "SUB 808", Color(0xFF00E5FF)),
                Triple("riser", "RISER FX", Color(0xFFA855F7)),
                Triple("horn", "AIRHORN", Color(0xFFF59E0B)),
                Triple("clap", "IMPACT", Color(0xFFFF3B5C)),
            ).forEach { (id, label, padColor) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(padColor.copy(alpha = 0.16f))
                        .border(1.dp, padColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                        .clickable {
                            haptics.play(Haptic.Select)
                            onTriggerPad(id)
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = padColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Compact Auto-Mix transition style + bar count bar placed above the AUTO-MIX button.
 */
@Composable
fun AutoMixConfigStrip(
    selectedStyle: AutoMixStyle,
    bars: Int,
    onSelectStyle: (AutoMixStyle) -> Unit,
    onCycleBars: () -> Unit,
) {
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AutoMixStyle.entries.forEach { style ->
            val active = style == selectedStyle
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (active) Color(0xFFFF3B5C).copy(alpha = 0.2f) else NothingThemeTokens.SurfaceElevated)
                    .border(
                        1.dp,
                        if (active) Color(0xFFFF3B5C) else NothingThemeTokens.BorderSubtle,
                        RoundedCornerShape(8.dp),
                    )
                    .clickable {
                        haptics.play(Haptic.Tick)
                        onSelectStyle(style)
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text(
                    text = style.label,
                    color = if (active) Color(0xFFFF3B5C) else NothingThemeTokens.MutedText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(NothingThemeTokens.Black)
                .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(8.dp))
                .clickable {
                    haptics.play(Haptic.Tick)
                    onCycleBars()
                }
                .padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            Text(
                text = "${bars}B MIX",
                color = NothingThemeTokens.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

/**
 * Chronological setlist session tracker showing every track mixed so far + clipboard export.
 */
@Composable
fun DjSetlistHistoryPanel(
    entries: List<DjSetEntry>,
    onClear: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val haptics = rememberHaptics()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.dj_session_setlist, entries.size),
                color = NothingThemeTokens.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(NothingThemeTokens.SurfaceElevated)
                        .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(7.dp))
                        .clickable(enabled = entries.isNotEmpty()) {
                            haptics.play(Haptic.Select)
                            val text = entries.mapIndexed { idx, e ->
                                val link = e.videoId.takeIf { it.isNotBlank() }?.let { " · https://auramusic-web-psi.vercel.app/watch?v=$it" }.orEmpty()
                                "${idx + 1}. ${e.title} — ${e.artist} (${e.bpm} BPM · ${e.key} · ${e.transitionStyle})$link"
                            }.joinToString("\n")
                            clipboard.setText(AnnotatedString(text))
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = NothingThemeTokens.White, modifier = Modifier.size(12.dp))
                        Text(stringResource(Res.string.dj_copy), color = NothingThemeTokens.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (entries.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(NothingThemeTokens.SurfaceElevated)
                            .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(7.dp))
                            .clickable {
                                haptics.play(Haptic.Tick)
                                onClear()
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(Res.string.close), tint = NothingThemeTokens.MutedText, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            Text(
                text = stringResource(Res.string.dj_setlist_empty),
                color = NothingThemeTokens.MutedText,
                fontSize = 11.sp,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            entries.reversed().take(6).forEachIndexed { revIdx, entry ->
                val trackNum = entries.size - revIdx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(NothingThemeTokens.SurfaceElevated)
                        .border(0.5.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "#$trackNum",
                        color = Color(0xFF00E5FF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title,
                            color = NothingThemeTokens.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${entry.artist} • ${entry.bpm} BPM · ${entry.key}",
                            color = NothingThemeTokens.MutedText,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFFF3B5C).copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = entry.transitionStyle,
                            color = Color(0xFFFF3B5C),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}
