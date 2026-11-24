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
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.ui.text.formatWorkoutDuration

/** [readout]'s value in [treadmillView] with its unit, as the headline shows it. */
@Composable
fun HeadlineReadoutText(
    readout: Readout,
    treadmillView: TreadmillView.Normal,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val unitDisplay = UnitDisplay.of(treadmillView.unitSystem)
    when (readout) {
        Readout.SPEED ->
            PanelText(formatSpeed(resources, treadmillView.speed, unitDisplay), modifier)

        Readout.DURATION -> PanelText(
            formatWorkoutDuration(
                resources,
                rememberWorkoutDuration(treadmillView.duration, treadmillView.workoutClock),
            ),
            modifier,
        )

        Readout.DISTANCE ->
            PanelText(formatDistance(resources, treadmillView.distance, unitDisplay), modifier)

        Readout.STEPS -> PanelText(
            stringResource(R.string.treadmill_steps, treadmillView.numberOfSteps),
            modifier,
        )

        Readout.CALORIES -> PanelText(
            treadmillView.calories?.let { calories ->
                stringResource(R.string.treadmill_calories, calories.kcal)
            } ?: stringResource(R.string.treadmill_no_value),
            modifier,
        )
    }
}

@PreviewLightDark
@Composable
private fun HeadlineReadoutTextPreview() = Theme {
    Surface { HeadlineReadoutText(Readout.DISTANCE, previewNormal) }
}
