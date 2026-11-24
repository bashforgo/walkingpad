package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewNormal
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed

/**
 * The workout of a treadmill out of standby, in the panel font: speed, duration, distance, steps
 * and calories.
 */
@Composable
fun Readouts(treadmillView: TreadmillView.Normal, modifier: Modifier = Modifier) {
    val noValueText = stringResource(R.string.treadmill_no_value)
    val resources = LocalResources.current
    val unitDisplay = UnitDisplay.of(treadmillView.unitSystem)
    val headlineReadoutStyle = MaterialTheme.typography.displayLarge
    val smallReadoutStyle = MaterialTheme.typography.headlineSmall
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        PanelText(
            formatSpeed(resources, treadmillView.speed, unitDisplay),
            style = headlineReadoutStyle,
        )
        WorkoutDurationText(
            treadmillView.duration,
            treadmillView.workoutClock,
            style = smallReadoutStyle,
        )
        listOf(
            formatDistance(resources, treadmillView.distance, unitDisplay),
            stringResource(R.string.treadmill_steps, treadmillView.numberOfSteps),
            treadmillView.calories?.let { calories ->
                stringResource(R.string.treadmill_calories, calories.kcal)
            } ?: noValueText,
        ).forEach { readoutText ->
            PanelText(readoutText, style = smallReadoutStyle)
        }
    }
}

@PreviewLightDark
@Composable
private fun ReadoutsPreview() = Theme {
    Surface { Readouts(previewNormal) }
}
