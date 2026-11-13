package dev.bashforgo.walkingpad.app.console

import androidx.datastore.core.CorruptionException
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class ConsoleStateTest {
    @Test
    fun `reads back what it wrote`() = runTest {
        val output = ByteArrayOutputStream()
        ConsoleStateSerializer.writeTo(ConsoleState(UnitSystem.IMPERIAL), output)

        val read = ConsoleStateSerializer.readFrom(ByteArrayInputStream(output.toByteArray()))

        assertEquals(ConsoleState(UnitSystem.IMPERIAL), read)
    }

    @Test
    fun `reports an unknown unit system as corrupt`() = runTest {
        val input = ByteArrayInputStream("""{"unitSystem":"NAUTICAL"}""".encodeToByteArray())

        assertFailsWith<CorruptionException> { ConsoleStateSerializer.readFrom(input) }
    }

    @Test
    fun `reports malformed JSON as corrupt`() = runTest {
        val input = ByteArrayInputStream("{".encodeToByteArray())

        assertFailsWith<CorruptionException> { ConsoleStateSerializer.readFrom(input) }
    }
}
