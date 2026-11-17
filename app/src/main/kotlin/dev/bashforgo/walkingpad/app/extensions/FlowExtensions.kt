package dev.bashforgo.walkingpad.app.extensions

import kotlin.time.Duration
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.transform

/**
 * Each value immediately, then at most one every [interval]: the latest that came meanwhile. The
 * interval counts from when the collector is done with a value.
 */
fun <T> Flow<T>.throttle(interval: Duration): Flow<T> = conflate().transform { value ->
    emit(value)
    delay(interval)
}
