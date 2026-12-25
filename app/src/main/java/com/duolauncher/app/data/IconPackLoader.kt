package com.duolauncher.app.data

import android.content.Context
import android.content.pm.PackageManager
import android.content.res.XmlResourceParser
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser

/**
 * Minimal loader for the de-facto community icon-pack standard used by launchers like Nova /
 * Lawnchair / ADW (an `appfilter.xml` inside the icon pack APK mapping `ComponentInfo{pkg/cls}`
 * to a drawable resource name, optionally with an adaptive-icon `iconback`/`iconmask`/`iconupon`
 * theming set). Supporting this format (rather than inventing a bespoke one) means Duo Launcher
 * is compatible with the large existing library of community icon packs on day one.
 */
object IconPackLoader {

    data class IconPackInfo(val packageName: String, val displayName: String)

    private data class AppFilterEntry(val component: String, val drawableName: String)

    fun discoverInstalledIconPacks(context: Context): List<IconPackInfo> {
        val pm = context.packageManager
        // Icon packs declare this intent action in their manifest by convention.
        val intent = android.content.Intent("org.adw.launcher.THEMES")
        val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        return resolved.map {
            IconPackInfo(
                packageName = it.activityInfo.packageName,
                displayName = it.loadLabel(pm).toString(),
            )
        }
    }

    fun resolveThemedIcon(context: Context, pack: IconPackInfo, targetPackage: String): Drawable? {
        return try {
            val packResources = context.packageManager.getResourcesForApplication(pack.packageName)
            val appFilterId = packResources.getIdentifier("appfilter", "xml", pack.packageName)
            if (appFilterId == 0) return null

            val parser = packResources.getXml(appFilterId)
            val entry = findMatchingEntry(parser, targetPackage) ?: return null
            val drawableId = packResources.getIdentifier(entry.drawableName, "drawable", pack.packageName)
            if (drawableId == 0) null else packResources.getDrawable(drawableId, null)
        } catch (e: Exception) {
            null
        }
    }

    private fun findMatchingEntry(parser: XmlResourceParser, targetPackage: String): AppFilterEntry? {
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component") ?: ""
                val drawable = parser.getAttributeValue(null, "drawable") ?: ""
                if (component.contains(targetPackage)) {
                    return AppFilterEntry(component, drawable)
                }
            }
            eventType = parser.next()
        }
        return null
    }
}
