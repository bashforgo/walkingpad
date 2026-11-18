package dev.bashforgo.walkingpad.app.ui.statistics.summary

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatLocalized
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * [dateRange] in [locale]: the weekday and date of one day, the name of a whole calendar month,
 * else the first and last date; each with the year if not [today]'s.
 */
fun formatDateRange(
    resources: Resources,
    dateRange: ClosedRange<LocalDate>,
    today: LocalDate,
    locale: Locale,
): String {
    val first = dateRange.start
    val last = dateRange.endInclusive
    val isThisYear = first.year == today.year && last.year == today.year
    val isOneDay = first == last
    val lastOfMonth = first.with(TemporalAdjusters.lastDayOfMonth())
    val isWholeMonth = first.dayOfMonth == 1 && last == lastOfMonth
    return when {
        isOneDay -> formatLocalized(first, if (isThisYear) "EEEMMMd" else "EEEMMMdy", locale)

        isWholeMonth -> formatLocalized(first, if (isThisYear) "MMMM" else "MMMMy", locale)

        else -> {
            val skeleton = if (isThisYear) "MMMd" else "MMMdy"
            resources.getString(
                R.string.summary_date_range,
                formatLocalized(first, skeleton, locale),
                formatLocalized(last, skeleton, locale),
            )
        }
    }
}
