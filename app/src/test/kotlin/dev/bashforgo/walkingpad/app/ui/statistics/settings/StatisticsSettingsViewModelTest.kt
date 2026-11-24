package dev.bashforgo.walkingpad.app.ui.statistics.settings

import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

class StatisticsSettingsViewModelTest {
    private val today = LocalDate.parse("2026-11-13")

    private fun uiStateOf(
        statisticsSettingsState: StatisticsSettingsState,
        unitSystem: UnitSystem,
    ) = StatisticsSettingsUiState(statisticsSettingsState, unitSystem, today)

    @Test
    fun `sets the distance ceiling in half bins of the panel's unit, up to ten bins`() {
        val setting = uiStateOf(StatisticsSettingsState(), UnitSystem.IMPERIAL)
            .distanceHourlyCeiling

        assertEquals(805L..8041L step 402, setting.settableValues)
    }

    @Test
    fun `sets the steps ceiling in half bins, up to ten bins`() {
        val setting = uiStateOf(StatisticsSettingsState(), UnitSystem.METRIC)
            .stepsHourlyCeiling

        assertEquals(1000L..10_000L step 500, setting.settableValues)
    }

    @Test
    fun `shows a non-default ceiling with its default`() {
        val statisticsSettingsState =
            StatisticsSettingsState(hourlyCeilings = HourlyCeilings(numberOfSteps = 5000))
        val setting = uiStateOf(statisticsSettingsState, UnitSystem.METRIC)
            .stepsHourlyCeiling

        assertEquals(5000, setting.value)
        assertEquals(6000, setting.defaultValue)
        assertTrue(setting.isNonDefault)
    }

    @Test
    fun `shows which charts take a ceiling`() {
        val statisticsSettingsState = StatisticsSettingsState(
            workoutLengthMeasure = Measure.Steps,
            shadedChartMeasure = Measure.Distance,
        )
        val uiState = uiStateOf(statisticsSettingsState, UnitSystem.METRIC)

        assertEquals(
            setOf(
                ChartKind.DIAL,
                ChartKind.SPEED_TRACE,
                ChartKind.DAILY_TOTALS,
                ChartKind.HOURLY_TOTALS,
            ),
            uiState.distanceHourlyCeiling.chartKinds,
        )
        assertEquals(
            setOf(ChartKind.WORKOUT_LENGTH_HISTOGRAM),
            uiState.stepsHourlyCeiling.chartKinds,
        )
    }

    @Test
    fun `uses the distance's hourly ceiling for the charts of speed, no chart set to distance`() {
        val statisticsSettingsState = StatisticsSettingsState(
            workoutLengthMeasure = Measure.Steps,
            shadedChartMeasure = Measure.Steps,
        )
        val setting = uiStateOf(statisticsSettingsState, UnitSystem.METRIC).distanceHourlyCeiling

        assertEquals(setOf(ChartKind.DIAL, ChartKind.SPEED_TRACE), setting.chartKinds)
        assertTrue(setting.isUsed)
    }

    @Test
    fun `sets the daily ceiling in half hours, from one hour to six`() {
        val statisticsSettingsState = StatisticsSettingsState(dailyCeilingHours = 150.minutes)
        val setting = uiStateOf(statisticsSettingsState, UnitSystem.METRIC).dailyCeiling

        assertEquals(3600L..21_600L step 1800, setting.settableValues)
        assertEquals(9000, setting.value)
        assertEquals(7200, setting.defaultValue)
        assertTrue(setting.isUsed)
    }

    @Test
    fun `shows a ceiling no chart takes as not used`() {
        val statisticsSettingsState = StatisticsSettingsState(
            workoutLengthMeasure = Measure.Duration,
            shadedChartMeasure = Measure.Duration,
        )
        val uiState = uiStateOf(statisticsSettingsState, UnitSystem.METRIC)

        assertFalse(uiState.stepsHourlyCeiling.isUsed)
    }
}
