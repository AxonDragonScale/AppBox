package com.axondragonscale.wallmatic.ui.bottombar

import androidx.annotation.Keep

/**
 * Created by Ronak Harkhani on 06/06/24
 */
// Persisted by name in Route.Dashboard; R8 must not obfuscate its constants.
@Keep
enum class Tab(val label: String) {
    Home("HOME"),
    Library("LIBRARY"),
    Settings("SETTINGS"),
}
