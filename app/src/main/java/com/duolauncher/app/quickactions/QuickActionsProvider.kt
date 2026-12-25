package com.duolauncher.app.quickactions

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast

enum class QuickActionId { FLASHLIGHT, SCREENSHOT_HINT, WIFI_SETTINGS, APP_SETTINGS, RECENTS }

data class QuickAction(val id: QuickActionId, val label: String)

/**
 * Default quick-action set for the pinned overlay. Kept deliberately small and
 * permission-light; see AndroidManifest.xml comments for why screenshot and Wi-Fi are
 * implemented as *intents to system UI* rather than direct programmatic toggles.
 */
object QuickActionsProvider {

    fun defaultActions(): List<QuickAction> = listOf(
        QuickAction(QuickActionId.FLASHLIGHT, "Flashlight"),
        QuickAction(QuickActionId.WIFI_SETTINGS, "Wi-Fi"),
        QuickAction(QuickActionId.SCREENSHOT_HINT, "Screenshot"),
        QuickAction(QuickActionId.APP_SETTINGS, "Settings"),
    )

    fun run(context: Context, action: QuickAction, flashlightOn: Boolean): Boolean {
        return when (action.id) {
            QuickActionId.FLASHLIGHT -> toggleFlashlight(context, !flashlightOn)
            QuickActionId.WIFI_SETTINGS -> openWifiSettings(context)
            QuickActionId.SCREENSHOT_HINT -> showScreenshotHint(context)
            QuickActionId.APP_SETTINGS -> openSettings(context)
            QuickActionId.RECENTS -> false // Wired from MainActivity via a dedicated system
            // callback where available; there is no portable public API to programmatically
            // invoke Recents from a non-privileged app, so this is a no-op placeholder.
        }
    }

    private fun toggleFlashlight(context: Context, turnOn: Boolean): Boolean {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val camId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cameraManager.setTorchMode(camId, turnOn)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun openWifiSettings(context: Context): Boolean {
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun showScreenshotHint(context: Context): Boolean {
        // No stable public screenshot API exists for third-party launchers. Surface a
        // non-blocking hint instead of silently failing (see Tier C fallback pattern
        // reused here for consistency).
        Toast.makeText(
            context,
            "Press Power + Volume Down to capture a screenshot",
            Toast.LENGTH_SHORT,
        ).show()
        return true
    }

    private fun openSettings(context: Context): Boolean {
        return try {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) {
            false
        }
    }
}
