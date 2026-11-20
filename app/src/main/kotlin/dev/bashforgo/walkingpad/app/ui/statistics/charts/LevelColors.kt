package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import dev.bashforgo.walkingpad.app.statistics.LevelCell

/**
 * One color per level from 1, evenly from the theme's highest surface container to its primary:
 * index 0 is the first level. Mixed, not faded over the background, so each shade stands out as
 * much as the next. A composable for the theme it reads.
 */
@Composable
fun levelColors(): List<Color> {
    val firstColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val fullColor = MaterialTheme.colorScheme.primary
    return List(LevelCell.NUMBER_OF_LEVELS) { index ->
        lerp(firstColor, fullColor, index.toFloat() / (LevelCell.NUMBER_OF_LEVELS - 1))
    }
}
