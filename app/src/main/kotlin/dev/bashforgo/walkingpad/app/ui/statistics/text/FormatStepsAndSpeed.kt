package dev.bashforgo.walkingpad.app.ui.statistics.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.statistics.averageSpeedOf
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed

/**
 * The steps of [counters] and their average speed, as [unitDisplay] shows a speed; the steps
 * alone where [counters] has no duration.
 */
fun formatStepsAndSpeed(
    resources: Resources,
    counters: Counters,
    unitDisplay: UnitDisplay,
): String {
    val numberOfSteps = counters.numberOfSteps.toInt()
    val formattedSteps =
        resources.getQuantityString(R.plurals.statistics_steps, numberOfSteps, numberOfSteps)
    val averageSpeed = averageSpeedOf(counters.distance, counters.duration)
        ?: return formattedSteps
    val formattedAverageSpeed = formatSpeed(resources, averageSpeed, unitDisplay)
    return resources.getString(
        R.string.statistics_steps_and_speed,
        formattedSteps,
        formattedAverageSpeed,
    )
}
