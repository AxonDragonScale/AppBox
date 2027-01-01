package com.axondragonscale.wallmatic.ui.settings

/**
 * Created by Ronak Harkhani on 11/13/26
 */
sealed interface SettingsUiEffect {
    data class ShowMessage(val message: String) : SettingsUiEffect
}
