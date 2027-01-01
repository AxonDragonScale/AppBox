package com.axondragonscale.respire.permission

import android.content.Context
import com.axondragonscale.commons.canPostNotifications
import com.axondragonscale.commons.canScheduleExactAlarms
import com.axondragonscale.commons.isDoNotDisturbOn

/**
 * The two grants reminders need plus Do Not Disturb, read fresh from the system every time:
 * notifications are a runtime permission, Alarms & reminders is a special access, and DND is a
 * system state the app never tries to override.
 */
class ReminderPermissions(context: Context) {

    private val appContext = context.applicationContext

    fun isGranted(permission: ReminderPermission): Boolean = when (permission) {
        ReminderPermission.Notifications -> appContext.canPostNotifications
        ReminderPermission.ExactAlarms -> appContext.canScheduleExactAlarms
    }

    val isDoNotDisturbOn: Boolean get() = appContext.isDoNotDisturbOn

    fun grantedPermissions(): Set<ReminderPermission> =
        ReminderPermission.entries.filterTo(linkedSetOf()) { isGranted(it) }

    fun state(notificationsBlocked: Boolean = false): ReminderPermissionState = ReminderPermissionState(
        notificationsGranted = isGranted(ReminderPermission.Notifications),
        alarmsGranted = isGranted(ReminderPermission.ExactAlarms),
        notificationsBlocked = notificationsBlocked,
    )
}
