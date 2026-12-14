package it.unisa.telerehab.session;

import edu.unisa.medsim.ClinicalProfile;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.TelemetryProvider;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Execution of a whole protocol (US-20, D-40): the exercises run one after another, one
 * {@link ExerciseSession} each, in the order and in the {@link ExecutionMode} chosen at start.
 * <p>
 * <b>D-22: compilable stub, pushed on day 1</b> so that the other areas can write their code
 * against it: Adaptive mode (A-18..A-21), the session buttons of the Protocols tab (C-35..C-40).
 * The queries give neutral answers (nothing current, nothing upcoming, every action not allowed)
 * and the actions are not implemented yet; each method names the task that implements it.
 * <p>
 * Changes during a session act on the sequence of this run, never on the protocol (D-43).
 */
public final class ProtocolRun {

    static final String EXERCISES_REQUIRED_MESSAGE = "The exercises of the protocol are required.";
    static final String NO_EXERCISES_MESSAGE = "A protocol run needs at least one exercise.";
    static final String PROFILE_REQUIRED_MESSAGE =
            "The target profile of the protocol is required.";
    static final String MODE_REQUIRED_MESSAGE = "The execution mode is required.";
    static final String PROVIDER_FACTORY_REQUIRED_MESSAGE =
            "A telemetry provider factory is required.";
    static final String NOT_IMPLEMENTED_MESSAGE = "Not implemented yet: ";

    private final List<Exercise> exercises;
    private final ClinicalProfile profile;
    private final ExecutionMode mode;
    private final Function<ClinicalProfile, TelemetryProvider> providerFactory;

    /**
     * @param exercises       the effective exercises of the protocol, in order; not empty
     * @param profile         the target profile of the protocol (US-20), not null
     * @param mode            the execution mode chosen in the Start dialog (US-32), not null
     * @param providerFactory builds the telemetry provider once for the whole run, so the
     *                        simulator is not reset between exercises (D-10); not null
     * @throws NullPointerException     if an argument or an exercise is null
     * @throws IllegalArgumentException if {@code exercises} is empty (Start is disabled for an
     *                                  empty protocol)
     */
    public ProtocolRun(List<Exercise> exercises, ClinicalProfile profile, ExecutionMode mode,
            Function<ClinicalProfile, TelemetryProvider> providerFactory) {
        Objects.requireNonNull(exercises, EXERCISES_REQUIRED_MESSAGE);
        if (exercises.isEmpty()) {
            throw new IllegalArgumentException(NO_EXERCISES_MESSAGE);
        }
        this.exercises = List.copyOf(exercises);
        this.profile = Objects.requireNonNull(profile, PROFILE_REQUIRED_MESSAGE);
        this.mode = Objects.requireNonNull(mode, MODE_REQUIRED_MESSAGE);
        this.providerFactory = Objects.requireNonNull(providerFactory,
                PROVIDER_FACTORY_REQUIRED_MESSAGE);
    }

    /** @return the execution mode chosen at start; it cannot change afterwards (US-32) */
    public ExecutionMode getMode() {
        return mode;
    }

    /** Registers a listener that follows every exercise of the run (D-23). */
    public void addListener(SessionListener listener) {
        throw notImplemented("addListener (D-23)");
    }

    /** Starts the first exercise (D-23). */
    public void start() {
        throw notImplemented("start (D-23)");
    }

    /** Moves the run on by one tick: the current exercise, a rest, or the next exercise (D-23). */
    public void tick() {
        throw notImplemented("tick (D-23)");
    }

    /** @return the session of the current exercise, empty before start (D-23) */
    public Optional<ExerciseSession> getCurrentSession() {
        return Optional.empty();
    }

    /** @return the exercise being executed, empty before start and after the end (D-23) */
    public Optional<Exercise> getCurrentExercise() {
        return Optional.empty();
    }

    /**
     * @return the exercise after the current one, empty on the last one: the monitor shows "-"
     *         (US-21, D-25)
     */
    public Optional<Exercise> getNextExercise() {
        return Optional.empty();
    }

    /** @return the exercises not started yet, in order, the current one excluded (D-23) */
    public List<Exercise> getUpcomingExercises() {
        return List.of();
    }

    /** @return true when the last exercise of the last cycle has ended or was stopped (D-23) */
    public boolean isFinished() {
        return false;
    }

    /**
     * @return true if Skip is allowed: not on a single exercise, not on the last one (US-18,
     *         D-08, D-26)
     */
    public boolean canSkip() {
        return false;
    }

    /** Ends the current exercise and moves to the next one (US-18, D-26). */
    public void skip() {
        throw notImplemented("skip (D-26)");
    }

    /** Appends an exercise at the end of the remaining sequence (US-22, D-11, D-30). */
    public void addExercise(Exercise exercise) {
        throw notImplemented("addExercise (D-30)");
    }

    /** @return true if the upcoming exercise at this position can be removed (US-23, D-30) */
    public boolean canRemoveUpcoming(int position) {
        return false;
    }

    /**
     * Removes an upcoming exercise, never the current one (US-23, D-30).
     *
     * @param position as in {@link #getUpcomingExercises()}
     */
    public void removeUpcoming(int position) {
        throw notImplemented("removeUpcoming (D-30)");
    }

    /** @return the cycle being executed, from 1 to {@link #getTotalCycles()} (US-36, D-29) */
    public int getCurrentCycle() {
        return 1;
    }

    /** @return how many cycles the run executes: 1, or N in Circuit mode (US-35, D-28) */
    public int getTotalCycles() {
        return mode.getCycles();
    }

    /** @return the seconds left of the current rest, 0 when not resting (Adaptive mode, A-19) */
    public int getRestSecondsLeft() {
        return 0;
    }

    private static UnsupportedOperationException notImplemented(String what) {
        return new UnsupportedOperationException(NOT_IMPLEMENTED_MESSAGE + what);
    }
}
