package dev.bashforgo.walkingpad.app.extensions

import kotlin.test.Test
import kotlin.test.assertEquals

class IntExtensionsTest {
    @Test
    fun roundsUp() {
        assertEquals(7, 33.ceilDiv(5))
    }

    @Test
    fun keepsExactQuotients() {
        assertEquals(6, 30.ceilDiv(5))
    }

    @Test
    fun roundsNegativesTowardZero() {
        assertEquals(-6, (-33).ceilDiv(5))
    }
}
