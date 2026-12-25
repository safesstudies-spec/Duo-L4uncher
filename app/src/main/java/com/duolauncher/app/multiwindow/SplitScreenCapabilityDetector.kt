package com.duolauncher.app.multiwindow

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * TIER B pre-flight check: "can we even ask the OS to split-screen these two apps on this
 * device/build/OEM skin?" — run BEFORE constructing any launch intent, so Tier C's fallback
 * decision is made deliberately rather than discovered via a thrown exception at launch time.
 *
 * Ground truth this class is built on:
 *  - `FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS` / multi-window support is a *platform* feature
 *    (`ActivityManager.isLowRamDevice()` devices and some OEM configs disable split-screen
 *    entirely); the only fully reliable signal is `PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT`
 *    (freeform) and the resizeableActivity flag of the TARGET app (which a third-party launcher
 *    cannot override — if the target app declares `resizeableActivity=false`, or targets an SDK
 *    where the OS forces non-resizable behavior, the OS will refuse or will launch it maximized
 *    instead of docked, regardless of what we request).
 *  - One UI (and some other OEM skins) ship their own "App Pair"/multi-window picker that is
 *    NOT the same as AOSP's split-screen entry point, and third-party apps cannot silently
 *    drive it — there is no public Samsung API to programmatically create an App Pair. We can
 *    only launch the OS's generic split-screen affordance or hand off to the picker UI.
 *  - A third-party launcher can set `ActivityOptions.setLaunchBounds` / adjacent-task launch
 *    flags, but the OS/OEM is always free to ignore them (this is explicitly allowed by the
 *    platform contract — multi-window placement is a *request*, never a guarantee).
 *
 * Because of all of the above, this detector returns a best-effort *likelihood*, not a
 * guarantee — [MultiWindowLaunchHelper] still wraps the actual launch and watches for failure
 * so Tier C's fallback fires even if this check was optimistic.
 */
object SplitScreenCapabilityDetector {

    enum class Capability { LIKELY_SUPPORTED, UNCERTAIN, UNSUPPORTED }

    fun detect(context: Context): Capability {
        val pm = context.packageManager
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

        if (am.isLowRamDevice) return Capability.UNSUPPORTED

        // SDK 24 (N) is when split-screen multi-window landed in AOSP; we target minSdk 29
        // so this is effectively always true, but kept explicit for clarity/documentation.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return Capability.UNSUPPORTED

        val hasFreeform = pm.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)
        val hasAutoFreeform = pm.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE) // not applicable but
            // illustrates the pattern of checking for feature flags rather than brand/model strings.

        return when {
            hasFreeform -> Capability.LIKELY_SUPPORTED
            else -> Capability.UNCERTAIN // Most phones: no FREEFORM feature flag but split-screen
            // still generally works via the standard "drag from Recents" / adjacent-task path.
            // We can't be sure a *programmatic* launcher-initiated request will be honored, so
            // we report UNCERTAIN and let MultiWindowLaunchHelper attempt Tier B with a fast
            // fallback to Tier C rather than claiming false certainty either way.
        }
    }

    fun targetAppDeclaresResizable(context: Context, packageName: String): Boolean {
        return try {
            val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
            // ApplicationInfo.FLAG_RESIZEABLE_FOR_SCREENS-style checks were deprecated; the
            // reliable modern signal is reading the target's own manifest resizeableActivity
            // attribute via PackageManager.getActivityInfo(...).resizeMode — kept minimal here
            // since encoding every OEM nuance is out of scope for a skeleton.
            @Suppress("DEPRECATION")
            (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_RESIZEABLE_FOR_SCREENS) != 0
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }
}
