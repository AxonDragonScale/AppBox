package com.axondragonscale.wallmatic.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.axondragonscale.commons.UIMode
import com.axondragonscale.commons.catching
import com.axondragonscale.commons.createPreferencesDataStore
import com.axondragonscale.commons.enumPref
import com.axondragonscale.commons.log
import com.axondragonscale.commons.pref
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Created by Ronak Harkhani on 19/06/24
 */

private const val APP_PREFS_STORE = "wallmatic_app_prefs"
private const val GRID_SIZE_KEY = "gridSize"
private const val DEFAULT_GRID_SIZE = 2
private val ALLOWED_GRID_SIZES = 2..4

class PreferencesRepository {

    private val dataStore = createPreferencesDataStore(
        name = APP_PREFS_STORE,
        corruptionHandler = ReplaceFileCorruptionHandler { cause ->
            "PreferencesRepository".log { cause }
            emptyPreferences()
        },
    )

    val uiMode = dataStore.enumPref(
        key = stringPreferencesKey("uiMode"),
        default = UIMode.AUTO,
    )

    val dynamicTheme = dataStore.pref(
        key = booleanPreferencesKey("dynamicTheme"),
        default = false,
    )

    val gridSize = GridSizePref(dataStore)
}

/** Grid size preference kept inside [ALLOWED_GRID_SIZES] on both read and write. */
class GridSizePref internal constructor(
    private val dataStore: DataStore<Preferences>,
) {

    private val key = intPreferencesKey(GRID_SIZE_KEY)
    private val delegate = dataStore.pref(key = key, default = DEFAULT_GRID_SIZE)

    val flow: Flow<Int> = delegate.flow
        .map(::sanitize)
        .distinctUntilChanged()

    suspend fun get(): Int = sanitize(delegate.get())

    suspend fun set(value: Int) {
        "PreferencesRepository".catching {
            dataStore.edit { it[key] = sanitize(value) }
        }
    }

    suspend fun update(transform: (Int) -> Int) {
        "PreferencesRepository".catching {
            dataStore.edit { prefs ->
                val current = sanitize(prefs[key] ?: DEFAULT_GRID_SIZE)
                prefs[key] = sanitize(transform(current))
            }
        }
    }

    private fun sanitize(value: Int): Int = value.coerceIn(ALLOWED_GRID_SIZES)
}
