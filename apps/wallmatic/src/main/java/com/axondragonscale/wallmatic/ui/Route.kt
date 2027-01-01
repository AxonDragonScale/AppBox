package com.axondragonscale.wallmatic.ui

import androidx.annotation.Keep
import androidx.navigation3.runtime.NavKey
import com.axondragonscale.wallmatic.ui.bottombar.Tab
import kotlinx.serialization.Serializable

/**
 * Created by Ronak Harkhani on 23/06/24
 */
// Back stack restores routes by class name; R8 must not rename them or strip their serializers.
@Keep
sealed interface Route : NavKey {

    @Keep
    @Serializable
    data class Dashboard(val tab: String = Tab.Home.name) : Route

    @Keep
    @Serializable
    data class Album(val albumId: Int) : Route

    @Keep
    @Serializable
    data class Folder(val folderId: Int) : Route

    @Keep
    @Serializable
    data class Wallpaper(val wallpaperId: Int, val edit: Boolean = false) : Route

    @Keep
    @Serializable
    data object DevTools : Route

}
