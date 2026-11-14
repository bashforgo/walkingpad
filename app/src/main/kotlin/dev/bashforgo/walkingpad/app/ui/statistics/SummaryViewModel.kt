package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.core.text.util.LocalePreferences
import androidx.core.text.util.LocalePreferences.FirstDayOfWeek
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.bashforgo.walkingpad.app.console.Console
import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.app.statistics.BestWorkout
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.PeriodSummary
import dev.bashforgo.walkingpad.app.statistics.localStartOf
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * The Summary tab: the [period]'s workouts summed, against the ones on its compared days, in the
 * console's [unitSystem].
 */
data class SummaryUiState(
    val period: Period,
    val summary: PeriodSummary,
    /** Null where the period compares with nothing, or with days with no workouts. */
    val comparedSummary: PeriodSummary?,
    /** Null in a day, or with no workouts. */
    val bestWorkout: BestWorkout?,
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
 * Reads the workouts on [dispatcher] and sums them on [sumDispatcher], again as they change: the
 * open workout's row changes about once a second, so at most that often. Only the current period
 * and all time move.
 */
class SummaryViewModel(
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
    sumDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val summarySelection =
        MutableStateFlow(SummarySelection(PeriodSize.WEEK, LocalDate.now()))

    /** Null until read. */
    val uiState: StateFlow<SummaryUiState?> =
        combine(
            History.queries.workoutsNewestFirst()
                .asFlow()
                .throttle(1.seconds)
                .mapToList(dispatcher),
            summarySelection,
            localDates(),
            Console.unitSystems,
        ) { workouts, selection, today, unitSystem ->
            summaryUiState(workouts, selection, today, firstDayOfWeek(), unitSystem)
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

/**
 * The Summary of [workouts] for [summarySelection] on [today], with weeks from [firstDayOfWeek].
 * Each workout counts on the local day it started.
 */
internal fun summaryUiState(
    workouts: List<Workout>,
    summarySelection: SummarySelection,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    unitSystem: UnitSystem,
): SummaryUiState {
    val period =
        Period.of(summarySelection.periodSize, summarySelection.anchor, today, firstDayOfWeek)
    val workoutsInPeriod = workouts.filter { workout -> localDateOf(workout) in period }
    val comparedWorkouts = period.comparedDateRange?.let { comparedDateRange ->
        workouts.filter { workout -> localDateOf(workout) in comparedDateRange }
    }.orEmpty()
    val firstDate = workouts.minOfOrNull(::localDateOf) ?: LocalDate.MAX
    return SummaryUiState(
        period = period,
        summary = PeriodSummary.fromWorkouts(workoutsInPeriod),
        comparedSummary = comparedWorkouts.ifEmpty { null }?.let(PeriodSummary::fromWorkouts),
        bestWorkout = if (period.size == PeriodSize.DAY) {
            null
        } else {
            BestWorkout.of(workoutsInPeriod, workouts)
        },
        canShowPrevious = when (period) {
            Period.AllTime -> false
            is Period.Bounded -> firstDate < period.dateRange.start
        },
        today = today,
        unitSystem = unitSystem,
    )
}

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
