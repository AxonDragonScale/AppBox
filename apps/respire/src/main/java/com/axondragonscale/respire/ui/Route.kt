package com.axondragonscale.respire.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

object Route {

    @Serializable
    data object Today : NavKey

    @Serializable
    data object History : NavKey

    @Serializable
    data object Settings : NavKey
}
