package com.duolauncher.app.widgethost

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context

/**
 * Thin wrapper around the framework `AppWidgetHost` so the Utility Pane can embed real,
 * swappable third-party widgets (e.g. a calendar agenda, weather, notes) rather than only
 * our own launcher-drawn content.
 *
 * `HOST_ID` must be a stable, app-unique constant — changing it orphans previously bound
 * widget ids. `startListening()`/`stopListening()` must be called from the hosting
 * Activity's onStart/onStop (wired in MainActivity) or widget RemoteViews updates silently
 * stop being delivered.
 */
class LauncherWidgetHost(context: Context) {

    companion object {
        private const val HOST_ID = 10427 // arbitrary but fixed; do not change post-release
    }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context.applicationContext, HOST_ID)

    fun start() = appWidgetHost.startListening()
    fun stop() = appWidgetHost.stopListening()

    fun allocateAppWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteAppWidgetId(appWidgetId: Int) = appWidgetHost.deleteAppWidgetId(appWidgetId)

    fun createHostView(
        context: Context,
        appWidgetId: Int,
        providerInfo: AppWidgetProviderInfo,
    ): AppWidgetHostView = appWidgetHost.createView(context, appWidgetId, providerInfo)

    fun installedProviders(): List<AppWidgetProviderInfo> = appWidgetManager.installedProviders
}
