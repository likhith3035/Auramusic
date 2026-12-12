package com.music.bitchord.data.telemetry

import com.music.bitchord.data.Http
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.time.Instant
import java.util.Properties
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

enum class AnalyticsConfigSource {
    NONE,
    BUILD_CONFIG,
    RUNTIME_OVERRIDE,
}

data class AnalyticsConnectionStatus(
    val isConfigured: Boolean = false,
    val source: AnalyticsConfigSource = AnalyticsConfigSource.NONE,
    val host: String = AuraAnalytics.DEFAULT_POSTHOG_HOST,
    val maskedKey: String = "",
    val queuedEvents: Int = 0,
    val sentThisSession: Int = 0,
    val lastHttpCode: Int? = null,
    val lastError: String? = null,
    val lastSuccessAtMs: Long? = null,
    val hasReadKey: Boolean = false,
    val readProjectId: String = "",
    val readKeyMasked: String = "",
)

data class ListenerNameEntry(
    val name: String,
    val timestampIso: String,
    val appVersion: String,
    val platform: String,
    val distinctIdShort: String,
    val source: String,
    val installSource: String = "",
)

data class ExperienceRatingEntry(
    val listenerName: String,
    val stars: Int,
    val comment: String,
    val installSource: String,
    val appVersion: String,
    val platform: String,
    val androidSdk: Int?,
    val timestampIso: String,
    val distinctIdShort: String,
)

data class DailyAnalyticsPoint(
    val date: String,
    val activeUsers: Int,
    val plays: Int,
    val installs: Int,
)

data class FunnelStep(
    val label: String,
    val users: Int,
    val percentOfTop: Float,
)

data class RetentionCohortRow(
    val cohortLabel: String,
    val cohortSize: Int,
    val day1Pct: Int,
    val day7Pct: Int,
    val day14Pct: Int,
    val day30Pct: Int,
)

data class PostHogInsightsSnapshot(
    val dau: Int = 0,
    val wau: Int = 0,
    val mau: Int = 0,
    val stickinessPct: Int = 0,
    val installsToday: Int = 0,
    val installs7d: Int = 0,
    val installs30d: Int = 0,
    val playsToday: Int = 0,
    val plays7d: Int = 0,
    val plays30d: Int = 0,
    val downloads30d: Int = 0,
    val searches30d: Int = 0,
    val dailySeries30d: List<DailyAnalyticsPoint> = emptyList(),
    val contribution84d: List<Pair<String, Int>> = emptyList(),
    val peakHeatmap7x24: List<List<Int>> = List(7) { List(24) { 0 } },
    val topFeatures: Map<String, Int> = emptyMap(),
    val downloadFormats: Map<String, Int> = emptyMap(),
    val searchSources: Map<String, Int> = emptyMap(),
    val platformBreakdown: Map<String, Int> = emptyMap(),
    val versionBreakdown: Map<String, Int> = emptyMap(),
    val installSourceBreakdown: Map<String, Int> = emptyMap(),
    val funnel: List<FunnelStep> = emptyList(),
    val retentionCohorts: List<RetentionCohortRow> = emptyList(),
    val totalEventsSampled: Int = 0,
    val fromHogQl: Boolean = false,
)

/**
 * Privacy-strict, cross-platform (Android + Desktop) PostHog event ingestion client.
 *
 * Uses only anonymous randomized installation UUIDs (shared with [AuraTelemetryClient])
 * and never accepts song titles, artist names, search query text, emails, or locations.
 */
object AuraAnalytics {

    const val DEFAULT_POSTHOG_HOST = "https://us.i.posthog.com"
    private const val LIB_NAME = "auramusic-kmp"
    private const val QUEUE_FILE_NAME = "aura_analytics_queue.jsonl"
    private const val CONFIG_FILE_NAME = "aura_posthog_config.properties"
    private const val READ_CONFIG_FILE_NAME = "aura_posthog_read_config.properties"
    private const val INSTALLED_MARKER_NAME = "aura_analytics_installed.txt"
    private const val MAX_QUEUE_SIZE = 200
    private const val BATCH_SIZE = 25
    private const val FLUSH_DEBOUNCE_MS = 4_000L

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val fileLock = Any()
    private val networkMutex = Mutex()
    private val launchTrackedThisProcess = AtomicBoolean(false)
    private val sentSessionCounter = AtomicInteger(0)

    private var storageDir: File? = null
    private var buildApiKey: String = ""
    private var buildHost: String = DEFAULT_POSTHOG_HOST
    private var runtimeApiKey: String = ""
    private var runtimeHost: String = ""
    private var readApiKey: String = ""
    private var readHost: String = ""
    private var readProjectId: String = ""
    private var appVersion: String = "unknown"
    private var platform: String = "Unknown"
    private var osVersion: String = System.getProperty("os.name") ?: "Unknown"
    private var installIdProvider: () -> String = { AuraTelemetryClient.getOrCreateInstallId() }

    private var scheduledFlushJob: Job? = null
    private var lastHttpCode: Int? = null
    private var lastError: String? = null
    private var lastSuccessAtMs: Long? = null

    private val _status = MutableStateFlow(AnalyticsConnectionStatus())
    val status: StateFlow<AnalyticsConnectionStatus> = _status.asStateFlow()

    private val httpClient by lazy {
        Http.client.newBuilder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun init(
        directory: File,
        buildPosthogApiKey: String,
        buildPosthogHost: String = DEFAULT_POSTHOG_HOST,
        version: String,
        platform: String,
        osVersion: String = System.getProperty("os.name") ?: "Unknown",
        distinctIdProvider: () -> String = { AuraTelemetryClient.getOrCreateInstallId() },
    ) {
        synchronized(fileLock) {
            directory.mkdirs()
            storageDir = directory
            buildApiKey = buildPosthogApiKey.trim()
            buildHost = normalizeHost(buildPosthogHost)
            appVersion = version.trim().ifBlank { "unknown" }
            this.platform = platform.trim().ifBlank { "Unknown" }
            this.osVersion = osVersion.trim().ifBlank { "Unknown" }
            installIdProvider = distinctIdProvider
            loadRuntimeConfigLocked()
            loadReadConfigLocked()
        }
        publishStatus()
    }

    fun isConfigured(): Boolean = activeCredentials() != null

    fun normalizeHost(raw: String?): String {
        val trimmed = raw?.trim().orEmpty().trimEnd('/')
        if (trimmed.isBlank()) return DEFAULT_POSTHOG_HOST
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun maskKey(key: String): String {
        val clean = key.trim()
        if (clean.isEmpty()) return ""
        return if (clean.length <= 10) {
            clean.take(4) + "..."
        } else {
            clean.take(8) + "..." + clean.takeLast(4)
        }
    }

    fun trackAppLaunch() {
        val creds = activeCredentials() ?: return
        val dir = storageDir
        if (dir != null) {
            val shouldRecordInstall = synchronized(fileLock) {
                val marker = File(dir, INSTALLED_MARKER_NAME)
                if (!marker.exists()) {
                    runCatching { marker.writeText(Instant.now().toString()) }
                    true
                } else {
                    false
                }
            }
            if (shouldRecordInstall) {
                enqueueEvent(
                    name = "app_installed",
                    properties = mapOf(
                        "install_version" to JsonPrimitive(appVersion),
                    ),
                    flushImmediately = true,
                )
            }
        }

        if (launchTrackedThisProcess.compareAndSet(false, true)) {
            val personProps = buildJsonObject {
                put("app_version", appVersion)
                put("platform", platform)
                put("os_version", osVersion)
            }
            val onceProps = buildJsonObject {
                put("first_version", appVersion)
                put("first_platform", platform)
            }
            enqueueEvent(
                name = "app_opened",
                properties = mapOf(
                    "\$set" to personProps,
                    "\$set_once" to onceProps,
                    "host" to JsonPrimitive(creds.second),
                ),
                flushImmediately = true,
            )
        }
    }

    fun trackPlayCounted() {
        enqueueEvent(name = "track_played")
    }

    fun trackDownloadCompleted(format: String? = null) {
        val cleanFormat = format?.trim()?.takeIf { it.isNotBlank() }?.take(16) ?: "audio"
        enqueueEvent(
            name = "track_downloaded",
            properties = mapOf("format" to JsonPrimitive(cleanFormat)),
        )
    }

    fun trackSearchSubmitted(source: String) {
        val cleanSource = source.trim().takeIf { it.isNotBlank() }?.take(24) ?: "unknown"
        enqueueEvent(
            name = "search_performed",
            properties = mapOf("source" to JsonPrimitive(cleanSource)),
        )
    }

    fun trackFeatureUsed(feature: String) {
        val cleanFeature = feature.trim().takeIf { it.isNotBlank() }?.take(32) ?: return
        enqueueEvent(
            name = "feature_used",
            properties = mapOf("feature" to JsonPrimitive(cleanFeature)),
        )
    }

    /**
     * Records an explicit display/party nickname chosen by the listener along with
     * its exact timestamp for PostHog Activity / Founder Admin view.
     */
    fun trackListenerNamed(
        name: String,
        source: String = "onboarding",
        installSource: String = "",
    ) {
        val cleanName = name.trim().take(40)
        if (cleanName.isBlank()) return
        val cleanSource = source.trim().takeIf { it.isNotBlank() }?.take(24) ?: "onboarding"
        val cleanInstallSource = installSource.trim().take(32)
        val personProps = buildJsonObject {
            put("name", cleanName)
            if (cleanInstallSource.isNotBlank()) put("install_source", cleanInstallSource)
        }
        val props = buildMap<String, JsonElement> {
            put("listener_name", JsonPrimitive(cleanName))
            put("source", JsonPrimitive(cleanSource))
            if (cleanInstallSource.isNotBlank()) put("install_source", JsonPrimitive(cleanInstallSource))
            put("\$set", personProps)
        }
        enqueueEvent(
            name = "listener_named",
            properties = props,
            flushImmediately = true,
        )
    }

    fun trackOnboardingChoice(choice: String) {
        val cleanChoice = choice.trim().takeIf { it.isNotBlank() }?.take(24) ?: return
        enqueueEvent(
            name = "onboarding_choice",
            properties = mapOf("choice" to JsonPrimitive(cleanChoice)),
            flushImmediately = true,
        )
    }

    fun trackInstallSource(source: String) {
        val cleanSource = source.trim().takeIf { it.isNotBlank() }?.take(32) ?: return
        val personProps = buildJsonObject {
            put("install_source", cleanSource)
        }
        enqueueEvent(
            name = "install_source_selected",
            properties = mapOf(
                "install_source" to JsonPrimitive(cleanSource),
                "\$set" to personProps,
            ),
            flushImmediately = true,
        )
    }

    fun trackExperienceFeedback(
        stars: Int,
        comment: String,
        listenerName: String,
        installSource: String,
        androidSdk: Int = 0,
        nothingMode: Boolean = false,
    ) {
        val clampedStars = stars.coerceIn(1, 5)
        val cleanComment = comment.trim().take(280)
        val cleanName = listenerName.trim().take(40)
        val cleanSource = installSource.trim().take(32)
        val personProps = buildJsonObject {
            put("experience_stars", clampedStars)
            if (cleanName.isNotBlank()) put("name", cleanName)
            if (cleanSource.isNotBlank()) put("install_source", cleanSource)
        }
        val props = buildMap<String, JsonElement> {
            put("stars", JsonPrimitive(clampedStars))
            if (cleanComment.isNotBlank()) put("comment", JsonPrimitive(cleanComment))
            if (cleanName.isNotBlank()) put("listener_name", JsonPrimitive(cleanName))
            if (cleanSource.isNotBlank()) put("install_source", JsonPrimitive(cleanSource))
            if (androidSdk > 0) put("android_sdk", JsonPrimitive(androidSdk))
            put("nothing_mode", JsonPrimitive(nothingMode))
            put("\$set", personProps)
        }
        enqueueEvent(
            name = "experience_feedback",
            properties = props,
            flushImmediately = true,
        )
    }

    fun normalizeQueryHost(raw: String?): String {
        val normalized = normalizeHost(raw)
        return normalized
            .replace("https://us.i.posthog.com", "https://us.posthog.com")
            .replace("https://eu.i.posthog.com", "https://eu.posthog.com")
    }

    /**
     * Saves a PostHog Personal API Key (`phx_...`) ONLY on this local admin device
     * inside app storage (never bundled into builds) and verifies query access.
     */
    suspend fun saveAndVerifyReadConfig(
        personalKey: String,
        host: String = status.value.host,
        projectIdOverride: String = "",
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmedKey = personalKey.trim()
        if (trimmedKey.startsWith("phc_")) {
            return@withContext Result.failure(
                IllegalArgumentException("Use a Personal API Key (phx_...) with query/project read scope, not the phc_ ingest key."),
            )
        }
        if (trimmedKey.length < 10 || trimmedKey.contains(' ') || trimmedKey.contains('\n')) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a valid PostHog Personal API Key (phx_...)."),
            )
        }
        val queryHost = normalizeQueryHost(host)
        val resolvedProjectId = projectIdOverride.trim().ifBlank {
            discoverPostHogProjectId(trimmedKey, queryHost).getOrElse { err ->
                return@withContext Result.failure(err)
            }
        }
        val probe = queryListenerEvents(trimmedKey, queryHost, resolvedProjectId, limit = 25)
        probe.fold(
            onSuccess = {
                synchronized(fileLock) {
                    readApiKey = trimmedKey
                    readHost = queryHost
                    readProjectId = resolvedProjectId
                    saveReadConfigLocked(trimmedKey, queryHost, resolvedProjectId)
                }
                publishStatus()
                Result.success(resolvedProjectId)
            },
            onFailure = { err ->
                Result.failure(err)
            },
        )
    }

    fun clearReadConfig() {
        synchronized(fileLock) {
            readApiKey = ""
            readHost = ""
            readProjectId = ""
            storageDir?.let { File(it, READ_CONFIG_FILE_NAME).delete() }
        }
        publishStatus()
    }

    suspend fun fetchRecentListenerNames(limit: Int = 30): Result<List<ListenerNameEntry>> =
        withContext(Dispatchers.IO) {
            val (key, host, projectId) = readConfigTriple()
                ?: return@withContext missingReadKeyFailure()
            queryListenerEvents(key, host, projectId, limit)
        }

    suspend fun fetchExperienceRatings(limit: Int = 50): Result<List<ExperienceRatingEntry>> =
        withContext(Dispatchers.IO) {
            val (key, host, projectId) = readConfigTriple()
                ?: return@withContext missingReadKeyFailure()
            queryExperienceRatingEvents(key, host, projectId, limit)
        }

    suspend fun fetchInsightsDashboard(): Result<PostHogInsightsSnapshot> =
        withContext(Dispatchers.IO) {
            val (key, host, projectId) = readConfigTriple()
                ?: return@withContext missingReadKeyFailure()
            queryInsightsDashboard(key, host, projectId)
        }

    private fun readConfigTriple(): Triple<String, String, String>? {
        val (key, host, projectId) = synchronized(fileLock) {
            Triple(readApiKey, readHost.ifBlank { normalizeQueryHost(status.value.host) }, readProjectId)
        }
        return if (key.isBlank() || projectId.isBlank()) null else Triple(key, host, projectId)
    }

    private fun <T> missingReadKeyFailure(): Result<T> = Result.failure(
        IllegalStateException("Add a device-only PostHog Personal Key (phx_...) to view telemetry here."),
    )

    suspend fun flushNow(): Boolean = withContext(Dispatchers.IO) {
        flushInternal()
    }

    suspend fun saveAndVerifyConfig(
        candidateKey: String,
        candidateHost: String = DEFAULT_POSTHOG_HOST,
    ): Result<Int> = withContext(Dispatchers.IO) {
        val trimmedKey = candidateKey.trim()
        if (trimmedKey.length < 8 || trimmedKey.contains(' ') || trimmedKey.contains('\n')) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a valid PostHog Project API key (starts with phc_)."),
            )
        }
        val cleanHost = normalizeHost(candidateHost)
        val verification = sendSingleCaptureTest(trimmedKey, cleanHost)
        verification.onSuccess { code ->
            synchronized(fileLock) {
                runtimeApiKey = trimmedKey
                runtimeHost = cleanHost
                saveRuntimeConfigLocked(trimmedKey, cleanHost)
                lastHttpCode = code
                lastError = null
                lastSuccessAtMs = System.currentTimeMillis()
            }
            publishStatus()
            flushInternal()
        }.onFailure { err ->
            synchronized(fileLock) {
                lastError = err.message ?: "Verification failed"
            }
            publishStatus()
        }
        verification
    }

    fun clearRuntimeConfig() {
        synchronized(fileLock) {
            runtimeApiKey = ""
            runtimeHost = ""
            storageDir?.let { File(it, CONFIG_FILE_NAME).delete() }
            lastError = null
            lastHttpCode = null
        }
        publishStatus()
    }

    internal fun resetForTesting() {
        scheduledFlushJob?.cancel()
        scheduledFlushJob = null
        launchTrackedThisProcess.set(false)
        sentSessionCounter.set(0)
        synchronized(fileLock) {
            storageDir = null
            buildApiKey = ""
            buildHost = DEFAULT_POSTHOG_HOST
            runtimeApiKey = ""
            runtimeHost = ""
            readApiKey = ""
            readHost = ""
            readProjectId = ""
            lastHttpCode = null
            lastError = null
            lastSuccessAtMs = null
        }
        _status.value = AnalyticsConnectionStatus()
    }

    private fun enqueueEvent(
        name: String,
        properties: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
        flushImmediately: Boolean = false,
    ) {
        if (activeCredentials() == null) return
        val dir = storageDir ?: return
        val distinctId = runCatching { installIdProvider() }.getOrElse { "" }.trim()
        if (distinctId.isBlank()) return

        val propsObj = buildJsonObject {
            put("\$lib", LIB_NAME)
            put("app_version", appVersion)
            put("platform", platform)
            put("os_version", osVersion)
            for ((k, v) in properties) {
                if (k != "host") put(k, v)
            }
        }
        val eventObj = buildJsonObject {
            put("event", name)
            put("distinct_id", distinctId)
            put("timestamp", Instant.now().toString())
            put("properties", propsObj)
        }

        val queueSizeAfter: Int
        synchronized(fileLock) {
            val queueFile = File(dir, QUEUE_FILE_NAME)
            val lines = if (queueFile.exists()) {
                runCatching { queueFile.readLines().filter { it.isNotBlank() } }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val updated = (lines + eventObj.toString()).takeLast(MAX_QUEUE_SIZE)
            runCatching {
                queueFile.writeText(updated.joinToString("\n", postfix = "\n"))
            }
            queueSizeAfter = updated.size
        }
        publishStatus()

        if (flushImmediately || queueSizeAfter >= 5) {
            scheduledFlushJob?.cancel()
            scope.launch { flushInternal() }
        } else if (scheduledFlushJob?.isActive != true) {
            scheduledFlushJob = scope.launch {
                delay(FLUSH_DEBOUNCE_MS)
                flushInternal()
            }
        }
    }

    private suspend fun flushInternal(): Boolean = networkMutex.withLock {
        val creds = activeCredentials() ?: return@withLock false
        val dir = storageDir ?: return@withLock false
        val queueFile = File(dir, QUEUE_FILE_NAME)

        val pendingLines = synchronized(fileLock) {
            if (!queueFile.exists()) return@synchronized emptyList()
            runCatching { queueFile.readLines().filter { it.isNotBlank() } }.getOrDefault(emptyList())
        }
        if (pendingLines.isEmpty()) return@withLock true

        var remaining = pendingLines
        while (remaining.isNotEmpty()) {
            val chunk = remaining.take(BATCH_SIZE)
            val events = chunk.mapNotNull { line ->
                runCatching { json.parseToJsonElement(line).jsonObject }.getOrNull()
            }
            if (events.isEmpty()) {
                remaining = remaining.drop(chunk.size)
                replaceQueueFile(queueFile, remaining)
                continue
            }

            val payload = buildJsonObject {
                put("api_key", creds.first)
                put("historical_migration", false)
                put("batch", JsonArray(events))
            }

            val result = postJson("${creds.second}/batch/", payload)
            val code = result.first
            val err = result.second
            if (code in 200..299) {
                sentSessionCounter.addAndGet(events.size)
                remaining = remaining.drop(chunk.size)
                replaceQueueFile(queueFile, remaining)
                synchronized(fileLock) {
                    lastHttpCode = code
                    lastError = null
                    lastSuccessAtMs = System.currentTimeMillis()
                }
                publishStatus()
            } else if (code == 400 || code == 401 || code == 403) {
                // Drop invalid/unauthorized batches to avoid retrying bad payloads/keys forever,
                // while surfacing the real HTTP error in status.
                remaining = remaining.drop(chunk.size)
                replaceQueueFile(queueFile, remaining)
                synchronized(fileLock) {
                    lastHttpCode = code
                    lastError = err ?: "PostHog rejected batch (HTTP $code)"
                }
                publishStatus()
                return@withLock false
            } else {
                synchronized(fileLock) {
                    if (code != null) lastHttpCode = code
                    lastError = err ?: "Network error flushing PostHog batch"
                }
                publishStatus()
                return@withLock false
            }
        }
        true
    }

    private fun replaceQueueFile(queueFile: File, remaining: List<String>) {
        synchronized(fileLock) {
            runCatching {
                if (remaining.isEmpty()) {
                    queueFile.delete()
                } else {
                    queueFile.writeText(remaining.joinToString("\n", postfix = "\n"))
                }
            }
        }
    }

    private fun sendSingleCaptureTest(apiKey: String, host: String): Result<Int> {
        val distinctId = runCatching { installIdProvider() }.getOrElse { "admin-verifier" }
            .ifBlank { "admin-verifier" }
        val payload = buildJsonObject {
            put("api_key", apiKey)
            put("event", "founder_telemetry_verified")
            put("distinct_id", distinctId)
            put("timestamp", Instant.now().toString())
            put(
                "properties",
                buildJsonObject {
                    put("\$lib", LIB_NAME)
                    put("app_version", appVersion)
                    put("platform", platform)
                    put("os_version", osVersion)
                },
            )
        }
        val (code, error) = postJson("$host/capture/", payload)
        return if (code != null && code in 200..299) {
            Result.success(code)
        } else {
            Result.failure(IllegalStateException(error ?: "PostHog verification failed"))
        }
    }

    private fun postJson(url: String, payload: JsonObject): Pair<Int?, String?> {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "AuraMusic/$appVersion ($platform)")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (res.isSuccessful) {
                    res.code to null
                } else {
                    val bodySnippet = runCatching { res.body.string().take(160) }.getOrNull().orEmpty()
                    res.code to "HTTP ${res.code}" + (if (bodySnippet.isNotBlank()) ": $bodySnippet" else "")
                }
            }
        } catch (e: Exception) {
            null to (e.message ?: "Request failed")
        }
    }

    private fun activeCredentials(): Pair<String, String>? {
        synchronized(fileLock) {
            if (runtimeApiKey.isNotBlank()) {
                return runtimeApiKey to runtimeHost.ifBlank { DEFAULT_POSTHOG_HOST }
            }
            if (buildApiKey.isNotBlank()) {
                return buildApiKey to buildHost.ifBlank { DEFAULT_POSTHOG_HOST }
            }
            return null
        }
    }

    private fun loadRuntimeConfigLocked() {
        val dir = storageDir ?: return
        val file = File(dir, CONFIG_FILE_NAME)
        if (!file.exists()) {
            runtimeApiKey = ""
            runtimeHost = ""
            return
        }
        runCatching {
            val props = Properties()
            file.inputStream().use { props.load(it) }
            runtimeApiKey = props.getProperty("apiKey").orEmpty().trim()
            val hostProp = props.getProperty("host").orEmpty().trim()
            runtimeHost = if (hostProp.isNotBlank()) normalizeHost(hostProp) else DEFAULT_POSTHOG_HOST
        }
    }

    private fun saveRuntimeConfigLocked(apiKey: String, host: String) {
        val dir = storageDir ?: return
        runCatching {
            val props = Properties()
            props.setProperty("apiKey", apiKey)
            props.setProperty("host", host)
            File(dir, CONFIG_FILE_NAME).outputStream().use { out ->
                props.store(out, "AuraMusic founder PostHog verification override")
            }
        }
    }

    private fun discoverPostHogProjectId(personalKey: String, queryHost: String): Result<String> {
        return try {
            val req = Request.Builder()
                .url("$queryHost/api/projects/")
                .header("Authorization", "Bearer $personalKey")
                .header("User-Agent", "AuraMusic/$appVersion ($platform)")
                .get()
                .build()
            httpClient.newCall(req).execute().use { res ->
                val body = res.body.string()
                if (!res.isSuccessful) {
                    return Result.failure(
                        IllegalStateException("PostHog project lookup failed (HTTP ${res.code}): ${body.take(140)}"),
                    )
                }
                val parsed = json.parseToJsonElement(body)
                val firstObj = when (parsed) {
                    is JsonArray -> parsed.firstOrNull()?.jsonObject
                    is JsonObject -> parsed["results"]?.jsonArray?.firstOrNull()?.jsonObject ?: parsed
                    else -> null
                }
                val id = firstObj?.get("id")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (id.isBlank()) {
                    Result.failure(IllegalStateException("No PostHog project returned for this Personal API key."))
                } else {
                    Result.success(id)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchPostHogEvents(
        personalKey: String,
        queryHost: String,
        projectId: String,
        eventName: String,
        limit: Int,
        lookbackDays: Long = 90L,
    ): Result<List<JsonObject>> {
        return try {
            val afterIso = Instant.now().minusSeconds(lookbackDays * 24L * 3600L).toString()
            val encodedAfter = java.net.URLEncoder.encode(afterIso, "UTF-8")
            val safeLimit = limit.coerceIn(1, 100)
            val url = "$queryHost/api/projects/$projectId/events/?event=$eventName&limit=$safeLimit&after=$encodedAfter"
            val req = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $personalKey")
                .header("User-Agent", "AuraMusic/$appVersion ($platform)")
                .get()
                .build()
            httpClient.newCall(req).execute().use { res ->
                val body = res.body.string()
                if (!res.isSuccessful) {
                    return Result.failure(
                        IllegalStateException("PostHog query failed (HTTP ${res.code}): ${body.take(140)}"),
                    )
                }
                val root = json.parseToJsonElement(body).jsonObject
                val results = root["results"]?.jsonArray.orEmpty().mapNotNull { it as? JsonObject }
                Result.success(results)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun queryInstallSourcesByDevice(
        personalKey: String,
        queryHost: String,
        projectId: String,
    ): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val sourceEvents = fetchPostHogEvents(personalKey, queryHost, projectId, "install_source_selected", 100)
            .getOrNull().orEmpty()
        for (obj in sourceEvents) {
            val id = obj["distinct_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val src = obj["properties"]?.jsonObject?.get("install_source")?.jsonPrimitive?.contentOrNull.orEmpty()
            if (id.isNotBlank() && src.isNotBlank() && id !in map) {
                map[id] = src.trim()
            }
        }
        val ratingEvents = fetchPostHogEvents(personalKey, queryHost, projectId, "experience_feedback", 100)
            .getOrNull().orEmpty()
        for (obj in ratingEvents) {
            val id = obj["distinct_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val src = obj["properties"]?.jsonObject?.get("install_source")?.jsonPrimitive?.contentOrNull.orEmpty()
            if (id.isNotBlank() && src.isNotBlank() && id !in map) {
                map[id] = src.trim()
            }
        }
        return map
    }

    private fun queryListenerEvents(
        personalKey: String,
        queryHost: String,
        projectId: String,
        limit: Int,
    ): Result<List<ListenerNameEntry>> {
        val raw = fetchPostHogEvents(personalKey, queryHost, projectId, "listener_named", limit, lookbackDays = 60L)
            .getOrElse { return Result.failure(it) }
        val deviceSources = queryInstallSourcesByDevice(personalKey, queryHost, projectId)
        val entries = raw.mapNotNull { obj ->
            val props = obj["properties"]?.jsonObject ?: return@mapNotNull null
            val listenerName = props["listener_name"]?.jsonPrimitive?.contentOrNull
                ?: props["name"]?.jsonPrimitive?.contentOrNull
                ?: return@mapNotNull null
            if (listenerName.isBlank()) return@mapNotNull null
            val distinctId = obj["distinct_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val directInstallSrc = props["install_source"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val mergedInstallSrc = directInstallSrc.ifBlank { deviceSources[distinctId].orEmpty() }
            ListenerNameEntry(
                name = listenerName.trim(),
                timestampIso = obj["timestamp"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                appVersion = props["app_version"]?.jsonPrimitive?.contentOrNull ?: "—",
                platform = props["platform"]?.jsonPrimitive?.contentOrNull ?: "—",
                distinctIdShort = distinctId.take(8),
                source = props["source"]?.jsonPrimitive?.contentOrNull ?: "onboarding",
                installSource = mergedInstallSrc,
            )
        }.sortedByDescending { it.timestampIso }
        return Result.success(entries)
    }

    private fun queryExperienceRatingEvents(
        personalKey: String,
        queryHost: String,
        projectId: String,
        limit: Int,
    ): Result<List<ExperienceRatingEntry>> {
        val raw = fetchPostHogEvents(personalKey, queryHost, projectId, "experience_feedback", limit, lookbackDays = 180L)
            .getOrElse { return Result.failure(it) }
        val entries = raw.mapNotNull { obj ->
            val props = obj["properties"]?.jsonObject ?: return@mapNotNull null
            val stars = props["stars"]?.jsonPrimitive?.intOrNull?.coerceIn(1, 5) ?: return@mapNotNull null
            val distinctId = obj["distinct_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
            ExperienceRatingEntry(
                listenerName = props["listener_name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                stars = stars,
                comment = props["comment"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                installSource = props["install_source"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(),
                appVersion = props["app_version"]?.jsonPrimitive?.contentOrNull ?: "—",
                platform = props["platform"]?.jsonPrimitive?.contentOrNull ?: "—",
                androidSdk = props["android_sdk"]?.jsonPrimitive?.intOrNull,
                timestampIso = obj["timestamp"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                distinctIdShort = distinctId.take(8),
            )
        }.sortedByDescending { it.timestampIso }
        return Result.success(entries)
    }

    private fun queryInsightsDashboard(
        personalKey: String,
        queryHost: String,
        projectId: String,
    ): Result<PostHogInsightsSnapshot> {
        val hogQlAttempt = queryInsightsViaHogQl(personalKey, queryHost, projectId)
        if (hogQlAttempt.isSuccess) return hogQlAttempt

        val eventsAttempt = fetchRecentEventsPaginated(
            personalKey = personalKey,
            queryHost = queryHost,
            projectId = projectId,
            maxPages = 6,
            lookbackDays = 84L,
        )
        return eventsAttempt.map { rawEvents ->
            buildInsightsFromRawEvents(rawEvents, Instant.now(), fromHogQl = false)
        }
    }

    private fun runHogQlQuery(
        personalKey: String,
        queryHost: String,
        projectId: String,
        sql: String,
    ): Result<List<JsonArray>> {
        return try {
            val payload = buildJsonObject {
                put(
                    "query",
                    buildJsonObject {
                        put("kind", "HogQLQuery")
                        put("query", sql)
                    },
                )
            }.toString()
            val req = Request.Builder()
                .url("$queryHost/api/projects/$projectId/query/")
                .header("Authorization", "Bearer $personalKey")
                .header("User-Agent", "AuraMusic/$appVersion ($platform)")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(req).execute().use { res ->
                val body = res.body.string()
                if (!res.isSuccessful) {
                    return Result.failure(
                        IllegalStateException("HogQL query failed (HTTP ${res.code}): ${body.take(140)}"),
                    )
                }
                val root = json.parseToJsonElement(body).jsonObject
                val rows = root["results"]?.jsonArray.orEmpty().mapNotNull { it as? JsonArray }
                Result.success(rows)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun queryInsightsViaHogQl(
        personalKey: String,
        queryHost: String,
        projectId: String,
    ): Result<PostHogInsightsSnapshot> {
        val summarySql = """
            SELECT
                uniqExactIf(distinct_id, timestamp >= now() - INTERVAL 1 DAY) AS dau,
                uniqExactIf(distinct_id, timestamp >= now() - INTERVAL 7 DAY) AS wau,
                uniqExactIf(distinct_id, timestamp >= now() - INTERVAL 30 DAY) AS mau,
                countIf(event = 'app_installed' AND timestamp >= now() - INTERVAL 1 DAY) AS installs_today,
                countIf(event = 'app_installed' AND timestamp >= now() - INTERVAL 7 DAY) AS installs_7d,
                countIf(event = 'app_installed' AND timestamp >= now() - INTERVAL 30 DAY) AS installs_30d,
                countIf(event = 'track_played' AND timestamp >= now() - INTERVAL 1 DAY) AS plays_today,
                countIf(event = 'track_played' AND timestamp >= now() - INTERVAL 7 DAY) AS plays_7d,
                countIf(event = 'track_played' AND timestamp >= now() - INTERVAL 30 DAY) AS plays_30d,
                countIf(event = 'track_downloaded' AND timestamp >= now() - INTERVAL 30 DAY) AS downloads_30d,
                countIf(event = 'search_performed' AND timestamp >= now() - INTERVAL 30 DAY) AS searches_30d,
                uniqExactIf(distinct_id, event = 'app_installed' AND timestamp >= now() - INTERVAL 90 DAY) AS funnel_installed,
                uniqExactIf(distinct_id, event = 'listener_named' AND timestamp >= now() - INTERVAL 90 DAY) AS funnel_named,
                uniqExactIf(distinct_id, event = 'track_played' AND timestamp >= now() - INTERVAL 90 DAY) AS funnel_played,
                uniqExactIf(distinct_id, event = 'feature_used' AND timestamp >= now() - INTERVAL 90 DAY) AS funnel_feature,
                uniqExactIf(distinct_id, event = 'experience_feedback' AND timestamp >= now() - INTERVAL 90 DAY) AS funnel_rated,
                count() AS sampled
            FROM events
            WHERE timestamp >= now() - INTERVAL 90 DAY
        """.trimIndent()

        val summaryRows = runHogQlQuery(personalKey, queryHost, projectId, summarySql)
            .getOrElse { return Result.failure(it) }
        val r = summaryRows.firstOrNull() ?: return Result.failure(IllegalStateException("Empty HogQL summary"))
        fun rowInt(idx: Int): Int = r.getOrNull(idx)?.jsonPrimitive?.intOrNull ?: 0

        val dau = rowInt(0)
        val wau = rowInt(1)
        val mau = rowInt(2)
        val stickiness = if (mau > 0) ((dau * 100f) / mau).toInt().coerceIn(0, 100) else 0

        val dailySql = """
            SELECT
                toString(toDate(timestamp)) AS day_str,
                uniqExact(distinct_id) AS active_users,
                countIf(event = 'track_played') AS plays,
                countIf(event = 'app_installed') AS installs,
                countIf(event IN ('app_opened', 'track_played', 'app_installed', 'feature_used')) AS activity_score
            FROM events
            WHERE timestamp >= now() - INTERVAL 84 DAY
            GROUP BY day_str
            ORDER BY day_str ASC
        """.trimIndent()
        val dailyRows = runHogQlQuery(personalKey, queryHost, projectId, dailySql).getOrNull().orEmpty()
        val dailyMap = mutableMapOf<String, DailyAnalyticsPoint>()
        val scoreMap = mutableMapOf<String, Int>()
        for (row in dailyRows) {
            val d = row.getOrNull(0)?.jsonPrimitive?.contentOrNull.orEmpty().take(10)
            if (d.isBlank()) continue
            dailyMap[d] = DailyAnalyticsPoint(
                date = d,
                activeUsers = row.getOrNull(1)?.jsonPrimitive?.intOrNull ?: 0,
                plays = row.getOrNull(2)?.jsonPrimitive?.intOrNull ?: 0,
                installs = row.getOrNull(3)?.jsonPrimitive?.intOrNull ?: 0,
            )
            scoreMap[d] = row.getOrNull(4)?.jsonPrimitive?.intOrNull ?: 0
        }

        val heatmapSql = """
            SELECT
                toDayOfWeek(timestamp) - 1 AS dow,
                toHour(timestamp) AS hr,
                count() AS cnt
            FROM events
            WHERE timestamp >= now() - INTERVAL 60 DAY
              AND event IN ('app_opened', 'track_played', 'feature_used')
            GROUP BY dow, hr
        """.trimIndent()
        val heatMatrix = Array(7) { IntArray(24) }
        for (row in runHogQlQuery(personalKey, queryHost, projectId, heatmapSql).getOrNull().orEmpty()) {
            val dow = (row.getOrNull(0)?.jsonPrimitive?.intOrNull ?: -1)
            val hr = (row.getOrNull(1)?.jsonPrimitive?.intOrNull ?: -1)
            val cnt = row.getOrNull(2)?.jsonPrimitive?.intOrNull ?: 0
            if (dow in 0..6 && hr in 0..23) heatMatrix[dow][hr] = cnt
        }

        fun breakdownMap(sql: String): Map<String, Int> {
            val out = linkedMapOf<String, Int>()
            for (row in runHogQlQuery(personalKey, queryHost, projectId, sql).getOrNull().orEmpty()) {
                val k = row.getOrNull(0)?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val v = row.getOrNull(1)?.jsonPrimitive?.intOrNull ?: 0
                if (k.isNotBlank() && v > 0) out[k] = v
            }
            return out
        }

        val topFeatures = breakdownMap(
            "SELECT properties.feature AS k, count() AS c FROM events WHERE event = 'feature_used' AND timestamp >= now() - INTERVAL 60 DAY GROUP BY k ORDER BY c DESC LIMIT 12",
        )
        val formats = breakdownMap(
            "SELECT upper(properties.format) AS k, count() AS c FROM events WHERE event = 'track_downloaded' AND timestamp >= now() - INTERVAL 60 DAY GROUP BY k ORDER BY c DESC LIMIT 8",
        )
        val searchSources = breakdownMap(
            "SELECT properties.source AS k, count() AS c FROM events WHERE event = 'search_performed' AND timestamp >= now() - INTERVAL 60 DAY GROUP BY k ORDER BY c DESC LIMIT 8",
        )
        val platforms = breakdownMap(
            "SELECT properties.platform AS k, uniqExact(distinct_id) AS c FROM events WHERE timestamp >= now() - INTERVAL 30 DAY GROUP BY k ORDER BY c DESC LIMIT 8",
        )
        val versions = breakdownMap(
            "SELECT properties.app_version AS k, uniqExact(distinct_id) AS c FROM events WHERE timestamp >= now() - INTERVAL 30 DAY GROUP BY k ORDER BY c DESC LIMIT 8",
        )
        val installSources = breakdownMap(
            "SELECT properties.install_source AS k, uniqExact(distinct_id) AS c FROM events WHERE properties.install_source IS NOT NULL AND timestamp >= now() - INTERVAL 90 DAY GROUP BY k ORDER BY c DESC LIMIT 12",
        )

        val retentionSql = """
            SELECT
                toString(toStartOfWeek(minIf(timestamp, event = 'app_installed'), 1)) AS cohort_week,
                count() AS cohort_size,
                countIf(dateDiff('day', minIf(timestamp, event = 'app_installed'), max(timestamp)) >= 1) AS d1,
                countIf(dateDiff('day', minIf(timestamp, event = 'app_installed'), max(timestamp)) >= 7) AS d7,
                countIf(dateDiff('day', minIf(timestamp, event = 'app_installed'), max(timestamp)) >= 14) AS d14,
                countIf(dateDiff('day', minIf(timestamp, event = 'app_installed'), max(timestamp)) >= 30) AS d30
            FROM (
                SELECT distinct_id, event, timestamp
                FROM events
                WHERE timestamp >= now() - INTERVAL 60 DAY
            )
            GROUP BY distinct_id
            HAVING minIf(timestamp, event = 'app_installed') > toDateTime('2020-01-01')
        """.trimIndent()

        // Aggregate per-user SQL rows by cohort_week safely in Kotlin
        val cohortAggSql = """
            SELECT
                distinct_id,
                toString(toDate(minIf(timestamp, event = 'app_installed'))) AS first_day,
                toString(toDate(max(timestamp))) AS last_day
            FROM events
            WHERE timestamp >= now() - INTERVAL 60 DAY
            GROUP BY distinct_id
            HAVING first_day >= '2020-01-01'
        """.trimIndent()
        val installDaysHog = mutableMapOf<String, java.time.LocalDate>()
        val activeDaysHog = mutableMapOf<String, Set<java.time.LocalDate>>()
        for (row in runHogQlQuery(personalKey, queryHost, projectId, cohortAggSql).getOrNull().orEmpty()) {
            val uid = row.getOrNull(0)?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val fStr = row.getOrNull(1)?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val lStr = row.getOrNull(2)?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val fDate = runCatching { java.time.LocalDate.parse(fStr) }.getOrNull()
            val lDate = runCatching { java.time.LocalDate.parse(lStr) }.getOrNull()
            if (uid.isNotBlank() && fDate != null && lDate != null) {
                installDaysHog[uid] = fDate
                activeDaysHog[uid] = setOf(fDate, lDate)
            }
        }
        val retentionCohorts = buildRetentionCohorts(installDaysHog, activeDaysHog)

        val todayDate = java.time.LocalDate.now(java.time.ZoneOffset.UTC)
        val series30d = (29L downTo 0L).map { offset ->
            val dStr = todayDate.minusDays(offset).toString()
            dailyMap[dStr] ?: DailyAnalyticsPoint(dStr, 0, 0, 0)
        }
        val contrib84d = (83L downTo 0L).map { offset ->
            val dStr = todayDate.minusDays(offset).toString()
            dStr to (scoreMap[dStr] ?: 0)
        }
        val funnelSteps = buildFunnelSteps(
            installed = rowInt(11),
            named = rowInt(12),
            played = rowInt(13),
            featureUsed = rowInt(14),
            rated = rowInt(15),
        )

        return Result.success(
            PostHogInsightsSnapshot(
                dau = dau,
                wau = wau,
                mau = mau,
                stickinessPct = stickiness,
                installsToday = rowInt(3),
                installs7d = rowInt(4),
                installs30d = rowInt(5),
                playsToday = rowInt(6),
                plays7d = rowInt(7),
                plays30d = rowInt(8),
                downloads30d = rowInt(9),
                searches30d = rowInt(10),
                dailySeries30d = series30d,
                contribution84d = contrib84d,
                peakHeatmap7x24 = heatMatrix.map { it.toList() },
                topFeatures = topFeatures,
                downloadFormats = formats,
                searchSources = searchSources,
                platformBreakdown = platforms,
                versionBreakdown = versions,
                installSourceBreakdown = installSources,
                funnel = funnelSteps,
                retentionCohorts = retentionCohorts,
                totalEventsSampled = rowInt(16),
                fromHogQl = true,
            ),
        )
    }

    private fun fetchRecentEventsPaginated(
        personalKey: String,
        queryHost: String,
        projectId: String,
        maxPages: Int,
        lookbackDays: Long,
    ): Result<List<JsonObject>> {
        return try {
            val all = mutableListOf<JsonObject>()
            val afterIso = Instant.now().minusSeconds(lookbackDays * 24L * 3600L).toString()
            var nextUrl: String? =
                "$queryHost/api/projects/$projectId/events/?limit=100&after=${java.net.URLEncoder.encode(afterIso, "UTF-8")}"
            var page = 0
            while (nextUrl != null && page < maxPages) {
                val req = Request.Builder()
                    .url(nextUrl)
                    .header("Authorization", "Bearer $personalKey")
                    .header("User-Agent", "AuraMusic/$appVersion ($platform)")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    val body = res.body.string()
                    if (!res.isSuccessful) {
                        if (all.isNotEmpty()) return Result.success(all)
                        return Result.failure(IllegalStateException("PostHog query failed (HTTP ${res.code})"))
                    }
                    val root = json.parseToJsonElement(body).jsonObject
                    val results = root["results"]?.jsonArray.orEmpty().mapNotNull { it as? JsonObject }
                    all.addAll(results)
                    nextUrl = root["next"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                }
                page++
            }
            Result.success(all)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun buildInsightsFromRawEvents(
        events: List<JsonObject>,
        now: Instant = Instant.now(),
        fromHogQl: Boolean = false,
    ): PostHogInsightsSnapshot {
        val zone = java.time.ZoneOffset.UTC
        val today = now.atZone(zone).toLocalDate()
        val cut1d = now.minusSeconds(1L * 86400L)
        val cut7d = now.minusSeconds(7L * 86400L)
        val cut30d = now.minusSeconds(30L * 86400L)

        val dauUsers = mutableSetOf<String>()
        val wauUsers = mutableSetOf<String>()
        val mauUsers = mutableSetOf<String>()
        val funnelInstall = mutableSetOf<String>()
        val funnelNamed = mutableSetOf<String>()
        val funnelPlayed = mutableSetOf<String>()
        val funnelFeature = mutableSetOf<String>()
        val funnelRated = mutableSetOf<String>()

        var installsToday = 0
        var installs7d = 0
        var installs30d = 0
        var playsToday = 0
        var plays7d = 0
        var plays30d = 0
        var downloads30d = 0
        var searches30d = 0

        val dayUsers = mutableMapOf<String, MutableSet<String>>()
        val dayPlays = mutableMapOf<String, Int>()
        val dayInstalls = mutableMapOf<String, Int>()
        val dayActivity = mutableMapOf<String, Int>()
        val heatMatrix = Array(7) { IntArray(24) }

        val features = mutableMapOf<String, Int>()
        val formats = mutableMapOf<String, Int>()
        val searchSrc = mutableMapOf<String, Int>()
        val platformUsers = mutableMapOf<String, MutableSet<String>>()
        val versionUsers = mutableMapOf<String, MutableSet<String>>()
        val sourceUsers = mutableMapOf<String, MutableSet<String>>()
        val installDateByUser = mutableMapOf<String, java.time.LocalDate>()
        val activeDatesByUser = mutableMapOf<String, MutableSet<java.time.LocalDate>>()

        for (obj in events) {
            val event = obj["event"]?.jsonPrimitive?.contentOrNull ?: continue
            val distinctId = obj["distinct_id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val tsStr = obj["timestamp"]?.jsonPrimitive?.contentOrNull ?: continue
            val ts = runCatching { Instant.parse(tsStr) }.getOrNull() ?: continue
            val zoned = ts.atZone(zone)
            val localDate = zoned.toLocalDate()
            val dateStr = localDate.toString()
            val props = obj["properties"]?.jsonObject

            if (distinctId.isNotBlank()) {
                if (!ts.isBefore(cut1d)) dauUsers.add(distinctId)
                if (!ts.isBefore(cut7d)) wauUsers.add(distinctId)
                if (!ts.isBefore(cut30d)) mauUsers.add(distinctId)
                dayUsers.getOrPut(dateStr) { mutableSetOf() }.add(distinctId)
                activeDatesByUser.getOrPut(distinctId) { mutableSetOf() }.add(localDate)
            }

            when (event) {
                "app_installed" -> {
                    if (distinctId.isNotBlank()) {
                        funnelInstall.add(distinctId)
                        val prev = installDateByUser[distinctId]
                        if (prev == null || localDate.isBefore(prev)) {
                            installDateByUser[distinctId] = localDate
                        }
                    }
                    if (!ts.isBefore(cut1d)) installsToday++
                    if (!ts.isBefore(cut7d)) installs7d++
                    if (!ts.isBefore(cut30d)) installs30d++
                    dayInstalls[dateStr] = (dayInstalls[dateStr] ?: 0) + 1
                }
                "listener_named" -> if (distinctId.isNotBlank()) funnelNamed.add(distinctId)
                "track_played" -> {
                    if (distinctId.isNotBlank()) funnelPlayed.add(distinctId)
                    if (!ts.isBefore(cut1d)) playsToday++
                    if (!ts.isBefore(cut7d)) plays7d++
                    if (!ts.isBefore(cut30d)) plays30d++
                    dayPlays[dateStr] = (dayPlays[dateStr] ?: 0) + 1
                }
                "track_downloaded" -> {
                    if (!ts.isBefore(cut30d)) downloads30d++
                    val fmt = props?.get("format")?.jsonPrimitive?.contentOrNull?.trim()?.uppercase().orEmpty()
                    if (fmt.isNotBlank()) formats[fmt] = (formats[fmt] ?: 0) + 1
                }
                "search_performed" -> {
                    if (!ts.isBefore(cut30d)) searches30d++
                    val src = props?.get("source")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (src.isNotBlank()) searchSrc[src] = (searchSrc[src] ?: 0) + 1
                }
                "feature_used" -> {
                    if (distinctId.isNotBlank()) funnelFeature.add(distinctId)
                    val feat = props?.get("feature")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                    if (feat.isNotBlank()) features[feat] = (features[feat] ?: 0) + 1
                }
                "experience_feedback" -> if (distinctId.isNotBlank()) funnelRated.add(distinctId)
            }

            if (event == "app_opened" || event == "track_played" || event == "feature_used" || event == "app_installed") {
                dayActivity[dateStr] = (dayActivity[dateStr] ?: 0) + 1
            }
            if (event == "app_opened" || event == "track_played" || event == "feature_used") {
                val dow = (zoned.dayOfWeek.value - 1).coerceIn(0, 6)
                val hr = zoned.hour.coerceIn(0, 23)
                heatMatrix[dow][hr]++
            }

            if (distinctId.isNotBlank() && props != null) {
                val plat = props["platform"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (plat.isNotBlank() && !ts.isBefore(cut30d)) {
                    platformUsers.getOrPut(plat) { mutableSetOf() }.add(distinctId)
                }
                val ver = props["app_version"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (ver.isNotBlank() && !ts.isBefore(cut30d)) {
                    versionUsers.getOrPut(ver) { mutableSetOf() }.add(distinctId)
                }
                val instSrc = props["install_source"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (instSrc.isNotBlank()) {
                    sourceUsers.getOrPut(instSrc) { mutableSetOf() }.add(distinctId)
                }
            }
        }

        val series30d = (29L downTo 0L).map { offset ->
            val dStr = today.minusDays(offset).toString()
            DailyAnalyticsPoint(
                date = dStr,
                activeUsers = dayUsers[dStr]?.size ?: 0,
                plays = dayPlays[dStr] ?: 0,
                installs = dayInstalls[dStr] ?: 0,
            )
        }
        val contrib84d = (83L downTo 0L).map { offset ->
            val dStr = today.minusDays(offset).toString()
            dStr to (dayActivity[dStr] ?: 0)
        }

        val mau = mauUsers.size
        val stickiness = if (mau > 0) ((dauUsers.size * 100f) / mau).toInt().coerceIn(0, 100) else 0

        return PostHogInsightsSnapshot(
            dau = dauUsers.size,
            wau = wauUsers.size,
            mau = mau,
            stickinessPct = stickiness,
            installsToday = installsToday,
            installs7d = installs7d,
            installs30d = installs30d,
            playsToday = playsToday,
            plays7d = plays7d,
            plays30d = plays30d,
            downloads30d = downloads30d,
            searches30d = searches30d,
            dailySeries30d = series30d,
            contribution84d = contrib84d,
            peakHeatmap7x24 = heatMatrix.map { it.toList() },
            topFeatures = features.entries.sortedByDescending { it.value }.take(12).associate { it.key to it.value },
            downloadFormats = formats.entries.sortedByDescending { it.value }.take(8).associate { it.key to it.value },
            searchSources = searchSrc.entries.sortedByDescending { it.value }.take(8).associate { it.key to it.value },
            platformBreakdown = platformUsers.entries.sortedByDescending { it.value.size }.associate { it.key to it.value.size },
            versionBreakdown = versionUsers.entries.sortedByDescending { it.value.size }.associate { it.key to it.value.size },
            installSourceBreakdown = sourceUsers.entries.sortedByDescending { it.value.size }.associate { it.key to it.value.size },
            funnel = buildFunnelSteps(
                installed = funnelInstall.size,
                named = funnelNamed.size,
                played = funnelPlayed.size,
                featureUsed = funnelFeature.size,
                rated = funnelRated.size,
            ),
            retentionCohorts = buildRetentionCohorts(installDateByUser, activeDatesByUser),
            totalEventsSampled = events.size,
            fromHogQl = fromHogQl,
        )
    }

    internal fun buildRetentionCohorts(
        installDates: Map<String, java.time.LocalDate>,
        activeDatesByUser: Map<String, Set<java.time.LocalDate>>,
    ): List<RetentionCohortRow> {
        if (installDates.isEmpty()) return emptyList()
        val weekBuckets = sortedMapOf<java.time.LocalDate, MutableList<String>>(reverseOrder())
        for ((uid, installDate) in installDates) {
            val weekStart = installDate.with(java.time.DayOfWeek.MONDAY)
            weekBuckets.getOrPut(weekStart) { mutableListOf() }.add(uid)
        }
        val formatter = java.time.format.DateTimeFormatter.ofPattern("dd MMM", java.util.Locale.US)
        return weekBuckets.entries.take(4).map { (weekStart, users) ->
            val size = users.size.coerceAtLeast(1)
            var d1 = 0
            var d7 = 0
            var d14 = 0
            var d30 = 0
            for (uid in users) {
                val installedOn = installDates[uid] ?: continue
                val days = activeDatesByUser[uid].orEmpty()
                val maxGap = days.maxOfOrNull { java.time.temporal.ChronoUnit.DAYS.between(installedOn, it) } ?: 0L
                if (maxGap >= 1L) d1++
                if (maxGap >= 7L) d7++
                if (maxGap >= 14L) d14++
                if (maxGap >= 30L) d30++
            }
            RetentionCohortRow(
                cohortLabel = weekStart.format(formatter),
                cohortSize = users.size,
                day1Pct = ((d1 * 100f) / size).toInt().coerceIn(0, 100),
                day7Pct = ((d7 * 100f) / size).toInt().coerceIn(0, 100),
                day14Pct = ((d14 * 100f) / size).toInt().coerceIn(0, 100),
                day30Pct = ((d30 * 100f) / size).toInt().coerceIn(0, 100),
            )
        }
    }

    internal fun buildFunnelSteps(
        installed: Int,
        named: Int,
        played: Int,
        featureUsed: Int,
        rated: Int,
    ): List<FunnelStep> {
        val raw = listOf(
            "App Installed" to installed,
            "Named Profile" to named,
            "Played Track" to played,
            "Used Feature" to featureUsed,
            "Rated ★" to rated,
        )
        val top = raw.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
        return raw.map { (label, count) ->
            FunnelStep(
                label = label,
                users = count,
                percentOfTop = ((count.toFloat() / top.toFloat()) * 100f).coerceIn(0f, 100f),
            )
        }
    }

    private fun loadReadConfigLocked() {
        val dir = storageDir ?: return
        val file = File(dir, READ_CONFIG_FILE_NAME)
        if (!file.exists()) {
            readApiKey = ""
            readHost = ""
            readProjectId = ""
            return
        }
        runCatching {
            val props = Properties()
            file.inputStream().use { props.load(it) }
            readApiKey = props.getProperty("apiKey").orEmpty().trim()
            val hostProp = props.getProperty("host").orEmpty().trim()
            readHost = if (hostProp.isNotBlank()) normalizeQueryHost(hostProp) else ""
            readProjectId = props.getProperty("projectId").orEmpty().trim()
        }
    }

    private fun saveReadConfigLocked(apiKey: String, host: String, projectId: String) {
        val dir = storageDir ?: return
        runCatching {
            val props = Properties()
            props.setProperty("apiKey", apiKey)
            props.setProperty("host", host)
            props.setProperty("projectId", projectId)
            File(dir, READ_CONFIG_FILE_NAME).outputStream().use { out ->
                props.store(out, "AuraMusic founder device-only PostHog read config")
            }
        }
    }

    private fun queuedCountLocked(): Int {
        val dir = storageDir ?: return 0
        val file = File(dir, QUEUE_FILE_NAME)
        if (!file.exists()) return 0
        return runCatching { file.readLines().count { it.isNotBlank() } }.getOrDefault(0)
    }

    private fun publishStatus() {
        _status.value = synchronized(fileLock) {
            val source = when {
                runtimeApiKey.isNotBlank() -> AnalyticsConfigSource.RUNTIME_OVERRIDE
                buildApiKey.isNotBlank() -> AnalyticsConfigSource.BUILD_CONFIG
                else -> AnalyticsConfigSource.NONE
            }
            val key = when (source) {
                AnalyticsConfigSource.RUNTIME_OVERRIDE -> runtimeApiKey
                AnalyticsConfigSource.BUILD_CONFIG -> buildApiKey
                AnalyticsConfigSource.NONE -> ""
            }
            val host = when (source) {
                AnalyticsConfigSource.RUNTIME_OVERRIDE -> runtimeHost.ifBlank { DEFAULT_POSTHOG_HOST }
                AnalyticsConfigSource.BUILD_CONFIG -> buildHost.ifBlank { DEFAULT_POSTHOG_HOST }
                AnalyticsConfigSource.NONE -> buildHost.ifBlank { DEFAULT_POSTHOG_HOST }
            }
            AnalyticsConnectionStatus(
                isConfigured = source != AnalyticsConfigSource.NONE,
                source = source,
                host = host,
                maskedKey = maskKey(key),
                queuedEvents = queuedCountLocked(),
                sentThisSession = sentSessionCounter.get(),
                lastHttpCode = lastHttpCode,
                lastError = lastError,
                lastSuccessAtMs = lastSuccessAtMs,
                hasReadKey = readApiKey.isNotBlank() && readProjectId.isNotBlank(),
                readProjectId = readProjectId,
                readKeyMasked = maskKey(readApiKey),
            )
        }
    }
}
