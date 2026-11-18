package dev.bashforgo.walkingpad.app.ui.statistics.workouts

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.WorkoutDay
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.text.DayText
import dev.bashforgo.walkingpad.app.ui.statistics.text.MeasureText
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate

/** The day of [workoutDay], relative to [today], and its total of [measure] in [unitSystem]. */
@Composable
fun WorkoutDayHeader(
    workoutDay: WorkoutDay,
    today: LocalDate,
    measure: Measure,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.semantics(mergeDescendants = true) { heading() }.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DayText(
            workoutDay.date,
            today,
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        MeasureText(
            workoutDay.totalOf(measure),
            unitSystem,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@PreviewLightDark
@Composable
private fun WorkoutDayHeaderPreview() = Theme {
    Surface {
        WorkoutDayHeader(
            workoutDays(previewWorkouts).first(),
            previewToday,
            Measure.Distance,
            UnitSystem.METRIC,
        )
    }
}
