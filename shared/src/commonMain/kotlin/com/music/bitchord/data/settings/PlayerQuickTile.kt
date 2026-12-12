package com.music.bitchord.data.settings

/**
 * User-customizable Control Center / Quick Settings action tiles shown on Now Playing.
 */
enum class PlayerQuickTile(
    val id: String,
    val label: String,
) {
    LIKE("like", "Like"),
    DOWNLOAD("download", "Download"),
    SLEEP_TIMER("sleep_timer", "Sleep Timer"),
    DJ_MODE("dj_mode", "DJ Mode"),
    VOICE("voice", "Aura Voice"),
    VISUALIZER("visualizer", "Visualizer"),
    LYRICS("lyrics", "Lyrics"),
    QUEUE("queue", "Queue"),
    SHUFFLE("shuffle", "Shuffle"),
    REPEAT("repeat", "Repeat"),
    AUTOPLAY("autoplay", "AutoPlay"),
    OUTPUT("output", "Output / Cast"),
    LISTEN_TOGETHER("listen_together", "Jam Party"),
    SHARE("share", "Share"),
    MORE("more", "More Menu"),
    ;

    companion object {
        val defaultActive: List<PlayerQuickTile> = listOf(
            LIKE,
            DOWNLOAD,
            SHARE,
            SLEEP_TIMER,
            DJ_MODE,
            MORE,
            VOICE,
        )

        const val DEFAULT_VISIBLE_COUNT = 6

        fun encodeOrder(tiles: List<PlayerQuickTile>): String =
            tiles.distinct().joinToString(",") { it.id }

        fun decodeOrder(raw: String?): List<PlayerQuickTile> {
            if (raw.isNullOrBlank()) return defaultActive
            val parsed = raw.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.id == token.trim() } }
                .distinct()
            return parsed.ifEmpty { defaultActive }
        }

        fun iconVariantsFor(tile: PlayerQuickTile): List<String> = when (tile) {
            LIKE -> listOf("heart", "star", "thumb")
            SHARE -> listOf("share", "ios_share", "send")
            DOWNLOAD -> listOf("download", "cloud", "save")
            SLEEP_TIMER -> listOf("bedtime", "timer", "hourglass")
            DJ_MODE -> listOf("disc", "equalizer", "tune")
            VOICE -> listOf("mic", "graphic_eq", "radar")
            VISUALIZER -> listOf("graphic_eq", "equalizer", "waves")
            MORE -> listOf("more", "tune", "apps")
            else -> emptyList()
        }

        fun encodeIconOverrides(overrides: Map<PlayerQuickTile, String>): String =
            overrides.entries
                .filter { (tile, variant) ->
                    val variants = iconVariantsFor(tile)
                    variants.isNotEmpty() && variant in variants && variant != variants.first()
                }
                .joinToString(",") { (tile, variant) -> "${tile.id}:$variant" }

        fun decodeIconOverrides(raw: String?): Map<PlayerQuickTile, String> {
            if (raw.isNullOrBlank()) return emptyMap()
            return buildMap {
                raw.split(",").forEach { entry ->
                    val parts = entry.split(":", limit = 2)
                    if (parts.size == 2) {
                        val tile = PlayerQuickTile.entries.firstOrNull { it.id == parts[0].trim() }
                        val variant = parts[1].trim()
                        if (tile != null && variant in iconVariantsFor(tile)) {
                            put(tile, variant)
                        }
                    }
                }
            }
        }
    }
}
