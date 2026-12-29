package com.music.bitchord.ui.home

import androidx.compose.ui.graphics.Color
import java.util.Calendar

/**
 * Seasonal Home hero overlays shown natively inside AuraMusic's celestial clock/weather header.
 * Leaves the bottom navigation bar and website completely untouched.
 */
enum class SeasonalFestival(
    val key: String,
    val displayTitle: String,
    val accentStart: Color,
    val accentEnd: Color,
    val underlineColor: Color,
) {
    NEW_YEAR(
        key = "new_year",
        displayTitle = "New Year",
        accentStart = Color(0xFFFFF3C4),
        accentEnd = Color(0xFFF5B642),
        underlineColor = Color(0xFFF5B642),
    ),
    BHOGI(
        key = "bhogi",
        displayTitle = "Bhogi",
        accentStart = Color(0xFFFDE68A),
        accentEnd = Color(0xFFF97316),
        underlineColor = Color(0xFFFB923C),
    ),
    SANKRANTI(
        key = "sankranti",
        displayTitle = "Sankranthi",
        accentStart = Color(0xFFFEF08A),
        accentEnd = Color(0xFFF59E0B),
        underlineColor = Color(0xFFFACC15),
    ),
}

enum class SeasonalHeaderMode(
    val key: String,
    val label: String,
) {
    AUTO("auto", "Auto (by date)"),
    OFF("off", "Off"),
    NEW_YEAR("new_year", "New Year"),
    BHOGI("bhogi", "Bhogi"),
    SANKRANTI("sankranti", "Sankranthi");

    companion object {
        fun fromKey(raw: String?): SeasonalHeaderMode =
            entries.firstOrNull { it.key == raw } ?: AUTO
    }
}

/**
 * Returns the scheduled festival for a 1-based [month] (Jan = 1, Dec = 12) and [dayOfMonth]:
 * - Dec 31 – Jan 2  -> [SeasonalFestival.NEW_YEAR]
 * - Jan 13          -> [SeasonalFestival.BHOGI]
 * - Jan 14 – Jan 16 -> [SeasonalFestival.SANKRANTI]
 */
internal fun scheduledFestivalForDate(month: Int, dayOfMonth: Int): SeasonalFestival? = when {
    month == 12 && dayOfMonth == 31 -> SeasonalFestival.NEW_YEAR
    month == 1 && dayOfMonth in 1..2 -> SeasonalFestival.NEW_YEAR
    month == 1 && dayOfMonth == 13 -> SeasonalFestival.BHOGI
    month == 1 && dayOfMonth in 14..16 -> SeasonalFestival.SANKRANTI
    else -> null
}

/** Resolves the active seasonal header respecting an optional manual/preview override. */
internal fun resolveActiveFestival(
    modeKey: String?,
    month: Int,
    dayOfMonth: Int,
): SeasonalFestival? = when (SeasonalHeaderMode.fromKey(modeKey)) {
    SeasonalHeaderMode.AUTO -> scheduledFestivalForDate(month, dayOfMonth)
    SeasonalHeaderMode.OFF -> null
    SeasonalHeaderMode.NEW_YEAR -> SeasonalFestival.NEW_YEAR
    SeasonalHeaderMode.BHOGI -> SeasonalFestival.BHOGI
    SeasonalHeaderMode.SANKRANTI -> SeasonalFestival.SANKRANTI
}

/** Returns the active festival for the provided [calendar] and [modeKey]. */
fun activeSeasonalFestival(
    modeKey: String?,
    calendar: Calendar = Calendar.getInstance(),
): SeasonalFestival? = resolveActiveFestival(
    modeKey = modeKey,
    month = calendar.get(Calendar.MONTH) + 1,
    dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
)

/** Computes the celebrated New Year number dynamically (Dec 31 celebrates next year). */
internal fun celebratedYear(year: Int, month: Int, dayOfMonth: Int): Int =
    if (month == 12 && dayOfMonth >= 28) year + 1 else year

/**
 * Formats the split festival headline parts so the festival name can receive an italic warm
 * gradient and brush underline, and avoids a dangling comma when no user name is present.
 */
internal data class FestivalGreetingParts(
    val prefix: String,
    val festivalWord: String,
    val suffix: String,
)

internal fun formatFestivalGreeting(
    festival: SeasonalFestival,
    firstName: String?,
    isAdvance: Boolean = false,
): FestivalGreetingParts {
    val cleanName = firstName?.trim()?.takeIf { it.isNotBlank() }
    val prefix = if (festival == SeasonalFestival.NEW_YEAR && isAdvance) {
        "Advance Happy "
    } else {
        "Happy "
    }
    return FestivalGreetingParts(
        prefix = prefix,
        festivalWord = festival.displayTitle,
        suffix = if (cleanName != null) ", $cleanName" else "",
    )
}

/** Shows "Advance Happy New Year" on Dec 31, switching to "Happy New Year" on Jan 1–2. */
internal fun isAdvanceNewYear(month: Int, dayOfMonth: Int): Boolean =
    month == 12 && dayOfMonth == 31
