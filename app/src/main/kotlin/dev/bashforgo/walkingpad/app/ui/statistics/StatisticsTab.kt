package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R

/** The statistics' tabs, in order. A planned one is disabled until it has content. */
enum class StatisticsTab(@field:StringRes val title: Int, val isEnabled: Boolean) {
    WORKOUTS(R.string.statistics_workouts, isEnabled = true),
    SUMMARY(R.string.statistics_summary, isEnabled = false),
    TRENDS(R.string.statistics_trends, isEnabled = false),
}
