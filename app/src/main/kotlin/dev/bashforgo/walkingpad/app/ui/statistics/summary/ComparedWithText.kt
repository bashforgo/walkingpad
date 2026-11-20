package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDateRange
import java.time.LocalDate

/** What the metrics' changes compare with, [dateRange], dim, as [formatDateRange] has it. */
@Composable
fun ComparedWithText(
    dateRange: ClosedRange<LocalDate>,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val formattedDateRange = formatDateRange(LocalResources.current, dateRange, today, locale)
    Text(
        stringResource(R.string.summary_compared_with, formattedDateRange),
        modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}

@PreviewLightDark
@Composable
private fun ComparedWithTextPreview() = Theme {
    Surface {
        ComparedWithText(
            previewToday.minusWeeks(2).plusDays(1)..previewToday.minusWeeks(1),
            previewToday,
        )
    }
}
