package com.music.bitchord

import kotlinx.coroutines.Job
import android.app.PictureInPictureParams
import android.util.Rational
import com.music.bitchord.ui.player.AndroidMusicVideo

import android.view.KeyEvent
import com.music.bitchord.ui.components.DacVolumeHud
import com.music.bitchord.ui.components.DacVolumeKeys
import com.music.bitchord.ui.components.handleDacVolumeKey



import android.Manifest

import android.content.ClipDescription

import android.content.ClipboardManager

import android.content.Context

import android.content.Intent

import android.content.pm.PackageManager

import android.content.res.Configuration

import android.net.Uri

import android.os.Build

import android.os.Bundle

import android.view.View

import android.widget.Toast

import androidx.activity.compose.BackHandler

import androidx.activity.compose.rememberLauncherForActivityResult

import androidx.activity.compose.setContent

import androidx.activity.enableEdgeToEdge

import androidx.activity.result.contract.ActivityResultContracts

import androidx.appcompat.app.AppCompatActivity

import androidx.core.content.ContextCompat

import androidx.compose.animation.AnimatedContent

import androidx.compose.animation.EnterTransition

import androidx.compose.animation.ExitTransition

import androidx.compose.animation.fadeIn

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy

import androidx.compose.animation.fadeOut

import androidx.compose.animation.togetherWith

import androidx.compose.foundation.background

import androidx.compose.foundation.clickable

import androidx.compose.foundation.layout.Arrangement

import androidx.compose.foundation.layout.Box

import androidx.compose.foundation.layout.BoxWithConstraints

import androidx.compose.foundation.layout.Column

import androidx.compose.foundation.layout.PaddingValues

import androidx.compose.foundation.layout.Row

import androidx.compose.foundation.layout.Spacer

import androidx.compose.foundation.layout.WindowInsets

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.foundation.layout.fillMaxSize

import androidx.compose.foundation.layout.fillMaxWidth

import androidx.compose.foundation.layout.height

import androidx.compose.foundation.layout.IntrinsicSize

import androidx.compose.foundation.layout.heightIn

import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.layout.size

import androidx.compose.foundation.layout.width

import androidx.compose.foundation.layout.statusBars

import androidx.compose.foundation.layout.statusBarsPadding

import androidx.compose.foundation.layout.width

import androidx.compose.foundation.layout.widthIn

import androidx.compose.ui.input.nestedscroll.NestedScrollConnection

import androidx.compose.ui.input.nestedscroll.NestedScrollSource

import androidx.compose.ui.input.nestedscroll.nestedScroll

import androidx.compose.ui.unit.Velocity

import androidx.compose.ui.graphics.drawscope.ContentDrawScope

import androidx.compose.foundation.layout.windowInsetsTopHeight

import androidx.compose.foundation.lazy.LazyListState

import androidx.compose.foundation.lazy.grid.rememberLazyGridState

import androidx.compose.foundation.lazy.rememberLazyListState

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.isSystemInDarkTheme

import androidx.compose.foundation.LocalOverscrollFactory

import androidx.compose.material.icons.Icons

import androidx.compose.material.icons.rounded.ArrowUpward

import androidx.compose.material.icons.rounded.Check

import androidx.compose.material.icons.rounded.Close

import androidx.compose.material.icons.rounded.CloudOff

import androidx.compose.material.icons.rounded.History

import androidx.compose.material.icons.rounded.IosShare

import androidx.compose.material.icons.rounded.Person

import androidx.compose.material.icons.rounded.Settings

import androidx.compose.material.icons.rounded.Sort

import androidx.compose.material.icons.rounded.Upgrade

import com.music.bitchord.data.listentogether.ServerConnectionState

import com.music.bitchord.data.newrelease.NewReleaseNotificationHelper

import com.music.bitchord.data.newrelease.NewReleaseWorker

import androidx.compose.material3.DropdownMenu

import androidx.compose.material3.DropdownMenuItem

import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.compose.material3.Icon

import androidx.compose.material3.IconButton

import androidx.compose.material3.MaterialTheme

import androidx.compose.material3.ModalBottomSheet

import androidx.compose.material3.ModalBottomSheetProperties

import androidx.compose.material3.Surface

import androidx.compose.material3.Text

import androidx.compose.material3.TextButton

import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState

import androidx.compose.material3.rememberModalBottomSheetState

import androidx.compose.runtime.Composable

import androidx.compose.runtime.CompositionLocalProvider

import androidx.compose.runtime.derivedStateOf

import androidx.compose.runtime.LaunchedEffect

import androidx.compose.runtime.getValue

import androidx.compose.runtime.mutableIntStateOf

import androidx.compose.runtime.mutableStateOf

import androidx.compose.runtime.remember

import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier

import androidx.compose.ui.semantics.Role

import androidx.compose.ui.draw.clip

import androidx.compose.ui.draw.drawWithContent

import androidx.compose.ui.draw.rotate

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.ui.focus.FocusRequester

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.RectangleShape

import androidx.compose.ui.platform.LocalClipboardManager

import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.platform.LocalSoftwareKeyboardController

import androidx.compose.ui.platform.LocalDensity

import androidx.compose.ui.platform.LocalView

import androidx.compose.ui.res.stringResource

import androidx.compose.ui.text.AnnotatedString

import androidx.compose.ui.text.input.KeyboardType

import androidx.compose.ui.text.style.TextAlign

import androidx.compose.ui.unit.Dp

import androidx.compose.ui.unit.dp

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import androidx.lifecycle.viewmodel.compose.viewModel

import com.music.bitchord.auth.DiscordLoginScreen

import com.music.bitchord.auth.WebSessionMode

import com.music.bitchord.auth.YtMusicLoginScreen

import com.music.bitchord.data.AppUpdateChecker

import com.music.bitchord.data.LocalMediaRepository

import com.music.bitchord.data.listentogether.JamInviteLink

import com.music.bitchord.data.listentogether.ListenTogether

import com.music.bitchord.data.listentogether.partyQueueIndexOf

import com.music.bitchord.data.NerdStats

import com.music.bitchord.data.TrackLog

import com.music.bitchord.data.innertube.InnertubeParser

import com.music.bitchord.data.model.BrowseType

import com.music.bitchord.data.model.HomeShelf

import com.music.bitchord.data.model.LikeStatus

import com.music.bitchord.data.model.PlaybackSourceType

import com.music.bitchord.data.model.SearchFilter

import com.music.bitchord.data.model.SearchResult

import com.music.bitchord.data.model.ShelfItem

import com.music.bitchord.data.model.Song

import com.music.bitchord.data.model.isUnresolvedSpotify

import com.music.bitchord.data.model.UiState

import com.music.bitchord.data.model.UserPlaylist

import com.music.bitchord.data.model.EntityType

import com.music.bitchord.data.model.SearchHistoryEntity

import kotlinx.coroutines.Dispatchers

import kotlinx.coroutines.withContext

import com.music.bitchord.data.model.durationMillis

import com.music.bitchord.data.scrobbling.LastFM

import com.music.bitchord.data.settings.AppSettings

import com.music.bitchord.data.settings.LibrarySort

import com.music.bitchord.data.settings.ThemeMode

import com.music.bitchord.ui.components.AccountProfileSelector

import com.music.bitchord.ui.components.FloatingPartyPill

import com.music.bitchord.ui.components.SpotifyImportAlert

import com.music.bitchord.ui.screens.AccountAndScrobblingScreen

import com.music.bitchord.ui.screens.DiscordDialog

import com.music.bitchord.ui.screens.DiscordDialogHost

import com.music.bitchord.ui.screens.DiscordScreen

import com.music.bitchord.ui.screens.EqualizerScreen

import com.music.bitchord.ui.screens.HistoryScreen

import com.music.bitchord.ui.screens.LibraryReplayEntry

import com.music.bitchord.ui.screens.libraryDeviceItems

import com.music.bitchord.ui.screens.SPOTIFY_BROWSE_ID

import com.music.bitchord.ui.screens.libraryLinks

import com.music.bitchord.ui.screens.CACHE_FOLDER_BROWSE_ID

import com.music.bitchord.ui.screens.ListenTogetherScreen

import com.music.bitchord.ui.screens.PartyServerEditor

import com.music.bitchord.ui.screens.SettingsScreen

import com.music.bitchord.ui.screens.SourceEditorAlert

import com.music.bitchord.ui.screens.SourcesScreen

import com.music.bitchord.ui.screens.AuraOfflineScreen

import com.music.bitchord.ui.about.AuraV3WhatsNewDialog

import com.music.bitchord.ui.splash.AuraSplashScreen
import com.music.bitchord.ui.onboarding.AuraOnboardingScreen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.CubicBezierEasing

import com.music.bitchord.data.sources.TrackMatcher

import com.music.bitchord.ui.screens.SpotifyCanvasAuthScreen

import com.music.bitchord.ui.screens.SpotifyLibraryScreen

import com.music.bitchord.data.link.ParsedYouTubeLink

import com.music.bitchord.data.link.ResolvedYouTubeLink

import com.music.bitchord.data.link.YouTubeLinkKind

import com.music.bitchord.data.link.YouTubeLinkResolver

import com.music.bitchord.data.link.YouTubeResumeStore

import com.music.bitchord.data.settings.EqualizerMode

import com.music.bitchord.playback.EqualizerPreset

import com.music.bitchord.data.spotify.SPOTIFY_PAGE_PREFIX

import com.music.bitchord.playback.AudioCache

import com.music.bitchord.playback.LinkRequest

import com.music.bitchord.playback.MusicLink

import com.music.bitchord.playback.OriginalVersion

import com.music.bitchord.playback.AuraAppShortcuts
import com.music.bitchord.playback.AuraShortcutTarget
import com.music.bitchord.playback.PlayerDeepLink

import com.music.bitchord.playback.QueueBuilder

import com.music.bitchord.playback.QueueCoordinator

import com.music.bitchord.playback.QueueCoordinator.asQueueEntry

import com.music.bitchord.playback.QueueShuffle

import com.music.bitchord.playback.QueueSource

import com.music.bitchord.data.model.QueueTier

import com.music.bitchord.playback.autoplayEnabledFor

import com.music.bitchord.playback.autoplaySectionStart

import com.music.bitchord.playback.beginRadioQueue

import com.music.bitchord.playback.commitRadioQueue

import com.music.bitchord.playback.fromAutoplay

import com.music.bitchord.playback.hasYouTubeOriginal

import com.music.bitchord.playback.loadAutoplayTracks

import com.music.bitchord.playback.playSongs

import com.music.bitchord.playback.toMediaItem

import com.music.bitchord.playback.toSong

import com.music.bitchord.playback.toDirectYouTubeMediaItem

import com.music.bitchord.playback.toggleAutoplay

import com.music.bitchord.playback.toggleShuffle

import com.music.bitchord.playback.upgradeQuality

import com.music.bitchord.playback.revertToOriginal

import com.music.bitchord.playback.swapToVersion

import com.music.bitchord.playback.smart.VersionAudioAligner

import com.music.bitchord.download.DownloadSession

import com.music.bitchord.download.DownloadStore

import com.music.bitchord.download.MediaTagger

import com.music.bitchord.download.DownloadTarget

import com.music.bitchord.download.Downloads

import com.music.bitchord.ui.components.BrowseActionsMenu

import com.music.bitchord.ui.components.BrowseTarget

import com.music.bitchord.ui.components.ConfirmationAlert

import com.music.bitchord.ui.components.AuraActionSheet

import com.music.bitchord.ui.components.DownloadManagerSheet

import com.music.bitchord.ui.components.IosMenuPopover

import com.music.bitchord.ui.components.MenuAnchor

import com.music.bitchord.ui.components.menuAnchor

import com.music.bitchord.ui.components.PlaylistPickerSheet

import com.music.bitchord.ui.components.ReorderPlaylistSheet

import com.music.bitchord.ui.components.LongPressOrigin

import com.music.bitchord.ui.components.CopiedYouTubeLinkBanner

import com.music.bitchord.ui.components.SongActionsMenu

import com.music.bitchord.ui.rememberIsForeground

import com.music.bitchord.ui.player.SongShareSheet
import com.music.bitchord.ui.player.MusicVideoEngine

import com.music.bitchord.ui.components.HeldContextMenu

import com.music.bitchord.ui.components.HeldItem

import androidx.media3.session.MediaController

import com.music.bitchord.playback.QualityUpgrade

import com.music.bitchord.playback.rememberMediaController

import com.music.bitchord.playback.rememberPlayerState

import com.music.bitchord.playback.setQueueDragActive
import com.music.bitchord.playback.toPartyTrack

import com.music.bitchord.ui.MainViewModel

import com.music.bitchord.ui.SearchSource

import com.music.bitchord.ui.components.BottomFadeScrim

import com.music.bitchord.ui.components.FloatingBarsTapGuard

import com.music.bitchord.ui.components.BottomTab

import com.music.bitchord.ui.components.FLOATING_BAR_MAX_WIDTH

import com.music.bitchord.ui.components.FloatingBottomBar

import com.music.bitchord.ui.components.GlassNavBar

import com.music.bitchord.ui.components.floatingtabbar.rememberFloatingTabBarScrollConnection

import com.music.bitchord.ui.components.FrostedTopBar

import com.music.bitchord.ui.components.LastfmLoginAlert

import com.music.bitchord.ui.components.LocalAppBackdrop

import com.music.bitchord.ui.components.LocalLiquidGlassEnabled

import com.music.bitchord.ui.components.backdrop.backdrops.LayerBackdrop

import com.music.bitchord.ui.components.backdrop.backdrops.layerBackdrop

import com.music.bitchord.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.music.bitchord.ui.components.backdrop.backdrops.rememberSnapshotBackdrop
import com.music.bitchord.ui.components.backdrop.backdrops.snapshotBackdropSource

import com.music.bitchord.ui.components.isGlassSupported

import com.music.bitchord.data.sources.SourceConfig

import com.music.bitchord.data.sources.SourceKind

import com.music.bitchord.data.sources.SourceRegistry

import com.music.bitchord.ui.components.ListenBrainzTokenAlert

import com.music.bitchord.ui.components.MiniPlayer

import com.music.bitchord.ui.components.QueueActionNotice

import com.music.bitchord.ui.components.QueueActionNoticeHost

import com.music.bitchord.ui.components.TopBarAccountButton
import com.music.bitchord.ui.components.TopBarActionCircle

import com.music.bitchord.ui.screens.SegmentedControl

import com.music.bitchord.ui.components.SearchField

import com.music.bitchord.sharedui.resources.Res as SharedRes

import com.music.bitchord.sharedui.resources.search_hint

import com.music.bitchord.sharedui.resources.search_library_hint

import com.music.bitchord.ui.components.TopBarDownloadButton

import com.music.bitchord.ui.components.optimizedHazeEffect

import com.music.bitchord.ui.components.topBarContentPadding

import androidx.compose.material.icons.rounded.Upgrade

import com.music.bitchord.ui.components.AppLanguageDialog

import com.music.bitchord.ui.components.TranslationLanguageDialog

import com.music.bitchord.ui.components.LyricsSourcesDialog

import com.music.bitchord.ui.components.ServerEditorHost

import com.music.bitchord.data.announcements.RemoteAnnouncementsManager
import com.music.bitchord.ui.components.AnnouncementCardDialog
import com.music.bitchord.ui.components.RemoteMaintenanceBannerStrip
import com.music.bitchord.ui.components.UpdateAvailableDialog

import com.music.bitchord.ui.components.WebDavConflictAlert

import com.music.bitchord.ui.components.FieldConfig

import com.music.bitchord.ui.icons.BitChordIcons

import androidx.media3.common.Player

import com.music.bitchord.data.YtMusicRepository

import com.music.bitchord.ui.player.NowPlayingScreen

import com.music.bitchord.ui.player.PlayerSheetMotion

import androidx.compose.ui.geometry.Offset

import androidx.compose.ui.draw.drawBehind

import androidx.compose.ui.window.DialogWindowProvider

import androidx.compose.ui.graphics.Shape

import androidx.compose.ui.graphics.Outline

import androidx.compose.ui.geometry.Size

import androidx.compose.ui.geometry.Rect

import androidx.compose.ui.unit.LayoutDirection

import androidx.compose.ui.unit.Density

import androidx.compose.material3.SheetState

import androidx.compose.material3.SheetValue

import androidx.compose.material3.BottomSheetDefaults

import androidx.compose.ui.platform.LocalWindowInfo

import androidx.compose.ui.unit.IntOffset

import androidx.compose.foundation.layout.offset

import com.music.bitchord.ui.components.MiniPlayerPull

import androidx.compose.runtime.DisposableEffect

import androidx.compose.ui.layout.onSizeChanged

import com.music.bitchord.ui.player.LocalPlayerDock

import com.music.bitchord.ui.player.PlayerDock

import com.music.bitchord.ui.screens.DetailScreen

import com.music.bitchord.ui.screens.ExploreScreen

import com.music.bitchord.ui.screens.LocalMusicScreen

import com.music.bitchord.ui.screens.HomeScreen

import com.music.bitchord.ui.screens.LibraryGridPage

import com.music.bitchord.ui.screens.LibraryScreen

import com.music.bitchord.ui.screens.MoodGenrePlaylistsScreen

import com.music.bitchord.ui.screens.SearchScreen

import com.music.bitchord.data.settings.SongSort

import com.music.bitchord.ui.replay.ReplayScreen

import com.music.bitchord.ui.replay.cards

import com.music.bitchord.ui.replay.ReplayShareSheet

import com.music.bitchord.ui.replay.ReplayStories

import com.music.bitchord.ui.replay.ReplayStoryPage

import com.music.bitchord.ui.replay.rememberReplayState

import com.music.bitchord.ui.theme.BitChordTheme

import com.music.bitchord.ui.theme.rememberArtworkPalette

import com.music.bitchord.data.canvas.AppleArtistArtRepository

import com.music.bitchord.data.canvas.keyColors

import com.music.bitchord.ui.theme.SystemBarIcons

import com.music.bitchord.ui.utils.guardSheetFromContentTouches

import com.music.bitchord.ui.utils.rememberIosOverscrollFactory

import com.music.bitchord.ui.performance.resolvePerformanceRefreshRate

import dev.chrisbanes.haze.HazeState

import dev.chrisbanes.haze.hazeSource

import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi

import dev.chrisbanes.haze.materials.HazeMaterials

import kotlinx.coroutines.launch

import kotlinx.coroutines.delay

import java.util.Locale

import com.music.bitchord.audio.AuraIntroAudioCue

import com.music.bitchord.ui.splash.AuraSplashScreen

import com.music.bitchord.ui.home.AuraFeature

import com.music.bitchord.ui.player.SmartSleepTimerSheet

import com.music.bitchord.ui.ai.AuraOrbIcon

import com.music.bitchord.data.ai.AuraBehaviorEngine

import com.music.bitchord.ui.ai.AuraChatScreen

import com.music.bitchord.ui.ai.AuraRadarOverlay

import com.music.bitchord.voice.AuraVoiceCommandParser
import com.music.bitchord.voice.AuraVoiceExecutor
import com.music.bitchord.voice.BitChordVoiceOverlay
import com.music.bitchord.voice.VoiceCommand
import com.music.bitchord.voice.VoiceConfirmationPillHost
import com.music.bitchord.voice.VoiceLaunchRelay
import com.music.bitchord.voice.rememberVoiceUiBridge
import com.music.bitchord.ui.player.PlayerPanelRequest
import com.music.bitchord.ui.player.PlayerPanelRequestKind

import com.music.bitchord.ui.ai.AuraKaraokeSheet

import com.music.bitchord.ui.ai.AuraNeuralDjSheet





/** A full first screen of a native YouTube Music radio before AutoPlay tops it up. */

/** How much of an artist page's header scrolls away before the top fade begins. */

private const val TOP_FADE_START = 0.55f



/** How much of the header's height the fade takes to reach full strength. */

private const val TOP_FADE_RAMP = 0.3f



private const val INITIAL_RADIO_TRACKS = 24



internal fun shouldSkipAfterDislike(

    previousStatus: LikeStatus,

    targetVideoId: String,

    currentVideoId: String?,

): Boolean = previousStatus != LikeStatus.DISLIKE && targetVideoId == currentVideoId







object AuraPipState {
    val isInPip = kotlinx.coroutines.flow.MutableStateFlow(false)
}

object AuraSignInLauncher {
    val requestedSession = kotlinx.coroutines.flow.MutableStateFlow<WebSessionMode?>(null)
}

object AuraIntroLauncher {
    val replayOnboarding = kotlinx.coroutines.flow.MutableStateFlow(false)
    val openWhatsNew = kotlinx.coroutines.flow.MutableStateFlow(false)
    val openTastePicker = kotlinx.coroutines.flow.MutableStateFlow(false)
    val openExperienceDialog = kotlinx.coroutines.flow.MutableStateFlow(false)
}

class MainActivity : AppCompatActivity() {

    companion object {
        private var instance: java.lang.ref.WeakReference<MainActivity>? = null

        fun setScreenBrightness(brightness: Float) {
            val act = instance?.get() ?: return
            act.runOnUiThread {
                val lp = act.window.attributes
                lp.screenBrightness = if (brightness < 0f) -1f else brightness.coerceIn(0.01f, 1.0f)
                act.window.attributes = lp
            }
        }

        fun finishApp() {
            val act = instance?.get() ?: return
            act.runOnUiThread {
                runCatching { act.finishAndRemoveTask() }
            }
        }

        fun activeActivity(): MainActivity? = instance?.get()

        fun getScreenBrightness(): Float {
            val act = instance?.get() ?: return 0.5f
            val b = act.window.attributes.screenBrightness
            return if (b < 0f) {
                try {
                    val sys = android.provider.Settings.System.getInt(
                        act.contentResolver,
                        android.provider.Settings.System.SCREEN_BRIGHTNESS,
                    )
                    (sys / 255f).coerceIn(0.01f, 1.0f)
                } catch (_: Exception) {
                    0.5f
                }
            } else {
                b.coerceIn(0.01f, 1.0f)
            }
        }
    }

    override fun onDestroy() {
        if (instance?.get() === this) instance = null
        super.onDestroy()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (AppSettings.enablePipPopup.value) {
            enterPictureInPictureIfApplicable()
        }
    }

    private fun enterPictureInPictureIfApplicable(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        if (!AppSettings.enablePipPopup.value) return false
        val isVideoPlaying = MusicVideoEngine.playing.value && MusicVideoEngine.shownVideoId.value != null
        if (!isVideoPlaying) return false

        val aspect = MusicVideoEngine.aspect.value.coerceIn(0.5f, 2.39f)
        val numerator = (aspect * 1000).toInt()
        val denominator = 1000
        val rational = Rational(numerator, denominator)

        val params = PictureInPictureParams.Builder()
            .setAspectRatio(rational)
            .build()
        return try {
            enterPictureInPictureMode(params)
        } catch (_: Exception) {
            false
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        AuraPipState.isInPip.value = isInPictureInPictureMode
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(
            com.music.bitchord.ui.utils.AppLocaleManager.wrapBaseContext(newBase),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        instance = java.lang.ref.WeakReference(this)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC

        enableEdgeToEdge()

        // Before the composition, so a cold launch from a widget's artwork has

        // the request already standing by the time BitChordApp first reads it.

        PlayerDeepLink.consume(intent)

        JamInviteLink.consume(intent)

        // Likewise for a link tapped or shared from another app — see [MusicLink].

        MusicLink.consume(intent)

        VoiceLaunchRelay.consume(intent)

        VoiceLaunchRelay.registerDynamicShortcut(this)

        AuraAppShortcuts.consume(intent)

        AuraAppShortcuts.registerDynamicShortcuts(this)

        // Remote announcement popups deferred for v3.6.0 (re-enable in v3.7.0)
        // RemoteAnnouncementsManager.fetchOnStartup(this)

        NewReleaseNotificationHelper.ensureChannel(this)

        if (AppSettings.newReleaseAlertsEnabled.value) {

            NewReleaseWorker.schedule(this, AppSettings.newReleaseAlertFrequencyHours.value)

        }

        setContent {

            val theme by AppSettings.themeMode.collectAsStateWithLifecycle()

            val highPerformance by AppSettings.highPerformanceMode.collectAsStateWithLifecycle()

            val liquidGlassEnabled by AppSettings.liquidGlass.collectAsStateWithLifecycle()

            val iosOverscrollFactory = rememberIosOverscrollFactory()

            val performanceRefreshRate by AppSettings.performanceRefreshRate.collectAsStateWithLifecycle()

            val composeView = LocalView.current

            LaunchedEffect(highPerformance, performanceRefreshRate, composeView) {

                applyPerformanceMode(highPerformance, performanceRefreshRate, composeView)

            }

            val darkTheme = when (theme) {

                ThemeMode.SYSTEM -> isSystemInDarkTheme()

                ThemeMode.LIGHT -> false

                ThemeMode.DARK -> true

            }

            val nothingOs by AppSettings.nothingOsMode.collectAsStateWithLifecycle()

            val selectedAppLanguage by AppSettings.appLanguage.collectAsStateWithLifecycle()

            val baseContext = LocalContext.current

            val baseConfiguration = androidx.compose.ui.platform.LocalConfiguration.current

            val effectiveLanguageTag = com.music.bitchord.ui.utils.AppLocaleManager.effectiveTag(selectedAppLanguage)

            val (localizedContext, localizedConfig) = remember(baseContext, baseConfiguration, effectiveLanguageTag) {

                com.music.bitchord.ui.utils.AppLocaleManager.createLocalizedPair(

                    baseContext = baseContext,

                    baseConfig = baseConfiguration,

                    tag = effectiveLanguageTag,

                )

            }

            val localizedLayoutDirection = if (

                com.music.bitchord.ui.utils.AppLocaleManager.isRtl(effectiveLanguageTag)

            ) {

                LayoutDirection.Rtl

            } else {

                androidx.compose.ui.platform.LocalLayoutDirection.current

            }

            CompositionLocalProvider(

                LocalContext provides localizedContext,

                androidx.compose.ui.platform.LocalConfiguration provides localizedConfig,

                androidx.compose.ui.platform.LocalLayoutDirection provides localizedLayoutDirection,

            ) {

            BitChordTheme(darkTheme = darkTheme, nothingOs = nothingOs) {

                val activeAnnouncement by RemoteAnnouncementsManager.activeAnnouncement.collectAsStateWithLifecycle()
                activeAnnouncement?.let { card ->
                    AnnouncementCardDialog(
                        card = card,
                        onDismiss = { RemoteAnnouncementsManager.dismissCurrent(markAsSeen = true) },
                    )
                }

                val remoteControls by RemoteAnnouncementsManager.controls.collectAsStateWithLifecycle()
                val bannerDismissed by RemoteAnnouncementsManager.bannerDismissed.collectAsStateWithLifecycle()
                if (remoteControls.maintenanceBanner.enabled &&
                    remoteControls.maintenanceBanner.message.isNotBlank() &&
                    !bannerDismissed
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        RemoteMaintenanceBannerStrip(
                            banner = remoteControls.maintenanceBanner,
                            onDismiss = { RemoteAnnouncementsManager.dismissBanner() },
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }
                }

                // The glass surfaces sample this layer, and a layer records only

                // what is drawn into it — which, for BitChord, is a page that

                // paints no background of its own. Everywhere a page is not

                // showing artwork the recording is transparent, so the glass had

                // nothing to blur there and you saw straight through it to the

                // sharp page underneath: album art came through the bar blurred

                // and text came through it untouched. The window's background is

                // the floor the pages have always been drawn against, so it is

                // laid down here too and the recording is opaque like the screen.

                val windowBackground = MaterialTheme.colorScheme.background

                val paintBackdrop: ContentDrawScope.() -> Unit = remember(windowBackground) {

                    {

                        drawRect(windowBackground)

                        drawContent()

                    }

                }

                val appBackdrop = rememberLayerBackdrop(onDraw = paintBackdrop)

                CompositionLocalProvider(

                    LocalOverscrollFactory provides iosOverscrollFactory,

                    LocalLiquidGlassEnabled provides liquidGlassEnabled,

                    LocalAppBackdrop provides appBackdrop,

                ) {

                // The window's width, measured rather than asked for.

                //

                // `Configuration.screenWidthDp` is the wrong question here: in a

                // freeform or desktop window it can report the display rather

                // than the window it is actually in, and it lands a beat late

                // when that window is dragged. The layout downstream splits in

                // two on the strength of this number and sizes both halves from

                // it, so a stale one is a player pane sized for a window that no

                // longer exists and a page squeezed to a sliver to pay for it.

                // A measured constraint cannot be stale — it is the very width

                // the split is about to be laid out in.

                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val inPip by AuraPipState.isInPip.collectAsStateWithLifecycle()
                    if (inPip) {
                        val pipVideoId by MusicVideoEngine.shownVideoId.collectAsStateWithLifecycle()
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (pipVideoId != null) {
                                AndroidMusicVideo(
                                    videoId = pipVideoId!!,
                                    fit = true,
                                    onRenderedChanged = {},
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    } else {

                    var showSplash by rememberSaveable { mutableStateOf(true) }

                    var mountApp by remember { mutableStateOf(false) }

                    var showOnboarding by rememberSaveable { mutableStateOf(false) }

                    var showWhatsNew by rememberSaveable { mutableStateOf(false) }



                    LaunchedEffect(Unit) {

                        // Allow the splash screen to paint immediately on the GPU before mounting heavy app UI

                        delay(64)

                        mountApp = true

                    }



                    if (mountApp || !showSplash) {

                        BitChordApp(

                            darkTheme = darkTheme,

                            windowWidth = maxWidth,

                            windowHeight = maxHeight,

                            appBackdrop = appBackdrop,

                            )

                    }

                    val onboardingCompleted by AppSettings.onboardingCompleted.collectAsStateWithLifecycle()

                    val lastSeenWhatsNewVersion by AppSettings.lastSeenWhatsNewVersion.collectAsStateWithLifecycle()

                    val reduceSplashAnim by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

                    val startupChimeEnabled by AppSettings.startupChimeEnabled.collectAsStateWithLifecycle()

                    val replayOnboardingReq by AuraIntroLauncher.replayOnboarding.collectAsStateWithLifecycle()

                    val manualWhatsNewReq by AuraIntroLauncher.openWhatsNew.collectAsStateWithLifecycle()

                    val manualTastePickerReq by AuraIntroLauncher.openTastePicker.collectAsStateWithLifecycle()

                    val manualExperienceReq by AuraIntroLauncher.openExperienceDialog.collectAsStateWithLifecycle()

                    val pendingPlayerDeepLink by com.music.bitchord.playback.PlayerDeepLink.pending.collectAsStateWithLifecycle()

                    val pendingMusicLink by com.music.bitchord.playback.MusicLink.pending.collectAsStateWithLifecycle()

                    val pendingJamLink by com.music.bitchord.data.listentogether.JamInviteLink.pending.collectAsStateWithLifecycle()

                    val pendingVoiceShortcut by VoiceLaunchRelay.pending.collectAsStateWithLifecycle()

                    val pendingExternalVoice by VoiceLaunchRelay.pendingExternalCommand.collectAsStateWithLifecycle()

                    val pendingAppShortcut by AuraAppShortcuts.pending.collectAsStateWithLifecycle()

                    val fastTrackSplash = pendingPlayerDeepLink || pendingMusicLink != null || pendingJamLink != null || pendingVoiceShortcut || pendingExternalVoice != null || pendingAppShortcut != null

                    if (showSplash) {

                        AuraSplashScreen(

                            onFinished = {
                                showSplash = false
                                if (!onboardingCompleted) {
                                    showOnboarding = true
                                } else if (!fastTrackSplash && lastSeenWhatsNewVersion < AppSettings.CURRENT_WHATS_NEW_VERSION) {
                                    showWhatsNew = true
                                }
                            },

                            onPlayIntroCue = {

                                AuraIntroAudioCue.playChime(this@MainActivity)

                            },

                            reduceAnimation = reduceSplashAnim,

                            fastTrack = fastTrackSplash,

                            playAudioCue = startupChimeEnabled,

                        )

                    } else if (showWhatsNew || manualWhatsNewReq) {

                        AuraV3WhatsNewDialog(

                            onDismissRequest = {

                                AppSettings.setLastSeenWhatsNewVersion(AppSettings.CURRENT_WHATS_NEW_VERSION)

                                showWhatsNew = false

                                AuraIntroLauncher.openWhatsNew.value = false

                            },

                            onExploreParty = {

                                AppSettings.setLastSeenWhatsNewVersion(AppSettings.CURRENT_WHATS_NEW_VERSION)

                                showWhatsNew = false

                                AuraIntroLauncher.openWhatsNew.value = false

                                AuraIntroLauncher.openTastePicker.value = true

                            },

                        )

                    }

                    if (manualTastePickerReq) {

                        com.music.bitchord.ui.onboarding.AuraMainTasteEditorOverlay(

                            onDismiss = { AuraIntroLauncher.openTastePicker.value = false },

                        )

                    }

                    com.music.bitchord.ui.components.AuraExperiencePromptHost(
                        isBlocked = showSplash || showOnboarding || showWhatsNew ||
                            manualWhatsNewReq || manualTastePickerReq ||
                            replayOnboardingReq || fastTrackSplash,
                        manualOpen = manualExperienceReq,
                        onClearManualOpen = { AuraIntroLauncher.openExperienceDialog.value = false },
                    )

                    AnimatedVisibility(

                        visible = !showSplash && (replayOnboardingReq || (showOnboarding && !onboardingCompleted)),

                        enter = fadeIn(tween(350)),

                        exit = slideOutVertically(

                            animationSpec = tween(520, easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f))

                        ) { it } + fadeOut(tween(380)),

                    ) {

                        AuraOnboardingScreen(

                            onSignInGoogle = {
                                AppSettings.setLastSeenWhatsNewVersion(AppSettings.CURRENT_WHATS_NEW_VERSION)
                                showOnboarding = false
                                AuraIntroLauncher.replayOnboarding.value = false
                                AuraSignInLauncher.requestedSession.value = WebSessionMode.SIGN_IN
                            },

                            onSkipSignIn = {
                                AppSettings.setLastSeenWhatsNewVersion(AppSettings.CURRENT_WHATS_NEW_VERSION)
                                showOnboarding = false
                                AuraIntroLauncher.replayOnboarding.value = false
                            },

                        )

                    }

                    } // close else for inPip

                }

                }

            }

            }

        }

    }



    /**

     * Requests a window refresh rate without forcing a display mode or

     * resolution. Android may still lower it for temperature, battery state or

     * hardware limits, which is why Settings describes this as a preference.

     */

    /**
     * The volume keys move the DAC's own volume while direct USB output owns
     * it: Android's music stream no longer reaches that DAC, so the system
     * volume would change nothing anyone hears. Handled here rather than left
     * to the media session so the app's own HUD answers instead of Android's
     * remote-volume panel; in the background the session takes them. A sheet
     * in a window of its own asks the same through [DacVolumeKeys].
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        handleDacVolumeKey(event) || super.dispatchKeyEvent(event)

    private fun applyPerformanceMode(enabled: Boolean, refreshRate: Int, composeView: View) {

        val supportedRefreshRate = composeView.display.resolvePerformanceRefreshRate(refreshRate)

        window.attributes = window.attributes.apply {

            preferredRefreshRate = if (enabled) supportedRefreshRate.toFloat() else 0f

        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {

            window.setFrameRatePowerSavingsBalanced(!enabled)

            composeView.requestedFrameRate = if (enabled) {

                supportedRefreshRate.toFloat()

            } else {

                View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT

            }

        }

    }



    /**

     * The other half of the relay. This activity is `singleTask`, so once it is

     * running a second tap on the widget does not rebuild anything — it arrives

     * here, and [onCreate] never runs again.

     */

    override fun onNewIntent(intent: Intent) {

        super.onNewIntent(intent)

        // Replaces what getIntent() returns, so the extra this consumes is the

        // one that just arrived and not the one the task was started with.

        setIntent(intent)

        PlayerDeepLink.consume(intent)

        JamInviteLink.consume(intent)

        MusicLink.consume(intent)

        VoiceLaunchRelay.consume(intent)

        AuraAppShortcuts.consume(intent)

    }

}



@androidx.compose.runtime.Stable
internal class BitChordOverlayState {
    var selectedTab by mutableIntStateOf(0)
    var showNowPlaying by mutableStateOf(false)
    var playerPanelRequest by mutableStateOf<PlayerPanelRequest?>(null)
    var playerPanelRequestId by mutableIntStateOf(0)
    var showLibraryMilestones by mutableStateOf(false)
    var initialLibraryMilestoneId by mutableStateOf<String?>(null)
    var sharingLibraryMilestone by mutableStateOf(false)
    var webSession by mutableStateOf<WebSessionMode?>(null)
    var showSettings by mutableStateOf(false)
    var settingsInitialRoute by mutableStateOf(com.music.bitchord.ui.screens.settings.SettingsRoute.HUB)
    var showReplay by mutableStateOf(false)
    var replayLandingPage by mutableStateOf(ReplayStoryPage.INTRO)
    var replayStory by mutableStateOf<ReplayStoryPage?>(null)
    var showReplayShare by mutableStateOf(false)
    var replaySharePage by mutableStateOf<ReplayStoryPage?>(null)
    var settingsSubScreen by mutableStateOf<String?>(null)
    var showAccountScrobbling by mutableStateOf(false)
    var showSources by mutableStateOf(false)
    var showListenTogether by mutableStateOf(false)
    var showEqualizer by mutableStateOf(false)
    var showSleepTimer by mutableStateOf(false)
    var showSpotifyCanvasAuth by mutableStateOf(false)
    var showAuraChat by mutableStateOf(false)
    var showAuraRadar by mutableStateOf(false)
    var showAuraKaraoke by mutableStateOf(false)
    var showAuraDj by mutableStateOf(false)
    var sourceAlert by mutableStateOf<SourceAlertState?>(null)
    var editingPartyServer by mutableStateOf(false)
    var showHistory by mutableStateOf(false)
    var libraryShowAll by mutableStateOf<HomeShelf?>(null)
    var detailActiveShelf by mutableStateOf<HomeShelf?>(null)
    var librarySortMenuOpen by mutableStateOf(false)
    var showLyricsSources by mutableStateOf(false)
    var showAppLanguage by mutableStateOf(false)
    var showTranslationLanguage by mutableStateOf(false)
    var showAccountSelector by mutableStateOf(false)
    var showListenBrainzLogin by mutableStateOf(false)
    var showLastfmLogin by mutableStateOf(false)
    var showWebDavEditor by mutableStateOf(false)
    var showSmbEditor by mutableStateOf(false)
    var showDownloadManager by mutableStateOf(false)
    var showDiscord by mutableStateOf(false)
    var showSpotify by mutableStateOf(false)
    var showDiscordLogin by mutableStateOf(false)
    var discordDialog by mutableStateOf<DiscordDialog?>(null)
    var songActions by mutableStateOf<Song?>(null)
    var songToShare by mutableStateOf<Song?>(null)
    var songSharePositionMs by androidx.compose.runtime.mutableLongStateOf(0L)
    var collectionToShare by mutableStateOf<com.music.bitchord.ui.player.CollectionShareTarget?>(null)
    var showLyricsOffset by mutableStateOf(false)
    var menuFromPlayer by mutableStateOf(false)
    var songMenuOrigin by mutableStateOf<HeldItem?>(null)
    var songMenuAnchor by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)
    var playerLiveCanvas by mutableStateOf(false)
    var linksLoading by mutableStateOf(false)
    var playlistTarget by mutableStateOf<Song?>(null)
    var playlistBatchTargets by mutableStateOf<List<Song>>(emptyList())
    var creatingPlaylist by mutableStateOf(false)
    var showSpotifyImportDialog by mutableStateOf(false)
    var browseActions by mutableStateOf<BrowseTarget?>(null)
    var browseMenuOrigin by mutableStateOf<HeldItem?>(null)
    var browseMenuAnchor by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)
    var browseRenameInSheet by mutableStateOf(false)
    var reorderTarget by mutableStateOf<UserPlaylist?>(null)
    var reorderEntries by mutableStateOf<UiState<List<Song>>>(UiState.Loading)
    var reorderSaving by mutableStateOf(false)
    var searchFocusRequested by mutableStateOf(false)
    var songSortMenuOpen by mutableStateOf(false)
    var showUpdateDialog by mutableStateOf(false)
    var activeJamInviteCode by mutableStateOf<String?>(null)
    var activeJamInviteServer by mutableStateOf<String?>(null)

    companion object {
        val Saver: androidx.compose.runtime.saveable.Saver<BitChordOverlayState, Any> =
            androidx.compose.runtime.saveable.listSaver(
                save = {
                    listOf(
                        it.selectedTab,
                        it.showNowPlaying,
                        it.showSettings,
                        it.settingsInitialRoute.id,
                        it.showReplay,
                        it.replayLandingPage.name,
                        it.replayStory?.name,
                        it.showReplayShare,
                        it.replaySharePage?.name,
                        it.settingsSubScreen,
                        it.showAccountScrobbling,
                        it.showSources,
                        it.showListenTogether,
                        it.showEqualizer,
                        it.showSleepTimer,
                        it.showAuraChat,
                        it.showAuraRadar,
                        it.showAuraKaraoke,
                        it.showAuraDj,
                        it.showHistory,
                        it.showDiscord,
                        it.showSpotify,
                        it.activeJamInviteCode,
                        it.activeJamInviteServer,
                    )
                },
                restore = { saved ->
                    BitChordOverlayState().apply {
                        selectedTab = (saved.getOrNull(0) as? Int) ?: 0
                        showNowPlaying = (saved.getOrNull(1) as? Boolean) ?: false
                        showSettings = (saved.getOrNull(2) as? Boolean) ?: false
                        settingsInitialRoute =
                            com.music.bitchord.ui.screens.settings.SettingsRoute.fromId(saved.getOrNull(3) as? String)
                                ?: com.music.bitchord.ui.screens.settings.SettingsRoute.HUB
                        showReplay = (saved.getOrNull(4) as? Boolean) ?: false
                        val landingName = saved.getOrNull(5) as? String
                        replayLandingPage = ReplayStoryPage.entries.firstOrNull { p -> p.name == landingName }
                            ?: ReplayStoryPage.INTRO
                        val storyName = saved.getOrNull(6) as? String
                        replayStory = ReplayStoryPage.entries.firstOrNull { p -> p.name == storyName }
                        showReplayShare = (saved.getOrNull(7) as? Boolean) ?: false
                        val shareName = saved.getOrNull(8) as? String
                        replaySharePage = ReplayStoryPage.entries.firstOrNull { p -> p.name == shareName }
                        settingsSubScreen = saved.getOrNull(9) as? String
                        showAccountScrobbling = (saved.getOrNull(10) as? Boolean) ?: false
                        showSources = (saved.getOrNull(11) as? Boolean) ?: false
                        showListenTogether = (saved.getOrNull(12) as? Boolean) ?: false
                        showEqualizer = (saved.getOrNull(13) as? Boolean) ?: false
                        showSleepTimer = (saved.getOrNull(14) as? Boolean) ?: false
                        showAuraChat = (saved.getOrNull(15) as? Boolean) ?: false
                        showAuraRadar = (saved.getOrNull(16) as? Boolean) ?: false
                        showAuraKaraoke = (saved.getOrNull(17) as? Boolean) ?: false
                        showAuraDj = (saved.getOrNull(18) as? Boolean) ?: false
                        showHistory = (saved.getOrNull(19) as? Boolean) ?: false
                        showDiscord = (saved.getOrNull(20) as? Boolean) ?: false
                        showSpotify = (saved.getOrNull(21) as? Boolean) ?: false
                        activeJamInviteCode = saved.getOrNull(22) as? String
                        activeJamInviteServer = saved.getOrNull(23) as? String
                    }
                },
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)

@Composable

private fun BitChordApp(

    darkTheme: Boolean,

    /** The width of the window this is laid out in — see the call site. */

    windowWidth: Dp,

    /**

     * The window's height, measured the same way and for the same reason as

     * [windowWidth] — and needed alongside it for exactly one thing: telling

     * a portrait window apart from a landscape one. Width alone can't; a

     * big tablet's portrait width comfortably clears a phone's landscape

     * width, so the two-column player (see [landscapePlayerAvailable])

     * would fire in portrait too if it only ever asked about width.

     */

    windowHeight: Dp,

    appBackdrop: LayerBackdrop,

    viewModel: MainViewModel = viewModel(),

) {

    val context = LocalContext.current

    val clipboard = LocalClipboardManager.current

    val hazeState = remember { HazeState() }

    // Recording the backdrop layer costs a draw pass, so it only runs when a

    // liquid-glass surface (the nav bar or artwork-page back button) can sample it.

    val glassActive = LocalLiquidGlassEnabled.current && isGlassSupported()

    // "Reduce dynamic blur" keeps the glass bar's *shape* — the folding

    // now-playing-and-tabs component is a layout, not an effect, and dropping

    // back to the two stacked bars would be answering a question about material

    // with a different screen. What it drops is the sampling: the surfaces fill

    // solid (see [Modifier.liquidGlass]) and the whole-page layer recording

    // below goes with them, which is the part that costs a draw pass.

    val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()

    val glassSamplesBackdrop = glassActive && !reduceDynamicBlur

    // What folds [GlassNavBar] between its expanded and inline shapes. Held here

    // rather than inside the bar because the page's scroll is what drives it,

    // and the page is a sibling of the bar rather than a child.

    val navBarScroll = rememberFloatingTabBarScrollConnection()

    val ui = rememberSaveable(saver = BitChordOverlayState.Saver) { BitChordOverlayState() }

    /**

     * Whether the player's sheet is up. The player is always a full-screen

     * take-over raised over the page, on every window size — the library

     * stays full-screen behind a mini player rather than losing a lane to a

     * permanent pane.

     */


    // Where the two ends of opening and closing the player meet: the mini

    // player's cover reports itself here, the sheet its offset, and the player

    // flies its artwork between them — see [PlayerDock].

    val playerDock = remember { PlayerDock() }

    // Who moves the player sheet when the app does rather than M3: a tap's

    // open, the pull up from the mini player, and every close — see

    // [PlayerSheetMotion].

    val playerSheetScope = rememberCoroutineScope()

    val playerSheetMotion = remember {

        PlayerSheetMotion(

            scope = playerSheetScope,

            dock = playerDock,

            shown = { ui.showNowPlaying },

            setShown = { ui.showNowPlaying = it },

        )

    }

    playerSheetMotion.windowInfo = LocalWindowInfo.current

    // "Reduce animation" keeps the player as it always was: M3's own slide up

    // and down, its own scrim and window animations, no pull from the mini

    // player and no artwork flying between the two. Everything below that

    // takes part in the docking asks for [activeDock] / this, never for the

    // dock or the motion directly.

    val reducePlayerMotion by AppSettings.reduceAnimation.collectAsStateWithLifecycle()

    val activeDock = playerDock.takeIf { !reducePlayerMotion }

    playerSheetMotion.flingVelocity = with(LocalDensity.current) { PLAYER_PULL_FLING_VELOCITY.toPx() }

    // How the app takes the player down, whatever for: a back press, or a page

    // opened from inside it. Set straight to false, the sheet left in one frame

    // on its window's own exit animation — the old fast drop, with a copy of the

    // artwork slipping down out of the mini player's cover after it.

    val dismissPlayer: () -> Unit = {

        if (reducePlayerMotion) ui.showNowPlaying = false else playerSheetMotion.close()

    }

    // The far end of the relay from a widget's artwork. Cleared here rather than

    // where it was set, so the request is spent by being served — see

    // [PlayerDeepLink.handled]. The sheet itself is gated on there being a track,

    // so on a cold launch this simply arms it and it opens as the controller

    // connects.

    val openPlayerRequested by PlayerDeepLink.pending.collectAsStateWithLifecycle()

    LaunchedEffect(openPlayerRequested) {

        if (openPlayerRequested) {

            ui.showNowPlaying = true

            PlayerDeepLink.handled()

        }

    }

    val voiceConfirmationBanner by AuraVoiceExecutor.confirmationBanner.collectAsStateWithLifecycle()
    LaunchedEffect(voiceConfirmationBanner?.id) {
        val shown = voiceConfirmationBanner ?: return@LaunchedEffect
        delay(2_800L)
        AuraVoiceExecutor.clearConfirmation(shown.id)
    }

    /**

     * What the in-app browser is open for, or null while it is closed —

     * signing in, or picking a channel in YouTube Music's own Accounts list.

     */


    


    // Replay: the page, the stories over it, and the share sheet over those.

    // Three states rather than one enum because they stack — the stories are

    // opened from the page and the share sheet from either, and closing one

    // has to reveal what it was opened from.


    // Library cards use the same Replay page as every other entry point, but

    // category cards ask it to start at their matching ranked section.




    /** Which story card the share sheet is for, or null for the whole Replay. */


    // Track which sub-screen was opened from Settings so AnimatedContent keeps

    // SettingsSheet mounted underneath and back navigation restores scroll.

    // null = no sub-screen overlay; non-null = that key is rendered as overlay.












    val auraAiUnlocked by AppSettings.auraAiUnlocked.collectAsStateWithLifecycle()





    // Hosted here rather than inside SourcesScreen so its frosted card has

    // something to blur: that screen is drawn inside the `hazeSource` subtree,

    // and a haze effect sampling the layer it is itself part of renders with no

    // background at all. Hosting it here also puts the scrim over the tab bar

    // and the mini player, like every other alert in the app.




    // A Library shelf's "Show all" — the shelf it was opened from, so its own

    // cards can be laid out again as a full-screen grid. See [LibraryGridPage].












    /**

     * Whether the download manager is open.

     *

     * Not [rememberSaveable]: the list behind it does not survive the process

     * either (see [com.music.bitchord.download.DownloadSession]), and a sheet

     * restored over an empty one would be a manager with nothing to manage.

     */


    // Discord Rich Presence: its own page under Account & integrations, its own

    // full-screen sign-in, and one slot for whichever of its alerts is open.

    // The alerts live out here rather than on the page because their scrim has

    // to cover the tab bar and mini player, which are drawn after it.









    /**

     * Whether the track menu that is up was opened from the player.

     *

     * Its copy of the menu carries rows nothing else offers — a sleep timer,

     * the track log, share — and until now "opened from the player" and "the

     * player is on screen" were the same sentence, because the player was a

     * sheet and nothing else could be up behind it. On a tablet the player is

     * never *the* thing on screen: it is always beside whatever is, so the

     * question has to be answered by whoever opened the menu.

     */


    /**

     * The row or card that was held to open the track menu, or null when it

     * was opened any other way. Non-null lifts that item into

     * [HeldContextMenu]; null keeps the bottom sheet — which is what the ⋮ on

     * the very same row still opens.

     */


    val playerBackdrop = rememberSnapshotBackdrop()
    val livePlayerBackdrop = rememberLayerBackdrop()
    val pageBackdrop = rememberSnapshotBackdrop()

    /** Holding a row anywhere but the player — the menu without the player's rows. */

    val openSongMenu: (Song) -> Unit = { song ->

        ui.menuFromPlayer = false

        ui.songMenuOrigin = LongPressOrigin.consume()

        ui.songMenuAnchor = MenuAnchor.consume()

        ui.songActions = song

    }

    // Whether the player's album/artist lookup (below, for the current track)

    // is still in flight — read by the long-press sheet so it can show a

    // loading row instead of the two just being absent while it waits.


    // Which track the playlist picker is adding, or null when it's closed.

    // Separate from [songActions] so the menu can close behind it — the picker

    // is the next step, not a second sheet stacked on the first.


    // The picker opened from the Library tab, where there is no track and

    // creating the playlist is the whole errand.



    // Which album or playlist the collection menu is open on, or null when it

    // is shut. One slot for every surface that can open it — the shelves on

    // three tabs, the search rows, the artist page's carousels, the release

    // page's own overflow — because only one of them can be held at a time.


    /** The card held to open [browseActions] — see [songMenuOrigin]. */



    /** Rename asked for from the popup, which hands it on to the sheet's form. */


    /** The playlist being rearranged, or null when the reorder sheet is shut. */


    /** Its entries as YouTube has them now — fetched fresh when the sheet opens. */



    /** Holding an album or playlist: the popup when it was a hold, else the sheet. */

    val openBrowseMenu: (BrowseTarget) -> Unit = { target ->

        ui.browseMenuOrigin = LongPressOrigin.consume()

        ui.browseMenuAnchor = MenuAnchor.consume()

        ui.browseRenameInSheet = false

        ui.browseActions = target

    }

    val autoplay by AppSettings.autoplay.collectAsStateWithLifecycle()

    val partyState by ListenTogether.state.collectAsStateWithLifecycle()

    // The same answer the playback service acts on, rather than a second one

    // derived here — see [autoplayEnabledFor]. Drawing the local preference in

    // a party made the toggle lie in both directions: a listener whose own

    // switch was on sat under "AutoPlay on" in a party that had it off, got no

    // suggestions, and pressing the button appeared to do nothing, because it

    // turned the party's setting on while the label already said so.

    val autoplayEnabled = autoplayEnabledFor(partyState, autoplay)

    val partyServerStatus by ListenTogether.serverConnectionState.collectAsStateWithLifecycle()

    val listenBrainzToken by AppSettings.listenBrainzToken.collectAsStateWithLifecycle()

    // Set each time the search tab is tapped, which SearchScreen uses as a

    // signal to focus the input field.


    val searchFieldFocus = remember { FocusRequester() }

    // Invalidates an in-flight radio lookup when a later play request wins.

    var playRequestGeneration by remember { mutableIntStateOf(0) }

    // Starting radio from the item already playing must not replace that media

    // item just to add UI metadata. This temporary label covers that seed; all

    // following radio items carry radioName in their MediaItem extras.

    var activeRadioSeed by remember { mutableStateOf<Pair<String, String>?>(null) }



    // The modal player owns light status glyphs and its own contrast scrim.

    // Every other surface follows the theme; Replay's page and stories remain

    // dark artwork either way.

    SystemBarIcons(dark = !darkTheme && !ui.showNowPlaying && !ui.showReplay && ui.replayStory == null)



    val homeState by viewModel.home.collectAsStateWithLifecycle()

    val homeLoadingMore by viewModel.homeLoadingMore.collectAsStateWithLifecycle()

    val homeRecentlyPlayedLoading by viewModel.homeRecentlyPlayedLoading.collectAsStateWithLifecycle()



    // The top bar's icon is the quiet, always-there nudge; this is the

    // once-per-launch popup version of the same news. `updateDialogShown`

    // rides out configuration changes on rememberSaveable so a rotation

    // doesn't bring it back — only a fresh launch does.

    var updateDialogShown by rememberSaveable { mutableStateOf(false) }


    val updateAvailable by viewModel.updateAvailable.collectAsStateWithLifecycle()



    /**

     * The single gate both surfaces read, so the icon can't announce the update

     * a beat before the popup does — they're one piece of news, and staggering

     * them made the top bar look like it had caught something the app hadn't.

     */

    val updateNotice = updateAvailable



    LaunchedEffect(updateNotice) {

        if (updateNotice != null && !updateDialogShown) {

            updateDialogShown = true

            val skipped = AppSettings.skippedUpdateVersion.value

            if (updateNotice.isMandatory || updateNotice.version != skipped) {

                ui.showUpdateDialog = true

            }

        }

    }

    val query by viewModel.query.collectAsStateWithLifecycle()

    val results by viewModel.results.collectAsStateWithLifecycle()

    val exploreState by viewModel.explore.collectAsStateWithLifecycle()

    val selectedMoodGenre by viewModel.selectedMoodGenre.collectAsStateWithLifecycle()

    val moodGenreShelves by viewModel.moodGenreShelves.collectAsStateWithLifecycle()

    val libraryState by viewModel.library.collectAsStateWithLifecycle()

    val filter by viewModel.filter.collectAsStateWithLifecycle()

    val searchSource by viewModel.searchSource.collectAsStateWithLifecycle()

    val libraryResults by viewModel.libraryResults.collectAsStateWithLifecycle()

    val directLink by viewModel.directLink.collectAsStateWithLifecycle()

    val clipboardLinkPrompt by viewModel.clipboardLinkPrompt.collectAsStateWithLifecycle()

    val signedIn by viewModel.signedIn.collectAsStateWithLifecycle()

    val incomingJamInvite by JamInviteLink.pending.collectAsStateWithLifecycle()





    // An invite is navigation and an action: reveal the Jam settings page now,

    // then let that page join once an account is available. Keeping the code

    // here lets a sign-in round trip return to the invite it started from.

    LaunchedEffect(incomingJamInvite) {

        val invite = incomingJamInvite ?: return@LaunchedEffect

        ui.activeJamInviteCode = invite.code

        ui.activeJamInviteServer = invite.serverUrl

        dismissPlayer()

        ui.showReplay = false

        ui.replayStory = null

        ui.showReplayShare = false

        ui.showAccountScrobbling = false

        ui.showSources = false

        ui.showEqualizer = false

        ui.showHistory = false

        ui.showDiscord = false

        ui.showSpotify = false

        ui.libraryShowAll = null

        viewModel.clearDetail()

        ui.webSession = null

        ui.settingsSubScreen = "listen_together"

        ui.showSettings = true

        ui.showListenTogether = true

        JamInviteLink.handled()

    }

    LaunchedEffect(signedIn, ui.activeJamInviteCode) {

        if (signedIn && ui.activeJamInviteCode != null) {

            ui.settingsSubScreen = "listen_together"

            ui.showSettings = true

            ui.showListenTogether = true

        }

    }

    val account by viewModel.account.collectAsStateWithLifecycle()

    val selectedChannelName by viewModel.selectedChannelName.collectAsStateWithLifecycle()

    val googleAccounts by viewModel.googleAccounts.collectAsStateWithLifecycle()

    val activeAccountId by viewModel.activeAccountId.collectAsStateWithLifecycle()

    val activeProfileId by viewModel.activeProfileId.collectAsStateWithLifecycle()

    val historyState by viewModel.history.collectAsStateWithLifecycle()

    val lyrics by viewModel.lyrics.collectAsStateWithLifecycle()

    val lyricsSource by viewModel.lyricsSource.collectAsStateWithLifecycle()

    val lyricsChecked by viewModel.lyricsChecked.collectAsStateWithLifecycle()

    val lyricsProviderStates by viewModel.lyricsProviderStates.collectAsStateWithLifecycle()

    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()

    val searchSuggestions by viewModel.suggestions.collectAsStateWithLifecycle()

    val searchLoadingMore by viewModel.searchLoadingMore.collectAsStateWithLifecycle()

    val searchScrollReset by viewModel.searchScrollReset.collectAsStateWithLifecycle()

    val detailStack by viewModel.detailStack.collectAsStateWithLifecycle()

    val releaseLibrary by viewModel.releaseLibrary.collectAsStateWithLifecycle()

    val detail = detailStack.lastOrNull()

    // Local Music has no artwork to wash the top inset in, so it renders with

    // the ordinary bounded status bar rather than the artwork gradient used by

    // album/artist/playlist pages. Downloads is the same page, and the tab row

    // it now carries sits directly under the bar, so it needs that same plain

    // treatment rather than a release-style colour wash over its tabs.

    //

    // A downloaded playlist's page is under `local:` too and is none of that: it

    // has a cover and a track list, so it takes the bar every other release page

    // takes. Hence the folder question rather than the prefix.

    val isLocalDetail = detail?.browseId.isDeviceFolder()

    // Not keyed on the browse id and not remembered here: each page's choice

    // lives in AppSettings keyed by that page — Spotify-style, one playlist's

    // order never imposes itself on another, and every page keeps its own

    // across visits.

    val detailSongSorts by AppSettings.detailSongSorts.collectAsStateWithLifecycle()

    val songSort = detail?.browseId?.let { detailSongSorts[it] } ?: SongSort.DEFAULT


    val likeStatuses by viewModel.likeStatuses.collectAsStateWithLifecycle()

    // Which tracks are being held on YouTube's own upload, so the player's menu

    // offers the way back out of a revert rather than the revert again.

    val pinnedToOriginal by OriginalVersion.pinned.collectAsStateWithLifecycle()

    val qualityUpgradesInFlight by NerdStats.racingLossless.collectAsStateWithLifecycle()

    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    val playlistsLoading by viewModel.playlistsLoading.collectAsStateWithLifecycle()



    // Settings has no tab of its own — it sits on top of whatever tab was

    // selected. A pushed album/artist page (from the player, search, etc.)

    // should surface above it rather than being hidden behind it.

    LaunchedEffect(detail) { if (detail != null) ui.showSettings = false }

    LaunchedEffect(detail?.browseId) { ui.detailActiveShelf = null }

    LaunchedEffect(ui.showSettings) {

        if (!ui.showSettings) {

            ui.showAccountScrobbling = false

            ui.showSpotify = false

        }

    }



    // The Downloads page is a snapshot of the folder, taken when it was opened.

    // Saving a track or deleting one while it is on screen changes what belongs

    // on it — and now that the page groups by artist and album, a stale list is

    // stale counts and a missing row in three places rather than one. So it is

    // taken again whenever the record of what's on disk changes.

    val savedDownloads by Downloads.saved.collectAsStateWithLifecycle()

    val localMusicFolderUri by AppSettings.localMusicFolderUri.collectAsStateWithLifecycle()

    val filterNonMusicAudio by AppSettings.filterNonMusicAudio.collectAsStateWithLifecycle()

    val webdavUrl by AppSettings.webdavUrl.collectAsStateWithLifecycle()

    val smbHost by AppSettings.smbHost.collectAsStateWithLifecycle()

    val librarySort by AppSettings.librarySort.collectAsStateWithLifecycle()

    // The releases those files were asked for as — read here rather than in the

    // page so the Downloads folder recomposes when one is added, the same way it

    // does when a file is.

    val savedCollections by Downloads.collections.collectAsStateWithLifecycle()

    // The playlists and albums among them, for the Library page's On Device

    // shelf. Read off both records: the collection record is what says a

    // release was downloaded whole, and what is on disk is what says it still

    // has anything left to open.

    val downloadedReleases = remember(savedCollections, savedDownloads) {

        Downloads.savedReleases()

    }

    // Playlists imported without (or instead of) a YouTube Music account live

    // in the app's own store, and sit on the same shelf as the downloaded ones.

    val localPlaylists by com.music.bitchord.data.spotify.LocalPlaylistStore.playlists.collectAsStateWithLifecycle()

    val localPlaylistItems = rememberLocalPlaylistShelfItems(localPlaylists)

    // What a browse id is recorded under in Downloads.collections, when it names

    // a release downloaded whole — see BrowseTarget.downloadId. A downloaded

    // playlist's own page and its card both carry the id under the

    // `local:playlist:` prefix; a release still reachable by its real id (an

    // album's own page, a search hit) is looked up directly under that instead.

    val downloadIdFor: (String?) -> String? = { id ->

        id?.let { Downloads.recordIdOf(it) ?: it }?.takeIf { it in savedCollections }

    }

    LaunchedEffect(savedDownloads, savedCollections, detail?.browseId) {

        val openPage = detail ?: return@LaunchedEffect

        val open = openPage.browseId

        // A downloaded playlist's page is a snapshot of the same folder and goes

        // stale for the same reasons — and it is the one page a delete can empty

        // out entirely, which is worth saying rather than leaving rows behind

        // that play nothing.

        if (openPage.songs !is UiState.Loading &&

            (open == "local:downloads" || open == CACHE_FOLDER_BROWSE_ID || Downloads.recordIdOf(open) != null ||

                com.music.bitchord.data.spotify.LocalPlaylistStore.getPlaylist(open) != null)

        ) {

            viewModel.reloadLocalDetail(open)

        }

    }

    LaunchedEffect(localMusicFolderUri, filterNonMusicAudio) {

        if (detail?.browseId == "local:all") {

            viewModel.reloadLocalDetail("local:all")

        }

    }

    LaunchedEffect(webdavUrl) {

        if (detail?.browseId == com.music.bitchord.data.webdav.WebDavConfig.BROWSE_ID) {

            viewModel.reloadLocalDetail(com.music.bitchord.data.webdav.WebDavConfig.BROWSE_ID)

        }

    }

    LaunchedEffect(smbHost) {

        if (detail?.browseId == com.music.bitchord.data.smb.SmbConfig.BROWSE_ID) {

            viewModel.reloadLocalDetail(com.music.bitchord.data.smb.SmbConfig.BROWSE_ID)

        }

    }

    val controller = rememberMediaController()



    val player = rememberPlayerState(controller)

    val isForeground = rememberIsForeground()

    var lastCheckedClipTimestamp by remember { mutableStateOf(-1L) }

    var lastCheckedClipKey by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isForeground) {

        if (!isForeground) return@LaunchedEffect

        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return@LaunchedEffect

        val desc = cm.primaryClipDescription ?: return@LaunchedEffect

        val isText = desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) ||

            desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)

        if (!isText) return@LaunchedEffect

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val ts = desc.timestamp

            if (ts > 0L && ts == lastCheckedClipTimestamp) return@LaunchedEffect

            lastCheckedClipTimestamp = ts

        }

        val text = runCatching {

            cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()

        }.getOrNull() ?: return@LaunchedEffect

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && text == lastCheckedClipKey) return@LaunchedEffect

        lastCheckedClipKey = text

        viewModel.inspectClipboardText(text, player.song?.videoId)

    }

    // A resume in a party is performed on the instant the server schedules, not

    // when it was pressed, and nothing about the player moves in between — so

    // the transport spends that round trip drawn as though the tap never landed.

    // Folded into the buffering flag every play button already answers to, since

    // to a listener the two are the same fact: it is coming, wait.

    val awaitingPartyStart by ListenTogether.awaitingStart.collectAsStateWithLifecycle()

    val playPauseBusy = player.isLoading || awaitingPartyStart

    // Listening in a party whose host has taken the controls. Read once here

    // and handed to every surface, so the player, the mini player and the glass

    // bar can never disagree about whether this device may drive the music.

    val controlsLocked = partyState.controlsLocked

    var queueNotice by remember { mutableStateOf<QueueActionNotice?>(null) }

    var queueNoticeId by remember { mutableIntStateOf(0) }

    val showQueueNotice: (String) -> Unit = { message ->

        queueNoticeId += 1

        queueNotice = QueueActionNotice(queueNoticeId, message)

    }

    LaunchedEffect(queueNotice?.id) {

        val shown = queueNotice ?: return@LaunchedEffect

        delay(3_000)

        if (queueNotice?.id == shown.id) queueNotice = null

    }

    // Why a control did nothing, on the same strip above the mini player that

    // already answers "added to queue". Reached from every surface that had a

    // control taken away — see [ListenTogether.State.controlsLocked].

    val hostOnlyMessage = stringResource(R.string.listen_together_host_only_notice)

    val showHostOnlyNotice: () -> Unit = { showQueueNotice(hostOnlyMessage) }



    /**

     * Whether the host has taken the music, and say so if they have.

     *

     * Every way the app starts or reorders playback funnels through one of the

     * lambdas below, and each asks this first. Checked here rather than left to

     * the player: the service refuses these actions anyway, but by then the tap

     * has already been half-applied — a queue swapped with nothing to play it,

     * or a resume of whatever the party was on — which is what a listener saw

     * as the music flickering on and off.

     */

    val refusedByHost: () -> Boolean = {

        val locked = ListenTogether.state.value.controlsLocked

        if (locked) showHostOnlyNotice()

        locked

    }



    /**

     * The one play/pause every surface presses.

     *

     * In a locked party this still works — it stops and starts *this* device

     * without touching the party, which is the whole of what a listener is

     * left with. The exception is a party that is itself paused: there is

     * nothing to join and nothing to hold out of, so the tap says why instead

     * of starting a second of audio that [PartySync] then has to stop.

     */

    val togglePlayPause: () -> Unit = {

        controller?.let { c ->

            val party = ListenTogether.state.value

            if (awaitingPartyStart) {

                // Already waiting for room to start synchronously, ignore rapid second tap

                return@let

            }

            if (party.controlsLocked && !party.playback.isPlaying && !c.isPlaying) {

                showHostOnlyNotice()

            } else if (c.isPlaying) {

                c.pause()

            } else {

                c.play()

            }

        }

    }

    val shuffleEnabled by QueueShuffle.enabled.collectAsStateWithLifecycle()
    val shuffleMode by QueueShuffle.mode.collectAsStateWithLifecycle()

    val preferMusicOnly by AppSettings.preferMusicOnly.collectAsStateWithLifecycle()

    // A conversion is deliberately scoped to the current listening session.

    // Keeping the complete original row here lets Revert restore the exact

    // video upload, including its title and playlist identity, rather than

    // trying to reconstruct it from the catalogue match.

    var convertedFromVideo by remember { mutableStateOf<Song?>(null) }

    var convertedAudioId by remember { mutableStateOf<String?>(null) }

    var switchingAudioVersion by remember { mutableStateOf(false) }

    // Revert is an explicit choice for this occurrence of the track. Without

    // remembering it, the automatic preference would see the restored video

    // as a fresh item and immediately convert it again.

    var keepVideoId by remember { mutableStateOf<String?>(null) }

    // Track conversion from audio to video (inverse of above)

    var convertedFromAudio by remember { mutableStateOf<Song?>(null) }

    var convertedVideoId by remember { mutableStateOf<String?>(null) }

    // Optimistically updated track for instant UI updates when switching versions

    var optimisticVersionSong by remember { mutableStateOf<Song?>(null) }

    // Track whether alternate (film/video vs release/audio) version exists for current track

    var hasAlternateVersion by remember { mutableStateOf(false) }



    // Lyrics follow whatever is playing; duration lands a beat after the track.

    // Keyed on the lyric settings too, so turning a source on or off applies to

    // the track already playing rather than only the next one.

    val syncedLyricsEnabled by AppSettings.syncedLyrics.collectAsStateWithLifecycle()

    val lyricsSources by AppSettings.lyricsSources.collectAsStateWithLifecycle()

    LaunchedEffect(player.song?.videoId, player.durationMs, syncedLyricsEnabled, lyricsSources) {

        player.song?.let {

            viewModel.loadLyrics(

                it.videoId,

                it.title,

                it.artist,

                // The player's own length, and the catalogue's where it has

                // none yet. Paused, ExoPlayer never finishes preparing the

                // track it was skipped to, so it reports no duration at all —

                // and a lookup that waits for one waits for ever, which left

                // the lyrics of a paused track loading until it was played.

                player.durationMs.takeIf { ms -> ms > 0L } ?: it.durationMillis(),

                it.albumName,

                it.localUri,

            )

        }

    }



    val homeListState = rememberLazyListState()

    val exploreListState = rememberLazyListState()

    val moodGenreListState = rememberLazyListState()

    val libraryListState = rememberLazyListState()

    val historyListState = rememberLazyListState()

    val libraryShowAllGridState = rememberLazyGridState()

    val searchListState = rememberLazyListState()

    val currentListState = when (ui.selectedTab) {

        TAB_HOME -> homeListState

        TAB_EXPLORE -> if (selectedMoodGenre == null) exploreListState else moodGenreListState

        TAB_LIBRARY -> libraryListState

        else -> searchListState

    }



    // Pull-to-refresh: the drag lives with the feed, but the indicator is the

    // line under the top bar, so the state has to be visible to both.

    val homePull = rememberPullToRefreshState()

    val explorePull = rememberPullToRefreshState()

    val libraryPull = rememberPullToRefreshState()

    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()

    val currentFeed = when {

        ui.showSettings || ui.showAccountScrobbling || detail != null -> null

        ui.selectedTab == TAB_HOME -> MainViewModel.Feed.HOME

        ui.selectedTab == TAB_EXPLORE -> MainViewModel.Feed.EXPLORE

        ui.selectedTab == TAB_LIBRARY -> MainViewModel.Feed.LIBRARY

        else -> null

    }

    // The lead shelf is listening history, so opening Home after playing

    // something is exactly when it needs re-fetching.

    LaunchedEffect(currentFeed) {

        if (currentFeed == MainViewModel.Feed.HOME) viewModel.onHomeShown()

        // Likewise for Library: a playlist created or a song liked since it

        // was last fetched is a change to exactly this page.

        if (currentFeed == MainViewModel.Feed.LIBRARY) viewModel.onLibraryShown()

    }



    val currentPull = when (currentFeed) {

        MainViewModel.Feed.HOME -> homePull

        MainViewModel.Feed.EXPLORE -> explorePull

        MainViewModel.Feed.LIBRARY -> libraryPull

        null -> null

    }

    val scrolled by remember(currentListState) {

        derivedStateOf {

            currentListState.firstVisibleItemIndex > 0 ||

                currentListState.firstVisibleItemScrollOffset > 24

        }

    }



    // A pushed album/artist/playlist page has a large header of its own — the

    // sleeve, or an artist's photo running edge to edge — which owns the title

    // until it is scrolled away, exactly as a tab's big heading does. The state

    // is hoisted because the bar lives beside that page rather than inside it,

    // and is rebuilt per page: pushing a second one must not inherit the

    // first's scroll offset.

    // As [detailListState], for Replay: its own large heading owns the title

    // until it is scrolled away, and the bar lives out here rather than on the

    // page. Rebuilt per opening so reopening starts at the top.

    val replayListState = remember(ui.showReplay, ui.replayLandingPage) { LazyListState() }

    val replayScrolled by remember(replayListState) {

        derivedStateOf {

            replayListState.firstVisibleItemIndex > 0 ||

                replayListState.firstVisibleItemScrollOffset > 24

        }

    }



    // AnimatedContent keeps the outgoing page composed during its fade. A

    // single state remembered from only the *current* detail id is therefore

    // handed to both the outgoing and incoming LazyColumns for that interval.

    // Compose lazy state is one-layout state: sharing it between those lists

    // can leave the incoming album attached to the disappearing artist/grid

    // layout and unable to consume scroll gestures. Keep one state per page

    // while it is on the navigation stack instead.

    val detailListStates = remember { mutableMapOf<String, LazyListState>() }

    val detailListState = detail?.browseId?.let { browseId ->

        detailListStates.getOrPut(browseId) { LazyListState() }

    } ?: remember { LazyListState() }

    LaunchedEffect(detailStack.map { it.browseId }) {

        detailListStates.keys.retainAll(detailStack.mapTo(HashSet()) { it.browseId })

    }

    val detailTitleDrop = with(LocalDensity.current) { DETAIL_TITLE_DROP.toPx() }

    val detailScrolled by remember(detailListState, detailTitleDrop) {

        derivedStateOf {

            detailListState.firstVisibleItemIndex > 0 ||

                detailListState.firstVisibleItemScrollOffset > detailTitleDrop

        }

    }



    // Held, not rebuilt. `listOf` hands back a new instance on every pass, and a

    // List is not a type the compiler can call stable, so under strong skipping

    // the bar this is handed to compares it by identity, never matches, and so

    // can never skip. This composable re-runs on every frame of a scroll — it

    // reads [scrolled] — which made the whole floating bar, both of its states

    // and every glass surface on them recompose once per frame for the length of

    // a fold. Keyed on the labels so a locale change still rebuilds it.

    val homeLabel = stringResource(R.string.home)

    val playLabel = stringResource(R.string.play)

    val exploreLabel = stringResource(R.string.explore)

    val libraryLabel = stringResource(R.string.library)

    val searchLabel = stringResource(R.string.search)

    val historyLabel = stringResource(R.string.history)

    val replayLabel = stringResource(R.string.replay)

    val queueLabel = stringResource(R.string.queue)

    val sharedLinkLabel = stringResource(R.string.shared_link)

    val tabs = remember(homeLabel, exploreLabel, libraryLabel, searchLabel) {

        listOf(

            BottomTab(homeLabel, BitChordIcons.Home),

            BottomTab(exploreLabel, BitChordIcons.TabExplore),

            BottomTab(libraryLabel, BitChordIcons.TabLibrary),

            BottomTab(searchLabel, BitChordIcons.TabSearch),

        )

    }



    val scope = rememberCoroutineScope()



    // Copies tracks to the WebDAV server, leaving the local files alone.

    // A clash suspends the batch on WebDavUploads.conflict until the dialog

    // above answers it, so this needs nothing more than the summary.

    fun uploadToWebDav(songs: List<Song>) {

        scope.launch {

            val summary = com.music.bitchord.data.webdav.WebDavUploads.upload(context, songs)

            if (summary.total > 0) {

                showQueueNotice(

                    context.getString(

                        R.string.webdav_upload_summary,

                        summary.uploaded,

                        summary.skipped,

                        summary.failed,

                    ),

                )

            }

            if (summary.uploaded > 0 &&

                detail?.browseId == com.music.bitchord.data.webdav.WebDavConfig.BROWSE_ID

            ) {

                viewModel.reloadLocalDetail(com.music.bitchord.data.webdav.WebDavConfig.BROWSE_ID)

            }

        }

    }



    /**

     * Resolve and apply the catalogue release without replacing the video row

     * up front. That makes the video's title/artwork visible immediately and

     * leaves it in place as the fallback if matching fails.

     *

     * Automatic requests temporarily hold playback because the music-only

     * preference is the version the listener asked to hear. Manual requests

     * preserve the old behaviour and let the video keep playing meanwhile.

     */

    suspend fun switchToMusicOnly(song: Song, pauseWhileResolving: Boolean) {

        val c = controller ?: return

        val index = c.currentMediaItemIndex

        if (index !in 0 until c.mediaItemCount ||

            c.currentMediaItem?.mediaId != song.videoId ||

            switchingAudioVersion

        ) return



        val resumeAfterResolution = pauseWhileResolving && c.playWhenReady

        switchingAudioVersion = true

        keepVideoId = null

        val holdUntilAligned = AppSettings.smartVersionAlignment.value

        if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = true

        if (pauseWhileResolving) c.pause()

        try {

            TrackLog.d("Player", "audio switch requested for '${song.title}'", song.videoId)

            val audio = runCatching { YtMusicRepository.resolveAudio(song) }.getOrNull()

            val stillCurrent = c.currentMediaItemIndex == index &&

                c.currentMediaItem?.mediaId == song.videoId



            // The original MediaItem was never removed, so failure only needs

            // to release the loading state and resume it immediately.

            if (audio == null || audio.videoId == song.videoId) {

                TrackLog.w("Player", "audio switch found no distinct official song", song.videoId)

                if (stillCurrent && resumeAfterResolution) c.play()

                return

            }

            if (!stillCurrent) {

                TrackLog.d("Player", "audio switch discarded; listener changed track", song.videoId)

                return

            }



            convertedFromVideo = song

            convertedAudioId = audio.videoId

            TrackLog.d("Player", "audio switch applying '${audio.title}' (${audio.videoId})", song.videoId)

            val target = audio.copy(

                isVideoOrigin = true,

                queueTier = song.queueTier,

                queueEntryId = song.queueEntryId,

                radioName = song.radioName,

                playbackSource = song.playbackSource,

                playbackSourceType = song.playbackSourceType,

                playbackSourceId = song.playbackSourceId,

            )

            if (!holdUntilAligned || VersionAudioAligner.getCachedOffsetMs(song.videoId, target.videoId) != null) {

                optimisticVersionSong = target

            }

            // Let go of the bar *before* the command goes out: the service

            // raises it again the moment its own job starts, and releasing

            // first is what makes the handover correct whichever way that

            // command dispatches — inline or on the next turn of the loop.

            // The same line in the finally is the catch-all for every path

            // that never got this far, where nothing else would release it.

            if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = false

            c.swapToVersion(target)

        } finally {

            if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = false

            switchingAudioVersion = false

        }

    }



    /**

     * Resolve and apply the video version without replacing the audio row

     * up front. This is the inverse of switchToMusicOnly.

     */

    suspend fun switchToVideo(song: Song, pauseWhileResolving: Boolean) {

        val c = controller ?: return

        val index = c.currentMediaItemIndex

        if (index !in 0 until c.mediaItemCount ||

            c.currentMediaItem?.mediaId != song.videoId ||

            switchingAudioVersion

        ) return



        val resumeAfterResolution = pauseWhileResolving && c.playWhenReady

        switchingAudioVersion = true

        // Mirrors the music-only path: the bar lights up for the resolve and

        // the service keeps it lit through the measure-and-cut, and the row

        // stays on the audio version until that swap actually commits — see

        // [alignmentPending] at the toggle.

        val holdUntilAligned = AppSettings.smartVersionAlignment.value

        if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = true

        if (pauseWhileResolving) c.pause()

        try {

            TrackLog.d("Player", "video switch requested for '${song.title}'", song.videoId)

            val video = runCatching { YtMusicRepository.resolveVideo(song) }.getOrNull()

            val stillCurrent = c.currentMediaItemIndex == index &&

                c.currentMediaItem?.mediaId == song.videoId



            if (video == null || video.videoId == song.videoId) {

                TrackLog.w("Player", "video switch found no distinct video", song.videoId)

                if (stillCurrent && resumeAfterResolution) c.play()

                return

            }

            if (!stillCurrent) {

                TrackLog.d("Player", "video switch discarded; listener changed track", song.videoId)

                return

            }



            convertedFromAudio = song

            convertedVideoId = video.videoId

            TrackLog.d("Player", "video switch applying '${video.title}' (${video.videoId})", song.videoId)

            val target = video.copy(
                isVideo = true,
                isVideoOrigin = false,
                queueTier = song.queueTier,
                queueEntryId = song.queueEntryId,
                radioName = song.radioName,
                playbackSource = song.playbackSource,
                playbackSourceType = song.playbackSourceType,
                playbackSourceId = song.playbackSourceId,
            )

            // Not while an alignment is still owed: claiming the video here

            // would show a version the player is not playing yet, and would

            // make the switch look finished before it had begun.

            if (!holdUntilAligned ||

                VersionAudioAligner.getCachedOffsetMs(song.videoId, target.videoId) != null

            ) {

                optimisticVersionSong = target

            }

            // Released before the handover for the same reason as the

            // music-only path above: the service owns the flag from here, and

            // the finally only exists for the paths that never send.

            if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = false

            c.swapToVersion(target)

        } finally {

            if (holdUntilAligned) AppSettings.versionAlignmentInProgress.value = false

            switchingAudioVersion = false

        }

    }



    val playFrom: (List<Song>, Int, QueueSource) -> Unit = playFrom@{ allSongs, allIndex, source ->

        // A Spotify page lists songs it has not found on YouTube Music yet (or

        // never will); those can't be queued, so play the rest in their order.

        if (allSongs.getOrNull(allIndex)?.isUnresolvedSpotify == true) return@playFrom

        val songs = allSongs.filterNot { it.isUnresolvedSpotify }

        val index = songs.indexOf(allSongs.getOrNull(allIndex)).coerceAtLeast(0)

        playRequestGeneration++

        activeRadioSeed = null

        scope.launch {

            if (refusedByHost()) return@launch

            val c = controller ?: return@launch

            val currentTimeline = player.queue.takeIf { it.size == c.mediaItemCount }

                ?: (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toSong() }

            val currentIndex = c.currentMediaItemIndex



            if (ListenTogether.state.value.inParty) {

                val selectedSong = songs.getOrNull(index) ?: return@launch

                val party = ListenTogether.state.value

                val partyQueue = party.queue.items

                val partyIndex = partyQueueIndexOf(party.queue, party.playback, party.playback.track?.videoId)

                val upcomingPartyTracks = if (partyIndex >= 0) {

                    partyQueue.drop(partyIndex + 1)

                } else {

                    emptyList()

                }

                val timeline = QueueCoordinator.buildPartyPlaybackQueue(

                    tappedSong = selectedSong,

                    source = source,

                    upcomingPartyTracks = upcomingPartyTracks,

                )

                c.playSongs(timeline, 0)

            } else {

                val result = QueueCoordinator.buildContextQueue(

                    currentTimeline = currentTimeline,

                    currentIndex = currentIndex,

                    newContextSongs = songs,

                    selectedIndex = index,

                    contextSource = source,

                )

                c.playSongs(result.timeline, result.startIndex)

            }

            // Start playback in the mini-player; the user opens the full view by tapping it.

        }

    }

    // Kept for entry points whose rows already carry their origin (notably a

    // collection action fetched before this callback). The explicit wrappers

    // below are preferred because a track's album is not necessarily where it

    // was played from.

    val play: (List<Song>, Int) -> Unit = { songs, index ->

        val first = songs.getOrNull(index)

        val source = QueueSource(

            title = first?.playbackSource ?: first?.albumName ?: queueLabel,

            type = first?.playbackSourceType ?: PlaybackSourceType.QUEUE,

            id = first?.playbackSourceId,

        )

        playFrom(songs, index, source)

    }

    LaunchedEffect(player.song?.videoId) {

        if (optimisticVersionSong?.videoId == player.song?.videoId ||

            (optimisticVersionSong != null && player.song?.videoId != convertedAudioId && player.song?.videoId != convertedVideoId && player.song?.videoId != keepVideoId)

        ) {

            optimisticVersionSong = null

        }

        if (activeRadioSeed?.first != player.song?.videoId) activeRadioSeed = null

        if (keepVideoId != player.song?.videoId) keepVideoId = null

        if (player.song?.videoId != convertedAudioId) {

            convertedFromVideo = null

            convertedAudioId = null

            switchingAudioVersion = false

        }

        if (player.song?.videoId != convertedVideoId) {

            convertedFromAudio = null

            convertedVideoId = null

            switchingAudioVersion = false

        }

    }



    // Start with the video MediaItem so the main player is populated at once,

    // then resolve its catalogue counterpart behind the loading indicators.

    // A failed/identical match simply resumes this untouched video.

    LaunchedEffect(player.song?.videoId, preferMusicOnly) {

        val song = player.song ?: return@LaunchedEffect

        if (preferMusicOnly && song.isVideo && song.videoId != keepVideoId) {

            switchToMusicOnly(song, pauseWhileResolving = true)

        }

    }



    // Check if alternate (video vs audio) version exists in background.

    // Skipped entirely in a Listen Together party: the track playing there is

    // shared by everyone in it, and a per-listener version switch would put

    // each member on their own cut of what is supposed to be one song — see

    // [ListenTogether] and the matching guard server-side in

    // [PlaybackService.smoothSwapCurrentTrackVersion].

    LaunchedEffect(player.song?.videoId, convertedAudioId, convertedVideoId, partyState.inParty) {

        val song = player.song

        if (song == null || partyState.inParty) {

            hasAlternateVersion = false

            return@LaunchedEffect

        }

        if ((convertedFromVideo != null && convertedAudioId == song.videoId) ||

            (convertedFromAudio != null && convertedVideoId == song.videoId)) {

            hasAlternateVersion = true

            return@LaunchedEffect

        }

        hasAlternateVersion = false

        val exists = withContext(Dispatchers.IO) {

            if (song.isVideo) {

                runCatching {

                    val resolved = YtMusicRepository.resolveAudio(song)

                    resolved.videoId != song.videoId

                }.getOrDefault(false)

            } else {

                runCatching {

                    YtMusicRepository.resolveVideo(song) != null

                }.getOrDefault(false)

            }

        }

        if (player.song?.videoId == song.videoId) {

            hasAlternateVersion = exists

        }

    }



    /**

     * A song picked on its own — off a home card or a search hit — starts a

     * station rather than queueing the list it was shown in. Searching

     * "Perfect" and tapping the top hit otherwise queues twenty covers and

     * remixes of the same song. Album, artist and playlist pages keep [play],

     * where the surrounding list *is* the thing the user asked for.

     */

    val playRadioAt: (Song, QueueSource, Long) -> Unit = { song, source, startPositionMs ->

        playRequestGeneration++

        activeRadioSeed = null

        scope.launch {

            if (refusedByHost()) return@launch

            val c = controller ?: return@launch

            val currentTimeline = player.queue.takeIf { it.size == c.mediaItemCount }

                ?: (0 until c.mediaItemCount).map { c.getMediaItemAt(it).toSong() }

            val currentIndex = c.currentMediaItemIndex

            val oneOffQueue = QueueCoordinator.buildOneOffQueue(

                currentTimeline = currentTimeline,

                currentIndex = currentIndex,

                tappedSong = song,

                source = source,

            )

            c.playSongs(oneOffQueue, 0, initialPositionMs = startPositionMs)

            // Start radio in the mini-player; the user opens the full view by tapping it.

        }

    }



    val playRadio: (Song, QueueSource) -> Unit = { song, source ->

        playRadioAt(song, source, 0L)

    }



    /**

     * Starts the explicit station offered by every song overflow menu.

     *

     * The related tracks come from YouTube Music's own RDAMVM watch queue.

     * Loading happens before the player is touched so a failed request cannot

     * destroy the queue already playing. Once ready, the whole old queue is

     * replaced in one Media3 operation.

     */

    val startRadio: (Song) -> Unit = { song ->

        val originalController = controller

        if (originalController != null && !refusedByHost()) {

            val request = ++playRequestGeneration

            // Ignore AutoPlay's tail: it may legitimately grow while the

            // request is in flight and does not mean the listener chose a

            // different queue. A new album/song queue does.

            val originalManualQueue = (0 until originalController.mediaItemCount)

                .map { originalController.getMediaItemAt(it) }

                .filterNot { it.fromAutoplay }

                .map { it.mediaId }

            scope.launch {

                val seed = song.copy(

                    radioName = song.title,

                    playbackSource = song.title,

                    playbackSourceType = PlaybackSourceType.SHARED_LINK,

                    playbackSourceId = song.videoId,

                )

                val related = loadAutoplayTracks(

                    existing = listOf(seed),

                    seedSong = seed,

                    limit = INITIAL_RADIO_TRACKS,

                ).getOrElse {

                    if (request == playRequestGeneration) {

                        Toast.makeText(context, R.string.couldnt_load_tracks, Toast.LENGTH_SHORT).show()

                    }

                    return@launch

                }

                if (related.isEmpty()) {

                    if (request == playRequestGeneration) {

                        Toast.makeText(context, R.string.couldnt_load_tracks, Toast.LENGTH_SHORT).show()

                    }

                    return@launch

                }

                val activeController = controller

                val activeManualQueue = (0 until activeController.mediaItemCount)

                    .map { activeController.getMediaItemAt(it) }

                    .filterNot { it.fromAutoplay }

                    .map { it.mediaId }

                if (request != playRequestGeneration || activeManualQueue != originalManualQueue) {

                    return@launch

                }

                // Cancel any armed crossfade/AutoPlay work and erase the old

                // cold-start snapshot before the visible queue is replaced.

                activeController.beginRadioQueue()

                val currentIndex = activeController.currentMediaItemIndex

                val currentItem = activeController.currentMediaItem

                if (currentIndex >= 0 && currentItem?.mediaId == song.videoId) {

                    // Keep the current MediaItem itself untouched. Replacing it,

                    // even with the same song, reparses the source at position

                    // zero and audibly stops/restarts the track.

                    if (currentIndex + 1 < activeController.mediaItemCount) {

                        activeController.removeMediaItems(currentIndex + 1, activeController.mediaItemCount)

                    }

                    if (currentIndex > 0) activeController.removeMediaItems(0, currentIndex)

                    activeController.addMediaItems(1, related.map { it.toMediaItem() })

                    activeRadioSeed = song.videoId to song.title

                } else {

                    activeRadioSeed = null

                    activeController.playSongs(listOf(seed) + related, 0)

                }

                // Make this station — never the queue from before it — what a

                // fresh process restores, even if it is killed immediately.

                activeController.commitRadioQueue()

                Toast.makeText(

                    context,

                    context.getString(R.string.radio_started, song.title),

                    Toast.LENGTH_SHORT,

                ).show()

            }

        }

    }

    val addToQueue: (Song) -> Unit = { song ->

        scope.launch {

            if (refusedByHost()) return@launch

            // The end of what the user queued, not the end of the queue: a song

            // asked for by name outranks whatever AutoPlay lined up behind it.

            controller?.let {

                if (ListenTogether.state.value.inParty) {

                    val upcoming = (it.mediaItemCount - (it.currentMediaItemIndex + 1)).coerceAtLeast(0)

                    if (upcoming >= 25) {

                        showQueueNotice(context.getString(R.string.party_queue_full, 25))

                        return@launch

                    }

                }

                val current = it.currentMediaItem?.toSong()

                val timeline = player.queue.takeIf { q -> q.size == it.mediaItemCount }

                    ?: (0 until it.mediaItemCount).map { idx -> it.getMediaItemAt(idx).toSong() }

                val at = QueueCoordinator.findUserQueueInsertionIndex(

                    timeline = timeline,

                    currentIndex = it.currentMediaItemIndex,

                    isNext = false,

                )

                val queued = song.copy(

                    radioName = current?.radioName,

                    playbackSource = current?.playbackSource ?: queueLabel,

                    playbackSourceType = current?.playbackSourceType ?: PlaybackSourceType.QUEUE,

                    playbackSourceId = current?.playbackSourceId,

                ).asQueueEntry(QueueTier.USER_QUEUE)

                it.addMediaItem(at, queued.toMediaItem())

                showQueueNotice(context.getString(R.string.song_added_to_queue))

            }

        }

    }

    val playNext: (Song) -> Unit = { song ->

        scope.launch {

            if (refusedByHost()) return@launch

            controller?.let {

                if (ListenTogether.state.value.inParty) {

                    val upcoming = (it.mediaItemCount - (it.currentMediaItemIndex + 1)).coerceAtLeast(0)

                    if (upcoming >= 25) {

                        showQueueNotice(context.getString(R.string.party_queue_full, 25))

                        return@launch

                    }

                }

                val current = it.currentMediaItem?.toSong()

                val timeline = player.queue.takeIf { q -> q.size == it.mediaItemCount }

                    ?: (0 until it.mediaItemCount).map { idx -> it.getMediaItemAt(idx).toSong() }

                val at = QueueCoordinator.findUserQueueInsertionIndex(

                    timeline = timeline,

                    currentIndex = it.currentMediaItemIndex,

                    isNext = true,

                )

                val queued = song.copy(

                    radioName = current?.radioName,

                    playbackSource = current?.playbackSource ?: queueLabel,

                    playbackSourceType = current?.playbackSourceType ?: PlaybackSourceType.QUEUE,

                    playbackSourceId = current?.playbackSourceId,

                ).asQueueEntry(QueueTier.USER_QUEUE)

                it.addMediaItem(at, queued.toMediaItem())

                showQueueNotice(context.getString(R.string.song_will_play_next))

            }

        }

    }

    val onSongSwipe: (Song) -> Unit = { song ->

        if (AppSettings.swipeToPlayNext.value) playNext(song) else addToQueue(song)

    }



    /**

     * Opens an artist or release page given its browse id — or, failing that,

     * its name.

     *

     * Replay's charts are the reason this exists. An artist there is counted by

     * *name*, because a name is the only thing every track carries: a browse id

     * rides along only when the row that queued the track happened to have one,

     * which for a home-feed card or an AutoPlay suggestion it does not. So half

     * the rows on a chart would have nothing to open, and a row that does

     * nothing when tapped is worse than a row that isn't tappable — it reads as

     * the app having failed rather than as the app not offering.

     *

     * Searching for the name is what the user would do next anyway, and it is

     * what the app already does to find a video's catalogue release (see

     * [YtMusicRepository.resolveAudio]). A search that finds nothing says so,

     * which is at least an answer.

     */

    fun openByName(

        browseId: String?,

        name: String,

        subtitle: String?,

        type: BrowseType,

        artwork: String? = null,

    ) {

        if (browseId != null) {

            val credit = subtitle ?: context.getString(

                if (type == BrowseType.ARTIST) R.string.artist else R.string.album,

            )

            viewModel.openDetail(browseId, name, credit, artwork, type)

            return

        }

        scope.launch {

            val filter = if (type == BrowseType.ARTIST) {

                SearchFilter.ARTISTS

            } else {

                SearchFilter.ALBUMS

            }

            val query = listOfNotNull(name, subtitle).joinToString(" ")

            val hit = YtMusicRepository.search(query, filter).getOrNull()

                ?.filterIsInstance<SearchResult.Browse>()

                ?.firstOrNull()

                ?.item

            if (hit == null) {

                Toast.makeText(

                    context,

                    context.getString(R.string.couldnt_find, name),

                    Toast.LENGTH_SHORT,

                ).show()

            } else {

                viewModel.openDetail(

                    hit.browseId,

                    hit.title,

                    hit.subtitle,

                    hit.thumbnailUrl ?: artwork,

                    hit.type,

                )

            }

        }

    }



    /**

     * A whole album, playlist or library list onto the queue in one go.

     *

     * [next] picks which of the two positions the single-track menu already

     * offers it lands in — straight after the current track, or behind

     * everything else the user queued but still ahead of AutoPlay (see

     * [addToQueue]). The list keeps its own running order either way: this

     * *adds* a release, it doesn't start one, so [QueueShuffle] has no say here.

     *

     * There is usually nothing on screen to show for it — the queue panel is

     * shut, the current track carries on — so the count is said out loud, the

     * same way a batch download is.

     */

    val queueSongs: (List<Song>, Boolean) -> Unit = { songs, next ->

        if (songs.isNotEmpty()) {

            scope.launch {

                if (refusedByHost()) return@launch

                val c = controller

                if (c == null || c.mediaItemCount == 0) {

                    // Nothing to queue behind. "Add to queue" on a silent

                    // player can only mean start here — and adding without

                    // preparing would leave the list sitting in a player that

                    // never gets round to it.

                    play(songs, 0)

                } else {

                    val toAdd = if (ListenTogether.state.value.inParty) {

                        val upcoming = (c.mediaItemCount - (c.currentMediaItemIndex + 1)).coerceAtLeast(0)

                        val slotsLeft = (25 - upcoming).coerceAtLeast(0)

                        if (slotsLeft <= 0) {

                            showQueueNotice(context.getString(R.string.party_queue_full, 25))

                            return@launch

                        }

                        songs.take(slotsLeft)

                    } else {

                        songs

                    }

                    val timeline = player.queue.takeIf { q -> q.size == c.mediaItemCount }

                        ?: (0 until c.mediaItemCount).map { idx -> c.getMediaItemAt(idx).toSong() }

                    val at = QueueCoordinator.findUserQueueInsertionIndex(

                        timeline = timeline,

                        currentIndex = c.currentMediaItemIndex,

                        isNext = next,

                    )

                    val current = c.currentMediaItem?.toSong()

                    c.addMediaItems(

                        at,

                        toAdd.map {

                            it.copy(

                                radioName = current?.radioName,

                                playbackSource = current?.playbackSource ?: queueLabel,

                                playbackSourceType = current?.playbackSourceType

                                    ?: PlaybackSourceType.QUEUE,

                                playbackSourceId = current?.playbackSourceId,

                            ).asQueueEntry(QueueTier.USER_QUEUE).toMediaItem()

                        },

                    )

                    val message = context.resources.getQuantityString(

                        if (next) R.plurals.songs_will_play_next else R.plurals.songs_added_to_queue,

                        toAdd.size,

                        toAdd.size,

                    )

                    showQueueNotice(message)

                }

            }

        }

    }

    val addSongsToQueue: (List<Song>) -> Unit = { songs -> queueSongs(songs, false) }

    val playSongsNext: (List<Song>) -> Unit = { songs -> queueSongs(songs, true) }



    // ---- Links from outside the app ----



    /**

     * A YouTube Music link tapped elsewhere on the device, a link shared into

     * BitChord, or "play something" said to the assistant — see [MusicLink].

     *

     * Keyed on the controller as well as the request, because a link is as

     * often as not what cold-starts the app: the session it has to play into is

     * still connecting the first time this runs, and returning empty-handed

     * without spending the request is what lets the second run serve it.

     */

    val linkRequest by MusicLink.pending.collectAsStateWithLifecycle()

    val shortcutTarget by AuraAppShortcuts.pending.collectAsStateWithLifecycle()

    var assistantVoiceHandler by remember { mutableStateOf<((String) -> Unit)?>(null) }

    HandleIncomingMusicLink(
        linkRequest = linkRequest,
        controller = controller,
        context = context,
        sharedLinkLabel = sharedLinkLabel,
        searchLabel = searchLabel,
        viewModel = viewModel,
        playRadio = playRadio,
        playRadioAt = playRadioAt,
        onOpenSearchTab = { ui.selectedTab = TAB_SEARCH },
        dismissPlayer = dismissPlayer,
        assistantVoiceHandler = assistantVoiceHandler,
    )

    HandleIncomingAppShortcut(
        shortcutTarget = shortcutTarget,
        controller = controller,
        viewModel = viewModel,
        onOpenPlayer = { ui.showNowPlaying = true },
        onOpenReplay = {
            ui.replayLandingPage = ReplayStoryPage.INTRO
            ui.showReplay = true
        },
        dismissPlayer = dismissPlayer,
    )



    // ---- Album / playlist menu ----



    /**

     * Holding an album or playlist card, wherever one is drawn.

     *

     * Artists are left out. An artist page is a selection of their work rather

     * than a running order, and "add Radiohead to the queue" has no answer that

     * isn't a guess — so holding an artist card does nothing, as it did before.

     */

    val onBrowseLongPress: (ShelfItem) -> Unit = { item ->

        val id = item.browseId

        val type = id?.let { viewModel.browseTypeOf(it) }

        if (id != null && type != BrowseType.ARTIST) {

            openBrowseMenu(

                BrowseTarget(

                    browseId = id,

                    title = item.title,

                    subtitle = item.subtitle,

                    thumbnailUrl = item.thumbnailUrl,

                    type = type ?: BrowseType.OTHER,

                    downloadId = downloadIdFor(id),

                ),

            )

        }

    }



    /**

     * The track a song card stands for, or null if the card is a collection.

     *

     * The card's own subtitle is billed as "Song • Chelsea Wolfe"; only the

     * credit belongs in the field the player, mini player and everything

     * downstream read.

     */

    val shelfSong: (ShelfItem) -> Song? = { item ->

        item.videoId?.let { videoId ->

            Song(

                videoId = videoId,

                title = item.title,

                artist = InnertubeParser.artistFromSubtitle(item.subtitle),

                thumbnailUrl = item.thumbnailUrl,

            )

        }

    }



    /**

     * Holding a card on a feed whose shelves mix tracks with collections —

     * Quick picks and Recently played are songs, Listen again is either.

     *

     * [onBrowseLongPress] alone answered only half of them: a track card

     * carries a videoId and no browse id, so holding one fell through its

     * null check and nothing opened. Dispatched on the same test as the tap

     * below, so a card that plays a song offers the track menu and a card that

     * opens a page offers the album / playlist one.

     */

    val onShelfLongPress: (ShelfItem) -> Unit = { item ->

        val song = shelfSong(item)

        if (song != null) openSongMenu(song) else onBrowseLongPress(item)

    }



    /**

     * Hands [action] the target's whole track list.

     *

     * A card has no tracks behind it — its page was never opened — so the

     * listing is fetched first, all of it, and the menu that asked has already

     * closed by the time it lands. A release page's overflow passes the rows it

     * is already showing and this is immediate.

     *

     * Album rows arrive with no album name of their own, the same way they do on

     * the page (see `withAlbum` below), so the title is stamped on here too —

     * otherwise a track queued from an album card reaches the player and the

     * download folder with nothing to file it under.

     */

    val withBrowseSongs: (BrowseTarget, (List<Song>) -> Unit) -> Unit = { target, action ->

        val stamp: (List<Song>) -> Unit = { songs ->

            action(

                songs.map { song ->

                    song.copy(

                        albumName = if (target.type == BrowseType.ALBUM) {

                            song.albumName ?: target.title

                        } else {

                            song.albumName

                        },

                        playbackSource = target.title,

                        playbackSourceType = PlaybackSourceType.BROWSE,

                        playbackSourceId = target.browseId,

                    )

                },

            )

        }

        when {

            target.songs.isNotEmpty() -> stamp(target.songs)

            target.browseId == null ->

                Toast.makeText(context, context.getString(R.string.no_tracks_here), Toast.LENGTH_SHORT).show()

            else -> viewModel.collectSongs(target.browseId, target.thumbnailUrl) { result ->

                result.fold(

                    onSuccess = stamp,

                    onFailure = {

                        val message = it.message ?: context.getString(R.string.couldnt_load_tracks)

                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

                    },

                )

            }

        }

    }



    // ---- Downloads ----

    // Two permissions, and never both on one device: writing to the shared

    // Music folder needs storage access below API 29 and none at all from

    // 29 on, where MediaStore grants an app its own rows; notifications are

    // only asked for from API 33. So the branches below are mutually exclusive

    // by SDK level, and nothing here can stack two dialogs on each other.

    var downloadPending by remember { mutableStateOf<List<Song>>(emptyList()) }

    /**

     * What the pending batch was asked for as, held alongside it for the same

     * reason: the storage-permission dialog is a round trip through another

     * process, and the release has to survive it or a whole album granted

     * permission arrives as forty loose tracks.

     */

    var downloadPendingFrom by remember { mutableStateOf<DownloadTarget?>(null) }

    val notifyPermission = rememberLauncherForActivityResult(

        ActivityResultContracts.RequestPermission(),

    ) { /* Refusing costs the progress notification, not the download. */ }

    val storagePermission = rememberLauncherForActivityResult(

        ActivityResultContracts.RequestPermission(),

    ) { granted ->

        val songs = downloadPending

        val from = downloadPendingFrom

        downloadPending = emptyList()

        downloadPendingFrom = null

        when {

            songs.isEmpty() -> Unit

            granted -> {

                songs.forEach { Downloads.enqueue(context, it, from?.title) }

                if (from != null) Downloads.markRequested(from.id, songs.map { it.videoId })

            }

            // The one case where refusing is fatal: below API 29 there is no

            // other way to reach the Music folder.

            else -> Toast

                .makeText(context, context.getString(R.string.storage_required_save), Toast.LENGTH_SHORT)

                .show()

        }

    }

    var pendingLocalMusicAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(

        ActivityResultContracts.RequestPermission(),

    ) { granted ->

        if (granted) {

            viewModel.reloadLocalDetail("local:all")

            viewModel.reloadLocalDetail("local:downloads")

            viewModel.loadLibrarySongs()

            pendingLocalMusicAction?.invoke()

            pendingLocalMusicAction = null

        } else {

            pendingLocalMusicAction = null

            Toast.makeText(context, context.getString(R.string.storage_required_read), Toast.LENGTH_SHORT).show()

        }

    }

    val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

        Manifest.permission.READ_MEDIA_AUDIO

    } else {

        Manifest.permission.READ_EXTERNAL_STORAGE

    }



    val isOnline by AppSettings.isOnline.collectAsStateWithLifecycle()

    var isRetryingConnection by remember { mutableStateOf(false) }



    val playLocalMusicNow: () -> Unit = {

        if (!LocalMediaRepository.hasStoragePermission(context)) {

            pendingLocalMusicAction = {

                scope.launch {

                    val songs = LocalMediaRepository.getLocalMusic(context).ifEmpty {

                        LocalMediaRepository.getDownloadedSongs(context)

                    }

                    if (songs.isNotEmpty()) {

                        playFrom(

                            songs,

                            0,

                            QueueSource(

                                context.getString(R.string.local_music),

                                PlaybackSourceType.BROWSE,

                                "local:all",

                            ),

                        )

                        ui.showNowPlaying = true

                    }

                }

            }

            mediaPermissionLauncher.launch(mediaPermission)

        } else {

            scope.launch {

                val songs = LocalMediaRepository.getLocalMusic(context).ifEmpty {

                    LocalMediaRepository.getDownloadedSongs(context)

                }

                if (songs.isNotEmpty()) {

                    playFrom(

                        songs,

                        0,

                        QueueSource(

                            context.getString(R.string.local_music),

                            PlaybackSourceType.BROWSE,

                            "local:all",

                        ),

                    )

                    ui.showNowPlaying = true

                } else {

                    Toast.makeText(

                        context,

                        context.getString(R.string.no_tracks_here),

                        Toast.LENGTH_SHORT,

                    ).show()

                }

            }

        }

    }



    val browseDeviceMusicNow: () -> Unit = {

        if (!LocalMediaRepository.hasStoragePermission(context)) {

            pendingLocalMusicAction = {

                viewModel.openDetail(

                    browseId = "local:all",

                    title = context.getString(R.string.local_music),

                )

            }

            mediaPermissionLauncher.launch(mediaPermission)

        } else {

            viewModel.openDetail(

                browseId = "local:all",

                title = context.getString(R.string.local_music),

            )

        }

    }



    val tryReconnectNow: () -> Unit = {

        isRetryingConnection = true

        scope.launch {

            kotlinx.coroutines.delay(650)

            val online = AppSettings.checkIsOnline(context)

            if (online) {

                viewModel.loadHome()

                viewModel.loadExplore()

                viewModel.refresh(MainViewModel.Feed.HOME)

                viewModel.refresh(MainViewModel.Feed.EXPLORE)

                Toast.makeText(context, "Connection restored!", Toast.LENGTH_SHORT).show()

            } else {

                Toast.makeText(

                    context,

                    "No internet connection yet. Check Wi-Fi or mobile data.",

                    Toast.LENGTH_SHORT,

                ).show()

            }

            isRetryingConnection = false

        }

    }



    // The Search tab's Library source reads the Local Music folder, so it asks

    // for the same permission opening that folder does.

    val onSearchSourceChange: (SearchSource) -> Unit = { source ->

        if (source == SearchSource.LIBRARY && !LocalMediaRepository.hasStoragePermission(context)) {

            mediaPermissionLauncher.launch(mediaPermission)

        }

        viewModel.setSearchSource(source)

    }

    // Shared by the Library tab itself and by a shelf's "Show all" page, so a

    // card opens the same way from either.

    val onLibraryItemClick: (ShelfItem) -> Unit = { item ->

        item.browseId?.let { id ->

            if (id == SPOTIFY_BROWSE_ID) {

                ui.showSpotify = true

                return@let

            }

            if ((id == "local:all" || id == "local:downloads") && !LocalMediaRepository.hasStoragePermission(context)) {

                mediaPermissionLauncher.launch(mediaPermission)

            }

            // Left set rather than cleared: a card opened from a shelf's

            // "Show all" page stacks a detail page over it exactly as one

            // opened from the Library tab stacks over that, so back from the

            // release lands on the grid rather than skipping past it. Every

            // place that reads `libraryShowAll` alongside `detail` favours

            // `detail` while both are set — see the AnimatedContent below.

            viewModel.openDetail(

                browseId = id,

                title = item.title,

                subtitle = item.subtitle,

                thumbnailUrl = item.thumbnailUrl,

            )

        }

    }

    // Takes a list so a single tap on an album/playlist header can queue the

    // whole thing — the permission dance only needs to happen once for the

    // batch, not once per track.

    //

    // [from] is what the list *is*, when it is a release rather than a

    // selection: an album or a playlist. It is recorded whole, so the Downloads

    // page can offer the thing that was tapped back rather than the forty rows

    // it decomposed into — see [Downloads.rememberCollection]. Null for a single

    // track, which is not a release however many of them are asked for one at a

    // time.

    val startDownload: (List<Song>, DownloadTarget?) -> Unit = { requested, from ->

        val saved = Downloads.saved.value

        // Already on disk, and already queued or running: neither needs asking

        // again. What's left is what a tap on "Download" actually means.

        //

        // The release's cover is stamped onto any row that hasn't got one, as a

        // last check before the tap becomes a file.

        //

        // An album page bills its artwork once, in the header — its track rows

        // carry no thumbnail at all, see [InnertubeParser.parseResponsiveListItem]

        // — and a row that reaches [MediaTagger.artworkFor] with a null url is a

        // track saved with no cover in the file and none in [SavedSongMetadata]

        // either, so nothing downstream can draw one afterwards.

        // `MainViewModel.withArtwork` normally fills those in as a page loads and

        // covers the usual route here; this is the backstop for a list that

        // reached this function some other way, and it is worth having precisely

        // because the failure is silent and permanent — the file is written

        // without a cover, and re-downloading adopts the untagged copy rather

        // than replacing it.

        val songs = requested

            .filter { it.videoId !in saved }

            .map { song ->

                val cover = from?.thumbnailUrl

                if (song.thumbnailUrl.isNullOrBlank() && !cover.isNullOrBlank()) {

                    song.copy(thumbnailUrl = cover)

                } else {

                    song

                }

            }

        // Asked here as well as inside [Downloads.enqueue] — not instead of it.

        // Enqueue is the invariant and has to refuse whoever calls it, including

        // the storage-permission continuation below, which resumes long enough

        // after this check for the connection to have changed under it. This is

        // the one place that knows the tap was for forty tracks and can say so

        // once, rather than leaving forty identical failed rows to be read.

        val blocked = songs.isNotEmpty() && !AppSettings.downloadsAllowedNow

        if (songs.isNotEmpty() && !blocked) {

            val needsStorage = AppSettings.exportDownloads.value && DownloadStore.needsLegacyPermission() &&

                ContextCompat.checkSelfPermission(

                    context,

                    Manifest.permission.WRITE_EXTERNAL_STORAGE,

                ) != PackageManager.PERMISSION_GRANTED



            // Asked for here rather than at launch because here is where it means

            // something: a download is the first thing this app does that the user

            // is expected to walk away from.

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&

                ContextCompat.checkSelfPermission(

                    context,

                    Manifest.permission.POST_NOTIFICATIONS,

                ) != PackageManager.PERMISSION_GRANTED

            ) {

                notifyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

            }



            if (needsStorage) {

                downloadPending = songs

                downloadPendingFrom = from

                storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)

            } else {

                songs.forEach { Downloads.enqueue(context, it, from?.title) }

                if (from != null) Downloads.markRequested(from.id, songs.map { it.videoId })

            }

        }

        // Recorded for everything that was asked for, not just what still has to

        // be fetched: a release whose tracks are already on the device is still

        // that release, and the point of the record is to group them. Skipped

        // only when the whole batch was refused, since then there will be

        // nothing on disk for it to group.

        if (from != null && !blocked) {

            Downloads.rememberCollection(from, requested)

            // A collection cover is not part of any audio file. Cache the

            // header image separately so its Downloads card still has artwork

            // with no connection, then atomically replace the remote URL in

            // the persisted collection record.

            if (!from.thumbnailUrl.isNullOrBlank()) {

                scope.launch(Dispatchers.IO) {

                    MediaTagger.cacheArtwork(context.applicationContext, from.thumbnailUrl)

                        ?.let { Downloads.rememberCollectionArtwork(from.id, it) }

                }

            }

        }

        when {

            // The row's own icon reports a queued download, so a single tap

            // normally needs no toast — but a refused one leaves the row exactly

            // as it was, and a button that visibly does nothing is worse than a

            // long message. So this one is said whatever the count.

            blocked -> Toast.makeText(

                context,

                context.getString(R.string.wifi_only_download_refusal),

                Toast.LENGTH_LONG,

            ).show()

            requested.size > 1 -> {

                val message = if (songs.isEmpty()) {

                    context.getString(R.string.already_downloaded)

                } else {

                    context.resources.getQuantityString(

                        R.plurals.downloading_song_count,

                        songs.size,

                        songs.size,

                    )

                }

                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

            }

        }

    }

    /**

     * One track on its own, which is never a release.

     *

     * A track reached through AutoPlay or a radio queue often has no duration

     * string at all — YouTube's watch-queue rows don't always send

     * `lengthText` — while the player itself knows exactly how long the same

     * track runs once it has loaded. Backfilled from there when it's the song

     * on screen, so downloading it isn't handed a duration of zero and

     * silently skipped for lyrics — see [LyricsTag.forTrack].

     */

    val downloadSong: (Song) -> Unit = { song ->

        val withDuration = if (song.durationMillis() <= 0L &&

            player.song?.videoId == song.videoId && player.durationMs > 0L

        ) {

            song.copy(durationText = formatDurationText(player.durationMs))

        } else {

            song

        }

        startDownload(listOf(withDuration), null)

    }

    val directLinkBridge = rememberDirectLinkBridge(
        context = context,
        viewModel = viewModel,
        sharedLinkLabel = sharedLinkLabel,
        currentSong = player.song,
        positionMs = player.position.positionMs,
        durationMs = player.durationMs,
        readClipboardText = { clipboard.getText()?.text?.trim().orEmpty() },
        playRadioAt = playRadioAt,
        playFrom = playFrom,
        playNext = playNext,
        addToQueue = addToQueue,
        downloadSong = downloadSong,
        downloadAllSongs = { songs -> startDownload(songs, null) },
    )

    val voiceBridge = rememberVoiceUiBridge(
        context = context,
        viewModel = viewModel,
        searchLabel = searchLabel,
        controller = controller,
        currentSong = player.song,
        isPlaying = player.isPlaying,
        voiceClarityEnabled = directLinkBridge.voiceClarityEnabled,
        onToggleVoiceClarity = directLinkBridge.onToggleVoiceClarity,
        playFrom = playFrom,
        playRadio = playRadio,
        playNext = playNext,
        addToQueue = addToQueue,
        startRadio = startRadio,
        downloadSong = downloadSong,
        openSearchWithQuery = { q ->
            dismissPlayer()
            ui.selectedTab = TAB_SEARCH
            viewModel.searchFor(q)
        },
        openEqualizer = {
            dismissPlayer()
            ui.showSettings = true
            ui.settingsSubScreen = "equalizer"
            ui.showEqualizer = true
        },
        openPartyMode = {
            dismissPlayer()
            ui.showSettings = true
            ui.settingsSubScreen = "listen_together"
            ui.showListenTogether = true
        },
        navigateTo = { destination ->
            dispatchBitChordVoiceDestination(
                destination = destination,
                context = context,
                viewModel = viewModel,
                hasAccount = account != null,
                hasPlayingSong = player.song != null,
                nowPlayingOpen = ui.showNowPlaying,
                dismissPlayer = dismissPlayer,
                requestStoragePermission = {
                    if (!LocalMediaRepository.hasStoragePermission(context)) {
                        mediaPermissionLauncher.launch(mediaPermission)
                    }
                },
                onClearOverlays = {
                    viewModel.clearDetail()
                    viewModel.closeMoodGenre()
                    ui.showSettings = false
                    ui.showEqualizer = false
                    ui.showReplay = false
                    ui.replayStory = null
                    ui.showReplayShare = false
                    ui.showHistory = false
                    ui.showSources = false
                    ui.showListenTogether = false
                    ui.showDownloadManager = false
                    ui.showAccountScrobbling = false
                    ui.showDiscord = false
                    ui.showSpotify = false
                    ui.showSleepTimer = false
                    ui.showAuraDj = false
                    ui.libraryShowAll = null
                },
                onSelectTab = { ui.selectedTab = it },
                onShowDownloadManager = { ui.showDownloadManager = true },
                onShowHistory = { ui.showHistory = true },
                onShowReplay = {
                    ui.replayLandingPage = ReplayStoryPage.INTRO
                    ui.showReplay = true
                },
                onShowSettings = { ui.showSettings = true },
                onShowNowPlaying = { ui.showNowPlaying = true },
                onOpenPlayerPanel = { kind ->
                    ui.playerPanelRequestId += 1
                    ui.playerPanelRequest = PlayerPanelRequest(ui.playerPanelRequestId, kind)
                    ui.showNowPlaying = true
                },
                onShowAuraDj = { ui.showAuraDj = true },
                onShowSleepTimer = { ui.showSleepTimer = true },
            )
        },
        openMilestoneStone = { stoneId ->
            dismissPlayer()
            ui.showSettings = false
            ui.showSleepTimer = false
            ui.initialLibraryMilestoneId = stoneId
            ui.showLibraryMilestones = true
            true to context.getString(R.string.voice_nav_milestones)
        },
    )
    assistantVoiceHandler = { q -> voiceBridge.executeSpokenText(q, false, false) }



    // Content padding leaves room for the frosted bar above and the tab bar

    // (plus mini player) below, so nothing is ever trapped under the glass.

    //

    // The top is measured off the bar rather than guessed at: the bar is pinned

    // under the status bar inset, and that inset varies by device and by window,

    // so a fixed number only ever lines up on the one device it was picked on.

    // See [topBarContentPadding].

    val listPadding = PaddingValues(

        top = topBarContentPadding(),

        bottom = if (player.song != null) 210.dp else 140.dp,

    )



    // What colour the page currently under the bars is. The fades either end

    // of the screen are flat colour wherever their blur has least to say, so

    // handing them the theme's background puts a black band on a page that is

    // washed in an artwork's colour instead. Off a detail page this resolves

    // to the theme's background anyway, which is exactly right there.

    //

    // An artist page is coloured from Apple's art when it has some, so this has

    // to read the same source the page does or the bars stay the YouTube photo's

    // colour while the page beneath them has moved on.

    val appleArtVersion by AppleArtistArtRepository.updates.collectAsStateWithLifecycle()

    val detailApple = remember(detail?.title, detail?.type, appleArtVersion) {

        detail?.takeIf { it.type == BrowseType.ARTIST }

            ?.let { AppleArtistArtRepository.cached(it.title) }

    }

    val detailPalette = rememberArtworkPalette(

        imageUrl = detailApple?.heroUrl ?: detail?.thumbnailUrl,

        keyColors = detailApple?.keyColors(),

    )



    // One set of numbers for the cards, the page, the stories and the shared

    // picture, so they cannot disagree. Read while any of them is on screen —

    // which includes the Library tab, since the cards live at the top of it.

    // See [rememberReplayState].

    val replayOpen = ui.showReplay || ui.replayStory != null || ui.showReplayShare || ui.showLibraryMilestones ||

        (ui.selectedTab == TAB_LIBRARY && detail == null && !ui.showSettings)

    val (replay, setReplayPeriod) = rememberReplayState(replayOpen)

    LaunchedEffect(ui.showLibraryMilestones, replay.loading, replay.summary) {
        if (ui.showLibraryMilestones && !replay.loading && (replay.summary == null || replay.summary.isEmpty)) {
            ui.showLibraryMilestones = false
            AuraVoiceExecutor.emitConfirmation(context.getString(R.string.voice_nav_no_milestones))
        }
    }

    val replayCards = remember(replay.summary) {

        replay.summary?.takeUnless { it.isEmpty }?.cards(context).orEmpty()

    }

    var dailyHighlights by remember { mutableStateOf<com.music.bitchord.data.stats.DailyHighlightsSummary?>(null) }

    LaunchedEffect(replayOpen, player.song?.videoId, replay.summary) {

        if (replayOpen) {

            dailyHighlights = com.music.bitchord.data.stats.ListeningStats.dailyHighlights()

        }

    }



    // ---- The track in the player ----

    // Whatever started this track knew its title and its artwork, but rarely

    // which album or artist page it belongs to. Fill that in while the player

    // is actually up — when the sheet is raised, so playing an album from the

    // mini player still costs nothing.

    val playerShowing = ui.showNowPlaying

    var links by remember { mutableStateOf<Song?>(null) }

    LaunchedEffect(player.song?.videoId, playerShowing) {

        links = null

        ui.linksLoading = false

        if (!playerShowing) return@LaunchedEffect

        val current = player.song ?: return@LaunchedEffect

        if (current.albumId != null && current.artistId != null) return@LaunchedEffect

        ui.linksLoading = true

        links = YtMusicRepository.trackLinks(current.videoId).getOrNull()

        ui.linksLoading = false

    }

    val playerSong = player.song?.let { current ->

        val extra = links?.takeIf { it.videoId == current.videoId } ?: return@let current

        current.copy(

            artistId = current.artistId ?: extra.artistId,

            albumId = current.albumId ?: extra.albumId,

            albumName = current.albumName ?: extra.albumName,

        )

    }

    // The three-dot menu snapshots the track into songActions when it's opened,

    // so a menu opened before the lookup above resolves would otherwise be

    // stuck without album/artist rows even after the ids come in. Keep it in

    // sync while it's showing this track.

    LaunchedEffect(playerSong) {

        if (playerSong != null && ui.songActions?.videoId == playerSong.videoId) {

            ui.songActions = playerSong

        }

    }



    // The player's whole parameter list, kept apart from the sheet that

    // mounts it so the sheet's own setup reads on its own.

    val nowPlaying: @Composable (Song) -> Unit = { song ->
        BitChordNowPlayingContent(
            song = song,
            optimisticVersionSong = optimisticVersionSong,
            convertedAudioId = convertedAudioId,
            convertedVideoId = convertedVideoId,
            keepVideoId = keepVideoId,
            activeRadioSeed = activeRadioSeed,
            partyState = partyState,
            accountName = account?.name,
            windowWidth = windowWidth,
            windowHeight = windowHeight,
            player = player,
            playPauseBusy = playPauseBusy,
            switchingAudioVersion = switchingAudioVersion,
            togglePlayPause = togglePlayPause,
            controller = controller,
            showHostOnlyNotice = showHostOnlyNotice,
            shuffleEnabled = shuffleEnabled,
            shuffleMode = shuffleMode,
            autoplayEnabled = autoplayEnabled,
            signedIn = signedIn,
            likeStatuses = likeStatuses,
            viewModel = viewModel,
            downloadSong = downloadSong,
            onOpenMenu = {
                ui.menuFromPlayer = true
                ui.songMenuOrigin = null
                ui.songMenuAnchor = MenuAnchor.consume()
                ui.songActions = song
                if (!AppSettings.reduceDynamicBlur.value && !ui.playerLiveCanvas) playerBackdrop.capture()
            },
            dismissPlayer = dismissPlayer,
            context = context,
            scope = scope,
            queueLabel = queueLabel,
            onOpenPlaybackSource = { sourceType, sourceTitle, sourceId ->
                dismissPlayer()
                viewModel.clearDetail()
                ui.showSettings = false
                ui.showAccountScrobbling = false
                ui.showSources = false
                ui.showListenTogether = false
                ui.showEqualizer = false
                ui.showReplay = false
                ui.settingsSubScreen = null
                ui.showHistory = false
                ui.showDiscord = false
                ui.showSpotify = false
                ui.libraryShowAll = null
                when (sourceType) {
                    PlaybackSourceType.BROWSE -> if (sourceId != null) {
                        viewModel.closeMoodGenre()
                        viewModel.openDetail(sourceId, sourceTitle)
                    }
                    PlaybackSourceType.HOME -> {
                        viewModel.closeMoodGenre()
                        ui.selectedTab = TAB_HOME
                    }
                    PlaybackSourceType.SEARCH -> {
                        viewModel.closeMoodGenre()
                        ui.selectedTab = TAB_SEARCH
                    }
                    PlaybackSourceType.HISTORY -> ui.showHistory = true
                    PlaybackSourceType.REPLAY -> {
                        ui.replayLandingPage = com.music.bitchord.ui.replay.ReplayStoryPage.INTRO
                        ui.showReplay = true
                    }
                    PlaybackSourceType.EXPLORE -> ui.selectedTab = TAB_EXPLORE
                    PlaybackSourceType.SHARED_LINK -> if (sourceId != null) {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://music.youtube.com/watch?v=$sourceId"),
                            ),
                        )
                    }
                    PlaybackSourceType.QUEUE -> Unit
                }
            },
            lyrics = lyrics,
            lyricsSource = lyricsSource,
            lyricsProviderStates = lyricsProviderStates,
            lyricsChecked = lyricsChecked,
            showLyricsOffset = ui.showLyricsOffset,
            onDismissLyricsOffset = { ui.showLyricsOffset = false },
            onListenTogether = {
                dismissPlayer()
                ui.showSettings = true
                ui.showListenTogether = true
            },
            addToQueue = addToQueue,
            onVoiceCommand = voiceBridge.startVoiceCommand,
            voiceListening = voiceBridge.isListening || voiceBridge.wakeActive,
            onShareSong = { targetSong, posMs ->
                ui.songSharePositionMs = posMs
                ui.songToShare = targetSong
            },
            onSaveQueueAsPlaylist = { title, queueSongs, andShare ->
                val creator = account?.name?.trim()?.takeIf { it.isNotEmpty() }
                val saved = viewModel.saveQueueAsPlaylist(title, queueSongs, creator)
                Toast.makeText(context, "Saved \"${saved.title}\"", Toast.LENGTH_SHORT).show()
                if (andShare) {
                    dismissPlayer()
                    ui.collectionToShare = com.music.bitchord.ui.player.CollectionShareTarget(
                        title = saved.title,
                        creatorName = saved.creatorName,
                        type = BrowseType.PLAYLIST,
                        browseId = saved.browseId,
                        thumbnailUrl = saved.songs.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl,
                        songs = saved.songs,
                    )
                }
            },
            panelRequest = ui.playerPanelRequest,
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        BitChordBackHandlers(
            ui = ui,
            viewModel = viewModel,
            hasDetail = detail != null,
            hasMoodGenre = selectedMoodGenre != null,
        )



        // On a tablet the page and the player stand side by side rather than

        // one over the other: everything a phone stacks in a single column —

        // the feed, the frosted bars, the tab row — becomes the left half of

        // a row, and the player is the right. Off a tablet the row has the

        // one child it always had and changes nothing.

        // Whether a portrait player fully up has the page covered. Derived, so the

        // page's draw below hears when that flips rather than on every frame of the

        // sheet's travel: read straight off the fraction, each of those frames

        // redrew the page's whole window behind the player, glass and blurs and all.

        val coveredByPlayer by remember {

            derivedStateOf { ui.showNowPlaying && playerDock.attached && playerDock.openFraction() >= 1f }

        }



        Row(
            Modifier
                .fillMaxSize()
                .snapshotBackdropSource(pageBackdrop)
                .drawWithContent {
                    if (!coveredByPlayer) drawContent()
                },
        ) {

            Box(Modifier.weight(1f).fillMaxHeight()) {

                AnimatedContent(

                    targetState = when {

                        ui.showSpotify && detail == null -> "spotify"

                        ui.showDiscord -> "discord"

                        ui.showHistory -> "history"

                        // `&& detail == null`: a card opened from the grid

                        // stacks a detail page over it exactly as one opened

                        // from the Library tab does — see

                        // [onLibraryItemClick] — so with both set this must

                        // give way to the `detail != null` branch below it

                        // rather than keep showing the grid underneath.

                        ui.libraryShowAll != null && detail == null -> "library_show_all"

                        // When a sub-screen overlay is active, keep SettingsSheet

                        // mounted so its scroll position survives.  The overlay is

                        // rendered below the AnimatedContent block.

                        ui.settingsSubScreen != null -> "settings"

                        ui.showAccountScrobbling -> "account_scrobbling"

                        ui.showSources -> "sources"

                        ui.showListenTogether -> "listen_together"

                        ui.showEqualizer -> "equalizer"

                        // Above Replay, not below it. The top bar's account

                        // button sets `showSettings` from every page including

                        // this one, so with Replay winning the tie the button

                        // was live, hit, and changed nothing on screen.

                        ui.showSettings -> "settings"

                        ui.showReplay -> "replay"

                        detail != null -> detail.browseId

                        else -> "$TAB_KEY${ui.selectedTab}"

                    },

                    // Tabs swap outright; everything else crossfades.

                    //

                    // A tab is not a place you travel to — the bar is the whole

                    // navigation and it carries its own movement — so a fade

                    // between two of them only ever reads as a stutter. And it

                    // cannot read as anything else: neither page paints a

                    // background, so a crossfade dissolves both through to the

                    // window and the switch dips through a dimmer frame in the

                    // middle. Pushing a page or raising Settings is a real

                    // change of context and keeps the fade.

                    //

                    // "Show all" swapping with the Library tab underneath it is

                    // the same case as a tab swap, not a pushed page: it's still

                    // that tab, just laid out as a grid instead of a row, sharing

                    // its background rather than painting its own — so this one

                    // pair gets the tab's no-fade swap too, in both directions, or

                    // the dip through a dim frame shows up on every hold of a

                    // card there. A card opened *from* the grid is a real page

                    // and keeps the fade, same as one opened from the row.

                    transitionSpec = {

                        val tabSwap = initialState.startsWith(TAB_KEY) && targetState.startsWith(TAB_KEY)

                        val libraryTabKey = "$TAB_KEY$TAB_LIBRARY"

                        val libraryShowAllSwap = (initialState == "library_show_all" && targetState == libraryTabKey) ||

                            (targetState == "library_show_all" && initialState == libraryTabKey)

                        if (tabSwap || libraryShowAllSwap) {

                            EnterTransition.None togetherWith ExitTransition.None

                        } else {

                            fadeIn(tween(180)) togetherWith fadeOut(tween(180))

                        }

                    },

                    modifier = Modifier

                        .hazeSource(hazeState)

                        .then(

                            if (glassActive) {

                                Modifier

                                    // Not under "reduce dynamic blur": nothing

                                    // samples the layer then, and recording a

                                    // whole page into one for no reader is the

                                    // cost that setting exists to remove.

                                    .then(

                                        if (glassSamplesBackdrop) {

                                            Modifier.layerBackdrop(appBackdrop)

                                        } else {

                                            Modifier

                                        },

                                    )

                                    // Every page's scroll passes through here, so

                                    // the glass bar collapses on all of them

                                    // without each one having to know about it.

                                    .nestedScroll(navBarScroll)

                            } else {

                                Modifier

                            },

                        ),

                    label = "content",

                ) { key ->

                    // Every branch below reads `key` rather than the state that

                    // produced it. The two are the same thing only for the page

                    // being entered: the one on its way out is still composed,

                    // and asking it what is selected *now* has it redraw itself

                    // as its own replacement — which then fades out from under

                    // the identical copy fading in behind it.

                    val live = detailStack.lastOrNull()?.takeIf {

                        it.browseId == key && key != "settings" && key != "account_scrobbling" &&

                            key != "discord" && key != "replay" && key != "history" &&

                            key != "library_show_all"

                    }

                    // Held for the same reason, one step further on: a popped

                    // page is off the stack before it has finished animating

                    // out, so `live` goes null under it and it would spend its

                    // exit drawing whatever is underneath instead of itself.

                    // Per slot, since each is remembered against its own key.

                    val held = remember(key) { mutableStateOf(live) }

                    if (live != null) held.value = live

                    val page = held.value

                    // This state belongs to this AnimatedContent slot, not to

                    // whichever detail happens to be at the top of the stack

                    // while the slot is fading out.

                    val pageDetailListState = remember(key) {

                        detailListStates.getOrPut(key) { LazyListState() }

                    }

                    if (key == "history") {

                        HistoryScreen(

                            state = historyState,

                            listState = historyListState,

                            currentSong = player.song,

                            isPlaying = player.isPlaying,

                            onSongClick = { songs, index ->

                                playFrom(songs, index, QueueSource(historyLabel, PlaybackSourceType.HISTORY))

                            },

                            onSongLongPress = openSongMenu,

                            onSongSwipe = onSongSwipe,

                            onRetry = viewModel::loadHistory,

                            contentPadding = listPadding,

                        )

                    } else if (key == "library_show_all") {

                        ui.libraryShowAll?.let { shelf ->

                            LibraryGridPage(

                                shelf = shelf,

                                gridState = libraryShowAllGridState,

                                onItemClick = onLibraryItemClick,

                                onItemLongPress = onBrowseLongPress,

                                // Only the Playlists shelf can grow one — see

                                // [PlaylistShelf].

                                onNewPlaylist = if (shelf.title == YtMusicRepository.PLAYLISTS_SHELF) {

                                    { ui.creatingPlaylist = true }

                                } else {

                                    null

                                },

                                contentPadding = listPadding,

                            )

                        }

                    } else if (key == "replay") {

                        ReplayScreen(

                            state = replay,

                            holder = account?.name.orEmpty(),

                            onPeriodChange = setReplayPeriod,

                            onOpenStory = { ui.replayStory = it },

                            // A track tapped on a chart is one the user already

                            // knows they like, so it starts a station off itself

                            // rather than queueing the chart it was on — the

                            // same reading [playRadio] makes of a search hit.

                            onPlaySong = { song ->

                                playRadio(song, QueueSource(replayLabel, PlaybackSourceType.REPLAY))

                            },

                            onOpenArtist = { id, name ->

                                ui.showReplay = false

                                openByName(id, name, null, BrowseType.ARTIST)

                            },

                            onOpenAlbum = { id, title, artist, art ->

                                ui.showReplay = false

                                openByName(id, title, artist, BrowseType.ALBUM, art)

                            },

                            onShare = {

                                ui.replaySharePage = null

                                ui.showReplayShare = true

                            },

                            contentPadding = listPadding,

                            listState = replayListState,

                            landingPage = ui.replayLandingPage,

                            onPlayAll = {
                                val top = replay.summary?.songs?.take(25)?.map { it.song }.orEmpty()
                                if (top.isNotEmpty()) {
                                    playFrom(top, 0, QueueSource(replayLabel, PlaybackSourceType.REPLAY))
                                }
                            },

                            onSavePlaylist = {
                                replay.summary?.let { com.music.bitchord.ui.replay.saveReplayTopPlaylist(context, it) }
                            },

                        )

                    } else if (key == "spotify") {

                        SpotifyLibraryScreen(

                            onOpenPlaylist = { playlist ->

                                viewModel.openDetail(

                                    browseId = SPOTIFY_PAGE_PREFIX + playlist.id,

                                    title = playlist.name,

                                    subtitle = playlist.owner ?: context.getString(R.string.spotify),

                                    thumbnailUrl = playlist.imageUrl,

                                    type = BrowseType.PLAYLIST,

                                )

                            },

                            contentPadding = listPadding,

                        )

                    } else if (
                        key == "discord" ||
                            key == "account_scrobbling" ||
                            key == "sources" ||
                            key == "listen_together" ||
                            key == "equalizer" ||
                            key == "settings"
                    ) {
                        BitChordUtilityPage(
                            key = key,
                            windowWidth = windowWidth,
                            signedIn = signedIn,
                            account = account,
                            selectedChannelName = selectedChannelName,
                            settingsInitialRoute = ui.settingsInitialRoute,
                            listPadding = listPadding,
                            playerSong = player.song,
                            playerPositionMs = player.position.positionMs,
                            playerDurationMs = player.durationMs,
                            activeJamInviteCode = ui.activeJamInviteCode,
                            activeJamInviteServer = ui.activeJamInviteServer,
                            onInviteHandled = {
                                ui.activeJamInviteCode = null
                                ui.activeJamInviteServer = null
                            },
                            viewModel = viewModel,
                            onOpenDiscordLogin = { ui.showDiscordLogin = true },
                            onOpenDiscordDialog = { ui.discordDialog = it },
                            onSignInFromScrobbling = {
                                ui.showAccountScrobbling = false
                                ui.showSettings = false
                                ui.webSession = WebSessionMode.SIGN_IN
                            },
                            onSwitchChannel = {
                                viewModel.loadChannels()
                                ui.showAccountSelector = true
                            },
                            onOpenListenBrainzLogin = { ui.showListenBrainzLogin = true },
                            onOpenLastfmLogin = { ui.showLastfmLogin = true },
                            onOpenDiscord = { ui.showDiscord = true },
                            onOpenSpotify = { ui.showSpotify = true },
                            onEditWebDav = { ui.showWebDavEditor = true },
                            onEditSmb = { ui.showSmbEditor = true },
                            onSourceAlert = { ui.sourceAlert = it },
                            onSignInFromParty = {
                                ui.showListenTogether = false
                                ui.showSettings = false
                                ui.webSession = WebSessionMode.SIGN_IN
                            },
                            onEditPartyServer = { ui.editingPartyServer = true },
                            onSignInFromSettings = {
                                ui.showSettings = false
                                ui.webSession = WebSessionMode.SIGN_IN
                            },
                            onAccountScrobblingFromSettings = {
                                ui.settingsSubScreen = "account_scrobbling"
                                ui.showAccountScrobbling = true
                            },
                            onEqualizerFromSettings = {
                                ui.settingsSubScreen = "equalizer"
                                ui.showEqualizer = true
                            },
                            onOpenReplayFromSettings = {
                                ui.settingsSubScreen = "replay"
                                ui.replayLandingPage = ReplayStoryPage.INTRO
                                ui.showReplay = true
                            },
                            onLyricsSources = { ui.showLyricsSources = true },
                            onTranslationLanguage = { ui.showTranslationLanguage = true },
                            onSourcesFromSettings = {
                                ui.settingsSubScreen = "sources"
                                ui.showSources = true
                            },
                            onListenTogetherFromSettings = {
                                ui.settingsSubScreen = "listen_together"
                                ui.showListenTogether = true
                            },
                            onSpotifyCanvasAuth = { ui.showSpotifyCanvasAuth = true },
                            onAppLanguage = { ui.showAppLanguage = true },
                            onShowUpdateDialog = { ui.showUpdateDialog = true },
                            onAuraAiChat = { ui.showAuraChat = true },
                        )

                    } else if (page != null && page.browseId.isDeviceFolder()) {
                        BitChordDeviceFolderContent(
                            page = page,
                            savedCollections = savedCollections,
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            context = context,
                            scope = scope,
                            webdavUrl = webdavUrl,
                            onUploadToWebDav = { selected -> uploadToWebDav(selected) },
                            playFrom = playFrom,
                            onSongLongPress = openSongMenu,
                            onSongSwipe = onSongSwipe,
                            openBrowseMenu = openBrowseMenu,
                            contentPadding = listPadding,
                        )
                    } else if (page != null) {
                        BitChordDetailPageContent(
                            page = page,
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            listState = pageDetailListState,
                            activeShelf = ui.detailActiveShelf,
                            onActiveShelfChange = { ui.detailActiveShelf = it },
                            playFrom = playFrom,
                            onSongLongPress = openSongMenu,
                            onSongSwipe = onSongSwipe,
                            viewModel = viewModel,
                            onBrowseLongPress = onBrowseLongPress,
                            downloadIdFor = downloadIdFor,
                            onOpenMore = { target -> ui.browseActions = target },
                            signedIn = signedIn,
                            releaseLibrary = releaseLibrary,
                            songSort = songSort,
                            contentPadding = listPadding,
                            playSongsNext = playSongsNext,
                            addSongsToQueue = addSongsToQueue,
                            startDownload = startDownload,
                            onOpenBatchPlaylistPicker = { batch ->
                                ui.playlistTarget = null
                                ui.playlistBatchTargets = batch
                                viewModel.loadPlaylists()
                            },
                            onShowNotice = showQueueNotice,
                        )

                    } else when (key.removePrefix(TAB_KEY).toIntOrNull() ?: ui.selectedTab) {

                        TAB_HOME -> BitChordHomeTabContent(
                            viewModel = viewModel,
                            isOnline = isOnline,
                            homeState = homeState,
                            homeListState = homeListState,
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            onPlayPause = togglePlayPause,
                            signedIn = signedIn,
                            onSignIn = { ui.webSession = WebSessionMode.SIGN_IN },
                            shelfSong = shelfSong,
                            playRadio = playRadio,
                            onShelfLongPress = onShelfLongPress,
                            refreshing = MainViewModel.Feed.HOME in refreshing,
                            pullState = homePull,
                            contentPadding = listPadding,
                            loadingMore = homeLoadingMore,
                            recentlyPlayedLoading = homeRecentlyPlayedLoading,
                            accountName = account?.name,
                            isRetryingConnection = isRetryingConnection,
                            onListenLocalMusic = playLocalMusicNow,
                            onBrowseDeviceMusic = browseDeviceMusicNow,
                            onTryAgain = tryReconnectNow,
                            onFeatureClick = { feature ->
                                when (feature) {
                                    com.music.bitchord.ui.home.AuraFeature.STUDIO_EQ -> ui.showEqualizer = true
                                    com.music.bitchord.ui.home.AuraFeature.LISTEN_TOGETHER -> ui.showListenTogether = true
                                    com.music.bitchord.ui.home.AuraFeature.KARAOKE_LYRICS -> ui.showNowPlaying = true
                                    com.music.bitchord.ui.home.AuraFeature.SLEEP_TIMER -> ui.showSleepTimer = true
                                    com.music.bitchord.ui.home.AuraFeature.REPLAY_2026 -> ui.showReplay = true
                                    com.music.bitchord.ui.home.AuraFeature.AURA_AI -> ui.showAuraChat = true
                                }
                            },
                            onMoodClick = { mood ->
                                val cleanMood = mood.replace(Regex("[^a-zA-Z0-9 &-]"), "").trim()
                                ui.selectedTab = TAB_SEARCH
                                viewModel.searchFor("$cleanMood Music")
                            },
                        )

                        TAB_EXPLORE -> BitChordExploreTabContent(
                            viewModel = viewModel,
                            selectedMoodGenre = selectedMoodGenre,
                            moodGenreShelves = moodGenreShelves,
                            moodGenreListState = moodGenreListState,
                            isOnline = isOnline,
                            exploreState = exploreState,
                            exploreListState = exploreListState,
                            refreshing = MainViewModel.Feed.EXPLORE in refreshing,
                            pullState = explorePull,
                            contentPadding = listPadding,
                            isRetryingConnection = isRetryingConnection,
                            onListenLocalMusic = playLocalMusicNow,
                            onBrowseDeviceMusic = browseDeviceMusicNow,
                            onTryAgain = tryReconnectNow,
                            playRadio = playRadio,
                        )

                        TAB_SEARCH -> BitChordSearchTabContent(
                            query = query,
                            filter = filter,
                            currentSong = player.song,
                            isPlaying = player.isPlaying,
                            results = results,
                            loadingMore = searchLoadingMore,
                            listState = searchListState,
                            scrollResetTrigger = searchScrollReset,
                            focusRequested = ui.searchFocusRequested,
                            onFocusHandled = { ui.searchFocusRequested = false },
                            searchLabel = searchLabel,
                            playRadio = playRadio,
                            openSongMenu = openSongMenu,
                            onSongSwipe = onSongSwipe,
                            onSetPlaylistTarget = { ui.playlistTarget = it },
                            openBrowseMenu = openBrowseMenu,
                            downloadIdFor = downloadIdFor,
                            searchHistory = searchHistory,
                            searchSuggestions = searchSuggestions,
                            viewModel = viewModel,
                            searchSource = searchSource,
                            onSearchSourceChange = onSearchSourceChange,
                            libraryResults = libraryResults,
                            playFrom = playFrom,
                            context = context,
                            listPadding = listPadding,
                            directLinkBridge = directLinkBridge,
                            onVoiceSearchClick = voiceBridge.startVoiceSearch,
                            voiceListening = voiceBridge.isListening,
                        )

                        else -> BitChordLibraryTabContent(
                            signedIn = signedIn,
                            libraryState = libraryState,
                            libraryListState = libraryListState,
                            onLibraryItemClick = onLibraryItemClick,
                            onBrowseLongPress = onBrowseLongPress,
                            onNewPlaylist = { ui.creatingPlaylist = true },
                            onImportSpotifyPlaylist = { ui.showSpotifyImportDialog = true },
                            onShowAll = { ui.libraryShowAll = it },
                            replayCards = replayCards,
                            replay = replay,
                            accountHolderName = account?.name.orEmpty(),
                            dailyHighlights = dailyHighlights,
                            setReplayPeriod = setReplayPeriod,
                            sharingLibraryMilestone = ui.sharingLibraryMilestone,
                            onShareMilestones = {
                                val currentSummary = replay.summary
                                if (currentSummary != null && !currentSummary.isEmpty && !ui.sharingLibraryMilestone) {
                                    scope.launch {
                                        ui.sharingLibraryMilestone = true
                                        runCatching {
                                            com.music.bitchord.ui.replay.shareTopPersonalMilestone(
                                                context = context,
                                                summary = currentSummary,
                                                holderName = account?.name.orEmpty(),
                                            )
                                        }
                                        ui.sharingLibraryMilestone = false
                                    }
                                }
                            },
                            onPlayHighlightSong = { song ->
                                playRadio(song, QueueSource("Today's Highlight", PlaybackSourceType.REPLAY))
                            },
                            onPlayTodayMix = {
                                val songs = dailyHighlights?.todaySongs.orEmpty()
                                if (songs.isNotEmpty()) {
                                    playFrom(songs, 0, QueueSource("Today's Mix", PlaybackSourceType.REPLAY))
                                }
                            },
                            onOpenArtist = { id, name -> openByName(id, name, null, BrowseType.ARTIST) },
                            onOpenMilestones = { stoneId ->
                                ui.initialLibraryMilestoneId = stoneId
                                ui.showLibraryMilestones = true
                            },
                            onOpenReplay = { page ->
                                ui.replayLandingPage = page
                                ui.showReplay = true
                            },
                            onSignIn = { ui.webSession = WebSessionMode.SIGN_IN },
                            onRetry = viewModel::loadLibrary,
                            refreshing = MainViewModel.Feed.LIBRARY in refreshing,
                            onRefresh = { viewModel.refresh(MainViewModel.Feed.LIBRARY) },
                            pullState = libraryPull,
                            contentPadding = listPadding,
                            deviceExtraItems = localPlaylistItems,
                            downloadedReleases = downloadedReleases,
                        )

                    }

                }



                // ---- Settings sub-screen overlays ----

                // When a sub-screen is opened from Settings, AnimatedContent keeps

                // "settings" as target so SettingsSheet stays mounted with its scroll.

                // Each overlay is wrapped in an opaque Surface so it fully obscures

                // the preserved SettingsSheet beneath — without it, both screens bleed

                // through each other and text becomes unreadable.

                //

                // Composed ahead of the top bar, inside the page's own Box: out at

                // the root they were drawn over the bar and swallowed its taps, so

                // these pages had no status-bar scrim, title or back button, and

                // Discord (pushed over Account) was covered by the page it opened

                // from — hence skipped while it is up.

                BitChordChromeStage(
                    ui = ui,
                    signedIn = signedIn,
                    account = account,
                    selectedChannelName = selectedChannelName,
                    listPadding = listPadding,
                    replay = replay,
                    replayLabel = replayLabel,
                    replayListState = replayListState,
                    replayScrolled = replayScrolled,
                    setReplayPeriod = setReplayPeriod,
                    viewModel = viewModel,
                    playRadio = playRadio,
                    openByName = ::openByName,
                    playFrom = playFrom,
                    detail = detail,
                    isLocalDetail = isLocalDetail,
                    detailPaletteBackground = detailPalette.background,
                    detailScrolled = detailScrolled,
                    selectedMoodGenreTitle = selectedMoodGenre?.title,
                    hasSelectedMoodGenre = selectedMoodGenre != null,
                    tabs = tabs,
                    scrolled = scrolled,
                    currentFeed = currentFeed,
                    refreshing = refreshing,
                    currentPull = currentPull,
                    currentListState = currentListState,
                    searchFieldFocus = searchFieldFocus,
                    query = query,
                    searchSource = searchSource,
                    clipboardLinkPrompt = clipboardLinkPrompt,
                    directLinkBridge = directLinkBridge,
                    voiceBridge = voiceBridge,
                    librarySort = librarySort,
                    updateNotice = updateNotice,
                    auraAiUnlocked = auraAiUnlocked,
                    playerSong = player.song,
                    isPlayerPlaying = player.isPlaying,
                    playPauseBusy = playPauseBusy,
                    hazeState = hazeState,
                    context = context,
                    glassActive = glassActive,
                    queueNotice = queueNotice,
                    navBarScroll = navBarScroll,
                    onPlayPause = { togglePlayPause() },
                    onNext = { controller?.seekToNextMediaItem() },
                    onPrevious = { controller?.seekToPrevious() },
                    onExpandPlayer = if (reducePlayerMotion) {
                        { ui.showNowPlaying = true }
                    } else {
                        playerSheetMotion::open
                    },
                    controlsLocked = controlsLocked,
                    onBlockedControl = showHostOnlyNotice,
                    activeDock = activeDock,
                    playerPull = playerSheetMotion.takeIf { !reducePlayerMotion },
                )

            }



        }



        val songMenuBody: @Composable (Song) -> Unit = { song ->
            BitChordSongMenuBody(
                song = song,
                menuFromPlayer = ui.menuFromPlayer,
                player = player,
                onDismiss = { ui.songActions = null },
                onShare = { targetSong, posMs ->
                    ui.songSharePositionMs = posMs
                    ui.songToShare = targetSong
                    ui.songActions = null
                },
                dismissPlayer = dismissPlayer,
                viewModel = viewModel,
                optimisticVersionSong = optimisticVersionSong,
                onSetOptimisticVersionSong = { optimisticVersionSong = it },
                convertedAudioId = convertedAudioId,
                convertedVideoId = convertedVideoId,
                keepVideoId = keepVideoId,
                convertedFromVideo = convertedFromVideo,
                convertedFromAudio = convertedFromAudio,
                onResetConvertedFromVideo = { nextKeepId ->
                    keepVideoId = nextKeepId
                    convertedFromVideo = null
                    convertedAudioId = null
                },
                onResetConvertedFromAudio = {
                    convertedFromAudio = null
                    convertedVideoId = null
                },
                hasAlternateVersion = hasAlternateVersion,
                switchingAudioVersion = switchingAudioVersion,
                controller = controller,
                onSwitchToMusicOnly = { target ->
                    scope.launch { switchToMusicOnly(target, pauseWhileResolving = false) }
                },
                onSwitchToVideo = { target ->
                    scope.launch { switchToVideo(target, pauseWhileResolving = false) }
                },
                detailBrowseId = detail?.browseId,
                signedIn = signedIn,
                likeStatuses = likeStatuses,
                playNext = playNext,
                addToQueue = addToQueue,
                startRadio = startRadio,
                downloadSong = downloadSong,
                webdavUrl = webdavUrl,
                uploadToWebDav = ::uploadToWebDav,
                onOpenPlaylistPicker = { target ->
                    ui.songActions = null
                    viewModel.loadPlaylists()
                    ui.playlistTarget = target
                },
                context = context,
                clipboard = clipboard,
                scope = scope,
                linksLoading = ui.linksLoading,
                onOpenAuraChat = {
                    ui.songActions = null
                    ui.showAuraChat = true
                },
                onOpenKaraoke = {
                    ui.songActions = null
                    ui.showAuraKaraoke = true
                },
                onOpenNeuralDj = {
                    ui.songActions = null
                    ui.showAuraDj = true
                },
                pinnedToOriginal = pinnedToOriginal,
                qualityUpgradesInFlight = qualityUpgradesInFlight,
                onOpenLyricsOffset = {
                    ui.songActions = null
                    ui.showLyricsOffset = true
                },
            )
        }

        BitChordGlobalOverlays(
            ui = ui,
            hazeState = hazeState,
            pageBackdrop = pageBackdrop,
            playerBackdrop = playerBackdrop,
            livePlayerBackdrop = livePlayerBackdrop,
            player = player,
            playerSong = playerSong,
            reducePlayerMotion = reducePlayerMotion,
            playerSheetMotion = playerSheetMotion,
            playerDock = playerDock,
            activeDock = activeDock,
            nowPlaying = nowPlaying,
            songMenuBody = songMenuBody,
            replay = replay,
            replayLabel = replayLabel,
            account = account,
            controller = controller,
            playRadio = playRadio,
            lyrics = lyrics,
            playlists = playlists,
            playlistsLoading = playlistsLoading,
            signedIn = signedIn,
            viewModel = viewModel,
            showQueueNotice = showQueueNotice,
            queueNotice = queueNotice,
            onDismissQueueNotice = { queueNotice = null },
            context = context,
            scope = scope,
            withBrowseSongs = withBrowseSongs,
            playSongsNext = playSongsNext,
            addSongsToQueue = addSongsToQueue,
            play = play,
            startDownload = startDownload,
            googleAccounts = googleAccounts,
            activeAccountId = activeAccountId,
            activeProfileId = activeProfileId,
            updateNotice = updateNotice,
            songSort = songSort,
            detailBrowseId = detail?.browseId,
            listenBrainzToken = listenBrainzToken,
            dailyHighlights = dailyHighlights,
            togglePlayPause = { togglePlayPause() },
            playFrom = { songs, index, source -> playFrom(songs, index, source) },
            addToQueue = { song -> addToQueue(song) },
            voiceBridge = voiceBridge,
            voiceConfirmationBanner = voiceConfirmationBanner,
        )





    }

}

private fun dispatchBitChordVoiceDestination(
    destination: VoiceCommand.VoiceDestination,
    context: Context,
    viewModel: MainViewModel,
    hasAccount: Boolean,
    hasPlayingSong: Boolean,
    nowPlayingOpen: Boolean,
    dismissPlayer: () -> Unit,
    requestStoragePermission: () -> Unit,
    onClearOverlays: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onShowDownloadManager: () -> Unit,
    onShowHistory: () -> Unit,
    onShowReplay: () -> Unit,
    onShowSettings: () -> Unit,
    onShowNowPlaying: () -> Unit,
    onOpenPlayerPanel: (PlayerPanelRequestKind) -> Unit,
    onShowAuraDj: () -> Unit,
    onShowSleepTimer: () -> Unit,
): Pair<Boolean, String> {
    fun openTab(tab: Int, msgRes: Int): Pair<Boolean, String> {
        dismissPlayer()
        onClearOverlays()
        onSelectTab(tab)
        return true to context.getString(msgRes)
    }

    fun openPanel(kind: PlayerPanelRequestKind, msgRes: Int): Pair<Boolean, String> {
        val label = context.getString(msgRes)
        return if (hasPlayingSong) {
            onOpenPlayerPanel(kind)
            true to label
        } else {
            false to context.getString(R.string.voice_nav_nothing_playing)
        }
    }

    return when (destination) {
        VoiceCommand.VoiceDestination.HOME -> openTab(TAB_HOME, R.string.voice_nav_home)
        VoiceCommand.VoiceDestination.EXPLORE -> openTab(TAB_EXPLORE, R.string.voice_nav_explore)
        VoiceCommand.VoiceDestination.LIBRARY -> openTab(TAB_LIBRARY, R.string.voice_nav_library)
        VoiceCommand.VoiceDestination.SEARCH -> openTab(TAB_SEARCH, R.string.voice_nav_search)
        VoiceCommand.VoiceDestination.DOWNLOADS -> {
            dismissPlayer()
            onClearOverlays()
            onSelectTab(TAB_LIBRARY)
            requestStoragePermission()
            viewModel.openDetail(
                browseId = "local:downloads",
                title = context.getString(R.string.downloads),
                subtitle = context.getString(R.string.downloaded_songs),
            )
            true to context.getString(R.string.voice_nav_downloads)
        }
        VoiceCommand.VoiceDestination.DOWNLOAD_MANAGER -> {
            dismissPlayer()
            onClearOverlays()
            onShowDownloadManager()
            true to context.getString(R.string.voice_nav_download_manager)
        }
        VoiceCommand.VoiceDestination.LIKED_SONGS -> {
            dismissPlayer()
            onClearOverlays()
            onSelectTab(TAB_LIBRARY)
            val likedBrowseId = if (hasAccount) "FEmusic_liked_videos" else "local:favorites"
            viewModel.openDetail(
                browseId = likedBrowseId,
                title = context.getString(R.string.auto_liked),
                subtitle = if (hasAccount) "" else context.getString(R.string.favorites_on_device),
            )
            true to context.getString(R.string.voice_nav_liked)
        }
        VoiceCommand.VoiceDestination.LOCAL_MUSIC -> {
            dismissPlayer()
            onClearOverlays()
            onSelectTab(TAB_LIBRARY)
            requestStoragePermission()
            viewModel.openDetail(
                browseId = "local:all",
                title = context.getString(R.string.local_music),
                subtitle = context.getString(R.string.audio_files_on_device),
            )
            true to context.getString(R.string.voice_nav_local)
        }
        VoiceCommand.VoiceDestination.HISTORY -> {
            dismissPlayer()
            onClearOverlays()
            onShowHistory()
            true to context.getString(R.string.voice_nav_history)
        }
        VoiceCommand.VoiceDestination.REPLAY -> {
            dismissPlayer()
            onClearOverlays()
            onShowReplay()
            true to context.getString(R.string.voice_nav_replay)
        }
        VoiceCommand.VoiceDestination.SETTINGS -> {
            dismissPlayer()
            onClearOverlays()
            onShowSettings()
            true to context.getString(R.string.voice_nav_settings)
        }
        VoiceCommand.VoiceDestination.PLAYER -> {
            if (hasPlayingSong) {
                onShowNowPlaying()
                true to context.getString(R.string.voice_nav_player)
            } else {
                false to context.getString(R.string.voice_nav_nothing_playing)
            }
        }
        VoiceCommand.VoiceDestination.LYRICS -> openPanel(PlayerPanelRequestKind.LYRICS, R.string.voice_nav_lyrics)
        VoiceCommand.VoiceDestination.QUEUE -> openPanel(PlayerPanelRequestKind.QUEUE, R.string.voice_nav_queue)
        VoiceCommand.VoiceDestination.DJ_MODE -> {
            if (hasPlayingSong) {
                openPanel(PlayerPanelRequestKind.DJ_MODE, R.string.voice_nav_dj)
            } else {
                dismissPlayer()
                onClearOverlays()
                onShowAuraDj()
                true to context.getString(R.string.voice_nav_dj)
            }
        }
        VoiceCommand.VoiceDestination.SLEEP_TIMER -> {
            if (hasPlayingSong && nowPlayingOpen) {
                openPanel(PlayerPanelRequestKind.SLEEP_TIMER, R.string.voice_nav_timer)
            } else {
                onShowSleepTimer()
                true to context.getString(R.string.voice_nav_timer)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.BitChordBottomBars(
    glassActive: Boolean,
    onFloatingBarsHeightChange: (Int) -> Unit,
    floatingClipboardBanner: @Composable () -> Unit,
    queueNotice: QueueActionNotice?,
    tabs: List<BottomTab>,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    navBarScroll: com.music.bitchord.ui.components.floatingtabbar.FloatingTabBarScrollConnection,
    song: Song?,
    isPlaying: Boolean,
    playPauseBusy: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpand: () -> Unit,
    controlsLocked: Boolean,
    onBlockedControl: () -> Unit,
    activeDock: PlayerDock?,
    pull: MiniPlayerPull?,
    showPartyPill: Boolean,
    onOpenParty: () -> Unit,
    hazeState: HazeState,
) {
    if (glassActive) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = FLOATING_BAR_MAX_WIDTH)
                .fillMaxWidth()
                .onSizeChanged { onFloatingBarsHeightChange(it.height) },
        ) {
            floatingClipboardBanner()
            GlassNavBar(
                tabs = tabs,
                selectedIndex = selectedTab,
                onTabSelected = onTabSelected,
                scrollConnection = navBarScroll,
                song = song,
                isPlaying = isPlaying,
                isLoading = playPauseBusy,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
                onExpand = onExpand,
                controlsLocked = controlsLocked,
                onBlockedControl = onBlockedControl,
                dock = activeDock,
                pull = pull,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    } else {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = FLOATING_BAR_MAX_WIDTH)
                .fillMaxWidth()
                .onSizeChanged { onFloatingBarsHeightChange(it.height) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            floatingClipboardBanner()
            FloatingPartyPill(
                visible = showPartyPill,
                onClick = onOpenParty,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            song?.let { activeSong ->
                MiniPlayer(
                    song = activeSong,
                    isPlaying = isPlaying,
                    isLoading = playPauseBusy,
                    hazeState = hazeState,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onExpand = onExpand,
                    controlsLocked = controlsLocked,
                    onBlockedControl = onBlockedControl,
                    dock = activeDock,
                    pull = pull,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
            }
            FloatingBottomBar(
                tabs = tabs,
                selectedIndex = selectedTab,
                hazeState = hazeState,
                onTabSelected = onTabSelected,
            )
        }
    }
}

@Composable
private fun HandleIncomingMusicLink(
    linkRequest: LinkRequest?,
    controller: androidx.media3.session.MediaController?,
    context: Context,
    sharedLinkLabel: String,
    searchLabel: String,
    viewModel: MainViewModel,
    playRadio: (Song, QueueSource) -> Unit,
    playRadioAt: (Song, QueueSource, Long) -> Unit,
    onOpenSearchTab: () -> Unit,
    dismissPlayer: () -> Unit,
    assistantVoiceHandler: ((String) -> Unit)?,
) {
    LaunchedEffect(linkRequest, controller) {
        val request = linkRequest ?: return@LaunchedEffect
        val session = controller ?: return@LaunchedEffect
        when (request) {
            is LinkRequest.Track -> {
                val parsed = ParsedYouTubeLink(
                    kind = when {
                        request.isLive -> YouTubeLinkKind.LIVE
                        request.isShort -> YouTubeLinkKind.SHORTS
                        else -> YouTubeLinkKind.TRACK
                    },
                    rawUrl = "https://www.youtube.com/watch?v=${request.videoId}",
                    canonicalUrl = "https://www.youtube.com/watch?v=${request.videoId}",
                    videoId = request.videoId,
                    playlistBrowseId = request.playlistBrowseId,
                    startSeconds = (request.startPositionMs / 1000L).coerceAtLeast(0L),
                )
                YouTubeLinkResolver.resolve(parsed).fold(
                    onSuccess = { resolved ->
                        if (resolved is ResolvedYouTubeLink.Track) {
                            val studio = if (resolved.startPositionMs == 0L) {
                                YouTubeLinkResolver.findStudioMatch(resolved)
                            } else null
                            val targetSong = studio ?: resolved.videoSong
                            val startMs = if (studio != null) 0L else resolved.startPositionMs
                            playRadioAt(
                                targetSong,
                                QueueSource(sharedLinkLabel, PlaybackSourceType.SHARED_LINK, targetSong.videoId),
                                startMs,
                            )
                        }
                    },
                    onFailure = { failure ->
                        Toast.makeText(
                            context,
                            failure.message?.takeIf { it.isNotBlank() }
                                ?: context.getString(R.string.couldnt_open_link),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
            }

            is LinkRequest.Page -> {
                dismissPlayer()
                viewModel.openDetail(request.browseId, title = "", sharedBy = request.creatorName)
            }

            is LinkRequest.SharedPlaylist -> {
                dismissPlayer()
                viewModel.openSharedPlaylist(request.payload)
            }

            is LinkRequest.Search -> {
                val parsedCommand = if (request.play) {
                    AuraVoiceCommandParser.parse(request.query, defaultToSearch = false)
                } else null
                if (request.play && parsedCommand != null && assistantVoiceHandler != null) {
                    assistantVoiceHandler(request.query)
                } else {
                    val songs = if (!request.play) null else {
                        YtMusicRepository.search(request.query, SearchFilter.SONGS).getOrNull()
                            ?.filterIsInstance<SearchResult.Track>()
                    }
                    val top = songs?.firstOrNull()?.song
                    if (top != null) {
                        playRadio(top, QueueSource(searchLabel, PlaybackSourceType.SEARCH))
                    } else {
                        dismissPlayer()
                        onOpenSearchTab()
                        viewModel.searchFor(request.query)
                    }
                }
            }

            LinkRequest.Resume -> if (session.mediaItemCount > 0) session.play()
        }
        MusicLink.handled()
    }
}

@Composable
private fun HandleIncomingAppShortcut(
    shortcutTarget: AuraShortcutTarget?,
    controller: MediaController?,
    viewModel: MainViewModel,
    onOpenPlayer: () -> Unit,
    onOpenReplay: () -> Unit,
    dismissPlayer: () -> Unit,
) {
    LaunchedEffect(shortcutTarget, controller) {
        val target = shortcutTarget ?: return@LaunchedEffect
        when (target) {
            AuraShortcutTarget.ResumeLast -> {
                val session = controller ?: return@LaunchedEffect
                if (session.mediaItemCount > 0) {
                    session.play()
                    onOpenPlayer()
                }
            }
            AuraShortcutTarget.LikedSongs -> {
                dismissPlayer()
                viewModel.openDetail("LM", "Liked Music", "", null, BrowseType.PLAYLIST)
            }
            AuraShortcutTarget.Replay -> {
                dismissPlayer()
                onOpenReplay()
            }
            is AuraShortcutTarget.OpenPlaylist -> {
                dismissPlayer()
                viewModel.openDetail(target.browseId, target.title, "", null, BrowseType.PLAYLIST)
            }
        }
        AuraAppShortcuts.handled()
    }
}

@Composable
private fun BitChordSearchTabContent(
    query: String,
    filter: SearchFilter,
    currentSong: Song?,
    isPlaying: Boolean,
    results: UiState<List<SearchResult>>?,
    loadingMore: Boolean,
    listState: LazyListState,
    scrollResetTrigger: Int,
    focusRequested: Boolean,
    onFocusHandled: () -> Unit,
    searchLabel: String,
    playRadio: (Song, QueueSource) -> Unit,
    openSongMenu: (Song) -> Unit,
    onSongSwipe: (Song) -> Unit,
    onSetPlaylistTarget: (Song) -> Unit,
    openBrowseMenu: (BrowseTarget) -> Unit,
    downloadIdFor: (String?) -> String?,
    searchHistory: List<SearchHistoryEntity>,
    searchSuggestions: List<String>,
    viewModel: MainViewModel,
    searchSource: SearchSource,
    onSearchSourceChange: (SearchSource) -> Unit,
    libraryResults: UiState<List<Song>>?,
    playFrom: (List<Song>, Int, QueueSource) -> Unit,
    context: Context,
    listPadding: PaddingValues,
    directLinkBridge: DirectLinkUiBridge,
    onVoiceSearchClick: () -> Unit,
    voiceListening: Boolean,
) {
    val typeaheadResults by viewModel.typeaheadResults.collectAsStateWithLifecycle()
    val directLink by viewModel.directLink.collectAsStateWithLifecycle()
    val clipboardPrompt by viewModel.clipboardLinkPrompt.collectAsStateWithLifecycle()
    SearchScreen(
        query = query,
        onQueryChange = viewModel::onQueryChange,
        filter = filter,
        currentSong = currentSong,
        isPlaying = isPlaying,
        onFilterChange = viewModel::onFilterChange,
        results = results,
        loadingMore = loadingMore,
        onLoadMore = viewModel::loadMoreSearchResults,
        listState = listState,
        scrollResetTrigger = scrollResetTrigger,
        focusRequested = focusRequested,
        onFocusHandled = onFocusHandled,
        onSongClick = { songs, index ->
            songs.getOrNull(index)?.let { song ->
                viewModel.recordEntity(
                    SearchHistoryEntity(
                        id = song.videoId,
                        title = song.title,
                        subtitle = song.artist.ifEmpty { "" },
                        artworkUrl = song.thumbnailUrl,
                        entityType = EntityType.TRACK,
                    ),
                )
                playRadio(song, QueueSource(searchLabel, PlaybackSourceType.SEARCH))
            }
        },
        onSongLongPress = openSongMenu,
        onSongSwipe = onSongSwipe,
        onTopResultPlay = { song ->
            viewModel.recordEntity(
                SearchHistoryEntity(
                    id = song.videoId,
                    title = song.title,
                    subtitle = song.artist.ifEmpty { "" },
                    artworkUrl = song.thumbnailUrl,
                    entityType = EntityType.TRACK,
                ),
            )
            playRadio(song, QueueSource(searchLabel, PlaybackSourceType.SEARCH))
        },
        onTopResultPlaylist = { song ->
            viewModel.recordEntity(
                SearchHistoryEntity(
                    id = song.videoId,
                    title = song.title,
                    subtitle = song.artist.ifEmpty { "" },
                    artworkUrl = song.thumbnailUrl,
                    entityType = EntityType.TRACK,
                ),
            )
            viewModel.loadPlaylists()
            onSetPlaylistTarget(song)
        },
        onBrowseClick = { item ->
            viewModel.recordEntity(
                SearchHistoryEntity(
                    id = item.browseId ?: "",
                    title = item.title,
                    subtitle = item.subtitle.ifBlank { "" },
                    artworkUrl = item.thumbnailUrl,
                    entityType = when (item.type) {
                        BrowseType.ALBUM -> EntityType.ALBUM
                        BrowseType.ARTIST -> EntityType.ARTIST
                        BrowseType.PLAYLIST -> EntityType.PLAYLIST
                        else -> EntityType.TRACK
                    },
                ),
            )
            viewModel.openDetail(
                browseId = item.browseId,
                title = item.title,
                subtitle = item.subtitle,
                thumbnailUrl = item.thumbnailUrl,
                type = item.type,
            )
        },
        onBrowseLongPress = { item ->
            if (item.type != BrowseType.ARTIST) {
                openBrowseMenu(
                    BrowseTarget(
                        browseId = item.browseId,
                        title = item.title,
                        subtitle = item.subtitle,
                        thumbnailUrl = item.thumbnailUrl,
                        type = item.type,
                        downloadId = downloadIdFor(item.browseId),
                    ),
                )
            }
        },
        history = searchHistory,
        suggestions = searchSuggestions,
        typeaheadResults = typeaheadResults,
        onSubmit = viewModel::submitSearch,
        onSuggestionClick = viewModel::searchFor,
        onHistoryClick = { entity ->
            when (entity.entityType) {
                EntityType.TRACK -> {
                    playRadio(
                        Song(
                            videoId = entity.id,
                            title = entity.title,
                            artist = entity.subtitle,
                            thumbnailUrl = entity.artworkUrl,
                        ),
                        QueueSource(entity.title, PlaybackSourceType.SEARCH),
                    )
                }

                EntityType.ALBUM, EntityType.ARTIST, EntityType.PLAYLIST -> {
                    viewModel.openDetail(
                        browseId = entity.id,
                        title = entity.title,
                        subtitle = entity.subtitle,
                        thumbnailUrl = entity.artworkUrl,
                    )
                }
            }
        },
        onHistoryRemove = viewModel::removeSearch,
        onHistoryClear = viewModel::clearSearchHistory,
        onTypeaheadLongPress = openSongMenu,
        contentPadding = listPadding,
        topPadding = topBarContentPadding(),
        showField = false,
        sourceSwitcher = {
            SegmentedControl(
                options = listOf(
                    stringResource(R.string.search_source_youtube),
                    stringResource(R.string.library),
                ),
                selectedIndex = searchSource.ordinal,
                onSelect = { index -> onSearchSourceChange(SearchSource.entries[index]) },
            )
        },
        searchingLibrary = searchSource == SearchSource.LIBRARY,
        libraryResults = libraryResults,
        onLibrarySongClick = { songs, index ->
            playFrom(
                songs,
                index,
                QueueSource(
                    context.getString(R.string.local_music),
                    PlaybackSourceType.BROWSE,
                    "local:all",
                ),
            )
        },
        directLink = directLink,
        onDirectLinkSelectMode = viewModel::selectDirectLinkStudioMatch,
        onDirectLinkPlay = directLinkBridge.onPlayTrack,
        onDirectLinkPlayNext = directLinkBridge.onPlayNext,
        onDirectLinkAddToQueue = directLinkBridge.onAddToQueue,
        onDirectLinkDownload = directLinkBridge.onDownloadTrack,
        onDirectLinkOpenBrowse = directLinkBridge.onOpenBrowse,
        onDirectLinkPlayCollection = directLinkBridge.onPlayCollection,
        onDirectLinkOpenExternal = directLinkBridge.onOpenExternal,
        onDirectLinkRetry = viewModel::retryDirectLink,
        clipboardPrompt = clipboardPrompt,
        onClipboardPromptOpen = viewModel::openClipboardLink,
        onClipboardPromptDismiss = viewModel::dismissClipboardPrompt,
        voiceClarityEnabled = directLinkBridge.voiceClarityEnabled,
        onToggleVoiceClarity = directLinkBridge.onToggleVoiceClarity,
        onDirectLinkDownloadAll = directLinkBridge.onDownloadAll,
        onSearchPasteClick = directLinkBridge.onPasteFromClipboard,
        onVoiceSearchClick = onVoiceSearchClick,
        voiceListening = voiceListening,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BitChordLibraryTabContent(
    signedIn: Boolean,
    libraryState: UiState<com.music.bitchord.data.model.LibraryPage>,
    libraryListState: LazyListState,
    onLibraryItemClick: (ShelfItem) -> Unit,
    onBrowseLongPress: (ShelfItem) -> Unit,
    onNewPlaylist: () -> Unit,
    onImportSpotifyPlaylist: () -> Unit,
    onShowAll: (HomeShelf) -> Unit,
    replayCards: List<com.music.bitchord.ui.replay.ReplayHeroCard>,
    replay: com.music.bitchord.ui.replay.ReplayState,
    accountHolderName: String,
    dailyHighlights: com.music.bitchord.data.stats.DailyHighlightsSummary?,
    setReplayPeriod: (com.music.bitchord.data.stats.ReplayPeriod) -> Unit,
    sharingLibraryMilestone: Boolean,
    onShareMilestones: () -> Unit,
    onPlayHighlightSong: (Song) -> Unit,
    onPlayTodayMix: () -> Unit,
    onOpenArtist: (String?, String) -> Unit,
    onOpenMilestones: (String?) -> Unit,
    onOpenReplay: (ReplayStoryPage) -> Unit,
    onSignIn: () -> Unit,
    onRetry: () -> Unit,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    pullState: androidx.compose.material3.pulltorefresh.PullToRefreshState,
    contentPadding: PaddingValues,
    deviceExtraItems: List<ShelfItem>,
    downloadedReleases: List<com.music.bitchord.download.SavedCollection>,
) {
    LibraryScreen(
        signedIn = signedIn,
        state = libraryState,
        listState = libraryListState,
        onShelfItemClick = onLibraryItemClick,
        onShelfItemLongPress = onBrowseLongPress,
        onNewPlaylist = onNewPlaylist,
        onImportSpotifyPlaylist = onImportSpotifyPlaylist,
        onShowAll = onShowAll,
        replay = {
            LibraryReplayEntry(
                cards = replayCards,
                loading = replay.loading,
                holder = accountHolderName,
                memberSince = replay.memberSince,
                dailyHighlights = dailyHighlights,
                summary = replay.summary,
                selectedPeriod = replay.period,
                onPeriodChange = setReplayPeriod,
                sharingMilestones = sharingLibraryMilestone,
                onShareMilestones = onShareMilestones,
                onPlaySong = onPlayHighlightSong,
                onPlayTodayMix = onPlayTodayMix,
                onOpenArtist = onOpenArtist,
                onOpenMilestones = onOpenMilestones,
                onOpenReplay = onOpenReplay,
            )
        },
        onSignIn = onSignIn,
        onRetry = onRetry,
        refreshing = refreshing,
        onRefresh = onRefresh,
        pullState = pullState,
        contentPadding = contentPadding,
        links = libraryLinks(),
        deviceItems = libraryDeviceItems(downloadedReleases) + deviceExtraItems,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BitChordHomeTabContent(
    viewModel: MainViewModel,
    isOnline: Boolean,
    homeState: UiState<List<HomeShelf>>,
    homeListState: LazyListState,
    currentSong: Song?,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    signedIn: Boolean,
    onSignIn: () -> Unit,
    shelfSong: (ShelfItem) -> Song?,
    playRadio: (Song, QueueSource) -> Unit,
    onShelfLongPress: (ShelfItem) -> Unit,
    refreshing: Boolean,
    pullState: androidx.compose.material3.pulltorefresh.PullToRefreshState,
    contentPadding: PaddingValues,
    loadingMore: Boolean,
    recentlyPlayedLoading: Boolean,
    accountName: String?,
    isRetryingConnection: Boolean,
    onListenLocalMusic: () -> Unit,
    onBrowseDeviceMusic: () -> Unit,
    onTryAgain: () -> Unit,
    onFeatureClick: (com.music.bitchord.ui.home.AuraFeature) -> Unit,
    onMoodClick: (String) -> Unit,
) {
    LaunchedEffect(Unit) {
        viewModel.markNewReleasesSeen()
    }
    if (!isOnline && homeState !is UiState.Success || homeState is UiState.Error) {
        AuraOfflineScreen(
            onListenLocalMusic = onListenLocalMusic,
            onBrowseDeviceMusic = onBrowseDeviceMusic,
            onTryAgain = onTryAgain,
            contentPadding = contentPadding,
            isRetrying = isRetryingConnection,
        )
    } else {
        HomeScreen(
            state = homeState,
            listState = homeListState,
            currentSong = currentSong,
            isPlaying = isPlaying,
            onPlayPause = onPlayPause,
            title = stringResource(R.string.listen_now),
            signedIn = signedIn,
            onSignIn = onSignIn,
            onItemClick = { item, shelfTitle ->
                val song = shelfSong(item)
                val browseId = item.browseId
                when {
                    song != null -> playRadio(
                        song,
                        QueueSource(shelfTitle, PlaybackSourceType.HOME),
                    )
                    browseId != null -> viewModel.openDetail(
                        browseId = browseId,
                        title = item.title,
                        subtitle = item.subtitle,
                        thumbnailUrl = item.thumbnailUrl,
                    )
                }
            },
            onItemLongPress = onShelfLongPress,
            onRetry = viewModel::loadHome,
            refreshing = refreshing,
            onRefresh = { viewModel.refresh(MainViewModel.Feed.HOME) },
            pullState = pullState,
            contentPadding = contentPadding,
            onLoadMore = viewModel::loadMoreHome,
            loadingMore = loadingMore,
            recentlyPlayedLoading = recentlyPlayedLoading,
            accountName = accountName,
            onFeatureClick = onFeatureClick,
            onMoodClick = onMoodClick,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BitChordExploreTabContent(
    viewModel: MainViewModel,
    selectedMoodGenre: com.music.bitchord.data.model.MoodGenre?,
    moodGenreShelves: UiState<List<HomeShelf>>,
    moodGenreListState: LazyListState,
    isOnline: Boolean,
    exploreState: UiState<List<com.music.bitchord.data.model.MoodGenreSection>>,
    exploreListState: LazyListState,
    refreshing: Boolean,
    pullState: androidx.compose.material3.pulltorefresh.PullToRefreshState,
    contentPadding: PaddingValues,
    isRetryingConnection: Boolean,
    onListenLocalMusic: () -> Unit,
    onBrowseDeviceMusic: () -> Unit,
    onTryAgain: () -> Unit,
    playRadio: (Song, QueueSource) -> Unit,
) {
    selectedMoodGenre?.let { category ->
        MoodGenrePlaylistsScreen(
            title = category.title,
            state = moodGenreShelves,
            listState = moodGenreListState,
            onItemClick = { item ->
                item.videoId?.let { videoId ->
                    playRadio(
                        Song(
                            videoId = videoId,
                            title = item.title,
                            artist = InnertubeParser.artistFromSubtitle(item.subtitle),
                            thumbnailUrl = item.thumbnailUrl,
                        ),
                        QueueSource(
                            category.title,
                            PlaybackSourceType.EXPLORE,
                            category.browseId,
                        ),
                    )
                } ?: item.browseId?.let { browseId ->
                    viewModel.openDetail(
                        browseId = browseId,
                        title = item.title,
                        subtitle = item.subtitle,
                        thumbnailUrl = item.thumbnailUrl,
                    )
                }
            },
            onRetry = { viewModel.openMoodGenre(category) },
            contentPadding = contentPadding,
        )
    } ?: run {
        if (!isOnline && exploreState !is UiState.Success || exploreState is UiState.Error) {
            AuraOfflineScreen(
                onListenLocalMusic = onListenLocalMusic,
                onBrowseDeviceMusic = onBrowseDeviceMusic,
                onTryAgain = onTryAgain,
                contentPadding = contentPadding,
                isRetrying = isRetryingConnection,
            )
        } else {
            ExploreScreen(
                state = exploreState,
                listState = exploreListState,
                onCategoryClick = viewModel::openMoodGenre,
                onRetry = viewModel::loadExplore,
                refreshing = refreshing,
                onRefresh = { viewModel.refresh(MainViewModel.Feed.EXPLORE) },
                pullState = pullState,
                contentPadding = contentPadding,
            )
        }
    }
}

@Composable
private fun BitChordDeviceFolderContent(
    page: com.music.bitchord.data.model.DetailPage,
    savedCollections: Map<String, com.music.bitchord.download.SavedCollection>,
    currentSong: Song?,
    isPlaying: Boolean,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    webdavUrl: String,
    onUploadToWebDav: (List<Song>) -> Unit,
    playFrom: (List<Song>, Int, QueueSource) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongSwipe: (Song) -> Unit,
    openBrowseMenu: (com.music.bitchord.ui.components.BrowseTarget) -> Unit,
    contentPadding: PaddingValues,
) {
    val localState = page.songs
    val localSongs = (localState as? com.music.bitchord.data.model.UiState.Success)
        ?.data.orEmpty()
    val downloadCollections = remember(localSongs, savedCollections) {
        if (page.browseId == "local:downloads") {
            Downloads.collectionsAmong(localSongs)
        } else {
            emptyList()
        }
    }
    LocalMusicScreen(
        songs = localSongs,
        collections = downloadCollections,
        isDownloads = page.browseId == "local:downloads",
        currentSong = currentSong,
        isPlaying = isPlaying,
        onDeleteDownloads = { selected ->
            scope.launch {
                selected.forEach { song -> Downloads.delete(context, song.videoId) }
            }
        },
        onUploadToWebDav =
            if (com.music.bitchord.data.webdav.WebDavConfig.isConfigured(webdavUrl)) {
                onUploadToWebDav
            } else {
                null
            },
        onSongClick = { songs, index ->
            playFrom(
                songs,
                index,
                QueueSource(page.title, PlaybackSourceType.BROWSE, page.browseId),
            )
        },
        onSongLongPress = onSongLongPress,
        onSongSwipe = onSongSwipe,
        onShuffle = { songs ->
            if (songs.isEmpty()) return@LocalMusicScreen
            QueueShuffle.enableForNextQueue()
            playFrom(
                songs,
                songs.indices.random(),
                QueueSource(page.title, PlaybackSourceType.BROWSE, page.browseId),
            )
        },
        emptyMessage = (localState as? com.music.bitchord.data.model.UiState.Error)?.message,
        onCollectionLongPress = { label, grouped ->
            val downloadId = downloadCollections.firstOrNull {
                it.title == label && it.songs == grouped
            }?.id
            openBrowseMenu(
                com.music.bitchord.ui.components.BrowseTarget(
                    browseId = null,
                    title = label,
                    subtitle = grouped.firstOrNull()?.artist.orEmpty()
                        .takeUnless { it == label }
                        .orEmpty(),
                    thumbnailUrl = grouped.firstOrNull()?.thumbnailUrl,
                    songs = grouped,
                    downloadId = downloadId,
                ),
            )
        },
        contentPadding = contentPadding,
    )
}

@Composable
private fun BitChordDetailPageContent(
    page: com.music.bitchord.data.model.DetailPage,
    currentSong: Song?,
    isPlaying: Boolean,
    listState: LazyListState,
    activeShelf: HomeShelf?,
    onActiveShelfChange: (HomeShelf?) -> Unit,
    playFrom: (List<Song>, Int, QueueSource) -> Unit,
    onSongLongPress: (Song) -> Unit,
    onSongSwipe: (Song) -> Unit,
    viewModel: MainViewModel,
    onBrowseLongPress: (ShelfItem) -> Unit,
    downloadIdFor: (String?) -> String?,
    onOpenMore: (com.music.bitchord.ui.components.BrowseTarget) -> Unit,
    signedIn: Boolean,
    releaseLibrary: Map<String, com.music.bitchord.data.model.LibraryState>,
    songSort: com.music.bitchord.data.settings.SongSort,
    contentPadding: PaddingValues,
    playSongsNext: (List<Song>) -> Unit = {},
    addSongsToQueue: (List<Song>) -> Unit = {},
    startDownload: (List<Song>, com.music.bitchord.download.DownloadTarget?) -> Unit = { _, _ -> },
    onOpenBatchPlaylistPicker: (List<Song>) -> Unit = {},
    onShowNotice: (String) -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var savedSharedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showPlaylistAddSongs by remember(page.browseId) { mutableStateOf(false) }
    val currentSongs = (page.songs as? com.music.bitchord.data.model.UiState.Success)?.data.orEmpty()
    LaunchedEffect(page.browseId, signedIn) {
        viewModel.resolvePlaylistOwnership(page.browseId)
    }
    val ownedPlaylists by viewModel.playlistOwned.collectAsStateWithLifecycle()
    val partyState by com.music.bitchord.data.listentogether.ListenTogether.state.collectAsStateWithLifecycle()
    val isOwnedPlaylist = (page.browseId.startsWith("local:playlist:")) ||
        (signedIn && page.type == BrowseType.PLAYLIST && ownedPlaylists[page.browseId] == true)
    val withAlbum: (Song) -> Song = { song ->
        if (page.type == BrowseType.ALBUM) {
            song.copy(albumName = song.albumName ?: page.title)
        } else {
            song
        }
    }
    DetailScreen(
        page = page,
        currentSong = currentSong,
        isPlaying = isPlaying,
        listState = listState,
        activeShelf = activeShelf,
        onActiveShelfChange = onActiveShelfChange,
        onSongClick = { songs, index ->
            playFrom(
                songs,
                index,
                QueueSource(page.title, PlaybackSourceType.BROWSE, page.browseId),
            )
        },
        onSongLongPress = { onSongLongPress(withAlbum(it)) },
        onSongSwipe = onSongSwipe,
        onShuffle = { songs ->
            if (songs.isEmpty()) return@DetailScreen
            QueueShuffle.enableForNextQueue()
            playFrom(
                songs,
                songs.indices.random(),
                QueueSource(page.title, PlaybackSourceType.BROWSE, page.browseId),
            )
        },
        onSectionItemClick = { item ->
            item.browseId?.let { id ->
                viewModel.openDetail(
                    browseId = id,
                    title = item.title,
                    subtitle = item.subtitle,
                    thumbnailUrl = item.thumbnailUrl,
                    type = BrowseType.ALBUM,
                )
            }
        },
        onSectionItemLongPress = onBrowseLongPress,
        onMore = { songs ->
            onOpenMore(
                com.music.bitchord.ui.components.BrowseTarget(
                    browseId = page.browseId,
                    title = page.title,
                    subtitle = page.subtitle,
                    thumbnailUrl = page.thumbnailUrl,
                    type = page.type,
                    songs = songs.map(withAlbum),
                    fromCard = false,
                    downloadId = downloadIdFor(page.browseId),
                ),
            )
        },
        onArtistClick = { id, name ->
            viewModel.openDetail(id, name, "Artist", null, BrowseType.ARTIST)
        },
        onAddSuggested = { song -> viewModel.addSuggestedSong(page.browseId, song) },
        onToggleLibrary = if (signedIn) {
            { viewModel.toggleLibrary(page.browseId) }
        } else {
            null
        },
        onToggleSubscription = if (signedIn) {
            { viewModel.toggleSubscription(page.browseId) }
        } else {
            null
        },
        releaseLibrary = releaseLibrary,
        onLoadReleaseLibrary = viewModel::loadReleaseLibrary,
        onToggleReleaseLibrary = if (signedIn) {
            viewModel::toggleReleaseLibrary
        } else {
            null
        },
        onSaveSharedPlaylist = if (page.browseId.startsWith("shared:playlist:") && currentSongs.isNotEmpty()) {
            {
                viewModel.saveQueueAsPlaylist(page.title, currentSongs, page.sharedBy)
                savedSharedIds = savedSharedIds + page.browseId
                Toast.makeText(context, "Saved \"${page.title}\" to Library", Toast.LENGTH_SHORT).show()
            }
        } else {
            null
        },
        sharedPlaylistSaved = page.browseId in savedSharedIds,
        onAddSongsToPlaylist = if (isOwnedPlaylist) {
            { showPlaylistAddSongs = true }
        } else {
            null
        },
        onOpenBatchPlaylistPicker = { selected ->
            onOpenBatchPlaylistPicker(selected.map(withAlbum))
        },
        onQueueSelectedNext = { selected ->
            playSongsNext(selected.map(withAlbum))
            onShowNotice("Queued ${selected.size} track${if (selected.size == 1) "" else "s"} next")
        },
        onAddSelectedToQueue = { selected ->
            addSongsToQueue(selected.map(withAlbum))
            onShowNotice("Added ${selected.size} track${if (selected.size == 1) "" else "s"} to queue")
        },
        onDownloadSelected = if (!page.browseId.startsWith("local:")) {
            { selected ->
                startDownload(
                    selected.map(withAlbum),
                    com.music.bitchord.download.DownloadTarget(
                        id = page.browseId,
                        title = page.title,
                        subtitle = page.subtitle,
                        thumbnailUrl = page.thumbnailUrl,
                        playlist = page.type == BrowseType.PLAYLIST,
                    ),
                )
            }
        } else {
            null
        },
        onRemoveSelectedFromPlaylist = if (isOwnedPlaylist) {
            { selected ->
                viewModel.removeSongsFromOpenPlaylist(page.browseId, selected) { removed ->
                    onShowNotice(
                        if (removed > 0) {
                            "Removed $removed track${if (removed == 1) "" else "s"}"
                        } else {
                            context.getString(R.string.failed)
                        },
                    )
                }
            }
        } else {
            null
        },
        onAddSelectedToJamRoom = if (partyState.inParty && !partyState.controlsLocked) {
            { selected ->
                val tracks = selected.map { it.toPartyTrack(0L) }
                com.music.bitchord.data.listentogether.ListenTogether.queueAdd(tracks)
                onShowNotice("Added ${tracks.size} track${if (tracks.size == 1) "" else "s"} to Jam room")
            }
        } else {
            null
        },
        songSort = songSort,
        contentPadding = contentPadding,
    )

    if (showPlaylistAddSongs) {
        com.music.bitchord.ui.components.PlaylistAddSongsSheet(
            playlistTitle = page.title,
            existingVideoIds = currentSongs.mapTo(HashSet()) { it.videoId },
            onAddSongs = { picked ->
                viewModel.addSongsToOpenPlaylist(page.browseId, picked) { added, skipped ->
                    onShowNotice(
                        when {
                            added > 0 && skipped > 0 ->
                                "Added $added song${if (added == 1) "" else "s"} to ${page.title} · $skipped already in playlist"
                            added > 0 ->
                                "Added $added song${if (added == 1) "" else "s"} to ${page.title}"
                            else ->
                                "Already in ${page.title}"
                        },
                    )
                }
            },
            onDismiss = { showPlaylistAddSongs = false },
        )
    }
}

@Composable
private fun BitChordBrowseMenuBody(
    target: com.music.bitchord.ui.components.BrowseTarget,
    withBrowseSongs: (com.music.bitchord.ui.components.BrowseTarget, (List<Song>) -> Unit) -> Unit,
    viewModel: MainViewModel,
    signedIn: Boolean,
    playlists: List<com.music.bitchord.data.model.UserPlaylist>,
    browseRenameInSheet: Boolean,
    onDismiss: () -> Unit,
    onStartRenameInSheet: () -> Unit,
    playSongsNext: (List<Song>) -> Unit,
    addSongsToQueue: (List<Song>) -> Unit,
    play: (List<Song>, Int) -> Unit,
    startDownload: (List<Song>, com.music.bitchord.download.DownloadTarget?) -> Unit,
    onStartReorder: (com.music.bitchord.data.model.UserPlaylist) -> Unit,
    accountName: String? = null,
    onOpenCollectionShare: ((com.music.bitchord.ui.player.CollectionShareTarget) -> Unit)? = null,
    onShowNotice: (String) -> Unit = {},
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val act: ((List<Song>) -> Unit) -> () -> Unit = { action ->
        {
            onDismiss()
            withBrowseSongs(target, action)
        }
    }
    LaunchedEffect(target.browseId) {
        viewModel.resolvePlaylistOwnership(target.browseId)
    }
    val ownedPlaylists by viewModel.playlistOwned.collectAsStateWithLifecycle()
    val playlist = target.browseId
        ?.takeIf { signedIn && ownedPlaylists[it] == true }
        ?.let { id -> playlists.firstOrNull { it.browseId == id } }
    val remote = target.browseId?.startsWith("local:") == false
    val pinnedPlaylists by AppSettings.pinnedPlaylists.collectAsStateWithLifecycle()
    val autoDownloadPlaylists by AppSettings.autoDownloadPlaylists.collectAsStateWithLifecycle()
    val partyState by com.music.bitchord.data.listentogether.ListenTogether.state.collectAsStateWithLifecycle()
    val pinnableId = target.browseId?.takeIf { target.type == BrowseType.PLAYLIST }
    val browseDownloadTarget = target.browseId
        ?.takeIf { target.type != BrowseType.ARTIST }
        ?.let { id ->
            com.music.bitchord.download.DownloadTarget(
                id = id,
                title = target.title,
                subtitle = target.subtitle,
                thumbnailUrl = target.thumbnailUrl,
                playlist = target.type == BrowseType.PLAYLIST,
            )
        }
    BrowseActionsMenu(
        target = target.copy(playlist = playlist),
        onDismiss = onDismiss,
        onRenameInSheet = onStartRenameInSheet,
        startRenaming = browseRenameInSheet,
        onPlayNext = act(playSongsNext),
        onAddToQueue = act(addSongsToQueue),
        onPlay = act { songs -> play(songs, 0) }.takeIf { target.fromCard },
        onShuffle = act { songs ->
            if (songs.isNotEmpty()) {
                QueueShuffle.enableForNextQueue()
                play(songs, songs.indices.random())
            }
        }.takeIf { target.fromCard },
        onOpen = target.browseId
            ?.takeIf { target.fromCard }
            ?.let { id ->
                {
                    onDismiss()
                    viewModel.openDetail(
                        browseId = id,
                        title = target.title,
                        subtitle = target.subtitle,
                        thumbnailUrl = target.thumbnailUrl,
                        type = target.type,
                    )
                }
            },
        onDownloadAll = act { songs ->
            startDownload(songs, browseDownloadTarget)
        }.takeIf { remote },
        isAutoDownload = target.browseId != null && target.browseId in autoDownloadPlaylists,
        onToggleAutoDownload = target.browseId?.takeIf { remote && target.type == BrowseType.PLAYLIST }?.let { id ->
            {
                val enabled = AppSettings.toggleAutoDownloadPlaylist(id)
                onDismiss()
                if (enabled) {
                    onShowNotice("Auto-download ON for ${target.title}")
                    withBrowseSongs(target) { songs ->
                        startDownload(songs, browseDownloadTarget)
                    }
                } else {
                    onShowNotice("Auto-download OFF for ${target.title}")
                }
            }
        },
        onAddToJamRoom = if (partyState.inParty && !partyState.controlsLocked && target.type != BrowseType.ARTIST) {
            act { songs ->
                if (songs.isNotEmpty()) {
                    val tracks = songs.map { it.toPartyTrack(0L) }
                    com.music.bitchord.data.listentogether.ListenTogether.queueAdd(tracks)
                    onShowNotice("Added ${tracks.size} songs to Jam room")
                }
            }
        } else {
            null
        },
        onShare = target.takeIf {
            target.type == BrowseType.ALBUM || target.type == BrowseType.PLAYLIST
        }?.let { shareTarget ->
            val opener = onOpenCollectionShare
            if (opener != null) {
                act { resolvedSongs ->
                    val localCreator = shareTarget.browseId
                        ?.let(com.music.bitchord.data.spotify.LocalPlaylistStore::getPlaylist)
                        ?.creatorName
                    val creator = localCreator
                        ?: shareTarget.subtitle.takeIf { shareTarget.type == BrowseType.ALBUM && it.isNotBlank() }
                        ?: accountName?.trim()?.takeIf { it.isNotEmpty() }
                    opener(
                        com.music.bitchord.ui.player.CollectionShareTarget(
                            title = shareTarget.title,
                            creatorName = creator,
                            type = shareTarget.type,
                            browseId = shareTarget.browseId,
                            thumbnailUrl = shareTarget.thumbnailUrl,
                            songs = resolvedSongs,
                            subtitle = shareTarget.subtitle,
                        ),
                    )
                }
            } else {
                shareTarget.browseId?.takeIf { remote }?.let { id ->
                    {
                        val url = if (shareTarget.type == BrowseType.PLAYLIST) {
                            com.music.bitchord.data.link.AuraShareLink.playlistUrl(id)
                        } else {
                            com.music.bitchord.data.link.AuraShareLink.albumOrBrowseUrl(id)
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, url)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, shareTarget.title))
                        onDismiss()
                    }
                } ?: {}
            }
        },
        isPinned = pinnableId != null && pinnableId in pinnedPlaylists,
        onTogglePin = pinnableId?.let { id ->
            {
                val nowPinned = AppSettings.togglePinnedPlaylist(id)
                if (!nowPinned && id !in pinnedPlaylists) {
                    Toast.makeText(
                        context,
                        context.getString(
                            R.string.pinned_playlist_limit,
                            AppSettings.MAX_PINNED_PLAYLISTS,
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                onDismiss()
            }
        },
        onPinToHomeScreen = target.browseId
            ?.takeIf { target.type == BrowseType.PLAYLIST }
            ?.let { id ->
                {
                    AuraAppShortcuts.pinPlaylistToHomeScreen(
                        context = context,
                        browseId = id,
                        title = target.title,
                    )
                    onDismiss()
                }
            },
        onRename = playlist?.let { p ->
            { name: String ->
                onDismiss()
                viewModel.renamePlaylist(p, name)
            }
        },
        onReorder = playlist?.let { p -> { onStartReorder(p) } },
        onRemoveDuplicates = playlist?.let { p ->
            {
                onDismiss()
                onShowNotice("Scanning ${p.title} for duplicates…")
                viewModel.removePlaylistDuplicates(p) { removed ->
                    onShowNotice(
                        when {
                            removed < 0 -> context.getString(R.string.failed)
                            removed == 0 -> "No duplicate tracks in ${p.title}"
                            else -> "Removed $removed duplicate${if (removed == 1) "" else "s"} from ${p.title}"
                        },
                    )
                }
            }
        },
        onDelete = playlist?.let { p ->
            {
                onDismiss()
                viewModel.deletePlaylist(p)
            }
        },
        onDeleteDownload = target.downloadId?.let { id ->
            {
                onDismiss()
                scope.launch { Downloads.deleteCollection(context, id) }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BitChordNowPlayingModal(
    playerSong: Song,
    reducePlayerMotion: Boolean,
    playerSheetMotion: PlayerSheetMotion,
    playerDock: PlayerDock,
    activeDock: PlayerDock?,
    playerBackdrop: com.music.bitchord.ui.components.backdrop.backdrops.SnapshotBackdrop,
    livePlayerBackdrop: LayerBackdrop,
    playerLiveCanvas: Boolean,
    songActions: Song?,
    songMenuOrigin: HeldItem?,
    songMenuAnchor: androidx.compose.ui.geometry.Rect?,
    menuFromPlayer: Boolean,
    onDismissNowPlaying: () -> Unit,
    onDismissSongActions: () -> Unit,
    nowPlaying: @Composable (Song) -> Unit,
    songMenuBody: @Composable (Song) -> Unit,
) {
    val sheetDensity = LocalDensity.current
    val confirmSheetValue: (SheetValue) -> Boolean = { value ->
        if (value == SheetValue.Hidden && !reducePlayerMotion) {
            playerSheetMotion.close()
            false
        } else {
            true
        }
    }
    val nowPlayingSheetState = rememberSaveable(
        saver = SheetState.Saver(
            skipPartiallyExpanded = true,
            confirmValueChange = confirmSheetValue,
            density = sheetDensity,
            skipHiddenState = false,
        ),
    ) {
        SheetState(
            skipPartiallyExpanded = true,
            density = sheetDensity,
            initialValue = if (playerSheetMotion.holding) SheetValue.Expanded else SheetValue.Hidden,
            confirmValueChange = confirmSheetValue,
        )
    }
    DisposableEffect(nowPlayingSheetState) {
        playerSheetMotion.sheet = nowPlayingSheetState
        playerDock.sheetOffset = playerSheetMotion::position
        onDispose {
            playerDock.sheetOffset = null
            playerSheetMotion.onSheetGone()
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismissNowPlaying,
        sheetState = nowPlayingSheetState,
        scrimColor = if (reducePlayerMotion) BottomSheetDefaults.ScrimColor else Color.Transparent,
        shape = PlayerSheetShape,
        containerColor = Color.Transparent,
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        sheetMaxWidth = Dp.Unspecified,
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = reducePlayerMotion),
    ) {
        BackHandler(enabled = !reducePlayerMotion) { playerSheetMotion.close() }
        val sheetWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        DacVolumeKeys()
        DisposableEffect(sheetWindow, reducePlayerMotion) {
            if (!reducePlayerMotion) playerSheetMotion.attachWindow(sheetWindow)
            onDispose { }
        }
        Box(
            Modifier
                .offset { IntOffset(0, playerSheetMotion.contentOffsetPx()) }
                .drawBehind {
                    val open = playerDock.openFraction()
                    if (!reducePlayerMotion && open > 0f && !(open >= 1f && playerDock.attached)) {
                        val top = playerSheetMotion.position().takeUnless { it.isNaN() } ?: 0f
                        drawRect(
                            color = Color.Black.copy(alpha = PLAYER_SCRIM_ALPHA * open),
                            topLeft = Offset(0f, -top.toInt().toFloat()),
                            size = Size(size.width, size.height),
                        )
                    }
                }
                .guardSheetFromContentTouches(nowPlayingSheetState)
                .onSizeChanged {
                    playerDock.sheetTravel = it.height.toFloat()
                    playerSheetMotion.laidOut = true
                },
        ) {
            val reduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
            val playerMenuUp = songActions != null && songMenuOrigin == null && menuFromPlayer
            LaunchedEffect(playerMenuUp, reduceDynamicBlur) {
                if (!playerMenuUp || reduceDynamicBlur) {
                    delay(120L)
                    playerBackdrop.release()
                }
            }
            Box(
                when {
                    reduceDynamicBlur -> Modifier
                    playerLiveCanvas -> Modifier.layerBackdrop(livePlayerBackdrop)
                    else -> Modifier.snapshotBackdropSource(playerBackdrop)
                },
            ) {
                CompositionLocalProvider(LocalPlayerDock provides activeDock) {
                    nowPlaying(playerSong)
                }
            }
            AuraActionSheet(
                item = songActions?.takeIf { songMenuOrigin == null && menuFromPlayer },
                anchor = songMenuAnchor,
                onDismiss = onDismissSongActions,
                backdrop = if (playerLiveCanvas) livePlayerBackdrop else playerBackdrop,
            ) { song ->
                songMenuBody(song)
            }
        }
    }
}

private fun tween(durationMillis: Int) =

    androidx.compose.animation.core.tween<Float>(durationMillis)



@Composable

private fun LibrarySort.localizedLabel(): String = when (this) {

    LibrarySort.DEFAULT -> stringResource(R.string.sort_default)

    LibrarySort.TITLE_ASC -> stringResource(R.string.sort_title_ascending)

    LibrarySort.TITLE_DESC -> stringResource(R.string.sort_title_descending)

}



/**

 * The track-list sort menu, styled after the account switcher: a full-screen

 * scrim to catch the dismissal tap, and the options on a frosted panel that

 * blurs the page behind it. Composed here in the main hierarchy rather than

 * as a popup window — which is exactly what lets the haze see the content it

 * is blurring.

 */

@Composable
internal fun SongSort.localizedLabel(): String = when (this) {

    SongSort.DEFAULT -> stringResource(R.string.sort_default)

    SongSort.TITLE_ASC -> stringResource(R.string.sort_title_ascending)

    SongSort.TITLE_DESC -> stringResource(R.string.sort_title_descending)

    SongSort.DATE_ADDED_ASC -> stringResource(R.string.sort_date_added_oldest)

    SongSort.DATE_ADDED_DESC -> stringResource(R.string.sort_date_added)

}



/**

 * Whether this page id is one of the two device folders — `local:downloads` and

 * `local:all`, the tabbed Songs / Artists / Albums view.

 *

 * Asked rather than `startsWith("local:")` because that prefix now covers two

 * unlike pages: a folder, and one downloaded playlist, which is a plain track

 * listing under its own cover and wants the same chrome every other release page

 * gets. See [Downloads.PLAYLIST_PREFIX] for why they share a namespace at all.

 */

private fun String?.isDeviceFolder(): Boolean =

    this != null && startsWith("local:") && !startsWith(Downloads.PLAYLIST_PREFIX)



/**

 * Whether [videoId] is the track playing, and is known to be playing YouTube's

 * own copy — which decides whether the player menu leads with "Revert to

 * original" or with "Upgrade quality".

 *

 * See [QualityUpgrade.isKnownToBePlayingYouTubesOwn] for why "known" is doing

 * real work here: an unresolved track playing off the disk cache answers false,

 * and keeps the revert on offer.

 */

private fun playingYouTubesOwn(videoId: String, controller: MediaController?): Boolean {

    val item = controller?.currentMediaItem?.takeIf { it.mediaId == videoId } ?: return false

    return QualityUpgrade.isKnownToBePlayingYouTubesOwn(

        videoId,

        item.localConfiguration?.uri?.let(QualityUpgrade::cacheTag),

    )

}



/** `M:SS`/`H:MM:SS`, the same shape [String?.durationMillis] parses back. */

private fun formatDurationText(ms: Long): String {

    val totalSeconds = ms / 1000

    val minutes = totalSeconds / 60

    val seconds = totalSeconds % 60

    return "%d:%02d".format(Locale.ROOT, minutes, seconds)

}



/**

 * How far short of the end a seek is allowed to land.

 *

 * Seeking to the final millisecond is indistinguishable from the track running

 * out, so it starts the next song — which is not what anyone dragging to the end

 * of the bar, or tapping the last line of a lyric, is asking for. A second back

 * from the end plays the outro instead.

 */

private const val SEEK_END_GUARD_MS = 1_000L



/**

 * How far a detail page scrolls before its title moves up into the bar.

 *

 * Roughly the height of the sleeve and the credit stacked above the Play pair,

 * so the two titles hand over as the header one leaves rather than sitting on

 * screen together. The bar cross-fades over 220ms, which absorbs the difference

 * between that estimate and a particular page's real header.

 */

private val DETAIL_TITLE_DROP = 320.dp



/**

 * How fast, a second, a mini-player pull has to be moving when the finger

 * lifts to decide open or closed on its own, wherever it got to — see

 * [MiniPlayerPull]. A flick is a whole gesture; only a slow pull is judged by

 * the distance it covered.

 */

private val PLAYER_PULL_FLING_VELOCITY = 400.dp



/** M3's own scrim strength, which the player's dim stands in for. */

private const val PLAYER_SCRIM_ALPHA = 0.32f



/**

 * The player sheet's shape: square, as [RectangleShape] was, but reaching a

 * whole sheet's height above the sheet's top edge.

 *

 * The sheet's Surface clips its content to this shape, and on the way down to

 * the mini player the artwork travels ahead of the sheet carrying it — up

 * above the sheet's top edge, where a plain rectangle cut it off mid-air,

 * leaving only its lower part to arrive in the bar. Nothing else is drawn

 * outside the sheet (its background is transparent and it casts no shadow),

 * so at rest this is the rectangle it replaces.

 */

private object PlayerSheetShape : Shape {

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =

        Outline.Rectangle(Rect(0f, -size.height, size.width, size.height))

}



private const val TAB_HOME = 0

private const val TAB_EXPLORE = 1

private const val TAB_LIBRARY = 2

private const val TAB_SEARCH = 3



/**

 * What a tab's key is prefixed with in the content switcher above.

 *

 * The index is read back off it there rather than off `selectedTab`, so the

 * prefix has to be the one thing both the writing and the reading agree on.

 */

private const val TAB_KEY = "tab:"

@Composable
private fun WebSessionOverlay(
    mode: WebSessionMode,
    initialCookie: String?,
    onClose: () -> Unit,
    onCaptured: (com.music.bitchord.auth.CapturedSession, (Boolean) -> Unit) -> Unit,
    onSuccess: () -> Unit,
) {
    BackHandler { onClose() }

    var captureRequest by remember(mode) { mutableIntStateOf(0) }
    var captureFailed by remember(mode) { mutableStateOf(false) }
    var pageReady by remember(mode) { mutableStateOf(false) }
    var confirmingProfile by remember(mode) { mutableStateOf(false) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = when (mode) {
                            WebSessionMode.SIGN_IN -> stringResource(R.string.sign_in_youtube_music)
                            WebSessionMode.SWITCH_CHANNEL -> stringResource(R.string.choose_profile)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (pageReady) {
                        Text(
                            text = if (captureFailed) {
                                stringResource(R.string.profile_unavailable)
                            } else {
                                stringResource(R.string.switch_profile_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
                if (pageReady) {
                    TextButton(
                        onClick = {
                            captureFailed = false
                            confirmingProfile = true
                            captureRequest++
                        },
                        enabled = !confirmingProfile,
                    ) {
                        Text(
                            if (confirmingProfile) stringResource(R.string.checking)
                            else stringResource(R.string.use_this_profile),
                        )
                    }
                }
            }
            YtMusicLoginScreen(
                mode = mode,
                initialCookie = initialCookie,
                captureRequest = captureRequest,
                onPageReady = { pageReady = it },
                onCaptureUnavailable = {
                    confirmingProfile = false
                    captureFailed = true
                },
                onCaptured = { session ->
                    onCaptured(session) { accepted ->
                        confirmingProfile = false
                        if (accepted) {
                            onSuccess()
                        } else {
                            captureFailed = true
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun BitChordNowPlayingContent(
    song: Song,
    optimisticVersionSong: Song?,
    convertedAudioId: String?,
    convertedVideoId: String?,
    keepVideoId: String?,
    activeRadioSeed: Pair<String, String>?,
    partyState: com.music.bitchord.data.listentogether.ListenTogether.State,
    accountName: String?,
    windowWidth: Dp,
    windowHeight: Dp,
    player: com.music.bitchord.playback.PlayerState,
    playPauseBusy: Boolean,
    switchingAudioVersion: Boolean,
    togglePlayPause: () -> Unit,
    controller: MediaController?,
    showHostOnlyNotice: () -> Unit,
    shuffleEnabled: Boolean,
    shuffleMode: com.music.bitchord.data.model.ShuffleMode,
    autoplayEnabled: Boolean,
    signedIn: Boolean,
    likeStatuses: Map<String, LikeStatus>,
    viewModel: MainViewModel,
    downloadSong: (Song) -> Unit,
    onOpenMenu: () -> Unit,
    dismissPlayer: () -> Unit,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    queueLabel: String,
    onOpenPlaybackSource: (PlaybackSourceType, String, String?) -> Unit,
    lyrics: List<com.music.bitchord.data.lyrics.LyricLine>?,
    lyricsSource: com.music.bitchord.data.lyrics.LyricsSource?,
    lyricsProviderStates: Map<com.music.bitchord.data.lyrics.LyricsSource, com.music.bitchord.ui.LyricsProviderState>,
    lyricsChecked: Boolean,
    showLyricsOffset: Boolean,
    onDismissLyricsOffset: () -> Unit,
    onListenTogether: () -> Unit,
    addToQueue: (Song) -> Unit,
    onVoiceCommand: () -> Unit,
    voiceListening: Boolean,
    onShareSong: (Song, Long) -> Unit,
    onSaveQueueAsPlaylist: ((String, List<Song>, Boolean) -> Unit)? = null,
    panelRequest: com.music.bitchord.ui.player.PlayerPanelRequest?,
) {
    val effectiveSong = optimisticVersionSong?.takeIf {
        it.videoId == convertedAudioId || it.videoId == convertedVideoId || it.videoId == keepVideoId ||
            it.videoId == YtMusicRepository.cachedAudioVersion(song.videoId)?.videoId ||
            it.videoId == YtMusicRepository.cachedVideoVersion(song.videoId)?.videoId
    } ?: song
    val displayedSong = activeRadioSeed
        ?.takeIf { (videoId, _) -> effectiveSong.radioName == null && videoId == effectiveSong.videoId }
        ?.let { (videoId, name) ->
            effectiveSong.copy(
                radioName = name,
                playbackSource = name,
                playbackSourceType = PlaybackSourceType.SHARED_LINK,
                playbackSourceId = videoId,
            )
        }
        ?: effectiveSong
    val playedBy = partyState
        .takeIf { it.inParty && it.playback.track?.videoId == displayedSong.videoId }
        ?.playback
        ?.let { playback ->
            playback.startedByName?.takeIf(String::isNotBlank)
                ?: partyState.members.firstOrNull {
                    it.memberId == playback.startedBy
                }?.displayName?.takeIf(String::isNotBlank)
        }
    NowPlayingScreen(
        song = displayedSong,
        playedBy = playedBy,
        accountName = accountName,
        windowWidth = windowWidth,
        windowHeight = windowHeight,
        isPlaying = player.isPlaying,
        isLoading = playPauseBusy,
        position = player.position,
        durationMs = player.durationMs,
        audioVersionSwitching = switchingAudioVersion,
        qualityUpgraded = player.isQualityUpgraded,
        onPlayPause = { togglePlayPause() },
        onNext = { controller?.seekToNextMediaItem() },
        onPrevious = { controller?.seekToPrevious() },
        onBlockedControl = showHostOnlyNotice,
        onSeekFraction = { fraction ->
            controller?.let { c ->
                val duration = c.duration
                if (duration > 0) {
                    c.seekTo(
                        (fraction * duration).toLong()
                            .coerceIn(0L, (duration - SEEK_END_GUARD_MS).coerceAtLeast(0L)),
                    )
                }
            }
        },
        onSeek = { target ->
            controller?.let { c ->
                val duration = c.duration
                c.seekTo(
                    if (duration > 0) {
                        target.coerceIn(0L, (duration - SEEK_END_GUARD_MS).coerceAtLeast(0L))
                    } else {
                        target.coerceAtLeast(0L)
                    },
                )
            }
        },
        queue = player.queue,
        queueIndex = player.queueIndex,
        hasPrevious = player.hasPrevious,
        hasNext = player.hasNext,
        repeatMode = player.repeatMode,
        shuffleEnabled = shuffleEnabled,
        shuffleMode = shuffleMode,
        autoplayEnabled = autoplayEnabled,
        signedIn = signedIn,
        likeStatus = likeStatuses[displayedSong.videoId] ?: likeStatuses[song.videoId] ?: LikeStatus.INDIFFERENT,
        onToggleLike = { viewModel.toggleLike(displayedSong.videoId, displayedSong) },
        onToggleShuffle = { controller?.toggleShuffle() },
        onCycleRepeat = {
            controller?.let { c ->
                val next = when (c.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
                AppSettings.setRepeatMode(next)
                c.repeatMode = next
            }
        },
        onToggleAutoplay = { controller?.toggleAutoplay() },
        onJumpTo = { index ->
            controller?.let { c ->
                QueueCoordinator.jumpToQueueItem(c, index, player.queue)
            }
        },
        onRemoveFromQueue = { controller?.removeMediaItem(it) },
        onMoveInQueue = { from, to -> controller?.moveMediaItem(from, to) },
        onQueueDragActiveChange = { active -> controller?.setQueueDragActive(active) },
        onDownload = { downloadSong(displayedSong) },
        onRemoveDownload = { scope.launch { Downloads.delete(context, displayedSong.videoId) } },
        onOpenMenu = onOpenMenu,
        onOpenAlbum = { id ->
            dismissPlayer()
            viewModel.openDetail(
                id,
                song.albumName ?: song.title,
                song.artist,
                song.thumbnailUrl,
                BrowseType.ALBUM,
            )
        },
        onOpenArtist = { id, name ->
            dismissPlayer()
            if (id != null) {
                viewModel.openDetail(
                    id,
                    name,
                    context.getString(R.string.artist),
                    null,
                    BrowseType.ARTIST,
                )
            } else {
                scope.launch {
                    val found = YtMusicRepository.findArtistPageId(name).getOrNull()
                    if (found != null) {
                        viewModel.openDetail(
                            found,
                            name,
                            context.getString(R.string.artist),
                            null,
                            BrowseType.ARTIST,
                        )
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.couldnt_find, name),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
        },
        onOpenPlaybackSource = {
            val sourceType = displayedSong.playbackSourceType ?: PlaybackSourceType.QUEUE
            val sourceTitle = displayedSong.playbackSource
                ?: displayedSong.albumName
                ?: queueLabel
            onOpenPlaybackSource(sourceType, sourceTitle, displayedSong.playbackSourceId)
        },
        lyrics = lyrics,
        lyricsSource = lyricsSource,
        lyricsProviderStates = lyricsProviderStates,
        onSelectLyricsProvider = viewModel::selectLyricsProvider,
        lyricsUnavailable = lyricsChecked && lyrics.isNullOrEmpty(),
        lyricsOffsetOpen = showLyricsOffset,
        onDismissLyricsOffset = onDismissLyricsOffset,
        onListenTogether = onListenTogether,
        onClearQueue = {
            controller?.let { c ->
                QueueCoordinator.clearUserQueue(c)
            }
        },
        onAddToQueue = addToQueue,
        onVoiceCommand = onVoiceCommand,
        voiceListening = voiceListening,
        onShareSong = onShareSong,
        onSaveQueueAsPlaylist = onSaveQueueAsPlaylist,
        panelRequest = panelRequest,
    )
}

@Composable
private fun BitChordBackHandlers(
    ui: BitChordOverlayState,
    viewModel: MainViewModel,
    hasDetail: Boolean,
    hasMoodGenre: Boolean,
) {
    BackHandler(enabled = ui.showAuraRadar) { ui.showAuraRadar = false }
    BackHandler(enabled = ui.showAuraChat && !ui.showAuraRadar) { ui.showAuraChat = false }
    BackHandler(enabled = ui.showAuraKaraoke) { ui.showAuraKaraoke = false }
    BackHandler(enabled = ui.showAuraDj) { ui.showAuraDj = false }
    BackHandler(enabled = ui.showReplayShare) { ui.showReplayShare = false }
    BackHandler(enabled = ui.replayStory != null && !ui.showReplayShare) { ui.replayStory = null }
    BackHandler(enabled = ui.showReplay && ui.replayStory == null && !ui.showReplayShare) {
        if (ui.settingsSubScreen == "replay") {
            ui.showReplay = false
            ui.settingsSubScreen = null
        } else {
            ui.showReplay = false
        }
    }
    BackHandler(
        enabled = hasDetail && !ui.showSettings && !ui.showAccountScrobbling && !ui.showSources &&
            !ui.showListenTogether && !ui.showEqualizer && !ui.showReplay,
    ) { viewModel.closeDetail() }
    BackHandler(enabled = hasMoodGenre && !hasDetail && !ui.showSettings && !ui.showReplay) {
        viewModel.closeMoodGenre()
    }
    BackHandler(enabled = ui.showDiscord) { ui.showDiscord = false }
    BackHandler(enabled = ui.showSpotify && !hasDetail) { ui.showSpotify = false }
    BackHandler(enabled = ui.showAccountScrobbling && !ui.showDiscord && !ui.showSpotify) {
        ui.showAccountScrobbling = false
        if (ui.settingsSubScreen == "account_scrobbling") ui.settingsSubScreen = null
    }
    BackHandler(enabled = ui.showSources) {
        ui.showSources = false
        if (ui.settingsSubScreen == "sources") ui.settingsSubScreen = null
    }
    BackHandler(enabled = ui.showListenTogether) {
        ui.showListenTogether = false
        if (ui.settingsSubScreen == "listen_together") ui.settingsSubScreen = null
    }
    BackHandler(enabled = ui.showEqualizer) {
        ui.showEqualizer = false
        if (ui.settingsSubScreen == "equalizer") ui.settingsSubScreen = null
    }
    BackHandler(
        enabled = ui.showSettings && !ui.showSpotify && !ui.showAccountScrobbling && !ui.showSources &&
            !ui.showListenTogether && !ui.showEqualizer && !ui.showReplay,
    ) { ui.showSettings = false }
    BackHandler(
        enabled = !hasDetail && !ui.showSettings && !ui.showAccountScrobbling && !ui.showSpotify &&
            !ui.showSources && !ui.showListenTogether && !ui.showEqualizer && !ui.showReplay && !hasMoodGenre &&
            ui.selectedTab != TAB_HOME,
    ) { ui.selectedTab = TAB_HOME }
    BackHandler(enabled = ui.showUpdateDialog) { ui.showUpdateDialog = false }
    BackHandler(enabled = ui.showListenBrainzLogin) { ui.showListenBrainzLogin = false }
    BackHandler(enabled = ui.showLastfmLogin) { ui.showLastfmLogin = false }
    BackHandler(enabled = ui.discordDialog != null) { ui.discordDialog = null }
    BackHandler(enabled = ui.sourceAlert != null) { ui.sourceAlert = null }
    BackHandler(enabled = ui.editingPartyServer) { ui.editingPartyServer = false }
    BackHandler(enabled = ui.showHistory) { ui.showHistory = false }
    BackHandler(enabled = ui.libraryShowAll != null && !hasDetail) { ui.libraryShowAll = null }
    BackHandler(enabled = ui.detailActiveShelf != null) { ui.detailActiveShelf = null }
}

@Composable
private fun BitChordSongMenuBody(
    song: Song,
    menuFromPlayer: Boolean,
    player: com.music.bitchord.playback.PlayerState,
    onDismiss: () -> Unit,
    onShare: (Song, Long) -> Unit,
    dismissPlayer: () -> Unit,
    viewModel: MainViewModel,
    optimisticVersionSong: Song?,
    onSetOptimisticVersionSong: (Song?) -> Unit,
    convertedAudioId: String?,
    convertedVideoId: String?,
    keepVideoId: String?,
    convertedFromVideo: Song?,
    convertedFromAudio: Song?,
    onResetConvertedFromVideo: (String) -> Unit,
    onResetConvertedFromAudio: () -> Unit,
    hasAlternateVersion: Boolean,
    switchingAudioVersion: Boolean,
    controller: MediaController?,
    onSwitchToMusicOnly: (Song) -> Unit,
    onSwitchToVideo: (Song) -> Unit,
    detailBrowseId: String?,
    signedIn: Boolean,
    likeStatuses: Map<String, LikeStatus>,
    playNext: (Song) -> Unit,
    addToQueue: (Song) -> Unit,
    startRadio: (Song) -> Unit,
    downloadSong: (Song) -> Unit,
    webdavUrl: String,
    uploadToWebDav: (List<Song>) -> Unit,
    onOpenPlaylistPicker: (Song) -> Unit,
    context: Context,
    clipboard: androidx.compose.ui.platform.ClipboardManager,
    scope: kotlinx.coroutines.CoroutineScope,
    linksLoading: Boolean,
    onOpenAuraChat: () -> Unit,
    onOpenKaraoke: () -> Unit,
    onOpenNeuralDj: () -> Unit,
    pinnedToOriginal: Set<String>,
    qualityUpgradesInFlight: Set<String>,
    onOpenLyricsOffset: () -> Unit,
) {
    val fromPlayer = menuFromPlayer
    val share: () -> Unit = {
        val posMs = if (fromPlayer || song.videoId == player.song?.videoId) {
            player.position.positionMs
        } else {
            0L
        }
        onShare(song, posMs)
    }
    val openPage: (String, String, String, BrowseType) -> Unit = { id, title, sub, type ->
        onDismiss()
        dismissPlayer()
        val art = song.thumbnailUrl.takeUnless { type == BrowseType.ARTIST }
        viewModel.openDetail(id, title, sub, art, type)
    }
    val versionEffectiveSong = optimisticVersionSong?.takeIf {
        it.videoId == convertedAudioId || it.videoId == convertedVideoId || it.videoId == keepVideoId ||
            it.videoId == YtMusicRepository.cachedAudioVersion(song.videoId)?.videoId ||
            it.videoId == YtMusicRepository.cachedVideoVersion(song.videoId)?.videoId
    } ?: song
    fun versionAlignmentPending(targetId: String): Boolean =
        AppSettings.smartVersionAlignment.value &&
            VersionAudioAligner.getCachedOffsetMs(song.videoId, targetId) == null
    val menuIsAudioVersion = if (optimisticVersionSong != null) {
        !optimisticVersionSong.isVideo
    } else {
        !song.isVideo && convertedVideoId != song.videoId
    }
    val onToggleVersion: (() -> Unit)? = if (fromPlayer &&
        hasAlternateVersion &&
        !switchingAudioVersion &&
        controller?.currentMediaItem?.mediaId == song.videoId
    ) {
        {
            onDismiss()
            val c = controller
            val original = convertedFromVideo
            val originalAudio = convertedFromAudio
            when {
                c == null -> Unit
                original != null && (
                    convertedAudioId == song.videoId ||
                        convertedAudioId == versionEffectiveSong.videoId ||
                        convertedAudioId == optimisticVersionSong?.videoId
                    ) -> {
                    onResetConvertedFromVideo(original.videoId)
                    if (!versionAlignmentPending(original.videoId)) onSetOptimisticVersionSong(original)
                    c.swapToVersion(original)
                }
                originalAudio != null && (
                    convertedVideoId == song.videoId ||
                        convertedVideoId == versionEffectiveSong.videoId ||
                        convertedVideoId == optimisticVersionSong?.videoId
                    ) -> {
                    onResetConvertedFromAudio()
                    if (!versionAlignmentPending(originalAudio.videoId)) onSetOptimisticVersionSong(originalAudio)
                    c.swapToVersion(originalAudio)
                }
                versionEffectiveSong.isVideo || song.isVideo -> {
                    val cached = YtMusicRepository.cachedAudioVersion(song.videoId)
                        ?: YtMusicRepository.cachedAudioVersion(versionEffectiveSong.videoId)
                    if (cached != null && cached.videoId != song.videoId &&
                        !versionAlignmentPending(cached.videoId)
                    ) {
                        onSetOptimisticVersionSong(
                            cached.copy(
                                isVideoOrigin = true,
                                queueTier = song.queueTier,
                                queueEntryId = song.queueEntryId,
                                radioName = song.radioName,
                                playbackSource = song.playbackSource,
                                playbackSourceType = song.playbackSourceType,
                                playbackSourceId = song.playbackSourceId,
                            ),
                        )
                    }
                    onSwitchToMusicOnly(song)
                }
                else -> {
                    val cached = YtMusicRepository.cachedVideoVersion(song.videoId)
                        ?: YtMusicRepository.cachedVideoVersion(versionEffectiveSong.videoId)
                    if (cached != null && cached.videoId != song.videoId &&
                        !versionAlignmentPending(cached.videoId)
                    ) {
                        onSetOptimisticVersionSong(
                            cached.copy(
                                queueTier = song.queueTier,
                                queueEntryId = song.queueEntryId,
                                radioName = song.radioName,
                                playbackSource = song.playbackSource,
                                playbackSourceType = song.playbackSourceType,
                                playbackSourceId = song.playbackSourceId,
                            ),
                        )
                    }
                    onSwitchToVideo(song)
                }
            }
        }
    } else {
        null
    }
    LaunchedEffect(song.videoId) { viewModel.loadSongMenu(song.videoId) }
    val editable = viewModel.editablePlaylist(detailBrowseId)
        ?.takeIf { !fromPlayer && song.setVideoId != null }
    SongActionsMenu(
        song = song,
        signedIn = signedIn,
        likeStatus = likeStatuses[song.videoId] ?: LikeStatus.INDIFFERENT,
        onDismiss = onDismiss,
        onPlayNext = { playNext(song); onDismiss() },
        onAddToQueue = { addToQueue(song); onDismiss() },
        onStartRadio = { startRadio(song); onDismiss() },
        onDownload = { downloadSong(song) },
        onUploadToWebDav =
            if (com.music.bitchord.data.webdav.WebDavConfig.isConfigured(webdavUrl) &&
                com.music.bitchord.data.webdav.WebDavUploads.isUploadable(song)
            ) {
                {
                    onDismiss()
                    uploadToWebDav(listOf(song))
                }
            } else {
                null
            },
        onToggleLike = { viewModel.toggleLike(song.videoId, song) },
        onToggleDislike = {
            val previousStatus = viewModel.toggleDislike(song.videoId)
            if (
                previousStatus != null &&
                shouldSkipAfterDislike(
                    previousStatus = previousStatus,
                    targetVideoId = song.videoId,
                    currentVideoId = player.song?.videoId,
                )
            ) {
                controller?.seekToNextMediaItem()
            }
        },
        onAddToPlaylist = { onOpenPlaylistPicker(song) },
        onRemoveFromPlaylist = editable?.let {
            {
                onDismiss()
                viewModel.removeFromPlaylist(it.browseId, song)
            }
        },
        onOpenAlbum = { id ->
            openPage(id, song.albumName ?: song.title, song.artist, BrowseType.ALBUM)
        },
        onOpenArtist = { id ->
            openPage(id, song.artist, context.getString(R.string.artist), BrowseType.ARTIST)
        },
        resolvingLinks = fromPlayer && linksLoading,
        showSleepTimer = fromPlayer,
        onAskAuraAboutSong = onOpenAuraChat,
        onOpenKaraoke = onOpenKaraoke,
        onOpenNeuralDj = onOpenNeuralDj,
        onRollbackToOriginal = if (fromPlayer &&
            song.hasYouTubeOriginal() &&
            song.localUri == null &&
            song.videoId !in pinnedToOriginal &&
            !playingYouTubesOwn(song.videoId, controller) &&
            controller?.currentMediaItem?.mediaId == song.videoId
        ) {
            {
                controller?.revertToOriginal()
                onDismiss()
            }
        } else {
            null
        },
        onUpgradeQuality = if (fromPlayer &&
            (
                song.videoId in pinnedToOriginal ||
                    playingYouTubesOwn(song.videoId, controller)
                ) &&
            song.localUri == null &&
            controller?.currentMediaItem?.mediaId == song.videoId
        ) {
            {
                controller.upgradeQuality()
                onDismiss()
            }
        } else {
            null
        },
        upgradeQualityInProgress = fromPlayer && song.videoId in qualityUpgradesInFlight,
        onToggleAudioVersion = onToggleVersion,
        isAudioVersion = menuIsAudioVersion,
        onShare = share.takeIf { song.videoId.isNotBlank() },
        onCopyLog = if (fromPlayer) {
            {
                onDismiss()
                scope.launch {
                    val text = TrackLog.forTrack(song, NerdStats.current.value)
                    clipboard.setText(AnnotatedString(text))
                    Toast.makeText(
                        context,
                        context.resources.getQuantityString(
                            R.plurals.log_copied_line_count,
                            text.lineSequence().count(),
                            text.lineSequence().count(),
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        } else {
            null
        },
        onLyricsOffset = if (fromPlayer) onOpenLyricsOffset else null,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun androidx.compose.foundation.layout.BoxScope.BitChordChromeStage(
    ui: BitChordOverlayState,
    signedIn: Boolean,
    account: com.music.bitchord.data.model.Account?,
    selectedChannelName: String?,
    listPadding: PaddingValues,
    replay: com.music.bitchord.ui.replay.ReplayState,
    replayLabel: String,
    replayListState: LazyListState,
    replayScrolled: Boolean,
    setReplayPeriod: (com.music.bitchord.data.stats.ReplayPeriod) -> Unit,
    viewModel: MainViewModel,
    playRadio: (Song, QueueSource) -> Unit,
    openByName: (String?, String, String?, BrowseType, String?) -> Unit,
    playFrom: (List<Song>, Int, QueueSource) -> Unit,
    detail: com.music.bitchord.data.model.DetailPage?,
    isLocalDetail: Boolean,
    detailPaletteBackground: Color,
    detailScrolled: Boolean,
    selectedMoodGenreTitle: String?,
    hasSelectedMoodGenre: Boolean,
    tabs: List<BottomTab>,
    scrolled: Boolean,
    currentFeed: MainViewModel.Feed?,
    refreshing: Set<MainViewModel.Feed>,
    currentPull: androidx.compose.material3.pulltorefresh.PullToRefreshState?,
    currentListState: LazyListState,
    searchFieldFocus: FocusRequester,
    query: String,
    searchSource: SearchSource,
    clipboardLinkPrompt: ParsedYouTubeLink?,
    directLinkBridge: DirectLinkUiBridge,
    voiceBridge: com.music.bitchord.voice.VoiceUiBridge,
    librarySort: LibrarySort,
    updateNotice: AppUpdateChecker.UpdateInfo?,
    auraAiUnlocked: Boolean,
    playerSong: Song?,
    isPlayerPlaying: Boolean,
    playPauseBusy: Boolean,
    hazeState: HazeState,
    context: Context,
    glassActive: Boolean,
    queueNotice: QueueActionNotice?,
    navBarScroll: com.music.bitchord.ui.components.floatingtabbar.FloatingTabBarScrollConnection,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onExpandPlayer: () -> Unit,
    controlsLocked: Boolean,
    onBlockedControl: () -> Unit,
    activeDock: PlayerDock?,
    playerPull: MiniPlayerPull?,
) {
    BitChordSettingsSubScreens(
        settingsSubScreen = ui.settingsSubScreen,
        showDiscord = ui.showDiscord,
        showSpotify = ui.showSpotify,
        signedIn = signedIn,
        account = account,
        selectedChannelName = selectedChannelName,
        activeJamInviteCode = ui.activeJamInviteCode,
        activeJamInviteServer = ui.activeJamInviteServer,
        listPadding = listPadding,
        replay = replay,
        replayLabel = replayLabel,
        replayListState = replayListState,
        replayLandingPage = ui.replayLandingPage,
        showReplay = ui.showReplay,
        showReplayShare = ui.showReplayShare,
        viewModel = viewModel,
        onSignIn = {
            ui.settingsSubScreen = null
            ui.showSettings = false
            ui.webSession = WebSessionMode.SIGN_IN
        },
        onSwitchChannel = {
            viewModel.loadChannels()
            ui.showAccountSelector = true
        },
        onSignOut = { viewModel.signOut() },
        onOpenListenBrainzLogin = { ui.showListenBrainzLogin = true },
        onOpenLastfmLogin = { ui.showLastfmLogin = true },
        onOpenDiscord = { ui.showDiscord = true },
        onOpenSpotify = { ui.showSpotify = true },
        onEditWebDav = { ui.showWebDavEditor = true },
        onEditSmb = { ui.showSmbEditor = true },
        onSourceAlert = { ui.sourceAlert = it },
        onInviteHandled = {
            ui.activeJamInviteCode = null
            ui.activeJamInviteServer = null
        },
        onEditPartyServer = { ui.editingPartyServer = true },
        setReplayPeriod = setReplayPeriod,
        onOpenReplayStory = { ui.replayStory = it },
        playRadio = playRadio,
        onOpenArtist = { id, name ->
            ui.settingsSubScreen = null
            ui.showReplay = false
            openByName(id, name, null, BrowseType.ARTIST, null)
        },
        onOpenAlbum = { id, title, artist, art ->
            ui.settingsSubScreen = null
            ui.showReplay = false
            openByName(id, title, artist, BrowseType.ALBUM, art)
        },
        onShareReplay = {
            ui.replaySharePage = null
            ui.showReplayShare = true
        },
        onPlayTopSongs = { songs ->
            playFrom(songs, 0, QueueSource(replayLabel, PlaybackSourceType.REPLAY))
        },
    )

    val isDetailVisible = detail != null &&
        (detail.type == BrowseType.ALBUM ||
            detail.type == BrowseType.PLAYLIST ||
            detail.type == BrowseType.ARTIST) &&
        !isLocalDetail && !ui.showDiscord && !ui.showHistory && !ui.showSettings &&
        !ui.showAccountScrobbling && !ui.showSources && !ui.showListenTogether && !ui.showEqualizer && !ui.showReplay

    val chromePageColor = if (isDetailVisible) {
        detailPaletteBackground
    } else {
        MaterialTheme.colorScheme.background
    }

    val isSearchRoot = ui.selectedTab == TAB_SEARCH && detail == null &&
        !hasSelectedMoodGenre && ui.libraryShowAll == null && !ui.showSettings &&
        !ui.showAccountScrobbling && !ui.showSources && !ui.showListenTogether &&
        !ui.showEqualizer && !ui.showDiscord && !ui.showHistory && !ui.showReplay

    FrostedTopBar(
        title = when {
            ui.showSpotify && detail == null -> stringResource(R.string.spotify)
            ui.showDiscord -> "Discord"
            ui.showHistory -> stringResource(R.string.history)
            ui.libraryShowAll != null && detail == null -> ui.libraryShowAll?.title.orEmpty()
            ui.showAccountScrobbling -> stringResource(R.string.account_scrobbling)
            ui.showSources -> stringResource(R.string.sources)
            ui.showListenTogether -> stringResource(R.string.listen_together)
            ui.showEqualizer -> stringResource(R.string.equalizer)
            ui.showSettings -> stringResource(R.string.settings)
            ui.showReplay -> stringResource(R.string.replay)
            detail != null && ui.detailActiveShelf != null -> ui.detailActiveShelf?.title.orEmpty()
            detail != null -> detail.title
            selectedMoodGenreTitle != null -> selectedMoodGenreTitle
            else -> tabs[ui.selectedTab].let {
                if (it.label == "Play") stringResource(R.string.listen_now) else it.label
            }
        },
        transparentBackdrop = true,
        artworkPageChrome = true,
        backButtonHazeState = hazeState,
        trailingTitle = if (detail != null && ui.detailActiveShelf != null) detail.title else null,
        scrolled = when {
            ui.showSettings || ui.showAccountScrobbling || ui.showSources || ui.showListenTogether ||
                ui.showEqualizer || ui.showDiscord || ui.showHistory ||
                (ui.libraryShowAll != null && detail == null) ||
                (detail != null && ui.detailActiveShelf != null) ||
                hasSelectedMoodGenre -> true
            ui.showReplay -> replayScrolled
            detail != null -> detailScrolled
            else -> scrolled || ui.selectedTab == TAB_SEARCH
        },
        refreshing = currentFeed != null && currentFeed in refreshing,
        pullFraction = { currentPull?.distanceFraction ?: 0f },
        onBack = when {
            ui.showSpotify && detail == null -> ({ ui.showSpotify = false })
            ui.showDiscord -> ({ ui.showDiscord = false })
            ui.showHistory -> ({ ui.showHistory = false })
            ui.libraryShowAll != null && detail == null -> ({ ui.libraryShowAll = null })
            ui.showAccountScrobbling -> ({ ui.showAccountScrobbling = false })
            ui.showSources -> ({ ui.showSources = false })
            ui.showListenTogether -> ({ ui.showListenTogether = false })
            ui.showEqualizer -> ({ ui.showEqualizer = false })
            ui.settingsSubScreen != null -> ({ ui.settingsSubScreen = null })
            ui.showSettings -> ({
                if (com.music.bitchord.ui.screens.settings.SettingsNavigation.currentRoute.value !=
                    com.music.bitchord.ui.screens.settings.SettingsRoute.HUB
                ) {
                    com.music.bitchord.ui.screens.settings.SettingsNavigation.requestHubBack()
                } else {
                    ui.showSettings = false
                    ui.settingsInitialRoute = com.music.bitchord.ui.screens.settings.SettingsRoute.HUB
                }
            })
            ui.showReplay -> ({ ui.showReplay = false })
            ui.detailActiveShelf != null -> ({ ui.detailActiveShelf = null })
            detail != null -> ({ viewModel.closeDetail(); Unit })
            hasSelectedMoodGenre -> ({ viewModel.closeMoodGenre(); Unit })
            else -> null
        },
        modifier = Modifier.align(Alignment.TopCenter),
        accessory = if (isSearchRoot) {
            {
                val keyboard = LocalSoftwareKeyboardController.current
                LaunchedEffect(ui.searchFocusRequested) {
                    if (ui.searchFocusRequested) {
                        searchFieldFocus.requestFocus()
                        keyboard?.show()
                        ui.searchFocusRequested = false
                    }
                }
                SearchField(
                    query = query,
                    onQueryChange = viewModel::onQueryChange,
                    onSubmit = viewModel::submitSearch,
                    focusRequester = searchFieldFocus,
                    placeholder = org.jetbrains.compose.resources.stringResource(
                        if (searchSource == SearchSource.LIBRARY) {
                            SharedRes.string.search_library_hint
                        } else {
                            SharedRes.string.search_hint
                        },
                    ),
                    onPasteClick = if (clipboardLinkPrompt == null) directLinkBridge.onPasteFromClipboard else null,
                    onVoiceClick = voiceBridge.startVoiceSearch,
                    voiceListening = voiceBridge.isListening,
                )
            }
        } else null,
        showTrailingActions = !isSearchRoot,
        actions = {
            BitChordTopBarActions(
                showListenTogether = ui.showListenTogether,
                showSettings = ui.showSettings,
                showAccountScrobbling = ui.showAccountScrobbling,
                showSources = ui.showSources,
                showEqualizer = ui.showEqualizer,
                showHistory = ui.showHistory,
                showReplay = ui.showReplay,
                showDiscord = ui.showDiscord,
                isHomeTab = ui.selectedTab == TAB_HOME,
                isLibraryTab = ui.selectedTab == TAB_LIBRARY,
                detail = detail,
                detailActiveShelf = ui.detailActiveShelf,
                isLocalDetail = isLocalDetail,
                libraryShowAll = ui.libraryShowAll,
                librarySort = librarySort,
                librarySortMenuOpen = ui.librarySortMenuOpen,
                onSetLibrarySortMenuOpen = { ui.librarySortMenuOpen = it },
                updateNotice = updateNotice,
                auraAiUnlocked = auraAiUnlocked,
                isPlayerPlaying = isPlayerPlaying,
                account = account,
                signedIn = signedIn,
                hazeState = hazeState,
                context = context,
                viewModel = viewModel,
                onShowUpdateDialog = { ui.showUpdateDialog = true },
                onOpenHistory = { ui.showHistory = true },
                onOpenSongSortMenu = { ui.songSortMenuOpen = true },
                onOpenDownloadManager = { ui.showDownloadManager = true },
                onOpenAuraChat = { ui.showAuraChat = true },
                onOpenSettings = {
                    ui.showHistory = false
                    ui.libraryShowAll = null
                    ui.showSpotify = false
                    ui.showDiscord = false
                    ui.settingsSubScreen = null
                    ui.showSettings = true
                },
                onOpenAccountSelector = { ui.showAccountSelector = true },
                onShareCollection = { page ->
                    val pageSongs = (page.songs as? com.music.bitchord.data.model.UiState.Success)?.data.orEmpty()
                    val localCreator = com.music.bitchord.data.spotify.LocalPlaylistStore
                        .getPlaylist(page.browseId)?.creatorName
                    val creator = page.sharedBy
                        ?: localCreator
                        ?: page.subtitle.takeIf { page.type == BrowseType.ALBUM && it.isNotBlank() }
                        ?: account?.name?.trim()?.takeIf { it.isNotEmpty() }
                    ui.collectionToShare = com.music.bitchord.ui.player.CollectionShareTarget(
                        title = page.title,
                        creatorName = creator,
                        type = page.type,
                        browseId = page.browseId,
                        thumbnailUrl = page.thumbnailUrl,
                        songs = pageSongs,
                        subtitle = page.subtitle,
                    )
                },
            )
        },
    )

    BottomFadeScrim(
        withMiniPlayer = playerSong != null,
        pageColor = chromePageColor,
        modifier = Modifier.align(Alignment.BottomCenter),
    )

    val floatingBarsHeight = remember { mutableIntStateOf(0) }
    FloatingBarsTapGuard(
        barsHeight = { floatingBarsHeight.intValue },
        modifier = Modifier.align(Alignment.BottomCenter),
    )

    val scrollScope = rememberCoroutineScope()
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    val onActiveTabTap: () -> Unit = {
        if (detail == null && !hasSelectedMoodGenre && !ui.showSettings &&
            !ui.showAccountScrobbling && !ui.showSources && !ui.showListenTogether &&
            !ui.showEqualizer && !ui.showReplay && ui.settingsSubScreen == null && !ui.showHistory &&
            ui.libraryShowAll == null && ui.selectedTab != TAB_SEARCH
        ) {
            scrollJob?.cancel()
            scrollJob = scrollScope.launch {
                currentListState.scrollToTopEased()
            }
        }
    }

    val onTabSelected: (Int) -> Unit = { index ->
        if (index == ui.selectedTab && detail == null && !hasSelectedMoodGenre &&
            !ui.showSettings && !ui.showAccountScrobbling && !ui.showSources && !ui.showListenTogether &&
            !ui.showEqualizer && !ui.showReplay && ui.settingsSubScreen == null && !ui.showHistory &&
            ui.libraryShowAll == null
        ) {
            onActiveTabTap()
        } else {
            viewModel.clearDetail()
            viewModel.closeMoodGenre()
            ui.showSettings = false
            ui.showAccountScrobbling = false
            ui.showSources = false
            ui.showListenTogether = false
            ui.showEqualizer = false
            ui.showReplay = false
            ui.settingsSubScreen = null
            ui.showHistory = false
            ui.libraryShowAll = null
            ui.selectedTab = index
            if (index == TAB_SEARCH) {
                viewModel.onQueryChange("")
                ui.searchFocusRequested = true
            }
        }
    }

    val floatingClipboardPrompt = clipboardLinkPrompt?.takeIf {
        ui.selectedTab != TAB_SEARCH && detail == null && !hasSelectedMoodGenre &&
            !ui.showSettings && !ui.showEqualizer && !ui.showReplay && !ui.showListenTogether &&
            !ui.showAccountScrobbling && !ui.showSources && !ui.showHistory &&
            ui.libraryShowAll == null
    }

    val floatingClipboardBanner: @Composable () -> Unit = {
        floatingClipboardPrompt?.let { copied ->
            CopiedYouTubeLinkBanner(
                link = copied,
                onPlayLink = { link ->
                    viewModel.clearDetail()
                    viewModel.closeMoodGenre()
                    ui.showSettings = false
                    ui.settingsSubScreen = null
                    ui.showHistory = false
                    ui.libraryShowAll = null
                    ui.selectedTab = TAB_SEARCH
                    viewModel.openClipboardLink(link)
                },
                onDismiss = { viewModel.dismissClipboardPrompt() },
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }

    BitChordBottomBars(
        glassActive = glassActive,
        onFloatingBarsHeightChange = { floatingBarsHeight.intValue = it },
        floatingClipboardBanner = floatingClipboardBanner,
        queueNotice = queueNotice,
        tabs = tabs,
        selectedTab = ui.selectedTab,
        onTabSelected = onTabSelected,
        navBarScroll = navBarScroll,
        song = playerSong,
        isPlaying = isPlayerPlaying,
        playPauseBusy = playPauseBusy,
        onPlayPause = onPlayPause,
        onNext = onNext,
        onPrevious = onPrevious,
        onExpand = onExpandPlayer,
        controlsLocked = controlsLocked,
        onBlockedControl = onBlockedControl,
        activeDock = activeDock,
        pull = playerPull,
        showPartyPill = !ui.showListenTogether && ui.settingsSubScreen != "listen_together",
        onOpenParty = {
            ui.showSettings = true
            ui.settingsSubScreen = "listen_together"
        },
        hazeState = hazeState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun androidx.compose.foundation.layout.BoxScope.BitChordGlobalOverlays(
    ui: BitChordOverlayState,
    hazeState: HazeState,
    pageBackdrop: com.music.bitchord.ui.components.backdrop.backdrops.SnapshotBackdrop,
    playerBackdrop: com.music.bitchord.ui.components.backdrop.backdrops.SnapshotBackdrop,
    livePlayerBackdrop: LayerBackdrop,
    player: com.music.bitchord.playback.PlayerState,
    playerSong: Song?,
    reducePlayerMotion: Boolean,
    playerSheetMotion: PlayerSheetMotion,
    playerDock: PlayerDock,
    activeDock: PlayerDock?,
    nowPlaying: @Composable (Song) -> Unit,
    songMenuBody: @Composable (Song) -> Unit,
    replay: com.music.bitchord.ui.replay.ReplayState,
    replayLabel: String,
    account: com.music.bitchord.data.model.Account?,
    controller: MediaController?,
    playRadio: (Song, QueueSource) -> Unit,
    lyrics: List<com.music.bitchord.data.lyrics.LyricLine>?,
    playlists: List<UserPlaylist>,
    playlistsLoading: Boolean,
    signedIn: Boolean,
    viewModel: MainViewModel,
    showQueueNotice: (String) -> Unit,
    queueNotice: QueueActionNotice?,
    onDismissQueueNotice: () -> Unit,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    withBrowseSongs: (BrowseTarget, (List<Song>) -> Unit) -> Unit,
    playSongsNext: (List<Song>) -> Unit,
    addSongsToQueue: (List<Song>) -> Unit,
    play: (List<Song>, Int) -> Unit,
    startDownload: (List<Song>, DownloadTarget?) -> Unit,
    googleAccounts: List<com.music.bitchord.auth.GoogleAccountSession>,
    activeAccountId: String?,
    activeProfileId: String?,
    updateNotice: AppUpdateChecker.UpdateInfo?,
    songSort: SongSort,
    detailBrowseId: String?,
    listenBrainzToken: String,
    dailyHighlights: com.music.bitchord.data.stats.DailyHighlightsSummary?,
    togglePlayPause: () -> Unit,
    playFrom: (List<Song>, Int, QueueSource) -> Unit,
    addToQueue: (Song) -> Unit,
    voiceBridge: com.music.bitchord.voice.VoiceUiBridge,
    voiceConfirmationBanner: com.music.bitchord.voice.VoiceBannerNotice?,
) {
    val playerRaised = ui.showNowPlaying && playerSong != null
    val pageReduceDynamicBlur by AppSettings.reduceDynamicBlur.collectAsStateWithLifecycle()
    val pageMenuUp =
        (ui.songActions != null && ui.songMenuOrigin == null && !(ui.menuFromPlayer && playerRaised)) ||
            (ui.browseActions != null && ui.browseMenuOrigin == null)
    LaunchedEffect(pageMenuUp, pageReduceDynamicBlur) {
        if (pageMenuUp && !pageReduceDynamicBlur && isGlassSupported()) {
            pageBackdrop.capture()
        } else {
            delay(120L)
            pageBackdrop.release()
        }
    }

    if (playerRaised && playerSong != null) {
        BitChordNowPlayingModal(
            playerSong = playerSong,
            reducePlayerMotion = reducePlayerMotion,
            playerSheetMotion = playerSheetMotion,
            playerDock = playerDock,
            activeDock = activeDock,
            playerBackdrop = playerBackdrop,
            livePlayerBackdrop = livePlayerBackdrop,
            playerLiveCanvas = ui.playerLiveCanvas,
            songActions = ui.songActions,
            songMenuOrigin = ui.songMenuOrigin,
            songMenuAnchor = ui.songMenuAnchor,
            menuFromPlayer = ui.menuFromPlayer,
            onDismissNowPlaying = { ui.showNowPlaying = false },
            onDismissSongActions = { ui.songActions = null },
            nowPlaying = nowPlaying,
            songMenuBody = songMenuBody,
        )
    }

    BitChordReplayOverlays(
        replay = replay,
        replayStory = ui.replayStory,
        onCloseStory = { ui.replayStory = null },
        onShareStory = { card ->
            ui.replaySharePage = card
            ui.showReplayShare = true
        },
        showReplayShare = ui.showReplayShare,
        onDismissReplayShare = { ui.showReplayShare = false },
        accountHolder = account?.name.orEmpty(),
        replaySharePage = ui.replaySharePage,
        controller = controller,
        onPlaySoundtrack = { song ->
            playRadio(song, QueueSource(replayLabel, PlaybackSourceType.REPLAY))
        },
    )

    if (ui.showLibraryMilestones && replay.summary != null && !replay.summary.isEmpty) {
        com.music.bitchord.ui.replay.PersonalMilestoneSheet(
            summary = replay.summary,
            holderName = account?.name.orEmpty(),
            initialStoneId = ui.initialLibraryMilestoneId,
            onDismiss = { ui.showLibraryMilestones = false },
        )
    }

    LaunchedEffect(playerRaised) {
        if (!playerRaised && ui.menuFromPlayer) ui.songActions = null
    }
    AuraActionSheet(
        item = ui.songActions?.takeIf { ui.songMenuOrigin == null && !(ui.menuFromPlayer && playerRaised) },
        anchor = ui.songMenuAnchor,
        onDismiss = { ui.songActions = null },
        backdrop = pageBackdrop,
        hazeState = hazeState,
    ) { song ->
        songMenuBody(song)
    }

    HeldContextMenu(
        item = ui.songActions,
        held = ui.songMenuOrigin,
        hazeState = hazeState,
        onDismiss = { ui.songActions = null },
        onPreviewClick = { song ->
            song.albumId?.let { id ->
                ui.songActions = null
                viewModel.openDetail(id, song.albumName ?: song.title, song.artist, song.thumbnailUrl, BrowseType.ALBUM)
            }
        },
    ) { song ->
        songMenuBody(song)
    }

    LaunchedEffect(ui.songActions == null) {
        if (ui.songActions == null) {
            ui.songMenuOrigin = null
            ui.songMenuAnchor = null
        }
    }

    val currentSongToShare = ui.songToShare
    val songLyricsLines = if (currentSongToShare != null && currentSongToShare.videoId == playerSong?.videoId) {
        lyrics?.mapNotNull { it.text.takeIf { t -> t.isNotBlank() } }.orEmpty()
    } else {
        emptyList()
    }
    val containedPlaylistIds by viewModel.pickerContainedPlaylistIds.collectAsStateWithLifecycle()
    val pendingPlaylistIds by viewModel.pickerPendingPlaylistIds.collectAsStateWithLifecycle()
    LaunchedEffect(ui.playlistTarget?.videoId, playlists) {
        val target = ui.playlistTarget
        if (target != null) {
            viewModel.loadPlaylistMembership(target, playlists)
        } else {
            viewModel.clearPlaylistMembership()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.autoDownloadPlaylistTracks.collect { (dlTarget, tracks) ->
            startDownload(tracks, dlTarget)
        }
    }

    BitChordManagementSheets(
        songToShare = currentSongToShare,
        songSharePositionMs = ui.songSharePositionMs,
        onDismissSongShare = {
            ui.songToShare = null
            ui.songSharePositionMs = 0L
        },
        collectionToShare = ui.collectionToShare,
        collectionDefaultCreator = account?.name,
        onStartJamWithCollection = { jamSongs, jamTitle ->
            if (jamSongs.isNotEmpty()) {
                playFrom(jamSongs, 0, QueueSource(jamTitle, PlaybackSourceType.BROWSE))
                scope.launch {
                    com.music.bitchord.data.listentogether.ListenTogether.createParty()
                        .onSuccess {
                            ui.showSettings = true
                            ui.showListenTogether = true
                        }
                        .onFailure { err ->
                            Toast.makeText(
                                context,
                                err.message ?: context.getString(R.string.couldnt_open_link),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                }
            }
        },
        onDismissCollectionShare = { ui.collectionToShare = null },
        lyricsLines = songLyricsLines,
        hazeState = hazeState,
        showDownloadManager = ui.showDownloadManager,
        onDismissDownloadManager = {
            ui.showDownloadManager = false
            DownloadSession.markSeen()
        },
        playlistTarget = ui.playlistTarget,
        playlistBatchTargets = ui.playlistBatchTargets,
        creatingPlaylist = ui.creatingPlaylist,
        onDismissPlaylistPicker = {
            ui.playlistTarget = null
            ui.playlistBatchTargets = emptyList()
            ui.creatingPlaylist = false
            viewModel.clearPlaylistMembership()
        },
        playlists = playlists,
        playlistsLoading = playlistsLoading,
        containedPlaylistIds = containedPlaylistIds,
        pendingPlaylistIds = pendingPlaylistIds,
        playlistStatusNotice = queueNotice?.message,
        onDismissPlaylistStatusNotice = onDismissQueueNotice,
        showSpotifyImportDialog = ui.showSpotifyImportDialog,
        onDismissSpotifyImport = { ui.showSpotifyImportDialog = false },
        signedIn = signedIn,
        reorderTarget = ui.reorderTarget,
        reorderEntries = ui.reorderEntries,
        reorderSaving = ui.reorderSaving,
        onDismissReorder = { ui.reorderTarget = null },
        onSaveReorder = { reordered ->
            ui.reorderTarget?.let { target ->
                val original = (ui.reorderEntries as? UiState.Success)?.data.orEmpty()
                ui.reorderSaving = true
                viewModel.reorderPlaylist(target, original, reordered) { saved ->
                    ui.reorderSaving = false
                    showQueueNotice(
                        context.getString(if (saved) R.string.playlist_reordered else R.string.reorder_failed),
                    )
                    if (saved && ui.reorderTarget == target) ui.reorderTarget = null
                }
            }
        },
        onAddToPlaylists = { picked, song ->
            viewModel.addToPlaylists(
                picked,
                song,
                onSummary = { summary ->
                    showQueueNotice(
                        com.music.bitchord.ui.formatPlaylistAddNotice(summary, isBatch = false)
                            ?: context.getString(R.string.failed),
                    )
                },
            )
        },
        onAddBatchToPlaylists = { picked, batch ->
            viewModel.addSongsBatchToPlaylists(picked, batch) { summary ->
                showQueueNotice(
                    com.music.bitchord.ui.formatPlaylistAddNotice(summary, isBatch = true)
                        ?: context.getString(R.string.failed),
                )
            }
        },
        onRemoveFromPlaylist = { playlist, song ->
            viewModel.removeSongFromPlaylist(playlist, song) { removed ->
                showQueueNotice(
                    if (removed) {
                        "Removed from ${playlist.title}"
                    } else {
                        context.getString(R.string.failed)
                    },
                )
            }
        },
        onCreatePlaylist = { title, privacy, target ->
            viewModel.createPlaylist(title, privacy, target)
        },
        onCreatePlaylistBatch = { title, privacy, batch ->
            viewModel.createPlaylistWithVideoIds(
                title = title,
                privacy = privacy,
                videoIds = batch.map { it.videoId },
                songs = batch,
            ) { _, pTitle, savedLocally ->
                showQueueNotice(
                    if (savedLocally) {
                        "Created local playlist \"$pTitle\" (${batch.size} songs)"
                    } else {
                        "Created \"$pTitle\" (${batch.size} songs)"
                    },
                )
            }
        },
        onImportSpotifyPlaylist = { title, privacy, songs ->
            viewModel.createPlaylistWithVideoIds(
                title,
                privacy,
                songs.map { it.videoId },
                songs,
            ) { browseId, pTitle, savedLocally ->
                showQueueNotice(
                    context.getString(
                        if (savedLocally && signedIn) R.string.spotify_import_local_fallback
                        else R.string.spotify_import_done,
                        pTitle,
                    ),
                )
                browseId?.let { id ->
                    viewModel.openDetail(id, pTitle, "${songs.size} songs", songs.firstOrNull()?.thumbnailUrl)
                }
            }
        },
    )

    val startReorder: (UserPlaylist) -> Unit = { p ->
        ui.browseActions = null
        ui.reorderTarget = p
        ui.reorderEntries = UiState.Loading
        ui.reorderSaving = false
        viewModel.loadPlaylistEntries(p) { result ->
            if (ui.reorderTarget != p) return@loadPlaylistEntries
            ui.reorderEntries = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(context.getString(R.string.failed)) },
            )
        }
    }

    AuraActionSheet(
        item = ui.browseActions?.takeIf { ui.browseMenuOrigin == null },
        anchor = ui.browseMenuAnchor,
        onDismiss = { ui.browseActions = null },
        backdrop = pageBackdrop,
        hazeState = hazeState,
    ) { target ->
        BitChordBrowseMenuBody(
            target = target,
            withBrowseSongs = withBrowseSongs,
            viewModel = viewModel,
            signedIn = signedIn,
            playlists = playlists,
            browseRenameInSheet = ui.browseRenameInSheet,
            onDismiss = { ui.browseActions = null },
            onStartRenameInSheet = {
                ui.browseRenameInSheet = true
                ui.browseMenuOrigin = null
            },
            playSongsNext = playSongsNext,
            addSongsToQueue = addSongsToQueue,
            play = play,
            startDownload = startDownload,
            onStartReorder = startReorder,
            accountName = account?.name,
            onOpenCollectionShare = { col -> ui.collectionToShare = col },
            onShowNotice = showQueueNotice,
            context = context,
            scope = scope,
        )
    }

    HeldContextMenu(
        item = ui.browseActions,
        held = ui.browseMenuOrigin,
        hazeState = hazeState,
        onDismiss = { ui.browseActions = null },
        onPreviewClick = { target ->
            target.browseId?.let { id ->
                ui.browseActions = null
                viewModel.openDetail(
                    browseId = id,
                    title = target.title,
                    subtitle = target.subtitle,
                    thumbnailUrl = target.thumbnailUrl,
                    type = target.type,
                )
            }
        },
    ) { target ->
        BitChordBrowseMenuBody(
            target = target,
            withBrowseSongs = withBrowseSongs,
            viewModel = viewModel,
            signedIn = signedIn,
            playlists = playlists,
            browseRenameInSheet = ui.browseRenameInSheet,
            onDismiss = { ui.browseActions = null },
            onStartRenameInSheet = {
                ui.browseRenameInSheet = true
                ui.browseMenuOrigin = null
            },
            playSongsNext = playSongsNext,
            addSongsToQueue = addSongsToQueue,
            play = play,
            startDownload = startDownload,
            onStartReorder = startReorder,
            accountName = account?.name,
            onOpenCollectionShare = { col -> ui.collectionToShare = col },
            onShowNotice = showQueueNotice,
            context = context,
            scope = scope,
        )
    }

    LaunchedEffect(ui.browseActions == null) {
        if (ui.browseActions == null) {
            ui.browseMenuOrigin = null
            ui.browseMenuAnchor = null
            ui.browseRenameInSheet = false
        }
    }

    val externalWebSession by AuraSignInLauncher.requestedSession.collectAsStateWithLifecycle()
    val activeWebSession = ui.webSession ?: externalWebSession

    activeWebSession?.let { mode ->
        WebSessionOverlay(
            mode = mode,
            initialCookie = if (mode == WebSessionMode.SWITCH_CHANNEL) {
                googleAccounts.firstOrNull { it.accountId == activeAccountId }?.cookie
            } else null,
            onClose = {
                ui.webSession = null
                AuraSignInLauncher.requestedSession.value = null
            },
            onCaptured = { session, callback ->
                viewModel.onWebSession(session, mode, callback)
            },
            onSuccess = {
                ui.webSession = null
                AuraSignInLauncher.requestedSession.value = null
                if (mode == WebSessionMode.SIGN_IN) ui.selectedTab = 2
            },
        )
    }

    BitChordDialogs(
        hazeState = hazeState,
        updateNotice = updateNotice,
        showUpdateDialog = ui.showUpdateDialog,
        onDismissUpdateDialog = { ui.showUpdateDialog = false },
        showLyricsSources = ui.showLyricsSources,
        onDismissLyricsSources = { ui.showLyricsSources = false },
        songSortMenuOpen = ui.songSortMenuOpen,
        songSort = songSort,
        detailBrowseId = detailBrowseId,
        onDismissSongSortMenu = { ui.songSortMenuOpen = false },
        showAccountSelector = ui.showAccountSelector,
        onDismissAccountSelector = { ui.showAccountSelector = false },
        googleAccounts = googleAccounts,
        activeAccountId = activeAccountId,
        activeProfileId = activeProfileId,
        onSelectProfile = { selected, profile -> viewModel.selectProfile(selected.accountId, profile.profileId) },
        onAddAccount = {
            ui.showAccountSelector = false
            ui.webSession = WebSessionMode.SIGN_IN
        },
        onRemoveAccount = { selected ->
            viewModel.removeAccount(selected.accountId)
            ui.showAccountSelector = false
        },
        onOpenSettingsFromAccounts = {
            ui.showAccountSelector = false
            ui.showSettings = true
        },
        showAppLanguage = ui.showAppLanguage,
        onDismissAppLanguage = { ui.showAppLanguage = false },
        showTranslationLanguage = ui.showTranslationLanguage,
        onDismissTranslationLanguage = { ui.showTranslationLanguage = false },
        showListenBrainzLogin = ui.showListenBrainzLogin,
        onDismissListenBrainzLogin = { ui.showListenBrainzLogin = false },
        listenBrainzToken = listenBrainzToken,
        showLastfmLogin = ui.showLastfmLogin,
        onDismissLastfmLogin = { ui.showLastfmLogin = false },
        showWebDavEditor = ui.showWebDavEditor,
        onDismissWebDavEditor = { ui.showWebDavEditor = false },
        showSmbEditor = ui.showSmbEditor,
        onDismissSmbEditor = { ui.showSmbEditor = false },
        showDiscordLogin = ui.showDiscordLogin,
        onDismissDiscordLogin = { ui.showDiscordLogin = false },
        showSpotifyCanvasAuth = ui.showSpotifyCanvasAuth,
        onDismissSpotifyCanvasAuth = { ui.showSpotifyCanvasAuth = false },
        discordDialog = ui.discordDialog,
        onDismissDiscordDialog = { ui.discordDialog = null },
        editingPartyServer = ui.editingPartyServer,
        onDismissEditingPartyServer = { ui.editingPartyServer = false },
        sourceAlert = ui.sourceAlert,
        onDismissSourceAlert = { ui.sourceAlert = null },
        scope = scope,
        context = context,
    )

    BitChordAuraOverlays(
        hazeState = hazeState,
        playerSong = player.song,
        isPlaying = player.isPlaying,
        playerQueue = player.queue,
        dailyHighlights = dailyHighlights,
        showSleepTimer = ui.showSleepTimer,
        onDismissSleepTimer = { ui.showSleepTimer = false },
        showAuraChat = ui.showAuraChat,
        onDismissAuraChat = { ui.showAuraChat = false },
        showAuraRadar = ui.showAuraRadar,
        onDismissAuraRadar = { ui.showAuraRadar = false },
        showAuraKaraoke = ui.showAuraKaraoke,
        onDismissAuraKaraoke = { ui.showAuraKaraoke = false },
        showAuraDj = ui.showAuraDj,
        onDismissAuraDj = { ui.showAuraDj = false },
        togglePlayPause = togglePlayPause,
        playFrom = playFrom,
        addToQueue = addToQueue,
        onOpenEq = { ui.showEqualizer = true },
        onOpenParty = { ui.showListenTogether = true },
        onOpenSleepTimer = { ui.showSleepTimer = true },
        onOpenReplay = { ui.showReplay = true },
        onOpenRadar = { ui.showAuraRadar = true },
    )

    BitChordVoiceOverlay(voiceBridge)

    QueueActionNoticeHost(
        notice = queueNotice,
        onDismiss = onDismissQueueNotice,
        modifier = Modifier.align(Alignment.TopCenter),
    )

    VoiceConfirmationPillHost(
        notice = voiceConfirmationBanner,
        onDismiss = { id -> AuraVoiceExecutor.clearConfirmation(id) },
        modifier = Modifier.align(Alignment.TopCenter),
    )
}

/** Duration of the smooth scroll-to-top animation in milliseconds. */
private const val SCROLL_TO_TOP_DURATION_MS = 550

/** Number of items above which we treat a list as "far" and do a bounded jump near the top. */
private const val FAR_LIST_THRESHOLD = 15

private suspend fun LazyListState.scrollToTopEased() {
    val firstIndex = this.firstVisibleItemIndex
    val scrollOffset = this.firstVisibleItemScrollOffset
    if (firstIndex == 0 && scrollOffset == 0) return

    val visibleItems = this.layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) {
        this.scrollToItem(0)
        return
    }
    val avgHeight = visibleItems.sumOf { it.size } / visibleItems.size.toFloat()
    val estimatedDistance = avgHeight * firstIndex + scrollOffset

    if (firstIndex > FAR_LIST_THRESHOLD) {
        val targetIndex = (firstIndex - FAR_LIST_THRESHOLD).coerceAtLeast(0)
        this.scrollToItem(targetIndex)
        kotlinx.coroutines.delay(16L)
        val remainingOffset = this.firstVisibleItemScrollOffset +
            (visibleItems.getOrNull(0)?.size?.toFloat() ?: 0f)
        if (remainingOffset > 0) {
            this.animateScrollBy(
                value = -remainingOffset,
                animationSpec = tween(SCROLL_TO_TOP_DURATION_MS, easing = FastOutSlowInEasing),
            )
        }
    } else {
        if (estimatedDistance > 0) {
            this.animateScrollBy(
                value = -estimatedDistance,
                animationSpec = tween(SCROLL_TO_TOP_DURATION_MS, easing = FastOutSlowInEasing),
            )
        }
    }
    if (this.firstVisibleItemIndex != 0 || this.firstVisibleItemScrollOffset != 0) {
        this.animateScrollToItem(0)
    }
}

@Composable
private fun rememberLocalPlaylistShelfItems(
    localPlaylists: List<com.music.bitchord.data.spotify.LocalPlaylist>,
): List<ShelfItem> {
    val countSubtitles = localPlaylists.map { stringResource(R.string.local_playlist_subtitle, it.songs.size) }
    return remember(localPlaylists, countSubtitles) {
        localPlaylists.mapIndexed { index, playlist ->
            ShelfItem(
                title = playlist.title,
                subtitle = countSubtitles[index],
                thumbnailUrl = playlist.songs.firstOrNull { !it.thumbnailUrl.isNullOrBlank() }?.thumbnailUrl,
                videoId = null,
                browseId = playlist.browseId,
            )
        }
    }
}
