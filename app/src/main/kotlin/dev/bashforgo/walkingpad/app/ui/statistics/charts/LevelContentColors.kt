package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * The content color over each of [levelColors], in its order, as [contentColorOver] picks it from
 * the theme's on-surface and surface, the two furthest apart. On-primary falls short on the middle
 * shades, which are neither the surface's nor the primary. A composable for the theme it reads.
 */
@Composable
fun levelContentColors(): List<Color> {
    val themeContentColors =
        listOf(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surface)
    return levelColors().map { levelColor -> contentColorOver(levelColor, themeContentColors) }
}

/**
 * Gives the one of [themeContentColors] with the highest contrast ratio with [background], if it
 * reaches [MINIMUM_CONTRAST_RATIO]; else black or white, whichever is higher, as one of them always
 * reaches it. A dynamic theme's colors can fall short on a middle shade.
 */
fun contentColorOver(background: Color, themeContentColors: List<Color>): Color {
    val themeContentColor = highestContrastOf(themeContentColors, background)
    return if (contrastRatioOf(themeContentColor, background) >= MINIMUM_CONTRAST_RATIO) {
        themeContentColor
    } else {
        highestContrastOf(listOf(Color.Black, Color.White), background)
    }
}

private fun highestContrastOf(contentColors: List<Color>, background: Color): Color =
    contentColors.maxBy { contentColor -> contrastRatioOf(contentColor, background) }

/** WCAG's least contrast ratio for small text, as the cells' text is. */
private const val MINIMUM_CONTRAST_RATIO = 4.5f

/** Gives the WCAG contrast ratio of [first] and [second], from 1 for none to 21. */
fun contrastRatioOf(first: Color, second: Color): Float {
    val lighter = maxOf(first.luminance(), second.luminance())
    val darker = minOf(first.luminance(), second.luminance())
    return (lighter + RELATIVE_LUMINANCE_FLARE) / (darker + RELATIVE_LUMINANCE_FLARE)
}

/** The flare WCAG adds to both relative luminances. */
private const val RELATIVE_LUMINANCE_FLARE = 0.05f
