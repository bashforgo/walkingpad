package dev.bashforgo.walkingpad.app.ui

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

/** The text for [speed] in [unitSystem]'s unit, as the panel shows it: mph in imperial. */
fun speedText(resources: Resources, speed: Speed, unitSystem: UnitSystem): String =
    resources.getString(unitTextsOf(unitSystem).speed, unitSystem.speedValueOf(speed))

/** The text for [treadmillSpeed], as [speedText] words a speed. */
fun speedText(
    resources: Resources,
    treadmillSpeed: TreadmillSpeed,
    unitSystem: UnitSystem,
): String = speedText(resources, Speed.fromTreadmillSpeed(treadmillSpeed), unitSystem)

/** The text for [distance] in [unitSystem]'s unit, as the panel shows it: miles in imperial. */
fun distanceText(resources: Resources, distance: Distance, unitSystem: UnitSystem): String =
    resources.getString(unitTextsOf(unitSystem).distance, unitSystem.distanceValueOf(distance))

/** The text for [treadmillDistance], as [distanceText] words a distance. */
fun distanceText(
    resources: Resources,
    treadmillDistance: TreadmillDistance,
    unitSystem: UnitSystem,
): String = distanceText(resources, Distance.fromTreadmillDistance(treadmillDistance), unitSystem)
