package dev.bashforgo.walkingpad.app.generic

/**
 * Splits this into chunks, items in a row with the same [key], in order: a chunk starts at each
 * item whose key isn't the one before it, the first after none.
 */
fun <T, K : Any> List<T>.chunkedBy(key: (T) -> K): List<List<T>> {
    val chunkStarts = map(key).consecutive().withIndex()
        .filter { (_, keys) -> keys.previous != keys.current }
        .map { (index, _) -> index }
    return (chunkStarts + size).zipWithNext(this::subList)
}
