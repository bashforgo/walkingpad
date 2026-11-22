package dev.bashforgo.walkingpad.app.ui.statistics.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Amount
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.localDateTimeOf
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewBestBout
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.text.MeasureText
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDuration
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatTimeRange
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * [bout], [workout]'s best by [measure], under a heading naming it: its amount of [measure],
 * then its start and end as times of day, and its distance in its duration, in [unitSystem].
 */
@Composable
fun BestBoutItem(
    bout: Bout,
    workout: Workout,
    measure: Measure,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val timeRangeText = formatTimeRange(
        LocalContext.current,
        localDateTimeOf(bout.startedAt, workout).toLocalTime(),
        localDateTimeOf(bout.endedAt, workout).toLocalTime(),
    )
    val distanceInDurationText = stringResource(
        R.string.statistics_distance_in_duration,
        formatDistance(resources, bout.counters.distance, UnitDisplay.of(unitSystem)),
        formatDuration(resources, bout.counters.duration),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            stringResource(bestBoutTitleStringIdOf(measure)),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        MeasureText(
            Amount(measure, measure.of(bout.counters)),
            unitSystem,
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            timeRangeText,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            distanceInDurationText,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** The string ID of the title of the best bout by [measure]. */
private fun bestBoutTitleStringIdOf(measure: Measure): Int = when (measure) {
    Measure.Distance -> R.string.workout_best_bout_distance
    Measure.Duration -> R.string.workout_best_bout_duration
    Measure.Steps -> R.string.workout_best_bout_steps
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
