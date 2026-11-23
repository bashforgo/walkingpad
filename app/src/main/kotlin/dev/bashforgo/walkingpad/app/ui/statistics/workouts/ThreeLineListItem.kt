package dev.bashforgo.walkingpad.app.ui.statistics.workouts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.ui.statistics.text.TimeOfDayText
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDistanceInDuration
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatStepsAndSpeed
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * A three-line list item, built from its parts, as Material's `ListItem` takes no inset:
 * [overlineContent] over [headlineText] over [supportingText], with [trailingContent] beside
 * them where given; inset by [contentPadding], read by TalkBack as one. A workout's list item and
 * a best bout's.
 */
@Composable
fun ThreeLineListItem(
    headlineText: String,
    supportingText: String,
    overlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = ThreeLineListItemDefaults.ContentPadding,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = ListItemDefaults.colors()
    Row(
        modifier
            .semantics(mergeDescendants = true) {}
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Large),
        verticalAlignment = Alignment.CenterVertically,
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
        trailingContent?.invoke()
    }
}

object ThreeLineListItemDefaults {
    /** A list's edges, and room between items. */
    val ContentPadding = PaddingValues(Spacing.Large)
}

@PreviewLightDark
@Composable
private fun ThreeLineListItemPreview() = Theme {
    Surface {
        val resources = LocalResources.current
        val unitDisplay = UnitDisplay.of(UnitSystem.METRIC)
        val workout = previewWorkouts.first()
        val counters = Counters.fromWorkout(workout)
        ThreeLineListItem(
            formatDistanceInDuration(resources, counters, unitDisplay),
            formatStepsAndSpeed(resources, counters, unitDisplay),
            overlineContent = { TimeOfDayText(localStartOf(workout).toLocalTime()) },
        )
    }
}
