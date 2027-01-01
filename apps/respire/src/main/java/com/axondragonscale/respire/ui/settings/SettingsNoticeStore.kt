package com.axondragonscale.respire.ui.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SettingsNotice {
    ScheduleSaved,
}

/**
 * App-level hand-off for the Settings pill after the Schedule editor saves. Integration or the
 * editor calls [scheduleSaved]; Settings consumes the pending notice and shows the compact pill.
 */
class SettingsNoticeStore {

    private val _pending = MutableStateFlow<SettingsNotice?>(null)
    val pending: StateFlow<SettingsNotice?> = _pending.asStateFlow()

    fun scheduleSaved() {
        _pending.value = SettingsNotice.ScheduleSaved
    }

    fun notify(notice: SettingsNotice) {
        _pending.value = notice
    }

    fun consume() {
        _pending.value = null
    }
}
