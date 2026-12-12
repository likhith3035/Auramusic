package com.music.bitchord.ui.replay

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.stats.ReplaySummary
import com.music.bitchord.ui.screens.settings.MilestoneStoneTheme
import com.music.bitchord.ui.screens.settings.TelemetryCardRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

data class PersonalMilestoneStone(
    val id: String,
    val title: String,
    val badgeValue: String,
    val stoneTitle: String,
    val subtitle: String,
    val unlocked: Boolean,
    val defaultTheme: MilestoneStoneTheme,
    val artworkUrl: String? = null,
    val isCircularArtwork: Boolean = false,
)

internal fun computePersonalMilestones(
    summary: ReplaySummary,
    holderName: String,
    context: android.content.Context? = null,
): List<PersonalMilestoneStone> {
    val who = holderName.trim().ifBlank { "Listener" }
    val plays = summary.totalPlays
    val hours = summary.hours
    val mins = summary.minutes
    val songsCount = summary.distinctSongs
    val topArtist = summary.artists.firstOrNull()
    val topSong = summary.songs.firstOrNull()

    val playTier = listOf(1000, 500, 250, 100, 50, 10).firstOrNull { plays >= it }
    val timeLabel = if (hours >= 1) "${hours}h+" else "${mins}m"

    return listOf(
        PersonalMilestoneStone(
            id = "plays",
            title = context?.getString(R.string.milestones_stone_plays) ?: "Plays Stone",
            badgeValue = if (playTier != null) "$playTier+" else "$plays",
            stoneTitle = "SONGS PLAYED",
            subtitle = "$who's AuraMusic Replay · ${summary.label}",
            unlocked = plays > 0,
            defaultTheme = MilestoneStoneTheme.OBSIDIAN_GOLD,
            artworkUrl = topSong?.song?.thumbnailUrl ?: topArtist?.artworkUrl,
            isCircularArtwork = topSong?.song?.thumbnailUrl == null && topArtist?.artworkUrl != null,
        ),
        PersonalMilestoneStone(
            id = "hours",
            title = context?.getString(R.string.milestones_stone_hours) ?: "Hours Stone",
            badgeValue = timeLabel,
            stoneTitle = "LISTENING TIME",
            subtitle = "${summary.distinctArtists} artists across $songsCount tracks",
            unlocked = mins > 0,
            defaultTheme = MilestoneStoneTheme.CRIMSON_ONYX,
            artworkUrl = topArtist?.artworkUrl ?: topSong?.song?.thumbnailUrl,
            isCircularArtwork = topArtist?.artworkUrl != null,
        ),
        PersonalMilestoneStone(
            id = "artist",
            title = context?.getString(R.string.milestones_stone_artist) ?: "Top Artist",
            badgeValue = if (topArtist != null) "#1" else "0",
            stoneTitle = topArtist?.title ?: "DISCOVERING",
            subtitle = topArtist?.let { "${it.plays} plays · ${it.ms / 60_000} min listened" } ?: "Play music to unlock",
            unlocked = topArtist != null,
            defaultTheme = MilestoneStoneTheme.EMERALD_JADE,
            artworkUrl = topArtist?.artworkUrl,
            isCircularArtwork = true,
        ),
        PersonalMilestoneStone(
            id = "anthem",
            title = context?.getString(R.string.milestones_stone_anthem) ?: "Top Anthem",
            badgeValue = if (topSong != null) "${topSong.plays}x" else "0x",
            stoneTitle = topSong?.song?.title ?: "NO ANTHEM YET",
            subtitle = topSong?.song?.artist ?: "Play your favorites to unlock",
            unlocked = topSong != null,
            defaultTheme = MilestoneStoneTheme.FROSTED_MARBLE,
            artworkUrl = topSong?.song?.thumbnailUrl,
            isCircularArtwork = false,
        ),
    )
}

internal suspend fun buildPersonalMilestoneBitmap(
    context: android.content.Context,
    summary: ReplaySummary,
    holderName: String,
    stone: PersonalMilestoneStone,
    theme: MilestoneStoneTheme = stone.defaultTheme,
): Bitmap {
    val label = summary.localizedLabel(context)
    val topArtist = summary.artists.firstOrNull()
    val topSong = summary.songs.firstOrNull()
    val statTiles = buildList {
        add(Triple("TOTAL PLAYS", "${summary.totalPlays}", "${summary.distinctSongs} unique songs"))
        add(
            Triple(
                "LISTENING TIME",
                if (summary.hours >= 1) "${summary.hours}h ${summary.minutes % 60}m" else "${summary.minutes}m",
                "${summary.distinctArtists} artists",
            ),
        )
        topArtist?.let { a -> add(Triple("TOP ARTIST", a.title, "${a.plays} plays")) }
        topSong?.let { s -> add(Triple("TOP TRACK", s.song.title, s.song.artist)) }
    }
    val urlsToFetch = listOfNotNull(
        stone.artworkUrl,
        topArtist?.artworkUrl,
        topSong?.song?.thumbnailUrl,
    ).distinct()
    val loadedBitmaps: Map<String, Bitmap?> = coroutineScope {
        urlsToFetch.associateWith { url ->
            async(Dispatchers.IO) { loadBitmap(context, url) }
        }.mapValues { it.value.await() }
    }
    val spotlights = buildList {
        topArtist?.let { artist ->
            add(
                TelemetryCardRenderer.PosterSpotlightItem(
                    eyebrow = "TOP SINGER",
                    title = artist.title,
                    subtitle = "${artist.plays} plays · ${artist.ms / 60_000}m",
                    artwork = artist.artworkUrl?.let { loadedBitmaps[it] },
                    circularArtwork = true,
                ),
            )
        }
        topSong?.let { ranked ->
            add(
                TelemetryCardRenderer.PosterSpotlightItem(
                    eyebrow = "TOP SONG",
                    title = ranked.song.title,
                    subtitle = "${ranked.song.artist} · ${ranked.plays}x",
                    artwork = ranked.song.thumbnailUrl?.let { loadedBitmaps[it] },
                    circularArtwork = false,
                ),
            )
        }
    }
    return TelemetryCardRenderer.renderCustomStonePoster(
        eyebrow = "AURAMUSIC · PERSONAL MILESTONE",
        topRightTag = label,
        numberText = stone.badgeValue,
        labelText = stone.stoneTitle,
        subtitleText = stone.subtitle,
        theme = theme,
        tiles = statTiles,
        footerTitle = if (holderName.isNotBlank()) "$holderName · AuraMusic Listener" else "AuraMusic · Listener Replay",
        footerRightTag = "PERSONAL STONE",
        heroArtwork = stone.artworkUrl?.let { loadedBitmaps[it] },
        heroArtworkCircular = stone.isCircularArtwork,
        spotlightItems = spotlights,
    )
}

internal suspend fun shareTopPersonalMilestone(
    context: android.content.Context,
    summary: ReplaySummary,
    holderName: String,
) {
    val stones = computePersonalMilestones(
        summary = summary,
        holderName = holderName,
        context = context,
    )
    val stone = stones.firstOrNull { it.id == "artist" && it.unlocked }
        ?: stones.first()
    val bmp = buildPersonalMilestoneBitmap(
        context = context,
        summary = summary,
        holderName = holderName,
        stone = stone,
        theme = stone.defaultTheme,
    )
    TelemetryCardRenderer.shareBitmapPoster(
        context = context,
        bitmap = bmp,
        fileName = "personal_milestone_${stone.id}.png",
        shareText = "My AuraMusic Milestone: ${stone.badgeValue} ${stone.stoneTitle}!",
        chooserTitle = context.getString(R.string.milestones_share_stone),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PersonalMilestoneSheet(
    summary: ReplaySummary,
    holderName: String,
    initialStoneId: String? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val stones = remember(summary, holderName, context) {
        computePersonalMilestones(summary, holderName, context)
    }
    var selectedStone by remember(stones, initialStoneId) {
        mutableStateOf(stones.firstOrNull { it.id == initialStoneId } ?: stones.first())
    }
    var selectedTheme by remember(initialStoneId) {
        mutableStateOf((stones.firstOrNull { it.id == initialStoneId } ?: stones.first()).defaultTheme)
    }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSharing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var savedSuccess by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedStone, selectedTheme, summary, holderName) {
        previewBitmap = buildPersonalMilestoneBitmap(
            context = context,
            summary = summary,
            holderName = holderName,
            stone = selectedStone,
            theme = selectedTheme,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color(0xFFF5C451),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.milestones_sheet_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.milestones_sheet_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Stone selection pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    stones.forEach { stone ->
                        val active = selectedStone.id == stone.id
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    selectedStone = stone
                                    selectedTheme = stone.defaultTheme
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!stone.unlocked) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = stone.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Stone Theme Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MilestoneStoneTheme.entries.forEach { t ->
                        val active = selectedTheme == t
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(t.stoneTop),
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) Color(t.primaryAccent) else Color(t.strokeColor),
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedTheme = t },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(t.primaryAccent)),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = t.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Interactive Top Singer & Top Song Milestone selector cards
                val topArtistEntry = summary.artists.firstOrNull()
                val topSongEntry = summary.songs.firstOrNull()
                if (topArtistEntry != null || topSongEntry != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        topArtistEntry?.let { artist ->
                            val isSelected = selectedStone.id == "artist"
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isSelected) 0.72f else 0.42f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) Color(selectedTheme.primaryAccent) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        stones.firstOrNull { it.id == "artist" }?.let {
                                            selectedStone = it
                                            selectedTheme = it.defaultTheme
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!artist.artworkUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = artist.artworkUrl,
                                                contentDescription = artist.title,
                                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                                contentScale = ContentScale.Crop,
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.milestones_top_singer_tag),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(selectedTheme.primaryAccent),
                                        )
                                        Text(
                                            text = artist.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.milestones_plays_min,
                                                artist.plays,
                                                (artist.ms / 60_000).toInt(),
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        topSongEntry?.let { rankedSong ->
                            val isSelected = selectedStone.id == "anthem"
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isSelected) 0.72f else 0.42f),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) Color(selectedTheme.primaryAccent) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        stones.firstOrNull { it.id == "anthem" }?.let {
                                            selectedStone = it
                                            selectedTheme = it.defaultTheme
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (!rankedSong.song.thumbnailUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = rankedSong.song.thumbnailUrl,
                                                contentDescription = rankedSong.song.title,
                                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                                                contentScale = ContentScale.Crop,
                                            )
                                        } else {
                                            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.milestones_top_song_tag, rankedSong.plays),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(selectedTheme.primaryAccent),
                                        )
                                        Text(
                                            text = rankedSong.song.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = rankedSong.song.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                } else {
                    Spacer(Modifier.height(2.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1080f / 1350f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(selectedTheme.bgColor)),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Personal milestone preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            val bmp = previewBitmap ?: return@Button
                            scope.launch {
                                isSharing = true
                                TelemetryCardRenderer.shareBitmapPoster(
                                    context = context,
                                    bitmap = bmp,
                                    fileName = "personal_milestone_${selectedStone.id}.png",
                                    shareText = "My AuraMusic Milestone: ${selectedStone.badgeValue} ${selectedStone.stoneTitle}!",
                                    chooserTitle = "Share Milestone Stone",
                                )
                                isSharing = false
                            }
                        },
                        enabled = !isSharing && previewBitmap != null,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isSharing) stringResource(R.string.milestones_sharing) else stringResource(R.string.milestones_share_stone),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val bmp = previewBitmap ?: return@OutlinedButton
                            scope.launch {
                                isSaving = true
                                val ok = saveToGallery(context, bmp, selectedStone.id, prefix = "auramusic-stone")
                                isSaving = false
                                savedSuccess = ok
                                notice = context.getString(
                                    if (ok) R.string.milestones_saved_gallery else R.string.milestones_save_failed,
                                )
                            }
                        },
                        enabled = !isSaving && previewBitmap != null,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = if (savedSuccess) Icons.Rounded.Check else Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isSaving) stringResource(R.string.milestones_saving) else stringResource(R.string.milestones_save_png),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                    }
                }

                if (notice != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = notice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF10B981),
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
