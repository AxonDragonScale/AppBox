package com.axondragonscale.respire.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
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
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val selected = when {
        destination?.hasRoute<Route.History>() == true -> Tab.History
        destination?.hasRoute<Route.Settings>() == true -> Tab.Settings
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
                    val route = when (tab) {
                        Tab.Today -> Route.Today
                        Tab.History -> Route.History
                        Tab.Settings -> Route.Settings
                    }
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Route.Today,
            modifier = Modifier.padding(padding),
        ) {
            composable<Route.Today> { TodayScreen() }
            composable<Route.History> { HistoryScreen() }
            composable<Route.Settings> { SettingsScreen() }
        }
    }
}
