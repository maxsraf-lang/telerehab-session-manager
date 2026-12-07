package it.unisa.telerehab.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.unisa.medsim.ClinicalProfileType;
import it.unisa.telerehab.model.AnatomicalDistrict;
import it.unisa.telerehab.model.Exercise;
import it.unisa.telerehab.telemetry.FakeTelemetryProvider;

/**
 * Tests for D-18 (US-17): Resume from Paused to Running, with the clock continuing from the
 * paused value; Resume in any other state is rejected and changes nothing.
 */
class ExerciseSessionResumeTest {

    private static final int DURATION_SECONDS = 3;
    /** Ticks given while Paused: more than the duration, to show that they are ignored. */
    private static final int TICKS_WHILE_PAUSED = DURATION_SECONDS * 2;

    private FakeTelemetryProvider provider;
    private ExerciseSession session;
    private final List<SessionStateType> states = new ArrayList<>();

    @BeforeEach
    void setUp() {
        provider = new FakeTelemetryProvider();
        session = new ExerciseSession(profile -> provider);
        session.addListener(new SessionListener() {
            @Override
            public void onStateChanged(SessionStateType state) {
                states.add(state);
            }
        });
    }

    @Test
    void resumeFromPausedGoesToRunningAndNotifies() {
        start();
        session.pause();

        session.resume();

        assertEquals(SessionStateType.RUNNING, session.getState());
        assertEquals(List.of(SessionStateType.RUNNING, SessionStateType.PAUSED,
                SessionStateType.RUNNING), states);
    }

    @Test
    void clockContinuesFromThePausedValue() {
        start();
        session.tick();
        session.pause();
        tickWhilePaused();

        session.resume();
        session.tick();

        assertEquals(2, session.getElapsedSeconds());
        assertEquals(1, session.getRemainingSeconds());
    }

    @Test
    void afterResumeTheExerciseCompletesAtItsDuration() {
        start();
        session.tick();
        session.pause();
        tickWhilePaused();
        session.resume();

        session.tick();
        assertEquals(SessionStateType.RUNNING, session.getState());
        session.tick();
        assertEquals(SessionStateType.COMPLETED, session.getState());
    }

    @Test
    void telemetryRestartsAfterResume() {
        start();
        session.pause();
        int samplesWhilePaused = provider.getCalls().size();

        session.resume();
        session.tick();

        assertEquals(samplesWhilePaused + 1, provider.getCalls().size());
    }

    @Test
    void resumeBeforeStartIsRejected() {
        IllegalStateException e = assertThrows(IllegalStateException.class, session::resume);

        assertEquals(SessionState.NOT_ALLOWED_MESSAGE + "resume in Idle", e.getMessage());
        assertEquals(SessionStateType.IDLE, session.getState());
    }

    @Test
    void resumeWhileRunningIsRejected() {
        start();

        assertThrows(IllegalStateException.class, session::resume);
        assertEquals(SessionStateType.RUNNING, session.getState());
    }

    @Test
    void resumeAfterCompletedIsRejected() {
        start();
        for (int i = 0; i < DURATION_SECONDS; i++) {
            session.tick();
        }

        assertThrows(IllegalStateException.class, session::resume);
        assertEquals(SessionStateType.COMPLETED, session.getState());
    }

    private void start() {
        session.start(exercise(), ClinicalProfileType.CARDIAC_REHAB);
    }

    private void tickWhilePaused() {
        for (int i = 0; i < TICKS_WHILE_PAUSED; i++) {
            session.tick();
        }
    }

    private static Exercise exercise() {
        return Exercise.builder()
                .name("Squat")
                .district(AnatomicalDistrict.LOWER_LIMB)
                .durationSeconds(DURATION_SECONDS)
                .intensity(5)
                .maxSafeHeartRate(130)
                .build();
    }
}
