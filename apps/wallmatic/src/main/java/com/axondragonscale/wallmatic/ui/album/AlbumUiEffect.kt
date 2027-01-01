package com.axondragonscale.wallmatic.ui.album

/**
 * Created by Ronak Harkhani on 11/13/26
 */
sealed interface AlbumUiEffect {
    data class ShowMessage(val message: String) : AlbumUiEffect
}
