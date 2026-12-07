package it.unisa.telerehab.session;

import java.util.List;

/**
 * The exercise is in progress (D-12, D-16): every tick gives a sample and moves the clock;
 * at the end of the exercise the session is Completed. {@code pause} goes to Paused, and it is
 * allowed only here (D-17); {@code stop} goes to Stopped (D-19).
 * <p>
 * {@code safetyPause} is accepted only here and goes to Safety-Paused with the causes (A-14).
 */
final class RunningState implements SessionState {

    @Override
    public SessionStateType getType() {
        return SessionStateType.RUNNING;
    }

    /**
     * Sample, then clock, then end of the exercise. The sample reaches the SafetyMonitor, which
     * may move the session to Safety-Paused during this tick: in that case the tick stops there,
     * so the clock stays frozen and the safety pause is not replaced by Completed (A-14).
     */
    @Override
    public void tick(ExerciseSession session) {
        session.sampleTelemetry(false);
        if (session.getState() != SessionStateType.RUNNING) {
            return;
        }
        session.advanceClock();
        if (session.isExerciseOver()) {
            session.changeState(new CompletedState());
        }
    }

    @Override
    public void pause(ExerciseSession session) {
        session.changeState(new PausedState());
    }

    @Override
    public boolean canPause() {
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

    @Override
    public void safetyPause(ExerciseSession session, List<SafetyCause> causes) {
        session.changeState(new SafetyPausedState(causes));
    }
}