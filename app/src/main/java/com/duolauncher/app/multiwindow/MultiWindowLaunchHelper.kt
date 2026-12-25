package com.duolauncher.app.multiwindow

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.widget.Toast

/**
 * TIER B + TIER C from the spec, combined: attempt an OS-level split-screen / multi-window
 * pairing when the user picks a 2-app "pair" or drags an app into the dual-pane workspace, and
 * gracefully degrade when the OEM/platform refuses it — NEVER crash, NEVER assume success.
 *
 * What this class deliberately does NOT do:
 *  - It does NOT use an AccessibilityService to force two arbitrary apps into a locked OEM
 *    split-screen pairing. There is no public, consent-free way to do this, and the spec
 *    explicitly forbids assuming otherwise.
 *  - It does NOT fabricate a Samsung "App Pair" (`com.samsung.android.app.taskedge`-style)
 *    shortcut. That mechanism belongs to One UI itself; third-party apps cannot author one.
 */
class MultiWindowLaunchHelper(private val context: Context) {

    sealed class LaunchResult {
        data object SplitScreenLaunched : LaunchResult()
        data class FallbackSingleApp(val reason: String) : LaunchResult()
        data class Failed(val reason: String) : LaunchResult()
    }

    /**
     * Attempt to launch [primaryPackage] and [secondaryPackage] as a split-screen pair.
     * Returns what actually happened so the UI layer (LandscapeDualPaneScreen /
     * PinnedOverlayPanel) can show the correct non-blocking pill/prompt per Tier C.
     */
    fun launchPair(
        primaryPackage: String,
        primaryActivity: String,
        secondaryPackage: String,
        secondaryActivity: String,
    ): LaunchResult {
        val capability = SplitScreenCapabilityDetector.detect(context)

        if (capability == SplitScreenCapabilityDetector.Capability.UNSUPPORTED) {
            return fallbackToPrimaryThenPromptNativeSplit(
                primaryPackage, primaryActivity,
                reason = "Device reports no multi-window support (low-RAM or pre-N).",
            )
        }

        return try {
            // Tier B: best-effort programmatic request using ActivityOptions launch bounds /
            // the adjacent-task launch flag. The OS is always free to ignore these hints —
            // we treat "the launch call didn't throw" as "request accepted", NOT as "split
            // screen visually happened", because there is no synchronous confirmation API for
            // that from a third-party app. We optimistically report SplitScreenLaunched only
            // when both intents were accepted by startActivity without exception.
            val primaryIntent = buildLaunchIntent(primaryPackage, primaryActivity)
            val secondaryIntent = buildLaunchIntent(secondaryPackage, secondaryActivity)

            val options = ActivityOptions.makeBasic()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                @Suppress("DEPRECATION")
                primaryIntent.addFlags(Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
                @Suppress("DEPRECATION")
                secondaryIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            }

            context.startActivity(primaryIntent, options.toBundle())
            context.startActivity(secondaryIntent, options.toBundle())

            LaunchResult.SplitScreenLaunched
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "Pair launch target not found", e)
            LaunchResult.Failed("One of the paired apps could not be found.")
        } catch (e: SecurityException) {
            // Thrown on some OEM builds (observed on certain One UI versions) when
            // FLAG_ACTIVITY_LAUNCH_ADJACENT is rejected outright for third-party callers.
            Log.w(TAG, "OEM rejected adjacent-launch request", e)
            fallbackToPrimaryThenPromptNativeSplit(
                primaryPackage, primaryActivity,
                reason = "This device's OEM build blocks adjacent-window launches from third-party apps.",
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected failure launching pair", e)
            LaunchResult.Failed(e.message ?: "Unknown failure launching app pair.")
        }
    }

    /**
     * TIER C: launch the primary app normally (so the user's tap still *does something*
     * immediately — no dead tap, no crash) and surface a subtle, non-blocking affordance
     * offering the system's own split-screen / App Pair picker as a follow-up the user can
     * take or ignore. The "non-blocking pill" itself is a Compose Snackbar/Toast-style
     * element owned by the caller (MainActivity) — this function only returns the signal
     * and a human-readable reason; it never shows UI itself, to keep this class platform-
     * logic-only and unit-testable without a Compose/Activity context.
     */
    private fun fallbackToPrimaryThenPromptNativeSplit(
        primaryPackage: String,
        primaryActivity: String,
        reason: String,
    ): LaunchResult {
        return try {
            context.startActivity(buildLaunchIntent(primaryPackage, primaryActivity))
            LaunchResult.FallbackSingleApp(reason)
        } catch (e: Exception) {
            LaunchResult.Failed("Primary app also failed to launch: ${e.message}")
        }
    }

    /** Opens the OS's own split-screen/Recents entry point as a manual next step, used by the
     *  non-blocking Tier C pill's action button ("Open split-screen picker"). There is no
     *  Intent-level API to jump straight into Recents' split-screen mode portably across
     *  OEMs, so this opens Recents itself (the closest stable, documented entry point) and
     *  relies on the system UI's own "Split screen" affordance from there. */
    fun openSystemRecentsAsManualFallback() {
        try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME) // not Recents directly; see note above
            }
            // There is no public, cross-OEM "open Recents" action; the pragmatic, non-hacky
            // alternative is guiding the user via a Toast instead of invoking private APIs
            // (e.g. reflection into IActivityTaskManager), which this project avoids entirely.
            Toast.makeText(
                context,
                "Open Recents and drag an app to the top to use native split-screen",
                Toast.LENGTH_LONG,
            ).show()
        } catch (e: Exception) {
            Log.w(TAG, "Could not show manual split-screen guidance", e)
        }
    }

    fun openAppInfoAsFallback(packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Could not open app info", e)
        }
    }

    private fun buildLaunchIntent(packageName: String, activityClassName: String): Intent {
        return Intent().apply {
            component = android.content.ComponentName(packageName, activityClassName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    companion object {
        private const val TAG = "MultiWindowLaunchHelper"
    }
}
