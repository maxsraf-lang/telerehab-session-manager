package it.unisa.telerehab.session;

import edu.unisa.medsim.TelemetrySample;

/**
 * Observer of an exercise session (agreed in D-11).
 * <p>
 * The session calls these methods; it never calls the UI directly, so the session can be tested
 * without JavaFX. Listeners: the Session Monitor (D-14), the {@code SafetyMonitor} (A-12),
 * {@code SessionHistory} (C-18) and the Protocols tab (C-17).
 * <p>
 * Every method is {@code default} and does nothing, so a listener implements only the methods it
 * needs (for example only {@link #onStateChanged}). Always write {@code @Override} on them: a
 * misspelt name is then a compile error instead of a method that is never called.
 * The current exercise is read from the session; {@code onExerciseChanged} comes in Sprint 3
 * with whole protocols (D-34).
 */
public interface SessionListener {

    /**
     * A new telemetry sample, every {@code ExerciseSession.TICK_SECONDS} while the session runs
     * (and while it is Safety-Paused, with the patient resting, D-12).
     *
     * @param sample the new sample, never null
     */
    default void onSample(TelemetrySample sample) {
    }

    /**
     * The session has entered a new state.
     *
     * @param state the new state, never null
     */
    default void onStateChanged(SessionStateType state) {
    }

    /**
     * Elapsed and remaining time of the current exercise, in seconds (D-07, US-15).
     *
     * @param elapsedSeconds   seconds done, from 0
     * @param remainingSeconds seconds left, down to 0
     */
    default void onTimeChanged(int elapsedSeconds, int remainingSeconds) {
    }
}
