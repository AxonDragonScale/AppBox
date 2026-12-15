package com.axondragonscale.wallmatic.ui

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.axondragonscale.wallmatic.devtools.WallmaticDevTools
import com.axondragonscale.wallmatic.ui.album.Album
import com.axondragonscale.wallmatic.ui.bottombar.Tab
import com.axondragonscale.wallmatic.ui.dashboard.Dashboard
import com.axondragonscale.wallmatic.ui.folder.Folder
import com.axondragonscale.wallmatic.ui.wallpaper.Wallpaper

/**
 * Created by Ronak Harkhani on 06/06/24
 */

@Composable
fun WallmaticApp(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Route.Dashboard())

    // TODO: Support deep links

    NavDisplay(
        backStack = backStack,
        modifier = modifier.background(MaterialTheme.colorScheme.background),
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        transitionSpec = {
            slideIntoContainer(SlideDirection.Left) togetherWith
                slideOutOfContainer(SlideDirection.Left)
        },
        popTransitionSpec = {
            slideIntoContainer(SlideDirection.Right) togetherWith
                slideOutOfContainer(SlideDirection.Right)
        },
        predictivePopTransitionSpec = {
            slideIntoContainer(SlideDirection.Right) togetherWith
                slideOutOfContainer(SlideDirection.Right)
        },
        entryProvider = entryProvider {
            entry<Route.Dashboard> { key ->
                Dashboard(
                    tab = Tab.entries.firstOrNull { it.name == key.tab } ?: Tab.Home,
                    onNavigate = { backStack.add(it) },
                )
            }

            entry<Route.Album> { key ->
                Album(
                    albumId = key.albumId,
                    onBack = { backStack.removeLastOrNull() },
                    onNavigate = { backStack.add(it) },
                )
            }

            entry<Route.Folder> { key ->
                Folder(
                    folderId = key.folderId,
                    onBack = { backStack.removeLastOrNull() },
                    onNavigate = { backStack.add(it) },
                )
            }

            entry<Route.Wallpaper> { key ->
                Wallpaper(
                    wallpaperId = key.wallpaperId,
                    edit = key.edit,
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry<Route.DevTools> {
                WallmaticDevTools()
            }
        },
    )
}
