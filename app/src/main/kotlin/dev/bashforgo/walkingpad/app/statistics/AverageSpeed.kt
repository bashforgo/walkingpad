package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * [workout]'s distance over its walked time, the time counter, which stops while paused; null
 * with no time walked.
 */
fun averageSpeedOf(workout: Workout): Speed? {
    if (workout.time == Duration.ZERO) return null
    val kilometers = workout.distance.valueIn(UnitSystem.METRIC)
    return Speed(kilometers / (workout.time / 1.hours))
}
