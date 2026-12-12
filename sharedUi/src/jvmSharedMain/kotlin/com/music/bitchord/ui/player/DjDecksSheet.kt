package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import com.music.bitchord.sharedui.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.YtMusicRepository
import com.music.bitchord.data.ai.AuraNeuralDjEngine
import com.music.bitchord.data.ai.HarmonicRelationship
import com.music.bitchord.data.dj.AutoMixStyle
import com.music.bitchord.data.dj.CrossfaderCurve
import com.music.bitchord.data.dj.DjBridge
import com.music.bitchord.data.dj.DjSessionState
import com.music.bitchord.data.dj.DjSetEntry
import com.music.bitchord.data.link.ResolvedYouTubeLink
import com.music.bitchord.data.link.YouTubeLinkParser
import com.music.bitchord.data.link.YouTubeLinkResolver
import com.music.bitchord.data.model.SearchFilter
import com.music.bitchord.data.model.SearchResult
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.theme.NothingCard
import com.music.bitchord.ui.theme.NothingHardwareFader
import com.music.bitchord.ui.theme.NothingPill
import com.music.bitchord.ui.theme.NothingThemeTokens
import com.music.bitchord.ui.utils.containSheetGestures
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class DjDeckTarget {
    DECK_A,
    DECK_B,
}

private enum class DjPerformanceTab(val label: String) {
    MAIN("MAIN"),
    EQ("EQ"),
    LOOPS("LOOPS & CUES"),
    FX("FX & PADS"),
    TEMPO("TEMPO / PRO"),
    SETLIST("SETLIST"),
}

private val DeckAAccent = Color(0xFF00E5FF)
private val DeckBAccent = Color(0xFFFF3B5C)

/**
 * Fullscreen modal displaying the redesigned Pro Dual-Deck DJ Console in AuraMusic.
 *
 * Designed for clarity on both phones and tablets:
 * - Color-coded identity: Deck A in Electric Cyan and Deck B in Coral Red.
 * - Uncluttered 3-zone layout: synced Beat/Phase header strip, spacious deck transport
 *   cards with vinyl progress rings, and a central Mixer + Tabbed Performance Drawer
 *   (`MAIN`, `EQ & FILTER`, `LOOPS & CUES`, `TEMPO / PRO`).
 */
@Composable
private fun DjPerformanceTab.localizedLabel(): String = when (this) {
    DjPerformanceTab.MAIN -> stringResource(Res.string.dj_tab_main)
    DjPerformanceTab.EQ -> stringResource(Res.string.dj_tab_eq)
    DjPerformanceTab.LOOPS -> stringResource(Res.string.dj_tab_loops)
    DjPerformanceTab.FX -> stringResource(Res.string.dj_tab_fx)
    DjPerformanceTab.TEMPO -> stringResource(Res.string.dj_tab_tempo)
    DjPerformanceTab.SETLIST -> stringResource(Res.string.dj_tab_setlist)
}

@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun DjDecksSheet(
    visible: Boolean,
    hazeState: HazeState,
    onClose: () -> Unit,
    onShareDeckSong: ((Song, Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (!visible) return

    val haptics = rememberHaptics()
    var showTrackPicker by remember { mutableStateOf(false) }
    var pickerTargetDeck by remember { mutableStateOf(DjDeckTarget.DECK_B) }
    var activeTab by remember { mutableStateOf(DjPerformanceTab.MAIN) }

    LaunchedEffect(visible) {
        if (visible) {
            DjBridge.current.startDjMode()
            haptics.play(Haptic.Select)
            com.music.bitchord.data.telemetry.AuraAnalytics.trackFeatureUsed("dj_console")
        }
    }

    val crossfader by DjSessionState.crossfader.collectAsStateWithLifecycle()
    val crossfaderCurve by DjSessionState.crossfaderCurve.collectAsStateWithLifecycle()
    val deckASong by DjSessionState.deckASong.collectAsStateWithLifecycle()
    val deckBSong by DjSessionState.deckBSong.collectAsStateWithLifecycle()
    val deckAPlaying by DjSessionState.deckAPlaying.collectAsStateWithLifecycle()
    val deckBPlaying by DjSessionState.deckBPlaying.collectAsStateWithLifecycle()
    val deckAPos by DjSessionState.deckAPositionMs.collectAsStateWithLifecycle()
    val deckADur by DjSessionState.deckADurationMs.collectAsStateWithLifecycle()
    val deckBPos by DjSessionState.deckBPositionMs.collectAsStateWithLifecycle()
    val deckBDur by DjSessionState.deckBDurationMs.collectAsStateWithLifecycle()
    val deckABpm by DjSessionState.deckABpm.collectAsStateWithLifecycle()
    val deckBBpm by DjSessionState.deckBBpm.collectAsStateWithLifecycle()
    val deckAKey by DjSessionState.deckAKey.collectAsStateWithLifecycle()
    val deckBKey by DjSessionState.deckBKey.collectAsStateWithLifecycle()
    val deckASpeed by DjSessionState.deckASpeed.collectAsStateWithLifecycle()
    val deckBSpeed by DjSessionState.deckBSpeed.collectAsStateWithLifecycle()
    val deckAFilter by DjSessionState.deckAFilter.collectAsStateWithLifecycle()
    val deckBFilter by DjSessionState.deckBFilter.collectAsStateWithLifecycle()
    val deckALoopBeats by DjSessionState.deckALoopBeats.collectAsStateWithLifecycle()
    val deckBLoopBeats by DjSessionState.deckBLoopBeats.collectAsStateWithLifecycle()
    val deckAHotCues by DjSessionState.deckAHotCues.collectAsStateWithLifecycle()
    val deckBHotCues by DjSessionState.deckBHotCues.collectAsStateWithLifecycle()
    val isBeatSynced by DjSessionState.isBeatSynced.collectAsStateWithLifecycle()
    val isHamsterMode by DjSessionState.isHamsterMode.collectAsStateWithLifecycle()
    val isSplitCueEnabled by DjSessionState.isSplitCueEnabled.collectAsStateWithLifecycle()
    val isBrakingA by DjSessionState.isBrakingA.collectAsStateWithLifecycle()
    val isBrakingB by DjSessionState.isBrakingB.collectAsStateWithLifecycle()
    val isAutoDropping by DjSessionState.isAutoDropping.collectAsStateWithLifecycle()
    val lowKillA by DjSessionState.lowKillA.collectAsStateWithLifecycle()
    val lowKillB by DjSessionState.lowKillB.collectAsStateWithLifecycle()
    val midKillA by DjSessionState.midKillA.collectAsStateWithLifecycle()
    val midKillB by DjSessionState.midKillB.collectAsStateWithLifecycle()
    val hiKillA by DjSessionState.hiKillA.collectAsStateWithLifecycle()
    val hiKillB by DjSessionState.hiKillB.collectAsStateWithLifecycle()
    val deckAVolume by DjSessionState.deckAVolume.collectAsStateWithLifecycle()
    val deckBVolume by DjSessionState.deckBVolume.collectAsStateWithLifecycle()
    val keyLockA by DjSessionState.keyLockA.collectAsStateWithLifecycle()
    val keyLockB by DjSessionState.keyLockB.collectAsStateWithLifecycle()
    val deckAPitchPercent by DjSessionState.deckAPitchPercent.collectAsStateWithLifecycle()
    val deckBPitchPercent by DjSessionState.deckBPitchPercent.collectAsStateWithLifecycle()
    val pflA by DjSessionState.pflA.collectAsStateWithLifecycle()
    val pflB by DjSessionState.pflB.collectAsStateWithLifecycle()
    val candidateQueue by DjSessionState.candidateQueue.collectAsStateWithLifecycle()
    val quantizeEnabled by DjSessionState.quantizeEnabled.collectAsStateWithLifecycle()
    val autoMixStyle by DjSessionState.autoMixStyle.collectAsStateWithLifecycle()
    val autoMixBars by DjSessionState.autoMixBars.collectAsStateWithLifecycle()
    val deckALowEq by DjSessionState.deckALowEq.collectAsStateWithLifecycle()
    val deckAMidEq by DjSessionState.deckAMidEq.collectAsStateWithLifecycle()
    val deckAHighEq by DjSessionState.deckAHighEq.collectAsStateWithLifecycle()
    val deckBLowEq by DjSessionState.deckBLowEq.collectAsStateWithLifecycle()
    val deckBMidEq by DjSessionState.deckBMidEq.collectAsStateWithLifecycle()
    val deckBHighEq by DjSessionState.deckBHighEq.collectAsStateWithLifecycle()
    val vuDeckA by DjSessionState.vuDeckA.collectAsStateWithLifecycle()
    val vuDeckB by DjSessionState.vuDeckB.collectAsStateWithLifecycle()
    val stutterDeckA by DjSessionState.stutterDeckA.collectAsStateWithLifecycle()
    val stutterDeckB by DjSessionState.stutterDeckB.collectAsStateWithLifecycle()
    val sessionSetlist by DjSessionState.sessionSetlist.collectAsStateWithLifecycle()

    val effectiveFader = if (isHamsterMode) 1.0f - crossfader else crossfader
    val (crossGainA, crossGainB) = when (crossfaderCurve) {
        CrossfaderCurve.SMOOTH -> {
            val angle = effectiveFader * (PI / 2.0).toFloat()
            cos(angle) to sin(angle)
        }
        CrossfaderCurve.CUT -> {
            (if (effectiveFader >= 0.95f) 0f else 1f) to (if (effectiveFader <= 0.05f) 0f else 1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .containSheetGestures()
            .background(NothingThemeTokens.Black)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. Clean Top Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    deckAPlaying && deckBPlaying -> Color(0xFF10B981)
                                    deckAPlaying -> DeckAAccent
                                    deckBPlaying -> DeckBAccent
                                    else -> NothingThemeTokens.DimDot
                                },
                            ),
                    )
                    Text(
                        text = stringResource(Res.string.dj_console_title),
                        color = NothingThemeTokens.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NothingPill(
                        text = if (quantizeEnabled) stringResource(Res.string.dj_quantize_on) else stringResource(Res.string.dj_quantize_off),
                        onClick = {
                            haptics.play(Haptic.Tick)
                            DjBridge.current.toggleQuantize()
                        },
                        isActive = quantizeEnabled,
                    )
                    NothingPill(
                        text = stringResource(Res.string.dj_queue_count, candidateQueue.size),
                        onClick = {
                            pickerTargetDeck = DjDeckTarget.DECK_B
                            showTrackPicker = true
                        },
                        isActive = showTrackPicker,
                    )
                    CircleGlyph(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.dj_close_console),
                        onClick = {
                            DjBridge.current.exitDjMode()
                            onClose()
                        },
                    )
                }
            }

            // 2. Synced Color-Coded Parallel Waveform & Beat Phase Strip
            SyncedPhaseStrip(
                deckASeed = deckASong?.videoId?.hashCode() ?: 11,
                deckAPosMs = deckAPos,
                deckAPlaying = deckAPlaying,
                deckABpm = (deckABpm * deckASpeed).roundToInt(),
                deckACues = deckAHotCues,
                deckBSeed = deckBSong?.videoId?.hashCode() ?: 29,
                deckBPosMs = deckBPos,
                deckBPlaying = deckBPlaying,
                deckBBpm = (deckBBpm * deckBSpeed).roundToInt(),
                deckBCues = deckBHotCues,
                isBeatSynced = isBeatSynced,
                onSync = {
                    haptics.play(Haptic.Select)
                    DjBridge.current.syncDeckB()
                },
            )

            // 3. Responsive Workspace (Decks + Mixer & Tabbed Performance Rack)
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isWide = maxWidth >= 680.dp

                val deckACard: @Composable (Modifier) -> Unit = { cardModifier ->
                    CompactProDeckCard(
                        deckLabel = stringResource(Res.string.dj_deck_a),
                        accentColor = DeckAAccent,
                        song = deckASong,
                        isPlaying = deckAPlaying,
                        isBraking = isBrakingA,
                        liveGain = crossGainA,
                        positionMs = deckAPos,
                        durationMs = deckADur,
                        bpm = (deckABpm * deckASpeed).roundToInt(),
                        musicalKey = deckAKey,
                        loopBeats = deckALoopBeats,
                        hotCues = deckAHotCues,
                        isPflActive = pflA,
                        vuLevel = vuDeckA,
                        isDeckA = true,
                        onPlayPause = { DjBridge.current.toggleDeckAPlayPause() },
                        onCue = {
                            haptics.play(Haptic.Select)
                            DjBridge.current.cueDeckA()
                        },
                        onSeek = { DjBridge.current.seekDeckA(it) },
                        onScrub = { DjBridge.current.scrubDeckA(it) },
                        onChangeSong = {
                            pickerTargetDeck = DjDeckTarget.DECK_A
                            showTrackPicker = true
                        },
                        onShareSong = deckASong?.takeIf { it.videoId.isNotBlank() && onShareDeckSong != null }?.let { song ->
                            { onShareDeckSong?.invoke(song, deckAPos) }
                        },
                        modifier = cardModifier,
                    )
                }

                val deckBCard: @Composable (Modifier) -> Unit = { cardModifier ->
                    CompactProDeckCard(
                        deckLabel = stringResource(Res.string.dj_deck_b),
                        accentColor = DeckBAccent,
                        song = deckBSong,
                        isPlaying = deckBPlaying,
                        isBraking = isBrakingB,
                        liveGain = crossGainB,
                        positionMs = deckBPos,
                        durationMs = deckBDur,
                        bpm = (deckBBpm * deckBSpeed).roundToInt(),
                        musicalKey = deckBKey,
                        loopBeats = deckBLoopBeats,
                        hotCues = deckBHotCues,
                        isPflActive = pflB,
                        vuLevel = vuDeckB,
                        isDeckA = false,
                        onPlayPause = { DjBridge.current.toggleDeckBPlayPause() },
                        onCue = {
                            haptics.play(Haptic.Select)
                            DjBridge.current.cueDeckB()
                        },
                        onSeek = { DjBridge.current.seekDeckB(it) },
                        onScrub = { DjBridge.current.scrubDeckB(it) },
                        onChangeSong = {
                            pickerTargetDeck = DjDeckTarget.DECK_B
                            showTrackPicker = true
                        },
                        onShareSong = deckBSong?.takeIf { it.videoId.isNotBlank() && onShareDeckSong != null }?.let { song ->
                            { onShareDeckSong?.invoke(song, deckBPos) }
                        },
                        modifier = cardModifier,
                    )
                }

                val mixerRack: @Composable (Modifier) -> Unit = { rackModifier ->
                    ProMixerAndPerformanceRack(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it },
                        crossfader = crossfader,
                        curve = crossfaderCurve,
                        gainA = crossGainA,
                        gainB = crossGainB,
                        deckAVolume = deckAVolume,
                        deckBVolume = deckBVolume,
                        deckAFilter = deckAFilter,
                        deckBFilter = deckBFilter,
                        lowKillA = lowKillA,
                        midKillA = midKillA,
                        hiKillA = hiKillA,
                        lowKillB = lowKillB,
                        midKillB = midKillB,
                        hiKillB = hiKillB,
                        deckALowEq = deckALowEq,
                        deckAMidEq = deckAMidEq,
                        deckAHighEq = deckAHighEq,
                        deckBLowEq = deckBLowEq,
                        deckBMidEq = deckBMidEq,
                        deckBHighEq = deckBHighEq,
                        stutterA = stutterDeckA,
                        stutterB = stutterDeckB,
                        autoMixStyle = autoMixStyle,
                        autoMixBars = autoMixBars,
                        setlist = sessionSetlist,
                        deckALoopBeats = deckALoopBeats,
                        deckBLoopBeats = deckBLoopBeats,
                        deckAHotCues = deckAHotCues,
                        deckBHotCues = deckBHotCues,
                        deckASpeed = deckASpeed,
                        deckBSpeed = deckBSpeed,
                        deckAPitchPercent = deckAPitchPercent,
                        deckBPitchPercent = deckBPitchPercent,
                        deckABpm = deckABpm,
                        deckBBpm = deckBBpm,
                        keyLockA = keyLockA,
                        keyLockB = keyLockB,
                        deckAPlaying = deckAPlaying,
                        deckBPlaying = deckBPlaying,
                        isBrakingA = isBrakingA,
                        isBrakingB = isBrakingB,
                        pflA = pflA,
                        pflB = pflB,
                        isSplitCueEnabled = isSplitCueEnabled,
                        isHamsterMode = isHamsterMode,
                        isAutoDropping = isAutoDropping,
                        onCrossfaderChange = { DjBridge.current.setCrossfader(it) },
                        onCurveToggle = {
                            val next = if (crossfaderCurve == CrossfaderCurve.SMOOTH) {
                                CrossfaderCurve.CUT
                            } else {
                                CrossfaderCurve.SMOOTH
                            }
                            DjBridge.current.setCrossfaderCurve(next)
                        },
                        onAutoDrop = {
                            haptics.play(Haptic.Select)
                            DjBridge.current.autoDrop()
                        },
                        onSwapDecks = {
                            haptics.play(Haptic.Select)
                            DjBridge.current.swapDecks()
                        },
                        onCommit = {
                            haptics.play(Haptic.Select)
                            DjBridge.current.commitTransition()
                        },
                        onDeckAVolumeChange = { DjBridge.current.setDeckAVolume(it) },
                        onDeckBVolumeChange = { DjBridge.current.setDeckBVolume(it) },
                        onDeckAFilterChange = { DjBridge.current.setDeckAFilter(it) },
                        onDeckBFilterChange = { DjBridge.current.setDeckBFilter(it) },
                        onToggleLowKillA = { DjBridge.current.toggleLowKillA() },
                        onToggleMidKillA = { DjBridge.current.toggleMidKillA() },
                        onToggleHiKillA = { DjBridge.current.toggleHiKillA() },
                        onToggleLowKillB = { DjBridge.current.toggleLowKillB() },
                        onToggleMidKillB = { DjBridge.current.toggleMidKillB() },
                        onToggleHiKillB = { DjBridge.current.toggleHiKillB() },
                        onToggleLoopA = { DjBridge.current.toggleDeckALoop(it) },
                        onToggleLoopB = { DjBridge.current.toggleDeckBLoop(it) },
                        onBeatJumpA = { DjBridge.current.beatJumpA(it) },
                        onBeatJumpB = { DjBridge.current.beatJumpB(it) },
                        onTriggerHotCueA = { DjBridge.current.triggerHotCueA(it) },
                        onClearHotCueA = { DjBridge.current.clearHotCueA(it) },
                        onTriggerHotCueB = { DjBridge.current.triggerHotCueB(it) },
                        onClearHotCueB = { DjBridge.current.clearHotCueB(it) },
                        onPitchAChange = { DjBridge.current.setDeckAPitchPercent(it) },
                        onPitchBChange = { DjBridge.current.setDeckBPitchPercent(it) },
                        onNudgeA = { DjBridge.current.nudgePitchA(it) },
                        onNudgeB = { DjBridge.current.nudgePitchB(it) },
                        onToggleKeyLockA = { DjBridge.current.toggleKeyLockA() },
                        onToggleKeyLockB = { DjBridge.current.toggleKeyLockB() },
                        onBrakeA = { DjBridge.current.triggerBrakeA() },
                        onBrakeB = { DjBridge.current.triggerBrakeB() },
                        onTogglePflA = { DjBridge.current.togglePflA() },
                        onTogglePflB = { DjBridge.current.togglePflB() },
                        onToggleSplitCue = { DjBridge.current.toggleSplitCue() },
                        onToggleHamster = { DjBridge.current.toggleHamsterMode() },
                        onDeckAEqChange = { l, m, h -> DjBridge.current.setDeckAEq(l, m, h) },
                        onDeckBEqChange = { l, m, h -> DjBridge.current.setDeckBEq(l, m, h) },
                        onScaleLoopA = { DjBridge.current.scaleLoopA(it) },
                        onScaleLoopB = { DjBridge.current.scaleLoopB(it) },
                        onStartBeatRoll = { a, f -> DjBridge.current.startBeatRoll(a, f) },
                        onStopBeatRoll = { a -> DjBridge.current.stopBeatRoll(a) },
                        onTriggerPad = { DjBridge.current.triggerOneShotPad(it) },
                        onAutoMixStyleSelect = { DjBridge.current.setAutoMixStyle(it) },
                        onCycleAutoMixBars = {
                            val nextBars = when (autoMixBars) {
                                4 -> 8
                                8 -> 16
                                else -> 4
                            }
                            DjBridge.current.setAutoMixBars(nextBars)
                        },
                        onClearSetlist = { DjBridge.current.clearSetlist() },
                        modifier = rackModifier,
                    )
                }

                if (isWide) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.weight(0.9f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            deckACard(Modifier.weight(1f).fillMaxHeight())
                            deckBCard(Modifier.weight(1f).fillMaxHeight())
                        }
                        mixerRack(Modifier.weight(1.1f).fillMaxWidth())
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        deckACard(Modifier.fillMaxWidth())
                        deckBCard(Modifier.fillMaxWidth())
                        mixerRack(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }

    if (showTrackPicker) {
        DjQueueAndSearchModal(
            currentSongA = deckASong,
            currentSongB = deckBSong,
            targetDeck = pickerTargetDeck,
            onTargetDeckChange = { pickerTargetDeck = it },
            queue = candidateQueue,
            onDismiss = { showTrackPicker = false },
            onSelectSongA = { picked ->
                DjBridge.current.selectDeckASong(picked)
                showTrackPicker = false
            },
            onSelectSongB = { picked ->
                DjBridge.current.selectDeckBSong(picked)
                showTrackPicker = false
            },
            onReorder = { from, to ->
                DjBridge.current.reorderQueue(from, to)
            },
            onRemoveItem = { index ->
                DjBridge.current.removeQueueItem(index)
            },
        )
    }
}

/**
 * Dual-lane color-coded beat grid at the top of the console with a single SYNC control.
 */
@Composable
private fun SyncedPhaseStrip(
    deckASeed: Int,
    deckAPosMs: Long,
    deckAPlaying: Boolean,
    deckABpm: Int,
    deckACues: List<Long?>,
    deckBSeed: Int,
    deckBPosMs: Long,
    deckBPlaying: Boolean,
    deckBBpm: Int,
    deckBCues: List<Long?>,
    isBeatSynced: Boolean,
    onSync: () -> Unit,
) {
    val bpmA = deckABpm.coerceAtLeast(60)
    val bpmB = deckBBpm.coerceAtLeast(60)
    val beatMsA = 60_000f / bpmA
    val beatMsB = 60_000f / bpmB
    val phaseA = (deckAPosMs % beatMsA.toLong()) / beatMsA
    val phaseB = (deckBPosMs % beatMsB.toLong()) / beatMsB
    val phaseDiff = ((phaseB - phaseA + 1.5f) % 1.0f) - 0.5f
    val isInPhase = abs(phaseDiff) < 0.08f && deckAPlaying && deckBPlaying

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(NothingThemeTokens.Surface)
            .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Deck A BPM badge
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = "A · $bpmA",
                color = DeckAAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = if (isInPhase) stringResource(Res.string.dj_in_phase) else if (deckAPlaying && deckBPlaying) {
                    val d = (phaseDiff * beatMsB).roundToInt()
                    if (d > 0) "+${d}ms" else "${d}ms"
                } else {
                    "BPM"
                },
                color = if (isInPhase) Color(0xFF10B981) else NothingThemeTokens.MutedText,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
            )
        }

        // Dual Parallel Scrolling Waveform & Beatgrid Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(NothingThemeTokens.Black)
                .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(8.dp)),
        ) {
            StackedParallelWaveformCanvas(
                deckASeed = deckASeed,
                deckAPosMs = deckAPosMs,
                deckABpm = bpmA,
                deckACues = deckACues,
                deckAColor = DeckAAccent,
                deckBSeed = deckBSeed,
                deckBPosMs = deckBPosMs,
                deckBBpm = bpmB,
                deckBCues = deckBCues,
                deckBColor = DeckBAccent,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Deck B BPM + SYNC button
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "B · $bpmB",
                color = DeckBAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = "BPM",
                color = NothingThemeTokens.MutedText,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isBeatSynced) Color(0xFF10B981).copy(alpha = 0.22f) else NothingThemeTokens.SurfaceElevated)
                .border(
                    width = 1.dp,
                    color = if (isBeatSynced) Color(0xFF10B981) else NothingThemeTokens.Border,
                    shape = RoundedCornerShape(10.dp),
                )
                .clickable(onClick = onSync)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.dj_sync),
                color = if (isBeatSynced) Color(0xFF10B981) else NothingThemeTokens.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
            )
        }
    }
}

/**
 * Clean, uncluttered Deck Card focused purely on track identity, spinning platter scrubbing,
 * timeline seeking, and large Play/Cue transport controls.
 */
@Composable
private fun CompactProDeckCard(
    deckLabel: String,
    accentColor: Color,
    song: Song?,
    isPlaying: Boolean,
    isBraking: Boolean,
    liveGain: Float,
    positionMs: Long,
    durationMs: Long,
    bpm: Int,
    musicalKey: String,
    loopBeats: Int?,
    hotCues: List<Long?>,
    isPflActive: Boolean,
    vuLevel: Float = 0f,
    isDeckA: Boolean,
    onPlayPause: () -> Unit,
    onCue: () -> Unit,
    onSeek: (Long) -> Unit,
    onScrub: (Long) -> Unit,
    onChangeSong: () -> Unit,
    onShareSong: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val glowAlpha = (0.04f + liveGain * 0.14f).coerceIn(0.04f, 0.20f)
    val borderColor = if (liveGain > 0.25f || isPlaying) {
        accentColor.copy(alpha = 0.45f)
    } else {
        NothingThemeTokens.BorderSubtle
    }
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = glowAlpha),
                        NothingThemeTokens.Surface,
                        NothingThemeTokens.Surface,
                    ),
                ),
            )
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Top Header Row: Deck badge + BPM/Key + Active badges + Load Track pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accentColor.copy(alpha = 0.16f))
                            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(50))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = deckLabel,
                            color = accentColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                        )
                    }

                    Text(
                        text = "$bpm BPM · $musicalKey",
                        color = NothingThemeTokens.MutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                    )

                    if (loopBeats != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accentColor.copy(alpha = 0.18f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${loopBeats}B LOOP",
                                color = accentColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }

                    if (isPflActive) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = "Headphone Cue Active",
                            tint = accentColor,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (onShareSong != null) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(NothingThemeTokens.SurfaceElevated)
                                .border(0.75.dp, NothingThemeTokens.BorderSubtle, CircleShape)
                                .clickable(onClick = onShareSong),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(Res.string.dj_share_deck),
                                tint = accentColor,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(NothingThemeTokens.White)
                            .clickable(onClick = onChangeSong)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(Res.string.dj_change),
                                tint = NothingThemeTokens.Black,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = if (song == null) stringResource(Res.string.dj_load) else stringResource(Res.string.dj_change),
                                color = NothingThemeTokens.Black,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }
                }
            }

            // Full-width readable Song Name & Singers above Turntable + Scrubber + Transport
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = song?.title ?: stringResource(Res.string.dj_tap_load_hint),
                    color = NothingThemeTokens.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song?.artist ?: stringResource(Res.string.dj_ready_beatmatch),
                    color = NothingThemeTokens.MutedText,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Middle Row: Vinyl Platter (with progress ring) + Scrubber/VU + Hero Transport
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                NothingTurntable(
                    thumbnailUrl = song?.thumbnailUrl,
                    isPlaying = isPlaying,
                    isDeckA = isDeckA,
                    accentColor = accentColor,
                    progress = progress,
                    onScrub = onScrub,
                    modifier = Modifier.size(70.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DjTimelineScrubber(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        hotCues = hotCues,
                        loopBeats = loopBeats,
                        bpm = bpm,
                        accentColor = accentColor,
                        onSeek = onSeek,
                    )
                    StereoVuMeterBar(
                        level = vuLevel,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Hero Transport Cluster: CUE + Big Play/Pause
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) accentColor else NothingThemeTokens.White)
                            .clickable(onClick = onPlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause $deckLabel" else "Play $deckLabel",
                            tint = NothingThemeTokens.Black,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(NothingThemeTokens.SurfaceElevated)
                            .border(1.dp, NothingThemeTokens.Border, RoundedCornerShape(8.dp))
                            .clickable(onClick = onCue)
                            .padding(horizontal = 11.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isBraking) stringResource(Res.string.dj_stop) else stringResource(Res.string.dj_cue),
                            color = if (isBraking) accentColor else NothingThemeTokens.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Central Mixer + Tabbed Performance Drawer (`MAIN`, `EQ & FILTER`, `LOOPS & CUES`, `TEMPO / PRO`).
 * Replaces 35 cramped mini-chips with spacious, color-coded hardware controls.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProMixerAndPerformanceRack(
    activeTab: DjPerformanceTab,
    onSelectTab: (DjPerformanceTab) -> Unit,
    crossfader: Float,
    curve: CrossfaderCurve,
    gainA: Float,
    gainB: Float,
    deckAVolume: Float,
    deckBVolume: Float,
    deckAFilter: Float,
    deckBFilter: Float,
    lowKillA: Boolean,
    midKillA: Boolean,
    hiKillA: Boolean,
    lowKillB: Boolean,
    midKillB: Boolean,
    hiKillB: Boolean,
    deckALowEq: Float,
    deckAMidEq: Float,
    deckAHighEq: Float,
    deckBLowEq: Float,
    deckBMidEq: Float,
    deckBHighEq: Float,
    stutterA: Float?,
    stutterB: Float?,
    autoMixStyle: AutoMixStyle,
    autoMixBars: Int,
    setlist: List<DjSetEntry>,
    deckALoopBeats: Int?,
    deckBLoopBeats: Int?,
    deckAHotCues: List<Long?>,
    deckBHotCues: List<Long?>,
    deckASpeed: Float,
    deckBSpeed: Float,
    deckAPitchPercent: Float,
    deckBPitchPercent: Float,
    deckABpm: Int,
    deckBBpm: Int,
    keyLockA: Boolean,
    keyLockB: Boolean,
    deckAPlaying: Boolean,
    deckBPlaying: Boolean,
    isBrakingA: Boolean,
    isBrakingB: Boolean,
    pflA: Boolean,
    pflB: Boolean,
    isSplitCueEnabled: Boolean,
    isHamsterMode: Boolean,
    isAutoDropping: Boolean,
    onCrossfaderChange: (Float) -> Unit,
    onCurveToggle: () -> Unit,
    onAutoDrop: () -> Unit,
    onSwapDecks: () -> Unit,
    onCommit: () -> Unit,
    onDeckAVolumeChange: (Float) -> Unit,
    onDeckBVolumeChange: (Float) -> Unit,
    onDeckAFilterChange: (Float) -> Unit,
    onDeckBFilterChange: (Float) -> Unit,
    onToggleLowKillA: () -> Unit,
    onToggleMidKillA: () -> Unit,
    onToggleHiKillA: () -> Unit,
    onToggleLowKillB: () -> Unit,
    onToggleMidKillB: () -> Unit,
    onToggleHiKillB: () -> Unit,
    onToggleLoopA: (Int) -> Unit,
    onToggleLoopB: (Int) -> Unit,
    onBeatJumpA: (Int) -> Unit,
    onBeatJumpB: (Int) -> Unit,
    onTriggerHotCueA: (Int) -> Unit,
    onClearHotCueA: (Int) -> Unit,
    onTriggerHotCueB: (Int) -> Unit,
    onClearHotCueB: (Int) -> Unit,
    onPitchAChange: (Float) -> Unit,
    onPitchBChange: (Float) -> Unit,
    onNudgeA: (Boolean) -> Unit,
    onNudgeB: (Boolean) -> Unit,
    onToggleKeyLockA: () -> Unit,
    onToggleKeyLockB: () -> Unit,
    onBrakeA: () -> Unit,
    onBrakeB: () -> Unit,
    onTogglePflA: () -> Unit,
    onTogglePflB: () -> Unit,
    onToggleSplitCue: () -> Unit,
    onToggleHamster: () -> Unit,
    onDeckAEqChange: (Float, Float, Float) -> Unit,
    onDeckBEqChange: (Float, Float, Float) -> Unit,
    onScaleLoopA: (Float) -> Unit,
    onScaleLoopB: (Float) -> Unit,
    onStartBeatRoll: (Boolean, Float) -> Unit,
    onStopBeatRoll: (Boolean) -> Unit,
    onTriggerPad: (String) -> Unit,
    onAutoMixStyleSelect: (AutoMixStyle) -> Unit,
    onCycleAutoMixBars: () -> Unit,
    onClearSetlist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    val percentA = (gainA * 100f).roundToInt()
    val percentB = (gainB * 100f).roundToInt()

    NothingCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        backgroundColor = NothingThemeTokens.Surface,
        borderColor = NothingThemeTokens.BorderSubtle,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Segmented Performance Tab Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NothingThemeTokens.Black)
                    .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(12.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DjPerformanceTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val bg by animateColorAsState(
                        targetValue = if (selected) NothingThemeTokens.SurfaceElevated else Color.Transparent,
                        animationSpec = tween(150),
                        label = "tabBg",
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(bg)
                            .clickable {
                                haptics.play(Haptic.Tick)
                                onSelectTab(tab)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.localizedLabel(),
                            color = if (selected) NothingThemeTokens.White else NothingThemeTokens.MutedText,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Tab Content Drawer
            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                label = "djTabContent",
            ) { tab ->
                when (tab) {
                    DjPerformanceTab.MAIN -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Dual Deck Channel Volumes (Clear labels & full comfortable touch faders)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                LabeledFaderCard(
                                    title = stringResource(Res.string.dj_deck_a_vol),
                                    valueText = "${(deckAVolume * 100f).roundToInt()}%",
                                    accentColor = DeckAAccent,
                                    value = deckAVolume,
                                    onValueChange = onDeckAVolumeChange,
                                    valueRange = 0f..1f,
                                    modifier = Modifier.weight(1f),
                                )
                                LabeledFaderCard(
                                    title = stringResource(Res.string.dj_deck_b_vol),
                                    valueText = "${(deckBVolume * 100f).roundToInt()}%",
                                    accentColor = DeckBAccent,
                                    value = deckBVolume,
                                    onValueChange = onDeckBVolumeChange,
                                    valueRange = 0f..1f,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            // Clearly Labelled Filter Sweeps
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                LabeledFaderCard(
                                    title = "A FILTER",
                                    valueText = formatFilterLabel(deckAFilter),
                                    accentColor = DeckAAccent,
                                    value = deckAFilter,
                                    onValueChange = onDeckAFilterChange,
                                    valueRange = -1f..1f,
                                    centerDetent = 0f,
                                    detentSnapThreshold = 0.08f,
                                    modifier = Modifier.weight(1f),
                                )
                                LabeledFaderCard(
                                    title = "B FILTER",
                                    valueText = formatFilterLabel(deckBFilter),
                                    accentColor = DeckBAccent,
                                    value = deckBFilter,
                                    onValueChange = onDeckBFilterChange,
                                    valueRange = -1f..1f,
                                    centerDetent = 0f,
                                    detentSnapThreshold = 0.08f,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    DjPerformanceTab.EQ -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Deck3BandEqIsolatorPanel(
                                    title = "DECK A 3-BAND EQ",
                                    accentColor = DeckAAccent,
                                    lowEq = deckALowEq,
                                    midEq = deckAMidEq,
                                    highEq = deckAHighEq,
                                    lowKill = lowKillA,
                                    midKill = midKillA,
                                    hiKill = hiKillA,
                                    onEqChange = onDeckAEqChange,
                                    onToggleLowKill = onToggleLowKillA,
                                    onToggleMidKill = onToggleMidKillA,
                                    onToggleHiKill = onToggleHiKillA,
                                    modifier = Modifier.weight(1f),
                                )
                                Deck3BandEqIsolatorPanel(
                                    title = "DECK B 3-BAND EQ",
                                    accentColor = DeckBAccent,
                                    lowEq = deckBLowEq,
                                    midEq = deckBMidEq,
                                    highEq = deckBHighEq,
                                    lowKill = lowKillB,
                                    midKill = midKillB,
                                    hiKill = hiKillB,
                                    onEqChange = onDeckBEqChange,
                                    onToggleLowKill = onToggleLowKillB,
                                    onToggleMidKill = onToggleMidKillB,
                                    onToggleHiKill = onToggleHiKillB,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                LabeledFaderCard(
                                    title = "A FILTER (LPF ← 0 → HPF)",
                                    valueText = formatFilterLabel(deckAFilter),
                                    accentColor = DeckAAccent,
                                    value = deckAFilter,
                                    onValueChange = onDeckAFilterChange,
                                    valueRange = -1f..1f,
                                    centerDetent = 0f,
                                    detentSnapThreshold = 0.08f,
                                    modifier = Modifier.weight(1f),
                                )
                                LabeledFaderCard(
                                    title = "B FILTER (LPF ← 0 → HPF)",
                                    valueText = formatFilterLabel(deckBFilter),
                                    accentColor = DeckBAccent,
                                    value = deckBFilter,
                                    onValueChange = onDeckBFilterChange,
                                    valueRange = -1f..1f,
                                    centerDetent = 0f,
                                    detentSnapThreshold = 0.08f,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    DjPerformanceTab.LOOPS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DeckLoopsAndCuesRow(
                                label = "DECK A",
                                accentColor = DeckAAccent,
                                loopBeats = deckALoopBeats,
                                hotCues = deckAHotCues,
                                onToggleLoop = onToggleLoopA,
                                onScaleLoop = onScaleLoopA,
                                onBeatJump = onBeatJumpA,
                                onTriggerHotCue = onTriggerHotCueA,
                                onClearHotCue = onClearHotCueA,
                            )
                            DeckLoopsAndCuesRow(
                                label = "DECK B",
                                accentColor = DeckBAccent,
                                loopBeats = deckBLoopBeats,
                                hotCues = deckBHotCues,
                                onToggleLoop = onToggleLoopB,
                                onScaleLoop = onScaleLoopB,
                                onBeatJump = onBeatJumpB,
                                onTriggerHotCue = onTriggerHotCueB,
                                onClearHotCue = onClearHotCueB,
                            )
                        }
                    }

                    DjPerformanceTab.FX -> {
                        DjFxAndSamplerRack(
                            deckAFilter = deckAFilter,
                            deckBFilter = deckBFilter,
                            stutterA = stutterA,
                            stutterB = stutterB,
                            onDeckAFilterChange = onDeckAFilterChange,
                            onDeckBFilterChange = onDeckBFilterChange,
                            onStartBeatRoll = onStartBeatRoll,
                            onStopBeatRoll = onStopBeatRoll,
                            onTriggerPad = onTriggerPad,
                        )
                    }

                    DjPerformanceTab.SETLIST -> {
                        DjSetlistHistoryPanel(
                            entries = setlist,
                            onClear = onClearSetlist,
                        )
                    }

                    DjPerformanceTab.TEMPO -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DjPitchSlider(
                                deckBadge = "A",
                                accentColor = DeckAAccent,
                                speed = deckASpeed,
                                pitchPercent = deckAPitchPercent,
                                keyLocked = keyLockA,
                                baseBpm = deckABpm,
                                onPitchPercentChange = onPitchAChange,
                                onNudge = onNudgeA,
                                onToggleKeyLock = onToggleKeyLockA,
                            )
                            DjPitchSlider(
                                deckBadge = "B",
                                accentColor = DeckBAccent,
                                speed = deckBSpeed,
                                pitchPercent = deckBPitchPercent,
                                keyLocked = keyLockB,
                                baseBpm = deckBBpm,
                                onPitchPercentChange = onPitchBChange,
                                onNudge = onNudgeB,
                                onToggleKeyLock = onToggleKeyLockB,
                            )

                            // Plain-English Pro DJ Toggles + Vinyl Brake
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ProTogglePill(
                                    label = stringResource(Res.string.dj_headphone_a),
                                    active = pflA,
                                    activeColor = DeckAAccent,
                                    onClick = onTogglePflA,
                                    modifier = Modifier.weight(1f),
                                )
                                ProTogglePill(
                                    label = stringResource(Res.string.dj_headphone_b),
                                    active = pflB,
                                    activeColor = DeckBAccent,
                                    onClick = onTogglePflB,
                                    modifier = Modifier.weight(1f),
                                )
                                ProTogglePill(
                                    label = stringResource(Res.string.dj_split_cue),
                                    active = isSplitCueEnabled,
                                    activeColor = DeckBAccent,
                                    onClick = onToggleSplitCue,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                ProTogglePill(
                                    label = if (isBrakingA) stringResource(Res.string.dj_braking_a) else stringResource(Res.string.dj_brake_a),
                                    active = isBrakingA,
                                    enabled = deckAPlaying && !isBrakingA,
                                    activeColor = DeckAAccent,
                                    onClick = onBrakeA,
                                    modifier = Modifier.weight(1f),
                                )
                                ProTogglePill(
                                    label = if (isBrakingB) stringResource(Res.string.dj_braking_b) else stringResource(Res.string.dj_brake_b),
                                    active = isBrakingB,
                                    enabled = deckBPlaying && !isBrakingB,
                                    activeColor = DeckBAccent,
                                    onClick = onBrakeB,
                                    modifier = Modifier.weight(1f),
                                )
                                ProTogglePill(
                                    label = if (isHamsterMode) stringResource(Res.string.dj_fader_rev) else stringResource(Res.string.dj_fader_norm),
                                    active = isHamsterMode,
                                    activeColor = DeckBAccent,
                                    onClick = onToggleHamster,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Always-Visible Master Crossfader
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NothingThemeTokens.Black)
                    .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "A: $percentA%",
                        color = DeckAAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(NothingThemeTokens.SurfaceElevated)
                            .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(50))
                            .clickable(onClick = onCurveToggle)
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = if (curve == CrossfaderCurve.SMOOTH) stringResource(Res.string.dj_smooth_blend) else stringResource(Res.string.dj_scratch_cut),
                            color = NothingThemeTokens.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                        )
                    }
                    Text(
                        text = "B: $percentB%",
                        color = DeckBAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                NothingHardwareFader(
                    value = crossfader,
                    onValueChange = onCrossfaderChange,
                    valueRange = 0f..1f,
                    centerDetent = 0.5f,
                    detentSnapThreshold = 0.03f,
                    trackHeightDp = 20.dp,
                    capWidthDp = 28.dp,
                    capHeightDp = 24.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AutoMixConfigStrip(
                selectedStyle = autoMixStyle,
                bars = autoMixBars,
                onSelectStyle = onAutoMixStyleSelect,
                onCycleBars = onCycleAutoMixBars,
            )

            // Always-Visible Transition Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NothingThemeTokens.SurfaceElevated)
                        .border(
                            1.dp,
                            if (isAutoDropping) DeckBAccent else NothingThemeTokens.Border,
                            RoundedCornerShape(10.dp),
                        )
                        .clickable(enabled = !isAutoDropping, onClick = onAutoDrop)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isAutoDropping) stringResource(Res.string.dj_mixing) else stringResource(Res.string.dj_auto_mix),
                        color = if (isAutoDropping) DeckBAccent else NothingThemeTokens.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NothingThemeTokens.Red.copy(alpha = 0.16f))
                        .border(1.5.dp, NothingThemeTokens.Red, RoundedCornerShape(10.dp))
                        .clickable(onClick = onSwapDecks)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = stringResource(Res.string.dj_swap_decks),
                            tint = NothingThemeTokens.Red,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(Res.string.dj_swap_decks),
                            color = NothingThemeTokens.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NothingThemeTokens.SurfaceElevated)
                        .border(1.dp, NothingThemeTokens.Border, RoundedCornerShape(10.dp))
                        .clickable(onClick = onCommit)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.dj_takeover),
                        color = NothingThemeTokens.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LabeledFaderCard(
    title: String,
    valueText: String,
    accentColor: Color,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    centerDetent: Float? = null,
    detentSnapThreshold: Float = 0.04f,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(NothingThemeTokens.SurfaceElevated)
            .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    enabled = centerDetent != null,
                    onClick = {},
                    onDoubleClick = {
                        if (centerDetent != null) {
                            haptics.play(Haptic.Select)
                            onValueChange(centerDetent)
                        }
                    },
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = NothingThemeTokens.MutedText,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
            )
            Text(
                text = valueText,
                color = accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
        NothingHardwareFader(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            centerDetent = centerDetent,
            detentSnapThreshold = detentSnapThreshold,
            trackHeightDp = 16.dp,
            capWidthDp = 22.dp,
            capHeightDp = 20.dp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeckLoopsAndCuesRow(
    label: String,
    accentColor: Color,
    loopBeats: Int?,
    hotCues: List<Long?>,
    onToggleLoop: (Int) -> Unit,
    onScaleLoop: (Float) -> Unit,
    onBeatJump: (Int) -> Unit,
    onTriggerHotCue: (Int) -> Unit,
    onClearHotCue: (Int) -> Unit,
) {
    val haptics = rememberHaptics()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(NothingThemeTokens.SurfaceElevated)
            .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$label · LOOPS, SCALE & 6 CUES",
                color = accentColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            )
            Text(
                text = stringResource(Res.string.dj_hold_cue_clear),
                color = NothingThemeTokens.MutedText,
                fontSize = 9.sp,
            )
        }

        // Row 1: ½x / 2x loop scaling + 2B / 4B / 8B + Beat Jump -4B / +4B
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(0.5f to "½×", 2.0f to "2×").forEach { (factor, txt) ->
                val enabled = loopBeats != null
                Box(
                    modifier = Modifier
                        .weight(0.85f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (enabled) accentColor.copy(alpha = 0.14f) else NothingThemeTokens.Surface)
                        .border(
                            1.dp,
                            if (enabled) accentColor.copy(alpha = 0.6f) else NothingThemeTokens.BorderSubtle,
                            RoundedCornerShape(8.dp),
                        )
                        .clickable(enabled = enabled) {
                            haptics.play(Haptic.Tick)
                            onScaleLoop(factor)
                        }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = txt,
                        color = if (enabled) accentColor else NothingThemeTokens.MutedText.copy(alpha = 0.5f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }

            listOf(2, 4, 8).forEach { beats ->
                val active = loopBeats == beats
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) accentColor.copy(alpha = 0.22f) else NothingThemeTokens.Surface)
                        .border(1.dp, if (active) accentColor else NothingThemeTokens.BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable {
                            haptics.play(Haptic.Select)
                            onToggleLoop(beats)
                        }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${beats}B",
                        color = if (active) accentColor else NothingThemeTokens.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }

            listOf(-4, 4).forEach { jump ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(NothingThemeTokens.Surface)
                        .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(8.dp))
                        .clickable {
                            haptics.play(Haptic.Tick)
                            onBeatJump(jump)
                        }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (jump > 0) "+${jump}B" else "${jump}B",
                        color = NothingThemeTokens.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }

        // Row 2: 6 Color-Coded Performance Hot Cues (H1..H6)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (i in 0..5) {
                val cuePos = hotCues.getOrNull(i)
                val isSet = cuePos != null
                val cueColor = HotCueColors.getOrElse(i) { accentColor }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSet) cueColor.copy(alpha = 0.20f) else NothingThemeTokens.Surface)
                        .border(
                            1.dp,
                            if (isSet) cueColor else NothingThemeTokens.BorderSubtle,
                            RoundedCornerShape(8.dp),
                        )
                        .combinedClickable(
                            onClick = {
                                haptics.play(Haptic.Select)
                                onTriggerHotCue(i)
                            },
                            onLongClick = {
                                haptics.play(Haptic.Tick)
                                onClearHotCue(i)
                            },
                        )
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (cuePos != null) {
                            val sec = cuePos / 1000L
                            String.format("%d:%02d", sec / 60, sec % 60)
                        } else {
                            "H${i + 1}"
                        },
                        color = if (isSet) cueColor else NothingThemeTokens.MutedText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DjPitchSlider(
    deckBadge: String,
    accentColor: Color,
    speed: Float,
    pitchPercent: Float,
    keyLocked: Boolean,
    baseBpm: Int,
    onPitchPercentChange: (Float) -> Unit,
    onNudge: (Boolean) -> Unit,
    onToggleKeyLock: () -> Unit,
) {
    val haptics = rememberHaptics()
    val dynamicBpm = (baseBpm * speed).roundToInt()
    val pctVal = pitchPercent * 100f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(NothingThemeTokens.SurfaceElevated)
            .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = deckBadge,
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(if (keyLocked) NothingThemeTokens.Surface else accentColor.copy(alpha = 0.20f))
                .border(1.dp, if (keyLocked) NothingThemeTokens.BorderSubtle else accentColor, RoundedCornerShape(6.dp))
                .clickable {
                    haptics.play(Haptic.Select)
                    onToggleKeyLock()
                }
                .padding(horizontal = 7.dp, vertical = 5.dp),
        ) {
            Text(
                text = if (keyLocked) stringResource(Res.string.dj_key_lock) else stringResource(Res.string.dj_pitch),
                color = if (keyLocked) NothingThemeTokens.White else accentColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(NothingThemeTokens.Surface)
                .border(1.dp, NothingThemeTokens.Border, CircleShape)
                .clickable {
                    haptics.play(Haptic.Tick)
                    onNudge(false)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("-", color = NothingThemeTokens.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Box(modifier = Modifier.weight(1f)) {
            NothingHardwareFader(
                value = pitchPercent,
                onValueChange = onPitchPercentChange,
                valueRange = -0.16f..0.16f,
                centerDetent = 0.0f,
                detentSnapThreshold = 0.012f,
                trackHeightDp = 16.dp,
                capWidthDp = 20.dp,
                capHeightDp = 20.dp,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(NothingThemeTokens.Surface)
                .border(1.dp, NothingThemeTokens.Border, CircleShape)
                .clickable {
                    haptics.play(Haptic.Tick)
                    onNudge(true)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text("+", color = NothingThemeTokens.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Text(
            text = String.format("%+.1f%% (%d)", pctVal, dynamicBpm),
            color = if (pitchPercent != 0.0f) accentColor else NothingThemeTokens.MutedText,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun ProTogglePill(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = rememberHaptics()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) activeColor.copy(alpha = 0.20f) else NothingThemeTokens.SurfaceElevated)
            .border(1.dp, if (active) activeColor else NothingThemeTokens.BorderSubtle, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled) {
                haptics.play(Haptic.Select)
                onClick()
            }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = when {
                !enabled -> NothingThemeTokens.MutedText.copy(alpha = 0.45f)
                active -> activeColor
                else -> NothingThemeTokens.White
            },
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatFilterLabel(value: Float): String = when {
    abs(value) < 0.05f -> "OFF"
    value < 0f -> "LPF ${(abs(value) * 100f).roundToInt()}%"
    else -> "HPF ${(value * 100f).roundToInt()}%"
}

/**
 * Interactive vinyl turntable with glowing color-coded progress arc and polar touch scrubbing.
 */
@Composable
private fun NothingTurntable(
    thumbnailUrl: String?,
    isPlaying: Boolean,
    isDeckA: Boolean,
    accentColor: Color,
    progress: Float,
    onScrub: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    var rotationAngle by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastAngleRad by remember { mutableFloatStateOf(0f) }
    var lastEventTimeMs by remember { mutableLongStateOf(0L) }
    var lastHapticTickAngle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, isDragging) {
        var lastFrameNs = 0L
        while (isActive && isPlaying && !isDragging) {
            withFrameNanos { frameNs ->
                if (lastFrameNs != 0L) {
                    val deltaSec = (frameNs - lastFrameNs) / 1_000_000_000f
                    rotationAngle = (rotationAngle + deltaSec * 120f) % 360f
                }
                lastFrameNs = frameNs
            }
        }
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(NothingThemeTokens.Black)
            .pointerInput(isDeckA) {
                detectDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        lastAngleRad = atan2(offset.y - cy, offset.x - cx)
                        lastEventTimeMs = System.currentTimeMillis()
                        lastHapticTickAngle = rotationAngle
                        haptics.play(Haptic.Select)
                        DjBridge.current.onPlatterTouchDown(isDeckA)
                    },
                    onDragEnd = {
                        isDragging = false
                        DjBridge.current.onPlatterTouchUp(isDeckA)
                    },
                    onDragCancel = {
                        isDragging = false
                        DjBridge.current.onPlatterTouchUp(isDeckA)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val now = System.currentTimeMillis()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val currentAngleRad = atan2(change.position.y - cy, change.position.x - cx)

                        var deltaAngleRad = currentAngleRad - lastAngleRad
                        while (deltaAngleRad > PI) deltaAngleRad -= (2.0 * PI).toFloat()
                        while (deltaAngleRad < -PI) deltaAngleRad += (2.0 * PI).toFloat()

                        val deltaAngleDeg = (deltaAngleRad * 180.0f / PI.toFloat())
                        val dtSec = ((now - lastEventTimeMs).coerceAtLeast(1L)).toFloat() / 1000.0f
                        val velocityDegPerSec = deltaAngleDeg / dtSec
                        val normalizedVelocity = (velocityDegPerSec / 45.0f).coerceIn(-30.0f, 30.0f)
                        val isForward = deltaAngleDeg >= 0f

                        rotationAngle = (rotationAngle + deltaAngleDeg) % 360f
                        lastAngleRad = currentAngleRad
                        lastEventTimeMs = now

                        if (abs(rotationAngle - lastHapticTickAngle) >= 14.0f) {
                            haptics.play(Haptic.Tick)
                            lastHapticTickAngle = rotationAngle
                        }

                        DjBridge.current.onPlatterScratch(isDeckA, normalizedVelocity, isForward)
                        val scrubDeltaMs = (deltaAngleDeg * 18.0f).toLong()
                        onScrub(scrubDeltaMs)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        // Outer progress ring (stationary)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 2.5.dp.toPx()
            drawArc(
                color = NothingThemeTokens.BorderSubtle,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke),
            )
            if (progress > 0f) {
                drawArc(
                    color = if (isDragging) NothingThemeTokens.White else accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }

        // Vinyl micro-grooves
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .graphicsLayer { rotationZ = rotationAngle },
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            val grooveColor = Color.White.copy(alpha = 0.06f)
            for (step in 1..5) {
                drawCircle(
                    color = grooveColor,
                    radius = radius * (0.48f + step * 0.09f),
                    center = center,
                    style = Stroke(width = 0.8.dp.toPx()),
                )
            }
        }

        // Rotating album art center disc
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .border(1.dp, accentColor.copy(alpha = 0.5f), CircleShape)
                .graphicsLayer { rotationZ = rotationAngle },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1A20))
                    .border(0.5.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
        }
    }
}

/**
 * Clean linear timeline progress scrubber with hot cue pins, loop highlight, and single crisp timestamp row.
 */
@Composable
private fun DjTimelineScrubber(
    positionMs: Long,
    durationMs: Long,
    hotCues: List<Long?>,
    loopBeats: Int?,
    bpm: Int,
    accentColor: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDur = durationMs.coerceAtLeast(1L)
    val currentFraction = if (isDragging) dragFraction else (positionMs.toFloat() / safeDur).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .pointerInput(safeDur) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        haptics.play(Haptic.Select)
                        onSeek((f * safeDur).toLong())
                    }
                }
                .pointerInput(safeDur) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            haptics.play(Haptic.Select)
                        },
                        onDragEnd = {
                            onSeek((dragFraction * safeDur).toLong())
                            isDragging = false
                            haptics.play(Haptic.Tick)
                        },
                        onDragCancel = { isDragging = false },
                        onDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                val railY = size.height / 2f
                val strokeW = 3.5.dp.toPx()

                drawLine(
                    color = NothingThemeTokens.BorderSubtle,
                    start = Offset(0f, railY),
                    end = Offset(size.width, railY),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round,
                )

                if (loopBeats != null && bpm > 0) {
                    val beatMs = 60_000L / bpm
                    val loopDur = loopBeats * beatMs
                    val loopStartX = (positionMs.toFloat() / safeDur).coerceIn(0f, 1f) * size.width
                    val loopEndX = ((positionMs + loopDur).toFloat() / safeDur).coerceIn(0f, 1f) * size.width
                    drawLine(
                        color = accentColor.copy(alpha = 0.5f),
                        start = Offset(loopStartX, railY),
                        end = Offset(loopEndX, railY),
                        strokeWidth = strokeW + 3f,
                    )
                }

                val progressX = currentFraction * size.width
                if (progressX > 0f) {
                    drawLine(
                        color = accentColor,
                        start = Offset(0f, railY),
                        end = Offset(progressX, railY),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round,
                    )
                }

                hotCues.forEach { cueMs ->
                    if (cueMs != null && cueMs in 0..safeDur) {
                        val cueX = (cueMs.toFloat() / safeDur).coerceIn(0f, 1f) * size.width
                        drawLine(
                            color = NothingThemeTokens.White,
                            start = Offset(cueX, railY - 5.dp.toPx()),
                            end = Offset(cueX, railY + 5.dp.toPx()),
                            strokeWidth = 1.8.dp.toPx(),
                        )
                    }
                }

                drawCircle(
                    color = NothingThemeTokens.White,
                    radius = if (isDragging) 6.dp.toPx() else 4.5.dp.toPx(),
                    center = Offset(progressX, railY),
                )
                drawCircle(
                    color = accentColor,
                    radius = if (isDragging) 3.5.dp.toPx() else 2.5.dp.toPx(),
                    center = Offset(progressX, railY),
                )
            }
        }

        val displayPos = if (isDragging) (dragFraction * safeDur).toLong() else positionMs
        val posSec = displayPos / 1000L
        val remSec = ((safeDur - displayPos).coerceAtLeast(0L)) / 1000L
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDeckTime(posSec),
                color = if (isDragging) accentColor else NothingThemeTokens.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = formatDeckTime(remSec, negative = true),
                color = NothingThemeTokens.MutedText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

/**
 * DJ Setlist and Universal Search modal with harmonic key compatibility and deck-colored load buttons.
 */
@Composable
private fun DjQueueAndSearchModal(
    currentSongA: Song?,
    currentSongB: Song?,
    targetDeck: DjDeckTarget,
    onTargetDeckChange: (DjDeckTarget) -> Unit,
    queue: List<Song>,
    onDismiss: () -> Unit,
    onSelectSongA: (Song) -> Unit,
    onSelectSongB: (Song) -> Unit,
    onReorder: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
) {
    val haptics = rememberHaptics()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<Song>>(emptyList()) }
    var resolvedLinkNotice by remember { mutableStateOf<String?>(null) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var retryTrigger by remember { mutableIntStateOf(0) }
    var searchJob by remember { mutableStateOf<Job?>(null) }

    val profileA = remember(currentSongA?.videoId) {
        currentSongA?.let { AuraNeuralDjEngine.analyzeSong(it) }
    }

    LaunchedEffect(searchQuery, retryTrigger) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            searchResults = emptyList()
            resolvedLinkNotice = null
            searchError = null
            isSearching = false
            return@LaunchedEffect
        }
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(350L)
            isSearching = true
            resolvedLinkNotice = null
            searchError = null
            try {
                val parsedLink = YouTubeLinkParser.parse(q)
                if (parsedLink != null) {
                    YouTubeLinkResolver.resolve(parsedLink).fold(
                        onSuccess = { resolved ->
                            when (resolved) {
                                is ResolvedYouTubeLink.Track -> {
                                    val studio = runCatching {
                                        YouTubeLinkResolver.findStudioMatch(resolved)
                                    }.getOrNull()
                                    val list = listOfNotNull(studio, resolved.videoSong)
                                        .distinctBy { it.videoId }
                                    searchResults = list
                                    resolvedLinkNotice = if (studio != null) {
                                        "YouTube link resolved · Studio & Video audio ready for Deck A / B"
                                    } else {
                                        "YouTube link resolved · Tap A or B to load"
                                    }
                                }
                                is ResolvedYouTubeLink.Collection -> {
                                    searchResults = resolved.songs
                                    resolvedLinkNotice = "${resolved.title} (${resolved.songs.size} tracks) · Tap A or B"
                                }
                            }
                        },
                        onFailure = { err ->
                            searchError = err.message ?: "Could not resolve YouTube link"
                        },
                    )
                } else {
                    val res = YtMusicRepository.search(q, SearchFilter.SONGS)
                    if (res.isSuccess) {
                        searchResults = res.getOrNull().orEmpty().mapNotNull { item ->
                            when (item) {
                                is SearchResult.Track -> item.song
                                is SearchResult.TopTrack -> item.song
                                else -> null
                            }
                        }
                    } else {
                        searchError = res.exceptionOrNull()?.message ?: "Search failed"
                    }
                }
            } catch (c: kotlinx.coroutines.CancellationException) {
                throw c
            } catch (e: Exception) {
                searchError = e.message ?: "Search failed"
            } finally {
                isSearching = false
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        NothingCard(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(2.dp),
            shape = RoundedCornerShape(24.dp),
            backgroundColor = NothingThemeTokens.Surface,
            borderColor = NothingThemeTokens.Border,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.dj_queue_search_title),
                        color = NothingThemeTokens.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    CircleGlyph(
                        icon = Icons.Rounded.Close,
                        contentDescription = stringResource(Res.string.close),
                        onClick = onDismiss,
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NothingPill(
                        text = stringResource(Res.string.dj_load_deck_a),
                        onClick = {
                            haptics.play(Haptic.Select)
                            onTargetDeckChange(DjDeckTarget.DECK_A)
                        },
                        isActive = targetDeck == DjDeckTarget.DECK_A,
                        modifier = Modifier.weight(1f),
                    )
                    NothingPill(
                        text = stringResource(Res.string.dj_load_deck_b),
                        onClick = {
                            haptics.play(Haptic.Select)
                            onTargetDeckChange(DjDeckTarget.DECK_B)
                        },
                        isActive = targetDeck == DjDeckTarget.DECK_B,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NothingThemeTokens.SurfaceElevated)
                        .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = NothingThemeTokens.MutedText,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(
                            color = NothingThemeTokens.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(DeckAAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.dj_search_hint),
                                    color = NothingThemeTokens.MutedText,
                                    fontSize = 13.sp,
                                )
                            }
                            innerTextField()
                        },
                    )
                    if (searchQuery.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(NothingThemeTokens.Border)
                                .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                    searchQuery = ""
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = NothingThemeTokens.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                if (searchQuery.isNotBlank()) {
                    if (isSearching) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(Res.string.dj_searching),
                                color = NothingThemeTokens.MutedText,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    } else if (searchError != null) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = searchError ?: stringResource(Res.string.dj_search_failed),
                                color = DeckBAccent,
                                fontSize = 12.sp,
                            )
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = { retryTrigger++ }) {
                                Text(stringResource(Res.string.retry), color = NothingThemeTokens.White)
                            }
                        }
                    } else if (searchResults.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = stringResource(Res.string.dj_no_tracks_found, searchQuery),
                                color = NothingThemeTokens.MutedText,
                                fontSize = 12.sp,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            resolvedLinkNotice?.let { notice ->
                                item(key = "yt_link_resolved_notice") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF10B981).copy(alpha = 0.14f))
                                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = notice,
                                            color = Color(0xFF10B981),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            items(searchResults.distinctBy { it.videoId }, key = { it.videoId }) { s ->
                                val songProfile = remember(s.videoId) { AuraNeuralDjEngine.analyzeSong(s) }
                                val relationship = if (profileA != null) {
                                    profileA.key.getRelationship(songProfile.key)
                                } else {
                                    HarmonicRelationship.EXACT
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NothingThemeTokens.SurfaceElevated)
                                        .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(12.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AsyncImage(
                                        model = s.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .thumbnailBorder(RoundedCornerShape(8.dp))
                                            .background(NothingThemeTokens.Surface),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.title,
                                            color = NothingThemeTokens.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = s.artist,
                                            color = NothingThemeTokens.MutedText,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${songProfile.bpm} BPM | ${songProfile.key}",
                                            color = NothingThemeTokens.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        val isGood = relationship.isCompatible
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(NothingThemeTokens.Surface)
                                                .border(
                                                    0.5.dp,
                                                    if (isGood) Color(0xFF10B981) else NothingThemeTokens.Border,
                                                    RoundedCornerShape(4.dp),
                                                )
                                                .padding(horizontal = 4.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = relationship.label,
                                                color = if (isGood) Color(0xFF10B981) else NothingThemeTokens.MutedText,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(6.dp))

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (targetDeck == DjDeckTarget.DECK_A) DeckAAccent else NothingThemeTokens.Surface)
                                                .border(1.dp, DeckAAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                                .clickable {
                                                    haptics.play(Haptic.Select)
                                                    onSelectSongA(s)
                                                }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                        ) {
                                            Text(
                                                text = "A",
                                                color = if (targetDeck == DjDeckTarget.DECK_A) NothingThemeTokens.Black else DeckAAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (targetDeck == DjDeckTarget.DECK_B) DeckBAccent else NothingThemeTokens.Surface)
                                                .border(1.dp, DeckBAccent.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                                .clickable {
                                                    haptics.play(Haptic.Select)
                                                    onSelectSongB(s)
                                                }
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                        ) {
                                            Text(
                                                text = "B",
                                                color = if (targetDeck == DjDeckTarget.DECK_B) NothingThemeTokens.Black else DeckBAccent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val queueKeys = remember(queue) {
                        val counts = HashMap<String, Int>(queue.size)
                        queue.map { song ->
                            val seen = (counts[song.videoId] ?: 0) + 1
                            counts[song.videoId] = seen
                            "q_${song.videoId}#$seen"
                        }
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item(key = "section_deck_a") {
                            Text(
                                text = "DECK A (MASTER)",
                                color = DeckAAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                            )
                        }

                        if (currentSongA != null) {
                            item(key = "deck_a_${currentSongA.videoId}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NothingThemeTokens.SurfaceElevated)
                                        .border(1.dp, DeckAAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Playing",
                                        tint = DeckAAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    AsyncImage(
                                        model = currentSongA.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .thumbnailBorder(RoundedCornerShape(6.dp)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentSongA.title,
                                            color = NothingThemeTokens.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = currentSongA.artist,
                                            color = NothingThemeTokens.MutedText,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "section_deck_b") {
                            Text(
                                text = "DECK B (STANDBY)",
                                color = DeckBAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                            )
                        }

                        if (currentSongB != null) {
                            item(key = "deck_b_${currentSongB.videoId}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NothingThemeTokens.SurfaceElevated)
                                        .border(1.dp, DeckBAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(NothingThemeTokens.Surface)
                                            .border(0.5.dp, DeckBAccent.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "CUE",
                                            color = DeckBAccent,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    AsyncImage(
                                        model = currentSongB.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .thumbnailBorder(RoundedCornerShape(6.dp)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = currentSongB.title,
                                            color = NothingThemeTokens.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = currentSongB.artist,
                                            color = NothingThemeTokens.MutedText,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "section_queue") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "UP NEXT IN QUEUE (${queue.size})",
                                    color = NothingThemeTokens.MutedText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                )
                                Text(
                                    text = "DRAG TO REORDER",
                                    color = NothingThemeTokens.MutedText.copy(alpha = 0.6f),
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }

                        if (queue.isEmpty()) {
                            item(key = "empty_queue") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "No other songs in queue. Search above to add songs.",
                                        color = NothingThemeTokens.MutedText,
                                        fontSize = 11.5.sp,
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(queue, key = { index, _ -> queueKeys[index] }) { index, s ->
                                val songProfile = remember(s.videoId) { AuraNeuralDjEngine.analyzeSong(s) }
                                val relationship = if (profileA != null) {
                                    profileA.key.getRelationship(songProfile.key)
                                } else {
                                    HarmonicRelationship.EXACT
                                }

                                val density = LocalDensity.current
                                var dragOffsetY by remember { mutableFloatStateOf(0f) }
                                var rowHeightPx by remember { mutableFloatStateOf(0f) }
                                val spacingPx = with(density) { 6.dp.toPx() }
                                val fallbackStridePx = with(density) { 56.dp.toPx() }
                                val stridePx = if (rowHeightPx > 0f) rowHeightPx + spacingPx else fallbackStridePx
                                val currentIndex by rememberUpdatedState(index)
                                val currentQueueSize by rememberUpdatedState(queue.size)
                                val currentOnReorder by rememberUpdatedState(onReorder)
                                val currentStridePx by rememberUpdatedState(stridePx)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (dragOffsetY != 0f) 1f else 0f)
                                        .onSizeChanged { rowHeightPx = it.height.toFloat() }
                                        .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NothingThemeTokens.SurfaceElevated)
                                        .border(1.dp, NothingThemeTokens.BorderSubtle, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .pointerInput(Unit) {
                                                detectDragGestures(
                                                    onDragStart = { haptics.play(Haptic.Select) },
                                                    onDragEnd = { dragOffsetY = 0f },
                                                    onDragCancel = { dragOffsetY = 0f },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetY += dragAmount.y
                                                        val stride = currentStridePx
                                                        val threshold = stride * 0.65f
                                                        val idx = currentIndex
                                                        if (dragOffsetY > threshold && idx + 1 < currentQueueSize) {
                                                            haptics.play(Haptic.Tick)
                                                            currentOnReorder(idx, idx + 1)
                                                            dragOffsetY -= stride
                                                        } else if (dragOffsetY < -threshold && idx > 0) {
                                                            haptics.play(Haptic.Tick)
                                                            currentOnReorder(idx, idx - 1)
                                                            dragOffsetY += stride
                                                        }
                                                    },
                                                )
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragHandle,
                                            contentDescription = "Drag to reorder",
                                            tint = NothingThemeTokens.MutedText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }

                                    Spacer(Modifier.width(4.dp))

                                    AsyncImage(
                                        model = s.thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .thumbnailBorder(RoundedCornerShape(6.dp))
                                            .background(NothingThemeTokens.Surface),
                                    )

                                    Spacer(Modifier.width(8.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = s.title,
                                            color = NothingThemeTokens.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = s.artist,
                                            color = NothingThemeTokens.MutedText,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Spacer(Modifier.width(6.dp))

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${songProfile.bpm} BPM | ${songProfile.key}",
                                            color = NothingThemeTokens.White,
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        val isGood = relationship.isCompatible
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(NothingThemeTokens.Surface)
                                                .border(
                                                    0.5.dp,
                                                    if (isGood) Color(0xFF10B981) else NothingThemeTokens.Border,
                                                    RoundedCornerShape(4.dp),
                                                )
                                                .padding(horizontal = 4.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = relationship.label,
                                                color = if (isGood) Color(0xFF10B981) else NothingThemeTokens.MutedText,
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(6.dp))

                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(NothingThemeTokens.Surface)
                                                .border(0.8.dp, DeckAAccent.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                                                .clickable {
                                                    haptics.play(Haptic.Select)
                                                    onSelectSongA(s)
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        ) {
                                            Text("A", color = DeckAAccent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(NothingThemeTokens.Surface)
                                                .border(0.8.dp, DeckBAccent.copy(alpha = 0.6f), RoundedCornerShape(5.dp))
                                                .clickable {
                                                    haptics.play(Haptic.Select)
                                                    onSelectSongB(s)
                                                }
                                                .padding(horizontal = 6.dp, vertical = 4.dp),
                                        ) {
                                            Text("B", color = DeckBAccent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Spacer(Modifier.width(4.dp))

                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.play(Haptic.Tick)
                                                onRemoveItem(index)
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove from Queue",
                                            tint = NothingThemeTokens.MutedText,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDeckTime(totalSeconds: Long, negative: Boolean = false): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = (safe / 60L).toString().padStart(2, '0')
    val secs = (safe % 60L).toString().padStart(2, '0')
    return if (negative) "-$mins:$secs" else "$mins:$secs"
}
