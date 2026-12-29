package com.music.bitchord.data.announcements

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.music.bitchord.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

object RemoteAnnouncementsManager {

    private const val PREFS_NAME = "remote_announcements"
    private const val KEY_SEEN_IDS = "seen_ids"
    private const val KEY_DEBUG_URL = "debug_override_url"
    private const val KEY_DAILY_DATE = "daily_popup_date"
    private const val KEY_DAILY_COUNT = "daily_popup_count"

    const val MAX_DAILY_POPUPS = 2

    private const val DEFAULT_LOCAL_URL = "http://192.168.1.21:4173/api/announcements"
    private const val DEFAULT_PROD_URL = "https://auramusic-web-psi.vercel.app/api/announcements"

    private const val CONNECT_TIMEOUT_MS = 2200
    private const val READ_TIMEOUT_MS = 2200

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _activeAnnouncement = MutableStateFlow<RemoteAnnouncement?>(null)
    val activeAnnouncement: StateFlow<RemoteAnnouncement?> = _activeAnnouncement.asStateFlow()

    private val _controls = MutableStateFlow(RemoteControls())
    val controls: StateFlow<RemoteControls> = _controls.asStateFlow()

    private val _bannerDismissed = MutableStateFlow(false)
    val bannerDismissed: StateFlow<Boolean> = _bannerDismissed.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    fun isFeatureEnabled(flag: String, default: Boolean = true): Boolean {
        return _controls.value.featureFlags[flag] ?: default
    }

    fun dismissBanner() {
        _bannerDismissed.value = true
    }

    /** Returns how many remote popups are still allowed today for this user (0..MAX_DAILY_POPUPS). */
    fun popupsRemainingToday(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val storedDate = prefs.getString(KEY_DAILY_DATE, "") ?: ""
        val used = if (storedDate == today) prefs.getInt(KEY_DAILY_COUNT, 0) else 0
        return (MAX_DAILY_POPUPS - used).coerceIn(0, MAX_DAILY_POPUPS)
    }

    private fun recordPopupShownToday(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        val storedDate = prefs.getString(KEY_DAILY_DATE, "") ?: ""
        val nextCount = if (storedDate == today) prefs.getInt(KEY_DAILY_COUNT, 0) + 1 else 1
        prefs.edit()
            .putString(KEY_DAILY_DATE, today)
            .putInt(KEY_DAILY_COUNT, nextCount)
            .apply()
    }

    fun resolveEndpointUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (BuildConfig.DEBUG) {
            val custom = prefs.getString(KEY_DEBUG_URL, null)?.trim().orEmpty()
            if (custom.isNotEmpty()) return custom
            return DEFAULT_LOCAL_URL
        }
        return DEFAULT_PROD_URL
    }

    fun fetchOnStartup(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (isLowRamDevice(ctx) || !isOnline(ctx)) return
        scope.launch {
            fetchNow(ctx)
        }
    }

    fun resetSeenAndRefresh(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        _bannerDismissed.value = false
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_SEEN_IDS)
            .remove(KEY_DAILY_DATE)
            .remove(KEY_DAILY_COUNT)
            .apply()
        if (!isOnline(ctx)) return
        scope.launch {
            fetchNow(ctx)
        }
    }

    fun dismissCurrent(markAsSeen: Boolean = true) {
        val current = _activeAnnouncement.value ?: return
        if (markAsSeen && current.showOnce) {
            markSeen(current.id)
        }
        _activeAnnouncement.value = null
    }

    private fun markSeen(id: String) {
        val ctx = appContext ?: return
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seen = prefs.getStringSet(KEY_SEEN_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        seen.add(id)
        prefs.edit().putStringSet(KEY_SEEN_IDS, seen).apply()
    }

    private fun isLowRamDevice(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            am?.isLowRamDevice == true
        } catch (_: Exception) {
            false
        }
    }

    private fun isOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    private fun fetchNow(context: Context) {
        val endpoint = resolveEndpointUrl(context)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                useCaches = false
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val config = RemoteAnnouncementParser.parseConfig(body)
            _controls.value = config.controls
            if (config.controls.maintenanceBanner.enabled) {
                _bannerDismissed.value = false
            }

            // Prune seen IDs for deleted/expired cards so storage stays tiny
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val validIds = config.cards.map { it.id }.toSet()
            val rawSeen = prefs.getStringSet(KEY_SEEN_IDS, emptySet()) ?: emptySet()
            val prunedSeen = rawSeen.intersect(validIds)
            if (prunedSeen.size != rawSeen.size) {
                prefs.edit().putStringSet(KEY_SEEN_IDS, prunedSeen).apply()
            }

            // Enforce max 2 popups per day per user
            if (popupsRemainingToday(context) <= 0) {
                _activeAnnouncement.value = null
                return
            }

            val chosen = RemoteAnnouncementParser.selectActiveAnnouncement(
                cards = config.cards,
                seenIds = prunedSeen,
                appVersion = BuildConfig.VERSION_NAME,
            )?.let { card ->
                card.copy(imageUrl = RemoteAnnouncementParser.resolveImageUrl(card.imageUrl, endpoint))
            }
            if (chosen != null) {
                recordPopupShownToday(context)
            }
            _activeAnnouncement.value = chosen
        } catch (_: Exception) {
            // Silent fail: remote cards must never break startup, cause lag, or block offline playback
        } finally {
            conn?.disconnect()
        }
    }
}
