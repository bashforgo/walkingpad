@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.DeviceInfo
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.value
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val DEVICE_INFO_MINIMUM_SPEED = 8

class LimitsTest {
    private val limits = Limits(speedOf(0.5), speedOf(6.0))

    @Test
    fun `contains speeds between the limits, both included`() {
        assertTrue(speedOf(0.5) in limits)
        assertTrue(speedOf(6.0) in limits)
    }

    @Test
    fun `does not contain speeds outside the limits`() {
        assertFalse(speedOf(0.4) in limits)
        assertFalse(speedOf(6.1) in limits)
    }

    @Test
    fun `coerce keeps a speed within the limits`() {
        assertEquals(speedOf(3.5), limits.coerce(speedOf(3.5)))
    }

    @Test
    fun `coerce raises a speed below the minimum`() {
        assertEquals(speedOf(0.5), limits.coerce(speedOf(0.4)))
    }

    @Test
    fun `coerce lowers a speed above the maximum`() {
        assertEquals(speedOf(6.0), limits.coerce(speedOf(6.4)))
    }

    @Test
    fun `is at the edge at either limit`() {
        assertTrue(limits.isAtEdge(speedOf(0.5)))
        assertTrue(limits.isAtEdge(speedOf(6.0)))
    }

    @Test
    fun `is not at the edge between the limits`() {
        assertFalse(limits.isAtEdge(speedOf(0.6)))
        assertFalse(limits.isAtEdge(speedOf(5.9)))
    }

    @Test
    fun `minimum is the device info minimum`() {
        assertEquals(speedOf(1.0), limitsOf(deviceInfoWithMinimum(10), handrailDown)?.minimumSpeed)
    }

    @Test
    fun `minimum is never below half a kmh`() {
        assertEquals(speedOf(0.5), limitsOf(deviceInfoWithMinimum(3), handrailDown)?.minimumSpeed)
    }

    @Test
    fun `maximum is the max walking speed setting with the handrail down`() {
        assertEquals(speedOf(6.0), limitsOf(deviceInfo, handrailDown)?.maximumSpeed)
    }

    @Test
    fun `maximum is the max speed setting with the handrail up`() {
        assertEquals(
            speedOf(12.0),
            limitsOf(deviceInfo, maximumSpeedSettingsWithHandrail("01"))?.maximumSpeed,
        )
    }

    @Test
    fun `is null without the handrail`() {
        assertNull(
            limitsOf(
                deviceInfo,
                propertyValuesOf(
                    Property.MAXIMUM_WALKING_SPEED to value("3C"),
                    Property.MAXIMUM_SPEED to value("78"),
                ),
            ),
        )
    }

    /** Captured: minimum speed 0.5 km/h. */
    private val deviceInfo = assertNotNull(parseDeviceInfo(deviceInfoFrame))

    private val handrailDown = maximumSpeedSettingsWithHandrail("00")

    private fun deviceInfoWithMinimum(tenthsKmh: Int): DeviceInfo = assertNotNull(
        parseDeviceInfo(
            deviceInfoFrame.copyOf().also { frame ->
                frame[DEVICE_INFO_MINIMUM_SPEED] = tenthsKmh.toByte()
            },
        ),
    )

    private fun maximumSpeedSettingsWithHandrail(handrail: String) = propertyValuesOf(
        Property.HANDRAIL to value(handrail),
        Property.MAXIMUM_WALKING_SPEED to value("3C"),
        Property.MAXIMUM_SPEED to value("78"),
    )
}
