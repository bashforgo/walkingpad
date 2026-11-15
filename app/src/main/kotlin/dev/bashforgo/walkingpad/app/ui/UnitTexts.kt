package dev.bashforgo.walkingpad.app.ui

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * The strings a unit system's values go into, as the panel shows them: a speed, a distance, a
 * distance's unit alone, and a step's length.
 */
data class UnitTexts(
    @StringRes val speed: Int,
    @StringRes val distance: Int,
    @StringRes val distanceUnit: Int,
    @StringRes val stepLength: Int,
)

/** [unitSystem]'s [UnitTexts]. */
fun unitTextsOf(unitSystem: UnitSystem): UnitTexts = when (unitSystem) {
    UnitSystem.METRIC -> UnitTexts(
        R.string.treadmill_speed,
        R.string.treadmill_distance,
        R.string.statistics_settings_km,
        R.string.summary_meters,
    )

    UnitSystem.IMPERIAL -> UnitTexts(
        R.string.treadmill_speed_mph,
        R.string.treadmill_distance_miles,
        R.string.statistics_settings_mi,
        R.string.summary_inches,
    )
}
