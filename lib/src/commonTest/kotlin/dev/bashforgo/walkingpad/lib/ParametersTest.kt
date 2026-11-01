package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.calibrationStartRequest
import dev.bashforgo.walkingpad.lib.frames.calibrationStopRequest
import dev.bashforgo.walkingpad.lib.frames.parametersQuery
import dev.bashforgo.walkingpad.lib.frames.parseParameters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class ParametersTest {
    @Test
    fun parametersQueriesAndReturnsTheReply() = runTest {
        val peripheral = treadmill()

        val parameters = peripheral.connected { parameters() }

        assertEquals(parseParameters(parametersReply), parameters)
        assertEquals(listOf(parametersQuery.frame.asList()), peripheral.requests())
    }

    @Test
    fun calibrationStartsAndStops() = runTest {
        val peripheral = treadmill()

        peripheral.connected {
            startCalibration()
            stopCalibration()
        }

        assertEquals(
            listOf(calibrationStartRequest.frame.asList(), calibrationStopRequest.frame.asList()),
            peripheral.requests()
        )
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
