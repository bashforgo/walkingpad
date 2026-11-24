package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.BestBout
import dev.bashforgo.walkingpad.app.statistics.BestWorkout
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewBestBout
import dev.bashforgo.walkingpad.app.ui.preview.previewDials
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkout
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.statistics.bests.BestBoutItem
import dev.bashforgo.walkingpad.app.ui.statistics.bests.BestWorkoutItem
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate

/**
 * The bests as an example, each that's there: [bestWorkout] over [bestBout], days relative to
 * [today], in [unitSystem]; each with the best-of-all indicator where it is, as an example's
 * period is a week, never all time.
 */
@Composable
fun BestsExample(
    bestWorkout: BestWorkout?,
    bestBout: BestBout?,
    today: LocalDate,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge)) {
        bestWorkout?.let { shownBestWorkout ->
            BestWorkoutItem(
                shownBestWorkout.workout,
                shownBestWorkout.dial,
                shownBestWorkout.measure,
                today,
                unitSystem,
                isBestOfAllIndicatorShown = shownBestWorkout.isBestOfAll,
            )
        }
        bestBout?.let { shownBestBout ->
            BestBoutItem(
                shownBestBout.bout,
                shownBestBout.workout,
                shownBestBout.measure,
                unitSystem,
                today = today,
                isBestOfAllIndicatorShown = shownBestBout.isBestOfAll,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun BestsExamplePreview() = Theme {
    Surface {
        val workout = previewSegmentedWorkout.workout
        BestsExample(
            BestWorkout(
                workout,
                Measure.Distance,
                isBestOfAll = true,
                previewDials[workout.id],
                speedTrace = null,
            ),
            BestBout(previewBestBout, workout, Measure.Distance, isBestOfAll = true),
            previewToday,
            UnitSystem.METRIC,
        )
    }
}
