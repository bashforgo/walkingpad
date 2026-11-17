@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseStatus
import dev.bashforgo.walkingpad.lib.frames.statusRequest
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class StatusTest {
    @Test
    fun `returns the status of one poll`() = runTest {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext) { listOf(statusFrame) }

        val status = WalkingPad(peripheral).withConnection { connection -> connection.status() }

        assertEquals(Reply.Received(assertNotNull(parseStatus(statusFrame))), status)
        assertEquals(frames(statusRequest), peripheral.writtenFrames)
    }

    @Test
    fun `is Disconnected once the connection has ended`() = runTest {
        val connection = walkingPad().withConnection { connection -> connection }

        assertEquals(Reply.Disconnected, connection.status())
    }

    private fun TestScope.walkingPad() =
        WalkingPad(FakePeripheral(backgroundScope.coroutineContext) { listOf(statusFrame) })
}
