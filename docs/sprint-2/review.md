# Sprint 2 – Review report

Sprint 2 ends on 10 December 2026. Release: `v0.2-sprint2` on `main`.

## Planned and completed story points

| Area | Stories | Committed SP | Completed SP |
| --- | --- | --- | --- |
| A – Telemetry & Safety | US-24, US-25, US-26 (with D) | 5 | 5 |
| B – Catalog & Filtering | US-37 … US-44 | 12 | 12 |
| C – Protocol Editing & History | US-28, US-29, US-30, US-31 | 8 | 8 |
| D – Session Execution & Monitor | US-14, US-15, US-16, US-17, US-19 | 9 | 9 |
| Stretch (C) | US-27 | – | 2 |
| **Total** | | **34** | **36** |

All 20 committed stories and the stretch story are Done and meet the Definition of Done.

**Velocity: 36 SP** (Sprint 1: 22, average 29). We committed about 50% more than Sprint 1 on purpose (D-33) and kept US-27 as stretch (D-36). 49 SP are left in the Product Backlog.

New in the design: State (session states, `SafetyPausedState`), Observer (`SafetyMonitor` as `SessionListener`), Command (`CommandHistory`, one per protocol), Strategy + Composite (catalog filters), Adapter (`MedsimTelemetryProvider`).

## Problems found

**Bugs** (found by manual tests and code review, all fixed)
- A safety pause on the last second of an exercise was overwritten by Completed in `RunningState.tick` (A). Fixed, with a test.
- The safety alert showed "80 bpm, limit 80 bpm" for 80.3 bpm (A). Measured HR now has one decimal.
- A protocol generated from the Catalog (US-44) did not appear in the Protocols tab (B). Fixed with a `ProtocolService` listener.
- The Session Monitor opened behind the main window, and a broad `catch` in `StartSessionController` hid errors (D). Both fixed.
- TBD Filippo: bug found in Area C, if any.

**Technical problems**
- Commit 860c819 did not compile (C). Fixed in c547ec0. The CI and the `pre-push` hook (P-05, P-06) are now in place for this.
- Two tasks were not in the planning and came out during the sprint: `SessionService` (C-28) and the `ControllerFactory` without reflection (D-21).

**Technical debt**
- JavaFX controllers and FXML views are still tested only by hand (reported by A, B and D).
- `architecture.md` does not describe `SafetyPausedState` yet, and the class Javadoc of `MainApp` was deleted (open, from R-06).

**Code review** (R-05 … R-08): areas A, B and C were reviewed in the code, in the tests and in the running app. R-07 (Area D, Filippo): TBD.

## Changes to the backlog

- Open point from R-08: during a running session only Undo/Redo are locked (D-13), while Add, Remove, Move and Edit on the protocol stay enabled. It must agree with US-22 and US-23 (changing upcoming exercises during a session). A new decision is needed before Sprint 3.
- At the current velocity the 49 SP left do not all fit in Sprint 3: the LOW priority stories of Epic 4 are the first to stay in the Product Backlog. The scope is set at the Sprint 3 planning.
