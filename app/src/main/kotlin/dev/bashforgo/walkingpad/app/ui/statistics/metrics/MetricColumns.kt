package dev.bashforgo.walkingpad.app.ui.statistics.metrics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.statistics.PeriodSummary
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.units.UnitSystem

/** [rows] of metrics in two columns, a row of one in the left column. */
@Composable
fun MetricColumns(rows: List<List<Metric>>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        rows.forEach { rowMetrics ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                rowMetrics.forEach { metric ->
                    MetricTile(
                        stringResource(metric.labelStringId),
                        metric.formattedValue ?: stringResource(R.string.summary_no_value),
                        metric.value ?: 0.0,
                        Modifier.weight(1f),
                        metric.change,
                    )
                }
                if (rowMetrics.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun MetricColumnsPreview() = Theme {
    Surface {
        val totalsMetrics = TotalsMetrics(
            LocalResources.current,
            Consecutive(previous = null, PeriodSummary.fromWorkouts(previewWorkouts)),
            UnitSystem.METRIC,
        )
        MetricColumns(totalsMetrics.rows)
    }
}
