package dev.bashforgo.walkingpad.app.history

import dev.bashforgo.walkingpad.app.generic.chunkedBy

/**
 * Returns the items of each bout in [items], a workout's segments in order or what holds each of
 * them, in order: those that [hasSpeed], in a row, broken by one that doesn't.
 */
fun <T> boutItemsOf(items: List<T>, hasSpeed: (T) -> Boolean): List<List<T>> = items
    .chunkedBy(hasSpeed)
    .filter { chunk -> hasSpeed(chunk.first()) }
