package com.music.bitchord.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.music.bitchord.BuildConfig
import com.music.bitchord.R
import com.music.bitchord.data.cache.CacheManager
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object AuraFeedbackSupport {

    const val DEVELOPER_EMAIL = "kamilikhith@gmail.com"
    const val GITHUB_REPO_URL = "https://github.com/likhith3035/Auramusic"
    const val GITHUB_NEW_ISSUE_URL = "$GITHUB_REPO_URL/issues/new"
    const val WEBSITE_URL = "https://auramusic-web-psi.vercel.app/"
    const val INSTAGRAM_URL = "https://www.instagram.com/lucky__likhith/"

    /**
     * Pure formatter (unit-testable) for a privacy-safe diagnostics summary.
     * Never includes tokens, cookies, emails, or account credentials.
     */
    internal fun formatDiagnostics(
        versionName: String,
        versionCode: Int,
        manufacturer: String,
        model: String,
        androidRelease: String,
        sdkInt: Int,
        languageTag: String,
        cacheTotal: String,
        cacheBreakdown: String,
    ): String = buildString {
        appendLine("AuraMusic Diagnostics")
        appendLine("---------------------")
        appendLine("App Version: v$versionName (build $versionCode)")
        appendLine("Device: ${manufacturer.trim()} ${model.trim()}".trim())
        appendLine("Android: $androidRelease (API $sdkInt)")
        appendLine("Locale: $languageTag")
        appendLine("Cache Total: $cacheTotal")
        if (cacheBreakdown.isNotBlank()) {
            appendLine("Cache Breakdown: $cacheBreakdown")
        }
    }.trim()

    internal fun buildGitHubIssueUrl(
        title: String,
        body: String,
        labels: String = "",
    ): String {
        val enc = { s: String -> URLEncoder.encode(s, StandardCharsets.UTF_8.name()) }
        return buildString {
            append(GITHUB_NEW_ISSUE_URL)
            append("?title=").append(enc(title))
            append("&body=").append(enc(body))
            if (labels.isNotBlank()) {
                append("&labels=").append(enc(labels))
            }
        }
    }

    suspend fun buildDiagnosticsReport(context: Context): String {
        val snap = runCatching { CacheManager.snapshot(context) }.getOrNull()
        val fmt = CacheManager::formatBytes
        val cacheTotal = if (snap != null) fmt(snap.totalBytes) else "Unknown"
        val breakdown = if (snap != null) {
            buildList {
                add("Audio ${fmt(snap.audioBytes)}")
                add("Canvas ${fmt(snap.canvasBytes)}")
                add("Images ${fmt(snap.imageBytes + snap.remoteArtBytes)}")
                add("Lyrics ${fmt(snap.lyricsBytes)}")
                add("Other ${fmt(snap.otherBytes)}")
            }.joinToString(", ")
        } else {
            ""
        }
        return formatDiagnostics(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            languageTag = Locale.getDefault().toLanguageTag(),
            cacheTotal = cacheTotal,
            cacheBreakdown = breakdown,
        )
    }

    fun openBugReportGitHub(context: Context, diagnostics: String) {
        val body = buildString {
            appendLine("### What happened?")
            appendLine("<!-- Describe the bug briefly -->")
            appendLine()
            appendLine("### Steps to reproduce")
            appendLine("1. ")
            appendLine("2. ")
            appendLine()
            appendLine("### Device & App Info")
            appendLine("```text")
            appendLine(diagnostics)
            appendLine("```")
        }
        val url = buildGitHubIssueUrl(
            title = "[Bug] AuraMusic v${BuildConfig.VERSION_NAME}: ",
            body = body,
            labels = "bug",
        )
        openUrl(context, url)
    }

    fun openFeatureSuggestionGitHub(context: Context) {
        val body = buildString {
            appendLine("### Feature idea")
            appendLine("<!-- What would you like AuraMusic to do? -->")
            appendLine()
            appendLine("### Why would this help?")
            appendLine("<!-- Briefly explain the use case -->")
        }
        val url = buildGitHubIssueUrl(
            title = "[Feature] ",
            body = body,
            labels = "enhancement",
        )
        openUrl(context, url)
    }

    fun openFeedbackEmail(context: Context, diagnostics: String) {
        val subject = "AuraMusic Feedback / Bug (v${BuildConfig.VERSION_NAME})"
        val body = "Describe your bug or suggestion here:\n\n\n---\n$diagnostics"
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$DEVELOPER_EMAIL")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val opened = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened) {
            copyDiagnostics(context, "$DEVELOPER_EMAIL\n\n$body")
            Toast.makeText(
                context,
                context.getString(R.string.no_email_app_copied),
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun copyDiagnostics(context: Context, report: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("AuraMusic Diagnostics", report))
    }

    fun openUrl(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (!opened) {
            Toast.makeText(
                context,
                context.getString(R.string.could_not_open_link),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}

/**
 * Clean dark-glass Support & Community modal matching AuraMusic's design system.
 */
@Composable
fun AuraSupportDialog(
    onDismiss: () -> Unit,
    onOpenWebsite: () -> Unit,
    onOpenInstagram: () -> Unit,
    onOpenGitHub: () -> Unit,
    onEmailDeveloper: () -> Unit,
    onReportBug: () -> Unit,
    onSuggestFeature: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header with AuraMusic logo & close button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.ic_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.support_dialog_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "AuraMusic v${BuildConfig.VERSION_NAME} · by Likhith",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.support_dialog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Direct action pills
                SupportActionTile(
                    icon = Icons.Rounded.BugReport,
                    tint = Color(0xFFEF4444),
                    title = stringResource(R.string.report_bug),
                    subtitle = stringResource(R.string.report_bug_subtitle),
                    onClick = {
                        onDismiss()
                        onReportBug()
                    },
                )
                SupportActionTile(
                    icon = Icons.Rounded.Lightbulb,
                    tint = Color(0xFFF59E0B),
                    title = stringResource(R.string.suggest_feature),
                    subtitle = stringResource(R.string.suggest_feature_subtitle),
                    onClick = {
                        onDismiss()
                        onSuggestFeature()
                    },
                )
                SupportActionTile(
                    icon = Icons.Rounded.Email,
                    tint = Color(0xFF38BDF8),
                    title = stringResource(R.string.email_developer),
                    subtitle = AuraFeedbackSupport.DEVELOPER_EMAIL,
                    onClick = {
                        onDismiss()
                        onEmailDeveloper()
                    },
                )

                Spacer(Modifier.height(2.dp))

                // Community & links strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SupportChipButton(
                        icon = Icons.Rounded.Language,
                        label = stringResource(R.string.support_website),
                        onClick = {
                            onDismiss()
                            onOpenWebsite()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SupportChipButton(
                        icon = Icons.Rounded.Favorite,
                        label = "Instagram",
                        onClick = {
                            onDismiss()
                            onOpenInstagram()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    SupportChipButton(
                        icon = Icons.Rounded.Code,
                        label = "GitHub",
                        onClick = {
                            onDismiss()
                            onOpenGitHub()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportActionTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SupportChipButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
