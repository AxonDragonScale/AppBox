package com.axondragonscale.wallmatic.ui.home

/**
 * Created by Ronak Harkhani on 11/13/26
 */
sealed interface HomeUiEffect {
    data class ShowMessage(val message: String) : HomeUiEffect
}
