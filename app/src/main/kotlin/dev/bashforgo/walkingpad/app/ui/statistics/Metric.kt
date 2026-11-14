package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.annotation.StringRes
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
         * [value] as [formatter] words it, and its change from [comparedValue] by [changeKind];
         * no change without both.
         */
        fun of(
            @StringRes label: Int,
            value: Double?,
            comparedValue: Double?,
            formatter: (Double) -> String,
            changeKind: ChangeKind,
        ): Metric {
            val change = if (value == null || comparedValue == null) {
                null
            } else {
                changeKind.changeOf(comparedValue, value, formatter)
            }
            return Metric(label, value?.let(formatter), value, change)
        }
    }
}

/** How a metric's change is measured and worded. */
sealed interface ChangeKind {
    /** The change from [previous] to [current], a metric's values worded by [valueFormatter]. */
    fun changeOf(
        previous: Double,
        current: Double,
        valueFormatter: (Double) -> String,
    ): MetricChange?

    /** The difference, worded as the metric's own value: for an average. */
    data object Absolute : ChangeKind {
        override fun changeOf(
            previous: Double,
            current: Double,
            valueFormatter: (Double) -> String,
        ) = MetricChange.of(current - previous, valueFormatter)
    }

    /**
     * The ratio to the previous value, worded by [formatter], a percentage: for a count or sum.
     * None from 0.
     */
    data class Relative(val formatter: (Double) -> String) : ChangeKind {
        override fun changeOf(
            previous: Double,
            current: Double,
            valueFormatter: (Double) -> String,
        ): MetricChange? = if (previous == 0.0) {
            null
        } else {
            MetricChange.of((current - previous) / previous, formatter)
        }
    }
}

/** A metric's change from the compared period: its size as [text], unsigned, and which way. */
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
