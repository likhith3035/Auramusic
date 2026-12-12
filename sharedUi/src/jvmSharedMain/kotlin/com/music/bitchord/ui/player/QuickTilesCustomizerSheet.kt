package com.music.bitchord.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DiscFull
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.music.bitchord.data.settings.PlayerQuickTile
import com.music.bitchord.sharedui.resources.*
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.icons.BitChordIcons
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PlayerQuickTile.localizedLabel(): String = when (this) {
    PlayerQuickTile.LIKE -> stringResource(Res.string.quick_tile_like)
    PlayerQuickTile.DOWNLOAD -> stringResource(Res.string.quick_tile_download)
    PlayerQuickTile.SLEEP_TIMER -> stringResource(Res.string.quick_tile_sleep_timer)
    PlayerQuickTile.DJ_MODE -> stringResource(Res.string.quick_tile_dj_mode)
    PlayerQuickTile.VOICE -> stringResource(Res.string.quick_tile_voice)
    PlayerQuickTile.VISUALIZER -> stringResource(Res.string.quick_tile_visualizer)
    PlayerQuickTile.LYRICS -> stringResource(Res.string.quick_tile_lyrics)
    PlayerQuickTile.QUEUE -> stringResource(Res.string.quick_tile_queue)
    PlayerQuickTile.SHUFFLE -> stringResource(Res.string.quick_tile_shuffle)
    PlayerQuickTile.REPEAT -> stringResource(Res.string.quick_tile_repeat)
    PlayerQuickTile.AUTOPLAY -> stringResource(Res.string.quick_tile_autoplay)
    PlayerQuickTile.OUTPUT -> stringResource(Res.string.quick_tile_output)
    PlayerQuickTile.LISTEN_TOGETHER -> stringResource(Res.string.quick_tile_listen_together)
    PlayerQuickTile.SHARE -> stringResource(Res.string.quick_tile_share)
    PlayerQuickTile.MORE -> stringResource(Res.string.quick_tile_more)
}

internal fun resolveTileVariantIcon(
    tile: PlayerQuickTile,
    variantId: String? = null,
    liked: Boolean = false,
    downloaded: Boolean = false,
    showRevertCue: Boolean = false,
): ImageVector {
    val variant = variantId ?: PlayerQuickTile.iconVariantsFor(tile).firstOrNull()
    return when (tile) {
        PlayerQuickTile.LIKE -> when (variant) {
            "star" -> Icons.Rounded.Star
            "thumb" -> Icons.Rounded.ThumbUp
            else -> if (liked) BitChordIcons.HeartFilled else BitChordIcons.Heart
        }
        PlayerQuickTile.DOWNLOAD -> when (variant) {
            "cloud" -> Icons.Rounded.CloudDownload
            "save" -> Icons.Rounded.SaveAlt
            else -> if (downloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download
        }
        PlayerQuickTile.SLEEP_TIMER -> when (variant) {
            "timer" -> Icons.Rounded.Timer
            "hourglass" -> Icons.Rounded.HourglassBottom
            else -> Icons.Rounded.Bedtime
        }
        PlayerQuickTile.DJ_MODE -> when (variant) {
            "equalizer" -> Icons.Rounded.Equalizer
            "tune" -> Icons.Rounded.Tune
            else -> Icons.Rounded.DiscFull
        }
        PlayerQuickTile.VOICE -> when (variant) {
            "graphic_eq" -> Icons.Rounded.GraphicEq
            "radar" -> Icons.Rounded.Sensors
            else -> Icons.Rounded.Mic
        }
        PlayerQuickTile.VISUALIZER -> when (variant) {
            "equalizer" -> Icons.Rounded.Equalizer
            "waves" -> Icons.Rounded.Waves
            else -> Icons.Rounded.GraphicEq
        }
        PlayerQuickTile.LYRICS -> BitChordIcons.Lyrics
        PlayerQuickTile.QUEUE -> BitChordIcons.Queue
        PlayerQuickTile.SHUFFLE -> BitChordIcons.Shuffle
        PlayerQuickTile.REPEAT -> BitChordIcons.Repeat
        PlayerQuickTile.AUTOPLAY -> BitChordIcons.Infinity
        PlayerQuickTile.OUTPUT -> Icons.Rounded.Cast
        PlayerQuickTile.LISTEN_TOGETHER -> Icons.Rounded.Groups
        PlayerQuickTile.SHARE -> when (variant) {
            "ios_share" -> Icons.Rounded.IosShare
            "send" -> Icons.AutoMirrored.Rounded.Send
            else -> Icons.Rounded.Share
        }
        PlayerQuickTile.MORE -> when {
            showRevertCue -> Icons.AutoMirrored.Rounded.Undo
            variant == "tune" -> Icons.Rounded.Tune
            variant == "apps" -> Icons.Rounded.Apps
            else -> Icons.Rounded.MoreHoriz
        }
    }
}

/**
 * Sleek Apple-Music / Control-Center frosted dock sitting cleanly below the volume bar,
 * flanked by direct Lyrics (left) and Queue (right) triggers so nothing crowds lyrics or
 * the timeline above.
 *
 * Inactive tiles stay clean unboxed glyphs inside one shared translucent capsule; active
 * tiles softly illuminate; tapping the chevron (or long-pressing the dock) reveals overflow
 * controls and the quick-tile customizer.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
internal fun PlayerQuickControlsBar(
    tiles: List<PlayerQuickTile>,
    visibleCount: Int,
    iconOverrides: Map<PlayerQuickTile, String> = emptyMap(),
    liked: Boolean,
    downloaded: Boolean,
    canDownload: Boolean,
    sleepTimerActive: Boolean,
    djActive: Boolean,
    voiceAvailable: Boolean,
    voiceListening: Boolean,
    visualizerActive: Boolean,
    lyricsOpen: Boolean,
    queueOpen: Boolean,
    shuffleEnabled: Boolean,
    repeatActive: Boolean,
    autoplayEnabled: Boolean,
    showRevertCue: Boolean,
    onTileClick: (PlayerQuickTile) -> Unit,
    onOpenCustomizer: () -> Unit,
    leadingGlyph: (@Composable () -> Unit)? = null,
    trailingGlyph: (@Composable () -> Unit)? = null,
    trackKey: Any = "",
    moreAnchorModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    var expanded by remember { mutableStateOf(false) }

    val availableTiles = remember(tiles, canDownload, voiceAvailable) {
        tiles.filter { tile ->
            when (tile) {
                PlayerQuickTile.DOWNLOAD -> canDownload
                PlayerQuickTile.VOICE -> voiceAvailable
                else -> true
            }
        }
    }
    val primaryCount = if (visibleCount <= 0) availableTiles.size else visibleCount.coerceAtLeast(1)
    val primaryTiles = availableTiles.take(primaryCount)
    val overflowTiles = if (availableTiles.size > primaryTiles.size) {
        availableTiles.drop(primaryTiles.size)
    } else emptyList()

    fun resolveActive(tile: PlayerQuickTile): Boolean = when (tile) {
        PlayerQuickTile.LIKE -> liked
        PlayerQuickTile.DOWNLOAD -> downloaded
        PlayerQuickTile.SLEEP_TIMER -> sleepTimerActive
        PlayerQuickTile.DJ_MODE -> djActive
        PlayerQuickTile.VOICE -> voiceListening
        PlayerQuickTile.VISUALIZER -> visualizerActive
        PlayerQuickTile.LYRICS -> lyricsOpen
        PlayerQuickTile.QUEUE -> queueOpen
        PlayerQuickTile.SHUFFLE -> shuffleEnabled
        PlayerQuickTile.REPEAT -> repeatActive
        PlayerQuickTile.AUTOPLAY -> autoplayEnabled
        PlayerQuickTile.OUTPUT -> false
        PlayerQuickTile.LISTEN_TOGETHER -> false
        PlayerQuickTile.SHARE -> false
        PlayerQuickTile.MORE -> showRevertCue
    }

    fun resolveIcon(tile: PlayerQuickTile): ImageVector = resolveTileVariantIcon(
        tile = tile,
        variantId = iconOverrides[tile],
        liked = liked,
        downloaded = downloaded,
        showRevertCue = showRevertCue,
    )

    val denseBar = primaryTiles.size >= 6
    val chipSize = if (denseBar) 31.dp else 34.dp
    val glyphSize = if (denseBar) 17.dp else 18.dp
    val chipGap = if (denseBar) 2.dp else 3.dp

    @Composable
    fun renderDockGlyph(tile: PlayerQuickTile, chipModifier: Modifier = Modifier) {
        val active = resolveActive(tile)
        val icon = resolveIcon(tile)
        val pillColor by animateColorAsState(
            targetValue = when {
                tile == PlayerQuickTile.LIKE && liked -> LoveHeartTint.copy(alpha = 0.22f)
                active -> Color.White.copy(alpha = 0.22f)
                else -> Color.Transparent
            },
            animationSpec = tween(160),
            label = "quickTilePill",
        )
        val tint = if (active) Color.White else Color.White.copy(alpha = 0.78f)
        val anchorMod = if (tile == PlayerQuickTile.MORE) moreAnchorModifier else Modifier

        Box(
            modifier = chipModifier
                .then(anchorMod)
                .size(chipSize)
                .clip(CircleShape)
                .background(pillColor)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        haptics.play(
                            if (tile == PlayerQuickTile.LIKE) {
                                if (liked) Haptic.ToggleOff else Haptic.ToggleOn
                            } else {
                                Haptic.Tick
                            },
                        )
                        onTileClick(tile)
                    },
                    onLongClick = {
                        haptics.play(Haptic.Select)
                        onOpenCustomizer()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (tile == PlayerQuickTile.LIKE && (iconOverrides[tile] == null || iconOverrides[tile] == "heart")) {
                AnimatedHeartIcon(
                    liked = liked,
                    trackKey = trackKey,
                    contentDescription = tile.localizedLabel(),
                    size = glyphSize,
                    inactiveTint = tint,
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = tile.localizedLabel(),
                    tint = tint,
                    modifier = Modifier.size(glyphSize),
                )
            }
        }
    }

    @Composable
    fun renderExpandedTile(tile: PlayerQuickTile) {
        val active = resolveActive(tile)
        val icon = resolveIcon(tile)
        val bg = if (active) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f)
        val border = if (active) Color.White.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.10f)
        val anchorMod = if (tile == PlayerQuickTile.MORE) moreAnchorModifier else Modifier

        Row(
            modifier = anchorMod
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .border(0.75.dp, border, RoundedCornerShape(14.dp))
                .clickable {
                    haptics.play(Haptic.Tick)
                    onTileClick(tile)
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (tile == PlayerQuickTile.LIKE && (iconOverrides[tile] == null || iconOverrides[tile] == "heart")) {
                AnimatedHeartIcon(
                    liked = liked,
                    trackKey = trackKey,
                    contentDescription = null,
                    size = 16.dp,
                    inactiveTint = Color.White.copy(alpha = if (active) 1f else 0.82f),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = if (active) 1f else 0.82f),
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = tile.localizedLabel(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = if (active) 1f else 0.86f),
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(180)),
            exit = shrinkVertically(tween(150)),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.42f),
                border = androidx.compose.foundation.BorderStroke(0.75.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (overflowTiles.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            overflowTiles.forEach { tile -> renderExpandedTile(tile) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                                .clickable {
                                    haptics.play(Haptic.Select)
                                    expanded = false
                                    onOpenCustomizer()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(Res.string.customize_icons),
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            if (leadingGlyph != null) leadingGlyph() else Spacer(Modifier.width(4.dp))

            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = if (denseBar) 5.dp else 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(chipGap, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                primaryTiles.forEach { tile ->
                    renderDockGlyph(tile)
                }
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .width(1.dp)
                        .height(16.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )
                Box(
                    modifier = Modifier
                        .size(if (denseBar) 30.dp else 32.dp)
                        .clip(CircleShape)
                        .background(if (expanded) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                        .combinedClickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                haptics.play(Haptic.Tick)
                                expanded = !expanded
                            },
                            onLongClick = {
                                haptics.play(Haptic.Select)
                                onOpenCustomizer()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Rounded.ExpandMore
                        } else if (overflowTiles.isNotEmpty()) {
                            Icons.Rounded.ExpandLess
                        } else {
                            Icons.Rounded.Tune
                        },
                        contentDescription = "More controls and customize",
                        tint = Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (trailingGlyph != null) trailingGlyph() else Spacer(Modifier.width(4.dp))
        }
    }
}

internal fun moveQuickTileIndex(
    order: MutableList<PlayerQuickTile>,
    from: Int,
    to: Int,
): Boolean {
    if (from !in order.indices || to !in order.indices || from == to) return false
    order.add(to, order.removeAt(from))
    return true
}

/**
 * Android Quick-Settings / Control-Center style editor letting users pick which quick icons
 * appear in Now Playing, arrange their exact order, and choose how many show per row.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickTilesCustomizerDialog(
    activeTiles: List<PlayerQuickTile>,
    visibleCount: Int,
    iconOverrides: Map<PlayerQuickTile, String> = emptyMap(),
    onUpdateTiles: (List<PlayerQuickTile>) -> Unit,
    onUpdateVisibleCount: (Int) -> Unit,
    onUpdateTileIcon: (PlayerQuickTile, String) -> Unit = { _, _ -> },
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberHaptics()
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val orderedTiles = remember { mutableStateListOf<PlayerQuickTile>().apply { addAll(activeTiles) } }
    var heldTile by remember { mutableStateOf<PlayerQuickTile?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var autoScrollSpeed by remember { mutableFloatStateOf(0f) }
    var editingIconTile by remember { mutableStateOf<PlayerQuickTile?>(null) }

    LaunchedEffect(activeTiles) {
        if (heldTile == null && orderedTiles.toList() != activeTiles) {
            orderedTiles.clear()
            orderedTiles.addAll(activeTiles)
        }
    }

    val inactiveTiles by remember {
        derivedStateOf {
            PlayerQuickTile.entries.filter { it !in orderedTiles }
        }
    }

    val edgeZone = with(density) { 48.dp.toPx() }
    val edgeSpeed = with(density) { 840.dp.toPx() }

    fun settle() {
        val active = heldTile ?: return
        val key = active.id
        val items = listState.layoutInfo.visibleItemsInfo
        val dragged = items.firstOrNull { it.key == key } ?: return
        val top = dragged.offset + dragOffsetY
        val center = top + dragged.size / 2f
        val target = items.firstOrNull { item ->
            item.key != key &&
                item.index in orderedTiles.indices &&
                center >= item.offset &&
                center <= item.offset + item.size
        }
        if (target != null) {
            val from = dragged.index
            val to = target.index
            val actualFrom = orderedTiles.indexOf(active)
            // Wait for layoutInfo to catch up with the prior swap before swapping again.
            if (actualFrom == from && moveQuickTileIndex(orderedTiles, from, to)) {
                val first = listState.firstVisibleItemIndex
                val firstOffset = listState.firstVisibleItemScrollOffset
                if (from == first || to == first) {
                    listState.requestScrollToItem(first, firstOffset)
                }
                dragOffsetY -= (target.offset - dragged.offset).toFloat()
                haptics.play(Haptic.Tick)
            }
        }
        val viewport = listState.layoutInfo
        autoScrollSpeed = when {
            top < viewport.viewportStartOffset + edgeZone && listState.canScrollBackward -> -edgeSpeed
            top + dragged.size > viewport.viewportEndOffset - edgeZone && listState.canScrollForward -> edgeSpeed
            else -> 0f
        }
    }

    fun beginDrag(tile: PlayerQuickTile) {
        editingIconTile = null
        heldTile = tile
        dragOffsetY = 0f
        autoScrollSpeed = 0f
        haptics.play(Haptic.Select)
    }

    fun endDrag() {
        val snapshot = orderedTiles.toList()
        heldTile = null
        dragOffsetY = 0f
        autoScrollSpeed = 0f
        if (snapshot != activeTiles) {
            onUpdateTiles(snapshot)
        }
    }

    LaunchedEffect(autoScrollSpeed != 0f) {
        if (autoScrollSpeed == 0f) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (heldTile != null && autoScrollSpeed != 0f) {
            val now = withFrameNanos { it }
            val seconds = ((now - previous) / 1_000_000_000f).coerceAtMost(1f / 30f)
            previous = now
            val scrolled = listState.scrollBy(autoScrollSpeed * seconds)
            if (scrolled == 0f) break
            dragOffsetY += scrolled
            settle()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF121319),
            contentColor = Color.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.customize_quick_controls),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(Res.string.customize_quick_controls_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.7f))
                    }
                }

                // Visible Icons Per Row selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(Res.string.icons_shown_on_main_row),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = Color.White.copy(alpha = 0.58f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val allLabel = stringResource(Res.string.quick_controls_all)
                        listOf(4 to "4", 5 to "5", 6 to "6", 0 to allLabel).forEach { (countVal, label) ->
                            val selected = visibleCount == countVal
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) Color.White else Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        haptics.play(Haptic.Tick)
                                        onUpdateVisibleCount(countVal)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.Black else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Header for active tile list (pinned above LazyColumn so item indices match orderedTiles)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.active_order_count, orderedTiles.size),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = Color(0xFF4ADE80),
                    )
                    Text(
                        text = stringResource(Res.string.quick_tile_drag_hint),
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.56f),
                    )
                }

                // Scrollable Active & Available tile lists
                LazyColumn(
                    state = listState,
                    userScrollEnabled = heldTile == null,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(orderedTiles, key = { _, tile -> tile.id }) { idx, tile ->
                        val isDragging = heldTile == tile
                        val tileVariants = remember(tile) { PlayerQuickTile.iconVariantsFor(tile) }
                        val currentVariant = iconOverrides[tile] ?: tileVariants.firstOrNull()
                        val tileIcon = resolveTileVariantIcon(
                            tile = tile,
                            variantId = currentVariant,
                            liked = true,
                        )
                        val editingThisIcon = editingIconTile == tile

                        Column(
                            modifier = Modifier
                                .zIndex(if (isDragging) 10f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                                .then(
                                    if (isDragging) {
                                        Modifier
                                    } else {
                                        Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null)
                                    },
                                )
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isDragging) Color(0xFF1F2433) else Color.White.copy(alpha = 0.07f),
                                )
                                .border(
                                    width = if (isDragging) 1.5.dp else 0.75.dp,
                                    color = if (isDragging) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .pointerInput(tile.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { beginDrag(tile) },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y
                                            settle()
                                        },
                                        onDragEnd = ::endDrag,
                                        onDragCancel = ::endDrag,
                                    )
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .pointerInput(tile.id) {
                                            detectDragGestures(
                                                onDragStart = { beginDrag(tile) },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragOffsetY += dragAmount.y
                                                    settle()
                                                },
                                                onDragEnd = ::endDrag,
                                                onDragCancel = ::endDrag,
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Drag to reorder",
                                        tint = Color.White.copy(alpha = if (isDragging) 0.95f else 0.62f),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = tileIcon,
                                        contentDescription = null,
                                        tint = if (tile == PlayerQuickTile.LIKE && currentVariant == "heart") {
                                            LoveHeartTint
                                        } else {
                                            Color.White
                                        },
                                        modifier = Modifier.size(16.dp),
                                    )
                                }

                                Text(
                                    text = "${idx + 1}. ${tile.localizedLabel()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                if (tileVariants.size > 1) {
                                    IconButton(
                                        onClick = {
                                            haptics.play(Haptic.Tick)
                                            editingIconTile = if (editingThisIcon) null else tile
                                        },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = stringResource(Res.string.customize_icons),
                                            tint = if (editingThisIcon) Color(0xFFF5C451) else Color.White.copy(alpha = 0.72f),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        if (orderedTiles.size > 1) {
                                            haptics.play(Haptic.Select)
                                            orderedTiles.remove(tile)
                                            onUpdateTiles(orderedTiles.toList())
                                        }
                                    },
                                    enabled = orderedTiles.size > 1,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Remove,
                                        contentDescription = "Remove tile",
                                        tint = if (orderedTiles.size > 1) Color(0xFFFF6B81) else Color.White.copy(alpha = 0.25f),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            AnimatedVisibility(visible = editingThisIcon && tileVariants.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 52.dp, end = 12.dp, bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    tileVariants.forEach { variant ->
                                        val isPicked = variant == currentVariant
                                        val altIcon = resolveTileVariantIcon(tile, variantId = variant, liked = true)
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isPicked) Color(0xFFF5C451).copy(alpha = 0.22f)
                                                    else Color.White.copy(alpha = 0.08f),
                                                )
                                                .border(
                                                    width = if (isPicked) 1.4.dp else 0.75.dp,
                                                    color = if (isPicked) Color(0xFFF5C451) else Color.White.copy(alpha = 0.16f),
                                                    shape = CircleShape,
                                                )
                                                .clickable {
                                                    haptics.play(Haptic.Select)
                                                    onUpdateTileIcon(tile, variant)
                                                    editingIconTile = null
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = altIcon,
                                                contentDescription = variant,
                                                tint = if (isPicked) Color(0xFFF5C451) else Color.White.copy(alpha = 0.85f),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (inactiveTiles.isNotEmpty()) {
                        item(key = "inactive-section") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.hold_or_tap_to_add),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = Color.White.copy(alpha = 0.58f),
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    inactiveTiles.forEach { tile ->
                                        val tileIcon = resolveTileVariantIcon(
                                            tile = tile,
                                            variantId = iconOverrides[tile],
                                            liked = true,
                                        )
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(Color.White.copy(alpha = 0.09f))
                                                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                                                .clickable {
                                                    haptics.play(Haptic.Select)
                                                    orderedTiles.add(tile)
                                                    onUpdateTiles(orderedTiles.toList())
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Icon(tileIcon, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text(tile.localizedLabel(), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Reset & Done bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable {
                                haptics.play(Haptic.Select)
                                onReset()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text("Reset", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 20.dp, vertical = 9.dp),
                    ) {
                        Text("Done", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
