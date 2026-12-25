package com.duolauncher.app

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.duolauncher.app.data.AppRepository
import com.duolauncher.app.data.PinnedItemsStore
import com.duolauncher.app.gestures.EdgeZoneConfig
import com.duolauncher.app.gestures.ScreenEdge
import com.duolauncher.app.multiwindow.MultiWindowLaunchHelper
import com.duolauncher.app.quickactions.QuickActionsProvider
import com.duolauncher.app.ui.dock.DockBar
import com.duolauncher.app.ui.home.HomePagerScreen
import com.duolauncher.app.ui.home.HomeTileContent
import com.duolauncher.app.ui.landscape.LandscapeDualPaneScreen
import com.duolauncher.app.ui.overlay.PinnedOverlayPanel
import com.duolauncher.app.ui.utility.FeedSlotState
import com.duolauncher.app.ui.utility.UtilityPaneScreen
import com.duolauncher.app.ui.utility.UtilitySlot
import com.duolauncher.app.wallpaper.WallpaperRenderer
import com.duolauncher.app.widgethost.LauncherWidgetHost

/**
 * Root Activity. This is deliberately a SINGLE Activity for the whole launcher (standard
 * practice for launcher apps — the Home role is bound to one Activity/task, and juggling
 * multiple Activities for Home behaves badly with the system's "press Home" contract). All of
 * Portrait-mode circular-tile home, the pinned overlays, and Landscape dual-pane mode are
 * different Composable trees rendered from this one Activity, switched on `Configuration`.
 */
class MainActivity : ComponentActivity() {

    private lateinit var appRepository: AppRepository
    private lateinit var pinnedItemsStore: PinnedItemsStore
    private lateinit var widgetHost: LauncherWidgetHost
    private lateinit var multiWindowHelper: MultiWindowLaunchHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WallpaperRenderer.enableWallpaperWindow(this)

        appRepository = AppRepository(this)
        pinnedItemsStore = PinnedItemsStore(this)
        widgetHost = LauncherWidgetHost(this)
        multiWindowHelper = MultiWindowLaunchHelper(this)

        setContent {
            DuoLauncherRoot(
                isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE,
                multiWindowHelper = multiWindowHelper,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        widgetHost.start() // Required for widget RemoteViews updates to be delivered — see
        // widgethost/LauncherWidgetHost.kt doc comment.
    }

    override fun onStop() {
        super.onStop()
        widgetHost.stop()
    }

    // Standard launcher contract: pressing Home while already on the launcher should reset
    // scroll state to the first home page (not just no-op). Hooked here; actual scroll-to-
    // start call is wired through a CompositionLocal/ViewModel event in the full app — omitted
    // from this skeleton's wiring for brevity but called out so it isn't silently dropped.
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(android.content.Intent.CATEGORY_HOME)) {
            // TODO: dispatch "scroll to first home page" event to the Compose tree.
        }
    }
}

@Composable
private fun DuoLauncherRoot(isLandscape: Boolean, multiWindowHelper: MultiWindowLaunchHelper) {
    var overlayVisible by remember { mutableStateOf(false) }
    var overlayEdge by remember { mutableStateOf(ScreenEdge.LEFT) }
    var editMode by remember { mutableStateOf(false) }

    val edgeZoneConfig = remember { EdgeZoneConfig() }
    val quickActions = remember { QuickActionsProvider.defaultActions() }

    Box(modifier = Modifier.fillMaxSize()) {
        if (isLandscape) {
            // Tier A dual-pane: ALWAYS rendered in landscape, independent of whether a Tier B
            // OS-level split-screen pair launch is possible — see
            // ui/landscape/LandscapeDualPaneScreen.kt and multiwindow/MultiWindowLaunchHelper.kt.
            LandscapeDualPaneScreen(
                leftPane = { /* pinned apps + live workspace widget, wired to real data in app */ },
                rightPane = { /* app grid or active-pair launcher view */ },
            )
        } else {
            HomePagerScreen(
                homeTiles = emptyList<HomeTileContent>().ifEmpty {
                    listOf(HomeTileContent(pageId = "home-0") { /* icon grid for page 0 */ })
                },
                edgeZoneConfig = edgeZoneConfig,
                onEdgeDoubleTap = { edge ->
                    overlayEdge = edge
                    overlayVisible = true
                },
                utilityPaneContent = {
                    UtilityPaneScreen(
                        slots = listOf(UtilitySlot.Empty(id = "slot-0")),
                        feedState = FeedSlotState(),
                        onAddSlot = { /* launch system AppWidgetManager.ACTION_APPWIDGET_PICK */ },
                        onRemoveSlot = { /* widgetHost.deleteAppWidgetId(...) */ },
                        onOpenFeedSettings = { /* open feed mode picker, see FeedSlot.kt */ },
                        renderWidget = { /* AndroidView wrapping widgetHost.createHostView(...) */ },
                        renderFeed = { /* WebView or Google-app handoff button, see FeedSlot.kt */ },
                    )
                },
            )
        }

        PinnedOverlayPanel(
            visible = overlayVisible,
            edge = overlayEdge,
            pinnedApps = emptyList(),
            quickActions = quickActions,
            editMode = editMode,
            onToggleEditMode = { editMode = !editMode },
            onLaunchApp = { overlayVisible = false },
            onRunAction = { },
            onUnpin = { },
            onDismiss = { overlayVisible = false },
        )
    }
}
