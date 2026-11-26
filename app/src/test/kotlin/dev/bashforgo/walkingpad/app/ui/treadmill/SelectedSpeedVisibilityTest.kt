package dev.bashforgo.walkingpad.app.ui.treadmill

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest

class SelectedSpeedVisibilityTest {
    @Test
    fun `hides 1 s after hideLater`() = runTest {
        val visibility = SelectedSpeedVisibility(backgroundScope)
        visibility.show()
        visibility.hideLater()
        delay(999.milliseconds)
        assertTrue(visibility.isShown)
        delay(1.milliseconds)
        assertFalse(visibility.isShown)
    }

    @Test
    fun `stays shown while shown again before the delay ends`() = runTest {
        val visibility = SelectedSpeedVisibility(backgroundScope)
        visibility.show()
        visibility.hideLater()
        delay(500.milliseconds)
        visibility.show()
        delay(1000.milliseconds)
        assertTrue(visibility.isShown)
    }
}
