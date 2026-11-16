package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.panel.Panel
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettings
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.app.units.tenthsOf
import dev.bashforgo.walkingpad.app.units.valueOfTenths
import kotlin.math.roundToLong
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The statistics settings screen: [statisticsSettingsState], distances in [unitSystem]. */
data class StatisticsSettingsUiState(
    val statisticsSettingsState: StatisticsSettingsState,
    val unitSystem: UnitSystem,
) {
    private val hourlyCeilings get() = statisticsSettingsState.hourlyCeilings

    /** The hourly distance ceiling, in [unitSystem]'s unit, to a tenth. */
    val distanceHourlyCeiling: HourlyCeilingSetting
        get() = HourlyCeilingSetting(
            distanceIn(Measure.Distance.hourlyCeilingOf(hourlyCeilings).toUInt()),
            distanceIn(Measure.Distance.hourlyCeilingOf(HourlyCeilings.DEFAULT).toUInt()),
            distanceIn(MAXIMUM_HOURLY_CEILING_METERS),
            numberOfFractionDigits = 1,
        )

    /** The hourly steps ceiling, in whole steps. */
    val stepsHourlyCeiling: HourlyCeilingSetting
        get() = HourlyCeilingSetting(
            Measure.Steps.hourlyCeilingOf(hourlyCeilings).toDouble(),
            Measure.Steps.hourlyCeilingOf(HourlyCeilings.DEFAULT).toDouble(),
            MAXIMUM_HOURLY_CEILING_NUMBER_OF_STEPS.toDouble(),
            numberOfFractionDigits = 0,
        )

    private fun distanceIn(meters: UInt): Double = unitSystem.distanceValueOf(Distance(meters))
}

class StatisticsSettingsViewModel : ViewModel() {
    /** Null until read. */
    val uiState: StateFlow<StatisticsSettingsUiState?> =
        combine(StatisticsSettings.states, Panel.unitSystems, ::StatisticsSettingsUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)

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

    /** Sets the hourly distance ceiling to [value] of the shown unit, to a tenth; else nothing. */
    fun setDistanceHourlyCeiling(value: Double) {
        val unitSystem = uiState.value?.unitSystem ?: return
        val distance = unitSystem.distanceOf(valueOfTenths(tenthsOf(value)))
        viewModelScope.launch {
            StatisticsSettings.setDistanceHourlyCeiling(distance.meters.toLong())
        }
    }

    fun resetDistanceHourlyCeilingToDefault() {
        viewModelScope.launch { StatisticsSettings.setDistanceHourlyCeiling(null) }
    }

    /** Sets the hourly steps ceiling to [value], rounded. */
    fun setStepsHourlyCeiling(value: Double) {
        viewModelScope.launch { StatisticsSettings.setStepsHourlyCeiling(value.roundToLong()) }
    }

    fun resetStepsHourlyCeilingToDefault() {
        viewModelScope.launch { StatisticsSettings.setStepsHourlyCeiling(null) }
    }
}

/**
 * The most an hourly distance ceiling takes: 30 km, past any hour on foot, so the workout length
 * chart stays under a hundred bins.
 */
private const val MAXIMUM_HOURLY_CEILING_METERS = 30_000u

/** The most an hourly steps ceiling takes: 20,000, past any hour on foot. */
private const val MAXIMUM_HOURLY_CEILING_NUMBER_OF_STEPS = 20_000L
