package com.axondragonscale.respire.permission

/**
 * One grant reminders need: its name, state tags, state-aware reasons and ask label. [entries] is
 * the order the app asks in.
 */
enum class ReminderPermission(
    val label: String,
    val offStatus: String,
    val onStatus: String,
    val offReason: String,
    val onReason: String,
) {
    Notifications(
        label = "Notifications",
        offStatus = "Off",
        onStatus = "On",
        offReason = "Lets reminders appear on screen. Without it, reminders are scheduled but none appear.",
        onReason = "Reminders can appear on screen.",
    ),
    ExactAlarms(
        label = "Alarms and reminders",
        offStatus = "Not granted",
        onStatus = "Granted",
        offReason = "Delivers reminders on time. Without it, reminders may arrive a few minutes late.",
        onReason = "Reminders arrive on time.",
    ),
    ;

    /** Default off reason kept for callers that do not yet pass grant state. */
    val reason: String get() = offReason

    val askLabel: String
        get() = when (this) {
            Notifications -> "Allow notifications"
            ExactAlarms -> "Allow alarms and reminders"
        }

    val openSettingsLabel: String?
        get() = when (this) {
            Notifications -> "Open notification settings"
            ExactAlarms -> null
        }

    val blockedHint: String?
        get() = when (this) {
            Notifications -> "Android won't show the request again. Allow notifications in the app's settings."
            ExactAlarms -> null
        }

    val specialAccessNote: String?
        get() = when (this) {
            Notifications -> null
            ExactAlarms -> "Android grants alarms and reminders as special access, in its own settings screen."
        }

    fun status(granted: Boolean): String = if (granted) onStatus else offStatus

    fun reason(granted: Boolean): String = if (granted) onReason else offReason

    fun stateReason(granted: Boolean): String = reason(granted)
}

/** The real OS grant state plus the one bit the system cannot report: notifications blocked. */
data class ReminderPermissionState(
    val notificationsGranted: Boolean = false,
    val alarmsGranted: Boolean = false,
    val notificationsBlocked: Boolean = false,
) {
    fun isGranted(permission: ReminderPermission): Boolean = when (permission) {
        ReminderPermission.Notifications -> notificationsGranted
        ReminderPermission.ExactAlarms -> alarmsGranted
    }

    val ready: Boolean get() = notificationsGranted && alarmsGranted

    /** The first grant still missing — the one to ask for next. */
    val missing: ReminderPermission?
        get() = when {
            !notificationsGranted -> ReminderPermission.Notifications
            !alarmsGranted -> ReminderPermission.ExactAlarms
            else -> null
        }

    /** Label of the single primary ask, or null when both are granted. */
    val primaryAskLabel: String?
        get() = when (missing) {
            ReminderPermission.Notifications -> if (notificationsBlocked) "Open notification settings" else "Allow notifications"
            ReminderPermission.ExactAlarms -> "Allow alarms and reminders"
            null -> null
        }

    /** Footer under the two cards, per the state. */
    val footerNote: String
        get() = when {
            ready -> "Reminders and alarms are on. You can change either later in Settings."
            !notificationsGranted && alarmsGranted ->
                "Every practice still works by hand. Allow notifications here or in the app's settings."
            else -> "Without both, every practice still works by hand. Allow either later from Now or Settings."
        }

    /** The hint shown in the Notifications card when Android will not show the request again. */
    val notificationsHint: String?
        get() = if (!notificationsGranted && notificationsBlocked) ReminderPermission.Notifications.blockedHint else null
}
