package dev.bashforgo.walkingpad.app.extensions

/** Divides, rounding toward positive infinity: the counterpart of [floorDiv]. */
internal fun Int.ceilDiv(other: Int): Int = -(-this).floorDiv(other)
