package com.music.bitchord.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.listentogether.PartyChatMessage
import com.music.bitchord.ui.replay.saveToGallery
import com.music.bitchord.ui.screens.settings.MilestoneStoneTheme
import com.music.bitchord.ui.screens.settings.TelemetryCardRenderer
import kotlinx.coroutines.launch

data class JamRecapStats(
    val roomCode: String,
    val memberCount: Int,
    val memberNames: String,
    val messageCount: Int,
    val reactionCount: Int,
    val songsSharedCount: Int,
    val topSongTitle: String?,
    val topSongUpvotes: Int,
    val topDjName: String?,
    val currentTrackTitle: String?,
)

internal fun computeJamRecapStats(
    state: ListenTogether.State,
    messages: List<PartyChatMessage>,
): JamRecapStats {
    val songs = messages.filter { it.song != null }
    val topMsg = songs.maxByOrNull { it.upvotes }
    val topDj = songs.groupingBy { it.senderName }.eachCount().maxByOrNull { it.value }?.key
    val reactionSum = messages.sumOf { m -> m.reactions.values.sumOf { it.size } }
    val names = state.members.mapNotNull { it.displayName.takeIf { n -> n.isNotBlank() } }.distinct()

    return JamRecapStats(
        roomCode = state.code ?: "JAM",
        memberCount = maxOf(state.members.size, 1),
        memberNames = names.take(4).joinToString(", ").ifBlank { "Live Jam" },
        messageCount = messages.size,
        reactionCount = reactionSum,
        songsSharedCount = songs.size,
        topSongTitle = topMsg?.song?.title,
        topSongUpvotes = topMsg?.upvotes ?: 0,
        topDjName = topDj,
        currentTrackTitle = state.playback.track?.title,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PartyRecapSheet(
    state: ListenTogether.State,
    messages: List<PartyChatMessage>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val recap = remember(state, messages) { computeJamRecapStats(state, messages) }

    var selectedTheme by remember { mutableStateOf(MilestoneStoneTheme.CRIMSON_ONYX) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSharing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(recap, selectedTheme) {
        val tiles = buildList {
            add(Triple("JAM MEMBERS", "${recap.memberCount}", recap.memberNames))
            add(Triple("SONGS SHARED", "${recap.songsSharedCount}", recap.topDjName?.let { "Top DJ: $it" } ?: "Room Jukebox"))
            add(Triple("CHAT & VIBES", "${recap.messageCount} msgs", "${recap.reactionCount} reactions"))
            add(
                Triple(
                    if (recap.topSongTitle != null) "TOP TRACK" else "NOW SPINNING",
                    recap.topSongTitle ?: recap.currentTrackTitle ?: "Live Queue",
                    if (recap.topSongUpvotes > 0) "${recap.topSongUpvotes} upvotes" else "Room #${recap.roomCode}",
                ),
            )
        }
        previewBitmap = TelemetryCardRenderer.renderCustomStonePoster(
            eyebrow = "AURAMUSIC · LISTEN TOGETHER",
            topRightTag = "ROOM #${recap.roomCode}",
            numberText = "${maxOf(recap.songsSharedCount, 1)}♪",
            labelText = "JAM SESSION RECAP",
            subtitleText = "${recap.memberCount} friends · ${recap.memberNames}",
            theme = selectedTheme,
            tiles = tiles,
            footerTitle = "AuraMusic · Synced Jam Session",
            footerRightTag = "ROOM RECAP",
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
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Jam Session Recap Stone",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Room #${recap.roomCode} · ${recap.memberCount} listeners",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                Spacer(Modifier.height(10.dp))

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
                                Text(t.displayName, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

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
                            contentDescription = "Jam session recap card",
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
                                    fileName = "jam_recap_${recap.roomCode}.png",
                                    shareText = "AuraMusic Jam Recap (Room #${recap.roomCode}) · ${recap.memberCount} friends, ${recap.songsSharedCount} songs shared!",
                                    chooserTitle = "Share Jam Recap",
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
                        Text(if (isSharing) "Sharing..." else "Share Recap", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            val bmp = previewBitmap ?: return@OutlinedButton
                            scope.launch {
                                isSaving = true
                                val ok = saveToGallery(context, bmp, recap.roomCode, prefix = "auramusic-jam")
                                isSaving = false
                                notice = if (ok) "Saved to Pictures/AuraMusic!" else "Could not save."
                            }
                        },
                        enabled = !isSaving && previewBitmap != null,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = if (notice?.startsWith("Saved") == true) Icons.Rounded.Check else Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSaving) "Saving..." else "Save PNG", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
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
