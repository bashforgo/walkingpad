package dev.bashforgo.walkingpad.app.ui.statistics

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import kotlin.time.Duration

/** A walked [time]: hours and minutes (whole hours alone), else minutes, else seconds. */
fun walkedTimeText(resources: Resources, time: Duration): String =
    time.toComponents { hours, minutes, seconds, _ ->
        when {
            hours > 0 && minutes == 0 ->
                resources.getString(R.string.statistics_time_whole_hours, hours)

            hours > 0 -> resources.getString(R.string.statistics_time_hours, hours, minutes)

            minutes > 0 -> resources.getString(R.string.statistics_time_minutes, minutes)

            else -> resources.getString(R.string.statistics_time_seconds, seconds)
        }
    }
