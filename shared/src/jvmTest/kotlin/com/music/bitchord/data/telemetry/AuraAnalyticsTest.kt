package com.music.bitchord.data.telemetry

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import java.nio.file.Files
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuraAnalyticsTest {
    private lateinit var server: MockWebServer
    private lateinit var tempDir: java.io.File

    private var originalStatsUrl: String = ""
    private var originalPresenceUrl: String = ""
    private var originalGithubUrl: String = ""

    @BeforeTest
    fun setUp() {
        originalStatsUrl = AuraTelemetryRepository.statsBaseUrl
        originalPresenceUrl = AuraTelemetryRepository.livePresenceUrl
        originalGithubUrl = AuraTelemetryRepository.githubReleasesUrl
        AuraAnalytics.resetForTesting()
        AuraTelemetryRepository.clearCacheForTesting()
        server = MockWebServer()
        server.start()
        tempDir = Files.createTempDirectory("aura-analytics-test").toFile()
    }

    @AfterTest
    fun tearDown() {
        AuraTelemetryRepository.statsBaseUrl = originalStatsUrl
        AuraTelemetryRepository.livePresenceUrl = originalPresenceUrl
        AuraTelemetryRepository.githubReleasesUrl = originalGithubUrl
        AuraAnalytics.resetForTesting()
        AuraTelemetryRepository.clearCacheForTesting()
        server.shutdown()
        tempDir.deleteRecursively()
    }

    @Test
    fun unconfiguredAnalyticsDoesNotSendAnyFakeRequests() {
        AuraAnalytics.init(
            directory = tempDir,
            buildPosthogApiKey = "",
            buildPosthogHost = server.url("/").toString(),
            version = "3.3.0",
            platform = "Android",
            osVersion = "15",
            distinctIdProvider = { "install-uuid-1" },
        )

        assertFalse(AuraAnalytics.isConfigured())
        assertEquals(AnalyticsConfigSource.NONE, AuraAnalytics.status.value.source)

        AuraAnalytics.trackAppLaunch()
        AuraAnalytics.trackPlayCounted()
        AuraAnalytics.trackDownloadCompleted("flac")
        AuraAnalytics.trackSearchSubmitted("youtube")
        AuraAnalytics.trackFeatureUsed("equalizer")

        val flushed = runBlocking { AuraAnalytics.flushNow() }
        assertFalse(flushed)
        assertNull(server.takeRequest(300, TimeUnit.MILLISECONDS))
        assertEquals(0, AuraAnalytics.status.value.queuedEvents)
    }

    @Test
    fun posthogBatchFlushesAnonymousEventsAndStripsPii() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"status":1}"""))

        AuraAnalytics.init(
            directory = tempDir,
            buildPosthogApiKey = "phc_test_project_key_123456",
            buildPosthogHost = server.url("/").toString(),
            version = "3.3.0",
            platform = "Desktop",
            osVersion = "Windows 11",
            distinctIdProvider = { "anon-install-42" },
        )

        assertTrue(AuraAnalytics.isConfigured())
        assertEquals(AnalyticsConfigSource.BUILD_CONFIG, AuraAnalytics.status.value.source)

        AuraAnalytics.trackPlayCounted()
        AuraAnalytics.trackDownloadCompleted("mp3")
        AuraAnalytics.trackSearchSubmitted("desktop")
        AuraAnalytics.trackFeatureUsed("listen_together_create")

        assertTrue(AuraAnalytics.flushNow())

        val req = server.takeRequest(5, TimeUnit.SECONDS)!!
        assertEquals("POST", req.method)
        assertEquals("/batch/", req.path)
        val payload = Json.parseToJsonElement(req.body.readUtf8()).jsonObject
        assertEquals("phc_test_project_key_123456", payload.getValue("api_key").jsonPrimitive.content)

        val batch = payload.getValue("batch").jsonArray
        assertEquals(4, batch.size)
        val firstEvent = batch[0].jsonObject
        assertEquals("track_played", firstEvent.getValue("event").jsonPrimitive.content)
        assertEquals("anon-install-42", firstEvent.getValue("distinct_id").jsonPrimitive.content)
        val props = firstEvent.getValue("properties").jsonObject
        assertEquals("Desktop", props.getValue("platform").jsonPrimitive.content)
        assertEquals("3.3.0", props.getValue("app_version").jsonPrimitive.content)
        assertFalse(props.containsKey("email"))
        assertFalse(props.containsKey("query"))
        assertFalse(props.containsKey("song"))

        assertEquals(0, AuraAnalytics.status.value.queuedEvents)
        assertEquals(4, AuraAnalytics.status.value.sentThisSession)
        assertEquals(200, AuraAnalytics.status.value.lastHttpCode)
    }

    @Test
    fun saveAndVerifyRuntimeConfigRejectsInvalidHttpAndPersistsValidKey() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"type":"authentication_error"}"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"status":1}"""))

        AuraAnalytics.init(
            directory = tempDir,
            buildPosthogApiKey = "",
            buildPosthogHost = server.url("/").toString(),
            version = "3.3.0",
            platform = "Android",
            distinctIdProvider = { "anon-install-99" },
        )

        val badResult = AuraAnalytics.saveAndVerifyConfig("phc_wrong_key_123", server.url("/").toString())
        assertTrue(badResult.isFailure)
        assertFalse(AuraAnalytics.isConfigured())

        val goodResult = AuraAnalytics.saveAndVerifyConfig("phc_real_key_987654", server.url("/").toString())
        assertTrue(goodResult.isSuccess)
        assertEquals(200, goodResult.getOrThrow())
        assertTrue(AuraAnalytics.isConfigured())
        assertEquals(AnalyticsConfigSource.RUNTIME_OVERRIDE, AuraAnalytics.status.value.source)

        val verifyReq = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("/capture/", verifyReq.path)
        val verifyReq2 = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("/capture/", verifyReq2.path)
    }

    @Test
    fun githubReleasesAndLivePresenceParsersComputeExactTotals() {
        val releasesJson = """
            [
              {
                "tag_name": "v3.3.0",
                "name": "AuraMusic v3.3.0",
                "published_at": "2026-11-12T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  { "name": "AuraMusic-3.3.0-arm64-v8a.apk", "download_count": 15 },
                  { "name": "AuraMusic-3.3.0-windows-x64-setup.exe", "download_count": 4 },
                  { "name": "AuraMusic-3.3.0-linux-x86_64.AppImage", "download_count": 2 }
                ]
              },
              {
                "tag_name": "v3.2.1",
                "name": "AuraMusic v3.2.1",
                "published_at": "2026-11-01T10:00:00Z",
                "draft": false,
                "prerelease": false,
                "assets": [
                  { "name": "AuraMusic-3.2.1-universal.apk", "download_count": 16 }
                ]
              }
            ]
        """.trimIndent()

        val summary = AuraTelemetryRepository.parseGitHubReleasesJson(releasesJson, fetchedAtMs = 1000L)
        assertEquals(37L, summary.totalDownloads)
        assertEquals(31L, summary.androidDownloads)
        assertEquals(6L, summary.desktopDownloads)
        assertEquals(0L, summary.otherDownloads)
        assertEquals(2, summary.releaseCount)
        assertEquals("v3.3.0", summary.latestTag)
        assertEquals(21L, summary.latestReleaseDownloads)

        val presenceJson = """
            {"online": 14, "android": 11, "pc": 3, "activeParties": 2, "partyMembers": 5, "totalParties": 18, "totalChats": 42}
        """.trimIndent()
        val pulse = AuraTelemetryRepository.parseLivePresenceJson(presenceJson, latencyMs = 120L)
        assertEquals(14, pulse.onlineNow)
        assertEquals(11, pulse.androidOnline)
        assertEquals(3, pulse.pcOnline)
        assertEquals(2, pulse.activeParties)
        assertEquals(5, pulse.partyMembers)
        assertEquals(18L, pulse.totalPartiesCreated)
        assertEquals(42L, pulse.totalChatsSent)
    }

    @Test
    fun fetchDashboardSnapshotSurvivesPartialRenderFailureAndPreservesRealLiveData() = runBlocking {
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                return when (request.path) {
                    "/stats?format=json" -> MockResponse().setResponseCode(200).setBody(
                        """{"online":7,"android":5,"pc":2,"activeParties":1,"partyMembers":3,"totalParties":9,"totalChats":12}""",
                    )
                    "/releases" -> MockResponse().setResponseCode(200).setBody(
                        """[{"tag_name":"v3.3.0","draft":false,"prerelease":false,"assets":[{"name":"app.apk","download_count":21},{"name":"setup.exe","download_count":9}]}]""",
                    )
                    "/api/stats" -> MockResponse().setResponseCode(503)
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        AuraTelemetryRepository.livePresenceUrl = server.url("/stats?format=json").toString()
        AuraTelemetryRepository.githubReleasesUrl = server.url("/releases").toString()
        AuraTelemetryRepository.statsBaseUrl = server.url("").toString().trimEnd('/')

        val snapshot = AuraTelemetryRepository.fetchDashboardSnapshot(forceRefresh = true)
        assertTrue(snapshot.livePulseResult.isSuccess)
        assertEquals(7, snapshot.livePulseResult.getOrThrow().onlineNow)
        assertTrue(snapshot.githubDownloadsResult.isSuccess)
        assertEquals(30L, snapshot.githubDownloadsResult.getOrThrow().totalDownloads)
        assertEquals(21L, snapshot.githubDownloadsResult.getOrThrow().androidDownloads)
        assertEquals(9L, snapshot.githubDownloadsResult.getOrThrow().desktopDownloads)
        assertTrue(snapshot.dailyHeartbeatResult.isFailure)
    }

    @Test
    fun listenerNamedAndReadQueryParseNamesWithTimestamps() = runBlocking {
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/batch/" -> MockResponse().setResponseCode(200).setBody("""{"status":1}""")
                    path == "/api/projects/" -> MockResponse().setResponseCode(200).setBody(
                        """{"results":[{"id":12345,"name":"AuraMusic"}]}""",
                    )
                    path.startsWith("/api/projects/12345/events/") -> MockResponse().setResponseCode(200).setBody(
                        """{"results":[{"timestamp":"2026-12-01T16:40:00Z","distinct_id":"abcd1234efgh","properties":{"listener_name":"Kamil","app_version":"3.4.1","platform":"Android","source":"onboarding"}},{"timestamp":"2026-12-01T16:30:00Z","distinct_id":"wxyz9876ijkl","properties":{"listener_name":"Rohan","app_version":"3.4.1","platform":"Desktop","source":"onboarding"}}]}""",
                    )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val baseUrl = server.url("/").toString().trimEnd('/')
        AuraAnalytics.init(
            directory = tempDir,
            buildPosthogApiKey = "phc_test_project_key_123456",
            buildPosthogHost = baseUrl,
            version = "3.4.1",
            platform = "Android",
            distinctIdProvider = { "anon-listener-1" },
        )

        AuraAnalytics.trackListenerNamed("  Kamil  ")
        AuraAnalytics.trackOnboardingChoice("signed_in")
        assertTrue(AuraAnalytics.flushNow())

        val verified = AuraAnalytics.saveAndVerifyReadConfig("phx_personal_read_key_1234", baseUrl)
        assertTrue(verified.isSuccess)
        assertEquals("12345", verified.getOrThrow())
        assertTrue(AuraAnalytics.status.value.hasReadKey)

        val entries = AuraAnalytics.fetchRecentListenerNames().getOrThrow()
        assertEquals(2, entries.size)
        assertEquals("Kamil", entries[0].name)
        assertEquals("2026-12-01T16:40:00Z", entries[0].timestampIso)
        assertEquals("Rohan", entries[1].name)
        assertEquals("Desktop", entries[1].platform)
    }

    @Test
    fun buildInsightsFromRawEventsComputesHeatmapFunnelAndMetrics() {
        val now = java.time.Instant.parse("2026-12-06T15:30:00Z")
        val raw = Json.parseToJsonElement(
            """[
                {"event":"app_installed","distinct_id":"u1","timestamp":"2026-12-06T14:10:00Z","properties":{"platform":"Android","app_version":"3.4.1","install_source":"github"}},
                {"event":"listener_named","distinct_id":"u1","timestamp":"2026-12-06T14:11:00Z","properties":{"listener_name":"Kamil","install_source":"github"}},
                {"event":"track_played","distinct_id":"u1","timestamp":"2026-12-06T14:15:00Z","properties":{"platform":"Android","app_version":"3.4.1"}},
                {"event":"feature_used","distinct_id":"u1","timestamp":"2026-12-06T14:20:00Z","properties":{"feature":"lyrics","platform":"Android","app_version":"3.4.1"}},
                {"event":"track_downloaded","distinct_id":"u1","timestamp":"2026-12-06T14:25:00Z","properties":{"format":"flac","platform":"Android","app_version":"3.4.1"}},
                {"event":"track_played","distinct_id":"u2","timestamp":"2026-12-04T09:05:00Z","properties":{"platform":"Desktop","app_version":"3.4.0"}},
                {"event":"experience_feedback","distinct_id":"u1","timestamp":"2026-12-06T14:30:00Z","properties":{"stars":5}}
            ]""",
        ).jsonArray.map { it.jsonObject }

        val snap = AuraAnalytics.buildInsightsFromRawEvents(raw, now = now)
        assertEquals(1, snap.dau)
        assertEquals(2, snap.wau)
        assertEquals(2, snap.mau)
        assertEquals(50, snap.stickinessPct)
        assertEquals(1, snap.installsToday)
        assertEquals(2, snap.plays30d)
        assertEquals(1, snap.downloads30d)
        assertEquals(1, snap.downloadFormats["FLAC"])
        assertEquals(1, snap.topFeatures["lyrics"])
        assertEquals(1, snap.platformBreakdown["Android"])
        assertEquals(1, snap.platformBreakdown["Desktop"])
        assertEquals(30, snap.dailySeries30d.size)
        assertEquals(84, snap.contribution84d.size)
        // Sunday is index 6 (2026-12-06 is Sunday), hour 14 received track_played + feature_used = 2
        assertEquals(2, snap.peakHeatmap7x24[6][14])
        assertEquals(5, snap.funnel.size)
        assertEquals(1, snap.funnel.first().users)
    }

    @Test
    fun buildRetentionCohortsCalculatesMultiWeekPercentagesAccurately() {
        val w1 = java.time.LocalDate.of(2026, 11, 2) // Monday
        val installDates = mapOf(
            "u1" to w1,
            "u2" to w1.plusDays(1),
            "u3" to w1.plusDays(2),
            "u4" to w1.plusDays(3),
        )
        val activeDates = mapOf(
            "u1" to setOf(w1, w1.plusDays(32)), // D1, D7, D14, D30
            "u2" to setOf(w1.plusDays(1), w1.plusDays(10)), // D1, D7 (gap 9)
            "u3" to setOf(w1.plusDays(2), w1.plusDays(4)), // D1 (gap 2)
            "u4" to setOf(w1.plusDays(3)), // D0 only
        )
        val cohorts = AuraAnalytics.buildRetentionCohorts(installDates, activeDates)
        assertEquals(1, cohorts.size)
        val c = cohorts.single()
        assertEquals(4, c.cohortSize)
        assertEquals(75, c.day1Pct)
        assertEquals(50, c.day7Pct)
        assertEquals(25, c.day14Pct)
        assertEquals(25, c.day30Pct)
    }

    @Test
    fun fetchInsightsFallsBackToEventsWhenHogQlUnavailable() = runBlocking {
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/projects/" -> MockResponse().setResponseCode(200).setBody(
                        """{"results":[{"id":99,"name":"AuraMusic"}]}""",
                    )
                    path == "/api/projects/99/query/" -> MockResponse().setResponseCode(403).setBody("""{"detail":"No query scope"}""")
                    path.startsWith("/api/projects/99/events/?event=listener_named") -> MockResponse().setResponseCode(200).setBody(
                        """{"results":[]}""",
                    )
                    path.startsWith("/api/projects/99/events/?event=") -> MockResponse().setResponseCode(200).setBody(
                        """{"results":[]}""",
                    )
                    path.startsWith("/api/projects/99/events/") -> MockResponse().setResponseCode(200).setBody(
                        """{"results":[{"event":"app_opened","distinct_id":"u99","timestamp":"2026-12-06T12:00:00Z","properties":{"platform":"Android","app_version":"3.4.1"}},{"event":"track_played","distinct_id":"u99","timestamp":"2026-12-06T12:05:00Z","properties":{"platform":"Android","app_version":"3.4.1"}}],"next":null}""",
                    )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val baseUrl = server.url("/").toString().trimEnd('/')
        AuraAnalytics.init(
            directory = tempDir,
            buildPosthogApiKey = "phc_test_key_123456",
            buildPosthogHost = baseUrl,
            version = "3.4.1",
            platform = "Android",
            distinctIdProvider = { "u99" },
        )
        assertTrue(AuraAnalytics.saveAndVerifyReadConfig("phx_events_only_key_1234", baseUrl).isSuccess)
        val snap = AuraAnalytics.fetchInsightsDashboard().getOrThrow()
        assertFalse(snap.fromHogQl)
        assertTrue(snap.mau >= 1)
        assertTrue(snap.plays30d >= 1)
    }
}
