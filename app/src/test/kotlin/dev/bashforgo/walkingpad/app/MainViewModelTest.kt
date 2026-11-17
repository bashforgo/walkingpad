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
        assertEquals(
            MainUiState.Associated(LinkState.Up, canOpenSettings = true),
            mainUiState(MAC_ADDRESS, true, LinkState.Up, TreadmillState()),
        )
    }

    @Test
    fun `opens settings while running`() {
        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, treadmillStateOf(running))

        assertEquals(MainUiState.Associated(LinkState.Up, canOpenSettings = true), associated)
    }

    @Test
    fun `hides settings while the error shows alone`() {
        val error = running.copy(errorCode = ErrorCode.LOW_VOLTAGE)

        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, treadmillStateOf(error))

        assertEquals(MainUiState.Associated(LinkState.Up, canOpenSettings = false), associated)
    }

    @Test
    fun `hides settings for the last-seen error`() {
        val error = running.copy(errorCode = ErrorCode.LOW_VOLTAGE)
        val staleState = treadmillStateOf(error).linkChanged()

        val associated = mainUiState(MAC_ADDRESS, true, LinkState.Up, staleState)

        assertEquals(MainUiState.Associated(LinkState.Up, canOpenSettings = false), associated)
    }

    private fun treadmillStateOf(status: Status): TreadmillState =
        TreadmillState().received(status, Instant.parse("2026-11-03T08:00:00Z"))
}

private const val MAC_ADDRESS = "AA:BB:CC:DD:EE:FF"
