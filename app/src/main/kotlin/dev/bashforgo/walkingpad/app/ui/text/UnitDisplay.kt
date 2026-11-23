package dev.bashforgo.walkingpad.app.ui.text

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * How the app shows a unit system's values: its [unitSystem], which converts a value to its unit,
 * and the string IDs of the strings the values go into: a speed, a distance, a distance's unit
 * alone, a step length and a pace. A speed's, a step length's and a pace's are number string
 * IDs, with the decimals they're shown to; a pace's number is its seconds, which [formatPace]
 * splits into the minutes and seconds its string takes. Built only by [of], so its string IDs
 * are always its unit system's.
 */
@ConsistentCopyVisibility
data class UnitDisplay private constructor(
    val unitSystem: UnitSystem,
    val speed: NumberStringId,
    @StringRes val distance: Int,
    @StringRes val distanceUnit: Int,
    val stepLength: NumberStringId,
    val pace: NumberStringId,
) {
    companion object {
        /** Gives [unitSystem]'s unit display. */
        fun of(unitSystem: UnitSystem): UnitDisplay = when (unitSystem) {
            UnitSystem.METRIC -> UnitDisplay(
                unitSystem,
                NumberStringId(R.string.treadmill_speed, numberOfDecimals = 1),
                R.string.treadmill_distance,
                R.string.statistics_settings_km,
                NumberStringId(R.string.units_step_length_meters, numberOfDecimals = 2),
                NumberStringId(R.string.units_pace_per_kilometer, numberOfDecimals = 0),
            )

            UnitSystem.IMPERIAL -> UnitDisplay(
                unitSystem,
                NumberStringId(R.string.treadmill_speed_mph, numberOfDecimals = 1),
                R.string.treadmill_distance_miles,
                R.string.statistics_settings_mi,
                NumberStringId(R.string.units_step_length_inches, numberOfDecimals = 0),
                NumberStringId(R.string.units_pace_per_mile, numberOfDecimals = 0),
            )
        }
    }
}
