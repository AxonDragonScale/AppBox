package com.axondragonscale.wallmatic.ui.wallpaper

/**
 * Created by Ronak Harkhani on 11/13/26
 */
sealed interface WallpaperUiEffect {
    data class ShowMessage(val message: String) : WallpaperUiEffect
}
