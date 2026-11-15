package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import dev.bashforgo.walkingpad.app.extensions.throttle
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.WorkoutDay
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.workoutDays
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate
import kotlin.time.Duration.Companion.seconds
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

/** Reads the workouts on [dispatcher]. */
class WorkoutsViewModel(dispatcher: CoroutineDispatcher = Dispatchers.IO) : ViewModel() {
    /**
     * Null until read. The open workout's row changes about once a second: the list is read again
     * at most that often.
     */
    val uiState: StateFlow<WorkoutsUiState?> =
        combine(
            History.queries.workoutsNewestFirst()
                .asFlow()
                .throttle(1.seconds)
                .mapToList(dispatcher)
                .map(::workoutDays),
            localDates(),
            Panel.unitSystems,
            StatisticsSettings.states
                .map { statisticsSettingsState -> statisticsSettingsState.dayHeaderMeasure }
                .distinctUntilChanged(),
            ::WorkoutsUiState,
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)
}
