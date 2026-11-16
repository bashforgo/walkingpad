package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.core.text.util.LocalePreferences
import androidx.core.text.util.LocalePreferences.FirstDayOfWeek
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.app.history.WorkoutSource
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.BestWorkout
import dev.bashforgo.walkingpad.app.statistics.HourBoundary
import dev.bashforgo.walkingpad.app.statistics.HourlyTotals
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.PeriodSummary
import dev.bashforgo.walkingpad.app.statistics.WorkoutHourBoundaries
import dev.bashforgo.walkingpad.app.statistics.WorkoutLengthHistogram
import dev.bashforgo.walkingpad.app.statistics.hourBoundariesOf
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.ui.Loadable
import dev.bashforgo.walkingpad.app.units.UnitSystem
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

private val logger = KotlinLogging.logger {}

/**
 * The Summary tab: the [period]'s workouts summed, against the ones on its compared days, in the
 * panel's [unitSystem].
 */
data class SummaryUiState(
    val period: Period,
    val summary: PeriodSummary,
    /** Null where the period compares with nothing, or with days with no workouts. */
    val comparedSummary: PeriodSummary?,
    /** Null in a day, or with no workouts. */
    val bestWorkout: BestWorkout?,
    /** Null in a day. */
    val workoutLengthHistogram: WorkoutLengthHistogram?,
    /**
     * The period's hourly totals, or while they're read, the last period's (none at first). Null
     * once read with no workout day: no workouts, or only synced ones, which have no snapshots.
     */
    val hourlyTotals: Loadable<HourlyTotals>?,
    /** Whether there are workouts before the period. */
    val canShowPrevious: Boolean,
    val today: LocalDate,
    val unitSystem: UnitSystem,
) {
    val hasWorkouts: Boolean get() = summary.numberOfWorkouts > 0

    /** The days [comparedSummary] covers; null without one. */
    val comparedDateRange: ClosedRange<LocalDate>?
        get() = if (comparedSummary == null) null else period.comparedDateRange

    /** Whether the period ends before the current one, so a later one exists. */
    val canShowNext: Boolean get() = period is Period.Calendar

    /** Whether [bestWorkout] shows the best-of-all indicator: not in all time, where each is. */
    val isBestOfAllIndicatorShown: Boolean
        get() = period != Period.AllTime && (bestWorkout?.isBestOfAll ?: false)
}

/** The [periodSize] the Summary shows, around [anchor]. */
data class SummarySelection(val periodSize: PeriodSize, val anchor: LocalDate)

/**
 * How the Summary shows its workouts: in [unitSystem], as [statisticsSettingsState] has it, weeks
 * from [firstDayOfWeek].
 */
data class SummaryDisplay(
    val unitSystem: UnitSystem,
    val statisticsSettingsState: StatisticsSettingsState,
    val firstDayOfWeek: DayOfWeek,
)

/** The [workoutHourBoundaries] read for [period]'s live workouts. */
data class PeriodHourBoundaries(
    val period: Period,
    val workoutHourBoundaries: List<WorkoutHourBoundaries>,
)

/**
 * Reads the workouts on [dispatcher] and sums them on [sumDispatcher], again as they change: the
 * open workout's row changes about once a second, so at most that often. Only the current period
 * and all time move. The hourly totals read one snapshot per hour boundary inside the period's
 * workouts, again only for a workout whose row changed since: on a period change all, while one
 * is open, its own. Until a new period's are read, the last period's show.
 */
class SummaryViewModel(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val sumDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val summarySelection =
        MutableStateFlow(SummarySelection(PeriodSize.WEEK, LocalDate.now()))

    private val localDates = localDates()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    private val periods: Flow<Period> =
        combine(summarySelection, localDates) { selection, today ->
            Period.of(selection.periodSize, selection.anchor, today, firstDayOfWeek())
        }.distinctUntilChanged()
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    private val workouts = History.queries.workoutsNewestFirst()
        .asFlow()
        .throttle(1.seconds)
        .mapToList(dispatcher)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    /**
     * The hour boundaries of the period's live workouts (synced records have no snapshots), each
     * workout's read again only when its row changed since the last read; null until the first
     * read, kept while nobody collects. One read at a time, the latest waiting. The scan's seed
     * is dropped, so a collector coming back keeps the last read until the next.
     */
    private val periodHourBoundaries: StateFlow<PeriodHourBoundaries?> =
        combine(workouts, periods) { workouts, period ->
            PeriodWorkouts(period, workoutsIn(period, workouts).filter(::isLive))
        }.distinctUntilChanged()
            .conflate()
            .scan<PeriodWorkouts, PeriodHourBoundaries?>(null, ::readHourBoundaries)
            .drop(1)
            .flowOn(dispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)

    private val summaryDisplays: Flow<SummaryDisplay> =
        combine(
            Panel.unitSystems,
            StatisticsSettings.states,
        ) { unitSystem, statisticsSettingsState ->
            SummaryDisplay(unitSystem, statisticsSettingsState, firstDayOfWeek())
        }.distinctUntilChanged()

    /** Null until read. */
    val uiState: StateFlow<SummaryUiState?> =
        combine(
            workouts,
            periods,
            localDates,
            summaryDisplays,
            periodHourBoundaries,
        ) { workouts, period, today, summaryDisplay, periodHourBoundaries ->
            summaryUiState(workouts, period, today, summaryDisplay, periodHourBoundaries)
        }.flowOn(sumDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)

    /** Shows [periodSize] around the same anchor day. */
    fun selectPeriodSize(periodSize: PeriodSize) =
        summarySelection.update { selection -> selection.copy(periodSize = periodSize) }

    fun showPrevious() = summarySelection.update { selection ->
        selection.copy(anchor = selection.periodSize.anchorBefore(selection.anchor))
    }

    fun showNext() = summarySelection.update { selection ->
        selection.copy(anchor = selection.periodSize.anchorAfter(selection.anchor, LocalDate.now()))
    }
}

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
    val (workoutHourBoundaries, readDuration) = measureTimedValue {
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
            "read, in $readDuration"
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
 * The Summary of [workouts] for [period] on [today], as [summaryDisplay] has it, with the last
 * [periodHourBoundaries] read, null before the first. Each workout counts on the local day it
 * started.
 */
internal fun summaryUiState(
    workouts: List<Workout>,
    period: Period,
    today: LocalDate,
    summaryDisplay: SummaryDisplay,
    periodHourBoundaries: PeriodHourBoundaries?,
): SummaryUiState {
    val workoutsInPeriod = workoutsIn(period, workouts)
    val comparedWorkouts = period.comparedDateRange?.let { comparedDateRange ->
        workouts.filter { workout -> localDateOf(workout) in comparedDateRange }
    }.orEmpty()
    val firstDate = workouts.minOfOrNull(::localDateOf) ?: LocalDate.MAX
    val statisticsSettingsState = summaryDisplay.statisticsSettingsState
    return SummaryUiState(
        period = period,
        summary = PeriodSummary.fromWorkouts(workoutsInPeriod),
        comparedSummary = comparedWorkouts.ifEmpty { null }?.let(PeriodSummary::fromWorkouts),
        bestWorkout = if (period.size == PeriodSize.DAY) {
            null
        } else {
            BestWorkout.of(workoutsInPeriod, workouts, statisticsSettingsState.bestWorkoutMeasure)
        },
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

private fun localDateOf(workout: Workout): LocalDate = localStartOf(workout).toLocalDate()

/** The first day of the week by the phone's regional preferences, else its locale's. */
private fun firstDayOfWeek(): DayOfWeek = when (LocalePreferences.getFirstDayOfWeek(true)) {
    FirstDayOfWeek.MONDAY -> DayOfWeek.MONDAY
    FirstDayOfWeek.TUESDAY -> DayOfWeek.TUESDAY
    FirstDayOfWeek.WEDNESDAY -> DayOfWeek.WEDNESDAY
    FirstDayOfWeek.THURSDAY -> DayOfWeek.THURSDAY
    FirstDayOfWeek.FRIDAY -> DayOfWeek.FRIDAY
    FirstDayOfWeek.SATURDAY -> DayOfWeek.SATURDAY
    FirstDayOfWeek.SUNDAY -> DayOfWeek.SUNDAY
    else -> WeekFields.of(Locale.getDefault()).firstDayOfWeek
}
