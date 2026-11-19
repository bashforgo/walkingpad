package dev.bashforgo.walkingpad.app.ui.text

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * The string IDs of the strings a unit system's values go into, as the app shows them: a
 * speed, a distance, a distance's unit alone, and a step's length. A speed's and a step
 * length's are number string IDs, with the decimals they're shown to.
 */
data class UnitStringIds(
    val speed: NumberStringId,
    @StringRes val distance: Int,
    @StringRes val distanceUnit: Int,
    val stepLength: NumberStringId,
)

/** [unitSystem]'s [UnitStringIds]. */
fun unitStringIdsOf(unitSystem: UnitSystem): UnitStringIds = when (unitSystem) {
    UnitSystem.METRIC -> UnitStringIds(
        NumberStringId(R.string.treadmill_speed, numberOfDecimals = 1),
        R.string.treadmill_distance,
        R.string.statistics_settings_km,
        NumberStringId(R.string.summary_meters, numberOfDecimals = 2),
    )

    UnitSystem.IMPERIAL -> UnitStringIds(
        NumberStringId(R.string.treadmill_speed_mph, numberOfDecimals = 1),
        R.string.treadmill_distance_miles,
        R.string.statistics_settings_mi,
        NumberStringId(R.string.summary_inches, numberOfDecimals = 0),
    )
}
