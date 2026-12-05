ppackage it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for the {@link SessionService} (D-11): permanent and per-session listeners are attached
 * to every new session, one session at a time. Fake provider, no JavaFX, no waiting.
 */
class SessionServiceTest {

    private static final ClinicalProfile PROFILE = ClinicalProfileType.CARDIAC_REHAB;
    /** 1 repetition = 3 simulated seconds = 3 ticks. */
    private final Exercise singleRep = Exercise.builder()
            .name("Single step").district(AnatomicalDistrict.LOWER_LIMB)
            .targetRepetitions(1).intensity(3).maxSafeHeartRate(120).build();
    private final Exercise plank = Exercise.builder()
            .name("Plank").district(AnatomicalDistrict.CORE)
            .durationSeconds(60).intensity(4).maxSafeHeartRate(125).build();

    /** Records the states it receives. */
    private static final class StateRecorder implements SessionListener {
        private final List<SessionStateType> states = new ArrayList<>();

        @Override
        public void onStateChanged(SessionStateType state) {
            states.add(state);
        }
    }

    private SessionService service;
    private final List<ClinicalProfile> profilesAsked = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service = new SessionService(profile -> {
            profilesAsked.add(profile);
            return new FakeTelemetryProvider();
        });
    }

    private void runToTheEnd(ExerciseSession session) {
        for (int i = 0; i < singleRep.getSimulatedDurationSeconds(); i++) {
            session.tick();
        }
    }

    // --- no session ---
    @Test
    void noSessionAtStart() {
        assertTrue(service.getCurrentSession().isEmpty());
        assertFalse(service.isSessionInProgress());
    }

    // --- start ---
    @Test
    void startCreatesARunningSessionForTheExerciseAndProfile() {
        ExerciseSession session = service.start(singleRep, PROFILE);

        assertEquals(SessionStateType.RUNNING, session.getState());
        assertSame(singleRep, session.getCurrentExercise());
        assertEquals(List.of(PROFILE), profilesAsked);
        assertSame(session, service.getCurrentSession().orElseThrow());
        assertTrue(service.isSessionInProgress());
    }

    @Test
    void permanentListenerFollowsEverySessionFromItsFirstState() {
        StateRecorder recorder = new StateRecorder();
        service.addListener(recorder);

        runToTheEnd(service.start(singleRep, PROFILE));
        runToTheEnd(service.start(singleRep, PROFILE));

        assertEquals(List.of(SessionStateType.RUNNING, SessionStateType.COMPLETED,
                SessionStateType.RUNNING, SessionStateType.COMPLETED), recorder.states);
    }

    @Test
    void perSessionListenerIsBuiltForEachNewSession() {
        List<ExerciseSession> sessionsSeen = new ArrayList<>();
        List<StateRecorder> recorders = new ArrayList<>();
        service.addPerSessionListener(session -> {
            sessionsSeen.add(session);
            StateRecorder recorder = new StateRecorder();
            recorders.add(recorder);
            return recorder;
        });

        ExerciseSession first = service.start(singleRep, PROFILE);
        runToTheEnd(first);
        ExerciseSession second = service.start(plank, PROFILE);

        assertEquals(List.of(first, second), sessionsSeen);
        assertNotSame(recorders.get(0), recorders.get(1));
        assertEquals(List.of(SessionStateType.RUNNING), recorders.get(1).states);
    }

    // --- one session at a time ---
    @Test
    void secondStartWhileRunningIsRejectedAndTheFirstSessionContinues() {
        ExerciseSession first = service.start(singleRep, PROFILE);

        assertThrows(IllegalStateException.class, () -> service.start(plank, PROFILE));

        assertSame(first, service.getCurrentSession().orElseThrow());
        assertEquals(SessionStateType.RUNNING, first.getState());
    }

    @Test
    void newSessionAfterTheEndOfThePreviousOne() {
        ExerciseSession first = service.start(singleRep, PROFILE);
        runToTheEnd(first);
        assertFalse(service.isSessionInProgress());

        ExerciseSession second = service.start(plank, PROFILE);

        assertNotSame(first, second);
        assertSame(plank, service.getCurrentSession().orElseThrow().getCurrentExercise());
    }

    // --- invalid arguments ---
    @Test
    void nullArgumentsAreRejectedAndNoSessionIsCreated() {
        assertThrows(NullPointerException.class, () -> service.start(null, PROFILE));
        assertThrows(NullPointerException.class, () -> service.start(singleRep, null));
        assertTrue(service.getCurrentSession().isEmpty());
        assertTrue(profilesAsked.isEmpty());

        assertThrows(NullPointerException.class, () -> new SessionService(null));
        assertThrows(NullPointerException.class, () -> service.addListener(null));
        assertThrows(NullPointerException.class, () -> service.addPerSessionListener(null));
    }
}
