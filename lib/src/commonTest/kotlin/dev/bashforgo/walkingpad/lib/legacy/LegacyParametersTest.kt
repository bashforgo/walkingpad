@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.legacy

import dev.bashforgo.walkingpad.lib.FakePeripheral
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.frames
import dev.bashforgo.walkingpad.lib.frames.LEGACY_PARAMETERS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.legacyParameterRequest
import dev.bashforgo.walkingpad.lib.frames.legacyParametersRequest
import dev.bashforgo.walkingpad.lib.frames.parseLegacyParameters
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.legacyParametersFrame
import dev.bashforgo.walkingpad.lib.unchecked.unchecked
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class LegacyParametersTest {
    @Test
    fun `legacyParameters queries and returns the legacy parameters`() = runTest {
        val peripheral = fakePeripheral()

        val legacyParameters = peripheral.withConnection { unchecked.legacyParameters() }

        assertEquals(
            Reply.Received(assertNotNull(parseLegacyParameters(legacyParametersFrame))),
            legacyParameters,
        )
        assertEquals(frames(legacyParametersRequest), peripheral.writtenFrames)
    }

    @Test
    fun `setLegacyParameter sends it and returns the legacy parameters`() = runTest {
        val peripheral = fakePeripheral()

        val legacyParameters = peripheral.withConnection {
            unchecked.setLegacyParameter(LegacyParameter.UNIT_SYSTEM, UnitSystem.METRIC)
        }

        assertEquals(
            Reply.Received(assertNotNull(parseLegacyParameters(legacyParametersFrame))),
            legacyParameters,
        )
        assertEquals(
            frames(legacyParameterRequest(LegacyParameter.UNIT_SYSTEM, UnitSystem.METRIC)),
            peripheral.writtenFrames,
        )
    }

    @Test
    fun `setLegacyParameter sends nothing for a value it refuses`() = runTest {
        val peripheral = fakePeripheral()

        assertFailsWith<IllegalArgumentException> {
            peripheral.withConnection {
                unchecked.setLegacyParameter(LegacyParameter.UNIT_SYSTEM, UnitSystem.UNKNOWN)
            }
        }
        assertEquals(emptyList(), peripheral.writtenFrames)
    }

    /** Answers every A6 frame with the legacy parameters. */
    private fun TestScope.fakePeripheral() =
        FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request.command == LEGACY_PARAMETERS_COMMAND_BYTE) {
                listOf(legacyParametersFrame)
            } else {
                emptyList()
            }
        }
}
