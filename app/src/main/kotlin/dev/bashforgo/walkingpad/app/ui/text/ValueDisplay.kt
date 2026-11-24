package dev.bashforgo.walkingpad.app.ui.text

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * How a unit system's values show: its [unitSystem], which converts a value to its unit, and the
 * string IDs of the strings a speed, a distance, a pace, the calories and the steps go into. A
 * [UnitDisplay] shows them with their units, a [NumberDisplay] as numbers alone. The speed's is a
 * number string ID, with the decimals it's shown to, and the pace's a pace string ID, to the
 * second, so a value rounds the same in both.
 */
sealed interface ValueDisplay {
    val unitSystem: UnitSystem
    val speed: NumberStringId

    @get:StringRes val distance: Int

    val pace: PaceStringId

    @get:StringRes val calories: Int

    @get:StringRes val steps: Int
}
