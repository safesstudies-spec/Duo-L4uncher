package com.duolauncher.app.ui.utility

/**
 * ============================================================================================
 * IMPORTANT — read before wiring a "Google feed" (the "swipe furthest left -> news feed" pane
 * popularized by the Pixel Launcher / "Google Discover") into a THIRD-PARTY launcher.
 * ============================================================================================
 *
 * The real Google feed surface ("Discover") is NOT a public API. It is rendered by the Google
 * app (`com.google.android.googlequicksearchbox`) and is only wired into the system feed slot
 * for launchers that are **system-signed** or that Google has specifically allow-listed via a
 * private, non-public `GEL` (Google Experience Launcher) integration contract — things like
 * `SearchManager` system-level feed hooks are not exposed to arbitrary APKs. A third-party,
 * non-system-signed launcher (which is what this project builds and what you'll sideload /
 * ship on Play) structurally CANNOT embed the real Discover feed in-process. Any tutorial
 * claiming otherwise is either describing a system/OEM-privileged build or is using one of
 * the fallbacks below, dressed up to look native.
 *
 * What you CAN legitimately do, in order of fidelity:
 *
 *   1. FEED_INTENT fallback (recommended default): keep a dedicated FeedSlot in the Utility
 *      Pane that, on tap, launches the Google app's own feed/Discover surface via a plain
 *      `Intent` (e.g. targeting the Google app's exported search/feed activity if present, or
 *      simply `Intent(Intent.ACTION_MAIN).setPackage("com.google.android.googlequicksearchbox")`).
 *      This hands off to Google's real app UI rather than rendering it ourselves — reliable,
 *      policy-safe, but it's a full-screen handoff, not an embedded pane.
 *
 *   2. CUSTOM TABS fallback: render a *different*, non-Google news surface (an RSS aggregator,
 *      a publisher's AMP page, a user-chosen news URL) inside a `CustomTabsIntent` or a plain
 *      in-process `WebView`. This genuinely embeds inline, swipeable content in the pane, at
 *      the cost of it not being Google's Discover feed specifically.
 *
 *   3. Disabled / replaced slot: let the user swap the feed slot for a widget instead (weather,
 *      calendar, notes) — fully in our control via [com.duolauncher.app.widgethost.LauncherWidgetHost],
 *      with zero of the above caveats.
 *
 * This skeleton implements the slot as swappable between (2) and (3) by default, with (1)
 * wired as the "Open feed" action for users who have the Google app installed and want a
 * one-tap handoff instead of an embedded WebView.
 */
enum class FeedSlotMode { DISABLED, WEBVIEW_NEWS, GOOGLE_APP_HANDOFF }

data class FeedSlotState(
    val mode: FeedSlotMode = FeedSlotMode.DISABLED,
    val newsUrl: String = "https://news.google.com/",
)
