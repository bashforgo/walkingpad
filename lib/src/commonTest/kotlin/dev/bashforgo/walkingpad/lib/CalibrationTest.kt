package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.calibrationStartRequest
import dev.bashforgo.walkingpad.lib.frames.calibrationStopRequest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class CalibrationTest {
    @Test
    fun calibrationStartsAndStops() = runTest {
        val peripheral = FakePeripheral(backgroundScope.coroutineContext) { emptyList() }

        peripheral.withConnection {
            startCalibration()
            stopCalibration()
        }

        assertEquals(
            frames(calibrationStartRequest, calibrationStopRequest),
            peripheral.writtenFrames,
        )
    }
}
