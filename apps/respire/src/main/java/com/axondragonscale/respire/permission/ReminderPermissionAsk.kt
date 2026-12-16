package com.axondragonscale.respire.permission

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.axondragonscale.commons.openExactAlarmSettings
import com.axondragonscale.commons.openNotificationSettings

/**
 * Asks for a [ReminderPermission] through the one surface that can grant it; [onResult] runs when a
 * request returns and on every resume, so the caller re-reads the grant.
 *
 * [notificationsAsked] is whether the app has asked for notifications before: Android's dialog stops
 * appearing after a second refusal, and nothing else can tell that from never having asked.
 */
@Composable
fun rememberReminderPermissionAsk(
    notificationsAsked: Boolean,
    onNotificationsAsked: () -> Unit,
    onResult: () -> Unit,
): (ReminderPermission) -> Unit {
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onResult() }

    val requestNotifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onResult() }

    return { permission ->
        when (permission) {
            ReminderPermission.Notifications -> {
                val dialogGone = notificationsAsked && context.findActivity()
                    ?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == false
                if (dialogGone) {
                    context.openNotificationSettings()
                } else {
                    onNotificationsAsked()
                    requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            ReminderPermission.ExactAlarms -> context.openExactAlarmSettings()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
