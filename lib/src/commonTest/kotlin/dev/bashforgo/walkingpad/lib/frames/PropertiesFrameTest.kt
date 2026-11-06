@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.childLockStandbyPropertiesFrame
import dev.bashforgo.walkingpad.lib.testing.connectReadFrame
import dev.bashforgo.walkingpad.lib.testing.rawPropertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.recordIdFrame
import dev.bashforgo.walkingpad.lib.testing.splitFrames
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import dev.bashforgo.walkingpad.lib.testing.value
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PropertiesFrameTest {
    @Test
    fun propertiesRequestListsTheIds() {
        assertContentEquals(
            bytes("F7 B1 06 07 15 16 08 18 1E 27 FD"),
            propertiesRequest(
                linkedSetOf(
                    Property.MAX_WALKING_SPEED,
                    Property.HANDRAIL,
                    Property.MCU_VERSION,
                    Property.INITIAL,
                    Property.MAX_SPEED,
                    Property.NO_LOAD_STOP,
                ),
            ).frame,
        )
    }

    @Test
    fun propertiesRequestFitsOneWrite() {
        assertEquals(
            20,
            propertiesRequest(
                Property.entries.take(MAX_NUMBER_OF_PROPERTIES_PER_REQUEST).toSet(),
            ).frame.size,
        )
    }

    @Test
    fun propertiesRequestRefusesMoreThanFitsOneWrite() {
        assertFailsWith<IllegalArgumentException> {
            propertiesRequest(
                Property.entries.take(MAX_NUMBER_OF_PROPERTIES_PER_REQUEST + 1).toSet(),
            )
        }
    }

    @Test
    fun parsesPropertyValues() {
        assertEquals(
            rawPropertyValuesOf(Property.RECORD_ID to value("6A E3 C5 BC")),
            parseProperties(recordIdFrame),
        )
    }

    @Test
    fun parsesTheChildLockOffInStandby() {
        assertEquals(
            rawPropertyValuesOf(Property.CHILD_LOCK to value("00"), Property.MODE to value("02")),
            parseProperties(childLockStandbyPropertiesFrame),
        )
    }

    @Test
    fun parsesTheReplyToTheConnectRead() {
        assertEquals(
            rawPropertyValuesOf(
                Property.HANDRAIL to value("00"),
                Property.MAX_WALKING_SPEED to value("3C"),
                Property.MAX_SPEED to value("78"),
                Property.MCU_VERSION to value("00 09"),
                Property.NO_LOAD_STOP to value("01"),
            ),
            parseProperties(connectReadFrame),
        )
    }

    @Test
    fun parsesAValueHoldingTheEndByte() {
        assertEquals(
            rawPropertyValuesOf(
                Property.DISTANCE to value("00 00"),
                Property.CALORIES to value("00 00 00"),
                Property.PANEL to value("07"),
                Property.TARGET to value("00 00 44 FD"),
            ),
            parseProperties(splitFrames[1]),
        )
    }

    @Test
    fun parsesSeveralPropertyValues() {
        assertEquals(
            rawPropertyValuesOf(Property.MODE to value("02"), Property.TIME to value("02 48")),
            parseProperties(bytes("F8 B2 05 01 02 0D 02 48 11 FD")),
        )
    }

    @Test
    fun stopsPropertyValuesAtAnUnknownId() {
        assertEquals(
            rawPropertyValuesOf(Property.TIME to value("02 48")),
            parseProperties(bytes("F8 B2 06 0D 02 48 20 01 02 32 FD")),
        )
    }

    @Test
    fun stopsPropertyValuesAtATruncatedValue() {
        assertEquals(rawPropertyValuesOf(), parseProperties(bytes("F8 B2 02 0D 02 C3 FD")))
    }

    @Test
    fun ignoresOtherFramesForProperties() {
        assertNull(parseProperties(statusFrame))
    }

    /** The frame for imperial. */
    @Test
    fun propertyWriteRequestCarriesLengthIdAndValue() {
        assertContentEquals(
            bytes("F7 B3 02 17 01 CD FD"),
            propertyWriteRequest(Property.UNIT_SYSTEM, 1u).frame,
        )
    }

    @Test
    fun propertyWriteRequestRefusesAValueOverItsLength() {
        assertFailsWith<IllegalArgumentException> {
            propertyWriteRequest(Property.MAX_SPEED, 256u)
        }
    }
}
