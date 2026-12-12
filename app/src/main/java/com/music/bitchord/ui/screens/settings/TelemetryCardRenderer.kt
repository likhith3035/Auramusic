package com.music.bitchord.ui.screens.settings

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.music.bitchord.data.telemetry.GitHubDownloadsSummary
import com.music.bitchord.data.telemetry.LiveNetworkPulse
import com.music.bitchord.data.telemetry.PostHogInsightsSnapshot
import com.music.bitchord.data.telemetry.TelemetryStats
import com.music.bitchord.ui.replay.cacheForSharing
import com.music.bitchord.ui.replay.saveToGallery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class MilestoneStoneTheme(
    val displayName: String,
    val bgColor: Int,
    val panelTop: Int,
    val panelBottom: Int,
    val stoneTop: Int,
    val stoneBottom: Int,
    val primaryAccent: Int,
    val secondaryAccent: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val strokeColor: Int,
) {
    OBSIDIAN_GOLD(
        displayName = "Obsidian Gold",
        bgColor = 0xFF08080B.toInt(),
        panelTop = 0xFF141418.toInt(),
        panelBottom = 0xFF0E0E12.toInt(),
        stoneTop = 0xFF23222A.toInt(),
        stoneBottom = 0xFF121116.toInt(),
        primaryAccent = 0xFFF5C451.toInt(),
        secondaryAccent = 0xFFFB923C.toInt(),
        textPrimary = 0xFFFFFFFF.toInt(),
        textSecondary = 0xFFA1A1AA.toInt(),
        strokeColor = 0xFF3A3528.toInt(),
    ),
    CRIMSON_ONYX(
        displayName = "Crimson Onyx",
        bgColor = 0xFF09070B.toInt(),
        panelTop = 0xFF171219.toInt(),
        panelBottom = 0xFF100D13.toInt(),
        stoneTop = 0xFF261D28.toInt(),
        stoneBottom = 0xFF151017.toInt(),
        primaryAccent = 0xFFF43F5E.toInt(),
        secondaryAccent = 0xFF8B5CF6.toInt(),
        textPrimary = 0xFFFFFFFF.toInt(),
        textSecondary = 0xFFB4B4BE.toInt(),
        strokeColor = 0xFF3E2632.toInt(),
    ),
    FROSTED_MARBLE(
        displayName = "Frosted Marble",
        bgColor = 0xFF0B0E14.toInt(),
        panelTop = 0xFF181D27.toInt(),
        panelBottom = 0xFF11151E.toInt(),
        stoneTop = 0xFF2B3242.toInt(),
        stoneBottom = 0xFF181D27.toInt(),
        primaryAccent = 0xFF38BDF8.toInt(),
        secondaryAccent = 0xFFE2E8F0.toInt(),
        textPrimary = 0xFFF8FAFC.toInt(),
        textSecondary = 0xFF94A3B8.toInt(),
        strokeColor = 0xFF334155.toInt(),
    ),
    EMERALD_JADE(
        displayName = "Emerald Jade",
        bgColor = 0xFF060C0A.toInt(),
        panelTop = 0xFF0F1B17.toInt(),
        panelBottom = 0xFF0A1411.toInt(),
        stoneTop = 0xFF172C25.toInt(),
        stoneBottom = 0xFF0D1B17.toInt(),
        primaryAccent = 0xFF10B981.toInt(),
        secondaryAccent = 0xFF2DD4BF.toInt(),
        textPrimary = 0xFFFFFFFF.toInt(),
        textSecondary = 0xFF94B0A7.toInt(),
        strokeColor = 0xFF204237.toInt(),
    ),
}

data class MilestoneCardConfig(
    val milestoneNumber: String,
    val milestoneLabel: String,
    val subtitle: String,
    val appVersionTag: String = "v3.4.1",
    val theme: MilestoneStoneTheme = MilestoneStoneTheme.OBSIDIAN_GOLD,
    val avgRating: Double? = null,
    val ratingsCount: Int = 0,
    val includeLiveOnline: Boolean = true,
    val include30dMetrics: Boolean = true,
    val includeTrendChart: Boolean = true,
    val includeRatingPill: Boolean = true,
)

data class MilestonePreset(
    val id: String,
    val chipTitle: String,
    val numberText: String,
    val labelText: String,
    val subtitleText: String,
    val suggestedTheme: MilestoneStoneTheme,
)

object TelemetryCardRenderer {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350

    fun buildPresets(
        stats: TelemetryStats?,
        livePulse: LiveNetworkPulse?,
        githubDownloads: GitHubDownloadsSummary?,
        insights: PostHogInsightsSnapshot?,
        avgRating: Double?,
        ratingsCount: Int,
    ): List<MilestonePreset> {
        val totalDl = githubDownloads?.totalDownloads ?: 0L
        val dlTier = highestTierLabel(totalDl, listOf(10_000L, 5_000L, 1_000L, 500L, 250L, 100L, 50L))
        val mauCount = maxOf(insights?.mau ?: 0, stats?.allTimeDevices ?: 0).toLong()
        val mauTier = highestTierLabel(mauCount, listOf(10_000L, 5_000L, 1_000L, 500L, 250L, 100L, 50L))
        val playsCount = (insights?.plays30d ?: 0).toLong()
        val ratingStr = if (avgRating != null && ratingsCount > 0) {
            String.format(Locale.US, "%.1f ★", avgRating)
        } else {
            "5.0 ★"
        }

        return listOf(
            MilestonePreset(
                id = "downloads",
                chipTitle = "Downloads",
                numberText = dlTier ?: if (totalDl > 0) "$totalDl" else "100+",
                labelText = "GITHUB DOWNLOADS",
                subtitleText = "Cross-platform APK & Desktop releases",
                suggestedTheme = MilestoneStoneTheme.OBSIDIAN_GOLD,
            ),
            MilestonePreset(
                id = "listeners",
                chipTitle = "Listeners",
                numberText = mauTier ?: if (mauCount > 0) "$mauCount" else "100+",
                labelText = "ACTIVE LISTENERS",
                subtitleText = "30-day verified listener milestone",
                suggestedTheme = MilestoneStoneTheme.CRIMSON_ONYX,
            ),
            MilestonePreset(
                id = "plays",
                chipTitle = "Plays",
                numberText = if (playsCount > 0) formatCompactCount(playsCount) else "1K+",
                labelText = "TRACKS PLAYED (30D)",
                subtitleText = "Hi-Res bit-perfect & ambient sessions",
                suggestedTheme = MilestoneStoneTheme.EMERALD_JADE,
            ),
            MilestonePreset(
                id = "rating",
                chipTitle = "Community ★",
                numberText = ratingStr,
                labelText = if (ratingsCount > 0) "$ratingsCount REVIEWS" else "COMMUNITY RATING",
                subtitleText = "Listener experience & quality score",
                suggestedTheme = MilestoneStoneTheme.FROSTED_MARBLE,
            ),
        )
    }

    private fun highestTierLabel(value: Long, tiersDescending: List<Long>): String? {
        val hit = tiersDescending.firstOrNull { value >= it } ?: return null
        return if (hit >= 1000L) "${hit / 1000L}K+" else "$hit+"
    }

    private fun formatCompactCount(value: Long): String = when {
        value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000f)
        value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000f)
        else -> value.toString()
    }

    suspend fun renderMilestoneCard(
        stats: TelemetryStats,
        livePulse: LiveNetworkPulse? = null,
        githubDownloads: GitHubDownloadsSummary? = null,
        insights: PostHogInsightsSnapshot? = null,
        config: MilestoneCardConfig = defaultConfig(stats, livePulse, githubDownloads, insights),
    ): Bitmap = withContext(Dispatchers.Default) {
        val theme = config.theme
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background + Radial Ambient Aura Glows
        canvas.drawColor(theme.bgColor)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        glowPaint.shader = RadialGradient(
            CARD_WIDTH * 0.82f,
            CARD_HEIGHT * 0.14f,
            560f,
            intArrayOf(withAlpha(theme.primaryAccent, 68), withAlpha(theme.primaryAccent, 18), 0x00000000),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(CARD_WIDTH * 0.82f, CARD_HEIGHT * 0.14f, 560f, glowPaint)

        glowPaint.shader = RadialGradient(
            CARD_WIDTH * 0.18f,
            CARD_HEIGHT * 0.85f,
            560f,
            intArrayOf(withAlpha(theme.secondaryAccent, 56), withAlpha(theme.secondaryAccent, 14), 0x00000000),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(CARD_WIDTH * 0.18f, CARD_HEIGHT * 0.85f, 560f, glowPaint)
        glowPaint.shader = null

        // 2. Framed Obsidian Glass Panel
        val margin = 48f
        val panelRect = RectF(margin, margin, CARD_WIDTH - margin, CARD_HEIGHT - margin)
        val panelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                panelRect.top,
                0f,
                panelRect.bottom,
                theme.panelTop,
                theme.panelBottom,
                Shader.TileMode.CLAMP,
            )
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(panelRect, 48f, 48f, panelPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(panelRect, 48f, 48f, borderPaint)

        val contentLeft = margin + 48f
        val contentRight = CARD_WIDTH - margin - 48f
        var y = margin + 68f

        // 3. Header Strip
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryAccent
            style = Paint.Style.FILL
        }
        canvas.drawCircle(contentLeft + 9f, y, 9f, dotPaint)

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryAccent
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("AURAMUSIC · MILESTONE", contentLeft + 28f, y + 7f, eyebrowPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textSecondary
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("BUILD ${config.appVersionTag}", contentRight, y + 7f, tagPaint)

        y += 32f
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.strokeColor
            strokeWidth = 2f
        }
        canvas.drawLine(contentLeft, y, contentRight, y, divPaint)

        // 4. Sculpted Carved Milestone Stone Monolith
        y += 34f
        val stoneHeight = 385f
        val stoneWidth = contentRight - contentLeft
        val stoneRect = RectF(contentLeft, y, contentLeft + stoneWidth, y + stoneHeight)
        drawSculptedStoneMonolith(
            canvas = canvas,
            bounds = stoneRect,
            theme = theme,
            numberText = config.milestoneNumber.ifBlank { "100+" },
            labelText = config.milestoneLabel.ifBlank { "MILESTONE" }.uppercase(Locale.US),
            subtitleText = config.subtitle,
        )

        y += stoneHeight + 28f

        // 5. Real Telemetry Stat Bento Tiles (auto-selected non-zero stats)
        val statItems = buildStatCells(stats, livePulse, githubDownloads, insights, config)
        if (statItems.isNotEmpty()) {
            val cols = minOf(2, statItems.size)
            val gap = 22f
            val tileW = (stoneWidth - gap * (cols - 1)) / cols
            val tileH = 148f
            val rows = statItems.chunked(2)
            rows.forEachIndexed { rIdx, pair ->
                val rowTop = y + rIdx * (tileH + gap)
                pair.forEachIndexed { cIdx, cell ->
                    val left = contentLeft + cIdx * (tileW + gap)
                    val tileRect = RectF(left, rowTop, left + tileW, rowTop + tileH)
                    drawStatCell(canvas, tileRect, theme, cell.label, cell.value, cell.caption)
                }
            }
            y += rows.size * tileH + (rows.size - 1) * gap + 26f
        }

        // 6. Optional Trend Chart (prefers real PostHog 30D series, falls back to Render 14D)
        val seriesCounts: List<Pair<String, Int>> = when {
            !config.includeTrendChart -> emptyList()
            !insights?.dailySeries30d.isNullOrEmpty() ->
                insights!!.dailySeries30d.takeLast(14).map { it.date.takeLast(5) to maxOf(it.activeUsers, it.plays) }
            stats.dailyHistory.isNotEmpty() ->
                stats.dailyHistory.takeLast(14).map { it.date.takeLast(5) to it.count }
            else -> emptyList()
        }

        val footerSpace = 104f
        val chartHeight = (panelRect.bottom - footerSpace - y).coerceIn(135f, 260f)
        if (seriesCounts.isNotEmpty() && chartHeight >= 135f) {
            val chartRect = RectF(contentLeft, y, contentRight, y + chartHeight)
            drawTrendBox(canvas, chartRect, theme, seriesCounts, !insights?.dailySeries30d.isNullOrEmpty())
        }

        // 7. Footer
        val currentDate = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
        val footerY = panelRect.bottom - 52f
        val footerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textPrimary
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("AuraMusic · Open-Source Audio", contentLeft, footerY, footerTitlePaint)

        val footerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textSecondary
            textSize = 19f
        }
        canvas.drawText("github.com/likhith3035/Auramusic · $currentDate", contentLeft, footerY + 28f, footerSubPaint)

        val verifiedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryAccent
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("VERIFIED TELEMETRY", contentRight, footerY + 28f, verifiedPaint)

        bitmap
    }

    private fun drawSculptedStoneMonolith(
        canvas: Canvas,
        bounds: RectF,
        theme: MilestoneStoneTheme,
        numberText: String,
        labelText: String,
        subtitleText: String,
    ) {
        val chamfer = 44f
        val path = Path().apply {
            moveTo(bounds.left + chamfer, bounds.top)
            lineTo(bounds.right - chamfer, bounds.top)
            lineTo(bounds.right, bounds.top + chamfer)
            lineTo(bounds.right, bounds.bottom - chamfer)
            lineTo(bounds.right - chamfer, bounds.bottom)
            lineTo(bounds.left + chamfer, bounds.bottom)
            lineTo(bounds.left, bounds.bottom - chamfer)
            lineTo(bounds.left, bounds.top + chamfer)
            close()
        }

        // Subtle outer glow
        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(theme.primaryAccent, 38)
            style = Paint.Style.STROKE
            strokeWidth = 14f
        }
        canvas.drawPath(path, auraPaint)

        // Stone fill
        val stoneFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bounds.left,
                bounds.top,
                bounds.right,
                bounds.bottom,
                theme.stoneTop,
                theme.stoneBottom,
                Shader.TileMode.CLAMP,
            )
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, stoneFill)

        // Top specular bevel
        val topBevel = Path().apply {
            moveTo(bounds.left + chamfer, bounds.top + 2f)
            lineTo(bounds.right - chamfer, bounds.top + 2f)
            lineTo(bounds.right - 22f, bounds.top + 24f)
            lineTo(bounds.left + 22f, bounds.top + 24f)
            close()
        }
        canvas.drawPath(
            topBevel,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x16FFFFFF
                style = Paint.Style.FILL
            },
        )

        // Metallic stone rim
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                bounds.left,
                bounds.top,
                bounds.right,
                bounds.bottom,
                theme.primaryAccent,
                withAlpha(theme.secondaryAccent, 180),
                Shader.TileMode.CLAMP,
            )
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        canvas.drawPath(path, rimPaint)

        // Inset inner chisel line
        val inset = 16f
        val innerPath = Path().apply {
            val c2 = (chamfer - 10f).coerceAtLeast(16f)
            moveTo(bounds.left + inset + c2, bounds.top + inset)
            lineTo(bounds.right - inset - c2, bounds.top + inset)
            lineTo(bounds.right - inset, bounds.top + inset + c2)
            lineTo(bounds.right - inset, bounds.bottom - inset - c2)
            lineTo(bounds.right - inset - c2, bounds.bottom - inset)
            lineTo(bounds.left + inset + c2, bounds.bottom - inset)
            lineTo(bounds.left + inset, bounds.bottom - inset - c2)
            lineTo(bounds.left + inset, bounds.top + inset + c2)
            close()
        }
        canvas.drawPath(
            innerPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x26FFFFFF
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
            },
        )

        val cx = bounds.centerX()
        // Engraved Waveform Crest above number
        val bars = listOf(0.45f, 0.78f, 1.0f, 0.65f, 0.92f, 0.52f)
        val barWidth = 8f
        val barGap = 8f
        val totalBarW = bars.size * barWidth + (bars.size - 1) * barGap
        var bx = cx - totalBarW / 2f
        val crestCenterY = bounds.top + 66f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryAccent
            style = Paint.Style.FILL
        }
        bars.forEach { frac ->
            val h = 34f * frac
            canvas.drawRoundRect(
                RectF(bx, crestCenterY - h / 2f, bx + barWidth, crestCenterY + h / 2f),
                4f,
                4f,
                barPaint,
            )
            bx += barWidth + barGap
        }

        // Giant Carved Metallic Number
        val maxTextW = bounds.width() - 96f
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                bounds.top + 115f,
                0f,
                bounds.top + 255f,
                0xFFFFFFFF.toInt(),
                theme.primaryAccent,
                Shader.TileMode.CLAMP,
            )
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        drawFittedCenteredText(
            canvas = canvas,
            text = numberText,
            cx = cx,
            baselineY = bounds.top + 236f,
            maxWidth = maxTextW,
            startSize = 148f,
            minSize = 68f,
            paint = numPaint,
        )

        // Engraved Milestone Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryAccent
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
        }
        drawFittedCenteredText(
            canvas = canvas,
            text = labelText,
            cx = cx,
            baselineY = bounds.top + 296f,
            maxWidth = maxTextW,
            startSize = 30f,
            minSize = 18f,
            paint = titlePaint,
        )

        // Subtitle
        if (subtitleText.isNotBlank()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textSecondary
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                textAlign = Paint.Align.CENTER
            }
            drawFittedCenteredText(
                canvas = canvas,
                text = subtitleText,
                cx = cx,
                baselineY = bounds.top + 340f,
                maxWidth = maxTextW,
                startSize = 22f,
                minSize = 15f,
                paint = subPaint,
            )
        }
    }

    private fun drawFittedCenteredText(
        canvas: Canvas,
        text: String,
        cx: Float,
        baselineY: Float,
        maxWidth: Float,
        startSize: Float,
        minSize: Float,
        paint: Paint,
    ) {
        var size = startSize
        paint.textSize = size
        while (size > minSize && paint.measureText(text) > maxWidth) {
            size -= 3f
            paint.textSize = size
        }
        var renderText = text
        if (paint.measureText(renderText) > maxWidth && renderText.length > 6) {
            while (renderText.length > 4 && paint.measureText("$renderText…") > maxWidth) {
                renderText = renderText.dropLast(1)
            }
            renderText = "$renderText…"
        }
        canvas.drawText(renderText, cx, baselineY, paint)
    }

    private data class StatCell(val label: String, val value: String, val caption: String)

    private fun buildStatCells(
        stats: TelemetryStats,
        livePulse: LiveNetworkPulse?,
        githubDownloads: GitHubDownloadsSummary?,
        insights: PostHogInsightsSnapshot?,
        config: MilestoneCardConfig,
    ): List<StatCell> {
        val list = mutableListOf<StatCell>()
        githubDownloads?.let { dl ->
            list.add(
                StatCell(
                    label = "GITHUB DOWNLOADS",
                    value = formatCompactCount(dl.totalDownloads),
                    caption = "${dl.androidDownloads} APK · ${dl.desktopDownloads} PC",
                ),
            )
        }
        if (config.include30dMetrics && insights != null && (insights.mau > 0 || insights.plays30d > 0)) {
            list.add(
                StatCell(
                    label = "30D ACTIVE LISTENERS",
                    value = formatCompactCount(insights.mau.toLong()),
                    caption = "${insights.plays30d} plays · ${insights.stickinessPct}% sticky",
                ),
            )
        } else if (stats.allTimeDevices > 0 || stats.activeToday > 0) {
            list.add(
                StatCell(
                    label = "ACTIVE TODAY",
                    value = stats.activeToday.toString(),
                    caption = "${stats.allTimeDevices} recorded devices",
                ),
            )
        }
        if (config.includeLiveOnline && livePulse != null) {
            list.add(
                StatCell(
                    label = "LIVE ONLINE NOW",
                    value = livePulse.onlineNow.toString(),
                    caption = "${livePulse.androidOnline} Android · ${livePulse.pcOnline} PC",
                ),
            )
        }
        if (config.includeRatingPill && config.avgRating != null && config.ratingsCount > 0) {
            list.add(
                StatCell(
                    label = "COMMUNITY RATING",
                    value = String.format(Locale.US, "%.1f ★", config.avgRating),
                    caption = "${config.ratingsCount} verified reviews",
                ),
            )
        }
        return list.take(4)
    }

    private fun drawStatCell(
        canvas: Canvas,
        rect: RectF,
        theme: MilestoneStoneTheme,
        label: String,
        value: String,
        caption: String,
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCC1B1B24.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, 24f, 24f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(rect, 24f, 24f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textSecondary
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        canvas.drawText(label, rect.left + 24f, rect.top + 38f, labelPaint)

        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textPrimary
            textSize = 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(value, rect.left + 24f, rect.top + 92f, valPaint)

        val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryAccent
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(caption, rect.left + 24f, rect.top + 126f, capPaint)
    }

    private fun drawTrendBox(
        canvas: Canvas,
        chartRect: RectF,
        theme: MilestoneStoneTheme,
        series: List<Pair<String, Int>>,
        isPostHogSeries: Boolean,
    ) {
        canvas.drawRoundRect(
            chartRect,
            26f,
            26f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCC17171F.toInt()
                style = Paint.Style.FILL
            },
        )
        canvas.drawRoundRect(
            chartRect,
            26f,
            26f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.strokeColor
                style = Paint.Style.STROKE
                strokeWidth = 2f
            },
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textSecondary
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        canvas.drawText(
            if (isPostHogSeries) "14-DAY ACTIVITY TREND (POSTHOG)" else "14-DAY LISTENER TREND",
            chartRect.left + 26f,
            chartRect.top + 38f,
            titlePaint,
        )

        val peak = series.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryAccent
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("Peak: $peak", chartRect.right - 26f, chartRect.top + 38f, badgePaint)

        val left = chartRect.left + 28f
        val right = chartRect.right - 28f
        val top = chartRect.top + 62f
        val bottom = chartRect.bottom - 38f
        val h = (bottom - top).coerceAtLeast(30f)

        val points = series.mapIndexed { idx, (_, value) ->
            val x = if (series.size > 1) left + (idx.toFloat() / (series.size - 1)) * (right - left) else (left + right) / 2f
            val ratio = (value.toFloat() / peak.toFloat()).coerceIn(0.06f, 1f)
            x to (bottom - ratio * h * 0.86f)
        }

        val splinePath = Path().apply {
            moveTo(points.first().first, points.first().second)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx1 = p0.first + (p1.first - p0.first) / 2f
                cubicTo(cx1, p0.second, cx1, p1.second, p1.first, p1.second)
            }
        }
        val fillPath = Path().apply {
            addPath(splinePath)
            lineTo(points.last().first, bottom)
            lineTo(points.first().first, bottom)
            close()
        }

        canvas.drawPath(
            fillPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    top,
                    0f,
                    bottom,
                    withAlpha(theme.primaryAccent, 72),
                    withAlpha(theme.primaryAccent, 6),
                    Shader.TileMode.CLAMP,
                )
                style = Paint.Style.FILL
            },
        )
        canvas.drawPath(
            splinePath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    left,
                    0f,
                    right,
                    0f,
                    theme.primaryAccent,
                    theme.secondaryAccent,
                    Shader.TileMode.CLAMP,
                )
                style = Paint.Style.STROKE
                strokeWidth = 5.5f
                strokeCap = Paint.Cap.ROUND
            },
        )

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        points.forEach { (px, py) -> canvas.drawCircle(px, py, 5.5f, dotPaint) }

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.textSecondary
            textSize = 17f
        }
        canvas.drawText(series.first().first, left, chartRect.bottom - 12f, datePaint)
        datePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(series.last().first, right, chartRect.bottom - 12f, datePaint)
    }

    private fun defaultConfig(
        stats: TelemetryStats,
        livePulse: LiveNetworkPulse?,
        githubDownloads: GitHubDownloadsSummary?,
        insights: PostHogInsightsSnapshot?,
    ): MilestoneCardConfig {
        val dl = githubDownloads?.totalDownloads ?: 0L
        val mau = insights?.mau?.toLong() ?: stats.allTimeDevices.toLong()
        val (num, label, sub) = when {
            dl >= 100L -> Triple(highestTierLabel(dl, listOf(10_000L, 5_000L, 1_000L, 500L, 250L, 100L)) ?: "$dl", "GITHUB DOWNLOADS", "Verified cross-platform release downloads")
            mau > 0L -> Triple("$mau+", "ACTIVE LISTENERS", "30-day verified community milestone")
            livePulse != null && livePulse.onlineNow > 0 -> Triple("${livePulse.onlineNow}", "LISTENING LIVE", "Active across Android & Desktop")
            else -> Triple("${stats.activeToday}", "ACTIVE TODAY", "Real-time AuraMusic telemetry")
        }
        return MilestoneCardConfig(
            milestoneNumber = num,
            milestoneLabel = label,
            subtitle = sub,
        )
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        (alpha.coerceIn(0, 255) shl 24) or (color and 0x00FFFFFF)

    suspend fun shareMilestoneCard(
        context: Context,
        stats: TelemetryStats,
        livePulse: LiveNetworkPulse? = null,
        githubDownloads: GitHubDownloadsSummary? = null,
        insights: PostHogInsightsSnapshot? = null,
        config: MilestoneCardConfig = defaultConfig(stats, livePulse, githubDownloads, insights),
    ) {
        val bitmap = renderMilestoneCard(stats, livePulse, githubDownloads, insights, config)
        val uri = cacheForSharing(context, bitmap, "telemetry_milestone.png") ?: return

        withContext(Dispatchers.Main) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(null, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "AuraMusic Milestone Unlocked: ${config.milestoneNumber} ${config.milestoneLabel}! https://github.com/likhith3035/Auramusic",
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share AuraMusic Milestone").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }
    }

    suspend fun saveMilestoneCardToGallery(
        context: Context,
        stats: TelemetryStats,
        livePulse: LiveNetworkPulse? = null,
        githubDownloads: GitHubDownloadsSummary? = null,
        insights: PostHogInsightsSnapshot? = null,
        config: MilestoneCardConfig,
    ): Boolean {
        val bitmap = renderMilestoneCard(stats, livePulse, githubDownloads, insights, config)
        val slug = config.milestoneLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-")
        return saveToGallery(
            context = context,
            bitmap = bitmap,
            label = slug.ifBlank { "stone" },
            prefix = "auramusic-milestone",
        )
    }

    /**
     * Reusable carved-stone 4:5 poster renderer for Personal Listener Milestones & Jam Recaps.
     */
    data class PosterSpotlightItem(
        val eyebrow: String,
        val title: String,
        val subtitle: String,
        val artwork: Bitmap? = null,
        val circularArtwork: Boolean = false,
    )

    suspend fun renderCustomStonePoster(
        eyebrow: String,
        topRightTag: String,
        numberText: String,
        labelText: String,
        subtitleText: String,
        theme: MilestoneStoneTheme,
        tiles: List<Triple<String, String, String>>,
        footerTitle: String,
        footerRightTag: String,
        heroArtwork: Bitmap? = null,
        heroArtworkCircular: Boolean = false,
        spotlightItems: List<PosterSpotlightItem> = emptyList(),
    ): Bitmap = withContext(Dispatchers.Default) {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(theme.bgColor)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        glowPaint.shader = RadialGradient(
            CARD_WIDTH * 0.82f,
            CARD_HEIGHT * 0.14f,
            560f,
            intArrayOf(withAlpha(theme.primaryAccent, 68), withAlpha(theme.primaryAccent, 18), 0x00000000),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(CARD_WIDTH * 0.82f, CARD_HEIGHT * 0.14f, 560f, glowPaint)
        glowPaint.shader = RadialGradient(
            CARD_WIDTH * 0.18f,
            CARD_HEIGHT * 0.85f,
            560f,
            intArrayOf(withAlpha(theme.secondaryAccent, 56), withAlpha(theme.secondaryAccent, 14), 0x00000000),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(CARD_WIDTH * 0.18f, CARD_HEIGHT * 0.85f, 560f, glowPaint)
        glowPaint.shader = null

        val margin = 48f
        val panelRect = RectF(margin, margin, CARD_WIDTH - margin, CARD_HEIGHT - margin)
        canvas.drawRoundRect(
            panelRect,
            48f,
            48f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, panelRect.top, 0f, panelRect.bottom, theme.panelTop, theme.panelBottom, Shader.TileMode.CLAMP)
                style = Paint.Style.FILL
            },
        )
        canvas.drawRoundRect(
            panelRect,
            48f,
            48f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.strokeColor
                style = Paint.Style.STROKE
                strokeWidth = 3f
            },
        )

        val contentLeft = margin + 48f
        val contentRight = CARD_WIDTH - margin - 48f
        var y = margin + 68f

        canvas.drawCircle(contentLeft + 9f, y, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.primaryAccent })
        canvas.drawText(
            eyebrow.uppercase(Locale.US),
            contentLeft + 28f,
            y + 7f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.primaryAccent
                textSize = 22f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.08f
            },
        )
        canvas.drawText(
            topRightTag.uppercase(Locale.US),
            contentRight,
            y + 7f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textSecondary
                textSize = 21f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            },
        )

        y += 32f
        canvas.drawLine(
            contentLeft,
            y,
            contentRight,
            y,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.strokeColor; strokeWidth = 2f },
        )

        val hasSpotlight = spotlightItems.isNotEmpty()
        y += if (hasSpotlight) 28f else 38f
        val stoneHeight = if (hasSpotlight) 348f else 420f
        val stoneWidth = contentRight - contentLeft
        drawPersonalMilestoneMonolith(
            canvas = canvas,
            bounds = RectF(contentLeft, y, contentLeft + stoneWidth, y + stoneHeight),
            theme = theme,
            numberText = numberText,
            labelText = labelText.uppercase(Locale.US),
            subtitleText = subtitleText,
            heroArtwork = heroArtwork,
            heroArtworkCircular = heroArtworkCircular,
        )

        y += stoneHeight + (if (hasSpotlight) 22f else 34f)
        if (hasSpotlight) {
            val visibleSpotlights = spotlightItems.take(2)
            val sGap = 20f
            val sWidth = (stoneWidth - sGap * (visibleSpotlights.size - 1)) / visibleSpotlights.size
            val sHeight = 166f
            visibleSpotlights.forEachIndexed { idx, spot ->
                val sLeft = contentLeft + idx * (sWidth + sGap)
                drawSpotlightCard(
                    canvas = canvas,
                    rect = RectF(sLeft, y, sLeft + sWidth, y + sHeight),
                    theme = theme,
                    item = spot,
                )
            }
            y += sHeight + 22f
        }

        val visibleTiles = tiles.take(4)
        if (visibleTiles.isNotEmpty()) {
            val cols = minOf(2, visibleTiles.size)
            val gap = if (hasSpotlight) 18f else 22f
            val tileW = (stoneWidth - gap * (cols - 1)) / cols
            val tileH = if (hasSpotlight) 162f else 196f
            val rows = visibleTiles.chunked(2)
            rows.forEachIndexed { rIdx, pair ->
                val rowTop = y + rIdx * (tileH + gap)
                pair.forEachIndexed { cIdx, (tLabel, tVal, tCap) ->
                    val left = contentLeft + cIdx * (tileW + gap)
                    drawStatCell(
                        canvas = canvas,
                        rect = RectF(left, rowTop, left + tileW, rowTop + tileH),
                        theme = theme,
                        label = tLabel.uppercase(Locale.US),
                        value = fitShortText(tVal, 14),
                        caption = fitShortText(tCap, 28),
                    )
                }
            }
        }

        val currentDate = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
        val footerY = panelRect.bottom - 52f
        canvas.drawText(
            footerTitle,
            contentLeft,
            footerY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textPrimary
                textSize = 23f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
        )
        canvas.drawText(
            "github.com/likhith3035/Auramusic · $currentDate",
            contentLeft,
            footerY + 28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textSecondary
                textSize = 19f
            },
        )
        canvas.drawText(
            footerRightTag.uppercase(Locale.US),
            contentRight,
            footerY + 28f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.primaryAccent
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            },
        )

        bitmap
    }

    private fun drawPersonalMilestoneMonolith(
        canvas: Canvas,
        bounds: RectF,
        theme: MilestoneStoneTheme,
        numberText: String,
        labelText: String,
        subtitleText: String,
        heroArtwork: Bitmap?,
        heroArtworkCircular: Boolean,
    ) {
        if (heroArtwork == null) {
            drawSculptedStoneMonolith(canvas, bounds, theme, numberText, labelText, subtitleText)
            return
        }

        // Stone card background & stroke
        canvas.drawRoundRect(
            bounds,
            34f,
            34f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    bounds.left,
                    bounds.top,
                    bounds.right,
                    bounds.bottom,
                    theme.stoneTop,
                    theme.stoneBottom,
                    Shader.TileMode.CLAMP,
                )
            },
        )
        canvas.drawRoundRect(
            bounds,
            34f,
            34f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(theme.primaryAccent, 110)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            },
        )

        // Left artwork frame with ambient radial halo
        val artSize = minOf(220f, bounds.height() - 68f)
        val artLeft = bounds.left + 40f
        val artTop = bounds.centerY() - artSize / 2f
        val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                artRect.centerX(),
                artRect.centerY(),
                artSize * 0.72f,
                intArrayOf(withAlpha(theme.primaryAccent, 95), 0x00000000),
                floatArrayOf(0.25f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(artRect.centerX(), artRect.centerY(), artSize * 0.72f, haloPaint)
        drawBitmapArtwork(
            canvas = canvas,
            bitmap = heroArtwork,
            rect = artRect,
            cornerRadius = 26f,
            circular = heroArtworkCircular,
            strokeColor = withAlpha(theme.primaryAccent, 190),
            strokeWidth = 4f,
        )

        // Right sculpted milestone typography
        val textLeft = artRect.right + 38f
        val textMaxW = (bounds.right - 36f - textLeft).coerceAtLeast(180f)
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                bounds.top + 48f,
                0f,
                bounds.top + 190f,
                0xFFFFFFFF.toInt(),
                theme.primaryAccent,
                Shader.TileMode.CLAMP,
            )
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        drawFittedLeftText(
            canvas = canvas,
            text = numberText,
            x = textLeft,
            baselineY = bounds.centerY() - 24f,
            maxWidth = textMaxW,
            startSize = 112f,
            minSize = 52f,
            paint = numPaint,
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryAccent
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
            textAlign = Paint.Align.LEFT
        }
        drawFittedLeftText(
            canvas = canvas,
            text = labelText,
            x = textLeft,
            baselineY = bounds.centerY() + 34f,
            maxWidth = textMaxW,
            startSize = 30f,
            minSize = 18f,
            paint = titlePaint,
        )

        if (subtitleText.isNotBlank()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textSecondary
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                textAlign = Paint.Align.LEFT
            }
            drawFittedLeftText(
                canvas = canvas,
                text = subtitleText,
                x = textLeft,
                baselineY = bounds.centerY() + 74f,
                maxWidth = textMaxW,
                startSize = 21f,
                minSize = 15f,
                paint = subPaint,
            )
        }
    }

    private fun drawSpotlightCard(
        canvas: Canvas,
        rect: RectF,
        theme: MilestoneStoneTheme,
        item: PosterSpotlightItem,
    ) {
        canvas.drawRoundRect(
            rect,
            24f,
            24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xCC1B1B24.toInt()
                style = Paint.Style.FILL
            },
        )
        canvas.drawRoundRect(
            rect,
            24f,
            24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(theme.primaryAccent, 85)
                style = Paint.Style.STROKE
                strokeWidth = 2f
            },
        )

        val pad = 18f
        val artSize = rect.height() - pad * 2f
        val artRect = RectF(rect.left + pad, rect.top + pad, rect.left + pad + artSize, rect.bottom - pad)
        if (item.artwork != null) {
            drawBitmapArtwork(
                canvas = canvas,
                bitmap = item.artwork,
                rect = artRect,
                cornerRadius = 18f,
                circular = item.circularArtwork,
                strokeColor = withAlpha(theme.primaryAccent, 160),
                strokeWidth = 2.5f,
            )
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(theme.primaryAccent, 40) }
            if (item.circularArtwork) {
                canvas.drawCircle(artRect.centerX(), artRect.centerY(), artSize / 2f, fallbackPaint)
            } else {
                canvas.drawRoundRect(artRect, 18f, 18f, fallbackPaint)
            }
        }

        val tx = artRect.right + 18f
        val maxW = (rect.right - 18f - tx).coerceAtLeast(80f)
        canvas.drawText(
            item.eyebrow.uppercase(Locale.US),
            tx,
            rect.top + 42f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.primaryAccent
                textSize = 16f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                letterSpacing = 0.08f
            },
        )
        drawFittedLeftText(
            canvas = canvas,
            text = item.title,
            x = tx,
            baselineY = rect.top + 88f,
            maxWidth = maxW,
            startSize = 27f,
            minSize = 18f,
            paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textPrimary
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            },
        )
        drawFittedLeftText(
            canvas = canvas,
            text = item.subtitle,
            x = tx,
            baselineY = rect.top + 124f,
            maxWidth = maxW,
            startSize = 19f,
            minSize = 14f,
            paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.textSecondary
            },
        )
    }

    private fun drawBitmapArtwork(
        canvas: Canvas,
        bitmap: Bitmap,
        rect: RectF,
        cornerRadius: Float,
        circular: Boolean,
        strokeColor: Int,
        strokeWidth: Float,
    ) {
        val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val scale = maxOf(rect.width() / bitmap.width.toFloat(), rect.height() / bitmap.height.toFloat())
        val dx = rect.left + (rect.width() - bitmap.width * scale) / 2f
        val dy = rect.top + (rect.height() - bitmap.height * scale) / 2f
        val matrix = Matrix().apply {
            setScale(scale, scale)
            postTranslate(dx, dy)
        }
        shader.setLocalMatrix(matrix)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.shader = shader
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeColor
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
        }

        if (circular) {
            val radius = minOf(rect.width(), rect.height()) / 2f
            canvas.drawCircle(rect.centerX(), rect.centerY(), radius, fillPaint)
            canvas.drawCircle(rect.centerX(), rect.centerY(), radius - strokeWidth / 2f, strokePaint)
        } else {
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
        }
    }

    private fun drawFittedLeftText(
        canvas: Canvas,
        text: String,
        x: Float,
        baselineY: Float,
        maxWidth: Float,
        startSize: Float,
        minSize: Float,
        paint: Paint,
    ) {
        var size = startSize
        paint.textSize = size
        while (size > minSize && paint.measureText(text) > maxWidth) {
            size -= 2.5f
            paint.textSize = size
        }
        var renderText = text
        if (paint.measureText(renderText) > maxWidth && renderText.length > 4) {
            while (renderText.length > 3 && paint.measureText("$renderText…") > maxWidth) {
                renderText = renderText.dropLast(1)
            }
            renderText = "$renderText…"
        }
        canvas.drawText(renderText, x, baselineY, paint)
    }

    private fun fitShortText(raw: String, maxChars: Int): String =
        if (raw.length <= maxChars) raw else raw.take((maxChars - 1).coerceAtLeast(1)) + "…"

    suspend fun shareBitmapPoster(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        shareText: String,
        chooserTitle: String,
    ) {
        val uri = cacheForSharing(context, bitmap, fileName) ?: return
        withContext(Dispatchers.Main) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(null, uri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        }
    }
}
