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
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatCalories
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.ui.text.formatPace
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.ui.text.formatSteps
import dev.bashforgo.walkingpad.app.ui.text.formatWorkoutDuration

/** [readout]'s value in [treadmillView] with its unit ([UnitDisplay]), as the headline shows it. */
@Composable
fun HeadlineReadoutText(
    readout: Readout,
    treadmillView: TreadmillView.Normal,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val unitDisplay = UnitDisplay.of(treadmillView.unitSystem)
    val headlineText = when (readout) {
        Readout.SPEED -> formatSpeed(resources, treadmillView.speed, unitDisplay)

        Readout.PACE -> treadmillView.unitSystem.paceOf(treadmillView.speed)?.let { pace ->
            formatPace(resources, pace, unitDisplay)
        }

        Readout.DURATION -> formatWorkoutDuration(
            resources,
            rememberWorkoutDuration(treadmillView.duration, treadmillView.workoutClock),
        )

        Readout.CURRENT_BOUT -> treadmillView.currentBout?.let { currentBout ->
            formatWorkoutDuration(resources, rememberCurrentBoutDuration(currentBout))
        }

        Readout.DISTANCE -> formatDistance(resources, treadmillView.distance, unitDisplay)

        Readout.STEPS -> formatSteps(resources, treadmillView.numberOfSteps, unitDisplay)

        Readout.CALORIES -> treadmillView.calories?.let { calories ->
            formatCalories(resources, calories, unitDisplay)
        }
    }
    PanelText(headlineText ?: stringResource(R.string.treadmill_no_value), modifier)
}

@PreviewLightDark
@Composable
private fun HeadlineReadoutTextPreview() = Theme {
    Surface { HeadlineReadoutText(Readout.DISTANCE, previewNormal) }
}
