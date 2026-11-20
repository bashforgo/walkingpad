package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R

/** Which of the Summary's charts takes a ceiling, named by [nameStringId], in their order. */
enum class ChartKind(@StringRes val nameStringId: Int) {
    DAILY_TOTALS(R.string.statistics_settings_daily_totals),
    HOURLY_TOTALS(R.string.statistics_settings_time_of_day),
    WORKOUT_LENGTH_HISTOGRAM(R.string.statistics_settings_workout_length),
}
