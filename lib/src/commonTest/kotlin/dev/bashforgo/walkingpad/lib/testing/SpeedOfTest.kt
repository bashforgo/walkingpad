@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.testing

import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SpeedOfTest {
    @Test
    fun `rounds to tenths of a kmh`() {
        assertEquals(Speed(30u), speedOf(2.96))
    }

    @Test
    fun `fails below 0`() {
        assertFailsWith<IllegalArgumentException> { speedOf(-0.1) }
    }
}
