package com.axondragonscale.respire.ui

import kotlinx.serialization.Serializable

object Route {

    @Serializable
    data object Today

    @Serializable
    data object History

    @Serializable
    data object Settings
}
