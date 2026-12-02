# Sprint 1 – Review report

Sprint 1 ends on 3 December 2026. Release: `v0.1-sprint1` on `main`.

## Planned and completed story points

| Area | Stories | Committed SP | Completed SP |
| --- | --- | --- | --- |
| A – Telemetry & Safety | US-12, US-13 | 7 | 7 |
| B – Exercise Catalog | US-01, US-02, US-03 | 5 | 5 |
| C – Protocol Editing | US-06, US-07, US-08, US-09, US-10, US-11 | 7 | 7 |
| D – Main window and catalog editing | US-04, US-05 | 3 | 3 |
| **Total** | | **22** | **22** |

All 13 committed stories are Done and meet the Definition of Done.

**Velocity: 22 SP.** For Sprint 2 planning we use about 22 SP, the velocity of this first sprint.

## Problems found

**Bugs** (all found by manual cross-testing in the app, all fixed before the release)
- After Edit, the catalog table showed the old name: `Exercise.equals` compares only the id, so JavaFX did not redraw the row. Fixed with `exerciseTable.refresh()` (39d9986).
- The Protocols tab showed old exercise names after a change in the catalog, and a deleted exercise could still be added to a protocol (violates D-02). Fixed with the Observer pattern, `CatalogListener` (9651bb6).

**Technical problems**
- On Windows the VS Code Java process locks `target/`, so `mvn clean` fails; after an `unzip` Maven did not recompile old files. Rule: verify with `mvn clean test` from a separate terminal.
- One commit on the US-12 branch did not compile (16172cc) because tests were not run before the commit; fixed in the next commit.
- Pull Requests blocked dependent tasks: the team moved to direct integration on `develop` (D-30).

**Technical debt**
- CQS choice for `removeItem`, to decide with the Command pattern (US-28).
- No automated tests for the UI (controllers and FXML are tested by hand).
- No automatic check before or after push (no CI).
- Some commit messages do not start with the task id (2b8e58f, e1f1db0, 9651bb6).

## Changes to the backlog

- New decision **D-30** (direct integration on `develop`); the Definition of Done line about PRs is replaced by D-30.
- Proposed decisions **D-31** (protocol name is trimmed before the duplicate check) and **D-32** (whether `ProtocolService` must reject a profile not in the registry), from Area C.
- The Observer on the catalog, planned for Sprint 2, is already done.
- New process tasks for Sprint 2: GitHub Actions CI running `mvn clean test`, and a `pre-push` Git hook.
- D-28 (perturbation threshold as a constructor parameter, US-59) still to confirm with the professor.
