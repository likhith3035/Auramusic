package com.music.bitchord.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.R
import com.music.bitchord.data.model.BrowseType
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics
import com.music.bitchord.ui.replay.cacheForSharing
import com.music.bitchord.ui.replay.saveToGallery
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.launch

private const val COLLECTION_SHARE_FILE = "auramusic_playlist_share.png"

/**
 * Spotify-style share modal for playlists and albums featuring cover/mosaic cards,
 * creator attribution, top-track preview, QR footer, tracklist copy, and Jam Party launch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionShareSheet(
    target: CollectionShareTarget,
    defaultCreatorName: String? = null,
    hazeState: HazeState? = null,
    onStartJamWithPlaylist: ((List<Song>, String) -> Unit)? = null,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var creatorName by remember(target.browseId, target.title, target.creatorName, defaultCreatorName) {
        mutableStateOf(
            target.creatorName?.trim()?.takeIf { it.isNotEmpty() }
                ?: defaultCreatorName?.trim()?.takeIf { it.isNotEmpty() }
                ?: "",
        )
    }
    var editingCreator by remember { mutableStateOf(false) }

    var template by remember(target.browseId) { mutableStateOf(CollectionShareTemplate.SPOTIFY_COLLAGE) }
    var palette by remember(target.browseId) { mutableStateOf(SongSharePalette.DYNAMIC) }
    var aspectRatio by remember(target.browseId) { mutableStateOf(SongShareAspectRatio.STORY_9_16) }
    var showCreator by remember(target.browseId) { mutableStateOf(true) }
    var showTracklist by remember(target.browseId) { mutableStateOf(target.songs.isNotEmpty()) }
    var showQr by remember(target.browseId) { mutableStateOf(true) }

    val shareUrl = remember(target, creatorName) {
        resolveCollectionShareUrl(target, creatorOverride = creatorName)
    }

    var bitmap by remember(target, shareUrl, creatorName, template, palette, aspectRatio, showCreator, showTracklist, showQr) {
        mutableStateOf<Bitmap?>(null)
    }
    var rendering by remember { mutableStateOf(true) }
    var cachedUri by remember { mutableStateOf<Uri?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    LaunchedEffect(target, shareUrl, creatorName, template, palette, aspectRatio, showCreator, showTracklist, showQr) {
        rendering = true
        val bm = runCatching {
            renderCollectionShareCard(
                context = context,
                target = target,
                shareUrl = shareUrl,
                creatorOverride = creatorName,
                template = template,
                palette = palette,
                aspectRatio = aspectRatio,
                showCreator = showCreator,
                showTracklist = showTracklist,
                showQr = showQr,
            )
        }.getOrNull()
        bitmap = bm
        if (bm != null) {
            cachedUri = cacheForSharing(context, bm, COLLECTION_SHARE_FILE)
        }
        rendering = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF14171E),
        contentColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (target.type == BrowseType.ALBUM) "Share Album" else "Share Playlist",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // 1. Live Card Preview
            val isSquare = aspectRatio == SongShareAspectRatio.SQUARE_1_1
            val previewModifier = Modifier
                .height(if (isSquare) 186.dp else 200.dp)
                .aspectRatio(if (isSquare) 1f else 9f / 16f)
                .clip(RoundedCornerShape(14.dp))

            if (rendering || bitmap == null) {
                Box(
                    modifier = previewModifier.background(Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF00E5FF),
                    )
                }
            } else {
                bitmap?.let { bm ->
                    Image(
                        bitmap = bm.asImageBitmap(),
                        contentDescription = target.title,
                        modifier = previewModifier,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 2. Creator Attribution Pill / Inline Editor
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF22252C))
                    .border(
                        width = if (editingCreator) 1.dp else 0.6.dp,
                        color = if (editingCreator) Color(0xFF00E5FF).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(18.dp),
                    )
                    .clickable { editingCreator = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(14.dp),
                )
                if (editingCreator) {
                    BasicTextField(
                        value = creatorName,
                        onValueChange = { if (it.length <= 40) creatorName = it },
                        singleLine = true,
                        cursorBrush = SolidColor(Color(0xFF00E5FF)),
                        textStyle = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                        decorationBox = { inner ->
                            if (creatorName.isEmpty()) {
                                Text(
                                    text = "Creator / curator name...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.45f),
                                )
                            }
                            inner()
                        },
                        modifier = Modifier.width(175.dp),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Done",
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { editingCreator = false },
                    )
                } else {
                    Text(
                        text = if (creatorName.isNotBlank()) "Creator: $creatorName" else "Add creator name",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit creator",
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // 3. Aspect Ratio & Style Selector
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SegmentedPill(
                    label = stringResource(R.string.share_aspect_story),
                    selected = aspectRatio == SongShareAspectRatio.STORY_9_16,
                    onClick = {
                        haptics.play(Haptic.Tick)
                        aspectRatio = SongShareAspectRatio.STORY_9_16
                    },
                )
                SegmentedPill(
                    label = stringResource(R.string.share_aspect_square),
                    selected = aspectRatio == SongShareAspectRatio.SQUARE_1_1,
                    onClick = {
                        haptics.play(Haptic.Tick)
                        aspectRatio = SongShareAspectRatio.SQUARE_1_1
                    },
                )
                Spacer(Modifier.width(4.dp))
                MiniTogglePill(
                    label = "Collage",
                    selected = template == CollectionShareTemplate.SPOTIFY_COLLAGE,
                    onClick = { template = CollectionShareTemplate.SPOTIFY_COLLAGE },
                )
                MiniTogglePill(
                    label = "Glass",
                    selected = template == CollectionShareTemplate.GLASS_LIST,
                    onClick = { template = CollectionShareTemplate.GLASS_LIST },
                )
                MiniTogglePill(
                    label = "Minimal",
                    selected = template == CollectionShareTemplate.EDITORIAL_MINIMAL,
                    onClick = { template = CollectionShareTemplate.EDITORIAL_MINIMAL },
                )
            }

            Spacer(Modifier.height(6.dp))

            // 4. Card Content Toggles (Creator, Tracklist, QR)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MiniTogglePill(
                    label = "Creator Badge",
                    selected = showCreator,
                    onClick = { showCreator = !showCreator },
                )
                if (target.songs.isNotEmpty()) {
                    MiniTogglePill(
                        label = "Tracklist",
                        selected = showTracklist,
                        onClick = { showTracklist = !showTracklist },
                    )
                }
                MiniTogglePill(
                    label = "QR Code",
                    selected = showQr,
                    onClick = { showQr = !showQr },
                )
            }

            Spacer(Modifier.height(8.dp))

            // 5. Color Palette Swatches
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PaletteCircle(SolidColor(Color(0xFFE53935)), palette == SongSharePalette.DYNAMIC) {
                    palette = SongSharePalette.DYNAMIC
                }
                PaletteCircle(Brush.linearGradient(listOf(Color(0xFFFF5252), Color(0xFF7C4DFF))), palette == SongSharePalette.VIBRANT) {
                    palette = SongSharePalette.VIBRANT
                }
                PaletteCircle(SolidColor(Color(0xFF0F1117)), palette == SongSharePalette.OBSIDIAN) {
                    palette = SongSharePalette.OBSIDIAN
                }
                PaletteCircle(Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFFA855F7))), palette == SongSharePalette.AURA_CYAN) {
                    palette = SongSharePalette.AURA_CYAN
                }
                PaletteCircle(Brush.linearGradient(listOf(Color(0xFFFFA000), Color(0xFFE53935))), palette == SongSharePalette.SUNSET_GOLD) {
                    palette = SongSharePalette.SUNSET_GOLD
                }
            }

            Spacer(Modifier.height(14.dp))

            // 6. Action Bar (Link, Tracklist, Jam Party, WhatsApp, IG Stories, Snap, Threads, System, Save)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SocialShareAction(
                    icon = Icons.Rounded.Link,
                    label = stringResource(R.string.share_copy_link),
                    background = SolidColor(Color(0xFF2C2F36)),
                    iconTint = Color.White,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        copyPlainText(context, target.title, shareUrl, context.getString(R.string.share_link_copied))
                    },
                )

                SocialShareAction(
                    icon = Icons.Rounded.FormatListNumbered,
                    label = "Copy List",
                    background = SolidColor(Color(0xFF2C2F36)),
                    iconTint = Color(0xFF00E5FF),
                    onClick = {
                        haptics.play(Haptic.Tap)
                        val body = formatCollectionTracklistText(target, creatorName, shareUrl)
                        copyPlainText(context, target.title, body, "Tracklist copied")
                    },
                )

                if (onStartJamWithPlaylist != null && target.songs.isNotEmpty()) {
                    SocialShareAction(
                        icon = Icons.Rounded.Groups,
                        label = "Jam Party",
                        background = Brush.linearGradient(listOf(Color(0xFFFF007F), Color(0xFF7C4DFF))),
                        iconTint = Color.White,
                        onClick = {
                            haptics.play(Haptic.Select)
                            onDismiss()
                            onStartJamWithPlaylist(target.songs, target.title)
                        },
                    )
                }

                SocialShareAction(
                    icon = ShareWhatsAppIcon,
                    label = stringResource(R.string.share_whatsapp),
                    background = SolidColor(Color(0xFF25D366)),
                    iconTint = Color.White,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        scope.launch {
                            val uri = cachedUri ?: bitmap?.let { cacheForSharing(context, it, COLLECTION_SHARE_FILE) }
                            val caption = buildCollectionCaption(target, creatorName, shareUrl)
                            if (uri != null) {
                                shareImageToPackage(context, uri, caption, listOf("com.whatsapp", "com.whatsapp.w4b"))
                            }
                        }
                    },
                )

                SocialShareAction(
                    icon = ShareInstagramIcon,
                    label = stringResource(R.string.share_instagram_stories),
                    background = Brush.linearGradient(listOf(Color(0xFF833AB4), Color(0xFFFD1D1D), Color(0xFFFCB045))),
                    iconTint = Color.White,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        scope.launch {
                            val uri = cachedUri ?: bitmap?.let { cacheForSharing(context, it, COLLECTION_SHARE_FILE) }
                            if (uri != null) {
                                shareCollectionToInstagramStory(context, uri, target.title, shareUrl)
                            }
                        }
                    },
                )

                SocialShareAction(
                    icon = ShareSnapchatIcon,
                    label = stringResource(R.string.share_snapchat),
                    background = SolidColor(Color(0xFFFFFC00)),
                    iconTint = Color.Unspecified,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        scope.launch {
                            val uri = cachedUri ?: bitmap?.let { cacheForSharing(context, it, COLLECTION_SHARE_FILE) }
                            val caption = buildCollectionCaption(target, creatorName, shareUrl)
                            if (uri != null) {
                                shareImageToPackage(context, uri, caption, listOf("com.snapchat.android"))
                            }
                        }
                    },
                )

                SocialShareAction(
                    icon = ShareThreadsIcon,
                    label = stringResource(R.string.share_threads),
                    background = SolidColor(Color(0xFF101010)),
                    iconTint = Color.White,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        scope.launch {
                            val uri = cachedUri ?: bitmap?.let { cacheForSharing(context, it, COLLECTION_SHARE_FILE) }
                            val caption = buildCollectionCaption(target, creatorName, shareUrl)
                            if (uri != null) {
                                shareImageToPackage(context, uri, caption, listOf("com.instagram.barcelona"))
                            }
                        }
                    },
                )

                SocialShareAction(
                    icon = Icons.Rounded.Share,
                    label = stringResource(R.string.share_more),
                    background = SolidColor(Color(0xFF2C2F36)),
                    iconTint = Color.White,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        scope.launch {
                            val uri = cachedUri ?: bitmap?.let { cacheForSharing(context, it, COLLECTION_SHARE_FILE) }
                            val caption = buildCollectionCaption(target, creatorName, shareUrl)
                            shareCollectionToSystem(context, uri, caption, target.title)
                        }
                    },
                )

                SocialShareAction(
                    icon = if (isSaved) Icons.Rounded.Check else Icons.Rounded.Download,
                    label = if (isSaved) stringResource(R.string.share_saved_to_gallery) else stringResource(R.string.share_save_image),
                    background = SolidColor(Color(0xFF2C2F36)),
                    iconTint = if (isSaved) Color(0xFF00E5FF) else Color.White,
                    onClick = {
                        haptics.play(Haptic.Tap)
                        scope.launch {
                            bitmap?.let { bm ->
                                saveToGallery(context, bm, "auramusic-playlist-${System.currentTimeMillis()}")
                                isSaved = true
                                Toast.makeText(context, context.getString(R.string.share_saved_to_gallery), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                )
            }
        }
    }
}

private fun buildCollectionCaption(
    target: CollectionShareTarget,
    creatorName: String?,
    shareUrl: String,
): String {
    val by = creatorName?.trim()?.takeIf { it.isNotEmpty() }
    val countPart = target.songs.size.takeIf { it > 0 }?.let { " · $it songs" }.orEmpty()
    val byPart = if (by != null) " · by $by" else ""
    return "${target.title}$byPart$countPart\n$shareUrl"
}

private fun copyPlainText(context: Context, label: String, text: String, toast: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toast, Toast.LENGTH_SHORT).show()
}

private fun shareCollectionToInstagramStory(
    context: Context,
    uri: Uri,
    title: String,
    shareUrl: String,
) {
    val storyIntent = Intent("com.instagram.share.ADD_TO_STORY").apply {
        setDataAndType(uri, "image/png")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        putExtra("interactive_asset_uri", uri)
        putExtra("source_application", context.packageName)
        putExtra("content_url", shareUrl)
    }
    context.grantUriPermission("com.instagram.android", uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    val launched = runCatching { context.startActivity(storyIntent) }.isSuccess
    if (!launched) {
        shareImageToPackage(context, uri, "$title\n$shareUrl", listOf("com.instagram.android"))
    }
}

private fun shareImageToPackage(
    context: Context,
    uri: Uri,
    caption: String,
    packages: List<String>,
) {
    for (pkg in packages) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            setPackage(pkg)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
    shareCollectionToSystem(context, uri, caption, caption.lineSequence().firstOrNull() ?: "Share")
}

private fun shareCollectionToSystem(
    context: Context,
    uri: Uri?,
    caption: String,
    chooserTitle: String,
) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        if (uri != null) {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, caption)
        }
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}
