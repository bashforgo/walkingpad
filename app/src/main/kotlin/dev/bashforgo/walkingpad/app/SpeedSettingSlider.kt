package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.math.roundToInt

/**
 * [speedSetting], [label], in steps of 0.1 km/h within its limits, shown at both ends (a
 * placeholder until known).
 * [onValueChange] gets the new speed only on release. Disabled while the speed or its limits are
 * unknown, or allow one speed.
 */
@Composable
fun SpeedSettingSlider(
    label: String,
    speedSetting: SpeedSetting,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChange: (Speed) -> Unit = {},
) {
    // Where the user holds the thumb, until released.
    var thumbSpeed by remember { mutableStateOf<Speed?>(null) }
    val speed = speedSetting.speed
    val limits = speedSetting.limits
    Column(modifier) {
        Row {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(
                (thumbSpeed ?: speed)?.let { speed ->
                    stringResource(R.string.workout_speed, speed.kmh)
                }
                    ?: stringResource(R.string.workout_no_value),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        // A slider needs two ends.
        if (speed == null || limits == null || limits.maximumSpeed.kmh <= limits.minimumSpeed.kmh) {
            Slider(value = 0f, onValueChange = {}, enabled = false)
        } else {
            val minimumTenths = limits.minimumSpeed.tenths
            val maximumTenths = limits.maximumSpeed.tenths
            Slider(
                value = (thumbSpeed ?: limits.coerce(speed)).tenths.toFloat(),
                onValueChange = { tenths -> thumbSpeed = Speed.ofTenths(tenths.roundToInt()) },
                enabled = enabled,
                // No steps, as they'd draw a dot per 0.1 km/h: the speed snaps by rounding.
                valueRange = minimumTenths.toFloat()..maximumTenths.toFloat(),
                onValueChangeFinished = {
                    thumbSpeed?.let(onValueChange)
                    thumbSpeed = null
                },
            )
        }
        // Shown before the limits are known too, so nothing shifts when they come.
        Row {
            LimitText(limits?.minimumSpeed, Modifier.weight(1f))
            LimitText(limits?.maximumSpeed)
        }
    }
}

@Composable
private fun LimitText(limit: Speed?, modifier: Modifier = Modifier) {
    Text(
        limit?.let { speed -> stringResource(R.string.workout_speed, speed.kmh) }
            ?: stringResource(R.string.workout_no_value),
        modifier,
        style = MaterialTheme.typography.bodySmall,
    )
}

@PreviewLightDark
@Composable
private fun SpeedSettingSliderPreview() = Theme {
    Surface {
        SpeedSettingSlider(
            stringResource(R.string.settings_startup_speed),
            previewSettings.startupSpeed,
        )
    }
}
