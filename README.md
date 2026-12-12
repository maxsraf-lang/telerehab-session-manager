# Telerehab Session Manager

Telerehabilitation & Biofeedback Session Manager, project of the course
*Medical Software Engineering* (Master Degree in Information Engineering for
Digital Medicine, University of Salerno, a.y. 2026/27).

A desktop application for clinicians to design rehabilitation protocols and run
them with simulated physiological telemetry (package `edu.unisa.medsim`),
real-time safety monitoring and clinical filtering.

## Team

| Member | Area |
| --- | --- |
| Raffaele Esposito| A. Telemetry & Safety |
| Carmen Campitelli| B. Exercise Catalog & Clinical Filtering |
| Filippo Cioffi| C. Protocol Editing & History |
| Christian Giangiacomi| D. Session Execution & Monitor |

## Requirements

- JDK 17 or newer (JDK 21 recommended)
- Maven 3.9 or newer

## Build and run

```
mvn test          # compile and run all unit tests
mvn javafx:run    # start the application
```

In VS Code, install the recommended *Extension Pack for Java* and use the
launch configuration "Run Telerehab Session Manager" (main class
`it.unisa.telerehab.app.Launcher`).

## Project structure

```
src/main/java/edu/unisa/medsim/        provided telemetry simulator (refactored in US-12)
src/main/java/it/unisa/telerehab/
    app/          entry points
    ui/           JavaFX controllers (FXML views in src/main/resources)
    model/        domain model
    service/      exercise catalog and protocol management
    command/      undo/redo commands
    session/      session execution and states, safety monitor
    telemetry/    telemetry provider, medsim adapter
    persistence/  save and load (Epic 4)
docs/             architecture, backlog links, sprint reports, presentations
```

## Process artifacts

- Product and sprint backlogs, burndown: see [docs/backlog-links.md](docs/backlog-links.md)
- Software architecture: [docs/architecture.md](docs/architecture.md)
- Sprint reports: `docs/sprint-N/`

## Git workflow

- `main` contains only released sprint increments: at the end of each sprint `develop` is merged
  into `main` and tagged `v0.1-sprint1`, `v0.2-sprint2`, `v1.0-sprint3` (final release)
- daily work is integrated directly on `develop` (D-30): `git pull`, `mvn test` green, then `git push`;
  code review is done on the pushed commits (R-xx tasks)
- local branches are optional and short-lived; they are merged into `develop` before the push
- commit messages start with the task id: `A-12: SafetyMonitor with heart rate check`

### Pre-push hook

Run once after cloning:

```
git config core.hooksPath .githooks
```

Every `git push` then runs `mvn test` first and stops the push if a test fails.
GitHub Actions (CI) runs `mvn clean test` again on every push to `develop` and `main`.