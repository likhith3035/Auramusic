package com.music.bitchord.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings

/** A unique queue or playlist result, so repeating an action restarts its lifetime. */
data class QueueActionNotice(
    val id: Int,
    val message: String,
)

/**
 * Top-center floating capsule pill displaying action feedback with the AuraMusic logo,
 * visible across Browse, Detail, Search, and expanded Now Playing screens.
 */
@Composable
fun QueueActionNoticeHost(
    notice: QueueActionNotice?,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = notice,
        transitionSpec = {
            if (reduceAnimation) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (fadeIn() + slideInVertically { height -> -height / 2 }) togetherWith
                    (fadeOut() + slideOutVertically { height -> -height / 2 })
            }
        },
        contentKey = { it?.id },
        label = "queueActionNotice",
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 12.dp, start = 20.dp, end = 20.dp),
    ) { current ->
        if (current != null) {
            AuraLogoStatusPill(
                message = current.message,
                onDismiss = onDismiss,
            )
        }
    }
}

/**
 * Compact dark glass capsule pill with the AuraMusic emblem and status icon.
 */
@Composable
fun AuraLogoStatusPill(
    message: String,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isAlready = message.contains("already", ignoreCase = true) &&
        !message.contains("added", ignoreCase = true)
    val isFailure = message.contains("failed", ignoreCase = true) ||
        message.contains("couldn't", ignoreCase = true) ||
        message.contains("only the host", ignoreCase = true) ||
        message.contains("full", ignoreCase = true)

    val accent = when {
        isFailure -> Color(0xFFF87171)
        isAlready -> Color(0xFF38BDF8)
        else -> Color(0xFF34D399)
    }
    val statusIcon = when {
        isFailure -> Icons.Rounded.ErrorOutline
        isAlready -> Icons.Rounded.Info
        else -> Icons.Rounded.CheckCircle
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xEE14151E),
        contentColor = Color.White,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
        modifier = modifier
            .widthIn(max = 360.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onDismiss)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape),
                )
            }
            Icon(
                imageVector = statusIcon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
