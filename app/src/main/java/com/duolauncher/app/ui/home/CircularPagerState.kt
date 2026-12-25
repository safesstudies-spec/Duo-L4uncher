package com.duolauncher.app.ui.home

/**
 * Circular / wrap-around paging strategy.
 *
 * Compose's `HorizontalPager` (androidx.compose.foundation.pager) is a *finite* pager: it has
 * dead-end bounce at index 0 and index (pageCount - 1) by design. The spec wants inner pages
 * (the "main home pages", i.e. everything except the extreme-left Utility Pane, see
 * ui/utility/UtilityPaneScreen.kt) to wrap circularly with no dead end: swiping left past the
 * last tile brings back the first tile, and vice versa.
 *
 * The standard trick — and the one we use — is a *virtual infinite index space*: back the pager
 * with `pageCount = Int.MAX_VALUE` (or any very large odd number) and map
 * `virtualPage -> realPage` with a modulo. We start the pager at a huge middle offset so the
 * user can swipe "backwards" thousands of times before ever hitting the real index-0 boundary
 * in virtual-index space (which in practice never happens in a session).
 *
 * This gives true wrap-around snap physics for free from `HorizontalPager`'s own fling/snap
 * behavior — we are not reimplementing snapping, just remapping which real content renders at
 * each virtual offset. There is no dead-end bounce on any inner page because, from the pager's
 * point of view, there IS no first or last page.
 */
object CircularPagerMath {

    /** Must be large enough that a user can never scroll to either literal boundary,
     *  and should be an exact multiple of [realPageCount] so modulo stays aligned. */
    fun virtualPageCount(realPageCount: Int): Int {
        require(realPageCount > 0)
        val target = Int.MAX_VALUE / 2
        return target - (target % realPageCount)
    }

    fun startVirtualPage(realPageCount: Int): Int {
        val count = virtualPageCount(realPageCount)
        val middle = count / 2
        return middle - (middle % realPageCount)
    }

    fun realIndexOf(virtualPage: Int, realPageCount: Int): Int {
        require(realPageCount > 0)
        val mod = virtualPage % realPageCount
        return if (mod < 0) mod + realPageCount else mod
    }
}
