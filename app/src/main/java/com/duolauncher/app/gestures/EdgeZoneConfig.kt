package com.duolauncher.app.gestures

/**
 * User-configurable parameters for the edge double-tap trigger.
 * All distances are in dp; converted to px at the point of use via `Density`.
 *
 * Defaults chosen per spec:
 *  - edgeZoneWidthDp: 32dp (allowed range 24-48dp)
 *  - doubleTapSlopDp: 20dp (allowed range 16-24dp) — max allowed movement between/within taps
 *  - doubleTapTimeoutMs: 275ms (allowed range 250-300ms) — max gap between tap-down events
 *  - verticalInsetDp: keeps the active band away from status-bar / nav-bar corners, where
 *    OEM corner-swipe gestures (e.g. Samsung Edge panels, back-swipe corner conflicts) live.
 */
data class EdgeZoneConfig(
    val edgeZoneWidthDp: Int = 32,
    val doubleTapSlopDp: Int = 20,
    val doubleTapTimeoutMs: Long = 275L,
    val verticalInsetTopDp: Int = 48,
    val verticalInsetBottomDp: Int = 64,
    val leftEdgeEnabled: Boolean = true,
    val rightEdgeEnabled: Boolean = true,
) {
    init {
        require(edgeZoneWidthDp in 16..64) { "edgeZoneWidthDp out of sane range: $edgeZoneWidthDp" }
        require(doubleTapSlopDp in 12..32) { "doubleTapSlopDp out of sane range: $doubleTapSlopDp" }
        require(doubleTapTimeoutMs in 150..400) { "doubleTapTimeoutMs out of sane range: $doubleTapTimeoutMs" }
    }
}

enum class ScreenEdge { LEFT, RIGHT }
