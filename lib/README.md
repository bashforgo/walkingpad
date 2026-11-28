# lib

Kotlin Multiplatform (Android, JVM) library for the WalkingPad's Bluetooth LE protocol, on
[Kable](https://github.com/JuulLabs/kable). It protects the device and talks to it. Making sense of
a status is the consumer's job.

## Usage

```kotlin
WalkingPad(WalkingPad.find("AA:BB:CC:DD:EE:FF")).use { walkingPad ->
    walkingPad.withConnection { connection ->
        println(connection.status())
        connection.deviceInfo() // Sets the clock. Can end a stopped workout.
            .then { deviceInfo -> connection.limits(deviceInfo) }
            .then { limits -> connection.setSpeed(limits.coerce(Speed(35u)), limits) }
    }
}
```

- Requests return a `Reply`: `Received`, `NotSent`, `NoReply` or `Disconnected`. Chain with `then`
  and `map`. Exceptions are for caller bugs only.
- `withConnection {}` for one-off work, `link()` to stay connected and reconnect. Never both.
- No polling. `status()` reads once; loop it yourself.
- Checked requests send only when the status says the treadmill will act on them. `unchecked` skips
  the check, not the [never sent](#never-sent) list.
- `workoutRecords()` acknowledges each record. The treadmill never sends it again, to any app.
- `lib.testing`: captured frames and builders, behind `@OptIn(TestOnly::class)`.

The KDoc has the details.

## Protocol

As the R2 speaks it.

- GATT: service `FE00`, write `FE02` (without response), notify `FE01`.
- Frames: `F7 command payload… checksum FD` out, `F8 … FD` in. The checksum is the low byte of
  command plus payload. Big-endian.
- Notifications don't line up with frames, so frames are reassembled byte by byte. Android needs the
  largest MTU.
- One frame per 200 ms. The treadmill drops frames sent closer.
- `A2` status and belt control, `A5` device info, `B1` property read, `B3` property write (both
  answered with `B2`), `A7` records, `A6` legacy parameters.
- Protocol version 20 and up uses properties. The R2 reports 30. No fallback.
- After a power cycle, property reads get no reply until one device info request.

### Never sent

Firmware updates. Boot logo writes. Device unlock, factory test and course mode frames. Anything
undocumented. Values outside the documented ranges, except on purpose: unchecked speeds up to 25.5
km/h, a panel with a single readout, the remote control startup type.

## Tests

```sh
./gradlew :lib:check
./gradlew :lib:updateKotlinAbi # After a public API change.
```

`FakePeripheral` replays the frames captured in
[`KnownValues.kt`](src/commonMain/kotlin/dev/bashforgo/walkingpad/lib/testing/KnownValues.kt). No
hardware involved.
