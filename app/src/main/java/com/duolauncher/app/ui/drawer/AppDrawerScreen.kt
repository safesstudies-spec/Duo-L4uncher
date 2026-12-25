package com.duolauncher.app.ui.drawer

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.duolauncher.app.data.AppEntry
import androidx.core.graphics.drawable.toBitmap

/**
 * Standard alphabetical app-drawer grid. Opened from a swipe-up gesture on the dock (wired in
 * MainActivity) — gesture plumbing for *that* swipe is plain Compose `draggable`/`AnchoredDraggable`
 * and intentionally has nothing to do with the edge double-tap detector, which only cares about
 * horizontal edges, not the bottom dock.
 */
@Composable
fun AppDrawerScreen(apps: List<AppEntry>, onAppClick: (AppEntry) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 72.dp),
        modifier = Modifier.fillMaxSize().padding(16.dp),
    ) {
        items(apps, key = { it.packageName + it.activityClassName }) { app ->
            Column(modifier = Modifier.padding(8.dp)) {
                Image(
                    bitmap = app.baseIcon.toBitmap().asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                )
                Text(text = app.label, maxLines = 1)
            }
        }
    }
}
