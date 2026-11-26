package dev.bashforgo.walkingpad.app.ui.statistics.summary

import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.HourBoundary
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.WorkoutHourBoundaries
import dev.bashforgo.walkingpad.app.statistics.hourBoundariesOf
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Instant
import kotlin.time.measureTimedValue

private val logger = KotlinLogging.logger {}

/** [period]'s live [workouts], the ones with snapshots, so with hour boundaries to read. */
data class PeriodWorkouts(val period: Period, val workouts: List<Workout>)

/**
 * The hour boundaries of [periodWorkouts] to read, each taken from [lastPeriodHourBoundaries] where
 * it still holds ([WorkoutHourBoundaryReader]). So while a workout is open, an update reads only
 * the hour boundary it just crossed, if any. Whether it reads any is known before the read
 * ([numberOfHourBoundariesToRead]).
 */
class HourBoundaryReader(
    lastPeriodHourBoundaries: PeriodHourBoundaries?,
    private val periodWorkouts: PeriodWorkouts,
) {
    private val workoutHourBoundaryReaders = run {
        val lastWorkoutHourBoundariesByWorkoutId =
            lastPeriodHourBoundaries?.workoutHourBoundaries.orEmpty()
                .associateBy { workoutHourBoundaries -> workoutHourBoundaries.workout.id }
        periodWorkouts.workouts.map { workout ->
            val lastWorkoutHourBoundaries = lastWorkoutHourBoundariesByWorkoutId[workout.id]
            WorkoutHourBoundaryReader(workout, lastWorkoutHourBoundaries)
        }
    }

    val numberOfHourBoundariesToRead: Int =
        workoutHourBoundaryReaders.sumOf(WorkoutHourBoundaryReader::numberOfHourBoundariesToRead)

    /**
     * Returns the hour boundaries of [periodWorkouts], the ones not taken from the last read, read
     * from [queries] in one transaction; no transaction with nothing to read.
     */
    fun read(queries: HistoryQueries): PeriodHourBoundaries {
        val workoutHourBoundaries = if (numberOfHourBoundariesToRead == 0) {
            workoutHourBoundariesOf(queries)
        } else {
            val (readWorkoutHourBoundaries, elapsed) = measureTimedValue {
                queries.transactionWithResult { workoutHourBoundariesOf(queries) }
            }
            logger.debug {
                "Hour boundaries of ${periodWorkouts.workouts.size} workouts, " +
                    "$numberOfHourBoundariesToRead hour boundaries read, in $elapsed"
            }
            readWorkoutHourBoundaries
        }
        return PeriodHourBoundaries(periodWorkouts.period, workoutHourBoundaries)
    }

    private fun workoutHourBoundariesOf(queries: HistoryQueries): List<WorkoutHourBoundaries> =
        workoutHourBoundaryReaders.map { workoutHourBoundaryReader ->
            workoutHourBoundaryReader.read(queries)
        }
}

/**
 * [workout]'s hour boundaries ([hourBoundariesOf]), each taken from [lastWorkoutHourBoundaries],
 * the last read of the same workout, where it still holds. An hour boundary's snapshot before it
 * holds while the workout's snapshots before it stay the same: a snapshot is stored when it's
 * taken, after every hour boundary already passed, and only a split moves snapshots, off the open
 * workout, which it ends. So the last read holds while the workout is ended, or open, as it was.
 *
 * shortcut: the phone's clock set back mid-workout stores snapshots before an hour boundary
 * already read, which keeps its old snapshot until the workout ends; read the open workout's again
 * on a clock change if that ever shows.
 */
private class WorkoutHourBoundaryReader(
    private val workout: Workout,
    lastWorkoutHourBoundaries: WorkoutHourBoundaries?,
) {
    private val hourBoundaryInstants: List<Instant> = hourBoundariesOf(workout)

    private val reusedHourBoundaries: Map<Instant, HourBoundary> = lastWorkoutHourBoundaries
        ?.takeIf { last -> last.workout.isEnded == workout.isEnded }
        ?.hourBoundaries
        .orEmpty()
        .associateBy(HourBoundary::at)

    val numberOfHourBoundariesToRead: Int =
        hourBoundaryInstants.count { at -> at !in reusedHourBoundaries }

    /**
     * Returns [workout] with its hour boundaries. For each one not taken from the last read, it
     * reads from [queries] the last snapshot before it: one query each, an index seek, so a period
     * reads one per hour a workout crossed, never its other snapshots.
     */
    fun read(queries: HistoryQueries): WorkoutHourBoundaries = WorkoutHourBoundaries(
        workout,
        hourBoundaryInstants.map { at ->
            reusedHourBoundaries[at]
                ?: HourBoundary(at, queries.lastSnapshotBefore(workout.id, at).executeAsOneOrNull())
        },
    )
}
