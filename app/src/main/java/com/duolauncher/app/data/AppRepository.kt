package com.duolauncher.app.data

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Process
import com.duolauncher.app.data.IconPackLoader.IconPackInfo

data class AppEntry(
    val packageName: String,
    val activityClassName: String,
    val label: String,
    val baseIcon: Drawable,
)

/**
 * Enumerates launchable apps for the App Drawer and dock. Uses `LauncherApps` (the API built
 * specifically for launcher apps — it's profile/work-profile aware and notifies of install /
 * uninstall / update without needing a manual broadcast receiver) rather than
 * `PackageManager.queryIntentActivities`, which is the legacy pre-LauncherApps approach and
 * misses work-profile / private-space apps on modern Android.
 */
class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val packageManager: PackageManager = context.packageManager

    fun loadAllApps(activeIconPack: IconPackInfo?): List<AppEntry> {
        val user = Process.myUserHandle()
        return launcherApps.getActivityList(null, user).map { activityInfo ->
            val baseIcon = activityInfo.getIcon(0) ?: packageManager.defaultActivityIcon
            val icon = activeIconPack?.let {
                IconPackLoader.resolveThemedIcon(context, it, activityInfo.componentName.packageName)
            } ?: baseIcon

            AppEntry(
                packageName = activityInfo.componentName.packageName,
                activityClassName = activityInfo.componentName.className,
                label = activityInfo.label.toString(),
                baseIcon = icon,
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun launch(entry: AppEntry) {
        val intent = Intent().apply {
            component = android.content.ComponentName(entry.packageName, entry.activityClassName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** Register for install/uninstall/update callbacks so the drawer + dock + pinned overlay
     *  stay in sync without the user needing to re-open the launcher. Wired from MainActivity's
     *  onCreate/onDestroy. */
    fun registerCallback(callback: LauncherApps.Callback) {
        launcherApps.registerCallback(callback)
    }

    fun unregisterCallback(callback: LauncherApps.Callback) {
        launcherApps.unregisterCallback(callback)
    }
}
