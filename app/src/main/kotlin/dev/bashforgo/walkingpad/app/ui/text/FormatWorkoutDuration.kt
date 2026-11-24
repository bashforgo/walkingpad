package dev.bashforgo.walkingpad.app.ui.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import kotlin.time.Duration

/** Formats a workout's [duration] as the panel shows it: hours, minutes and seconds, `0:23:00`. */
fun formatWorkoutDuration(resources: Resources, duration: Duration): String =
    duration.toComponents { hours, minutes, seconds, _ ->
        resources.getString(R.string.treadmill_duration, hours, minutes, seconds)
    }
