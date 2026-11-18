package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * [period]'s name between ‹ and ›, which show the period before and after where
 * [canShowPrevious] and [canShowNext].
 */
@Composable
fun PeriodSelector(
    period: Period,
    today: LocalDate,
    modifier: Modifier = Modifier,
    canShowPrevious: Boolean = false,
    canShowNext: Boolean = false,
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
) {
    val locale = LocalConfiguration.current.locales[0]
    val text = formatPeriod(LocalResources.current, period, today, locale)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onPreviousClick, enabled = canShowPrevious) {
            Icon(
                painterResource(R.drawable.ic_chevron_left),
                stringResource(R.string.summary_previous),
            )
        }
        Text(
            text,
            Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onNextClick, enabled = canShowNext) {
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                stringResource(R.string.summary_next),
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PeriodSelectorPreview() = Theme {
    Surface {
        PeriodSelector(
            Period.of(PeriodSize.WEEK, previewToday.minusWeeks(1), previewToday, DayOfWeek.MONDAY),
            previewToday,
            canShowPrevious = true,
            canShowNext = true,
        )
    }
}
