@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.legacy.LegacyParameter
import dev.bashforgo.walkingpad.lib.legacy.LegacyParameters
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.legacyParametersFrame
import dev.bashforgo.walkingpad.lib.testing.maximumWalkingSpeedSetFrame
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.startupSpeedWriteFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class LegacyParametersFrameTest {
    @Test
    fun `legacyParametersRequest asks for all`() {
        assertContentEquals(bytes("F7 A6 00 00 00 00 00 A6 FD"), legacyParametersRequest.frame)
    }

    @Test
    fun `calibrationStartRequest sends one`() {
        assertContentEquals(bytes("F7 A6 02 00 00 00 01 A9 FD"), calibrationStartRequest.frame)
    }

    @Test
    fun `calibrationStopRequest sends zero`() {
        assertContentEquals(bytes("F7 A6 02 00 00 00 00 A8 FD"), calibrationStopRequest.frame)
    }

    @Test
    fun `legacyParameterRequest carries the key and value`() {
        assertContentEquals(
            bytes("F7 A6 09 00 00 00 01 B0 FD"),
            legacyParameterRequest(LegacyParameter.CHILD_LOCK, true).frame,
        )
    }

    @Test
    fun `the startup speed is sent in tenths of a kmh`() {
        assertContentEquals(
            bytes("F7 A6 04 00 00 00 28 D2 FD"),
            legacyParameterRequest(LegacyParameter.STARTUP_SPEED, speedOf(4.0)).frame,
        )
    }

    @Test
    fun `a speed over one byte can't be set`() {
        assertFailsWith<IllegalArgumentException> {
            legacyParameterRequest(LegacyParameter.MAXIMUM_SPEED, speedOf(25.6))
        }
    }

    @Test
    fun `sensitivity is sent as its code`() {
        assertContentEquals(
            bytes("F7 A6 06 00 00 00 01 AD FD"),
            legacyParameterRequest(LegacyParameter.SENSITIVITY, Sensitivity.HIGH).frame,
        )
    }

    @Test
    fun `sensitivity NONE can't be set`() {
        assertFailsWith<IllegalArgumentException> {
            legacyParameterRequest(LegacyParameter.SENSITIVITY, Sensitivity.NONE)
        }
    }

    @Test
    fun `unknown values can't be set`() {
        assertFailsWith<IllegalArgumentException> {
            legacyParameterRequest(LegacyParameter.UNIT_SYSTEM, UnitSystem.UNKNOWN)
        }
    }

    @Test
    fun `the panel is sent as a bitmask`() {
        assertContentEquals(
            bytes("F7 A6 07 00 00 00 1F CC FD"),
            legacyParameterRequest(LegacyParameter.PANEL, PanelReadout.entries.toSet()).frame,
        )
    }

    @Test
    fun `an empty panel can't be set`() {
        assertFailsWith<IllegalArgumentException> {
            legacyParameterRequest(LegacyParameter.PANEL, emptySet())
        }
    }

    @Test
    fun `parses the legacy parameters frame`() {
        assertEquals(
            LegacyParameters(
                maximumSpeed = speedOf(12.0),
                startupSpeed = speedOf(4.0),
                startupType = StartupType.REMOTE_CONTROL,
                sensitivity = Sensitivity.MEDIUM,
                panel = setOf(PanelReadout.DURATION, PanelReadout.SPEED, PanelReadout.DISTANCE),
                isChildLockOn = false,
                unitSystem = UnitSystem.METRIC,
                maximumWalkingSpeed = speedOf(6.0),
            ),
            parseLegacyParameters(legacyParametersFrame),
        )
    }

    @Test
    fun `the legacy parameters after a write hold the new value`() {
        assertEquals(speedOf(3.5), parseLegacyParameters(startupSpeedWriteFrame)?.startupSpeed)
    }

    @Test
    fun `the max walking speed setting follows its property`() {
        assertEquals(
            speedOf(5.0),
            parseLegacyParameters(maximumWalkingSpeedSetFrame)?.maximumWalkingSpeed,
        )
    }

    @Test
    fun `ignores other frames for legacy parameters`() {
        assertNull(parseLegacyParameters(statusFrame))
    }
}
