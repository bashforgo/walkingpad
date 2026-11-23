package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.generic.Loadable
import dev.bashforgo.walkingpad.app.statistics.BestBout
import dev.bashforgo.walkingpad.app.statistics.BestWorkout
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.HourlyTotals
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.PeriodSummary
import dev.bashforgo.walkingpad.app.statistics.WorkoutHourBoundaries
import dev.bashforgo.walkingpad.app.statistics.WorkoutLengthHistogram
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.firstDayOfWeek
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.localDates
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.workoutsNewestFirst
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update

/**
 * The Summary tab: the [period]'s workouts summed, against the ones on its compared days, in the
 * panel's [unitSystem].
 */
data class SummaryUiState(
    val period: Period,
    /**
     * The period's summary after its compared range's, which is null where the period compares
     * with nothing, or with days with no workouts.
     */
    val summaries: Consecutive<PeriodSummary>,
    /** Null in a day, or with no workouts. */
    val bestWorkout: BestWorkout?,
    /** By the best workout's measure, in a day too; null without a bout. */
    val bestBout: BestBout?,
    /** Null in a day. */
    val dailyTotals: DailyTotals?,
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
    val hasWorkouts: Boolean get() = summaries.current.numberOfWorkouts > 0

    /** The days the compared range's summary covers; null without one. */
    val comparedDateRange: ClosedRange<LocalDate>?
        get() = if (summaries.previous == null) null else period.comparedDateRange

    /** Whether the period ends before the current one, so a later one exists. */
    val canShowNext: Boolean get() = period is Period.Calendar

    /** Whether [bestWorkout] shows the best-of-all indicator: not in all time, where each is. */
    val isBestWorkoutOfAllIndicatorShown: Boolean
        get() = period != Period.AllTime && (bestWorkout?.isBestOfAll ?: false)

    /** Whether [bestBout] shows the best-of-all indicator: not in all time, where each is. */
    val isBestBoutOfAllIndicatorShown: Boolean
        get() = period != Period.AllTime && (bestBout?.isBestOfAll ?: false)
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
 * The selected period's Summary, read on [ioDispatcher] and summed on [defaultDispatcher], as
 * [summaryUiStateFlow] has it. Only the current period and all time move.
 */
class SummaryViewModel(
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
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

    private val workouts = workoutsNewestFirst(ioDispatcher)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    /** Null until read. */
    val uiState: StateFlow<SummaryUiState?> = viewModelScope.summaryUiStateFlow(
        workouts,
        periods,
        localDates,
        ioDispatcher,
        defaultDispatcher,
    )

    /** Shows [periodSize] around the same anchor day. */
    fun selectPeriodSize(periodSize: PeriodSize) =
        summarySelection.update { selection -> selection.copy(periodSize = periodSize) }

    fun showPrevious() = summarySelection.update { selection ->
        selection.copy(anchor = selection.periodSize.anchorBefore(selection.anchor))
    }

    fun showNext() = summarySelection.update { selection ->
        selection.copy(anchor = selection.periodSize.anchorAfter(selection.anchor, LocalDate.now()))
    }

    /** Shows the next smaller period around [anchor], one of the shown period's days. */
    fun showSmallerPeriod(anchor: LocalDate) = summarySelection.update { selection ->
        selection.periodSize.smaller?.let { smaller -> SummarySelection(smaller, anchor) }
            ?: selection
    }
}
