package com.music.bitchord.data.announcements

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.URI
import java.time.Instant
import java.time.OffsetDateTime

@Serializable
data class RemoteAnnouncement(
    val id: String = "",
    val enabled: Boolean = true,
    val type: String = "greeting",
    val layout: String = "glass_center",
    val textAlign: String = "center",
    val fontStyle: String = "clean",
    val signatureFontStyle: String = "script",
    val letterSpacing: String = "normal",
    val autoSizeText: Boolean = true,
    val priority: Int = 0,
    val startAt: String = "",
    val endAt: String = "",
    val badge: String = "",
    val title: String = "",
    val subtitle: String = "",
    val message: String = "",
    val signature: String = "",
    val accentColor: String = "#5CE1E6",
    val secondaryColor: String = "#9B6BFF",
    val titleColor: String = "#F5F7FB",
    val titleColor2: String = "",
    val titleColor3: String = "",
    val subtitleColor: String = "#B0B7C6",
    val messageColor: String = "#DCE1EC",
    val signatureColor: String = "",
    val signatureColor2: String = "",
    val signatureColor3: String = "",
    val ctaTextColor: String = "",
    val imageUrl: String = "",
    val imageOpacity: Float = 0.48f,
    val scrimOpacity: Float = 0.72f,
    val imageBlur: Float = 0f,
    val ctaLabel: String = "Got it",
    val ctaUrl: String = "",
    val secondaryCtaLabel: String = "",
    val dismissible: Boolean = true,
    val showOnce: Boolean = true,
    val autoDeleteOnExpire: Boolean = true,
    val targetMinVersion: String = "",
    val targetMaxVersion: String = "",
    val moodPrompt: String = "",
)

@Serializable
data class RemoteMaintenanceBanner(
    val enabled: Boolean = false,
    val message: String = "",
    val tone: String = "info",
)

@Serializable
data class RemoteControls(
    val latestVersion: String = "",
    val minSupportedVersion: String = "",
    val forceUpdateMessage: String = "",
    val maintenanceBanner: RemoteMaintenanceBanner = RemoteMaintenanceBanner(),
    val featureFlags: Map<String, Boolean> = emptyMap(),
)

@Serializable
data class RemoteAnnouncementsConfig(
    val version: Int = 1,
    val updatedAt: String = "",
    val controls: RemoteControls = RemoteControls(),
    val cards: List<RemoteAnnouncement> = emptyList(),
)

object RemoteAnnouncementParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun parseConfig(rawJson: String): RemoteAnnouncementsConfig {
        val decoded = json.decodeFromString<RemoteAnnouncementsConfig>(rawJson)
        return decoded.copy(
            cards = decoded.cards
                .filter { it.id.isNotBlank() }
                .map {
                    it.copy(
                        id = it.id.trim(),
                        type = it.type.trim().lowercase().ifEmpty { "greeting" },
                        layout = it.layout.trim().lowercase().ifEmpty { "glass_center" },
                        textAlign = it.textAlign.trim().lowercase().ifEmpty { "center" },
                        fontStyle = it.fontStyle.trim().lowercase().ifEmpty { "clean" },
                        signatureFontStyle = it.signatureFontStyle.trim().lowercase().ifEmpty { "script" },
                        letterSpacing = it.letterSpacing.trim().lowercase().ifEmpty { "normal" },
                        accentColor = it.accentColor.trim().ifEmpty { "#5CE1E6" },
                        secondaryColor = it.secondaryColor.trim().ifEmpty { "#9B6BFF" },
                        ctaLabel = it.ctaLabel.trim().ifEmpty { "Got it" },
                    )
                }
        )
    }

    /** Exact shared auto-sizing formula matching website/public/admin/index.html. */
    fun computeAutoTitleSizeSp(text: String, autoSize: Boolean = true): Float {
        if (!autoSize) return 22f
        val len = text.trim().length
        return when {
            len <= 22 -> 24f
            len <= 40 -> 20f
            len <= 65 -> 18f
            else -> 16f
        }
    }

    fun computeAutoMessageSizeSp(text: String, autoSize: Boolean = true): Float {
        if (!autoSize) return 14f
        val len = text.trim().length
        return when {
            len <= 90 -> 15f
            len <= 180 -> 14f
            len <= 300 -> 13f
            else -> 12.5f
        }
    }

    fun computeAutoCtaSizeSp(text: String): Float {
        return if (text.trim().length > 18) 12.5f else 14f
    }

    /** Returns 1, 2, or 3 non-blank hex color strings for solid or gradient text. */
    fun resolveColorStops(c1: String, c2: String, c3: String, fallback: String): List<String> {
        val stops = listOf(c1, c2, c3).map { it.trim() }.filter { it.isNotEmpty() }
        return stops.ifEmpty { listOf(fallback) }
    }

    /** Resolves relative `/cards/...` URLs against the active endpoint origin. */
    fun resolveImageUrl(imageUrl: String, endpointUrl: String): String {
        val trimmed = imageUrl.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
        return try {
            val base = URI(endpointUrl)
            val portPart = if (base.port > 0) ":${base.port}" else ""
            val path = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
            "${base.scheme}://${base.host}$portPart$path"
        } catch (_: Exception) {
            trimmed
        }
    }

    /**
     * Picks the highest-priority announcement eligible right now.
     */
    fun selectActiveAnnouncement(
        cards: List<RemoteAnnouncement>,
        seenIds: Set<String>,
        appVersion: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): RemoteAnnouncement? {
        return cards
            .asSequence()
            .filter { it.enabled }
            .filter { !it.showOnce || it.id !in seenIds }
            .filter { isWithinSchedule(it.startAt, it.endAt, nowMillis) }
            .filter { isVersionMatch(appVersion, it.targetMinVersion, it.targetMaxVersion) }
            .sortedByDescending { it.priority }
            .firstOrNull()
    }

    internal fun parseEpochMillis(iso: String): Long? {
        if (iso.isBlank()) return null
        return try {
            OffsetDateTime.parse(iso).toInstant().toEpochMilli()
        } catch (_: Exception) {
            try {
                Instant.parse(iso).toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }
    }

    internal fun isWithinSchedule(startAt: String, endAt: String, nowMillis: Long): Boolean {
        val start = parseEpochMillis(startAt)
        if (start != null && nowMillis < start) return false
        val end = parseEpochMillis(endAt)
        if (end != null && nowMillis > end) return false
        return true
    }

    internal fun isVersionMatch(appVersion: String, minVersion: String, maxVersion: String): Boolean {
        if (minVersion.isNotBlank() && compareVersions(appVersion, minVersion) < 0) return false
        if (maxVersion.isNotBlank() && compareVersions(appVersion, maxVersion) > 0) return false
        return true
    }

    internal fun compareVersions(a: String, b: String): Int {
        val pa = a.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val pb = b.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val len = maxOf(pa.size, pb.size)
        for (i in 0 until len) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
