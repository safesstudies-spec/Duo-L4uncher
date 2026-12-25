package com.duolauncher.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "duo_launcher_prefs")

/**
 * Persists pinned-overlay apps (per edge, since left/right pins are independent per the spec's
 * "anchored to whichever edge was tapped" model) and dock pins. Stored as `pkg/cls` strings.
 */
class PinnedItemsStore(private val context: Context) {

    private val leftPinnedKey = stringSetPreferencesKey("pinned_left")
    private val rightPinnedKey = stringSetPreferencesKey("pinned_right")
    private val dockPinnedKey = stringSetPreferencesKey("pinned_dock")

    fun leftPinned(): Flow<Set<String>> = context.dataStore.data.map { it[leftPinnedKey] ?: emptySet() }
    fun rightPinned(): Flow<Set<String>> = context.dataStore.data.map { it[rightPinnedKey] ?: emptySet() }
    fun dockPinned(): Flow<Set<String>> = context.dataStore.data.map { it[dockPinnedKey] ?: emptySet() }

    suspend fun pin(edge: PinEdge, componentKey: String) {
        context.dataStore.edit { prefs ->
            val key = keyFor(edge)
            prefs[key] = (prefs[key] ?: emptySet()) + componentKey
        }
    }

    suspend fun unpin(edge: PinEdge, componentKey: String) {
        context.dataStore.edit { prefs ->
            val key = keyFor(edge)
            prefs[key] = (prefs[key] ?: emptySet()) - componentKey
        }
    }

    private fun keyFor(edge: PinEdge) = when (edge) {
        PinEdge.LEFT -> leftPinnedKey
        PinEdge.RIGHT -> rightPinnedKey
        PinEdge.DOCK -> dockPinnedKey
    }

    enum class PinEdge { LEFT, RIGHT, DOCK }
}
