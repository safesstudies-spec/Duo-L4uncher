package com.duolauncher.app.wallpaper

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.graphics.drawable.Drawable

/**
 * Standard launcher wallpaper handling. Two distinct cases:
 *
 *  1. Static wallpaper rendering behind the home screen: a third-party launcher does NOT draw
 *     the wallpaper itself in most cases — the system compositor (SurfaceFlinger) draws the
 *     wallpaper surface behind the launcher Activity's window automatically, as long as the
 *     Activity's theme sets `windowShowWallpaper = true` (see themes.xml) and the window flag
 *     `FLAG_SHOW_WALLPAPER` is set. We never need to manually fetch and draw the bitmap for the
 *     common "see the wallpaper behind my icons" case.
 *
 *  2. Letting the USER set a new wallpaper (from a picker, from a photo, etc.): this does need
 *     `WallpaperManager`, hence the SET_WALLPAPER permission declared in the manifest.
 */
object WallpaperRenderer {

    fun enableWallpaperWindow(activity: Activity) {
        activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
    }

    fun currentWallpaperDrawable(context: Context): Drawable? {
        return try {
            WallpaperManager.getInstance(context).drawable
        } catch (e: SecurityException) {
            null // Some OEM/managed-profile configurations restrict wallpaper drawable access.
        }
    }

    fun openSystemWallpaperPicker(context: Context) {
        val intent = android.content.Intent(android.content.Intent.ACTION_SET_WALLPAPER)
        context.startActivity(android.content.Intent.createChooser(intent, "Set wallpaper"))
    }
}
