package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.music.bitchord.ui.haptics.Haptic
import com.music.bitchord.ui.haptics.rememberHaptics

data class InstallSourceOption(
    val id: String,
    val label: String,
    val shortBadge: String,
)

object InstallSourceCatalog {
    val options: List<InstallSourceOption> = listOf(
        InstallSourceOption("github", "GitHub", "GitHub"),
        InstallSourceOption("friend_share", "Shared by a friend", "Friend"),
        InstallSourceOption("telegram_discord", "Telegram / Discord", "Telegram"),
        InstallSourceOption("social_media", "YouTube / Social media", "Social"),
        InstallSourceOption("website_search", "Website / Search", "Web"),
        InstallSourceOption("other", "Other", "Other"),
    )

    fun labelFor(id: String): String =
        options.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }?.label
            ?: id.trim().replace('_', ' ').replaceFirstChar { it.uppercaseChar() }

    fun shortBadgeFor(id: String): String =
        options.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }?.shortBadge
            ?: labelFor(id)
}

/**
 * Smooth inline-expanding source selector shared by Onboarding and the Rating Popup.
 * Avoids Android PopupWindow clipping and IME overlap glitches.
 */
@Composable
fun InlineInstallSourceDropdown(
    selectedId: String,
    onSelect: (String) -> Unit,
    accentColor: Color,
    title: String = "Where did you install from? (Optional)",
    placeholder: String = "Select source — GitHub, Friend share...",
    containerColor: Color = Color(0xFF14151B),
    onBeforeExpand: () -> Unit = {},
) {
    val haptics = rememberHaptics()
    var expanded by remember { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "install_source_chevron",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            expanded -> accentColor
            selectedId.isNotBlank() -> accentColor.copy(alpha = 0.5f)
            else -> Color.White.copy(alpha = 0.16f)
        },
        animationSpec = tween(180),
        label = "install_source_border",
    )
    val selectedLabel = selectedId.takeIf { it.isNotBlank() }?.let(InstallSourceCatalog::labelFor)

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onBeforeExpand()
                        haptics.play(Haptic.Tap)
                        expanded = !expanded
                    }
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.60f),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = selectedLabel ?: placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selectedLabel != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (selectedLabel != null) Color.White else Color.White.copy(alpha = 0.45f),
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse options" else "Expand options",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation),
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    InstallSourceCatalog.options.forEach { option ->
                        val isSelected = selectedId == option.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isSelected) accentColor.copy(alpha = 0.12f) else Color.Transparent,
                                )
                                .clickable {
                                    haptics.play(Haptic.Tap)
                                    onSelect(if (isSelected) "" else option.id)
                                    expanded = false
                                }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.85f),
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
