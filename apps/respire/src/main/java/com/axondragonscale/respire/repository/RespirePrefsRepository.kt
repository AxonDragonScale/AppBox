package com.axondragonscale.respire.repository

import androidx.datastore.preferences.core.booleanPreferencesKey
import com.axondragonscale.commons.CommonJson
import com.axondragonscale.commons.createPreferencesDataStore
import com.axondragonscale.commons.pref
import com.axondragonscale.commons.serializedPref
import com.axondragonscale.respire.model.RespireSettings
import kotlinx.coroutines.flow.Flow

private const val PREFS_STORE = "respire_prefs"
private const val SETTINGS_KEY = "settings"
private const val ONBOARDING_DONE_KEY = "onboardingDone"
private const val NOTIFICATIONS_ASKED_KEY = "notificationsAsked"

/**
 * Everything the app stores outside the database, on one DataStore. [RespireSettings] is one of its
 * prefs; state that is not a setting gets its own pref beside it.
 */
class RespirePrefsRepository {

    private val dataStore = createPreferencesDataStore(PREFS_STORE)

    private val settingsPref = dataStore.serializedPref(SETTINGS_KEY, RespireSettings(), CommonJson)
    private val onboardingDonePref = dataStore.pref(booleanPreferencesKey(ONBOARDING_DONE_KEY), false)
    private val notificationsAskedPref = dataStore.pref(booleanPreferencesKey(NOTIFICATIONS_ASKED_KEY), false)

    val settings: Flow<RespireSettings> = settingsPref.flow

    suspend fun updateSettings(transform: (RespireSettings) -> RespireSettings) = settingsPref.update(transform)

    /** First run only: once set, nothing in the app ever shows onboarding again. */
    val onboardingDone: Flow<Boolean> = onboardingDonePref.flow

    suspend fun setOnboardingDone() = onboardingDonePref.set(true)

    /**
     * Android shows its notification dialog only while the user has refused it at most once, and
     * nothing reports whether we ever asked — this pref is that memory.
     */
    val notificationsAsked: Flow<Boolean> = notificationsAskedPref.flow

    suspend fun setNotificationsAsked() = notificationsAskedPref.set(true)
}
