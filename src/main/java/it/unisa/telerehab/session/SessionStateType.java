package it.unisa.telerehab.session;

/**
 * States of an exercise session, as seen by the listeners and the UI (US-14..US-19, US-24..US-26).
 * <p>
 * Agreed in D-11. The behaviour of each state is in the {@code SessionState} classes (D-16);
 * this enum only names the state, so listeners do not depend on those classes.
 * {@link #toString()} returns the display name, as {@code AnatomicalDistrict} does.
 */
public enum SessionStateType {
    IDLE("Idle"),
    RUNNING("Running"),
    PAUSED("Paused"),
    SAFETY_PAUSED("Safety-Paused"),
    COMPLETED("Completed"),
    STOPPED("Stopped");

    private final String displayName;

    SessionStateType(String displayName) {
        this.displayName = displayName;
    }

    /**
     * @return the name shown in the Session Monitor, for example "Safety-Paused"
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return true for Completed and Stopped: the session is over and no action is allowed
     *         (the Session Monitor stops ticking, a new session can start)
     */
    public boolean isFinished() {
        return this == COMPLETED || this == STOPPED;
    }

    /**
     * @return the display name, see {@link #getDisplayName()}
     */
    @Override
    public String toString() {
        return displayName;
    }
}
