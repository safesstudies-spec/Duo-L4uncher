package com.duolauncher.app.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.duolauncher.app.gestures.EdgeZoneConfig
import com.duolauncher.app.gestures.ScreenEdge
import com.duolauncher.app.gestures.detectEdgeDoubleTap

/**
 * Renders:
 *  - the extreme-left Utility Pane (NOT part of the circular wrap group — it's a hard
 *    boundary/dead-end on its own left side, reached only from real home page 0), then
 *  - N circularly-wrapping home tile pages.
 *
 * Layout of the virtual index space:
 *   [ Utility Pane (fixed, index -1 conceptually) ][ Home 0 ][ Home 1 ] ... [ Home N-1 ] (wraps to Home 0)
 *
 * We model this as TWO separate pager regions rather than folding the Utility Pane into the
 * circular modulo space, because the spec requires the Utility Pane to be a one-way "swipe
 * past the first page" destination, not a wrap target — wrapping backward from Home 0 must
 * return to Home N-1 (circular), while swiping *further* left from Home 0, past the Utility
 * Pane, should simply stop (it's a dead end on its outer edge, which is fine: only inner pages
 * need to be wrap-free per the spec).
 */
@Composable
fun HomePagerScreen(
    homeTiles: List<HomeTileContent>,
    edgeZoneConfig: EdgeZoneConfig,
    onEdgeDoubleTap: (ScreenEdge) -> Unit,
    utilityPaneContent: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val realPageCount = homeTiles.size.coerceAtLeast(1)

    // Outer pager: page 0 = Utility Pane, pages 1..N = a *window* into the circular index
    // space rendered by the inner circular pager. We keep the outer pager's own page count
    // small (2) and let the inner pager own circularity, because mixing "one dead end" +
    // "one wrap-around" cleanly inside a single HorizontalPager's finite index space is not
    // directly expressible — composing two pagers (outer: fixed boundary; inner: circular)
    // is the straightforward, correct way to get both behaviors right.
    val outerPagerState = rememberPagerState(initialPage = 1) { 2 }

    Box(modifier = Modifier.fillMaxSize()) {
        HorizontalPager(
            state = outerPagerState,
            pageSize = PageSize.Fill,
            modifier = Modifier.fillMaxSize(),
        ) { outerPage ->
            when (outerPage) {
                0 -> utilityPaneContent()
                else -> CircularHomeTiles(
                    homeTiles = homeTiles,
                    realPageCount = realPageCount,
                )
            }
        }

        // Edge double-tap detector sits over the whole screen, BELOW any overlay content in
        // z-order, observing but not consuming drag gestures (see EdgeGestureDetector.kt).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(edgeZoneConfig) {
                    detectEdgeDoubleTap(edgeZoneConfig, density) { edge -> onEdgeDoubleTap(edge) }
                },
        )
    }
}

@Composable
private fun CircularHomeTiles(homeTiles: List<HomeTileContent>, realPageCount: Int) {
    val virtualCount = remember(realPageCount) { CircularPagerMath.virtualPageCount(realPageCount) }
    val startPage = remember(realPageCount) { CircularPagerMath.startVirtualPage(realPageCount) }

    val innerPagerState = rememberPagerState(initialPage = startPage) { virtualCount }

    // No dead-end bounce: because virtualCount is astronomically large and we start in the
    // middle, the pager's natural overscroll/snap physics apply uniformly at every real
    // boundary crossing — there is no index 0 or index (count-1) the user can ever reach in
    // a session, so Compose's pager never shows the "can't scroll further" resistance curve
    // on what the user perceives as the first/last tile.
    HorizontalPager(
        state = innerPagerState,
        pageSize = PageSize.Fill,
        modifier = Modifier.fillMaxSize(),
    ) { virtualPage ->
        val realIndex = CircularPagerMath.realIndexOf(virtualPage, realPageCount)
        HomeTile(content = homeTiles[realIndex])
    }
}

@Composable
private fun HomeTile(content: HomeTileContent) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        content.render()
    }
}

/** A single circular home page's content (icon grid + widgets for that page). */
data class HomeTileContent(
    val pageId: String,
    val render: @Composable () -> Unit,
)
