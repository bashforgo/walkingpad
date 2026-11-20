package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class LevelContentColorsTest {
    @Test
    fun `takes black on white as the highest contrast ratio, either way round`() {
        assertEquals(21f, contrastRatioOf(Color.Black, Color.White), absoluteTolerance = 0.01f)
        assertEquals(21f, contrastRatioOf(Color.White, Color.Black), absoluteTolerance = 0.01f)
    }

    @Test
    fun `takes a color against itself as no contrast`() {
        assertEquals(1f, contrastRatioOf(Color.Gray, Color.Gray), absoluteTolerance = 0.01f)
    }

    /** A light theme's surface and on-surface. */
    private val themeContentColors = listOf(Color(0xFFF9F9FF), Color(0xFF1A1B20))

    @Test
    fun `takes the theme's content color with the highest contrast`() {
        assertEquals(Color(0xFF1A1B20), contentColorOver(Color(0xFFE2E2E9), themeContentColors))
    }

    @Test
    fun `falls back to black or white where no theme color reaches the minimum contrast`() {
        val middleShade = Color(0xFF7C7C7C)

        assertEquals(Color.Black, contentColorOver(middleShade, themeContentColors))
    }
}
