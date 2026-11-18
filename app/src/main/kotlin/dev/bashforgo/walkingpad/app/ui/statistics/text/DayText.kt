package dev.bashforgo.walkingpad.app.ui.statistics.text

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import java.time.LocalDate

/** [date] as today, yesterday, or the weekday and date, with the year if not [today]'s. */
@Composable
fun DayText(
    date: LocalDate,
    today: LocalDate,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
) {
    val text = when (date) {
        today -> stringResource(R.string.statistics_today)

        today.minusDays(1) -> stringResource(R.string.statistics_yesterday)

        else -> {
            val skeleton = if (date.year == today.year) "EEEMMMd" else "EEEMMMdy"
            formatLocalized(date, skeleton, LocalConfiguration.current.locales[0])
        }
    }
    Text(text, modifier, style = style)
}

@PreviewLightDark
@Composable
private fun TodayPreview() = Theme {
    Surface { DayText(previewToday, previewToday) }
}

@PreviewLightDark
@Composable
private fun LastYearPreview() = Theme {
    Surface { DayText(previewToday.minusYears(1), previewToday) }
}
