package dev.bashforgo.walkingpad.app.ui.statistics.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.text.TimeOfDayText
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDistanceInDuration
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatStepsAndSpeed
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * One [workout], under [overlineContent], by default its start time: its distance in its
 * duration, its steps and average speed in [unitSystem], with its glyph, still a placeholder; a
 * [ThreeLineListItem] inset by [contentPadding].
 */
@Composable
fun WorkoutListItem(
    workout: Workout,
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
    ) {
        Box(
            Modifier
                .size(GLYPH_SIZE)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.statistics_glyph_placeholder),
                color = ListItemDefaults.colors().headlineColor,
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

private val GLYPH_SIZE = 56.dp

@PreviewLightDark
@Composable
private fun WorkoutListItemPreview() = Theme {
    Surface { WorkoutListItem(previewWorkouts.first(), UnitSystem.METRIC) }
}

@PreviewLightDark
@Composable
private fun ImperialPreview() = Theme {
    Surface { WorkoutListItem(previewWorkouts.first(), UnitSystem.IMPERIAL) }
}
