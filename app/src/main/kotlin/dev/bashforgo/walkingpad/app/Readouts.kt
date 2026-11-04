package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp

private const val METERS_PER_KM = 1000

/** Every status field and polled property of an awake treadmill. */
@Composable
fun Readouts(treadmillView: TreadmillView.Awake, modifier: Modifier = Modifier) {
    val status = treadmillView.status
    val noValue = stringResource(R.string.workout_no_value)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.workout_speed, status.speed.kmh),
            style = MaterialTheme.typography.displayLarge,
        )
        val time = status.time.toComponents { hours, minutes, seconds, _ ->
            stringResource(R.string.workout_time, hours, minutes, seconds)
        }
        listOf(
            time,
            stringResource(
                R.string.workout_distance,
                status.distance.meters.toDouble() / METERS_PER_KM,
            ),
            stringResource(R.string.workout_steps, status.numberOfSteps),
            treadmillView.calories?.let { calories ->
                stringResource(R.string.workout_calories, calories.kcal)
            } ?: noValue,
        ).forEach { readout -> Text(readout, style = MaterialTheme.typography.headlineSmall) }
        listOf(
            R.string.workout_belt_state to status.beltState.toString(),
            R.string.workout_mode to status.mode.toString(),
            R.string.workout_error_code to status.errorCode.toString(),
            R.string.workout_remote_key to status.remoteKey.toString(),
            R.string.workout_voltage to treadmillView.voltage?.toString(),
            R.string.workout_electric_current to treadmillView.electricCurrent?.toString(),
            R.string.workout_record_id to treadmillView.recordId?.toString(),
        ).forEach { (label, value) ->
            Text(
                stringResource(R.string.workout_detail, stringResource(label), value ?: noValue),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ReadoutsPreview() = Theme {
    Surface { Readouts(previewAwake) }
}
