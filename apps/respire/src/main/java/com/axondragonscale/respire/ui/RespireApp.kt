package com.axondragonscale.respire.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.axondragonscale.respire.ui.component.RespireTabBar
import com.axondragonscale.respire.ui.component.Tab
import com.axondragonscale.respire.ui.history.HistoryScreen
import com.axondragonscale.respire.ui.settings.SettingsScreen
import com.axondragonscale.respire.ui.theme.respire
import com.axondragonscale.respire.ui.today.TodayScreen

/**
 * Three destinations: Today, History, Settings. Sessions will run full-screen outside this shell.
 */
@Composable
fun RespireApp(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Route.Today)

    val selected = when (backStack.lastOrNull()) {
        Route.History -> Tab.History
        Route.Settings -> Tab.Settings
        else -> Tab.Today
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.respire.ground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            RespireTabBar(
                selected = selected,
                onSelect = { tab ->
                    val route: NavKey = when (tab) {
                        Tab.Today -> Route.Today
                        Tab.History -> Route.History
                        Tab.Settings -> Route.Settings
                    }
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
            entryProvider = entryProvider {
                entry<Route.Today> { TodayScreen() }
                entry<Route.History> { HistoryScreen() }
                entry<Route.Settings> { SettingsScreen() }
            },
        )
    }
}
