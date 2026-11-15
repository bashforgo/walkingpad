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
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.BestWorkout
import dev.bashforgo.walkingpad.app.statistics.HourlyMinutes
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.PeriodSummary
import dev.bashforgo.walkingpad.app.statistics.WorkoutLengthHistogram
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.ui.Loadable
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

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
     * What the time of day shows: the period's, or while they're loading, the last ones read
     * (none at first). Null once read with no minute of running: no workouts, or only synced ones,
     * which have no snapshots.
     */
    val hourlyMinutes: Loadable<HourlyMinutes>?,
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

/** The [hourlyMinutes] read for [period]'s workouts. */
data class PeriodHourlyMinutes(val period: Period, val hourlyMinutes: HourlyMinutes)

/**
 * Reads the workouts on [dispatcher] and sums them on [sumDispatcher], again as they change: the
 * open workout's row changes about once a second, so at most that often. Only the current period
 * and all time move. The minutes the belt ran by hour read every snapshot of the period's ended
 * workouts, so only again on a period change or when one ends; the open workout's, as they
 * change. Until a new period's are read, the last period's show.
 */
@OptIn(ExperimentalCoroutinesApi::class)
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
     * The period's ended workouts' minutes, read once for each [PeriodWorkoutIds], plus the open
     * one's as they change; null until the first read, kept while nobody collects. One flow, so
     * a workout's end swaps its minutes from the one to the other in one value.
     */
    private val periodHourlyMinutes: StateFlow<PeriodHourlyMinutes?> =
        combine(workouts, periods) { workouts, period ->
            PeriodWorkoutIds.of(period, workoutsIn(period, workouts))
        }.distinctUntilChanged()
            .flatMapLatest<PeriodWorkoutIds, PeriodHourlyMinutes?> { periodWorkoutIds ->
                val endedHourlyMinutes = hourlyMinutesOf(periodWorkoutIds.endedWorkoutIds)
                openHourlyMinutesOf(periodWorkoutIds.openWorkoutId).map { openHourlyMinutes ->
                    PeriodHourlyMinutes(
                        periodWorkoutIds.period,
                        endedHourlyMinutes + openHourlyMinutes,
                    )
                }
            }.flowOn(sumDispatcher)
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
            periodHourlyMinutes,
        ) { workouts, period, today, summaryDisplay, periodHourlyMinutes ->
            summaryUiState(workouts, period, today, summaryDisplay, periodHourlyMinutes)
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

    /** Reads the minutes of [workoutIds] on [dispatcher]. */
    private suspend fun hourlyMinutesOf(workoutIds: List<Long>): HourlyMinutes =
        withContext(dispatcher) {
            HourlyMinutes.fromRows(History.queries.minutesWalkedByHour(workoutIds).executeAsList())
        }

    /** The minutes of the open workout [workoutId] as its snapshots come; none without one. */
    private fun openHourlyMinutesOf(workoutId: Long?): Flow<HourlyMinutes> =
        if (workoutId == null) {
            flowOf(HourlyMinutes.NONE)
        } else {
            History.queries.minutesWalkedByHour(listOf(workoutId))
                .asFlow()
                .throttle(1.seconds)
                .mapToList(dispatcher)
                .map(HourlyMinutes::fromRows)
        }
}

/** The IDs of [period]'s ended workouts and of its open one, if any. */
private data class PeriodWorkoutIds(
    val period: Period,
    val endedWorkoutIds: List<Long>,
    val openWorkoutId: Long?,
) {
    companion object {
        fun of(period: Period, workoutsInPeriod: List<Workout>): PeriodWorkoutIds =
            PeriodWorkoutIds(
                period,
                workoutsInPeriod.filter(Workout::isEnded).map(Workout::id),
                workoutsInPeriod.filterNot(Workout::isEnded).firstOrNull()?.id,
            )
    }
}

/**
 * The Summary of [workouts] for [period] on [today], as [summaryDisplay] has it, with the last
 * [periodHourlyMinutes] read, null before the first. Each workout counts on the local day it
 * started.
 */
internal fun summaryUiState(
    workouts: List<Workout>,
    period: Period,
    today: LocalDate,
    summaryDisplay: SummaryDisplay,
    periodHourlyMinutes: PeriodHourlyMinutes?,
): SummaryUiState {
    val workoutsInPeriod = workoutsIn(period, workouts)
    val readHourlyMinutes = periodHourlyMinutes?.hourlyMinutes ?: HourlyMinutes.NONE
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
        hourlyMinutes = when {
            periodHourlyMinutes?.period != period -> Loadable.Loading(readHourlyMinutes)
            readHourlyMinutes.busiestHour == null -> null
            else -> Loadable.Loaded(readHourlyMinutes)
        },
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
