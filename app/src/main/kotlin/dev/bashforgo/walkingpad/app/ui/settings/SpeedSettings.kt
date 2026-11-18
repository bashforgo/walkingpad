package dev.bashforgo.walkingpad.app.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Disclosure
import dev.bashforgo.walkingpad.app.ui.DisclosureScope
import dev.bashforgo.walkingpad.app.ui.RollingSpeedText
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewSettings
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

/**
 * The startup speed and both max speed settings, a [Disclosure] collapsed to a strip of their
 * values; [expanded], a slider each. Each value moves between its place in the strip and its
 * slider as they expand and collapse.
 */
@Composable
fun SpeedSettings(
    startupSpeed: SpeedSetting,
    maximumWalkingSpeed: SpeedSetting,
    maximumSpeed: SpeedSetting,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    expanded: Boolean = false,
    onStartupSpeedChange: (TreadmillSpeed) -> Unit = {},
    onMaximumWalkingSpeedChange: (TreadmillSpeed) -> Unit = {},
    onMaximumSpeedChange: (TreadmillSpeed) -> Unit = {},
    onExpandedChange: (Boolean) -> Unit = {},
) {
    val entries = listOf(
        SpeedSettingEntry(
            R.string.settings_speeds_startup,
            R.string.settings_startup_speed,
            startupSpeed,
            onStartupSpeedChange,
        ),
        SpeedSettingEntry(
            R.string.settings_speeds_maximum_walking,
            R.string.settings_maximum_walking_speed,
            maximumWalkingSpeed,
            onMaximumWalkingSpeedChange,
        ),
        SpeedSettingEntry(
            R.string.settings_speeds_maximum,
            R.string.settings_maximum_speed,
            maximumSpeed,
            onMaximumSpeedChange,
        ),
    )

    @Composable
    fun DisclosureScope.SpeedText(entry: SpeedSettingEntry, speed: TreadmillSpeed?) =
        RollingSpeedText(
            speed?.let(Speed::fromTreadmillSpeed),
            unitSystem,
            Modifier.sharedElement(entry.labelStringId),
            style = MaterialTheme.typography.titleMedium,
        )
    Disclosure(
        stringResource(R.string.settings_speeds),
        expanded,
        onExpandedChange,
        collapsedContent = {
            SpeedSettingsSummary(entries) { entry -> SpeedText(entry, entry.speedSetting.speed) }
        },
        modifier,
    ) {
        Column(
            Modifier.padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            entries.forEach { entry ->
                SpeedSettingSlider(
                    stringResource(entry.labelStringId),
                    entry.speedSetting,
                    unitSystem,
                    enabled = enabled,
                    onValueChange = entry.onChange,
                ) { speed -> SpeedText(entry, speed) }
            }
        }
    }
}

/** One speed setting in [SpeedSettings]: its labels, collapsed and expanded, value and writer. */
class SpeedSettingEntry(
    @StringRes val shortLabelStringId: Int,
    @StringRes val labelStringId: Int,
    val speedSetting: SpeedSetting,
    val onChange: (TreadmillSpeed) -> Unit,
)

@PreviewLightDark
@Composable
private fun CollapsedPreview() = Theme {
    Surface {
        SpeedSettings(
            previewSettings.startupSpeed,
            previewSettings.maximumWalkingSpeed,
            previewSettings.maximumSpeed,
            UnitSystem.METRIC,
        )
    }
}

@PreviewLightDark
@Composable
private fun ExpandedPreview() = Theme {
    Surface {
        SpeedSettings(
            previewSettings.startupSpeed,
            previewSettings.maximumWalkingSpeed,
            previewSettings.maximumSpeed,
            UnitSystem.METRIC,
            expanded = true,
        )
    }
}
