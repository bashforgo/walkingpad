package dev.bashforgo.walkingpad.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R

/** [labelText] as a header over [content], as every setting and chart is laid out. */
@Composable
fun Labeled(
    labelText: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(labelText, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@PreviewLightDark
@Composable
private fun LabeledPreview() = Theme {
    Surface {
        Labeled(stringResource(R.string.advanced_calibration)) {
            OutlinedButton(onClick = {}, Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.advanced_calibrate))
            }
        }
    }
}
