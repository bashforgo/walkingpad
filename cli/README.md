# cli

Dev harness for `lib`: one command per capability, against a real treadmill.

Control commands start, stop and change the belt's speed with no confirmation. Setting writes
persist.

## Usage

```sh
./gradlew -q :cli:runJvm --args="scan"
WALKINGPAD_DEVICE=AA:BB:CC:DD:EE:FF ./gradlew -q :cli:runJvm --args="status -w 30s"
```

`--args="--help"` lists the commands, `--args="<command> --help"` their options.

- `WALKINGPAD_DEVICE`: the address, as `scan` prints it. Or `-d`.
- `WALKINGPAD_LOG_LEVEL`: stderr, `WARN` by default. `-v`, `-vv`, `-vvv` override it.
- `WALKINGPAD_DEBUG_LOG`: every frame, as JSON Lines. Relative to `cli/`.
- `WALKINGPAD_DEBUG_LOG_LEVEL`: `TRACE` by default.

Durations need a unit (`5s`, `Infinity`). `-t` takes seconds. `status` runs until killed unless
given `-w`; control commands exit 10 s after their request. Connecting has no timeout.

## Commands

- Reads: `scan`, `status`, `properties`, `legacy-parameters`.
- Reads with a side effect: `info` and `limits` set the clock, which can end a stopped workout.
  `records` acknowledges each record; the treadmill never sends it again.
- Belt: `start`, `stop`, `toggle` and `power` check the status first. `speed`, `mode` and
  `calibrate` don't.
- Settings: `set-property`, `set-legacy-parameter`. Unchecked.
