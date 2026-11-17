@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseProperties
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.connectReadFrame
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.runningFrames
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.value
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class PropertyTest {
    @Test
    fun `decodes the connect read`() {
        val values = decoded(connectReadFrame)
        assertEquals(speedOf(6.0), values[Property.MAXIMUM_WALKING_SPEED])
        assertEquals(speedOf(12.0), values[Property.MAXIMUM_SPEED])
        assertEquals(Handrail.DOWN, values[Property.HANDRAIL])
        assertEquals(9u, values[Property.MCU_VERSION])
        assertEquals(true, values[Property.NO_LOAD_STOP])
        assertNull(values[Property.INITIAL])
    }

    @Test
    fun `decodes running frames`() {
        val values = decoded(*runningFrames.toTypedArray())
        assertEquals(Mode.MANUAL, values[Property.MODE])
        assertEquals(BeltState.RUNNING, values[Property.BELT_STATE])
        assertEquals(speedOf(4.0), values[Property.SPEED])
        assertEquals(35.seconds, values[Property.DURATION])
        assertEquals(Distance(3u), values[Property.DISTANCE])
        assertEquals(Energy(202u), values[Property.CALORIES])
        assertEquals(speedOf(4.0), values[Property.STARTUP_SPEED])
        assertEquals(RemoteKey.NONE, values[Property.REMOTE_KEY])
        assertEquals(Instant.fromEpochSeconds(1793368488), values[Property.RECORD_ID])
        assertEquals(
            setOf(PanelReadout.DURATION, PanelReadout.SPEED, PanelReadout.DISTANCE),
            values[Property.PANEL],
        )
    }

    @Test
    fun `decodes the largest duration`() {
        assertEquals(65_535.seconds, decodedValue(Property.DURATION, "FF FF"))
    }

    @Test
    fun `decodes the largest recordId`() {
        assertEquals(
            Instant.fromEpochSeconds(4_294_967_295),
            decodedValue(Property.RECORD_ID, "FF FF FF FF"),
        )
    }

    @Test
    fun `decodes settings`() {
        val values = decoded(
            bytes("F8 B2 0F 15 00 18 78 11 28 12 02 13 00 16 00 09 17 00 FC FD"),
        )
        assertEquals(Sensitivity.MEDIUM, values[Property.SENSITIVITY])
        assertEquals(StartupType.REMOTE_CONTROL, values[Property.STARTUP_TYPE])
        assertEquals(UnitSystem.METRIC, values[Property.UNIT_SYSTEM])
    }

    @Test
    fun `decodes unknown codes`() {
        val values = decoded(bytes("F8 B2 04 12 07 15 05 E9 FD"))
        assertEquals(Sensitivity.UNKNOWN, values[Property.SENSITIVITY])
        assertEquals(Handrail.UNKNOWN, values[Property.HANDRAIL])
    }

    @Test
    fun `with replaces one value`() {
        val values = decoded(
            bytes("F8 B2 0F 15 00 18 78 11 28 12 02 13 00 16 00 09 17 00 FC FD"),
        ).with(Property.STARTUP_SPEED, speedOf(3.5))
        assertEquals(speedOf(3.5), values[Property.STARTUP_SPEED])
        assertEquals(speedOf(12.0), values[Property.MAXIMUM_SPEED])
    }

    private fun <T> decodedValue(property: Property<T>, hex: String): T? =
        propertyValuesOf(property to value(hex))[property]

    private fun decoded(vararg frames: ByteArray) = PropertyValues.fromRawPropertyValues(
        frames.map { frame ->
            assertNotNull(parseProperties(frame))
        }.reduce { merged, values ->
            merged + values
        },
    )
}
