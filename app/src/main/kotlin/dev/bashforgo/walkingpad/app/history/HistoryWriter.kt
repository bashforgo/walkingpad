package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.HistoryQueries
import dev.bashforgo.walkingpad.app.history.Snapshot
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.treadmill.WorkoutState
import dev.bashforgo.walkingpad.app.treadmill.withRightSteps
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.Status
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.ZoneOffset
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.runningFold

private val logger = KotlinLogging.logger {}

/** The treadmill's state, [current], right after [previous]: one step to write. */
internal data class TreadmillStateChange(val previous: TreadmillState, val current: TreadmillState)

/**
 * Every change of [states], and its value again at each of [statuses]: a state flow drops a
 * value equal to the last, so a pause's alike statuses would bring no snapshot. The first is the
 * state at collection, after itself.
 */
internal fun treadmillStateChanges(
    states: StateFlow<TreadmillState>,
    statuses: Flow<Status>,
): Flow<TreadmillStateChange> = merge(states, statuses.map { states.value })
    .runningFold<TreadmillState, TreadmillStateChange?>(null) { change, treadmillState ->
        TreadmillStateChange(change?.current ?: treadmillState, treadmillState)
    }
    .filterNotNull()

/**
 * Writes what [current], the treadmill's state right after [previous], adds to the history, at
 * [at] in [zoneOffset], in one transaction: its workout, and a snapshot of its status when
 * [shouldWriteSnapshot]. Every write follows from the two states alone, so it also holds across a
 * restart.
 */
internal fun writeHistory(
    queries: HistoryQueries,
    previous: TreadmillState,
    current: TreadmillState,
    at: Instant,
    zoneOffset: ZoneOffset,
) = queries.transaction {
    val workoutId = writeWorkout(queries, previous.workoutState, current.workoutState, zoneOffset)
    val status = current.status
    if (current.isStale || status == null) return@transaction
    val previousStatus = if (previous.isStale) null else previous.status
    val countedStatus = withRightSteps(previousStatus, status)
    val lastSnapshot = queries.lastSnapshot().executeAsOneOrNull()
    if (shouldWriteSnapshot(lastSnapshot, status, workoutId, at)) {
        insertSnapshot(queries, countedStatus, current.propertyValues, workoutId, at)
    }
}

/**
 * Writes [workoutState]'s workout, after [previous], and returns its row's ID, null with none. A
 * new workout (another start than [previous]'s) ends the open row first.
 */
private fun writeWorkout(
    queries: HistoryQueries,
    previous: WorkoutState,
    workoutState: WorkoutState,
    zoneOffset: ZoneOffset,
): Long? {
    val previousWorkout = previous.workout
    val workout = workoutState.workout
    val openWorkout = queries.openWorkout().executeAsOneOrNull()
    val isNewWorkout = workout?.startedAt != previousWorkout?.startedAt
    val isSplit = isNewWorkout && previous is WorkoutState.Unconfirmed
    if (openWorkout != null && isNewWorkout) endWorkout(queries, openWorkout.id, previousWorkout)
    return when {
        workout == null -> null
        openWorkout == null -> startWorkout(queries, workout, zoneOffset)
        isSplit -> splitWorkout(queries, openWorkout.id, workout, zoneOffset)
        isNewWorkout -> startWorkout(queries, workout, zoneOffset)
        else -> updateOpenWorkout(queries, openWorkout.id, previousWorkout, workout)
    }
}

/** Ends the open row [workoutId], with [ended]'s totals as last held, when known. */
private fun endWorkout(queries: HistoryQueries, workoutId: Long, ended: Workout?) {
    ended?.let { workout -> updateWorkout(queries, workoutId, workout) }
    queries.endWorkout(workoutId)
    logger.info { "Workout $workoutId ended: ${ended ?: "totals as stored"}" }
}

/**
 * Starts [workout], the new walk a split found, and moves the snapshots written to the held
 * workout's row, [heldWorkoutId], since its start to its own row; returns that row's ID.
 */
private fun splitWorkout(
    queries: HistoryQueries,
    heldWorkoutId: Long,
    workout: Workout,
    zoneOffset: ZoneOffset,
): Long = startWorkout(queries, workout, zoneOffset).also { workoutId ->
    val numberOfSnapshots = queries.moveSnapshots(
        toWorkoutId = workoutId,
        fromWorkoutId = heldWorkoutId,
        since = workout.startedAt,
    ).value
    logger.info {
        "Workout $workoutId split from $heldWorkoutId: $numberOfSnapshots snapshots moved"
    }
}

/** Writes [workout] to the open row [workoutId] when it changed since [previousWorkout]. */
private fun updateOpenWorkout(
    queries: HistoryQueries,
    workoutId: Long,
    previousWorkout: Workout?,
    workout: Workout,
): Long {
    if (workout != previousWorkout) updateWorkout(queries, workoutId, workout)
    return workoutId
}

/** Stores [workout] as the open row; returns its ID. */
private fun startWorkout(queries: HistoryQueries, workout: Workout, zoneOffset: ZoneOffset): Long =
    queries.insertLiveWorkout(
        clientRecordId = Uuid.random(),
        startedAt = workout.startedAt,
        zoneOffset = zoneOffset,
        lastCountedAt = workout.lastCountedAt,
        time = workout.time,
        distance = workout.distance,
        numberOfSteps = workout.numberOfSteps,
        calories = workout.calories,
        recordId = workout.recordId,
    ).executeAsOne().also { workoutId -> logger.info { "Workout $workoutId started: $workout" } }

private fun updateWorkout(queries: HistoryQueries, workoutId: Long, workout: Workout) {
    queries.updateWorkout(
        lastCountedAt = workout.lastCountedAt,
        time = workout.time,
        distance = workout.distance,
        numberOfSteps = workout.numberOfSteps,
        calories = workout.calories,
        recordId = workout.recordId,
        id = workoutId,
    )
}

/** How often a workout's status is written while nothing else changes. */
internal val SNAPSHOT_INTERVAL: Duration = 10.seconds

/**
 * Whether [status], at [at] in the workout with [workoutId] (null outside one), gets a snapshot
 * after [lastSnapshot]: when the workout changes (one starts or ends), the speed, belt state, mode
 * or error changes, or, during a workout, [SNAPSHOT_INTERVAL] has passed. Also when the phone's
 * clock went back, so a jump never holds the snapshots off.
 */
internal fun shouldWriteSnapshot(
    lastSnapshot: Snapshot?,
    status: Status,
    workoutId: Long?,
    at: Instant,
): Boolean {
    if (lastSnapshot == null) return true
    val isOtherWorkout = workoutId != lastSnapshot.workoutId
    val isOtherSpeed = status.speed != lastSnapshot.speed
    val isOtherBeltState = status.beltState != lastSnapshot.beltState
    val isOtherMode = status.mode != lastSnapshot.mode
    val isOtherError = status.errorCode != lastSnapshot.errorCode
    val hasStatusChanged = isOtherSpeed || isOtherBeltState || isOtherMode || isOtherError
    val sinceLastSnapshot = at - lastSnapshot.at
    val isDue = workoutId != null && sinceLastSnapshot !in Duration.ZERO..<SNAPSHOT_INTERVAL
    return isOtherWorkout || hasStatusChanged || isDue
}

private fun insertSnapshot(
    queries: HistoryQueries,
    status: Status,
    propertyValues: PropertyValues?,
    workoutId: Long?,
    at: Instant,
) {
    queries.insertSnapshot(
        workoutId = workoutId,
        at = at,
        beltState = status.beltState,
        speed = status.speed,
        mode = status.mode,
        errorCode = status.errorCode,
        time = status.time,
        distance = status.distance,
        numberOfSteps = status.numberOfSteps,
        voltage = propertyValues?.get(Property.VOLTAGE),
        electricCurrent = propertyValues?.get(Property.ELECTRIC_CURRENT),
    )
}
