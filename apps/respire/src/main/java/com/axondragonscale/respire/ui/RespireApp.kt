package com.axondragonscale.respire.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.axondragonscale.respire.ui.component.RespireTabBar
import com.axondragonscale.respire.ui.component.Tab
import com.axondragonscale.respire.ui.history.HistoryScreen
import com.axondragonscale.respire.ui.onboarding.OnboardingScreen
import com.axondragonscale.respire.ui.settings.SettingsScreen
import com.axondragonscale.respire.ui.theme.respire
import com.axondragonscale.respire.ui.today.TodayScreen
import org.koin.androidx.compose.koinViewModel

/**
 * Onboarding runs once, on first launch; every launch after it opens the shell.
 */
@Composable
fun RespireApp(modifier: Modifier = Modifier) {
    val viewModel: RespireAppVM = koinViewModel()
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()

    when (onboardingDone) {
        null -> Box(modifier.fillMaxSize().background(MaterialTheme.respire.ground))
        false -> OnboardingScreen(modifier = modifier)
        true -> RespireShell(modifier = modifier)
    }
}

/** The tab shell; sessions will run full-screen outside it. */
@Composable
private fun RespireShell(modifier: Modifier = Modifier) {
    val startTab = Tab.Today
    val backStack = rememberNavBackStack(startTab.route())

    val selected = Tab.entries.firstOrNull { it.route() == backStack.lastOrNull() } ?: startTab

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.respire.ground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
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
        },
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.padding(padding),
            // Nav3 registers an entry per route type, so a tab added to route() needs its line here too.
            entryProvider = entryProvider {
                entry<Route.Today> { TodayScreen() }
                entry<Route.History> { HistoryScreen() }
                entry<Route.Settings> { SettingsScreen() }
            },
        )
    }
}

private fun Tab.route(): NavKey = when (this) {
    Tab.Today -> Route.Today
    Tab.History -> Route.History
    Tab.Settings -> Route.Settings
}
