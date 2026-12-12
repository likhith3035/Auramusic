package com.music.bitchord.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.bitchord.BuildConfig
import com.music.bitchord.data.telemetry.AnalyticsConfigSource
import com.music.bitchord.data.telemetry.AnalyticsConnectionStatus
import com.music.bitchord.data.telemetry.AuraAnalytics
import com.music.bitchord.data.telemetry.AuraTelemetryClient
import com.music.bitchord.data.telemetry.AuraTelemetryRepository
import com.music.bitchord.data.telemetry.DailyHistoryItem
import com.music.bitchord.data.telemetry.ExperienceRatingEntry
import com.music.bitchord.data.telemetry.GitHubDownloadsSummary
import com.music.bitchord.data.telemetry.ListenerNameEntry
import com.music.bitchord.data.telemetry.LiveNetworkPulse
import com.music.bitchord.data.telemetry.PostHogInsightsSnapshot
import com.music.bitchord.data.telemetry.TelemetryStats
import com.music.bitchord.ui.components.InstallSourceCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraTelemetryPulseSheet(
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val analyticsStatus by AuraAnalytics.status.collectAsStateWithLifecycle()

    var stats by remember { mutableStateOf<TelemetryStats?>(null) }
    var livePulse by remember { mutableStateOf<LiveNetworkPulse?>(null) }
    var livePulseError by remember { mutableStateOf<String?>(null) }
    var githubDownloads by remember { mutableStateOf<GitHubDownloadsSummary?>(null) }
    var githubDownloadsError by remember { mutableStateOf<String?>(null) }
    var insightsSnapshot by remember { mutableStateOf<PostHogInsightsSnapshot?>(null) }
    var insightsError by remember { mutableStateOf<String?>(null) }
    var ratingEntries by remember { mutableStateOf<List<ExperienceRatingEntry>>(emptyList()) }
    var listenerEntries by remember { mutableStateOf<List<ListenerNameEntry>>(emptyList()) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Analytics, 2=Community, 3=Studio & Config
    var showDevKeysSection by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(true) }
    var loadingSeconds by remember { mutableStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isPinging by remember { mutableStateOf(false) }
    var pingNotice by remember { mutableStateOf<String?>(null) }
    var reportCopiedNotice by remember { mutableStateOf<String?>(null) }

    val onlineCountAnim = remember { Animatable(0f) }
    val downloadCountAnim = remember { Animatable(0f) }
    val activeCountAnim = remember { Animatable(0f) }
    val allTimeCountAnim = remember { Animatable(0f) }

    LaunchedEffect(isLoading) {
        if (isLoading) {
            loadingSeconds = 0
            while (isActive && isLoading) {
                delay(1000)
                loadingSeconds++
            }
        }
    }

    var communityLoaded by remember { mutableStateOf(false) }

    fun refreshStats(forceGitHubRefresh: Boolean = false, includeCommunity: Boolean = selectedTab == 2) {
        coroutineScope.launch {
            isLoading = true
            errorMessage = null
            livePulseError = null
            githubDownloadsError = null
            insightsError = null

            coroutineScope {
                val repoDeferred = async { AuraTelemetryRepository.fetchDashboardSnapshot(forceRefresh = forceGitHubRefresh) }
                val insightsDeferred = if (analyticsStatus.hasReadKey) {
                    async { AuraAnalytics.fetchInsightsDashboard() }
                } else null
                val ratingsDeferred = if (analyticsStatus.hasReadKey && includeCommunity) {
                    async { AuraAnalytics.fetchExperienceRatings(limit = 80) }
                } else null
                val listenersDeferred = if (analyticsStatus.hasReadKey && includeCommunity) {
                    async { AuraAnalytics.fetchRecentListenerNames(limit = 60) }
                } else null

                val snapshot = repoDeferred.await()
                insightsDeferred?.await()?.fold(
                    onSuccess = { insightsSnapshot = it },
                    onFailure = { insightsError = it.message },
                )
                if (includeCommunity) {
                    ratingsDeferred?.await()?.onSuccess {
                        ratingEntries = it
                        communityLoaded = true
                    }
                    listenersDeferred?.await()?.onSuccess {
                        listenerEntries = it
                        communityLoaded = true
                    }
                }

                isLoading = false

                snapshot.livePulseResult.fold(
                    onSuccess = { live ->
                        livePulse = live
                        launch {
                            onlineCountAnim.snapTo(0f)
                            onlineCountAnim.animateTo(live.onlineNow.toFloat(), tween(700))
                        }
                    },
                    onFailure = { err ->
                        livePulseError = err.message ?: "Presence unreachable"
                    },
                )

                snapshot.githubDownloadsResult.fold(
                    onSuccess = { dl ->
                        githubDownloads = dl
                        launch {
                            downloadCountAnim.snapTo(0f)
                            downloadCountAnim.animateTo(dl.totalDownloads.toFloat(), tween(800))
                        }
                    },
                    onFailure = { err ->
                        githubDownloadsError = err.message ?: "GitHub API unavailable"
                    },
                )

                snapshot.dailyHeartbeatResult.fold(
                    onSuccess = { res ->
                        stats = res
                        launch {
                            activeCountAnim.snapTo(0f)
                            activeCountAnim.animateTo(res.activeToday.toFloat(), tween(800))
                        }
                        launch {
                            allTimeCountAnim.snapTo(0f)
                            allTimeCountAnim.animateTo(res.allTimeDevices.toFloat(), tween(900))
                        }
                    },
                    onFailure = { err ->
                        errorMessage = err.message ?: "Could not connect to Render daily stats"
                    },
                )
            }
        }
    }

    LaunchedEffect(analyticsStatus.hasReadKey) {
        refreshStats(forceGitHubRefresh = false, includeCommunity = selectedTab == 2)
    }

    LaunchedEffect(selectedTab, analyticsStatus.hasReadKey) {
        if (selectedTab == 2 && analyticsStatus.hasReadKey && !communityLoaded) {
            coroutineScope {
                val r = async { AuraAnalytics.fetchExperienceRatings(limit = 80) }
                val l = async { AuraAnalytics.fetchRecentListenerNames(limit = 60) }
                r.await().onSuccess { ratingEntries = it }
                l.await().onSuccess { listenerEntries = it }
                communityLoaded = true
            }
        }
    }

    val dedupedRatings = remember(ratingEntries) {
        ratingEntries.distinctBy { it.distinctIdShort.ifBlank { "${it.listenerName}:${it.timestampIso}" } }
    }
    val avgRating = remember(dedupedRatings) {
        if (dedupedRatings.isEmpty()) null else dedupedRatings.sumOf { it.stars }.toDouble() / dedupedRatings.size
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                TelemetryHeader(
                    isLoading = isLoading,
                    onRefresh = { refreshStats(forceGitHubRefresh = true) },
                    onClose = onDismiss,
                )

                Spacer(Modifier.height(10.dp))

                // Sticky Compact KPI Summary Strip
                StickyAdminPulseStrip(
                    livePulse = livePulse,
                    githubDownloads = githubDownloads,
                    insights = insightsSnapshot,
                    avgRating = avgRating,
                )

                Spacer(Modifier.height(10.dp))

                AdminHealthAlertStrip(
                    analyticsStatus = analyticsStatus,
                    stats = stats,
                    ratings = dedupedRatings,
                    onInspectRatings = { selectedTab = 2 },
                )

                Spacer(Modifier.height(12.dp))

                // 4 Focused Admin Tabs
                val tabItems = listOf(
                    0 to "Overview",
                    1 to "Charts & Heatmaps",
                    2 to if (listenerEntries.isNotEmpty()) "Users (${listenerEntries.size})" else "Users",
                    3 to "Studio & Keys",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabItems.forEach { (idx, title) ->
                        val active = selectedTab == idx
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedTab = idx },
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                val shareStats = stats ?: TelemetryStats(
                    activeToday = livePulse?.onlineNow ?: 0,
                    allTimeDevices = 0,
                    versions = insightsSnapshot?.versionBreakdown.orEmpty(),
                    platforms = insightsSnapshot?.platformBreakdown?.takeIf { it.isNotEmpty() } ?: buildMap {
                        livePulse?.let {
                            put("Android", it.androidOnline)
                            put("Desktop", it.pcOnline)
                        }
                    },
                    dailyHistory = emptyList(),
                    latencyMs = livePulse?.latencyMs ?: 0L,
                    isOnline = livePulse != null || githubDownloads != null || insightsSnapshot != null,
                )

                when (selectedTab) {
                    0 -> {
                        ServerStatusRibbon(
                            stats = stats,
                            livePulse = livePulse,
                            githubDownloads = githubDownloads,
                            isLoading = isLoading,
                            loadingSeconds = loadingSeconds,
                            errorMessage = errorMessage,
                        )
                        Spacer(Modifier.height(14.dp))

                        // Hero Row 1: Online Now + GitHub Downloads
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val live = livePulse
                            BentoStatCard(
                                modifier = Modifier.weight(1f),
                                title = "ONLINE NOW",
                                value = if (live != null) onlineCountAnim.value.roundToInt().toString() else "--",
                                subtitle = when {
                                    live != null -> "${live.androidOnline} Android · ${live.pcOnline} PC"
                                    livePulseError != null -> "Presence offline"
                                    else -> "Checking..."
                                },
                                tag = if (live != null) "LIVE" else "...",
                                tagColor = if (live != null) Color(0xFF10B981) else Color(0xFFF59E0B),
                                accentColor = Color(0xFF10B981),
                            )

                            val dl = githubDownloads
                            BentoStatCard(
                                modifier = Modifier.weight(1f),
                                title = "DOWNLOADS",
                                value = if (dl != null) downloadCountAnim.value.roundToInt().toString() else "--",
                                subtitle = when {
                                    dl != null -> "${dl.androidDownloads} APK · ${dl.desktopDownloads} PC"
                                    githubDownloadsError != null -> "GitHub offline"
                                    else -> "Loading..."
                                },
                                tag = "GITHUB",
                                tagColor = Color(0xFF8B5CF6),
                                accentColor = Color(0xFF8B5CF6),
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Hero Row 2: Permanent PostHog MAU/Plays or Render Fallback
                        val ph = insightsSnapshot
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            BentoStatCard(
                                modifier = Modifier.weight(1f),
                                title = if (ph != null) "30D ACTIVE (MAU)" else "ACTIVE TODAY",
                                value = ph?.mau?.toString() ?: if (stats != null) activeCountAnim.value.roundToInt().toString() else "--",
                                subtitle = if (ph != null) "${ph.dau} today · ${ph.wau} this week" else "Render daily heartbeats",
                                tag = if (ph != null) "${ph.stickinessPct}% STICKY" else "DAU",
                                tagColor = Color(0xFF38BDF8),
                                accentColor = Color(0xFF38BDF8),
                            )
                            BentoStatCard(
                                modifier = Modifier.weight(1f),
                                title = if (ph != null) "PLAYS (30D)" else "RENDER DEVICES",
                                value = ph?.plays30d?.toString() ?: if (stats != null) allTimeCountAnim.value.roundToInt().toString() else "--",
                                subtitle = if (ph != null) "${ph.plays7d} 7D · ${ph.downloads30d} offline DL" else "Since last restart",
                                tag = if (ph != null) "POSTHOG" else "RENDER",
                                tagColor = Color(0xFFE11D48),
                                accentColor = Color(0xFFE11D48),
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        ReleaseAdoptionOverviewCard(
                            downloads = githubDownloads,
                            livePulse = livePulse,
                            versions = insightsSnapshot?.versionBreakdown?.takeIf { it.isNotEmpty() }
                                ?: stats?.versions.orEmpty(),
                        )

                        Spacer(Modifier.height(14.dp))

                        MilestoneProgressCard(
                            githubDownloads = githubDownloads,
                            insights = insightsSnapshot,
                            onOpenStudio = { selectedTab = 3 },
                        )

                        Spacer(Modifier.height(14.dp))

                        InteractiveInsightsTrendCard(
                            dailySeries = insightsSnapshot?.dailySeries30d.orEmpty(),
                            renderFallback = stats?.dailyHistory.orEmpty(),
                        )

                        if (githubDownloads != null || livePulse != null) {
                            Spacer(Modifier.height(14.dp))
                            ReleasesAndJamCard(
                                downloads = githubDownloads,
                                downloadsError = githubDownloadsError,
                                livePulse = livePulse,
                            )
                        }
                    }

                    1 -> {
                        if (!analyticsStatus.hasReadKey) {
                            PostHogReadPromptBanner(onOpenKeys = { selectedTab = 3 })
                            Spacer(Modifier.height(12.dp))
                        } else if (insightsError != null && insightsSnapshot == null) {
                            Text(
                                text = "PostHog insights note: $insightsError",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        PeakHoursHeatmapCard(
                            matrix7x24 = insightsSnapshot?.peakHeatmap7x24 ?: List(7) { List(24) { 0 } },
                        )
                        Spacer(Modifier.height(14.dp))

                        ActivityContributionHeatmapCard(
                            contribution84d = insightsSnapshot?.contribution84d.orEmpty(),
                        )
                        Spacer(Modifier.height(14.dp))

                        AppZoneDensityHeatmapCard(
                            topFeatures = insightsSnapshot?.topFeatures.orEmpty(),
                        )
                        Spacer(Modifier.height(14.dp))

                        val platformsMap = insightsSnapshot?.platformBreakdown?.takeIf { it.isNotEmpty() }
                            ?: stats?.platforms.orEmpty()
                        DonutBreakdownCard(
                            title = "Platform Split (30D)",
                            items = platformsMap,
                            emptyMessage = "No platform data loaded yet.",
                        )
                        Spacer(Modifier.height(14.dp))

                        DonutBreakdownCard(
                            title = "Where Users Found AuraMusic",
                            items = insightsSnapshot?.installSourceBreakdown.orEmpty(),
                            emptyMessage = "Install source donut populates once users pick a source.",
                            labelTransform = ::sourceBadgeName,
                        )
                        Spacer(Modifier.height(14.dp))

                        val versionMap = insightsSnapshot?.versionBreakdown?.takeIf { it.isNotEmpty() }
                            ?: stats?.versions.orEmpty()
                        DonutBreakdownCard(
                            title = "Active App Versions & Formats",
                            items = versionMap,
                            emptyMessage = "Version distribution appears after heartbeats arrive.",
                            labelTransform = { "v$it" },
                        )
                        Spacer(Modifier.height(14.dp))

                        OnboardingFunnelCard(steps = insightsSnapshot?.funnel.orEmpty())
                        Spacer(Modifier.height(14.dp))

                        RetentionCohortGridCard(cohorts = insightsSnapshot?.retentionCohorts.orEmpty())
                        Spacer(Modifier.height(14.dp))

                        HorizontalRankedBarsCard(
                            title = "Top Features & Download Formats",
                            subtitle = "Real PostHog feature_used & track_downloaded counts",
                            items = buildMap {
                                insightsSnapshot?.topFeatures?.forEach { (k, v) -> put(k, v) }
                                insightsSnapshot?.downloadFormats?.forEach { (k, v) -> put("Download: $k", v) }
                            },
                            accentColor = Color(0xFF10B981),
                            emptyMessage = "Feature usage counts populate as users play, open Lyrics, Voice, Automix & Replay.",
                        )
                    }

                    2 -> {
                        RecentListenersCard(
                            status = analyticsStatus,
                            preloadedEntries = listenerEntries,
                            onEntriesLoaded = { listenerEntries = it },
                        )
                        Spacer(Modifier.height(14.dp))

                        ExperienceRatingsCard(
                            status = analyticsStatus,
                            preloadedRatings = ratingEntries,
                            onRatingsLoaded = { ratingEntries = it },
                        )
                    }

                    3 -> {
                        MilestoneCardStudioCard(
                            stats = shareStats,
                            livePulse = livePulse,
                            githubDownloads = githubDownloads,
                            insights = insightsSnapshot,
                            avgRating = avgRating,
                            ratingsCount = dedupedRatings.size,
                        )
                        Spacer(Modifier.height(14.dp))

                        ShareActionsCard(
                            stats = shareStats,
                            isSharing = false,
                            copiedNotice = reportCopiedNotice,
                            onShareCard = {
                                coroutineScope.launch {
                                    TelemetryCardRenderer.shareMilestoneCard(
                                        context = context,
                                        stats = shareStats,
                                        livePulse = livePulse,
                                        githubDownloads = githubDownloads,
                                        insights = insightsSnapshot,
                                    )
                                }
                            },
                            onCopyReport = {
                                val report = buildMarkdownReport(
                                    livePulse = livePulse,
                                    githubDownloads = githubDownloads,
                                    stats = stats,
                                    insights = insightsSnapshot,
                                    avgRating = avgRating,
                                    ratingsCount = dedupedRatings.size,
                                    analyticsStatus = analyticsStatus,
                                )
                                clipboardManager.setText(AnnotatedString(report))
                                reportCopiedNotice = "Full telemetry Markdown report copied!"
                            },
                            onCopyCsv = {
                                val csv = buildCommunityCsv(listenerEntries, ratingEntries)
                                clipboardManager.setText(AnnotatedString(csv))
                                reportCopiedNotice = "Copied CSV (${listenerEntries.size} listeners, ${ratingEntries.size} ratings)!"
                            },
                        )
                        Spacer(Modifier.height(14.dp))

                        WebsiteHealthCheckCard()

                        Spacer(Modifier.height(14.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showDevKeysSection = !showDevKeysSection },
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (showDevKeysSection) "Hide Keys & Diagnostics ▲" else "Developer Keys & Heartbeat Test ▼",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                AnimatedVisibility(visible = showDevKeysSection) {
                                    Column {
                                        Spacer(Modifier.height(12.dp))
                                        PostHogAnalyticsCard(
                                            status = analyticsStatus,
                                            onOpenDashboard = {
                                                val dashboardUrl = analyticsStatus.host
                                                    .replace("us.i.posthog.com", "us.posthog.com")
                                                    .replace("eu.i.posthog.com", "eu.posthog.com")
                                                uriHandler.openUri(dashboardUrl)
                                            },
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        HeartbeatTestCard(
                                            isPinging = isPinging,
                                            pingNotice = pingNotice,
                                            onPingNow = {
                                                coroutineScope.launch {
                                                    isPinging = true
                                                    pingNotice = null
                                                    AuraTelemetryRepository.sendManualHeartbeat(BuildConfig.VERSION_NAME).fold(
                                                        onSuccess = { total ->
                                                            isPinging = false
                                                            pingNotice = "Heartbeat recorded! Active today: $total"
                                                            refreshStats(forceGitHubRefresh = false)
                                                        },
                                                        onFailure = { err ->
                                                            isPinging = false
                                                            pingNotice = "Ping failed: ${err.message}"
                                                        },
                                                    )
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        PrivacyGuaranteeCard()
                    }
                }

                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun StickyAdminPulseStrip(
    livePulse: LiveNetworkPulse?,
    githubDownloads: GitHubDownloadsSummary?,
    insights: PostHogInsightsSnapshot?,
    avgRating: Double?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MiniKpiChip("Live", livePulse?.onlineNow?.toString() ?: "--", Color(0xFF10B981))
        MiniKpiChip("Downloads", githubDownloads?.totalDownloads?.toString() ?: "--", Color(0xFF8B5CF6))
        MiniKpiChip("30D MAU", insights?.mau?.toString() ?: "--", Color(0xFF38BDF8))
        MiniKpiChip("Plays 30D", insights?.plays30d?.toString() ?: "--", Color(0xFFE11D48))
        MiniKpiChip(
            "Rating",
            if (avgRating != null) String.format(Locale.US, "%.1f★", avgRating) else "--",
            Color(0xFFFBBF24),
        )
    }
}

@Composable
private fun MiniKpiChip(label: String, value: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.13f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = color,
            )
        }
    }
}

@Composable
private fun PostHogReadPromptBanner(onOpenKeys: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenKeys),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    ) {
        Text(
            text = "Connect your device-only PostHog Personal Key in Users or Studio & Keys to unlock live Heatmaps, Funnel & 30D Charts.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(12.dp),
            fontSize = 12.sp,
        )
    }
}

private fun buildMarkdownReport(
    livePulse: LiveNetworkPulse?,
    githubDownloads: GitHubDownloadsSummary?,
    stats: TelemetryStats?,
    insights: PostHogInsightsSnapshot?,
    avgRating: Double?,
    ratingsCount: Int,
    analyticsStatus: AnalyticsConnectionStatus,
): String = buildString {
    appendLine("# AuraMusic Telemetry Report")
    appendLine("- Date: ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}")
    livePulse?.let {
        appendLine("- Online Now: ${it.onlineNow} (${it.androidOnline} Android, ${it.pcOnline} PC)")
        appendLine("- Active Jam Parties: ${it.activeParties} (${it.partyMembers} members)")
    }
    githubDownloads?.let {
        appendLine("- GitHub Release Downloads: ${it.totalDownloads} (${it.androidDownloads} APK, ${it.desktopDownloads} PC)")
        it.latestTag?.let { tag ->
            appendLine("- Latest Release ($tag): ${it.latestReleaseDownloads} downloads")
        }
    }
    insights?.let {
        appendLine("- PostHog DAU / WAU / MAU: ${it.dau} / ${it.wau} / ${it.mau} (${it.stickinessPct}% stickiness)")
        appendLine("- Plays (30D): ${it.plays30d} · Offline Downloads (30D): ${it.downloads30d}")
    }
    if (avgRating != null && ratingsCount > 0) {
        appendLine("- Community Rating: ${String.format(Locale.US, "%.1f", avgRating)}★ ($ratingsCount reviews)")
    }
    if (stats != null) {
        stats.let {
            appendLine("- Render Active Today: ${it.activeToday} · Recorded: ${it.allTimeDevices}")
        }
    }
    appendLine("- PostHog Cloud Analytics: ${if (analyticsStatus.isConfigured) "Connected (${analyticsStatus.host})" else "Not Configured"}")
}

private fun csvEscape(value: String): String {
    val clean = value.replace("\r\n", " ").replace('\n', ' ')
    return if (clean.contains(',') || clean.contains('"')) {
        "\"${clean.replace("\"", "\"\"")}\""
    } else {
        clean
    }
}

private fun buildCommunityCsv(
    listeners: List<ListenerNameEntry>,
    ratings: List<ExperienceRatingEntry>,
): String = buildString {
    appendLine("type,name,stars,comment,install_source,platform,app_version,android_sdk,device_short,timestamp")
    listeners.forEach { e ->
        appendLine(
            listOf(
                "listener",
                csvEscape(e.name),
                "",
                "",
                csvEscape(e.installSource),
                csvEscape(e.platform),
                csvEscape(e.appVersion),
                "",
                csvEscape(e.distinctIdShort),
                csvEscape(e.timestampIso),
            ).joinToString(","),
        )
    }
    ratings.forEach { r ->
        appendLine(
            listOf(
                "rating",
                csvEscape(r.listenerName),
                r.stars.toString(),
                csvEscape(r.comment),
                csvEscape(r.installSource),
                csvEscape(r.platform),
                csvEscape(r.appVersion),
                r.androidSdk?.toString().orEmpty(),
                csvEscape(r.distinctIdShort),
                csvEscape(r.timestampIso),
            ).joinToString(","),
        )
    }
}

@Composable
private fun TelemetryHeader(
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition()
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Live Telemetry & Active Users",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Real-time anonymous telemetry · Render Cloud",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        IconButton(
            onClick = onRefresh,
            enabled = !isLoading,
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Refresh",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = if (isLoading) Modifier.rotate(rotation) else Modifier,
            )
        }

        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ServerStatusRibbon(
    stats: TelemetryStats?,
    livePulse: LiveNetworkPulse?,
    githubDownloads: GitHubDownloadsSummary?,
    isLoading: Boolean,
    loadingSeconds: Int,
    errorMessage: String?,
) {
    val hasAnyOnline = livePulse != null || githubDownloads != null || stats != null
    val isWaking = isLoading && loadingSeconds >= 3 && !hasAnyOnline

    val ribbonBg = when {
        isWaking -> Color(0xFFF59E0B).copy(alpha = 0.14f)
        isLoading && !hasAnyOnline -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        hasAnyOnline -> Color(0xFF10B981).copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
    }

    val borderColor = when {
        isWaking -> Color(0xFFF59E0B).copy(alpha = 0.40f)
        isLoading && !hasAnyOnline -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        hasAnyOnline -> Color(0xFF10B981).copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ribbonBg,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isWaking -> Color(0xFFF59E0B)
                                isLoading && !hasAnyOnline -> Color(0xFFFBBF24)
                                hasAnyOnline -> Color(0xFF10B981)
                                else -> MaterialTheme.colorScheme.error
                            },
                        ),
                )

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val connectedSources = buildList {
                        if (livePulse != null) add("Presence")
                        if (githubDownloads != null) add("GitHub")
                        if (stats != null) add("Render")
                    }
                    Text(
                        text = when {
                            isWaking -> "Waking Render Free Tier (~25s)..."
                            isLoading && !hasAnyOnline -> "Fetching live telemetry sources..."
                            connectedSources.isNotEmpty() -> "LIVE · ${connectedSources.joinToString(" + ")}"
                            else -> "All telemetry sources offline"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isWaking -> Color(0xFFF59E0B)
                            isLoading && !hasAnyOnline -> Color(0xFFFBBF24)
                            connectedSources.isNotEmpty() -> Color(0xFF10B981)
                            else -> MaterialTheme.colorScheme.error
                        },
                    )
                    if (isWaking) {
                        Text(
                            text = "Render containers sleep after 15m idle ($loadingSeconds s elapsed)...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    } else if (errorMessage != null) {
                        Text(
                            text = "Render stats note: $errorMessage",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }
                }

                val latencyMs = livePulse?.latencyMs ?: stats?.latencyMs
                if (latencyMs != null && latencyMs > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = if (latencyMs < 500) Color(0xFF10B981) else Color(0xFFFBBF24),
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "$latencyMs ms",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }

            if (isWaking) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape),
                    color = Color(0xFFF59E0B),
                    trackColor = Color(0xFFF59E0B).copy(alpha = 0.2f),
                )
            }
        }
    }
}

@Composable
private fun ReleasesAndJamCard(
    downloads: GitHubDownloadsSummary?,
    downloadsError: String?,
    livePulse: LiveNetworkPulse?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = Color(0xFF8B5CF6),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "GitHub Release Downloads",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (livePulse != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "${livePulse.activeParties} Jam Rooms · ${livePulse.partyMembers} Users",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF10B981),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            fontSize = 10.sp,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (downloads == null) {
                Text(
                    text = downloadsError ?: "Could not load GitHub Release asset counts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (downloads.releases.isEmpty()) {
                Text(
                    text = "No published GitHub releases found.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val total = downloads.totalDownloads.coerceAtLeast(1L)
                for (rel in downloads.releases.take(5)) {
                    val pct = (rel.totalDownloads.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = rel.tagName.ifBlank { rel.name },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${rel.totalDownloads} (${rel.androidDownloads} APK · ${rel.desktopDownloads} PC)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = Color(0xFF8B5CF6),
                            trackColor = MaterialTheme.colorScheme.surface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostHogAnalyticsCard(
    status: AnalyticsConnectionStatus,
    onOpenDashboard: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var showEditor by remember { mutableStateOf(false) }
    var keyInput by remember { mutableStateOf("") }
    var hostInput by remember(status.host) { mutableStateOf(status.host) }
    var isVerifying by remember { mutableStateOf(false) }
    var verifyMessage by remember { mutableStateOf<String?>(null) }
    var verifyError by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(
            1.dp,
            if (status.isConfigured) {
                Color(0xFF10B981).copy(alpha = 0.35f)
            } else {
                Color(0xFFF59E0B).copy(alpha = 0.35f)
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = if (status.isConfigured) Color(0xFF10B981) else Color(0xFFF59E0B),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "PostHog Cloud Analytics ($0)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = (if (status.isConfigured) Color(0xFF10B981) else Color(0xFFF59E0B)).copy(alpha = 0.15f),
                ) {
                    Text(
                        text = if (status.isConfigured) "ACTIVE" else "SETUP NEEDED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (status.isConfigured) Color(0xFF10B981) else Color(0xFFF59E0B),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (status.isConfigured) {
                val sourceLabel = when (status.source) {
                    AnalyticsConfigSource.BUILD_CONFIG -> "Bundled in release build"
                    AnalyticsConfigSource.RUNTIME_OVERRIDE -> "Device key override"
                    AnalyticsConfigSource.NONE -> "Not configured"
                }
                Text(
                    text = "$sourceLabel · Key ${status.maskedKey} · Host ${status.host}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "This device: ${status.sentThisSession} sent this session · ${status.queuedEvents} queued on disk" +
                        (status.lastHttpCode?.let { " · Last HTTP $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
                status.lastError?.let { err ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Last delivery error: $err",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.sp,
                    )
                }
            } else {
                Text(
                    text = "Not tracking events yet (no dummy data). Create a free project on posthog.com (1M events/mo, no card), copy your phc_... Project API key into local.properties / GitHub Secrets for all users, or test it on this device below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { showEditor = !showEditor },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = if (showEditor) "Hide Key Setup" else if (status.isConfigured) "Test / Edit Key" else "Paste & Verify Key",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onOpenDashboard,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Open PostHog",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            AnimatedVisibility(visible = showEditor) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("PostHog Project API Key (phc_...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text("PostHog Host (us.i.posthog.com or eu.i.posthog.com)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    isVerifying = true
                                    verifyMessage = null
                                    AuraAnalytics.saveAndVerifyConfig(keyInput, hostInput).fold(
                                        onSuccess = { code ->
                                            isVerifying = false
                                            verifyError = false
                                            verifyMessage = "Verified live with PostHog (HTTP $code)! Saved on this device."
                                            keyInput = ""
                                        },
                                        onFailure = { err ->
                                            isVerifying = false
                                            verifyError = true
                                            verifyMessage = err.message ?: "Verification failed"
                                        },
                                    )
                                }
                            },
                            enabled = !isVerifying && keyInput.isNotBlank(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            if (isVerifying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Testing...", fontSize = 12.sp)
                            } else {
                                Text("Verify & Save", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (status.source == AnalyticsConfigSource.RUNTIME_OVERRIDE) {
                            TextButton(
                                onClick = {
                                    AuraAnalytics.clearRuntimeConfig()
                                    verifyMessage = "Cleared device override."
                                    verifyError = false
                                },
                            ) {
                                Text("Reset", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    verifyMessage?.let { msg ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (verifyError) MaterialTheme.colorScheme.error else Color(0xFF10B981),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentListenersCard(
    status: AnalyticsConnectionStatus,
    preloadedEntries: List<ListenerNameEntry> = emptyList(),
    onEntriesLoaded: (List<ListenerNameEntry>) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var entries by remember(preloadedEntries) { mutableStateOf(preloadedEntries) }
    var searchQuery by remember { mutableStateOf("") }
    var platformFilter by remember { mutableStateOf("All") }
    var showAll by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var showReadKeyEditor by remember { mutableStateOf(!status.hasReadKey) }
    var personalKeyInput by remember { mutableStateOf("") }
    var projectIdInput by remember(status.readProjectId) { mutableStateOf(status.readProjectId) }
    var isSaving by remember { mutableStateOf(false) }
    var setupMessage by remember { mutableStateOf<String?>(null) }
    var setupError by remember { mutableStateOf(false) }

    fun refreshNames() {
        if (!status.hasReadKey) return
        scope.launch {
            isLoading = true
            loadError = null
            AuraAnalytics.fetchRecentListenerNames(limit = 60).fold(
                onSuccess = { list ->
                    entries = list
                    onEntriesLoaded(list)
                    isLoading = false
                },
                onFailure = { err ->
                    isLoading = false
                    loadError = err.message ?: "Could not load listener names"
                },
            )
        }
    }

    LaunchedEffect(status.hasReadKey) {
        if (status.hasReadKey) {
            showReadKeyEditor = false
            if (entries.isEmpty()) refreshNames()
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(
            1.dp,
            if (status.hasReadKey) {
                Color(0xFF38BDF8).copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = if (status.hasReadKey) Color(0xFF38BDF8) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Listener Names & Time",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = (if (status.hasReadKey) Color(0xFF10B981) else Color(0xFFF59E0B)).copy(alpha = 0.15f),
                    ) {
                        Text(
                            text = if (status.hasReadKey) "${entries.size} FOUND" else "ADMIN KEY",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (status.hasReadKey) Color(0xFF10B981) else Color(0xFFF59E0B),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                        )
                    }
                    if (status.hasReadKey) {
                        IconButton(
                            onClick = { refreshNames() },
                            enabled = !isLoading,
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh listener names",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (status.hasReadKey) {
                Text(
                    text = "Project ${status.readProjectId} · Device read key ${status.readKeyMasked}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
                Spacer(Modifier.height(10.dp))

                when {
                    isLoading && entries.isEmpty() -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    loadError != null -> {
                        Text(
                            text = loadError ?: "Query error",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp,
                        )
                    }
                    entries.isEmpty() -> {
                        Text(
                            text = "No entered listener names in the last 30 days yet. New installs entering a name will appear here with timestamps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }
                    else -> {
                        val dedupedSources = entries
                            .distinctBy { it.distinctIdShort.ifBlank { it.name } }
                            .mapNotNull { it.installSource.takeIf { s -> s.isNotBlank() } }
                            .groupingBy { it }
                            .eachCount()
                            .entries
                            .sortedByDescending { it.value }
                        if (dedupedSources.isNotEmpty()) {
                            InstallSourceSummaryPills(dedupedSources)
                            Spacer(Modifier.height(10.dp))
                        }

                        // Search & Platform Filter Controls
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search name, source or device #...", fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf("All", "Android", "Desktop").forEach { plat ->
                                val active = platformFilter == plat
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (active) Color(0xFF38BDF8).copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                    border = BorderStroke(0.6.dp, if (active) Color(0xFF38BDF8) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { platformFilter = plat },
                                ) {
                                    Text(
                                        text = plat,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) Color(0xFF38BDF8) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        val q = searchQuery.trim().lowercase(Locale.ROOT)
                        val visibleEntries = remember(entries, q, platformFilter) {
                            entries.filter { e ->
                                val matchesPlat = platformFilter == "All" || e.platform.contains(platformFilter, ignoreCase = true)
                                val matchesQuery = q.isBlank() ||
                                    e.name.lowercase(Locale.ROOT).contains(q) ||
                                    e.distinctIdShort.lowercase(Locale.ROOT).contains(q) ||
                                    e.installSource.lowercase(Locale.ROOT).contains(q)
                                matchesPlat && matchesQuery
                            }
                        }

                        if (visibleEntries.isEmpty()) {
                            Text(
                                text = "No listeners match \"$searchQuery\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                            )
                        } else {
                            val shown = if (showAll) visibleEntries else visibleEntries.take(15)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                shown.forEach { entry ->
                                    ListenerNameRow(entry = entry)
                                }
                            }
                            if (visibleEntries.size > 15) {
                                Spacer(Modifier.height(6.dp))
                                TextButton(
                                    onClick = { showAll = !showAll },
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                ) {
                                    Text(
                                        text = if (showAll) "Show Top 15 ▲" else "Show All (${visibleEntries.size}) ▼",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { showReadKeyEditor = !showReadKeyEditor },
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Text(
                        text = if (showReadKeyEditor) "Hide Device Key" else "Manage Device Read Key",
                        fontSize = 11.sp,
                    )
                }
            } else {
                Text(
                    text = "Public builds never ship a read key. Paste a PostHog Personal API Key (phx_..., query:read) strictly on this admin device to view names + exact timestamps right inside AuraMusic.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }

            AnimatedVisibility(visible = showReadKeyEditor) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = personalKeyInput,
                        onValueChange = { personalKeyInput = it },
                        label = { Text("PostHog Personal Key (phx_...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = projectIdInput,
                        onValueChange = { projectIdInput = it },
                        label = { Text("Project ID (optional — auto-detected)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                scope.launch {
                                    isSaving = true
                                    setupMessage = null
                                    AuraAnalytics.saveAndVerifyReadConfig(
                                        personalKey = personalKeyInput,
                                        host = status.host,
                                        projectIdOverride = projectIdInput,
                                    ).fold(
                                        onSuccess = { pid ->
                                            isSaving = false
                                            setupError = false
                                            setupMessage = "Connected to Project $pid on this device."
                                            personalKeyInput = ""
                                            refreshNames()
                                        },
                                        onFailure = { err ->
                                            isSaving = false
                                            setupError = true
                                            setupMessage = err.message ?: "Verification failed"
                                        },
                                    )
                                }
                            },
                            enabled = !isSaving && personalKeyInput.isNotBlank(),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = if (isSaving) "Verifying..." else "Connect Read Feed",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (status.hasReadKey) {
                            TextButton(
                                onClick = {
                                    AuraAnalytics.clearReadConfig()
                                    entries = emptyList()
                                    setupError = false
                                    setupMessage = "Removed local read key."
                                },
                            ) {
                                Text("Clear", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }

                    setupMessage?.let { msg ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (setupError) MaterialTheme.colorScheme.error else Color(0xFF10B981),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListenerNameRow(entry: ListenerNameEntry) {
    val formattedTime = remember(entry.timestampIso) {
        formatIsoTimestampLocal(entry.timestampIso)
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF38BDF8).copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = entry.name.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF38BDF8),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (entry.installSource.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF38BDF8).copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = InstallSourceCatalog.shortBadgeFor(entry.installSource),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF38BDF8),
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                Text(
                    text = "${entry.platform} · v${entry.appVersion} · #${entry.distinctIdShort}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                )
            }
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                textAlign = TextAlign.End,
            )
        }
    }
}

private fun formatIsoTimestampLocal(iso: String): String {
    if (iso.isBlank()) return "—"
    return try {
        val instant = java.time.Instant.parse(iso)
        val formatter = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        formatter.format(Date.from(instant))
    } catch (_: Exception) {
        iso.take(16).replace('T', ' ')
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstallSourceSummaryPills(
    counts: List<Map.Entry<String, Int>>,
) {
    val total = counts.sumOf { it.value }.coerceAtLeast(1)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        counts.forEach { (sourceId, count) ->
            val pct = ((count * 100f) / total).roundToInt()
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFF38BDF8).copy(alpha = 0.12f),
                border = BorderStroke(0.6.dp, Color(0xFF38BDF8).copy(alpha = 0.28f)),
            ) {
                Text(
                    text = "${InstallSourceCatalog.shortBadgeFor(sourceId)}: $count ($pct%)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF38BDF8),
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExperienceRatingsCard(
    status: AnalyticsConnectionStatus,
    preloadedRatings: List<ExperienceRatingEntry> = emptyList(),
    onRatingsLoaded: (List<ExperienceRatingEntry>) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var ratings by remember(preloadedRatings) { mutableStateOf(preloadedRatings) }
    var isLoading by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var filterMode by remember { mutableIntStateOf(0) } // 0=All, 1=5★, 2=Comments, 3=Issues <=3★
    var searchQuery by remember { mutableStateOf("") }
    var showAll by remember { mutableStateOf(false) }

    fun refreshRatings() {
        if (!status.hasReadKey) return
        scope.launch {
            isLoading = true
            loadError = null
            AuraAnalytics.fetchExperienceRatings(limit = 80).fold(
                onSuccess = { list ->
                    ratings = list
                    onRatingsLoaded(list)
                    isLoading = false
                },
                onFailure = { err ->
                    isLoading = false
                    loadError = err.message ?: "Could not load ratings"
                },
            )
        }
    }

    LaunchedEffect(status.hasReadKey) {
        if (status.hasReadKey && ratings.isEmpty()) refreshRatings()
    }

    val deduped = remember(ratings) {
        ratings.distinctBy { it.distinctIdShort.ifBlank { "${it.listenerName}:${it.timestampIso}" } }
    }
    val avgStars = remember(deduped) {
        if (deduped.isEmpty()) 0.0 else deduped.sumOf { it.stars }.toDouble() / deduped.size
    }
    val filtered = remember(ratings, filterMode, searchQuery) {
        val base = when (filterMode) {
            1 -> ratings.filter { it.stars == 5 }
            2 -> ratings.filter { it.comment.isNotBlank() }
            3 -> ratings.filter { it.stars <= 3 }
            else -> ratings
        }
        val q = searchQuery.trim()
        if (q.isEmpty()) base else base.filter { entry ->
            entry.listenerName.contains(q, ignoreCase = true) ||
                entry.comment.contains(q, ignoreCase = true) ||
                entry.installSource.contains(q, ignoreCase = true) ||
                entry.appVersion.contains(q, ignoreCase = true)
        }
    }

    val gold = Color(0xFFFBBF24)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(
            1.dp,
            if (status.hasReadKey) gold.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = gold,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "User Ratings & Feedback",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (deduped.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = gold.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f ★ (%d)", avgStars, deduped.size),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = gold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                            )
                        }
                    }
                    if (status.hasReadKey) {
                        IconButton(
                            onClick = { refreshRatings() },
                            enabled = !isLoading,
                            modifier = Modifier.size(30.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh ratings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (!status.hasReadKey) {
                Text(
                    text = "Add your PostHog Personal Read Key above to view 1–5★ user experience ratings, comments, and install sources here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Search comments, listener, version...",
                            fontSize = 12.sp,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(24.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear",
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        0 to "All (${ratings.size})",
                        1 to "5★",
                        2 to "With Comments",
                        3 to "Issues ≤3★",
                    ).forEach { (idx, label) ->
                        val active = filterMode == idx
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) gold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                            border = BorderStroke(0.6.dp, if (active) gold else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { filterMode = idx },
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                if (deduped.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    RatingDistributionHistogram(ratings = deduped)
                }

                Spacer(Modifier.height(10.dp))

                when {
                    isLoading && ratings.isEmpty() -> {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    loadError != null -> {
                        Text(
                            text = loadError ?: "Query error",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp,
                        )
                    }
                    filtered.isEmpty() -> {
                        Text(
                            text = if (ratings.isEmpty()) "No user ratings submitted yet." else "No ratings match this filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }
                    else -> {
                        val shownRatings = if (showAll) filtered else filtered.take(15)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            shownRatings.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Text(
                                                    text = entry.listenerName.ifBlank { "Listener #${entry.distinctIdShort}" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (entry.installSource.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = Color(0xFF38BDF8).copy(alpha = 0.14f),
                                                    ) {
                                                        Text(
                                                            text = InstallSourceCatalog.shortBadgeFor(entry.installSource),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color(0xFF38BDF8),
                                                            fontSize = 9.sp,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "★".repeat(entry.stars) + "☆".repeat(5 - entry.stars),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = gold,
                                            )
                                        }
                                        if (entry.comment.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = entry.comment,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                                fontSize = 12.sp,
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        val sdkLabel = entry.androidSdk?.let { " · API $it" }.orEmpty()
                                        Text(
                                            text = "${entry.platform} · v${entry.appVersion}$sdkLabel · ${formatIsoTimestampLocal(entry.timestampIso)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }
                        }
                        if (filtered.size > 15) {
                            Spacer(Modifier.height(6.dp))
                            TextButton(
                                onClick = { showAll = !showAll },
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) {
                                Text(
                                    text = if (showAll) "Show Top 15 ▲" else "Show All (${filtered.size}) ▼",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BentoStatCard(
    title: String,
    value: String,
    subtitle: String,
    tag: String,
    tagColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = tagColor.copy(alpha = 0.15f),
                ) {
                    Text(
                        text = tag,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = tagColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun ActivityHistoryCard(
    history: List<DailyHistoryItem>,
) {
    var selectedItem by remember { mutableStateOf<DailyHistoryItem?>(null) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "14-Day Activity & Growth",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (selectedItem != null) {
                            "${selectedItem?.date}: ${selectedItem?.count} active listeners"
                        } else {
                            "Tap points on the curve to inspect daily counts"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedItem != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selectedItem != null) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No history recorded yet today. Ping server to start logging.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .pointerInput(history) {
                            detectTapGestures { offset ->
                                val spacing = size.width / (history.size - 1).coerceAtLeast(1)
                                val index = (offset.x / spacing).roundToInt().coerceIn(0, history.lastIndex)
                                selectedItem = history[index]
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val bottomPadding = 24.dp.toPx()
                    val graphHeight = h - bottomPadding
                    val maxVal = history.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1

                    // Subtle background horizontal grid lines
                    for (step in 1..3) {
                        val y = graphHeight * (step / 4f)
                        drawLine(
                            color = Color.White.copy(alpha = 0.05f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f,
                        )
                    }

                    // Build spline path
                    val points = history.mapIndexed { idx, item ->
                        val x = if (history.size > 1) idx * (w / (history.size - 1)) else w / 2f
                        val yRatio = (item.count.toFloat() / maxVal).coerceIn(0.05f, 1f)
                        val y = graphHeight - (yRatio * (graphHeight * 0.82f))
                        Offset(x, y)
                    }

                    val path = Path().apply {
                        if (points.isNotEmpty()) {
                            moveTo(points[0].x, points[0].y)
                            for (i in 0 until points.size - 1) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val controlX1 = p0.x + (p1.x - p0.x) / 2f
                                val controlY1 = p0.y
                                val controlX2 = p0.x + (p1.x - p0.x) / 2f
                                val controlY2 = p1.y
                                cubicTo(controlX1, controlY1, controlX2, controlY2, p1.x, p1.y)
                            }
                        }
                    }

                    // Fill under curve
                    val filledPath = Path().apply {
                        addPath(path)
                        lineTo(points.last().x, graphHeight)
                        lineTo(points.first().x, graphHeight)
                        close()
                    }

                    drawPath(
                        path = filledPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFE11D48).copy(alpha = 0.32f),
                                Color(0xFFE11D48).copy(alpha = 0.04f),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = graphHeight,
                        ),
                    )

                    // Draw glowing curve stroke
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFE11D48),
                                Color(0xFFF43F5E),
                                Color(0xFFFB7185),
                            ),
                        ),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Draw data nodes
                    for ((idx, p) in points.withIndex()) {
                        val isSelected = selectedItem == history[idx]
                        val r = if (isSelected) 6.dp.toPx() else 4.dp.toPx()

                        // Outer ring
                        drawCircle(
                            color = Color(0xFFE11D48),
                            radius = r * 1.5f,
                            center = p,
                        )
                        // Core dot
                        drawCircle(
                            color = if (isSelected) Color.White else Color(0xFFFFF1F2),
                            radius = r,
                            center = p,
                        )
                    }
                }

                // Date axis labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val firstDate = history.firstOrNull()?.date?.takeLast(5) ?: ""
                    val midDate = history.getOrNull(history.size / 2)?.date?.takeLast(5) ?: ""
                    val lastDate = history.lastOrNull()?.date?.takeLast(5) ?: ""

                    Text(text = firstDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    Text(text = midDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    Text(text = lastDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun VersionPlatformCard(
    versions: Map<String, Int>,
    platforms: Map<String, Int>,
    totalActive: Int,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = "Version & Client Distribution",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(14.dp))

            if (versions.isEmpty()) {
                Text(
                    text = "No version metrics logged today yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                for ((ver, count) in versions) {
                    val pct = if (totalActive > 0) (count.toFloat() / totalActive) else 0f
                    val pctInt = (pct * 100).roundToInt()

                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "v$ver",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$count users ($pctInt%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { pct.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Platform tag chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Devices,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                for ((platform, count) in platforms) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                    ) {
                        Text(
                            text = "$platform: $count",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeartbeatTestCard(
    isPinging: Boolean,
    pingNotice: String?,
    onPingNow: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = "Live Device Telemetry Test",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(6.dp))

            val installIdShort = AuraTelemetryClient.getOrCreateInstallId().take(8)
            val lastPing = AuraTelemetryClient.getLastPingDate() ?: "Not yet pinged today"

            Text(
                text = "Install Token: $installIdShort...  |  Last Check-in: $lastPing",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = onPingNow,
                enabled = !isPinging,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                if (isPinging) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Transmitting Heartbeat...")
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Ping Render Server Now",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            AnimatedVisibility(visible = pingNotice != null) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = pingNotice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF10B981),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyGuaranteeCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Privacy-First Architecture Guarantee",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "AuraMusic transmits zero personal identity, zero song titles/artists, zero search query text, and zero location information. Telemetry sends only anonymous random installation IDs and feature counts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}

@Composable
private fun ShareActionsCard(
    stats: TelemetryStats,
    isSharing: Boolean,
    copiedNotice: String?,
    onShareCard: () -> Unit,
    onCopyReport: () -> Unit,
    onCopyCsv: (() -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Export & Share Telemetry",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                ) {
                    Text(
                        text = "FOUNDER TOOL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        fontSize = 10.sp,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Generate a branded milestone poster or copy a clean Markdown report to share with your community or on GitHub.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Share Milestone Poster Button
                Button(
                    onClick = onShareCard,
                    enabled = !isSharing,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                ) {
                    if (isSharing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Rendering...",
                            fontSize = 12.sp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Share Card",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }

                // Copy Markdown Report Button
                OutlinedButton(
                    onClick = onCopyReport,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Copy Report",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                }
            }

            AnimatedVisibility(visible = copiedNotice != null) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = copiedNotice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF10B981),
                    )
                }
            }

            if (onCopyCsv != null) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onCopyCsv,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Copy CSV (Listeners & Ratings)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseAdoptionOverviewCard(
    downloads: GitHubDownloadsSummary?,
    livePulse: LiveNetworkPulse?,
    versions: Map<String, Int>,
) {
    val latestTag = downloads?.releases?.firstOrNull()?.tagName?.ifBlank { null }
    val cleanLatest = latestTag?.removePrefix("v")?.removePrefix("V")
    val totalVersioned = versions.values.sum().coerceAtLeast(0)
    val latestActiveCount = if (cleanLatest != null) {
        versions.entries.filter { (ver, _) ->
            ver.removePrefix("v").removePrefix("V").equals(cleanLatest, ignoreCase = true)
        }.sumOf { it.value }
    } else 0
    val adoptionPct = if (totalVersioned > 0 && cleanLatest != null) {
        ((latestActiveCount * 100f) / totalVersioned).roundToInt()
    } else null

    val totalDl = downloads?.totalDownloads?.coerceAtLeast(0L) ?: 0L
    val androidPct = if (totalDl > 0L) {
        ((downloads!!.androidDownloads * 100f) / totalDl).roundToInt()
    } else 0

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Release Adoption & Live Ops",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF38BDF8).copy(alpha = 0.14f),
                ) {
                    Text(
                        text = "THIS BUILD v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        fontSize = 10.sp,
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "LATEST RELEASE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = latestTag ?: "Checking...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when {
                                adoptionPct != null -> "$adoptionPct% active ($latestActiveCount/$totalVersioned)"
                                downloads?.releases?.firstOrNull() != null ->
                                    "${downloads.releases.first().totalDownloads} downloads"
                                else -> "GitHub stats pending"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF10B981),
                            fontSize = 11.sp,
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "LIVE JAM & PING",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = livePulse?.let { "${it.activeParties} Rooms" } ?: "--",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = livePulse?.let { "${it.partyMembers} synced · ${it.latencyMs}ms" }
                                ?: "Waiting for Render pulse",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            if (totalDl > 0L) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Platform Download Split",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "$androidPct% Android APK · ${100 - androidPct}% Desktop PC",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (androidPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = Color(0xFF10B981),
                    trackColor = Color(0xFF8B5CF6).copy(alpha = 0.35f),
                )
            }
        }
    }
}

private data class WebsiteHealthResult(
    val assetLinksOk: Boolean,
    val fingerprintCount: Int,
    val assetLinksLatencyMs: Long,
    val releasesOk: Boolean,
    val liveReleaseTag: String?,
    val releasesLatencyMs: Long,
    val error: String? = null,
)

@Composable
private fun WebsiteHealthCheckCard() {
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<WebsiteHealthResult?>(null) }

    fun runCheck() {
        if (checking) return
        checking = true
        scope.launch {
            val checked = withContext(Dispatchers.IO) {
                runCatching {
                    val t0 = System.currentTimeMillis()
                    val assetConn = (URL("https://auramusic-web-psi.vercel.app/.well-known/assetlinks.json").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                        requestMethod = "GET"
                    }
                    val assetCode = assetConn.responseCode
                    val assetBody = assetConn.inputStream.bufferedReader().use { it.readText() }
                    val assetLatency = System.currentTimeMillis() - t0
                    assetConn.disconnect()

                    var fingerprints = 0
                    if (assetCode in 200..299) {
                        val arr = JSONArray(assetBody)
                        if (arr.length() > 0) {
                            fingerprints = arr.getJSONObject(0)
                                .optJSONObject("target")
                                ?.optJSONArray("sha256_cert_fingerprints")
                                ?.length() ?: 0
                        }
                    }

                    val t1 = System.currentTimeMillis()
                    val relConn = (URL("https://auramusic-web-psi.vercel.app/api/releases").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 5000
                        requestMethod = "GET"
                    }
                    val relCode = relConn.responseCode
                    val relBody = relConn.inputStream.bufferedReader().use { it.readText() }
                    val relLatency = System.currentTimeMillis() - t1
                    relConn.disconnect()

                    val relTag = if (relCode in 200..299) {
                        val root = JSONObject(relBody)
                        root.optJSONObject("latest")
                            ?.optString("version")
                            ?.ifBlank { null }
                    } else null

                    WebsiteHealthResult(
                        assetLinksOk = assetCode in 200..299 && fingerprints > 0,
                        fingerprintCount = fingerprints,
                        assetLinksLatencyMs = assetLatency,
                        releasesOk = relCode in 200..299,
                        liveReleaseTag = relTag,
                        releasesLatencyMs = relLatency,
                    )
                }.getOrElse { err ->
                    WebsiteHealthResult(
                        assetLinksOk = false,
                        fingerprintCount = 0,
                        assetLinksLatencyMs = 0L,
                        releasesOk = false,
                        liveReleaseTag = null,
                        releasesLatencyMs = 0L,
                        error = err.message ?: "Request failed",
                    )
                }
            }
            result = checked
            checking = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Live Website & App Links Check",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                OutlinedButton(
                    onClick = ::runCheck,
                    enabled = !checking,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = if (checking) "Checking..." else if (result == null) "Run Check" else "Re-test",
                        fontSize = 11.sp,
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tests auramusic-web-psi.vercel.app/.well-known/assetlinks.json & /api/releases live from this phone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
            )

            result?.let { r ->
                Spacer(Modifier.height(10.dp))
                if (r.error != null) {
                    Text(
                        text = "Check error: ${r.error}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.sp,
                    )
                } else {
                    Text(
                        text = "• App Links (`assetlinks.json`): " +
                            if (r.assetLinksOk) "VERIFIED (${r.fingerprintCount} SHA-256 keys · ${r.assetLinksLatencyMs}ms)"
                            else "FAILED (${r.assetLinksLatencyMs}ms)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (r.assetLinksOk) Color(0xFF10B981) else MaterialTheme.colorScheme.error,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "• Live Releases API (`/api/releases`): " +
                            if (r.releasesOk) "ONLINE · Latest ${r.liveReleaseTag ?: "unknown"} (${r.releasesLatencyMs}ms)"
                            else "UNREACHABLE (${r.releasesLatencyMs}ms)",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (r.releasesOk) Color(0xFF38BDF8) else MaterialTheme.colorScheme.error,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

