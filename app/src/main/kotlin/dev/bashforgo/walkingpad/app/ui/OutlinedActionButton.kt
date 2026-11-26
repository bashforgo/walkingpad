package dev.bashforgo.walkingpad.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.material3.borderStroke

/**
 * An `OutlinedButton` in an unselected `SegmentedButton`'s look, its outline and colors, so an
 * action looks like the segmented buttons and the belt controls around it. Its parameters are a
 * subset of the `OutlinedButton`'s.
 */
@Composable
fun OutlinedActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = SegmentedButtonDefaults.colors()
    OutlinedButton(
        onClick,
        modifier,
        enabled,
        shape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.inactiveContainerColor,
            contentColor = colors.inactiveContentColor,
            disabledContainerColor = colors.disabledInactiveContainerColor,
            disabledContentColor = colors.disabledInactiveContentColor,
        ),
        border = colors.borderStroke(enabled, isSelected = false),
        contentPadding = contentPadding,
        content = content,
    )
}

@PreviewLightDark
@Composable
private fun OutlinedActionButtonPreview() = Theme {
    Surface {
        OutlinedActionButton(onClick = {}, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.advanced_calibrate))
        }
    }
}
