package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.time.Instant
import kotlin.time.toJavaInstant

/** The [workouts] that started on [date], a local day, in the order given. */
data class WorkoutDay(val date: LocalDate, val workouts: List<Workout>) {
    /** The day's total of [measure]. */
    fun totalOf(measure: Measure): Amount = Amount(measure, workouts.sumOf(measure::of))
}

/** [workouts] by the local day each started on, in the order given. */
fun workoutDays(workouts: List<Workout>): List<WorkoutDay> = workouts
    .groupBy(::localDateOf)
    .map { (date, workoutsOnDate) -> WorkoutDay(date, workoutsOnDate) }

/** When [workout] started, at the zone offset it started in. */
fun localStartOf(workout: Workout): LocalDateTime = localDateTimeOf(workout.startedAt, workout)

/**
 * [at], a time inside [workout] (its last count, a bout's start or end), at the zone offset
 * the workout started in, so every time of a workout is in that one offset.
 */
fun localDateTimeOf(at: Instant, workout: Workout): LocalDateTime =
    LocalDateTime.ofInstant(at.toJavaInstant(), workout.zoneOffset)

/** The local day [workout] started on, at the zone offset it started in. */
fun localDateOf(workout: Workout): LocalDate = localStartOf(workout).toLocalDate()
