package dev.bashforgo.walkingpad.app.statistics.settings

import androidx.datastore.core.CorruptionException
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.Measure
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest

class StatisticsSettingsStateTest {
    @Test
    fun `reads back what it wrote`() = runTest {
        val written = StatisticsSettingsState(
            Measure.Steps,
            Measure.Duration,
            Measure.Distance,
            Measure.Steps,
            HourlyCeilings(meters = 5000),
            150.minutes,
        )
        val output = ByteArrayOutputStream()
        StatisticsSettingsStateSerializer.writeTo(written, output)

        val read = StatisticsSettingsStateSerializer.readFrom(
            ByteArrayInputStream(output.toByteArray()),
        )

        assertEquals(written, read)
    }

    @Test
    fun `takes the default for a measure not stored`() = runTest {
        val input = ByteArrayInputStream(
            """{"dayHeaderMeasure":{"type":"STEPS"}}""".encodeToByteArray(),
        )

        val read = StatisticsSettingsStateSerializer.readFrom(input)

        assertEquals(StatisticsSettingsState(dayHeaderMeasure = Measure.Steps), read)
    }

    @Test
    fun `reports a measure stored by name alone as corrupt`() = runTest {
        val input = ByteArrayInputStream("""{"dayHeaderMeasure":"STEPS"}""".encodeToByteArray())

        assertFailsWith<CorruptionException> { StatisticsSettingsStateSerializer.readFrom(input) }
    }

    @Test
    fun `reports an unknown measure as corrupt`() = runTest {
        val input = ByteArrayInputStream(
            """{"dayHeaderMeasure":{"type":"CALORIES"}}""".encodeToByteArray(),
        )

        assertFailsWith<CorruptionException> { StatisticsSettingsStateSerializer.readFrom(input) }
    }
}
