package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewStatus
import dev.bashforgo.walkingpad.app.ui.speedText
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem

/**
 * The speed just tapped or a long press is moving, floated above its button, in [unitSystem]'s
 * unit.
 */
@Composable
fun SelectedSpeed(speed: Speed, unitSystem: UnitSystem, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.inverseSurface,
        shadowElevation = 4.dp,
    ) {
        Text(
            speedText(LocalResources.current, speed, unitSystem),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}

@PreviewLightDark
@Composable
private fun SelectedSpeedPreview() = Theme {
    SelectedSpeed(previewStatus.speed, UnitSystem.METRIC)
}
