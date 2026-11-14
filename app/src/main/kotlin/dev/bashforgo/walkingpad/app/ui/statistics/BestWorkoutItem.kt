package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewToday
import dev.bashforgo.walkingpad.app.ui.previewWorkouts
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.time.LocalDate

/**
 * [workout], a period's best, under a header with the best-of-all indicator where
 * [isBestOfAllIndicatorShown]; with the day, relative to [today], and the time it started.
 */
@Composable
fun BestWorkoutItem(
    workout: Workout,
    today: LocalDate,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    isBestOfAllIndicatorShown: Boolean = false,
) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.summary_best),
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
        WorkoutListItem(workout, unitSystem) {
            val start = localStartOf(workout)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayText(start.toLocalDate(), today)
                TimeOfDayText(start.toLocalTime())
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BestWorkoutItemPreview() = Theme {
    Surface {
        BestWorkoutItem(
            previewWorkouts.first(),
            previewToday,
            UnitSystem.METRIC,
            isBestOfAllIndicatorShown = true,
        )
    }
}
