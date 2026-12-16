package com.axondragonscale.respire.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.ReminderPermissions
import com.axondragonscale.respire.repository.RespirePrefsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Three steps, one question each. Grants are read from the system, never remembered here; what
 * outlives the flow is the onboarding flag, the notifications-asked flag and (once continued) the day.
 */
class OnboardingVM(
    private val prefsRepository: RespirePrefsRepository,
    private val permissions: ReminderPermissions,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refreshPermissions()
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
        is OnboardingUiEvent.DayChanged -> _uiState.update { it.copy(day = event.day) }
        OnboardingUiEvent.RefreshPermissions -> refreshPermissions()
        OnboardingUiEvent.NotificationsAsked -> markNotificationsAsked()
        is OnboardingUiEvent.Allow -> Unit // The system surface is opened in Compose.
    }

    private fun onContinue() {
        val step = _uiState.value.step
        if (step == OnboardingStep.Hours) saveDay() else moveTo(step.next())
    }

    private fun moveTo(step: OnboardingStep?) {
        if (step != null) _uiState.update { it.copy(step = step) }
    }

    /** The day is saved before the step moves on, so a step left behind is a day already kept. */
    private fun saveDay() {
        val state = _uiState.value
        viewModelScope.launch {
            prefsRepository.updateSettings { it.copy(schedule = state.day.toSchedule()) }
            moveTo(state.step.next())
        }
    }

    private fun finish() = viewModelScope.launch {
        prefsRepository.setOnboardingDone()
    }

    private fun markNotificationsAsked() = viewModelScope.launch {
        prefsRepository.setNotificationsAsked()
    }

    private fun refreshPermissions() = _uiState.update { state ->
        state.copy(granted = ReminderPermission.entries.filter { permissions.isGranted(it) }.toSet())
    }
}
