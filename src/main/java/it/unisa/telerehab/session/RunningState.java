package it.unisa.telerehab.session;

/**
 * The exercise is in progress (D-12, D-16): every tick gives a sample and moves the clock;
 * at the end of the exercise the session is Completed. {@code pause} goes to Paused, and it is
 * allowed only here (D-17); {@code stop} goes to Stopped (D-19).
 */
final class RunningState implements SessionState {

    @Override
    public SessionStateType getType() {
        return SessionStateType.RUNNING;
    }

    @Override
    public void tick(ExerciseSession session) {
        session.sampleTelemetry(false);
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
}
