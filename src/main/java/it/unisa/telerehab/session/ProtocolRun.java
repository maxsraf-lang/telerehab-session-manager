package it.unisa.telerehab.session;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.TelemetryProvider;
import java.util.ArrayList;
import java.util.Collections;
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
 * The listeners of the run follow it as one session (D-24): they receive the samples, the time
 * and the states of every exercise, except the end of an exercise after which the run goes on
 * (Completed with a next exercise, Stopped by a Skip). So the Session Monitor, the history and
 * the Protocols tab see Running once and Completed or Stopped only at the end of the run.
 * Listeners that need the session itself, such as the {@code SafetyMonitor}, are built again
 * for each exercise ({@link #addPerSessionListener}).
 * <p>
 * The run ends after the last exercise of the last cycle, or when the clinician stops the
 * current exercise (US-19).
 * <p>
 * The clinician can skip the current exercise (US-18, D-08): it is stopped and the next one
 * starts at once, without a rest. Skip is not allowed on the last exercise, during a rest or in
 * Safety-Paused, so a skip never avoids the confirmation required after a safety pause (US-26).
 * <p>
 * During the run the clinician can append an exercise at the end of the remaining sequence
 * (US-22, D-11) and remove an exercise not started yet (US-23). These changes act on the
 * sequence of this run, a copy made at creation, never on the protocol (D-43). In Circuit mode
 * the changed sequence is also the one of the next cycles.
 * <p>
 * C-37 (US-54): a run created with {@link #inBlocks} knows which exercises come from the same
 * module of the protocol (one block per item of the protocol). Skip module jumps to the first
 * exercise after the module, with the same rules as Skip. An added exercise is a block of its own.
 * C-39/C-40 (US-57, US-58): an exercise not started yet can be moved one place up or down; a
 * module whose exercises are no longer next to each other is skipped only up to the first
 * exercise of another block.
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
    static final String LISTENER_FACTORY_REQUIRED_MESSAGE =
            "A per-session listener factory is required.";
    static final String ALREADY_STARTED_MESSAGE = "The protocol run has already started.";
    static final String NOT_STARTED_MESSAGE = "The protocol run has not started yet.";
    static final String EXERCISE_REQUIRED_MESSAGE = "The exercise to add is required.";
    static final String CANNOT_ADD_MESSAGE =
            "An exercise can be added only while the protocol is running.";
    static final String NOT_REMOVABLE_MESSAGE = "No upcoming exercise to remove at position ";
    static final String CANNOT_SKIP_MESSAGE = "The current exercise cannot be skipped now.";
    static final String CANNOT_SKIP_MODULE_MESSAGE = "The current module cannot be skipped now.";
    static final String NOT_MOVABLE_MESSAGE = "No upcoming exercise to move at position ";
    static final String CANNOT_STOP_MESSAGE = "The protocol run cannot be stopped now.";
    /** The patient does not work during a rest: the simulator gets no intensity. */
    static final int REST_INTENSITY = 0;

    private final List<Exercise> sequence;
    /**
     * Block of each exercise of {@link #sequence}, at the same positions: the exercises of one
     * module of the protocol share their block (C-37).
     */
    private final List<Integer> blockOf = new ArrayList<>();
    /** Block given to the next added exercise. */
    private int nextBlock;
    private final ClinicalProfile profile;
    private final ExecutionMode mode;
    private final Function<ClinicalProfile, TelemetryProvider> providerFactory;
    private final List<SessionListener> listeners = new ArrayList<>();
    private final List<Function<ExerciseSession, SessionListener>> perSessionListeners =
            new ArrayList<>();
    /** Attached to every session: keeps the peaks and passes the events on to the listeners. */
    private final SessionListener relay = new Relay();

    private TelemetryProvider provider;
    private ExerciseSession currentSession;
    /** Position in {@link #sequence} of the current exercise; -1 before start. */
    private int position = -1;
    private int currentCycle = 1;
    private double peakHeartRateBpm;
    private double peakFatigueIndex;
    private int restSecondsLeft;
    /** The exercise just finished, given to the mode when the next one starts. */
    private ExerciseResult previous;
    /** True while {@link #skip()} stops the current exercise, so the run does not end. */
    /**
     * The current exercise as written in the protocol, before the mode prepared it (A-21): the
     * monitor compares it with the executed one to show a reduction (US-34).
     */
    private Exercise plannedCurrent;
    private boolean skipping;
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
        for (int index = 0; index < sequence.size(); index++) {
            blockOf.add(index); // without blocks, every exercise is a block of its own
        }
        nextBlock = sequence.size();
        this.profile = Objects.requireNonNull(profile, PROFILE_REQUIRED_MESSAGE);
        this.mode = Objects.requireNonNull(mode, MODE_REQUIRED_MESSAGE);
        this.providerFactory = Objects.requireNonNull(providerFactory,
                PROVIDER_FACTORY_REQUIRED_MESSAGE);
    }

    /**
     * Creates a run that knows the modules of the protocol (C-37, US-54): one block for each item
     * of the protocol, in order, with its effective exercises (one for an exercise, all of them
     * for a module). An empty block, such as an exercise no longer in the catalog, is ignored.
     *
     * @param blocks          the effective exercises of each item of the protocol, in order
     * @param profile         the target profile of the protocol (US-20), not null
     * @param mode            the execution mode chosen in the Start dialog (US-32), not null
     * @param providerFactory builds the telemetry provider once for the whole run (D-10)
     * @return the run, not started
     * @throws NullPointerException     if an argument, a block or an exercise is null
     * @throws IllegalArgumentException if the blocks contain no exercise
     */
    public static ProtocolRun inBlocks(List<List<Exercise>> blocks, ClinicalProfile profile,
            ExecutionMode mode, Function<ClinicalProfile, TelemetryProvider> providerFactory) {
        Objects.requireNonNull(blocks, EXERCISES_REQUIRED_MESSAGE);
        List<Exercise> exercises = new ArrayList<>();
        blocks.forEach(block -> exercises.addAll(
                Objects.requireNonNull(block, EXERCISES_REQUIRED_MESSAGE)));
        ProtocolRun run = new ProtocolRun(exercises, profile, mode, providerFactory);
        run.blockOf.clear();
        for (int block = 0; block < blocks.size(); block++) {
            run.blockOf.addAll(Collections.nCopies(blocks.get(block).size(), block));
        }
        run.nextBlock = blocks.size();
        return run;
    }

    /** @return the execution mode chosen at start; it cannot change afterwards (US-32) */
    public ExecutionMode getMode() {
        return mode;
    }

    /**
     * Registers a listener that follows the whole run as one session (see the class comment). It
     * can be added before or after {@link #start()}.
     *
     * @param listener the observer, not null
     * @throws NullPointerException if {@code listener} is null
     */
    public void addListener(SessionListener listener) {
        listeners.add(Objects.requireNonNull(listener, LISTENER_REQUIRED_MESSAGE));
    }

    /**
     * Registers a factory that builds one new listener for the session of each exercise, before
     * that session starts (the {@code SafetyMonitor} calls back {@code safetyPause} on it).
     *
     * @param factory builds the listener from the new session, not null
     * @throws NullPointerException if {@code factory} is null
     */
    public void addPerSessionListener(Function<ExerciseSession, SessionListener> factory) {
        perSessionListeners.add(Objects.requireNonNull(factory,
                LISTENER_FACTORY_REQUIRED_MESSAGE));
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
        plannedCurrent = sequence.get(0);
        startExercise(plannedCurrent);
    }

    /**
     * One step of {@link ExerciseSession#TICK_SECONDS}: during a rest the patient recovers (the
     * telemetry continues at rest, as in Safety-Paused, D-12), the countdown moves and the next
     * exercise starts at 0; otherwise the current session ticks, and when it is Completed the run
     * moves on. After the end the tick is ignored.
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
            sampleAtRest();
            restSecondsLeft -= ExerciseSession.TICK_SECONDS;
            if (restSecondsLeft <= 0) {
                startPlanned();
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
     * @return the current exercise as written in the protocol, before the mode prepared it: the
     *         same as {@link #getCurrentExercise()} unless the mode changed it, for example the
     *         Adaptive mode reduced it (US-34, A-21); during a rest the one just finished; empty
     *         before start and after the end
     */
    public Optional<Exercise> getPlannedCurrentExercise() {
        if (currentSession == null || isFinished()) {
            return Optional.empty();
        }
        return Optional.of(plannedCurrent);
    }

    /**
     * @return the exercise after the current one, also across cycles; empty on the last one: the
     *         monitor shows "-" (US-21)
     */
    public Optional<Exercise> getNextExercise() {
        if (position < 0 || isFinished()) {
            return Optional.empty();
        }
        int candidate = firstNotStarted();
        if (candidate < sequence.size()) {
            return Optional.of(sequence.get(candidate));
        }
        if (hasAnotherCycle()) {
            return Optional.of(sequence.get(0));
        }
        return Optional.empty();
    }

    /** @return the exercises of this cycle not started yet, in order, the current one excluded */
    public List<Exercise> getUpcomingExercises() {
        if (isFinished()) {
            return List.of();
        }
        int from = Math.min(firstNotStarted(), sequence.size());
        return List.copyOf(sequence.subList(from, sequence.size()));
    }

    /** @return true when the last exercise of the last cycle has ended or was stopped */
    public boolean isFinished() {
        return ended || (currentSession != null
                && currentSession.getState() == SessionStateType.STOPPED);
    }

    /**
     * @return true if Skip is allowed (US-18, D-08): the current exercise is Running or Paused,
     *         there is a next exercise (not on the last one, not on a protocol of one exercise)
     *         and the run is not resting
     */
    public boolean canSkip() {
        return canLeaveCurrent() && getNextExercise().isPresent();
    }

    /**
     * Stops the current exercise and starts the next one at once, without a rest (US-18). The
     * mode still receives the result of the skipped exercise and prepares the next one.
     *
     * @throws IllegalStateException if Skip is not allowed now ({@link #canSkip()})
     */
    public void skip() {
        if (!canSkip()) {
            throw new IllegalStateException(CANNOT_SKIP_MESSAGE);
        }
        skipTo(position + 1); // there is a next exercise: checked by canSkip()
    }

    /**
     * @return true if Skip module is allowed (US-54, C-37): the current exercise belongs to a
     *         module of more than one exercise, an exercise follows the module (in this cycle or
     *         the next) and, as for Skip, the run is not resting and the exercise is Running or
     *         Paused, never Safety-Paused (US-26)
     */
    public boolean canSkipModule() {
        if (!canLeaveCurrent()) {
            return false;
        }
        int afterModule = endOfCurrentBlock();
        boolean inModule = afterModule - startOfCurrentBlock() > 1;
        return inModule && (afterModule < sequence.size() || hasAnotherCycle());
    }

    /**
     * Stops the current exercise and starts at once the first exercise after its module, without
     * a rest (US-54). The mode receives the result of the stopped exercise, as for Skip.
     *
     * @throws IllegalStateException if Skip module is not allowed now ({@link #canSkipModule()})
     */
    public void skipModule() {
        if (!canSkipModule()) {
            throw new IllegalStateException(CANNOT_SKIP_MODULE_MESSAGE);
        }
        skipTo(endOfCurrentBlock());
    }

    /** @return true if an exercise can be added now: the run has started and not ended (US-22) */
    public boolean canAddExercise() {
        return isInProgress();
    }

    /**
     * Appends an exercise at the end of the remaining sequence (US-22, D-11); the protocol does
     * not change (D-43).
     *
     * @param exercise the effective exercise to add, not null
     * @throws NullPointerException  if {@code exercise} is null
     * @throws IllegalStateException if the run has not started or has ended
     */
    public void addExercise(Exercise exercise) {
        Objects.requireNonNull(exercise, EXERCISE_REQUIRED_MESSAGE);
        if (!canAddExercise()) {
            throw new IllegalStateException(CANNOT_ADD_MESSAGE);
        }
        sequence.add(exercise);
        blockOf.add(nextBlock++); // never part of a module (C-37)
    }

    /**
     * @param position as in {@link #getUpcomingExercises()}
     * @return true if there is an exercise not started yet at this position (US-23): never the
     *         current one, never a completed one
     */
    public boolean canRemoveUpcoming(int position) {
        return isInProgress() && position >= 0
                && position < getUpcomingExercises().size();
    }

    /**
     * Removes an exercise not started yet (US-23); the protocol does not change (D-43).
     *
     * @param position as in {@link #getUpcomingExercises()}
     * @throws IllegalArgumentException if there is no upcoming exercise at {@code position}
     */
    public void removeUpcoming(int position) {
        if (!canRemoveUpcoming(position)) {
            throw new IllegalArgumentException(NOT_REMOVABLE_MESSAGE + position);
        }
        int index = firstNotStarted() + position;
        sequence.remove(index);
        blockOf.remove(index);
    }

    /**
     * @param upcomingPosition as in {@link #getUpcomingExercises()}
     * @return true if that exercise can go one place up (US-57): it is not started yet and is not
     *         the first upcoming one, which would pass the current exercise
     */
    public boolean canMoveUpcomingUp(int upcomingPosition) {
        return canRemoveUpcoming(upcomingPosition) && upcomingPosition > 0;
    }

    /**
     * @param upcomingPosition as in {@link #getUpcomingExercises()}
     * @return true if that exercise can go one place down (US-58): it is not started yet and is
     *         not the last one
     */
    public boolean canMoveUpcomingDown(int upcomingPosition) {
        return canRemoveUpcoming(upcomingPosition)
                && upcomingPosition < getUpcomingExercises().size() - 1;
    }

    /**
     * Swaps an exercise not started yet with the one before it (US-57); the protocol does not
     * change (D-43).
     *
     * @param upcomingPosition as in {@link #getUpcomingExercises()}
     * @throws IllegalArgumentException if it cannot move up ({@link #canMoveUpcomingUp})
     */
    public void moveUpcomingUp(int upcomingPosition) {
        if (!canMoveUpcomingUp(upcomingPosition)) {
            throw new IllegalArgumentException(NOT_MOVABLE_MESSAGE + upcomingPosition);
        }
        swapWithNext(firstNotStarted() + upcomingPosition - 1);
    }

    /**
     * Swaps an exercise not started yet with the one after it (US-58); the protocol does not
     * change (D-43).
     *
     * @param upcomingPosition as in {@link #getUpcomingExercises()}
     * @throws IllegalArgumentException if it cannot move down ({@link #canMoveUpcomingDown})
     */
    public void moveUpcomingDown(int upcomingPosition) {
        if (!canMoveUpcomingDown(upcomingPosition)) {
            throw new IllegalArgumentException(NOT_MOVABLE_MESSAGE + upcomingPosition);
        }
        swapWithNext(firstNotStarted() + upcomingPosition);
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
    
    /**
     * @return true if the clinician can stop the whole run now (A-19): during a rest, or when the
     *         current exercise can be stopped (D-19); false before start and after the end
     */
    public boolean canStop() {
        return isInProgress() && (restSecondsLeft > 0 || currentSession.canStop());
    }

    /**
     * Stops the whole run, also during a rest (A-19): the clinician can always end the protocol.
     * During an exercise its session is stopped; during a rest the exercise just finished is
     * already Completed, so the run ends here and tells the listeners itself that it was
     * stopped, as the session would (history, lock of the editing, D-43).
     *
     * @throws IllegalStateException if the run cannot be stopped now ({@link #canStop()})
     */
    public void stop() {
        if (!canStop()) {
            throw new IllegalStateException(CANNOT_STOP_MESSAGE);
        }
        if (restSecondsLeft <= 0) {
            currentSession.stop(); // the relay passes Stopped on to the listeners
            return;
        }
        restSecondsLeft = 0;
        ended = true;
        listeners.forEach(listener -> listener.onStateChanged(SessionStateType.STOPPED));
    }
    
    /**
     * @return true if the current exercise can be left for another one (Skip, Skip module): the
     *         run is in progress and not resting, the exercise is Running or Paused (D-08)
     */
    private boolean canLeaveCurrent() {
        if (!isInProgress() || restSecondsLeft > 0) {
            return false;
        }
        SessionStateType state = currentSession.getState();
        return state == SessionStateType.RUNNING || state == SessionStateType.PAUSED;
    }

    /**
     * Stops the current exercise without ending the run and starts the one at {@code index}
     * (or the first of the next cycle), without a rest.
     */
    private void skipTo(int index) {
        skipping = true;
        currentSession.stop();
        skipping = false;
        previous = resultOfCurrent();
        goTo(index); // there is an exercise there: checked by the caller
        startPlanned();
    }

    /** @return the index of the first exercise of the current block, next to each other */
    private int startOfCurrentBlock() {
        int start = position;
        while (start > 0 && blockOf.get(start - 1).equals(blockOf.get(position))) {
            start--;
        }
        return start;
    }

    /** @return the index just after the last exercise of the current block, next to each other */
    private int endOfCurrentBlock() {
        int end = position + 1;
        while (end < sequence.size() && blockOf.get(end).equals(blockOf.get(position))) {
            end++;
        }
        return end;
    }

    /** Swaps the exercise at {@code index} with the next one, with their blocks (C-39, C-40). */
    private void swapWithNext(int index) {
        Collections.swap(sequence, index, index + 1);
        Collections.swap(blockOf, index, index + 1);
    }

    /** @return true if the run has started and has not ended */
    private boolean isInProgress() {
        return position >= 0 && !isFinished();
    }

    /** @return the index in {@link #sequence} of the first exercise not started yet */
    private int firstNotStarted() {
        return restSecondsLeft > 0 ? position : position + 1;
    }

    /** A new session for the exercise, on the shared provider, with every listener attached. */
    private void startExercise(Exercise exercise) {
        peakHeartRateBpm = 0;
        peakFatigueIndex = 0;
        ExerciseSession session = new ExerciseSession(chosenProfile -> provider);
        session.addListener(relay);
        perSessionListeners.forEach(factory -> session.addListener(factory.apply(session)));
        currentSession = session;
        session.start(exercise, profile);
    }

    /** @return true if another exercise follows the current one, in this cycle or the next */
    private boolean hasExerciseAfterCurrent() {
        return position + 1 < sequence.size() || hasAnotherCycle();
    }

    /** After a Completed exercise: the end, or the rest from the mode and the next exercise. */
     /**
     * One sample of the rest between two exercises (A-19, US-33): the simulator is asked with
     * {@code resting = true}, so heart rate and fatigue go down, and the listeners (the monitor)
     * show them. No session is running, so the run sends the sample itself.
     */
    private void sampleAtRest() {
        TelemetrySample sample = provider.next(ExerciseSession.TICK_SECONDS, REST_INTENSITY, true);
        listeners.forEach(listener -> listener.onSample(sample));
    }
    
    private void moveOn() {
        previous = resultOfCurrent();
        if (!goTo(position + 1)) {
            ended = true;
            return;
        }
        restSecondsLeft = mode.getRestSecondsAfter(previous);
        if (restSecondsLeft <= 0) {
            startPlanned();
        }
    }

    /** @return the current exercise with the peaks measured while it ran, for the mode */
    private ExerciseResult resultOfCurrent() {
        return new ExerciseResult(currentSession.getCurrentExercise(), peakHeartRateBpm,
                peakFatigueIndex);
    }

    /**
     * Starts the exercise at {@link #position}, as prepared by the mode. It is read only now, so
     * a change made during the rest is respected; if the rest removed it, the run moves on.
     */
    private void startPlanned() {
        if (!goTo(position)) {
            ended = true;
            return;
        }
        plannedCurrent = sequence.get(position);
        startExercise(mode.prepareNext(plannedCurrent, previous));
    }

    /**
     * Moves {@link #position} to {@code index}, or to the first exercise of the next cycle when
     * {@code index} is past the end of the sequence.
     *
     * @return false if there is nothing left to run
     */
    private boolean goTo(int index) {
        if (index < sequence.size()) {
            position = index;
            return true;
        }
        if (hasAnotherCycle()) {
            currentCycle++;
            position = 0;
            return true;
        }
        return false;
    }

    private boolean hasAnotherCycle() {
        return currentCycle < getTotalCycles() && !sequence.isEmpty();
    }

    /** Keeps the peaks of the current exercise and passes its events on to the listeners. */
    private final class Relay implements SessionListener {

        @Override
        public void onSample(TelemetrySample sample) {
            peakHeartRateBpm = Math.max(peakHeartRateBpm, sample.getHeartRateBpm());
            peakFatigueIndex = Math.max(peakFatigueIndex, sample.getFatigueIndex());
            listeners.forEach(listener -> listener.onSample(sample));
        }

        @Override
        public void onTimeChanged(int elapsedSeconds, int remainingSeconds) {
            listeners.forEach(listener -> listener.onTimeChanged(elapsedSeconds,
                    remainingSeconds));
        }

        @Override
        public void onStateChanged(SessionStateType state) {
            boolean runGoesOn = (state == SessionStateType.COMPLETED && hasExerciseAfterCurrent())
                    || (state == SessionStateType.STOPPED && skipping);
            if (!runGoesOn) {
                listeners.forEach(listener -> listener.onStateChanged(state));
            }
        }
    }
}
