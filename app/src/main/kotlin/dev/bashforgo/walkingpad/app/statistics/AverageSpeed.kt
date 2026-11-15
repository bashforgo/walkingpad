package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * [distance] over [duration], the counter, which stops while paused; null with no duration.
 */
fun averageSpeedOf(distance: Distance, duration: Duration): Speed? {
    if (duration == Duration.ZERO) return null
    return Speed(distance.kilometers / (duration / 1.hours))
}
