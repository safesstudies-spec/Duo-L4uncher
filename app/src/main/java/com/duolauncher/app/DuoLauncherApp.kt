package com.duolauncher.app

import android.app.Application

class DuoLauncherApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Intentionally minimal: no global singletons needed beyond what each screen's own
        // ViewModel constructs from `applicationContext` (AppRepository, PinnedItemsStore,
        // LauncherWidgetHost). Kept this way so individual screens stay unit-testable without
        // standing up the whole Application graph.
    }
}
