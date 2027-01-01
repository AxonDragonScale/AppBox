package com.axondragonscale.respire.reminder

import com.axondragonscale.respire.model.PracticeKind

/** Broadcast actions, extras and deep-link values shared by reminder notifications and receivers. */
object ReminderActions {

    const val ACTION_REMINDER = "com.axondragonscale.respire.action.REMINDER_ARMED"
    const val ACTION_EXPIRY = "com.axondragonscale.respire.action.REMINDER_EXPIRY"
    const val ACTION_PAUSE_END = "com.axondragonscale.respire.action.PAUSE_END"

    const val ACTION_DONE = "com.axondragonscale.respire.action.REMINDER_DONE"
    const val ACTION_SNOOZE = "com.axondragonscale.respire.action.REMINDER_SNOOZE"
    const val ACTION_SKIP = "com.axondragonscale.respire.action.REMINDER_SKIP"
    const val ACTION_QUICK_ADD = "com.axondragonscale.respire.action.REMINDER_QUICK_ADD"

    const val EXTRA_KIND = "com.axondragonscale.respire.extra.REMINDER_KIND"
    const val EXTRA_SLOT_START = "com.axondragonscale.respire.extra.REMINDER_SLOT_START"
    const val EXTRA_AMOUNT_ML = "com.axondragonscale.respire.extra.REMINDER_AMOUNT_ML"
}

/**
 * Extras on the launch intent of [com.axondragonscale.respire.RespireActivity] when a reminder is
 * tapped. Wire them in RespireApp/RespireActivity after onboarding: route values map to Route.EyeBreak,
 * Route.Breathing, Route.BodyReset(routine), Route.WindDown and Route.Now.
 */
object ReminderOpen {

    const val EXTRA_ROUTE = "com.axondragonscale.respire.extra.OPEN_ROUTE"
    const val EXTRA_ROUTINE = "com.axondragonscale.respire.extra.OPEN_ROUTINE"

    const val ROUTE_EYE_BREAK = "eye_break"
    const val ROUTE_BREATHING = "breathing"
    const val ROUTE_BODY_RESET = "body_reset"
    const val ROUTE_WIND_DOWN = "wind_down"
    const val ROUTE_NOW = "now"
}

/** Fixed snooze lengths per practice, in minutes. */
fun snoozeMinutes(kind: PracticeKind): Int = when (kind) {
    PracticeKind.EYE_BREAK -> 5
    PracticeKind.HYDRATION -> 15
    PracticeKind.DESK_BODY -> 10
    PracticeKind.BREATHING -> 10
    PracticeKind.WIND_DOWN -> 10
}

/** The third consecutive snooze records the reminder as missed and moves on. */
internal const val MAX_SNOOZES = 3

internal const val TAG_REMINDER = "RespireReminder"
