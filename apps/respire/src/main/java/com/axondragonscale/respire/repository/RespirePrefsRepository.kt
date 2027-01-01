package com.axondragonscale.respire.repository

import androidx.datastore.preferences.core.booleanPreferencesKey
import com.axondragonscale.commons.CommonJson
import com.axondragonscale.commons.createPreferencesDataStore
import com.axondragonscale.commons.pref
import com.axondragonscale.commons.serializedPref
import com.axondragonscale.respire.model.PauseState
import com.axondragonscale.respire.model.RespireSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.Instant

private const val PREFS_STORE = "respire_prefs"
private const val SETTINGS_KEY = "settings"
private const val ONBOARDING_DONE_KEY = "onboardingDone"
private const val NOTIFICATIONS_ASKED_KEY = "notificationsAsked"
private const val PAUSE_KEY = "pause"

/**
 * Everything the app stores outside the database, on one DataStore. [RespireSettings] is one of
 * its prefs; pause state and onboarding flags live beside it and are never part of a backup.
 */
class RespirePrefsRepository {

    private val dataStore = createPreferencesDataStore(PREFS_STORE)

    private val settingsPref = dataStore.serializedPref(SETTINGS_KEY, RespireSettings(), CommonJson)
    private val onboardingDonePref = dataStore.pref(booleanPreferencesKey(ONBOARDING_DONE_KEY), false)
    private val notificationsAskedPref = dataStore.pref(booleanPreferencesKey(NOTIFICATIONS_ASKED_KEY), false)
    private val pausePref = dataStore.serializedPref(PAUSE_KEY, PauseState.Inactive, CommonJson)

    val settings: Flow<RespireSettings> = settingsPref.flow

    suspend fun currentSettings(): RespireSettings = settingsPref.get()

    suspend fun updateSettings(transform: (RespireSettings) -> RespireSettings) = settingsPref.update(transform)

    suspend fun replaceSettings(settings: RespireSettings) = settingsPref.set(settings)

    /** First run only: once set, nothing in the app ever shows onboarding again. */
    val onboardingDone: Flow<Boolean> = onboardingDonePref.flow

    suspend fun setOnboardingDone() = onboardingDonePref.set(true)

    /**
     * Android shows its notification dialog only while the user has refused it at most once, and
     * nothing reports whether we ever asked — this pref is that memory.
     */
    val notificationsAsked: Flow<Boolean> = notificationsAskedPref.flow

    suspend fun setNotificationsAsked() = notificationsAskedPref.set(true)

    /** The active pause, or null when reminders are not paused; check [PauseState.isActiveAt] for expiry. */
    val pause: Flow<PauseState?> = pausePref.flow.map { state -> state.takeIf { it.isActive } }

    suspend fun setPause(state: PauseState) {
        if (state.isActive) pausePref.set(state) else clearPause()
    }

    suspend fun clearPause() = pausePref.set(PauseState.Inactive)

    suspend fun pauseForHour(now: Instant = Clock.System.now()) = setPause(PauseState.forHour(now))

    suspend fun pauseTonight(now: Instant = Clock.System.now()) = setPause(PauseState.tonight(now))

    suspend fun pauseUntilResumed() = setPause(PauseState.UntilResumed)
}
