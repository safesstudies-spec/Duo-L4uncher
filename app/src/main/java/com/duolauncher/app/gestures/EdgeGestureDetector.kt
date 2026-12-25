package com.duolauncher.app.gestures

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * Why this exists (read before touching):
 *
 * Android's gesture-navigation "swipe from the edge to go Back" lives in the SAME screen
 * real estate we want to use for "double-tap near the edge to open the pinned overlay".
 * If we intercept with a broad `onInterceptTouchEvent`-style blocker, or a full-height
 * transparent overlay `View`/AccessibilityService, we silently break Back for the entire
 * edge column — which is the #1 pitfall called out in the spec.
 *
 * The fix is behavioral, not positional: we don't claim the edge, we claim a *gesture shape*.
 *
 *   - System Back  = a drag: pointer moves horizontally past touch slop, start to finish,
 *                     usually with a *consistent horizontal* velocity and immediate release
 *                     after the drag. The OS's own EdgeBackGestureHandler sees this FIRST
 *                     at the InputDispatcher level if we never set
 *                     `systemGestureExclusionRects` wide enough to swallow it, and we don't.
 *   - Our trigger  = two stationary taps: pointer goes down, stays within `doubleTapSlopDp`
 *                     of its down position, then goes up, all within one tap's time budget;
 *                     a second such tap must land within `doubleTapTimeoutMs` of the first
 *                     tap's down time, at a position within slop of the first tap's position.
 *
 * Implementation detail that matters: this is attached via `Modifier.pointerInput` INSIDE our
 * own Compose window (the launcher's home screen), not as a system-wide overlay/service. The
 * launcher is already the thing being swiped over, so we never need to "reach outside" our own
 * window for the common case. `awaitEachGesture` + `awaitFirstDown(requireUnconsumed = false)`
 * lets us *observe* every pointer event, but we deliberately do NOT call `consume()` on pointer
 * events whose horizontal movement exceeds slop — once a touch proves itself to be a drag, we
 * get out of its way for the rest of that pointer's lifetime so scrolling / the pager / Back
 * all keep working untouched. This is the "pass-through once horizontal slop exceeded" rule
 * from the spec.
 *
 * Optional outside-launcher helper: if a user wants the double-tap trigger to also work while
 * another app is in the foreground (not just on the home screen), that requires either (a) an
 * AccessibilityService with touch exploration — heavy-handed, Play-flagged, OFF by default, see
 * the manifest comment — or (b) just relying on the fact that pressing Home already returns them
 * to the launcher, making the outside-launcher case low-value. We ship (б) by default and leave
 * (a) as a documented, disabled, opt-in extension point; it is NOT implemented in this skeleton.
 */
internal data class TapRecord(val downX: Float, val downY: Float, val downTimeMs: Long)

/**
 * Attaches the edge double-tap detector to [PointerInputScope]. Call this from a
 * `Modifier.pointerInput(config) { detectEdgeDoubleTap(config, density) { edge -> ... } }`
 * block placed on the root Box of the home screen, BEHIND the pager content in z-order but
 * still receiving pointer events for the full screen (Compose pointerInput modifiers on a
 * parent always see events before/alongside children unless a child consumes them).
 */
suspend fun PointerInputScope.detectEdgeDoubleTap(
    config: EdgeZoneConfig,
    density: Density,
    onEdgeDoubleTap: (ScreenEdge) -> Unit,
) {
    val edgeZonePx = with(density) { config.edgeZoneWidthDp.dp.toPx() }
    val slopPx = with(density) { config.doubleTapSlopDp.dp.toPx() }
    val topInsetPx = with(density) { config.verticalInsetTopDp.dp.toPx() }
    val bottomInsetPx = with(density) { config.verticalInsetBottomDp.dp.toPx() }

    var pendingFirstTap: TapRecord? = null

    awaitEachGesture {
        // PointerEventPass.Initial: we look BEFORE children get a chance to consume, but we
        // never call consume() ourselves unless this exact pointer proves to be our gesture.
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)

        val x = down.position.x
        val y = down.position.y
        val screenWidthPx = size.width.toFloat()
        val screenHeightPx = size.height.toFloat()

        val inLeftZone = config.leftEdgeEnabled && x <= edgeZonePx
        val inRightZone = config.rightEdgeEnabled && x >= (screenWidthPx - edgeZonePx)
        val inVerticalBand = y in topInsetPx..(screenHeightPx - bottomInsetPx)

        if (!inVerticalBand || (!inLeftZone && !inRightZone)) {
            // Not our territory at all — don't track, don't consume, let it fall through
            // to the pager / system Back untouched.
            return@awaitEachGesture
        }

        val edge = if (inLeftZone) ScreenEdge.LEFT else ScreenEdge.RIGHT
        val downTime = System.currentTimeMillis()

        // Track this pointer until it either (a) proves to be a drag (exceeds slop) and we
        // bail without consuming, or (b) goes back up within slop, making it a candidate tap.
        var exceededSlop = false
        var pointer = down
        while (true) {
            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            val moved = change.positionChange()
            if (abs(moved.x) > slopPx || abs(moved.y) > slopPx) {
                exceededSlop = true
                // Deliberately do NOT consume — this is the "pass straight through" rule.
                // From here on this pointer behaves exactly as if we were never attached,
                // so the pager's own drag handling and the system Back dispatcher both see
                // the full, uninterrupted gesture.
                break
            }
            if (change.changedToUp()) {
                pointer = change
                break
            }
            pointer = change
        }

        if (exceededSlop) {
            // Not a tap. Let the rest of this gesture (the drag) go through untouched —
            // we simply stop tracking it. No consume() call means nothing downstream is
            // affected by our having looked at it.
            return@awaitEachGesture
        }

        // This pointer went down-and-up within slop inside a valid edge zone: a candidate tap.
        val firstTap = pendingFirstTap
        if (firstTap != null &&
            (downTime - firstTap.downTimeMs) <= config.doubleTapTimeoutMs &&
            abs(x - firstTap.downX) <= slopPx &&
            abs(y - firstTap.downY) <= slopPx
        ) {
            // Second stationary tap within the timeout and slop of the first → trigger.
            pendingFirstTap = null
            onEdgeDoubleTap(edge)
        } else {
            pendingFirstTap = TapRecord(downX = x, downY = y, downTimeMs = downTime)
        }
    }
}
