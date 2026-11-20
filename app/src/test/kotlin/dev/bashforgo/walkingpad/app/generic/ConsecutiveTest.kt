package dev.bashforgo.walkingpad.app.generic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ConsecutiveTest {
    @Test
    fun `maps both values`() {
        assertEquals(Consecutive(2, 4), Consecutive(1, 2).map { value -> value * 2 })
    }

    @Test
    fun `maps no previous value to none`() {
        assertEquals(Consecutive(null, 4), Consecutive(null, 2).map { value -> value * 2 })
    }

    @Test
    fun `maps to null where the current value maps to null`() {
        assertNull(Consecutive(2, 1).mapNotNull(::halfOfEven))
    }

    @Test
    fun `maps to no previous value where the previous maps to null`() {
        assertEquals(Consecutive(null, 1), Consecutive(1, 2).mapNotNull(::halfOfEven))
    }

    @Test
    fun `maps both values to non-null ones`() {
        assertEquals(Consecutive(2, 1), Consecutive(4, 2).mapNotNull(::halfOfEven))
    }

    @Test
    fun `never maps no previous value, also of a nullable type`() {
        val transformed = mutableListOf<Int?>()

        Consecutive<Int?>(null, null).map { value -> transformed.add(value) }

        assertEquals(listOf<Int?>(null), transformed)
    }

    @Test
    fun `gives each value of a flow after the one before it, the first after none`() = runTest {
        val consecutiveValues = flowOf(1, 2, 3).consecutive().toList()

        assertEquals(
            listOf(Consecutive(null, 1), Consecutive(1, 2), Consecutive(2, 3)),
            consecutiveValues,
        )
    }

    @Test
    fun `gives each value of a list after the one before it, the first after none`() {
        assertEquals(
            listOf(Consecutive(null, 1), Consecutive(1, 2), Consecutive(2, 3)),
            listOf(1, 2, 3).consecutive(),
        )
    }

    private fun halfOfEven(value: Int): Int? = if (value % 2 == 0) value / 2 else null
}
