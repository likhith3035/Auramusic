package com.music.bitchord.ui.components

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.announcements.RemoteAnnouncement
import com.music.bitchord.data.announcements.RemoteAnnouncementParser
import com.music.bitchord.data.announcements.RemoteMaintenanceBanner
import com.music.bitchord.data.settings.AppSettings

// Exact AuraMusic Theme.kt tokens
private val AuraCardSurface = Color(0xFF141416)
private val AuraCardSurfaceHigh = Color(0xFF1C1C1E)
private val AuraCardSurfaceHighest = Color(0xFF262629)
private val AuraCardOutline = Color(0xFF2C2C2E)
private val AuraTextPrimary = Color(0xFFFFFFFF)
private val AuraTextBody = Color(0xFFE5E5EA)
private val AuraTextMuted = Color(0xFF8E8E93)
private val AuraModalCorner = 24.dp

private fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex.trim()))
    } catch (_: Exception) {
        fallback
    }
}

private fun resolveFontFamily(style: String): FontFamily = when (style.lowercase()) {
    "serif" -> FontFamily.Serif
    "script" -> FontFamily.Cursive
    "mono" -> FontFamily.Monospace
    else -> FontFamily.SansSerif
}

private fun resolveLetterSpacing(mode: String): TextUnit = when (mode.lowercase()) {
    "tight" -> (-0.4).sp
    "wide" -> 0.6.sp
    else -> 0.sp
}

private fun buildTextStyle(
    stopsHex: List<String>,
    fallback: Color,
    fontFamily: FontFamily,
    fontSize: Float,
    fontWeight: FontWeight,
    fontStyle: FontStyle = FontStyle.Normal,
    letterSpacing: TextUnit = 0.sp,
    textAlign: TextAlign = TextAlign.Center,
): TextStyle {
    val colors = stopsHex.map { parseHexColor(it, fallback) }
    val lineHeight = (fontSize * 1.24f).sp
    return if (colors.size >= 2) {
        TextStyle(
            brush = Brush.horizontalGradient(colors),
            fontFamily = fontFamily,
            fontSize = fontSize.sp,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            letterSpacing = letterSpacing,
            textAlign = textAlign,
        )
    } else {
        TextStyle(
            color = colors.firstOrNull() ?: fallback,
            fontFamily = fontFamily,
            fontSize = fontSize.sp,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            fontStyle = fontStyle,
            letterSpacing = letterSpacing,
            textAlign = textAlign,
        )
    }
}

@Composable
fun AnnouncementCardDialog(
    card: RemoteAnnouncement,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val maxDialogHeight = (configuration.screenHeightDp * 0.84f).coerceAtLeast(320f).dp
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    // Smooth GPU-friendly entry animation (zero recomposition jank)
    var visible by remember(card.id) { mutableStateOf(reduceAnimation) }
    LaunchedEffect(card.id, reduceAnimation) {
        visible = true
    }
    val animAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceAnimation) 0 else 220, easing = FastOutSlowInEasing),
        label = "cardAlpha",
    )
    val animScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.94f,
        animationSpec = tween(durationMillis = if (reduceAnimation) 0 else 240, easing = FastOutSlowInEasing),
        label = "cardScale",
    )

    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer.takeIf { it != Color.Unspecified } ?: AuraCardSurface
    val outlineColor = MaterialTheme.colorScheme.outline.takeIf { it != Color.Unspecified } ?: AuraCardOutline
    val accent = remember(card.accentColor) { parseHexColor(card.accentColor, Color.White) }
    val secondary = remember(card.secondaryColor) { parseHexColor(card.secondaryColor, accent) }
    val subtitleColor = remember(card.subtitleColor) {
        if (card.subtitleColor.isNotBlank()) parseHexColor(card.subtitleColor, AuraTextMuted) else AuraTextMuted
    }
    val messageColor = remember(card.messageColor) {
        if (card.messageColor.isNotBlank()) parseHexColor(card.messageColor, AuraTextBody) else AuraTextBody
    }
    val ctaTextColor = remember(card.ctaTextColor, accent) {
        if (card.ctaTextColor.isNotBlank()) {
            parseHexColor(card.ctaTextColor, Color.Black)
        } else {
            if (accent.luminance() > 0.52f) Color.Black else Color.White
        }
    }

    val isLeft = card.textAlign == "left"
    val hAlign = if (isLeft) Alignment.Start else Alignment.CenterHorizontally
    val tAlign = if (isLeft) TextAlign.Start else TextAlign.Center
    val mainFont = remember(card.fontStyle) { resolveFontFamily(card.fontStyle) }
    val sigFont = remember(card.signatureFontStyle) { resolveFontFamily(card.signatureFontStyle) }
    val letterSpacing = remember(card.letterSpacing) { resolveLetterSpacing(card.letterSpacing) }
    val titleSize = remember(card.title, card.autoSizeText) {
        RemoteAnnouncementParser.computeAutoTitleSizeSp(card.title, card.autoSizeText)
    }
    val messageSize = remember(card.message, card.autoSizeText) {
        RemoteAnnouncementParser.computeAutoMessageSizeSp(card.message, card.autoSizeText)
    }
    val ctaSize = remember(card.ctaLabel) {
        RemoteAnnouncementParser.computeAutoCtaSizeSp(card.ctaLabel)
    }
    val titleStops = remember(card.titleColor, card.titleColor2, card.titleColor3) {
        RemoteAnnouncementParser.resolveColorStops(card.titleColor, card.titleColor2, card.titleColor3, "#FFFFFF")
    }
    val sigStops = remember(card.signatureColor, card.signatureColor2, card.signatureColor3) {
        RemoteAnnouncementParser.resolveColorStops(card.signatureColor, card.signatureColor2, card.signatureColor3, "#FFFFFF")
    }

    val scrim = card.scrimOpacity.coerceIn(0.15f, 0.96f)
    val imgOpacity = card.imageOpacity.coerceIn(0f, 1f)
    val blurModifier = if (card.imageBlur > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(card.imageBlur.dp)
    } else {
        Modifier
    }

    val cardShape = RoundedCornerShape(AuraModalCorner)
    val useCtaGradient = card.secondaryColor.isNotBlank() && secondary != accent

    Dialog(
        onDismissRequest = { if (card.dismissible) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = card.dismissible,
            dismissOnClickOutside = card.dismissible,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .widthIn(max = 364.dp)
                .heightIn(max = maxDialogHeight)
                .graphicsLayer {
                    alpha = animAlpha
                    scaleX = animScale
                    scaleY = animScale
                },
            shape = cardShape,
            color = surfaceColor,
            border = BorderStroke(1.dp, outlineColor),
            shadowElevation = 18.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(surfaceColor),
            ) {
                if (card.imageUrl.isNotBlank() && card.layout != "hero_top") {
                    AsyncImage(
                        model = card.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .then(blurModifier),
                        alpha = imgOpacity,
                    )
                    val scrimColors = if (card.layout == "festive_poster") {
                        listOf(
                            Color.Black.copy(alpha = scrim * 0.25f),
                            surfaceColor.copy(alpha = scrim * 0.92f),
                            surfaceColor.copy(alpha = 0.98f),
                        )
                    } else {
                        listOf(
                            surfaceColor.copy(alpha = scrim * 0.65f),
                            surfaceColor.copy(alpha = scrim),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Brush.verticalGradient(scrimColors)),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (card.layout == "hero_top") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                                .background(AuraCardSurfaceHigh),
                        ) {
                            if (card.imageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = card.imageUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(blurModifier),
                                    alpha = maxOf(0.85f, imgOpacity),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, surfaceColor),
                                        )
                                    ),
                            )
                        }
                    }

                    val topPad = if (card.layout == "festive_poster") 88.dp else 24.dp

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 22.dp, top = topPad, bottom = 22.dp),
                        horizontalAlignment = hAlign,
                    ) {
                        // Top metadata row: subtle native chip + close button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (card.badge.isNotBlank()) {
                                if (isLeft) Arrangement.SpaceBetween else Arrangement.Center
                            } else {
                                Arrangement.End
                            },
                        ) {
                            if (card.badge.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(AuraCardSurfaceHigh)
                                        .border(1.dp, outlineColor, CircleShape)
                                        .padding(horizontal = 11.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = card.badge,
                                        color = AuraTextBody,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.2.sp,
                                    )
                                }
                            }
                            if (isLeft && card.dismissible) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(AuraCardSurfaceHighest)
                                        .clickable(onClick = onDismiss),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close",
                                        tint = AuraTextMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }

                        // Subtle AuraMusic logo mark when no custom artwork is attached
                        if (card.imageUrl.isBlank() && card.layout != "hero_top") {
                            Spacer(modifier = Modifier.height(14.dp))
                            Image(
                                painter = painterResource(id = R.drawable.ic_logo),
                                contentDescription = "AuraMusic",
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (card.title.isNotBlank()) {
                            Text(
                                text = card.title,
                                style = buildTextStyle(
                                    stopsHex = titleStops,
                                    fallback = AuraTextPrimary,
                                    fontFamily = mainFont,
                                    fontSize = titleSize,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = letterSpacing,
                                    textAlign = tAlign,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (card.subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = card.subtitle,
                                color = subtitleColor,
                                fontFamily = mainFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                textAlign = tAlign,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (card.message.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = card.message,
                                color = messageColor,
                                fontFamily = mainFont,
                                fontSize = messageSize.sp,
                                lineHeight = (messageSize * 1.48f).sp,
                                textAlign = tAlign,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (card.signature.isNotBlank()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = card.signature,
                                style = buildTextStyle(
                                    stopsHex = sigStops,
                                    fallback = AuraTextBody,
                                    fontFamily = sigFont,
                                    fontSize = 13.5f,
                                    fontWeight = FontWeight.Medium,
                                    fontStyle = FontStyle.Italic,
                                    textAlign = tAlign,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        val ctaBgModifier = if (useCtaGradient) {
                            Modifier.background(Brush.horizontalGradient(listOf(accent, secondary)))
                        } else {
                            Modifier.background(accent)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .then(ctaBgModifier)
                                .clickable {
                                    if (card.ctaUrl.isNotBlank()) {
                                        runCatching {
                                            val uri = Uri.parse(card.ctaUrl.trim())
                                            if (uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
                                                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(intent)
                                            }
                                        }
                                    }
                                    if (card.dismissible) onDismiss()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = card.ctaLabel,
                                color = ctaTextColor,
                                fontSize = ctaSize.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        val secondaryLabel = card.secondaryCtaLabel.ifBlank {
                            if (card.dismissible && card.ctaUrl.isNotBlank()) "Not Now" else ""
                        }
                        if (card.dismissible && secondaryLabel.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AuraCardSurfaceHigh)
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = secondaryLabel,
                                    color = AuraTextBody,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Slim, non-blocking remote maintenance strip shown only when enabled from Admin Controls.
 */
@Composable
fun RemoteMaintenanceBannerStrip(
    banner: RemoteMaintenanceBanner,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = AuraCardSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, AuraCardOutline),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = AuraTextBody,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = banner.message,
                color = AuraTextBody,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Dismiss banner",
                tint = AuraTextMuted,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
            )
        }
    }
}
