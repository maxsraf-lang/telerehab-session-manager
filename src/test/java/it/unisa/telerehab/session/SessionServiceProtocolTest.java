package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.unisa.medsim.ClinicalProfile;
import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.model.TherapyProtocol;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for D-24 (US-20): the {@link SessionService} starts a whole protocol with its target
 * profile, gives the run the same listeners as a single session, and keeps one session at a time.
 */
class SessionServiceProtocolTest {

    private static final ClinicalProfile TARGET = ClinicalProfileType.FRAGILE_ELDERLY;
    private static final ClinicalProfile OTHER = ClinicalProfileType.CARDIAC_REHAB;
    private static final int SECONDS = 2;
    private static final Exercise SQUAT = exercise("Squat");
    private static final Exercise LUNGE = exercise("Lunge");
    private static final List<Exercise> EXERCISES = List.of(SQUAT, LUNGE);

    private SessionService service;
    private final List<ClinicalProfile> profilesAsked = new ArrayList<>();
    private final List<SessionStateType> states = new ArrayList<>();
    private final List<ExerciseSession> sessionsWithMonitor = new ArrayList<>();
    private final TherapyProtocol protocol = new TherapyProtocol("Knee rehab", TARGET);

    @BeforeEach
    void setUp() {
        service = new SessionService(profile -> {
            profilesAsked.add(profile);
            return new FakeTelemetryProvider();
        });
        service.addListener(new SessionListener() {
            @Override
            public void onStateChanged(SessionStateType state) {
                states.add(state);
            }
        });
        service.addPerSessionListener(session -> {
            sessionsWithMonitor.add(session);
            return new SessionListener() { };
        });
    }

    @Test
    void protocolStartsWithItsTargetProfile() {
        ProtocolRun run = service.startProtocol(protocol, EXERCISES, new SequentialMode());

        assertEquals(Optional.of(SQUAT), run.getCurrentExercise());
        assertEquals(List.of(TARGET), profilesAsked);
        assertSame(run.getCurrentSession().orElseThrow(),
                service.getCurrentSession().orElseThrow());
        assertEquals(Optional.of("Knee rehab"), service.getCurrentSessionName());
    }

    @Test
    void permanentListenersFollowTheWholeProtocol() {
        ProtocolRun run = service.startProtocol(protocol, EXERCISES, new SequentialMode());

        ticks(run, 2 * SECONDS);

        assertEquals(List.of(SessionStateType.RUNNING, SessionStateType.RUNNING,
                SessionStateType.COMPLETED), states);
    }

    @Test
    void everyExerciseGetsItsPerSessionListener() {
        ProtocolRun run = service.startProtocol(protocol, EXERCISES, new SequentialMode());

        ticks(run, SECONDS);

        assertEquals(2, sessionsWithMonitor.size());
        assertSame(run.getCurrentSession().orElseThrow(), sessionsWithMonitor.get(1));
    }

    @Test
    void protocolIsInProgressUntilItsLastExerciseEnds() {
        ProtocolRun run = service.startProtocol(protocol, EXERCISES, new SequentialMode());
        ticks(run, SECONDS);
        assertTrue(service.isSessionInProgress());

        ticks(run, SECONDS);

        assertFalse(service.isSessionInProgress());
    }

    @Test
    void noOtherStartWhileAProtocolIsInProgress() {
        service.startProtocol(protocol, EXERCISES, new SequentialMode());

        assertThrows(IllegalStateException.class, () -> service.start(LUNGE, OTHER));
        assertThrows(IllegalStateException.class,
                () -> service.startProtocol(protocol, EXERCISES, new SequentialMode()));
    }

    @Test
    void noProtocolWhileASingleExerciseIsInProgress() {
        service.start(SQUAT, OTHER);

        assertThrows(IllegalStateException.class,
                () -> service.startProtocol(protocol, EXERCISES, new SequentialMode()));
        assertEquals(Optional.of("Squat"), service.getCurrentSessionName());
    }

    @Test
    void emptyProtocolIsNotStarted() {
        assertThrows(IllegalArgumentException.class,
                () -> service.startProtocol(protocol, List.of(), new SequentialMode()));

        assertFalse(service.isSessionInProgress());
        assertTrue(service.getCurrentSession().isEmpty());
        assertTrue(service.getCurrentSessionName().isEmpty());
    }

    @Test
    void missingProtocolIsRejected() {
        NullPointerException e = assertThrows(NullPointerException.class,
                () -> service.startProtocol(null, EXERCISES, new SequentialMode()));

        assertEquals(SessionService.PROTOCOL_REQUIRED_MESSAGE, e.getMessage());
    }

    @Test
    void singleExerciseAfterAProtocolIsFollowedAsBefore() {
        ProtocolRun run = service.startProtocol(protocol, EXERCISES, new SequentialMode());
        ticks(run, 2 * SECONDS);

        ExerciseSession session = service.start(SQUAT, OTHER);

        assertSame(session, service.getCurrentSession().orElseThrow());
        assertEquals(Optional.of("Squat"), service.getCurrentSessionName());
        assertTrue(service.isSessionInProgress());
    }

    private static void ticks(ProtocolRun run, int count) {
        for (int i = 0; i < count; i++) {
            run.tick();
        }
    }

    private static Exercise exercise(String name) {
        return Exercise.builder()
                .name(name)
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(SECONDS)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
