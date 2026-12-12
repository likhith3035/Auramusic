package com.music.bitchord.ui.utils

import com.music.bitchord.data.settings.AppSettings
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppLocaleManagerTest {

    @After
    fun tearDown() {
        AppSettings.appLanguage.value = ""
    }

    @Test
    fun `resolves telugu and hindi tags from AppSettings`() {
        AppSettings.appLanguage.value = "te"
        assertEquals("te", AppLocaleManager.effectiveTag())
        assertEquals("te", AppLocaleManager.activeLanguageCode("en"))
        assertEquals("te", AppLocaleManager.activeLocale().language)

        AppSettings.appLanguage.value = "hi"
        assertEquals("hi", AppLocaleManager.effectiveTag())
        assertEquals("hi", AppLocaleManager.activeLanguageCode("en"))
    }

    @Test
    fun `detects RTL only for right-to-left scripts`() {
        assertTrue(AppLocaleManager.isRtl("he"))
        assertTrue(AppLocaleManager.isRtl("ar"))
        assertFalse(AppLocaleManager.isRtl("te"))
        assertFalse(AppLocaleManager.isRtl("en"))
        assertFalse(AppLocaleManager.isRtl(""))
    }

    @Test
    fun `applyProcessLocale synchronizes JVM default Locale`() {
        val original = Locale.getDefault()
        try {
            AppLocaleManager.applyProcessLocale("te")
            assertEquals("te", Locale.getDefault().language)
            AppLocaleManager.applyProcessLocale("es")
            assertEquals("es", Locale.getDefault().language)
        } finally {
            Locale.setDefault(original)
        }
    }
}
