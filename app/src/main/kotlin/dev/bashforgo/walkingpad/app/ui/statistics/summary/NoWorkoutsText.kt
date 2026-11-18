package dev.bashforgo.walkingpad.app.ui.statistics.summary

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewToday

/** That [period] has no workouts: none yet in all time, none in this period otherwise. */
@Composable
fun NoWorkoutsText(period: Period, modifier: Modifier = Modifier) {
    val noWorkoutsStringId = when (period) {
        Period.AllTime -> R.string.statistics_no_workouts
        is Period.Bounded -> R.string.summary_no_workouts
    }
    Text(
        stringResource(noWorkoutsStringId),
        modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
    )
}

@PreviewLightDark
@Composable
private fun NoWorkoutsTextPreview() = Theme {
    Surface { NoWorkoutsText(Period.Recent(PeriodSize.DAY, previewToday..previewToday)) }
}
