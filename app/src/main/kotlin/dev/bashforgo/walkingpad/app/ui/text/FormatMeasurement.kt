package dev.bashforgo.walkingpad.app.ui.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

/** Formats [speed] in [unitSystem]'s unit, as the panel shows it: mph in imperial. */
fun formatSpeed(resources: Resources, speed: Speed, unitSystem: UnitSystem): String =
    resources.getString(unitStringIdsOf(unitSystem).speed.stringId, unitSystem.speedValueOf(speed))

/** Formats [treadmillSpeed] as [formatSpeed] formats a speed. */
fun formatSpeed(
    resources: Resources,
    treadmillSpeed: TreadmillSpeed,
    unitSystem: UnitSystem,
): String = formatSpeed(resources, Speed.fromTreadmillSpeed(treadmillSpeed), unitSystem)

/** Formats [distance] in [unitSystem]'s unit, as the panel shows it: miles in imperial. */
fun formatDistance(resources: Resources, distance: Distance, unitSystem: UnitSystem): String =
    resources.getString(unitStringIdsOf(unitSystem).distance, unitSystem.distanceValueOf(distance))
