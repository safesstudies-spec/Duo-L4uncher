package com.duolauncher.app.gestures

import android.graphics.Rect
import android.view.View
import androidx.core.view.ViewCompat

/**
 * `setSystemGestureExclusionRects` tells the OS "don't treat touches starting in this rect as
 * the system Back/nav gesture; give them to me first." It is tempting to use this to simplify
 * [detectEdgeDoubleTap], but the spec is explicit: use it ONLY if strictly needed, and respect
 * the per-edge height budget the platform enforces (Android silently caps the total excluded
 * height per edge — historically ~200dp — and ignores/truncates anything beyond that budget,
 * logging a warning). We do NOT use this as our primary conflict-avoidance mechanism; the
 * tap-vs-drag shape distinction in EdgeGestureDetector.kt already lets Back swipes through
 * without needing exclusion at all. This helper exists ONLY for the narrow case where an OEM
 * skin (observed on some One UI builds) over-eagerly claims the first ~8dp of the edge for its
 * own corner gestures, swallowing our tap-down events before they reach Compose.
 *
 * Call this with a SMALL rect (a few dp tall, vertically centered on the content you actually
 * need taps for) — never the full screen height — and re-apply on every layout pass since the
 * OS does not retain exclusion rects across layout changes.
 */
object GestureExclusionHelper {

    private const val MAX_EXCLUSION_HEIGHT_DP = 200

    fun applyNarrowExclusion(
        rootView: View,
        edge: ScreenEdge,
        zoneWidthPx: Int,
        centerYPx: Int,
        bandHeightPx: Int,
    ) {
        val density = rootView.resources.displayMetrics.density
        val maxHeightPx = (MAX_EXCLUSION_HEIGHT_DP * density).toInt()
        val safeHeightPx = bandHeightPx.coerceAtMost(maxHeightPx)

        val top = (centerYPx - safeHeightPx / 2).coerceAtLeast(0)
        val bottom = top + safeHeightPx

        val rect = when (edge) {
            ScreenEdge.LEFT -> Rect(0, top, zoneWidthPx, bottom)
            ScreenEdge.RIGHT -> Rect(rootView.width - zoneWidthPx, top, rootView.width, bottom)
        }

        ViewCompat.setSystemGestureExclusionRects(rootView, listOf(rect))
    }

    fun clearExclusion(rootView: View) {
        ViewCompat.setSystemGestureExclusionRects(rootView, emptyList())
    }
}
