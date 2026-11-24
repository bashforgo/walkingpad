# app

The Android app. `Treadmill` owns all talk with the treadmill; `MainService` keeps it running in the
foreground. Everything the treadmill sends is folded into `TreadmillState`, a pure function of the
statuses (`TreadmillState.next`), with no FSM library.

## UI states

What each screen shows is derived, never stored. `MainUiState` gates the app; past it, a Navigation
3 back stack of `Destination`s holds the treadmill screen and, on top, the settings or statistics
screen, and the statistics settings over the statistics. The treadmill screen's `TreadmillUiState`
combines `Treadmill`'s flows with the long press's target speed (`treadmillUiState`), and every
branch below is picked from that.

```mermaid
flowchart TD
    main{"MainUiState from Association.macAddress"} -->|NotAssociated| init["AssociationScreen: associate the treadmill"]
    main -->|"Associated (starts MainService)"| treadmillScreen["TreadmillScreen"]
    main -->|"Associated(linkState, canOpenSettings)"| topStrip["Destinations' top strip, behind the back stack: LinkIndicator, statistics and settings, or close"]
    treadmillScreen -->|"settings button (not on Error); back"| settings["SettingsScreen"]
    treadmillScreen -->|"statistics button; back or close"| statistics["StatisticsScreen: covers the top strip; Workouts tab from WorkoutsViewModel"]
    statistics -->|"settings button; back or close"| statisticsSettings["StatisticsSettingsScreen: covers the top strip; a measure per chart, from StatisticsSettings"]
    settings -->|"Advanced settings button; back"| advanced["AdvancedSettingsScreen: dump polled while shown"]
    advanced -->|"Disassociate the treadmill: Association.disassociate"| init
    advanced -->|"Calibrate (Ready or Standby): startCalibration()"| treadmillScreen
    treadmillScreen --- inputs
    subgraph inputs ["treadmillUiState(...)"]
        state["Treadmill.state: TreadmillState"]
        limits["Treadmill.limits"]
        targetSpeed["TreadmillViewModel targetSpeed (long press)"]
    end
    inputs --> treadmill{"TreadmillUiState"}
    treadmill -->|"no phased status yet"| unknown["Unknown: nothing shown"]
    treadmill -->|isStale| lastSeen["LastSeen: dimmed, controls off"]
    treadmill -->|live| live["Live: controls work"]
    lastSeen --> treadmillView{"TreadmillView"}
    live --> treadmillView
    treadmillView -->|"errorCode ≠ NONE, over all below"| error["Error: ErrorCodeNotice, nothing else"]
    treadmillView -->|"Phase.Standby"| standby["Standby: SoleLongPressButton, hold to power on"]
    treadmillView -->|"Phase.ChildLocked"| childLocked["ChildLocked: SoleLongPressButton, hold to turn the child lock off"]
    treadmillView -->|"Phase.Calibrating"| calibrating["Calibrating: SoleTapButton, tap to stop"]
    treadmillView -->|"any other phase"| normal["Normal: Readouts, SpeedButtons, StartStopButton"]
    normal --> startStopButtonState{"StartStopButtonState, from Phase and Status"}
    startStopButtonState -->|"Countdown(n)"| countdown["Countdown(n)"]
    startStopButtonState -->|RampingDown| rampingDown["RampingDown"]
    startStopButtonState -->|Cooldown| cooldown["Cooldown: no press"]
    startStopButtonState -->|SafetyPinOut| safetyPinOut["SafetyPinOut: no press"]
    startStopButtonState -->|Running| stop["Stop"]
    startStopButtonState -->|"ready in manual"| start["Start"]
    startStopButtonState -->|otherwise| unavailable["Unavailable"]
```

The settings screen's `SettingsUiState` comes from `Treadmill.state` (mode, `Phase`, handrail,
`isStale`), the settings and their limits as last read, and whether the treadmill wants a device
info request first.

```mermaid
flowchart TD
    open["SettingsScreen opens, a link comes up, or the device info changes"] --> read["Treadmill.readSettings()"]
    read -->|"Received, device info known"| shown["Settings shown, writable"]
    read -->|"Received, no device info"| needed
    read -->|NoReply| needed["isDeviceInfoNeeded: device info prompt, settings disabled (mode stays)"]
    needed -->|"every 2 s while NoReply"| read
    needed -->|"prompt button: requestDeviceInfoImmediately(), A5 sent immediately (ends a stopped workout); the device info changes"| read
    shown -->|"speeds closed to their values; opened, a slider each"| shown
    shown -->|"a write: its value shown, every control off until the echo, kept as is"| shown
    shown -->|"first max speed setting write while Running or RampingDown"| toast["Toast: takes effect at the next start"]
    shown -->|"handrail up (property poll)"| handrailUp["Mode disabled, hint to put the handrail down"]
    shown -->|"no echo, or another value"| read
    shown -->|isStale| dimmed["Dimmed, every control off"]
    shown -->|"Running or RampingDown"| running["Child lock disabled"]
    shown -->|Cooldown| cooldown["Every control off"]
    running -->|"belt stopped"| shown
```

`Normal` also carries `canChangeSpeed` (`Phase.Running`, limits known, manual mode) and
`selectedSpeed` (the long press's target speed, else the last one sent while the belt follows it).

## Phase

`Phase` is the status's belt state, told apart further where one status can't. Mode standby gives
`Standby` from any state but `Cooldown`, which holds whatever the mode, so the screen never offers
to power on or off during it. Mode calibration gives `Calibrating` and mode child lock
`ChildLocked`, likewise from any state. `Stopped`, `SafetyPinOut` (pin out) and `Unknown` (logged as
an error) follow their belt state from any state and are left out below. Only the ramp-down and the
cooldown depend on earlier statuses. The countdown always reaches 1 from 2, so `COUNTDOWN_1` reached
any other way, the first status after a link change included, is the cooldown; one held over 3 s
too.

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
    RampingDown --> RampingDown: STOPPED or PAUSED, belt still moving
    RampingDown --> Ready: belt stops moving
    Running --> Cooldown: 2 h workout ends (COUNTDOWN_1 not after COUNTDOWN_2)
    Countdown1 --> Cooldown: COUNTDOWN_1 held over 3 s
    Cooldown --> Ready: 30 min later, counters reset
```

## Staleness

`isStale` marks what was last seen. The screen dims it and no requests go out. The first status
after a link change starts the state afresh: the belt may have stopped and started again unseen.

```mermaid
stateDiagram-v2
    [*] --> Stale
    Stale --> Live: status (state starts afresh)
    Live --> Live: status
    Live --> Stale: link change (down, up again, service stopped)
```

## Workouts

`WorkoutState` is a field of `TreadmillState`, stepped by each of its steps. A workout is on while
the counters are above 0. It ends when the duration counter drops (to 0 or not) or on a split; its
totals and end time are the last ones seen before. A recordId attaches only when later than both the
attached one and the idle one.

```mermaid
stateDiagram-v2
    [*] --> None
    None --> None: status with counters 0; poll (its recordId kept as the idle one only while idle)
    None --> Confirmed: counters above 0 (started at now minus its duration)
    Confirmed --> Confirmed: status (counters as sent; a first run frame's steps from the countdown), property poll
    Confirmed --> None: duration drops, counters 0
    Confirmed --> Confirmed: duration drops, counters above 0 (ended, a new one started)
    Confirmed --> Unconfirmed: link change, restart
    Unconfirmed --> Unconfirmed: status (the counters since held apart), poll before a status, earlier recordId
    Unconfirmed --> Confirmed: same recordId (merge)
    Unconfirmed --> Confirmed: no recordId on the held workout, or 5 property polls without one, and no counter below the held one's (merge)
    Unconfirmed --> Confirmed: later recordId; or no recordId on the held workout, or 5 polls without one, and a counter below the held one's (split: ended as held, a new one started)
    Unconfirmed --> None: duration drops, counters 0
```
