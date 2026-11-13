package dev.bashforgo.walkingpad.app.extensions

import kotlin.test.Test
import kotlin.test.assertEquals

class IntExtensionsTest {
    @Test
    fun `rounds up`() {
        assertEquals(7, 33.ceilDiv(5))
    }

    @Test
    fun `keeps exact quotients`() {
        assertEquals(6, 30.ceilDiv(5))
    }

    @Test
    fun `rounds negatives toward zero`() {
        assertEquals(-6, (-33).ceilDiv(5))
    }
}
