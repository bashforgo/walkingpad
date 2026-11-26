package dev.bashforgo.walkingpad.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.preview.previewSpeed
import dev.bashforgo.walkingpad.app.units.UnitSystem

/** Floats [content] centered above the layout it's emitted in, as [Popup] does. */
@Composable
fun PopupAbove(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Popup(popupPositionProvider = Above) { Box(modifier) { content() } }

private object Above : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset(
        anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2,
        anchorBounds.top - popupContentSize.height,
    )
}

@PreviewLightDark
@Composable
private fun PopupAbovePreview() = Theme {
    Surface(modifier = Modifier.padding(top = 80.dp).size(240.dp), shape = CircleShape) {
        SoleLongPressButton(
            painterResource(R.drawable.ic_power_settings_new),
            stringResource(R.string.treadmill_hold_to_power_on),
            stringResource(R.string.treadmill_power_on),
            enabled = true,
            onLongPress = {},
        )
        PopupAbove(Modifier.padding(bottom = Spacing.Medium)) {
            RollingSpeedText(previewSpeed, UnitSystem.METRIC)
        }
    }
}
