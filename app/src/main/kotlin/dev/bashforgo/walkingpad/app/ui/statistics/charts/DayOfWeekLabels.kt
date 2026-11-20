package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import java.time.DayOfWeek
import java.time.format.TextStyle

/**
 * The narrow name of each of [daysOfWeek] (the first letter in English), each centered on its
 * column of a [LevelGrid] as wide as the layout, as [HourLabels] are under the heat strip.
 */
@Composable
fun DayOfWeekLabels(daysOfWeek: List<DayOfWeek>, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
        daysOfWeek.forEach { dayOfWeek ->
            Text(
                dayOfWeek.getDisplayName(TextStyle.NARROW_STANDALONE, locale),
                Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun DayOfWeekLabelsPreview() = Theme {
    Surface { DayOfWeekLabels(DayOfWeek.entries, Modifier.fillMaxWidth()) }
}
