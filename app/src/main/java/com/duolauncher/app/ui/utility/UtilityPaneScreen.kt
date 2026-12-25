package com.duolauncher.app.ui.utility

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The extreme-left utility pane. Reached by swiping right-to-left PAST real home page 0 in
 * [com.duolauncher.app.ui.home.HomePagerScreen]'s outer (non-circular) pager slot.
 *
 * Contains:
 *  - A vertical list of user-configurable widget slots (add / remove / swap anytime via the
 *    "+" affordance -> system widget picker -> [com.duolauncher.app.widgethost.LauncherWidgetHost]).
 *  - One feed slot, whose behavior is explained in FeedSlot.kt — this is NOT a real embedded
 *    Google Discover feed (not achievable from a third-party app); it is either a WebView-based
 *    news surface or a handoff button into the Google app.
 */
@Composable
fun UtilityPaneScreen(
    slots: List<UtilitySlot>,
    feedState: FeedSlotState,
    onAddSlot: () -> Unit,
    onRemoveSlot: (UtilitySlot) -> Unit,
    onOpenFeedSettings: () -> Unit,
    renderWidget: @Composable (UtilitySlot.Widget) -> Unit,
    renderFeed: @Composable (FeedSlotState) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(slots, key = { it.id }) { slot ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    tonalElevation = 2.dp,
                ) {
                    when (slot) {
                        is UtilitySlot.Widget -> renderWidget(slot)
                        is UtilitySlot.Feed -> renderFeed(feedState)
                        is UtilitySlot.Empty -> AddSlotPrompt(onAddSlot)
                    }
                }
            }
            item {
                Button(onClick = onAddSlot) { Text("Add widget / swap slot") }
            }
            item {
                Text(
                    text = "Feed settings",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Button(onClick = onOpenFeedSettings) { Text("Configure feed slot") }
            }
        }
    }
}

@Composable
private fun AddSlotPrompt(onAddSlot: () -> Unit) {
    Button(onClick = onAddSlot) { Text("Tap to add a widget") }
}

/** A slot in the Utility Pane's vertical stack. Any slot can be swapped for any other at any time. */
sealed class UtilitySlot(open val id: String) {
    data class Widget(override val id: String, val appWidgetId: Int) : UtilitySlot(id)
    data class Feed(override val id: String) : UtilitySlot(id)
    data class Empty(override val id: String) : UtilitySlot(id)
}
