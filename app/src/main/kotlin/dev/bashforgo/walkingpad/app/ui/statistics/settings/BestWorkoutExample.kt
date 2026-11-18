package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.BestWorkout
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.summary.BestWorkoutItem
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate

/**
 * [bestWorkout], its day relative to [today], in [unitSystem]; the best-of-all indicator where it
 * is, as an example's period is a week, never all time.
 */
@Composable
fun BestWorkoutExample(
    bestWorkout: BestWorkout,
    today: LocalDate,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    BestWorkoutItem(
        bestWorkout.workout,
        bestWorkout.measure,
        today,
        unitSystem,
        modifier,
        isBestOfAllIndicatorShown = bestWorkout.isBestOfAll,
    )
}

@PreviewLightDark
@Composable
private fun BestWorkoutExamplePreview() = Theme {
    Surface {
        BestWorkoutExample(
            BestWorkout(previewWorkouts.first(), Measure.Distance, isBestOfAll = true),
            previewToday,
            UnitSystem.METRIC,
        )
    }
}
