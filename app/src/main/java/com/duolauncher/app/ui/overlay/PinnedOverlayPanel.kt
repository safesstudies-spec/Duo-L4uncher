package com.duolauncher.app.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.duolauncher.app.gestures.ScreenEdge
import com.duolauncher.app.quickactions.QuickAction

/**
 * The panel opened by [com.duolauncher.app.gestures.detectEdgeDoubleTap]. Anchored strictly
 * to the edge that was tapped: LEFT tap -> panel grows from the left edge with left-aligned
 * content; RIGHT tap -> mirrored. Rendered as a Compose overlay (a Box layered on top of the
 * home screen content within MainActivity's own window) rather than a `TYPE_APPLICATION_OVERLAY`
 * system window — we don't need `SYSTEM_ALERT_WINDOW` permission because this never needs to
 * draw outside our own launcher's window.
 */
@Composable
fun PinnedOverlayPanel(
    visible: Boolean,
    edge: ScreenEdge,
    pinnedApps: List<PinnedAppEntry>,
    quickActions: List<QuickAction>,
    editMode: Boolean,
    onToggleEditMode: () -> Unit,
    onLaunchApp: (PinnedAppEntry) -> Unit,
    onRunAction: (QuickAction) -> Unit,
    onUnpin: (PinnedAppEntry) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val alignment = if (edge == ScreenEdge.LEFT) Alignment.CenterStart else Alignment.CenterEnd
    val enterSlideFactor = if (edge == ScreenEdge.LEFT) { -1 } else { 1 }

    Box(modifier = modifier.fillMaxHeight()) {
        // Scrim: dismisses on outside tap, but is NOT full-opacity/blocking in a way that
        // hides where the user is — a translucent scrim only, consistent with "non-blocking"
        // guidance used elsewhere for pills/prompts.
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(animationSpec = tween(220)) { it * enterSlideFactor },
            exit = slideOutHorizontally(animationSpec = tween(180)) { it * enterSlideFactor },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.25f))
                    .clickable(onClick = onDismiss),
                contentAlignment = alignment,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(220.dp)
                        .padding(vertical = 24.dp),
                    shape = if (edge == ScreenEdge.LEFT) {
                        RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
                    } else {
                        RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
                    },
                    tonalElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .wrapContentWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OverlayHeader(editMode = editMode, onToggleEditMode = onToggleEditMode)

                        Text(
                            text = "Quick actions",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                        )
                        quickActions.forEach { action ->
                            QuickActionRow(action = action, onClick = { onRunAction(action) })
                        }

                        Text(
                            text = "Pinned apps",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 8.dp, top = 8.dp),
                        )
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            items(pinnedApps, key = { it.packageName }) { app ->
                                PinnedAppRow(
                                    entry = app,
                                    editMode = editMode,
                                    onClick = { onLaunchApp(app) },
                                    onUnpin = { onUnpin(app) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayHeader(editMode: Boolean, onToggleEditMode: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .clickable(onClick = onToggleEditMode)
            .padding(8.dp),
    ) {
        Icon(imageVector = Icons.Filled.Edit, contentDescription = if (editMode) "Done editing" else "Edit pinned items")
    }
}

@Composable
private fun QuickActionRow(action: QuickAction, onClick: () -> Unit) {
    Box(modifier = Modifier.clickable(onClick = onClick).padding(8.dp)) {
        Text(text = action.label, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PinnedAppRow(
    entry: PinnedAppEntry,
    editMode: Boolean,
    onClick: () -> Unit,
    onUnpin: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clickable(onClick = if (editMode) onUnpin else onClick)
            .padding(8.dp),
    ) {
        Text(
            text = if (editMode) "✕ ${entry.label}" else entry.label,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

data class PinnedAppEntry(
    val packageName: String,
    val activityClassName: String,
    val label: String,
)
