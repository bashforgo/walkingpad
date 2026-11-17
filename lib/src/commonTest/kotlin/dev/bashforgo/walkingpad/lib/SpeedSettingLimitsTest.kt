@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.parseDeviceInfo
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.SpeedSettingLimits
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.deviceInfoFrame
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.speedOf
import dev.bashforgo.walkingpad.lib.testing.value
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SpeedSettingLimitsTest {
    /** Captured: minimum speed 0.5 km/h, the device info's max speed 12.0 km/h. */
    private val deviceInfo = assertNotNull(parseDeviceInfo(deviceInfoFrame))

    @Test
    fun `follow the treadmill's speed settings`() {
        assertEquals(
            SpeedSettingLimits(
                maximumSpeed = Limits(speedOf(6.0), speedOf(12.0)),
                maximumWalkingSpeed = Limits(speedOf(4.0), speedOf(6.0)),
                startupSpeed = Limits(speedOf(0.5), speedOf(6.0)),
            ),
            speedSettingLimitsFor(maximumSpeed = "78", maximumWalkingSpeed = "3C"),
        )
    }

    @Test
    fun `link the max speed settings`() {
        assertEquals(
            SpeedSettingLimits(
                maximumSpeed = Limits(speedOf(4.5), speedOf(12.0)),
                maximumWalkingSpeed = Limits(speedOf(4.0), speedOf(5.0)),
                startupSpeed = Limits(speedOf(0.5), speedOf(4.5)),
            ),
            speedSettingLimitsFor(maximumSpeed = "32", maximumWalkingSpeed = "2D"),
        )
    }

    @Test
    fun `the max walking speed setting starts at the treadmill's floor below it`() {
        assertEquals(
            Limits(speedOf(2.0), speedOf(6.0)),
            speedSettingLimitsFor(
                maximumSpeed = "78",
                maximumWalkingSpeed = "3C",
                startup = "0A",
            )?.maximumWalkingSpeed,
        )
    }

    @Test
    fun `max speed setting starts at the startup speed without a max walking speed setting`() {
        assertEquals(
            Limits(speedOf(4.0), speedOf(12.0)),
            speedSettingLimitsFor(maximumSpeed = "78", maximumWalkingSpeed = "00")
                ?.maximumSpeed,
        )
    }

    @Test
    fun `startup speed goes up to the max speed setting without a max walking speed setting`() {
        assertEquals(
            Limits(speedOf(0.5), speedOf(12.0)),
            speedSettingLimitsFor(maximumSpeed = "78", maximumWalkingSpeed = "00")
                ?.startupSpeed,
        )
    }

    @Test
    fun `is null without the startup speed`() {
        assertNull(
            speedSettingLimitsOf(
                deviceInfo,
                propertyValuesOf(
                    Property.MAXIMUM_SPEED to value("78"),
                    Property.MAXIMUM_WALKING_SPEED to value("3C"),
                ),
            ),
        )
    }

    private fun speedSettingLimitsFor(
        maximumSpeed: String,
        maximumWalkingSpeed: String,
        startup: String = "28",
    ) = speedSettingLimitsOf(
        deviceInfo,
        propertyValuesOf(
            Property.MAXIMUM_SPEED to value(maximumSpeed),
            Property.MAXIMUM_WALKING_SPEED to value(maximumWalkingSpeed),
            Property.STARTUP_SPEED to value(startup),
        ),
    )
}
