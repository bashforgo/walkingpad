package dev.bashforgo.walkingpad.lib

import com.juul.kable.Scanner
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

private val logger = KotlinLogging.logger {}

/** Nearby BLE devices advertising the WalkingPad service, as [Candidate]s. */
public fun WalkingPad.Companion.scan(): Flow<Candidate> =
    Scanner { filters { match { services = listOf(WALKINGPAD_SERVICE) } } }
        .advertisements
        .map(::Candidate)
        .onEach { candidate -> logger.trace { "Advertisement from $candidate" } }

/** Scans until the WalkingPad with this [macAddress] shows up. */
public suspend fun WalkingPad.Companion.find(macAddress: String): Candidate = scan()
    .first { candidate -> candidate.macAddress.equals(macAddress, ignoreCase = true) }
    .also { candidate -> logger.info { "Found $candidate" } }
