package it.unisa.telerehab.session;

/** The exercise has reached its duration (D-12, D-16): a final state, every action is refused. */
final class CompletedState implements SessionState {

    @Override
    public SessionStateType getType() {
        return SessionStateType.COMPLETED;
    }
}
