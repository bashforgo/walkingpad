package dev.bashforgo.walkingpad.cli

import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SpeedExtensionsTest {
    @Test
    fun `fromKmh rounds to tenths of a kmh`() {
        assertEquals(Speed(30u), Speed.fromKmh(2.96))
    }

    @Test
    fun `fromKmh fails below 0`() {
        assertFailsWith<IllegalArgumentException> { Speed.fromKmh(-0.1) }
    }
}
