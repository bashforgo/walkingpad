package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * [workout]'s distance over its duration, the counter, which stops while paused; null
 * with no duration.
 */
fun averageSpeedOf(workout: Workout): Speed? {
    if (workout.duration == Duration.ZERO) return null
    val kilometers = workout.distance.valueIn(UnitSystem.METRIC)
    return Speed(kilometers / (workout.duration / 1.hours))
}
