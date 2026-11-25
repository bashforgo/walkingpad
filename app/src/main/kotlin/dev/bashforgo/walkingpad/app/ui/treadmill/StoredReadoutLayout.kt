package dev.bashforgo.walkingpad.app.ui.treadmill

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.startup.Initializer
import kotlinx.coroutines.flow.Flow

/**
 * The stored readout layout, kept on the phone, process-wide, as the treadmill screen reads it and
 * the readout layout screen changes it. Started at process start by
 * [StoredReadoutLayoutInitializer].
 */
object StoredReadoutLayout {
    /** Set once by [start], at process start. */
    private lateinit var dataStore: DataStore<ReadoutLayout>

    /**
     * The stored readout layout, then each change; [ReadoutLayout.DEFAULT] until one is stored,
     * and in place of one that can't be read.
     */
    val readoutLayouts: Flow<ReadoutLayout> get() = dataStore.data

    /** Updates the stored readout layout by [transform], one update at a time. */
    suspend fun update(transform: (ReadoutLayout) -> ReadoutLayout) {
        dataStore.updateData(transform)
    }

    /** Opens the stored readout layout. */
    fun start(context: Context) {
        dataStore = DataStoreFactory.create(
            ReadoutLayoutSerializer,
            corruptionHandler = ReplaceFileCorruptionHandler {
                ReadoutLayoutSerializer.defaultValue
            },
            produceFile = { context.dataStoreFile(FILE_NAME) },
        )
    }
}

private const val FILE_NAME = "readout_layout.json"

/**
 * Starts [StoredReadoutLayout] at process start, through `androidx.startup` (see the manifest).
 */
class StoredReadoutLayoutInitializer : Initializer<StoredReadoutLayout> {
    override fun create(context: Context): StoredReadoutLayout =
        StoredReadoutLayout.apply { start(context) }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
