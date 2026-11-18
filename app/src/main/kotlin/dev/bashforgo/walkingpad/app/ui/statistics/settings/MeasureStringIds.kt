package dev.bashforgo.walkingpad.app.ui.statistics.settings

import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Measure

/** Each measure's name as a string ID, in the order the statistics settings offer them. */
val MEASURE_STRING_IDS: Map<Measure, Int> = mapOf(
    Measure.Distance to R.string.statistics_settings_distance,
    Measure.Duration to R.string.statistics_settings_duration,
    Measure.Steps to R.string.statistics_settings_steps,
)
