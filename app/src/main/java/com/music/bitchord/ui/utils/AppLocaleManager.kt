package com.music.bitchord.ui.utils

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.LocaleList
import android.text.TextUtils
import android.view.ContextThemeWrapper
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import java.util.Locale

/**
 * Coordinates runtime app language across Android Resources (`R.string`),
 * Compose Multiplatform Resources (`sharedUi` `Res.string`), `Locale.getDefault()`,
 * and Android 13+ per-app `AppCompatDelegate` / `LocaleManager`.
 */
object AppLocaleManager {

    private const val PREFS_NAME = "bitchord_settings"
    private const val KEY_APP_LANGUAGE = "app_language"

    private val systemDefaultLocale: Locale = Locale.getDefault()

    fun readSavedTag(context: Context): String {
        val fromFlow = AppSettings.appLanguage.value.trim()
        if (fromFlow.isNotEmpty()) return fromFlow

        val fromPrefs = runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_APP_LANGUAGE, "")
                .orEmpty()
                .trim()
        }.getOrDefault("")
        if (fromPrefs.isNotEmpty()) return fromPrefs

        return runCatching {
            AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag().orEmpty().trim()
        }.getOrDefault("")
    }

    fun effectiveTag(explicitTag: String? = null): String {
        val direct = explicitTag?.trim().orEmpty()
        if (direct.isNotEmpty()) return direct
        val fromFlow = AppSettings.appLanguage.value.trim()
        if (fromFlow.isNotEmpty()) return fromFlow
        return runCatching {
            AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag().orEmpty().trim()
        }.getOrDefault("")
    }

    fun activeLanguageCode(fallback: String = Locale.getDefault().language): String {
        val tag = effectiveTag()
        if (tag.isBlank()) return fallback
        return Locale.forLanguageTag(tag).language.ifBlank { fallback }
    }

    fun activeLocale(explicitTag: String? = null): Locale {
        val tag = effectiveTag(explicitTag)
        return if (tag.isBlank()) systemDefaultLocale else Locale.forLanguageTag(tag)
    }

    fun applyProcessLocale(tag: String) {
        val locale = if (tag.isBlank()) systemDefaultLocale else Locale.forLanguageTag(tag)
        if (Locale.getDefault() != locale) {
            Locale.setDefault(locale)
        }
    }

    fun syncOnStartup(context: Context) {
        val saved = AppSettings.appLanguage.value.trim()
        val frameworkTag = runCatching {
            AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag().orEmpty().trim()
        }.getOrDefault("")

        when {
            saved.isNotEmpty() -> {
                applyProcessLocale(saved)
                if (!saved.equals(frameworkTag, ignoreCase = true)) {
                    runCatching {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(saved))
                    }
                }
            }
            frameworkTag.isNotEmpty() -> {
                AppSettings.setAppLanguage(frameworkTag)
                applyProcessLocale(frameworkTag)
            }
        }
    }

    fun applyLanguage(context: Context, tag: String) {
        val normalized = tag.trim()
        AppSettings.setAppLanguage(normalized)
        applyProcessLocale(normalized)
        val localeList = if (normalized.isEmpty()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(normalized)
        }
        runCatching {
            AppCompatDelegate.setApplicationLocales(localeList)
        }
    }

    fun wrapBaseContext(base: Context): Context {
        val tag = readSavedTag(base)
        if (tag.isBlank()) return base
        val locale = Locale.forLanguageTag(tag)
        applyProcessLocale(tag)
        val config = Configuration(base.resources.configuration).apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
            setLayoutDirection(locale)
        }
        return base.createConfigurationContext(config)
    }

    fun createLocalizedPair(
        baseContext: Context,
        baseConfig: Configuration,
        tag: String,
    ): Pair<Context, Configuration> {
        if (tag.isBlank()) return baseContext to baseConfig
        val locale = Locale.forLanguageTag(tag)
        applyProcessLocale(tag)
        val localizedConfig = Configuration(baseConfig).apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
            setLayoutDirection(locale)
        }
        // ContextThemeWrapper preserves baseContext === Activity so Activity unwrapping still succeeds,
        // while applyOverrideConfiguration updates Compose stringResource(R.string.*) immediately.
        val wrapped = object : ContextThemeWrapper(baseContext, R.style.Theme_BitChord) {
            init {
                applyOverrideConfiguration(localizedConfig)
            }
        }
        return wrapped to localizedConfig
    }

    private val RTL_LANGUAGES = setOf(
        "ar", "arc", "dv", "fa", "ha", "he", "iw", "khw", "ks", "ku", "ps", "ur", "yi",
    )

    fun isRtl(tag: String): Boolean {
        if (tag.isBlank()) return false
        val locale = Locale.forLanguageTag(tag)
        if (locale.language.lowercase() in RTL_LANGUAGES) return true
        return TextUtils.getLayoutDirectionFromLocale(locale) == View.LAYOUT_DIRECTION_RTL
    }
}
