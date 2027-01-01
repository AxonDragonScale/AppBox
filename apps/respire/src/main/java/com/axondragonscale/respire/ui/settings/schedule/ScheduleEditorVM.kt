package com.axondragonscale.respire.ui.settings.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.respire.reminder.ReminderScheduler
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.ui.settings.SettingsNoticeStore
import com.axondragonscale.respire.ui.week.DayBound
import com.axondragonscale.respire.ui.week.WeekEditorState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Schedule editor draft: loads the stored week, keeps edits local until Save, and writes the
 * timetable back to settings before asking the reminder scheduler to rebuild reminders.
 */
class ScheduleEditorVM(
    private val prefsRepository: RespirePrefsRepository,
    private val reminderScheduler: ReminderScheduler? = null,
    private val noticeStore: SettingsNoticeStore? = null,
) : ViewModel() {

    // region State

    private val _uiState = MutableStateFlow(ScheduleEditorUiState())
    val uiState = _uiState.asStateFlow()

    private val uiEffectChannel = Channel<ScheduleEditorUiEffect>()
    val uiEffect = uiEffectChannel.receiveAsFlow().flowOn(Dispatchers.Main.immediate)

    private var saving = false

    // endregion

    init {
        viewModelScope.launch {
            val settings = prefsRepository.currentSettings()
            _uiState.update { state ->
                state.copy(
                    loaded = true,
                    savedTimetable = settings.timetable,
                    windDownTime = settings.windDownTime,
                    week = state.week.copy(timetable = settings.timetable),
                )
            }
        }
    }

    // region Event Handling

    fun onEvent(event: ScheduleEditorUiEvent): Any = when (event) {
        is ScheduleEditorUiEvent.ToggleDay -> updateWeek { it.toggleDay(event.day) }
        is ScheduleEditorUiEvent.RemindersChange -> updateWeek { it.setReminders(event.day, event.enabled) }
        is ScheduleEditorUiEvent.OpenStart -> updateWeek { it.openPicker(event.day, DayBound.Start) }
        is ScheduleEditorUiEvent.OpenEnd -> updateWeek { it.openPicker(event.day, DayBound.End) }
        ScheduleEditorUiEvent.DismissPicker -> updateWeek { it.dismissPicker() }
        is ScheduleEditorUiEvent.SetPickedTime -> updateWeek { it.setPickedTime(event.time) }
        ScheduleEditorUiEvent.OpenCopy -> updateWeek { it.openCopy() }
        is ScheduleEditorUiEvent.ToggleCopyTarget -> updateWeek { it.toggleCopyTarget(event.day) }
        ScheduleEditorUiEvent.CopyAll -> updateWeek { it.copyToAll() }
        ScheduleEditorUiEvent.CopyCancel -> updateWeek { it.cancelCopy() }
        ScheduleEditorUiEvent.CopyConfirm -> updateWeek { it.confirmCopy() }
        ScheduleEditorUiEvent.RequestBack -> Unit // Handled in Compose with the dirty check.
        ScheduleEditorUiEvent.ShowDiscard -> _uiState.update { it.copy(showDiscard = true) }
        ScheduleEditorUiEvent.KeepEditing -> _uiState.update { it.copy(showDiscard = false) }
        ScheduleEditorUiEvent.Discard -> Unit // Handled in Compose (leave without saving).
        ScheduleEditorUiEvent.Save -> save()
    }

    private fun updateWeek(transform: (WeekEditorState) -> WeekEditorState) {
        _uiState.update { state -> state.copy(week = transform(state.week)) }
    }

    private fun save() {
        if (saving) return
        saving = true
        val draft = _uiState.value.week.timetable
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(timetable = draft) }
            reminderScheduler?.onScheduleSaved()
            noticeStore?.scheduleSaved()
            _uiState.update { it.copy(savedTimetable = draft, showDiscard = false) }
            uiEffectChannel.send(ScheduleEditorUiEffect.Saved)
            saving = false
        }
    }

    // endregion
}
