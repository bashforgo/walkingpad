package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private const val DEVICE_INFO_MINIMUM_SPEED = 8

class LimitsTest {
    private val limits = Limits(Speed(0.5), Speed(6.0))

    @Test
    fun containsSpeedsBetweenTheLimitsBothIncluded() {
        assertTrue(Speed(0.5) in limits)
        assertTrue(Speed(6.0) in limits)
    }

    @Test
    fun doesNotContainSpeedsOutsideTheLimits() {
        assertFalse(Speed(0.4) in limits)
        assertFalse(Speed(6.1) in limits)
    }

    @Test
    fun minimumIsTheDeviceInfoMinimum() {
        assertEquals(Speed(1.0), limitsOf(deviceInfoWithMinimum(10), handrailDown).minimumSpeed)
    }

    @Test
    fun minimumIsNeverBelowHalfAKmh() {
        assertEquals(Speed(0.5), limitsOf(deviceInfoWithMinimum(3), handrailDown).minimumSpeed)
    }

    @Test
    fun maximumIsTheTopWalkingSpeedWithTheHandrailDown() {
        assertEquals(Speed(6.0), limitsOf(deviceInfo, handrailDown).maximumSpeed)
    }

    @Test
    fun maximumIsTheMaximumSpeedWithTheHandrailUp() {
        assertEquals(Speed(12.0), limitsOf(deviceInfo, maximumsWithHandrail("01")).maximumSpeed)
    }

    @Test
    fun failsWithoutTheHandrail() {
        assertFailsWith<IllegalStateException> {
            limitsOf(
                deviceInfo,
                PropertyValues(
                    rawValues(
                        Property.MAX_WALKING_SPEED to value("3C"),
                        Property.MAX_SPEED to value("78")
                    )
                )
            )
        }
    }

    // Captured: minimum speed 0.5 km/h.
    private val deviceInfo = assertNotNull(parseDeviceInfo(infoReply))

    private val handrailDown = maximumsWithHandrail("00")

    private fun deviceInfoWithMinimum(tenthsKmh: Int): DeviceInfo = assertNotNull(
        parseDeviceInfo(
            infoReply.copyOf().also { frame ->
                frame[DEVICE_INFO_MINIMUM_SPEED] = tenthsKmh.toByte()
            }
        )
    )

    private fun maximumsWithHandrail(handrail: String) = PropertyValues(
        rawValues(
            Property.HANDRAIL to value(handrail),
            Property.MAX_WALKING_SPEED to value("3C"),
            Property.MAX_SPEED to value("78")
        )
    )
}
