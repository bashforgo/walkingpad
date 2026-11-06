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
    fun speedRequestCarriesTenthsKmh() {
        assertContentEquals(bytes("F7 A2 01 1E C1 FD"), speedRequest(Speed(3.0)).frame)
    }

    @Test
    fun speedRequestRoundsToTenths() {
        assertContentEquals(speedRequest(Speed(3.0)).frame, speedRequest(Speed(2.96)).frame)
    }

    @Test
    fun speedRequestRejectsNegativeSpeed() {
        assertFailsWith<IllegalArgumentException> { speedRequest(Speed(-0.1)) }
    }

    @Test
    fun speedRequestRejectsSpeedOverOneByte() {
        assertFailsWith<IllegalArgumentException> { speedRequest(Speed(25.6)) }
    }

    @Test
    fun modeRequestCarriesModeCode() {
        assertContentEquals(bytes("F7 A2 02 01 A5 FD"), modeRequest(Mode.MANUAL).frame)
    }

    @Test
    fun modeRequestRejectsModesThatCantBeSet() {
        assertFailsWith<IllegalArgumentException> { modeRequest(Mode.NEWER) }
    }

    @Test
    fun startStopRequestIsTheToggle() {
        assertContentEquals(bytes("F7 A2 04 01 A7 FD"), startStopRequest.frame)
    }
}
