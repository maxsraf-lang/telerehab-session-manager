# Sprint 1 – Retrospective

Starfish retrospective, only about the process.

![Starfish diagram, Sprint 1](starfish.jpg)

## Keep doing

- One commit per task, with the task id at the start of the message.
- Checkpoints with `mvn clean test` green before moving on.
- Logic first, UI later: Area C wrote all the logic while waiting for the main window (D-01).
- Agreeing interfaces between members in advance (`editExercise`, `ExerciseUsageChecker`, `ClinicalProfile`), so code was reused instead of duplicated.
- Characterization tests before a refactoring.
- Recording team decisions in the Decisions sheet with a D-xx id.

## More of

- Cross-testing of the other members' screens in the app: it found all three UI bugs of the sprint.
- Updating Trello and "Hours spent" when a task goes Done, not at the end of the sprint.

## Less of

- Large commits covering many tasks (0370bcd covers seven tasks, 2b8e58f five stories): they make review and tracking harder.
- Depending on a single enabler task (D-01) for the work of two other areas.

## Stop doing

- Committing or pushing without running the tests, even for a small change (16172cc).
- Vague commit messages ("fix bug", "Us 08 done").
- Copying files over the repository with Finder or `unzip` instead of using `git pull`.
- Planning reviews on Pull Requests that are no longer opened (R-04 "when he opens the PR").

## Start doing

- A `pre-push` hook that runs `mvn test`, and GitHub Actions CI on `develop` and `main`.
- Scheduling enabler tasks (main window, shared services) on the first day of the sprint.
- Writing the outcome of each code review (R-xx) as a GitHub commit comment or in the Trello card.
- Only one person edits the backlog `.xlsx` at a time, because Git cannot merge two versions of it.

## Action items for Sprint 2

| Action | Owner |
| --- | --- |
| Add `pre-push` hook and GitHub Actions CI | to agree |
| Plan enabler tasks on day 1 | Scrum Master |
| Review outcomes written in GitHub or Trello | every reviewer |
| Backlog `.xlsx` edited by one person at a time | to agree |
