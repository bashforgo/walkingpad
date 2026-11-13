package dev.bashforgo.walkingpad.scripts

import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals

class IconsTest {
    @Test
    fun `icon names are trimmed and blanks dropped`() {
        assertEquals(listOf("settings", "close"), iconNamesOf(" settings, close,"))
    }

    @Test
    fun `the AppCompat tint becomes the platform's`() {
        assertEquals(
            """<vector android:tint="?android:attr/colorControlNormal">""",
            withFrameworkTint("""<vector android:tint="?attr/colorControlNormal">"""),
        )
    }

    @Test
    fun `an icon downloads from the Outlined symbols`() {
        assertEquals(
            URI(
                "https://raw.githubusercontent.com/google/material-design-icons/master/" +
                    "symbols/android/bar_chart/materialsymbolsoutlined/bar_chart_24px.xml",
            ),
            drawableUrlOf("bar_chart"),
        )
    }
}
