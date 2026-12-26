package com.music.bitchord.data.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.music.bitchord.R

enum class AppIcon(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val aliasName: String,
    @DrawableRes val previewRes: Int,
    val isSeasonal: Boolean = false,
    val isRoundOnly: Boolean = false,
) {
    DEFAULT(
        id = "default",
        titleRes = R.string.app_icon_default,
        subtitleRes = R.string.app_icon_default_desc,
        aliasName = "com.music.bitchord.MainActivityDefault",
        previewRes = R.drawable.ic_preview_default,
    ),
    GLASS_AZURE(
        id = "glass_azure",
        titleRes = R.string.app_icon_glass_azure,
        subtitleRes = R.string.app_icon_glass_azure_desc,
        aliasName = "com.music.bitchord.MainActivityGlassAzure",
        previewRes = R.drawable.ic_preview_glass_azure,
    ),
    GLASS_OBSIDIAN(
        id = "glass_obsidian",
        titleRes = R.string.app_icon_glass_obsidian,
        subtitleRes = R.string.app_icon_glass_obsidian_desc,
        aliasName = "com.music.bitchord.MainActivityGlassObsidian",
        previewRes = R.drawable.ic_preview_glass_obsidian,
    ),
    GLASS_CRIMSON(
        id = "glass_crimson",
        titleRes = R.string.app_icon_glass_crimson,
        subtitleRes = R.string.app_icon_glass_crimson_desc,
        aliasName = "com.music.bitchord.MainActivityGlassCrimson",
        previewRes = R.drawable.ic_preview_glass_crimson,
    ),
    GLASS_AMETHYST(
        id = "glass_amethyst",
        titleRes = R.string.app_icon_glass_amethyst,
        subtitleRes = R.string.app_icon_glass_amethyst_desc,
        aliasName = "com.music.bitchord.MainActivityGlassAmethyst",
        previewRes = R.drawable.ic_preview_glass_amethyst,
    ),
    GLASS_PRISM(
        id = "glass_prism",
        titleRes = R.string.app_icon_glass_prism,
        subtitleRes = R.string.app_icon_glass_prism_desc,
        aliasName = "com.music.bitchord.MainActivityGlassPrism",
        previewRes = R.drawable.ic_preview_glass_prism,
    ),
    WINTER(
        id = "winter",
        titleRes = R.string.app_icon_winter,
        subtitleRes = R.string.app_icon_winter_desc,
        aliasName = "com.music.bitchord.MainActivityWinter",
        previewRes = R.drawable.ic_preview_winter,
        isSeasonal = true,
        isRoundOnly = true,
    ),
    CHRISTMAS(
        id = "christmas",
        titleRes = R.string.app_icon_christmas,
        subtitleRes = R.string.app_icon_christmas_desc,
        aliasName = "com.music.bitchord.MainActivityChristmas",
        previewRes = R.drawable.ic_preview_christmas,
        isSeasonal = true,
        isRoundOnly = true,
    ),
    NEW_YEAR(
        id = "new_year",
        titleRes = R.string.app_icon_newyear,
        subtitleRes = R.string.app_icon_newyear_desc,
        aliasName = "com.music.bitchord.MainActivityNewYear",
        previewRes = R.drawable.ic_preview_newyear,
        isSeasonal = true,
        isRoundOnly = true,
    ),
    SANKRANTHI(
        id = "sankranthi",
        titleRes = R.string.app_icon_sankranthi,
        subtitleRes = R.string.app_icon_sankranthi_desc,
        aliasName = "com.music.bitchord.MainActivitySankranthi",
        previewRes = R.drawable.ic_preview_sankranthi,
        isSeasonal = true,
        isRoundOnly = true,
    );

    companion object {
        fun fromId(id: String?): AppIcon {
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DEFAULT
        }
    }
}
