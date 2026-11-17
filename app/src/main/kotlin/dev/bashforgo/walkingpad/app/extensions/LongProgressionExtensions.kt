package dev.bashforgo.walkingpad.app.extensions

import kotlin.math.roundToLong

/** The value of this progression nearest [number]: its first or last past either end. */
fun LongProgression.valueNearest(number: Double): Long {
    val value = first + ((number - first) / step).roundToLong() * step
    return value.coerceIn(first, last)
}
