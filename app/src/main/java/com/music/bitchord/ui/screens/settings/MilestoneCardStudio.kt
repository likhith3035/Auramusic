package com.music.bitchord.ui.screens.settings

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.BuildConfig
import com.music.bitchord.data.telemetry.GitHubDownloadsSummary
import com.music.bitchord.data.telemetry.LiveNetworkPulse
import com.music.bitchord.data.telemetry.PostHogInsightsSnapshot
import com.music.bitchord.data.telemetry.TelemetryStats
import kotlinx.coroutines.launch

/**
 * Interactive Milestone Stone Share Card Studio with live Bitmap preview,
 * theme selection, auto/custom milestone text, PNG export & Gallery save.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MilestoneCardStudioCard(
    stats: TelemetryStats,
    livePulse: LiveNetworkPulse?,
    githubDownloads: GitHubDownloadsSummary?,
    insights: PostHogInsightsSnapshot?,
    avgRating: Double?,
    ratingsCount: Int,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val presets = remember(stats, livePulse, githubDownloads, insights, avgRating, ratingsCount) {
        TelemetryCardRenderer.buildPresets(stats, livePulse, githubDownloads, insights, avgRating, ratingsCount)
    }

    var selectedPresetId by remember { mutableStateOf(presets.first().id) }
    val initialPreset = presets.first()
    var numberInput by remember { mutableStateOf(initialPreset.numberText) }
    var labelInput by remember { mutableStateOf(initialPreset.labelText) }
    var subtitleInput by remember { mutableStateOf(initialPreset.subtitleText) }
    var selectedTheme by remember { mutableStateOf(initialPreset.suggestedTheme) }
    var includeLiveOnline by remember { mutableStateOf(true) }
    var include30dMetrics by remember { mutableStateOf(true) }
    var includeTrendChart by remember { mutableStateOf(true) }
    var includeRatingPill by remember { mutableStateOf(true) }

    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSharing by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val config = MilestoneCardConfig(
        milestoneNumber = numberInput,
        milestoneLabel = labelInput,
        subtitle = subtitleInput,
        appVersionTag = "v${BuildConfig.VERSION_NAME}",
        theme = selectedTheme,
        avgRating = avgRating,
        ratingsCount = ratingsCount,
        includeLiveOnline = includeLiveOnline,
        include30dMetrics = include30dMetrics,
        includeTrendChart = includeTrendChart,
        includeRatingPill = includeRatingPill,
    )

    LaunchedEffect(config, stats, livePulse, githubDownloads, insights) {
        previewBitmap = TelemetryCardRenderer.renderMilestoneCard(
            stats = stats,
            livePulse = livePulse,
            githubDownloads = githubDownloads,
            insights = insights,
            config = config,
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFF5C451),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Milestone Stone Card Studio",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFF5C451).copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "4:5 PNG",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF5C451),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { preset ->
                    val active = selectedPresetId == preset.id
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        border = BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                selectedPresetId = preset.id
                                numberInput = preset.numberText
                                labelInput = preset.labelText
                                subtitleInput = preset.subtitleText
                                selectedTheme = preset.suggestedTheme
                            },
                    ) {
                        Text(
                            text = preset.chipTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Stone theme selector pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MilestoneStoneTheme.entries.forEach { stoneTheme ->
                    val selected = selectedTheme == stoneTheme
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(stoneTheme.stoneTop),
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) Color(stoneTheme.primaryAccent) else Color(stoneTheme.strokeColor),
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedTheme = stoneTheme },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(stoneTheme.primaryAccent)),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stoneTheme.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Live 4:5 Card Preview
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
                        contentDescription = "Milestone stone card preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            }

            Spacer(Modifier.height(12.dp))

            // Editable Milestone Headline & Subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = numberInput,
                    onValueChange = { if (it.length <= 14) numberInput = it },
                    label = { Text("Badge Value", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(0.42f),
                    shape = RoundedCornerShape(12.dp),
                )
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { if (it.length <= 28) labelInput = it },
                    label = { Text("Milestone Title", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(0.58f),
                    shape = RoundedCornerShape(12.dp),
                )
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = subtitleInput,
                onValueChange = { if (it.length <= 56) subtitleInput = it },
                label = { Text("Subtitle", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )

            Spacer(Modifier.height(8.dp))

            // Stat toggle chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = includeLiveOnline,
                    onClick = { includeLiveOnline = !includeLiveOnline },
                    label = { Text("Live Now", fontSize = 11.sp) },
                )
                FilterChip(
                    selected = include30dMetrics,
                    onClick = { include30dMetrics = !include30dMetrics },
                    label = { Text("30D Stats", fontSize = 11.sp) },
                )
                FilterChip(
                    selected = includeRatingPill,
                    onClick = { includeRatingPill = !includeRatingPill },
                    label = { Text("Rating ★", fontSize = 11.sp) },
                )
                FilterChip(
                    selected = includeTrendChart,
                    onClick = { includeTrendChart = !includeTrendChart },
                    label = { Text("Trend Graph", fontSize = 11.sp) },
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            isSharing = true
                            TelemetryCardRenderer.shareMilestoneCard(
                                context = context,
                                stats = stats,
                                livePulse = livePulse,
                                githubDownloads = githubDownloads,
                                insights = insights,
                                config = config,
                            )
                            isSharing = false
                        }
                    },
                    enabled = !isSharing,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSharing) "Sharing..." else "Share Poster",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            isSaving = true
                            val ok = TelemetryCardRenderer.saveMilestoneCardToGallery(
                                context = context,
                                stats = stats,
                                livePulse = livePulse,
                                githubDownloads = githubDownloads,
                                insights = insights,
                                config = config,
                            )
                            isSaving = false
                            notice = if (ok) "Saved milestone stone poster to Pictures/AuraMusic!" else "Could not save image."
                        }
                    },
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = if (notice?.startsWith("Saved") == true) Icons.Rounded.Check else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSaving) "Saving..." else "Save PNG",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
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
        }
    }
}
