package it.unisa.telerehab.session;

import edu.unisa.medsim.ClinicalProfile;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;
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
 *   <li>its own {@link SafetyMonitor}, always (D-31): no session can run without the safety
 *       checks of US-24 and US-25, whatever the composition root registers;</li>
 *   <li>the <b>per-session</b> listeners built by the factories registered with
 *       {@link #addPerSessionListener}, for a listener that needs the session itself.</li>
 * </ul>
 * So the Start dialog and the Protocols tab receive this service, never each other (Observer
 * without coupling), and a new kind of listener needs no change here (Open/Closed).
 * <p>
 * A whole protocol starts with {@link #startProtocol} (US-20, D-24): the service creates a
 * {@link ProtocolRun} and gives it the same listeners, so the history, the Protocols tab and the
 * {@code SafetyMonitor} follow a protocol as they follow a single exercise.
 * <p>
 * Only one session at a time: a new one can start when there is none or the last one is finished.
 */
public final class SessionService {

    static final String PROVIDER_FACTORY_REQUIRED_MESSAGE =
            "A telemetry provider factory is required.";
    static final String LISTENER_REQUIRED_MESSAGE = "A session listener is required.";
    static final String LISTENER_FACTORY_REQUIRED_MESSAGE =
            "A per-session listener factory is required.";
    static final String PROTOCOL_REQUIRED_MESSAGE = "The protocol to start is required.";
    static final String SESSION_IN_PROGRESS_MESSAGE =
            "A session is already in progress; stop it before starting a new one. It is ";

    private final Function<ClinicalProfile, TelemetryProvider> providerFactory;
    private final List<SessionListener> permanentListeners = new ArrayList<>();
    private final List<Function<ExerciseSession, SessionListener>> perSessionListeners =
            new ArrayList<>();
    private ExerciseSession currentSession;
    /** The protocol being executed, or null when the last start was a single exercise. */
    private ProtocolRun currentRun;
    /** Exercise or protocol name of the last start, for the session history (C-18). */
    private String currentName;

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
            throw new IllegalStateException(SESSION_IN_PROGRESS_MESSAGE + getState());
        }
        Objects.requireNonNull(resolvedExercise, ExerciseSession.EXERCISE_REQUIRED_MESSAGE);
        Objects.requireNonNull(profile, ExerciseSession.PROFILE_REQUIRED_MESSAGE);
        ExerciseSession session = new ExerciseSession(providerFactory);
        permanentListeners.forEach(session::addListener);
        session.addListener(safetyMonitorFor(session));
        perSessionListeners.forEach(factory -> session.addListener(factory.apply(session)));
        currentSession = session;
        currentRun = null;
        currentName = resolvedExercise.getName();
        session.start(resolvedExercise, profile);
        return session;
    }

    /**
     * Creates a run of a whole protocol with the target profile of the protocol, attaches every
     * listener and starts the first exercise (US-20, D-24).
     *
     * @param protocol  the protocol to execute: its name and target profile, not null
     * @param blocks    the effective exercises of each item of the protocol, in order (D-05): one
     *                  for an exercise, all of them for a module, so the run can skip a module
     *                  (C-37); at least one exercise in total
     * @param mode      the execution mode chosen in the Start dialog (US-32), not null
     * @return the started run, which the Session Monitor drives with {@code tick()}
     * @throws NullPointerException     if an argument is null; no run is created
     * @throws IllegalArgumentException if {@code blocks} contain no exercise (empty protocol)
     * @throws IllegalStateException    if another session is in progress; it is not touched
     */
    public ProtocolRun startProtocol(TherapyProtocol protocol, List<List<Exercise>> blocks,
            ExecutionMode mode) {
        if (isSessionInProgress()) {
            throw new IllegalStateException(SESSION_IN_PROGRESS_MESSAGE + getState());
        }
        Objects.requireNonNull(protocol, PROTOCOL_REQUIRED_MESSAGE);
        ProtocolRun run = ProtocolRun.inBlocks(blocks, protocol.getTargetProfile(), mode,
                providerFactory);
        permanentListeners.forEach(run::addListener);
        run.addPerSessionListener(SessionService::safetyMonitorFor);
        perSessionListeners.forEach(run::addPerSessionListener);
        currentRun = run;
        currentSession = null;
        currentName = protocol.getName();
        run.start();
        return run;
    }

    /**
     * @return the last session started, if any (it may be finished); for a protocol, the session
     *         of its current exercise
     */
    public Optional<ExerciseSession> getCurrentSession() {
        if (currentRun != null) {
            return currentRun.getCurrentSession();
        }
        return Optional.ofNullable(currentSession);
    }

    /** @return the name of the exercise or of the protocol started last, if any */
    public Optional<String> getCurrentSessionName() {
        return Optional.ofNullable(currentName);
    }

    /**
     * @return {@code true} if a session has been started and has not finished yet; a protocol is
     *         in progress until its run ends, also during a rest between exercises
     */
    public boolean isSessionInProgress() {
        if (currentRun != null) {
            return !currentRun.isFinished();
        }
        return currentSession != null && !getState().isFinished();
    }

    /**
     * The safety checks of one session (US-24, US-25, D-31): the monitor reads the current
     * exercise and asks that session for the safety pause.
     */
    private static SessionListener safetyMonitorFor(ExerciseSession session) {
        return new SafetyMonitor(session::safetyPause, session::getCurrentExercise);
    }

    /** @return the state of the current session, for the message of a refused start */
    private SessionStateType getState() {
        return getCurrentSession().map(ExerciseSession::getState).orElse(SessionStateType.IDLE);
    }
}