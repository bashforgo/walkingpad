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
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSpeed
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem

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
        shadowElevation = SHADOW_ELEVATION,
    ) {
        Text(
            formatSpeed(LocalResources.current, speed, UnitDisplay.of(unitSystem)),
            modifier = Modifier.padding(horizontal = Spacing.Large, vertical = Spacing.Medium),
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}

private val SHADOW_ELEVATION = 4.dp

@PreviewLightDark
@Composable
private fun SelectedSpeedPreview() = Theme {
    SelectedSpeed(previewSpeed, UnitSystem.METRIC)
}
