package dev.bashforgo.walkingpad.app.ui

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem

/** The text for [speed] in [unitSystem]'s unit, as the console shows it: mph in imperial. */
fun speedText(resources: Resources, speed: Speed, unitSystem: UnitSystem): String {
    val text = when (unitSystem) {
        UnitSystem.IMPERIAL -> R.string.treadmill_speed_mph
        else -> R.string.treadmill_speed
    }
    return resources.getString(text, speed.valueIn(unitSystem))
}

/** The text for [distance] in [unitSystem]'s unit, as the console shows it: miles in imperial. */
fun distanceText(resources: Resources, distance: Distance, unitSystem: UnitSystem): String {
    val text = when (unitSystem) {
        UnitSystem.IMPERIAL -> R.string.treadmill_distance_miles
        else -> R.string.treadmill_distance
    }
    return resources.getString(text, distance.valueIn(unitSystem))
}
