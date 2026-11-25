package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.text.NumberDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatCalories
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.ui.text.formatPace
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.ui.text.formatSteps
import dev.bashforgo.walkingpad.app.ui.text.formatWorkoutDuration

/**
 * Gives [readout]'s value in [readoutValues], its number alone ([NumberDisplay]), as a readout
 * tile shows it; a dash with no value. A composable, as the durations tick in composition and
 * recompose the caller at each tick.
 */
@Composable
fun rememberReadoutValue(readout: Readout, readoutValues: ReadoutValues): String {
    val resources = LocalResources.current
    val numberDisplay = NumberDisplay.of(readoutValues.unitSystem)
    val valueText = when (readout) {
        Readout.SPEED -> formatSpeed(resources, readoutValues.speed, numberDisplay)

        Readout.PACE -> readoutValues.unitSystem.paceOf(readoutValues.speed)?.let { pace ->
            formatPace(resources, pace, numberDisplay)
        }

        Readout.DURATION -> formatWorkoutDuration(
            resources,
            rememberWorkoutDuration(readoutValues.duration, readoutValues.workoutClock),
        )

        Readout.CURRENT_BOUT -> readoutValues.currentBout?.let { currentBout ->
            formatWorkoutDuration(resources, rememberCurrentBoutDuration(currentBout))
        }

        Readout.DISTANCE -> formatDistance(resources, readoutValues.distance, numberDisplay)

        Readout.STEPS -> formatSteps(resources, readoutValues.numberOfSteps, numberDisplay)

        Readout.CALORIES -> readoutValues.calories?.let { calories ->
            formatCalories(resources, calories, numberDisplay)
        }
    }
    return valueText ?: stringResource(R.string.treadmill_no_value)
}
