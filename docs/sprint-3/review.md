# Sprint 3 – Review report

Sprint 3 ends on 17 December 2026. Release: `v1.0-sprint3` on `main` (P-13, TBD).

## Planned and completed story points

| Area | Stories | Committed SP | Completed SP |
| --- | --- | --- | --- |
| A – Telemetry & Safety | US-61, US-47, US-48 | 8 | 8 |
| B – Catalog & Home | US-60, US-45, US-46, US-55 | 9 | 9 |
| C – Protocol Editing & Modules | US-51, US-52, US-53 | 7 | 7 |
| D – Session Execution & Monitor | US-20, US-21, US-18, US-32, US-35, US-36 | 10 | 10 |
| A + D | US-33, US-34 | 5 | 5 |
| C + D | US-22, US-23, US-54 | 4 | 4 |
| Stretch (C + D) | US-57, US-58 | – | 2 |
| Stretch (A) | US-49, US-50 | – | 5 |
| **Total** | | **43** | **50** |

All 21 committed stories and all 4 stretch stories are implemented, tested and on `develop`. They are Done according to the DoD when the open reviews (R-11, R-12) are closed.

**Velocity: 50 SP** (Sprint 1: 22, Sprint 2: 36, average 36). We planned +40% on Sprint 2 (D-37): target 50.4 SP, 43 committed plus 7 stretch, all completed. 4 SP are left in the Product Backlog: US-56 and US-59.

New in the design: Strategy for the execution modes (`ExecutionMode`: `SequentialMode`, `CircuitMode`, `AdaptiveMode`, created by `ExecutionModeType`, D-40). `ProtocolRun` runs a protocol with one `ExerciseSession` per exercise and one shared simulator; its inner `Relay` shows the run to its listeners as one session (Observer, D-24). Composite one level deep (`TherapyModule`, D-41), Command (`GroupCommand`, `UngroupCommand`, `DuplicateModuleCommand`, `MoveItemCommand`) and Prototype (`ProtocolItem.copy()`). `Navigator`/`Screen` with show listeners for the Home. `DashboardService` is read-only. `VitalStatus` is computed in the model (D-39). New package `persistence` (`ProtocolFileStore`, `ModuleLibraryStore`, JSON with Gson, D-44) and `AddModulesCommand` for the library import. `SessionPlanController` is an Observer of the run, included in the Session Monitor.

## Problems found

**Bugs** (all fixed)
- During the Adaptive rest Stop was disabled, because the exercise was already Completed (A + D). Fixed with `ProtocolRun.canStop()/stop()` (8ee7c46, 4fbbd94).
- During the rest the simulator was not called, so HR and fatigue stayed frozen and the next exercise could start in safety pause (A). Found by trying the app; fixed with samples at rest (de41769).
- Caught before the push: with C-32, `GroupCommand` and the new `ItemNames` gave "grouped Core into Core" (the description test failed); the first version of B-32 found 0 views (ddab01b).

**Technical problems**
- The day-1 stubs of D-22 were pushed on 14/12 (day 5). A-18 and C-35 … C-40 could only start that evening.
- Work not in the planning:
  - Stop and recovery during the rest: 3 commits, while A-19 was estimated at 0.5 h.
  - Gson in `pom.xml` (153bba9).
  - The CI with xvfb (B-32).
  - The show listeners of the `Navigator` (B-27).
  - The module blocks in `ProtocolRun` (`inBlocks`, `skipModule`, moves), needed by C-37, C-39 and C-40 (73de1fd). Written by C in Area D files, after telling Christian.
  - C-41, the base styles of every control (f44c019, no SP).
- D-24 changed Area C files (`ProtocolsController`, `protocols-view.fxml`) for the Start button. B-30 had been prepared on the old `ProtocolsController` and was redone on top of D-24.

**Technical debt**
- Paid with the refactoring tasks without SP: D-31 (1bd5dc7), B-31 (130e3a9), B-32 (ddab01b), C-38 (b631c87), C-41 (f44c019).
- Still open: `ProtocolRun` is now 654 lines (run, skip, modules, changes, rest, cycles) and is a candidate to split.

**Code review** (R-09 … R-12): R-10 (Area D, by Carmen) checked the code and the app on 75c0c8a: profile from the protocol, one history record per run, Skip rules, mode fixed after start, Circuit 1..10 and "Cycle k / N" are all OK, CI green. It also reported the size of `ProtocolRun`. R-09 (Area C, Raffaele): Done, outcome TBD on the card. R-11 (Area A, Filippo) and R-12 (Area B, Christian): TBD.

## Changes to the backlog

- US-33: scope extended, agreed between A and D: Stop and the patient's recovery during the rest.
- US-54: Skip module is a separate button, so Skip stays as in US-18. All the changes during a session (US-22, US-23, US-54, US-57, US-58) are in the Session Monitor, in a view of Area C included there. They change only the run, never the protocol (D-43). Both are to record in the Decisions sheet (D-46, D-47).
- From the Home, "Start a session" opens the Catalog, because D-24 was not ready yet. It could now open the protocol Start dialog (new story). The Session Monitor has no Home button, because it is a separate window.
- Left in the Product Backlog: US-56 and US-59 (4 SP).
