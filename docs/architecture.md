# Software Architecture

**Telerehab Session Manager**, Medical Software Engineering, a.y. 2026/27.
A JavaFX desktop application for clinicians to design rehabilitation protocols and run them
with simulated physiological telemetry (package `edu.unisa.medsim`).

This document describes the **planned** architecture and is updated at the end of each sprint.
Most classes named here are introduced during the sprints; at the Pre-Game only the packages
and the `edu.unisa.medsim` module exist. Story IDs refer to the atomic product backlog
(`docs/Telerehab_Product_Backlog.xlsx`), decision IDs to its "Decisions" sheet.

## 1. Technology

| Choice | Motivation |
| --- | --- |
| Java 17, Maven | Required by the provided simulator, reproducible build on every machine |
| JavaFX 21 + FXML | Desktop UI with a clean view/controller separation |
| JUnit 5 | Automated unit tests (`mvn test`) |
| GitHub, Trello | Source control and Sprint Task Board |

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
| 1. Presentation | `ui` | JavaFX views (FXML) and controllers, no business logic |
| 2. Application | `service` | `ExerciseCatalog`, `ProtocolService`, session history, filters |
| | `command` | Undo/redo commands (Command), one `CommandHistory` per protocol |
| | `session` | Session execution, states (State), execution modes (Strategy) |
| 3. Domain | `model` | `Exercise`, `AnatomicalDistrict`, `TherapyProtocol`, `ProtocolItem`, `ExerciseItem`, `SessionRecord` |
| 4. Infrastructure | `telemetry` | `TelemetryProvider`, medsim adapter (Adapter), safety monitor |
| | `edu.unisa.medsim` | Provided simulator (refactored with Strategy in US-12) |
| | `persistence` | Save and load (Epic 4) |
| Entry point | `app` | `MainApp`, `Launcher`; creates the shared services (composition root) |

Base package of the application: `it.unisa.telerehab`.

**Composition root.** `MainApp` creates **one** `ExerciseCatalog` and **one** `ProtocolService` and
passes them to the JavaFX controllers through the `FXMLLoader` controller factory, so that every
view works on the same data (task D-02). Controllers never create services themselves.
`ControllerFactory` (package `app`) keeps, for each controller class, the creator registered in
`MainApp` (for example `() -> new CatalogController(catalog, viewLoader)`), so it is visible in one
place which services each view receives; a new controller needs one more `register` line in
`MainApp` (D-21, which replaced the first version based on Java reflection). Every
view, dialogs included, is loaded through `ui.ViewLoader`, which applies the same factory; a
controller that opens a dialog asks for a `ViewLoader` in its constructor. The main window
(`main-view.fxml`, D-01) is a `TabPane` that includes one FXML file per tab
(`catalog-view.fxml`, `protocols-view.fxml`).

**Upward notifications** (telemetry samples, state changes) use the Observer pattern
(`SessionListener`), never a direct call from the session to the UI.

**Shared type.** Only `telemetry` uses `PatientTelemetrySimulator`. `ClinicalProfile` is a shared
type from `edu.unisa.medsim`: it is the target profile of a `TherapyProtocol` and the UI lists
the available profiles through `ClinicalProfileRegistry`.

**No dependency cycle between services.** Deleting an exercise used in a protocol is blocked
(D-02, US-05), so the catalog must know whether an exercise is used. `ExerciseCatalog` depends on a
small interface `ExerciseUsageChecker` (`findProtocolsUsing(exerciseId)`), implemented by
`ProtocolService`. `ProtocolService` uses the catalog, but the catalog never depends on
`ProtocolService` directly (Dependency Inversion).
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

## 3. Design patterns

| Pattern | Where | Why |
| --- | --- | --- |
| Strategy | Clinical profiles (`ClinicalProfile`); execution modes (Sequential, Adaptive, Circuit) | Removes the OCP smell in medsim, so HYPERTENSIVE can be added without changing existing code; interchangeable execution algorithms |
| Simple Factory / Registry | `ClinicalProfileRegistry` | One place that lists the clinical profiles, the UI does not know the concrete classes |
| Adapter | `MedsimTelemetryProvider` implements `TelemetryProvider` | Isolates the provided simulator from the rest of the application, a fake provider can be used in tests |
| Observer | Session listeners (`SessionListener`), safety monitor, Session Monitor UI | Decouples telemetry and session logic from the UI |
| State | Session states (Idle, Running, Paused, Safety-Paused, Completed, Stopped) | Allowed actions depend on the current state |
| Command | Protocol modifications (add, remove, edit in protocol with `EditItemParametersCommand`, move, drag-and-drop, group, ungroup, duplicate) | Unlimited undo/redo with two stacks, one history per protocol; each command keeps what it needs to undo itself (e.g. the previous `ParameterOverrides`, used as a Memento) |
| Builder | `Exercise`; effective exercise of a protocol item (`ExerciseItem.resolve`, D-05) | Many parameters (name, district, duration or repetitions, intensity, max safe HR), validation in one place, reused for the protocol-specific values |
| Composite | `ProtocolItem` with leaf `ExerciseItem` and composite `TherapyModule` (Epic 4) | A module behaves as a single protocol item (move, skip, remove, duplicate) |
| Prototype | Duplicate a Therapy Module (US-53) | Independent copy of a module without knowing its concrete structure |

## 4. Shared interfaces

**Agreed in the Pre-Game (needed in Sprint 1):**

| Type | Content |
| --- | --- |
| `Exercise` | Immutable, created with a Builder. Fields: `id` (UUID), `name`, `district` (`AnatomicalDistrict`), `durationSeconds` **or** `targetRepetitions` (> 0), `intensity` (0..10), `maxSafeHeartRate` (40..220 BPM, D-01). Edited with `toBuilder()`, which keeps the same `id` |
| `AnatomicalDistrict` | `UPPER_LIMB`, `LOWER_LIMB`, `CORE`, `CARDIO` |
| `ExerciseCatalog` | `add`, `getAll`, `findById`, `update(id, exercise)`, `remove(id)` (blocked if the exercise is used, D-02), `addListener(CatalogListener)` |
| `CatalogListener` | Observer of the catalog (pull model): `catalogChanged()` is called after every successful add, update or remove; the Protocols tab uses it to show edited names and to never offer a deleted exercise |
| `TherapyProtocol` | `id` (UUID), `name` (unique, case-insensitive, D-03), `targetProfile` (`ClinicalProfile`), ordered list of `ProtocolItem` with `getItems`, `getExerciseIds` (ordered ids, resolved through the catalog), `addExercise(exerciseId)`, `removeItem(position)` |
| `ProtocolItem` / `ExerciseItem` | An occurrence of a catalog exercise in a protocol: `exerciseId` + `ParameterOverrides` (duration or repetitions, intensity; US-27, D-05), `withOverrides(overrides)`, `resolve(catalogExercise)` returning the effective `Exercise`. The same exercise can appear more than once (D-04); a protocol **references** catalog exercises and never copies them (D-05) |
| `ParameterOverrides` | Immutable value object with optional `durationSeconds`, `targetRepetitions`, `intensity`; `none()` = no override; validated with the constants of `Exercise` (D-05) |
| `ProtocolService` | `create`, `getAll`, `delete`, `findProtocolsUsing(exerciseId)` |
| `ClinicalProfile` | Profile-specific parameters of the simulated patient |

Repetition-based exercises are simulated for `targetRepetitions × SECONDS_PER_REPETITION`
seconds, with `SECONDS_PER_REPETITION = 3` (team assumption, D-06). One simulated second
corresponds to one real second.

**Planned, to be finalized in the Sprint 2 planning:**

| Type | Content |
| --- | --- |
| `TelemetryProvider` | `next(deltaSeconds, intensity, resting)`, `reset()` |
| `SessionListener` | `onSample(...)`, `onStateChanged(...)`, `onExerciseChanged(...)` |
| `SessionStateType` | Session states |
| `SafetyMonitor` | Safety pause when HR > max safe HR of the current exercise or pain > `PAIN_CRITICAL_LIMIT` (7); one alert lists all causes; telemetry continues with `resting = true` (D-12) |
| `CommandHistory` | Undo and redo stacks, one per protocol; disabled while a session is running (D-13) |
| `SessionRecord` | Protocol, date and outcome (Completed or Stopped) of a finished session, used by the dashboard (Epic 3, D-17) |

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
| D-01 | US-01 | Max safe HR valid range 40-220 BPM inclusive (same bounds as the simulator) | Proposed | `Exercise.Builder` validation (`MIN_SAFE_HR`, `MAX_SAFE_HR`) |
| D-02 | US-05 | Deleting an exercise used in a protocol is blocked; the message lists the protocols | Proposed | `ExerciseCatalog.remove` through `ExerciseUsageChecker`, implemented by `ProtocolService.findProtocolsUsing` (D-25) |
| D-03 | US-06 | Duplicate protocol names are rejected (case-insensitive) | Proposed | `ProtocolService.create`, not in `TherapyProtocol`: the check needs every protocol |
| D-04 | US-10 | The same exercise can be added more than once to a protocol | Proposed | `TherapyProtocol.addExercise`; each occurrence is a distinct `ExerciseItem` (no `equals` override), so removal by position (US-11) removes only the selected one |
| D-05 | US-04, US-27 | Protocols reference catalog exercises by id; a protocol item may override duration or repetitions and intensity, never name, district or max safe HR | Accepted (team decision, 3 Dec) | Reference by id: `ExerciseItem.exerciseId` (Sprint 1). Overrides: `ParameterOverrides`, `ExerciseItem.resolve`, `EditItemParametersCommand` (US-27, see section 2) |
| D-31 | US-06 | The protocol name is trimmed before the duplicate check | Proposed | `TherapyProtocol` constructor (trim) and `ProtocolService.create` (`equalsIgnoreCase`) |