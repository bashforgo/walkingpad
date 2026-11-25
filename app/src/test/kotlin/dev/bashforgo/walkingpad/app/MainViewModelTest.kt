@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.app.association.isLocationEnabled
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.linkChanged
import dev.bashforgo.walkingpad.app.treadmill.received
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance as TreadmillDistance
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Status
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.speedOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class MainViewModelTest {
    private val running = Status(
        beltState = BeltState.RUNNING,
        speed = speedOf(3.5),
        mode = Mode.MANUAL,
        duration = 12.minutes,
        distance = TreadmillDistance(70u),
        numberOfSteps = 1100u,
        errorCode = ErrorCode.NONE,
        remoteKey = RemoteKey.NONE,
    )

    @Test
    fun `shows the association screen without an association`() {
        assertEquals(
            MainUiState.NotAssociated(isLocationEnabled = true),
            mainUiState(null, isLocationEnabled = true, LinkState.Up, treadmillStateOf(running)),
        )
    }

    @Test
    fun `opens settings before the first status`() {
        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, TreadmillState())

        assertTrue(assertIs<MainUiState.Associated>(associated).canOpenSettings)
    }

    @Test
    fun `opens settings while running`() {
        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, treadmillStateOf(running))

        assertTrue(assertIs<MainUiState.Associated>(associated).canOpenSettings)
    }

    @Test
    fun `hides settings while the error shows alone`() {
        val error = running.copy(errorCode = ErrorCode.LOW_VOLTAGE)

        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, treadmillStateOf(error))

        assertFalse(assertIs<MainUiState.Associated>(associated).canOpenSettings)
    }

    @Test
    fun `hides settings for the last-seen error`() {
        val error = running.copy(errorCode = ErrorCode.LOW_VOLTAGE)
        val staleState = treadmillStateOf(error).linkChanged()

        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, staleState)

        assertFalse(assertIs<MainUiState.Associated>(associated).canOpenSettings)
    }

    @Test
    fun `hides the readout layout button in standby`() {
        val standby = running.copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY)

        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, treadmillStateOf(standby))

        assertFalse(assertIs<MainUiState.Associated>(associated).canOpenReadoutLayout)
    }

    @Test
    fun `hides the readout layout button before the first status`() {
        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, TreadmillState())

        assertFalse(assertIs<MainUiState.Associated>(associated).canOpenReadoutLayout)
    }

    @Test
    fun `hides the readout layout button while the error shows alone`() {
        val error = running.copy(errorCode = ErrorCode.LOW_VOLTAGE)

        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, treadmillStateOf(error))

        assertFalse(assertIs<MainUiState.Associated>(associated).canOpenReadoutLayout)
    }

    @Test
    fun `shows the readout layout button over the last-seen readouts`() {
        val staleState = treadmillStateOf(running).linkChanged()

        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, staleState)

        assertTrue(assertIs<MainUiState.Associated>(associated).canOpenReadoutLayout)
    }

    private fun treadmillStateOf(status: Status): TreadmillState =
        TreadmillState().received(status, Instant.parse("2026-11-03T08:00:00Z"))
}

private const val MAC_ADDRESS = "AA:BB:CC:DD:EE:FF"
