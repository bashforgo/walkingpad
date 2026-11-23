package dev.bashforgo.walkingpad.app.ui.statistics.bests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Dial
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewDials
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkout
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.statistics.text.TimeOfDayText
import dev.bashforgo.walkingpad.app.ui.statistics.workouts.WorkoutListItem
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate

/**
 * [workout], a period's best by [measure], under a title naming it, with the best-of-all
 * indicator where [isBestOfAllIndicatorShown]; with the day, relative to [today], and the time it
 * started, and its glyph, [dial], if it has one.
 */
@Composable
fun BestWorkoutItem(
    workout: Workout,
    dial: Dial?,
    measure: Measure,
    today: LocalDate,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    isBestOfAllIndicatorShown: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        BestTitle(
            stringResource(bestWorkoutTitleStringIdOf(measure)),
            Modifier.fillMaxWidth(),
            isBestOfAllIndicatorShown,
        )
        WorkoutListItem(workout, dial, unitSystem, contentPadding = PaddingValues()) {
            val start = localStartOf(workout)
            DayAndTimeOverline(start.toLocalDate(), today) {
                TimeOfDayText(start.toLocalTime())
            }
        }
    }
}

/** The string ID of the title of the best workout by [measure]. */
private fun bestWorkoutTitleStringIdOf(measure: Measure): Int = when (measure) {
    Measure.Distance -> R.string.statistics_best_workout_distance
    Measure.Duration -> R.string.statistics_best_workout_duration
    Measure.Steps -> R.string.statistics_best_workout_steps
}

@PreviewLightDark
@Composable
private fun BestWorkoutItemPreview() = Theme {
    Surface {
        BestWorkoutItem(
            previewSegmentedWorkout.workout,
            previewDials[previewSegmentedWorkout.workout.id],
            Measure.Distance,
            previewToday,
            UnitSystem.METRIC,
            isBestOfAllIndicatorShown = true,
        )
    }
}
