package dev.bashforgo.walkingpad.app.ui.statistics.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import kotlin.time.Duration

/** A [duration]: hours and minutes (whole hours alone), else minutes, else seconds. */
fun formatDuration(resources: Resources, duration: Duration): String =
    duration.toComponents { hours, minutes, seconds, _ ->
        when {
            hours > 0 && minutes == 0 ->
                resources.getString(R.string.statistics_duration_whole_hours, hours)

            hours > 0 -> resources.getString(R.string.statistics_duration_hours, hours, minutes)

            minutes > 0 -> resources.getString(R.string.statistics_duration_minutes, minutes)

            else -> resources.getString(R.string.statistics_duration_seconds, seconds)
        }
    }
