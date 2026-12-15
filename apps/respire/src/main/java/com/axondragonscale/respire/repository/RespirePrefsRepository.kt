package com.axondragonscale.respire.repository

import com.axondragonscale.commons.CommonJson
import com.axondragonscale.commons.createPreferencesDataStore
import com.axondragonscale.commons.serializedPref
import com.axondragonscale.respire.model.RespireSettings
import kotlinx.coroutines.flow.Flow

private const val PREFS_STORE = "respire_prefs"
private const val SETTINGS_KEY = "settings"

/**
 * Everything the app stores outside the database, on one DataStore. [RespireSettings] is one of its
 * prefs; state that is not a setting gets its own pref beside it.
 */
class RespirePrefsRepository {

    private val settingsPref = createPreferencesDataStore(PREFS_STORE)
        .serializedPref(SETTINGS_KEY, RespireSettings(), CommonJson)

    val settings: Flow<RespireSettings> = settingsPref.flow

    suspend fun getSettings(): RespireSettings = settingsPref.get()

    suspend fun updateSettings(transform: (RespireSettings) -> RespireSettings) = settingsPref.update(transform)
}
