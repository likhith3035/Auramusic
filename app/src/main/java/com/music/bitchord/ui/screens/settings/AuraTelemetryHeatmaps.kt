package com.music.bitchord.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DAY_LABELS = listOf("M", "T", "W", "T", "F", "S", "S")
private val FULL_DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

/**
 * Real 7 Days x 24 Hours peak listening heatmap powered by PostHog timestamps.
 */
@Composable
internal fun PeakHoursHeatmapCard(
    matrix7x24: List<List<Int>>,
) {
    val safeMatrix = remember(matrix7x24) {
        if (matrix7x24.size == 7 && matrix7x24.all { it.size == 24 }) matrix7x24
        else List(7) { List(24) { 0 } }
    }
    val maxCell = remember(safeMatrix) { safeMatrix.flatten().maxOrNull()?.coerceAtLeast(1) ?: 1 }
    val totalEvents = remember(safeMatrix) { safeMatrix.flatten().sum() }

    var selectedDay by remember { mutableIntStateOf(-1) }
    var selectedHour by remember { mutableIntStateOf(-1) }

    val peakCell = remember(safeMatrix) {
        var bestD = 0
        var bestH = 0
        var bestV = -1
        for (d in 0..6) {
            for (h in 0..23) {
                val v = safeMatrix[d][h]
                if (v > bestV) {
                    bestV = v
                    bestD = d
                    bestH = h
                }
            }
        }
        Triple(bestD, bestH, bestV.coerceAtLeast(0))
    }

    val accent = MaterialTheme.colorScheme.primary
    val baseCellColor = MaterialTheme.colorScheme.surface

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Peak Listening Heatmap (7×24h)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (totalEvents > 0) "Peak ${FULL_DAYS[peakCell.first]} ${peakCell.second}:00 UTC" else "No data",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    fontSize = 10.sp,
                )
            }

            Spacer(Modifier.height(10.dp))

            if (totalEvents == 0) {
                Text(
                    text = "Heatmap renders when PostHog Read Key loads recent opens & plays.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            } else {
                // Hour markers header
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("12a", "6a", "12p", "6p", "11p").forEach { hrLabel ->
                        Text(
                            text = hrLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 9.sp,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (d in 0..6) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = DAY_LABELS[d],
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 9.sp,
                                modifier = Modifier.width(16.dp),
                            )
                            for (h in 0..23) {
                                val count = safeMatrix[d][h]
                                val intensity = if (count <= 0) 0f else (0.18f + 0.82f * (count.toFloat() / maxCell.toFloat())).coerceIn(0f, 1f)
                                val cellColor = if (intensity == 0f) {
                                    baseCellColor.copy(alpha = 0.7f)
                                } else {
                                    accent.copy(alpha = intensity)
                                }
                                val isSel = selectedDay == d && selectedHour == h
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(cellColor)
                                        .then(
                                            if (isSel) Modifier.border(1.dp, Color.White, RoundedCornerShape(3.dp))
                                            else Modifier,
                                        )
                                        .clickable {
                                            selectedDay = d
                                            selectedHour = h
                                        },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val inspectLabel = if (selectedDay in 0..6 && selectedHour in 0..23) {
                        val valSel = safeMatrix[selectedDay][selectedHour]
                        "${FULL_DAYS[selectedDay]} ${String.format("%02d:00", selectedHour)} UTC · $valSel events"
                    } else {
                        "Tap any square to inspect hour"
                    }
                    Text(
                        text = inspectLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    HeatLegend(baseCellColor, accent)
                }
            }
        }
    }
}

/**
 * 84-day (12 weeks x 7 days) GitHub-style daily activity streak contribution heatmap.
 */
@Composable
internal fun ActivityContributionHeatmapCard(
    contribution84d: List<Pair<String, Int>>,
) {
    val cells = remember(contribution84d) {
        if (contribution84d.size >= 84) contribution84d.takeLast(84)
        else List(84 - contribution84d.size) { "" to 0 } + contribution84d
    }
    val maxScore = remember(cells) { cells.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1 }
    val activeDays = remember(cells) { cells.count { it.second > 0 } }
    val green = Color(0xFF10B981)
    val baseCellColor = MaterialTheme.colorScheme.surface
    var tappedIdx by remember { mutableIntStateOf(-1) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = green,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "84-Day Activity Calendar",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "$activeDays/84 active days",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = green,
                    fontSize = 10.sp,
                )
            }

            Spacer(Modifier.height(10.dp))

            val totalSum = remember(cells) { cells.sumOf { it.second } }
            if (totalSum == 0) {
                Text(
                    text = "Daily streak calendar populates from PostHog events.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            } else {
                // 12 columns (weeks) x 7 rows (days)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (week in 0 until 12) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (day in 0 until 7) {
                                val idx = week * 7 + day
                                val (_, score) = cells[idx]
                                val intensity = if (score <= 0) 0f else (0.22f + 0.78f * (score.toFloat() / maxScore.toFloat())).coerceIn(0f, 1f)
                                val bg = if (intensity == 0f) baseCellColor.copy(alpha = 0.7f) else green.copy(alpha = intensity)
                                val isSel = tappedIdx == idx
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(bg)
                                        .then(
                                            if (isSel) Modifier.border(1.2.dp, Color.White, RoundedCornerShape(4.dp))
                                            else Modifier,
                                        )
                                        .clickable { tappedIdx = idx },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val info = if (tappedIdx in cells.indices && cells[tappedIdx].first.isNotBlank()) {
                        val (d, s) = cells[tappedIdx]
                        "$d · $s activity events"
                    } else {
                        "12 weeks rolling history"
                    }
                    Text(
                        text = info,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    HeatLegend(baseCellColor, green)
                }
            }
        }
    }
}

/**
 * App Zone Usage Heatmap Tiles showing color-weighted feature adoption density.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppZoneDensityHeatmapCard(
    topFeatures: Map<String, Int>,
) {
    val entries = remember(topFeatures) {
        topFeatures.entries.filter { it.value > 0 }.sortedByDescending { it.value }.take(9)
    }
    val accent = Color(0xFF8B5CF6)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "App Zone Density Heatmap",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(10.dp))

            if (entries.isEmpty()) {
                Text(
                    text = "Feature tap density fills as listeners explore Voice, Lyrics, Replay, Automix & Jam.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            } else {
                val maxV = entries.maxOf { it.value }.coerceAtLeast(1)
                val total = entries.sumOf { it.value }.coerceAtLeast(1)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    entries.forEach { (key, count) ->
                        val weight = (0.18f + 0.62f * (count.toFloat() / maxV.toFloat())).coerceIn(0.18f, 0.85f)
                        val pct = ((count * 100f) / total).toInt()
                        val display = key.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = weight),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = display,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "$count taps · $pct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 10.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeatLegend(lowColor: Color, highColor: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = "Less",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 9.sp,
        )
        listOf(0f, 0.28f, 0.52f, 0.78f, 1f).forEach { lvl ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (lvl == 0f) lowColor.copy(alpha = 0.7f) else highColor.copy(alpha = lvl)),
            )
        }
        Text(
            text = "More",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 9.sp,
        )
    }
}
