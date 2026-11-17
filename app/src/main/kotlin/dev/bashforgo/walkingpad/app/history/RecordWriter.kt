package dev.bashforgo.walkingpad.app.history

import app.cash.sqldelight.coroutines.asFlow
import dev.bashforgo.walkingpad.app.history.ClockPair
import dev.bashforgo.walkingpad.app.history.HistoryQueries
import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.extensions.isIdle
import dev.bashforgo.walkingpad.app.treadmill.readIdleRecordId
import dev.bashforgo.walkingpad.app.treadmill.workoutRecords
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.model.WorkoutRecord
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val logger = KotlinLogging.logger {}

/**
 * Syncs the treadmill's stored workouts into [queries] each time [canSyncRecords] turns true: on
 * every connection that comes up idle, and after every workout. The sync stops once it turns
 * false, so a workout started meanwhile is never stored as a record before its live workout has its
 * recordId. A failed or stopped sync waits for the next time; the treadmill keeps what wasn't
 * acknowledged.
 */
internal suspend fun writeRecords(queries: HistoryQueries) {
    val openWorkouts = queries.openWorkout().asFlow().map { query -> query.executeAsOneOrNull() }
    combine(Treadmill.state, openWorkouts, ::canSyncRecords)
        .distinctUntilChanged()
        .collectLatest { canSync -> if (canSync) syncRecords(queries) }
}

/**
 * Whether the stored workouts can be synced: the status is current and idle, and no workout is
 * open, so the current workout's records come once its row has ended with its recordId. Earlier,
 * a record would store it a second time, and the recordId attached later would clash with it.
 */
internal fun canSyncRecords(treadmillState: TreadmillState, openWorkout: Workout?): Boolean {
    val isCurrent = !treadmillState.isStale
    val isIdle = treadmillState.status?.isIdle ?: false
    return isCurrent && isIdle && openWorkout == null
}

/** Each record is stored before it's acknowledged, at [startOf], in the phone's time zone then. */
private suspend fun syncRecords(queries: HistoryQueries) {
    val idleRecordId = (Treadmill.readIdleRecordId() as? Reply.Received)?.value
    val clockPair = idleRecordId?.let { since ->
        queries.clockPair(since, MAXIMUM_START_SNAPSHOT_DURATION).executeAsOneOrNull()
    }
    Treadmill.workoutRecords()
        .catch { cause -> logger.warn(cause) { "Records sync failed" } }
        .collect { workoutRecord ->
            val syncedAt = Clock.System.now()
            val startedAt = startOf(workoutRecord, idleRecordId, clockPair, syncedAt)
            val zoneOffset = ZoneId.systemDefault().rules.getOffset(startedAt.toJavaInstant())
            writeRecord(queries, workoutRecord, startedAt, zoneOffset)
        }
}

/** A live workout whose first snapshot is at most this far in was seen from its start. */
private val MAXIMUM_START_SNAPSHOT_DURATION = 5.seconds

/**
 * When [workoutRecord] started: its start [withoutDrift], but never so late that it would end
 * after [syncedAt]. Every record has ended by its sync, which runs with nothing on the counters.
 */
internal fun startOf(
    workoutRecord: WorkoutRecord,
    idleRecordId: Instant?,
    clockPair: ClockPair?,
    syncedAt: Instant,
): Instant = minOf(
    withoutDrift(workoutRecord.startedAt, idleRecordId, clockPair),
    syncedAt - workoutRecord.duration,
)

/**
 * [treadmillTime], a time on the treadmill's clock, without the clock's drift: a rough guess at
 * the real time. The clock is set by the first device info request after a power cycle, then
 * runs fast at a constant rate, which [clockPair], a later start on both clocks, measures since
 * [idleRecordId], most likely the power cycle. Without either, [treadmillTime] as it is. Every
 * record comes after that request: none is stored before it.
 *
 * shortcut: off by a change of the rate since the clock pair; measure it around each record if
 * so.
 */
internal fun withoutDrift(
    treadmillTime: Instant,
    idleRecordId: Instant?,
    clockPair: ClockPair?,
): Instant {
    if (idleRecordId == null || clockPair == null) return treadmillTime
    val treadmillElapsed = clockPair.recordId - idleRecordId
    val phoneElapsed = clockPair.startedAt - idleRecordId
    val isRateUnknown = treadmillElapsed <= Duration.ZERO || phoneElapsed <= Duration.ZERO
    return if (isRateUnknown) {
        treadmillTime
    } else {
        idleRecordId + (treadmillTime - idleRecordId) * (phoneElapsed / treadmillElapsed)
    }
}

/**
 * Stores [workoutRecord] as started at [startedAt] ([startOf]), in [zoneOffset], in one
 * transaction. Its start on the treadmill's clock is its recordId: a new one is a new workout; the
 * workout stored with it is extended to it when it is longer: a later record of the same
 * workout ([extendRecordWorkout]), or the end of a live one whose link dropped before it
 * ([extendLiveWorkout]).
 */
internal fun writeRecord(
    queries: HistoryQueries,
    workoutRecord: WorkoutRecord,
    startedAt: Instant,
    zoneOffset: ZoneOffset,
) = queries.transaction {
    val workout = queries.workoutWithRecordId(workoutRecord.startedAt).executeAsOneOrNull()
    when {
        workout == null -> insertRecord(queries, workoutRecord, startedAt, zoneOffset)

        workoutRecord.duration <= workout.duration ->
            logger.info { "Workout ${workout.id} already has record $workoutRecord" }

        workout.source == WorkoutSource.LIVE ->
            extendLiveWorkout(queries, workout, workoutRecord)

        else -> extendRecordWorkout(queries, workout, workoutRecord, startedAt, zoneOffset)
    }
}

private fun insertRecord(
    queries: HistoryQueries,
    workoutRecord: WorkoutRecord,
    startedAt: Instant,
    zoneOffset: ZoneOffset,
) {
    queries.insertRecordWorkout(
        clientRecordId = Uuid.random(),
        startedAt = startedAt,
        zoneOffset = zoneOffset,
        lastCountedAt = startedAt + workoutRecord.duration,
        duration = workoutRecord.duration,
        distance = Distance.fromTreadmillDistance(workoutRecord.distance),
        numberOfSteps = workoutRecord.numberOfSteps,
        calories = Energy.fromTreadmillEnergy(workoutRecord.energy),
        recordId = workoutRecord.startedAt,
    )
    logger.info { "Record stored, started at $startedAt without drift: $workoutRecord" }
}

/**
 * Extends the live [workout] to [workoutRecord]: its totals, and its end moved by the duration
 * added. Its start is the phone's, so the end stays before the sync.
 */
private fun extendLiveWorkout(
    queries: HistoryQueries,
    workout: Workout,
    workoutRecord: WorkoutRecord,
) {
    queries.updateWorkout(
        lastCountedAt = workout.lastCountedAt + (workoutRecord.duration - workout.duration),
        duration = workoutRecord.duration,
        distance = Distance.fromTreadmillDistance(workoutRecord.distance),
        numberOfSteps = workoutRecord.numberOfSteps,
        calories = Energy.fromTreadmillEnergy(workoutRecord.energy),
        recordId = workout.recordId,
        id = workout.id,
    )
    logger.info { "Workout ${workout.id} extended to record $workoutRecord" }
}

/**
 * Extends the stored [workout] to [workoutRecord], a later record of the same workout: its totals,
 * and its start moved back to [startedAt], in [zoneOffset], if earlier, so it still ends by the
 * sync.
 */
private fun extendRecordWorkout(
    queries: HistoryQueries,
    workout: Workout,
    workoutRecord: WorkoutRecord,
    startedAt: Instant,
    zoneOffset: ZoneOffset,
) {
    val isMovedBack = startedAt < workout.startedAt
    val rowStartedAt = if (isMovedBack) startedAt else workout.startedAt
    queries.updateRecordWorkout(
        startedAt = rowStartedAt,
        zoneOffset = if (isMovedBack) zoneOffset else workout.zoneOffset,
        lastCountedAt = rowStartedAt + workoutRecord.duration,
        duration = workoutRecord.duration,
        distance = Distance.fromTreadmillDistance(workoutRecord.distance),
        numberOfSteps = workoutRecord.numberOfSteps,
        calories = Energy.fromTreadmillEnergy(workoutRecord.energy),
        id = workout.id,
    )
    logger.info {
        "Workout ${workout.id} extended to record $workoutRecord, started at $rowStartedAt"
    }
}
