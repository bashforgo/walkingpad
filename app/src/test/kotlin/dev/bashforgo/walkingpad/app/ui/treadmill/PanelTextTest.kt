package dev.bashforgo.walkingpad.app.ui.treadmill

import kotlin.test.Test
import kotlin.test.assertEquals

class PanelTextTest {
    @Test
    fun `only digits are tabular`() {
        val tabularText = withTabularDigits("1:23.4,5 km/h")
        assertEquals("1:23.4,5 km/h", tabularText.text)
        assertEquals(
            listOf(0..0, 2..2, 3..3, 5..5, 7..7),
            tabularText.spanStyles.map { span -> span.start..<span.end },
        )
    }
}
