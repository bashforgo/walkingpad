package dev.bashforgo.walkingpad.app

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem

/**
 * The startup speed and both top speeds, closed to a row of their values; opened, a slider each.
 * Each value moves between its place in the row and its slider as they open and close.
 */
@Composable
fun SpeedSettings(
    startupSpeed: SpeedSetting,
    maxWalkingSpeed: SpeedSetting,
    maxSpeed: SpeedSetting,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onStartupSpeedChange: (Speed) -> Unit = {},
    onMaxWalkingSpeedChange: (Speed) -> Unit = {},
    onMaxSpeedChange: (Speed) -> Unit = {},
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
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
    val toggle = Modifier.clickable(onClickLabel = toggleLabel) { isOpen = !isOpen }
    Column(modifier) {
        Header(isOpen, toggle)
        SharedTransitionLayout {
            AnimatedContent(isOpen) { isShowingSliders ->
                @Composable
                fun SpeedText(entry: SpeedSettingEntry, speed: Speed?) = RollingSpeedText(
                    speed,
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
                    Summary(entries, toggle) { entry -> SpeedText(entry, entry.speedSetting.speed) }
                }
            }
        }
    }
}

@Composable
private fun Header(isOpen: Boolean, modifier: Modifier = Modifier) {
    val arrowRotation by animateFloatAsState(if (isOpen) HALF_TURN else 0f)
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.settings_speeds),
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.rotate(arrowRotation))
    }
}

private const val HALF_TURN = 180f

// Each setting's short label over its value, side by side.
@Composable
private fun Summary(
    entries: List<SpeedSettingEntry>,
    modifier: Modifier = Modifier,
    value: @Composable (entry: SpeedSettingEntry) -> Unit,
) {
    Row(modifier.fillMaxWidth()) {
        entries.forEach { entry ->
            Column(Modifier.weight(1f)) {
                Text(stringResource(entry.shortLabel), style = MaterialTheme.typography.bodySmall)
                value(entry)
            }
        }
    }
}

private class SpeedSettingEntry(
    @StringRes val shortLabel: Int,
    @StringRes val label: Int,
    val speedSetting: SpeedSetting,
    val onChange: (Speed) -> Unit,
)

@PreviewLightDark
@Composable
private fun SpeedSettingsPreview() = Theme {
    Surface {
        SpeedSettings(
            previewSettings.startupSpeed,
            previewSettings.maxWalkingSpeed,
            previewSettings.maxSpeed,
            UnitSystem.METRIC,
        )
    }
}
