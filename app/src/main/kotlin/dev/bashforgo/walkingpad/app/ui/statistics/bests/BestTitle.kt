package dev.bashforgo.walkingpad.app.ui.statistics.bests

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme

/**
 * A best's [titleText], as a heading, then the best-of-all indicator at the end where
 * [isBestOfAllIndicatorShown]: the title of each best.
 */
@Composable
fun BestTitle(
    titleText: String,
    modifier: Modifier = Modifier,
    isBestOfAllIndicatorShown: Boolean = false,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            titleText,
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        if (isBestOfAllIndicatorShown) {
            Icon(
                painterResource(R.drawable.ic_star_filled),
                stringResource(R.string.statistics_best_of_all_description),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun BestTitlePreview() = Theme {
    Surface {
        BestTitle(
            stringResource(R.string.statistics_best_bout_distance),
            isBestOfAllIndicatorShown = true,
        )
    }
}
