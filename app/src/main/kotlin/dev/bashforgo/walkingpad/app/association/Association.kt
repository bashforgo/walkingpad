package dev.bashforgo.walkingpad.app.association

import android.bluetooth.le.ScanFilter
import android.companion.AssociationInfo
import android.companion.AssociationRequest
import android.companion.BluetoothLeDeviceFilter
import android.companion.CompanionDeviceManager
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.os.ParcelUuid
import androidx.startup.Initializer
import dev.bashforgo.walkingpad.app.link.LinkService
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.lib.WALKINGPAD_SERVICE
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.uuid.toJavaUuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private val logger = KotlinLogging.logger {}

/**
 * The `CompanionDeviceManager` association with the treadmill, process-wide like [Treadmill], so
 * the screens and [LinkService] share one [macAddress].
 *
 * shortcut: read from the system once per process, so an association dropped outside the app
 * (system settings, adb) shows only after a restart; listen to the system if that ever matters.
 */
object Association {
    private val mutableMacAddress = MutableStateFlow<String?>(null)

    /**
     * The associated treadmill's MAC address, null while there is none. Loaded at process start by
     * [AssociationInitializer], before any screen or service reads it.
     */
    val macAddress: StateFlow<String?> = mutableMacAddress.asStateFlow()

    internal fun load(context: Context) {
        mutableMacAddress.value = context
            .companionDeviceManager()
            .myAssociations
            .firstNotNullOfOrNull { associationInfo ->
                associationInfo.deviceMacAddress?.toString()
            }
    }

    /**
     * Asks the system to associate a WalkingPad: [onPending] gets the picker to launch;
     * [macAddress] changes once the user picks it.
     */
    fun associate(context: Context, onPending: (IntentSender) -> Unit) {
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
        context.companionDeviceManager().associate(
            request,
            context.mainExecutor,
            object : CompanionDeviceManager.Callback() {
                override fun onAssociationPending(intentSender: IntentSender) =
                    onPending(intentSender)

                override fun onAssociationCreated(associationInfo: AssociationInfo) {
                    mutableMacAddress.value =
                        associationInfo.deviceMacAddress?.toString() ?: return
                }

                override fun onFailure(error: CharSequence?) {
                    logger.warn { "Association failed: $error" }
                }
            },
        )
    }

    /** Disconnects and drops every association: back to pairing. */
    fun disassociate(context: Context) {
        context.stopService(Intent(context, LinkService::class.java))
        val companionDeviceManager = context.companionDeviceManager()
        companionDeviceManager.myAssociations.forEach { associationInfo ->
            companionDeviceManager.disassociate(associationInfo.id)
        }
        mutableMacAddress.value = null
    }
}

private fun Context.companionDeviceManager(): CompanionDeviceManager =
    getSystemService(CompanionDeviceManager::class.java)

/** Loads [Association] at process start, through `androidx.startup` (see the manifest). */
class AssociationInitializer : Initializer<Association> {
    override fun create(context: Context): Association = Association.apply { load(context) }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
