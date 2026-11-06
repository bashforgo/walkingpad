@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib.frames

import dev.bashforgo.walkingpad.lib.legacy.LegacyParameter
import dev.bashforgo.walkingpad.lib.legacy.LegacyParameters
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.bytes
import dev.bashforgo.walkingpad.lib.testing.legacyParametersFrame
import dev.bashforgo.walkingpad.lib.testing.maxWalkingSpeedSetFrame
import dev.bashforgo.walkingpad.lib.testing.startupSpeedWriteFrame
import dev.bashforgo.walkingpad.lib.testing.statusFrame
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class LegacyParametersFrameTest {
    @Test
    fun legacyParametersRequestAsksForAll() {
        assertContentEquals(bytes("F7 A6 00 00 00 00 00 A6 FD"), legacyParametersRequest.frame)
    }

    @Test
    fun calibrationStartRequestSendsOne() {
        assertContentEquals(bytes("F7 A6 02 00 00 00 01 A9 FD"), calibrationStartRequest.frame)
    }

    @Test
    fun calibrationStopRequestSendsZero() {
        assertContentEquals(bytes("F7 A6 02 00 00 00 00 A8 FD"), calibrationStopRequest.frame)
    }

    @Test
    fun legacyParameterRequestCarriesKeyAndValue() {
        assertContentEquals(
            bytes("F7 A6 09 00 00 00 01 B0 FD"),
            legacyParameterRequest(LegacyParameter.CHILD_LOCK, true).frame,
        )
    }

    @Test
    fun startupSpeedIsSentInTenthsKmh() {
        assertContentEquals(
            bytes("F7 A6 04 00 00 00 28 D2 FD"),
            legacyParameterRequest(LegacyParameter.STARTUP_SPEED, Speed(4.0)).frame,
        )
    }

    @Test
    fun speedOverOneByteCantBeSet() {
        assertFailsWith<IllegalArgumentException> {
            legacyParameterRequest(LegacyParameter.MAX_SPEED, Speed(25.6))
        }
    }

    @Test
    fun sensitivityIsSentAsItsCode() {
        assertContentEquals(
            bytes("F7 A6 06 00 00 00 01 AD FD"),
            legacyParameterRequest(LegacyParameter.SENSITIVITY, Sensitivity.HIGH).frame,
        )
    }

    @Test
    fun sensitivityNoneCantBeSet() {
        assertFailsWith<IllegalArgumentException> {
            legacyParameterRequest(LegacyParameter.SENSITIVITY, Sensitivity.NONE)
        }
    }

    @Test
    fun unknownValuesCantBeSet() {
        assertFailsWith<IllegalArgumentException> {
            legacyParameterRequest(LegacyParameter.UNIT_SYSTEM, UnitSystem.UNKNOWN)
        }
    }

    @Test
    fun panelIsSentAsBitmask() {
        assertContentEquals(
            bytes("F7 A6 07 00 00 00 1F CC FD"),
            legacyParameterRequest(LegacyParameter.PANEL, PanelReadout.entries.toSet()).frame,
        )
    }

    @Test
    fun emptyPanelCantBeSet() {
        assertFailsWith<IllegalArgumentException> {
            legacyParameterRequest(LegacyParameter.PANEL, emptySet())
        }
    }

    @Test
    fun parsesLegacyParametersFrame() {
        assertEquals(
            LegacyParameters(
                maxSpeed = Speed(12.0),
                startupSpeed = Speed(4.0),
                startupType = StartupType.REMOTE_CONTROL,
                sensitivity = Sensitivity.MEDIUM,
                panel = setOf(PanelReadout.TIME, PanelReadout.SPEED, PanelReadout.DISTANCE),
                isChildLockOn = false,
                unitSystem = UnitSystem.METRIC,
                maxWalkingSpeed = Speed(6.0),
            ),
            parseLegacyParameters(legacyParametersFrame),
        )
    }

    @Test
    fun replyToAWriteHoldsTheNewValue() {
        assertEquals(Speed(3.5), parseLegacyParameters(startupSpeedWriteFrame)?.startupSpeed)
    }

    @Test
    fun maxWalkingSpeedFollowsItsProperty() {
        assertEquals(
            Speed(5.0),
            parseLegacyParameters(maxWalkingSpeedSetFrame)?.maxWalkingSpeed,
        )
    }

    @Test
    fun ignoresOtherFramesForParameters() {
        assertNull(parseLegacyParameters(statusFrame))
    }
}
