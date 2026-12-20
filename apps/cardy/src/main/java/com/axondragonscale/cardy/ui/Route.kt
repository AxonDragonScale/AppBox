package com.axondragonscale.cardy.ui

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Created by Ronak on 05/30/26 */
sealed interface Route : NavKey {
    @Serializable data object Home : Route
    @Serializable data class CardDetail(val cardId: Long = -1L) : Route
    @Serializable data object Vault : Route
    @Serializable data object Settings : Route
}
