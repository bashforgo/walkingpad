package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class SetPropertyTest {
    @Test
    fun setPropertyTakesTheTreadmillsAnswerAsTheReadBack() = runTest {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request[1] == 0xB3.toByte()) listOf(maxSpeedEcho) else emptyList()
        }

        val readBack = peripheral.connected { setProperty(Property.MAX_SPEED, Speed(12.0)) }

        assertEquals(Speed(12.0), readBack)
        assertEquals(listOf(value("F7 B3 02 18 78 45 FD")), peripheral.requests())
    }

    @Test
    fun setPropertyReadsItBackWithoutAnAnswer() = runTest {
        val peripheral = treadmill(startupTypeReply)

        val readBack = peripheral.connected {
            setProperty(Property.STARTUP_TYPE, StartupType.REMOTE_CONTROL)
        }

        assertEquals(StartupType.REMOTE_CONTROL, readBack)
        assertEquals(
            listOf(value("F7 B3 02 13 00 C8 FD"), value("F7 B1 01 13 C5 FD")),
            peripheral.requests()
        )
    }

    @Test
    fun setPropertyReadsBackNullWhenNothingReplies() = runTest {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext) { emptyList() }

        val readBack = peripheral.connected {
            setProperty(Property.STARTUP_TYPE, StartupType.REMOTE_CONTROL)
        }

        assertNull(readBack)
    }

    @Test
    fun setPropertySendsNothingForAValueItRefuses() = runTest {
        val peripheral = treadmill(startupTypeReply)

        assertFailsWith<IllegalArgumentException> {
            peripheral.connected {
                setProperty(Property.PANEL, emptySet())
            }
        }
        assertEquals(emptyList(), peripheral.requests())
    }

    @Test
    fun speedsAreSentInTenthsKmh() = runTest {
        val peripheral = treadmill(connectReadReply)

        val readBack = peripheral.connected { setProperty(Property.MAX_SPEED, Speed(12.0)) }

        assertEquals(Speed(12.0), readBack)
        assertEquals(
            listOf(value("F7 B3 02 18 78 45 FD"), value("F7 B1 01 18 CA FD")),
            peripheral.requests()
        )
    }

    @Test
    fun speedsOverOneByteCantBeSet() = runTest {
        val peripheral = treadmill(connectReadReply)

        assertFailsWith<IllegalArgumentException> {
            peripheral.connected { setProperty(Property.MAX_SPEED, Speed(25.6)) }
        }
        assertEquals(emptyList(), peripheral.requests())
    }

    // Answers every B1 frame with [reply], and nothing else.
    private fun TestScope.treadmill(reply: ByteArray) =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request[1] == 0xB1.toByte()) listOf(reply) else emptyList()
        }

    private suspend fun <T> FakePeripheral.connected(block: suspend WalkingPad.() -> T): T {
        val walkingPad = WalkingPad(this)
        return walkingPad.withConnection { walkingPad.block() }
    }

    private fun FakePeripheral.requests() = writes.map(ByteArray::asList)
}
