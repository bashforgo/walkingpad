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
    /** Captured: minimum speed 0.5 km/h, sport speed 12.0 km/h. */
    private val deviceInfo = assertNotNull(parseDeviceInfo(deviceInfoFrame))

    @Test
    fun `follow the treadmill's speed settings`() {
        assertEquals(
            SpeedSettingLimits(
                maxSpeed = Limits(speedOf(6.0), speedOf(12.0)),
                maxWalkingSpeed = Limits(speedOf(4.0), speedOf(6.0)),
                startupSpeed = Limits(speedOf(0.5), speedOf(6.0)),
            ),
            speedSettingLimitsOf(deviceInfo, speedSettings(max = "78", maxWalking = "3C")),
        )
    }

    @Test
    fun `link the max speeds`() {
        assertEquals(
            SpeedSettingLimits(
                maxSpeed = Limits(speedOf(4.5), speedOf(12.0)),
                maxWalkingSpeed = Limits(speedOf(4.0), speedOf(5.0)),
                startupSpeed = Limits(speedOf(0.5), speedOf(4.5)),
            ),
            speedSettingLimitsOf(deviceInfo, speedSettings(max = "32", maxWalking = "2D")),
        )
    }

    @Test
    fun `the top walking speed starts at the treadmill's floor below it`() {
        assertEquals(
            Limits(speedOf(2.0), speedOf(6.0)),
            speedSettingLimitsOf(
                deviceInfo,
                speedSettings(max = "78", maxWalking = "3C", startup = "0A"),
            )?.maxWalkingSpeed,
        )
    }

    @Test
    fun `max speed starts at the startup speed without a max walking speed`() {
        assertEquals(
            Limits(speedOf(4.0), speedOf(12.0)),
            speedSettingLimitsOf(deviceInfo, speedSettings(max = "78", maxWalking = "00"))
                ?.maxSpeed,
        )
    }

    @Test
    fun `startup speed goes up to the max speed without a max walking speed`() {
        assertEquals(
            Limits(speedOf(0.5), speedOf(12.0)),
            speedSettingLimitsOf(deviceInfo, speedSettings(max = "78", maxWalking = "00"))
                ?.startupSpeed,
        )
    }

    @Test
    fun `is null without the startup speed`() {
        assertNull(
            speedSettingLimitsOf(
                deviceInfo,
                propertyValuesOf(
                    Property.MAX_SPEED to value("78"),
                    Property.MAX_WALKING_SPEED to value("3C"),
                ),
            ),
        )
    }

    private fun speedSettings(max: String, maxWalking: String, startup: String = "28") =
        propertyValuesOf(
            Property.MAX_SPEED to value(max),
            Property.MAX_WALKING_SPEED to value(maxWalking),
            Property.STARTUP_SPEED to value(startup),
        )
}
