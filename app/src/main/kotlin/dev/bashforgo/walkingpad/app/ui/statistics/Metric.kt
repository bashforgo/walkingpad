package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.generic.Consecutive
import kotlin.math.abs

/** One Summary tile: its [value], as [valueText], null with no value, and its [change]. */
data class Metric(
    @field:StringRes val label: Int,
    val valueText: String?,
    val value: Double?,
    val change: MetricChange?,
) {
    companion object {
        /**
         * The current of [values] as [formatter] words it, and its change by [changeKind]; no
         * value without [values], no change without a previous one.
         */
        fun of(
            @StringRes label: Int,
            values: Consecutive<Double>?,
            formatter: (Double) -> String,
            changeKind: ChangeKind,
        ): Metric {
            val value = values?.current
            val change = values?.let { metricValues ->
                changeKind.changeOf(metricValues, formatter)
            }
            return Metric(label, value?.let(formatter), value, change)
        }
    }
}

/** How a metric's change is measured and worded. */
sealed interface ChangeKind {
    /**
     * The change between [values], a metric's, worded by [valueFormatter]; none without a
     * previous one.
     */
    fun changeOf(values: Consecutive<Double>, valueFormatter: (Double) -> String): MetricChange?

    /** The difference, worded as the metric's own value: for an average. */
    data object Absolute : ChangeKind {
        override fun changeOf(
            values: Consecutive<Double>,
            valueFormatter: (Double) -> String,
        ): MetricChange? = values.previous?.let { previous ->
            MetricChange.of(values.current - previous, valueFormatter)
        }
    }

    /**
     * The ratio to the previous value, worded by [formatter], a percentage: for a count or sum.
     * None from 0.
     */
    data class Relative(val formatter: (Double) -> String) : ChangeKind {
        override fun changeOf(
            values: Consecutive<Double>,
            valueFormatter: (Double) -> String,
        ): MetricChange? {
            val previous = values.previous
            val isFromNothing = previous == null || previous == 0.0
            return if (isFromNothing) {
                null
            } else {
                MetricChange.of((values.current - previous) / previous, formatter)
            }
        }
    }
}

/** A metric's change from the compared range: its size as [text], unsigned, and which way. */
data class MetricChange(val direction: ChangeDirection, val text: String) {
    companion object {
        /**
         * A signed [change], its size worded by [formatter]. Its direction is
         * [ChangeDirection.NONE] where [formatter] words it as it does 0, so a change too small to
         * show gets no arrow.
         */
        fun of(change: Double, formatter: (Double) -> String): MetricChange {
            val changeText = formatter(abs(change))
            val direction = when {
                changeText == formatter(0.0) -> ChangeDirection.NONE
                change > 0 -> ChangeDirection.UP
                else -> ChangeDirection.DOWN
            }
            return MetricChange(direction, changeText)
        }
    }
}

enum class ChangeDirection { UP, DOWN, NONE }
