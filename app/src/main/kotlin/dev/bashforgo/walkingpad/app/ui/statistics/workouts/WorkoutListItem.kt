package dev.bashforgo.walkingpad.app.ui.statistics.workouts

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Dial
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewDialOf
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkout
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.charts.DialChart
import dev.bashforgo.walkingpad.app.ui.statistics.charts.DialChartDefaults
import dev.bashforgo.walkingpad.app.ui.statistics.text.TimeOfDayText
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDistanceInDuration
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatStepsAndSpeed
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * One [workout], under [overlineContent], by default its start time: its distance in its
 * duration, its steps and average speed in [unitSystem], with its glyph, [dial], trailing; none
 * without one. A [ThreeLineListItem] inset by [contentPadding].
 */
@Composable
fun WorkoutListItem(
    workout: Workout,
    dial: Dial?,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ThreeLineListItemDefaults.ContentPadding,
    overlineContent: @Composable () -> Unit = {
        TimeOfDayText(localStartOf(workout).toLocalTime())
    },
) {
    val resources = LocalResources.current
    val unitDisplay = UnitDisplay.of(unitSystem)
    val counters = Counters.fromWorkout(workout)
    ThreeLineListItem(
        formatDistanceInDuration(resources, counters, unitDisplay),
        formatStepsAndSpeed(resources, counters, unitDisplay),
        overlineContent,
        modifier,
        contentPadding,
        trailingContent = dial?.let { shownDial ->
            { DialChart(shownDial, Modifier.size(DialChartDefaults.GlyphSize)) }
        },
    )
}

@PreviewLightDark
@Composable
private fun WorkoutListItemPreview() = Theme {
    Surface {
        val dial = previewDialOf(previewSegmentedWorkout.segments.orEmpty())
        WorkoutListItem(previewSegmentedWorkout.workout, dial, UnitSystem.METRIC)
    }
}

@PreviewLightDark
@Composable
private fun ImperialPreview() = Theme {
    Surface {
        val dial = previewDialOf(previewSegmentedWorkout.segments.orEmpty())
        WorkoutListItem(previewSegmentedWorkout.workout, dial, UnitSystem.IMPERIAL)
    }
}

@PreviewLightDark
@Composable
private fun NoGlyphPreview() = Theme {
    Surface { WorkoutListItem(previewWorkouts[1], dial = null, UnitSystem.METRIC) }
}
