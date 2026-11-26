package dev.bashforgo.walkingpad.app.ui.statistics.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.Dial
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.WorkoutDay
import dev.bashforgo.walkingpad.app.statistics.dialsOf
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.StatisticsRead
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.localDates
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The Workouts tab: every workout by day, newest first, in the panel's [unitSystem], each day
 * headed by its total of [dayHeaderMeasure], and each workout's [dials] by its id, read with the
 * workouts. A workout without segments, as a synced record, has no dial.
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
 * ([StatisticsRead.segmentedWorkouts]), and draws up the dials on [defaultDispatcher], about once
 * a second during a workout.
 */
class WorkoutsViewModel(defaultDispatcher: CoroutineDispatcher = Dispatchers.Default) :
    ViewModel() {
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
            WorkoutsUiState(
                workoutDays(segmentedWorkouts.workouts),
                dialsOf(segmentedWorkouts, hourlyCeilings),
                today,
                unitSystem,
                dayHeaderMeasure,
            )
        }
            .flowOn(defaultDispatcher)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)
}
