package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.DailyTotals
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.WorkoutDay
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.ui.statistics.summary.SummaryUiState
import dev.bashforgo.walkingpad.app.ui.statistics.summary.summaryUiState
import dev.bashforgo.walkingpad.app.ui.statistics.summary.summaryUiStateFlow
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.StatisticsRead
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.firstDayOfWeek
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.localDates
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The statistics settings screen: [statisticsSettingsState], distances in [unitSystem], days
 * relative to [today], with [statisticsSettingsExamples] of what they change; null without
 * workouts.
 */
data class StatisticsSettingsUiState(
    val statisticsSettingsState: StatisticsSettingsState,
    val unitSystem: UnitSystem,
    val today: LocalDate,
    val statisticsSettingsExamples: StatisticsSettingsExamples? = null,
) {
    val distanceHourlyCeiling: CeilingSetting get() = hourlyCeilingSettingOf(Measure.Distance)

    val stepsHourlyCeiling: CeilingSetting get() = hourlyCeilingSettingOf(Measure.Steps)

    /**
     * The daily ceiling's hours, as a duration: from [MINIMUM_DAILY_CEILING_HOURS] to
     * [MAXIMUM_DAILY_CEILING_HOURS], stopping every [DAILY_CEILING_HOURS_STEP]. Every measure's
     * daily ceiling is that many of its hourly ceiling, so the daily totals always take it.
     */
    val dailyCeiling: CeilingSetting
        get() {
            val first = MINIMUM_DAILY_CEILING_HOURS.inWholeSeconds
            val last = MAXIMUM_DAILY_CEILING_HOURS.inWholeSeconds
            return CeilingSetting(
                Measure.Duration,
                statisticsSettingsState.dailyCeilingHours.inWholeSeconds,
                DailyTotals.DEFAULT_DAILY_CEILING_HOURS.inWholeSeconds,
                first..last step DAILY_CEILING_HOURS_STEP.inWholeSeconds,
                setOf(ChartKind.DAILY_TOTALS),
            )
        }

    /**
     * [measure]'s hourly ceiling, settable from one workout length bin width to
     * [MAXIMUM_HOURLY_CEILING_IN_BIN_WIDTHS], stopping at every half bin: the top bin, at twice
     * the ceiling, then starts on a whole bin. In imperial, half a bin is 402.5 m, taken as 402:
     * the last range bin is then a few meters short. Taken by the charts set to [measure]: the
     * daily totals and the hourly totals share the shaded chart measure. The charts of speed, the
     * dial charts and the speed trace, always take distance's, as a speed.
     */
    private fun hourlyCeilingSettingOf(measure: Measure): CeilingSetting {
        val binWidth = measure.binWidthIn(unitSystem)
        val isTakenByChartsOfSpeed = measure == Measure.Distance
        val isShadedChartMeasure = statisticsSettingsState.shadedChartMeasure == measure
        val isWorkoutLengthMeasure = statisticsSettingsState.workoutLengthMeasure == measure
        return CeilingSetting(
            measure,
            measure.hourlyCeilingOf(statisticsSettingsState.hourlyCeilings),
            measure.hourlyCeilingOf(HourlyCeilings.DEFAULT),
            binWidth..binWidth * MAXIMUM_HOURLY_CEILING_IN_BIN_WIDTHS step binWidth / 2,
            buildSet {
                if (isTakenByChartsOfSpeed) {
                    add(ChartKind.DIAL)
                    add(ChartKind.SPEED_TRACE)
                }
                if (isShadedChartMeasure) {
                    add(ChartKind.DAILY_TOTALS)
                    add(ChartKind.HOURLY_TOTALS)
                }
                if (isWorkoutLengthMeasure) add(ChartKind.WORKOUT_LENGTH_HISTOGRAM)
            },
        )
    }
}

/** The most an hourly ceiling takes, in workout length bin widths: past any hour on foot. */
private const val MAXIMUM_HOURLY_CEILING_IN_BIN_WIDTHS = 10L

private val MINIMUM_DAILY_CEILING_HOURS = 1.hours

/** Three workouts of two hours, each ended by the cooldown. */
private val MAXIMUM_DAILY_CEILING_HOURS = 6.hours

private val DAILY_CEILING_HOURS_STEP = 30.minutes

/**
 * What the statistics settings change, shown on the newest workouts: the [newestWorkoutDay], and
 * the Summary of the week it's in ([summaryUiState]), as set.
 */
data class StatisticsSettingsExamples(
    val newestWorkoutDay: WorkoutDay,
    val summaryUiState: SummaryUiState,
)

/**
 * Takes the workouts from the statistics read ([StatisticsRead.segmentedWorkouts]) and sums the
 * examples' on [defaultDispatcher], their hour boundaries read on [ioDispatcher], as
 * [summaryUiStateFlow] does: the newest workout's week, or the last 7 days if it's today's.
 */
class StatisticsSettingsViewModel(
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {
    private val workouts = StatisticsRead.segmentedWorkouts.map { segmentedWorkouts ->
        segmentedWorkouts.workouts
    }

    private val localDates = localDates()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    /** The week of the newest workout, as the Summary's weeks; none without workouts. */
    private val examplePeriods: Flow<Period> =
        combine(workouts, localDates) { workouts, today ->
            workouts.firstOrNull()?.let { newestWorkout ->
                Period.of(PeriodSize.WEEK, newestWorkout, today, firstDayOfWeek())
            }
        }.filterNotNull()
            .distinctUntilChanged()
            .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    private val statisticsSettingsExamples: Flow<StatisticsSettingsExamples?> =
        combine(
            workouts,
            viewModelScope.summaryUiStateFlow(
                StatisticsRead.segmentedWorkouts,
                examplePeriods,
                localDates,
                ioDispatcher,
                defaultDispatcher,
            ),
        ) { workouts, summaryUiState ->
            val newestWorkoutDay = workoutDays(workouts).firstOrNull()
            if (newestWorkoutDay == null || summaryUiState == null) {
                null
            } else {
                StatisticsSettingsExamples(newestWorkoutDay, summaryUiState)
            }
        }.flowOn(defaultDispatcher)

    /** Null until read. */
    val uiState: StateFlow<StatisticsSettingsUiState?> =
        combine(
            StatisticsSettings.states,
            Panel.unitSystems,
            localDates,
            statisticsSettingsExamples,
            ::StatisticsSettingsUiState,
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)

    fun setDayHeaderMeasure(measure: Measure) {
        viewModelScope.launch { StatisticsSettings.setDayHeaderMeasure(measure) }
    }

    fun setBestWorkoutMeasure(measure: Measure) {
        viewModelScope.launch { StatisticsSettings.setBestWorkoutMeasure(measure) }
    }

    fun setWorkoutLengthMeasure(measure: Measure) {
        viewModelScope.launch { StatisticsSettings.setWorkoutLengthMeasure(measure) }
    }

    fun setShadedChartMeasure(measure: Measure) {
        viewModelScope.launch { StatisticsSettings.setShadedChartMeasure(measure) }
    }

    fun setDistanceHourlyCeiling(meters: Long) {
        viewModelScope.launch { StatisticsSettings.setDistanceHourlyCeiling(meters) }
    }

    fun resetDistanceHourlyCeilingToDefault() {
        viewModelScope.launch { StatisticsSettings.setDistanceHourlyCeiling(null) }
    }

    fun setStepsHourlyCeiling(numberOfSteps: Long) {
        viewModelScope.launch { StatisticsSettings.setStepsHourlyCeiling(numberOfSteps) }
    }

    fun resetStepsHourlyCeilingToDefault() {
        viewModelScope.launch { StatisticsSettings.setStepsHourlyCeiling(null) }
    }

    /** Sets the daily ceiling's hours to [seconds], as its setting counts them. */
    fun setDailyCeiling(seconds: Long) {
        viewModelScope.launch { StatisticsSettings.setDailyCeilingHours(seconds.seconds) }
    }

    fun resetDailyCeilingToDefault() {
        viewModelScope.launch {
            StatisticsSettings.setDailyCeilingHours(DailyTotals.DEFAULT_DAILY_CEILING_HOURS)
        }
    }
}
