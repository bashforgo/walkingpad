package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.distanceText
import dev.bashforgo.walkingpad.app.ui.previewNormal
import dev.bashforgo.walkingpad.app.ui.speedText

/** The workout of an awake treadmill: speed, time, distance, steps and calories. */
@Composable
fun Readouts(treadmillView: TreadmillView.Normal, modifier: Modifier = Modifier) {
    val status = treadmillView.status
    val noValue = stringResource(R.string.treadmill_no_value)
    val resources = LocalResources.current
    val unitSystem = treadmillView.unitSystem
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            speedText(resources, status.speed, unitSystem),
            style = MaterialTheme.typography.displayLarge,
        )
        val time = status.time.toComponents { hours, minutes, seconds, _ ->
            stringResource(R.string.treadmill_time, hours, minutes, seconds)
        }
        listOf(
            time,
            distanceText(resources, status.distance, unitSystem),
            stringResource(R.string.treadmill_steps, status.numberOfSteps),
            treadmillView.calories?.let { calories ->
                stringResource(R.string.treadmill_calories, calories.kcal)
            } ?: noValue,
        ).forEach { readout -> Text(readout, style = MaterialTheme.typography.headlineSmall) }
    }
}

@PreviewLightDark
@Composable
private fun ReadoutsPreview() = Theme {
    Surface { Readouts(previewNormal) }
}
