package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.generic.Loadable
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewHourlyTotals
import dev.bashforgo.walkingpad.app.ui.statistics.charts.HourlyTotalsChart
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * An example of what a setting changes, [content] inset by [contentPadding] on
 * `surfaceContainerLow`, set apart from the setting's own title and controls; no outline. The
 * lowest container shade that still shows against the surface: `surfaceContainerLowest` barely
 * does, and a higher one dims the hourly totals' first shade (`surfaceContainerHighest`) further.
 */
@Composable
fun SettingExample(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = SettingExampleDefaults.ContentPadding,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Box(Modifier.padding(contentPadding)) { content() }
    }
}

object SettingExampleDefaults {
    /** Room around the example inside its shade. */
    val ContentPadding = PaddingValues(Spacing.Large)
}

@PreviewLightDark
@Composable
private fun SettingExamplePreview() = Theme {
    Surface {
        SettingExample {
            HourlyTotalsChart(Loadable.Loaded(previewHourlyTotals), UnitSystem.METRIC)
        }
    }
}
