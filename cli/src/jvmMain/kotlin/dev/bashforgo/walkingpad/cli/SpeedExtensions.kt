package dev.bashforgo.walkingpad.cli

import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.math.roundToInt

private const val TENTHS_PER_KMH = 10

/** A speed of [kmh], as typed, rounded to the treadmill's 0.1 km/h; fails if negative. */
internal fun Speed.Companion.fromKmh(kmh: Double): Speed {
    require(kmh >= 0) { "Speed can't be negative: $kmh km/h" }
    return Speed((kmh * TENTHS_PER_KMH).roundToInt().toUInt())
}
