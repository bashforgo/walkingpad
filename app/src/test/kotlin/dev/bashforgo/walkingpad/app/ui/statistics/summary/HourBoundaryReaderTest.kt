package dev.bashforgo.walkingpad.app.ui.statistics.summary

import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.inMemoryQueries
import dev.bashforgo.walkingpad.app.history.insertLiveWorkout
import dev.bashforgo.walkingpad.app.history.workoutFixture45
import dev.bashforgo.walkingpad.app.statistics.HourBoundary
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.hourBoundariesOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.time.Instant

class HourBoundaryReaderTest {
    private val queries = inMemoryQueries()

    /** Workout 45, open, from 11:22:31 to 13:42:05: hour boundaries at 12:00 and 13:00. */
    private val workoutId = insertLiveWorkout(queries, workoutFixture45)

    private val row = queries.workoutWithId(workoutId).executeAsOne()

    /** Reads [workout]'s hour boundaries, taking what still holds of [lastPeriodHourBoundaries]. */
    private fun readHourBoundariesOf(
        workout: Workout,
        lastPeriodHourBoundaries: PeriodHourBoundaries? = null,
    ): PeriodHourBoundaries = readerOf(workout, lastPeriodHourBoundaries).read(queries)

    private fun readerOf(workout: Workout, lastPeriodHourBoundaries: PeriodHourBoundaries?) =
        HourBoundaryReader(
            lastPeriodHourBoundaries,
            PeriodWorkouts(Period.AllTime, listOf(workout)),
        )

    /** The hour boundaries of the one workout in [periodHourBoundaries]. */
    private fun hourBoundariesIn(periodHourBoundaries: PeriodHourBoundaries): List<HourBoundary> =
        periodHourBoundaries.workoutHourBoundaries.single().hourBoundaries

    @Test
    fun `reads the last snapshot before each hour boundary`() {
        val expected = hourBoundariesOf(row).map { at ->
            HourBoundary(at, queries.lastSnapshotBefore(workoutId, at).executeAsOneOrNull())
        }

        assertEquals(2, expected.size)
        assertEquals(expected, hourBoundariesIn(readHourBoundariesOf(row)))
    }

    @Test
    fun `takes the last read's hour boundaries when only Health Connect's columns changed`() {
        val lastPeriodHourBoundaries = readHourBoundariesOf(row)
        val writtenRow = row.copy(writtenClientRecordVersion = row.clientRecordVersion)

        val periodHourBoundaries = readHourBoundariesOf(writtenRow, lastPeriodHourBoundaries)

        val lastHourBoundaries = hourBoundariesIn(lastPeriodHourBoundaries)
        lastHourBoundaries.zip(hourBoundariesIn(periodHourBoundaries)) { last, read ->
            assertSame(last, read)
        }
        assertEquals(writtenRow, periodHourBoundaries.workoutHourBoundaries.single().workout)
    }

    @Test
    fun `knows before the read how many hour boundaries it reads`() {
        val earlierRow = row.copy(lastCountedAt = Instant.parse("2026-11-19T12:30:00Z"))
        val lastPeriodHourBoundaries = readHourBoundariesOf(earlierRow)

        assertEquals(1, readerOf(row, lastPeriodHourBoundaries).numberOfHourBoundariesToRead)
        assertEquals(0, readerOf(earlierRow, lastPeriodHourBoundaries).numberOfHourBoundariesToRead)
    }

    @Test
    fun `reads only the hour boundary the open workout just crossed`() {
        val earlierRow = row.copy(lastCountedAt = Instant.parse("2026-11-19T12:30:00Z"))
        val lastPeriodHourBoundaries = readHourBoundariesOf(earlierRow)

        val hourBoundaries = hourBoundariesIn(readHourBoundariesOf(row, lastPeriodHourBoundaries))

        assertSame(hourBoundariesIn(lastPeriodHourBoundaries).single(), hourBoundaries.first())
        assertEquals(hourBoundariesIn(readHourBoundariesOf(row)), hourBoundaries)
    }

    /** A split moves snapshots off the open workout, and ends it. */
    @Test
    fun `reads the hour boundaries again once the workout ended`() {
        val lastPeriodHourBoundaries = readHourBoundariesOf(row)
        val endedRow = row.copy(isEnded = true)

        val hourBoundaries =
            hourBoundariesIn(readHourBoundariesOf(endedRow, lastPeriodHourBoundaries))

        assertNotSame(hourBoundariesIn(lastPeriodHourBoundaries).first(), hourBoundaries.first())
        assertEquals(hourBoundariesIn(lastPeriodHourBoundaries), hourBoundaries)
    }
}
