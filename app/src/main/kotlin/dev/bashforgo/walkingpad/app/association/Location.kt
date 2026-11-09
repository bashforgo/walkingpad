package dev.bashforgo.walkingpad.app.association

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Whether the phone's location is on. Needs no location permission. */
val Context.isLocationEnabled: Boolean
    get() = getSystemService(LocationManager::class.java).isLocationEnabled

/**
 * [isLocationEnabled], now and on every change. The change is a system broadcast, delivered to
 * non-exported receivers too.
 */
fun Context.locationEnabledChanges(): Flow<Boolean> = callbackFlow {
    val receiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(isLocationEnabled)
            }
        }
    registerReceiver(
        receiver,
        IntentFilter(LocationManager.MODE_CHANGED_ACTION),
        Context.RECEIVER_NOT_EXPORTED,
    )
    send(isLocationEnabled)
    awaitClose { unregisterReceiver(receiver) }
}
