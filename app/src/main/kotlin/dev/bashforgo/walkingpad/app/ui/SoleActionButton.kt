package dev.bashforgo.walkingpad.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R

private val SOLE_ACTION_BUTTON_SIZE = 240.dp

/** A third of the sole action button, as a belt button's icon is of its height. */
private val SOLE_ACTION_ICON_SIZE = 80.dp

/**
 * The one big round button of a state that allows nothing else (association, standby, child lock,
 * calibration), centered, showing [icon]: [button] draws it with the given modifier, shape and
 * content, and brings the behavior. [contentDescription] describes it to accessibility services.
 */
@Composable
fun SoleActionButton(
    icon: Painter,
    contentDescription: String,
    modifier: Modifier = Modifier,
    button: @Composable (modifier: Modifier, shape: Shape, content: @Composable () -> Unit) -> Unit,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        button(
            Modifier
                .size(SOLE_ACTION_BUTTON_SIZE)
                .semantics { this.contentDescription = contentDescription },
            CircleShape,
        ) {
            Icon(icon, contentDescription = null, Modifier.size(SOLE_ACTION_ICON_SIZE))
        }
    }
}

@PreviewLightDark
@Composable
private fun SoleActionButtonPreview() = Theme {
    Surface {
        SoleActionButton(
            painterResource(R.drawable.ic_bluetooth_searching),
            stringResource(R.string.association_pair),
        ) { modifier, shape, content ->
            OutlinedActionButton(onClick = {}, modifier, shape = shape) { content() }
        }
    }
}
