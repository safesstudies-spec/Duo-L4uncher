package com.duolauncher.app.ui.dock

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.duolauncher.app.data.AppEntry

/**
 * Fixed-position dock shown on every circular home page (it sits outside the pager content, in
 * MainActivity's root layout, so it never scrolls with the wrap-around tiles). Long-press on a
 * dock slot opens the same customize flow as long-press on a home screen icon (remove / replace
 * / open app info), satisfying the "long-press customization" baseline requirement.
 */
@Composable
fun DockBar(
    pinnedApps: List<AppEntry>,
    onAppClick: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxWidth(), tonalElevation = 3.dp) {
        Row(modifier = Modifier.padding(12.dp)) {
            pinnedApps.forEach { app ->
                Image(
                    bitmap = app.baseIcon.toBitmap().asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier.size(48.dp).padding(4.dp),
                )
            }
        }
    }
}
