# app

Android app for the WalkingPad, on [`lib`](../lib/README.md). Source only, debug-signed.

```sh
./gradlew :app:installDebug
```

Android 17 (API 37). Location on while pairing; the companion device picker needs it. Asks for
Nearby devices, notifications and, optionally, Health Connect. No internet permission.

- Treadmill screen: readouts in the panel's dot matrix font, belt controls, standby, child lock,
  calibration, errors. Readout layout configurable.
- Settings, read from the treadmill and written back.
- `MainService` keeps the link with the screen off. Its notification has Start/Stop and is promoted
  during a workout.
- History in SQLite: snapshots and segments, survives link drops and process death. Workouts walked
  without the app come in through the record sync. Nothing gets deleted.
- Statistics: the Workouts and Summary tabs, a screen per workout.
- Health Connect export, write-only. The history stays the source of truth.

## How it works

`Treadmill` owns the link; `MainService` keeps it in the foreground. Every status is folded into
`TreadmillState` by a pure function, `TreadmillState.next`. No FSM library. The sections below chart
the rest: where each value comes from and where it's kept, what each screen shows, and the state
machines of the belt's phase, staleness and workouts.

## Data flow

Where each value comes from, what turns it into what the screens show, where it's kept, when it's
read back and who reacts when it changes. The first chart follows the treadmill's values to the
screens. The second follows what gets stored and read back. The table after them goes value by
value.

In both charts, a cylinder is kept on disk and a box is held in memory only. A solid arrow is a flow
its reader collects, so the reader reacts to every change. A thick arrow writes to storage. A dotted
arrow is a read made at the moment its label names, with nothing collected.

Everything process-wide starts at process start, through `androidx.startup`, before any screen or
service: `Association` reads the association, `History` restores the open workout, `Panel`,
`StatisticsSettings` and `StoredReadoutLayout` open their files, `StatisticsRead` sets up the
statistics' shared read, which reads nothing until collected, and `HealthConnectWriter` writes
what's left to write. `Treadmill`, `History` and `StatisticsRead` are objects, so what they hold in
memory outlives the screens and `MainService`, until the process dies: `StatisticsRead` keeps its
last read of the stored segments. A view model's own values (the target speed, a write in flight,
the dump, the Workouts tab's last dials, the Summary's last hour boundaries read) last only as long
as the view model.

### Live values

The chart runs one way, from the sources at the top down to who reacts. Requests run the other way,
so they're left out of it. The treadmill screen, the settings screens and the notification's buttons
call `Treadmill`, which sends each request, and each reply comes back in as a status. The user picks
the treadmill on the association screen and disassociates it on the advanced settings. `MainService`
runs `Treadmill` with the MAC address it reads at its start.

```mermaid
flowchart TD
    device["The treadmill"]
    associationStore[("The companion device association, kept by Android")]
    treadmill["Treadmill: linkState, state, deviceInfo, limits, settings, speedSettingLimits"]
    history["History: segmentedOpenWorkout, isSyncPending"]
    association["Association.macAddress"]
    settingsScreens["SettingsViewModel, AdvancedSettingsViewModel: a write in flight, the dump"]
    subgraph readoutReaders ["Read state and the current bout"]
        treadmillScreen["TreadmillViewModel: targetSpeed"]
        readoutLayoutScreen["ReadoutLayoutViewModel"]
    end
    subgraph linkReaders ["Read linkState and state"]
        notifier["Notifier: the link and error notifications"]
        service["MainService"]
        gate["MainViewModel: the gate and the top strip"]
    end

    device -->|"a status about every 0.5 s, the properties every 1 s, replies"| treadmill
    associationStore -.->|"process start"| association
    association ==>|"associate, disassociate"| associationStore
    treadmill -->|"state, deviceInfo, settings, speedSettingLimits"| settingsScreens
    treadmill -->|state| readoutReaders
    treadmill -->|limits| treadmillScreen
    treadmill -->|"linkState, state"| linkReaders
    history -->|"the current bout"| readoutReaders
    history -->|isSyncPending| service
    association -->|"read at its start, stops it once cleared"| service
    association --> gate
```

### Stored values

The record sync, one of the history's writers, takes whether a workout is open from the history
revision, which the writers change after their commits; that read runs back up the chart, so it's
left out of it.

```mermaid
flowchart LR
    device["The treadmill"]
    clock["The phone's clock and time zone"]
    treadmill["Treadmill"]
    writer["History: the history writer, the record sync, rewriteOutdatedSegments"]
    openWorkout["History: storedOpenWorkout, then segmentedOpenWorkout"]
    revision["History.revision: the history revision, after each commit that changed a workout"]
    database[("history.db: workouts, snapshots, segments")]
    panel["Panel"]
    panelStore[("panel.json: the unit system")]
    statisticsSettings["StatisticsSettings"]
    statisticsSettingsStore[("statistics_settings.json: a measure per chart, the ceilings")]
    segmentedWorkouts["segmentedWorkoutsOf: StatisticsRead, shared, and the Workout view model's own"]
    statistics["The statistics' view models: Summary, Workouts, Workout, StatisticsSettings"]
    readoutLayoutStore[("readout_layout.json: the readout layout")]
    subgraph readoutReaders ["Read the current bout and the readout layout"]
        treadmillScreen["TreadmillViewModel"]
        readoutLayoutScreen["ReadoutLayoutViewModel"]
    end
    service["MainService"]
    exporter["HealthConnectWriter"]
    healthConnect[("Health Connect")]

    device -->|"statuses, property values"| treadmill
    clock -.->|"at each status: its time"| treadmill
    treadmill -->|"Treadmill.transitions: every fold"| writer
    device -->|"workout records, through Treadmill, while idle with no open workout"| writer
    clock -.->|"at each write: the zone offset"| writer
    database -.->|"process start: the open workout, its snapshots, outdated segments"| writer
    writer -.->|"process start: restores the open workout"| treadmill
    writer ==>|"each transition: a snapshot, the open workout's row with it; its end: its segments; each record"| database
    writer -->|"after each commit"| openWorkout
    openWorkout -->|"the current bout"| readoutReaders
    openWorkout -->|"the open workout's segments"| segmentedWorkouts
    treadmill -->|"each unit system a property poll reports"| panel
    panel ==> panelStore
    database -->|"the rows as they change, at most once a second; the stored segments when an ended row changed"| segmentedWorkouts
    segmentedWorkouts -->|"each workout with its segments, at most once a second"| statistics
    database -.->|"the Summary's hour boundaries not read yet, as the rows change"| statistics
    panelStore -->|Panel.unitSystems| statistics
    statisticsSettingsStore -->|StatisticsSettings.states| statistics
    statistics -->|"a measure or a ceiling set"| statisticsSettings
    statisticsSettings ==> statisticsSettingsStore
    readoutLayoutStore -->|StoredReadoutLayout.readoutLayouts| readoutReaders
    readoutLayoutScreen ==>|"each tap or drop: hide, show, make headline, move"| readoutLayoutStore
    clock -->|"today, at each midnight"| statistics
    database -->|"workouts changed since their last write, at most once a minute"| exporter
    service -.->|"before it stops"| exporter
    exporter ==> healthConnect
    exporter ==>|"marks each written"| database
    writer --> revision
```

### Value by value

| Value                                                                                                 | Comes from                                                                                                                                                                | Turned into                                                                                                                                      | Kept                                                                                                                                                                                                             | Read back                                                                                                                                                                                                                                                                                                                                          | Who reacts                                                                                                                                                                                                                     |
| ----------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| The status                                                                                            | A poll every 300 ms after each reply, so about every 0.5 s, and every request's reply                                                                                     | `Treadmill.state`, by `TreadmillState.next`: the `Phase` (with the error, the condition, `PhasedStatus.condition`), `isStale` and `WorkoutState` | In memory. A snapshot in `history.db` when the speed, belt state, mode or error changes, every 10 s during a workout (`shouldWriteSnapshot`), and at the first status after the open workout's recordId attaches | Never into the state. The segment fold, the statistics and the Health Connect export read the snapshots                                                                                                                                                                                                                                            | `MainViewModel`, `TreadmillViewModel`, `ReadoutLayoutViewModel`, the settings screens, `Notifier`, `MainService`, the record sync, and the history writer through `Treadmill.transitions`                                      |
| The polled properties: distance, calories, voltage, electric current, recordId, handrail, unit system | A read every 1 s                                                                                                                                                          | `TreadmillState.propertyValues`. The workout takes its calories and recordId from them                                                           | In memory. Voltage and electric current in each snapshot, calories and recordId in the workout's row, the unit system in `panel.json`                                                                            | Their stored copies, as in the rows below                                                                                                                                                                                                                                                                                                          | As for the status, and `Panel`                                                                                                                                                                                                 |
| The requested speed                                                                                   | Each speed the app sends (`TreadmillInput.SpeedRequested`)                                                                                                                | Folded into `Treadmill.state`                                                                                                                    | Memory only                                                                                                                                                                                                      | —                                                                                                                                                                                                                                                                                                                                                  | `TreadmillViewModel`                                                                                                                                                                                                           |
| The link state                                                                                        | `link()`, collected by `Treadmill.run`                                                                                                                                    | `LinkState.fromLink`                                                                                                                             | Memory only                                                                                                                                                                                                      | —                                                                                                                                                                                                                                                                                                                                                  | `MainViewModel` (the top strip), `Notifier`, `MainService`                                                                                                                                                                     |
| The workout                                                                                           | Folded from the statuses and property polls, as `WorkoutState`                                                                                                            | —                                                                                                                                                | The open workout's row in `history.db`: stored at its start and on a split, updated only with a snapshot and when it changed (so up to 10 s behind), and with its final totals at its end                        | Once, at process start: the open workout comes back `Unconfirmed` (`restoredWorkoutState`)                                                                                                                                                                                                                                                         | The history writer                                                                                                                                                                                                             |
| The stored open workout                                                                               | The history writer, after each commit, its workout the last transition's, ahead of the open workout's row between snapshots                                               | `SegmentedOpenWorkout`: its segments folded (`segmentsOf`) as the workout or its snapshots change, only while collected                          | Memory only                                                                                                                                                                                                      | Rebuilt from `history.db` at process start (`restoredStoredOpenWorkout`)                                                                                                                                                                                                                                                                           | `TreadmillViewModel` and `ReadoutLayoutViewModel` (the current bout), `StatisticsRead` (the open workout's segments, while the workout list shows its row open) and the Workout view model (while its workout is the open one) |
| The history revision (`History.revision`)                                                             | Each of the history's three writers (the history writer, the record sync, `rewriteOutdatedSegments`), after each commit that changed an ended workout or the open workout | —                                                                                                                                                | Memory only                                                                                                                                                                                                      | Not restored until the restore, then started from the open workout's row in `history.db` (`HistoryRevision.Restored.of`)                                                                                                                                                                                                                           | The record sync (whether a workout is open)                                                                                                                                                                                    |
| A workout's segments                                                                                  | Folded from its snapshots (`segmentsOf`)                                                                                                                                  | —                                                                                                                                                | `history.db`: when the workout ends, when a synced record extends it after its end, and at process start when their segment version is outdated                                                                  | By the statistics (`readStoredSegments`), again only when an ended workout's stored segments key (`StoredSegmentsKey`) changed: every workout's by `StatisticsRead`, which keeps its last segment read while nobody collects it, and the workout screen's own alone. The open workout's aren't stored: they're folded from its snapshots in memory | The statistics' view models: the Summary, Workouts and StatisticsSettings ones through `StatisticsRead`, the Workout one through its own read                                                                                  |
| A workout record                                                                                      | The record sync, each time the status is live and idle with no open workout                                                                                               | `startOf`: its start without the treadmill's clock drift                                                                                         | A record workout's row, or the longer totals of the workout it matches. Stored before it's acknowledged                                                                                                          | As any workout                                                                                                                                                                                                                                                                                                                                     | —                                                                                                                                                                                                                              |
| The device info                                                                                       | Once per connection, at the first status it can't end a workout at, or at once on the user's request                                                                      | —                                                                                                                                                | Memory only, kept across link drops                                                                                                                                                                              | —                                                                                                                                                                                                                                                                                                                                                  | `SettingsViewModel`, which reads the settings again                                                                                                                                                                            |
| The limits                                                                                            | Right after the device info, and at every belt start                                                                                                                      | —                                                                                                                                                | Memory only, kept across link drops                                                                                                                                                                              | —                                                                                                                                                                                                                                                                                                                                                  | `TreadmillViewModel`                                                                                                                                                                                                           |
| The settings and the speed setting limits                                                             | Read by the settings screen when it opens, at every link and once the device info comes; then each write's echo                                                           | —                                                                                                                                                | Memory only, in `Treadmill.settings` and `Treadmill.speedSettingLimits`                                                                                                                                          | —                                                                                                                                                                                                                                                                                                                                                  | `SettingsViewModel`, `AdvancedSettingsViewModel`                                                                                                                                                                               |
| The dump                                                                                              | A read every 1 s while the advanced settings show                                                                                                                         | —                                                                                                                                                | Memory only, in its view model                                                                                                                                                                                   | —                                                                                                                                                                                                                                                                                                                                                  | `AdvancedSettingsViewModel`                                                                                                                                                                                                    |
| The target speed                                                                                      | A long press on the speed buttons                                                                                                                                         | —                                                                                                                                                | Memory only, in `TreadmillViewModel`, dropped once `hasLostSpeedControl`                                                                                                                                         | —                                                                                                                                                                                                                                                                                                                                                  | `TreadmillViewModel`                                                                                                                                                                                                           |
| A write in flight                                                                                     | A write on the settings screens                                                                                                                                           | `OptimisticUpdate` shows the written value                                                                                                       | Memory only, until the write returns                                                                                                                                                                             | —                                                                                                                                                                                                                                                                                                                                                  | `SettingsViewModel`, `AdvancedSettingsViewModel`                                                                                                                                                                               |
| The panel's unit system                                                                               | Each property poll that reports one, when it changes                                                                                                                      | `UnitSystem.fromTreadmillUnitSystem`                                                                                                             | `panel.json`                                                                                                                                                                                                     | As a flow, `Panel.unitSystems`: the stored one, then each change. Metric before the first poll ever                                                                                                                                                                                                                                                | The statistics' view models. The treadmill screen takes it live from `Treadmill.state` instead                                                                                                                                 |
| The statistics settings                                                                               | The statistics settings screen                                                                                                                                            | —                                                                                                                                                | `statistics_settings.json`                                                                                                                                                                                       | As a flow, `StatisticsSettings.states`: the stored ones, then each change. The defaults until one is set                                                                                                                                                                                                                                           | The statistics' view models                                                                                                                                                                                                    |
| The stored readout layout                                                                             | Each tap or drop on the readout layout screen (`StoredReadoutLayout.update`)                                                                                              | —                                                                                                                                                | `readout_layout.json`                                                                                                                                                                                            | As a flow, `StoredReadoutLayout.readoutLayouts`: the stored one, then each change. `ReadoutLayout.DEFAULT` until one is stored, and in place of one it can't read                                                                                                                                                                                  | `TreadmillViewModel`, whose readouts stay empty until it's read, and `ReadoutLayoutViewModel`                                                                                                                                  |
| The MAC address                                                                                       | The association screen's picker                                                                                                                                           | —                                                                                                                                                | Android's companion device association                                                                                                                                                                           | Once per process, at its start. One dropped outside the app shows only after a restart                                                                                                                                                                                                                                                             | `MainViewModel` (the gate), `MainService` (stops once it's cleared)                                                                                                                                                            |
| Whether Health Connect is granted                                                                     | A check at process start, then the gate's request each time the app comes to the foreground                                                                               | —                                                                                                                                                | Memory only. Health Connect keeps the grant itself                                                                                                                                                               | —                                                                                                                                                                                                                                                                                                                                                  | `HealthConnectWriter`, which writes only while all are granted                                                                                                                                                                 |
| Whether a sync is pending (`isSyncPending`)                                                           | True once the history revision shows a workout open, and during a record sync, until the sync after it has run, failed or been canceled                                   | —                                                                                                                                                | Memory only                                                                                                                                                                                                      | —                                                                                                                                                                                                                                                                                                                                                  | `MainService`                                                                                                                                                                                                                  |
| Today's date                                                                                          | The phone's clock, at each midnight (`localDates`)                                                                                                                        | —                                                                                                                                                | Memory only                                                                                                                                                                                                      | —                                                                                                                                                                                                                                                                                                                                                  | The statistics' view models                                                                                                                                                                                                    |
| The Health Connect export                                                                             | Every workout changed since its last write (`workoutsToWrite`), with its snapshots                                                                                        | `healthConnectRecords`                                                                                                                           | Health Connect. `history.db` marks each workout written, at the version read                                                                                                                                     | From `history.db`: at process start, at each change at most once a minute, and before `MainService` stops                                                                                                                                                                                                                                          | —                                                                                                                                                                                                                              |

## UI states

What each screen shows is derived, never stored. `MainUiState` gates the app; past it, a Navigation
3 back stack of `Destination`s holds the treadmill screen and, on top, the readout layout, settings
or statistics screen, and the statistics settings over the statistics. The treadmill screen's
`TreadmillUiState` combines `Treadmill`'s flows with the long press's target speed, the history's
current bout and the stored readout layout (`treadmillUiState`), and every branch below is picked
from that.

```mermaid
flowchart TD
    main{"MainUiState from Association.macAddress"} -->|NotAssociated| init["AssociationScreen: associate the treadmill"]
    main -->|"Associated (starts MainService)"| treadmillScreen["TreadmillScreen"]
    main -->|"Associated(linkState, canOpenReadoutLayout, canOpenSettings)"| topStrip["Destinations' top strip, behind the back stack: LinkIndicator, the readout layout, statistics and settings, or close"]
    treadmillScreen -->|"settings button (not on Error); back"| settings["SettingsScreen"]
    treadmillScreen -->|"readout layout button (Normal only); back or close"| readoutLayout["ReadoutLayoutScreen: the stored readout layout over ReadoutValues, or the stand-in readout values; each tap stored"]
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
        currentBout["History.segmentedOpenWorkout: its currentBout, null with no open workout"]
        readoutLayoutInput["StoredReadoutLayout.readoutLayouts, null until read"]
    end
    inputs --> treadmill{"TreadmillUiState"}
    treadmill -->|"no phased status yet"| unknown["Unknown: nothing shown"]
    treadmill -->|isStale| lastSeen["LastSeen: dimmed, controls off"]
    treadmill -->|live| live["Live: controls work"]
    lastSeen --> condition{"PhasedStatus.condition: TreadmillCondition, a TreadmillView each"}
    live --> condition
    condition -->|"Error: errorCode ≠ NONE, over all below"| error["Error: ErrorCodeNotice, nothing else"]
    condition -->|"Standby: Phase.Standby"| standby["Standby: SoleLongPressButton, hold to power on"]
    condition -->|"ChildLocked: Phase.ChildLocked"| childLocked["ChildLocked: SoleLongPressButton, hold to turn the child lock off"]
    condition -->|"Calibrating: Phase.Calibrating"| calibrating["Calibrating: SoleTapButton, tap to stop"]
    condition -->|"Normal: any other phase"| normal["Normal: Readouts of ReadoutValues, BeltControls"]
    normal --> startStopButtonState{"StartStopButtonState, from Phase and Status"}
    startStopButtonState -->|"Countdown(n)"| countdown["Countdown(n): CountdownNumber plays by itself"]
    startStopButtonState -->|RampingDown| rampingDown["RampingDown"]
    startStopButtonState -->|Cooldown| cooldown["Cooldown: no press, labeled"]
    startStopButtonState -->|SafetyPinOut| safetyPinOut["SafetyPinOut: no press, labeled"]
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
Its `readoutValues` come from `ReadoutValues.fromTreadmillState`, which the readout layout screen
reads too, falling back to the stand-in readout values in any other condition. The gate's top strip
reads the condition alone: the readout layout button only in `Normal`, the settings button in any
condition but `Error`.

## Phase

`Phase` is the status's belt state, told apart further where one status can't. Mode standby gives
`Standby` from any state but `Cooldown`, which holds whatever the mode, so the screen never offers
to power on or off during it. Mode calibration gives `Calibrating` and mode child lock
`ChildLocked`, likewise from any state. `Stopped`, `SafetyPinOut` (pin out) and `Unknown` (logged as
an error) follow their belt state from any state and are left out below. Only the ramp-down and the
cooldown depend on earlier statuses. The countdown always reaches 1 from 2, so `COUNTDOWN_1` reached
any other way, the first status after a link change included, is the cooldown; one lasting over 3 s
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
    Countdown1 --> Cooldown: COUNTDOWN_1 lasting over 3 s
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

- **None.** Each status with counters at 0 and each poll leave it there. A poll's recordId is kept
  as the idle one, only while idle. Counters above 0 start a workout, at now minus its duration.
- **Confirmed.** Each status sets the counters as sent, but a first run frame's steps come from the
  countdown. A duration drop with counters above 0 ends the workout and starts a new one.
- **Unconfirmed**, after a link change or a restart. The workout is held as last seen, and the
  counters since are kept apart. A status, a poll before a status, or an earlier recordId leaves it
  there. With no recordId to go by (the held workout has none, or 5 property polls come without
  one), the counters decide. It merges back on the same recordId, or with none to go by and no
  counter below the held one's. It splits, ending as held with a new one started, on a later
  recordId, or with none to go by and a counter below the held one's.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> None
    None --> Confirmed: counters above 0
    Confirmed --> None: duration drops, counters 0
    Confirmed --> Unconfirmed: link change, restart
    Unconfirmed --> Confirmed: merge
    Unconfirmed --> Confirmed: split
    Unconfirmed --> None: duration drops, counters 0
```
