package com.duolauncher.app.ui.landscape

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * TIER A — always-works native dual-pane UI, entirely drawn by us. This renders regardless of
 * OEM split-screen/multi-window policy, because it is just a Compose Row layout inside our own
 * single Activity — there is no OS cooperation required for Tier A to work, which is why it's
 * the one guaranteed-safe landscape behavior the spec calls for.
 *
 * Left pane (Fold-style "cover"/compact pane): pinned apps/favorites + a small live workspace
 *   widget — the things you want glanceable without navigating.
 * Right pane: full app grid, or — when the user has launched a Tier B/C "app pair" — the
 *   active pair launcher UI showing both chosen apps' icons large, ready to relaunch together.
 *
 * This layout intentionally mirrors Samsung's Fold "Flex"/dual-pane pattern without requiring
 * `isTableTop` posture APIs (Jetpack WindowManager) for the MVP — posture-aware refinement is a
 * documented extension point, not required for this layout to function correctly today.
 */
@Composable
fun LandscapeDualPaneScreen(
    leftPane: @Composable () -> Unit,
    rightPane: @Composable () -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Surface(modifier = Modifier.weight(0.38f).fillMaxSize()) {
            leftPane()
        }
        Surface(modifier = Modifier.weight(0.62f).fillMaxSize()) {
            rightPane()
        }
    }
}
