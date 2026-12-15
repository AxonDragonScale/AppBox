package com.axondragonscale.wallmatic.ui

import androidx.navigation3.runtime.NavKey
import com.axondragonscale.wallmatic.ui.bottombar.Tab
import kotlinx.serialization.Serializable

/**
 * Created by Ronak Harkhani on 23/06/24
 */
sealed interface Route : NavKey {

    @Serializable
    data class Dashboard(val tab: String = Tab.Home.name) : Route

    @Serializable
    data class Album(val albumId: Int) : Route

    @Serializable
    data class Folder(val folderId: Int) : Route

    @Serializable
    data class Wallpaper(val wallpaperId: Int, val edit: Boolean = false) : Route

    @Serializable
    data object DevTools : Route

}
