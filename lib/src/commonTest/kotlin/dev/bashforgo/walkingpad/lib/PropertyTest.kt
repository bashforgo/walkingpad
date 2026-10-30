package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseProperties
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.RemoteKey
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.utilities.hex
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class PropertyTest {
    // Captured from the treadmill: walking at 4.0 km/h in manual mode, 35 s in.
    private val walkingReply = listOf(
        bytes("F8 B2 0F 01 01 09 01 0C 28 0D 00 23 07 3C 11 28 03 07 B7 FD"),
        bytes("F8 B2 0E 02 00 03 0B 00 00 CA 05 00 00 44 FD 06 00 E6 FD"),
        bytes("F8 B2 08 04 00 00 19 6A E4 A1 A8 6E FD")
    )

    @Test
    fun decodesTheConnectRead() {
        val values = decoded(connectReadReply)
        assertEquals(Speed(6.0), values[Property.MAX_WALKING_SPEED])
        assertEquals(Speed(12.0), values[Property.MAX_SPEED])
        assertEquals(Handrail.DOWN, values[Property.HANDRAIL])
        assertEquals(9u, values[Property.MCU_VERSION])
        assertEquals(true, values[Property.NO_LOAD_STOP])
        assertNull(values[Property.INITIAL])
    }

    @Test
    fun decodesAWalkingReply() {
        val values = decoded(*walkingReply.toTypedArray())
        assertEquals(Mode.MANUAL, values[Property.MODE])
        assertEquals(BeltState.RUNNING, values[Property.BELT_STATE])
        assertEquals(Speed(4.0), values[Property.SPEED])
        assertEquals(35.seconds, values[Property.TIME])
        assertEquals(Distance(30u), values[Property.DISTANCE])
        assertEquals(2.02, values[Property.CALORIES])
        assertEquals(Speed(4.0), values[Property.STARTUP_SPEED])
        assertEquals(RemoteKey.NONE, values[Property.REMOTE_KEY])
        assertEquals(Instant.fromEpochSeconds(1793368488), values[Property.RECORD_ID])
        assertEquals(
            setOf(PanelReadout.TIME, PanelReadout.SPEED, PanelReadout.DISTANCE),
            values[Property.PANEL]
        )
    }

    @Test
    fun decodesTheLargestTime() {
        assertEquals(65_535.seconds, decodedValue(Property.TIME, "FF FF"))
    }

    @Test
    fun decodesTheLargestRecordId() {
        assertEquals(
            Instant.fromEpochSeconds(4_294_967_295),
            decodedValue(Property.RECORD_ID, "FF FF FF FF")
        )
    }

    @Test
    fun decodesSettings() {
        val values = decoded(
            bytes("F8 B2 0F 15 00 18 78 11 28 12 02 13 00 16 00 09 17 00 FC FD")
        )
        assertEquals(Sensitivity.MEDIUM, values[Property.SENSITIVITY])
        assertEquals(StartupType.REMOTE_CONTROL, values[Property.STARTUP_TYPE])
        assertEquals(UnitSystem.METRIC, values[Property.UNIT_SYSTEM])
    }

    @Test
    fun decodesUnknownCodes() {
        val values = decoded(bytes("F8 B2 04 12 07 15 05 E9 FD"))
        assertEquals(Sensitivity.UNKNOWN, values[Property.SENSITIVITY])
        assertEquals(Handrail.UNKNOWN, values[Property.HANDRAIL])
    }

    private fun <T> decodedValue(property: Property<T>, hex: String): T? =
        PropertyValues(rawValues(property to value(hex)))[property]

    private fun decoded(vararg frames: ByteArray) =
        PropertyValues(frames.map { assertNotNull(parseProperties(it)) }.reduce { a, b -> a + b })
}
