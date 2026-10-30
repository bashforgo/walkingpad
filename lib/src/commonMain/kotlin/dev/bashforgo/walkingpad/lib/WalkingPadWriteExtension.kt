package dev.bashforgo.walkingpad.lib

import com.juul.kable.Bluetooth
import com.juul.kable.WriteType
import com.juul.kable.characteristicOf
import dev.bashforgo.walkingpad.lib.utilities.hex

internal val WRITE_CHARACTERISTIC =
    characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe02)

internal suspend fun WalkingPad.write(frame: ByteArray) {
    logger.atDebug {
        message = "Sent"
        payload = mapOf("hex" to hex(frame))
    }
    // FE02 only supports write without response.
    peripheral.write(WRITE_CHARACTERISTIC, frame, WriteType.WithoutResponse)
}
