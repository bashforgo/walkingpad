package dev.bashforgo.walkingpad.lib.legacy

import dev.bashforgo.walkingpad.lib.FakePeripheral
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.frames
import dev.bashforgo.walkingpad.lib.frames.PARAMETERS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.legacyParameterRequest
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.parametersReply
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class LegacyParametersTest {
    @Test
    fun setLegacyParameterSendsItAndReturnsTheReply() = runTest {
        val peripheral = fakePeripheral()

        val parameters = peripheral.withConnection {
            setLegacyParameter(LegacyParameter.UNIT_SYSTEM, UnitSystem.METRIC)
        }

        assertEquals(Reply.Received(assertNotNull(parseParameters(parametersReply))), parameters)
        assertEquals(
            frames(legacyParameterRequest(LegacyParameter.UNIT_SYSTEM, UnitSystem.METRIC)),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun setLegacyParameterSendsNothingForAValueItRefuses() = runTest {
        val peripheral = fakePeripheral()

        assertFailsWith<IllegalArgumentException> {
            peripheral.withConnection {
                setLegacyParameter(LegacyParameter.UNIT_SYSTEM, UnitSystem.UNKNOWN)
            }
        }
        assertEquals(emptyList(), peripheral.writtenFrames)
    }

    // Replies to every A6 frame with the parameters.
    private fun TestScope.fakePeripheral() =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request.command == PARAMETERS_COMMAND_BYTE) listOf(parametersReply) else emptyList()
        }
}
