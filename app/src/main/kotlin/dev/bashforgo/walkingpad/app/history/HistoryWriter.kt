package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.history.database.Workout as WorkoutRow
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

private val logger = KotlinLogging.logger {}

/**
 * Stores every one of [transitions] in [queries], in the phone's time zone at the time. After each
 * one's transaction has committed, so a transaction rolled back never shows, it publishes the
 * [storedOpenWorkout] and takes the [historyRevision] to the next one. Once the restore has set the
 * stored open workout, this is its one writer, so it needs no lock; the history revision's other
 * writers change only the ended workouts' generation, and `update` keeps each change.
 */
suspend fun writeTransitions(
    queries: HistoryQueries,
    transitions: Flow<TreadmillTransition>,
    storedOpenWorkout: MutableStateFlow<StoredOpenWorkout?>,
    historyRevision: MutableStateFlow<HistoryRevision>,
) {
    transitions.collect { transition ->
        val now = Clock.System.now().toJavaInstant()
        val zoneOffset = ZoneId.systemDefault().rules.getOffset(now)
        val transitionWrite = writeHistory(queries, transition, zoneOffset, storedOpenWorkout.value)
        storedOpenWorkout.value = transitionWrite.openWorkoutWrite?.storedOpenWorkout
        historyRevision.update { revision -> revision.after(transitionWrite) }
    }
}

/**
 * What [writeHistory] stored of one transition, for the next history revision: whether it
 * [hasEndedWorkoutChanged] (it ended one), and what it did to the open workout after it, none
 * without one ([openWorkoutWrite]).
 */
data class TransitionWrite(
    val hasEndedWorkoutChanged: Boolean,
    val openWorkoutWrite: OpenWorkoutWrite?,
)

/**
 * The [storedOpenWorkout] after a transition, and whether the transition [hasChanged] the open
 * workout it continued, by storing a snapshot of it. A start or a split gives another workout,
 * which its ID tells.
 */
data class OpenWorkoutWrite(val storedOpenWorkout: StoredOpenWorkout, val hasChanged: Boolean)

/**
 * Stores what [transition] adds to the history, in [zoneOffset], in one transaction, and returns
 * the [TransitionWrite], with the stored open workout after it, from [lastStoredOpenWorkout].
 *
 * A new workout ([isNewWorkout]) ends the open workout's row with its totals as last held, and
 * stores its segments once a split has moved the new workout's snapshots off it. For a status
 * received, a snapshot is stored when [shouldWriteSnapshot] says so, which it does for a recordId
 * the open workout's row lacks, so the row never waits [SNAPSHOT_INTERVAL] for it. The open
 * workout's row is updated only together with a snapshot, and only when its workout changed: it
 * lags the treadmill by up to [SNAPSHOT_INTERVAL], and a pause writes nothing to it. Everything
 * stored follows from the transition and the database, so it also holds across a restart.
 */
fun writeHistory(
    queries: HistoryQueries,
    transition: TreadmillTransition,
    zoneOffset: ZoneOffset,
    lastStoredOpenWorkout: StoredOpenWorkout?,
): TransitionWrite = queries.transactionWithResult {
    val workoutStates = transition.workoutStates
    val workouts = workoutStates.map(WorkoutState::workout)
    val openWorkout = queries.openWorkout().executeAsOneOrNull()
    val isNewWorkout = workouts.isNewWorkout
    val isSplit = isNewWorkout && workoutStates.previous is WorkoutState.Unconfirmed
    val endedWorkoutId = openWorkout?.id?.takeIf { isNewWorkout }
    if (endedWorkoutId != null) endWorkout(queries, endedWorkoutId, workouts.previous)
    val workout = workouts.current
    val openWorkoutWrite = if (workout == null) {
        writeSnapshot(queries, transition, workoutId = null, hasNewRecordId = false)
        null
    } else {
        val openWorkoutRow = when {
            openWorkout == null -> startWorkout(queries, workout, zoneOffset)
            isSplit -> splitWorkout(queries, openWorkout.id, workout, zoneOffset)
            isNewWorkout -> startWorkout(queries, workout, zoneOffset)
            else -> openWorkout
        }
        writeOpenWorkout(queries, transition, openWorkoutRow, workout, lastStoredOpenWorkout)
    }
    if (endedWorkoutId != null) writeSegments(queries, endedWorkoutId)
    TransitionWrite(hasEndedWorkoutChanged = endedWorkoutId != null, openWorkoutWrite)
}

/**
 * Stores what [transition] adds to the open workout, [workout], whose row is [openWorkoutRow] as
 * it stands: just stored by a start or a split, or continued. Stores a snapshot when
 * [shouldWriteSnapshot] says so (a recordId the row lacks included) and, with it, [workout] in the
 * row when it differs. Returns the open workout write, with the stored open workout built from
 * [lastStoredOpenWorkout].
 */
private fun writeOpenWorkout(
    queries: HistoryQueries,
    transition: TreadmillTransition,
    openWorkoutRow: WorkoutRow,
    workout: Workout,
    lastStoredOpenWorkout: StoredOpenWorkout?,
): OpenWorkoutWrite {
    val workoutId = openWorkoutRow.id
    val workoutClock = transition.current.workoutClock
    val storedOpenWorkout =
        storedOpenWorkoutOf(workoutId, workout, workoutClock, lastStoredOpenWorkout, queries)
    val storedWorkout = storedOpenWorkout.workout
    val hasNewRecordId = openWorkoutRow.recordId != storedWorkout.recordId
    val snapshot = writeSnapshot(queries, transition, workoutId, hasNewRecordId)
        ?: return OpenWorkoutWrite(storedOpenWorkout, hasChanged = false)
    if (Workout.fromRow(openWorkoutRow) != storedWorkout) {
        updateWorkout(queries, workoutId, storedWorkout)
    }
    return OpenWorkoutWrite(storedOpenWorkout.withSnapshot(snapshot), hasChanged = true)
}

/**
 * Stores a snapshot of [transition]'s status, if it brought one, with the steps the treadmill
 * counted, in the workout [workoutId], or in none outside a workout, when [shouldWriteSnapshot]
 * says so; returns it as stored, null otherwise.
 */
private fun writeSnapshot(
    queries: HistoryQueries,
    transition: TreadmillTransition,
    workoutId: Long?,
    hasNewRecordId: Boolean,
): Snapshot? {
    val input = transition.input as? TreadmillInput.StatusReceived ?: return null
    val lastSnapshot = queries.lastSnapshot().executeAsOneOrNull()
    val shouldWrite =
        shouldWriteSnapshot(lastSnapshot, input.status, workoutId, input.at, hasNewRecordId)
    return if (shouldWrite) {
        val countedStatus =
            ignoreWrongStepsQuirk(Consecutive(transition.previous.liveStatus, input.status))
        val propertyValues = transition.current.propertyValues
        insertSnapshot(queries, countedStatus, propertyValues, workoutId, input.at)
    } else {
        null
    }
}

/** Ends the open workout's row, [workoutId], with [ended]'s totals as last held, when known. */
private fun endWorkout(queries: HistoryQueries, workoutId: Long, ended: Workout?) {
    ended?.let { workout -> updateWorkout(queries, workoutId, workout) }
    queries.endWorkout(workoutId)
    logger.info { "Workout $workoutId ended: ${ended ?: "totals as stored"}" }
}

/**
 * Starts [workout], the new workout a split found, and moves the snapshots stored in the held
 * workout's row, [heldWorkoutId], since its start to its own row; returns that row as stored.
 */
private fun splitWorkout(
    queries: HistoryQueries,
    heldWorkoutId: Long,
    workout: Workout,
    zoneOffset: ZoneOffset,
): WorkoutRow = startWorkout(queries, workout, zoneOffset).also { workoutRow ->
    val numberOfSnapshots = queries.moveSnapshots(
        toWorkoutId = workoutRow.id,
        fromWorkoutId = heldWorkoutId,
        since = workout.startedAt,
    ).value
    logger.info {
        "Workout ${workoutRow.id} split from $heldWorkoutId: $numberOfSnapshots snapshots moved"
    }
}

/** Stores [workout] as the open workout's row; returns the row as stored. */
private fun startWorkout(
    queries: HistoryQueries,
    workout: Workout,
    zoneOffset: ZoneOffset,
): WorkoutRow = queries.insertLiveWorkout(
    clientRecordId = Uuid.random(),
    startedAt = workout.startedAt,
    zoneOffset = zoneOffset,
    lastCountedAt = workout.lastCountedAt,
    duration = workout.duration,
    distance = workout.distance,
    numberOfSteps = workout.numberOfSteps,
    calories = workout.calories,
    recordId = workout.recordId,
).executeAsOne().also { workoutRow ->
    logger.info { "Workout ${workoutRow.id} started: $workout" }
}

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

/** How often a workout's status is stored while nothing else changes. */
val SNAPSHOT_INTERVAL: Duration = 10.seconds

/**
 * Whether [status], at [at] in the workout with [workoutId] (null outside one), gets a snapshot
 * after [lastSnapshot]: when the workout changes (one starts or ends), the speed, belt state, mode
 * or error changes, or, during a workout, [SNAPSHOT_INTERVAL] has passed. Also when the phone's
 * clock went back, so a jump never holds the snapshots off. And when the open workout has a
 * recordId its row lacks ([hasNewRecordId]), so the row, updated only with a snapshot, gets it now:
 * the recordId comes on a property poll, which carries no time for a snapshot of its own.
 */
fun shouldWriteSnapshot(
    lastSnapshot: Snapshot?,
    status: Status,
    workoutId: Long?,
    at: Instant,
    hasNewRecordId: Boolean,
): Boolean {
    if (lastSnapshot == null || hasNewRecordId) return true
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

/** Stores a snapshot of [status] and returns it as stored. */
private fun insertSnapshot(
    queries: HistoryQueries,
    status: Status,
    propertyValues: PropertyValues?,
    workoutId: Long?,
    at: Instant,
): Snapshot = queries.insertSnapshot(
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
).executeAsOne()
