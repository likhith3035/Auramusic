package com.music.bitchord.ui.utils

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import com.music.bitchord.BuildConfig
import com.music.bitchord.data.settings.AppIcon
import com.music.bitchord.data.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object AppIconManager {

    @Volatile
    private var pendingDisableOthers: Boolean = false
    @Volatile
    private var runningActivities: Int = 0

    /**
     * Returns the seasonal edition icon active for [month] (1-based: Jan=1, Dec=12)
     * and [dayOfMonth] (1..31), or `null` outside seasonal windows:
     * - Dec 1 – Dec 20  -> [AppIcon.WINTER]
     * - Dec 21 – Dec 26 -> [AppIcon.CHRISTMAS]
     * - Dec 27 – Dec 30 -> [AppIcon.WINTER]
     * - Dec 31 – Jan 2  -> [AppIcon.NEW_YEAR]
     * - Jan 3 – Jan 5   -> [AppIcon.WINTER]
     * - Jan 11 – Jan 17 -> [AppIcon.SANKRANTHI]
     */
    internal fun seasonalIconForDate(month: Int, dayOfMonth: Int): AppIcon? = when {
        month == Calendar.DECEMBER + 1 && dayOfMonth in 1..20 -> AppIcon.WINTER
        month == Calendar.DECEMBER + 1 && dayOfMonth in 21..26 -> AppIcon.CHRISTMAS
        month == Calendar.DECEMBER + 1 && dayOfMonth in 27..30 -> AppIcon.WINTER
        month == Calendar.DECEMBER + 1 && dayOfMonth == 31 -> AppIcon.NEW_YEAR
        month == Calendar.JANUARY + 1 && dayOfMonth in 1..2 -> AppIcon.NEW_YEAR
        month == Calendar.JANUARY + 1 && dayOfMonth in 3..5 -> AppIcon.WINTER
        month == Calendar.JANUARY + 1 && dayOfMonth in 11..17 -> AppIcon.SANKRANTHI
        else -> null
    }

    /** Returns today's scheduled seasonal edition icon, or `null` outside seasonal dates. */
    fun currentSeasonalIcon(calendar: Calendar = Calendar.getInstance()): AppIcon? {
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return seasonalIconForDate(month, day)
    }

    /**
     * Initializes the lifecycle observer on application startup so inactive aliases
     * are safely disabled only when the app is backgrounded (preventing Android OS
     * ActivityManager from abruptly finishing the foreground task), and applies
     * scheduled seasonal icons when enabled.
     */
    fun init(application: Application) {
        // In debug builds, guarantee the default launcher alias is always enabled so Android Studio's
        // run configuration can deploy and start MainActivityDefault via ADB without failure.
        if (BuildConfig.DEBUG) {
            val defaultComponent = ComponentName(application.packageName, AppIcon.DEFAULT.aliasName)
            try {
                application.packageManager.setComponentEnabledSetting(
                    defaultComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            } catch (_: Exception) {}
        }

        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                runningActivities++
            }

            override fun onActivityStopped(activity: Activity) {
                runningActivities--
                if (runningActivities <= 0) {
                    runningActivities = 0
                    if (pendingDisableOthers) {
                        applyPendingIconDisables(activity.applicationContext)
                    }
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })

        // On cold start, apply seasonal icon schedule (if enabled) and clean lingering aliases
        CoroutineScope(Dispatchers.IO).launch {
            try {
                syncSeasonalIconIfNeeded(application)
                cleanLingeringAliases(application)
            } catch (_: Exception) {}
        }
    }

    /**
     * Evaluates whether an automatic seasonal icon should take effect today or revert
     * cleanly back to [AppSettings.manualBaseAppIcon], deferring alias disables until background.
     */
    fun syncSeasonalIconIfNeeded(context: Context) {
        val desired = if (AppSettings.autoSeasonalIcons.value) {
            currentSeasonalIcon() ?: AppSettings.manualBaseAppIcon.value
        } else {
            AppSettings.manualBaseAppIcon.value
        }
        if (desired != AppSettings.appIcon.value) {
            setAppIcon(context, desired, updateManualBase = false)
        }
    }

    /**
     * Switches the app launcher icon to [targetIcon] safely:
     * 1. Enables the target alias immediately so the launcher recognizes it.
     * 2. Defers disabling the previously active alias until the app transitions
     *    to the background (onActivityStopped), preventing Android OS from killing
     *    the foreground activity while the user is inside Settings.
     * 3. Updates [AppSettings.appIcon] (and [AppSettings.manualBaseAppIcon] when
     *    user-initiated with a non-seasonal style).
     */
    fun setAppIcon(
        context: Context,
        targetIcon: AppIcon,
        updateManualBase: Boolean = true,
    ) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val packageName = appContext.packageName

        try {
            // 1. Enable the target alias immediately
            val targetComponent = ComponentName(packageName, targetIcon.aliasName)
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )

            // 2. Mark pending disable so old aliases are disabled safely when backgrounded
            pendingDisableOthers = true

            // 3. If no activity is currently in foreground, apply immediately
            if (runningActivities <= 0) {
                applyPendingIconDisables(appContext)
            }

            // 4. Update reactive state
            if (updateManualBase && !targetIcon.isSeasonal) {
                AppSettings.setManualBaseAppIcon(targetIcon)
            }
            AppSettings.setAppIcon(targetIcon)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Disables all non-selected aliases while the app is in the background.
     */
    fun applyPendingIconDisables(context: Context) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val packageName = appContext.packageName
        val currentIcon = AppSettings.appIcon.value

        try {
            for (icon in AppIcon.entries) {
                if (icon != currentIcon) {
                    // In debug builds, never disable DEFAULT alias so Android Studio run config doesn't break
                    if (BuildConfig.DEBUG && icon == AppIcon.DEFAULT) continue

                    val otherComponent = ComponentName(packageName, icon.aliasName)
                    val state = pm.getComponentEnabledSetting(otherComponent)
                    if (state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            otherComponent,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP,
                        )
                    }
                }
            }
            pendingDisableOthers = false
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Reconciles all aliases on cold start.
     */
    private fun cleanLingeringAliases(context: Context) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val packageName = appContext.packageName
        val currentIcon = AppSettings.appIcon.value

        for (icon in AppIcon.entries) {
            // In debug builds, keep DEFAULT alias enabled for Android Studio runner
            if (BuildConfig.DEBUG && icon == AppIcon.DEFAULT) {
                val component = ComponentName(packageName, icon.aliasName)
                try {
                    pm.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                } catch (_: Exception) {}
                continue
            }

            val component = ComponentName(packageName, icon.aliasName)
            val desiredState = if (icon == currentIcon) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            try {
                val currentState = pm.getComponentEnabledSetting(component)
                if (currentState != desiredState) {
                    pm.setComponentEnabledSetting(component, desiredState, PackageManager.DONT_KILL_APP)
                }
            } catch (_: Exception) {}
        }
    }

    /**
     * Inspects which launcher alias is currently marked enabled in the system PackageManager.
     */
    fun getActiveAppIcon(context: Context): AppIcon {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val packageName = appContext.packageName

        for (icon in AppIcon.entries) {
            try {
                val state = pm.getComponentEnabledSetting(ComponentName(packageName, icon.aliasName))
                if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                    return icon
                }
            } catch (_: Exception) {}
        }
        return AppSettings.appIcon.value
    }
}
