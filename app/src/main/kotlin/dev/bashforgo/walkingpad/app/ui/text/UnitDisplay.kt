package dev.bashforgo.walkingpad.app.ui.text

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * How the app shows a unit system's values with their units ([ValueDisplay]), and the string IDs
 * of a distance's unit alone and a step length, a number string ID with the decimals it's shown
 * to. Built only by [of], so its string IDs are always its unit system's.
 */
@ConsistentCopyVisibility
data class UnitDisplay private constructor(
    override val unitSystem: UnitSystem,
    override val speed: NumberStringId,
    @StringRes override val distance: Int,
    @StringRes val distanceUnit: Int,
    val stepLength: NumberStringId,
    override val pace: PaceStringId,
) : ValueDisplay {
    @StringRes override val calories: Int = R.string.treadmill_calories

    @StringRes override val steps: Int = R.string.treadmill_steps

    companion object {
        /** Gives [unitSystem]'s unit display. */
        fun of(unitSystem: UnitSystem): UnitDisplay = when (unitSystem) {
            UnitSystem.METRIC -> UnitDisplay(
                unitSystem,
                NumberStringId(R.string.treadmill_speed, numberOfDecimals = 1),
                R.string.treadmill_distance,
                R.string.statistics_settings_km,
                NumberStringId(R.string.units_step_length_meters, numberOfDecimals = 2),
                PaceStringId(R.string.units_pace_per_kilometer),
            )

            UnitSystem.IMPERIAL -> UnitDisplay(
                unitSystem,
                NumberStringId(R.string.treadmill_speed_mph, numberOfDecimals = 1),
                R.string.treadmill_distance_miles,
                R.string.statistics_settings_mi,
                NumberStringId(R.string.units_step_length_inches, numberOfDecimals = 0),
                PaceStringId(R.string.units_pace_per_mile),
            )
        }
    }
}
