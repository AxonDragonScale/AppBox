package com.axondragonscale.wallmatic.ui.folder

/**
 * Created by Ronak Harkhani on 11/13/26
 */
sealed interface FolderUiEffect {
    data class ShowMessage(val message: String) : FolderUiEffect
}
