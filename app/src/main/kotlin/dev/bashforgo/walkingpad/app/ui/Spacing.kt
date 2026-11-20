package dev.bashforgo.walkingpad.app.ui

import androidx.compose.ui.unit.dp

/**
 * The spacing scale: every padding, gap and inset in the app is one of these, the value nearest
 * to what it would be, a tie rounded up. Each doubles the one before it.
 */
object Spacing {
    val Hairline = 1.dp
    val ExtraSmall = 2.dp
    val Small = 4.dp
    val Medium = 8.dp
    val Large = 16.dp
    val ExtraLarge = 32.dp
}
