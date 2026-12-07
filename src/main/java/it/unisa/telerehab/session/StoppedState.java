package it.unisa.telerehab.session;

/**
 * The clinician has stopped the session before its end (US-19, D-19). Final state like
 * Completed: every action is rejected and {@code tick} is ignored, so the defaults are enough.
 */
final class StoppedState implements SessionState {

    @Override
    public SessionStateType getType() {
        return SessionStateType.STOPPED;
    }
}
