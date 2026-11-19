package dev.bashforgo.walkingpad.app.ui.statistics.workouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.WorkoutDay
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.localDates
import dev.bashforgo.walkingpad.app.ui.statistics.utilities.workoutsNewestFirst
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The Workouts tab: every workout by day, newest first, in the panel's [unitSystem], each day
 * headed by its total of [dayHeaderMeasure].
 */
data class WorkoutsUiState(
    val workoutDays: List<WorkoutDay>,
    val today: LocalDate,
    val unitSystem: UnitSystem,
    val dayHeaderMeasure: Measure,
)

/** Reads the workouts on [ioDispatcher], as [workoutsNewestFirst] does. */
class WorkoutsViewModel(ioDispatcher: CoroutineDispatcher = Dispatchers.IO) : ViewModel() {
    /** Null until read. */
    val uiState: StateFlow<WorkoutsUiState?> =
        combine(
            workoutsNewestFirst(ioDispatcher).map(::workoutDays),
            localDates(),
            Panel.unitSystems,
            StatisticsSettings.states
                .map { statisticsSettingsState -> statisticsSettingsState.dayHeaderMeasure }
                .distinctUntilChanged(),
            ::WorkoutsUiState,
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)
}
