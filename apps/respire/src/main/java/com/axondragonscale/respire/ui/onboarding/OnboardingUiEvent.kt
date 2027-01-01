package com.axondragonscale.respire.ui.onboarding

import com.axondragonscale.respire.model.Weekday
import com.axondragonscale.respire.permission.ReminderPermission
import kotlinx.datetime.LocalTime

sealed interface OnboardingUiEvent {
    data object Continue : OnboardingUiEvent
    data object Back : OnboardingUiEvent
    data object Exit : OnboardingUiEvent
    data object Start : OnboardingUiEvent
    data class RefreshPermissions(val notificationsBlocked: Boolean) : OnboardingUiEvent
    data object NotificationsAsked : OnboardingUiEvent
    data class Allow(val permission: ReminderPermission) : OnboardingUiEvent
    data class ToggleDay(val day: Weekday) : OnboardingUiEvent
    data class RemindersChange(val day: Weekday, val enabled: Boolean) : OnboardingUiEvent
    data class OpenStart(val day: Weekday) : OnboardingUiEvent
    data class OpenEnd(val day: Weekday) : OnboardingUiEvent
    data object DismissPicker : OnboardingUiEvent
    data class SetPickedTime(val time: LocalTime) : OnboardingUiEvent
    data object OpenCopy : OnboardingUiEvent
    data class ToggleCopyTarget(val day: Weekday) : OnboardingUiEvent
    data object CopyAll : OnboardingUiEvent
    data object CopyCancel : OnboardingUiEvent
    data object CopyConfirm : OnboardingUiEvent
}
