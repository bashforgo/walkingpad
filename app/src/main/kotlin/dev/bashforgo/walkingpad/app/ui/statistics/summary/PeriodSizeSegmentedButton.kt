package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Theme

/** Day, week, month or total, [periodSize] selected; [onPeriodSizeSelect] for another one. */
@Composable
fun PeriodSizeSegmentedButton(
    periodSize: PeriodSize,
    modifier: Modifier = Modifier,
    onPeriodSizeSelect: (PeriodSize) -> Unit = {},
) {
    SingleChoiceSegmentedButtonRow(modifier) {
        PeriodSize.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == periodSize,
                onClick = { if (option != periodSize) onPeriodSizeSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, PeriodSize.entries.size),
                label = { Text(stringResource(titleStringIdOf(option))) },
            )
        }
    }
}

private fun titleStringIdOf(periodSize: PeriodSize): Int = when (periodSize) {
    PeriodSize.DAY -> R.string.summary_day
    PeriodSize.WEEK -> R.string.summary_week
    PeriodSize.MONTH -> R.string.summary_month
    PeriodSize.TOTAL -> R.string.summary_total
}

@PreviewLightDark
@Composable
private fun PeriodSizeSegmentedButtonPreview() = Theme {
    Surface { PeriodSizeSegmentedButton(PeriodSize.WEEK) }
}
