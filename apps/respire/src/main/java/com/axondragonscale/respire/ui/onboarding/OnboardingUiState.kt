package com.axondragonscale.respire.ui.onboarding

import com.axondragonscale.respire.permission.ReminderPermission
import com.axondragonscale.respire.permission.ReminderPermissionState
import com.axondragonscale.respire.ui.week.WeekEditorState

/** The three questions first run asks; the permissions step has its own result states. */
enum class OnboardingStep {
    Welcome,
    Hours,
    Permissions;

    fun next(): OnboardingStep? = entries.getOrNull(ordinal + 1)

    fun previous(): OnboardingStep? = entries.getOrNull(ordinal - 1)
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val week: WeekEditorState = WeekEditorState(),
    val permissions: ReminderPermissionState = ReminderPermissionState(),
    val notificationsAsked: Boolean = false,
) {
    val missing: ReminderPermission? get() = permissions.missing
    val ready: Boolean get() = permissions.ready
}
