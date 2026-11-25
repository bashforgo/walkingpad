package dev.bashforgo.walkingpad.app.panel

import androidx.datastore.core.Serializer
import dev.bashforgo.walkingpad.app.generic.JsonFileSerializer
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlinx.serialization.Serializable

/**
 * What the app remembers of the panel's own state. Enums are stored by name: renaming an entry,
 * or removing a field, drops what was remembered.
 */
@Serializable
data class PanelState(val unitSystem: UnitSystem = UnitSystem.METRIC)

/** [PanelState] as JSON. */
object PanelStateSerializer : Serializer<PanelState> by JsonFileSerializer(
    PanelState.serializer(),
    PanelState(),
    "panel state",
)
