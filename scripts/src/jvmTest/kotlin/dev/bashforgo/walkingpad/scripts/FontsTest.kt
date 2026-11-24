package dev.bashforgo.walkingpad.scripts

import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class FontsTest {
    @Test
    fun `a mapping names the source and the resource file name`() {
        assertEquals(
            FontFile("ofl/bitcountgridsingle/BitcountGridSingle[CRSV,wght].ttf", "bitcount.ttf"),
            FontFile.fromMapping(
                "ofl/bitcountgridsingle/BitcountGridSingle[CRSV,wght].ttf:bitcount.ttf",
            ),
        )
    }

    @Test
    fun `a mapping without a resource file name fails`() {
        assertFailsWith<IllegalArgumentException> {
            FontFile.fromMapping("ofl/bitcountgridsingle/BitcountGridSingle[CRSV,wght].ttf")
        }
    }

    @Test
    fun `a resource file name Android refuses fails`() {
        assertFailsWith<IllegalArgumentException> {
            FontFile.fromMapping(
                "ofl/bitcountgridsingle/BitcountGridSingle[CRSV,wght].ttf:Bitcount.ttf",
            )
        }
    }

    @Test
    fun `a font file's brackets are encoded in its URL`() {
        assertEquals(
            URI(
                "https://raw.githubusercontent.com/google/fonts/main/ofl/bitcountgridsingle/" +
                    "BitcountGridSingle%5BCRSV,wght%5D.ttf",
            ),
            FontFile(
                "ofl/bitcountgridsingle/BitcountGridSingle[CRSV,wght].ttf",
                "bitcount.ttf",
            ).url,
        )
    }
}
