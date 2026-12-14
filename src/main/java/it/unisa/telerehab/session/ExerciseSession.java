package it.unisa.telerehab.session;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.TelemetrySample;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.TelemetryProvider;

/**
 * Execution of a single exercise with simulated telemetry (US-14..US-17, US-19, tasks D-12, D-15..D-19).
 * <p>
 * The session has no timer: every {@link #TICK_SECONDS} the Session Monitor calls {@link #tick()}
 * (D-14), so the tests call it directly and run without waiting. Each tick asks the
 * {@link TelemetryProvider} for a new sample and notifies the {@link SessionListener}s (Observer).
 * When the clock moves, the listeners also receive the elapsed and remaining time of the current
 * exercise (D-07, D-15).
 * <p>
 * <b>State pattern (D-16).</b> The session keeps its current {@link SessionState} and delegates
 * every action to it: what each action does, and whether it is allowed, is written in the state
 * classes, not in a {@code switch} here. The package-private methods ({@link #load},
 * {@link #changeState}, {@link #sampleTelemetry}, {@link #advanceClock}, {@link #isExerciseOver})
 * are the operations the states use on the session.
 * <p>
 * The session receives a factory of providers, so it never knows the simulator (Adapter, A-11):
 * {@code MainApp} gives a factory that builds a {@code MedsimTelemetryProvider} for the chosen
 * profile, the tests give one that returns a {@code FakeTelemetryProvider}.
 * <p>
 * <b>D-31 (Sprint 2 code review).</b> Sessions are created only inside this package, by
 * {@link SessionService} and {@link ProtocolRun}, which always attach the {@code SafetyMonitor}:
 * no code outside can start a session without safety checks. {@link #safetyPause} is not public
 * either; the service gives it to the monitor as a {@link SafetyPauseHandler}
 * ({@code session::safetyPause}).
 */
public final class ExerciseSession {

    /** Simulated seconds of each tick; 1 simulated second = 1 real second (US-14, D-06). */
    public static final int TICK_SECONDS = 1;

    static final String PROVIDER_FACTORY_REQUIRED_MESSAGE = "A telemetry provider factory is required.";
    static final String EXERCISE_REQUIRED_MESSAGE = "The exercise to execute is required.";
    static final String PROFILE_REQUIRED_MESSAGE = "The clinical profile of the patient is required.";
    static final String LISTENER_REQUIRED_MESSAGE = "A session listener is required.";
    static final String CAUSES_REQUIRED_MESSAGE = "The safety causes are required.";

    private final Function<ClinicalProfile, TelemetryProvider> providerFactory;
    private final List<SessionListener> listeners = new ArrayList<>();

    private SessionState state = new IdleState();
    private Exercise currentExercise;
    private TelemetryProvider provider;
    private int elapsedSeconds;

    /**
     * Package-private (D-31): use {@link SessionService#start} or
     * {@link SessionService#startProtocol}.
     *
     * @param providerFactory builds the telemetry provider for the profile chosen at start; not null
     * @throws NullPointerException if {@code providerFactory} is null
     */
    ExerciseSession(Function<ClinicalProfile, TelemetryProvider> providerFactory) {
        this.providerFactory = Objects.requireNonNull(providerFactory,
                PROVIDER_FACTORY_REQUIRED_MESSAGE);
    }

    /**
     * Registers an observer of the session.
     *
     * @param listener the observer, not null
     * @throws NullPointerException if {@code listener} is null
     */
    public void addListener(SessionListener listener) {
        listeners.add(Objects.requireNonNull(listener, LISTENER_REQUIRED_MESSAGE));
    }

    /**
     * Starts the exercise for a patient with the given profile: Idle to Running.
     *
     * @param resolvedExercise the exercise with its effective values (protocol overrides already
     *                         applied, D-05); not null
     * @param profile          the clinical profile chosen in the Start dialog (D-06); not null
     * @throws NullPointerException  if an argument is null
     * @throws IllegalStateException if the session is not Idle; the session is unchanged
     */
    public void start(Exercise resolvedExercise, ClinicalProfile profile) {
        Objects.requireNonNull(resolvedExercise, EXERCISE_REQUIRED_MESSAGE);
        Objects.requireNonNull(profile, PROFILE_REQUIRED_MESSAGE);
        state.start(this, resolvedExercise, profile);
    }

    /**
     * One step of {@link #TICK_SECONDS}. Running: a sample, the clock moves, and at the end of the
     * exercise the session goes to Completed. In the other states the tick is ignored for now.
     */
    public void tick() {
        state.tick(this);
    }

    /**
     * Pauses the session: Running to Paused, clock and telemetry frozen (US-16).
     *
     * @throws IllegalStateException if the session is not Running; the session is unchanged
     */
    public void pause() {
        state.pause(this);
    }

    /** @return true if {@link #pause} is allowed now, that is while Running (D-17) */
    public boolean canPause() {
        return state.canPause();
    }

    /**
     * Resumes a paused session: Paused to Running (US-17). The clock continues from the value it
     * had when the session was paused.
     *
     * @throws IllegalStateException if the session is not Paused; the session is unchanged
     */
    public void resume() {
        state.resume(this);
    }

    /** @return true if {@link #resume} is allowed now, that is while Paused (D-18) */
    public boolean canResume() {
        return state.canResume();
    }

    
    /**
     * Resumes after a safety pause, once the clinician has confirmed: Safety-Paused to Running
     * (US-26, A-16). The clock continues from the value it had when the safety pause began; if
     * a limit is still exceeded, the next sample opens a new safety pause.
     *
     * @throws IllegalStateException if the session is not Safety-Paused; the session is unchanged
     */
    public void confirmResume() {
        state.confirmResume(this);
    }

    /**
     * @return true if {@link #confirmResume} is allowed now, that is while Safety-Paused (A-16)
     */
    public boolean canConfirmResume() {
        return state.canConfirmResume();
    }

    /**
     * Stops the session before its end: Running, Paused or Safety-Paused to Stopped (US-19).
     * The exercise cannot be resumed afterwards.
     *
     * @throws IllegalStateException if the session cannot be stopped now (Idle, Completed,
     *                               Stopped); the session is unchanged
     */
    public void stop() {
        state.stop(this);
    }

    /** @return true if {@link #stop} is allowed now (D-19) */
    public boolean canStop() {
        return state.canStop();
    }

    /**
     * Request of a safety pause from the {@code SafetyMonitor} (A-12). The current state decides:
     * every state ignores it, except Running, which goes to Safety-Paused (A-14). Package-private
     * (D-31): only the {@code SafetyMonitor} attached by the service asks for it.
     *
     * @param causes every exceeded limit of the last sample, not null
     * @throws NullPointerException if {@code causes} is null
     */
    void safetyPause(List<SafetyCause> causes) {
        Objects.requireNonNull(causes, CAUSES_REQUIRED_MESSAGE);
        state.safetyPause(this, causes);
    }

    /** @return the type of the current state, Idle before {@link #start} */
    public SessionStateType getState() {
        return state.getType();
    }

    /** @return the exercise being executed, or null before {@link #start} */
    public Exercise getCurrentExercise() {
        return currentExercise;
    }

    
    /**
     * @return the causes of the safety pause in progress, read by the alert (A-15); empty unless
     *         the session is Safety-Paused
     */
    public List<SafetyCause> getSafetyCauses() {
        return state.getSafetyCauses();
    }

    /** @return seconds done of the current exercise; 0 before {@link #start} (D-15) */
    public int getElapsedSeconds() {
        return elapsedSeconds;
    }

    /** @return seconds left of the current exercise; 0 before {@link #start} (D-15) */
    public int getRemainingSeconds() {
        if (currentExercise == null) {
            return 0;
        }
        return currentExercise.getSimulatedDurationSeconds() - elapsedSeconds;
    }

    // Operations used by the states (package-private, State pattern).

    /** Keeps the exercise and creates the telemetry provider for the profile; clock at 0. */
    void load(Exercise exercise, ClinicalProfile profile) {
        currentExercise = exercise;
        provider = providerFactory.apply(profile);
        elapsedSeconds = 0;
    }

    /** Enters a new state and tells the listeners. */
    void changeState(SessionState newState) {
        state = newState;
        listeners.forEach(listener -> listener.onStateChanged(newState.getType()));
    }

    /**
     * Asks the provider for one tick of telemetry and sends the sample to the listeners.
     *
     * @param resting true when the patient is not working (Safety-Paused, A-14)
     */
    void sampleTelemetry(boolean resting) {
        TelemetrySample sample = provider.next(TICK_SECONDS, currentExercise.getIntensity(), resting);
        listeners.forEach(listener -> listener.onSample(sample));
    }

    /** Moves the clock of the current exercise by one tick and tells the listeners (D-15). */
    void advanceClock() {
        elapsedSeconds += TICK_SECONDS;
        int remainingSeconds = getRemainingSeconds();
        listeners.forEach(listener -> listener.onTimeChanged(elapsedSeconds, remainingSeconds));
    }

    /** @return true when the clock has reached the simulated duration of the exercise */
    boolean isExerciseOver() {
        return elapsedSeconds >= currentExercise.getSimulatedDurationSeconds();
    }
}
