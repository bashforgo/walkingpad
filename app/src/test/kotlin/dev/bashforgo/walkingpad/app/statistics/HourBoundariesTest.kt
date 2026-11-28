package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.inMemoryQueries
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

class HourBoundariesTest {
    private fun instantsOf(vararg instants: String) = instants.map(Instant::parse)

    @Test
    fun `finds each local hour's start after the start up to the end`() {
        val workout = workoutRow(Instant.parse("2026-11-14T13:40:00Z"), duration = 90.minutes)

        assertEquals(
            instantsOf("2026-11-14T14:00:00Z", "2026-11-14T15:00:00Z"),
            hourBoundariesOf(workout),
        )
    }

    @Test
    fun `finds none for a workout inside one hour`() {
        val workout = workoutRow(Instant.parse("2026-11-14T13:00:00Z"), duration = 59.minutes)

        assertEquals(emptyList(), hourBoundariesOf(workout))
    }

    @Test
    fun `takes an hour boundary at the end`() {
        val workout = workoutRow(Instant.parse("2026-11-14T13:40:00Z"), duration = 20.minutes)

        assertEquals(instantsOf("2026-11-14T14:00:00Z"), hourBoundariesOf(workout))
    }

    @Test
    fun `finds the hour boundaries at the workout's zone offset`() {
        val workout = workoutRow(
            Instant.parse("2026-11-14T08:10:00Z"),
            zoneOffset = ZoneOffset.ofHoursMinutes(5, 30),
            duration = 90.minutes,
        )

        assertEquals(
            instantsOf("2026-11-14T08:30:00Z", "2026-11-14T09:30:00Z"),
            hourBoundariesOf(workout),
        )
    }

    @Test
    fun `reads the workout's last snapshot before a time`() {
        val queries = inMemoryQueries()
        fun insertWorkout(): Long {
            val workoutId = queries.insertLiveWorkout(
                clientRecordId = Uuid.random(),
                startedAt = Instant.parse("2026-11-14T13:00:00Z"),
                zoneOffset = ZoneOffset.UTC,
                lastCountedAt = Instant.parse("2026-11-14T13:00:00Z"),
                duration = Duration.ZERO,
                distance = Distance(0u),
                numberOfSteps = 0u,
                calories = null,
                recordId = null,
            ).executeAsOne().id
            queries.endWorkout(workoutId)
            return workoutId
        }
        fun insertSnapshot(workoutId: Long, at: String, meters: UInt) = queries.insertSnapshot(
            workoutId = workoutId,
            at = Instant.parse("2026-11-14T$at"),
            beltState = BeltState.RUNNING,
            speed = Speed(4.0),
            mode = Mode.MANUAL,
            errorCode = ErrorCode.NONE,
            duration = Duration.ZERO,
            distance = Distance(meters),
            numberOfSteps = 0u,
            voltage = null,
            electricCurrent = null,
        ).executeAsOne()
        val workoutId = insertWorkout()
        val otherWorkoutId = insertWorkout()
        insertSnapshot(workoutId, "13:59:50Z", 1290u)
        insertSnapshot(otherWorkoutId, "13:59:55Z", 9999u)
        insertSnapshot(workoutId, "14:00:00Z", 1300u)
        val hourBoundary = Instant.parse("2026-11-14T14:00:00Z")
        val workoutStart = Instant.parse("2026-11-14T13:00:00Z")

        val snapshotBefore = queries.lastSnapshotBefore(workoutId, hourBoundary)

        assertEquals(Distance(1290u), snapshotBefore.executeAsOneOrNull()?.distance)
        assertNull(queries.lastSnapshotBefore(workoutId, workoutStart).executeAsOneOrNull())
    }
}
