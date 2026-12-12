package com.music.bitchord.ui.player

import com.music.bitchord.data.settings.PlayerQuickTile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuickTilesOrderTest {

    @Test
    fun moveQuickTileIndex_reordersAcrossMultiplePositionsCleanly() {
        val order = mutableListOf(
            PlayerQuickTile.LIKE,
            PlayerQuickTile.DOWNLOAD,
            PlayerQuickTile.LYRICS,
            PlayerQuickTile.QUEUE,
            PlayerQuickTile.SHARE,
        )

        assertTrue(moveQuickTileIndex(order, 0, 3))
        assertEquals(
            listOf(
                PlayerQuickTile.DOWNLOAD,
                PlayerQuickTile.LYRICS,
                PlayerQuickTile.QUEUE,
                PlayerQuickTile.LIKE,
                PlayerQuickTile.SHARE,
            ),
            order,
        )

        assertTrue(moveQuickTileIndex(order, 4, 1))
        assertEquals(
            listOf(
                PlayerQuickTile.DOWNLOAD,
                PlayerQuickTile.SHARE,
                PlayerQuickTile.LYRICS,
                PlayerQuickTile.QUEUE,
                PlayerQuickTile.LIKE,
            ),
            order,
        )
    }

    @Test
    fun moveQuickTileIndex_ignoresInvalidOrNoOpIndices() {
        val original = listOf(PlayerQuickTile.LIKE, PlayerQuickTile.SHARE)
        val order = original.toMutableList()

        assertFalse(moveQuickTileIndex(order, 0, 0))
        assertFalse(moveQuickTileIndex(order, -1, 1))
        assertFalse(moveQuickTileIndex(order, 0, 5))
        assertEquals(original, order)
    }
}
