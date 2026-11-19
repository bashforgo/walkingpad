package dev.bashforgo.walkingpad.app.ui.text

import androidx.annotation.StringRes
import java.math.RoundingMode

/** The string ID of a string a number goes into, with the [numberOfDecimals] it shows it to. */
data class NumberStringId(@StringRes val stringId: Int, val numberOfDecimals: Int) {
    /**
     * Rounds [value] as this string shows it: to [numberOfDecimals], half up, as `%.<n>f` does.
     */
    fun shownValueOf(value: Double): Double =
        value.toBigDecimal().setScale(numberOfDecimals, RoundingMode.HALF_UP).toDouble()
}
