package dev.bashforgo.walkingpad.app.generic

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.runningFold

/**
 * Two values one after the other: [current] and the one before it, [previous], null when there
 * is none. Coupled values travel together.
 */
data class Consecutive<out T>(val previous: T?, val current: T) {
    /**
     * Both values through [transform]; [previous] stays null with none. A null [previous] is
     * always none, also of a nullable [T]: it never goes through [transform].
     */
    fun <R> map(transform: (T) -> R): Consecutive<R> =
        Consecutive(previous?.let(transform), transform(current))

    /**
     * Both values through [transform], as [map]; null where [current] gives null, while a null
     * from [previous] only leaves it none.
     */
    fun <R : Any> mapNotNull(transform: (T) -> R?): Consecutive<R>? =
        transform(current)?.let { mapped -> Consecutive(previous?.let(transform), mapped) }
}

/** Each value of this list after the one before it; the first after none. */
fun <T> List<T>.consecutive(): List<Consecutive<T>> =
    mapIndexed { index, value -> Consecutive(getOrNull(index - 1), value) }

/** Each value of this flow after the one before it; the first after none. */
fun <T> Flow<T>.consecutive(): Flow<Consecutive<T>> =
    runningFold<T, Consecutive<T>?>(null) { latest, value ->
        Consecutive(latest?.current, value)
    }.filterNotNull()
