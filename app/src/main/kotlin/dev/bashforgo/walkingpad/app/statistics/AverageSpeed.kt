package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * [distance] over [duration], the counter, which stops while paused; null with no duration.
 */
fun averageSpeedOf(distance: Distance, duration: Duration): Speed? {
    if (duration == Duration.ZERO) return null
    val kilometers = distance.valueIn(UnitSystem.METRIC)
    return Speed(kilometers / (duration / 1.hours))
}
