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
    fun `propertiesRequest lists the IDs`() {
        assertContentEquals(
            bytes("F7 B1 06 07 15 16 08 18 1E 27 FD"),
            propertiesRequest(
                linkedSetOf(
                    Property.MAXIMUM_WALKING_SPEED,
                    Property.HANDRAIL,
                    Property.MCU_VERSION,
                    Property.INITIAL,
                    Property.MAXIMUM_SPEED,
                    Property.NO_LOAD_STOP,
                ),
            ).frame,
        )
    }

    @Test
    fun `propertiesRequest fits one write`() {
        assertEquals(
            20,
            propertiesRequest(
                Property.entries.take(MAXIMUM_NUMBER_OF_PROPERTIES_PER_REQUEST).toSet(),
            ).frame.size,
        )
    }

    @Test
    fun `propertiesRequest refuses more than fits one write`() {
        assertFailsWith<IllegalArgumentException> {
            propertiesRequest(
                Property.entries.take(MAXIMUM_NUMBER_OF_PROPERTIES_PER_REQUEST + 1).toSet(),
            )
        }
    }

    @Test
    fun `parses property values`() {
        assertEquals(
            rawPropertyValuesOf(Property.RECORD_ID to value("6A E3 C5 BC")),
            parseProperties(recordIdFrame),
        )
    }

    @Test
    fun `parses the child lock off in standby`() {
        assertEquals(
            rawPropertyValuesOf(Property.CHILD_LOCK to value("00"), Property.MODE to value("02")),
            parseProperties(childLockStandbyPropertiesFrame),
        )
    }

    @Test
    fun `parses the property values of the connect read`() {
        assertEquals(
            rawPropertyValuesOf(
                Property.HANDRAIL to value("00"),
                Property.MAXIMUM_WALKING_SPEED to value("3C"),
                Property.MAXIMUM_SPEED to value("78"),
                Property.MCU_VERSION to value("00 09"),
                Property.NO_LOAD_STOP to value("01"),
            ),
            parseProperties(connectReadFrame),
        )
    }

    @Test
    fun `parses a value holding the end byte`() {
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
    fun `parses several property values`() {
        assertEquals(
            rawPropertyValuesOf(Property.MODE to value("02"), Property.DURATION to value("02 48")),
            parseProperties(bytes("F8 B2 05 01 02 0D 02 48 11 FD")),
        )
    }

    @Test
    fun `stops property values at an unknown ID`() {
        assertEquals(
            rawPropertyValuesOf(Property.DURATION to value("02 48")),
            parseProperties(bytes("F8 B2 06 0D 02 48 20 01 02 32 FD")),
        )
    }

    @Test
    fun `stops property values at a truncated value`() {
        assertEquals(rawPropertyValuesOf(), parseProperties(bytes("F8 B2 02 0D 02 C3 FD")))
    }

    @Test
    fun `ignores other frames for properties`() {
        assertNull(parseProperties(statusFrame))
    }

    /** The frame for imperial. */
    @Test
    fun `propertyWriteRequest carries the length, ID and value`() {
        assertContentEquals(
            bytes("F7 B3 02 17 01 CD FD"),
            propertyWriteRequest(Property.UNIT_SYSTEM, 1u).frame,
        )
    }

    @Test
    fun `propertyWriteRequest refuses a value over its length`() {
        assertFailsWith<IllegalArgumentException> {
            propertyWriteRequest(Property.MAXIMUM_SPEED, 256u)
        }
    }
}
