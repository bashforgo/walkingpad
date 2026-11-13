@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import com.juul.kable.State
import dev.bashforgo.walkingpad.lib.frames.DEVICE_INFO_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.READ_PROPERTIES_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.frames.parseProperties
import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.connectReadFrame
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
import dev.bashforgo.walkingpad.lib.testing.recordIdFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.unchecked.deviceInfo
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class WalkingPadTest {
    private val connectRead: Set<Property<*>> = setOf(
        Property.HANDRAIL,
        Property.MAX_WALKING_SPEED,
        Property.MAX_SPEED,
        Property.MCU_VERSION,
        Property.NO_LOAD_STOP,
    )

    @Test
    fun `reads everything over one connection`() = runTest {
        val peripheral = fakePeripheral()
        val walkingPad = WalkingPad(peripheral)

        walkingPad.withConnection { connection ->
            assertEquals(
                Reply.Received(assertNotNull(parseDeviceInfo(deviceInfoFrame))),
                connection.unchecked.deviceInfo(),
            )
            val connectReadValues = assertNotNull(parseProperties(connectReadFrame))
            assertEquals(
                Reply.Received(PropertyValues.fromRawPropertyValues(connectReadValues)),
                connection.properties(connectRead),
            )
            assertEquals(
                Reply.Received(assertNotNull(parseStatus(statusFrame))),
                connection.status(),
            )
        }

        assertIs<State.Disconnected>(walkingPad.connectionState.value)
        assertEquals(
            listOf(DEVICE_INFO_COMMAND_BYTE, READ_PROPERTIES_COMMAND_BYTE, STATUS_COMMAND_BYTE),
            peripheral.writes.map(ByteArray::command),
        )
    }

    @Test
    fun `fails and disconnects when connecting fails`() = runTest {
        val peripheral = FakePeripheral(
            backgroundScope.coroutineContext,
            shouldFailToConnect = true,
        ) { emptyList() }
        val walkingPad = WalkingPad(peripheral)

        assertFailsWith<IllegalStateException> { walkingPad.withConnection {} }

        assertEquals(1, peripheral.numberOfConnections)
        assertIs<State.Disconnected>(walkingPad.connectionState.value)
    }

    @Test
    fun `fails with DisconnectedException when the link drops while connecting`() = runTest {
        val walkingPad = WalkingPad(
            FakePeripheral(backgroundScope.coroutineContext, shouldStartNotifying = false) {
                emptyList()
            },
        )
        launch {
            delay(1.seconds)
            walkingPad.disconnect()
        }

        assertFailsWith<DisconnectedException> { walkingPad.withConnection {} }
    }

    @Test
    fun `refuses a throttle interval that is not positive`() = runTest {
        assertFailsWith<IllegalArgumentException> { WalkingPad(fakePeripheral(), Duration.ZERO) }
    }

    /** Replies like the treadmill did in the captures, the info reply split over notifications. */
    private fun TestScope.fakePeripheral() =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            when (request.command) {
                DEVICE_INFO_COMMAND_BYTE -> listOf(
                    deviceInfoFrame.copyOfRange(0, 7),
                    deviceInfoFrame.copyOfRange(7, 20) + recordIdFrame,
                )

                READ_PROPERTIES_COMMAND_BYTE -> listOf(connectReadFrame)

                STATUS_COMMAND_BYTE -> listOf(statusFrame)

                else -> emptyList()
            }
        }
}
