package dev.bashforgo.walkingpad.app.ui.text

import kotlin.test.Test
import kotlin.test.assertEquals

class NumberStringIdTest {
    private val twoDecimals = NumberStringId(stringId = 0, numberOfDecimals = 2)
    private val noDecimals = NumberStringId(stringId = 0, numberOfDecimals = 0)

    @Test
    fun `gives two values shown alike the same shown value`() {
        assertEquals(0.55, twoDecimals.shownValueOf(value = 0.5462))
        assertEquals(0.55, twoDecimals.shownValueOf(value = 0.5538))
    }

    @Test
    fun `rounds a half up, as the string shows it`() {
        assertEquals(0.63, twoDecimals.shownValueOf(value = 0.625))
        assertEquals(101.0, noDecimals.shownValueOf(value = 100.5))
    }

    @Test
    fun `rounds a pace's seconds up into the next minute`() {
        assertEquals(420.0, noDecimals.shownValueOf(value = 419.7))
    }
}
