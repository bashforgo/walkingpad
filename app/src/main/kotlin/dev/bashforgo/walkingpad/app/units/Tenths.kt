package dev.bashforgo.walkingpad.app.units

import kotlin.math.roundToInt

/** Tenths of a unit: the treadmill's 0.1 km/h, and the tenth a speed or a distance is shown to. */
private const val TENTHS_PER_UNIT = 10.0

/** [value] in whole tenths, rounded. */
fun tenthsOf(value: Double): Int = (value * TENTHS_PER_UNIT).roundToInt()

/** [tenths] as a value. */
fun valueOfTenths(tenths: Int): Double = tenths / TENTHS_PER_UNIT
