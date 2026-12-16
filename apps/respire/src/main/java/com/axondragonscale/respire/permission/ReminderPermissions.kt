package com.axondragonscale.respire.permission

import android.content.Context
import com.axondragonscale.commons.canPostNotifications
import com.axondragonscale.commons.canScheduleExactAlarms

/**
 * The two grants reminders need, read fresh from the system every time: notifications are a runtime
 * permission, while Alarms & reminders is a special access only the system settings screen gives.
 */
class ReminderPermissions(context: Context) {

    private val appContext = context.applicationContext

    fun isGranted(permission: ReminderPermission): Boolean = when (permission) {
        ReminderPermission.Notifications -> appContext.canPostNotifications
        ReminderPermission.ExactAlarms -> appContext.canScheduleExactAlarms
    }
}
