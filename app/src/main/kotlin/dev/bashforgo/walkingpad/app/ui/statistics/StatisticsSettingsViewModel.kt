package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StatisticsSettingsViewModel : ViewModel() {
    /** Null until read. */
    val uiState: StateFlow<StatisticsSettingsState?> = StatisticsSettings.states
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)

    fun setDayHeaderMeasure(measure: Measure) {
        viewModelScope.launch { StatisticsSettings.setDayHeaderMeasure(measure) }
    }

    fun setBestWorkoutMeasure(measure: Measure) {
        viewModelScope.launch { StatisticsSettings.setBestWorkoutMeasure(measure) }
    }
}
