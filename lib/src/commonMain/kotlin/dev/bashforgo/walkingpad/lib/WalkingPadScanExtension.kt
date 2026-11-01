package dev.bashforgo.walkingpad.lib

import com.juul.kable.Scanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Nearby BLE devices advertising the WalkingPad service, as [Candidate]s. */
public fun WalkingPad.Companion.scan(): Flow<Candidate> =
    Scanner { filters { match { services = listOf(WALKINGPAD_SERVICE) } } }
        .advertisements
        .map(::Candidate)

/** Scans until the WalkingPad with this [macAddress] shows up. */
public suspend fun WalkingPad.Companion.find(macAddress: String): Candidate =
    scan().first { candidate -> candidate.macAddress.equals(macAddress, ignoreCase = true) }
