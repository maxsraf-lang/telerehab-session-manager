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
 * Execution of a single exercise with simulated telemetry (US-14, task D-12).
 * <p>
 * The session has no timer: every {@link #TICK_SECONDS} the Session Monitor calls {@link #tick()}
 * (D-14), so the tests call it directly and run without waiting. While the session runs, each tick
 * asks the {@link TelemetryProvider} for a new sample, moves the clock and notifies the
 * {@link SessionListener}s (Observer); when the simulated duration of the exercise is reached the
 * session goes to Completed.
 * <p>
 * The session receives a factory of providers, so it never knows the simulator (Adapter, A-11):
 * {@code MainApp} gives a factory that builds a {@code MedsimTelemetryProvider} for the chosen
 * profile, the tests give one that returns a {@code FakeTelemetryProvider}.
 * <p>
 * Sprint 2 scope: Idle, Running and Completed. Pause, resume and stop (D-16..D-19) and the safety
 * pause (A-14) are added by the State pattern of D-16, which replaces the {@code state} field.
 */
public final class ExerciseSession {

    /** Simulated seconds of each tick; 1 simulated second = 1 real second (US-14, D-06). */
    public static final int TICK_SECONDS = 1;

    static final String PROVIDER_FACTORY_REQUIRED_MESSAGE = "A telemetry provider factory is required.";
    static final String EXERCISE_REQUIRED_MESSAGE = "The exercise to execute is required.";
    static final String PROFILE_REQUIRED_MESSAGE = "The clinical profile of the patient is required.";
    static final String LISTENER_REQUIRED_MESSAGE = "A session listener is required.";
    static final String NOT_IDLE_MESSAGE = "A session can be started only once, from Idle; it is ";

    private final Function<ClinicalProfile, TelemetryProvider> providerFactory;
    private final List<SessionListener> listeners = new ArrayList<>();

    private SessionStateType state = SessionStateType.IDLE;
    private Exercise currentExercise;
    private TelemetryProvider provider;
    private int elapsedSeconds;

    /**
     * @param providerFactory builds the telemetry provider for the profile chosen at start; not null
     * @throws NullPointerException if {@code providerFactory} is null
     */
    public ExerciseSession(Function<ClinicalProfile, TelemetryProvider> providerFactory) {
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
        if (state != SessionStateType.IDLE) {
            throw new IllegalStateException(NOT_IDLE_MESSAGE + state);
        }
        currentExercise = resolvedExercise;
        provider = providerFactory.apply(profile);
        elapsedSeconds = 0;
        changeState(SessionStateType.RUNNING);
    }

    /**
     * One step of {@link #TICK_SECONDS}. In Running: asks the provider for a sample with the
     * exercise intensity ({@code resting = false}), notifies it, moves the clock and, at the end
     * of the exercise, goes to Completed. In any other state the tick is ignored.
     */
    public void tick() {
        if (state != SessionStateType.RUNNING) {
            return;
        }
        TelemetrySample sample = provider.next(TICK_SECONDS, currentExercise.getIntensity(), false);
        listeners.forEach(listener -> listener.onSample(sample));
        elapsedSeconds += TICK_SECONDS;
        if (elapsedSeconds >= currentExercise.getSimulatedDurationSeconds()) {
            changeState(SessionStateType.COMPLETED);
        }
    }

    /** @return the current state, Idle before {@link #start} */
    public SessionStateType getState() {
        return state;
    }

    /** @return the exercise being executed, or null before {@link #start} */
    public Exercise getCurrentExercise() {
        return currentExercise;
    }

    private void changeState(SessionStateType newState) {
        state = newState;
        listeners.forEach(listener -> listener.onStateChanged(newState));
    }
}
