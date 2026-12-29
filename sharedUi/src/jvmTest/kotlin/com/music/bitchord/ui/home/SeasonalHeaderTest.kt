package com.music.bitchord.ui.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SeasonalHeaderTest {

    @Test
    fun `scheduledFestivalForDate matches New Year, Bhogi, and Sankranti windows`() {
        assertNull(scheduledFestivalForDate(12, 30))
        assertEquals(SeasonalFestival.NEW_YEAR, scheduledFestivalForDate(12, 31))
        assertEquals(SeasonalFestival.NEW_YEAR, scheduledFestivalForDate(1, 1))
        assertEquals(SeasonalFestival.NEW_YEAR, scheduledFestivalForDate(1, 2))
        assertNull(scheduledFestivalForDate(1, 3))
        assertNull(scheduledFestivalForDate(1, 12))
        assertEquals(SeasonalFestival.BHOGI, scheduledFestivalForDate(1, 13))
        assertEquals(SeasonalFestival.SANKRANTI, scheduledFestivalForDate(1, 14))
        assertEquals(SeasonalFestival.SANKRANTI, scheduledFestivalForDate(1, 15))
        assertEquals(SeasonalFestival.SANKRANTI, scheduledFestivalForDate(1, 16))
        assertNull(scheduledFestivalForDate(1, 17))
    }

    @Test
    fun `resolveActiveFestival respects manual preview and off overrides`() {
        assertNull(resolveActiveFestival("auto", 6, 15))
        assertEquals(SeasonalFestival.NEW_YEAR, resolveActiveFestival("new_year", 6, 15))
        assertEquals(SeasonalFestival.BHOGI, resolveActiveFestival("bhogi", 6, 15))
        assertEquals(SeasonalFestival.SANKRANTI, resolveActiveFestival("sankranti", 6, 15))
        assertNull(resolveActiveFestival("off", 1, 1))
        assertEquals(SeasonalFestival.SANKRANTI, resolveActiveFestival("auto", 1, 14))
    }

    @Test
    fun `celebratedYear advances on late December days`() {
        assertEquals(2027, celebratedYear(2026, 12, 28))
        assertEquals(2027, celebratedYear(2026, 12, 31))
        assertEquals(2027, celebratedYear(2027, 1, 1))
        assertEquals(2028, celebratedYear(2027, 12, 31))
    }

    @Test
    fun `formatFestivalGreeting avoids dangling comma when name is blank`() {
        val withName = formatFestivalGreeting(SeasonalFestival.BHOGI, "Likhith")
        assertEquals("Happy ", withName.prefix)
        assertEquals("Bhogi", withName.festivalWord)
        assertEquals(", Likhith", withName.suffix)

        val noName = formatFestivalGreeting(SeasonalFestival.SANKRANTI, "  ")
        assertEquals("Happy ", noName.prefix)
        assertEquals("Sankranthi", noName.festivalWord)
        assertEquals("", noName.suffix)
    }

    @Test
    fun `isAdvanceNewYear and Advance greeting activate only on December 31`() {
        assertEquals(true, isAdvanceNewYear(12, 31))
        assertEquals(false, isAdvanceNewYear(1, 1))
        assertEquals(false, isAdvanceNewYear(1, 2))
        assertEquals(false, isAdvanceNewYear(12, 30))

        val dec31 = formatFestivalGreeting(SeasonalFestival.NEW_YEAR, "Likhith", isAdvance = true)
        assertEquals("Advance Happy ", dec31.prefix)
        assertEquals("New Year", dec31.festivalWord)
        assertEquals(", Likhith", dec31.suffix)

        val jan1 = formatFestivalGreeting(SeasonalFestival.NEW_YEAR, "Likhith", isAdvance = false)
        assertEquals("Happy ", jan1.prefix)
        assertEquals("New Year", jan1.festivalWord)
        assertEquals(", Likhith", jan1.suffix)

        // Bhogi / Sankranti ignore isAdvance
        val bhogi = formatFestivalGreeting(SeasonalFestival.BHOGI, "Likhith", isAdvance = true)
        assertEquals("Happy ", bhogi.prefix)
    }
}
