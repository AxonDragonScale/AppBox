package com.axondragonscale.respire.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.axondragonscale.commons.canPostNotifications
import com.axondragonscale.commons.catching
import com.axondragonscale.respire.R
import com.axondragonscale.respire.RespireActivity
import com.axondragonscale.respire.model.PracticeKind
import com.axondragonscale.respire.model.RespireSettings

internal class ReminderNotifications(context: Context) {

    private val appContext = context.applicationContext

    fun show(live: LiveReminder, settings: RespireSettings, nowMs: Long): Boolean {
        if (!appContext.canPostNotifications) return false
        val sound = settings.reminderSound
        val vibration = settings.reminderVibration
        val channelId = ensureChannel(sound, vibration)
        val body = bodyFor(live, settings)
        val secondLine = settings.eyeBreakSecondLine.takeIf { live.kind == PracticeKind.EYE_BREAK }?.let { EYE_SECOND_LINE }
        val views = contentViews(live, settings, body, secondLine)
        val builder = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_respire_notification)
            .setContentTitle(body)
            .setContentText(secondLine.orEmpty())
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(views)
            .setContentIntent(contentIntent(live))
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setWhen(nowMs)
            .setShowWhen(true)
        val timeout = live.slotEndMs - nowMs
        if (timeout > 0) builder.setTimeoutAfter(timeout)
        val posted = appContext.catching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, builder.build())
        }
        return posted.isSuccess()
    }

    fun cancel() {
        appContext.catching { NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID) }
    }

    private fun bodyFor(live: LiveReminder, settings: RespireSettings): String = when (live.kind) {
        PracticeKind.EYE_BREAK -> EYE_LINE
        PracticeKind.HYDRATION -> HYDRATION_LINE
        PracticeKind.BREATHING -> {
            val minutes = settings.breathingMinutes
            "Breathe for $minutes ${if (minutes == 1) "minute" else "minutes"}."
        }
        PracticeKind.DESK_BODY -> {
            val routine = live.routine
            if (routine != null) {
                "${routine.label}, ${routine.seconds} seconds."
            } else {
                val fallback = settings.enabledRoutines.firstOrNull() ?: com.axondragonscale.respire.model.DeskRoutine.entries.first()
                "${fallback.label}, ${fallback.seconds} seconds."
            }
        }
        PracticeKind.WIND_DOWN -> WIND_DOWN_LINE
    }

    private fun contentViews(
        live: LiveReminder,
        settings: RespireSettings,
        body: String,
        secondLine: String?,
    ): RemoteViews {
        val views = RemoteViews(appContext.packageName, R.layout.respire_notification_reminder)
        views.setTextViewText(R.id.respire_notification_body, body)
        val second = R.id.respire_notification_second_line
        if (secondLine != null) {
            views.setViewVisibility(second, View.VISIBLE)
            views.setTextViewText(second, secondLine)
        } else {
            views.setViewVisibility(second, View.GONE)
        }
        val actions = actionLabels(live, settings)
        bindAction(views, R.id.respire_notification_action_primary, actions.primaryLabel, actions.primary)
        bindAction(views, R.id.respire_notification_action_secondary, actions.secondaryLabel, actions.secondary)
        val extra = R.id.respire_notification_action_extra
        val extraAction = actions.extra
        if (extraAction != null) {
            views.setViewVisibility(extra, View.VISIBLE)
            bindAction(views, extra, actions.extraLabel.orEmpty(), extraAction)
        } else {
            views.setViewVisibility(extra, View.GONE)
        }
        bindAction(views, R.id.respire_notification_action_skip, SKIP_LABEL, actions.skip)
        return views
    }

    private fun bindAction(views: RemoteViews, viewId: Int, label: String, action: ActionSpec) {
        views.setTextViewText(viewId, label)
        views.setOnClickPendingIntent(viewId, actionIntent(action))
    }

    private fun actionLabels(live: LiveReminder, settings: RespireSettings): ActionRow =
        if (live.kind == PracticeKind.HYDRATION) {
            val quickAdds = settings.quickAddMl.take(2).let { if (it.size == 2) it else listOf(250, 500) }
            ActionRow(
                primary = ActionSpec(ReminderActions.ACTION_QUICK_ADD, live, quickAdds[0]),
                primaryLabel = "${quickAdds[0]} ml",
                secondary = ActionSpec(ReminderActions.ACTION_QUICK_ADD, live, quickAdds[1]),
                secondaryLabel = "${quickAdds[1]} ml",
                extra = ActionSpec(ReminderActions.ACTION_SNOOZE, live),
                extraLabel = SNOOZE_LABEL,
                skip = ActionSpec(ReminderActions.ACTION_SKIP, live),
            )
        } else {
            ActionRow(
                primary = ActionSpec(ReminderActions.ACTION_DONE, live),
                primaryLabel = DONE_LABEL,
                secondary = ActionSpec(ReminderActions.ACTION_SNOOZE, live),
                secondaryLabel = SNOOZE_LABEL,
                extra = null,
                extraLabel = null,
                skip = ActionSpec(ReminderActions.ACTION_SKIP, live),
            )
        }

    private fun actionIntent(action: ActionSpec): PendingIntent {
        val live = action.live
        val intent = Intent(appContext, ReminderActionReceiver::class.java).apply {
            this.action = action.action
            putExtra(ReminderActions.EXTRA_KIND, live.kind.name)
            putExtra(ReminderActions.EXTRA_SLOT_START, live.slotStartMs)
            action.amountMl?.let { putExtra(ReminderActions.EXTRA_AMOUNT_ML, it) }
            data = Uri.Builder()
                .scheme("respire")
                .authority("reminder-action")
                .appendPath(live.kind.name)
                .appendPath(live.slotStartMs.toString())
                .appendPath(live.snoozeCount.toString())
                .appendPath(action.action.substringAfterLast('.'))
                .appendPath(action.amountMl?.toString().orEmpty())
                .build()
        }
        return PendingIntent.getBroadcast(
            appContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun contentIntent(live: LiveReminder): PendingIntent {
        val intent = Intent(appContext, RespireActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(ReminderOpen.EXTRA_ROUTE, routeFor(live.kind))
            if (live.kind == PracticeKind.DESK_BODY) {
                live.routine?.let { putExtra(ReminderOpen.EXTRA_ROUTINE, it.name) }
            }
            data = Uri.Builder()
                .scheme("respire")
                .authority("reminder-open")
                .appendPath(live.kind.name)
                .appendPath(live.slotStartMs.toString())
                .build()
        }
        return PendingIntent.getActivity(
            appContext,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun routeFor(kind: PracticeKind): String = when (kind) {
        PracticeKind.EYE_BREAK -> ReminderOpen.ROUTE_EYE_BREAK
        PracticeKind.HYDRATION -> ReminderOpen.ROUTE_NOW
        PracticeKind.BREATHING -> ReminderOpen.ROUTE_BREATHING
        PracticeKind.DESK_BODY -> ReminderOpen.ROUTE_BODY_RESET
        PracticeKind.WIND_DOWN -> ReminderOpen.ROUTE_WIND_DOWN
    }

    /**
     * Four fixed channels cover the sound/vibration combinations: Android ignores changing a
     * channel's sound or vibration after creation, so each preference state has its own channel.
     */
    private fun ensureChannel(sound: Boolean, vibration: Boolean): String {
        val id = when {
            sound && vibration -> "respire_reminders_sound_vibration"
            sound -> "respire_reminders_sound"
            vibration -> "respire_reminders_vibration"
            else -> "respire_reminders_silent"
        }
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(id) != null) return id
        val name = when {
            sound && vibration -> "Reminders · sound and vibration"
            sound -> "Reminders · sound"
            vibration -> "Reminders · vibration"
            else -> "Reminders · silent"
        }
        val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Respire practice reminders"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
            enableVibration(vibration)
            if (vibration) vibrationPattern = longArrayOf(0, 220, 160, 220)
            if (sound) {
                setSound(
                    Settings.System.DEFAULT_NOTIFICATION_URI,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
            } else {
                setSound(null, null)
            }
        }
        appContext.catching { manager.createNotificationChannel(channel) }
        return id
    }

    private data class ActionSpec(
        val action: String,
        val live: LiveReminder,
        val amountMl: Int? = null,
    )

    private data class ActionRow(
        val primary: ActionSpec,
        val primaryLabel: String,
        val secondary: ActionSpec,
        val secondaryLabel: String,
        val extra: ActionSpec?,
        val extraLabel: String?,
        val skip: ActionSpec,
    )

    companion object {
        const val NOTIFICATION_ID = 4201
        private const val EYE_LINE = "Look at something 20 feet away for 20 seconds."
        private const val EYE_SECOND_LINE = "Then sit back to arm's length from the screen."
        private const val HYDRATION_LINE = "Time for a glass of water."
        private const val WIND_DOWN_LINE = "Breathe, ease your neck and shoulders, then dim the lights."
        private const val DONE_LABEL = "Done"
        private const val SNOOZE_LABEL = "Snooze"
        private const val SKIP_LABEL = "Skip"
    }
}
