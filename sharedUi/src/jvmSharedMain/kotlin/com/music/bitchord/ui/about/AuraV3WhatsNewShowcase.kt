package com.music.bitchord.ui.about

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DiscFull
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Metadata for each major release highlight shown in the What's New dialog.
 */
private data class V3FeatureHighlight(
    val title: String,
    val subtitle: String,
    val tag: String,
    val accent: Color,
    val icon: ImageVector,
)

private val V3_FEATURES = listOf(
    V3FeatureHighlight(
        title = "Adaptive Car & Earbuds Sound",
        subtitle = "Auto-tunes Car Bluetooth, TWS earbuds, wired headphones & speaker in 32-bit float with Harmonic Clarity and Sub-Bass Punch.",
        tag = "ADAPTIVE AUDIO",
        accent = Color(0xFF00E5FF),
        icon = Icons.Rounded.GraphicEq,
    ),
    V3FeatureHighlight(
        title = "Pro Dual-Deck DJ Console",
        subtitle = "Redesigned color-coded Deck A & B layout with organized EQ kills, loops, hot cues, key lock, and smooth crossfader control.",
        tag = "DJ CONSOLE",
        accent = Color(0xFFFF3B5C),
        icon = Icons.Rounded.DiscFull,
    ),
    V3FeatureHighlight(
        title = "Round Winter & Christmas Icons",
        subtitle = "Circular snow-globe Winter and Holiday launcher icons that switch smoothly by date and revert cleanly in January.",
        tag = "SEASONAL",
        accent = Color(0xFF38BDF8),
        icon = Icons.Rounded.Palette,
    ),
    V3FeatureHighlight(
        title = "Reliable In-App Updates",
        subtitle = "Upgraded to Android's session-based PackageInstaller with preserved APK downloads and clear install status.",
        tag = "INSTALLER",
        accent = Color(0xFF10B981),
        icon = Icons.Rounded.SystemUpdate,
    ),
    V3FeatureHighlight(
        title = "YouTube Link Audio Player",
        subtitle = "Paste any YouTube or live URL to listen in audio mode with chapter chips, resume memory, and queue integration.",
        tag = "DIRECT LINKS",
        accent = Color(0xFFA78BFA),
        icon = Icons.Rounded.Headphones,
    ),
    V3FeatureHighlight(
        title = "Music Taste Personalization",
        subtitle = "Pick your languages, favorite music directors, and vocalists with similar-creator cascades and live 10s previews.",
        tag = "TASTE ENGINE",
        accent = Color(0xFFF59E0B),
        icon = Icons.Rounded.AutoAwesome,
    ),
)

/**
 * Clean native AuraMusic "What's New" dialog matching the app's Material 3 design system.
 * Uses full-width title hierarchy (no cramped inline tag squishing), per-feature accents,
 * a scrollable body, and a sticky bottom action bar.
 */
@Composable
fun AuraV3WhatsNewShowcase(
    onDismiss: () -> Unit,
    onExploreParty: () -> Unit = onDismiss,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .heightIn(min = 320.dp, max = 660.dp)
            .clip(RoundedCornerShape(26.dp)),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        tonalElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            // Subtle top accent header banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                        ),
                    )
                    .padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Column {
                            Text(
                                text = "What's New in AuraMusic",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Version 3.4.1 • Feature Release",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Scrollable Feature Cards
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                V3_FEATURES.forEach { item ->
                    FeatureCard(item)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Sticky Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = "Got It",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Button(
                    onClick = onExploreParty,
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = "Customize Taste",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

/**
 * Clean feature row with full-width title hierarchy so tags never squish text on narrow phones.
 */
@Composable
private fun FeatureCard(item: V3FeatureHighlight) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
        border = BorderStroke(0.8.dp, item.accent.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(item.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.accent,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(item.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = item.tag,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = item.accent,
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}

/**
 * Dialog wrapper for displaying the major update showcase anywhere in the app.
 */
@Composable
fun AuraV3WhatsNewDialog(
    onDismissRequest: () -> Unit,
    onExploreParty: () -> Unit = onDismissRequest,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.58f))
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            AuraV3WhatsNewShowcase(
                onDismiss = onDismissRequest,
                onExploreParty = onExploreParty,
            )
        }
    }
}
