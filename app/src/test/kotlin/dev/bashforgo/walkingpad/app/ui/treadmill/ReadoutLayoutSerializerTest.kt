package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.datastore.core.CorruptionException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

class ReadoutLayoutSerializerTest {
    @Test
    fun `reads back what it wrote`() = runTest {
        val written = ReadoutLayout(Readout.PACE, listOf(Readout.STEPS, Readout.SPEED))
        val output = ByteArrayOutputStream()
        ReadoutLayoutSerializer.writeTo(written, output)

        val read = ReadoutLayoutSerializer.readFrom(ByteArrayInputStream(output.toByteArray()))

        assertEquals(written, read)
    }

    @Test
    fun `reads a readout layout with no small readouts`() = runTest {
        val input = ByteArrayInputStream(
            """{"headline":"STEPS","smallReadouts":[]}""".encodeToByteArray(),
        )

        val read = ReadoutLayoutSerializer.readFrom(input)

        assertEquals(ReadoutLayout(Readout.STEPS, emptyList()), read)
    }

    @Test
    fun `reports a readout that shows twice as corrupt`() = runTest {
        val input = ByteArrayInputStream(
            """{"headline":"SPEED","smallReadouts":["SPEED"]}""".encodeToByteArray(),
        )

        assertFailsWith<CorruptionException> { ReadoutLayoutSerializer.readFrom(input) }
    }

    @Test
    fun `reports an unknown readout as corrupt`() = runTest {
        val input = ByteArrayInputStream(
            """{"headline":"HEART_RATE","smallReadouts":[]}""".encodeToByteArray(),
        )

        assertFailsWith<CorruptionException> { ReadoutLayoutSerializer.readFrom(input) }
    }

    @Test
    fun `reports malformed JSON as corrupt`() = runTest {
        val input = ByteArrayInputStream("{".encodeToByteArray())

        assertFailsWith<CorruptionException> { ReadoutLayoutSerializer.readFrom(input) }
    }
}
