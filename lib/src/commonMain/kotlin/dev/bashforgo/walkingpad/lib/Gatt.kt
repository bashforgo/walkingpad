package dev.bashforgo.walkingpad.lib

import com.juul.kable.Bluetooth
import com.juul.kable.characteristicOf

internal val WALKINGPAD_SERVICE = Bluetooth.BaseUuid + 0xfe00

internal val NOTIFY_CHARACTERISTIC =
    characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe01)

internal val WRITE_CHARACTERISTIC =
    characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe02)
