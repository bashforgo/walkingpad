package dev.bashforgo.walkingpad.app.ui.statistics.summary

import dev.bashforgo.walkingpad.app.history.inMemoryQueries
import dev.bashforgo.walkingpad.app.history.insertLiveWorkout
import dev.bashforgo.walkingpad.app.history.workoutFixture45
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SummaryWorkoutsTest {
    private val queries = inMemoryQueries()

    /** Workout 45, open, on 2026-11-19 from 11:22:31 to 13:42:05: two hour boundaries. */
    private val row = queries.workoutWithId(insertLiveWorkout(queries, workoutFixture45))
        .executeAsOne()

    private val segmentedWorkouts = MutableStateFlow(SegmentedWorkouts(listOf(row), emptyMap()))

    private val periods = MutableStateFlow<Period>(Period.AllTime)

    /** A day without workouts. */
    private val emptyDay = Period.of(
        PeriodSize.DAY,
        LocalDate.parse("2026-11-01"),
        today = LocalDate.parse("2026-11-20"),
        DayOfWeek.MONDAY,
    )

    /** Collects [summaryWorkouts] into [collectedSummaryWorkouts] until canceled. */
    private fun TestScope.collect(
        summaryWorkouts: Flow<SummaryWorkouts>,
        collectedSummaryWorkouts: MutableList<SummaryWorkouts>,
    ): Job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
        summaryWorkouts.toList(collectedSummaryWorkouts)
    }

    private fun TestScope.collectableSummaryWorkouts(): Flow<SummaryWorkouts> = summaryWorkoutsOf(
        segmentedWorkouts,
        periods,
        queries,
        UnconfinedTestDispatcher(testScheduler),
    )

    @Test
    fun `comes first with the last period's hour boundaries while a new period's are read`() =
        runTest {
            val collectedSummaryWorkouts = mutableListOf<SummaryWorkouts>()
            collect(collectableSummaryWorkouts(), collectedSummaryWorkouts)

            assertEquals(2, collectedSummaryWorkouts.size)
            assertNull(collectedSummaryWorkouts.first().periodHourBoundaries)
            val periodHourBoundaries = collectedSummaryWorkouts.last().periodHourBoundaries
            assertEquals(Period.AllTime, periodHourBoundaries?.period)
            val workoutHourBoundaries = periodHourBoundaries?.workoutHourBoundaries?.single()
            assertEquals(2, workoutHourBoundaries?.hourBoundaries?.size)
        }

    @Test
    fun `comes once on a new period with no hour boundary to read`() = runTest {
        val collectedSummaryWorkouts = mutableListOf<SummaryWorkouts>()
        collect(collectableSummaryWorkouts(), collectedSummaryWorkouts)

        periods.value = emptyDay

        assertEquals(3, collectedSummaryWorkouts.size)
        assertEquals(emptyDay, collectedSummaryWorkouts.last().periodHourBoundaries?.period)
    }

    @Test
    fun `comes once for each update of the workouts`() = runTest {
        val collectedSummaryWorkouts = mutableListOf<SummaryWorkouts>()
        collect(collectableSummaryWorkouts(), collectedSummaryWorkouts)

        val writtenRow = row.copy(writtenClientRecordVersion = row.clientRecordVersion)
        segmentedWorkouts.value = SegmentedWorkouts(listOf(writtenRow), emptyMap())

        assertEquals(3, collectedSummaryWorkouts.size)
        val workouts = collectedSummaryWorkouts.last().segmentedWorkouts.workouts
        assertEquals(writtenRow, workouts.single())
    }

    @Test
    fun `keeps the last read for a collector coming back`() = runTest {
        val summaryWorkouts = collectableSummaryWorkouts()
        val firstCollection = mutableListOf<SummaryWorkouts>()
        collect(summaryWorkouts, firstCollection).cancel()
        val secondCollection = mutableListOf<SummaryWorkouts>()

        collect(summaryWorkouts, secondCollection)

        val lastHourBoundaries =
            firstCollection.last().periodHourBoundaries?.workoutHourBoundaries?.single()
        val hourBoundaries =
            secondCollection.single().periodHourBoundaries?.workoutHourBoundaries?.single()
        assertSame(
            lastHourBoundaries?.hourBoundaries?.first(),
            hourBoundaries?.hourBoundaries?.first(),
        )
    }
}
