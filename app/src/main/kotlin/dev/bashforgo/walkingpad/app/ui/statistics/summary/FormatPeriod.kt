package dev.bashforgo.walkingpad.app.ui.statistics.summary

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatDateRange
import java.time.LocalDate
import java.util.Locale

/**
 * [period]'s name: all time, today, the last 7 or 30 days, yesterday, else its [formatDateRange].
 */
fun formatPeriod(resources: Resources, period: Period, today: LocalDate, locale: Locale): String =
    when (period) {
        Period.AllTime -> resources.getString(R.string.summary_all_time)

        is Period.Recent -> when (period.size) {
            PeriodSize.DAY -> resources.getString(R.string.statistics_today)
            PeriodSize.WEEK -> resources.getString(R.string.summary_last_7_days)
            PeriodSize.MONTH -> resources.getString(R.string.summary_last_30_days)
            PeriodSize.TOTAL -> error("All time isn't recent")
        }

        is Period.Calendar -> {
            val isYesterday =
                period.size == PeriodSize.DAY && period.dateRange.start == today.minusDays(1)
            if (isYesterday) {
                resources.getString(R.string.statistics_yesterday)
            } else {
                formatDateRange(resources, period.dateRange, today, locale)
            }
        }
    }
