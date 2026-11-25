package dev.bashforgo.walkingpad.app.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** An entry on the back stack, once the treadmill is associated. */
@Serializable
sealed interface Destination : NavKey {
    /**
     * Whether it's a screen with its own action strip, which covers the top strip. A getter, so
     * the saved back stack holds none of it.
     */
    val coversTopStrip: Boolean

    @Serializable
    data object Treadmill : Destination {
        override val coversTopStrip: Boolean get() = false
    }

    /** On top of the treadmill screen, from the readout layout button in its top strip. */
    @Serializable
    data object ReadoutLayout : Destination {
        override val coversTopStrip: Boolean get() = false
    }

    @Serializable
    data object Settings : Destination {
        override val coversTopStrip: Boolean get() = false
    }

    @Serializable
    data object AdvancedSettings : Destination {
        override val coversTopStrip: Boolean get() = false
    }

    @Serializable
    data object Statistics : Destination {
        override val coversTopStrip: Boolean get() = true
    }

    /** On top of the statistics. */
    @Serializable
    data object StatisticsSettings : Destination {
        override val coversTopStrip: Boolean get() = true
    }

    /** The workout whose row has [id], on top of the statistics. */
    @Serializable
    data class Workout(val id: Long) : Destination {
        override val coversTopStrip: Boolean get() = true
    }
}
