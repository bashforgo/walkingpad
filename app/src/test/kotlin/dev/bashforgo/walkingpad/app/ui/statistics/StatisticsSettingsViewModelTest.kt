package dev.bashforgo.walkingpad.app.ui.statistics

import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StatisticsSettingsViewModelTest {
    private fun uiStateOf(hourlyCeilings: HourlyCeilings, unitSystem: UnitSystem) =
        StatisticsSettingsUiState(
            StatisticsSettingsState(hourlyCeilings = hourlyCeilings),
            unitSystem,
        )

    @Test
    fun `shows the distance ceiling in the panel's unit, to a tenth`() {
        val setting = uiStateOf(HourlyCeilings(meters = 8047), UnitSystem.IMPERIAL)
            .distanceHourlyCeiling

        assertEquals(5.0, setting.value, absoluteTolerance = 0.001)
        assertEquals(1, setting.numberOfFractionDigits)
        assertTrue(setting.isNonDefault)
    }

    @Test
    fun `shows the default steps ceiling as default`() {
        val setting = uiStateOf(HourlyCeilings.DEFAULT, UnitSystem.METRIC).stepsHourlyCeiling

        assertEquals(6000.0, setting.value)
        assertEquals(20_000.0, setting.maximum)
        assertFalse(setting.isNonDefault)
    }
}
