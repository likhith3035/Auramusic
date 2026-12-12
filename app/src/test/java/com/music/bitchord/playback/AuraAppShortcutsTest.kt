package com.music.bitchord.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuraAppShortcutsTest {

    @Test
    fun `parses static dynamic launcher shortcuts accurately`() {
        assertEquals(
            AuraShortcutTarget.ResumeLast,
            AuraAppShortcuts.parseShortcutTarget("auramusic", "shortcut", "/resume", null, null),
        )
        assertEquals(
            AuraShortcutTarget.LikedSongs,
            AuraAppShortcuts.parseShortcutTarget("auramusic", "shortcut", "/liked", null, null),
        )
        assertEquals(
            AuraShortcutTarget.Replay,
            AuraAppShortcuts.parseShortcutTarget("auramusic", "shortcut", "/replay", null, null),
        )
    }

    @Test
    fun `parses and decodes pinned playlist shortcuts including local playlists`() {
        val uriStr = AuraAppShortcuts.buildShortcutUriString(
            actionPath = "playlist",
            id = "local:playlist:chill & drive",
            title = "Late Night Mix",
        )
        assertTrue(uriStr.startsWith("auramusic://shortcut/playlist?"))

        val rawQuery = uriStr.substringAfter("?").split("&").associate { pair ->
            val (k, v) = pair.split("=", limit = 2)
            k to v
        }
        val parsed = AuraAppShortcuts.parseShortcutTarget(
            scheme = "auramusic",
            host = "shortcut",
            path = "/playlist",
            queryId = rawQuery["id"],
            queryTitle = rawQuery["title"],
        )
        assertEquals(
            AuraShortcutTarget.OpenPlaylist("local:playlist:chill & drive", "Late Night Mix"),
            parsed,
        )
    }

    @Test
    fun `rejects unrelated uris or blank playlist ids`() {
        assertNull(AuraAppShortcuts.parseShortcutTarget("https", "shortcut", "/liked", null, null))
        assertNull(AuraAppShortcuts.parseShortcutTarget("auramusic", "voice", "/liked", null, null))
        assertNull(AuraAppShortcuts.parseShortcutTarget("auramusic", "shortcut", "/playlist", "", "Empty"))
    }
}
