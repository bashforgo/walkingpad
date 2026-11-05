# app

The Android app. `Treadmill` owns all talk with the treadmill; `LinkService` keeps it running in
the foreground. Everything the treadmill sends is folded into `TreadmillState`, a pure function
of the statuses (`TreadmillState.after`), with no FSM library.

## UI states

What each screen shows is derived, never stored. `MainUiState` gates the app; past it, a
Navigation 3 back stack of `Destination`s holds the workout screen and, on top, the settings
screen. The workout screen's `WorkoutUiState` combines `Treadmill`'s flows with the long press's
target speed (`workoutUiState`), and every branch below is picked from that.

```mermaid
flowchart TD
    main{"MainUiState from Association.macAddress"} -->|NotAssociated| init["InitScreen: pair the treadmill"]
    main -->|"Associated (starts LinkService)"| workout["WorkoutScreen"]
    main -->|"Associated(linkState, canOpenSettings)"| linkBar["Destinations' LinkBar, above the back stack: LinkIndicator, settings or close"]
    workout -->|"settings button (not on Error); back"| settings["SettingsScreen"]
    settings -->|"Advanced settings button; back"| advanced["AdvancedSettingsScreen: dump polled while shown"]
    advanced -->|"Unpair the treadmill: Association.disassociate"| init
    advanced -->|"Calibrate (Ready or Standby): startCalibration()"| workout
    workout --- inputs
    subgraph inputs ["workoutUiState(...)"]
        state["Treadmill.state: TreadmillState"]
        limits["Treadmill.limits"]
        targetSpeed["WorkoutViewModel targetSpeed (long press)"]
    end
    inputs --> ui["WorkoutUiState"]
    ui -->|treadmill| treadmill{"TreadmillUiState"}
    treadmill -->|"no status or phase yet"| unknown["Unknown: nothing shown"]
    treadmill -->|isStale| lastSeen["LastSeen: dimmed, controls off"]
    treadmill -->|current| live["Live: controls work"]
    lastSeen --> treadmillView{"TreadmillView"}
    live --> treadmillView
    treadmillView -->|"errorCode ≠ NONE, over all below"| error["Error: ErrorCodeNotice, nothing else"]
    treadmillView -->|"Phase.Standby"| standby["Standby: SoleActionButton, hold to power on"]
    treadmillView -->|"Phase.ChildLocked"| childLocked["ChildLocked: SoleActionButton, hold to unlock"]
    treadmillView -->|"Phase.Calibrating"| calibrating["Calibrating: SoleActionButton, tap to stop"]
    treadmillView -->|"any other phase"| awake["Awake: Readouts, SpeedButtons, StartStopButton"]
    awake --> startStopButtonState{"StartStopButtonState, from Phase and Status"}
    startStopButtonState -->|"Countdown(n)"| countdown["Countdown(n)"]
    startStopButtonState -->|RampingDown| rampingDown["RampingDown"]
    startStopButtonState -->|Cooldown| coolingDown["CoolingDown: no press"]
    startStopButtonState -->|SafetyPinOut| safetyPinOut["SafetyPinOut: no press"]
    startStopButtonState -->|Running| stop["Stop"]
    startStopButtonState -->|"ready in manual"| start["Start"]
    startStopButtonState -->|otherwise| unavailable["Unavailable"]
```

The settings screen's `SettingsUiState` comes from `Treadmill.state` (mode, `Phase`, handrail, `isStale`), the
settings and their limits as last read, and whether the treadmill wants a device info request
first.

```mermaid
flowchart TD
    open["SettingsScreen opens, a link comes up, or the device info changes"] --> read["Treadmill.readSettings()"]
    read -->|"Received, device info known"| shown["Settings shown, writable"]
    read -->|"Received, no device info"| needed
    read -->|NoReply| needed["isDeviceInfoNeeded: Sync prompt, settings disabled (mode stays)"]
    needed -->|"every 2 s while NoReply"| read
    needed -->|"Sync: requestDeviceInfoNow(), A5 now (ends a stopped workout); the device info changes"| read
    shown -->|"a write: its value shown, every control off until the echo, kept as is"| shown
    shown -->|"first top speed write while Running or RampingDown"| toast["Toast: takes effect at the next start"]
    shown -->|"handrail up (property poll)"| handrailUp["Mode disabled, hint to fold the handrail down"]
    shown -->|"no echo, or another value"| read
    shown -->|isStale| dimmed["Dimmed, every control off"]
    shown -->|"Running or RampingDown"| running["Child lock disabled"]
    shown -->|Cooldown| cooldown["Every control off"]
    running -->|"belt stopped"| shown
```

`Awake` also carries `canChangeSpeed` (`Phase.Running`, limits known, manual mode) and
`selectedSpeed` (the long press's target speed, else the last one sent while the belt follows
it).

## Phase

`Phase` is the status's belt state, told apart further where one status can't. Mode standby gives
`Standby` from any state but `Cooldown`, which holds whatever the mode, so the screen never
offers to power on or off during it. Mode calibration gives `Calibrating` and mode child lock
`ChildLocked`, likewise from any state. `Stopped`, `SafetyPinOut` (pin out) and `Unknown`
(logged as an error) follow their belt state from any state and are left out below. Only the
ramp-down and the cooldown depend on earlier statuses.

```mermaid
stateDiagram-v2
    [*] --> Ready: first status
    Standby --> Ready: power on
    Ready --> Standby: power off, idle
    Ready --> Countdown3: start
    Countdown3: Countdown(3)
    Countdown2: Countdown(2)
    Countdown1: Countdown(1)
    Countdown0: Countdown(0)
    Countdown3 --> Countdown2
    Countdown2 --> Countdown1
    Countdown1 --> Countdown0
    Countdown0 --> Running
    Running --> RampingDown: stop key (remote or toggle)
    RampingDown --> Ready: belt leaves RUNNING
    Running --> Countdown1: 2 h workout ends
    Countdown1 --> Cooldown: COUNTDOWN_1 held over 3 s
    Cooldown --> Ready: 30 min later, counters reset
```

## Staleness

`isStale` marks what was last seen. The screen dims it and no requests go out. The first status
after a link change starts the history afresh: the belt may have stopped and started again
unseen.

```mermaid
stateDiagram-v2
    [*] --> Stale
    Stale --> Current: status (history starts afresh)
    Current --> Current: status
    Current --> Stale: link change (down, up again, service stopped)
```
