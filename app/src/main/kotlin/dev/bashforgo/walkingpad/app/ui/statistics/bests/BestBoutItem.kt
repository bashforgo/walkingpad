package dev.bashforgo.walkingpad.app.ui.statistics.bests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.localDateTimeOf
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewBestBout
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDistanceInDuration
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatStepsAndSpeed
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatTimeRange
import dev.bashforgo.walkingpad.app.ui.statistics.workouts.ThreeLineListItem
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate

/**
 * [bout], one of [workout]'s, a best by [measure], under a title naming it, with the
 * best-of-all indicator where [isBestOfAllIndicatorShown]. Under it, a [ThreeLineListItem] in the
 * same three lines as [BestWorkoutItem]'s workout: its start and end as times of day, after its
 * day relative to [today] where given, then its distance in its duration, its steps and average
 * speed, in [unitSystem].
 */
@Composable
fun BestBoutItem(
    bout: Bout,
    workout: Workout,
    measure: Measure,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    today: LocalDate? = null,
    isBestOfAllIndicatorShown: Boolean = false,
) {
    val resources = LocalResources.current
    val unitDisplay = UnitDisplay.of(unitSystem)
    val start = localDateTimeOf(bout.startedAt, workout)
    val timeRangeText = formatTimeRange(
        LocalContext.current,
        start.toLocalTime(),
        localDateTimeOf(bout.endedAt, workout).toLocalTime(),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        BestTitle(
            stringResource(bestBoutTitleStringIdOf(measure)),
            Modifier.fillMaxWidth(),
            isBestOfAllIndicatorShown,
        )
        ThreeLineListItem(
            formatDistanceInDuration(resources, bout.counters, unitDisplay),
            formatStepsAndSpeed(resources, bout.counters, unitDisplay),
            overlineContent = {
                if (today == null) {
                    Text(timeRangeText)
                } else {
                    DayAndTimeOverline(start.toLocalDate(), today) { Text(timeRangeText) }
                }
            },
            contentPadding = PaddingValues(),
        )
    }
}

/** The string ID of the title of the best bout by [measure]. */
private fun bestBoutTitleStringIdOf(measure: Measure): Int = when (measure) {
    Measure.Distance -> R.string.statistics_best_bout_distance
    Measure.Duration -> R.string.statistics_best_bout_duration
    Measure.Steps -> R.string.statistics_best_bout_steps
}

@PreviewLightDark
@Composable
private fun BestBoutItemPreview() = Theme {
    Surface {
        BestBoutItem(
            previewBestBout,
            previewWorkouts.first(),
            Measure.Distance,
            UnitSystem.METRIC,
        )
    }
}

@PreviewLightDark
@Composable
private fun BestBoutItemWithDayPreview() = Theme {
    Surface {
        BestBoutItem(
            previewBestBout,
            previewWorkouts.first(),
            Measure.Distance,
            UnitSystem.METRIC,
            today = previewToday,
            isBestOfAllIndicatorShown = true,
        )
    }
}
