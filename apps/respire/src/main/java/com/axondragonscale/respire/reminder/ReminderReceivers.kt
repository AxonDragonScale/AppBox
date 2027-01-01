package com.axondragonscale.respire.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.axondragonscale.commons.catchingSuspend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** AlarmManager fires through here: the next reminder, a live reminder's expiry, or a pause end. */
class ReminderAlarmReceiver : BroadcastReceiver(), KoinComponent {

    private val scheduler: ReminderScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            this@ReminderAlarmReceiver.catchingSuspend(onFinally = { pendingResult.finish() }) {
                scheduler.onAlarm(intent.action)
            }
        }
    }
}

/** Notification action buttons: Done, Snooze, Skip and hydration quick-add all land here. */
class ReminderActionReceiver : BroadcastReceiver(), KoinComponent {

    private val scheduler: ReminderScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val kind = intent.getStringExtra(ReminderActions.EXTRA_KIND)
        val slotStart = intent.getLongExtra(ReminderActions.EXTRA_SLOT_START, 0L)
        val amount = if (intent.hasExtra(ReminderActions.EXTRA_AMOUNT_ML)) {
            intent.getIntExtra(ReminderActions.EXTRA_AMOUNT_ML, 0)
        } else {
            null
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            this@ReminderActionReceiver.catchingSuspend(onFinally = { pendingResult.finish() }) {
                scheduler.onAction(action, kind, slotStart, amount)
            }
        }
    }
}

/** Boot, update, clock/timezone/date changes and exact-alarm grant changes re-arm from stored state. */
class ReminderSystemReceiver : BroadcastReceiver(), KoinComponent {

    private val scheduler: ReminderScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            this@ReminderSystemReceiver.catchingSuspend(onFinally = { pendingResult.finish() }) {
                scheduler.onSystemEvent(action)
            }
        }
    }
}
