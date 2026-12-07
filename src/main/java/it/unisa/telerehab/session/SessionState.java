package it.unisa.telerehab.session;

import java.util.List;

import edu.unisa.medsim.ClinicalProfile;
import it.unisa.telerehab.model.Exercise;

/**
 * One state of an {@link ExerciseSession} (State pattern, D-16).
 * <p>
 * The session keeps its current state and delegates every action to it, so it has no
 * {@code switch} on the state: each state class says what is allowed in that state.
 * Every method receives the session it acts on.
 * <p>
 * The default methods give the common behaviour, so a state overrides only what it allows:
 * an action that is not allowed throws {@link IllegalStateException}; {@code tick} and
 * {@code safetyPause} are ignored (the Session Monitor ticks in every state, and the
 * {@code SafetyMonitor} may report a cause in any state).
 */
public interface SessionState {

    /** Start of the message of a not allowed action, followed by the action and the state. */
    String NOT_ALLOWED_MESSAGE = "Action not allowed in this state: ";

    /** @return the type of this state, shown by the UI and sent to the listeners */
    SessionStateType getType();

    /** Starts the exercise; allowed only in Idle. */
    default void start(ExerciseSession session, Exercise exercise, ClinicalProfile profile) {
        throw notAllowed("start");
    }

    /** Pauses the session; allowed only in Running (US-16). */
    default void pause(ExerciseSession session) {
        throw notAllowed("pause");
    }

    /**
     * @return true if {@link #pause} is allowed in this state; the Session Monitor enables its
     *         Pause button with it (D-17). A state that overrides {@code pause} overrides this too.
     */
    default boolean canPause() {
        return false;
    }

    /** Resumes after a pause; allowed only in Paused (US-17, D-18). */
    default void resume(ExerciseSession session) {
        throw notAllowed("resume");
    }

    /**
     * @return true if {@link #resume} is allowed in this state; the Session Monitor enables its
     *         Resume button with it (D-18). A state that overrides {@code resume} overrides this too.
     */
    default boolean canResume() {
        return false;
    }

    /** Resumes after a safety pause, confirmed by the clinician (US-26, A-16). */
    default void confirmResume(ExerciseSession session) {
        throw notAllowed("confirmResume");
    }

    /**
     * @return true if {@link #confirmResume} is allowed in this state; the Session Monitor enables
     *         its Resume button with {@code canResume() || canConfirmResume()} and, in this case,
     *         asks for confirmation first (US-26, A-16). A state that overrides
     *         {@code confirmResume} overrides this too.
     */
    default boolean canConfirmResume() {
        return false;
    }

    /** Stops the session; allowed in Running, Paused and Safety-Paused (US-19, D-19). */
    default void stop(ExerciseSession session) {
        throw notAllowed("stop");
    }

    /**
     * @return true if {@link #stop} is allowed in this state; the Session Monitor enables its
     *         Stop button with it (D-19). A state that overrides {@code stop} overrides this too.
     */
    default boolean canStop() {
        return false;
    }

    /** One step of {@code ExerciseSession.TICK_SECONDS}; ignored unless a state overrides it. */
    default void tick(ExerciseSession session) {
    }

    /** A safety cause reported by the {@code SafetyMonitor}; ignored unless Running (A-14). */
    default void safetyPause(ExerciseSession session, List<SafetyCause> causes) {
    }
    
    /**
     * @return the causes of the current safety pause, shown by the alert (A-15); empty in every
     *         state except Safety-Paused
     */
    default List<SafetyCause> getSafetyCauses() {
        return List.of();
    }

    private IllegalStateException notAllowed(String action) {
        return new IllegalStateException(NOT_ALLOWED_MESSAGE + action + " in " + getType());
    }
}
