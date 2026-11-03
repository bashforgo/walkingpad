package dev.bashforgo.walkingpad.app

import android.bluetooth.le.ScanFilter
import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.BluetoothLeDeviceFilter
import android.companion.CompanionDeviceManager
import android.content.Context
import android.content.IntentSender
import android.os.ParcelUuid
import dev.bashforgo.walkingpad.lib.WALKINGPAD_SERVICE
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.uuid.toJavaUuid

private val logger = KotlinLogging.logger {}

/** The MAC address of the treadmill this app is associated with, if any. */
fun Context.associatedMacAddress(): String? = getSystemService(CompanionDeviceManager::class.java)
    .myAssociations
    .firstNotNullOfOrNull { associationInfo -> associationInfo.deviceMacAddress?.toString() }

/**
 * Asks the system to associate a WalkingPad: [onPending] gets the picker to launch, and
 * [onCreated] the treadmill's MAC address once the user picks it.
 */
fun Context.associate(onPending: (IntentSender) -> Unit, onCreated: (String) -> Unit) {
    val request = AssociationRequest.Builder()
        .addDeviceFilter(
            BluetoothLeDeviceFilter.Builder()
                .setScanFilter(
                    ScanFilter.Builder()
                        .setServiceUuid(ParcelUuid(WALKINGPAD_SERVICE.toJavaUuid()))
                        .build(),
                )
                .build(),
        )
        .setSingleDevice(true)
        .build()
    getSystemService(CompanionDeviceManager::class.java).associate(
        request,
        mainExecutor,
        object : CompanionDeviceManager.Callback() {
            override fun onAssociationPending(intentSender: IntentSender) = onPending(intentSender)

            override fun onAssociationCreated(associationInfo: AssociationInfo) {
                associationInfo.deviceMacAddress?.toString()?.let(onCreated)
            }

            override fun onFailure(error: CharSequence?) {
                logger.warn { "Association failed: $error" }
            }
        },
    )
}
