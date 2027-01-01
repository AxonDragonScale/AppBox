package com.axondragonscale.limitless.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.content.getSystemService
import androidx.glance.appwidget.updateAll
import com.axondragonscale.commons.logE
import com.axondragonscale.commons.startOfDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * Single refresh entry point for both Limitless widgets.
 */
class WidgetUpdater(
    private val context: Context,
) {

    companion object {
        const val ACTION_DAY_ROLLOVER = "com.axondragonscale.limitless.action.WIDGET_DAY_ROLLOVER"
        private const val DAY_ROLLOVER_REQUEST_CODE = 4201
        private const val REFRESH_DEBOUNCE_MS = 150L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshRequests = Channel<CompletableDeferred<Unit>>(Channel.UNLIMITED)

    init {
        scope.launch {
            for (first in refreshRequests) {
                delay(REFRESH_DEBOUNCE_MS)
                val waiters = mutableListOf(first)
                while (true) {
                    val next = refreshRequests.tryReceive().getOrNull() ?: break
                    waiters += next
                }
                try {
                    refreshNow()
                    waiters.forEach { it.complete(Unit) }
                } catch (e: CancellationException) {
                    waiters.forEach { it.cancel(e) }
                    throw e
                } catch (e: Exception) {
                    logE { "Widget refresh failed: ${e.message}" }
                    waiters.forEach { it.complete(Unit) }
                }
            }
        }
    }

    /** Requests a coalesced refresh; bursts within the debounce window share one run. */
    suspend fun updateAll() {
        refreshRequests.trySend(CompletableDeferred())
    }

    /** Requests a refresh and suspends until the coalesced run covering it completes. */
    suspend fun updateAllAndAwait() {
        val done = CompletableDeferred<Unit>()
        refreshRequests.trySend(done)
        done.await()
    }

    private suspend fun refreshNow() {
        scheduleNextMidnight()
        TodayProgressWidget().updateAll(context)
        SingleHabitWidget().updateAll(context)
    }

    fun scheduleNextMidnight() {
        val alarmManager = context.getSystemService<AlarmManager>() ?: return
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val hasWidgets = appWidgetManager.getAppWidgetIds(
            ComponentName(context, TodayProgressWidgetReceiver::class.java)
        ).isNotEmpty() || appWidgetManager.getAppWidgetIds(
            ComponentName(context, SingleHabitWidgetReceiver::class.java)
        ).isNotEmpty()
        val intent = Intent(context, WidgetUpdateReceiver::class.java).setAction(ACTION_DAY_ROLLOVER)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAY_ROLLOVER_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!hasWidgets) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val timeZone = TimeZone.currentSystemDefault()
        val nextDay = Clock.System.now().toLocalDateTime(timeZone).date.plus(1, DateTimeUnit.DAY)
        val triggerAtMillis = nextDay.startOfDay(timeZone).toEpochMilliseconds()

        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } catch (e: Exception) {
            logE { "Could not schedule widget day rollover: ${e.message}" }
        }
    }
}
