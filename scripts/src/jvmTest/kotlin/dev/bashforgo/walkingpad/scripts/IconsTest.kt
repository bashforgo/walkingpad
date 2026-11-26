package dev.bashforgo.walkingpad.scripts

import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IconsTest {
    @Test
    fun `the AppCompat tint becomes the platform's`() {
        assertEquals(
            """<vector android:tint="?android:attr/colorControlNormal">""",
            withFrameworkTint("""<vector android:tint="?attr/colorControlNormal">"""),
        )
    }

    @Test
    fun `a mapping names the icon and the resource name`() {
        assertEquals(
            IconFile("bar_chart", variant = null, "bar_chart"),
            IconFile.fromMapping("bar_chart:bar_chart"),
        )
    }

    @Test
    fun `a mapping may name a variant`() {
        assertEquals(
            IconFile("star", "fill1", "star_filled"),
            IconFile.fromMapping("star/fill1:star_filled"),
        )
    }

    @Test
    fun `a source of more than a name and a variant fails`() {
        assertFailsWith<IllegalArgumentException> { IconFile.fromMapping("star/fill1/x:star") }
    }

    @Test
    fun `a blank variant fails`() {
        assertFailsWith<IllegalArgumentException> { IconFile.fromMapping("star/:star") }
    }

    @Test
    fun `a mapping without a resource name fails`() {
        assertFailsWith<IllegalArgumentException> { IconFile.fromMapping("bar_chart") }
    }

    @Test
    fun `a resource name Android refuses fails`() {
        assertFailsWith<IllegalArgumentException> { IconFile.fromMapping("bar_chart:bar-chart") }
    }

    @Test
    fun `an icon lands as ic_ and its resource name`() {
        assertEquals(
            "ic_star_filled.xml",
            IconFile("star", "fill1", "star_filled").resourceFileName,
        )
    }

    @Test
    fun `an icon downloads from the Outlined symbols`() {
        assertEquals(
            URI(
                "https://raw.githubusercontent.com/google/material-design-icons/master/" +
                    "symbols/android/bar_chart/materialsymbolsoutlined/bar_chart_24px.xml",
            ),
            IconFile("bar_chart", variant = null, "bar_chart").url,
        )
    }

    @Test
    fun `a variant downloads from its icon's folder`() {
        assertEquals(
            URI(
                "https://raw.githubusercontent.com/google/material-design-icons/master/" +
                    "symbols/android/star/materialsymbolsoutlined/star_fill1_24px.xml",
            ),
            IconFile("star", "fill1", "star_filled").url,
        )
    }
}
