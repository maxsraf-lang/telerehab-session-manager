# Sprint 2 – Retrospective

Starfish retrospective, only about the process. Input from all four members.

![Starfish diagram, Sprint 2](starfish.jpg)

## Sprint 1 actions: did we do them?

| Action from Sprint 1 | Result |
| --- | --- |
| `pre-push` hook and GitHub Actions CI | Done (P-05, P-06), but one commit that did not compile still reached `develop` (860c819) |
| Enabler tasks on day 1 | Partly: the shared session interfaces (D-11) were on `develop` on 4/12, day 2 |
| Review outcomes written in GitHub or Trello | Done for R-05, R-06, R-08 |
| Backlog `.xlsx` edited by one person at a time | Done: only one person edited it (P-11) |
| Cross-testing the other members' screens in the app | Partly: the US-44 bug (generated protocol missing in Protocols) was found only in the code review |

## Keep doing

- Agreeing shared interfaces before writing code: the draft in `architecture.md` (P-07) let the safety monitor and the session start in parallel, and D-11 unblocked C-18 and A-12.
- One commit per task with the task id, `mvn clean test` and `git pull --rebase` before every push (B-13…B-23 never broke the build).
- Direct integration on `develop` (D-30): many pushes on the same day without real conflicts.

## More of

- Trying the app before pushing, not only the tests: it found a broken `catalog-view.fxml`, the "80 bpm, limit 80 bpm" alert and cut dialog text.
- Telling the owner before changing a file of another area (B-17 and B-23 changed Area C files and told afterwards).

## Less of

- Tasks discovered during the sprint instead of at planning: C-28, D-21, the link between `SafetyMonitor` and `RunningState.tick`, `canConfirmResume`.
- Single tasks that change many files of two areas at once (B-23: 6 files in 2 areas).

## Stop doing

- Pushing to `develop` a commit that does not compile: on 4/12, 860c819 blocked whoever pulled until c547ec0.
- Commits without the task id in the message.

## Start doing

- Pushing shared interfaces on day 1 as compilable stubs, so nobody waits for them.
- Writing on the Trello card when a task that another area depends on is pushed, or when part of another area's task is done (D-20 was done inside A-16 without saying it).
- A test that loads every FXML view, because today a broken view passes the tests and the CI.

## Action items for Sprint 3

| Action | Owner |
| --- | --- |
| Shared interfaces of protocol execution pushed on day 1 as stubs | Christian, Filippo |
| Comment on the Trello card when pushing a task another area depends on | every member |
| Message and OK from the owner before editing another area's file | every member (Carmen and Filippo for the Protocols tab) |
| FXML loading test in the CI | to agree |
