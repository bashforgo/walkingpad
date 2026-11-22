package dev.bashforgo.walkingpad.app.ui.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/**
 * Formats [speed] in the unit of [unitDisplay]'s unit system, as the panel shows it: mph in
 * imperial.
 */
fun formatSpeed(resources: Resources, speed: Speed, unitDisplay: UnitDisplay): String =
    resources.getString(
        unitDisplay.speed.stringId,
        unitDisplay.unitSystem.speedValueOf(speed),
    )

/**
 * Formats [distance] in the unit of [unitDisplay]'s unit system, as the panel shows it: miles in
 * imperial.
 */
fun formatDistance(resources: Resources, distance: Distance, unitDisplay: UnitDisplay): String =
    resources.getString(
        unitDisplay.distance,
        unitDisplay.unitSystem.distanceValueOf(distance),
    )

/**
 * Formats [pace], already over the distance unit of [unitDisplay]'s unit system as
 * `UnitSystem.paceOf` gives it, as the minutes and seconds of its shown value: min/km or min/mi.
 * The pace is rounded to the second before it's split, so it never shows 60 seconds.
 */
fun formatPace(resources: Resources, pace: Duration, unitDisplay: UnitDisplay): String {
    val paceStringId = unitDisplay.pace
    val shownPace = paceStringId.shownValueOf(pace.toDouble(DurationUnit.SECONDS)).seconds
    return shownPace.toComponents { minutes, seconds, _ ->
        resources.getString(paceStringId.stringId, minutes, seconds)
    }
}
