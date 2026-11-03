package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.PARAMETERS_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.command
import dev.bashforgo.walkingpad.lib.frames.parametersRequest
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.runTest

class ParametersTest {
    @Test
    fun parametersQueriesAndReturnsTheReply() = runTest {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request.command == PARAMETERS_COMMAND_BYTE) listOf(parametersReply) else emptyList()
        }

        val parameters = peripheral.withConnection { parameters() }

        assertEquals(Reply.Received(assertNotNull(parseParameters(parametersReply))), parameters)
        assertEquals(frames(parametersRequest), peripheral.writtenFrames)
    }
}
