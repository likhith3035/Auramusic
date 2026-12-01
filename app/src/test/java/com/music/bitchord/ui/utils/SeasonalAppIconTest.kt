package com.music.bitchord.ui.utils

import com.music.bitchord.data.settings.AppIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonalAppIconTest {

    @Test
    fun `december schedule activates winter and christmas icons accurately`() {
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(12, 1))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(12, 20))
        assertEquals(AppIcon.CHRISTMAS, AppIconManager.seasonalIconForDate(12, 21))
        assertEquals(AppIcon.CHRISTMAS, AppIconManager.seasonalIconForDate(12, 25))
        assertEquals(AppIcon.CHRISTMAS, AppIconManager.seasonalIconForDate(12, 26))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(12, 27))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(12, 31))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(1, 1))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(1, 5))
    }

    @Test
    fun `non-seasonal dates revert to base icon`() {
        assertNull(AppIconManager.seasonalIconForDate(1, 6))
        assertNull(AppIconManager.seasonalIconForDate(6, 15))
        assertNull(AppIconManager.seasonalIconForDate(11, 30))
    }

    @Test
    fun `seasonal editions are flagged as round-only and seasonal`() {
        assertTrue(AppIcon.WINTER.isSeasonal)
        assertTrue(AppIcon.WINTER.isRoundOnly)
        assertTrue(AppIcon.CHRISTMAS.isSeasonal)
        assertTrue(AppIcon.CHRISTMAS.isRoundOnly)
        assertFalse(AppIcon.DEFAULT.isSeasonal)
        assertFalse(AppIcon.GLASS_AZURE.isRoundOnly)
    }
}
