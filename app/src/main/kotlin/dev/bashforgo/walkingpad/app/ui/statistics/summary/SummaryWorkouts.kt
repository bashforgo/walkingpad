package dev.bashforgo.walkingpad.app.ui.statistics.summary

import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import dev.bashforgo.walkingpad.app.statistics.localDateOf
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combineTransform
import kotlinx.coroutines.flow.flowOn

/**
 * What a Summary is summed from, but for today and its display: every one of [segmentedWorkouts],
 * as the compared range and the bests of all need them, and the [period] shown, with the
 * [periodHourBoundaries] read last: [period]'s, read for these workouts, or while they're read, the
 * last period's; null before the first read.
 */
data class SummaryWorkouts(
    val segmentedWorkouts: SegmentedWorkouts,
    val period: Period,
    val periodHourBoundaries: PeriodHourBoundaries?,
)

/**
 * Returns each of [segmentedWorkouts] in each of [periods], with the hour boundaries of the
 * period's live workouts (record workouts have no snapshots), read from [queries] on
 * [ioDispatcher] in the same step ([HourBoundaryReader]): an update of the open workout makes one
 * [SummaryWorkouts], and reads no more than the hour boundary it just crossed, if any. A new
 * period with hour boundaries to read comes first with the last period's, then again with its own
 * once read, so only the heat strip waits for the read. The last read outlives a collection, so a
 * collector coming back reads only what changed meanwhile. One read at a time, the newest
 * waiting; one collection at a time, as the last read is shared.
 */
fun summaryWorkoutsOf(
    segmentedWorkouts: Flow<SegmentedWorkouts>,
    periods: Flow<Period>,
    queries: HistoryQueries,
    ioDispatcher: CoroutineDispatcher,
): Flow<SummaryWorkouts> {
    /** The last hour boundaries read, kept across collections. */
    val mutableLastPeriodHourBoundaries = MutableStateFlow<PeriodHourBoundaries?>(null)
    return combineTransform(segmentedWorkouts, periods) { allSegmentedWorkouts, period ->
        val lastPeriodHourBoundaries = mutableLastPeriodHourBoundaries.value
        val liveWorkouts = workoutsIn(period, allSegmentedWorkouts.workouts).filter(::isLive)
        val hourBoundaryReader =
            HourBoundaryReader(lastPeriodHourBoundaries, PeriodWorkouts(period, liveWorkouts))
        val isNewPeriod = lastPeriodHourBoundaries?.period != period
        val isReadPending = hourBoundaryReader.numberOfHourBoundariesToRead > 0
        if (isNewPeriod && isReadPending) {
            emit(SummaryWorkouts(allSegmentedWorkouts, period, lastPeriodHourBoundaries))
        }
        val periodHourBoundaries = hourBoundaryReader.read(queries)
        mutableLastPeriodHourBoundaries.value = periodHourBoundaries
        emit(SummaryWorkouts(allSegmentedWorkouts, period, periodHourBoundaries))
    }.flowOn(ioDispatcher)
}

/** The [workouts] that started in [period], on their local day. */
private fun workoutsIn(period: Period, workouts: List<Workout>): List<Workout> =
    workouts.filter { workout -> localDateOf(workout) in period }

private fun isLive(workout: Workout): Boolean = workout.source == WorkoutSource.LIVE
