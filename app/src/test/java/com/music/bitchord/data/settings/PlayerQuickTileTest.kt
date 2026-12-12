package com.music.bitchord.data.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerQuickTileTest {

    @Test
    fun `encode and decode quick tile order preserves custom sequence and deduplicates`() {
        val custom = listOf(
            PlayerQuickTile.DJ_MODE,
            PlayerQuickTile.VISUALIZER,
            PlayerQuickTile.LIKE,
            PlayerQuickTile.LIKE,
            PlayerQuickTile.MORE,
        )
        val encoded = PlayerQuickTile.encodeOrder(custom)
        assertEquals("dj_mode,visualizer,like,more", encoded)

        val decoded = PlayerQuickTile.decodeOrder(encoded)
        assertEquals(
            listOf(
                PlayerQuickTile.DJ_MODE,
                PlayerQuickTile.VISUALIZER,
                PlayerQuickTile.LIKE,
                PlayerQuickTile.MORE,
            ),
            decoded,
        )
    }

    @Test
    fun `decode falls back to default active tiles on invalid or blank input`() {
        assertEquals(PlayerQuickTile.defaultActive, PlayerQuickTile.decodeOrder(null))
        assertEquals(PlayerQuickTile.defaultActive, PlayerQuickTile.decodeOrder(""))
        assertEquals(PlayerQuickTile.defaultActive, PlayerQuickTile.decodeOrder("unknown_tile,foo"))
    }

    @Test
    fun `default active tiles match option b bar order and six visible slots`() {
        assertEquals(6, PlayerQuickTile.DEFAULT_VISIBLE_COUNT)
        assertEquals(
            listOf(
                PlayerQuickTile.LIKE,
                PlayerQuickTile.DOWNLOAD,
                PlayerQuickTile.SHARE,
                PlayerQuickTile.SLEEP_TIMER,
                PlayerQuickTile.DJ_MODE,
                PlayerQuickTile.MORE,
                PlayerQuickTile.VOICE,
            ),
            PlayerQuickTile.defaultActive,
        )
    }
}
