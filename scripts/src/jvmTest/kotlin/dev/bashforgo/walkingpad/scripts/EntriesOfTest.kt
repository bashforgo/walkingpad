package dev.bashforgo.walkingpad.scripts

import kotlin.test.Test
import kotlin.test.assertEquals

class EntriesOfTest {
    @Test
    fun `entries are trimmed and blanks dropped`() {
        assertEquals(listOf("settings", "close"), entriesOf(" settings; close;"))
    }

    @Test
    fun `entries split only at semicolons`() {
        assertEquals(listOf("a[x,y]:b", "c:d"), entriesOf("a[x,y]:b;c:d"))
    }
}
