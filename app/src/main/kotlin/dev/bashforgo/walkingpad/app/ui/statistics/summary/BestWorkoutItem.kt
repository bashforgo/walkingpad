package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.text.DayText
import dev.bashforgo.walkingpad.app.ui.statistics.text.TimeOfDayText
import dev.bashforgo.walkingpad.app.ui.statistics.workouts.WorkoutListItem
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate

/**
 * [workout], a period's best by [measure], under a header naming it, with the best-of-all
 * indicator where [isBestOfAllIndicatorShown]; with the day, relative to [today], and the time it
 * started.
 */
@Composable
fun BestWorkoutItem(
    workout: Workout,
    measure: Measure,
    today: LocalDate,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    isBestOfAllIndicatorShown: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(bestWorkoutTitleStringIdOf(measure)),
                Modifier.weight(1f).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
            )
            if (isBestOfAllIndicatorShown) {
                Icon(
                    painterResource(R.drawable.ic_star),
                    stringResource(R.string.summary_best_of_all),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        WorkoutListItem(workout, unitSystem, contentPadding = PaddingValues()) {
            val start = localStartOf(workout)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                DayText(start.toLocalDate(), today)
                TimeOfDayText(start.toLocalTime())
            }
        }
    }
}

/** The string ID of the title of the best workout by [measure]. */
private fun bestWorkoutTitleStringIdOf(measure: Measure): Int = when (measure) {
    Measure.Distance -> R.string.summary_best_distance
    Measure.Duration -> R.string.summary_best_duration
    Measure.Steps -> R.string.summary_best_steps
}

@PreviewLightDark
@Composable
private fun BestWorkoutItemPreview() = Theme {
    Surface {
        BestWorkoutItem(
            previewWorkouts.first(),
            Measure.Distance,
            previewToday,
            UnitSystem.METRIC,
            isBestOfAllIndicatorShown = true,
        )
    }
}
