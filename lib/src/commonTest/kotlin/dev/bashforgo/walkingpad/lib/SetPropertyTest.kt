@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.READ_PROPERTIES_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.STATUS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.WRITE_PROPERTY_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.propertyWriteRequest
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.childLockOnFrame
import dev.bashforgo.walkingpad.lib.testing.connectReadFrame
import dev.bashforgo.walkingpad.lib.testing.maximumSpeedFrame
import dev.bashforgo.walkingpad.lib.testing.raisedMaximumWalkingSpeedFrame
import dev.bashforgo.walkingpad.lib.testing.readyManualFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.startupTypeFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.value
import dev.bashforgo.walkingpad.lib.unchecked.setProperty
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SetPropertyTest {
    @Test
    fun `setProperty takes the write's echo as the read-back`() = runTest {
        val peripheral = echoingPeripheral(maximumSpeedFrame)

        val readBack = peripheral.withConnection {
            unchecked.setProperty(Property.MAXIMUM_SPEED, speedOf(12.0))
        }

        assertEquals(Reply.Received(speedOf(12.0)), readBack)
        assertEquals(listOf(value("F7 B3 02 18 78 45 FD")), peripheral.writtenFrames)
    }

    @Test
    fun `setProperty returns the value the treadmill raised it to`() = runTest {
        val peripheral = echoingPeripheral(raisedMaximumWalkingSpeedFrame)

        val readBack = peripheral.withConnection {
            unchecked.setProperty(Property.MAXIMUM_WALKING_SPEED, speedOf(1.6))
        }

        assertEquals(Reply.Received(speedOf(2.0)), readBack)
    }

    @Test
    fun `setProperty finds its echo among other values`() = runTest {
        val peripheral = echoingPeripheral(childLockOnFrame)

        val readBack = peripheral.withConnection {
            unchecked.setProperty(Property.CHILD_LOCK, true)
        }

        assertEquals(Reply.Received(true), readBack)
    }

    @Test
    fun `setProperty reads it back without an echo`() = runTest {
        val peripheral = fakePeripheral(startupTypeFrame)

        val readBack = peripheral.withConnection {
            unchecked.setProperty(Property.STARTUP_TYPE, StartupType.REMOTE_CONTROL)
        }

        assertEquals(Reply.Received(StartupType.REMOTE_CONTROL), readBack)
        assertEquals(
            listOf(value("F7 B3 02 13 00 C8 FD"), value("F7 B1 01 13 C5 FD")),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun `setProperty is NoReply when nothing replies`() = runTest {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext) { emptyList() }

        val readBack = peripheral.withConnection {
            unchecked.setProperty(Property.STARTUP_TYPE, StartupType.REMOTE_CONTROL)
        }

        assertEquals(Reply.NoReply, readBack)
    }

    @Test
    fun `setProperty sends nothing for a value it refuses`() = runTest {
        val peripheral = fakePeripheral(startupTypeFrame)

        assertFailsWith<IllegalArgumentException> {
            peripheral.withConnection {
                unchecked.setProperty(Property.PANEL, emptySet())
            }
        }
        assertEquals(emptyList(), peripheral.writtenFrames)
    }

    @Test
    fun `speeds are sent in tenths of a kmh`() = runTest {
        val peripheral = fakePeripheral(connectReadFrame)

        val readBack = peripheral.withConnection {
            unchecked.setProperty(Property.MAXIMUM_SPEED, speedOf(12.0))
        }

        assertEquals(Reply.Received(speedOf(12.0)), readBack)
        assertEquals(
            listOf(value("F7 B3 02 18 78 45 FD"), value("F7 B1 01 18 CA FD")),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun `speeds over one byte can't be set`() = runTest {
        val peripheral = fakePeripheral(connectReadFrame)

        assertFailsWith<IllegalArgumentException> {
            peripheral.withConnection {
                unchecked.setProperty(Property.MAXIMUM_SPEED, speedOf(25.6))
            }
        }
        assertEquals(emptyList(), peripheral.writtenFrames)
    }

    @Test
    fun `checked sets a speed within its limits`() = runTest {
        val peripheral = fakePeripheral(connectReadFrame)

        val readBack = peripheral.withConnection {
            val maximumSpeed = speedOf(12.0)
            setProperty(Property.MAXIMUM_SPEED, maximumSpeed, speedSettingLimits(maximumSpeed))
        }

        assertEquals(Reply.Received(speedOf(12.0)), readBack)
    }

    @Test
    fun `checked sends nothing for a speed outside its limits`() = runTest {
        val peripheral = fakePeripheral(connectReadFrame)

        assertFailsWith<IllegalArgumentException> {
            peripheral.withConnection {
                setProperty(
                    Property.MAXIMUM_SPEED,
                    speedOf(12.0),
                    speedSettingLimits(speedOf(10.0)),
                )
            }
        }
        assertEquals(emptyList(), peripheral.writtenFrames)
    }

    @Test
    fun `checked sends nothing for a speed without limits`() = runTest {
        val peripheral = fakePeripheral(connectReadFrame)

        assertFailsWith<IllegalArgumentException> {
            peripheral.withConnection { setProperty(Property.MAXIMUM_SPEED, speedOf(12.0)) }
        }
        assertEquals(emptyList(), peripheral.writtenFrames)
    }

    @Test
    fun `checked sets anything else without limits`() = runTest {
        val peripheral = fakePeripheral(startupTypeFrame)

        val readBack = peripheral.withConnection {
            setProperty(Property.STARTUP_TYPE, StartupType.REMOTE_CONTROL)
        }

        assertEquals(Reply.Received(StartupType.REMOTE_CONTROL), readBack)
    }

    @Test
    fun `checked sets the child lock while the belt is stopped`() = runTest {
        val peripheral = childLockPeripheral(readyManualFrame)

        val readBack = peripheral.withConnection { setProperty(Property.CHILD_LOCK, true) }

        assertEquals(Reply.Received(true), readBack)
        assertEquals(
            frames(statusRequest, propertyWriteRequest(Property.CHILD_LOCK, 1u)),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun `checked sends no child lock while the belt runs`() = runTest {
        val peripheral = childLockPeripheral(statusFrame)

        assertIs<Reply.NotSent>(
            peripheral.withConnection { setProperty(Property.CHILD_LOCK, true) },
        )
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `unchecked sets the child lock while the belt runs`() = runTest {
        val peripheral = childLockPeripheral(statusFrame)

        peripheral.withConnection { unchecked.setProperty(Property.CHILD_LOCK, true) }

        assertEquals(
            frames(propertyWriteRequest(Property.CHILD_LOCK, 1u)),
            peripheral.writtenFrames,
        )
    }

    /** Answers every A2 poll with [statusFrame] and every B3 write with the child lock on. */
    private fun TestScope.childLockPeripheral(statusFrame: ByteArray) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            when (request.command) {
                STATUS_COMMAND_BYTE -> listOf(statusFrame)
                WRITE_PROPERTY_COMMAND_BYTE -> listOf(childLockOnFrame)
                else -> emptyList()
            }
        }

    private fun speedSettingLimits(maximumSpeed: Speed) =
        Limits(speedOf(0.5), maximumSpeed).let { limits ->
            SpeedSettingLimits(
                maximumSpeed = limits,
                maximumWalkingSpeed = limits,
                startupSpeed = limits,
            )
        }

    /** Answers every B3 frame with [frame], and nothing else. */
    private fun TestScope.echoingPeripheral(frame: ByteArray) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request.command == WRITE_PROPERTY_COMMAND_BYTE) listOf(frame) else emptyList()
        }

    /** Answers every B1 frame with [frame], and nothing else. */
    private fun TestScope.fakePeripheral(frame: ByteArray) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request.command == READ_PROPERTIES_COMMAND_BYTE) listOf(frame) else emptyList()
        }
}
