package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.inMemoryQueries
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.uuid.Uuid

class HourlyMinutesTest {
    private val queries = inMemoryQueries()

    /** An ended workout: at most one may be open. */
    private fun insertWorkout(zoneOffset: ZoneOffset = ZoneOffset.UTC): Long {
        val workoutId = queries.insertLiveWorkout(
            clientRecordId = Uuid.random(),
            startedAt = Instant.parse("2026-11-14T00:00:00Z"),
            zoneOffset = zoneOffset,
            lastCountedAt = Instant.parse("2026-11-14T00:00:00Z"),
            duration = Duration.ZERO,
            distance = Distance(0u),
            numberOfSteps = 0u,
            calories = null,
            recordId = null,
        ).executeAsOne()
        queries.endWorkout(workoutId)
        return workoutId
    }

    private fun insertSnapshot(
        workoutId: Long,
        at: String,
        beltState: BeltState = BeltState.RUNNING,
    ) = queries.insertSnapshot(
        workoutId = workoutId,
        at = Instant.parse("2026-11-14T$at"),
        beltState = beltState,
        speed = Speed(3.0),
        mode = Mode.MANUAL,
        errorCode = ErrorCode.NONE,
        duration = Duration.ZERO,
        distance = Distance(0u),
        numberOfSteps = 0u,
        voltage = null,
        electricCurrent = null,
    )

    private fun readHourlyMinutes(vararg workoutIds: Long) = HourlyMinutes.fromRows(
        queries.minutesWalkedByHour(workoutIds.toList()).executeAsList(),
    )

    private fun hourlyMinutesOf(vararg minutesByHour: Pair<Int, Duration>) =
        HourlyMinutes.of(minutesByHour.toMap())

    @Test
    fun `counts each minute holding a snapshot with the belt running once`() {
        val workoutId = insertWorkout()
        listOf("09:00:00Z", "09:00:10Z", "09:00:59Z", "09:01:05Z", "09:59:30Z", "10:00:00Z")
            .forEach { at -> insertSnapshot(workoutId, at) }

        val expected = hourlyMinutesOf(9 to 3.minutes, 10 to 1.minutes)
        assertEquals(expected, readHourlyMinutes(workoutId))
    }

    @Test
    fun `leaves out a minute with only a paused snapshot`() {
        val workoutId = insertWorkout()
        insertSnapshot(workoutId, "09:00:00Z")
        insertSnapshot(workoutId, "09:01:00Z", BeltState.PAUSED)

        assertEquals(hourlyMinutesOf(9 to 1.minutes), readHourlyMinutes(workoutId))
    }

    @Test
    fun `places each minute at its workout's zone offset`() {
        val workoutId = insertWorkout(ZoneOffset.ofHoursMinutes(5, 30))
        insertSnapshot(workoutId, "03:40:00Z")

        assertEquals(hourlyMinutesOf(9 to 1.minutes), readHourlyMinutes(workoutId))
    }

    @Test
    fun `counts only the given workouts`() {
        val workoutId = insertWorkout()
        insertSnapshot(workoutId, "09:00:00Z")
        insertSnapshot(insertWorkout(), "10:00:00Z")

        assertEquals(hourlyMinutesOf(9 to 1.minutes), readHourlyMinutes(workoutId))
        assertEquals(HourlyMinutes.NONE, readHourlyMinutes())
    }

    @Test
    fun `adds two by the hour`() {
        val sum = hourlyMinutesOf(9 to 5.minutes) + hourlyMinutesOf(9 to 2.minutes, 10 to 1.minutes)

        assertEquals(hourlyMinutesOf(9 to 7.minutes, 10 to 1.minutes), sum)
    }

    @Test
    fun `scales to an hour, or to the busiest hour past it`() {
        assertEquals(1.hours, hourlyMinutesOf(9 to 45.minutes).scaleMaximum)
        assertEquals(95.minutes, hourlyMinutesOf(9 to 95.minutes).scaleMaximum)
    }

    @Test
    fun `shades each hour by the quarter of the scale it reaches`() {
        val hourlyMinutes = hourlyMinutesOf(
            1 to 15.minutes,
            2 to 16.minutes,
            3 to 45.minutes,
            4 to 46.minutes,
            5 to 60.minutes,
        )

        assertEquals(listOf(0, 1, 2, 3, 4, 4), hourlyMinutes.levels.take(6))
    }

    @Test
    fun `gives any walking at least the first shade`() {
        val hourlyMinutes = hourlyMinutesOf(9 to 1.minutes, 10 to 10.hours)

        assertEquals(1, hourlyMinutes.levels[9])
    }

    @Test
    fun `finds the busiest hour, the earliest on a tie, and none with nothing walked`() {
        val tie = hourlyMinutesOf(8 to 1.minutes, 14 to 20.minutes, 19 to 20.minutes)

        assertEquals(14, tie.busiestHour)
        assertNull(HourlyMinutes.NONE.busiestHour)
    }
}
