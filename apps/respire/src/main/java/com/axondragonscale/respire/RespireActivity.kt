package com.axondragonscale.respire

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.axondragonscale.commons.enumOrNull
import com.axondragonscale.respire.model.DeskRoutine
import com.axondragonscale.respire.reminder.ReminderOpen
import com.axondragonscale.respire.ui.ReminderTarget
import com.axondragonscale.respire.ui.RespireApp
import com.axondragonscale.respire.ui.theme.RespireTheme

class RespireActivity : ComponentActivity() {

    private val pendingReminder = mutableStateOf<ReminderTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        pendingReminder.value = savedInstanceState?.pendingReminder()
        if (savedInstanceState == null) consumeReminderIntent(intent)

        setContent {
            RespireTheme {
                RespireApp(
                    pendingReminder = pendingReminder.value,
                    onReminderHandled = { pendingReminder.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeReminderIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        when (val target = pendingReminder.value) {
            null -> Unit
            ReminderTarget.Now -> outState.putString(KEY_PENDING_ROUTE, ReminderOpen.ROUTE_NOW)
            ReminderTarget.EyeBreak -> outState.putString(KEY_PENDING_ROUTE, ReminderOpen.ROUTE_EYE_BREAK)
            ReminderTarget.Breathing -> outState.putString(KEY_PENDING_ROUTE, ReminderOpen.ROUTE_BREATHING)
            ReminderTarget.WindDown -> outState.putString(KEY_PENDING_ROUTE, ReminderOpen.ROUTE_WIND_DOWN)
            is ReminderTarget.BodyReset -> {
                outState.putString(KEY_PENDING_ROUTE, ReminderOpen.ROUTE_BODY_RESET)
                target.routine?.let { outState.putString(KEY_PENDING_ROUTINE, it.name) }
            }
        }
    }

    private fun consumeReminderIntent(intent: Intent?) {
        val target = intent?.toReminderTarget() ?: return
        intent.removeExtra(ReminderOpen.EXTRA_ROUTE)
        intent.removeExtra(ReminderOpen.EXTRA_ROUTINE)
        pendingReminder.value = target
    }
}

private fun Intent.toReminderTarget(): ReminderTarget? = when (getStringExtra(ReminderOpen.EXTRA_ROUTE)) {
    ReminderOpen.ROUTE_NOW -> ReminderTarget.Now
    ReminderOpen.ROUTE_EYE_BREAK -> ReminderTarget.EyeBreak
    ReminderOpen.ROUTE_BREATHING -> ReminderTarget.Breathing
    ReminderOpen.ROUTE_BODY_RESET -> ReminderTarget.BodyReset(
        enumOrNull<DeskRoutine>(getStringExtra(ReminderOpen.EXTRA_ROUTINE)),
    )
    ReminderOpen.ROUTE_WIND_DOWN -> ReminderTarget.WindDown
    else -> null
}

private fun Bundle.pendingReminder(): ReminderTarget? = when (getString(KEY_PENDING_ROUTE)) {
    ReminderOpen.ROUTE_NOW -> ReminderTarget.Now
    ReminderOpen.ROUTE_EYE_BREAK -> ReminderTarget.EyeBreak
    ReminderOpen.ROUTE_BREATHING -> ReminderTarget.Breathing
    ReminderOpen.ROUTE_BODY_RESET -> ReminderTarget.BodyReset(
        enumOrNull<DeskRoutine>(getString(KEY_PENDING_ROUTINE)),
    )
    ReminderOpen.ROUTE_WIND_DOWN -> ReminderTarget.WindDown
    else -> null
}

private const val KEY_PENDING_ROUTE = "respire_pending_reminder_route"
private const val KEY_PENDING_ROUTINE = "respire_pending_reminder_routine"
