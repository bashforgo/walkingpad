package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.WorkoutDay
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewToday
import dev.bashforgo.walkingpad.app.ui.previewWorkouts
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.time.LocalDate

/**
 * The day of [workoutDay], relative to [today], and its total of [measure] in [unitSystem], over
 * a divider.
 */
@Composable
fun WorkoutDayHeader(
    workoutDay: WorkoutDay,
    today: LocalDate,
    measure: Measure,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    Column(modifier.semantics(mergeDescendants = true) { heading() }) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayText(
                workoutDay.date,
                today,
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            MeasureText(
                measure,
                workoutDay.totalOf(measure),
                unitSystem,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        HorizontalDivider()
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
