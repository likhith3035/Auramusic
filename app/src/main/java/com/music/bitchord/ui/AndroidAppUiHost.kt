package com.music.bitchord.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.LibraryViewType
import com.music.bitchord.download.Downloads

/** The shared pages' settings and downloads, answered from the phone's own stores. */
object AndroidAppUiHost : AppUiHost {
    override val swipeToPlayNext = AppSettings.swipeToPlayNext
    override val homeRecentsViewType = AppSettings.homeRecentsViewType
    override fun setHomeRecentsViewType(value: LibraryViewType) = AppSettings.setHomeRecentsViewType(value)
    override val homeClockStyleIndex = AppSettings.homeClockStyleIndex
    override fun setHomeClockStyleIndex(index: Int) = AppSettings.setHomeClockStyleIndex(index)
    override val seasonalHeaderMode = AppSettings.seasonalHeaderMode
    override fun setSeasonalHeaderMode(mode: String) = AppSettings.setSeasonalHeaderMode(mode)
    override val pinnedPlaylists = AppSettings.pinnedPlaylists
    override val librarySort = AppSettings.librarySort

    override val nothingOsMode get() = AppSettings.nothingOsMode
    override fun setNothingOsMode(value: Boolean) = AppSettings.setNothingOsMode(value)

    override val onboardingCompleted get() = AppSettings.onboardingCompleted
    override fun setOnboardingCompleted(value: Boolean) = AppSettings.setOnboardingCompleted(value)

    override val auraAiUnlocked get() = AppSettings.auraAiUnlocked
    override fun setAuraAiUnlocked(value: Boolean) = AppSettings.setAuraAiUnlocked(value)

    @Composable
    override fun downloadedIds(): Set<String> {
        val saved by Downloads.saved.collectAsStateWithLifecycle()
        return saved.keys
    }
}
