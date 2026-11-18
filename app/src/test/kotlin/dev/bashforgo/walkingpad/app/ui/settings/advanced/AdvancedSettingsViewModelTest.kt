package dev.bashforgo.walkingpad.app.ui.settings.advanced

import dev.bashforgo.walkingpad.app.treadmill.Phase
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdvancedSettingsViewModelTest {
    private val ready = AdvancedSettingsUiState(isLive = true, phase = Phase.Ready)

    @Test
    fun `writes while live and ready`() {
        assertTrue(ready.canWrite)
    }

    @Test
    fun `writes nothing during the cooldown`() {
        assertFalse(ready.copy(phase = Phase.Cooldown).canWrite)
    }

    @Test
    fun `writes one setting at a time`() {
        assertFalse(ready.copy(isWriting = true).canWrite)
    }

    @Test
    fun `calibrates from ready`() {
        assertTrue(ready.canCalibrate)
    }

    @Test
    fun `calibrates from standby`() {
        assertTrue(ready.copy(phase = Phase.Standby).canCalibrate)
    }

    @Test
    fun `does not calibrate while the belt runs`() {
        assertFalse(ready.copy(phase = Phase.Running).canCalibrate)
    }

    @Test
    fun `does not calibrate while stale`() {
        assertFalse(ready.copy(isLive = false).canCalibrate)
    }
}
