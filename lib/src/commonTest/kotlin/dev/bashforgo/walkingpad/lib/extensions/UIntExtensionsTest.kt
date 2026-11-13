@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.extensions

import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith

class UIntExtensionsTest {
    @Test
    fun `toBytes is big-endian`() {
        assertContentEquals(bytes("6A E3 C8 03"), 0x6AE3C803u.toBytes(4))
    }

    @Test
    fun `toBytes drops higher bytes`() {
        assertContentEquals(bytes("00 FF"), 0x1_00FFu.toBytes(2))
    }

    @Test
    fun `toBytes refuses more bytes than a UInt has`() {
        assertFailsWith<IllegalArgumentException> { 1u.toBytes(5) }
    }
}
