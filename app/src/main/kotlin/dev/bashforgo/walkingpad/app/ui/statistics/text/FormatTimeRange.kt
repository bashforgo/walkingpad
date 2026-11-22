package dev.bashforgo.walkingpad.app.ui.statistics.text

import android.content.Context
import dev.bashforgo.walkingpad.app.R
import java.time.LocalTime

/**
 * [start] to [end] as times of day, as [formatTimeOfDay] formats each, for strings: a workout's or
 * a bout's.
 */
fun formatTimeRange(context: Context, start: LocalTime, end: LocalTime): String = context.getString(
    R.string.statistics_time_range,
    formatTimeOfDay(context, start),
    formatTimeOfDay(context, end),
)
