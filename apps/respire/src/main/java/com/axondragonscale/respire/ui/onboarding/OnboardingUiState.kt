package com.axondragonscale.respire.ui.onboarding

import com.axondragonscale.respire.model.DayHours
import com.axondragonscale.respire.permission.ReminderPermission

/** The three questions first run asks; the permissions step has two result states of its own. */
enum class OnboardingStep {
    Welcome,
    Hours,
    Permissions;

    fun next(): OnboardingStep? = entries.getOrNull(ordinal + 1)

    fun previous(): OnboardingStep? = entries.getOrNull(ordinal - 1)
}

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.Welcome,
    val day: DayHours = DayHours.Default,
    val granted: Set<ReminderPermission> = emptySet(),
    val notificationsAsked: Boolean = false,
) {

    /** The first grant still missing — the one the permissions step asks for next. */
    val missing: ReminderPermission? get() = ReminderPermission.entries.firstOrNull { it !in granted }

    val ready: Boolean get() = missing == null
}
