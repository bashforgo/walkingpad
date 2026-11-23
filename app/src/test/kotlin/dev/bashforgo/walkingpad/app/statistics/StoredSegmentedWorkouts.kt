package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.Counters
import dev.bashforgo.walkingpad.app.history.Segment
import dev.bashforgo.walkingpad.app.history.database.SegmentKind
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.time.Duration

/**
 * [workouts] with stored segments that make the [pausedDurations] and [bouts] by workout id, none
 * open: [storedSegmentsOf] each.
 */
fun storedSegmentedWorkouts(
    workouts: List<Workout>,
    pausedDurations: Map<Long, Duration> = emptyMap(),
    bouts: Map<Long, List<Bout>> = emptyMap(),
) = SegmentedWorkouts(
    workouts,
    workouts
        .associate { workout ->
            val segments =
                storedSegmentsOf(workout, bouts[workout.id].orEmpty(), pausedDurations[workout.id])
            workout.id to segments
        }
        .filterValues(List<Segment>::isNotEmpty),
    openSegmentedWorkout = null,
)

/**
 * Returns [workout]'s segments that make its [bouts] and [pausedDuration]: each bout a running
 * segment, after a gap with no speed that breaks it from the one before, then a pause of
 * [pausedDuration], if any, at the last bout's end.
 */
private fun storedSegmentsOf(
    workout: Workout,
    bouts: List<Bout>,
    pausedDuration: Duration?,
): List<Segment> {
    val segmentsOfBouts = bouts.flatMapIndexed { index, bout ->
        val running =
            Segment(SegmentKind.RUNNING, Speed(4.0), bout.startedAt, bout.endedAt, bout.counters)
        val boutBefore = bouts.getOrNull(index - 1) ?: return@flatMapIndexed listOf(running)
        val gap = Segment(
            SegmentKind.GAP,
            speed = null,
            boutBefore.endedAt,
            bout.startedAt,
            Counters.ZERO,
        )
        listOf(gap, running)
    }
    val pauseStartedAt = bouts.lastOrNull()?.endedAt ?: workout.startedAt
    val pause = pausedDuration?.let { duration ->
        Segment(
            SegmentKind.PAUSE,
            speed = null,
            pauseStartedAt,
            pauseStartedAt + duration,
            Counters.ZERO,
        )
    }
    return segmentsOfBouts + listOfNotNull(pause)
}
