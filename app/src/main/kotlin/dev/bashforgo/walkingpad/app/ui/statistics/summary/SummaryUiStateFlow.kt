package dev.bashforgo.walkingpad.app.ui.statistics.summary

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.generic.Loadable
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.Amount
import dev.bashforgo.walkingpad.app.statistics.BestBout
import dev.bashforgo.walkingpad.app.statistics.BestWorkout
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.HourBoundary
import dev.bashforgo.walkingpad.app.statistics.HourlyTotals
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.PeriodSummary
import dev.bashforgo.walkingpad.app.statistics.SegmentedWorkouts
import dev.bashforgo.walkingpad.app.statistics.WorkoutHourBoundaries
import dev.bashforgo.walkingpad.app.statistics.WorkoutLengthHistogram
import dev.bashforgo.walkingpad.app.statistics.hourBoundariesOf
import dev.bashforgo.walkingpad.app.statistics.localDateOf
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.firstDayOfWeek
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.segmentedWorkoutsOf
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.LocalDate
import kotlin.time.measureTimedValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn

private val logger = KotlinLogging.logger {}

/**
 * The Summary of each of [periods] over [workouts] on each of [localDates], in the panel's unit
 * system and as the statistics settings have it, summed on [defaultDispatcher] again as any of
 * them changes; null until read, kept in this scope while collected, as a coroutine builder is.
 * The workouts' stored segments are read on [ioDispatcher] with them, and the open workout's come
 * from the history's segmented open workout, as [segmentedWorkoutsOf] does. The hour boundaries
 * the hourly totals are summed from are read on [ioDispatcher] too, as [periodHourBoundariesOf]
 * does, the open workout's from its row as [workouts] has it; until a new period's are read, the
 * last period's show.
 */
fun CoroutineScope.summaryUiStateFlow(
    workouts: Flow<List<Workout>>,
    periods: Flow<Period>,
    localDates: Flow<LocalDate>,
    ioDispatcher: CoroutineDispatcher,
    defaultDispatcher: CoroutineDispatcher,
): StateFlow<SummaryUiState?> {
    val summaryDisplays: Flow<SummaryDisplay> =
        combine(
            Panel.unitSystems,
            StatisticsSettings.states,
        ) { unitSystem, statisticsSettingsState ->
            SummaryDisplay(unitSystem, statisticsSettingsState, firstDayOfWeek())
        }.distinctUntilChanged()
    return combine(
        segmentedWorkoutsOf(
            workouts,
            History.segmentedOpenWorkout,
            History.queries,
            ioDispatcher,
        ),
        periods,
        localDates,
        summaryDisplays,
        periodHourBoundariesOf(workouts, periods, ioDispatcher),
        ::summaryUiState,
    ).flowOn(defaultDispatcher)
        .stateIn(this, SharingStarted.WhileSubscribed(), initialValue = null)
}

/**
 * The hour boundaries of each of [periods]' live workouts in [workouts] (synced records have no
 * snapshots), read on [ioDispatcher], each workout's again only when its row changed since the
 * last read: on a period change all, while one is open, its own. Null until the first read, kept
 * in this scope while nobody collects. One read at a time, the latest waiting. The scan's seed is
 * dropped, so a collector coming back keeps the last read until the next.
 */
private fun CoroutineScope.periodHourBoundariesOf(
    workouts: Flow<List<Workout>>,
    periods: Flow<Period>,
    ioDispatcher: CoroutineDispatcher,
): StateFlow<PeriodHourBoundaries?> = combine(workouts, periods) { allWorkouts, period ->
    PeriodWorkouts(period, workoutsIn(period, allWorkouts).filter(::isLive))
}.distinctUntilChanged()
    .conflate()
    .scan<PeriodWorkouts, PeriodHourBoundaries?>(null, ::readHourBoundaries)
    .drop(1)
    .flowOn(ioDispatcher)
    .stateIn(this, SharingStarted.WhileSubscribed(), initialValue = null)

/** [period]'s [workouts]. */
private data class PeriodWorkouts(val period: Period, val workouts: List<Workout>)

/**
 * Reads the hour boundaries of [periodWorkouts], in one transaction, taking a workout's from
 * [lastPeriodHourBoundaries] where its row is the same.
 */
private fun readHourBoundaries(
    lastPeriodHourBoundaries: PeriodHourBoundaries?,
    periodWorkouts: PeriodWorkouts,
): PeriodHourBoundaries {
    val lastWorkoutHourBoundaries = lastPeriodHourBoundaries?.workoutHourBoundaries.orEmpty()
        .associateBy(WorkoutHourBoundaries::workout)
    val (workoutHourBoundaries, elapsed) = measureTimedValue {
        History.queries.transactionWithResult {
            periodWorkouts.workouts.map { workout ->
                lastWorkoutHourBoundaries[workout] ?: readWorkoutHourBoundaries(workout)
            }
        }
    }
    logger.debug {
        val numberOfWorkoutsRead =
            periodWorkouts.workouts.count { workout -> workout !in lastWorkoutHourBoundaries }
        "Hour boundaries of ${periodWorkouts.workouts.size} workouts, $numberOfWorkoutsRead " +
            "read, in $elapsed"
    }
    return PeriodHourBoundaries(periodWorkouts.period, workoutHourBoundaries)
}

/**
 * Reads [workout]'s last snapshot before each of its hour boundaries: one query each, an index
 * seek, so a period reads one per hour a workout crossed, never its other snapshots.
 */
private fun readWorkoutHourBoundaries(workout: Workout) = WorkoutHourBoundaries(
    workout,
    hourBoundariesOf(workout).map { at ->
        HourBoundary(at, History.queries.lastSnapshotBefore(workout.id, at).executeAsOneOrNull())
    },
)

private fun isLive(workout: Workout): Boolean = workout.source == WorkoutSource.LIVE

/**
 * The Summary of [segmentedWorkouts] for [period] on [today], as [summaryDisplay] has it, with the
 * last [periodHourBoundaries] read, null before the first. Each workout counts on the local day
 * it started.
 */
fun summaryUiState(
    segmentedWorkouts: SegmentedWorkouts,
    period: Period,
    today: LocalDate,
    summaryDisplay: SummaryDisplay,
    periodHourBoundaries: PeriodHourBoundaries?,
): SummaryUiState {
    val workouts = segmentedWorkouts.workouts
    val segmentedWorkoutsInPeriod =
        segmentedWorkouts.filter { workout -> localDateOf(workout) in period }
    val workoutsInPeriod = segmentedWorkoutsInPeriod.workouts
    val comparedWorkouts = period.comparedDateRange?.let { comparedDateRange ->
        segmentedWorkouts.filter { workout -> localDateOf(workout) in comparedDateRange }
    }
    val firstDate = workouts.minOfOrNull(::localDateOf) ?: LocalDate.MAX
    val statisticsSettingsState = summaryDisplay.statisticsSettingsState
    val bestWorkoutMeasure = statisticsSettingsState.bestWorkoutMeasure
    return SummaryUiState(
        period = period,
        summaries = Consecutive(
            comparedWorkouts?.takeIf { compared -> compared.workouts.isNotEmpty() },
            segmentedWorkoutsInPeriod,
        ).map(PeriodSummary::fromSegmentedWorkouts),
        bestWorkout = if (period.size == PeriodSize.DAY) {
            null
        } else {
            BestWorkout.of(
                segmentedWorkoutsInPeriod,
                segmentedWorkouts,
                bestWorkoutMeasure,
                statisticsSettingsState.hourlyCeilings,
            )
        },
        bestBout = BestBout.of(segmentedWorkoutsInPeriod, segmentedWorkouts, bestWorkoutMeasure),
        dailyTotals = dailyTotalsOf(workouts, period, today, summaryDisplay),
        workoutLengthHistogram = if (period.size == PeriodSize.DAY) {
            null
        } else {
            workoutLengthHistogramOf(workoutsInPeriod, workouts, period, today, summaryDisplay)
        },
        hourlyTotals = hourlyTotalsOf(period, statisticsSettingsState, periodHourBoundaries),
        canShowPrevious = when (period) {
            Period.AllTime -> false
            is Period.Bounded -> firstDate < period.dateRange.start
        },
        today = today,
        unitSystem = summaryDisplay.unitSystem,
    )
}

/**
 * [workouts]' daily totals in [period] on [today], in the shaded chart measure, as
 * [summaryDisplay] has it; null for a day, which has none.
 */
private fun dailyTotalsOf(
    workouts: List<Workout>,
    period: Period,
    today: LocalDate,
    summaryDisplay: SummaryDisplay,
): DailyTotals? {
    val statisticsSettingsState = summaryDisplay.statisticsSettingsState
    val measure = statisticsSettingsState.shadedChartMeasure
    val dailyCeiling = measure.dailyCeilingOf(
        statisticsSettingsState.hourlyCeilings,
        statisticsSettingsState.dailyCeilingHours,
    )
    return DailyTotals.of(
        workouts,
        period,
        today,
        summaryDisplay.firstDayOfWeek,
        Amount(measure, dailyCeiling),
    )
}

/**
 * [workoutsInPeriod] by their length, against each period of [workouts] the size of [period] on
 * [today], as [summaryDisplay] has it.
 */
private fun workoutLengthHistogramOf(
    workoutsInPeriod: List<Workout>,
    workouts: List<Workout>,
    period: Period,
    today: LocalDate,
    summaryDisplay: SummaryDisplay,
): WorkoutLengthHistogram {
    val workoutsByPeriod = workouts.groupBy { workout ->
        Period.of(period.size, workout, today, summaryDisplay.firstDayOfWeek)
    }
    val statisticsSettingsState = summaryDisplay.statisticsSettingsState
    return WorkoutLengthHistogram.of(
        workoutsInPeriod,
        workoutsByPeriod,
        statisticsSettingsState.workoutLengthMeasure,
        statisticsSettingsState.hourlyCeilings,
        summaryDisplay.unitSystem,
    )
}

/**
 * The hourly totals in the shaded chart measure of [statisticsSettingsState], from
 * [periodHourBoundaries]: loaded if read for [period], else loading (none before the first read);
 * null once read with no workout day.
 */
private fun hourlyTotalsOf(
    period: Period,
    statisticsSettingsState: StatisticsSettingsState,
    periodHourBoundaries: PeriodHourBoundaries?,
): Loadable<HourlyTotals>? {
    val hourlyTotals = HourlyTotals.of(
        periodHourBoundaries?.workoutHourBoundaries.orEmpty(),
        statisticsSettingsState.shadedChartMeasure,
        statisticsSettingsState.hourlyCeilings,
    )
    return when {
        periodHourBoundaries?.period != period -> Loadable.Loading(hourlyTotals)
        hourlyTotals.numberOfWorkoutDays == 0 -> null
        else -> Loadable.Loaded(hourlyTotals)
    }
}

/** The [workouts] that started in [period], on their local day. */
private fun workoutsIn(period: Period, workouts: List<Workout>): List<Workout> =
    workouts.filter { workout -> localDateOf(workout) in period }
