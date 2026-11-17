package dev.bashforgo.walkingpad.app.extensions

import kotlin.test.Test
import kotlin.test.assertEquals

class LongProgressionExtensionsTest {
    private val progression = 805L..8041L step 402

    @Test
    fun `takes the value nearest a number`() {
        assertEquals(4021, progression.valueNearest(4000.0))
    }

    @Test
    fun `takes a value as it is`() {
        assertEquals(3619, progression.valueNearest(3619.0))
    }

    @Test
    fun `keeps a number past either end at that end`() {
        assertEquals(805, progression.valueNearest(0.0))
        assertEquals(8041, progression.valueNearest(30_000.0))
    }
}
