package dev.bashforgo.walkingpad.app.ui.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.time.Duration

/**
 * Formats [speed] in the unit of [valueDisplay]'s unit system, as the panel shows it: mph in
 * imperial.
 */
fun formatSpeed(resources: Resources, speed: Speed, valueDisplay: ValueDisplay): String =
    resources.getString(
        valueDisplay.speed.stringId,
        valueDisplay.unitSystem.speedValueOf(speed),
    )

/**
 * Formats [distance] in the unit of [valueDisplay]'s unit system, as the panel shows it: miles in
 * imperial.
 */
fun formatDistance(resources: Resources, distance: Distance, valueDisplay: ValueDisplay): String =
    resources.getString(
        valueDisplay.distance,
        valueDisplay.unitSystem.distanceValueOf(distance),
    )

/**
 * Formats [pace], already over the distance unit of [valueDisplay]'s unit system as
 * `UnitSystem.paceOf` gives it, as the minutes and seconds of its shown value: min/km or min/mi,
 * or a number alone. The pace is rounded to the second before it's split, so it never shows 60
 * seconds.
 */
fun formatPace(resources: Resources, pace: Duration, valueDisplay: ValueDisplay): String {
    val paceStringId = valueDisplay.pace
    return paceStringId.shownValueOf(pace).toComponents { minutes, seconds, _ ->
        resources.getString(paceStringId.stringId, minutes, seconds)
    }
}

/** Formats [calories] as [valueDisplay] shows them, in kcal. */
fun formatCalories(resources: Resources, calories: Energy, valueDisplay: ValueDisplay): String =
    resources.getString(valueDisplay.calories, calories.kcal)

/** Formats [numberOfSteps] as [valueDisplay] shows them. */
fun formatSteps(resources: Resources, numberOfSteps: UInt, valueDisplay: ValueDisplay): String =
    resources.getString(valueDisplay.steps, numberOfSteps)
