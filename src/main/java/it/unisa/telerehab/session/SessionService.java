package it.unisa.telerehab.session;

import edu.unisa.medsim.ClinicalProfile;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.TelemetryProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * Creates the sessions and connects their listeners (D-11, agreed between Christian and Filippo).
 * <p>
 * A new {@link ExerciseSession} is created at every Start, so the objects that must follow every
 * session ({@code SessionHistory}, C-18; {@code SessionActivity}, which disables undo and redo in
 * the Protocols tab, C-17) could never register on it beforehand, and the Start dialog must not
 * know them. This service lives for the whole application (one instance, created in
 * {@code MainApp}, the composition root) and attaches to each new session:
 * <ul>
 *   <li>the <b>permanent</b> listeners registered at start-up with {@link #addListener};</li>
 *   <li>the <b>per-session</b> listeners built by the factories registered with
 *       {@link #addPerSessionListener}, for a listener that needs the session itself, such as the
 *       {@code SafetyMonitor} ({@code s -> new SafetyMonitor(s, s::getCurrentExercise)}).</li>
 * </ul>
 * So the Start dialog and the Protocols tab receive this service, never each other (Observer
 * without coupling), and a new kind of listener needs no change here (Open/Closed).
 * <p>
 * Only one session at a time: a new one can start when there is none or the last one is finished.
 */
public final class SessionService {

    static final String PROVIDER_FACTORY_REQUIRED_MESSAGE =
            "A telemetry provider factory is required.";
    static final String LISTENER_REQUIRED_MESSAGE = "A session listener is required.";
    static final String LISTENER_FACTORY_REQUIRED_MESSAGE =
            "A per-session listener factory is required.";
    static final String SESSION_IN_PROGRESS_MESSAGE =
            "A session is already in progress; stop it before starting a new one. It is ";

    private final Function<ClinicalProfile, TelemetryProvider> providerFactory;
    private final List<SessionListener> permanentListeners = new ArrayList<>();
    private final List<Function<ExerciseSession, SessionListener>> perSessionListeners =
            new ArrayList<>();
    private ExerciseSession currentSession;

    /**
     * @param providerFactory builds the telemetry provider for the chosen profile; given to every
     *                        new session (in {@code MainApp}: a {@code MedsimTelemetryProvider}
     *                        with a fixed seed; in the tests: a fake provider); not null
     * @throws NullPointerException if {@code providerFactory} is null
     */
    public SessionService(Function<ClinicalProfile, TelemetryProvider> providerFactory) {
        this.providerFactory = Objects.requireNonNull(providerFactory,
                PROVIDER_FACTORY_REQUIRED_MESSAGE);
    }

    /**
     * Registers a listener that follows every session started from now on.
     *
     * @param listener the observer, not null
     * @throws NullPointerException if {@code listener} is null
     */
    public void addListener(SessionListener listener) {
        permanentListeners.add(Objects.requireNonNull(listener, LISTENER_REQUIRED_MESSAGE));
    }

    /**
     * Registers a factory that builds one new listener for each new session, for listeners that
     * need the session they observe (the {@code SafetyMonitor} calls back {@code safetyPause}).
     *
     * @param factory builds the listener from the new session, not null
     * @throws NullPointerException if {@code factory} is null
     */
    public void addPerSessionListener(Function<ExerciseSession, SessionListener> factory) {
        perSessionListeners.add(Objects.requireNonNull(factory,
                LISTENER_FACTORY_REQUIRED_MESSAGE));
    }

    /**
     * Creates a new session, attaches every listener and starts it (US-14).
     * <p>
     * The listeners are attached before {@code start}, so every one of them receives the first
     * state change, Running.
     *
     * @param resolvedExercise the exercise with its effective values (D-05), not null
     * @param profile          the profile chosen in the Start dialog (D-06), not null
     * @return the started session, which the Session Monitor drives with {@code tick()}
     * @throws NullPointerException  if an argument is null; no session is created
     * @throws IllegalStateException if another session is in progress; it is not touched
     */
    public ExerciseSession start(Exercise resolvedExercise, ClinicalProfile profile) {
        if (isSessionInProgress()) {
            throw new IllegalStateException(
                    SESSION_IN_PROGRESS_MESSAGE + currentSession.getState());
        }
        Objects.requireNonNull(resolvedExercise, ExerciseSession.EXERCISE_REQUIRED_MESSAGE);
        Objects.requireNonNull(profile, ExerciseSession.PROFILE_REQUIRED_MESSAGE);
        ExerciseSession session = new ExerciseSession(providerFactory);
        permanentListeners.forEach(session::addListener);
        perSessionListeners.forEach(factory -> session.addListener(factory.apply(session)));
        currentSession = session;
        session.start(resolvedExercise, profile);
        return session;
    }

    /** @return the last session started, if any (it may be finished) */
    public Optional<ExerciseSession> getCurrentSession() {
        return Optional.ofNullable(currentSession);
    }

    /** @return {@code true} if a session has been started and has not finished yet */
    public boolean isSessionInProgress() {
        return currentSession != null
                && currentSession.getState() != SessionStateType.COMPLETED
                && currentSession.getState() != SessionStateType.STOPPED;
    }
}