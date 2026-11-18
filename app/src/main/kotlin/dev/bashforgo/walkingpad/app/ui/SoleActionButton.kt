package dev.bashforgo.walkingpad.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R

private val SOLE_ACTION_BUTTON_SIZE = 240.dp

/**
 * The look of the one big round button of a state that allows nothing else (association, standby,
 * child lock, calibration), centered: [button] draws it with the given modifier, shape and
 * content, which shows [labelText], and brings the behavior.
 */
@Composable
fun SoleActionButton(
    labelText: String,
    modifier: Modifier = Modifier,
    button: @Composable (modifier: Modifier, shape: Shape, content: @Composable () -> Unit) -> Unit,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        button(Modifier.size(SOLE_ACTION_BUTTON_SIZE), CircleShape) {
            Text(
                labelText,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SoleActionButtonPreview() = Theme {
    Surface {
        SoleActionButton(stringResource(R.string.association_pair)) { modifier, shape, content ->
            FilledTonalButton(onClick = {}, modifier, shape = shape) { content() }
        }
    }
}
