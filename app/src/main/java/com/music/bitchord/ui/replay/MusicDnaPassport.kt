package com.music.bitchord.ui.replay

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.stats.ListeningStreakSummary
import com.music.bitchord.data.stats.ReplaySummary
import com.music.bitchord.ui.screens.settings.MilestoneStoneTheme
import com.music.bitchord.ui.screens.settings.TelemetryCardRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs

/**
 * Pure Music DNA personality & Listener Passport profile computed from [ReplaySummary].
 */
data class MusicDnaProfile(
    val archetypeTitle: String,
    val archetypeTagline: String,
    val peakHourLabel: String,
    val peakHourWindow: String,
    val focusRatioLabel: String,
    val topArtists: List<String>,
    val topGenre: String,
    val passportCode: String,
    val streakDays: Int,
    val theme: MilestoneStoneTheme,
)

/**
 * Derives an authentic Music DNA archetype & passport breakdown from [summary] and [streak].
 */
internal fun computeMusicDna(
    summary: ReplaySummary,
    streak: ListeningStreakSummary? = null,
): MusicDnaProfile {
    val peakHour = summary.peakHour ?: 20
    val peakHourLabel = formatHour12(peakHour)
    val peakWindow = when (peakHour) {
        in 0..4 -> "Late Night"
        in 5..8 -> "Early Dawn"
        in 9..11 -> "Morning Rise"
        in 12..16 -> "Afternoon Flow"
        in 17..20 -> "Golden Hour"
        else -> "Midnight Drift"
    }

    val topTrackPlays = summary.songs.firstOrNull()?.plays ?: 0
    val avgPlaysPerSong = if (summary.distinctSongs > 0) {
        summary.totalPlays.toFloat() / summary.distinctSongs.toFloat()
    } else 0f

    val streakDays = streak?.currentDays ?: 0

    val (archetype, tagline, theme) = when {
        peakHour in 22..23 || peakHour in 0..4 -> Triple(
            "Midnight Audiophile",
            "Lives in after-hours queues when the city goes quiet",
            MilestoneStoneTheme.OBSIDIAN_GOLD,
        )
        topTrackPlays >= 12 || avgPlaysPerSong >= 3.2f -> Triple(
            "Repeat Champion",
            "Finds an anthem and runs it until every lyric hits home",
            MilestoneStoneTheme.CRIMSON_ONYX,
        )
        streakDays >= 7 -> Triple(
            "Daily Devotee",
            "$streakDays unbroken days of music anchored into every routine",
            MilestoneStoneTheme.EMERALD_JADE,
        )
        peakHour in 5..9 -> Triple(
            "Dawn Voyager",
            "Starts every sunrise with curated soundtracking",
            MilestoneStoneTheme.FROSTED_MARBLE,
        )
        peakHour in 16..20 -> Triple(
            "Golden Hour Cruiser",
            "Chases evening momentum with warm, replayable rotation",
            MilestoneStoneTheme.OBSIDIAN_GOLD,
        )
        summary.distinctArtists >= 15 -> Triple(
            "Genre Explorer",
            "Roams across ${summary.distinctArtists} artists without staying boxed in",
            MilestoneStoneTheme.EMERALD_JADE,
        )
        else -> Triple(
            "Sonic Minimalist",
            "Keeps a tight, intentional rotation on standby",
            MilestoneStoneTheme.FROSTED_MARBLE,
        )
    }

    val topArtistNames = summary.artists.take(3).map { it.title }
    val topGenre = summary.genres.firstOrNull()?.title ?: "eclectic mix"
    val discoveryLabel = if (summary.distinctSongs > 0) {
        val ratio = String.format(Locale.US, "%.1fx", avgPlaysPerSong.coerceAtLeast(1f))
        "$ratio replay"
    } else "fresh"

    val seedHash = abs(
        (summary.songs.firstOrNull()?.song?.videoId.orEmpty() +
            (summary.artists.firstOrNull()?.title ?: "") +
            summary.totalPlays.toString()).hashCode(),
    ) % 9000 + 1000
    val passportCode = "AURA-$seedHash"

    return MusicDnaProfile(
        archetypeTitle = archetype,
        archetypeTagline = tagline,
        peakHourLabel = peakHourLabel,
        peakHourWindow = peakWindow,
        focusRatioLabel = discoveryLabel,
        topArtists = topArtistNames,
        topGenre = topGenre.replaceFirstChar { it.uppercase(Locale.ROOT) },
        passportCode = passportCode,
        streakDays = streakDays,
        theme = theme,
    )
}

private fun formatHour12(hour24: Int): String = when (val h = hour24.coerceIn(0, 23)) {
    0 -> "12 AM"
    in 1..11 -> "$h AM"
    12 -> "12 PM"
    else -> "${h - 12} PM"
}

/**
 * Compact 7-day streak & daily momentum card placed on the Replay screen.
 */
@Composable
fun StreakPulseBanner(
    streak: ListeningStreakSummary,
    dark: Boolean,
    onOpenPassport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val borderColor = if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
    val titleColor = if (dark) Color.White else Color.Black
    val mutedColor = if (dark) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.62f)
    val accent = if (streak.activeToday) Color(0xFFFF8F3D) else Color(0xFF42D6A4)
    val dayLabels = remember {
        val today = LocalDate.now()
        (6 downTo 0).map { offset ->
            today.minusDays(offset.toLong()).dayOfWeek.name.take(1)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenPassport),
        color = bgColor,
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(
            modifier = Modifier
                .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (streak.currentDays > 0) {
                            "${streak.currentDays}-day listening streak"
                        } else {
                            "Start a daily streak"
                        },
                        color = titleColor,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append("Best ${streak.longestDays}d")
                            append(" • ")
                            append(if (streak.activeToday) "${streak.todayMinutes}m today" else "Play 1 track today")
                        },
                        color = mutedColor,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "Passport",
                        color = accent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                streak.recentWeekMask.forEachIndexed { index, active ->
                    val isToday = index == streak.recentWeekMask.lastIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> accent
                                        isToday -> accent.copy(alpha = 0.14f)
                                        else -> if (dark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f)
                                    },
                                )
                                .then(
                                    if (isToday && !active) {
                                        Modifier.border(1.dp, accent.copy(alpha = 0.6f), CircleShape)
                                    } else Modifier,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        Text(
                            text = dayLabels.getOrElse(index) { "" },
                            color = if (isToday) titleColor else mutedColor,
                            fontSize = 10.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Music DNA & Listener Passport studio bottom sheet with live 4:5 poster preview,
 * material stone theme switching, direct PNG Gallery export, and share sheet launch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicDnaPassportSheet(
    summary: ReplaySummary,
    streak: ListeningStreakSummary?,
    holderName: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dna = remember(summary, streak) { computeMusicDna(summary, streak) }
    var selectedTheme by remember(dna.theme) { mutableStateOf(dna.theme) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var exporting by remember { mutableStateOf(false) }

    val scheme = MaterialTheme.colorScheme
    val hairline = scheme.outline.copy(alpha = 0.26f)
    var savedSuccess by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(summary, streak, holderName, selectedTheme) {
        val topArtistEntry = summary.artists.firstOrNull()
        val topSongEntry = summary.songs.firstOrNull()
        val topArtist = topArtistEntry?.title ?: "Your Queue"
        val heroArtUrl = topArtistEntry?.artworkUrl ?: topSongEntry?.song?.thumbnailUrl
        val heroArtCircular = topArtistEntry?.artworkUrl != null
        val heroArtBitmap = heroArtUrl?.let { url ->
            withContext(Dispatchers.IO) { loadBitmap(context, url) }
        }
        val footerArtists = dna.topArtists.take(3).joinToString(" • ").ifBlank { summary.label }
        val streakTileValue = when {
            (streak?.currentDays ?: 0) > 0 -> "${streak!!.currentDays}d"
            (streak?.longestDays ?: 0) > 0 -> "${streak!!.longestDays}d best"
            else -> "${summary.distinctSongs} songs"
        }
        val rendered = withContext(Dispatchers.Default) {
            TelemetryCardRenderer.renderCustomStonePoster(
                eyebrow = "LISTENER PASSPORT · ${summary.label.uppercase(Locale.ROOT)}",
                topRightTag = dna.peakHourWindow.uppercase(Locale.ROOT),
                numberText = dna.archetypeTitle,
                labelText = dna.archetypeTagline,
                subtitleText = holderName.takeIf { it.isNotBlank() }?.let { "$it · $topArtist #1" }
                    ?: "$topArtist #1 · ${summary.hours.coerceAtLeast(1)}h listened",
                theme = selectedTheme,
                tiles = listOf(
                    Triple("PEAK HOUR", dna.peakHourLabel, dna.peakHourWindow),
                    Triple("TOP GENRE", dna.topGenre, "${summary.distinctArtists} artists"),
                    Triple("STREAK", streakTileValue, "${streak?.totalActiveDays ?: 0} active days"),
                    Triple("REPLAY", dna.focusRatioLabel, "${summary.totalPlays} plays"),
                ),
                footerTitle = footerArtists,
                footerRightTag = dna.passportCode,
                heroArtwork = heroArtBitmap,
                heroArtworkCircular = heroArtCircular,
                context = context,
            )
        }
        bitmap = rendered
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = scheme.surface,
        contentColor = scheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Badge,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Listener Passport",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${dna.archetypeTitle} • ${dna.passportCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = scheme.onSurfaceVariant)
                }
            }

            // Stone material theme pills with luminance-safe text (crisp on Frosted Marble too)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MilestoneStoneTheme.entries.forEach { t ->
                    val active = selectedTheme == t
                    val chipBg = Color(t.stoneTop)
                    val chipInk = if (chipBg.luminance() > 0.52f) Color(0xFF0F172A) else Color.White
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = chipBg,
                        border = BorderStroke(
                            if (active) 1.8.dp else 0.8.dp,
                            if (active) scheme.primary else hairline,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { selectedTheme = t },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(t.primaryAccent)),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = t.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = chipInk,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 5f),
                shape = RoundedCornerShape(18.dp),
                color = Color(selectedTheme.bgColor),
                border = BorderStroke(0.8.dp, hairline),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    val bmp = bitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Music DNA Listener Passport",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = scheme.primary,
                        )
                    }
                }
            }

            // Consistent action order matching View Stones: Share (primary, left) · Save PNG (outline, right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        val bmp = bitmap ?: return@Button
                        exporting = true
                        scope.launch {
                            TelemetryCardRenderer.shareBitmapPoster(
                                context = context,
                                bitmap = bmp,
                                fileName = "aura_music_dna_${dna.passportCode}.png",
                                chooserTitle = "Share Listener Passport",
                                shareText = "My AuraMusic Listener Passport: ${dna.archetypeTitle} (${dna.peakHourWindow})",
                            )
                            exporting = false
                        }
                    },
                    enabled = bitmap != null && !exporting,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    shape = RoundedCornerShape(50),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Passport", maxLines = 1, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = {
                        val bmp = bitmap ?: return@OutlinedButton
                        exporting = true
                        scope.launch {
                            val saved = savePosterBitmapToGallery(context, bmp, "aura_music_dna_${dna.passportCode}.png")
                            exporting = false
                            savedSuccess = saved
                            notice = if (saved) "Saved to Pictures/AuraMusic!" else "Could not save Passport."
                        }
                    },
                    enabled = bitmap != null && !exporting,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.8.dp, scheme.outline.copy(alpha = 0.36f)),
                ) {
                    Icon(
                        imageVector = if (savedSuccess) Icons.Rounded.Check else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Save PNG", maxLines = 1, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }

            if (notice != null) {
                Text(
                    text = notice.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (savedSuccess) Color(0xFF10B981) else scheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private suspend fun savePosterBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    fileName: String,
): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/AuraMusic")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext false
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)
}
