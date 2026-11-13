package dev.bashforgo.walkingpad.app.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** A screen on the back stack, once the treadmill is paired. */
@Serializable
sealed interface Destination : NavKey {
    @Serializable
    data object Treadmill : Destination

    @Serializable
    data object Settings : Destination

    @Serializable
    data object AdvancedSettings : Destination

    /** Covers the top bar: it has its own top row. */
    @Serializable
    data object Statistics : Destination
}
