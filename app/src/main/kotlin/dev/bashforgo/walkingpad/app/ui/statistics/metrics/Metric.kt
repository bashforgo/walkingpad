package dev.bashforgo.walkingpad.app.ui.statistics.metrics

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.generic.Consecutive
import kotlin.math.abs

/**
 * One tile of the Summary or the workout screen: its [value], as [formattedValue], null with no
 * value, and its [change].
 */
@ConsistentCopyVisibility
data class Metric private constructor(
    @field:StringRes val labelStringId: Int,
    val formattedValue: String?,
    val value: Double?,
    val change: MetricChange?,
) {
    companion object {
        /**
         * The current of [values] as [formatter] formats it, and its change by [changeKind]; no
         * value without [values], no change without a previous one.
         */
        fun of(
            @StringRes labelStringId: Int,
            values: Consecutive<Double>?,
            formatter: (Double) -> String,
            changeKind: ChangeKind,
        ): Metric {
            val value = values?.current
            val change = values?.let { metricValues ->
                changeKind.changeOf(metricValues, formatter)
            }
            return Metric(labelStringId, value?.let(formatter), value, change)
        }
    }
}

/** How a metric's change is measured and formatted. */
sealed interface ChangeKind {
    /**
     * The change between [values], a metric's, formatted by [valueFormatter]; none without a
     * previous one.
     */
    fun changeOf(values: Consecutive<Double>, valueFormatter: (Double) -> String): MetricChange?

    /**
     * The change, formatted as the metric's own value: for a rate. Its values are shown values,
     * so two values shown alike get no change.
     */
    data object Absolute : ChangeKind {
        override fun changeOf(
            values: Consecutive<Double>,
            valueFormatter: (Double) -> String,
        ): MetricChange? = values.previous?.let { previous ->
            MetricChange.of(values.current - previous, valueFormatter)
        }
    }

    /**
     * The ratio to the previous value, formatted by [formatter], a percentage: for a count or sum.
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

/**
 * A metric's change from the compared range: its size as [formattedSize], unsigned, and its
 * [direction].
 */
data class MetricChange(val direction: ChangeDirection, val formattedSize: String) {
    companion object {
        /**
         * A signed [change], its size formatted by [formatter]. Its direction is
         * [ChangeDirection.NONE] where [formatter] formats it as it does 0, so a change too small
         * to show gets no arrow.
         */
        fun of(change: Double, formatter: (Double) -> String): MetricChange {
            val formattedSize = formatter(abs(change))
            val direction = when {
                formattedSize == formatter(0.0) -> ChangeDirection.NONE
                change > 0 -> ChangeDirection.UP
                else -> ChangeDirection.DOWN
            }
            return MetricChange(direction, formattedSize)
        }
    }
}

enum class ChangeDirection { UP, DOWN, NONE }
