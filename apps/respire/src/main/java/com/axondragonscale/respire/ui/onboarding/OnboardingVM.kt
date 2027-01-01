package com.axondragonscale.respire.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.respire.permission.ReminderPermissions
import com.axondragonscale.respire.reminder.ReminderScheduler
import com.axondragonscale.respire.repository.RespirePrefsRepository
import com.axondragonscale.respire.ui.week.DayBound
import com.axondragonscale.respire.ui.week.WeekEditorState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Three steps, one question each. Grants are read from the system, never remembered here; what
 * outlives the flow is the onboarding flag, the notifications-asked flag and the week kept when
 * Hours continues.
 */
class OnboardingVM(
    private val prefsRepository: RespirePrefsRepository,
    private val permissions: ReminderPermissions,
    private val reminderScheduler: ReminderScheduler? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refreshPermissions(notificationsBlocked = false)
        viewModelScope.launch {
            prefsRepository.notificationsAsked.collect { asked ->
                _uiState.update { it.copy(notificationsAsked = asked) }
            }
        }
    }

    fun onEvent(event: OnboardingUiEvent): Any = when (event) {
        OnboardingUiEvent.Continue -> onContinue()
        OnboardingUiEvent.Back -> moveTo(_uiState.value.step.previous())
        OnboardingUiEvent.Exit, OnboardingUiEvent.Start -> finish()
        is OnboardingUiEvent.RefreshPermissions -> refreshPermissions(event.notificationsBlocked)
        OnboardingUiEvent.NotificationsAsked -> markNotificationsAsked()
        is OnboardingUiEvent.Allow -> Unit // The system surface is opened in Compose.
        is OnboardingUiEvent.ToggleDay -> updateWeek { it.toggleDay(event.day) }
        is OnboardingUiEvent.RemindersChange -> updateWeek { it.setReminders(event.day, event.enabled) }
        is OnboardingUiEvent.OpenStart -> updateWeek { it.openPicker(event.day, DayBound.Start) }
        is OnboardingUiEvent.OpenEnd -> updateWeek { it.openPicker(event.day, DayBound.End) }
        OnboardingUiEvent.DismissPicker -> updateWeek { it.dismissPicker() }
        is OnboardingUiEvent.SetPickedTime -> updateWeek { it.setPickedTime(event.time) }
        OnboardingUiEvent.OpenCopy -> updateWeek { it.openCopy() }
        is OnboardingUiEvent.ToggleCopyTarget -> updateWeek { it.toggleCopyTarget(event.day) }
        OnboardingUiEvent.CopyAll -> updateWeek { it.copyToAll() }
        OnboardingUiEvent.CopyCancel -> updateWeek { it.cancelCopy() }
        OnboardingUiEvent.CopyConfirm -> updateWeek { it.confirmCopy() }
    }

    private fun onContinue() {
        when (_uiState.value.step) {
            OnboardingStep.Welcome -> moveTo(OnboardingStep.Hours)
            OnboardingStep.Hours -> saveHoursAndContinue()
            OnboardingStep.Permissions -> Unit
        }
    }

    private fun moveTo(step: OnboardingStep?) {
        if (step != null) _uiState.update { it.copy(step = step) }
    }

    private fun updateWeek(transform: (WeekEditorState) -> WeekEditorState) {
        _uiState.update { state -> state.copy(week = transform(state.week)) }
    }

    /** Hours is saved before the step moves on, so a skipped or left-behind step keeps its defaults. */
    private fun saveHoursAndContinue() {
        val timetable = _uiState.value.week.timetable
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(timetable = timetable) }
            reminderScheduler?.onScheduleSaved()
            _uiState.update { it.copy(step = OnboardingStep.Permissions) }
        }
    }

    /** Skip and Not now end onboarding at once; Skip on Hours leaves the default week untouched. */
    private fun finish() = viewModelScope.launch {
        prefsRepository.setOnboardingDone()
        reminderScheduler?.onScheduleSaved()
    }

    private fun markNotificationsAsked() = viewModelScope.launch {
        prefsRepository.setNotificationsAsked()
    }

    private fun refreshPermissions(notificationsBlocked: Boolean) {
        val state = permissions.state(notificationsBlocked = notificationsBlocked)
        val clean = if (state.notificationsGranted) state.copy(notificationsBlocked = false) else state
        _uiState.update { it.copy(permissions = clean) }
    }
}
