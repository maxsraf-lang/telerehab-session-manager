# Software Architecture

**Telerehab Session Manager**, Medical Software Engineering, a.y. 2026/27.
A JavaFX desktop application for clinicians to design rehabilitation protocols and run them
with simulated physiological telemetry (package `edu.unisa.medsim`).

This document describes the architecture **as implemented** at the end of Sprint 3 (last
update: Sprint 3, task P-17; aligned with `develop` at `9e3ea59` on 16 December). Story IDs refer
to the atomic product backlog (`docs/Telerehab_Product_Backlog.xlsx`), decision IDs (D-xx) to its
"Decisions" sheet; task IDs are written "task D-24" when they could be read as a decision.

## 1. Technology

| Choice | Motivation |
| --- | --- |
| Java 17, Maven | Required by the provided simulator, reproducible build on every machine |
| JavaFX 21 + FXML | Desktop UI with a clean view/controller separation |
| JUnit 5 | Automated unit tests (`mvn test`) |
| GitHub, Trello | Source control and Sprint Task Board |
| GitHub Actions, pre-push hook | CI runs `mvn clean test` on every push to `develop` and `main` (P-05), under `xvfb`, so the test that loads every FXML view (`AllViewsLoadTest`, B-32) runs in the CI too; a Git hook runs `mvn test` before each local push (P-06) |
| Gson | JSON files of the saved protocols (D-44); the only library added in Sprint 3, used only in package `persistence` |

## 2. Architecture

Layered architecture with MVC in the presentation layer.
Each layer uses only the layers below it (relaxed layering).

```mermaid
flowchart TB
    subgraph L1["1. Presentation"]
        ui
    end
    subgraph L2["2. Application"]
        service
        filter
        command
        session
    end
    subgraph L3["3. Domain"]
        model
    end
    subgraph L4["4. Infrastructure"]
        telemetry
        medsim["edu.unisa.medsim"]
        persistence
    end
    L1 --> L2
    L2 --> L3
    L3 --> L4
```

| Layer | Package | Responsibility |
| --- | --- | --- |
| 1. Presentation | `ui` | JavaFX views (FXML) and controllers, no business logic; `Navigator` and `Screen` (screen changes); texts without JavaFX, tested by unit tests (`DurationText`, `SafetyAlertText`, `TelemetryText`, `VitalSignsText`, `TagLabels`) |
| 2. Application | `service` | `ExerciseCatalog`, `ProtocolService`, `SessionActivity`, `SessionHistory`, `DashboardService` |
| | `filter` | Catalog filters: `ExerciseFilter` (Strategy), `CompositeFilter` (Composite); own package since B-31 |
| | `command` | Undo/redo commands (Command), one `CommandHistory` per protocol, `EditPermission` |
| | `session` | `SessionService` (creates every session and every protocol run), `ExerciseSession` and its states (State), `SafetyMonitor`, `ProtocolRun`, execution modes (Strategy), `VitalStatus` |
| 3. Domain | `model` | `Exercise`, `AnatomicalDistrict`, `ClinicalTag`, `TherapyProtocol`, `ProtocolItem`, `ExerciseItem`, `TherapyModule`, `ParameterOverrides`, `SessionRecord` |
| 4. Infrastructure | `telemetry` | `TelemetryProvider`, medsim adapter `MedsimTelemetryProvider` (Adapter) |
| | `edu.unisa.medsim` | Provided simulator (refactored with Strategy in US-12) |
| | `persistence` | `ProtocolFileStore`: save and load a protocol as a JSON file (US-47, US-48); `ModuleLibraryStore`: export and import a Clinical Module Library (US-49, US-50) |
| Entry point | `app` | `MainApp`, `Launcher`; creates the shared services (composition root) |

Base package of the application: `it.unisa.telerehab`.

**Composition root.** `MainApp` creates **one** `ExerciseCatalog`, **one** `ProtocolService`,
**one** `SessionService` (with the `SessionActivity` and the `SessionHistory` registered on it),
**one** `DashboardService` and **one** `Navigator`, and passes them to the JavaFX controllers through the `FXMLLoader` controller factory, so that every
view works on the same data (task D-02). Controllers never create services themselves.
`ControllerFactory` (package `app`) keeps, for each controller class, the creator registered in
`MainApp` (for example `() -> new CatalogController(catalog, viewLoader)`), so it is visible in one
place which services each view receives; a new controller needs one more `register` line in
`MainApp` (task D-21, which replaced the first version based on Java reflection). Every
view, dialogs included, is loaded through `ui.ViewLoader`, which applies the same factory; a
controller that opens a dialog asks for a `ViewLoader` in its constructor. The main window
(`main-view.fxml`, D-01) is a `TabPane` that includes one FXML file per tab (`home-view.fxml`,
`catalog-view.fxml`, `protocols-view.fxml`); the Home is the first tab (D-38). The
`SessionActivity` is also the `EditPermission` of every undo history, so `ProtocolService`
receives it in its constructor (task C-38, D-43).

**Upward notifications** (telemetry samples, state changes) use the Observer pattern
(`SessionListener`), never a direct call from the session to the UI.

**Shared type.** Only `telemetry` uses `PatientTelemetrySimulator`. `ClinicalProfile` is a shared
type from `edu.unisa.medsim`: it is the target profile of a `TherapyProtocol` and the UI lists
the available profiles through `ClinicalProfileRegistry`.

**No dependency cycle between services.** Deleting an exercise used in a protocol is blocked
(D-02, US-05), so the catalog must know whether an exercise is used. `ExerciseCatalog` depends on a
small interface `ExerciseUsageChecker` (`findProtocolsUsing(exerciseId)`), implemented by
`ProtocolService`. `ProtocolService` does not use the catalog either: a protocol stores only
exercise ids (D-05). So neither service depends on the other class directly (Dependency
Inversion).
`MainApp` passes the `ProtocolService` to the `ExerciseCatalog` constructor. A blocked deletion
throws `ExerciseInUseException`, whose message lists the protocols, so the UI can show it as it is
(US-05). The no-argument constructor builds a catalog not linked to any protocol (unit tests).

**Protocol-specific parameters (D-05, US-27).** The clinician can change some parameters of an
exercise only inside one protocol ("editing exercise parameters", Epic 2); the catalog exercise and
the other protocols are not affected.

- `ExerciseItem` keeps the `exerciseId` and an immutable value object `ParameterOverrides`
  (`durationSeconds`, `targetRepetitions`, `intensity`, each optional; `ParameterOverrides.none()`
  means "use the catalog"). Its constructor validates the values with the constants and messages
  of `Exercise` (`MIN_INTENSITY`, `MAX_INTENSITY`, `INTENSITY_RANGE_MESSAGE`, ...), so no number or
  message is duplicated.
- Name, district and max safe HR can **never** be overridden: they say which exercise it is, and the
  max safe HR is the threshold of the safety pause (US-24), so it always comes from the catalog.
- `ExerciseItem` stays immutable: `withOverrides(overrides)` returns a new item for the same
  exercise, and `TherapyProtocol.setOverrides(position, overrides)` replaces the item at that
  position.
- **Effective values.** `ExerciseItem.resolve(Exercise catalogExercise)` returns the exercise to
  display and execute: `catalogExercise.toBuilder()` plus the overrides, then `build()` (Builder),
  so the result is checked by the same validation as a new exercise. An override of a kind that the
  catalog exercise does not use (a duration on a repetition-based exercise, or the opposite) is
  ignored. The resolved exercise is a read-only view with the catalog id: it is never added to the
  catalog.
- The protocol detail view, the session (US-14, US-20) and the Adaptive mode (US-34) always work on
  resolved exercises, never on the raw catalog values.
- **Editing** goes through `EditItemParametersCommand` (Command, US-28): the receiver is
  `TherapyProtocol`; the command keeps the previous `ParameterOverrides`, an immutable snapshot that
  plays the role of a Memento, and `undo()` puts it back.
- **Rejected alternative: Decorator around `Exercise`.** It would need a new `Exercise` interface
  and a wrapper class only to replace three values; `resolve()` with the existing Builder gives the
  same result with less code (KISS, YAGNI).

**Session of a single exercise (Sprint 2, US-14..US-19, US-24..US-26).** One `ExerciseSession`
runs one exercise. A whole protocol (Sprint 3) is a `ProtocolRun` that runs one `ExerciseSession`
per exercise, so everything below holds for every exercise of a protocol too.

- `ExerciseSession` (package `session`) is started with the resolved exercise and the clinical
  profile (D-06). Only `SessionService` and `ProtocolRun` create sessions: the constructor is
  package-private since task D-31. It receives a `TelemetryProvider`, never a `PatientTelemetrySimulator`, so its
  tests use `FakeTelemetryProvider` and the UI never knows the simulator (Dependency Inversion).
  `MainApp` gives the `SessionService` a factory `Function<ClinicalProfile, TelemetryProvider>` that
  builds a `MedsimTelemetryProvider` with a fixed seed (`TELEMETRY_SEED = 42`); the service passes it
  to every new `ExerciseSession`, so each session gets a fresh provider for the chosen profile.
- Every `TICK_SECONDS` a JavaFX `Timeline` in the Session Monitor calls `tick()`. In Running the
  session asks the provider for a sample (`resting = false`), moves the clock and notifies the
  listeners; at the end of the exercise it goes to Completed. The duration is `durationSeconds` or
  `targetRepetitions × SECONDS_PER_REPETITION` (D-06), computed in one method shared with the
  total duration shown in the Protocols tab (C-24), so the rule is written once (DRY;
  `Exercise.getSimulatedDurationSeconds()`, agreed in D-11). The session itself has no timer, so the tests
  call `tick()` directly and run without waiting.
- **State pattern.** `ExerciseSession` keeps a `SessionState` object and delegates every action to
  it (no `switch` on the state). Each state accepts only the actions allowed in that state; the
  others throw `IllegalStateException`. Next to each allowed action the state also answers
  `canPause()`, `canResume()`, `canStop()` (default `false`, overridden in the same class as the
  action), so the rule "which action is allowed where" is written only in the state classes.
- **Start and monitor (D-13, D-14).** The "Start session" button of the Catalog tab opens the Start
  dialog (`StartSessionController`) for the selected exercise; the clinician picks the clinical
  profile from the `ClinicalProfileRegistry` (D-06). If a session is already in progress
  (`SessionService.isSessionInProgress()`) the dialog shows a message and starts nothing; otherwise
  it starts the session through the `SessionService` and opens the Session Monitor in its own
  window, owned by the main window so it always stays in front of it. The Session Monitor
  (`SessionMonitorController`) is a `SessionListener` (Observer): it shows the vital signs, the
  state and the time, and its `Timeline` stops when the state is finished
  (`SessionStateType.isFinished()`: Completed or Stopped).
- **Time (D-15, D-07).** The clock (`elapsedSeconds`) is kept by `ExerciseSession`, not by the
  states, so it survives a change of state: after Pause and Resume it continues from the paused
  value (D-18). `advanceClock()` notifies `onTimeChanged(elapsed, remaining)`; the monitor shows
  both as "mm:ss" with `DurationText.minutesSeconds`, the same class that formats the protocol total
  time (C-24).
- **Buttons (D-17..D-19).** The monitor has Pause, Resume and Stop; at every `onStateChanged` it
  enables each button with `canPause()`, `canResume()`, `canStop()` of the session, so the
  controller has no `if` on the state. Stop asks for confirmation (Cancel: the session continues,
  D-09); closing the window while the session is in progress asks the same confirmation, because
  without the window nothing would tick the session. The session keeps running while the dialog is
  open, so after OK the monitor stops it only if `canStop()` is still true.

```mermaid
stateDiagram-v2
    [*] --> Idle
    Idle --> Running : start
    Running --> Paused : pause
    Paused --> Running : resume
    Running --> SafetyPaused : safety cause (SafetyMonitor)
    SafetyPaused --> Running : confirmResume (clinician confirms)
    Running --> Completed : end of exercise
    Running --> Stopped : stop (confirmed)
    Paused --> Stopped : stop (confirmed)
    SafetyPaused --> Stopped : stop (confirmed)
    Completed --> [*]
    Stopped --> [*]
```

| State | `tick()` | Clock | Telemetry |
| --- | --- | --- | --- |
| Idle, Completed, Stopped | ignored | still | none |
| Running | sample + clock | moves | `resting = false` |
| Paused (US-16) | ignored | frozen | frozen |
| Safety-Paused (US-24, D-12) | sample only | frozen | continues with `resting = true` |

- **Safety pause.** `SafetyMonitor` is a `SessionListener` registered on the session. On every
  sample it checks HR > max safe HR of the current exercise and pain > `PAIN_CRITICAL_LIMIT` (7),
  both strictly greater (D-12), and collects every cause in one list of `SafetyCause`. If the list
  is not empty it calls `safetyPause(causes)` through the small interface `SafetyPauseHandler`,
  so the monitor does not depend on the session class. Since task D-31 `SessionService` attaches
  a new `SafetyMonitor` to **every** session, also to every exercise of a protocol, and passes it
  `session::safetyPause` (package-private): no session can run without it, and `MainApp` no longer
  registers it. Only `RunningState` accepts `safetyPause`: in Safety-Paused the samples go
  on with `resting = true` and a new cause does not open a second alert.
- **Alert.** On `onStateChanged(SAFETY_PAUSED)` the Session Monitor reads `getSafetyCauses()` from
  the session (pull) and shows one dialog listing every cause with its value and limit (US-24,
  US-25). Resume in Safety-Paused asks for confirmation and calls `confirmResume()` (US-26).
  The alert is opened with `show()`, not `showAndWait()`: it starts inside a tick of the JavaFX
  `Timeline`, where JavaFX does not allow a blocking dialog. It is modal, so the clinician reads it
  before using Resume or Stop.
- **Layering.** `SafetyMonitor` is in `session`, not in `telemetry`: it listens to the session,
  and `telemetry` (layer 4) must not depend on `session` (layer 2).
- **Session history.** `SessionHistory` (package `service`) is a `SessionListener` registered once
  on the `SessionService` (`addListener`), which attaches it to every new session: on
  `onStateChanged(COMPLETED)` or `onStateChanged(STOPPED)` it adds a `SessionRecord(name, endedAt,
  outcome)` to an in-memory list (D-17, task C-18). It receives the name of the current session as a
  `Supplier<String>` and the time from a `Clock`, so it does not depend on `SessionService` and its
  tests use a fixed clock. The session does not know the history (Observer). Stopped sessions are
  excluded from the dashboard (D-09).

**Undo and redo (Sprint 2, US-28..US-31).** Every protocol change made by the UI is a
`ProtocolCommand` run through the `CommandHistory` of that protocol (Command). The history pushes a
command only after a successful `execute()`, so a rejected change is never recorded; a new command
clears the redo stack (US-29). `canUndo()` and `canRedo()` are queries without side effects (CQS)
used to enable the buttons. Concrete commands: `AddExerciseCommand`, `RemoveItemCommand` (keeps the
item and its position), `MoveUpCommand`, `MoveDownCommand`, and `EditItemParametersCommand` (stretch
goal, D-36). `undo()` removes a command from its stack only after the command has been undone, so a
failure loses nothing. Each command can describe itself (`describe(ExerciseNames)`, C-22); `CommandHistory.describeLastChange`
gives the text of the "Last change" line of the Protocols tab. `ExerciseNames` is a small functional
interface (id → name), so the commands do not depend on the catalog.

- **Where the histories are kept (C-13, proposed by Filippo).** `ProtocolService` keeps one
  `CommandHistory` per protocol in a map keyed by the protocol id (`historyOf(protocolId)`); the
  history is created at the first change and removed when the protocol is deleted. The history is
  application logic, not view state: the controller stays without business logic (MVC), the
  history survives a reload of the view, and the constructor of `ProtocolsController` does not
  change (D-21).
- **No change during a session (C-17, D-13; C-38, D-43).** `SessionActivity` (package `service`)
  is a `SessionListener` registered once on the `SessionService`: it remembers whether a session is
  in progress (Running, Paused or Safety-Paused) and notifies its change listeners (`Runnable`).
  It also implements `EditPermission` (package `command`), given to every `CommandHistory`: while
  a session is in progress the history refuses **every** command, and the Protocols tab disables
  all its editing buttons with `canEdit()`. So a protocol never changes while it is executed;
  changes during the session act on the run (see "Whole protocols"). The rule lives outside the
  controller (MVC) and is tested without JavaFX.

**Catalog filters (Sprint 2, US-40..US-44).** The filters act on the catalog view, not on the
catalog data (D-16); they are in package `filter` since task B-31. `ExerciseFilter` is a Strategy with one method that says whether an exercise is
shown; `DistrictFilter`, `ExcludeTagsFilter` (hidden if it has at least one selected tag) and
`MaxIntensityFilter` (hidden if intensity > cap) are the concrete strategies. `CompositeFilter`
(Composite) is itself an `ExerciseFilter` and keeps the active filters in AND; "Clear all" empties it
(US-43). "Generate protocol" passes the visible exercises, in catalog order, to
`ProtocolService.createFromExercises`, which reuses the validation of `create` (D-03, US-44).

**Whole protocols (Sprint 3, US-18, US-20..US-23, US-32..US-36, US-54, US-57, US-58).**

- **Start.** ▶ Start in the Protocols tab opens the Start dialog with the target profile of the
  protocol (locked), the execution mode and, for Circuit, the cycles (1..`MAX_CYCLES` = 10, D-15).
  Start is disabled for an empty protocol and while a session is in progress (D-10). The
  Protocols tab resolves each item with `getEffectiveExercises(catalog::findById)` (D-05): one
  **block** per item, one exercise for an `ExerciseItem`, all of them for a `TherapyModule`.
  `SessionService.startProtocol(protocol, blocks, mode)` creates the run with the static factory
  `ProtocolRun.inBlocks` and starts it.
- **`ProtocolRun`** runs the exercises one after another, one `ExerciseSession` each, with **one**
  telemetry provider for the whole run (the patient is not reset between exercises, D-10). It
  works on its own copy of the sequence, so the protocol never changes (D-43). The Session Monitor
  ticks it like a single session.
- **Observer through a relay.** The listeners of the run (Session Monitor, `SessionHistory`,
  `SessionActivity`) are attached to the inner `Relay` of `ProtocolRun`, which forwards the events
  of every session except the end of an exercise after which the run goes on. So the listeners see
  the run as one session: the history records a protocol once, with its name
  (`SessionService.getCurrentSessionName()`), and `SessionActivity` stays "in progress" between
  two exercises. `SessionListener` did not need a new method.
- **Execution modes (Strategy, D-40).** `ExecutionMode`: `getDisplayName()`, `getCycles()`,
  `getRestSecondsAfter(ExerciseResult)`, `prepareNext(Exercise, ExerciseResult)`; the record
  `ExerciseResult` holds the finished exercise with its peak HR and peak fatigue.
  `SequentialMode` and `CircuitMode` never rest and never change the next exercise; `AdaptiveMode`
  (D-14) inserts a rest of `ADAPTIVE_REST_SECONDS` (30 s) when the peak HR was at least 90% of the
  max safe HR, and shortens the next exercise by `NEXT_EXERCISE_REDUCTION` (25%, at least 1 s or
  1 repetition) when the peak fatigue was at least 90% of `FATIGUE_THRESHOLD` (8); both can apply.
  `ExecutionModeType` is the list of the Start dialog: each enum constant creates its mode
  (`create(cycles)`), so a new mode is one new class plus one constant, without a `switch`
  (Open/Closed).
- **Rest (US-33).** During the Adaptive rest no exercise runs: the run keeps sampling the
  telemetry with `resting = true`, so the patient recovers as in Safety-Paused (D-12), and Stop is
  allowed (`ProtocolRun.canStop()`, `stop()`).
- **Skip (US-18, D-08).** `canSkip()`: never on a single exercise, on the last exercise, during a
  rest or in Safety-Paused. Skip stops the current exercise and starts the next one at once,
  without a rest. **Skip module** (US-54) is a separate button with the same rules: the run knows
  the block of every exercise, so `skipModule()` jumps to the first exercise after the module
  (D-46). A block is known only to the run: from outside, positions change with every change
  below and Circuit repeats the sequence (Information Expert).
- **Changes during the session (US-22, US-23, US-57, US-58, D-11, D-43).** `canAddExercise()` /
  `addExercise(exercise)` appends a resolved exercise at the end of the sequence, as a block of its
  own; `getUpcomingExercises()` lists the exercises not started yet, never the current one;
  `canRemoveUpcoming(i)` / `removeUpcoming(i)` and `canMoveUpcomingUp/Down(i)` /
  `moveUpcomingUp/Down(i)` use the position in that list. In Circuit mode the changed sequence is
  also the one of the next cycles. Each `can...` is a query without side effects (CQS) used to
  enable a button, and every action checks it again.
- **Session Monitor.** It shows the next exercise ("-" on the last one), "Cycle k / N" in Circuit
  mode, the rest countdown, the reduction of the next exercise, a progress bar and, for HR, pain
  and fatigue, the value next to its limit with a `VitalStatus` (`NORMAL`, `NEAR_LIMIT`,
  `OVER_LIMIT`; near = `CLOSE_TO_THRESHOLD` 90%, D-39), shown with colour **and** text
  (`VitalSignsText`). The upcoming exercises and the changes above are in
  `session-plan-view.fxml` with `SessionPlanController` (Area C), included in the monitor with
  `<fx:include>` (D-47): it is a `SessionListener` of the run, and the monitor calls its
  `updateButtons()` at every tick, because a rest starts without a change of state.

**Therapy modules (Sprint 3, US-51..US-53, US-55).**

- `TherapyModule` implements `ProtocolItem` (Composite, D-41): a name and at least two
  `ExerciseItem` children, never other modules (one level, D-20). It answers `getExerciseIds()`,
  `getSimulatedDurationSeconds()` and `getEffectiveExercises()` by asking its children, so the
  protocol, the total time and the run treat it as one item; remove, move and drag-and-drop act on
  it as one item.
- `GroupCommand` makes one module of the selected exercises, which may be non-adjacent: the module
  takes the position of the first selected one and keeps the protocol order (D-45).
  `UngroupCommand` puts the exercises back in the same positions. `DuplicateModuleCommand` uses
  Prototype: `ProtocolItem.copy()` / `TherapyModule.copyNamed("X (copy)")` gives an independent
  copy, inserted after the original. `MoveItemCommand(from, to)` is the drag-and-drop of US-55.
  `AddModulesCommand` appends the modules imported from a Clinical Module Library (US-50).
  All are undoable and describe themselves; `ItemNames` builds the names of an item for those
  descriptions (Pure Fabrication, so the commands do not repeat it).

**Home and dashboard (Sprint 3, US-60, US-45, US-46).**

- `Navigator` lets a controller change screen with `show(Screen)` without knowing the `TabPane`;
  `MainApp` attaches the `TabPane` to it. Its show listeners (`addShowListener`, Observer) tell the
  Home when it is shown, so the dashboard is computed again every time: protocol changes made
  through commands notify nobody. `home-button.fxml` with `HomeButtonController` is one view,
  included in the Catalog and Protocols tabs (B-25).
- `DashboardService` is read-only and stores nothing: `mostPrescribed()` counts the occurrences of
  every exercise in the protocols (D-17, top `TOP_N` = 5), `recentlyCompleted()` reads the
  completed sessions of `SessionHistory` (last `RECENT_N` = 5; Stopped excluded, D-09).

**Files: protocols and Clinical Module Library (Sprint 3, US-47..US-50).** Everything about
files is in package `persistence`, JSON written with Gson (D-44); the classes of the model are not
changed for the file format.

- `ProtocolFileStore` maps a protocol to the record `ProtocolFile` (format version, name, target
  profile, the data of every exercise once, the items with modules and overrides). `load` first
  checks the whole file, then rejects a protocol name already in use, adds the missing exercises
  to the catalog and inserts the items (D-18); an invalid file gives a clear message.
- `ModuleLibraryStore` exports the selected Therapy Modules to a library file (`ModuleLibraryFile`:
  the modules and the data of the exercises they use) and reads it back. It reuses the
  package-private conversions of `ProtocolFileStore` (exercises, items, modules), so they are
  written once. `read` changes nothing: it returns an `ImportResult` with the modules to add, the
  names skipped because a module with that name already exists (D-19) and the exercises missing
  in the catalog. The Protocols tab adds the exercises and runs an `AddModulesCommand`, so the
  import is undoable and refused during a session (D-43) like every other change.
- The Protocols tab has "Load from file" and a "File" menu: "Save protocol to file...",
  "Export selected modules...", "Import modules..."; a summary lists what was imported and what
  was skipped.

## 3. Design patterns

| Pattern | Where | Why |
| --- | --- | --- |
| Strategy | Clinical profiles (`ClinicalProfile`); catalog filters (`ExerciseFilter`); execution modes (`ExecutionMode`: `SequentialMode`, `CircuitMode`, `AdaptiveMode`, D-40) | Removes the OCP smell in medsim, so HYPERTENSIVE can be added without changing existing code; a new filter or execution mode is a new class, not a change to the catalog view or to `ProtocolRun` |
| Simple Factory / Registry | `ClinicalProfileRegistry`; `ExecutionModeType` (each constant creates its mode); static factory method `ProtocolRun.inBlocks` | One place that lists the clinical profiles and the execution modes, the UI does not know the concrete classes; a named factory makes clear that the run receives one block per protocol item |
| Adapter | `MedsimTelemetryProvider` implements `TelemetryProvider` | Isolates the provided simulator from the rest of the application, a fake provider can be used in tests |
| Observer | `CatalogListener` (catalog → Protocols tab); `SessionListener` (session → Session Monitor, `SessionPlanController`, `SafetyMonitor`, `SessionHistory`, `SessionActivity`); the `Relay` of `ProtocolRun` (a whole protocol seen as one session); `ProtocolService.addListener` (protocol list → Protocols tab); `Navigator` show listeners (Home dashboard) | The model notifies without knowing who listens; the safety check is a listener like the UI, so it can be tested without JavaFX |
| State | `SessionState` with Idle, Running, Paused, Safety-Paused, Completed, Stopped; `ExerciseSession` delegates to it | Allowed actions and the effect of `tick()` depend on the current state, without a `switch` in the session |
| Command | Protocol modifications: add, remove, edit in protocol (`EditItemParametersCommand`), move up and down (Sprint 2); `MoveItemCommand` (drag-and-drop, US-55), `GroupCommand`, `UngroupCommand`, `DuplicateModuleCommand`, `AddModulesCommand` (library import) (Sprint 3); every command refused during a session (`EditPermission`, D-43) | Unlimited undo/redo with two stacks, one history per protocol; each command keeps what it needs to undo itself (e.g. the previous `ParameterOverrides`, an immutable snapshot that plays the role of a Memento: Command + Memento for undo) |
| Builder | `Exercise`; effective exercise of a protocol item (`ExerciseItem.resolve`, D-05) | Many parameters (name, district, duration or repetitions, intensity, max safe HR), validation in one place, reused for the protocol-specific values |
| Composite | `CompositeFilter` of the active `ExerciseFilter`s (US-40..US-43); `ProtocolItem` with leaf `ExerciseItem` and composite `TherapyModule` (one level, D-20, D-41) | The filter bar sees one filter whatever the number of active filters; a module behaves as a single protocol item (move, remove, duplicate, total time, execution) |
| Prototype | `ProtocolItem.copy()`, `TherapyModule.copyNamed` for Duplicate module (US-53) | Independent copy of a module without knowing its concrete structure |
| Pure Fabrication (GRASP) | `ItemNames` (names of an item in the command descriptions), `DashboardService`, `ProtocolFileStore`, `ModuleLibraryStore` | Behaviour that belongs to no domain class gets its own class, so the model stays free of texts, statistics and file formats |

## 4. Shared interfaces

**Agreed in the Pre-Game (needed in Sprint 1):**

| Type | Content |
| --- | --- |
| `Exercise` | Immutable, created with a Builder. Fields: `id` (UUID), `name`, `district` (`AnatomicalDistrict`), `durationSeconds` **or** `targetRepetitions` (> 0), `intensity` (0..10), `maxSafeHeartRate` (40..220 BPM, D-01). Edited with `toBuilder()`, which keeps the same `id`. `getSimulatedDurationSeconds()`: the duration, or `targetRepetitions × SECONDS_PER_REPETITION` (D-06, agreed in D-11, used by the session and by the protocol total time) |
| `AnatomicalDistrict` | `UPPER_LIMB`, `LOWER_LIMB`, `CORE`, `CARDIO` |
| `ExerciseCatalog` | `add`, `getAll`, `findById`, `update(id, exercise)`, `remove(id)` (blocked if the exercise is used, D-02), `addListener(CatalogListener)` |
| `CatalogListener` | Observer of the catalog (pull model): `catalogChanged()` is called after every successful add, update or remove; the Protocols tab uses it to show edited names and to never offer a deleted exercise |
| `TherapyProtocol` | `id` (UUID), `name` (unique, case-insensitive, D-03), `targetProfile` (`ClinicalProfile`), ordered list of `ProtocolItem` with `getItems`, `getExerciseIds` (ordered ids, resolved through the catalog), `addExercise(exerciseId)`, `removeItem(position)` |
| `ProtocolItem` / `ExerciseItem` | An occurrence of a catalog exercise in a protocol: `exerciseId`. The same exercise can appear more than once (D-04); a protocol **references** catalog exercises and never copies them (D-05). Protocol-specific values come with US-27 (Sprint 2 table) |
| `ProtocolService` | `create`, `getAll`, `delete`, `findProtocolsUsing(exerciseId)` |
| `ClinicalProfile` | Profile-specific parameters of the simulated patient |

Repetition-based exercises are simulated for `targetRepetitions × SECONDS_PER_REPETITION`
seconds, with `SECONDS_PER_REPETITION = 3` (team assumption, D-06). One simulated second
corresponds to one real second.

**Sprint 2.** "Implemented" = on `develop` with tests; "Proposed" = written in P-07 to unblock the
tasks that depend on it, to be confirmed by the owner named in brackets (D-11 for the session
interfaces) and then marked "Agreed".

| Type | Package | Content | Status |
| --- | --- | --- | --- |
| `TelemetryProvider` | `telemetry` | `TelemetrySample next(int deltaSeconds, int intensity, boolean resting)`, `void reset()`; `FakeTelemetryProvider` in the test sources | Implemented (A-10) |
| `MedsimTelemetryProvider` | `telemetry` | Adapter of `PatientTelemetrySimulator`, built from a `ClinicalProfile` and a seed | Implemented (A-11) |
| `SessionListener` | `session` | `onSample(TelemetrySample sample)`, `onStateChanged(SessionStateType state)`, `onTimeChanged(int elapsedSeconds, int remainingSeconds)`; the current exercise is read from the session. A whole protocol uses the same interface through the relay of `ProtocolRun`, so no method was added. The methods are `default` and empty, so a listener implements only what it needs (`SessionHistory` and the Protocols tab use only `onStateChanged`); implementations always write `@Override` | Implemented (D-11, agreed by Christian and Filippo) |
| `SessionStateType` | `session` | Enum `IDLE`, `RUNNING`, `PAUSED`, `SAFETY_PAUSED`, `COMPLETED`, `STOPPED` with a display name ("Safety-Paused"), used by listeners and UI; `isFinished()` is true for `COMPLETED` and `STOPPED` | Implemented (D-11, D-14) |
| `SessionService` | `session` | Created once in `MainApp` with the provider factory; `start(resolvedExercise, profile)` creates a new `ExerciseSession`, `startProtocol(protocol, blocks, mode)` a new `ProtocolRun`; both attach the permanent listeners (`addListener`), the per-session listeners (`addPerSessionListener`) and a `SafetyMonitor` (task D-31) before starting; only one session at a time (a start while one is in progress throws `IllegalStateException`); `getCurrentSession()`, `getCurrentSessionName()` (the exercise or the protocol), `isSessionInProgress()` | Implemented (C-28, tasks D-24, D-31) |
| `SessionState` | `session` | Interface of the State pattern; every method receives the session: `start(session, exercise, profile)`, `pause`, `resume`, `confirmResume`, `stop`, `tick`, `safetyPause(session, causes)`, `getType()`. Default methods: a not allowed action throws `IllegalStateException` (`NOT_ALLOWED_MESSAGE`), `tick` and `safetyPause` are ignored, so a state overrides only what it allows. `canPause()`, `canResume()`, `canConfirmResume()`, `canStop()` (default `false`) say whether the action is allowed, so the monitor enables its buttons from the state; `getSafetyCauses()` (default empty). States (package-private): `IdleState` (`start`), `RunningState` (`tick`, which stops after the sample if the SafetyMonitor changed the state; `pause`, `stop`, `safetyPause`), `PausedState` (`resume`, `stop`), `SafetyPausedState` (`tick` at rest with the clock frozen, `confirmResume`, `stop`, `getSafetyCauses`), `CompletedState`, `StoppedState` (final, defaults only); each `canX()` is overridden in the state that overrides the action | Implemented (D-16..D-19, A-14, A-16) |
| `ExerciseSession` | `session` | Built (package-private constructor, task D-31) by `SessionService` or `ProtocolRun`; delegates to its `SessionState`: `start(Exercise resolvedExercise, ClinicalProfile profile)`, `tick()`, `pause()`, `resume()`, `confirmResume()`, `stop()`, `safetyPause(causes)`, `canPause()`, `canResume()`, `canConfirmResume()`, `canStop()`, `getSafetyCauses()`; `getState()`, `getCurrentExercise()`, `getElapsedSeconds()`, `getRemainingSeconds()` (0 before start), `addListener`; constant `TICK_SECONDS = 1`. Operations used by the states (package-private): `load`, `changeState`, `sampleTelemetry(resting)`, `advanceClock` (also notifies `onTimeChanged`), `isExerciseOver` | Implemented (D-12, D-15..D-19, A-14, A-16) |
| `SafetyPauseHandler` | `session` | `void safetyPause(List<SafetyCause> causes)`; `SessionService` passes `session::safetyPause`, which delegates to the current state: ignored everywhere except Running, which goes to `SafetyPausedState` | Implemented (A-12, A-14, task D-31) |
| `SafetyCause` | `session` | Immutable record: `type` (`HEART_RATE` or `PAIN`), measured `value`, `limit` | Implemented (A-12, A-13) |
| `SafetyMonitor` | `session` | `SessionListener`; built with `(SafetyPauseHandler, Supplier<Exercise> currentExercise)`, attached by `SessionService` to every session (task D-31); `PAIN_CRITICAL_LIMIT = 7`; strictly greater checks; one call with every cause, heart rate first (D-12); keeps no state | Implemented (A-12, A-13, A-14) |
| `SafetyAlertText` | `ui` | Texts of the safety alert, without JavaFX: one line per cause with value and limit; the measured heart rate keeps one decimal, so 80.3 does not read as the limit 80 | Implemented (A-15) |
| `ViewLoader.style(Dialog)` | `ui` | Gives `telerehab.css` and a minimum height that follows the content to dialogs created in code (`Alert`, `Dialog`), which do not pass through `load`; the safety alert adds the style class `safety-alert` (orange header) | Implemented (A-15) |
| `TherapyProtocol` (Sprint 2) | `model` | `getItem(position)`, `insertItem(position, item)` (undo of a removal), `removeItem(position)` now `void` (CQS, C-12: the command reads the item with `getItem` first); `canMoveUp`, `canMoveDown`, `moveUp`, `moveDown` (C-15, C-16); `getOverrides`, `setOverrides` (C-26); `getSimulatedDurationSeconds(catalog lookup)` (C-24); an invalid position throws `IndexOutOfBoundsException` and the protocol is unchanged | Implemented (Filippo) |
| `ProtocolService` (Sprint 2) | `service` | `createFromExercises(name, profile, exerciseIds)`: same validation as `create` through one private method (D-03), ids kept in the given order, all arguments checked before the protocol is stored (C-19); `historyOf(protocolId)` (C-13) | Implemented (C-19, C-13) |
| `ProtocolCommand` | `command` | `void execute()`, `void undo()`, `String describe(ExerciseNames names)`; the receiver is the `TherapyProtocol` | Implemented (C-11, C-22) |
| `CommandHistory` | `command` | `execute(command)`, `undo()`, `redo()`, `canUndo()`, `canRedo()`, `describeLastChange(names)` | Implemented (C-11, C-14, C-22) |
| `ExerciseFilter` | `filter` | `boolean isShown(Exercise exercise)`; `CompositeFilter` keeps the active filters in AND (`add`, `remove`, `clear`) | Implemented (B-18..B-22) |
| `SessionRecord`, `SessionOutcome`, `SessionHistory` | `model`, `service` | `record SessionRecord(name, endedAt, outcome)`, `SessionOutcome` `COMPLETED` or `STOPPED`; `SessionHistory(Supplier<String> currentSessionName, Clock clock)` is a `SessionListener`, `getRecords()`; history kept in memory (D-17) | Implemented (C-18) |
| `DurationText` | `ui` | Texts of a duration, without JavaFX: `aboutMinutes(seconds)` "about 18 min" (protocol total, C-24), `minutesSeconds(seconds)` "01:05" (session time, D-15); one constant `SECONDS_PER_MINUTE` | Implemented (C-24, D-15) |
| `SessionActivity` | `service` | `SessionListener`; `isSessionInProgress()` (Running, Paused, Safety-Paused), `addChangeListener(Runnable)` | Implemented (C-17) |
| `ParameterOverrides`, `ExerciseItem.withOverrides`, `ExerciseItem.resolve`, `TherapyProtocol.setOverrides`, `EditItemParametersCommand` | `model`, `command` | Immutable value with optional `durationSeconds`, `targetRepetitions`, `intensity` (`none()` = no override), validated with the constants of `Exercise`; effective exercise built with the Builder; undoable edit (section 2, D-05) | Implemented, stretch goal (C-25..C-27, D-36) |

**Sprint 3.** All implemented on `develop` with tests.

| Type | Package | Content |
| --- | --- | --- |
| `ProtocolRun` | `session` | `ProtocolRun.inBlocks(blocks, profile, mode, providerFactory)` (the public constructor with a flat list makes every exercise a block of its own); `start()`, `tick()`, `addListener`; `getCurrentExercise()`, `getPlannedCurrentExercise()`, `getNextExercise()`, `getUpcomingExercises()`, `getCurrentCycle()`, `getTotalCycles()`, `getRestSecondsLeft()`, `isFinished()`; `canSkip/skip`, `canSkipModule/skipModule`, `canStop/stop`, `canAddExercise/addExercise`, `canRemoveUpcoming/removeUpcoming`, `canMoveUpcomingUp/Down`, `moveUpcomingUp/Down` |
| `ExecutionMode`, `ExerciseResult`, `ExecutionModeType` | `session` | Strategy of the modes; `record ExerciseResult(exercise, peakHeartRateBpm, peakFatigueIndex)`; enum `SEQUENTIAL`, `CIRCUIT`, `ADAPTIVE` with `create(cycles)`, `usesCycles()`, `getDisplayName()` |
| `VitalStatus` | `session` | `NORMAL`, `NEAR_LIMIT`, `OVER_LIMIT`; `of(value, limit)`, `ofHeartRate`, `ofPain`, `ofFatigue`; `CLOSE_TO_THRESHOLD = 0.90`, `FATIGUE_THRESHOLD = 8` |
| `ProtocolItem` (Sprint 3), `TherapyModule` | `model` | `getExerciseIds()`, `getSimulatedDurationSeconds(catalog)`, `getEffectiveExercises(catalog)`, `copy()`; `TherapyModule(name, exercises)`, `copyNamed(newName)` |
| `EditPermission`, `CommandHistory(EditPermission)` | `command` | `canEdit()`; `EditPermission.ALWAYS` for tests; the history refuses every command when editing is not allowed (D-43) |
| `Navigator`, `Screen` | `ui` | `attach(destination)`, `show(screen)`, `addShowListener(screen, listener)`, `shown(screen)`; `Screen` = one tab of the main window |
| `DashboardService` | `service` | `mostPrescribed()` (`PrescribedExercise(exercise, count)`), `recentlyCompleted()` |
| `ProtocolFileStore` | `persistence` | `save(protocol, catalog, file)`, `load(file, catalog, protocols, profiles)`; file format in the package-private record `ProtocolFile` |
| `ModuleLibraryStore`, `AddModulesCommand` | `persistence`, `command` | `export(modules, catalog, file)`, `read(file, catalog, existingNames)` returns `ImportResult(modules, skippedNames, missingExercises)`; `AddModulesCommand(protocol, modules)` |

**Points of Sprint 2 now closed.**

- Where the `CommandHistory` of each protocol is kept (C-13): in `ProtocolService` (section 2).
- **Permanent listeners of the sessions (D-11, C-28).** A new `ExerciseSession` is created at every
  Start, so `SessionHistory` and `SessionActivity` cannot register on it beforehand, and the Start
  dialog must not know them (that would be the coupling that Observer avoids). Solution: one
  `SessionService` created in `MainApp` (composition root) creates every session and attaches the
  listeners registered at start-up; listeners that belong to one session only (`SafetyMonitor`)
  come from a factory. `SessionService` is in `session`, next to `ExerciseSession`, because it
  reuses its package-private validation messages. Rejected alternative: one `ExerciseSession`
  reused for every run, which would need a reset from Completed or Stopped back to Idle and would
  mix the life of many runs in one object (Single Responsibility).
- The seed of `MedsimTelemetryProvider` created by `MainApp`: the constant `TELEMETRY_SEED = 42`, so
  a session can be repeated in a demo.

## 5. Refactoring of edu.unisa.medsim

**Smell.** `PatientTelemetrySimulator` uses a `switch (profileType)` in `step()` and in the default
baseline methods. Every new profile forces a modification of the class, violating the
Open/Closed Principle.

**Solution (US-12, US-13).**

- Introduce a `ClinicalProfile` interface exposing the profile-specific parameters (baseline HR and
  SpO2, HR and SpO2 gains, adaptation rates, fatigue rate, noise amplitude).
- The existing `ClinicalProfileType` enum implements `ClinicalProfile`, so the provided test and
  demo stay unchanged.
- `PatientTelemetrySimulator` receives a `ClinicalProfile` and delegates to it; the shared logic
  (exponential adaptation, noise, hypoxia penalty, pain score, perturbed sessions) stays in the
  simulator.
- The new `HypertensiveProfile` is a separate class, added without modifying the simulator;
  a simple factory/registry lists the available profiles.

**Safety net.** The existing `PatientTelemetrySimulatorTest`, plus characterization tests written
before the change (4 profiles, fixed seed, at least 30 mixed steps, tolerance 1e-9), must stay green
before and after the refactoring, so that the behavior is preserved. New tests cover
`HypertensiveProfile`.

**Planned extension (US-59, Epic 4).** The perturbation threshold, today a constant (0.85), becomes
a constructor parameter of `PatientTelemetrySimulator`; the existing constructors keep 0.85 as the
default, so the behavior and the existing tests are unchanged. The UI and the session never contain
the threshold value.

## 6. Decisions applied in Sprint 1

Decisions taken in the Pre-Game and during Sprint 1 for the Sprint 1 stories (full list in the "Decisions" sheet of
`docs/Telerehab_Product_Backlog.xlsx`). Each row says where the decision is enforced, so that it can be
checked in the code and in the tests.

| ID | Stories | Decision | Status | Where it is enforced |
| --- | --- | --- | --- | --- |
| D-05 | US-04, US-27 | Protocols reference catalog exercises by id; a protocol item may override duration or repetitions and intensity, never name, district or max safe HR | Accepted (team decision, 3 Dec) | Reference by id: `ExerciseItem.exerciseId` (Sprint 1). Overrides: `ParameterOverrides`, `ExerciseItem.resolve`, `EditItemParametersCommand` (US-27, see section 2) |

## 7. Decisions applied in Sprint 2

| ID | Stories | Decision | Status | Where it is enforced |
| --- | --- | --- | --- | --- |
| D-12 | US-24, US-25 | Safety pause on strictly greater; `PAIN_CRITICAL_LIMIT = 7`; telemetry continues with `resting = true`; one alert lists all causes | Accepted | `SafetyMonitor`, `RunningState.safetyPause`, `SafetyPausedState`, safety alert in the Session Monitor (A-12..A-16) |
| D-35 | All UI stories | Views follow the interface design; common stylesheet `telerehab.css` loaded in `MainApp`, style classes instead of inline styles | Accepted | `telerehab.css` (A-17), FXML files |
| D-36 | US-27, US-28 | US-27 is the stretch goal; with it "edit in protocol" is undoable in Sprint 2 | Accepted | `EditItemParametersCommand` (C-26) |

## 8. Decisions applied in Sprint 3

The decisions of Sprint 3 (D-37 … D-47) are still "Proposed" in the Decisions sheet; they are
listed here when the team marks them Accepted. Their identifiers are cited in section 2 next to
the code that applies them.
