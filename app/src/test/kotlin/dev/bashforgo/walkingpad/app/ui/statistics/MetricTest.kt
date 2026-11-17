package dev.bashforgo.walkingpad.app.ui.statistics

import dev.bashforgo.walkingpad.app.generic.Consecutive
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MetricTest {
    private val label = 0
    private val metersFormatter = { meters: Double -> "${meters.roundToInt()} m" }
    private val percentFormatter = { fraction: Double -> "${(fraction * 100).roundToInt()}%" }
    private val relative = ChangeKind.Relative(percentFormatter)

    @Test
    fun `words a relative change as a percentage of the previous value`() {
        val metric = Metric.of(label, Consecutive(4000.0, 5000.0), metersFormatter, relative)

        assertEquals("5000 m", metric.valueText)
        assertEquals(MetricChange(ChangeDirection.UP, "25%"), metric.change)
    }

    @Test
    fun `points down for a relative fall`() {
        val metric = Metric.of(label, Consecutive(4000.0, 3000.0), metersFormatter, relative)

        assertEquals(MetricChange(ChangeDirection.DOWN, "25%"), metric.change)
    }

    @Test
    fun `words an absolute change as the value is worded`() {
        val values = Consecutive(5000.0, 4690.0)

        val metric = Metric.of(label, values, metersFormatter, ChangeKind.Absolute)

        assertEquals(MetricChange(ChangeDirection.DOWN, "310 m"), metric.change)
    }

    @Test
    fun `has no change without a previous value, nor from 0`() {
        assertNull(Metric.of(label, Consecutive(null, 5000.0), metersFormatter, relative).change)
        assertNull(Metric.of(label, Consecutive(0.0, 5000.0), metersFormatter, relative).change)
    }

    @Test
    fun `has no absolute change without a previous value`() {
        val values = Consecutive(null, 5000.0)

        assertNull(Metric.of(label, values, metersFormatter, ChangeKind.Absolute).change)
    }

    @Test
    fun `has no value text nor change without a value`() {
        val metric = Metric.of(label, values = null, metersFormatter, ChangeKind.Absolute)

        assertNull(metric.valueText)
        assertNull(metric.change)
    }

    @Test
    fun `points nowhere when the change shows as none`() {
        val values = Consecutive(5000.0, 5000.2)

        assertEquals(ChangeDirection.NONE, MetricChange.of(0.003, percentFormatter).direction)
        assertEquals(
            ChangeDirection.NONE,
            Metric.of(label, values, metersFormatter, ChangeKind.Absolute).change?.direction,
        )
    }
}
