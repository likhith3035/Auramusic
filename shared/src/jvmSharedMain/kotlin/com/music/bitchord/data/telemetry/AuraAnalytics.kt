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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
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
    fun trackListenerNamed(name: String, source: String = "onboarding") {
        val cleanName = name.trim().take(40)
        if (cleanName.isBlank()) return
        val cleanSource = source.trim().takeIf { it.isNotBlank() }?.take(24) ?: "onboarding"
        val personProps = buildJsonObject {
            put("name", cleanName)
        }
        enqueueEvent(
            name = "listener_named",
            properties = mapOf(
                "listener_name" to JsonPrimitive(cleanName),
                "source" to JsonPrimitive(cleanSource),
                "\$set" to personProps,
            ),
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
            val (key, host, projectId) = synchronized(fileLock) {
                Triple(readApiKey, readHost.ifBlank { normalizeQueryHost(status.value.host) }, readProjectId)
            }
            if (key.isBlank() || projectId.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Add a device-only PostHog Personal Key (phx_...) to view recent names here."),
                )
            }
            queryListenerEvents(key, host, projectId, limit)
        }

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

    private fun queryListenerEvents(
        personalKey: String,
        queryHost: String,
        projectId: String,
        limit: Int,
    ): Result<List<ListenerNameEntry>> {
        return try {
            val afterIso = Instant.now().minusSeconds(30L * 24L * 3600L).toString()
            val encodedAfter = java.net.URLEncoder.encode(afterIso, "UTF-8")
            val safeLimit = limit.coerceIn(1, 100)
            val url = "$queryHost/api/projects/$projectId/events/?event=listener_named&limit=$safeLimit&after=$encodedAfter"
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
                val results = root["results"]?.jsonArray.orEmpty()
                val entries = results.mapNotNull { elem ->
                    val obj = elem as? JsonObject ?: return@mapNotNull null
                    val props = obj["properties"]?.jsonObject ?: return@mapNotNull null
                    val listenerName = props["listener_name"]?.jsonPrimitive?.contentOrNull
                        ?: props["name"]?.jsonPrimitive?.contentOrNull
                        ?: return@mapNotNull null
                    if (listenerName.isBlank()) return@mapNotNull null
                    ListenerNameEntry(
                        name = listenerName.trim(),
                        timestampIso = obj["timestamp"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        appVersion = props["app_version"]?.jsonPrimitive?.contentOrNull ?: "—",
                        platform = props["platform"]?.jsonPrimitive?.contentOrNull ?: "—",
                        distinctIdShort = obj["distinct_id"]?.jsonPrimitive?.contentOrNull.orEmpty().take(8),
                        source = props["source"]?.jsonPrimitive?.contentOrNull ?: "onboarding",
                    )
                }.sortedByDescending { it.timestampIso }
                Result.success(entries)
            }
        } catch (e: Exception) {
            Result.failure(e)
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
