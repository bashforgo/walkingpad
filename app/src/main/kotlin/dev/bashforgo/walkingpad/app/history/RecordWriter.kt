package dev.bashforgo.walkingpad.app.history

import app.cash.sqldelight.coroutines.asFlow
import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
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
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.uuid.Uuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val logger = KotlinLogging.logger {}

/**
 * Syncs the treadmill's records into [queries] each time [canSyncRecords] turns true: on every
 * connection that comes up idle, and after every workout. A sync is canceled once
 * [canSyncRecords] turns false, so a workout started meanwhile is never stored as a record workout
 * before its live workout has its recordId. A failed or canceled sync waits for the next time; the
 * treadmill keeps what wasn't acknowledged.
 *
 * [isSyncPending] is true while a workout is open and during a sync, so `MainService` doesn't
 * stop between a workout's end and the sync after it; a canceled sync clears it (`syncRecords`).
 * It's kept by hand, not combined from the two: the workout ends before the sync starts, and a
 * combined value would be false in between.
 */
internal suspend fun writeRecords(
    queries: HistoryQueries,
    isSyncPending: MutableStateFlow<Boolean>,
) {
    val openWorkouts = queries.openWorkout().asFlow()
        .map { query -> query.executeAsOneOrNull() }
        .onEach { openWorkout -> if (openWorkout != null) isSyncPending.value = true }
    combine(Treadmill.state, openWorkouts, ::canSyncRecords)
        .distinctUntilChanged()
        .collectLatest { canSync -> if (canSync) syncRecords(queries, isSyncPending) }
}

/**
 * Whether the treadmill's records can be synced: the status is live and idle, and no workout is
 * open, so the current workout's records come once it has ended with its recordId. A sync
 * before that would store the workout a second time, as a record workout, and the recordId the
 * live workout gets later would clash with it.
 */
internal fun canSyncRecords(treadmillState: TreadmillState, openWorkout: Workout?): Boolean {
    val isIdle = treadmillState.liveStatus?.isIdle ?: false
    return isIdle && openWorkout == null
}

/**
 * Each record is stored before it's acknowledged, at [startOf], in the phone's time zone then.
 * [isSyncPending] is true meanwhile, false once the sync has run, failed or been canceled. A
 * workout started during the sync cancels it, and may have stored its row first; the row's next
 * change, when the counters rise or a property poll changes it, sets [isSyncPending] true again.
 *
 * shortcut: a row unchanged from then to its end (paused immediately, or held while the link is
 * down) leaves [isSyncPending] false, so `MainService` may stop before its sync, which the next
 * connection runs; read the open workout here if a log shows "Stopping" before a sync after a
 * workout.
 */
private suspend fun syncRecords(queries: HistoryQueries, isSyncPending: MutableStateFlow<Boolean>) {
    isSyncPending.value = true
    try {
        val clockDrift = readClockDrift(queries)
        Treadmill.workoutRecords()
            .catch { cause -> logger.warn(cause) { "Record sync failed" } }
            .collect { workoutRecord ->
                val syncedAt = Clock.System.now()
                val startedAt = startOf(workoutRecord, clockDrift, syncedAt)
                val zoneOffset = ZoneId.systemDefault().rules.getOffset(startedAt.toJavaInstant())
                writeRecord(queries, workoutRecord, startedAt, zoneOffset)
            }
    } finally {
        isSyncPending.value = false
    }
}

/**
 * The clock drift since the idle recordId, measured by the newest live workout seen from its start
 * since then; null without either.
 */
private suspend fun readClockDrift(queries: HistoryQueries): ClockDrift? {
    val idleRecordId = (Treadmill.readIdleRecordId() as? Reply.Received)?.value
    val clockPair = idleRecordId?.let { since ->
        queries.clockPair(since, MAXIMUM_START_SNAPSHOT_DURATION).executeAsOneOrNull()
    }
    return if (idleRecordId == null || clockPair == null) {
        null
    } else {
        ClockDrift(idleRecordId, clockPair)
    }
}

/** A live workout whose first snapshot is at most this far in was seen from its start. */
private val MAXIMUM_START_SNAPSHOT_DURATION = 5.seconds

/**
 * When [workoutRecord] started: its start without [clockDrift] (as it is without one), but never
 * so late that it would end after [syncedAt]. Every record has ended by its sync, which runs with
 * nothing on the counters.
 */
internal fun startOf(
    workoutRecord: WorkoutRecord,
    clockDrift: ClockDrift?,
    syncedAt: Instant,
): Instant {
    val treadmillStart = workoutRecord.startedAt
    val startedAt = clockDrift?.withoutDrift(treadmillStart) ?: treadmillStart
    return minOf(startedAt, syncedAt - workoutRecord.duration)
}

/**
 * Stores [workoutRecord] as started at [startedAt] ([startOf]), in [zoneOffset], in one
 * transaction. Its start on the treadmill's clock is its recordId: a new one is a new workout; the
 * workout stored with it is extended to it when it is longer: a later record of the same
 * workout ([extendRecordWorkout]), or the end of a live one whose link went down before it
 * ([extendLiveWorkout]). A record that would drop a live workout's distance or steps doesn't
 * extend it, logged as an error: the segment fold ([segmentsOf]) fails on a counter that drops.
 */
internal fun writeRecord(
    queries: HistoryQueries,
    workoutRecord: WorkoutRecord,
    startedAt: Instant,
    zoneOffset: ZoneOffset,
) = queries.transaction {
    val workout = queries.workoutWithRecordId(workoutRecord.startedAt).executeAsOneOrNull()
    when {
        workout == null -> insertRecordWorkout(queries, workoutRecord, startedAt, zoneOffset)

        workoutRecord.duration <= workout.duration ->
            logger.info { "Workout ${workout.id} already has record $workoutRecord" }

        workout.source == WorkoutSource.RECORD ->
            extendRecordWorkout(queries, workout, workoutRecord, startedAt, zoneOffset)

        Counters.fromWorkoutRecord(workoutRecord).isAtOrAbove(Counters.fromWorkout(workout)) ->
            extendLiveWorkout(queries, workout, workoutRecord)

        else -> logger.error {
            "Workout ${workout.id} not extended to record $workoutRecord: a counter would drop"
        }
    }
}

private fun insertRecordWorkout(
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
 * added; its start is the phone's, so the end stays before the sync. Then stores its segments
 * again, if it ended, which end in a gap holding the offline walking.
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
    if (workout.isEnded) writeSegments(queries, workout.id)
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
