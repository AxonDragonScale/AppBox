package com.axondragonscale.limitless.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.axondragonscale.commons.logE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Reschedules the midnight refresh and redraws widgets after clock/date/timezone,
 * boot and package-replacement changes.
 */
class WidgetUpdateReceiver : BroadcastReceiver(), KoinComponent {

    companion object {
        private val ACTIONS = setOf(
            WidgetUpdater.ACTION_DAY_ROLLOVER,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
        )
    }

    private val widgetUpdater: WidgetUpdater by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                widgetUpdater.updateAllAndAwait()
            } catch (e: Exception) {
                logE { "Widget refresh failed for ${intent.action}: ${e.message}" }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
