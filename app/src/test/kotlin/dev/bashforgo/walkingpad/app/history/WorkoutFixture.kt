package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.workoutRow
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * A workout from the phone's history, its row and its snapshots, in the order they came in;
 * [name] says what it's in the tests for.
 */
data class WorkoutFixture(val name: String, val workout: Workout, val snapshots: List<Snapshot>) {
    val segments: List<Segment> get() = segmentsOf(workout, snapshots)

    /** Names its run in a parameterized test's report. */
    override fun toString(): String = name
}

/**
 * A workout from the phone's history, its times to the second; only what the segments read, the
 * rest a default.
 */
fun workoutFixture(
    name: String,
    startedAt: Instant,
    lastCountedAt: Instant,
    totals: Counters,
    snapshots: List<Snapshot>,
): WorkoutFixture {
    val workout = workoutRow(
        startedAt,
        duration = totals.duration,
        distance = totals.distance,
        numberOfSteps = totals.numberOfSteps,
    ).copy(lastCountedAt = lastCountedAt)
    val workoutSnapshots = snapshots.mapIndexed { index, snapshot ->
        snapshot.copy(id = index.toLong(), workoutId = workout.id)
    }
    return WorkoutFixture(name, workout, workoutSnapshots)
}

/** Counters as stored: [seconds], [meters], [numberOfSteps]. */
fun counters(seconds: Int, meters: Int, numberOfSteps: Int): Counters =
    Counters(seconds.seconds, Distance(meters.toUInt()), numberOfSteps.toUInt())

/** A snapshot, its speed in [tenthsOfKmh] as stored, read as the history's adapter reads it. */
fun snapshot(at: Instant, beltState: BeltState, tenthsOfKmh: Int, counters: Counters): Snapshot =
    snapshotOf(
        at,
        beltState,
        Speed.fromTreadmillSpeed(TreadmillSpeed(tenthsOfKmh.toUInt())),
        counters,
    )

/** A snapshot with only what the segments read set. */
fun snapshotOf(at: Instant, beltState: BeltState, speed: Speed, counters: Counters): Snapshot =
    Snapshot(
        id = 0,
        workoutId = null,
        at = at,
        beltState = beltState,
        speed = speed,
        mode = Mode.MANUAL,
        errorCode = ErrorCode.NONE,
        duration = counters.duration,
        distance = counters.distance,
        numberOfSteps = counters.numberOfSteps,
        voltage = null,
        electricCurrent = null,
    )
