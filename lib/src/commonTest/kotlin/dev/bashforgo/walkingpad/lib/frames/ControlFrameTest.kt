package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.bytes
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith

class ControlFrameTest {
    @Test
    fun speedRequestCarriesTenthsKmh() {
        assertContentEquals(bytes("F7 A2 01 1E C1 FD"), speedRequest(Speed(3.0)))
    }

    @Test
    fun speedRequestRoundsToTenths() {
        assertContentEquals(speedRequest(Speed(3.0)), speedRequest(Speed(2.96)))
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
        assertContentEquals(bytes("F7 A2 02 01 A5 FD"), modeRequest(Mode.MANUAL))
    }

    @Test
    fun modeRequestRejectsModesThatCantBeSet() {
        assertFailsWith<IllegalArgumentException> { modeRequest(Mode.NEWER) }
    }

    @Test
    fun startStopRequestIsTheToggle() {
        assertContentEquals(bytes("F7 A2 04 01 A7 FD"), startStopRequest)
    }
}
