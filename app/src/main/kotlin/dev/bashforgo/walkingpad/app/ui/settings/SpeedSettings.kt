package dev.bashforgo.walkingpad.app.ui.settings

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.RollingSpeedText
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewSettings
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

/**
 * The startup speed and both top speeds, closed to a strip of their values; opened ([isOpen]), a
 * slider each. Each value moves between its place in the strip and its slider as they open and
 * close.
 */
@Composable
fun SpeedSettings(
    startupSpeed: SpeedSetting,
    maxWalkingSpeed: SpeedSetting,
    maxSpeed: SpeedSetting,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isOpen: Boolean = false,
    onStartupSpeedChange: (TreadmillSpeed) -> Unit = {},
    onMaxWalkingSpeedChange: (TreadmillSpeed) -> Unit = {},
    onMaxSpeedChange: (TreadmillSpeed) -> Unit = {},
    onOpenChange: (Boolean) -> Unit = {},
) {
    val entries = listOf(
        SpeedSettingEntry(
            R.string.settings_speeds_startup,
            R.string.settings_startup_speed,
            startupSpeed,
            onStartupSpeedChange,
        ),
        SpeedSettingEntry(
            R.string.settings_speeds_max_walking,
            R.string.settings_max_walking_speed,
            maxWalkingSpeed,
            onMaxWalkingSpeedChange,
        ),
        SpeedSettingEntry(
            R.string.settings_speeds_max,
            R.string.settings_max_speed,
            maxSpeed,
            onMaxSpeedChange,
        ),
    )
    val toggleLabel = stringResource(
        if (isOpen) R.string.settings_speeds_hide else R.string.settings_speeds_show,
    )
    val toggle = Modifier.clickable(onClickLabel = toggleLabel) { onOpenChange(!isOpen) }
    Column(modifier) {
        SpeedSettingsHeader(isOpen, toggle)
        SharedTransitionLayout {
            AnimatedContent(isOpen) { isShowingSliders ->
                @Composable
                fun SpeedText(entry: SpeedSettingEntry, speed: TreadmillSpeed?) = RollingSpeedText(
                    speed?.let(Speed::fromTreadmillSpeed),
                    unitSystem,
                    Modifier.sharedElement(
                        rememberSharedContentState(entry.label),
                        animatedVisibilityScope = this@AnimatedContent,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (isShowingSliders) {
                    Column(
                        Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        entries.forEach { entry ->
                            SpeedSettingSlider(
                                stringResource(entry.label),
                                entry.speedSetting,
                                unitSystem,
                                enabled = enabled,
                                onValueChange = entry.onChange,
                            ) { speed -> SpeedText(entry, speed) }
                        }
                    }
                } else {
                    SpeedSettingsSummary(entries, toggle) { entry ->
                        SpeedText(entry, entry.speedSetting.speed)
                    }
                }
            }
        }
    }
}

/** One speed setting in [SpeedSettings]: its labels, closed and open, its value and its writer. */
class SpeedSettingEntry(
    @StringRes val shortLabel: Int,
    @StringRes val label: Int,
    val speedSetting: SpeedSetting,
    val onChange: (TreadmillSpeed) -> Unit,
)

@PreviewLightDark
@Composable
private fun ClosedPreview() = Theme {
    Surface {
        SpeedSettings(
            previewSettings.startupSpeed,
            previewSettings.maxWalkingSpeed,
            previewSettings.maxSpeed,
            UnitSystem.METRIC,
        )
    }
}

@PreviewLightDark
@Composable
private fun OpenPreview() = Theme {
    Surface {
        SpeedSettings(
            previewSettings.startupSpeed,
            previewSettings.maxWalkingSpeed,
            previewSettings.maxSpeed,
            UnitSystem.METRIC,
            isOpen = true,
        )
    }
}
