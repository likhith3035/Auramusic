package com.music.bitchord.ui.screens.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuraFeedbackSupportTest {

    @Test
    fun `formatDiagnostics includes version device and cache fields without secrets`() {
        val report = AuraFeedbackSupport.formatDiagnostics(
            versionName = "3.5.0",
            versionCode = 37,
            manufacturer = "vivo",
            model = "V2403",
            androidRelease = "15",
            sdkInt = 35,
            languageTag = "te-IN",
            cacheTotal = "142.3 MB",
            cacheBreakdown = "Audio 90.0 MB, Canvas 20.0 MB",
        )

        assertTrue(report.contains("v3.5.0 (build 37)"))
        assertTrue(report.contains("vivo V2403"))
        assertTrue(report.contains("Android: 15 (API 35)"))
        assertTrue(report.contains("Locale: te-IN"))
        assertTrue(report.contains("Cache Total: 142.3 MB"))
        assertFalse(report.contains("Bearer", ignoreCase = true))
        assertFalse(report.contains("token", ignoreCase = true))
    }

    @Test
    fun `buildGitHubIssueUrl encodes title body and labels`() {
        val url = AuraFeedbackSupport.buildGitHubIssueUrl(
            title = "[Bug] Playback pause issue",
            body = "Line 1\nLine 2 & more",
            labels = "bug",
        )

        assertTrue(url.startsWith("https://github.com/likhith3035/Auramusic/issues/new?"))
        assertTrue(url.contains("title=%5BBug%5D+Playback+pause+issue"))
        assertTrue(url.contains("labels=bug"))
        assertTrue(url.contains("%26"))
    }
}
