package com.axondragonscale.respire.permission

/**
 * One grant reminders need: its name, why the app asks for it, how each state reads, and the button
 * that asks for it. [entries] is the order the app asks in.
 */
enum class ReminderPermission(
    val label: String,
    val reason: String,
    val offStatus: String,
    val onStatus: String,
) {
    Notifications(
        label = "Notifications",
        reason = "Reminders arrive as notifications. Without it, none appear.",
        offStatus = "Off",
        onStatus = "On",
    ),
    ExactAlarms(
        label = "Alarms and reminders",
        reason = "Fires on time; without it, a few minutes late.",
        offStatus = "Not granted",
        onStatus = "Granted",
    ),
    ;

    val askLabel: String get() = "Allow ${label.lowercase()}"
}
