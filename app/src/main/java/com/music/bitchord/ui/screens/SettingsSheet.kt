package com.music.bitchord.ui.screens

import com.music.bitchord.ui.components.AuraDataUsageCard
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.audiofx.AudioEffect
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ScrollState
import com.music.bitchord.data.settings.AppIcon
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.music.bitchord.ui.home.SeasonalHeaderMode
import com.music.bitchord.ui.home.activeSeasonalFestival
import com.music.bitchord.ui.utils.AppIconManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.BlurOff
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Psychology
import com.music.bitchord.data.ai.AuraAccessGate
import com.music.bitchord.data.ai.AuraAiPersona
import com.music.bitchord.ui.screens.settings.AuraAdminPinDialog
import com.music.bitchord.ui.screens.settings.AuraTelemetryPulseSheet
import com.music.bitchord.data.telemetry.AuraTelemetryRepository
import com.music.bitchord.data.AppUpdateChecker
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import com.music.bitchord.data.lyrics.translationLanguageName
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import com.music.bitchord.ui.screens.settings.SettingsRoute
import com.music.bitchord.ui.screens.settings.SettingsTransitions
import com.music.bitchord.ui.screens.settings.SettingsHubScreen
import com.music.bitchord.ui.screens.settings.SettingsSubPageHeader
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import com.music.bitchord.ui.about.AuraChangelogDialog
import com.music.bitchord.ui.about.DeveloperProfileCard
import com.music.bitchord.ui.components.isGlassSupported
import com.music.bitchord.ui.components.languageDisplayNameRes
import com.music.bitchord.ui.components.MessageState
import com.music.bitchord.ui.components.SearchField
import com.music.bitchord.ui.components.thumbnailBorder
import com.music.bitchord.ui.icons.BitChordIcons
import com.music.bitchord.ui.performance.resolvePerformanceRefreshRate
import com.music.bitchord.ui.performance.supportedPerformanceRefreshRates
import com.music.bitchord.data.model.Account
import com.music.bitchord.data.LocalMediaRepository
import com.music.bitchord.data.NerdStats
import com.music.bitchord.data.scrobbling.LastFM
import com.music.bitchord.data.listentogether.ListenTogether
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.OutputPcmMode
import com.music.bitchord.playback.AudioOutputStatus
import com.music.bitchord.data.settings.AutomixPerformanceMode
import com.music.bitchord.R
import com.music.bitchord.data.sources.DeviceCodecs
import com.music.bitchord.data.settings.AudioQuality
import com.music.bitchord.data.settings.DownloadQuality
import com.music.bitchord.data.settings.ThemeMode
import com.music.bitchord.data.stats.Backup
import com.music.bitchord.playback.AudioCache
import com.music.bitchord.ui.player.fullBleedArtworkAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import java.util.Locale

/**
 * Grouped settings, in the shape phones have taught people to expect: inset
 * cards of rows, a leading glyph per row, the current value on the right, and a
 * plain-language footer under any group whose effect isn't obvious from its
 * title. Anything with more than two choices opens a sheet rather than pushing
 * a row of chips into the layout.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    /** The window's width, for the gates that depend on it. */
    windowWidth: Dp,
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onAccountScrobbling: () -> Unit,
    onEqualizer: () -> Unit,
    onOpenReplay: () -> Unit,
    onLyricsSources: () -> Unit,
    onTranslationLanguage: () -> Unit,
    onSources: () -> Unit,
    onListenTogether: () -> Unit,
    onSpotifyCanvasAuth: () -> Unit,
    onAppLanguage: () -> Unit,
    onShowUpdateDialog: (() -> Unit)? = null,
    onAuraAiChat: (() -> Unit)? = null,
    initialRoute: SettingsRoute = SettingsRoute.HUB,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val wifiQuality by AppSettings.audioQualityWifi.collectAsStateWithLifecycle()
    val cellularQuality by AppSettings.audioQualityCellular.collectAsStateWithLifecycle()
    val metered by AppSettings.meteredConnection.collectAsStateWithLifecycle()
    val crossfade by AppSettings.crossfadeSeconds.collectAsStateWithLifecycle()
    val smartFade by AppSettings.smartFadeEnabled.collectAsStateWithLifecycle()
    val automixPerformance by AppSettings.automixPerformanceMode.collectAsStateWithLifecycle()
    val skipSilence by AppSettings.skipSilence.collectAsStateWithLifecycle()
    val dolbyAtmos by AppSettings.dolbyAtmos.collectAsStateWithLifecycle()
    // A property of the hardware, so it is read once rather than remembered
    // against a key that can never change — see [DeviceCodecs.playsDolbyAtmos],
    // which caches the codec-list walk for the life of the process.
    val dolbyAtmosSupported = DeviceCodecs.playsDolbyAtmos
    val spatialAudio by AppSettings.spatialAudio.collectAsStateWithLifecycle()
    val adaptiveOutputAudio by AppSettings.adaptiveOutputAudio.collectAsStateWithLifecycle()
    val adaptiveOutputOverride by AppSettings.adaptiveOutputOverride.collectAsStateWithLifecycle()
    val bitPerfectMode by AppSettings.bitPerfectMode.collectAsStateWithLifecycle()
    val autoSeasonalIcons by AppSettings.autoSeasonalIcons.collectAsStateWithLifecycle()
    val seasonalHeaderMode by AppSettings.seasonalHeaderMode.collectAsStateWithLifecycle()
    val nerdStats by AppSettings.showNerdStats.collectAsStateWithLifecycle()
    val reduceAnimation by AppSettings.reduceAnimation.collectAsStateWithLifecycle()
    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val liquidGlass by AppSettings.liquidGlass.collectAsStateWithLifecycle()
    val liquidGlassSupported = isGlassSupported()
    val lyricsBlur by AppSettings.lyricsBlur.collectAsStateWithLifecycle()
    val animatedCanvas by AppSettings.animatedCanvas.collectAsStateWithLifecycle()
    val canvasOverCellular by AppSettings.canvasOverCellular.collectAsStateWithLifecycle()
    val fullBleedArtwork by AppSettings.fullBleedArtwork.collectAsStateWithLifecycle()
    val liveVisualizerEnabled by AppSettings.liveVisualizerEnabled.collectAsStateWithLifecycle()
    val legacyMeshGradient by AppSettings.legacyMeshGradient.collectAsStateWithLifecycle()
    val syncedLyrics by AppSettings.syncedLyrics.collectAsStateWithLifecycle()
    val lyricsSources by AppSettings.lyricsSources.collectAsStateWithLifecycle()
    val translationLanguage by AppSettings.translationLanguage.collectAsStateWithLifecycle()
    val theme by AppSettings.themeMode.collectAsStateWithLifecycle()
    val nothingOsMode by AppSettings.nothingOsMode.collectAsStateWithLifecycle()
    val currentAppIcon by AppSettings.appIcon.collectAsStateWithLifecycle()
    val sessionId by AppSettings.audioSessionId.collectAsStateWithLifecycle()
    val outputPcmMode by AppSettings.outputPcmMode.collectAsStateWithLifecycle()
    val preferUsbDac by AppSettings.preferUsbDac.collectAsStateWithLifecycle()
    val autoLockBluetooth by AppSettings.autoLockBluetooth.collectAsStateWithLifecycle()
    val loudnessNormalization by AppSettings.loudnessNormalization.collectAsStateWithLifecycle()
    val loudnessOffOnSpeaker by AppSettings.loudnessOffOnSpeaker.collectAsStateWithLifecycle()
    val outputStatus by AudioOutputStatus.current.collectAsStateWithLifecycle()
    val playingFormat by NerdStats.current.collectAsStateWithLifecycle()
    val playingDolbyAtmos = playingFormat?.isDolbyAtmos == true
    val cacheLimitBytes by AppSettings.audioCacheLimitBytes.collectAsStateWithLifecycle()
    val showCacheFolder by AppSettings.showCacheFolder.collectAsStateWithLifecycle()
    val downloadQuality by AppSettings.downloadQuality.collectAsStateWithLifecycle()
    val wifiOnlyDownloads by AppSettings.wifiOnlyDownloads.collectAsStateWithLifecycle()
    val exportDownloads by AppSettings.exportDownloads.collectAsStateWithLifecycle()
    val downloadLikedSongs by AppSettings.downloadLikedSongs.collectAsStateWithLifecycle()
    val stopOnTaskRemoved by AppSettings.stopOnTaskRemoved.collectAsStateWithLifecycle()
    val hideVolumeBar by AppSettings.hideVolumeBar.collectAsStateWithLifecycle()
    val hideSongStatus by AppSettings.hideSongStatus.collectAsStateWithLifecycle()
    val swipeToPlayNext by AppSettings.swipeToPlayNext.collectAsStateWithLifecycle()
    val autoPlayPastedLinks by AppSettings.autoPlayPastedLinks.collectAsStateWithLifecycle()
    val dontRepeatSuggestions by AppSettings.dontRepeatSuggestions.collectAsStateWithLifecycle()
    val fastForwardHoldSpeed by AppSettings.fastForwardHoldSpeed.collectAsStateWithLifecycle()
    val rewindHoldSpeed by AppSettings.rewindHoldSpeed.collectAsStateWithLifecycle()
    val preferMusicOnly by AppSettings.preferMusicOnly.collectAsStateWithLifecycle()
    val hideRecents by AppSettings.hideRecents.collectAsStateWithLifecycle()
    val hideHomeVideos by AppSettings.hideHomeVideos.collectAsStateWithLifecycle()
    val hideTopPicks by AppSettings.hideTopPicks.collectAsStateWithLifecycle()
    val hideHomeMoods by AppSettings.hideHomeMoods.collectAsStateWithLifecycle()
    val squareVideoThumbnails by AppSettings.squareVideoThumbnails.collectAsStateWithLifecycle()
    val glassPerformance by AppSettings.glassPerformance.collectAsStateWithLifecycle()
    val fullBleedDetailArtwork by AppSettings.fullBleedDetailArtwork.collectAsStateWithLifecycle()
    val userPrefersVideoMode by AppSettings.userPrefersVideoMode.collectAsStateWithLifecycle()
    val cellularDataSaver by AppSettings.cellularDataSaver.collectAsStateWithLifecycle()
    val smartVersionAlignment by AppSettings.smartVersionAlignment.collectAsStateWithLifecycle()
    val filterNonMusicAudio by AppSettings.filterNonMusicAudio.collectAsStateWithLifecycle()
    val localMusicFolderUri by AppSettings.localMusicFolderUri.collectAsStateWithLifecycle()
    val newReleaseAlerts by AppSettings.newReleaseAlertsEnabled.collectAsStateWithLifecycle()
    val newReleaseAlertFrequency by AppSettings.newReleaseAlertFrequencyHours.collectAsStateWithLifecycle()
    val highPerformanceMode by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()
    val performanceRefreshRate by AppSettings.performanceRefreshRate.collectAsStateWithLifecycle()
    val currentDisplay = LocalView.current.display
    val supportedRefreshRates = remember(currentDisplay) {
        currentDisplay.supportedPerformanceRefreshRates()
    }
    val selectedPerformanceRefreshRate = remember(currentDisplay, performanceRefreshRate) {
        currentDisplay.resolvePerformanceRefreshRate(performanceRefreshRate)
    }

    LaunchedEffect(selectedPerformanceRefreshRate, performanceRefreshRate) {
        if (selectedPerformanceRefreshRate != performanceRefreshRate) {
            AppSettings.setPerformanceRefreshRate(selectedPerformanceRefreshRate)
        }
    }

    // Scrobbling states
    val lastfmEnabled by AppSettings.lastfmEnabled.collectAsStateWithLifecycle()
    val lastfmUsername by AppSettings.lastfmUsername.collectAsStateWithLifecycle()
    val lastfmSessionKey by AppSettings.lastfmSessionKey.collectAsStateWithLifecycle()
    val lastfmScrobbleEnabled by AppSettings.lastfmScrobbleEnabled.collectAsStateWithLifecycle()
    val lastfmNowPlayingEnabled by AppSettings.lastfmNowPlaying.collectAsStateWithLifecycle()
    val scrobbleMinDuration by AppSettings.scrobbleMinDuration.collectAsStateWithLifecycle()
    val scrobbleDelayPercent by AppSettings.scrobbleDelayPercent.collectAsStateWithLifecycle()
    val scrobbleDelaySeconds by AppSettings.scrobbleDelaySeconds.collectAsStateWithLifecycle()
    val listenBrainzEnabled by AppSettings.listenBrainzEnabled.collectAsStateWithLifecycle()
    val listenBrainzToken by AppSettings.listenBrainzToken.collectAsStateWithLifecycle()

    val replayGenres by AppSettings.replayGenres.collectAsStateWithLifecycle()

    // Read here so the row can say "In a party · ABC123" rather than making
    // somebody open the screen to find out whether they are still in one.
    val party by ListenTogether.state.collectAsStateWithLifecycle()

    // Debounced so typing the first character or a fast word doesn't force synchronous
    // composition of all settings groups during IME keyboard animation.
    var searchQuery by remember { mutableStateOf("") }
    var activeSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            activeSearchQuery = ""
        } else {
            delay(100)
            activeSearchQuery = trimmed
        }
    }
    var picking by remember { mutableStateOf<QualityTarget?>(null) }
    var pickingDownloadQuality by remember { mutableStateOf(false) }
    var pickingAutomixPerformance by remember { mutableStateOf(false) }
    // What the last export or import did, shown on the row that did it rather
    // than as a toast: a backup is the one action here whose outcome nobody can
    // check by looking at the app afterwards. Held per direction, or an import's
    // result reports itself under the word "Export".
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var importStatus by remember { mutableStateOf<String?>(null) }
    var showChangelog by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf(false) }
    var confirmClearSongCache by remember { mutableStateOf(false) }
    var confirmClearAllCaches by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var cacheRefreshTick by remember { mutableStateOf(0) }
    var showPerformanceWarning by remember { mutableStateOf(false) }
    var showPerformanceConfirmation by remember { mutableStateOf(false) }
    val auraAiUnlocked by AppSettings.auraAiUnlocked.collectAsStateWithLifecycle()
    val auraAiPersona by AppSettings.auraAiPersona.collectAsStateWithLifecycle()
    var showAuraUnlockCelebration by remember { mutableStateOf(false) }
    var showCustomApiKeysDialog by remember { mutableStateOf(false) }
    var showAdminPinDialog by remember { mutableStateOf(false) }
    var showTelemetryPulseSheet by remember { mutableStateOf(false) }
    var showTasteEditor by remember { mutableStateOf(false) }
    val startupChimeEnabled by AppSettings.startupChimeEnabled.collectAsStateWithLifecycle()
    val lastBackupTimestampMs by AppSettings.lastBackupTimestampMs.collectAsStateWithLifecycle()
    val tastePrefs by com.music.bitchord.data.taste.MusicTasteStore.preferences.collectAsStateWithLifecycle()
    val backupScope = rememberCoroutineScope()

    val batterySettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        showPerformanceConfirmation = true
    }
    val localMusicFolderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { folder ->
        if (folder == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                folder,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        AppSettings.setLocalMusicFolderUri(folder.toString())
    }

    /**
     * Both halves go through the system document picker rather than a path of
     * this app's own choosing. That is what puts the file somewhere the user can
     * actually find it — Drive, Files, a folder they already back up — and it
     * means neither direction needs a storage permission, since the grant
     * arrives with the document they picked.
     */
    val exportPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { target ->
        if (target == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            exportStatus = Backup.exportTo(context, target).fold(
                onSuccess = { months ->
                    context.getString(R.string.export_succeeded, context.countOfMonths(months))
                },
                onFailure = {
                    context.getString(R.string.export_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    val importPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { source ->
        if (source == null) return@rememberLauncherForActivityResult
        backupScope.launch {
            importStatus = Backup.importFrom(context, source).fold(
                onSuccess = {
                    val base = context.getString(R.string.import_succeeded, context.countOfMonths(it.months), it.from)
                    if (it.localPlaylists > 0) {
                        "$base · ${it.localPlaylists} local playlist${if (it.localPlaylists == 1) "" else "s"}"
                    } else {
                        base
                    }
                },
                onFailure = {
                    context.getString(R.string.import_failed, it.message ?: context.getString(R.string.unknown_error))
                },
            )
        }
    }
    var showListenBrainzTokenDialog by remember { mutableStateOf(false) }
    var showLastfmLoginDialog by remember { mutableStateOf(false) }
    val scrobbleScope = rememberCoroutineScope()

    val version = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0"
    }

    // Made fresh on every pass rather than remembered: it tallies the rows
    // that answered to the query, and that tally has to start from zero each
    // time the query changes.
    val search = SettingsSearch(activeSearchQuery)

    // What is left after a keystroke is a different list, and the offset the
    // last one was scrolled to means nothing in it.
    val scrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    var isFirstSearchComposition by remember { mutableStateOf(true) }
    LaunchedEffect(activeSearchQuery) {
        if (isFirstSearchComposition && activeSearchQuery.isEmpty()) {
            // Skip the initial composition during Activity recreation:
            // rememberSaveable already restored the scroll position.
            isFirstSearchComposition = false
        } else {
            isFirstSearchComposition = false
            scrollState.scrollTo(0)
        }
    }

    LaunchedEffect(Unit) {
        // Quietly pre-warm Render telemetry container in background
        AuraTelemetryRepository.preWarmServer()
    }

    val accountGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search) {
            val accountTitle = stringResource(R.string.account_integrations)
            // What the row opens is the scrobbling screen, so the services it
            // signs into are worth typing at this field even though none of
            // them is named on the row itself.
            row(accountTitle, "scrobbling", "last.fm", "listenbrainz") {
                SettingsRow(
                    icon = Icons.Rounded.Person,
                    title = accountTitle,
                    subtitle = account?.email?.takeIf { it.isNotBlank() }
                        ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                    onClick = onAccountScrobbling,
                )
            }
            // Sits with the account rather than with Playback: a party is up to
            // five signed-in people, and being signed in is the whole of what
            // the row needs before it will do anything.
            val listenTogetherTitle = stringResource(R.string.listen_together)
            row(listenTogetherTitle, "jam", "party", "sync", "friends") {
                SettingsRow(
                    icon = Icons.Rounded.Groups,
                    title = listenTogetherTitle,
                    subtitle = party.code?.let {
                        stringResource(R.string.listen_together_in_party, it)
                    } ?: stringResource(R.string.listen_together_subtitle),
                    badge = (party.members.count { it.connected }.takeIf { it > 0 } ?: party.members.size)
                        .takeIf { party.inParty && it > 1 }?.toString(),
                    onClick = onListenTogether,
                )
            }
        }
    }

    val audioQualityGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.audio_quality)) {
            val sourceTitle = stringResource(R.string.source)
            val sourceSubtitle = stringResource(R.string.sources_subtitle)
            row(sourceTitle, sourceSubtitle, "addon", "lossless") {
                SettingsRow(
                    icon = Icons.Rounded.Extension,
                    title = sourceTitle,
                    subtitle = sourceSubtitle,
                    onClick = onSources,
                )
            }
            val onWifiTitle = stringResource(R.string.on_wifi)
            row(onWifiTitle, "wi-fi", "streaming quality") {
                SettingsRow(
                    icon = Icons.Rounded.Wifi,
                    title = onWifiTitle,
                    badge = stringResource(R.string.in_use).takeIf { metered == false },
                    value = wifiQuality.localizedLabel(),
                    onClick = { picking = QualityTarget.WIFI },
                )
            }
            val onMobileDataTitle = stringResource(R.string.on_mobile_data)
            row(onMobileDataTitle, "cellular", "streaming quality", "data saver") {
                SettingsRow(
                    icon = Icons.Rounded.SignalCellularAlt,
                    title = onMobileDataTitle,
                    subtitle = if (cellularDataSaver) "Overridden by Cellular Data Saver" else null,
                    badge = if (cellularDataSaver) "DATA SAVER ON" else stringResource(R.string.in_use).takeIf { metered == true },
                    value = cellularQuality.localizedLabel(),
                    onClick = { picking = QualityTarget.CELLULAR },
                )
            }
            // Sits with the quality ceilings rather than with Playback: it
            // decides which version of a track gets fetched, the same question
            // the two rows above answer, and not how one is played back.
            //
            // Greyed rather than hidden where the device can't decode E-AC-3.
            // A missing row reads as a feature the app doesn't have; a disabled
            // one with a reason under it is the difference between "BitChord
            // has no Atmos" and "this phone has no Dolby decoder", and only the
            // second is true. The stored preference is left untouched either
            // way — see [AppSettings.dolbyAtmos].
            val dolbyAtmosTitle = stringResource(R.string.dolby_atmos)
            row(dolbyAtmosTitle, "surround", "e-ac-3") {
                SettingsRow(
                    iconPainter = painterResource(R.drawable.ic_dolby_atmos),
                    title = dolbyAtmosTitle,
                    subtitle = stringResource(
                        if (dolbyAtmosSupported) {
                            R.string.dolby_atmos_subtitle
                        } else {
                            R.string.dolby_atmos_unavailable
                        },
                    ),
                    enabled = dolbyAtmosSupported,
                    trailing = {
                        Switch(
                            checked = dolbyAtmos && dolbyAtmosSupported,
                            onCheckedChange = AppSettings::setDolbyAtmos,
                            enabled = dolbyAtmosSupported,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setDolbyAtmos(!dolbyAtmos) },
                )
            }
        }
    }

    val downloadsGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.downloads)) {
            val downloadQualityTitle = stringResource(R.string.download_quality)
            row(downloadQualityTitle, "offline", "lossless") {
                SettingsRow(
                    icon = Icons.Rounded.Download,
                    title = downloadQualityTitle,
                    subtitle = stringResource(R.string.download_quality_subtitle, downloadQuality.perTrack),
                    value = downloadQuality.localizedLabel(),
                    onClick = { pickingDownloadQuality = true },
                )
            }
            // Reads as part of Download quality above it, not as a setting
            // of its own — same treatment as Play animated cover over
            // cellular gets under Animated cover art.
            val downloadWifiOnlyTitle = stringResource(R.string.download_wifi_only)
            row(downloadWifiOnlyTitle, "wi-fi", "cellular", divided = false) {
                SettingsSubRow(
                    title = downloadWifiOnlyTitle,
                    checked = wifiOnlyDownloads,
                    onCheckedChange = AppSettings::setWifiOnlyDownloads,
                    badge = stringResource(R.string.blocking).takeIf { wifiOnlyDownloads && metered == true },
                )
            }
            val exportDownloadsTitle = stringResource(R.string.export_compatible_downloads)
            row(exportDownloadsTitle, "music folder", divided = false) {
                SettingsSubRow(
                    title = exportDownloadsTitle,
                    checked = exportDownloads,
                    onCheckedChange = AppSettings::setExportDownloads,
                    subtitle = "Music/AuraMusic".takeIf { exportDownloads },
                )
            }
            val downloadLikedTitle = stringResource(R.string.download_liked_songs)
            row(downloadLikedTitle, "liked", "favorites", "offline", "automatic", divided = false) {
                SettingsSubRow(
                    title = downloadLikedTitle,
                    checked = downloadLikedSongs,
                    onCheckedChange = AppSettings::setDownloadLikedSongs,
                    subtitle = stringResource(R.string.download_liked_songs_subtitle),
                )
            }
        }
    }

    val networkEconomyGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = "Data Usage & Network Economy") {
            val usageCardTitle = "Data Usage Telemetry"
            row(usageCardTitle, "data", "usage", "network", "consumption", "cellular", "wifi", divided = false) {
                AuraDataUsageCard(nothingOsMode = nothingOsMode)
            }

            val dataSaverTitle = "Cellular Data Saver"
            row(dataSaverTitle, "data saver", "cellular", "bandwidth", "economy") {
                SettingsRow(
                    icon = Icons.Rounded.SignalCellularAlt,
                    title = dataSaverTitle,
                    subtitle = "Automatically steps down to 360p video and studio audio when connected to mobile data",
                    trailing = {
                        Switch(
                            checked = cellularDataSaver,
                            onCheckedChange = AppSettings::setCellularDataSaver,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setCellularDataSaver(!cellularDataSaver) },
                )
            }
        }
    }

    val playbackGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.playback)) {
            val defaultPlaybackModeTitle = "Default playback mode"
            row(defaultPlaybackModeTitle, "video", "audio", "music video", "playback") {
                SettingsRow(
                    icon = Icons.Rounded.SmartDisplay,
                    title = defaultPlaybackModeTitle,
                    subtitle = if (!userPrefersVideoMode) "Studio Audio (Album art & canvas)" else "Video (Synchronized picture)",
                    value = if (!userPrefersVideoMode) "Audio" else "Video",
                    trailing = {
                        Switch(
                            checked = userPrefersVideoMode,
                            onCheckedChange = AppSettings::setUserPrefersVideoMode,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setUserPrefersVideoMode(!userPrefersVideoMode) },
                )
            }
            val pipPopupTitle = "Picture-in-Picture (PiP) popup"
            val enablePipPopup by AppSettings.enablePipPopup.collectAsStateWithLifecycle()
            row(pipPopupTitle, "pip", "picture in picture", "popup", "floating", "video") {
                SettingsRow(
                    icon = Icons.Rounded.SmartDisplay,
                    title = pipPopupTitle,
                    subtitle = if (enablePipPopup) "Shows a floating video window when leaving app" else "Disabled: Pure background audio with no floating popup",
                    trailing = {
                        Switch(
                            checked = enablePipPopup,
                            onCheckedChange = AppSettings::setEnablePipPopup,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setEnablePipPopup(!enablePipPopup) },
                )
            }
            val autoPlayLinksTitle = "Auto-play pasted links"
            row(autoPlayLinksTitle, "youtube", "link", "url", "paste", "clipboard", "playback") {
                SettingsRow(
                    icon = Icons.Rounded.Link,
                    title = autoPlayLinksTitle,
                    subtitle = if (autoPlayPastedLinks) {
                        "Starts playing immediately when you paste a YouTube link"
                    } else {
                        "Shows preview card with chapters and audio match first"
                    },
                    trailing = {
                        Switch(
                            checked = autoPlayPastedLinks,
                            onCheckedChange = AppSettings::setAutoPlayPastedLinks,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setAutoPlayPastedLinks(!autoPlayPastedLinks) },
                )
            }
            val outputPrecisionTitle = stringResource(R.string.output_precision)
            row(outputPrecisionTitle, "pcm", "bit depth", "sample rate", "dac") {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = outputPrecisionTitle,
                    subtitle = buildString {
                        append(outputStatus.sink)
                        append(" · ")
                        append(outputStatus.deviceName)
                        (outputStatus.actualSampleRateHz ?: outputStatus.sampleRatesHz.firstOrNull())
                            ?.let { append(" · ${it / 1000.0} kHz") }
                        append(" · ")
                        append(AudioOutputStatus.encodingLabel(outputStatus))
                    },
                )
                SegmentedControl(
                    options = OutputPcmMode.entries.map(OutputPcmMode::label),
                    selectedIndex = OutputPcmMode.entries.indexOf(outputPcmMode),
                    onSelect = { AppSettings.setOutputPcmMode(OutputPcmMode.entries[it]) },
                    modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val preferUsbDacTitle = stringResource(R.string.prefer_usb_dac)
            row(preferUsbDacTitle, "headphone", "output") {
                SettingsSubRow(
                    title = preferUsbDacTitle,
                    checked = preferUsbDac,
                    onCheckedChange = AppSettings::setPreferUsbDac,
                    badge = stringResource(R.string.connected).takeIf { outputStatus.isUsb },
                )
            }
            val autoLockBluetoothTitle = stringResource(R.string.auto_lock_bluetooth)
            row(autoLockBluetoothTitle, "bluetooth", "output", "speaker") {
                SettingsSubRow(
                    title = autoLockBluetoothTitle,
                    subtitle = stringResource(R.string.auto_lock_bluetooth_subtitle),
                    checked = autoLockBluetooth,
                    onCheckedChange = AppSettings::setAutoLockBluetooth,
                    badge = stringResource(R.string.connected).takeIf { outputStatus.isBluetooth },
                )
            }
            if (android.os.Build.MANUFACTURER.contains("samsung", ignoreCase = true)) {
                val samsungTitle = stringResource(R.string.separate_app_sound_samsung)
                row(samsungTitle, "samsung", "sound", "separate", "reels") {
                    SettingsSubRow(
                        title = samsungTitle,
                        subtitle = stringResource(R.string.separate_app_sound_samsung_subtitle),
                        checked = false,
                        onCheckedChange = {
                            runCatching {
                                val intent = android.content.Intent("com.samsung.android.setting.SEPARATE_APP_SOUND").apply {
                                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                runCatching {
                                    val fallback = android.content.Intent(android.provider.Settings.ACTION_SOUND_SETTINGS).apply {
                                        flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    context.startActivity(fallback)
                                }
                            }
                        },
                        badge = "One UI",
                    )
                }
            }
            val loudnessTitle = stringResource(R.string.loudness_normalization)
            row(loudnessTitle, "loudness", "volume", "normalize", "replaygain", "lufs") {
                SettingsRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = loudnessTitle,
                    subtitle = stringResource(R.string.loudness_normalization_subtitle),
                    trailing = {
                        Switch(
                            checked = loudnessNormalization,
                            onCheckedChange = AppSettings::setLoudnessNormalization,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setLoudnessNormalization(!loudnessNormalization) },
                )
            }
            val loudnessSpeakerTitle = stringResource(R.string.loudness_off_on_speaker)
            row(loudnessSpeakerTitle, "loudness", "speaker", "normalize") {
                SettingsSubRow(
                    title = loudnessSpeakerTitle,
                    checked = loudnessOffOnSpeaker,
                    onCheckedChange = AppSettings::setLoudnessOffOnSpeaker,
                )
            }
            // Automix decides its own length from each pair of tracks —
            // tempo, key, structure — so show a clear dependency note instead of hiding Crossfade.
            val crossfadeTitle = stringResource(R.string.crossfade)
            row(crossfadeTitle, "fade", "gapless", "automix") {
                SliderRow(
                    icon = Icons.Rounded.Waves,
                    title = crossfadeTitle,
                    subtitle = if (smartFade) {
                        "Paused while Automix is enabled"
                    } else {
                        stringResource(R.string.crossfade_subtitle)
                    },
                    value = if (smartFade) "Auto" else if (crossfade == 0) stringResource(R.string.off) else "${crossfade}s",
                    sliderValue = crossfade.toFloat(),
                    onSliderValue = { AppSettings.setCrossfadeSeconds(it.roundToInt()) },
                    valueRange = 0f..12f,
                    steps = 11,
                    enabled = !smartFade,
                )
            }
            val automixTitle = stringResource(R.string.automix)
            row(automixTitle, "crossfade", "smart fade", "mix") {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = automixTitle,
                    subtitle = if (smartFade) {
                        stringResource(R.string.automix_enabled_subtitle)
                    } else {
                        stringResource(R.string.automix_disabled_subtitle)
                    },
                    trailing = {
                        Switch(
                            checked = smartFade,
                            onCheckedChange = AppSettings::setSmartFadeEnabled,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setSmartFadeEnabled(!smartFade) },
                )
            }
            val automixPerformanceTitle = stringResource(R.string.automix_performance)
            row(automixPerformanceTitle, "cpu", "battery") {
                SettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = automixPerformanceTitle,
                    subtitle = stringResource(R.string.automix_performance_subtitle),
                    value = automixPerformance.localizedLabel(),
                    onClick = { pickingAutomixPerformance = true },
                )
            }
            val skipSilenceTitle = stringResource(R.string.skip_silence)
            row(skipSilenceTitle, "silence") {
                SettingsRow(
                    icon = Icons.AutoMirrored.Rounded.VolumeOff,
                    title = skipSilenceTitle,
                    // Silence skipping is Media3's own processor, and
                    // `DefaultAudioSink.configure` appends that processor list
                    // only on its 16-bit branch — the float branch gets the
                    // format converter and nothing else. So on a float track
                    // this switch really does nothing, and the row says so
                    // rather than letting someone toggle it and wonder. The
                    // equaliser is unaffected: it runs upstream of that sink.
                    subtitle = if (outputStatus.actualEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                        stringResource(R.string.skip_silence_float_subtitle)
                    } else {
                        stringResource(R.string.skip_silence_subtitle)
                    },
                    trailing = {
                        Switch(
                            checked = skipSilence,
                            onCheckedChange = AppSettings::setSkipSilence,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setSkipSilence(!skipSilence) },
                )
            }
            val spatialAudioTitle = stringResource(R.string.spatial_audio)
            row(spatialAudioTitle, "surround", "3d") {
                SettingsRow(
                    icon = Icons.Rounded.SurroundSound,
                    title = spatialAudioTitle,
                    // Widening a JOC stream would fight the object-based mix
                    // Dolby has already spatialized, so the service holds this
                    // off for the duration of an Atmos track — see
                    // `PlaybackService.applySpatialAudioEnabled`. Said on the
                    // row because the switch stays where the listener left it,
                    // and a switch reading "on" over an effect that is not
                    // running is the same silent lie the equaliser screen used
                    // to tell.
                    subtitle = if (playingDolbyAtmos) {
                        stringResource(R.string.spatial_audio_atmos_subtitle)
                    } else {
                        stringResource(R.string.spatial_audio_subtitle)
                    },
                    trailing = {
                        Switch(
                            checked = spatialAudio,
                            onCheckedChange = { enabled ->
                                AppSettings.setSpatialAudio(enabled)
                                if (enabled) com.music.bitchord.data.telemetry.AuraAnalytics.trackFeatureUsed("spatial_audio")
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = {
                        val next = !spatialAudio
                        AppSettings.setSpatialAudio(next)
                        if (next) com.music.bitchord.data.telemetry.AuraAnalytics.trackFeatureUsed("spatial_audio")
                    },
                )
            }
            // The system panel is not listed here as well. A device with a
            // Dolby or Dirac panel has something BitChord cannot reproduce and
            // keeps its row — but one level in, at the foot of the equaliser
            // screen, rather than as a second equaliser entry alongside ours.
            val adaptiveOutputTitle = stringResource(R.string.adaptive_output_audio)
            val resolvedAdaptive = com.music.bitchord.playback.audio.AdaptiveAudioClassifier.resolve(
                enabled = adaptiveOutputAudio,
                overrideMode = adaptiveOutputOverride,
                routeKind = outputStatus.routeKind,
                deviceName = outputStatus.deviceName,
                bluetoothCodec = outputStatus.bluetoothTelemetry?.codecName,
                isBitPerfectActive = bitPerfectMode != com.music.bitchord.data.settings.BitPerfectMode.OFF,
            )
            row(adaptiveOutputTitle, "car", "buds", "earbuds", "bluetooth", "clarity", "punch", "bass") {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = adaptiveOutputTitle,
                    subtitle = if (bitPerfectMode != com.music.bitchord.data.settings.BitPerfectMode.OFF) {
                        "Paused while Bit-Perfect DAC mode is active"
                    } else if (!adaptiveOutputAudio) {
                        stringResource(R.string.adaptive_output_audio_subtitle)
                    } else {
                        "Active: ${resolvedAdaptive.profile.displayName} (${outputStatus.deviceName})"
                    },
                    trailing = {
                        Switch(
                            checked = adaptiveOutputAudio,
                            onCheckedChange = { enabled ->
                                AppSettings.setAdaptiveOutputAudio(enabled)
                                if (enabled) com.music.bitchord.data.telemetry.AuraAnalytics.trackFeatureUsed("adaptive_dsp")
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = {
                        val next = !adaptiveOutputAudio
                        AppSettings.setAdaptiveOutputAudio(next)
                        if (next) com.music.bitchord.data.telemetry.AuraAnalytics.trackFeatureUsed("adaptive_dsp")
                    },
                )
                if (adaptiveOutputAudio && bitPerfectMode == com.music.bitchord.data.settings.BitPerfectMode.OFF) {
                    val chipModes = listOf(
                        com.music.bitchord.playback.audio.AdaptiveOutputOverride.AUTO to "Auto",
                        com.music.bitchord.playback.audio.AdaptiveOutputOverride.CAR to "Car",
                        com.music.bitchord.playback.audio.AdaptiveOutputOverride.TWS_EARBUDS to "Buds",
                        com.music.bitchord.playback.audio.AdaptiveOutputOverride.WIRED_STUDIO to "Studio",
                        com.music.bitchord.playback.audio.AdaptiveOutputOverride.SPEAKER to "Speaker",
                    )
                    SegmentedControl(
                        options = chipModes.map { it.second },
                        selectedIndex = chipModes.indexOfFirst { it.first == adaptiveOutputOverride }.coerceAtLeast(0),
                        onSelect = {
                            AppSettings.setAdaptiveOutputOverride(chipModes[it].first)
                            com.music.bitchord.data.telemetry.AuraAnalytics.trackFeatureUsed("adaptive_dsp")
                        },
                        modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                    )
                }
            }
            val equalizerTitle = stringResource(R.string.equalizer)
            row(equalizerTitle, "eq", "bass", "treble") {
                SettingsRow(
                    icon = Icons.Rounded.Tune,
                    title = equalizerTitle,
                    subtitle = stringResource(R.string.equalizer_subtitle),
                    onClick = onEqualizer,
                )
            }

            val ffOptions = listOf("1.25×", "1.5×", "1.75×", "2.0×", "2.5×", "3.0×")
            val ffValues = listOf(1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
            val ffIndex = ffValues.indexOf(fastForwardHoldSpeed).let { if (it >= 0) it else 3 }
            val ffHoldTitle = stringResource(R.string.fast_forward_hold_speed)
            row(ffHoldTitle, "speed", "fast forward", "hold", "2x", "seek") {
                SettingsRow(
                    icon = Icons.Rounded.FastForward,
                    title = ffHoldTitle,
                    subtitle = stringResource(R.string.fast_forward_hold_speed_subtitle),
                )
                SegmentedControl(
                    options = ffOptions,
                    selectedIndex = ffIndex,
                    onSelect = { AppSettings.setFastForwardHoldSpeed(ffValues[it]) },
                    modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }

            val rwOptions = listOf("0.5× Slow", "0.75× Slow", "Rewind Scrub")
            val rwValues = listOf(0.5f, 0.75f, 0.0f)
            val rwIndex = rwValues.indexOf(rewindHoldSpeed).let { if (it >= 0) it else 0 }
            val rwHoldTitle = stringResource(R.string.rewind_hold_action)
            row(rwHoldTitle, "rewind", "slow motion", "hold", "0.5x", "scrub") {
                SettingsRow(
                    icon = Icons.Rounded.FastRewind,
                    title = rwHoldTitle,
                    subtitle = stringResource(R.string.rewind_hold_action_subtitle),
                )
                SegmentedControl(
                    options = rwOptions,
                    selectedIndex = rwIndex,
                    onSelect = { AppSettings.setRewindHoldSpeed(rwValues[it]) },
                    modifier = Modifier.padding(start = TEXT_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
        }
    }

    val contentPreferencesGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.content_preferences)) {
            val tasteTitle = "Music taste & languages"
            row(tasteTitle, "taste", "language", "singer", "music director", "composer", "personalized", "recommendations") {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = tasteTitle,
                    subtitle = if (tastePrefs.tasteConfigured) {
                        com.music.bitchord.data.taste.MusicTasteStore.summaryLabel()
                    } else {
                        "Choose music languages, singers, and music directors"
                    },
                    onClick = { showTasteEditor = true },
                )
            }
            if (tastePrefs.selectedArtists.isNotEmpty()) {
                val autoFollowTitle = "Auto-follow picked artists on YouTube Music"
                row(autoFollowTitle, "subscribe", "follow", "taste", "artists", divided = false) {
                    SettingsSubRow(
                        title = autoFollowTitle,
                        subtitle = "Syncs ${tastePrefs.selectedArtists.size} picked channels when signed in",
                        checked = tastePrefs.autoSubscribeOnSignIn,
                        onCheckedChange = {
                            com.music.bitchord.data.taste.MusicTasteStore.setAutoSubscribeOnSignIn(it)
                        },
                    )
                }
            }
            val preferMusicOnlyTitle = stringResource(R.string.prefer_music_only)
            row(preferMusicOnlyTitle, "video", "audio", "music video", "convert", "song") {
                SettingsRow(
                    icon = Icons.Rounded.MusicOff,
                    title = preferMusicOnlyTitle,
                    subtitle = stringResource(R.string.prefer_music_only_subtitle),
                    trailing = {
                        Switch(
                            checked = preferMusicOnly,
                            onCheckedChange = AppSettings::setPreferMusicOnly,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setPreferMusicOnly(!preferMusicOnly) },
                )
            }
            val hideRecentsTitle = stringResource(R.string.hide_recents)
            row(hideRecentsTitle, "recents", "recent", "history", "feed", "home") {
                SettingsRow(
                    icon = Icons.Rounded.MotionPhotosOff,
                    title = hideRecentsTitle,
                    trailing = {
                        Switch(
                            checked = hideRecents,
                            onCheckedChange = AppSettings::setHideRecents,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setHideRecents(!hideRecents) },
                )
            }
            val hideHomeVideosTitle = stringResource(R.string.hide_home_videos)
            row(hideHomeVideosTitle, "video", "music video", "feed", "home") {
                SettingsRow(
                    icon = Icons.Rounded.MotionPhotosOff,
                    title = hideHomeVideosTitle,
                    subtitle = stringResource(R.string.hide_home_videos_subtitle),
                    trailing = {
                        Switch(
                            checked = hideHomeVideos,
                            onCheckedChange = AppSettings::setHideHomeVideos,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setHideHomeVideos(!hideHomeVideos) },
                )
            }
            val hideTopPicksTitle = stringResource(R.string.hide_top_picks)
            row(hideTopPicksTitle, "top picks", "recommendations", "feed", "home") {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = hideTopPicksTitle,
                    trailing = {
                        Switch(
                            checked = hideTopPicks,
                            onCheckedChange = AppSettings::setHideTopPicks,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setHideTopPicks(!hideTopPicks) },
                )
            }
            val hideHomeMoodsTitle = stringResource(R.string.hide_home_moods)
            row(hideHomeMoodsTitle, "mood", "moods", "find your mood", "feed", "home") {
                SettingsRow(
                    icon = Icons.Rounded.Star,
                    title = hideHomeMoodsTitle,
                    trailing = {
                        Switch(
                            checked = hideHomeMoods,
                            onCheckedChange = AppSettings::setHideHomeMoods,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setHideHomeMoods(!hideHomeMoods) },
                )
            }
            val squareVideoThumbnailsTitle = stringResource(R.string.square_video_thumbnails)
            row(squareVideoThumbnailsTitle, "video", "thumbnail", "cover", "artwork", "player") {
                SettingsRow(
                    icon = Icons.Rounded.Apps,
                    title = squareVideoThumbnailsTitle,
                    subtitle = stringResource(R.string.square_video_thumbnails_subtitle),
                    trailing = {
                        Switch(
                            checked = squareVideoThumbnails,
                            onCheckedChange = AppSettings::setSquareVideoThumbnails,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setSquareVideoThumbnails(!squareVideoThumbnails) },
                )
            }
        }
    }

    val appearanceGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.appearance)) {
            val themeTitle = stringResource(R.string.theme)
            row(themeTitle, "dark mode", "light mode") {
                SettingsRow(icon = Icons.Rounded.Brightness4, title = themeTitle)
                SegmentedControl(
                    options = ThemeMode.entries.map { it.localizedLabel() },
                    selectedIndex = ThemeMode.entries.indexOf(theme),
                    onSelect = { AppSettings.setThemeMode(ThemeMode.entries[it]) },
                    modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
                )
            }
            val appIconTitle = stringResource(R.string.app_icon)
            row(appIconTitle, "icon", "launcher", "logo", "glass", "custom icon", "obsidian", "azure") {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = appIconTitle,
                    subtitle = stringResource(R.string.app_icon_subtitle),
                    value = stringResource(currentAppIcon.titleRes),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = ROW_INSET, end = ROW_INSET, bottom = 16.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIcon.entries.forEach { icon ->
                        val isSelected = icon == currentAppIcon
                        val haptic = LocalHapticFeedback.current

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(88.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    },
                                )
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        AppIconManager.setAppIcon(context, icon)
                                        if (icon.isSeasonal) {
                                            com.music.bitchord.data.telemetry.AuraAnalytics.trackFeatureUsed("seasonal_icon")
                                        }
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.app_icon_updated, context.getString(icon.titleRes)),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                                .padding(8.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(60.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.foundation.Image(
                                    painter = painterResource(icon.previewRes),
                                    contentDescription = stringResource(icon.titleRes),
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(if (icon.isRoundOnly) CircleShape else RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(icon.titleRes),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                SettingsSubRow(
                    title = stringResource(R.string.auto_seasonal_icons),
                    subtitle = stringResource(R.string.auto_seasonal_icons_subtitle),
                    checked = autoSeasonalIcons,
                    onCheckedChange = { enabled ->
                        AppSettings.setAutoSeasonalIcons(enabled)
                        AppIconManager.syncSeasonalIconIfNeeded(context)
                    },
                    badge = if (AppIconManager.currentSeasonalIcon() != null) "Active" else null,
                )
                val activeMode = SeasonalHeaderMode.fromKey(seasonalHeaderMode)
                val activeFest = activeSeasonalFestival(seasonalHeaderMode)
                var seasonalPreviewUnlocked by remember { mutableStateOf(false) }
                var pendingSeasonalMode by remember { mutableStateOf<SeasonalHeaderMode?>(null) }
                var seasonalPassInput by remember { mutableStateOf("") }
                var seasonalPassError by remember { mutableStateOf(false) }
                val visibleModes = remember(seasonalPreviewUnlocked) {
                    if (seasonalPreviewUnlocked) SeasonalHeaderMode.entries
                    else listOf(SeasonalHeaderMode.AUTO, SeasonalHeaderMode.OFF)
                }

                if (pendingSeasonalMode != null) {
                    AlertDialog(
                        onDismissRequest = {
                            pendingSeasonalMode = null
                            seasonalPassInput = ""
                            seasonalPassError = false
                        },
                        icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        title = { Text("Enter Preview Passcode") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Manual festival preview is protected. Auto runs on Dec 31–Jan 2 & Jan 13–16.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = seasonalPassInput,
                                    onValueChange = {
                                        seasonalPassInput = it.filter(Char::isDigit).take(8)
                                        seasonalPassError = false
                                    },
                                    label = { Text("Passcode") },
                                    singleLine = true,
                                    isError = seasonalPassError,
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                )
                                if (seasonalPassError) {
                                    Text(
                                        text = "Incorrect passcode",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    if (seasonalPassInput.trim() == "3035") {
                                        seasonalPreviewUnlocked = true
                                        val target = pendingSeasonalMode
                                        if (target != null && target != SeasonalHeaderMode.AUTO && target != SeasonalHeaderMode.OFF) {
                                            AppSettings.setSeasonalHeaderMode(target.key)
                                        }
                                        pendingSeasonalMode = null
                                        seasonalPassInput = ""
                                        seasonalPassError = false
                                    } else {
                                        seasonalPassError = true
                                    }
                                },
                            ) {
                                Text("Unlock")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    pendingSeasonalMode = null
                                    seasonalPassInput = ""
                                    seasonalPassError = false
                                },
                            ) {
                                Text("Cancel")
                            }
                        },
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Seasonal Home Header",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (activeFest != null) {
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = activeFest.accentEnd.copy(alpha = 0.20f),
                            ) {
                                Text(
                                    text = activeFest.displayTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeFest.accentEnd,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Live animations on Home sky · Auto runs Dec 31–Jan 2 & Jan 13–16",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(visibleModes) { mode ->
                            val selected = mode == activeMode
                            Surface(
                                shape = RoundedCornerShape(percent = 50),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                    },
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(percent = 50))
                                    .clickable { AppSettings.setSeasonalHeaderMode(mode.key) },
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                        if (!seasonalPreviewUnlocked) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(percent = 50),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(percent = 50))
                                        .clickable { pendingSeasonalMode = SeasonalHeaderMode.NEW_YEAR },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Unlock festival preview",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = "Preview",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (com.music.bitchord.BuildConfig.DEBUG) {
                    val remaining = com.music.bitchord.data.announcements.RemoteAnnouncementsManager.popupsRemainingToday(context)
                    val maxDaily = com.music.bitchord.data.announcements.RemoteAnnouncementsManager.MAX_DAILY_POPUPS
                    SettingsRow(
                        icon = Icons.Rounded.Refresh,
                        title = "Reset Seen Remote Cards",
                        subtitle = "Debug only · $remaining of $maxDaily popups left today",
                        onClick = {
                            com.music.bitchord.data.announcements.RemoteAnnouncementsManager.resetSeenAndRefresh(context)
                            android.widget.Toast.makeText(context, "Reset! $maxDaily of $maxDaily popups ready.", android.widget.Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
            val nothingOsTitle = stringResource(R.string.nothing_os_mode)
            row(nothingOsTitle, "nothing", "glyph", "oled", "pitch black") {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = nothingOsTitle,
                    subtitle = stringResource(R.string.nothing_os_mode_subtitle),
                    trailing = {
                        Switch(
                            checked = nothingOsMode,
                            onCheckedChange = AppSettings::setNothingOsMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = Color(0xFFD71921),
                                checkedBorderColor = Color(0xFFD71921),
                            ),
                        )
                    },
                    onClick = { AppSettings.setNothingOsMode(!nothingOsMode) },
                )
            }
            val reduceAnimationTitle = stringResource(R.string.reduce_animation)
            row(reduceAnimationTitle, "motion") {
                SettingsRow(
                    icon = Icons.Rounded.MotionPhotosOff,
                    title = reduceAnimationTitle,
                    subtitle = stringResource(R.string.reduce_animation_subtitle),
                    trailing = {
                        Switch(
                            checked = reduceAnimation,
                            onCheckedChange = AppSettings::setReduceAnimation,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setReduceAnimation(!reduceAnimation) },
                )
            }
            val reduceDynamicBlurTitle = stringResource(R.string.reduce_dynamic_blur)
            row(reduceDynamicBlurTitle, "blur", "performance") {
                SettingsRow(
                    icon = Icons.Rounded.BlurOff,
                    title = reduceDynamicBlurTitle,
                    subtitle = stringResource(R.string.reduce_dynamic_blur_subtitle),
                    trailing = {
                        Switch(
                            checked = reduceDynamicBlur,
                            onCheckedChange = AppSettings::setReduceDynamicBlur,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setReduceDynamicBlur(!reduceDynamicBlur) },
                )
            }
            val liquidGlassTitle = stringResource(R.string.liquid_glass)
            row(liquidGlassTitle, "glass", "blur") {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = liquidGlassTitle,
                    subtitle = stringResource(
                        if (liquidGlassSupported) {
                            R.string.liquid_glass_subtitle
                        } else {
                            R.string.liquid_glass_unavailable
                        },
                    ),
                    enabled = liquidGlassSupported,
                    trailing = {
                        Switch(
                            checked = liquidGlass,
                            onCheckedChange = AppSettings::setLiquidGlass,
                            enabled = liquidGlassSupported,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setLiquidGlass(!liquidGlass) },
                )
            }
            if (liquidGlass && liquidGlassSupported) {
                val glassPerformanceTitle = stringResource(R.string.glass_performance)
                row(glassPerformanceTitle, "glass", "performance", "refraction", "frosted", "lag", divided = false) {
                    SettingsSubRow(
                        title = glassPerformanceTitle,
                        checked = glassPerformance,
                        onCheckedChange = AppSettings::setGlassPerformance,
                    )
                }
            }
            // Left out where the player won't honour it: a window too wide for
            // the player to fill and too narrow to stand a page beside it keeps
            // the sleeve either way. A docked pane is a phone's width, so it does
            // honour it — see [fullBleedArtworkAvailable].
            if (fullBleedArtworkAvailable(windowWidth)) {
                val fullScreenCoverArtTitle = stringResource(R.string.full_screen_cover_art)
                row(fullScreenCoverArtTitle, "artwork", "player") {
                    SettingsRow(
                        icon = Icons.Rounded.Fullscreen,
                        title = fullScreenCoverArtTitle,
                        subtitle = stringResource(R.string.full_screen_cover_art_subtitle),
                        trailing = {
                            Switch(
                                checked = fullBleedArtwork,
                                onCheckedChange = AppSettings::setFullBleedArtwork,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    checkedBorderColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        },
                        onClick = { AppSettings.setFullBleedArtwork(!fullBleedArtwork) },
                    )
                }
            }
            val liveVisualizerTitle = "Live spectrum visualizer"
            row(liveVisualizerTitle, "visualizer", "spectrum", "equalizer", "player", "artwork") {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = liveVisualizerTitle,
                    subtitle = "Dot-matrix frequency bars over the player sleeve while playing",
                    trailing = {
                        Switch(
                            checked = liveVisualizerEnabled,
                            onCheckedChange = AppSettings::setLiveVisualizerEnabled,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setLiveVisualizerEnabled(!liveVisualizerEnabled) },
                )
            }
            val fullScreenDetailCoverTitle = stringResource(R.string.full_screen_detail_cover)
            row(fullScreenDetailCoverTitle, "artwork", "album", "playlist", "cover") {
                SettingsRow(
                    icon = Icons.Rounded.Fullscreen,
                    title = fullScreenDetailCoverTitle,
                    subtitle = stringResource(R.string.full_screen_detail_cover_subtitle),
                    trailing = {
                        Switch(
                            checked = fullBleedDetailArtwork,
                            onCheckedChange = AppSettings::setFullBleedDetailArtwork,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setFullBleedDetailArtwork(!fullBleedDetailArtwork) },
                )
            }
            val legacyMeshGradientTitle = stringResource(R.string.legacy_mesh_gradient)
            row(legacyMeshGradientTitle, "background", "player") {
                SettingsRow(
                    icon = Icons.Rounded.Gradient,
                    title = legacyMeshGradientTitle,
                    subtitle = stringResource(R.string.legacy_mesh_gradient_subtitle),
                    trailing = {
                        Switch(
                            checked = legacyMeshGradient,
                            onCheckedChange = AppSettings::setLegacyMeshGradient,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setLegacyMeshGradient(!legacyMeshGradient) },
                )
            }
            row("Startup chime", "chime", "sound", "intro", "splash", "launch", "audio cue") {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Startup chime",
                    subtitle = "Play soft harmonic chime and haptic tick on cold launch",
                    trailing = {
                        Switch(
                            checked = startupChimeEnabled,
                            onCheckedChange = AppSettings::setStartupChimeEnabled,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setStartupChimeEnabled(!startupChimeEnabled) },
                )
            }
            val animatedCoverArtTitle = stringResource(R.string.animated_cover_art)
            // Carries the keywords of the rows that only appear once it is on,
            // so searching "spotify" with animated covers switched off turns up
            // the switch that brings the Spotify row back rather than nothing.
            row(animatedCoverArtTitle, "canvas", "video", "spotify") {
                SettingsRow(
                    icon = Icons.Rounded.Animation,
                    title = animatedCoverArtTitle,
                    subtitle = stringResource(R.string.animated_cover_art_subtitle),
                    trailing = {
                        Switch(
                            checked = animatedCanvas,
                            onCheckedChange = AppSettings::setAnimatedCanvas,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setAnimatedCanvas(!animatedCanvas) },
                )
            }
            // Reads as part of the Animated cover art option above it, not
            // as a separate setting. Nothing to narrow while the clip itself
            // is off. Defaults to off: a clip loops for as long as its track
            // plays, so on cellular this is not a one-time video cost but
            // that cost repeated on every loop — see AppSettings.canvasOverCellular.
            if (animatedCanvas) {
                val coverCellularTitle = stringResource(R.string.animated_cover_cellular)
                row(coverCellularTitle, "canvas", "cellular", divided = false) {
                    SettingsSubRow(
                        title = coverCellularTitle,
                        checked = canvasOverCellular,
                        onCheckedChange = AppSettings::setCanvasOverCellular,
                    )
                }
                val spotifyCanvasTitle = stringResource(R.string.integrate_spotify_canvas)
                row(spotifyCanvasTitle, "spotify", "canvas", divided = false) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onSpotifyCanvasAuth)
                            .padding(start = ROW_INSET, end = ROW_INSET, top = 4.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = spotifyCanvasTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Chevron()
                    }
                }
            }
            val syncedLyricsTitle = stringResource(R.string.synced_lyrics)
            // Same reasoning as Animated cover art above: the lyrics source and
            // translation rows are only here while this is on.
            row(syncedLyricsTitle, "lyrics", "translation", "lrclib", "musixmatch") {
                SettingsRow(
                    icon = Icons.AutoMirrored.Rounded.Notes,
                    title = syncedLyricsTitle,
                    subtitle = stringResource(R.string.synced_lyrics_subtitle),
                    trailing = {
                        Switch(
                            checked = syncedLyrics,
                            onCheckedChange = AppSettings::setSyncedLyrics,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setSyncedLyrics(!syncedLyrics) },
                )
            }
            // Nothing to choose between while the feature is off, and the
            // sources are third-party services being reached on the user's
            // connection — which is the part worth being able to narrow.
            if (syncedLyrics) {
                val lyricsBlurTitle = stringResource(R.string.blur_unfocused_lyrics)
                row(lyricsBlurTitle, "lyrics", "blur") {
                    SettingsRow(
                        icon = Icons.Rounded.BlurOn,
                        title = lyricsBlurTitle,
                        subtitle = stringResource(R.string.blur_unfocused_lyrics_subtitle),
                        trailing = {
                            Switch(
                                checked = lyricsBlur,
                                onCheckedChange = AppSettings::setLyricsBlur,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    checkedBorderColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        },
                        onClick = { AppSettings.setLyricsBlur(!lyricsBlur) },
                    )
                }
                val lyricsSourcesTitle = stringResource(R.string.lyrics_sources)
                row(lyricsSourcesTitle, "lyrics", "lrclib", "musixmatch") {
                    SettingsRow(
                        icon = Icons.Rounded.Language,
                        title = lyricsSourcesTitle,
                        subtitle = lyricsSources
                            .sortedBy { it.ordinal }
                            .joinToString(", ") { it.label }
                            .ifEmpty { stringResource(R.string.no_lyrics_sources_enabled) },
                        trailing = { Chevron() },
                        onClick = onLyricsSources,
                    )
                }
                val bilingualLyrics by AppSettings.bilingualLyrics.collectAsStateWithLifecycle()
                val translationLanguageTitle = stringResource(R.string.translation_language)
                row(translationLanguageTitle, "lyrics", "translate") {
                    SettingsRow(
                        icon = Icons.Rounded.Translate,
                        title = translationLanguageTitle,
                        subtitle = if (translationLanguage.isBlank()) {
                            stringResource(R.string.translation_language_subtitle)
                        } else {
                            translationLanguageName(
                                translationLanguage,
                                com.music.bitchord.ui.utils.AppLocaleManager.activeLocale(
                                    AppSettings.appLanguage.collectAsStateWithLifecycle().value,
                                ),
                            )
                        },
                        trailing = { Chevron() },
                        onClick = onTranslationLanguage,
                    )
                }
                val bilingualLyricsTitle = stringResource(R.string.bilingual_lyrics)
                row(bilingualLyricsTitle, "lyrics", "bilingual", "dual", "translation") {
                    SettingsRow(
                        icon = Icons.Rounded.Translate,
                        title = bilingualLyricsTitle,
                        subtitle = stringResource(R.string.bilingual_lyrics_subtitle),
                        trailing = {
                            Switch(
                                checked = bilingualLyrics,
                                onCheckedChange = AppSettings::setBilingualLyrics,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    checkedBorderColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        },
                        onClick = { AppSettings.setBilingualLyrics(!bilingualLyrics) },
                    )
                }
            }
        }
    }

    val performanceGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.performance)) {
            val highPerformanceModeTitle = stringResource(R.string.high_performance_mode)
            row(highPerformanceModeTitle, "frame rate", "refresh rate", "hz", "battery", "smooth") {
                SettingsRow(
                    icon = BitChordIcons.Performance,
                    title = highPerformanceModeTitle,
                    subtitle = if (highPerformanceMode) {
                        stringResource(R.string.high_performance_active, selectedPerformanceRefreshRate)
                    } else {
                        stringResource(R.string.high_performance_subtitle)
                    },
                    trailing = {
                        Switch(
                            checked = highPerformanceMode,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    showPerformanceWarning = true
                                } else {
                                    AppSettings.setHighPerformanceMode(false)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = {
                        if (highPerformanceMode) {
                            AppSettings.setHighPerformanceMode(false)
                        } else {
                            showPerformanceWarning = true
                        }
                    },
                )
            }
            if (highPerformanceMode) {
                val refreshRateTitle = stringResource(R.string.refresh_rate)
                row(refreshRateTitle, "hz", "frame rate") {
                    SettingsRow(
                        icon = BitChordIcons.FrameRate,
                        title = refreshRateTitle,
                    )
                    SegmentedControl(
                        options = supportedRefreshRates.map { "$it Hz" },
                        selectedIndex = supportedRefreshRates.indexOf(selectedPerformanceRefreshRate),
                        onSelect = { index ->
                            AppSettings.setPerformanceRefreshRate(supportedRefreshRates[index])
                        },
                        modifier = Modifier.padding(
                            start = TEXT_INSET,
                            end = ROW_INSET,
                            bottom = 14.dp,
                        ),
                    )
                }
            }
        }
    }

    val localMusicGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.local_music)) {
            val localMusicFolderTitle = stringResource(R.string.local_music_folder)
            row(localMusicFolderTitle, "folder", "offline", "files") {
                SettingsRow(
                    icon = Icons.Rounded.Folder,
                    title = localMusicFolderTitle,
                    subtitle = LocalMediaRepository.selectedFolderLabel(localMusicFolderUri)
                        ?: stringResource(R.string.all_audio_folders),
                    onClick = { localMusicFolderPicker.launch(null) },
                )
            }
            if (localMusicFolderUri.isNotBlank()) {
                val useAllAudioFoldersTitle = stringResource(R.string.use_all_audio_folders)
                row(useAllAudioFoldersTitle, "folder") {
                    SettingsRow(
                        icon = Icons.Rounded.LibraryMusic,
                        title = useAllAudioFoldersTitle,
                        subtitle = stringResource(R.string.use_all_audio_folders_subtitle),
                        onClick = { AppSettings.setLocalMusicFolderUri("") },
                    )
                }
            }
            val filterNonMusicAudioTitle = stringResource(R.string.filter_non_music_audio)
            row(filterNonMusicAudioTitle, "podcast", "recording") {
                SettingsRow(
                    icon = Icons.Rounded.FilterAlt,
                    title = filterNonMusicAudioTitle,
                    subtitle = stringResource(R.string.filter_non_music_audio_subtitle),
                    trailing = {
                        Switch(
                            checked = filterNonMusicAudio,
                            onCheckedChange = AppSettings::setFilterNonMusicAudio,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setFilterNonMusicAudio(!filterNonMusicAudio) },
                )
            }
        }
    }

    val storageGroup: @Composable () -> Unit = {
        val cacheUnlimited = cacheLimitBytes == AppSettings.UNLIMITED_CACHE_LIMIT_BYTES
        // The slider's last stop, one step past the largest fixed size, is
        // "Unlimited" — see [AppSettings.setAudioCacheLimitBytes].
        val cacheLimitMb = if (cacheUnlimited) CACHE_UNLIMITED_STOP_MB else (cacheLimitBytes / (1024 * 1024)).toInt()
        val unlimitedLabel = stringResource(R.string.song_cache_unlimited)
        val cacheLimitLabel = if (cacheUnlimited) unlimitedLabel else formatCacheSize(cacheLimitMb)
        var cacheSnapshot by remember { mutableStateOf<com.music.bitchord.data.cache.CacheManager.CacheSnapshot?>(null) }
        var cachedTrackCount by remember { mutableStateOf(0) }
        LaunchedEffect(showCacheFolder, confirmClearSongCache, confirmClearAllCaches, cacheRefreshTick) {
            val (snapshot, count) = withContext(Dispatchers.IO) {
                val snap = runCatching {
                    com.music.bitchord.data.cache.CacheManager.snapshot(context)
                }.getOrNull()
                val songs = runCatching { AudioCache.cachedSongs() }.getOrDefault(emptyList())
                snap to songs.size
            }
            cacheSnapshot = snapshot
            cachedTrackCount = count
        }
        SearchableSettingsGroup(search, header = stringResource(R.string.storage)) {
            row("Cache footprint", "storage", "used", "space", "cache", "size", "canvas", "lyrics") {
                val snap = cacheSnapshot
                val fmt = com.music.bitchord.data.cache.CacheManager::formatBytes
                val usedSubtitle = if (snap == null) {
                    "Measuring all app caches..."
                } else {
                    val total = fmt(snap.totalBytes)
                    val breakdown = buildList {
                        add("Audio ${fmt(snap.audioBytes)} ($cachedTrackCount)")
                        if (snap.canvasBytes > 0L) add("Canvas ${fmt(snap.canvasBytes)}")
                        val imgTotal = snap.imageBytes + snap.remoteArtBytes
                        if (imgTotal > 0L) add("Images ${fmt(imgTotal)}")
                        if (snap.lyricsBytes > 0L) add("Lyrics ${fmt(snap.lyricsBytes)}")
                        if (snap.otherBytes > 0L) add("Other ${fmt(snap.otherBytes)}")
                    }.joinToString(" · ")
                    "$total total · $breakdown"
                }
                SettingsRow(
                    icon = Icons.Rounded.Storage,
                    title = "Cache footprint",
                    subtitle = usedSubtitle,
                )
            }
            val showCacheFolderTitle = stringResource(R.string.show_cache_folder)
            row(showCacheFolderTitle, "cache", "cached songs", "library", "folder") {
                SettingsRow(
                    icon = Icons.Rounded.Cached,
                    title = showCacheFolderTitle,
                    subtitle = stringResource(R.string.show_cache_folder_subtitle),
                    trailing = {
                        Switch(
                            checked = showCacheFolder,
                            onCheckedChange = AppSettings::setShowCacheFolder,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setShowCacheFolder(!showCacheFolder) },
                )
            }
            val songCacheLimitTitle = stringResource(R.string.song_cache_limit)
            val cacheStopsMb = remember {
                listOf(128, 256, 384, 512, 768, 1024, 1536, 2048, 3072, 4096, 6144, 8192, 10240, CACHE_UNLIMITED_STOP_MB)
            }
            val selectedCacheStopIndex = remember(cacheLimitMb, cacheUnlimited) {
                if (cacheUnlimited) {
                    cacheStopsMb.lastIndex
                } else {
                    cacheStopsMb.dropLast(1).indices.minByOrNull { kotlin.math.abs(cacheStopsMb[it] - cacheLimitMb) } ?: 1
                }
            }
            row(songCacheLimitTitle, "cache", "space", "unlimited") {
                SliderRow(
                    icon = Icons.Rounded.Storage,
                    title = songCacheLimitTitle,
                    subtitle = when {
                        cacheUnlimited -> stringResource(R.string.song_cache_unlimited_subtitle)
                        cacheLimitMb > CACHE_WARNING_MB ->
                            stringResource(R.string.song_cache_large_subtitle, cacheLimitLabel)
                        else -> stringResource(R.string.song_cache_limit_subtitle)
                    },
                    value = cacheLimitLabel,
                    sliderValue = selectedCacheStopIndex.toFloat(),
                    onSliderValue = { idx ->
                        val pickedMb = cacheStopsMb[idx.roundToInt().coerceIn(0, cacheStopsMb.lastIndex)]
                        val bytes = if (pickedMb == CACHE_UNLIMITED_STOP_MB) {
                            AppSettings.UNLIMITED_CACHE_LIMIT_BYTES
                        } else {
                            pickedMb.toLong() * 1024 * 1024
                        }
                        AppSettings.setAudioCacheLimitBytes(bytes)
                    },
                    valueRange = 0f..cacheStopsMb.lastIndex.toFloat(),
                    steps = cacheStopsMb.size - 2,
                )
            }
            val clearSongCacheTitle = stringResource(R.string.clear_song_cache)
            row(clearSongCacheTitle, "cache", "free space") {
                SettingsRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = clearSongCacheTitle,
                    subtitle = stringResource(R.string.clear_song_cache_subtitle),
                    onClick = { confirmClearSongCache = true },
                )
            }
            val clearImageCacheTitle = stringResource(R.string.clear_image_cache)
            row(clearImageCacheTitle, "cache", "artwork", "free space") {
                SettingsRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = clearImageCacheTitle,
                    subtitle = stringResource(R.string.clear_image_cache_subtitle),
                    onClick = {
                        com.music.bitchord.data.cache.CacheManager.clearImageCaches(context) {
                            cacheRefreshTick++
                            Toast.makeText(context, context.getString(R.string.image_cache_cleared), Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
            val fmtCacheBytes = com.music.bitchord.data.cache.CacheManager::formatBytes
            if ((cacheSnapshot?.canvasBytes ?: 0L) > 0L) {
                val clearCanvasTitle = stringResource(R.string.clear_canvas_cache)
                row(clearCanvasTitle, "cache", "canvas", "video", "free space") {
                    SettingsRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = clearCanvasTitle,
                        subtitle = stringResource(
                            R.string.clear_canvas_cache_subtitle,
                            fmtCacheBytes(cacheSnapshot?.canvasBytes ?: 0L),
                        ),
                        onClick = {
                            com.music.bitchord.data.cache.CacheManager.clearCanvasCache {
                                cacheRefreshTick++
                                Toast.makeText(context, context.getString(R.string.canvas_cache_cleared), Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                }
            }
            if ((cacheSnapshot?.lyricsBytes ?: 0L) > 0L) {
                val clearLyricsTitle = stringResource(R.string.clear_lyrics_cache)
                row(clearLyricsTitle, "cache", "lyrics", "translation", "free space") {
                    SettingsRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = clearLyricsTitle,
                        subtitle = stringResource(
                            R.string.clear_lyrics_cache_subtitle,
                            fmtCacheBytes(cacheSnapshot?.lyricsBytes ?: 0L),
                        ),
                        onClick = {
                            com.music.bitchord.data.cache.CacheManager.clearLyricsCache {
                                cacheRefreshTick++
                                Toast.makeText(context, context.getString(R.string.lyrics_cache_cleared), Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                }
            }
            val tempSharedBytes = (cacheSnapshot?.sharedBytes ?: 0L) + (cacheSnapshot?.tempBytes ?: 0L)
            if (tempSharedBytes > 0L) {
                val clearTempTitle = stringResource(R.string.clear_temp_cache)
                row(clearTempTitle, "cache", "temp", "shared", "cleanup", "free space") {
                    SettingsRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = clearTempTitle,
                        subtitle = stringResource(
                            R.string.clear_temp_cache_subtitle,
                            fmtCacheBytes(tempSharedBytes),
                        ),
                        onClick = {
                            com.music.bitchord.data.cache.CacheManager.clearTempAndSharedCache(context) {
                                cacheRefreshTick++
                                Toast.makeText(context, context.getString(R.string.temp_cache_cleared), Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                }
            }
            val clearAllCachesTitle = stringResource(R.string.clear_all_caches)
            row(clearAllCachesTitle, "cache", "free space", "canvas", "lyrics", "temp", "cleanup") {
                SettingsRow(
                    icon = Icons.Rounded.DeleteSweep,
                    title = clearAllCachesTitle,
                    subtitle = stringResource(R.string.clear_all_caches_subtitle),
                    onClick = { confirmClearAllCaches = true },
                )
            }
        }
    }

    val yourDataGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.your_data)) {
            val replayTitle = stringResource(R.string.replay)
            row(replayTitle, "stats", "history", "wrapped") {
                SettingsRow(
                    icon = Icons.Rounded.BarChart,
                    title = replayTitle,
                    subtitle = stringResource(R.string.replay_subtitle),
                    onClick = onOpenReplay,
                )
            }
            val workOutGenresTitle = stringResource(R.string.work_out_genres)
            row(workOutGenresTitle, "genre", "replay") {
                SettingsRow(
                    icon = Icons.Rounded.LocalOffer,
                    title = workOutGenresTitle,
                    subtitle = if (replayGenres) {
                        stringResource(R.string.replay_genres_enabled_subtitle)
                    } else {
                        stringResource(R.string.replay_genres_disabled_subtitle)
                    },
                    trailing = {
                        Switch(
                            checked = replayGenres,
                            onCheckedChange = AppSettings::setReplayGenres,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setReplayGenres(!replayGenres) },
                )
            }
            val exportDataTitle = stringResource(R.string.export_data)
            val lastBackupSubtitle = remember(lastBackupTimestampMs) {
                if (lastBackupTimestampMs <= 0L) {
                    null
                } else {
                    runCatching {
                        val instant = java.time.Instant.ofEpochMilli(lastBackupTimestampMs)
                            .atZone(java.time.ZoneId.systemDefault())
                        "Last backup: " + java.time.format.DateTimeFormatter
                            .ofPattern("MMM d, yyyy · h:mm a", Locale.getDefault())
                            .format(instant)
                    }.getOrNull()
                }
            }
            row(exportDataTitle, "backup", "export", "last backup") {
                SettingsRow(
                    icon = Icons.Rounded.FileUpload,
                    title = exportDataTitle,
                    subtitle = exportStatus ?: lastBackupSubtitle ?: stringResource(R.string.export_data_subtitle),
                    onClick = { exportPicker.launch(Backup.suggestedName()) },
                )
            }
            val importDataTitle = stringResource(R.string.import_data)
            row(importDataTitle, "backup", "restore") {
                SettingsRow(
                    icon = Icons.Rounded.FileDownload,
                    title = importDataTitle,
                    subtitle = importStatus ?: stringResource(R.string.import_data_subtitle),
                    onClick = { confirmImport = true },
                )
            }
        }
    }

    val miscGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.miscellaneous)) {
            val newReleaseAlertsTitle = stringResource(R.string.settings_new_releases_title)
            row(newReleaseAlertsTitle, "notification", "releases", "artists", "new") {
                SettingsRow(
                    icon = Icons.Rounded.Notifications,
                    title = newReleaseAlertsTitle,
                    subtitle = stringResource(R.string.settings_new_releases_desc),
                    trailing = {
                        Switch(
                            checked = newReleaseAlerts,
                            onCheckedChange = { AppSettings.setNewReleaseAlertsEnabled(context, it) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setNewReleaseAlertsEnabled(context, !newReleaseAlerts) },
                )
            }
            if (newReleaseAlerts) {
                val freqTitle = stringResource(R.string.settings_new_releases_freq_title)
                row(freqTitle, "notification", "frequency", "hours") {
                    val freqSubtitle = when (newReleaseAlertFrequency) {
                        6 -> stringResource(R.string.settings_new_releases_freq_6h)
                        24 -> stringResource(R.string.settings_new_releases_freq_24h)
                        else -> stringResource(R.string.settings_new_releases_freq_12h)
                    }
                    SettingsRow(
                        icon = Icons.Rounded.Schedule,
                        title = freqTitle,
                        subtitle = freqSubtitle,
                        onClick = {
                            val next = when (newReleaseAlertFrequency) {
                                6 -> 12
                                12 -> 24
                                else -> 6
                            }
                            AppSettings.setNewReleaseAlertFrequencyHours(context, next)
                        },
                    )
                }
            }
            val playNextOnSwipeTitle = stringResource(R.string.play_next_on_swipe)
            row(playNextOnSwipeTitle, "swipe", "queue") {
                SettingsRow(
                    icon = Icons.Rounded.PlaylistPlay,
                    title = playNextOnSwipeTitle,
                    subtitle = if (swipeToPlayNext) {
                        stringResource(R.string.swipe_plays_next)
                    } else {
                        stringResource(R.string.swipe_adds_to_queue)
                    },
                    trailing = {
                        Switch(
                            checked = swipeToPlayNext,
                            onCheckedChange = AppSettings::setSwipeToPlayNext,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setSwipeToPlayNext(!swipeToPlayNext) },
                )
            }
            val dontRepeatSongsTitle = stringResource(R.string.dont_repeat_songs)
            row(dontRepeatSongsTitle, "radio", "suggestions") {
                SettingsRow(
                    icon = Icons.Rounded.History,
                    title = dontRepeatSongsTitle,
                    subtitle = stringResource(R.string.dont_repeat_songs_subtitle),
                    trailing = {
                        Switch(
                            checked = dontRepeatSuggestions,
                            onCheckedChange = AppSettings::setDontRepeatSuggestions,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setDontRepeatSuggestions(!dontRepeatSuggestions) },
                )
            }
            val stopMusicOnCloseTitle = stringResource(R.string.stop_music_on_close)
            row(stopMusicOnCloseTitle, "notification", "background") {
                SettingsRow(
                    icon = Icons.Rounded.MusicOff,
                    title = stopMusicOnCloseTitle,
                    subtitle = stringResource(R.string.stop_music_on_close_subtitle),
                    trailing = {
                        Switch(
                            checked = stopOnTaskRemoved,
                            onCheckedChange = AppSettings::setStopOnTaskRemoved,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setStopOnTaskRemoved(!stopOnTaskRemoved) },
                )
            }
            val hideVolumeBarTitle = stringResource(R.string.hide_volume_bar)
            row(hideVolumeBarTitle, "volume", "player") {
                SettingsRow(
                    icon = Icons.Rounded.VolumeOff,
                    title = hideVolumeBarTitle,
                    subtitle = stringResource(R.string.hide_volume_bar_subtitle),
                    trailing = {
                        Switch(
                            checked = hideVolumeBar,
                            onCheckedChange = AppSettings::setHideVolumeBar,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setHideVolumeBar(!hideVolumeBar) },
                )
            }
            val hideSongStatusTitle = stringResource(R.string.hide_song_status)
            row(hideSongStatusTitle, "player", "playing from", "played by") {
                SettingsRow(
                    icon = Icons.Rounded.VisibilityOff,
                    title = hideSongStatusTitle,
                    subtitle = stringResource(R.string.hide_song_status_subtitle),
                    trailing = {
                        Switch(
                            checked = hideSongStatus,
                            onCheckedChange = AppSettings::setHideSongStatus,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setHideSongStatus(!hideSongStatus) },
                )
            }
        }
    }

    val languageGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.language)) {
            val appLanguageTitle = stringResource(R.string.app_language)
            row(appLanguageTitle, "locale", "translate") {
                val savedAppLanguage by AppSettings.appLanguage.collectAsStateWithLifecycle()
                val selectedLanguage = remember(savedAppLanguage) {
                    com.music.bitchord.ui.utils.AppLocaleManager.activeLanguageCode(Locale.getDefault().language)
                }
                SettingsRow(
                    icon = Icons.Rounded.Language,
                    title = appLanguageTitle,
                    subtitle = stringResource(languageDisplayNameRes(selectedLanguage)),
                    onClick = onAppLanguage,
                )
            }
        }
    }

    val advancedOptionsGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = stringResource(R.string.advanced_options)) {
            val smartAlignmentTitle = stringResource(R.string.smart_version_alignment)
            row(smartAlignmentTitle, "alignment", "sync", "waveform", "video", "audio", "skit", "intro") {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = smartAlignmentTitle,
                    subtitle = stringResource(R.string.smart_version_alignment_subtitle),
                    trailing = {
                        Switch(
                            checked = smartVersionAlignment,
                            onCheckedChange = AppSettings::setSmartVersionAlignment,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setSmartVersionAlignment(!smartVersionAlignment) },
                )
            }
            val showNerdStatsTitle = stringResource(R.string.show_nerd_stats)
            row(showNerdStatsTitle, "debug", "bitrate", "codec") {
                SettingsRow(
                    icon = Icons.Rounded.BarChart,
                    title = showNerdStatsTitle,
                    subtitle = stringResource(R.string.show_nerd_stats_subtitle),
                    trailing = {
                        Switch(
                            checked = nerdStats,
                            onCheckedChange = AppSettings::setShowNerdStats,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = { AppSettings.setShowNerdStats(!nerdStats) },
                )
            }
        }
    }

    val aboutGroup: @Composable () -> Unit = {
        SearchableSettingsGroup(search, header = "Experience & Tour") {
            row("What's New in AuraMusic", "what's new", "features", "tour", "release notes", "about") {
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "What's New in AuraMusic",
                    subtitle = "Explore highlights from v$version, DJ Mode & Smart Features",
                    onClick = { com.music.bitchord.AuraIntroLauncher.openWhatsNew.value = true },
                )
            }
            row("Welcome walkthrough", "onboarding", "intro", "welcome", "tutorial", "setup", "about") {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Welcome walkthrough",
                    subtitle = "Replay welcome, display name, look & sign-in setup",
                    onClick = { com.music.bitchord.AuraIntroLauncher.replayOnboarding.value = true },
                )
            }
            row("Rate AuraMusic / Feedback", "rate", "review", "stars", "feedback", "experience", "about") {
                val savedStars by AppSettings.experienceRating.collectAsStateWithLifecycle()
                SettingsRow(
                    icon = Icons.Rounded.Star,
                    title = "Rate Your Experience",
                    subtitle = if (savedStars in 1..5) {
                        "Rated $savedStars/5 ★ · Tap to update or share feedback"
                    } else {
                        "Share 1–5★ feedback and how you found AuraMusic"
                    },
                    onClick = { com.music.bitchord.AuraIntroLauncher.openExperienceDialog.value = true },
                )
            }
            row("Engineering & Innovation Log", "changelog", "updates", "features", "build", "timeline", "what's new", "fixes", "log", "about") {
                SettingsRow(
                    icon = Icons.Rounded.History,
                    title = "Engineering & Innovation Log",
                    subtitle = "Features, exact timestamps & behind-the-scenes build fixes",
                    trailing = {
                        Text(
                            text = "11 Milestones",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    onClick = { showChangelog = true },
                )
            }
        }

        SearchableSettingsGroup(search, header = stringResource(R.string.feedback_and_support)) {
            val feedbackScope = rememberCoroutineScope()
            val reportBugTitle = stringResource(R.string.report_bug)
            row(reportBugTitle, "bug", "issue", "crash", "error", "github", "report", "support") {
                SettingsRow(
                    icon = Icons.Rounded.BugReport,
                    title = reportBugTitle,
                    subtitle = stringResource(R.string.report_bug_subtitle),
                    onClick = {
                        feedbackScope.launch {
                            val report = com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.buildDiagnosticsReport(context)
                            com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.openBugReportGitHub(context, report)
                        }
                    },
                )
            }
            val suggestFeatureTitle = stringResource(R.string.suggest_feature)
            row(suggestFeatureTitle, "feature", "idea", "suggestion", "request", "github", "feedback") {
                SettingsRow(
                    icon = Icons.Rounded.Lightbulb,
                    title = suggestFeatureTitle,
                    subtitle = stringResource(R.string.suggest_feature_subtitle),
                    onClick = {
                        com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.openFeatureSuggestionGitHub(context)
                    },
                )
            }
            val emailDeveloperTitle = stringResource(R.string.email_developer)
            row(emailDeveloperTitle, "email", "contact", "mail", "developer", "feedback", "support") {
                SettingsRow(
                    icon = Icons.Rounded.Email,
                    title = emailDeveloperTitle,
                    subtitle = stringResource(R.string.email_developer_subtitle),
                    onClick = {
                        feedbackScope.launch {
                            val report = com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.buildDiagnosticsReport(context)
                            com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.openFeedbackEmail(context, report)
                        }
                    },
                )
            }
            val copyDiagnosticsTitle = stringResource(R.string.copy_diagnostics)
            row(copyDiagnosticsTitle, "diagnostics", "debug", "copy", "info", "version", "bug", "support") {
                SettingsRow(
                    icon = Icons.Rounded.ContentCopy,
                    title = copyDiagnosticsTitle,
                    subtitle = stringResource(R.string.copy_diagnostics_subtitle),
                    onClick = {
                        feedbackScope.launch {
                            val report = com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.buildDiagnosticsReport(context)
                            com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.copyDiagnostics(context, report)
                            Toast.makeText(context, context.getString(R.string.diagnostics_copied), Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
            val supportSocialTitle = stringResource(R.string.support_and_social)
            row(supportSocialTitle, "support", "instagram", "website", "github", "donate", "help", "about") {
                SettingsRow(
                    icon = Icons.Rounded.Favorite,
                    title = supportSocialTitle,
                    subtitle = stringResource(R.string.support_and_social_subtitle),
                    onClick = { showSupportDialog = true },
                )
            }
        }

        SearchableSettingsGroup(search, header = "Software Updates & Build") {
            row("Check for Software Updates", "update", "software update", "version", "download", "upgrade", "new version", "changelog", "apk", "about") {
                val coroutineScope = rememberCoroutineScope()
                var checkingUpdate by remember { mutableStateOf(false) }
                val updateNotice by AppUpdateChecker.available.collectAsStateWithLifecycle()
                val skippedVersion by AppSettings.skippedUpdateVersion.collectAsStateWithLifecycle()
                val updateSubtitle = when {
                    updateNotice != null -> "Update v${updateNotice?.version} available!"
                    skippedVersion.isNotBlank() -> "Current build: v$version (v$skippedVersion skipped) • Tap to check"
                    else -> "Current build: v$version • Tap to check latest release"
                }
                SettingsRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = "Check for Software Updates",
                    subtitle = updateSubtitle,
                    trailing = {
                        if (checkingUpdate) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else if (updateNotice != null) {
                            Text(
                                text = "• UPDATE READY",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                color = androidx.compose.ui.graphics.Color(0xFF34D399),
                            )
                        }
                    },
                    onClick = {
                        if (updateNotice != null) {
                            AppSettings.clearSkippedUpdateVersion()
                            onShowUpdateDialog?.invoke()
                        } else {
                            coroutineScope.launch {
                                checkingUpdate = true
                                val result = AppUpdateChecker.check()
                                checkingUpdate = false
                                if (result != null) {
                                    AppSettings.clearSkippedUpdateVersion()
                                    onShowUpdateDialog?.invoke()
                                } else {
                                    android.widget.Toast.makeText(context, "AuraMusic is up to date (v$version)", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                )
            }
            row("Include Beta Updates", "beta", "preview", "pre-release", "experimental", "test", "update", "about") {
                val includeBeta by AppSettings.includeBetaUpdates.collectAsStateWithLifecycle()
                val coroutineScope = rememberCoroutineScope()
                SettingsRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Include Beta & Preview Builds",
                    subtitle = "Get early access to upcoming features and pre-release updates",
                    trailing = {
                        Switch(
                            checked = includeBeta,
                            onCheckedChange = { enabled ->
                                AppSettings.setIncludeBetaUpdates(enabled)
                                coroutineScope.launch {
                                    AppUpdateChecker.check()
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                checkedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    },
                    onClick = {
                        val next = !includeBeta
                        AppSettings.setIncludeBetaUpdates(next)
                        coroutineScope.launch {
                            AppUpdateChecker.check()
                        }
                    },
                )
            }
        }
    }

    val auraAiGroup: @Composable () -> Unit = {
        if (auraAiUnlocked) {
            SearchableSettingsGroup(search, header = "Aura AI & Developer") {
                val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                row("Aura AI Companion", "ai", "aura", "chat", "bot", "assistant", "likhith", "companion") {
                    SettingsRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Aura AI Companion",
                        subtitle = "Acoustic psychology, roasts & instant recommendations",
                        badge = "ACTIVE",
                        onClick = { onAuraAiChat?.invoke() },
                    )
                }
                row("Aura AI Persona", "persona", "personality", "roast", "mentor", "friend", "chill", "analytic") {
                    SettingsRow(
                        icon = Icons.Rounded.Psychology,
                        title = "AI Personality Persona",
                        subtitle = auraAiPersona.displayName + " • " + auraAiPersona.subtitle,
                        onClick = {
                            val nextPersona = when (auraAiPersona) {
                                AuraAiPersona.COMPANION -> AuraAiPersona.SAVAGE_ROASTER
                                AuraAiPersona.SAVAGE_ROASTER -> AuraAiPersona.MUSICOLOGIST
                                AuraAiPersona.MUSICOLOGIST -> AuraAiPersona.NIGHT_DJ
                                AuraAiPersona.NIGHT_DJ -> AuraAiPersona.COMPANION
                            }
                            AppSettings.setAuraAiPersona(nextPersona)
                        },
                    )
                }
                row("Developer: Kami Likhith", "developer", "creator", "kami", "likhith", "github", "linkedin", "instagram", "portfolio") {
                    SettingsRow(
                        icon = Icons.Rounded.Person,
                        title = "Created by Kami Likhith",
                        subtitle = "Solo creator & engineer behind AuraMusic (BitChord)",
                        trailing = {
                            Text(
                                text = "@likhith3035",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        onClick = { uriHandler.openUri("https://github.com/likhith3035") },
                    )
                }
                row("GitHub Profile", "github", "code", "repo", "likhith3035") {
                    SettingsRow(
                        icon = Icons.Rounded.Language,
                        title = "GitHub (@likhith3035)",
                        subtitle = "https://github.com/likhith3035",
                        onClick = { uriHandler.openUri("https://github.com/likhith3035") },
                    )
                }
                row("LinkedIn Profile", "linkedin", "connect", "likhith-kami") {
                    SettingsRow(
                        icon = Icons.Rounded.Person,
                        title = "LinkedIn (Kami Likhith)",
                        subtitle = "https://linkedin.com/in/likhith-kami",
                        onClick = { uriHandler.openUri("https://linkedin.com/in/likhith-kami") },
                    )
                }
                row("Instagram Profile", "instagram", "social", "lucky__likhith") {
                    SettingsRow(
                        icon = Icons.Rounded.Person,
                        title = "Instagram (@lucky__likhith)",
                        subtitle = "https://www.instagram.com/lucky__likhith",
                        onClick = { uriHandler.openUri("https://www.instagram.com/lucky__likhith") },
                    )
                }
                row("Custom AI API Keys", "key", "groq", "gemini", "token", "ai key") {
                    SettingsRow(
                        icon = Icons.Rounded.Key,
                        title = "Custom AI API Keys (Optional)",
                        subtitle = "Configure custom Groq & Gemini API keys or use built-in failover",
                        onClick = { showCustomApiKeysDialog = true },
                    )
                }
                row("Lock Aura AI", "lock", "hide", "disable", "gate") {
                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        title = "Lock Aura AI",
                        subtitle = "Lock companion until developer code is re-entered",
                        onClick = { AppSettings.setAuraAiUnlocked(false) },
                    )
                }
            }
        }
        }

    var currentRoute by rememberSaveable { mutableStateOf(initialRoute) }

    LaunchedEffect(initialRoute) {
        if (initialRoute != SettingsRoute.HUB) {
            currentRoute = initialRoute
        }
    }

    LaunchedEffect(currentRoute) {
        com.music.bitchord.ui.screens.settings.SettingsNavigation.currentRoute.value = currentRoute
    }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            com.music.bitchord.ui.screens.settings.SettingsNavigation.currentRoute.value = SettingsRoute.HUB
        }
    }

    val hubBackSeq by com.music.bitchord.ui.screens.settings.SettingsNavigation.hubBackSeq.collectAsStateWithLifecycle()
    LaunchedEffect(hubBackSeq) {
        if (hubBackSeq > 0) {
            currentRoute = SettingsRoute.HUB
        }
    }

    val pendingDeepLink by com.music.bitchord.ui.screens.settings.SettingsNavigation.pendingRoute.collectAsStateWithLifecycle()
    LaunchedEffect(pendingDeepLink) {
        pendingDeepLink?.let { target ->
            currentRoute = target
            com.music.bitchord.ui.screens.settings.SettingsNavigation.clear()
        }
    }

    var backProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = currentRoute != SettingsRoute.HUB) { progress ->
        try {
            progress.collect { backEvent ->
                backProgress = backEvent.progress
            }
            currentRoute = SettingsRoute.HUB
        } catch (e: CancellationException) {
            // User aborted gesture
        } finally {
            backProgress = 0f
        }
    }

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = { SettingsTransitions.transitionSpec(initialState, targetState) },
        label = "SettingsScreenNavigation",
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (currentRoute != SettingsRoute.HUB && backProgress > 0f) {
                    val scale = 1f - backProgress * 0.08f
                    scaleX = scale
                    scaleY = scale
                    alpha = 1f - backProgress * 0.2f
                }
            },
    ) { route ->
        when (route) {
            SettingsRoute.HUB -> {
                SettingsHubScreen(
                    windowWidth = windowWidth,
                    signedIn = signedIn,
                    account = account,
                    onSignIn = onSignIn,
                    onSignOut = onSignOut,
                    onAccountScrobbling = onAccountScrobbling,
                    onNavigate = { currentRoute = it },
                    onSources = onSources,
                    onEqualizer = onEqualizer,
                    onOpenReplay = onOpenReplay,
                    onAppLanguage = onAppLanguage,
                    onShowUpdateDialog = onShowUpdateDialog,
                    contentPadding = contentPadding,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { query ->
                        searchQuery = query
                        if (AuraAccessGate.isAuraAiUnlockCode(query)) {
                            AppSettings.setAuraAiUnlocked(true)
                            showAuraUnlockCelebration = true
                            searchQuery = ""
                        } else if (AuraAccessGate.isAdminTelemetryUnlockCode(query)) {
                            showAdminPinDialog = true
                            searchQuery = ""
                        }
                    },
                    onListenTogether = onListenTogether,
                    onOpenTastePicker = { showTasteEditor = true },
                    modifier = modifier,
                    searchPending = searchQuery.isNotBlank() && activeSearchQuery.isBlank(),
                    searchLazyContent = if (activeSearchQuery.isNotBlank()) {
                        {
                            item(key = "s_audio") { audioQualityGroup() }
                            item(key = "s_playback") { playbackGroup() }
                            item(key = "s_appearance") { appearanceGroup() }
                            item(key = "s_perf") { performanceGroup() }
                            item(key = "s_content") { contentPreferencesGroup() }
                            item(key = "s_downloads") { downloadsGroup() }
                            item(key = "s_storage") { storageGroup() }
                            item(key = "s_local") { localMusicGroup() }
                            item(key = "s_network") { networkEconomyGroup() }
                            item(key = "s_account") { accountGroup() }
                            item(key = "s_ai") { auraAiGroup() }
                            item(key = "s_adv") { advancedOptionsGroup() }
                            item(key = "s_about") { aboutGroup() }
                            item(key = "s_data") { yourDataGroup() }
                            item(key = "s_misc") { miscGroup() }
                            item(key = "s_lang") { languageGroup() }
                            item(key = "s_empty") {
                                if (!search.anyMatch) {
                                    SettingsGroup(topSpacing = 14.dp) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = "No settings found for \"$activeSearchQuery\"",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onBackground,
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Try searching quality, taste, theme, cache, or updates.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            TextButton(onClick = { searchQuery = "" }) {
                                                Text("Clear search")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else null,
                )
            }
            SettingsRoute.AUDIO -> {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding),
                ) {
                    SettingsSubPageHeader(
                        title = stringResource(R.string.settings_hub_audio_title),
                        onBack = { currentRoute = SettingsRoute.HUB },
                    )
                    audioQualityGroup()
                    playbackGroup()
                    Spacer(Modifier.height(32.dp))
                }
            }
            SettingsRoute.APPEARANCE -> {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding),
                ) {
                    SettingsSubPageHeader(
                        title = stringResource(R.string.settings_hub_appearance_title),
                        onBack = { currentRoute = SettingsRoute.HUB },
                    )
                    appearanceGroup()
                    performanceGroup()
                    Spacer(Modifier.height(32.dp))
                }
            }
            SettingsRoute.CONTENT -> {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding),
                ) {
                    SettingsSubPageHeader(
                        title = stringResource(R.string.settings_hub_content_title),
                        onBack = { currentRoute = SettingsRoute.HUB },
                    )
                    contentPreferencesGroup()
                    Spacer(Modifier.height(32.dp))
                }
            }
            SettingsRoute.STORAGE -> {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding),
                ) {
                    SettingsSubPageHeader(
                        title = stringResource(R.string.settings_hub_storage_title),
                        onBack = { currentRoute = SettingsRoute.HUB },
                    )
                    downloadsGroup()
                    storageGroup()
                    localMusicGroup()
                    Spacer(Modifier.height(32.dp))
                }
            }
            SettingsRoute.NETWORK -> {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding),
                ) {
                    SettingsSubPageHeader(
                        title = stringResource(R.string.settings_hub_network_title),
                        onBack = { currentRoute = SettingsRoute.HUB },
                    )
                    networkEconomyGroup()
                    Spacer(Modifier.height(32.dp))
                }
            }
            SettingsRoute.ADVANCED -> {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding),
                ) {
                    SettingsSubPageHeader(
                        title = stringResource(R.string.settings_hub_advanced_title),
                        onBack = { currentRoute = SettingsRoute.HUB },
                    )
                    accountGroup()
                    auraAiGroup()
                    advancedOptionsGroup()
                    yourDataGroup()
                    miscGroup()
                    languageGroup()
                    Spacer(Modifier.height(32.dp))
                }
            }
            SettingsRoute.ABOUT -> {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(contentPadding),
                ) {
                    SettingsSubPageHeader(
                        title = "About & Updates",
                        onBack = { currentRoute = SettingsRoute.HUB },
                    )
                    aboutGroup()
                    Spacer(Modifier.height(18.dp))
                    DeveloperProfileCard(
                        developerName = "kami likhith",
                        onOpenChangelog = { showChangelog = true },
                        modifier = Modifier.padding(horizontal = GROUP_INSET),
                    )
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }

    picking?.let { target ->
        ModalBottomSheet(
            onDismissRequest = { picking = null },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            QualitySheet(
                target = target,
                selected = when (target) {
                    QualityTarget.WIFI -> wifiQuality
                    QualityTarget.CELLULAR -> cellularQuality
                },
                // Writes the one ceiling that was being edited and nothing
                // else. There used to be a `SourceRegistry.applyQualityPreset`
                // call here that flipped the module and JioSaavn switches to
                // match — which meant budgeting *mobile data* switched those
                // sources off while sitting on Wi-Fi, and coming back to Wi-Fi
                // never switched them on again. Which sources a rung consults
                // is now read per stream off the connection in force; see
                // [AudioQuality.permits].
                onSelect = { quality ->
                    when (target) {
                        QualityTarget.WIFI -> AppSettings.setAudioQualityWifi(quality)
                        QualityTarget.CELLULAR -> AppSettings.setAudioQualityCellular(quality)
                    }
                    picking = null
                },
            )
        }
    }

    if (pickingDownloadQuality) {
        ModalBottomSheet(
            onDismissRequest = { pickingDownloadQuality = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            DownloadQualitySheet(
                selected = downloadQuality,
                onSelect = { quality ->
                    AppSettings.setDownloadQuality(quality)
                    pickingDownloadQuality = false
                },
            )
        }
    }

    if (pickingAutomixPerformance) {
        ModalBottomSheet(
            onDismissRequest = { pickingAutomixPerformance = false },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            AutomixPerformanceSheet(
                selected = automixPerformance,
                onSelect = { mode ->
                    AppSettings.setAutomixPerformanceMode(mode)
                    pickingAutomixPerformance = false
                },
            )
        }
    }

    // Everything in the Cached songs folder goes with it, so say so first.
    if (confirmClearSongCache) {
        AlertDialog(
            onDismissRequest = { confirmClearSongCache = false },
            title = { Text(stringResource(R.string.clear_song_cache_title)) },
            text = { Text(stringResource(R.string.clear_song_cache_warning)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearSongCache = false
                    AudioCache.clear {
                        cacheRefreshTick++
                        Toast.makeText(context, context.getString(R.string.song_cache_cleared), Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text(stringResource(R.string.clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearSongCache = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (confirmClearAllCaches) {
        AlertDialog(
            onDismissRequest = { confirmClearAllCaches = false },
            title = { Text(stringResource(R.string.clear_all_caches_confirm_title)) },
            text = {
                Text(stringResource(R.string.clear_all_caches_confirm_body))
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmClearAllCaches = false
                    com.music.bitchord.data.cache.CacheManager.clearAll(context) {
                        cacheRefreshTick++
                        Toast.makeText(context, context.getString(R.string.all_caches_cleared), Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text(stringResource(R.string.clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAllCaches = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    // Asked before the picker opens rather than after a file is chosen: the
    // thing being confirmed is that this device's own history is about to be
    // thrown away, and that is true whichever file gets picked.
    if (confirmImport) {
        AlertDialog(
            onDismissRequest = { confirmImport = false },
            title = { Text(stringResource(R.string.import_backup_title)) },
            text = {
                Text(stringResource(R.string.import_backup_warning))
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmImport = false
                    importPicker.launch(arrayOf("application/json", "text/plain", "*/*"))
                }) {
                    Text(stringResource(R.string.choose_file))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmImport = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showPerformanceWarning) {
        AlertDialog(
            onDismissRequest = { showPerformanceWarning = false },
            title = { Text(stringResource(R.string.high_performance_before_enabling)) },
            text = { Text(stringResource(R.string.high_performance_battery_warning)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPerformanceWarning = false
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        val settingsIntent = intent.takeIf {
                            it.resolveActivity(context.packageManager) != null
                        } ?: Intent(Settings.ACTION_SETTINGS)
                        batterySettingsLauncher.launch(settingsIntent)
                    },
                ) {
                    Text(stringResource(R.string.open_battery_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPerformanceWarning = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showPerformanceConfirmation) {
        AlertDialog(
            onDismissRequest = { showPerformanceConfirmation = false },
            title = { Text(stringResource(R.string.enable_high_performance_title)) },
            text = { Text(stringResource(R.string.enable_high_performance_confirmation)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPerformanceConfirmation = false
                        AppSettings.setHighPerformanceMode(true)
                    },
                ) {
                    Text(stringResource(R.string.enable))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPerformanceConfirmation = false }) {
                    Text(stringResource(R.string.not_yet))
                }
            },
        )
    }

    if (showListenBrainzTokenDialog) {
        var tokenInput by remember { mutableStateOf(listenBrainzToken) }
        AlertDialog(
            onDismissRequest = { showListenBrainzTokenDialog = false },
            title = { Text(stringResource(R.string.listenbrainz_token)) },
            text = {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text(stringResource(R.string.api_token)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    AppSettings.setListenBrainzToken(tokenInput.trim())
                    showListenBrainzTokenDialog = false
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showListenBrainzTokenDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showLastfmLoginDialog) {
        var usernameInput by remember { mutableStateOf("") }
        var passwordInput by remember { mutableStateOf("") }
        var lastfmError by remember { mutableStateOf<String?>(null) }
        var lastfmLoading by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!lastfmLoading) showLastfmLoginDialog = false },
            title = { Text(stringResource(R.string.lastfm_login)) },
            text = {
                Column {
                    if (lastfmError != null) {
                        Text(
                            text = lastfmError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it },
                        label = { Text(stringResource(R.string.username)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text(stringResource(R.string.password)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        lastfmLoading = true
                        lastfmError = null
                        scrobbleScope.launch {
                            try {
                                // Use the credentials supplied for this build.
                                LastFM.initialize(
                                    apiKey = AppSettings.lastfmApiKey.value,
                                    secret = AppSettings.lastfmSecret.value,
                                )
                                LastFM.getMobileSession(usernameInput.trim(), passwordInput)
                                    .onSuccess { auth ->
                                        AppSettings.setLastfmSessionKey(auth.session.key)
                                        AppSettings.setLastfmUsername(auth.session.name)
                                        AppSettings.setLastfmEnabled(true)
                                        showLastfmLoginDialog = false
                                    }
                                    .onFailure { e ->
                                        lastfmError = e.message ?: context.getString(R.string.login_failed)
                                    }
                            } catch (e: Exception) {
                                lastfmError = e.message ?: context.getString(R.string.login_failed)
                            } finally {
                                lastfmLoading = false
                            }
                        }
                    },
                    enabled = !lastfmLoading && usernameInput.isNotBlank() && passwordInput.isNotBlank(),
                ) {
                    Text(stringResource(if (lastfmLoading) R.string.signing_in else R.string.sign_in))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLastfmLoginDialog = false }, enabled = !lastfmLoading) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showChangelog) {
        AuraChangelogDialog(
            onDismissRequest = { showChangelog = false },
        )
    }

    if (showTasteEditor) {
        com.music.bitchord.ui.onboarding.AuraMainTasteEditorOverlay(
            onDismiss = { showTasteEditor = false },
        )
    }

    if (showAuraUnlockCelebration) {
        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        AlertDialog(
            onDismissRequest = { showAuraUnlockCelebration = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Aura AI Companion Unlocked!", style = MaterialTheme.typography.titleLarge)
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Developed with passion by Kami Likhith",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "You've unlocked Aura AI — the acoustic intelligence companion built directly into AuraMusic.\n\n" +
                                "[+] Core Superpowers:\n" +
                                "• Acoustic Psychology & Chronotype Analysis\n" +
                                "• Musical Taste Roasting & Listening Stats\n" +
                                "• 3-Word Lyric Search (Telugu cinema, Hindi & Global)\n" +
                                "• 1-Tap Playable Smart Song Cards\n" +
                                "• Aura Radar (Shazam Audio Fingerprinting)\n" +
                                "• AI Vocal Stem Separator & Live Karaoke\n" +
                                "• Aura Neural DJ Beatmatching\n\n" +
                                "Connect with Kami Likhith:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(onClick = { uriHandler.openUri("https://github.com/likhith3035") }) {
                            Text("GitHub")
                        }
                        TextButton(onClick = { uriHandler.openUri("https://linkedin.com/in/likhith-kami") }) {
                            Text("LinkedIn")
                        }
                        TextButton(onClick = { uriHandler.openUri("https://www.instagram.com/lucky__likhith") }) {
                            Text("Instagram")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showAuraUnlockCelebration = false
                    onAuraAiChat?.invoke()
                }) {
                    Text("Launch Aura AI")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAuraUnlockCelebration = false }) {
                    Text("Done")
                }
            },
        )
    }

    if (showCustomApiKeysDialog) {
        var grokInput by remember { mutableStateOf(AppSettings.grokApiKey.value) }
        var geminiInput by remember { mutableStateOf(AppSettings.geminiApiKey.value) }
        AlertDialog(
            onDismissRequest = { showCustomApiKeysDialog = false },
            title = { Text("Custom AI API Keys (Optional)") },
            text = {
                Column {
                    Text(
                        text = "Leave empty to use AuraMusic's built-in multi-tier key failover pool.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                    OutlinedTextField(
                        value = grokInput,
                        onValueChange = { grokInput = it },
                        label = { Text("Groq API Key (gsk_...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = geminiInput,
                        onValueChange = { geminiInput = it },
                        label = { Text("Google Gemini API Key (AQ...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    AppSettings.setGrokApiKey(grokInput.trim())
                    AppSettings.setGeminiApiKey(geminiInput.trim())
                    showCustomApiKeysDialog = false
                }) {
                    Text("Save Keys")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomApiKeysDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showAdminPinDialog) {
        AuraAdminPinDialog(
            onDismiss = { showAdminPinDialog = false },
            onSuccess = {
                showAdminPinDialog = false
                showTelemetryPulseSheet = true
            },
        )
    }

    if (showTelemetryPulseSheet) {
        AuraTelemetryPulseSheet(
            onDismiss = { showTelemetryPulseSheet = false },
        )
    }

    if (showSupportDialog) {
        val supportScope = rememberCoroutineScope()
        com.music.bitchord.ui.screens.settings.AuraSupportDialog(
            onDismiss = { showSupportDialog = false },
            onOpenWebsite = {
                com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.openUrl(
                    context,
                    com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.WEBSITE_URL,
                )
            },
            onOpenInstagram = {
                com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.openUrl(
                    context,
                    com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.INSTAGRAM_URL,
                )
            },
            onOpenGitHub = {
                com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.openUrl(
                    context,
                    com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.GITHUB_REPO_URL,
                )
            },
            onEmailDeveloper = {
                supportScope.launch {
                    val report = com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.buildDiagnosticsReport(context)
                    com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.openFeedbackEmail(context, report)
                }
            },
            onReportBug = {
                supportScope.launch {
                    val report = com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.buildDiagnosticsReport(context)
                    com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.openBugReportGitHub(context, report)
                }
            },
            onSuggestFeature = {
                com.music.bitchord.ui.screens.settings.AuraFeedbackSupport.openFeatureSuggestionGitHub(context)
            },
        )
    }
}

/** "3 months of listening" — the unit a backup is actually measured in. */
private fun Context.countOfMonths(months: Int): String = if (months == 0) {
    getString(R.string.no_listening_history)
} else {
    resources.getQuantityString(R.plurals.listening_month_count, months, months)
}

/** Which ceiling the open picker is editing. */
private enum class QualityTarget(val icon: ImageVector) {
    WIFI(Icons.Rounded.Wifi),
    CELLULAR(Icons.Rounded.SignalCellularAlt),
}

@Composable
private fun QualityTarget.localizedTitle(): String = stringResource(
    if (this == QualityTarget.WIFI) R.string.wifi else R.string.mobile_data,
)

@Composable
private fun AudioQuality.localizedLabel(): String = stringResource(
    when (this) {
        AudioQuality.LOW -> R.string.low
        AudioQuality.MEDIUM -> R.string.medium
        AudioQuality.HIGH -> R.string.high
        AudioQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun DownloadQuality.localizedLabel(): String = stringResource(
    when (this) {
        DownloadQuality.STANDARD -> R.string.standard
        DownloadQuality.HIGH -> R.string.high
        DownloadQuality.LOSSLESS -> R.string.lossless
    },
)

@Composable
private fun ThemeMode.localizedLabel(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.system
        ThemeMode.LIGHT -> R.string.light
        ThemeMode.DARK -> R.string.dark
    },
)

@Composable
private fun AutomixPerformanceMode.localizedLabel(): String = stringResource(
    when (this) {
        AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient
        AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced
        AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance
    },
)

/**
 * Hands the device's own effect panel this app's audio session.
 *
 * Shared with [EqualizerScreen], which offers the same escape hatch a second
 * time next to the equaliser it might be an alternative to.
 */
internal fun openEqualizer(context: Context, sessionId: Int) {
    val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
        putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
        putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, context.getString(R.string.no_equalizer), Toast.LENGTH_SHORT).show()
    }
}

/** Above this, the cache limit slider's subtitle warns rather than reassures. */
private const val CACHE_WARNING_MB = 2048

/**
 * Where the cache limit slider's "Unlimited" stop sits: one 512MB step past
 * [AppSettings.MAX_CACHE_LIMIT_BYTES], so the fixed sizes keep their positions.
 */
private const val CACHE_UNLIMITED_STOP_MB = 10 * 1024 + 512

/** "512 MB", "2 GB", "2.5 GB" — whichever reads more naturally at that size. */
private fun formatCacheSize(mb: Int): String {
    if (mb < 1024) return "$mb MB"
    val gb = mb / 1024f
    return if (gb == gb.toInt().toFloat()) "${gb.toInt()} GB" else "%.1f GB".format(Locale.ROOT, gb)
}

/** Who you're signed in as, straight from YouTube Music's account menu. */
@Composable
internal fun AccountCard(
    signedIn: Boolean,
    account: Account?,
    onSignIn: () -> Unit,
    onClick: (() -> Unit)? = null,
    /** Sits inside a [SettingsGroup] that already supplies the card, so draws none of its own. */
    grouped: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (grouped) {
                    Modifier
                } else {
                    Modifier
                        .padding(horizontal = GROUP_INSET)
                        .clip(GroupShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                },
            )
            .then(
                when {
                    signedIn && onClick != null -> Modifier.clickable(onClick = onClick)
                    !signedIn -> Modifier.clickable(onClick = onSignIn)
                    else -> Modifier
                },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (account?.thumbnailUrl != null) {
            AsyncImage(
                model = account.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(52.dp).clip(CircleShape).thumbnailBorder(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = account?.name
                    ?: stringResource(if (signedIn) R.string.signed_in else R.string.not_signed_in),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = account?.email?.takeIf { it.isNotBlank() }
                    ?: stringResource(
                        if (signedIn) R.string.youtube_music_account else R.string.tap_to_sign_in_google,
                    ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!signedIn) {
            Spacer(Modifier.width(8.dp))
            Chevron()
        }
    }
}

/** The quality options for one connection, with what each costs in data. */
@Composable
private fun QualitySheet(
    target: QualityTarget,
    selected: AudioQuality,
    onSelect: (AudioQuality) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = target.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.audio_quality),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(
                        R.string.audio_quality_connection,
                        target.localizedTitle().lowercase(Locale.getDefault()),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

        // Best first — the option most people want shouldn't be last.
        AudioQuality.entries.reversed().forEach { quality ->
            val chosen = quality == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(quality)
                    }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = quality.localizedLabel(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.quality_hourly, quality.detail, quality.hourly),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chosen) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/** CPU budget picker for the background models that prepare Automix. */
@Composable
private fun AutomixPerformanceSheet(
    selected: AutomixPerformanceMode,
    onSelect: (AutomixPerformanceMode) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.automix_performance),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.automix_performance_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)
        AutomixPerformanceMode.entries.forEach { mode ->
            val chosen = mode == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(mode)
                    }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = mode.localizedLabel(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(
                            when (mode) {
                                AutomixPerformanceMode.EFFICIENT -> R.string.automix_mode_efficient_subtitle
                                AutomixPerformanceMode.BALANCED -> R.string.automix_mode_balanced_subtitle
                                AutomixPerformanceMode.PERFORMANCE -> R.string.automix_mode_performance_subtitle
                            },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chosen) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/**
 * What to keep when a track is saved, with what each rung costs on disk.
 *
 * Priced per track rather than per hour, the way [QualitySheet] is. That sheet
 * is answering "what will listening cost me this hour", because a stream is
 * spent again on every replay; this one is answering "what will keeping this
 * cost me", and the answer is charged once. Same widget, different question, so
 * the numbers beside the options are in different units on purpose.
 */
@Composable
private fun DownloadQualitySheet(
    selected: DownloadQuality,
    onSelect: (DownloadQuality) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
        Row(
            modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = stringResource(R.string.download_quality),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.download_quality_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline)

        // Best first, matching [QualitySheet] — and here the best rung is also
        // the default, so the checkmark starts where the eye does.
        DownloadQuality.entries.reversed().forEach { quality ->
            val chosen = quality == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(quality)
                    }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = quality.localizedLabel(),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.quality_per_track, quality.detail, quality.perTrack),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (chosen) {
                    Spacer(Modifier.width(12.dp))
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = stringResource(R.string.selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

// ---- Building blocks --------------------------------------------------------

internal val GroupShape = RoundedCornerShape(14.dp)
internal val GROUP_INSET = 16.dp
internal val ROW_INSET = 16.dp
internal val ICON_SIZE = 22.dp
internal val ICON_GAP = 14.dp

/** Where a row's text starts — dividers are inset to match, as on iOS. */
internal val TEXT_INSET = ROW_INSET + ICON_SIZE + ICON_GAP

/**
 * What is typed into the field under the Settings title, and whether anything
 * on the screen has answered to it.
 *
 * A blank query matches everything, so the screen with the field untouched is
 * the screen as it was before there was a field. Rows ask [matches] as they
 * are composed; the empty state at the foot of the list reads [anyMatch] after
 * every group has had its turn, which is why this is made fresh on each pass
 * rather than remembered.
 */
private class SettingsSearch(query: String) {
    // Trimmed, because a trailing space is a typo rather than a search for
    // something ending in one — and on a phone keyboard it is one keystroke
    // away from every word typed.
    private val needle = query.trim()

    var anyMatch = false
        private set

    fun matches(vararg keywords: String?): Boolean {
        val hit = needle.isEmpty() ||
            keywords.any { it?.contains(needle, ignoreCase = true) == true }
        if (hit) anyMatch = true
        return hit
    }
}

/** Collects the rows of one group that survived the search. */
private class SettingsGroupScope(
    private val search: SettingsSearch,
    private val header: String?,
) {
    class Entry(val divided: Boolean, val content: @Composable () -> Unit)

    val entries = mutableListOf<Entry>()

    /**
     * One searchable setting. [keywords] is everything somebody might type
     * looking for it: its title at least, plus whatever its subtitle or the
     * controls under it say that the title doesn't — "Spotify", say, for the
     * canvas link that lives under Animated cover art.
     *
     * [divided] is false for the rows drawn as part of the row above them
     * rather than as settings in their own right, so they keep hugging their
     * parent when both survive the filter.
     */
    fun row(
        vararg keywords: String?,
        divided: Boolean = true,
        content: @Composable () -> Unit,
    ) {
        // The header counts for every row beneath it: searching "playback"
        // should turn up the playback group entire, not nothing at all.
        if (search.matches(header, *keywords)) entries += Entry(divided, content)
    }
}

/**
 * A [SettingsGroup] whose rows are filtered by the search field, and which
 * takes itself off the screen when none of them are left. Dividers fall
 * between the rows that survived rather than around the gaps left by the ones
 * that didn't, so a filtered card is indistinguishable from a hand-written one.
 */
@Composable
private fun SearchableSettingsGroup(
    search: SettingsSearch,
    header: String? = null,
    footer: String? = null,
    topSpacing: Dp = 26.dp,
    content: @Composable SettingsGroupScope.() -> Unit,
) {
    val scope = SettingsGroupScope(search, header)
    scope.content()
    if (scope.entries.isEmpty()) return
    SettingsGroup(header = header, footer = footer, topSpacing = topSpacing) {
        scope.entries.forEachIndexed { index, entry ->
            when {
                index > 0 && entry.divided -> RowDivider()
                // An undivided row is drawn tight to the top because something
                // it belongs to is usually above it. Filtered down to itself it
                // has nothing to sit under, so it is given that room back.
                index == 0 && !entry.divided -> Spacer(Modifier.height(10.dp))
            }
            entry.content()
        }
    }
}

/**
 * One inset card of rows, with an uppercase header above and an optional
 * plain-language [footer] below. Rows are separated by [RowDivider].
 */
@Composable
internal fun SettingsGroup(
    header: String? = null,
    footer: String? = null,
    /** Room above the card, where there is no [header] to provide it. */
    topSpacing: Dp = 26.dp,
    content: @Composable () -> Unit,
) {
    if (header != null) {
        Text(
            text = header.uppercase(Locale.ROOT),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET,
                top = 26.dp,
                bottom = 8.dp,
            ),
        )
    } else {
        Spacer(Modifier.height(topSpacing))
    }
    val nothingOsMode by AppSettings.nothingOsMode.collectAsStateWithLifecycle()
    val containerColor = if (nothingOsMode) {
        com.music.bitchord.ui.theme.NothingThemeTokens.Surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET)
            .clip(GroupShape)
            .background(containerColor)
            .then(
                if (nothingOsMode) {
                    Modifier.border(
                        1.dp,
                        com.music.bitchord.ui.theme.NothingThemeTokens.Border,
                        GroupShape,
                    )
                } else {
                    Modifier
                },
            ),
    ) {
        content()
    }
    if (footer != null) {
        Text(
            text = footer,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = GROUP_INSET + 4.dp,
                end = GROUP_INSET + 4.dp,
                top = 8.dp,
            ),
        )
    }
}

@Composable
internal fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = TEXT_INSET),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline,
    )
}

/**
 * The standard row: glyph, title, optional subtitle, and on the right either
 * [trailing] (a switch, say) or the current [value] followed by a chevron.
 *
 * [iconPainter] is for the handful of rows whose glyph is a drawable rather
 * than a Material icon — the Dolby double-D, which is a mark and not something
 * to approximate with the nearest speaker outline. Exactly one of it and [icon]
 * is expected; the painter wins where both are given.
 */
@Composable
internal fun SettingsRow(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    subtitleContent: (@Composable () -> Unit)? = null,
    value: String? = null,
    badge: String? = null,
    enabled: Boolean = true,
    iconPainter: Painter? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.45f)
            .heightIn(min = 52.dp)
            .padding(horizontal = ROW_INSET, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (iconPainter != null) {
            Icon(
                painter = iconPainter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
        }
        Spacer(Modifier.width(ICON_GAP))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            if (subtitleContent != null) {
                subtitleContent()
            } else if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (trailing != null) {
            trailing()
        } else if (value != null || onClick != null) {
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 140.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Chevron()
        }
    }
}

/**
 * A toggle that reads as part of the option above it rather than a setting
 * of its own: no icon, no divider, and pulled up close against its parent
 * instead of getting the same breathing room a full [SettingsRow] gets.
 */
@Composable
internal fun SettingsSubRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    badge: String? = null,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(start = ROW_INSET, end = ROW_INSET, top = 0.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 5,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedBorderColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

/** Marks the connection whose ceiling is actually in force right now. */
@Composable
internal fun Badge(text: String) {
    Text(
        text = text.uppercase(Locale.ROOT),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
internal fun Chevron() {
    Icon(
        Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.size(20.dp),
    )
}

/** A continuous setting: label and current value on one line, track beneath. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SliderRow(
    icon: ImageVector,
    title: String,
    value: String,
    sliderValue: Float,
    onSliderValue: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
        inactiveTrackColor = MaterialTheme.colorScheme.outline,
    )
    Column(
        Modifier
            .alpha(if (enabled) 1f else 0.52f)
            .padding(start = ROW_INSET, end = ROW_INSET, top = 12.dp, bottom = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(ICON_SIZE),
            )
            Spacer(Modifier.width(ICON_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = sliderValue,
            onValueChange = onSliderValue,
            enabled = enabled,
            valueRange = valueRange,
            steps = steps,
            colors = colors,
            // Bare track: the step ticks and the end-stop dot are noise when the
            // value is already spelled out on the line above.
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    colors = colors,
                    drawStopIndicator = null,
                    drawTick = { _, _ -> },
                )
            },
            modifier = Modifier.padding(start = ICON_SIZE + ICON_GAP),
        )
    }
}

/** Sign out: centered, accent-coloured, no glyph — the shape of a real one. */
@Composable
internal fun DestructiveRow(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Sliding pill selector, for the handful of settings with two or three states. */
@Composable
internal fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val compact = maxWidth < 360.dp || options.size > 4
        if (compact) {
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.outline)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                options.forEachIndexed { index, label ->
                    val chosen = index == selectedIndex
                    val pill by animateColorAsState(
                        targetValue = if (chosen) MaterialTheme.colorScheme.primary else Color.Transparent,
                        animationSpec = tween(160),
                        label = "segmentPill",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(160),
                        label = "segmentLabel",
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(pill)
                            .clickable(enabled = enabled) {
                                if (!chosen) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.outline)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                options.forEachIndexed { index, label ->
                    val chosen = index == selectedIndex
                    val pill by animateColorAsState(
                        targetValue = if (chosen) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(160),
                        label = "segmentPill",
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (chosen) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(160),
                        label = "segmentLabel",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(pill)
                            .clickable(enabled = enabled) {
                                if (!chosen) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(index)
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsPageTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
    )
}
