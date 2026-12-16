# Sprint 3 – Retrospective

Starfish retrospective, only about the process. Input from all four members.

![Starfish diagram, Sprint 3](starfish.jpg)

## Sprint 2 actions: did we do them?

| Action from Sprint 2 | Result |
| --- | --- |
| Shared interfaces of protocol execution pushed on day 1 as stubs (Christian, Filippo) | Partly. C-29 (`TherapyModule`) was on `develop` five minutes after the backlog was set up on 12/12 (f2e4df2). D-22 (`ProtocolRun`, `ExecutionMode`) arrived on 14/12, day 5 of the sprint (bf8cec3), so A-18 and C-35 … C-40 could only start that evening |
| Comment on the Trello card when pushing a task another area depends on | Partly: only C-35 and C-36 have one. A-18, A-22, B-25 and B-30 have none |
| Message and OK from the owner before editing another area's file | Partly. Raffaele asked Christian (`ExecutionModeType`, `ProtocolRun`, Session Monitor) and Filippo (Protocols tab, 153bba9). Filippo told Christian before changing `ProtocolRun` for C-37, C-39 and C-40 (73de1fd). For D-24 in `ProtocolsController` (e37f845) and D-31 in `SafetyPauseHandler` (1bd5dc7) it is not clear |
| FXML loading test in the CI | Done (B-32, ddab01b, CI on xvfb). Locally it caught the missing `onStartProtocol` while B-30 was prepared, and the missing controller registration of C-35, both before the push |

## Keep doing

- Asking the owner before touching their file: `ProtocolRun` was changed by Christian, Raffaele and Filippo in the same two days without a conflict.
- One commit per task with its id, `mvn clean test` before every push: no broken build on `develop` in the whole sprint (D-22 … D-31 are 10 commits, all 9 B commits passed the CI).
- Tests that stop an error before the push: with C-32 the description test caught "grouped Core into Core".

## More of

- Trying the app before pushing: it found the frozen telemetry during the rest (de41769), and the cut status text and the squeezed progress bar before 4fbbd94.
- `git pull` right before editing a shared file: B-30 was built on an old `ProtocolsController` and had to be redone on top of D-24.

## Less of

- Work bunched at the end of the sprint: D-23 … D-31 were pushed on 14/12 between 17:16 and 17:47, C-35 … C-41 the same evening until 23:18, A-19 … A-27 on 15/12. The cross review R-10 could start only on 15/12.
- Needs of the shared code found during the sprint: Stop during the rest (US-33) and the module blocks of `ProtocolRun` for Skip module (US-54) came up while coding.

## Stop doing

- Leaving Trello and the backlog behind: on 15/12 D-22 … D-31 were still "To Do" in the xlsx, P-08 was still open although the tag `v0.2-sprint2` existed since 9/12, and "Hours spent" is empty for almost every Sprint 3 task.
- Moving cards to Done without the hours.

## Start doing

- For a story shared by two areas, deciding at planning what every button does in every state and which methods one area needs from the other.
- Giving the cross review a day in the plan, instead of the last day.

## Action items for the next project

| Action | Owner |
| --- | --- |
| For every story shared by two areas, the two owners write a short state/button table and the methods they need from each other in the story, before estimating it | the owners of the story |
| At the first daily every area shows its [DAY 1] stubs already on `develop` | every member, checked by the Scrum Master |
| A card goes to Done only with the hours and the commit hash written on it | every member, checked at the daily stand-up |
