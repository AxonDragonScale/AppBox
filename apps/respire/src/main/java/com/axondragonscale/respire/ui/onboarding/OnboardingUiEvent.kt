package com.axondragonscale.respire.ui.onboarding

import com.axondragonscale.respire.model.DayHours
import com.axondragonscale.respire.permission.ReminderPermission

sealed interface OnboardingUiEvent {
    data object Continue : OnboardingUiEvent
    data object Back : OnboardingUiEvent
    data object Exit : OnboardingUiEvent
    data class DayChanged(val day: DayHours) : OnboardingUiEvent
    data object RefreshPermissions : OnboardingUiEvent
    data object NotificationsAsked : OnboardingUiEvent
    data class Allow(val permission: ReminderPermission) : OnboardingUiEvent
    data object Start : OnboardingUiEvent
}
