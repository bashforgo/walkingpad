package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSpeed
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatSpeed
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * The speed just tapped or a long press is moving, floated above its button, in [unitSystem]'s
 * unit: a pill, padded at each side by its radius, the speed centered in its height.
 */
@Composable
fun SelectedSpeed(speed: Speed, unitSystem: UnitSystem, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(SELECTED_SPEED_HEIGHT),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.inverseSurface,
        shadowElevation = SHADOW_ELEVATION,
    ) {
        Text(
            formatSpeed(LocalResources.current, speed, UnitDisplay.of(unitSystem)),
            modifier = Modifier
                .padding(horizontal = SELECTED_SPEED_HEIGHT / 2)
                .wrapContentHeight(),
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}

/**
 * The pill's height: [MaterialTheme]'s `headlineMedium` line of 36 sp and 8 dp above and below
 * make 52 dp, rounded up to whole 8 dp.
 */
private val SELECTED_SPEED_HEIGHT = 56.dp

private val SHADOW_ELEVATION = 4.dp

@PreviewLightDark
@Composable
private fun SelectedSpeedPreview() = Theme {
    SelectedSpeed(previewSpeed, UnitSystem.METRIC)
}
