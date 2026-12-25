# Duo Launcher

A Kotlin + Jetpack Compose Android home-screen launcher, targeting Android 14+ (API 34),
with edge-triggered pinned overlays, a circular wrap-around home tile carousel, an
extreme-left widgets/feed utility pane, and a landscape Fold-style dual-pane workspace with
tiered multi-window launch support.

This is a **working architectural skeleton**, not a store-ready app: every piece listed in
the spec is implemented with real framework calls and real control flow (not stubs that
just `TODO()`), but icon rendering, persistence wiring, and settings UI are left at the
"obviously where you'd finish it" level so the file count stays reviewable. It has not been
compiled against a real Android SDK/toolchain in this environment (no SDK or emulator
available here) — build it in Android Studio (Koala+ / AGP 8.6) to shake out any
version-skew issues between the pinned library versions in `app/build.gradle.kts` and
whatever's current when you pull it in.

## Project structure

```
DuoLauncher/
├── settings.gradle.kts
├── build.gradle.kts                      # root: AGP + Kotlin + Compose-compiler plugin versions
├── gradle.properties
└── app/
    ├── build.gradle.kts                   # compileSdk 34, minSdk 29, Compose BOM, DataStore
    └── src/main/
        ├── AndroidManifest.xml            # Home role, permissions, <queries>, OEM notes
        ├── java/com/duolauncher/app/
        │   ├── MainActivity.kt            # single Activity root, orientation branch
        │   ├── DuoLauncherApp.kt
        │   ├── gestures/
        │   │   ├── EdgeZoneConfig.kt      # configurable hit-zone/timeout/slop
        │   │   ├── EdgeGestureDetector.kt # double-tap-vs-back-swipe discriminator
        │   │   └── GestureExclusionHelper.kt
        │   ├── ui/
        │   │   ├── home/
        │   │   │   ├── CircularPagerState.kt   # infinite-index-space wrap math
        │   │   │   └── HomePagerScreen.kt      # outer (utility pane) + inner (circular) pagers
        │   │   ├── overlay/PinnedOverlayPanel.kt
        │   │   ├── utility/
        │   │   │   ├── UtilityPaneScreen.kt
        │   │   │   └── FeedSlot.kt        # Google feed reality-check + fallback modes
        │   │   ├── landscape/LandscapeDualPaneScreen.kt   # Tier A, always works
        │   │   ├── drawer/AppDrawerScreen.kt
        │   │   └── dock/DockBar.kt
        │   ├── data/
        │   │   ├── AppRepository.kt       # LauncherApps-based enumeration
        │   │   ├── IconPackLoader.kt      # appfilter.xml-compatible icon packs
        │   │   └── PinnedItemsStore.kt    # DataStore persistence, per-edge pin sets
        │   ├── multiwindow/
        │   │   ├── SplitScreenCapabilityDetector.kt   # Tier B pre-flight check
        │   │   └── MultiWindowLaunchHelper.kt         # Tier B launch + Tier C fallback
        │   ├── widgethost/LauncherWidgetHost.kt        # AppWidgetHost wrapper
        │   ├── quickactions/QuickActionsProvider.kt    # flashlight/wifi/screenshot/settings
        │   └── wallpaper/WallpaperRenderer.kt
        └── res/values/{strings.xml,themes.xml}
```

## Gradle / dependency notes

- **AGP 8.6.0 / Kotlin 2.0.21** — pick whatever is current/LTS when you actually open this;
  these are pinned to what was current and compatible with Compose Compiler-as-Kotlin-plugin
  (K2) at time of writing.
- **Compose BOM 2024.09.03** keeps `ui`, `ui-graphics`, `foundation`, `material3` versions
  mutually compatible — don't version-pin those artifacts individually.
- **`androidx.compose.foundation:foundation`** is what provides `HorizontalPager` (stable
  since Compose 1.6) — this is NOT in `material3`, it's in `foundation`.
- **`androidx.datastore:datastore-preferences`** replaces raw `SharedPreferences` for pinned
  item persistence (`PinnedItemsStore.kt`) — async, `Flow`-based, main-thread-safe.
- No `SYSTEM_ALERT_WINDOW` dependency anywhere: the pinned overlay is drawn **inside** the
  launcher's own Compose window (a `Box` layered over home content), not as a system overlay
  window. This avoids an entire class of permission friction and Play Console scrutiny.

## Edge gesture architecture (avoiding the accessibility/touch-hijack pitfall)

See `gestures/EdgeGestureDetector.kt` for the full reasoning in comments; the short version:

- We attach a `Modifier.pointerInput` to the **launcher's own root Compose tree**, not a
  system-wide `AccessibilityService` or a blocking `View.onInterceptTouchEvent` wall. We're
  already receiving every touch on the home screen; there's no need to "reach outside" our
  own window for the common case.
- The detector distinguishes **gesture shape**, not just position: a touch-down inside the
  edge zone is tracked, but the instant it moves past `doubleTapSlopDp` horizontally or
  vertically, we classify it as a drag and **stop consuming it** — it falls through
  untouched to the Compose pager's own drag handling and to the OS's gesture-nav Back
  dispatcher beneath it. Only a touch that goes down-and-up again within slop, twice, inside
  the timeout window, fires the overlay.
- `ViewCompat.setSystemGestureExclusionRects` (`GestureExclusionHelper.kt`) is available but
  **off by default** — only invoke it if you observe an OEM skin eating the tap-down event
  before Compose sees it, and even then with a short (few-dp) rect, never the full edge
  height, respecting the ~200dp/edge platform budget.
- An **optional, disabled-by-default** extension point for "trigger the overlay even when a
  different app is foregrounded" is documented but **not implemented** — it would require an
  `AccessibilityService`, which is a heavy, Play-flagged capability inappropriate to ship
  silently-on. Pressing Home already returns the user to the launcher, which covers the vast
  majority of the use case without it.

## Circular pager implementation

`CircularPagerState.kt` uses the standard "virtual infinite index space" technique:
`HorizontalPager`'s own `pageCount` is set to a huge number (`Int.MAX_VALUE / 2`, rounded to
a multiple of the real page count), the pager starts at the middle of that space, and each
virtual index is mapped to a real tile index with `virtualIndex % realPageCount`. Because the
user can never reach virtual index 0 or `Int.MAX_VALUE` in a real session, Compose's built-in
snap/fling/overscroll physics apply uniformly at every real-page boundary — there is no
special-cased "wrap" animation and no dead-end bounce code to maintain. The one thing this
approach does NOT give you for free is the extreme-left Utility Pane's dead-end behavior,
which is why `HomePagerScreen.kt` composes **two** pagers: an outer, 2-page, non-circular
pager (Utility Pane | circular-tiles window) and an inner circular pager for the tiles
themselves.

## Landscape dual-pane + multi-window (Tier A / B / C)

- **Tier A — `ui/landscape/LandscapeDualPaneScreen.kt`**: a plain Compose `Row` with two
  panes. This is pure in-process UI; it works on every device, every OEM, every Android
  version in scope, with zero OS cooperation required. It is what renders the instant the
  device rotates to landscape, full stop.
- **Tier B — `multiwindow/MultiWindowLaunchHelper.kt` + `SplitScreenCapabilityDetector.kt`**:
  when the user picks an "app pair" to launch together, we (1) run a best-effort capability
  check (freeform feature flag, low-RAM device check — see detector comments on why this can
  only ever be a *likelihood*, never a guarantee), then (2) launch both target activities with
  `FLAG_ACTIVITY_LAUNCH_ADJACENT` via `ActivityOptions`. The OS and/or OEM skin is always free
  to ignore or reinterpret this request — that's an explicit, documented part of the platform
  contract, not a bug in this code.
- **Tier C — fallback, same file**: if the adjacent-launch call throws (observed behavior on
  some OEM builds that reject the flag from third-party callers outright) or the pre-flight
  check reports `UNSUPPORTED`, we launch the **primary** app alone — so the user's tap always
  does *something* — and return a `FallbackSingleApp(reason)` result the UI layer renders as a
  small, non-blocking pill/snackbar offering a manual "open Recents and drag to split" nudge
  (`openSystemRecentsAsManualFallback()`). We never claim to have created a Samsung "App Pair"
  (there is no public API for that) and never attempt to force a split via Accessibility.

## Manifest declarations & permissions checklist

| Declaration | Why |
|---|---|
| `CATEGORY_HOME` + `CATEGORY_DEFAULT` intent-filter on `MainActivity` | Required for "Set as default launcher" to appear at all |
| `QUERY_ALL_PACKAGES` + `<queries>` block | Enumerate installed apps for drawer/dock/icon-pack resolution (API 30+ visibility rules) |
| `SET_WALLPAPER`, `SET_WALLPAPER_HINTS` | User-initiated wallpaper changes only — background rendering is free via `windowShowWallpaper` |
| `BIND_APPWIDGET` | Embedding third-party widgets in the Utility Pane via `AppWidgetHost` |
| `CAMERA` + `FLASHLIGHT` | Flashlight quick action (`CameraManager.setTorchMode`) |
| `VIBRATE` | Haptic feedback on overlay open / long-press |
| `resizeableActivity="true"`, `enableOnBackInvokedCallback="true"` on `<application>` | Required for correct predictive-back and multi-window behavior on API 34+, and assumed baseline for Android 17 / One UI 9 (below) |
| `android:configChanges="orientation\|screenSize\|..."` on `MainActivity` | Avoid a full Activity recreate on the rotation that triggers Tier A/B switching — we want to swap Compose content, not destroy/recreate the Activity and lose overlay/pager state |

**Not requested:** `CHANGE_WIFI_STATE` (silently ignored for third-party apps on API 29+;
Wi-Fi quick action deep-links to `Settings.Panel.ACTION_WIFI` instead), any screenshot-capture
permission (no stable public API exists — the quick action shows the hardware-chord hint
instead), and `SYSTEM_ALERT_WINDOW` (the pinned overlay never needs to draw outside our own
window).

## Known build issues

- **`RowScope.weight` resolution error** (`Cannot access 'val RowColumnParentData?.weight:
  Float': it is internal in file`): hit during CI with Compose BOM `2024.09.03` paired against
  the `org.jetbrains.kotlin.plugin.compose` Gradle plugin on Kotlin `2.0.21`. Worked around in
  `ui/landscape/LandscapeDualPaneScreen.kt` by using two `Modifier.fillMaxWidth(fraction)` calls
  (fractions summing to 1.0 against the Row's own width) instead of `RowScope.weight(...)`,
  which sidesteps the issue entirely. If you hit the same error elsewhere, apply the same
  fraction-based substitution, or try bumping the Compose BOM / Kotlin version pair to a
  combination you've verified doesn't exhibit it.
- The CI workflow (`.github/workflows/build.yml`) does **not** use
  `android-actions/setup-android@v3` — that action calls `sdkmanager tools`, a package removed
  from current `cmdline-tools` releases, so it fails outright on current runner images. The
  workflow instead locates the SDK already preinstalled on the `ubuntu-latest` runner image and
  only installs the specific platform/build-tools this project needs.

## OEM caveats (read before you assume parity with Nova/Lawnchair)

- **Samsung One UI "App Pairs"** are a private system feature. A third-party launcher cannot
  create one programmatically — only hand off to the system's own multi-window/App Pair UI as
  a manual next step (Tier C).
- **Google Discover feed** is not embeddable by a non-system-signed launcher. See the long
  comment in `ui/utility/FeedSlot.kt` for the three legitimate fallback shapes; don't let a
  task tracker silently turn into "fake the feed by scraping Discover," which breaks ToS.
- **`FLAG_ACTIVITY_LAUNCH_ADJACENT`** is honored inconsistently across OEM skins; some reject
  it with a `SecurityException` for non-privileged callers. Always launch through
  `MultiWindowLaunchHelper`, never call `startActivity` with that flag directly elsewhere in
  the app, so the Tier C fallback path is never bypassed.
- **Foldable posture** (table-top mode, hinge angle) is not read in this skeleton via Jetpack
  `WindowManager`'s `FoldingFeature` API — Tier A's dual-pane layout triggers on `Configuration`
  orientation alone. Wiring `WindowInfoTracker` to additionally react to hinge posture (e.g.
  widen the left pane in table-top mode) is a documented, isolated extension to
  `LandscapeDualPaneScreen.kt`, not a redesign.

## Android 17 / One UI 9 — explicit permission & windowing behavior note

At the time this project was built, Android 17 and One UI 9 were not yet in general release,
so the specifics below are a **documented risk register to re-validate against the final
public SDK/OEM build**, not a claim of tested behavior:

- **Predictive back and `enableOnBackInvokedCallback`**: Android has been moving toward
  *requiring* opt-in (rather than merely recommending it) for full predictive-back animation
  participation across more surfaces each release. This project already sets
  `android:enableOnBackInvokedCallback="true"`; re-check whether Android 17 adds a stricter
  enforcement mode (e.g. ignoring legacy `onBackPressed()` overrides entirely) and audit that
  `MainActivity` has no legacy back handling relying on the old callback path.
- **Partner/"freeform on phones" windowing**: recent Android releases have progressively
  extended desktop-style freeform windowing from large-screen/Fold devices toward handsets
  under certain OEM configurations. If Android 17 / One UI 9 ships freeform-on-phone more
  broadly, `SplitScreenCapabilityDetector`'s `FEATURE_FREEFORM_WINDOW_MANAGEMENT` check may
  start returning `true` on devices it previously didn't, which should only ever *improve*
  Tier B's success rate — but re-verify `MultiWindowLaunchHelper`'s exception handling still
  covers whatever new rejection behavior (if any) accompanies broader freeform rollout.
- **Permission auto-reset / one-time grants**: Android has steadily tightened automatic
  permission revocation for unused apps and runtime one-time grants. None of this project's
  permissions are runtime-dangerous in the classic sense except `CAMERA` (flashlight) — budget
  for a re-prompt flow if Android 17 narrows the torch-without-full-camera-permission path
  further (there has been discussion across recent releases of a dedicated torch API separate
  from `CAMERA`; if Android 17 ships one, prefer it over `CameraManager.setTorchMode`, which
  currently still requires the `CAMERA` permission).
- **Default Home-app role changes**: the `RoleManager`/`CATEGORY_HOME` contract has been
  stable for many releases, but Android has occasionally added extra confirmation friction
  (e.g. additional dialogs, or Settings-page-only role changes instead of an in-app
  `RoleManager.createRequestRoleIntent` prompt) on specific OEM skins. Test the "set as
  default launcher" flow specifically on a real One UI 9 build before assuming the
  `RoleManager` intent path still completes in-app without redirecting to Settings.

**Action item for whoever picks this up closer to Android 17 / One UI 9's actual release:**
re-read this section against the real final release notes and update it — do not treat the
bullets above as verified facts about a shipped OS.
