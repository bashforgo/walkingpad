@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith

class ControlFrameTest {
    @Test
    fun `speedRequest carries tenths of a kmh`() {
        assertContentEquals(bytes("F7 A2 01 1E C1 FD"), speedRequest(Speed(3.0)).frame)
    }

    @Test
    fun `speedRequest rounds to tenths`() {
        assertContentEquals(speedRequest(Speed(3.0)).frame, speedRequest(Speed(2.96)).frame)
    }

    @Test
    fun `speedRequest rejects a negative speed`() {
        assertFailsWith<IllegalArgumentException> { speedRequest(Speed(-0.1)) }
    }

    @Test
    fun `speedRequest rejects a speed over one byte`() {
        assertFailsWith<IllegalArgumentException> { speedRequest(Speed(25.6)) }
    }

    @Test
    fun `modeRequest carries the mode code`() {
        assertContentEquals(bytes("F7 A2 02 01 A5 FD"), modeRequest(Mode.MANUAL).frame)
    }

    @Test
    fun `modeRequest rejects modes that can't be set`() {
        assertFailsWith<IllegalArgumentException> { modeRequest(Mode.NEWER) }
    }

    @Test
    fun `startStopRequest is the toggle`() {
        assertContentEquals(bytes("F7 A2 04 01 A7 FD"), startStopRequest.frame)
    }
}
