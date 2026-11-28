@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app.health.connect

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.InsertRecordsResponse
import androidx.health.connect.client.testing.FakeHealthConnectClient
import androidx.health.connect.client.testing.stubs.Stub
import androidx.health.connect.client.testing.stubs.stub
import androidx.health.connect.client.time.TimeRangeFilter
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.inMemoryQueries
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.statusOf
import java.time.ZoneOffset
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.uuid.Uuid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

class HealthConnectWriterTest {
    private val start = Instant.parse("2026-11-09T08:00:00Z")
    private val zoneOffset = ZoneOffset.ofHours(1)

    /** Captured: running at 4.0 km/h in manual mode. */
    private val running = statusOf(statusFrame)

    private val queries = inMemoryQueries()
    private val client = FakeHealthConnectClient()

    @Test
    fun `writes the session with its totals`() = runTest {
        val workoutId = startedWorkout()
        updatedWorkout(workoutId, calories = Energy(42.0))

        writeWorkouts(client, queries)

        val session = records(ExerciseSessionRecord::class).single()
        assertEquals(start.toJavaInstant(), session.startTime)
        assertEquals((start + 10.minutes).toJavaInstant(), session.endTime)
        assertEquals(zoneOffset, session.startZoneOffset)
        assertEquals(ExerciseSessionRecord.EXERCISE_TYPE_WALKING, session.exerciseType)
        assertEquals(
            Metadata.RECORDING_METHOD_ACTIVELY_RECORDED,
            session.metadata.recordingMethod,
        )
        assertEquals(1000L, records(StepsRecord::class).single().count)
        assertEquals(700.0, records(DistanceRecord::class).single().distance.inMeters)
        assertEquals(
            42.0,
            records(ActiveCaloriesBurnedRecord::class).single().energy.inKilocalories,
        )
    }

    @Test
    fun `writes a speed record of the snapshots inside the session`() = runTest {
        val workoutId = startedWorkout()
        snapshot(workoutId, start + 1.seconds, Speed(4.0))
        snapshot(workoutId, start + 5.minutes, Speed(5.5))
        updatedWorkout(workoutId)
        snapshot(workoutId, start + 11.minutes, Speed(0.0))

        writeWorkouts(client, queries)

        val samples = records(SpeedRecord::class).single().samples
        assertEquals(listOf(4.0, 5.5), samples.map { sample -> sample.speed.inKilometersPerHour })
    }

    @Test
    fun `replaces a changed workout's records`() = runTest {
        val workoutId = startedWorkout()
        writeWorkouts(client, queries)
        updatedWorkout(workoutId)

        writeWorkouts(client, queries)

        assertEquals(1, records(ExerciseSessionRecord::class).size)
        assertEquals(1000L, records(StepsRecord::class).single().count)
    }

    @Test
    fun `writes a workout only after it changes`() = runTest {
        val workoutId = startedWorkout()
        writeWorkouts(client, queries)
        assertTrue(queries.workoutsToWrite().executeAsList().isEmpty())

        queries.endWorkout(workoutId)

        assertEquals(workoutId, queries.workoutsToWrite().executeAsList().single().id)
    }

    @Test
    fun `writes a workout written by another Health Connect export version again`() = runTest {
        val workoutId = writtenWorkout(HEALTH_CONNECT_EXPORT_VERSION - 1)

        markOutdatedHealthConnectExports(queries)

        assertEquals(workoutId, queries.workoutsToWrite().executeAsList().single().id)
    }

    @Test
    fun `writes a workout written before the Health Connect export version again`() = runTest {
        val workoutId = writtenWorkout(healthConnectExportVersion = null)

        markOutdatedHealthConnectExports(queries)

        assertEquals(workoutId, queries.workoutsToWrite().executeAsList().single().id)
    }

    @Test
    fun `leaves a workout written by this Health Connect export version as it is`() = runTest {
        startedWorkout()
        writeWorkouts(client, queries)

        markOutdatedHealthConnectExports(queries)

        assertTrue(queries.workoutsToWrite().executeAsList().isEmpty())
    }

    @Test
    fun `leaves a workout never written as it is`() = runTest {
        val workoutId = startedWorkout()
        val clientRecordVersion = clientRecordVersionOf(workoutId)

        markOutdatedHealthConnectExports(queries)

        assertEquals(clientRecordVersion, clientRecordVersionOf(workoutId))
    }

    @Test
    fun `writes the other workouts when one fails`() = runTest {
        val failingWorkoutId = startedWorkout()
        queries.endWorkout(failingWorkoutId)
        startedWorkout(startedAt = start + 1.hours)
        client.overrides.insertRecords = Stub<List<*>, InsertRecordsResponse> { records ->
            val sessions = records.filterIsInstance<ExerciseSessionRecord>()
            require(sessions.none { session -> session.startTime == start.toJavaInstant() }) {
                "The workout started at $start is refused"
            }
            null
        }

        writeWorkouts(client, queries)

        assertEquals(
            listOf(failingWorkoutId),
            queries.workoutsToWrite().executeAsList().map(Workout::id),
        )
        assertEquals(
            listOf((start + 1.hours).toJavaInstant()),
            records(ExerciseSessionRecord::class).map(ExerciseSessionRecord::startTime),
        )
    }

    @Test
    fun `rethrows a cancellation instead of logging it`() = runTest {
        startedWorkout()
        client.overrides.insertRecords = stub<InsertRecordsResponse> {
            throw CancellationException("Canceled")
        }

        assertFailsWith<CancellationException> { writeWorkouts(client, queries) }
    }

    @Test
    fun `leaves a workout in the future to write`() = runTest {
        val workoutId = startedWorkout()

        writeWorkouts(client, queries, now = start - 1.hours)

        assertTrue(records(ExerciseSessionRecord::class).isEmpty())
        assertEquals(workoutId, queries.workoutsToWrite().executeAsList().single().id)
    }

    @Test
    fun `writes a stored workout as auto-recorded without a speed record`() = runTest {
        queries.insertRecordWorkout(
            clientRecordId = Uuid.random(),
            startedAt = start,
            zoneOffset = zoneOffset,
            lastCountedAt = start + 2.minutes,
            duration = 2.minutes,
            distance = Distance(70u),
            numberOfSteps = 118u,
            calories = Energy(4.51),
            recordId = start + 1.hours,
        )

        writeWorkouts(client, queries)

        val session = records(ExerciseSessionRecord::class).single()
        assertEquals(
            Metadata.RECORDING_METHOD_AUTOMATICALLY_RECORDED,
            session.metadata.recordingMethod,
        )
        assertEquals(118L, records(StepsRecord::class).single().count)
        assertTrue(records(SpeedRecord::class).isEmpty())
    }

    @Test
    fun `leaves out steps and calories until there are any`() = runTest {
        startedWorkout(numberOfSteps = 0u)

        writeWorkouts(client, queries)

        assertEquals(1, records(ExerciseSessionRecord::class).size)
        assertTrue(records(StepsRecord::class).isEmpty())
        assertTrue(records(ActiveCaloriesBurnedRecord::class).isEmpty())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `writes what's left once the permissions are granted`() = runTest {
        startedWorkout()
        val arePermissionsGranted = MutableStateFlow(false)
        val writing = launch { writeChanges(client, queries, arePermissionsGranted) }
        runCurrent()
        assertTrue(records(ExerciseSessionRecord::class).isEmpty())

        arePermissionsGranted.value = true
        runCurrent()

        assertEquals(1, records(ExerciseSessionRecord::class).size)
        writing.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `writes changes at most every interval`() = runTest {
        val workoutId = startedWorkout()
        val writing = launch { writeChanges(client, queries, MutableStateFlow(true)) }
        runCurrent()
        assertEquals(100L, records(StepsRecord::class).single().count)

        updatedWorkout(workoutId)
        advanceTimeBy(HEALTH_CONNECT_WRITE_INTERVAL - 1.seconds)
        assertEquals(100L, records(StepsRecord::class).single().count)
        advanceTimeBy(2.seconds)
        assertEquals(1000L, records(StepsRecord::class).single().count)
        writing.cancel()
    }

    @Test
    fun `writes no record before the duration counter rises`() {
        startedWorkout(lastCountedAt = start)
        val workout = queries.workoutsNewestFirst().executeAsList().single()

        assertTrue(healthConnectRecords(workout, emptyList()).isEmpty())
    }

    private fun startedWorkout(
        numberOfSteps: UInt = 100u,
        startedAt: Instant = start,
        lastCountedAt: Instant = startedAt + 1.minutes,
    ): Long = queries.insertLiveWorkout(
        clientRecordId = Uuid.random(),
        startedAt = startedAt,
        zoneOffset = zoneOffset,
        lastCountedAt = lastCountedAt,
        duration = 1.minutes,
        distance = Distance(70u),
        numberOfSteps = numberOfSteps,
        calories = null,
        recordId = null,
    ).executeAsOne().id

    /** A workout written to Health Connect by [healthConnectExportVersion]. */
    private fun writtenWorkout(healthConnectExportVersion: Long?): Long {
        val workoutId = startedWorkout()
        queries.markWritten(clientRecordVersionOf(workoutId), healthConnectExportVersion, workoutId)
        return workoutId
    }

    private fun clientRecordVersionOf(workoutId: Long): Long =
        queries.workoutWithId(workoutId).executeAsOne().clientRecordVersion

    private fun updatedWorkout(workoutId: Long, calories: Energy? = null) {
        queries.updateWorkout(
            lastCountedAt = start + 10.minutes,
            duration = 10.minutes,
            distance = Distance(700u),
            numberOfSteps = 1000u,
            calories = calories,
            recordId = null,
            id = workoutId,
        )
    }

    private fun snapshot(workoutId: Long, at: Instant, speed: Speed) {
        queries.insertSnapshot(
            workoutId = workoutId,
            at = at,
            beltState = running.beltState,
            speed = speed,
            mode = running.mode,
            errorCode = running.errorCode,
            duration = running.duration,
            distance = Distance.fromTreadmillDistance(running.distance),
            numberOfSteps = running.numberOfSteps,
            voltage = null,
            electricCurrent = null,
        ).executeAsOne()
    }

    private suspend fun <T : Record> records(recordType: KClass<T>): List<T> {
        val allTime = TimeRangeFilter.after(Instant.DISTANT_PAST.toJavaInstant())
        return client.readRecords(ReadRecordsRequest(recordType, allTime)).records
    }
}
