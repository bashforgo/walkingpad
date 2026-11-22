package dev.bashforgo.walkingpad.app.ui.statistics.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.averageSpeedOf
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.text.TimeOfDayText
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDuration
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * One [workout], under [overlineContent], by default its start time: its distance in its
 * duration, its steps and average speed in [unitSystem], with its glyph, still a placeholder;
 * inset by [contentPadding], read by TalkBack as one. Material's three-line `ListItem`'s look
 * and text, built here as it takes no inset.
 */
@Composable
fun WorkoutListItem(
    workout: Workout,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = WorkoutListItemDefaults.ContentPadding,
    overlineContent: @Composable () -> Unit = {
        TimeOfDayText(localStartOf(workout).toLocalTime())
    },
) {
    val resources = LocalResources.current
    val unitDisplay = UnitDisplay.of(unitSystem)
    val headlineText = stringResource(
        R.string.statistics_distance_in_duration,
        formatDistance(resources, workout.distance, unitDisplay),
        formatDuration(resources, workout.duration),
    )
    val numberOfSteps = workout.numberOfSteps.toInt()
    val stepsText =
        pluralStringResource(R.plurals.statistics_steps, numberOfSteps, numberOfSteps)
    val averageSpeed = averageSpeedOf(workout.distance, workout.duration)
    val supportingText = if (averageSpeed == null) {
        stepsText
    } else {
        val averageSpeedText = formatSpeed(resources, averageSpeed, unitDisplay)
        stringResource(R.string.statistics_steps_and_speed, stepsText, averageSpeedText)
    }
    val colors = ListItemDefaults.colors()
    Row(
        modifier
            .semantics(mergeDescendants = true) {}
            .fillMaxWidth()
            .padding(contentPadding),
    ) {
        Column(Modifier.weight(1f)) {
            CompositionLocalProvider(LocalContentColor provides colors.overlineColor) {
                ProvideTextStyle(MaterialTheme.typography.labelSmall, overlineContent)
            }
            Text(
                headlineText,
                color = colors.headlineColor,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                supportingText,
                color = colors.supportingTextColor,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Box(
            Modifier
                .padding(start = Spacing.Large)
                .size(GLYPH_SIZE)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.statistics_glyph_placeholder),
                color = colors.headlineColor,
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

private val GLYPH_SIZE = 56.dp

object WorkoutListItemDefaults {
    /** A list's edges, and room between items. */
    val ContentPadding = PaddingValues(Spacing.Large)
}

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
