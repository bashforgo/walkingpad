package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.datastore.core.Serializer
import dev.bashforgo.walkingpad.app.generic.JsonFileSerializer

/**
 * [ReadoutLayout] as JSON, [ReadoutLayout.DEFAULT] until one is stored; one with a readout that
 * shows twice is corrupt.
 */
object ReadoutLayoutSerializer : Serializer<ReadoutLayout> by JsonFileSerializer(
    ReadoutLayout.serializer(),
    ReadoutLayout.DEFAULT,
    "readout layout",
)
