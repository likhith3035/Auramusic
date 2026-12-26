package com.music.bitchord.ui.utils

import com.music.bitchord.data.settings.AppIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonalAppIconTest {

    @Test
    fun `seasonal schedule activates winter, christmas, new year, and sankranthi icons accurately`() {
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(12, 1))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(12, 20))
        assertEquals(AppIcon.CHRISTMAS, AppIconManager.seasonalIconForDate(12, 21))
        assertEquals(AppIcon.CHRISTMAS, AppIconManager.seasonalIconForDate(12, 25))
        assertEquals(AppIcon.CHRISTMAS, AppIconManager.seasonalIconForDate(12, 26))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(12, 27))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(12, 30))
        assertEquals(AppIcon.NEW_YEAR, AppIconManager.seasonalIconForDate(12, 31))
        assertEquals(AppIcon.NEW_YEAR, AppIconManager.seasonalIconForDate(1, 1))
        assertEquals(AppIcon.NEW_YEAR, AppIconManager.seasonalIconForDate(1, 2))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(1, 3))
        assertEquals(AppIcon.WINTER, AppIconManager.seasonalIconForDate(1, 5))
        assertEquals(AppIcon.SANKRANTHI, AppIconManager.seasonalIconForDate(1, 11))
        assertEquals(AppIcon.SANKRANTHI, AppIconManager.seasonalIconForDate(1, 14))
        assertEquals(AppIcon.SANKRANTHI, AppIconManager.seasonalIconForDate(1, 17))
    }

    @Test
    fun `non-seasonal dates revert to base icon`() {
        assertNull(AppIconManager.seasonalIconForDate(1, 6))
        assertNull(AppIconManager.seasonalIconForDate(1, 10))
        assertNull(AppIconManager.seasonalIconForDate(1, 18))
        assertNull(AppIconManager.seasonalIconForDate(6, 15))
        assertNull(AppIconManager.seasonalIconForDate(11, 30))
    }

    @Test
    fun `seasonal editions are flagged as round-only and seasonal`() {
        assertTrue(AppIcon.WINTER.isSeasonal)
        assertTrue(AppIcon.WINTER.isRoundOnly)
        assertTrue(AppIcon.CHRISTMAS.isSeasonal)
        assertTrue(AppIcon.CHRISTMAS.isRoundOnly)
        assertTrue(AppIcon.NEW_YEAR.isSeasonal)
        assertTrue(AppIcon.NEW_YEAR.isRoundOnly)
        assertTrue(AppIcon.SANKRANTHI.isSeasonal)
        assertTrue(AppIcon.SANKRANTHI.isRoundOnly)
        assertFalse(AppIcon.DEFAULT.isSeasonal)
        assertFalse(AppIcon.GLASS_AZURE.isRoundOnly)
    }
}
