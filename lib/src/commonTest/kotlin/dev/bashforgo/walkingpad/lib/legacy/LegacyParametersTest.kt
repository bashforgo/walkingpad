package dev.bashforgo.walkingpad.lib.legacy

import dev.bashforgo.walkingpad.lib.FakePeripheral
import dev.bashforgo.walkingpad.lib.frames
import dev.bashforgo.walkingpad.lib.frames.legacyParameterRequest
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.parametersReply
import dev.bashforgo.walkingpad.lib.requests
import dev.bashforgo.walkingpad.lib.withConnection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class LegacyParametersTest {
    @Test
    fun setLegacyParameterSendsItAndReturnsTheReply() = runTest {
        val peripheral = fakePeripheral()

        val parameters = peripheral.withConnection {
            setLegacyParameter(LegacyParameter.UNIT_SYSTEM, UnitSystem.METRIC)
        }

        assertEquals(parseParameters(parametersReply), parameters)
        assertEquals(
            frames(legacyParameterRequest(LegacyParameter.UNIT_SYSTEM, UnitSystem.METRIC)),
            peripheral.requests()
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
        assertEquals(emptyList(), peripheral.requests())
    }

    // Answers every A6 frame with the parameters.
    private fun TestScope.fakePeripheral() =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request[1] == 0xA6.toByte()) listOf(parametersReply) else emptyList()
        }
}
