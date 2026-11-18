package dev.bashforgo.walkingpad.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

/** Each of [entries]' short label over its [value], side by side. */
@Composable
fun SpeedSettingsSummary(
    entries: List<SpeedSettingEntry>,
    modifier: Modifier = Modifier,
    value: @Composable (entry: SpeedSettingEntry) -> Unit,
) {
    Row(modifier.fillMaxWidth()) {
        entries.forEach { entry ->
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(entry.shortLabelStringId),
                    style = MaterialTheme.typography.bodySmall,
                )
                value(entry)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun SpeedSettingsSummaryPreview() = Theme {
    Surface {
        val entries = listOf(
            SpeedSettingEntry(
                R.string.settings_speeds_startup,
                R.string.settings_startup_speed,
                previewSettings.startupSpeed,
            ) {},
            SpeedSettingEntry(
                R.string.settings_speeds_maximum,
                R.string.settings_maximum_speed,
                previewSettings.maximumSpeed,
            ) {},
        )
        SpeedSettingsSummary(entries) { entry ->
            val speed = entry.speedSetting.speed?.let(Speed::fromTreadmillSpeed)
            RollingSpeedText(speed, UnitSystem.METRIC)
        }
    }
}
