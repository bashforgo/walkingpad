package dev.bashforgo.walkingpad.app.panel

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.lifecycle.ProcessLifecycleInitializer
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.startup.Initializer
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.Property
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

/**
 * What the app remembers of the panel's own state, process-wide like [Treadmill], so the
 * statistics show the panel's units with no link since the process started. Started at process
 * start by [PanelInitializer].
 */
object Panel {
    /** Set once by [start], at process start. */
    private lateinit var dataStore: DataStore<PanelState>

    /**
     * The units the panel showed at the latest property poll ever, then each change; metric
     * before the first poll.
     */
    val unitSystems: Flow<UnitSystem>
        get() = dataStore.data.map { panelState -> panelState.unitSystem }

    /** Opens the stored state, then remembers each unit system [Treadmill]'s poll sees. */
    internal fun start(context: Context) {
        dataStore = DataStoreFactory.create(
            PanelStateSerializer,
            corruptionHandler = ReplaceFileCorruptionHandler { PanelStateSerializer.defaultValue },
            produceFile = { context.dataStoreFile(FILE_NAME) },
        )
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            polledUnitSystems(Treadmill.state).collect { unitSystem ->
                dataStore.updateData { panelState -> panelState.copy(unitSystem = unitSystem) }
            }
        }
    }
}

private const val FILE_NAME = "panel.json"

/**
 * Each unit system a property poll in [treadmillStates] reports, when it changes: never
 * [TreadmillState.unitSystem]'s metric before the first poll.
 */
internal fun polledUnitSystems(treadmillStates: Flow<TreadmillState>): Flow<UnitSystem> =
    treadmillStates
        .mapNotNull { treadmillState -> treadmillState.propertyValues?.get(Property.UNIT_SYSTEM) }
        .map(UnitSystem::fromTreadmillUnitSystem)
        .distinctUntilChanged()

/** Starts [Panel] at process start, through `androidx.startup` (see the manifest). */
class PanelInitializer : Initializer<Panel> {
    override fun create(context: Context): Panel = Panel.apply { start(context) }

    override fun dependencies(): List<Class<out Initializer<*>>> =
        listOf(ProcessLifecycleInitializer::class.java)
}
