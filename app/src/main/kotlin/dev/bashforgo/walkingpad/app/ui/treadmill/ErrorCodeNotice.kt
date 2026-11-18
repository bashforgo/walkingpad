package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.text.errorCodeStringId
import dev.bashforgo.walkingpad.lib.model.ErrorCode

/**
 * The error the treadmill reports, [errorCode], alone on the screen as a warning: its panel
 * code, terse.
 */
@Composable
fun ErrorCodeNotice(errorCode: ErrorCode, modifier: Modifier = Modifier) {
    Surface(
        modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.Large, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                painterResource(R.drawable.ic_warning),
                // Decorative: the text says it all.
                contentDescription = null,
                modifier = Modifier.size(WARNING_ICON_SIZE),
            )
            Text(
                stringResource(errorCodeStringId(errorCode)),
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val WARNING_ICON_SIZE = 96.dp

@PreviewLightDark
@Composable
private fun ErrorCodeNoticePreview() = Theme {
    ErrorCodeNotice(ErrorCode.LOW_VOLTAGE, Modifier.fillMaxSize())
}
