package com.music.bitchord.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.listentogether.ListenTogether
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.BuildConfig
import com.music.bitchord.R
import com.music.bitchord.data.model.Account
import com.music.bitchord.ui.screens.RowDivider
import com.music.bitchord.ui.screens.SettingsGroup
import com.music.bitchord.ui.screens.SettingsPageTitle
import com.music.bitchord.ui.screens.SettingsRow

@Composable
fun SettingsHubScreen(
    windowWidth: Dp,
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onAccountScrobbling: () -> Unit,
    onNavigate: (SettingsRoute) -> Unit,
    onSources: () -> Unit,
    onEqualizer: () -> Unit,
    onOpenReplay: () -> Unit,
    onAppLanguage: () -> Unit,
    onShowUpdateDialog: (() -> Unit)?,
    contentPadding: PaddingValues,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    searchResultsContent: (@Composable () -> Unit)? = null,
    searchLazyContent: (LazyListScope.() -> Unit)? = null,
    searchPending: Boolean = false,
    onListenTogether: () -> Unit = {},
    onOpenTastePicker: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val scrollState = rememberScrollState()
    val party by ListenTogether.state.collectAsStateWithLifecycle()
    val nothingOsMode by com.music.bitchord.data.settings.AppSettings.nothingOsMode.collectAsStateWithLifecycle()
    val wifiQuality by com.music.bitchord.data.settings.AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val cellularDataSaver by com.music.bitchord.data.settings.AppSettings.cellularDataSaver.collectAsStateWithLifecycle()
    val tastePrefs by com.music.bitchord.data.taste.MusicTasteStore.preferences.collectAsStateWithLifecycle()
    val updateNotice by com.music.bitchord.data.AppUpdateChecker.available.collectAsStateWithLifecycle()
    val accentColor = if (nothingOsMode) com.music.bitchord.ui.theme.NothingThemeTokens.Red else MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = contentPadding.calculateStartPadding(layoutDirection),
                end = contentPadding.calculateEndPadding(layoutDirection),
                top = contentPadding.calculateTopPadding(),
            ),
    ) {
        SettingsPageTitle(stringResource(R.string.settings))

        // Search Field matching AuraMusic / Nothing OS style (pinned during active search)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = stringResource(R.string.settings_search_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (nothingOsMode) com.music.bitchord.ui.theme.NothingThemeTokens.MutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = if (nothingOsMode) com.music.bitchord.ui.theme.NothingThemeTokens.MutedText else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.clear_search),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = if (nothingOsMode) com.music.bitchord.ui.theme.NothingThemeTokens.Surface else MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = if (nothingOsMode) com.music.bitchord.ui.theme.NothingThemeTokens.Surface else MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = if (nothingOsMode) com.music.bitchord.ui.theme.NothingThemeTokens.Border else Color.Transparent,
                ),
            )
        }

        if (searchQuery.isNotBlank()) {
            when {
                searchLazyContent != null -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                    ) {
                        searchLazyContent()
                    }
                }
                searchResultsContent != null -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(bottom = contentPadding.calculateBottomPadding()),
                    ) {
                        Spacer(Modifier.height(6.dp))
                        searchResultsContent()
                    }
                }
                searchPending -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(top = 28.dp),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Text(
                            text = "Searching \"${searchQuery.trim()}\"…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(bottom = contentPadding.calculateBottomPadding()),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        stringResource(R.string.settings_pill_audio_quality) to { onNavigate(SettingsRoute.AUDIO) },
                        stringResource(R.string.settings_pill_appearance) to { onNavigate(SettingsRoute.APPEARANCE) },
                        stringResource(R.string.settings_pill_music_taste) to { onOpenTastePicker?.invoke() ?: onNavigate(SettingsRoute.CONTENT) },
                        stringResource(R.string.settings_pill_downloads_storage) to { onNavigate(SettingsRoute.STORAGE) },
                        stringResource(R.string.settings_pill_about_updates) to { onNavigate(SettingsRoute.ABOUT) },
                    ).forEach { (pillLabel, action) ->
                        Surface(
                            color = if (nothingOsMode) com.music.bitchord.ui.theme.NothingThemeTokens.Surface else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(
                                1.dp,
                                if (nothingOsMode) com.music.bitchord.ui.theme.NothingThemeTokens.Border else Color.Transparent,
                            ),
                            modifier = Modifier.clickable(onClick = action),
                        ) {
                            Text(
                                text = pillLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (nothingOsMode) com.music.bitchord.ui.theme.NothingThemeTokens.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Profile / Account Banner Card
                SettingsGroup {
            if (signedIn) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAccountScrobbling)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val avatarUrl = account?.thumbnailUrl
                    if (avatarUrl != null) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = account?.name ?: stringResource(R.string.youtube_music_account),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = account?.email ?: stringResource(R.string.signed_in),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_manage),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                SettingsRow(
                    icon = Icons.Rounded.Cloud,
                    title = stringResource(R.string.sign_in),
                    subtitle = stringResource(R.string.tap_to_sign_in_google),
                    onClick = onSignIn,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Flagship Listen Together Hero Card
        ListenTogetherHeroCard(
            party = party,
            onClick = onListenTogether,
        )

        Spacer(Modifier.height(4.dp))

        // Primary Category Domain Cards with live current state values
        SettingsGroup(header = stringResource(R.string.settings_hub_audio_title)) {
            SettingsRow(
                icon = Icons.Rounded.GraphicEq,
                title = stringResource(R.string.settings_hub_audio_title),
                subtitle = stringResource(R.string.settings_hub_audio_subtitle),
                value = wifiQuality.name.lowercase().replaceFirstChar { it.uppercase() },
                onClick = { onNavigate(SettingsRoute.AUDIO) },
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.Palette,
                title = stringResource(R.string.settings_hub_appearance_title),
                subtitle = stringResource(R.string.settings_hub_appearance_subtitle),
                value = if (nothingOsMode) {
                    stringResource(R.string.settings_theme_nothing_os)
                } else {
                    stringResource(R.string.settings_theme_liquid_glass)
                },
                onClick = { onNavigate(SettingsRoute.APPEARANCE) },
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = stringResource(R.string.settings_hub_content_title),
                subtitle = if (tastePrefs.tasteConfigured) {
                    stringResource(
                        R.string.settings_music_taste_summary,
                        com.music.bitchord.data.taste.MusicTasteStore.summaryLabel(),
                    )
                } else {
                    stringResource(R.string.settings_hub_content_subtitle)
                },
                onClick = { onNavigate(SettingsRoute.CONTENT) },
            )
        }

        SettingsGroup(header = stringResource(R.string.storage)) {
            SettingsRow(
                icon = Icons.Rounded.Download,
                title = stringResource(R.string.settings_hub_storage_title),
                subtitle = stringResource(R.string.settings_hub_storage_subtitle),
                onClick = { onNavigate(SettingsRoute.STORAGE) },
            )
            RowDivider()
            val saverOnBadge = stringResource(R.string.settings_badge_saver_on)
            SettingsRow(
                icon = Icons.Rounded.Wifi,
                title = stringResource(R.string.settings_hub_network_title),
                subtitle = stringResource(R.string.settings_hub_network_subtitle),
                badge = saverOnBadge.takeIf { cellularDataSaver },
                onClick = { onNavigate(SettingsRoute.NETWORK) },
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.Extension,
                title = stringResource(R.string.settings_hub_sources_title),
                subtitle = stringResource(R.string.settings_hub_sources_subtitle),
                onClick = onSources,
            )
        }

        SettingsGroup(header = stringResource(R.string.advanced_options)) {
            SettingsRow(
                icon = Icons.Rounded.AutoAwesome,
                title = stringResource(R.string.settings_hub_advanced_title),
                subtitle = stringResource(R.string.settings_hub_advanced_subtitle),
                onClick = { onNavigate(SettingsRoute.ADVANCED) },
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.Equalizer,
                title = stringResource(R.string.equalizer),
                subtitle = stringResource(R.string.equalizer_subtitle),
                onClick = onEqualizer,
            )
            RowDivider()
            SettingsRow(
                icon = Icons.Rounded.History,
                title = stringResource(R.string.replay),
                subtitle = stringResource(R.string.replay_subtitle),
                onClick = onOpenReplay,
            )
            RowDivider()
            val savedAppLanguage by com.music.bitchord.data.settings.AppSettings.appLanguage.collectAsStateWithLifecycle()
            val selectedLanguage = com.music.bitchord.ui.utils.AppLocaleManager.activeLanguageCode(
                fallback = java.util.Locale.getDefault().language,
            )
            val appLangTagUsed = savedAppLanguage // Recompose when savedAppLanguage changes
            SettingsRow(
                icon = Icons.Rounded.Language,
                title = stringResource(R.string.app_language),
                subtitle = stringResource(
                    com.music.bitchord.ui.components.languageDisplayNameRes(selectedLanguage),
                ),
                onClick = onAppLanguage,
            )
            RowDivider()
            val updateBadge = stringResource(R.string.settings_badge_update)
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(R.string.settings_about_subtitle),
                value = "v${BuildConfig.VERSION_NAME}",
                badge = updateBadge.takeIf { updateNotice != null },
                onClick = { onNavigate(SettingsRoute.ABOUT) },
            )
        }

        // Developer Credit & Architecture Card
        Spacer(Modifier.height(24.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.40f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                ) {
                    // Header Tag Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                            )
                            Text(
                                text = stringResource(R.string.settings_dev_credit_label),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.2.sp,
                            )
                        }
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "kami likhith",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = stringResource(R.string.settings_dev_credit_role),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.settings_dev_credit_bio),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 18.sp,
                    )

                    Spacer(Modifier.height(14.dp))

                    // Action buttons: Developer Profile + Repository
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) {
                                    runCatching {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://github.com/likhith3035"),
                                        )
                                        context.startActivity(intent)
                                    }
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_dev_button),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) {
                                    runCatching {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse("https://github.com/likhith3035/Auramusic"),
                                        )
                                        context.startActivity(intent)
                                    }
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Code,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_repo_button),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

            Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun ListenTogetherHeroCard(
    party: ListenTogether.State,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inParty = party.inParty
    val connectedCount = party.members.count { it.connected }.takeIf { it > 0 } ?: party.members.size

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        border = BorderStroke(
            width = 1.dp,
            color = if (inParty) {
                Color(0xFF10B981).copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (inParty) {
                            Color(0xFF10B981).copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = if (inParty) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.listen_together),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    if (inParty) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF10B981).copy(alpha = 0.20f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF10B981)),
                                )
                                Text(
                                    text = stringResource(R.string.settings_live_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF10B981),
                                    fontSize = 10.sp,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                val subtitleText = if (inParty && party.code != null) {
                    stringResource(R.string.listen_together_in_party, party.code) +
                        if (connectedCount > 1) {
                            " · " + stringResource(R.string.settings_listeners_count, connectedCount)
                        } else {
                            ""
                        }
                } else {
                    stringResource(R.string.listen_together_subtitle)
                }

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (inParty) {
                    Color(0xFF10B981).copy(alpha = 0.15f)
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (inParty) {
                            stringResource(R.string.settings_party_active)
                        } else {
                            stringResource(R.string.settings_party_join_host)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (inParty) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (inParty) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
