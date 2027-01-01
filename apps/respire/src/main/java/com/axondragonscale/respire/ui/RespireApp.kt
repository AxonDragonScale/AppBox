package com.axondragonscale.respire.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.axondragonscale.respire.devtools.RespireDevTools
import com.axondragonscale.respire.reminder.ReminderScheduler
import com.axondragonscale.respire.ui.component.RespireTabBar
import com.axondragonscale.respire.ui.component.Tab
import com.axondragonscale.respire.ui.history.HistoryDayScreen
import com.axondragonscale.respire.ui.history.HistoryScreen
import com.axondragonscale.respire.ui.onboarding.OnboardingScreen
import com.axondragonscale.respire.ui.session.BodyResetScreen
import com.axondragonscale.respire.ui.session.BreathingScreen
import com.axondragonscale.respire.ui.session.EyeBreakScreen
import com.axondragonscale.respire.ui.session.WindDownScreen
import com.axondragonscale.respire.ui.settings.SettingsScreen
import com.axondragonscale.respire.ui.settings.schedule.ScheduleEditorScreen
import com.axondragonscale.respire.ui.theme.respire
import com.axondragonscale.respire.ui.today.TodayScreen
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * Onboarding runs once, on first launch; every launch after it opens the shell.
 */
@Composable
fun RespireApp(
    modifier: Modifier = Modifier,
    pendingReminder: ReminderTarget? = null,
    onReminderHandled: () -> Unit = {},
) {
    val viewModel: RespireAppVM = koinViewModel()
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()

    when (onboardingDone) {
        null -> Box(modifier.fillMaxSize().background(MaterialTheme.respire.ground))
        false -> OnboardingScreen(modifier = modifier)
        true -> RespireShell(
            modifier = modifier,
            pendingReminder = pendingReminder,
            onReminderHandled = onReminderHandled,
        )
    }
}

/** The tab shell; sessions and sub-pages run full-screen outside the nav. */
@Composable
private fun RespireShell(
    modifier: Modifier = Modifier,
    pendingReminder: ReminderTarget?,
    onReminderHandled: () -> Unit,
) {
    val reminderScheduler: ReminderScheduler = koinInject()
    val startTab = Tab.Now
    val backStack = rememberNavBackStack(startTab.route())

    LaunchedEffect(pendingReminder) {
        val target = pendingReminder ?: return@LaunchedEffect
        when (target) {
            ReminderTarget.Now -> if (backStack.lastOrNull() != Route.Now) {
                backStack.clear()
                backStack.add(Route.Now)
            }
            ReminderTarget.EyeBreak -> {
                if (backStack.lastOrNull() != Route.EyeBreak) backStack.add(Route.EyeBreak)
                reminderScheduler.cancelLiveReminder()
            }
            ReminderTarget.Breathing -> {
                if (backStack.lastOrNull() != Route.Breathing) backStack.add(Route.Breathing)
                reminderScheduler.cancelLiveReminder()
            }
            is ReminderTarget.BodyReset -> {
                val route = Route.BodyReset(target.routine)
                if (backStack.lastOrNull() != route) backStack.add(route)
                reminderScheduler.cancelLiveReminder()
            }
            ReminderTarget.WindDown -> {
                if (backStack.lastOrNull() != Route.WindDown) backStack.add(Route.WindDown)
                reminderScheduler.cancelLiveReminder()
            }
        }
        onReminderHandled()
    }

    val last = backStack.lastOrNull()
    val selected = Tab.entries.firstOrNull { it.route() == last } ?: startTab
    val showNav = last is Route.Now || last is Route.History || last is Route.Settings

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.respire.ground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showNav) {
                RespireTabBar(
                    selected = selected,
                    onSelect = { tab ->
                        val route = tab.route()
                        if (backStack.lastOrNull() != route) {
                            backStack.clear()
                            backStack.add(route)
                        }
                    },
                )
            }
        },
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.padding(padding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<Route.Now> {
                    TodayScreen(
                        onStartEyeBreak = { backStack.add(Route.EyeBreak) },
                        onStartBreathing = { backStack.add(Route.Breathing) },
                        onStartBodyReset = { backStack.add(Route.BodyReset(it)) },
                        onStartWindDown = { backStack.add(Route.WindDown) },
                    )
                }
                entry<Route.History> {
                    HistoryScreen(
                        onOpenDay = { backStack.add(Route.HistoryDay(it)) },
                        onGoToNow = {
                            backStack.clear()
                            backStack.add(Route.Now)
                        },
                    )
                }
                entry<Route.HistoryDay> { key ->
                    HistoryDayScreen(
                        date = key.date,
                        onBack = { backStack.removeLastOrNull() },
                    )
                }
                entry<Route.Settings> {
                    SettingsScreen(
                        onOpenSchedule = { backStack.add(Route.ScheduleEditor) },
                        onOpenDevTools = { backStack.add(Route.DevTools) },
                    )
                }
                entry<Route.ScheduleEditor> {
                    ScheduleEditorScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onSaved = { backStack.removeLastOrNull() },
                    )
                }
                entry<Route.DevTools> {
                    RespireDevTools()
                }
                entry<Route.EyeBreak> {
                    EyeBreakScreen(onExit = { backStack.removeLastOrNull() })
                }
                entry<Route.Breathing> {
                    BreathingScreen(onExit = { backStack.removeLastOrNull() })
                }
                entry<Route.BodyReset> { key ->
                    BodyResetScreen(
                        routine = key.routine,
                        onExit = { backStack.removeLastOrNull() },
                    )
                }
                entry<Route.WindDown> {
                    WindDownScreen(onExit = { backStack.removeLastOrNull() })
                }
            },
        )
    }
}

private fun Tab.route(): NavKey = when (this) {
    Tab.Now -> Route.Now
    Tab.History -> Route.History
    Tab.Settings -> Route.Settings
}
