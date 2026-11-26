package dev.bashforgo.walkingpad.app.ui.statistics.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.Dial
import dev.bashforgo.walkingpad.app.statistics.Dials
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.WorkoutDay
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.StatisticsRead
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.localDates
import dev.bashforgo.walkingpad.app.units.UnitSystem
import io.github.oshai.kotlinlogging.KotlinLogging
import java.time.LocalDate
import kotlin.time.measureTimedValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val logger = KotlinLogging.logger {}

/**
 * The Workouts tab: every workout by day, newest first, in the panel's [unitSystem], each day
 * headed by its total of [dayHeaderMeasure], and each workout's [dials] by its id, read with the
 * workouts. A workout without segments, as a record workout, has no dial.
 */
data class WorkoutsUiState(
    val workoutDays: List<WorkoutDay>,
    val dials: Map<Long, Dial>,
    val today: LocalDate,
    val unitSystem: UnitSystem,
    val dayHeaderMeasure: Measure,
)

/**
 * Takes the workouts with their segments from the statistics read
 * ([StatisticsRead.segmentedWorkouts]), and computes the dials on [defaultDispatcher], about
 * once a second during a workout: only the ones whose segments or hourly ceilings changed
 * ([Dials.of]).
 */
class WorkoutsViewModel(defaultDispatcher: CoroutineDispatcher = Dispatchers.Default) :
    ViewModel() {
    /**
     * The last dials computed, kept across collections, so a collector coming back computes only
     * the ones that changed.
     */
    private val mutableLastDials = MutableStateFlow<Dials?>(null)

    /** Null until read. */
    val uiState: StateFlow<WorkoutsUiState?> =
        combine(
            StatisticsRead.segmentedWorkouts,
            StatisticsSettings.states
                .map { statisticsSettingsState -> statisticsSettingsState.hourlyCeilings }
                .distinctUntilChanged(),
            localDates(),
            Panel.unitSystems,
            StatisticsSettings.states
                .map { statisticsSettingsState -> statisticsSettingsState.dayHeaderMeasure }
                .distinctUntilChanged(),
        ) { segmentedWorkouts, hourlyCeilings, today, unitSystem, dayHeaderMeasure ->
            val lastDials = mutableLastDials.value
            val (dials, elapsed) = measureTimedValue {
                Dials.of(segmentedWorkouts, hourlyCeilings, lastDials)
            }
            mutableLastDials.value = dials
            logger.debug {
                val lastDialsByWorkoutId = lastDials?.dialsByWorkoutId.orEmpty()
                val numberOfDialsComputed = dials.dialsByWorkoutId.count { (workoutId, dial) ->
                    dial !== lastDialsByWorkoutId[workoutId]
                }
                "Dials of ${dials.dialsByWorkoutId.size} workouts, $numberOfDialsComputed " +
                    "computed, in $elapsed"
            }
            WorkoutsUiState(
                workoutDays(segmentedWorkouts.workouts),
                dials.dialsByWorkoutId,
                today,
                unitSystem,
                dayHeaderMeasure,
            )
        }
            .flowOn(defaultDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)
}
