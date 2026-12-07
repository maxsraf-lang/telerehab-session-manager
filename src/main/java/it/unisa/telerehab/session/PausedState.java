package it.unisa.telerehab.session;

/**
 * The clinician has paused the session (US-16, D-16): clock and telemetry are frozen, because
 * {@code tick} keeps the default behaviour and is ignored. {@code resume} goes back to Running
 * (US-17, D-18): the clock is kept by the session, so it continues from the paused value.
 */
final class PausedState implements SessionState {

    @Override
    public SessionStateType getType() {
        return SessionStateType.PAUSED;
    }

    @Override
    public void resume(ExerciseSession session) {
        session.changeState(new RunningState());
    }

    @Override
    public boolean canResume() {
        return true;
    }
}
