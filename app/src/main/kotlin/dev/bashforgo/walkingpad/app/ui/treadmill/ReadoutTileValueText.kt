package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewNormal
import dev.bashforgo.walkingpad.app.ui.text.NumberDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatCalories
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.ui.text.formatPace
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.ui.text.formatSteps
import dev.bashforgo.walkingpad.app.ui.text.formatWorkoutDuration

/**
 * [readout]'s value in [treadmillView], its number alone ([NumberDisplay]), as a readout tile
 * shows it.
 */
@Composable
fun ReadoutTileValueText(
    readout: Readout,
    treadmillView: TreadmillView.Normal,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val numberDisplay = NumberDisplay.of(treadmillView.unitSystem)
    val valueText = when (readout) {
        Readout.SPEED -> formatSpeed(resources, treadmillView.speed, numberDisplay)

        Readout.PACE -> treadmillView.unitSystem.paceOf(treadmillView.speed)?.let { pace ->
            formatPace(resources, pace, numberDisplay)
        }

        Readout.DURATION -> formatWorkoutDuration(
            resources,
            rememberWorkoutDuration(treadmillView.duration, treadmillView.workoutClock),
        )

        Readout.CURRENT_BOUT -> treadmillView.currentBout?.let { currentBout ->
            formatWorkoutDuration(resources, rememberCurrentBoutDuration(currentBout))
        }

        Readout.DISTANCE -> formatDistance(resources, treadmillView.distance, numberDisplay)

        Readout.STEPS -> formatSteps(resources, treadmillView.numberOfSteps, numberDisplay)

        Readout.CALORIES -> treadmillView.calories?.let { calories ->
            formatCalories(resources, calories, numberDisplay)
        }
    }
    PanelText(valueText ?: stringResource(R.string.treadmill_no_value), modifier)
}

@PreviewLightDark
@Composable
private fun ReadoutTileValueTextPreview() = Theme {
    Surface { ReadoutTileValueText(Readout.DISTANCE, previewNormal) }
}
