package dev.bashforgo.walkingpad.app.ui.statistics.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatDistance

/** The distance of [counters] in [counters]' duration, as [unitDisplay] shows a distance. */
fun formatDistanceInDuration(
    resources: Resources,
    counters: Counters,
    unitDisplay: UnitDisplay,
): String = resources.getString(
    R.string.statistics_distance_in_duration,
    formatDistance(resources, counters.distance, unitDisplay),
    formatDuration(resources, counters.duration),
)
