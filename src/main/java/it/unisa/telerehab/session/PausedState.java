package it.unisa.telerehab.session;

/**
 * The clinician has paused the session (US-16, D-16): clock and telemetry are frozen, because
 * {@code tick} keeps the default behaviour and is ignored. Resume comes with D-18.
 */
final class PausedState implements SessionState {

    @Override
    public SessionStateType getType() {
        return SessionStateType.PAUSED;
    }
}
