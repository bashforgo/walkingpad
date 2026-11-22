package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.treadmill.TreadmillInput
import dev.bashforgo.walkingpad.app.treadmill.TreadmillTransition
import dev.bashforgo.walkingpad.app.treadmill.Workout
import dev.bashforgo.walkingpad.app.treadmill.WorkoutState
import dev.bashforgo.walkingpad.app.treadmill.ignoreWrongStepsQuirk
import dev.bashforgo.walkingpad.app.treadmill.isNewWorkout
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.Status
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.Flow

private val logger = KotlinLogging.logger {}

/** Writes every one of [transitions] to [queries], in the phone's time zone at the time. */
internal suspend fun writeTransitions(
    queries: HistoryQueries,
    transitions: Flow<TreadmillTransition>,
) {
    transitions.collect { transition ->
        val now = Clock.System.now().toJavaInstant()
        val zoneOffset = ZoneId.systemDefault().rules.getOffset(now)
        writeHistory(queries, transition, zoneOffset)
    }
}

/**
 * Stores what [transition] adds to the history, in [zoneOffset], in one transaction: its workout,
 * with the segments of the workout it ended, and, for a status received, a snapshot of it when
 * [shouldWriteSnapshot]. Everything stored follows from the transition alone, so it also holds
 * across a restart.
 */
internal fun writeHistory(
    queries: HistoryQueries,
    transition: TreadmillTransition,
    zoneOffset: ZoneOffset,
) = queries.transaction {
    val workoutId = writeWorkout(queries, transition.workoutStates, zoneOffset)
    val input = transition.input as? TreadmillInput.StatusReceived ?: return@transaction
    val countedStatus =
        ignoreWrongStepsQuirk(Consecutive(transition.previous.liveStatus, input.status))
    val lastSnapshot = queries.lastSnapshot().executeAsOneOrNull()
    if (shouldWriteSnapshot(lastSnapshot, input.status, workoutId, input.at)) {
        val propertyValues = transition.current.propertyValues
        insertSnapshot(queries, countedStatus, propertyValues, workoutId, input.at)
    }
}

/**
 * Stores the current of [workoutStates]' workout and returns its row's ID, null with none. A new
 * workout ([isNewWorkout]) ends the open row first, and stores its segments once a split has
 * moved the new workout's snapshots off it.
 */
private fun writeWorkout(
    queries: HistoryQueries,
    workoutStates: Consecutive<WorkoutState>,
    zoneOffset: ZoneOffset,
): Long? {
    val workouts = workoutStates.map(WorkoutState::workout)
    val workout = workouts.current
    val openWorkout = queries.openWorkout().executeAsOneOrNull()
    val isNewWorkout = workouts.isNewWorkout
    val isSplit = isNewWorkout && workoutStates.previous is WorkoutState.Unconfirmed
    val endedWorkoutId = openWorkout?.id?.takeIf { isNewWorkout }
    if (endedWorkoutId != null) endWorkout(queries, endedWorkoutId, workouts.previous)
    val workoutId = when {
        workout == null -> null
        openWorkout == null -> startWorkout(queries, workout, zoneOffset)
        isSplit -> splitWorkout(queries, openWorkout.id, workout, zoneOffset)
        isNewWorkout -> startWorkout(queries, workout, zoneOffset)
        else -> updateOpenWorkout(queries, openWorkout.id, workouts)
    }
    if (endedWorkoutId != null) writeSegments(queries, endedWorkoutId)
    return workoutId
}

/** Ends the open row [workoutId], with [ended]'s totals as last held, when known. */
private fun endWorkout(queries: HistoryQueries, workoutId: Long, ended: Workout?) {
    ended?.let { workout -> updateWorkout(queries, workoutId, workout) }
    queries.endWorkout(workoutId)
    logger.info { "Workout $workoutId ended: ${ended ?: "totals as stored"}" }
}

/**
 * Starts [workout], the new workout a split found, and moves the snapshots written to the held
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

/** Writes the current of [workouts] to the open row [workoutId] when it changed. */
private fun updateOpenWorkout(
    queries: HistoryQueries,
    workoutId: Long,
    workouts: Consecutive<Workout?>,
): Long {
    val workout = workouts.current
    if (workout != null && workout != workouts.previous) updateWorkout(queries, workoutId, workout)
    return workoutId
}

/** Stores [workout] as the open row; returns its ID. */
private fun startWorkout(queries: HistoryQueries, workout: Workout, zoneOffset: ZoneOffset): Long =
    queries.insertLiveWorkout(
        clientRecordId = Uuid.random(),
        startedAt = workout.startedAt,
        zoneOffset = zoneOffset,
        lastCountedAt = workout.lastCountedAt,
        duration = workout.duration,
        distance = workout.distance,
        numberOfSteps = workout.numberOfSteps,
        calories = workout.calories,
        recordId = workout.recordId,
    ).executeAsOne().also { workoutId -> logger.info { "Workout $workoutId started: $workout" } }

private fun updateWorkout(queries: HistoryQueries, workoutId: Long, workout: Workout) {
    queries.updateWorkout(
        lastCountedAt = workout.lastCountedAt,
        duration = workout.duration,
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
    val isOtherSpeed = Speed.fromTreadmillSpeed(status.speed) != lastSnapshot.speed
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
        speed = Speed.fromTreadmillSpeed(status.speed),
        mode = status.mode,
        errorCode = status.errorCode,
        duration = status.duration,
        distance = Distance.fromTreadmillDistance(status.distance),
        numberOfSteps = status.numberOfSteps,
        voltage = propertyValues?.get(Property.VOLTAGE),
        electricCurrent = propertyValues?.get(Property.ELECTRIC_CURRENT),
    )
}
