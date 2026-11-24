package dev.bashforgo.walkingpad.app.ui.text

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * How a readout tile shows a unit system's values as numbers alone, their units in the tile's
 * label ([ValueDisplay]). Its strings are the same in both unit systems; its [unitSystem] only
 * converts the values. Built only by [of], as a [UnitDisplay] is.
 */
@ConsistentCopyVisibility
data class NumberDisplay private constructor(override val unitSystem: UnitSystem) : ValueDisplay {
    override val speed = NumberStringId(R.string.treadmill_value_speed, numberOfDecimals = 1)

    @StringRes override val distance: Int = R.string.treadmill_value_distance

    override val pace = PaceStringId(R.string.treadmill_value_pace)

    @StringRes override val calories: Int = R.string.treadmill_value_calories

    @StringRes override val steps: Int = R.string.treadmill_value_steps

    companion object {
        /** Gives [unitSystem]'s number display. */
        fun of(unitSystem: UnitSystem): NumberDisplay = NumberDisplay(unitSystem)
    }
}
