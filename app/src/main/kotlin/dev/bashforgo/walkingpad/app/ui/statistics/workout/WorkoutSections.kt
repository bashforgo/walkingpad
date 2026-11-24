package dev.bashforgo.walkingpad.app.ui.statistics.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.localDateOf
import dev.bashforgo.walkingpad.app.statistics.localDateTimeOf
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkout
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.statistics.bests.BestBoutItem
import dev.bashforgo.walkingpad.app.ui.statistics.charts.SpeedTraceChart
import dev.bashforgo.walkingpad.app.ui.statistics.metrics.MetricTiles
import dev.bashforgo.walkingpad.app.ui.statistics.metrics.TotalsMetrics
import dev.bashforgo.walkingpad.app.ui.statistics.text.DayText
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatTimeRange
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * The workout's day and its start and end as times of day, its speed trace, its metrics with no
 * change, and its best bout; a record workout's, with no snapshots, a dim note on why it has no
 * paused duration or bout.
 */
@Composable
fun WorkoutSections(workoutUiState: WorkoutUiState, modifier: Modifier = Modifier) {
    val segmentedWorkout = workoutUiState.segmentedWorkout
    val workout = segmentedWorkout.workout
    val timeRangeText = formatTimeRange(
        LocalContext.current,
        localStartOf(workout).toLocalTime(),
        localDateTimeOf(workout.lastCountedAt, workout).toLocalTime(),
    )
    val totalsMetrics = TotalsMetrics(
        LocalResources.current,
        Consecutive(previous = null, segmentedWorkout),
        workoutUiState.unitSystem,
    )
    val bestBout = workoutUiState.bestBout
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge)) {
        Column {
            DayText(
                localDateOf(workout),
                workoutUiState.today,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                timeRangeText,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        val speedTrace = workoutUiState.speedTrace
        if (speedTrace != null) {
            SpeedTraceChart(speedTrace, localStartOf(workout), workoutUiState.unitSystem)
        }
        MetricTiles(totalsMetrics.list, Modifier.fillMaxWidth())
        if (bestBout != null) {
            BestBoutItem(
                bestBout,
                workout,
                workoutUiState.bestWorkoutMeasure,
                workoutUiState.unitSystem,
            )
        }
        if (segmentedWorkout.segments == null) {
            Text(
                stringResource(R.string.workout_record_workout_note),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun WorkoutSectionsPreview() = Theme {
    Surface {
        WorkoutSections(
            WorkoutUiState(
                previewSegmentedWorkout,
                Measure.Distance,
                HourlyCeilings.DEFAULT,
                UnitSystem.METRIC,
                previewToday,
            ),
        )
    }
}
