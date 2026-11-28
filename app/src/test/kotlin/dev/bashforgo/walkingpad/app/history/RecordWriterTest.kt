@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.history.database.ClockPair
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.linkChanged
import dev.bashforgo.walkingpad.app.treadmill.received
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.WorkoutRecord
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.cumulativeRecordFrames
import dev.bashforgo.walkingpad.lib.testing.idleRecordIdFrame
import dev.bashforgo.walkingpad.lib.testing.pausedWorkoutRecordFrames
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.readyIdleFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import dev.bashforgo.walkingpad.lib.testing.workoutRecordOf
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.uuid.Uuid

class RecordWriterTest {
    private val start = Instant.parse("2026-11-03T08:00:00Z")
    private val zoneOffset = ZoneOffset.ofHours(1)

    /** Captured: three records of one workout, each with higher totals. */
    private val workoutRecords = cumulativeRecordFrames.map(::workoutRecordOf)
    private val lastRecord = workoutRecords.last()

    /** Captured: ready in manual mode with the counters at 0. */
    private val idle = statusOf(readyIdleFrame)

    /** Captured: running at 4.0 km/h in manual mode. */
    private val running = statusOf(statusFrame)

    /** Captured: the recordId with no workout on the counters, 2026-11-02 23:59:06. */
    private val idleRecordId = checkNotNull(propertyValuesOf(idleRecordIdFrame)[Property.RECORD_ID])

    /**
     * Seen on the treadmill, 10 days after a power cycle: one workout started 17:07:28 by the
     * phone with recordId 18:35:26, the next 19:56:58 with 21:25:58.
     */
    private val clockDrift = ClockDrift(
        idleRecordId,
        ClockPair(
            startedAt = Instant.parse("2026-11-12T17:07:28Z"),
            recordId = Instant.parse("2026-11-12T18:35:26Z"),
        ),
    )
    private val secondWorkoutStart = Instant.parse("2026-11-12T19:56:58Z")
    private val secondWorkoutRecord = lastRecord.copy(
        startedAt = Instant.parse("2026-11-12T21:25:58Z"),
    )

    private val queries = inMemoryQueries()

    @Test
    fun `stores a new record as an ended workout`() {
        val startedAt = lastRecord.startedAt - 1.hours

        writeRecord(queries, lastRecord, startedAt, zoneOffset)

        val workout = onlyWorkout()
        assertEquals(WorkoutSource.RECORD, workout.source)
        assertEquals(startedAt, workout.startedAt)
        assertEquals(lastRecord.startedAt, workout.recordId)
        assertEquals(startedAt + lastRecord.duration, workout.lastCountedAt)
        assertEquals(lastRecord.numberOfSteps, workout.numberOfSteps)
        assertEquals(zoneOffset, workout.zoneOffset)
        assertTrue(workout.isEnded)
    }

    @Test
    fun `keeps the last record of a workout`() {
        workoutRecords.forEach(::writeRecordAsIs)

        val workout = onlyWorkout()
        assertEquals(lastRecord.duration, workout.duration)
        assertEquals(Distance.fromTreadmillDistance(lastRecord.distance), workout.distance)
        assertEquals(lastRecord.startedAt + lastRecord.duration, workout.lastCountedAt)
    }

    @Test
    fun `ignores a record with no more duration`() {
        writeRecordAsIs(lastRecord)
        writeRecordAsIs(lastRecord)
        writeRecordAsIs(workoutRecords.first())

        val workout = onlyWorkout()
        assertEquals(lastRecord.duration, workout.duration)
        assertEquals(0L, workout.clientRecordVersion)
    }

    @Test
    fun `gives a live workout the higher totals of its record`() {
        insertEndedLiveWorkout(duration = 100.minutes)

        writeRecordAsIs(lastRecord)

        val workout = onlyWorkout()
        assertEquals(WorkoutSource.LIVE, workout.source)
        assertEquals(lastRecord.duration, workout.duration)
        assertEquals(lastRecord.numberOfSteps, workout.numberOfSteps)
        assertEquals(start + lastRecord.duration, workout.lastCountedAt)
    }

    @Test
    fun `sets a live workout's segment version when its record extends it`() {
        insertEndedLiveWorkout(duration = 100.minutes)

        writeRecordAsIs(lastRecord)

        assertEquals(SEGMENT_VERSION, onlyWorkout().segmentVersion)
    }

    @Test
    fun `keeps a live workout with as much duration as its record`() {
        insertEndedLiveWorkout(duration = lastRecord.duration)

        writeRecordAsIs(lastRecord)

        val workout = onlyWorkout()
        assertEquals(Distance(1u), workout.distance)
    }

    @Test
    fun `keeps a live workout whose record has less distance`() {
        val recordDistance = Distance.fromTreadmillDistance(lastRecord.distance)
        val distance = Distance(recordDistance.meters + 10u)
        insertEndedLiveWorkout(duration = 100.minutes, distance = distance)

        writeRecordAsIs(lastRecord)

        val workout = onlyWorkout()
        assertEquals(100.minutes, workout.duration)
        assertEquals(distance, workout.distance)
    }

    @Test
    fun `keeps a live workout whose record has fewer steps`() {
        val numberOfSteps = lastRecord.numberOfSteps + 1u
        insertEndedLiveWorkout(duration = 100.minutes, numberOfSteps = numberOfSteps)

        writeRecordAsIs(lastRecord)

        val workout = onlyWorkout()
        assertEquals(100.minutes, workout.duration)
        assertEquals(numberOfSteps, workout.numberOfSteps)
    }

    @Test
    fun `changes an ended workout with a new record`() {
        assertTrue(writeRecordAsIs(lastRecord))
    }

    @Test
    fun `changes an ended workout with a later record of it`() {
        writeRecordAsIs(workoutRecords.first())

        assertTrue(writeRecordAsIs(lastRecord))
    }

    @Test
    fun `changes an ended live workout with its longer record`() {
        insertEndedLiveWorkout(duration = 100.minutes)

        assertTrue(writeRecordAsIs(lastRecord))
    }

    @Test
    fun `changes no workout with a record with no more duration`() {
        writeRecordAsIs(lastRecord)

        assertFalse(writeRecordAsIs(lastRecord))
    }

    @Test
    fun `changes no workout with a record that would drop a counter`() {
        val numberOfSteps = lastRecord.numberOfSteps + 1u
        insertEndedLiveWorkout(duration = 100.minutes, numberOfSteps = numberOfSteps)

        assertFalse(writeRecordAsIs(lastRecord))
    }

    @Test
    fun `starts a record without drift when it ends before the sync`() {
        val syncedAt = Instant.parse("2026-11-12T22:35:46Z")

        val startedAt = startOf(secondWorkoutRecord, clockDrift, syncedAt)

        assertAbout(secondWorkoutStart, startedAt)
    }

    @Test
    fun `starts a record so it ends by the sync`() {
        val syncedAt = secondWorkoutStart + 10.minutes

        val startedAt = startOf(secondWorkoutRecord, clockDrift, syncedAt)

        assertEquals(syncedAt - secondWorkoutRecord.duration, startedAt)
    }

    @Test
    fun `starts a record at its treadmill time without a clock drift`() {
        val syncedAt = lastRecord.startedAt + lastRecord.duration

        assertEquals(lastRecord.startedAt, startOf(lastRecord, clockDrift = null, syncedAt))
    }

    /**
     * The captured records of one workout with a pause, synced an hour before their start on the
     * treadmill's clock.
     */
    @Test
    fun `moves a stored workout's start back so its later record ends by the sync`() {
        val pausedWorkoutRecords = pausedWorkoutRecordFrames.map(::workoutRecordOf)
        val syncedAt = pausedWorkoutRecords.first().startedAt - 1.hours
        pausedWorkoutRecords.forEach { workoutRecord ->
            val startedAt = startOf(workoutRecord, clockDrift = null, syncedAt)
            writeRecord(queries, workoutRecord, startedAt, zoneOffset)
        }

        val workout = onlyWorkout()
        assertEquals(pausedWorkoutRecords.last().duration, workout.duration)
        assertEquals(syncedAt, workout.lastCountedAt)
        assertEquals(syncedAt - workout.duration, workout.startedAt)
    }

    /** The captured records of one paused workout, the later one synced 3 h after the first. */
    @Test
    fun `keeps a stored workout's start when its later record fits after it`() {
        val (firstRecord, laterRecord) = pausedWorkoutRecordFrames.map(::workoutRecordOf)
        val firstSyncedAt = firstRecord.startedAt - 1.hours
        val firstStartedAt = startOf(firstRecord, clockDrift = null, firstSyncedAt)
        writeRecord(queries, firstRecord, firstStartedAt, zoneOffset)
        val laterSyncedAt = firstSyncedAt + 3.hours

        val laterStartedAt = startOf(laterRecord, clockDrift = null, laterSyncedAt)
        writeRecord(queries, laterRecord, laterStartedAt, zoneOffset)

        val workout = onlyWorkout()
        assertEquals(firstStartedAt, workout.startedAt)
        assertEquals(firstStartedAt + laterRecord.duration, workout.lastCountedAt)
    }

    @Test
    fun `reads the clock pair from the newest workout seen from its start`() {
        val newerStart = idleRecordId + 2.hours
        insertWorkoutSeenAt(newerStart, firstSnapshotDuration = 1.seconds)
        insertWorkoutSeenAt(idleRecordId + 1.hours, firstSnapshotDuration = 1.seconds)

        val clockPair = queries.clockPair(idleRecordId, 5.seconds).executeAsOne()

        assertEquals(newerStart, clockPair.startedAt)
    }

    @Test
    fun `reads the clock pair past a newer workout adopted mid-workout`() {
        val seenStart = idleRecordId + 1.hours
        insertWorkoutSeenAt(seenStart, firstSnapshotDuration = 1.seconds)
        insertWorkoutSeenAt(idleRecordId + 2.hours, firstSnapshotDuration = 10.minutes)

        val clockPair = queries.clockPair(idleRecordId, 5.seconds).executeAsOne()

        assertEquals(seenStart, clockPair.startedAt)
    }

    @Test
    fun `reads no clock pair from a workout adopted mid-workout`() {
        insertWorkoutSeenAt(idleRecordId + 1.hours, firstSnapshotDuration = 10.minutes)

        assertNull(queries.clockPair(idleRecordId, 5.seconds).executeAsOneOrNull())
    }

    @Test
    fun `reads no clock pair from a workout before the idle recordId`() {
        insertWorkoutSeenAt(idleRecordId - 1.hours, firstSnapshotDuration = 1.seconds)

        assertNull(queries.clockPair(idleRecordId, 5.seconds).executeAsOneOrNull())
    }

    @Test
    fun `can sync when idle`() {
        assertTrue(canSyncRecords(TreadmillState().received(idle, start), isWorkoutOpen = false))
    }

    @Test
    fun `can't sync while the belt runs`() {
        val treadmillState = TreadmillState().received(running, start)

        assertFalse(canSyncRecords(treadmillState, isWorkoutOpen = false))
    }

    @Test
    fun `can't sync while the status is stale`() {
        val treadmillState = TreadmillState().received(idle, start).linkChanged()

        assertFalse(canSyncRecords(treadmillState, isWorkoutOpen = false))
    }

    @Test
    fun `can't sync while a workout is open`() {
        assertFalse(canSyncRecords(TreadmillState().received(idle, start), isWorkoutOpen = true))
    }

    private fun onlyWorkout(): Workout = queries.workoutsNewestFirst().executeAsList().single()

    /** [actual] is within the drift estimate's error of [expected]. */
    private fun assertAbout(expected: Instant, actual: Instant) {
        val error = actual - expected
        assertTrue(error.absoluteValue < 15.seconds, "Off by $error")
    }

    /**
     * Stores [workoutRecord] at its start on the treadmill's clock; returns whether it changed an
     * ended workout.
     */
    private fun writeRecordAsIs(workoutRecord: WorkoutRecord): Boolean =
        writeRecord(queries, workoutRecord, workoutRecord.startedAt, zoneOffset)

    /**
     * A live workout, started at [startedAt] with [recordId], with [duration], [distance] and
     * [numberOfSteps] counted.
     */
    private fun insertLiveWorkout(
        duration: Duration,
        startedAt: Instant = start,
        recordId: Instant = lastRecord.startedAt,
        distance: Distance = Distance(1u),
        numberOfSteps: UInt = 1u,
    ): Long = queries.insertLiveWorkout(
        clientRecordId = Uuid.random(),
        startedAt = startedAt,
        zoneOffset = zoneOffset,
        lastCountedAt = startedAt + duration,
        duration = duration,
        distance = distance,
        numberOfSteps = numberOfSteps,
        calories = null,
        recordId = recordId,
    ).executeAsOne().id

    private fun insertEndedLiveWorkout(
        duration: Duration,
        distance: Distance = Distance(1u),
        numberOfSteps: UInt = 1u,
    ) {
        queries.endWorkout(
            insertLiveWorkout(duration, distance = distance, numberOfSteps = numberOfSteps),
        )
    }

    /**
     * An ended live workout started at [startedAt], its recordId an hour later, first seen
     * [firstSnapshotDuration] in.
     */
    private fun insertWorkoutSeenAt(startedAt: Instant, firstSnapshotDuration: Duration) {
        val recordId = startedAt + 1.hours
        val workoutId = insertLiveWorkout(20.minutes, startedAt, recordId)
        queries.insertSnapshot(
            workoutId = workoutId,
            at = startedAt + firstSnapshotDuration,
            beltState = running.beltState,
            speed = Speed.fromTreadmillSpeed(running.speed),
            mode = running.mode,
            errorCode = running.errorCode,
            duration = firstSnapshotDuration,
            distance = Distance.fromTreadmillDistance(running.distance),
            numberOfSteps = running.numberOfSteps,
            voltage = null,
            electricCurrent = null,
        ).executeAsOne()
        queries.endWorkout(workoutId)
    }
}
