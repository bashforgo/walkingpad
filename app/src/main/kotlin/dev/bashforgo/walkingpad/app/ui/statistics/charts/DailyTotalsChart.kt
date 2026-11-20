package dev.bashforgo.walkingpad.app.ui.statistics.charts

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.Streak
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewDailyTotalsOf
import dev.bashforgo.walkingpad.app.ui.preview.previewToday
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDateRange
import java.time.LocalDate
import java.util.Locale

/**
 * [dailyTotals] under their title as a heatmap laid out by their [DailyTotals.layout]: a
 * [WeekHeatmap], a [MonthHeatmap] or an [AllTimeHeatmap]. Then, dim, the workout days and the
 * streaks, which TalkBack reads instead of the cells. A tap on a day of a week or a month gives
 * [onDateClick] its date; all time's cells take no taps.
 */
@Composable
fun DailyTotalsChart(
    dailyTotals: DailyTotals,
    today: LocalDate,
    modifier: Modifier = Modifier,
    onDateClick: (LocalDate) -> Unit = {},
) {
    val resources = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    Labeled(stringResource(R.string.summary_daily_totals), modifier) {
        val heatmapModifier = Modifier.fillMaxWidth().clearAndSetSemantics {}
        when (dailyTotals.layout) {
            DailyTotals.Layout.WEEK -> WeekHeatmap(dailyTotals, heatmapModifier, onDateClick)
            DailyTotals.Layout.MONTH -> MonthHeatmap(dailyTotals, heatmapModifier, onDateClick)
            DailyTotals.Layout.ALL_TIME -> AllTimeHeatmap(dailyTotals, heatmapModifier)
        }
        Text(
            formatDailyTotals(resources, dailyTotals, today, locale),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

/**
 * How many of [dailyTotals]' days are workout days, then the period's streaks: the longest, called
 * current where it's the current one, and the current one where it's another.
 */
private fun formatDailyTotals(
    resources: Resources,
    dailyTotals: DailyTotals,
    today: LocalDate,
    locale: Locale,
): String {
    val numberOfDays = dailyTotals.dates.size
    val formattedWorkoutDays = resources.getQuantityString(
        R.plurals.summary_workout_days,
        numberOfDays,
        dailyTotals.numberOfWorkoutDays,
        numberOfDays,
    )
    val streaks = dailyTotals.streaks ?: return formattedWorkoutDays

    fun formatStreak(@PluralsRes streakStringId: Int, streak: Streak) = resources.getQuantityString(
        streakStringId,
        streak.numberOfDays,
        streak.numberOfDays,
        formatDateRange(resources, streak.dateRange, today, locale),
    )

    val formattedStreaks = when (val current = streaks.current) {
        streaks.longest -> listOf(formatStreak(R.plurals.summary_current_streak, streaks.longest))

        null -> listOf(formatStreak(R.plurals.summary_longest_streak, streaks.longest))

        else -> listOf(
            formatStreak(R.plurals.summary_longest_streak, streaks.longest),
            formatStreak(R.plurals.summary_current_streak, current),
        )
    }
    return (listOf(formattedWorkoutDays) + formattedStreaks).joinToString(" ")
}

@PreviewLightDark
@Composable
private fun WeekPreview() = Theme {
    Surface { DailyTotalsChart(previewDailyTotalsOf(PeriodSize.WEEK), previewToday) }
}

@PreviewLightDark
@Composable
private fun MonthPreview() = Theme {
    Surface { DailyTotalsChart(previewDailyTotalsOf(PeriodSize.MONTH), previewToday) }
}

@PreviewLightDark
@Composable
private fun AllTimePreview() = Theme {
    Surface { DailyTotalsChart(previewDailyTotalsOf(PeriodSize.TOTAL), previewToday) }
}
