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
import dev.bashforgo.walkingpad.app.ui.text.formatWorkoutDuration

/** [readout]'s value in [treadmillView], its number alone, as a readout tile shows it. */
@Composable
fun ReadoutTileValueText(
    readout: Readout,
    treadmillView: TreadmillView.Normal,
    modifier: Modifier = Modifier,
) {
    val unitSystem = treadmillView.unitSystem
    when (readout) {
        Readout.SPEED -> PanelText(
            stringResource(
                R.string.treadmill_value_speed,
                unitSystem.speedValueOf(treadmillView.speed),
            ),
            modifier,
        )

        Readout.DURATION -> PanelText(
            formatWorkoutDuration(
                LocalResources.current,
                rememberWorkoutDuration(treadmillView.duration, treadmillView.workoutClock),
            ),
            modifier,
        )

        Readout.DISTANCE -> PanelText(
            stringResource(
                R.string.treadmill_value_distance,
                unitSystem.distanceValueOf(treadmillView.distance),
            ),
            modifier,
        )

        Readout.STEPS -> PanelText(treadmillView.numberOfSteps.toString(), modifier)

        Readout.CALORIES -> PanelText(
            treadmillView.calories?.let { calories ->
                stringResource(R.string.treadmill_value_calories, calories.kcal)
            } ?: stringResource(R.string.treadmill_no_value),
            modifier,
        )
    }
}

@PreviewLightDark
@Composable
private fun ReadoutTileValueTextPreview() = Theme {
    Surface { ReadoutTileValueText(Readout.DISTANCE, previewNormal) }
}
