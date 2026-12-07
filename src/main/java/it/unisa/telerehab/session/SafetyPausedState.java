package it.unisa.telerehab.session;

import java.util.List;

/**
 * The SafetyMonitor found at least one exceeded limit (US-24, US-25, D-12, tasks A-14, A-16).
 * <p>
 * The clock of the exercise is frozen, but the telemetry continues with {@code resting = true},
 * so the clinician sees the patient recover. The state keeps the causes that opened it, shown
 * by the alert (A-15).
 * <p>
 * {@code safetyPause} keeps the default behaviour and is ignored: while Safety-Paused the
 * monitor may still report causes, but no second alert is opened. A plain {@code resume} is not
 * allowed (default): the clinician must confirm, and {@code confirmResume} goes back to Running,
 * with the clock continuing from where it stopped (US-26). {@code stop} is allowed, as in
 * Running and Paused (US-19, US-26).
 */
final class SafetyPausedState implements SessionState {

    private final List<SafetyCause> causes;

    /**
     * @param causes every exceeded limit that opened the safety pause, not null
     */
    SafetyPausedState(List<SafetyCause> causes) {
        this.causes = List.copyOf(causes);
    }

    @Override
    public SessionStateType getType() {
        return SessionStateType.SAFETY_PAUSED;
    }

    /** Telemetry continues at rest; the clock does not move (D-12). */
    @Override
    public void tick(ExerciseSession session) {
        session.sampleTelemetry(true);
    }

    @Override
    public void confirmResume(ExerciseSession session) {
        session.changeState(new RunningState());
    }

    @Override
    public boolean canConfirmResume() {
        return true;
    }

    @Override
    public void stop(ExerciseSession session) {
        session.changeState(new StoppedState());
    }

    @Override
    public boolean canStop() {
        return true;
    }

    /** @return the causes that opened the safety pause, unmodifiable */
    @Override
    public List<SafetyCause> getSafetyCauses() {
        return causes;
    }
}