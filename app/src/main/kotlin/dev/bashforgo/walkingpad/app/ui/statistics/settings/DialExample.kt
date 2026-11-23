package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Dial
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewDials
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkout
import dev.bashforgo.walkingpad.app.ui.statistics.workouts.WorkoutListItem
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * The dial charts' example: [workout]'s list item with its [dial], over a blurb of what its
 * ceiling circle is: [hourlyCeiling], the distance's hourly ceiling as a speed, in [unitSystem].
 * Shown only for a workout with a dial.
 */
@Composable
fun DialExample(
    workout: Workout,
    dial: Dial?,
    hourlyCeiling: Speed,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val hourlyCeilingText =
        formatSpeed(LocalResources.current, hourlyCeiling, UnitDisplay.of(unitSystem))
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        WorkoutListItem(workout, dial, unitSystem, contentPadding = PaddingValues())
        Text(
            stringResource(R.string.statistics_settings_dial_blurb, hourlyCeilingText),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@PreviewLightDark
@Composable
private fun DialExamplePreview() = Theme {
    Surface {
        val workout = previewSegmentedWorkout.workout
        DialExample(
            workout,
            previewDials.getValue(workout.id),
            Speed.fromMetersPerHour(Measure.Distance.hourlyCeilingOf(HourlyCeilings.DEFAULT)),
            UnitSystem.METRIC,
        )
    }
}
