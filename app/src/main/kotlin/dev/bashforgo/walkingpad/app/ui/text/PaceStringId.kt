package dev.bashforgo.walkingpad.app.ui.text

import androidx.annotation.StringRes
import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * The string ID of a string a pace goes into, as its minutes and seconds ([formatPace]): a pace
 * shows to the second.
 */
data class PaceStringId(@StringRes val stringId: Int) {
    /** Rounds [pace] as this string shows it: to the second, half up. */
    fun shownValueOf(pace: Duration): Duration = (pace / 1.seconds).roundToLong().seconds
}
