# walkingpad

Android app for a KingSmith WalkingPad. Belt control, workout history, statistics, Health Connect
export. No account, no cloud, no internet permission.

<p>
  <img src="docs/screenshots/treadmill.png" width="200" alt="The treadmill screen mid-walk">
  <img src="docs/screenshots/workouts.png" width="200" alt="Every workout, by day">
  <img src="docs/screenshots/workout.png" width="200" alt="A workout's speed over time">
  <img src="docs/screenshots/summary.png" width="200" alt="The month's summary">
</p>

Built for one treadmill, a WalkingPad R2. Nothing else is tested.

## Features

- Live readouts in the panel's dot matrix font. Layout configurable.
- Speed: tap to step, hold to dial in.
- Start/Stop from the notification, lock screen included.
- Every workout stored as it happens. Survives link drops and process death.
- Walks without the phone synced from the treadmill's own records.
- Speed over time, pauses, pace, cadence, step length. Streaks and bests.
- Health Connect export, with walking and pause segments. The local history is the source of truth.

## Modules

- [`app`](app/README.md): the Android app.
- [`lib`](lib/README.md): the protocol, as a Kotlin Multiplatform library.
- [`cli`](cli/README.md): dev harness for `lib`.
- [`scripts`](scripts/README.md): vendor the app's icons and fonts.

## Build

Source only. No releases. JDK 25, Android SDK 37.

```sh
./gradlew check
./gradlew :app:installDebug
```

## Safety

`lib` and the CLI start, stop and speed up the belt. The CLI doesn't ask.

## License

[PolyForm Noncommercial 1.0.0](LICENSE). Source-available, not open source. Commercial use needs a
separate license.

The Bitcount fonts are [SIL OFL 1.1](https://openfontlicense.org); the notice is in their metadata.
The Material Symbols icons are [Apache 2.0](https://www.apache.org/licenses/LICENSE-2.0).

## Disclaimer

An independent project. Not affiliated with, endorsed, sponsored or supported by KingSmith or any of
its affiliates. "KingSmith" and "WalkingPad" are trademarks of their respective owners, used here
only to say which treadmill this works with. No warranty: see [the license](LICENSE). Use on your
own treadmill, at your own risk.
