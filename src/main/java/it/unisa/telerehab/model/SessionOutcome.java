package it.unisa.telerehab.model;

/**
 * How a session ended, as recorded in the session history (US-19, D-09, C-18).
 * <p>
 * It is a model type and not {@code SessionStateType}: the model (layer 3) must not depend on the
 * {@code session} package (layer 2), and a finished session has only these two outcomes.
 */
public enum SessionOutcome {

    /** The exercise reached its end (US-14). Counted by the dashboard. */
    COMPLETED("Completed"),
    /** The clinician stopped the session early (US-19). Excluded from the dashboard (D-09). */
    STOPPED("Stopped");

    private final String displayName;

    SessionOutcome(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}