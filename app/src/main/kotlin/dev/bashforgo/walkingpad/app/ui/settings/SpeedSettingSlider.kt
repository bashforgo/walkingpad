package dev.bashforgo.walkingpad.app.ui.settings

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
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.RollingSpeedText
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSettings
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import kotlin.math.roundToInt

/**
 * [speedSetting], [labelText], in steps of 0.1 km/h within its limits, shown at both ends (a
 * placeholder until known), in [unitSystem]'s unit.
 * [onValueChange] gets the new speed only on release. Disabled while the speed or its limits are
 * unknown, or allow one speed. [value] shows the speed, the thumb's while it's dragged. The slider
 * has no steps, as they'd draw a dot per 0.1 km/h: the speed snaps by rounding. The limits strip is
 * shown before the limits are known too, so nothing shifts when they come.
 */
@Composable
fun SpeedSettingSlider(
    labelText: String,
    speedSetting: SpeedSetting,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChange: (TreadmillSpeed) -> Unit = {},
    value: @Composable (speed: TreadmillSpeed?) -> Unit = { speed ->
        RollingSpeedText(
            speed?.let(Speed::fromTreadmillSpeed),
            unitSystem,
            style = MaterialTheme.typography.titleMedium,
        )
    },
) {
    var thumbSpeed by remember { mutableStateOf<TreadmillSpeed?>(null) }
    val speed = speedSetting.speed
    val limits = speedSetting.limits
    Column(modifier) {
        Row {
            Text(labelText, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            value(thumbSpeed ?: speed)
        }
        /** A slider needs two ends. */
        val hasTwoEnds = limits != null && limits.maximumSpeed > limits.minimumSpeed
        if (speed == null || !hasTwoEnds) {
            Slider(value = 0f, onValueChange = {}, enabled = false)
        } else {
            val minimumTenths = limits.minimumSpeed.tenths
            val maximumTenths = limits.maximumSpeed.tenths
            Slider(
                value = (thumbSpeed ?: limits.coerce(speed)).tenths.toFloat(),
                onValueChange = { tenths ->
                    thumbSpeed = TreadmillSpeed(tenths.roundToInt().toUInt())
                },
                enabled = enabled,
                valueRange = minimumTenths.toFloat()..maximumTenths.toFloat(),
                onValueChangeFinished = {
                    thumbSpeed?.let(onValueChange)
                    thumbSpeed = null
                },
            )
        }
        Row {
            LimitText(limits?.minimumSpeed, unitSystem, Modifier.weight(1f))
            LimitText(limits?.maximumSpeed, unitSystem)
        }
    }
}

@Composable
private fun LimitText(
    limit: TreadmillSpeed?,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
) {
    RollingSpeedText(
        limit?.let(Speed::fromTreadmillSpeed),
        unitSystem,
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
            UnitSystem.METRIC,
        )
    }
}

@PreviewLightDark
@Composable
private fun UnknownPreview() = Theme {
    Surface {
        SpeedSettingSlider(
            stringResource(R.string.settings_startup_speed),
            SpeedSetting(),
            UnitSystem.METRIC,
        )
    }
}
