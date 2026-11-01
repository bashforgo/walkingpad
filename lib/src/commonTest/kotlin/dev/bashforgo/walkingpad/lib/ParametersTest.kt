package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parametersQuery
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ParametersTest {
    @Test
    fun parametersQueriesAndReturnsTheReply() = runTest {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext) { request ->
            if (request[1] == 0xA6.toByte()) listOf(parametersReply) else emptyList()
        }

        val parameters = peripheral.withConnection { parameters() }

        assertEquals(parseParameters(parametersReply), parameters)
        assertEquals(frames(parametersQuery), peripheral.writtenFrames)
    }
}
