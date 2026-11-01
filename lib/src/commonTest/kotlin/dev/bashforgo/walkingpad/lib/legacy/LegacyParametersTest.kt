package dev.bashforgo.walkingpad.lib.legacy

import dev.bashforgo.walkingpad.lib.FakePeripheral
import dev.bashforgo.walkingpad.lib.WalkingPad
import dev.bashforgo.walkingpad.lib.frames.legacyParameterRequest
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.parametersReply
import dev.bashforgo.walkingpad.lib.withConnection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class LegacyParametersTest {
    @Test
    fun setLegacyParameterSendsItAndReturnsTheReply() = runTest {
        val peripheral = treadmill()

        val parameters = peripheral.connected {
            setLegacyParameter(LegacyParameter.UNIT_SYSTEM, UnitSystem.METRIC)
        }

        assertEquals(parseParameters(parametersReply), parameters)
        assertEquals(
            listOf(
                legacyParameterRequest(
                    LegacyParameter.UNIT_SYSTEM,
                    UnitSystem.METRIC
                ).frame.asList()
            ),
            peripheral.requests()
        )
    }

    @Test
    fun setLegacyParameterSendsNothingForAValueItRefuses() = runTest {
        val peripheral = treadmill()

        assertFailsWith<IllegalArgumentException> {
            peripheral.connected {
                setLegacyParameter(LegacyParameter.UNIT_SYSTEM, UnitSystem.UNKNOWN)
            }
        }
        assertEquals(emptyList(), peripheral.requests())
    }

    // Answers every A6 frame with the parameters.
    private fun TestScope.treadmill() =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request[1] == 0xA6.toByte()) listOf(parametersReply) else emptyList()
        }

    private suspend fun <T> FakePeripheral.connected(block: suspend WalkingPad.() -> T): T {
        val walkingPad = WalkingPad(this)
        return walkingPad.withConnection { walkingPad.block() }
    }

    private fun FakePeripheral.requests() = writes.map(ByteArray::asList)
}
