package com.music.bitchord.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.aura_fest_bhogi_strip
import com.music.bitchord.sharedui.resources.aura_fest_kite_gold
import com.music.bitchord.sharedui.resources.aura_fest_kite_sunset
import com.music.bitchord.sharedui.resources.aura_fest_sankranti_strip
import com.music.bitchord.ui.rememberIsForeground
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private data class FireworkSpec(
    val relX: Float,
    val relY: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val cycleSec: Float,
    val primaryColor: Color,
    val coreColor: Color,
    val rayCount: Int,
)

private data class EmberSeed(
    val offsetXFrac: Float,
    val speed: Float,
    val driftAmp: Float,
    val driftFreq: Float,
    val phase: Float,
    val radiusDp: Float,
)

private data class KiteSpec(
    val relX: Float,
    val relY: Float,
    val sizeDp: Float,
    val baseTiltDeg: Float,
    val bobAmpDp: Float,
    val swayAmpDp: Float,
    val phase: Float,
    val useSunsetPalette: Boolean,
)

private data class LanternSpec(
    val startRelX: Float,
    val speed: Float,
    val swayAmpDp: Float,
    val sizeDp: Float,
    val phase: Float,
)

private data class PalmSpec(
    val relX: Float,
    val heightDp: Float,
    val leanDp: Float,
    val crownScale: Float,
    val phase: Float,
)

private data class MangoLeafSpec(
    val anchorXdp: Float,
    val anchorYdp: Float,
    val lengthDp: Float,
    val widthDp: Float,
    val angleDeg: Float,
    val swayPhase: Float,
    val dark: Boolean,
)

private val SANKRANTI_PALMS = listOf(
    PalmSpec(relX = 0.45f, heightDp = 28f, leanDp = -3.5f, crownScale = 0.90f, phase = 0.0f),
    PalmSpec(relX = 0.50f, heightDp = 34f, leanDp = 4.0f, crownScale = 1.05f, phase = 1.3f),
    PalmSpec(relX = 0.67f, heightDp = 31f, leanDp = -2.5f, crownScale = 0.95f, phase = 2.6f),
    PalmSpec(relX = 0.73f, heightDp = 22f, leanDp = 3.0f, crownScale = 0.72f, phase = 3.8f),
)

private val SANKRANTI_PALM_FROND_ANGLES = floatArrayOf(-152f, -122f, -88f, -45f, -12f, 22f, 162f)

private val SANKRANTI_MANGO_LEAVES = listOf(
    // Back layer (deeper shadow emerald greens)
    MangoLeafSpec(-4f, -4f, 62f, 16f, 62f, 0.3f, dark = true),
    MangoLeafSpec(12f, -6f, 66f, 17f, 46f, 1.1f, dark = true),
    MangoLeafSpec(36f, -8f, 58f, 15f, 34f, 2.0f, dark = true),
    MangoLeafSpec(62f, -8f, 50f, 13f, 24f, 2.8f, dark = true),
    // Front layer (rich glossy lime-emerald highlights catching morning sun)
    MangoLeafSpec(-2f, -2f, 48f, 13f, 78f, 0.7f, dark = false),
    MangoLeafSpec(6f, -4f, 56f, 15f, 54f, 1.5f, dark = false),
    MangoLeafSpec(24f, -6f, 54f, 14f, 40f, 2.3f, dark = false),
    MangoLeafSpec(48f, -8f, 44f, 12f, 28f, 3.1f, dark = false),
    MangoLeafSpec(78f, -8f, 38f, 10f, 19f, 3.7f, dark = false),
)

/**
 * Lightweight live seasonal atmosphere rendered directly inside the Home celestial header.
 * Combines compact photorealistic WebP art cutouts with silky 60-120fps Compose Canvas
 * motion (fireworks, flickering Bhogi flames & embers, drifting Sankranti kites, lanterns,
 * and boiling Pongal pot steam). Automatically pauses when backgrounded or reduced motion is on.
 */
@Composable
fun SeasonalHeaderOverlay(
    festival: SeasonalFestival,
    isDay: Boolean,
    lightMode: Boolean,
    reduceAnimation: Boolean,
    topInset: Dp,
    modifier: Modifier = Modifier,
) {
    val isForeground = rememberIsForeground()
    val animated = !reduceAnimation && isForeground

    val timeSec = if (animated) {
        val transition = rememberInfiniteTransition(label = "seasonal_header_time")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 60f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 60_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "seasonal_t",
        ).value
    } else {
        // Calm, aesthetically composed still frame for reduced-motion / low-RAM devices
        1.45f
    }

    val bhogiPainter = if (festival == SeasonalFestival.BHOGI) {
        painterResource(Res.drawable.aura_fest_bhogi_strip)
    } else null
    val sankrantiPainter = if (festival == SeasonalFestival.SANKRANTI) {
        painterResource(Res.drawable.aura_fest_sankranti_strip)
    } else null
    val kiteGoldPainter = if (festival == SeasonalFestival.SANKRANTI) {
        painterResource(Res.drawable.aura_fest_kite_gold)
    } else null
    val kiteSunsetPainter = if (festival == SeasonalFestival.SANKRANTI) {
        painterResource(Res.drawable.aura_fest_kite_sunset)
    } else null

    val fireworks = remember {
        listOf(
            FireworkSpec(
                relX = 0.57f,
                relY = 0.25f,
                radiusDp = 42f,
                phaseOffset = 0.0f,
                cycleSec = 4.0f,
                primaryColor = Color(0xFFF5B642),
                coreColor = Color(0xFFFFF8DC),
                rayCount = 30,
            ),
            FireworkSpec(
                relX = 0.49f,
                relY = 0.46f,
                radiusDp = 28f,
                phaseOffset = 1.65f,
                cycleSec = 3.7f,
                primaryColor = Color(0xFFF43F85),
                coreColor = Color(0xFFFFE4F2),
                rayCount = 24,
            ),
            FireworkSpec(
                relX = 0.67f,
                relY = 0.34f,
                radiusDp = 30f,
                phaseOffset = 2.9f,
                cycleSec = 4.3f,
                primaryColor = Color(0xFF93C5FD),
                coreColor = Color(0xFFFFFFFF),
                rayCount = 26,
            ),
        )
    }

    val embers = remember {
        List(18) { i ->
            val f = (i * 0.6180339f) % 1f
            EmberSeed(
                offsetXFrac = (f - 0.5f) * 1.15f,
                speed = 0.48f + ((i * 7) % 11) * 0.055f,
                driftAmp = 6f + ((i * 5) % 9) * 1.8f,
                driftFreq = 2.2f + (i % 4) * 0.7f,
                phase = i * 0.37f,
                radiusDp = 1.0f + (i % 3) * 0.55f,
            )
        }
    }

    val kites = remember {
        listOf(
            KiteSpec(relX = 0.49f, relY = 0.16f, sizeDp = 36f, baseTiltDeg = -10f, bobAmpDp = 4.5f, swayAmpDp = 6.5f, phase = 0.2f, useSunsetPalette = false),
            KiteSpec(relX = 0.63f, relY = 0.08f, sizeDp = 28f, baseTiltDeg = 11f, bobAmpDp = 3.8f, swayAmpDp = 5.5f, phase = 2.0f, useSunsetPalette = true),
            KiteSpec(relX = 0.59f, relY = 0.34f, sizeDp = 17f, baseTiltDeg = -13f, bobAmpDp = 2.8f, swayAmpDp = 4.5f, phase = 3.9f, useSunsetPalette = true),
        )
    }

    val lanterns = remember {
        listOf(
            LanternSpec(startRelX = 0.61f, speed = 0.09f, swayAmpDp = 6f, sizeDp = 5.5f, phase = 0.15f),
            LanternSpec(startRelX = 0.74f, speed = 0.075f, swayAmpDp = 8f, sizeDp = 4.5f, phase = 0.52f),
            LanternSpec(startRelX = 0.89f, speed = 0.085f, swayAmpDp = 5f, sizeDp = 4.0f, phase = 0.81f),
        )
    }

    val pathScratch = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        val w = size.width
        val h = size.height
        val contentTop = topInset.toPx()
        val contentH = (h - contentTop).coerceAtLeast(120.dp.toPx())
        // Bottom horizon sits cleanly just above the playback subtitle row
        val groundY = h - 22.dp.toPx()

        when (festival) {
            SeasonalFestival.NEW_YEAR -> {
                drawNewYearScene(
                    w = w,
                    h = h,
                    contentTop = contentTop,
                    contentH = contentH,
                    groundY = groundY,
                    timeSec = timeSec,
                    isDay = isDay,
                    lightMode = lightMode,
                    fireworks = fireworks,
                    skylinePath = pathScratch,
                )
            }
            SeasonalFestival.BHOGI -> {
                drawBhogiScene(
                    w = w,
                    h = h,
                    groundY = groundY,
                    timeSec = timeSec,
                    lightMode = lightMode,
                    bhogiPainter = bhogiPainter,
                    embers = embers,
                    flamePath = pathScratch,
                )
            }
            SeasonalFestival.SANKRANTI -> {
                drawSankrantiScene(
                    w = w,
                    h = h,
                    contentTop = contentTop,
                    contentH = contentH,
                    groundY = groundY,
                    timeSec = timeSec,
                    isDay = isDay,
                    lightMode = lightMode,
                    sankrantiPainter = sankrantiPainter,
                    kiteGoldPainter = kiteGoldPainter,
                    kiteSunsetPainter = kiteSunsetPainter,
                    kites = kites,
                    lanterns = lanterns,
                    scratchPath = pathScratch,
                )
            }
        }
    }
}

private fun DrawScope.drawNewYearScene(
    w: Float,
    h: Float,
    contentTop: Float,
    contentH: Float,
    groundY: Float,
    timeSec: Float,
    isDay: Boolean,
    lightMode: Boolean,
    fireworks: List<FireworkSpec>,
    skylinePath: Path,
) {
    // Subtle warm festive glow along the city skyline horizon
    val horizonAlpha = if (isDay || lightMode) 0.14f else 0.28f
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFFF59E0B).copy(alpha = horizonAlpha * 0.45f),
                Color(0xFFD97706).copy(alpha = horizonAlpha),
                Color.Transparent,
            ),
            startY = groundY - 46.dp.toPx(),
            endY = h,
        ),
        size = Size(w, h),
    )

    // Crisp live multicolor tapered fireworks bursts behind the moon & right-center sky
    val fwIntensity = if (isDay || lightMode) 0.48f else 0.96f
    for (spec in fireworks) {
        val cyclePos = ((timeSec + spec.phaseOffset) % spec.cycleSec) / spec.cycleSec
        val cx = spec.relX * w
        val cy = contentTop + spec.relY * contentH
        val maxR = spec.radiusDp.dp.toPx()

        if (cyclePos < 0.20f) {
            // Curved rising comet trail from behind the skyline
            val climb = (cyclePos / 0.20f).coerceIn(0f, 1f)
            val eased = 1f - (1f - climb).pow(2.2f)
            val startX = cx + (if (spec.relX > 0.56f) 18.dp.toPx() else -16.dp.toPx())
            val curX = startX + (cx - startX) * eased + sin(climb * PI).toFloat() * 5.dp.toPx()
            val curY = groundY + (cy - groundY) * eased
            val tailEased = (eased - 0.34f).coerceAtLeast(0f)
            val tailX = startX + (cx - startX) * tailEased
            val tailY = groundY + (cy - groundY) * tailEased
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, spec.primaryColor.copy(alpha = 0.72f * fwIntensity)),
                    start = Offset(tailX, tailY),
                    end = Offset(curX, curY),
                ),
                start = Offset(tailX, tailY),
                end = Offset(curX, curY),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = spec.coreColor.copy(alpha = 0.9f * fwIntensity),
                radius = 1.8.dp.toPx(),
                center = Offset(curX, curY),
            )
        } else if (cyclePos < 0.86f) {
            val burstT = ((cyclePos - 0.20f) / 0.66f).coerceIn(0f, 1f)
            val expand = 1f - (1f - burstT).pow(2.8f)
            val droop = burstT * burstT * 10.dp.toPx()
            val fade = if (burstT < 0.42f) 1f else (1f - (burstT - 0.42f) / 0.58f).pow(1.4f)
            val alpha = fade * fwIntensity

            // Brief core flash at detonation
            if (burstT < 0.16f) {
                val fp = 1f - burstT / 0.16f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            spec.coreColor.copy(alpha = 0.78f * fp * fwIntensity),
                            spec.primaryColor.copy(alpha = 0.28f * fp * fwIntensity),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = maxR * (0.55f + 0.35f * (1f - fp)),
                    ),
                    radius = maxR * (0.55f + 0.35f * (1f - fp)),
                    center = Offset(cx, cy),
                    blendMode = BlendMode.Plus,
                )
            }

            // Tapered 3D-distributed starburst rays
            val detach = if (burstT < 0.36f) burstT * 0.22f else 0.08f + (burstT - 0.36f) * 0.62f
            for (i in 0 until spec.rayCount) {
                val theta = (i.toFloat() / spec.rayCount) * (2f * PI.toFloat()) + (i % 3) * 0.08f
                val depthScale = 0.62f + 0.38f * sqrt(((i * 37) % 100) / 100f)
                val rOut = maxR * expand * depthScale
                val rIn = rOut * detach.coerceAtMost(0.68f)
                val x1 = cx + cos(theta) * rIn
                val y1 = cy + sin(theta) * rIn + droop * 0.35f
                val x2 = cx + cos(theta) * rOut
                val y2 = cy + sin(theta) * rOut + droop

                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            spec.primaryColor.copy(alpha = 0.72f * alpha),
                            spec.coreColor.copy(alpha = 0.96f * alpha),
                        ),
                        start = Offset(x1, y1),
                        end = Offset(x2, y2),
                    ),
                    start = Offset(x1, y1),
                    end = Offset(x2, y2),
                    strokeWidth = (1.15f + depthScale * 0.65f).dp.toPx(),
                    cap = StrokeCap.Round,
                    blendMode = BlendMode.Plus,
                )

                val twinkle = if (burstT > 0.55f) (0.55f + 0.45f * sin(timeSec * 19f + i * 2.1f)) else 1f
                if (alpha * twinkle > 0.14f) {
                    drawCircle(
                        color = spec.coreColor.copy(alpha = (alpha * twinkle * 0.95f).coerceIn(0f, 1f)),
                        radius = (0.8f + depthScale * 0.5f).dp.toPx(),
                        center = Offset(x2, y2),
                        blendMode = BlendMode.Plus,
                    )
                }
            }
        }
    }

    // Crisp dark city skyline silhouette grounding the fireworks above the playback row
    skylinePath.reset()
    val base = groundY + 6.dp.toPx()
    skylinePath.moveTo(0f, base)
    val profile = floatArrayOf(
        0.00f, 3f, 0.04f, 6f, 0.08f, 4f, 0.12f, 9f, 0.15f, 5f,
        0.20f, 12f, 0.24f, 7f, 0.29f, 4f, 0.34f, 13f, 0.38f, 16f, 0.41f, 8f,
        0.46f, 14f, 0.50f, 22f, 0.53f, 11f, 0.57f, 18f, 0.61f, 25f, 0.64f, 12f,
        0.69f, 17f, 0.73f, 10f, 0.78f, 15f, 0.82f, 8f, 0.88f, 12f, 0.94f, 6f, 1.00f, 3f,
    )
    var idx = 0
    while (idx < profile.size - 1) {
        val bx = profile[idx] * w
        val bh = profile[idx + 1].dp.toPx()
        skylinePath.lineTo(bx, base - bh)
        if (idx + 2 < profile.size - 1) {
            skylinePath.lineTo(profile[idx + 2] * w, base - bh)
        }
        idx += 2
    }
    skylinePath.lineTo(w, base + 8.dp.toPx())
    skylinePath.lineTo(0f, base + 8.dp.toPx())
    skylinePath.close()
    drawPath(
        path = skylinePath,
        color = if (lightMode) Color(0xFF1E293B).copy(alpha = 0.28f) else Color(0xFF04050A).copy(alpha = 0.86f),
    )

    // Tiny warm distant skyline window lights
    val windows = floatArrayOf(0.35f, 8f, 0.39f, 11f, 0.505f, 16f, 0.515f, 10f, 0.58f, 12f, 0.618f, 17f, 0.625f, 9f, 0.70f, 11f, 0.79f, 9f)
    idx = 0
    while (idx < windows.size - 1) {
        val wx = windows[idx] * w
        val wy = base - windows[idx + 1].dp.toPx()
        val flick = 0.45f + 0.35f * sin(timeSec * 1.4f + idx)
        drawCircle(
            color = Color(0xFFFDE68A).copy(alpha = flick * (if (lightMode) 0.4f else 0.78f)),
            radius = 0.9.dp.toPx(),
            center = Offset(wx, wy),
        )
        idx += 2
    }
}

private fun DrawScope.drawBhogiScene(
    w: Float,
    h: Float,
    groundY: Float,
    timeSec: Float,
    lightMode: Boolean,
    bhogiPainter: Painter?,
    embers: List<EmberSeed>,
    flamePath: Path,
) {
    // Subtle dark village ground horizon blending across left side into the bonfire
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFF9A3412).copy(alpha = if (lightMode) 0.14f else 0.25f),
                Color(0xFF431407).copy(alpha = if (lightMode) 0.10f else 0.34f),
                Color.Transparent,
            ),
            startY = groundY - 46.dp.toPx(),
            endY = h,
        ),
        size = Size(w, h),
    )

    // Distant village thatched huts silhouette + tiny warm doorway glows along left horizon
    val hutColor = if (lightMode) Color(0xFF1F1713).copy(alpha = 0.28f) else Color(0xFF0A0706).copy(alpha = 0.88f)
    val huts = floatArrayOf(
        // relX, hutWdp, hutHdp
        0.04f, 22f, 12f,
        0.11f, 16f, 9f,
        0.31f, 20f, 11f,
        0.37f, 25f, 14f,
        0.44f, 17f, 10f,
    )
    var hi = 0
    val hutBaseY = groundY + 4.dp.toPx()
    while (hi < huts.size - 2) {
        val hx = huts[hi] * w
        val hw = huts[hi + 1].dp.toPx()
        val hh = huts[hi + 2].dp.toPx()
        val roofY = hutBaseY - hh * 0.52f
        val peakY = hutBaseY - hh
        flamePath.reset()
        // Walls
        flamePath.moveTo(hx, hutBaseY + 2.dp.toPx())
        flamePath.lineTo(hx, roofY)
        // Pitched thatched roof overhang
        flamePath.lineTo(hx - 2.5.dp.toPx(), roofY)
        flamePath.lineTo(hx + hw * 0.5f, peakY)
        flamePath.lineTo(hx + hw + 2.5.dp.toPx(), roofY)
        flamePath.lineTo(hx + hw, roofY)
        flamePath.lineTo(hx + hw, hutBaseY + 2.dp.toPx())
        flamePath.close()
        drawPath(path = flamePath, color = hutColor)

        // Tiny warm lantern-lit doorway glow facing the bonfire
        val doorFlick = 0.72f + 0.28f * sin(timeSec * 3.8f + hi * 1.4f)
        val doorX = hx + hw * 0.54f
        val doorY = hutBaseY - hh * 0.20f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFDBA74).copy(alpha = 0.42f * doorFlick),
                    Color(0xFFEA580C).copy(alpha = 0.14f * doorFlick),
                    Color.Transparent,
                ),
                center = Offset(doorX, doorY),
                radius = 7.dp.toPx(),
            ),
            radius = 7.dp.toPx(),
            center = Offset(doorX, doorY),
            blendMode = BlendMode.Plus,
        )
        drawRect(
            color = Color(0xFFFDE68A).copy(alpha = 0.78f * doorFlick),
            topLeft = Offset(doorX - 1.2.dp.toPx(), doorY - 1.6.dp.toPx()),
            size = Size(2.4.dp.toPx(), 3.2.dp.toPx()),
        )
        hi += 3
    }

    // Dimensions for the right-aligned photorealistic Bhogi cutout (420x201 aspect ~ 0.478)
    val stripW = (w * 0.48f).coerceIn(156.dp.toPx(), 204.dp.toPx())
    val stripH = stripW * (201f / 420f)
    val stripLeft = w - stripW - 2.dp.toPx()
    val stripTop = groundY - stripH + 6.dp.toPx()

    // Center of the roaring fire inside aura_fest_bhogi_strip.webp
    val fireX = stripLeft + stripW * 0.265f
    val fireBaseY = stripTop + stripH * 0.72f
    val fireTipH = stripH * 0.66f

    val flicker = 0.85f +
        0.10f * sin(timeSec * 11.4f) +
        0.07f * sin(timeSec * 19.7f + 1.2f) +
        0.05f * cos(timeSec * 29.1f)

    // 1. Wide atmospheric firelight glow washing behind bonfire, huts, and moon edge
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFAE42).copy(alpha = (if (lightMode) 0.26f else 0.46f) * flicker),
                Color(0xFFEA580C).copy(alpha = (if (lightMode) 0.12f else 0.25f) * flicker),
                Color.Transparent,
            ),
            center = Offset(fireX, fireBaseY - fireTipH * 0.34f),
            radius = stripW * 0.82f,
        ),
        radius = stripW * 0.82f,
        center = Offset(fireX, fireBaseY - fireTipH * 0.34f),
        blendMode = BlendMode.Plus,
    )

    // Subtle rising warm smoke wisps above the bonfire
    for (s in 0..3) {
        val sp = ((timeSec * 0.22f + s * 0.25f) % 1f)
        val sy = fireBaseY - fireTipH * 0.72f - sp * 46.dp.toPx()
        val sx = fireX + sin(timeSec * 1.9f + s * 1.8f) * 8.dp.toPx() + sp * 7.dp.toPx()
        val sr = (12f + sp * 20f).dp.toPx()
        val sa = ((sp / 0.25f).coerceIn(0f, 1f)) * (1f - sp).pow(1.4f) * (if (lightMode) 0.08f else 0.11f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFD6B89A).copy(alpha = sa), Color.Transparent),
                center = Offset(sx, sy),
                radius = sr,
            ),
            radius = sr,
            center = Offset(sx, sy),
        )
    }

    // 2. Photorealistic Bhogi bonfire logs + rangoli + Pongal pot + green sugarcane
    bhogiPainter?.let { painter ->
        with(painter) {
            translate(left = stripLeft, top = stripTop) {
                draw(size = Size(stripW, stripH), alpha = 1f)
            }
        }
    }

    // Warm ground firelight bounce illuminating the muggu/rangoli base beneath the crossed logs
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFFA94D).copy(alpha = 0.28f * flicker),
                Color(0xFFEA580C).copy(alpha = 0.12f * flicker),
                Color.Transparent,
            ),
            center = Offset(fireX, groundY + 1.dp.toPx()),
            radius = stripW * 0.42f,
        ),
        topLeft = Offset(fireX - stripW * 0.42f, groundY - 12.dp.toPx()),
        size = Size(stripW * 0.84f, 26.dp.toPx()),
        blendMode = BlendMode.Plus,
    )

    // 3. Live flickering multi-tongue flames (organic asymmetric licks + hot white-gold inner core)
    for (layer in 0..4) {
        val sway = sin(timeSec * (8.4f + layer * 2.3f) + layer * 1.4f) * (3.6f + layer * 1.1f).dp.toPx() +
            cos(timeSec * (15.1f + layer * 1.9f)) * 1.8.dp.toPx()
        val stretch = 0.82f + 0.26f * (0.5f + 0.5f * sin(timeSec * (10.8f + layer * 3.1f) + layer * 0.9f))
        val halfW = (19f - layer * 2.9f).dp.toPx()
        val fh = fireTipH * (1.02f - layer * 0.12f) * stretch
        val baseOffX = (layer - 2f) * 2.5f.dp.toPx()

        flamePath.reset()
        flamePath.moveTo(fireX + baseOffX - halfW, fireBaseY)
        flamePath.cubicTo(
            fireX + baseOffX - halfW * 0.82f + sway * 0.35f,
            fireBaseY - fh * 0.40f,
            fireX + baseOffX - halfW * 0.30f + sway * 0.72f,
            fireBaseY - fh * 0.74f,
            fireX + baseOffX + sway,
            fireBaseY - fh,
        )
        flamePath.cubicTo(
            fireX + baseOffX + halfW * 0.32f + sway * 0.78f,
            fireBaseY - fh * 0.70f,
            fireX + baseOffX + halfW * 0.76f + sway * 0.38f,
            fireBaseY - fh * 0.36f,
            fireX + baseOffX + halfW,
            fireBaseY,
        )
        flamePath.close()

        val colorTop = when (layer) {
            0 -> Color(0xFFDC2626).copy(alpha = 0.22f)
            1 -> Color(0xFFEA580C).copy(alpha = 0.26f)
            2 -> Color(0xFFF59E0B).copy(alpha = 0.28f)
            3 -> Color(0xFFFDE047).copy(alpha = 0.26f)
            else -> Color(0xFFFFFBEB).copy(alpha = 0.32f)
        }
        drawPath(
            path = flamePath,
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, colorTop, Color(0xFFFFF7ED).copy(alpha = 0.20f)),
                startY = fireBaseY - fh,
                endY = fireBaseY,
            ),
            blendMode = BlendMode.Plus,
        )
    }

    // 4. Live rising glowing ember streaks (short glowing trails look far more real than round dots!)
    for (ember in embers) {
        val progress = ((timeSec * ember.speed + ember.phase) % 1f)
        val ey = fireBaseY - 8.dp.toPx() - progress * 116.dp.toPx()
        val swayNow = sin(timeSec * ember.driftFreq + ember.phase * 6f) * ember.driftAmp.dp.toPx()
        val ex = fireX + ember.offsetXFrac * 24.dp.toPx() + swayNow + progress * 12.dp.toPx()
        val fade = (1f - progress).pow(1.25f) * (progress / 0.10f).coerceIn(0f, 1f)
        val sparkColor = if (progress < 0.38f) Color(0xFFFEF08A) else Color(0xFFFB923C)
        val tailLen = (2.8f + (1f - progress) * 3.8f).dp.toPx()
        val dx = cos(timeSec * ember.driftFreq + ember.phase * 6f) * 1.4.dp.toPx()
        drawLine(
            color = sparkColor.copy(alpha = fade * 0.94f),
            start = Offset(ex - dx, ey + tailLen),
            end = Offset(ex, ey),
            strokeWidth = ember.radiusDp.dp.toPx(),
            cap = StrokeCap.Round,
            blendMode = BlendMode.Plus,
        )
    }

    // 5. Gentle curling steam wisps above the Pongal pot
    val potX = stripLeft + stripW * 0.715f
    val potTopY = stripTop + stripH * 0.48f
    drawSteamWisps(potX, potTopY, timeSec, lightMode)
}

private fun DrawScope.drawSankrantiScene(
    w: Float,
    h: Float,
    contentTop: Float,
    contentH: Float,
    groundY: Float,
    timeSec: Float,
    isDay: Boolean,
    lightMode: Boolean,
    sankrantiPainter: Painter?,
    kiteGoldPainter: Painter?,
    kiteSunsetPainter: Painter?,
    kites: List<KiteSpec>,
    lanterns: List<LanternSpec>,
    scratchPath: Path,
) {
    // 1. Subtle warm golden harvest glow & village horizon haze
    val glowAlpha = when {
        lightMode -> 0.12f
        isDay -> 0.22f
        else -> 0.26f
    }
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                Color(0xFFF59E0B).copy(alpha = glowAlpha * 0.55f),
                Color(0xFFD97706).copy(alpha = glowAlpha),
                Color(0xFF451A03).copy(alpha = glowAlpha * 0.65f),
                Color.Transparent,
            ),
            startY = groundY - 58.dp.toPx(),
            endY = h,
        ),
        size = Size(w, h),
    )

    // 2. Distant village coconut palms & thatched hut silhouettes across center-left horizon
    drawSankrantiVillageHorizon(
        w = w,
        groundY = groundY,
        timeSec = timeSec,
        isDay = isDay,
        lightMode = lightMode,
        path = scratchPath,
    )

    // 3. Daytime sunlit golden pollen motes vs dusk/night warm rising sky lanterns
    if (isDay) {
        for (i in 0..9) {
            val phase = i * 0.71f
            val px = w * (0.28f + ((i * 0.173f) % 0.66f)) + sin(timeSec * 0.9f + phase) * 8.dp.toPx()
            val py = contentTop + contentH * (0.14f + ((i * 0.237f) % 0.68f)) + cos(timeSec * 0.75f + phase) * 5.dp.toPx()
            val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin(timeSec * 2.1f + phase * 2f))
            val pr = (0.9f + (i % 3) * 0.55f).dp.toPx()
            drawCircle(
                color = Color(0xFFFEF08A).copy(alpha = twinkle * (if (lightMode) 0.30f else 0.42f)),
                radius = pr * 1.9f,
                center = Offset(px, py),
                blendMode = BlendMode.Plus,
            )
            drawCircle(
                color = Color(0xFFFFFBEB).copy(alpha = twinkle * (if (lightMode) 0.40f else 0.62f)),
                radius = pr * 0.65f,
                center = Offset(px, py),
            )
        }
    } else {
        for (lantern in lanterns) {
            val p = ((timeSec * lantern.speed + lantern.phase) % 1f)
            val lx = (lantern.startRelX * w) + sin(timeSec * 1.1f + lantern.phase * 8f) * lantern.swayAmpDp.dp.toPx()
            val ly = groundY - 34.dp.toPx() - p * (contentH * 0.88f)
            val fade = ((p / 0.15f).coerceIn(0f, 1f)) * ((1f - p) / 0.20f).coerceIn(0f, 1f)
            val lr = lantern.sizeDp.dp.toPx()

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDBA74).copy(alpha = 0.42f * fade),
                        Color(0xFFF97316).copy(alpha = 0.14f * fade),
                        Color.Transparent,
                    ),
                    center = Offset(lx, ly),
                    radius = lr * 2.8f,
                ),
                radius = lr * 2.8f,
                center = Offset(lx, ly),
                blendMode = BlendMode.Plus,
            )
            drawOval(
                color = Color(0xFFFFF7ED).copy(alpha = 0.90f * fade),
                topLeft = Offset(lx - lr * 0.52f, ly - lr * 0.72f),
                size = Size(lr * 1.04f, lr * 1.44f),
            )
        }
    }

    // 4. Live drifting photorealistic patang kites with fluttering ribbon tails & taut strings
    for (kite in kites) {
        val bob = sin(timeSec * 1.85f + kite.phase) * kite.bobAmpDp.dp.toPx()
        val sway = cos(timeSec * 1.3f + kite.phase * 1.4f) * kite.swayAmpDp.dp.toPx()
        val tilt = kite.baseTiltDeg + sin(timeSec * 1.65f + kite.phase) * 7f
        val kx = kite.relX * w + sway
        val ky = contentTop + kite.relY * contentH + bob
        val ks = kite.sizeDp.dp.toPx()

        // Delicate curved manjha string sloping toward the village horizon
        scratchPath.reset()
        val strEndX = kx + 30.dp.toPx()
        val strEndY = groundY + 4.dp.toPx()
        scratchPath.moveTo(kx, ky + ks * 0.20f)
        scratchPath.quadraticTo(
            (kx + strEndX) * 0.5f - 8.dp.toPx() + sway * 0.4f,
            (ky + strEndY) * 0.5f + 6.dp.toPx(),
            strEndX,
            strEndY,
        )
        drawPath(
            path = scratchPath,
            color = (if (lightMode) Color(0xFF334155) else Color.White).copy(alpha = if (isDay) 0.22f else 0.14f),
            style = Stroke(width = 0.65.dp.toPx()),
        )

        // Fluttering live ribbon tail behind bottom tip of kite
        val tailStartX = kx - 3.dp.toPx()
        val tailStartY = ky + ks * 0.44f
        scratchPath.reset()
        scratchPath.moveTo(tailStartX, tailStartY)
        val seg1 = sin(timeSec * 5.0f + kite.phase) * 5.dp.toPx()
        val seg2 = cos(timeSec * 4.2f + kite.phase + 0.9f) * 7.dp.toPx()
        scratchPath.cubicTo(
            tailStartX - 6.dp.toPx() + seg1,
            tailStartY + 9.dp.toPx(),
            tailStartX + 4.dp.toPx() + seg2,
            tailStartY + 18.dp.toPx(),
            tailStartX - 2.dp.toPx() + seg1 * 1.2f,
            tailStartY + 26.dp.toPx(),
        )
        drawPath(
            path = scratchPath,
            color = (if (kite.useSunsetPalette) Color(0xFFFB923C) else Color(0xFFF472B6)).copy(alpha = 0.72f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
        )

        val painter = if (kite.useSunsetPalette) kiteSunsetPainter else kiteGoldPainter
        painter?.let {
            val intrinsic = it.intrinsicSize
            val aspect = if (intrinsic.width > 0f && intrinsic.height > 0f) intrinsic.height / intrinsic.width else 1f
            val kw = ks
            val kh = ks * aspect
            rotate(degrees = tilt, pivot = Offset(kx, ky)) {
                translate(left = kx - kw * 0.5f, top = ky - kh * 0.5f) {
                    with(it) {
                        draw(size = Size(kw, kh), alpha = if (isDay) 0.98f else 0.95f)
                    }
                }
            }
        }
    }

    // 5. Right-aligned clean cutout (371x308): white cow + glowing flame + muggu + Pongal pot + sugarcane
    val stripW = (w * 0.50f).coerceIn(176.dp.toPx(), 214.dp.toPx())
    val stripH = stripW * (308f / 371f)
    val stripLeft = w - stripW - 1.dp.toPx()
    val stripTop = h - stripH + 6.dp.toPx()

    // Live warm pulsing firelight bounce behind the flame between cow and pot (0.550f, 0.750f)
    val flameX = stripLeft + stripW * 0.550f
    val flameY = stripTop + stripH * 0.750f
    val flameFlicker = 0.84f + 0.14f * sin(timeSec * 12.6f) + 0.09f * cos(timeSec * 21.3f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFDE047).copy(alpha = (if (lightMode) 0.24f else 0.42f) * flameFlicker),
                Color(0xFFEA580C).copy(alpha = (if (lightMode) 0.10f else 0.20f) * flameFlicker),
                Color.Transparent,
            ),
            center = Offset(flameX, flameY),
            radius = 38.dp.toPx(),
        ),
        radius = 38.dp.toPx(),
        center = Offset(flameX, flameY),
        blendMode = BlendMode.Plus,
    )

    sankrantiPainter?.let { painter ->
        with(painter) {
            translate(left = stripLeft, top = stripTop) {
                draw(size = Size(stripW, stripH), alpha = 1f)
            }
        }
    }

    // Subtle live flame-lick highlight right over the painted flame tip for extra life
    val flameTipH = 14.dp.toPx() * (0.86f + 0.24f * (0.5f + 0.5f * sin(timeSec * 11.4f)))
    val flameSway = sin(timeSec * 9.5f) * 2.dp.toPx()
    scratchPath.reset()
    scratchPath.moveTo(flameX - 4.5.dp.toPx(), flameY + 4.dp.toPx())
    scratchPath.cubicTo(
        flameX - 4.dp.toPx() + flameSway * 0.4f,
        flameY - flameTipH * 0.45f,
        flameX - 1.5.dp.toPx() + flameSway,
        flameY - flameTipH * 0.85f,
        flameX + flameSway,
        flameY - flameTipH,
    )
    scratchPath.cubicTo(
        flameX + 2.dp.toPx() + flameSway * 0.7f,
        flameY - flameTipH * 0.65f,
        flameX + 4.dp.toPx(),
        flameY - flameTipH * 0.25f,
        flameX + 4.5.dp.toPx(),
        flameY + 4.dp.toPx(),
    )
    scratchPath.close()
    drawPath(
        path = scratchPath,
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, Color(0xFFFDE047).copy(alpha = 0.26f), Color(0xFFFFFBEB).copy(alpha = 0.22f)),
            startY = flameY - flameTipH,
            endY = flameY + 4.dp.toPx(),
        ),
        blendMode = BlendMode.Plus,
    )

    // 6. Soft curling boiling milk steam rising from the overflowing Pongal pot (0.732f, 0.500f)
    val potX = stripLeft + stripW * 0.732f
    val potTopY = stripTop + stripH * 0.495f
    drawSteamWisps(potX, potTopY, timeSec, lightMode)

    // 7. Gentle bottom feather so the muggu & horizon melt seamlessly into the feed below
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                (if (lightMode) Color(0xFFF8FAFC) else Color(0xFF06070B)).copy(alpha = 0.45f),
            ),
            startY = h - 10.dp.toPx(),
            endY = h,
        ),
        size = Size(w, h),
    )

    // 8. Top-left glossy swaying green mango leaves framing the clock corner (zero status-bar artifacts)
    drawMangoLeavesCorner(
        timeSec = timeSec,
        lightMode = lightMode,
        path = scratchPath,
    )
}

private fun DrawScope.drawSankrantiVillageHorizon(
    w: Float,
    groundY: Float,
    timeSec: Float,
    isDay: Boolean,
    lightMode: Boolean,
    path: Path,
) {
    val silhouette = if (lightMode) {
        Color(0xFF1F2937).copy(alpha = 0.26f)
    } else if (isDay) {
        Color(0xFF1A1412).copy(alpha = 0.68f)
    } else {
        Color(0xFF0D0A0B).copy(alpha = 0.84f)
    }

    val horizonY = groundY - 4.dp.toPx()

    // Soft curved distant ground ridge beneath the palms & hut
    path.reset()
    path.moveTo(0f, horizonY + 8.dp.toPx())
    path.cubicTo(w * 0.28f, horizonY - 4.dp.toPx(), w * 0.62f, horizonY - 6.dp.toPx(), w, horizonY + 3.dp.toPx())
    path.lineTo(w, horizonY + 18.dp.toPx())
    path.lineTo(0f, horizonY + 18.dp.toPx())
    path.close()
    drawPath(path = path, color = silhouette.copy(alpha = silhouette.alpha * 0.55f))

    // Cozy thatched village hut perched at center-left
    val hutX = w * 0.56f
    val hutW = 24.dp.toPx()
    val hutH = 14.dp.toPx()
    val roofY = horizonY - hutH * 0.48f
    path.reset()
    path.moveTo(hutX, horizonY + 2.dp.toPx())
    path.lineTo(hutX, roofY)
    path.lineTo(hutX - 3.dp.toPx(), roofY)
    path.lineTo(hutX + hutW * 0.5f, horizonY - hutH)
    path.lineTo(hutX + hutW + 3.dp.toPx(), roofY)
    path.lineTo(hutX + hutW, roofY)
    path.lineTo(hutX + hutW, horizonY + 2.dp.toPx())
    path.close()
    drawPath(path = path, color = silhouette)

    // Warm softly flickering doorway lantern inside the hut
    val doorFlick = 0.75f + 0.25f * sin(timeSec * 3.1f)
    val doorX = hutX + hutW * 0.52f
    val doorY = horizonY - hutH * 0.18f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFFDBA74).copy(alpha = (if (isDay) 0.28f else 0.48f) * doorFlick),
                Color(0xFFEA580C).copy(alpha = 0.12f * doorFlick),
                Color.Transparent,
            ),
            center = Offset(doorX, doorY),
            radius = 7.dp.toPx(),
        ),
        radius = 7.dp.toPx(),
        center = Offset(doorX, doorY),
        blendMode = BlendMode.Plus,
    )
    drawRect(
        color = Color(0xFFFDE68A).copy(alpha = 0.76f * doorFlick),
        topLeft = Offset(doorX - 1.4.dp.toPx(), doorY - 1.8.dp.toPx()),
        size = Size(2.8.dp.toPx(), 3.6.dp.toPx()),
    )

    // 4 gentle coconut palm silhouettes swaying subtly in the harvest breeze
    for (palm in SANKRANTI_PALMS) {
        val baseX = palm.relX * w
        val pH = palm.heightDp.dp.toPx()
        val sway = sin(timeSec * 1.15f + palm.phase) * 1.6.dp.toPx()
        val topX = baseX + palm.leanDp.dp.toPx() + sway
        val topY = horizonY - pH

        // Tapered gracefully curved palm trunk
        path.reset()
        path.moveTo(baseX - 1.6.dp.toPx(), horizonY + 2.dp.toPx())
        path.quadraticTo(
            baseX + palm.leanDp.dp.toPx() * 0.45f - 0.8.dp.toPx(),
            horizonY - pH * 0.52f,
            topX - 0.6.dp.toPx(),
            topY,
        )
        path.lineTo(topX + 0.6.dp.toPx(), topY)
        path.quadraticTo(
            baseX + palm.leanDp.dp.toPx() * 0.45f + 0.8.dp.toPx(),
            horizonY - pH * 0.52f,
            baseX + 1.6.dp.toPx(),
            horizonY + 2.dp.toPx(),
        )
        path.close()
        drawPath(path = path, color = silhouette)

        // 7 arched drooping palm fronds radiating from crown
        for (idx in SANKRANTI_PALM_FROND_ANGLES.indices) {
            val angleDeg = SANKRANTI_PALM_FROND_ANGLES[idx] + sin(timeSec * 1.6f + palm.phase + idx * 0.6f) * 3.0f
            val rad = (angleDeg * PI / 180.0).toFloat()
            val len = (10f + (idx % 3) * 2.5f).dp.toPx() * palm.crownScale
            val endX = topX + cos(rad) * len
            val endY = topY + sin(rad) * len + 3.2.dp.toPx() * palm.crownScale
            val midX = (topX + endX) * 0.5f
            val midY = minOf(topY, endY) - 2.6.dp.toPx() * palm.crownScale

            path.reset()
            path.moveTo(topX, topY)
            path.quadraticTo(midX, midY, endX, endY)
            path.quadraticTo(midX, midY + 2.4.dp.toPx() * palm.crownScale, topX, topY + 0.7.dp.toPx())
            path.close()
            drawPath(path = path, color = silhouette)
        }
    }
}

private fun DrawScope.drawMangoLeavesCorner(
    timeSec: Float,
    lightMode: Boolean,
    path: Path,
) {
    // Layered natural mango leaf cluster anchored cleanly off the top-left edge
    for (leaf in SANKRANTI_MANGO_LEAVES) {
        val ax = leaf.anchorXdp.dp.toPx()
        val ay = leaf.anchorYdp.dp.toPx()
        val len = leaf.lengthDp.dp.toPx()
        val hw = leaf.widthDp.dp.toPx() * 0.5f
        val sway = sin(timeSec * 1.15f + leaf.swayPhase) * 2.2f

        rotate(degrees = leaf.angleDeg + sway, pivot = Offset(ax, ay)) {
            // Subtle shadow offset for layered 3D separation
            path.reset()
            path.moveTo(ax, ay + 2.dp.toPx())
            path.cubicTo(ax + len * 0.28f, ay - hw + 2.dp.toPx(), ax + len * 0.72f, ay - hw * 0.78f + 2.dp.toPx(), ax + len, ay + 2.dp.toPx())
            path.cubicTo(ax + len * 0.72f, ay + hw * 0.78f + 2.dp.toPx(), ax + len * 0.28f, ay + hw + 2.dp.toPx(), ax, ay + 2.dp.toPx())
            path.close()
            drawPath(
                path = path,
                color = Color.Black.copy(alpha = if (lightMode) 0.14f else 0.36f),
            )

            // Main sculpted mango leaf blade
            path.reset()
            path.moveTo(ax, ay)
            path.cubicTo(ax + len * 0.28f, ay - hw, ax + len * 0.72f, ay - hw * 0.72f, ax + len, ay)
            path.cubicTo(ax + len * 0.72f, ay + hw * 0.72f, ax + len * 0.28f, ay + hw, ax, ay)
            path.close()

            val leafBrush = if (leaf.dark) {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0B3B1E), Color(0xFF1F6F30), Color(0xFF4F9A2F)),
                    start = Offset(ax, ay),
                    end = Offset(ax + len, ay + hw * 0.4f),
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF14532D), Color(0xFF4D9F22), Color(0xFFA3D436)),
                    start = Offset(ax, ay - hw * 0.3f),
                    end = Offset(ax + len, ay + hw * 0.3f),
                )
            }
            drawPath(path = path, brush = leafBrush, alpha = if (leaf.dark) 0.90f else 0.94f)

            // Subtle bright morning highlight along the upper blade edge
            path.reset()
            path.moveTo(ax + len * 0.08f, ay - hw * 0.10f)
            path.cubicTo(ax + len * 0.34f, ay - hw * 0.85f, ax + len * 0.68f, ay - hw * 0.62f, ax + len * 0.96f, ay - hw * 0.04f)
            path.quadraticTo(ax + len * 0.48f, ay - hw * 0.16f, ax + len * 0.08f, ay - hw * 0.10f)
            path.close()
            drawPath(
                path = path,
                color = Color(0xFFECFCCB).copy(alpha = if (leaf.dark) 0.09f else 0.22f),
            )

            // Crisp central yellow-green midrib vein
            drawLine(
                color = Color(0xFFD9F99D).copy(alpha = if (leaf.dark) 0.35f else 0.58f),
                start = Offset(ax + len * 0.04f, ay),
                end = Offset(ax + len * 0.94f, ay),
                strokeWidth = 0.85.dp.toPx(),
                cap = StrokeCap.Round,
            )

            // Delicate lateral veins angled gracefully toward the tip
            for (v in 1..4) {
                val vx = ax + len * (0.18f + v * 0.15f)
                val vSpan = hw * (0.68f - v * 0.09f)
                drawLine(
                    color = Color(0xFFBEF264).copy(alpha = if (leaf.dark) 0.16f else 0.26f),
                    start = Offset(vx, ay),
                    end = Offset(vx + len * 0.09f, ay - vSpan),
                    strokeWidth = 0.5.dp.toPx(),
                )
                drawLine(
                    color = Color(0xFFBEF264).copy(alpha = if (leaf.dark) 0.14f else 0.22f),
                    start = Offset(vx, ay),
                    end = Offset(vx + len * 0.09f, ay + vSpan),
                    strokeWidth = 0.5.dp.toPx(),
                )
            }
        }
    }
}

private fun DrawScope.drawSteamWisps(
    originX: Float,
    originY: Float,
    timeSec: Float,
    lightMode: Boolean,
) {
    val baseColor = if (lightMode) Color(0xFF94A3B8) else Color(0xFFF8FAFC)
    for (i in 0..3) {
        val p = ((timeSec * 0.28f + i * 0.25f) % 1f)
        val wy = originY - p * 34.dp.toPx()
        val wx = originX + (i - 1.5f) * 4.dp.toPx() + sin(timeSec * 2.6f + i * 1.7f) * 5.dp.toPx()
        val radius = (6f + p * 12f).dp.toPx()
        val alpha = ((p / 0.25f).coerceIn(0f, 1f)) * (1f - p).pow(1.4f) * (if (lightMode) 0.14f else 0.18f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(baseColor.copy(alpha = alpha), Color.Transparent),
                center = Offset(wx, wy),
                radius = radius,
            ),
            radius = radius,
            center = Offset(wx, wy),
        )
    }
}
