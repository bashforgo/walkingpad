package dev.bashforgo.walkingpad.lib

import com.juul.kable.DiscoveredService
import com.juul.kable.State
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.frames.parseProperties
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class WalkingPadTest {
    private val connectRead: Set<Property<*>> = setOf(
        Property.HANDRAIL,
        Property.MAX_WALKING_SPEED,
        Property.MAX_SPEED,
        Property.MCU_VERSION,
        Property.NO_LOAD_STOP
    )

    @Test
    fun readsEverythingOverOneConnection() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            assertEquals(parseDeviceInfo(infoReply), connection.deviceInfo())
            assertEquals(
                PropertyValues(assertNotNull(parseProperties(connectReadReply))),
                connection.properties(connectRead)
            )
            assertEquals(parseStatus(statusReply), connection.status().first())
        }

        assertIs<State.Disconnected>(walkingPad.connectionState.value)
        assertEquals(
            listOf(0xA5, 0xB1, 0xA2),
            peripheral.writes.map { frame ->
                frame[1].toUByte().toInt()
            }
        )
    }

    @Test
    fun reconnectsWhenDiscoveryMissesTheCharacteristics() = runTest {
        val peripheral = fakePeripheral(listOf(emptyList(), walkingPadServices))

        WalkingPad(peripheral).withConnection {}

        assertEquals(2, peripheral.connections)
    }

    @Test
    fun failsAndDisconnectsWhenDiscoveryKeepsMissingThem() = runTest {
        val peripheral = fakePeripheral(listOf(emptyList()))
        val walkingPad = WalkingPad(peripheral)

        assertFailsWith<IllegalStateException> { walkingPad.withConnection {} }

        assertEquals(3, peripheral.connections)
        assertIs<State.Disconnected>(walkingPad.connectionState.value)
    }

    @Test
    fun failsAndDisconnectsWhenNotificationsDontStart() = runTest {
        val walkingPad = WalkingPad(
            FakePeripheral(backgroundScope.coroutineContext, startsNotifying = false) {
                emptyList()
            }
        )

        val failure = assertFailsWith<IllegalStateException> { walkingPad.withConnection {} }

        assertEquals("Notifications didn't start within 5s", failure.message)
        assertIs<State.Disconnected>(walkingPad.connectionState.value)
    }

    @Test
    fun failsWithDisconnectedWhenTheLinkDropsWhileConnecting() = runTest {
        val walkingPad = WalkingPad(
            FakePeripheral(backgroundScope.coroutineContext, startsNotifying = false) {
                emptyList()
            }
        )
        launch {
            delay(1.seconds)
            walkingPad.disconnect()
        }

        assertFailsWith<DisconnectedException> { walkingPad.withConnection {} }
    }

    @Test
    fun failsWithoutRetryingAConnectThatNeverEnds() = runTest {
        val peripheral =
            FakePeripheral(backgroundScope.coroutineContext, connectHangs = true) { emptyList() }

        val failure = assertFailsWith<IllegalStateException> {
            WalkingPad(peripheral).withConnection {}
        }

        assertEquals("Connecting took over 15s", failure.message)
        assertEquals(1, peripheral.connections)
    }

    @Test
    fun refusesAThrottleIntervalThatIsNotPositive() = runTest {
        assertFailsWith<IllegalArgumentException> { WalkingPad(fakePeripheral(), Duration.ZERO) }
    }

    // Replies like the treadmill did in the captures, the info reply split over notifications.
    private fun TestScope.fakePeripheral(
        discoveries: List<List<DiscoveredService>> = listOf(walkingPadServices)
    ) = FakePeripheral(backgroundScope.coroutineContext, discoveries) { request ->
        when (request[1]) {
            0xA5.toByte() -> listOf(
                infoReply.copyOfRange(0, 7),
                infoReply.copyOfRange(7, 20) + recordId
            )

            0xB1.toByte() -> listOf(connectReadReply)

            0xA2.toByte() -> listOf(statusReply)

            else -> emptyList()
        }
    }
}
