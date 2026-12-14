package it.unisa.telerehab.session;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.TelemetryProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Execution of a whole protocol (US-20, D-40): the exercises run one after another, one
 * {@link ExerciseSession} each, in the order and in the {@link ExecutionMode} chosen at start.
 * <p>
 * Like {@link ExerciseSession}, the run has no timer: the Session Monitor calls {@link #tick()}
 * every {@link ExerciseSession#TICK_SECONDS}. When an exercise is Completed the run asks its mode
 * for the rest and for the next exercise (Strategy), then starts a new session. All the sessions
 * share one {@link TelemetryProvider}, created at start with the target profile of the protocol,
 * so the simulator is not reset between exercises (D-10).
 * <p>
 * The run ends after the last exercise of the last cycle, or when the clinician stops the
 * current exercise (US-19). Changes during a session act on the sequence of this run, never on
 * the protocol (D-43).
 */
public final class ProtocolRun {

    static final String EXERCISES_REQUIRED_MESSAGE = "The exercises of the protocol are required.";
    static final String NO_EXERCISES_MESSAGE = "A protocol run needs at least one exercise.";
    static final String PROFILE_REQUIRED_MESSAGE =
            "The target profile of the protocol is required.";
    static final String MODE_REQUIRED_MESSAGE = "The execution mode is required.";
    static final String PROVIDER_FACTORY_REQUIRED_MESSAGE =
            "A telemetry provider factory is required.";
    static final String LISTENER_REQUIRED_MESSAGE = "A session listener is required.";
    static final String ALREADY_STARTED_MESSAGE = "The protocol run has already started.";
    static final String NOT_STARTED_MESSAGE = "The protocol run has not started yet.";
    static final String NOT_IMPLEMENTED_MESSAGE = "Not implemented yet: ";

    private final List<Exercise> sequence;
    private final ClinicalProfile profile;
    private final ExecutionMode mode;
    private final Function<ClinicalProfile, TelemetryProvider> providerFactory;
    private final List<SessionListener> listeners = new ArrayList<>();

    private TelemetryProvider provider;
    private ExerciseSession currentSession;
    /** Position in {@link #sequence} of the current exercise; -1 before start. */
    private int position = -1;
    private int currentCycle = 1;
    private double peakHeartRateBpm;
    private double peakFatigueIndex;
    private int restSecondsLeft;
    /** The exercise that starts when the rest is over. */
    private Exercise afterRest;
    private boolean ended;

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
        this.sequence = new ArrayList<>(List.copyOf(exercises));
        this.profile = Objects.requireNonNull(profile, PROFILE_REQUIRED_MESSAGE);
        this.mode = Objects.requireNonNull(mode, MODE_REQUIRED_MESSAGE);
        this.providerFactory = Objects.requireNonNull(providerFactory,
                PROVIDER_FACTORY_REQUIRED_MESSAGE);
    }

    /** @return the execution mode chosen at start; it cannot change afterwards (US-32) */
    public ExecutionMode getMode() {
        return mode;
    }

    /**
     * Registers a listener that follows every exercise of the run: it is attached to the session
     * of each exercise before that session starts, so it also receives Running.
     *
     * @param listener the observer, not null
     * @throws NullPointerException if {@code listener} is null
     */
    public void addListener(SessionListener listener) {
        listeners.add(Objects.requireNonNull(listener, LISTENER_REQUIRED_MESSAGE));
    }

    /**
     * Creates the telemetry provider with the target profile and starts the first exercise.
     *
     * @throws IllegalStateException if the run has already started
     */
    public void start() {
        if (position >= 0) {
            throw new IllegalStateException(ALREADY_STARTED_MESSAGE);
        }
        provider = providerFactory.apply(profile);
        position = 0;
        startExercise(sequence.get(0));
    }

    /**
     * One step of {@link ExerciseSession#TICK_SECONDS}: during a rest the countdown moves and the
     * next exercise starts at 0; otherwise the current session ticks, and when it is Completed
     * the run moves on. After the end the tick is ignored.
     *
     * @throws IllegalStateException if the run has not started
     */
    public void tick() {
        if (position < 0) {
            throw new IllegalStateException(NOT_STARTED_MESSAGE);
        }
        if (isFinished()) {
            return;
        }
        if (restSecondsLeft > 0) {
            restSecondsLeft -= ExerciseSession.TICK_SECONDS;
            if (restSecondsLeft <= 0) {
                startExercise(afterRest);
            }
            return;
        }
        currentSession.tick();
        if (currentSession.getState() == SessionStateType.COMPLETED) {
            moveOn();
        }
    }

    /** @return the session of the current exercise, empty before start (D-23) */
    public Optional<ExerciseSession> getCurrentSession() {
        return Optional.ofNullable(currentSession);
    }

    /**
     * @return the exercise being executed, as prepared by the mode; during a rest the one just
     *         finished; empty before start and after the end
     */
    public Optional<Exercise> getCurrentExercise() {
        if (currentSession == null || isFinished()) {
            return Optional.empty();
        }
        return Optional.of(currentSession.getCurrentExercise());
    }

    /**
     * @return the exercise after the current one, also across cycles; empty on the last one: the
     *         monitor shows "-" (US-21)
     */
    public Optional<Exercise> getNextExercise() {
        if (position < 0 || isFinished()) {
            return Optional.empty();
        }
        if (restSecondsLeft > 0) {
            return Optional.of(afterRest);
        }
        if (position + 1 < sequence.size()) {
            return Optional.of(sequence.get(position + 1));
        }
        if (currentCycle < getTotalCycles()) {
            return Optional.of(sequence.get(0));
        }
        return Optional.empty();
    }

    /** @return the exercises of this cycle not started yet, in order, the current one excluded */
    public List<Exercise> getUpcomingExercises() {
        if (isFinished()) {
            return List.of();
        }
        return List.copyOf(sequence.subList(firstNotStarted(), sequence.size()));
    }

    /** @return true when the last exercise of the last cycle has ended or was stopped */
    public boolean isFinished() {
        return ended || (currentSession != null
                && currentSession.getState() == SessionStateType.STOPPED);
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

    /** @return the cycle being executed, from 1 to {@link #getTotalCycles()} (US-36) */
    public int getCurrentCycle() {
        return currentCycle;
    }

    /** @return how many cycles the run executes: 1, or N in Circuit mode (US-35) */
    public int getTotalCycles() {
        return mode.getCycles();
    }

    /** @return the seconds left of the current rest, 0 when not resting (Adaptive mode, A-19) */
    public int getRestSecondsLeft() {
        return restSecondsLeft;
    }

    /** During a rest the exercise at {@link #position} has not started yet. */
    private int firstNotStarted() {
        return restSecondsLeft > 0 ? position : position + 1;
    }

    /** A new session for the exercise, on the shared provider, with every listener attached. */
    private void startExercise(Exercise exercise) {
        peakHeartRateBpm = 0;
        peakFatigueIndex = 0;
        currentSession = new ExerciseSession(chosenProfile -> provider);
        listeners.forEach(currentSession::addListener);
        currentSession.addListener(new SessionListener() {
            @Override
            public void onSample(TelemetrySample sample) {
                peakHeartRateBpm = Math.max(peakHeartRateBpm, sample.getHeartRateBpm());
                peakFatigueIndex = Math.max(peakFatigueIndex, sample.getFatigueIndex());
            }
        });
        currentSession.start(exercise, profile);
    }

    /** After a Completed exercise: the end, or the rest and the next exercise from the mode. */
    private void moveOn() {
        if (position + 1 < sequence.size()) {
            position++;
        } else if (currentCycle < getTotalCycles()) {
            currentCycle++;
            position = 0;
        } else {
            ended = true;
            return;
        }
        ExerciseResult previous = new ExerciseResult(currentSession.getCurrentExercise(),
                peakHeartRateBpm, peakFatigueIndex);
        Exercise next = mode.prepareNext(sequence.get(position), previous);
        restSecondsLeft = mode.getRestSecondsAfter(previous);
        if (restSecondsLeft > 0) {
            afterRest = next;
        } else {
            startExercise(next);
        }
    }

    private static UnsupportedOperationException notImplemented(String what) {
        return new UnsupportedOperationException(NOT_IMPLEMENTED_MESSAGE + what);
    }
}
