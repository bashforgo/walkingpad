package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout
import java.time.temporal.ChronoUnit
import kotlin.time.Instant
import kotlin.time.toKotlinInstant

/**
 * The start of a local hour inside a workout, [at], with the workout's last snapshot before it,
 * [snapshotBefore], null with none: its counters are where the workout stood as the hour began.
 */
data class HourBoundary(val at: Instant, val snapshotBefore: Snapshot?)

/** [workout] with each [HourBoundary] inside it, at [hourBoundariesOf]. */
data class WorkoutHourBoundaries(val workout: Workout, val hourBoundaries: List<HourBoundary>)

/**
 * The start of each local hour after [workout]'s start up to its end, at the zone offset it started
 * in: none for a workout inside one hour. shortcut: one per hour of the span, so a phone clock
 * jumping forward by days mid-workout makes a query per hour of the jump; cap it if one shows.
 */
fun hourBoundariesOf(workout: Workout): List<Instant> {
    val firstHourBoundary = localStartOf(workout).truncatedTo(ChronoUnit.HOURS).plusHours(1)
    return generateSequence(firstHourBoundary) { hourBoundary -> hourBoundary.plusHours(1) }
        .map { hourBoundary -> hourBoundary.toInstant(workout.zoneOffset).toKotlinInstant() }
        .takeWhile { hourBoundary -> hourBoundary <= workout.lastCountedAt }
        .toList()
}
