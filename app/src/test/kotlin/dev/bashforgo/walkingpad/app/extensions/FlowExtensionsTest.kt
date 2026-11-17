package dev.bashforgo.walkingpad.app.extensions

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class FlowExtensionsTest {
    @Test
    fun `emits the first value immediately, then the latest once per interval`() = runTest {
        val values = flow {
            (1..5).forEach { value ->
                emit(value)
                delay(300.milliseconds)
            }
        }

        val emitted = values
            .throttle(1.seconds)
            .map { value -> Emission(value, currentTime) }
            .toList()

        assertEquals(listOf(Emission(1, 0), Emission(4, 1000), Emission(5, 2000)), emitted)
    }

    @Test
    fun `counts the interval from when the collector is done`() = runTest {
        val emitted = mutableListOf<Emission>()

        flowOf(1, 2).throttle(1.seconds).collect { value ->
            emitted += Emission(value, currentTime)
            delay(500.milliseconds)
        }

        assertEquals(listOf(Emission(1, 0), Emission(2, 1500)), emitted)
    }

    /** [value] at [atMilliseconds] of virtual time. */
    private data class Emission(val value: Int, val atMilliseconds: Long)
}
