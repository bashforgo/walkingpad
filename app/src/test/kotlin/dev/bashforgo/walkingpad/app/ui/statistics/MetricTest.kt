package dev.bashforgo.walkingpad.app.ui.statistics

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
    fun `words a relative change as a percentage of the compared value`() {
        val metric = Metric.of(label, 5000.0, 4000.0, metersFormatter, relative)

        assertEquals("5000 m", metric.valueText)
        assertEquals(MetricChange(ChangeDirection.UP, "25%"), metric.change)
    }

    @Test
    fun `points down for a relative fall`() {
        val metric = Metric.of(label, 3000.0, 4000.0, metersFormatter, relative)

        assertEquals(MetricChange(ChangeDirection.DOWN, "25%"), metric.change)
    }

    @Test
    fun `words an absolute change as the value is worded`() {
        val metric = Metric.of(label, 4690.0, 5000.0, metersFormatter, ChangeKind.Absolute)

        assertEquals(MetricChange(ChangeDirection.DOWN, "310 m"), metric.change)
    }

    @Test
    fun `has no change without a compared value, nor from 0`() {
        assertNull(Metric.of(label, 5000.0, null, metersFormatter, relative).change)
        assertNull(Metric.of(label, 5000.0, 0.0, metersFormatter, relative).change)
    }

    @Test
    fun `has no value text nor change without a value`() {
        val metric = Metric.of(label, null, 4000.0, metersFormatter, ChangeKind.Absolute)

        assertNull(metric.valueText)
        assertNull(metric.change)
    }

    @Test
    fun `points nowhere when the change shows as none`() {
        assertEquals(ChangeDirection.NONE, MetricChange.of(0.003, percentFormatter).direction)
        assertEquals(
            ChangeDirection.NONE,
            Metric.of(
                label,
                5000.2,
                5000.0,
                metersFormatter,
                ChangeKind.Absolute,
            ).change?.direction,
        )
    }
}
