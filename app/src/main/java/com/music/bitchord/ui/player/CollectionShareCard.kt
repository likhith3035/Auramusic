package com.music.bitchord.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.music.bitchord.data.link.AuraShareLink
import com.music.bitchord.data.link.SharedPlaylistPayload
import com.music.bitchord.data.link.SharedPlaylistTrack
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.model.durationMillis
import com.music.bitchord.ui.replay.Fonts
import com.music.bitchord.ui.replay.drawArtwork
import com.music.bitchord.ui.replay.ellipsised
import com.music.bitchord.ui.replay.loadBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/** Visual card layout styles for playlists and albums. */
enum class CollectionShareTemplate {
    SPOTIFY_COLLAGE,
    GLASS_LIST,
    EDITORIAL_MINIMAL,
}

/** Collection metadata passed into [CollectionShareSheet] and [renderCollectionShareCard]. */
data class CollectionShareTarget(
    val title: String,
    val creatorName: String? = null,
    val type: BrowseType = BrowseType.PLAYLIST,
    val browseId: String? = null,
    val thumbnailUrl: String? = null,
    val songs: List<Song> = emptyList(),
    val subtitle: String = "",
    val year: String? = null,
)

/** Builds the canonical AuraMusic web share URL (remote playlist/album or encoded local playlist). */
fun resolveCollectionShareUrl(
    target: CollectionShareTarget,
    creatorOverride: String? = target.creatorName,
): String {
    val creator = creatorOverride?.trim()?.takeIf { it.isNotEmpty() }
    val id = target.browseId?.trim()
    val isLocalOrTransient = id.isNullOrEmpty() ||
        id.startsWith("local:") ||
        id.startsWith("shared:") ||
        id.startsWith("spotify:")
    if (isLocalOrTransient) {
        val payload = SharedPlaylistPayload(
            title = target.title,
            creatorName = creator,
            tracks = target.songs.map { song ->
                SharedPlaylistTrack(
                    videoId = song.videoId,
                    title = song.title,
                    artist = song.artist,
                )
            },
        )
        return AuraShareLink.localPlaylistUrl(payload)
    }
    return if (target.type == BrowseType.ALBUM) {
        AuraShareLink.albumOrBrowseUrl(id, creator)
    } else {
        AuraShareLink.playlistUrl(id, creator)
    }
}

/** Formats total runtime cleanly (e.g., `42m` or `1h 24m`) or null when track durations are missing. */
fun formatCollectionDuration(songs: List<Song>): String? {
    val totalMin = (songs.sumOf { it.durationMillis() } / 60_000L).toInt()
    if (totalMin <= 0) return null
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

/** Builds a clean copy-friendly numbered tracklist text block paired with [shareUrl]. */
fun formatCollectionTracklistText(
    target: CollectionShareTarget,
    creatorOverride: String?,
    shareUrl: String,
    maxTracks: Int = 25,
): String {
    val creator = creatorOverride?.trim()?.takeIf { it.isNotEmpty() }
    val runtime = formatCollectionDuration(target.songs)
    val meta = buildList {
        add(if (target.type == BrowseType.ALBUM) "Album" else "Playlist")
        if (creator != null) add("Curated by $creator")
        if (target.songs.isNotEmpty()) add("${target.songs.size} tracks")
        if (runtime != null) add(runtime)
    }.joinToString(" · ")

    return buildString {
        appendLine(target.title)
        if (meta.isNotEmpty()) appendLine(meta)
        val shown = target.songs.take(maxTracks)
        if (shown.isNotEmpty()) {
            appendLine()
            shown.forEachIndexed { idx, song ->
                val artistPart = song.artist.takeIf { it.isNotBlank() }?.let { " — $it" }.orEmpty()
                appendLine("${idx + 1}. ${song.title}$artistPart")
            }
            if (target.songs.size > shown.size) {
                appendLine("+ ${target.songs.size - shown.size} more tracks")
            }
        }
        appendLine()
        append(shareUrl)
    }.trim()
}

private const val COLLECTION_CARD_W = 1080
private const val COLLECTION_MARGIN_X = 88f

/**
 * Renders a Spotify-style Playlist or Album Share Card (Story 9:16 or Square 1:1) with
 * automatic 2x2 cover collage, creator credit, runtime stats, tracklist preview, and optional QR code.
 */
suspend fun renderCollectionShareCard(
    context: Context,
    target: CollectionShareTarget,
    shareUrl: String,
    creatorOverride: String? = target.creatorName,
    template: CollectionShareTemplate = CollectionShareTemplate.SPOTIFY_COLLAGE,
    palette: SongSharePalette = SongSharePalette.DYNAMIC,
    aspectRatio: SongShareAspectRatio = SongShareAspectRatio.STORY_9_16,
    showCreator: Boolean = true,
    showTracklist: Boolean = true,
    showQr: Boolean = true,
): Bitmap = withContext(Dispatchers.Default) {
    val cardW = COLLECTION_CARD_W
    val cardH = if (aspectRatio == SongShareAspectRatio.SQUARE_1_1) 1080 else 1920
    val isStory = cardH > 1200
    val type = Fonts(context)

    val uniqueThumbUrls = target.songs
        .mapNotNull { it.thumbnailUrl?.takeIf(String::isNotBlank) }
        .distinct()
        .take(4)

    val (mainCover, songCovers) = coroutineScope {
        val mainJob = async { target.thumbnailUrl?.let { loadBitmap(context, it) } }
        val gridJobs = uniqueThumbUrls.map { url -> async { loadBitmap(context, url) } }
        mainJob.await() to gridJobs.awaitAll().filterNotNull()
    }

    val leadCover = mainCover ?: songCovers.firstOrNull()
    val useMosaic = songCovers.size >= 4 &&
        (template == CollectionShareTemplate.SPOTIFY_COLLAGE || mainCover == null)

    val bitmap = Bitmap.createBitmap(cardW, cardH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    // 1. Dynamic / Theme Background
    drawShareBackground(canvas, leadCover, palette, cardW.toFloat(), cardH.toFloat())

    val panelLeft = COLLECTION_MARGIN_X
    val panelRight = cardW - COLLECTION_MARGIN_X
    val panelTop = if (isStory) 168f else 78f
    val panelBottom = if (isStory) 1665f else 918f
    val panelW = panelRight - panelLeft
    val panelRect = RectF(panelLeft, panelTop, panelRight, panelBottom)

    // 2. Card Frame (Glassmorphic or Crisp Editorial)
    if (template != CollectionShareTemplate.EDITORIAL_MINIMAL) {
        val glassBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (template == CollectionShareTemplate.GLASS_LIST) 0x560C0E16 else 0x420A0C12
        }
        canvas.drawRoundRect(panelRect, 48f, 48f, glassBg)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = 0x38FFFFFF
        }
        canvas.drawRoundRect(panelRect, 48f, 48f, borderPaint)
    }

    val contentPadX = 56f
    val contentLeft = panelLeft + contentPadX
    val contentW = panelW - contentPadX * 2f

    // 3. Cover Art or 2x2 Mosaic
    val artSize = when {
        isStory && showTracklist -> 560f
        isStory -> 660f
        else -> 320f
    }
    val artTop = panelTop + if (isStory) 62f else 48f
    val artLeft = if (isStory) {
        (cardW - artSize) / 2f
    } else {
        contentLeft
    }
    val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)

    if (useMosaic) {
        drawMosaicArtwork(canvas, target.title, songCovers, artRect, outerCorner = 30f, gutter = 10f)
    } else {
        drawArtwork(canvas, leadCover, target.title, artRect.left, artRect.top, artRect.width(), false)
    }

    // 4. Metadata & Title Layout (Stacked vertically on 9:16; split beside cover on 1:1)
    val metaLeft = if (isStory) contentLeft else artLeft + artSize + 40f
    val metaW = if (isStory) contentW else (panelRight - contentPadX) - metaLeft
    var cursorY = if (isStory) artRect.bottom + 54f else artTop + 26f

    val kindWord = if (target.type == BrowseType.ALBUM) "ALBUM" else "PLAYLIST"
    val runtime = formatCollectionDuration(target.songs)
    val statsLine = buildList {
        add(kindWord)
        target.year?.takeIf { it.isNotBlank() }?.let(::add)
        if (target.songs.isNotEmpty()) add("${target.songs.size} SONGS")
        runtime?.uppercase()?.let(::add)
    }.joinToString("  •  ")

    val kickerPaint = type.label(if (isStory) 23f else 19f, 0xFF00E5FF.toInt()).apply {
        letterSpacing = 0.08f
    }
    canvas.drawText(ellipsised(statsLine, kickerPaint, metaW), metaLeft, cursorY, kickerPaint)
    cursorY += if (isStory) 56f else 48f

    val titlePaint = type.heading(if (isStory) 50f else 38f, Color.WHITE)
    val titleText = ellipsised(target.title.ifBlank { "Playlist" }, titlePaint, metaW)
    canvas.drawText(titleText, metaLeft, cursorY, titlePaint)
    cursorY += if (isStory) 48f else 42f

    val creator = creatorOverride?.trim()?.takeIf { it.isNotEmpty() }
    if (showCreator && creator != null) {
        val badgeText = if (target.type == BrowseType.ALBUM) {
            creator
        } else {
            "Curated by $creator"
        }
        val creatorPaint = type.body(if (isStory) 30f else 24f, 0xE6FFFFFF.toInt())
        val chipPadH = 22f
        val chipText = ellipsised(badgeText, creatorPaint, metaW - chipPadH * 2f)
        val chipW = (creatorPaint.measureText(chipText) + chipPadH * 2f).coerceAtMost(metaW)
        val fm = creatorPaint.fontMetrics
        val chipH = (fm.descent - fm.ascent) + 20f
        val chipRect = RectF(metaLeft, cursorY - chipH * 0.72f, metaLeft + chipW, cursorY + chipH * 0.28f)
        val chipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x29FFFFFF }
        canvas.drawRoundRect(chipRect, chipH / 2f, chipH / 2f, chipBg)
        val textBase = chipRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(chipText, metaLeft + chipPadH, textBase, creatorPaint)
        cursorY = chipRect.bottom + if (isStory) 40f else 30f
    } else {
        cursorY += 10f
    }

    // 5. Optional Tracklist Preview
    val listLeft = contentLeft
    val listW = contentW
    var listStartY = if (isStory) cursorY else maxOf(artRect.bottom + 36f, cursorY + 12f)
    val footerReserveTop = panelBottom - (if (showQr) 190f else 56f)

    if (showTracklist && target.songs.isNotEmpty() && listStartY + 56f < footerReserveTop) {
        val divPaint = Paint().apply {
            color = 0x26FFFFFF
            strokeWidth = 2f
        }
        canvas.drawLine(listLeft, listStartY, listLeft + listW, listStartY, divPaint)
        listStartY += if (isStory) 46f else 38f

        val rowStep = if (isStory) 88f else 66f
        val maxFit = ((footerReserveTop - listStartY - 34f) / rowStep).toInt().coerceIn(1, if (isStory) 5 else 4)
        val previewSongs = target.songs.take(maxFit)

        val numPaint = type.label(if (isStory) 24f else 20f, 0x99FFFFFF.toInt())
        val trackTitlePaint = type.heading(if (isStory) 27f else 22f, Color.WHITE)
        val trackArtistPaint = type.body(if (isStory) 22f else 18f, 0xA6FFFFFF.toInt())

        previewSongs.forEachIndexed { idx, song ->
            val numStr = "${(idx + 1).toString().padStart(2, '0')}"
            canvas.drawText(numStr, listLeft, listStartY, numPaint)

            val textStartX = listLeft + 52f
            val avail = listW - 52f
            canvas.drawText(ellipsised(song.title, trackTitlePaint, avail), textStartX, listStartY, trackTitlePaint)
            val subY = listStartY + (if (isStory) 30f else 24f)
            if (song.artist.isNotBlank()) {
                canvas.drawText(ellipsised(song.artist, trackArtistPaint, avail), textStartX, subY, trackArtistPaint)
            }
            listStartY += rowStep
        }

        val remaining = target.songs.size - previewSongs.size
        if (remaining > 0 && listStartY + 12f <= footerReserveTop) {
            val morePaint = type.label(if (isStory) 22f else 18f, 0xB300E5FF.toInt())
            canvas.drawText("+ $remaining more tracks on AuraMusic", listLeft, listStartY + 6f, morePaint)
        }
    }

    // 6. Optional Scannable QR Strip inside Bottom of Panel
    if (showQr) {
        val qrSizePx = if (isStory) 136 else 112
        val qrTop = panelBottom - qrSizePx - 36f
        val qrRect = RectF(contentLeft, qrTop, contentLeft + qrSizePx, qrTop + qrSizePx)
        drawQrBadge(canvas, shareUrl, qrRect)

        val qrTextX = qrRect.right + 28f
        val qrTextW = (panelRight - contentPadX) - qrTextX
        val scanHeadPaint = type.label(if (isStory) 22f else 19f, 0xFF00E5FF.toInt()).apply {
            letterSpacing = 0.06f
        }
        val scanSubPaint = type.body(if (isStory) 25f else 21f, 0xD9FFFFFF.toInt())
        val midY = qrRect.centerY()
        canvas.drawText(ellipsised("SCAN TO PLAY & SAVE", scanHeadPaint, qrTextW), qrTextX, midY - 12f, scanHeadPaint)
        canvas.drawText(ellipsised("Open directly in AuraMusic", scanSubPaint, qrTextW), qrTextX, midY + 26f, scanSubPaint)
    }

    // 7. Brand Footer Pill
    drawShareBrandFooter(canvas, context, type, cardW.toFloat(), cardH.toFloat())

    bitmap
}

private fun drawMosaicArtwork(
    canvas: Canvas,
    fallbackLabel: String,
    covers: List<Bitmap>,
    bounds: RectF,
    outerCorner: Float,
    gutter: Float,
) {
    // Shadow beneath mosaic
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x55000000
    }
    val shadowRect = RectF(bounds.left + 4f, bounds.top + 14f, bounds.right + 4f, bounds.bottom + 14f)
    canvas.drawRoundRect(shadowRect, outerCorner, outerCorner, shadowPaint)

    val saveCount = canvas.save()
    val clipPath = Path().apply {
        addRoundRect(bounds, outerCorner, outerCorner, Path.Direction.CW)
    }
    canvas.clipPath(clipPath)

    val halfW = (bounds.width() - gutter) / 2f
    val halfH = (bounds.height() - gutter) / 2f
    val tiles = listOf(
        RectF(bounds.left, bounds.top, bounds.left + halfW, bounds.top + halfH),
        RectF(bounds.left + halfW + gutter, bounds.top, bounds.right, bounds.top + halfH),
        RectF(bounds.left, bounds.top + halfH + gutter, bounds.left + halfW, bounds.bottom),
        RectF(bounds.left + halfW + gutter, bounds.top + halfH + gutter, bounds.right, bounds.bottom),
    )

    val gapFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF141720.toInt() }
    canvas.drawRect(bounds, gapFill)

    tiles.forEachIndexed { idx, rect ->
        drawArtwork(canvas, covers.getOrNull(idx), fallbackLabel, rect.left, rect.top, rect.width(), false)
    }

    canvas.restoreToCount(saveCount)
}

private fun drawQrBadge(
    canvas: Canvas,
    url: String,
    bounds: RectF,
) {
    val qrMatrix = runCatching {
        QRCodeWriter().encode(
            url,
            BarcodeFormat.QR_CODE,
            48,
            48,
            mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 0,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            ),
        )
    }.getOrNull() ?: return

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    canvas.drawRoundRect(bounds, 20f, 20f, bgPaint)

    val pad = bounds.width() * 0.11f
    val innerW = bounds.width() - pad * 2f
    val innerH = bounds.height() - pad * 2f
    val cellW = innerW / qrMatrix.width
    val cellH = innerH / qrMatrix.height

    val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0B0D14.toInt()
    }
    for (y in 0 until qrMatrix.height) {
        for (x in 0 until qrMatrix.width) {
            if (qrMatrix[x, y]) {
                val left = bounds.left + pad + x * cellW
                val top = bounds.top + pad + y * cellH
                canvas.drawRect(left, top, left + cellW + 0.4f, top + cellH + 0.4f, darkPaint)
            }
        }
    }
}
